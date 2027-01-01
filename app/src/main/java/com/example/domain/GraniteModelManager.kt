package com.example.domain

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

sealed class GraniteModelSource {
    data class LocalFiles(
        val modelFile: File,
        val tokenizerFile: File,
        val tokenizerCacheFile: File
    ) : GraniteModelSource()

    data class BundledAssetPack(
        val modelAssetPath: String,
        val tokenizerAssetPath: String,
        val tokenizerCacheFile: File,
        val extractedDir: File
    ) : GraniteModelSource()
}

data class GraniteModelDownloadState(
    val isInstalled: Boolean = false,
    val isBundledAssetPack: Boolean = false,
    val isDownloading: Boolean = false,
    val progressFraction: Float = 0f,
    val partialDownloadedBytes: Long = 0L,
    val totalEstimatedBytes: Long = GraniteModelManager.TOTAL_ESTIMATED_BYTES,
    val requiresMeteredConfirmation: Boolean = false,
    val isMeteredNetwork: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val hasPartialDownload: Boolean
        get() = !isInstalled && partialDownloadedBytes > 0L

    val downloadedMb: Int
        get() = if (partialDownloadedBytes <= 0L) 0
        else ((partialDownloadedBytes + 500_000L) / 1_000_000L).toInt().coerceAtLeast(1)

    val remainingEstimatedMb: Int
        get() = (((totalEstimatedBytes - partialDownloadedBytes).coerceAtLeast(0L) + 500_000L) / 1_000_000L)
            .toInt()
            .coerceAtLeast(1)
}

class MeteredNetworkRequiresConfirmationException :
    IllegalStateException("Confirmação necessária para baixar em rede móvel.")

/**
 * Gerencia o modelo semântico neural multilíngue `litert-community/granite-embedding-311m-multilingual-r2`
 * (IBM Granite 311M INT8, Apache 2.0, zero chave/token/login):
 *  1) Prioriza o asset pack `install-time` caso exista via `AssetManager`.
 *  2) Em APKs avulsos, realiza download resiliente e retomável (`HTTP Range` 206) com
 *     preservação de arquivos `.part` e aviso antes de consumir rede móvel tarifada.
 */
object GraniteModelManager {

    const val MODEL_DISPLAY_NAME = "Granite 311M Neural (PT-BR)"
    const val ESTIMATED_SIZE_MB = 368 // ~336 MB (.tflite) + ~32 MB (tokenizer.json)
    const val EXPECTED_MODEL_BYTES = 336_176_032L
    const val EXPECTED_TOKENIZER_BYTES = 33_384_821L
    const val TOTAL_ESTIMATED_BYTES = EXPECTED_MODEL_BYTES + EXPECTED_TOKENIZER_BYTES

    const val MODEL_URL =
        "https://huggingface.co/litert-community/granite-embedding-311m-multilingual-r2/resolve/main/granite-embedding-311m-r2_wi8fc.tflite"
    const val TOKENIZER_URL =
        "https://huggingface.co/litert-community/granite-embedding-311m-multilingual-r2/resolve/main/tokenizer.json"

    internal const val DIR_NAME = "ml_granite_311m_r2"
    internal const val STAGING_DIR_NAME = "granite_staging_resumable"
    internal const val PART_SUFFIX = ".part"
    internal const val MODEL_FILE_NAME = "granite-embedding-311m-r2_wi8fc.tflite"
    internal const val TOKENIZER_FILE_NAME = "tokenizer.json"
    private const val TOKENIZER_CACHE_FILE_NAME = "tokenizer.bin"
    private const val MIN_MODEL_BYTES = 200_000_000L
    private const val MIN_TOKENIZER_BYTES = 10_000_000L
    private const val MAX_MODEL_BYTES = 450_000_000L
    private const val MAX_TOKENIZER_BYTES = 80_000_000L

    internal data class HttpRangeParseResult(
        val startOffset: Long,
        val totalBytes: Long?
    )

    internal enum class ResumeResponseAction {
        APPEND_FROM_OFFSET,
        RESTART_OVERWRITE,
        ALREADY_COMPLETE,
        RESET_AND_RETRY
    }

    private val mutex = Mutex()
    private val _state = MutableStateFlow(GraniteModelDownloadState())
    val state: StateFlow<GraniteModelDownloadState> = _state.asStateFlow()

    fun modelRootDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME)

    fun stagingDir(context: Context): File =
        File(context.applicationContext.cacheDir, STAGING_DIR_NAME)

    fun indexCacheFile(context: Context): File =
        File(modelRootDir(context), "granite_index_v1.bin")

    fun hasBundledAssetPack(context: Context): Boolean {
        return runCatching {
            val entries = context.applicationContext.assets.list(DIR_NAME)?.toSet().orEmpty()
            MODEL_FILE_NAME in entries && TOKENIZER_FILE_NAME in entries
        }.getOrDefault(false)
    }

    fun resolveInstalledSource(context: Context): GraniteModelSource? {
        val dir = modelRootDir(context)
        if (dir.isDirectory) {
            val modelFile = File(dir, MODEL_FILE_NAME)
                .takeIf { it.isFile && it.length() >= MIN_MODEL_BYTES }
            val tokenizerFile = File(dir, TOKENIZER_FILE_NAME)
                .takeIf { it.isFile && it.length() >= MIN_TOKENIZER_BYTES }
            if (modelFile != null && tokenizerFile != null) {
                return GraniteModelSource.LocalFiles(
                    modelFile = modelFile,
                    tokenizerFile = tokenizerFile,
                    tokenizerCacheFile = File(dir, TOKENIZER_CACHE_FILE_NAME)
                )
            }
        }
        if (hasBundledAssetPack(context)) {
            return GraniteModelSource.BundledAssetPack(
                modelAssetPath = "$DIR_NAME/$MODEL_FILE_NAME",
                tokenizerAssetPath = "$DIR_NAME/$TOKENIZER_FILE_NAME",
                tokenizerCacheFile = File(dir, TOKENIZER_CACHE_FILE_NAME),
                extractedDir = dir
            )
        }
        return null
    }

    fun isActiveNetworkMetered(context: Context): Boolean {
        return runCatching {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val active = cm.activeNetwork ?: return cm.isActiveNetworkMetered
            val caps = cm.getNetworkCapabilities(active) ?: return cm.isActiveNetworkMetered
            val isUnmetered = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) ||
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_TEMPORARILY_NOT_METERED)
            cm.isActiveNetworkMetered ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                !isUnmetered
        }.getOrDefault(false)
    }

    internal fun computeStagedBytes(dir: File): Long {
        if (!dir.isDirectory) return 0L
        var total = 0L
        val tokDone = File(dir, TOKENIZER_FILE_NAME)
        val tokPart = File(dir, "$TOKENIZER_FILE_NAME$PART_SUFFIX")
        total += when {
            tokDone.isFile -> tokDone.length()
            tokPart.isFile -> tokPart.length()
            else -> 0L
        }
        val modelDone = File(dir, MODEL_FILE_NAME)
        val modelPart = File(dir, "$MODEL_FILE_NAME$PART_SUFFIX")
        total += when {
            modelDone.isFile -> modelDone.length()
            modelPart.isFile -> modelPart.length()
            else -> 0L
        }
        return total.coerceAtLeast(0L)
    }

    internal fun parseContentRangeHeader(header: String?): HttpRangeParseResult? {
        val raw = header?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        // Format: "bytes 1024-2047/4096", "bytes 1024-2047/*", or "bytes */4096"
        val matchUnsatisfiable = Regex("""^bytes\s+\*/(\d+)$""", RegexOption.IGNORE_CASE).matchEntire(raw)
        if (matchUnsatisfiable != null) {
            val total = matchUnsatisfiable.groupValues[1].toLongOrNull() ?: return null
            return HttpRangeParseResult(startOffset = -1L, totalBytes = total)
        }
        val matchRange = Regex("""^bytes\s+(\d+)-(\d+)/(\d+|\*)$""", RegexOption.IGNORE_CASE).matchEntire(raw)
            ?: return null
        val start = matchRange.groupValues[1].toLongOrNull() ?: return null
        val total = matchRange.groupValues[3].takeIf { it != "*" }?.toLongOrNull()
        return HttpRangeParseResult(startOffset = start, totalBytes = total)
    }

    internal fun decideResumeAction(
        responseCode: Int,
        requestedOffset: Long,
        contentRangeHeader: String?,
        contentLength: Long,
        minExpectedBytes: Long
    ): Pair<ResumeResponseAction, Long?> {
        val parsed = parseContentRangeHeader(contentRangeHeader)
        return when (responseCode) {
            206 -> {
                val total = parsed?.totalBytes ?: if (contentLength > 0L) {
                    (parsed?.startOffset?.takeIf { it >= 0L } ?: requestedOffset) + contentLength
                } else {
                    null
                }
                when {
                    requestedOffset > 0L && parsed?.startOffset == requestedOffset ->
                        ResumeResponseAction.APPEND_FROM_OFFSET to total
                    parsed?.startOffset == 0L || requestedOffset == 0L ->
                        ResumeResponseAction.RESTART_OVERWRITE to total
                    else ->
                        ResumeResponseAction.RESET_AND_RETRY to total
                }
            }
            200 -> {
                val total = if (contentLength > 0L) contentLength else null
                ResumeResponseAction.RESTART_OVERWRITE to total
            }
            416 -> {
                val total = parsed?.totalBytes
                if (total != null && requestedOffset == total && requestedOffset >= minExpectedBytes) {
                    ResumeResponseAction.ALREADY_COMPLETE to total
                } else {
                    ResumeResponseAction.RESET_AND_RETRY to total
                }
            }
            else -> ResumeResponseAction.RESET_AND_RETRY to null
        }
    }

    fun refreshState(context: Context) {
        val source = resolveInstalledSource(context)
        val installed = source != null
        val bundled = source is GraniteModelSource.BundledAssetPack
        val partialBytes = if (installed) 0L else computeStagedBytes(stagingDir(context))
        val metered = isActiveNetworkMetered(context)
        _state.update {
            val frac = when {
                installed -> 1f
                it.isDownloading -> it.progressFraction
                partialBytes > 0L -> (partialBytes.toFloat() / TOTAL_ESTIMATED_BYTES.toFloat()).coerceIn(0.01f, 0.90f)
                else -> 0f
            }
            it.copy(
                isInstalled = installed,
                isBundledAssetPack = bundled,
                progressFraction = frac,
                partialDownloadedBytes = partialBytes,
                isMeteredNetwork = metered,
                requiresMeteredConfirmation = if (installed) false else it.requiresMeteredConfirmation,
                statusMessage = when {
                    it.isDownloading -> it.statusMessage
                    bundled -> "$MODEL_DISPLAY_NAME incluído no pacote do app."
                    installed -> "$MODEL_DISPLAY_NAME instalado e pronto offline."
                    it.requiresMeteredConfirmation -> it.statusMessage
                    partialBytes > 0L -> {
                        val mbDone = ((partialBytes + 500_000L) / 1_000_000L).toInt().coerceAtLeast(1)
                        "$mbDone MB salvos em cache — pronto para retomar."
                    }
                    else -> it.statusMessage
                }
            )
        }
    }

    fun dismissMeteredWarning(context: Context) {
        val partialBytes = computeStagedBytes(stagingDir(context))
        _state.update {
            it.copy(
                requiresMeteredConfirmation = false,
                partialDownloadedBytes = partialBytes,
                statusMessage = if (partialBytes > 0L) {
                    val mbDone = ((partialBytes + 500_000L) / 1_000_000L).toInt().coerceAtLeast(1)
                    "Aguardando Wi-Fi ($mbDone MB salvos)."
                } else {
                    "Aguardando Wi-Fi para baixar o Granite 311M."
                }
            )
        }
    }

    suspend fun discardPartialDownload(context: Context) = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching { stagingDir(context).deleteRecursively() }
            val installed = resolveInstalledSource(context) != null
            _state.update {
                it.copy(
                    partialDownloadedBytes = 0L,
                    progressFraction = if (installed) 1f else 0f,
                    requiresMeteredConfirmation = false,
                    errorMessage = null,
                    statusMessage = if (installed) it.statusMessage else null
                )
            }
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        allowMetered: Boolean = false
    ): Result<GraniteModelSource> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        mutex.withLock {
            resolveInstalledSource(appContext)?.let { existing ->
                val bundled = existing is GraniteModelSource.BundledAssetPack
                runCatching { stagingDir(appContext).deleteRecursively() }
                _state.update {
                    it.copy(
                        isInstalled = true,
                        isBundledAssetPack = bundled,
                        isDownloading = false,
                        progressFraction = 1f,
                        partialDownloadedBytes = 0L,
                        requiresMeteredConfirmation = false,
                        statusMessage = if (bundled) "$MODEL_DISPLAY_NAME incluído no pacote do app." else "$MODEL_DISPLAY_NAME já instalado.",
                        errorMessage = null
                    )
                }
                return@withContext Result.success(existing)
            }

            val stageDir = stagingDir(appContext).apply { mkdirs() }
            val initialStaged = computeStagedBytes(stageDir)
            val metered = isActiveNetworkMetered(appContext)
            if (metered && !allowMetered) {
                val frac = if (initialStaged > 0L) {
                    (initialStaged.toFloat() / TOTAL_ESTIMATED_BYTES.toFloat()).coerceIn(0.01f, 0.90f)
                } else {
                    0f
                }
                _state.update {
                    it.copy(
                        isDownloading = false,
                        isMeteredNetwork = true,
                        requiresMeteredConfirmation = true,
                        partialDownloadedBytes = initialStaged,
                        progressFraction = frac,
                        errorMessage = null,
                        statusMessage = "Você está em rede móvel. Confirme para baixar usando seus dados ou aguarde o Wi-Fi."
                    )
                }
                return@withContext Result.failure(MeteredNetworkRequiresConfirmationException())
            }

            val targetDir = modelRootDir(appContext).apply { mkdirs() }
            val stagedTokenizer = File(stageDir, TOKENIZER_FILE_NAME)
            val stagedModel = File(stageDir, MODEL_FILE_NAME)

            val initialFrac = if (initialStaged > 0L) {
                (initialStaged.toFloat() / TOTAL_ESTIMATED_BYTES.toFloat()).coerceIn(0.01f, 0.90f)
            } else {
                0.01f
            }
            _state.update {
                it.copy(
                    isDownloading = true,
                    isMeteredNetwork = metered,
                    requiresMeteredConfirmation = false,
                    partialDownloadedBytes = initialStaged,
                    progressFraction = initialFrac,
                    statusMessage = if (initialStaged > 0L) {
                        val mbDone = ((initialStaged + 500_000L) / 1_000_000L).toInt().coerceAtLeast(1)
                        "Retomando download do Granite 311M ($mbDone MB já salvos)…"
                    } else {
                        "Conectando para baixar Granite 311M (~${ESTIMATED_SIZE_MB} MB)…"
                    },
                    errorMessage = null
                )
            }

            try {
                // 1) Baixa ou retoma tokenizer.json (~33 MB)
                downloadToFileResumable(
                    urlStr = TOKENIZER_URL,
                    completedFile = stagedTokenizer,
                    maxBytes = MAX_TOKENIZER_BYTES,
                    minBytes = MIN_TOKENIZER_BYTES
                ) { downloaded, total ->
                    val effTotal = if (total > 0L) total else EXPECTED_TOKENIZER_BYTES
                    val frac = ((downloaded.toFloat() / effTotal.toFloat()) * 0.09f).coerceIn(0.01f, 0.09f)
                    val mb = downloaded / 1_000_000f
                    val totalMb = effTotal / 1_000_000f
                    _state.update {
                        it.copy(
                            progressFraction = frac,
                            partialDownloadedBytes = downloaded,
                            statusMessage = String.format("Baixando vocabulário multilíngue (%.1f / %.0f MB)…", mb, totalMb)
                        )
                    }
                }
                coroutineContext.ensureActive()

                val tokenizerSize = stagedTokenizer.length()

                // 2) Baixa ou retoma modelo LiteRT INT8 (~336 MB) via HTTP Range
                downloadToFileResumable(
                    urlStr = MODEL_URL,
                    completedFile = stagedModel,
                    maxBytes = MAX_MODEL_BYTES,
                    minBytes = MIN_MODEL_BYTES
                ) { downloaded, total ->
                    val effTotal = if (total > 0L) total else EXPECTED_MODEL_BYTES
                    val frac = (0.10f + (downloaded.toFloat() / effTotal.toFloat()) * 0.80f).coerceIn(0.10f, 0.90f)
                    val mb = downloaded / 1_000_000f
                    val totalMb = effTotal / 1_000_000f
                    _state.update {
                        it.copy(
                            progressFraction = frac,
                            partialDownloadedBytes = tokenizerSize + downloaded,
                            statusMessage = String.format("Baixando Granite 311M Neural (%.0f / %.0f MB)…", mb, totalMb)
                        )
                    }
                }
                coroutineContext.ensureActive()

                // 3) Pré-compila tokenizer.bin para inicialização rápida offline (< 50 ms)
                _state.update {
                    it.copy(
                        progressFraction = 0.92f,
                        statusMessage = "Preparando tokenizador BPE PT-BR…"
                    )
                }
                val tempCache = File(stageDir, TOKENIZER_CACHE_FILE_NAME)
                val compiled = try {
                    HuggingFaceBpeTokenizer.loadFromJsonFile(stagedTokenizer)
                } catch (parseErr: Exception) {
                    // Se o tokenizer estiver corrompido, remove do staging para baixar limpo na próxima tentativa
                    stagedTokenizer.delete()
                    File(stageDir, "$TOKENIZER_FILE_NAME$PART_SUFFIX").delete()
                    throw parseErr
                }
                compiled.saveBinaryCache(tempCache)
                coroutineContext.ensureActive()

                targetDir.deleteRecursively()
                targetDir.mkdirs()
                val finalModel = File(targetDir, MODEL_FILE_NAME)
                val finalTokenizer = File(targetDir, TOKENIZER_FILE_NAME)
                val finalCache = File(targetDir, TOKENIZER_CACHE_FILE_NAME)

                if (!stagedModel.renameTo(finalModel)) stagedModel.copyTo(finalModel, overwrite = true)
                if (!stagedTokenizer.renameTo(finalTokenizer)) stagedTokenizer.copyTo(finalTokenizer, overwrite = true)
                if (tempCache.isFile) {
                    if (!tempCache.renameTo(finalCache)) tempCache.copyTo(finalCache, overwrite = true)
                }

                val resolved = resolveInstalledSource(appContext)
                    ?: error("Falha ao validar os arquivos do modelo Granite.")

                runCatching { stageDir.deleteRecursively() }

                _state.update {
                    it.copy(
                        isInstalled = true,
                        isBundledAssetPack = resolved is GraniteModelSource.BundledAssetPack,
                        isDownloading = false,
                        progressFraction = 1f,
                        partialDownloadedBytes = 0L,
                        requiresMeteredConfirmation = false,
                        statusMessage = "Indexando acervo bíblico no Granite 311M…",
                        errorMessage = null
                    )
                }
                Result.success(resolved)
            } catch (ce: CancellationException) {
                val savedBytes = computeStagedBytes(stageDir)
                val frac = if (savedBytes > 0L) {
                    (savedBytes.toFloat() / TOTAL_ESTIMATED_BYTES.toFloat()).coerceIn(0.01f, 0.90f)
                } else {
                    0f
                }
                val mbDone = ((savedBytes + 500_000L) / 1_000_000L).toInt()
                _state.update {
                    it.copy(
                        isDownloading = false,
                        partialDownloadedBytes = savedBytes,
                        progressFraction = frac,
                        statusMessage = if (savedBytes > 0L) "Download pausado ($mbDone MB salvos)." else null,
                        errorMessage = null
                    )
                }
                throw ce
            } catch (e: Exception) {
                // Preserva arquivos .part no stagingDir para permitir retomada exatamente de onde parou
                val savedBytes = computeStagedBytes(stageDir)
                val frac = if (savedBytes > 0L) {
                    (savedBytes.toFloat() / TOTAL_ESTIMATED_BYTES.toFloat()).coerceIn(0.01f, 0.90f)
                } else {
                    0f
                }
                val mbDone = ((savedBytes + 500_000L) / 1_000_000L).toInt()
                val message = e.localizedMessage?.take(140) ?: "Verifique sua conexão e tente novamente."
                _state.update {
                    it.copy(
                        isInstalled = false,
                        isBundledAssetPack = false,
                        isDownloading = false,
                        partialDownloadedBytes = savedBytes,
                        progressFraction = frac,
                        statusMessage = if (savedBytes > 0L) "$mbDone MB salvos — toque para retomar." else null,
                        errorMessage = "Não foi possível concluir o download do Granite 311M: $message"
                    )
                }
                Result.failure(e)
            }
        }
    }

    suspend fun uninstall(context: Context) = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching { modelRootDir(context).deleteRecursively() }
            runCatching { stagingDir(context).deleteRecursively() }
            val stillBundled = hasBundledAssetPack(context)
            _state.update {
                GraniteModelDownloadState(
                    isInstalled = stillBundled,
                    isBundledAssetPack = stillBundled,
                    isDownloading = false,
                    progressFraction = 0f,
                    partialDownloadedBytes = 0L,
                    requiresMeteredConfirmation = false,
                    statusMessage = if (stillBundled) {
                        "$MODEL_DISPLAY_NAME incluído no pacote do app."
                    } else {
                        "Modelo Granite 311M removido."
                    },
                    errorMessage = null
                )
            }
        }
    }

    fun markIndexReady(ready: Boolean, message: String? = null) {
        _state.update {
            it.copy(
                isInstalled = ready || it.isInstalled,
                statusMessage = message ?: if (ready) "$MODEL_DISPLAY_NAME ativo offline." else it.statusMessage
            )
        }
    }

    private suspend fun downloadToFileResumable(
        urlStr: String,
        completedFile: File,
        maxBytes: Long,
        minBytes: Long,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ) {
        if (completedFile.isFile && completedFile.length() in minBytes..maxBytes) {
            onProgress(completedFile.length(), completedFile.length())
            return
        }
        val partFile = File(completedFile.parentFile, "${completedFile.name}$PART_SUFFIX")
        if (partFile.isFile && partFile.length() > maxBytes) {
            partFile.delete()
        }

        for (attempt in 0..1) {
            val existingOffset = if (partFile.isFile) partFile.length() else 0L
            if (existingOffset > 0L) {
                onProgress(existingOffset, -1L)
            }

            var currentUrl = urlStr
            var redirects = 0
            var conn: HttpURLConnection? = null
            var retryClean = false
            try {
                while (redirects < 6) {
                    coroutineContext.ensureActive()
                    val next = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = 20_000
                        readTimeout = 35_000
                        requestMethod = "GET"
                        setRequestProperty("User-Agent", "EmetBibleApp/Android")
                        if (existingOffset > 0L) {
                            setRequestProperty("Range", "bytes=$existingOffset-")
                        }
                    }
                    val code = next.responseCode
                    if (code in listOf(
                            HttpURLConnection.HTTP_MOVED_PERM,
                            HttpURLConnection.HTTP_MOVED_TEMP,
                            HttpURLConnection.HTTP_SEE_OTHER,
                            307,
                            308
                        )
                    ) {
                        val location = next.getHeaderField("Location")
                            ?: error("Redirecionamento inválido ao baixar o modelo.")
                        next.disconnect()
                        currentUrl = URL(URL(currentUrl), location).toString()
                        redirects++
                        continue
                    }
                    if (code !in 200..299 && code != 416) {
                        next.disconnect()
                        error("Servidor respondeu HTTP $code.")
                    }
                    conn = next
                    break
                }

                val activeConn = conn ?: error("Excesso de redirecionamentos ao baixar o modelo.")
                val code = activeConn.responseCode
                val contentRange = activeConn.getHeaderField("Content-Range")
                val contentLen = activeConn.contentLengthLong
                val (action, resolvedTotal) = decideResumeAction(
                    responseCode = code,
                    requestedOffset = existingOffset,
                    contentRangeHeader = contentRange,
                    contentLength = contentLen,
                    minExpectedBytes = minBytes
                )

                when (action) {
                    ResumeResponseAction.ALREADY_COMPLETE -> {
                        if (completedFile.exists()) completedFile.delete()
                        if (!partFile.renameTo(completedFile)) {
                            partFile.copyTo(completedFile, overwrite = true)
                            partFile.delete()
                        }
                        onProgress(completedFile.length(), resolvedTotal ?: completedFile.length())
                        return
                    }
                    ResumeResponseAction.RESET_AND_RETRY -> {
                        partFile.delete()
                        if (attempt == 0) {
                            retryClean = true
                        } else {
                            error("Servidor rejeitou a faixa parcial (HTTP $code).")
                        }
                    }
                    ResumeResponseAction.APPEND_FROM_OFFSET,
                    ResumeResponseAction.RESTART_OVERWRITE -> {
                        val append = action == ResumeResponseAction.APPEND_FROM_OFFSET
                        var downloaded = if (append) existingOffset else 0L
                        val knownTotal = resolvedTotal ?: -1L
                        var lastReported = downloaded
                        val buffer = ByteArray(64 * 1024)

                        activeConn.inputStream.use { input ->
                            FileOutputStream(partFile, append).use { output ->
                                while (true) {
                                    coroutineContext.ensureActive()
                                    val read = input.read(buffer)
                                    if (read < 0) break
                                    output.write(buffer, 0, read)
                                    downloaded += read
                                    if (downloaded > maxBytes) {
                                        error("Arquivo excede o limite de segurança.")
                                    }
                                    if (downloaded - lastReported >= 512 * 1024 || read == 0) {
                                        onProgress(downloaded, knownTotal)
                                        lastReported = downloaded
                                    }
                                }
                            }
                        }

                        onProgress(downloaded, knownTotal)
                        check(downloaded >= minBytes) {
                            "Download interrompido ou incompleto ($downloaded bytes salvos para retomar)."
                        }
                        if (knownTotal > 0L) {
                            check(downloaded == knownTotal) {
                                "Download parcial ($downloaded de $knownTotal bytes salvos para retomar)."
                            }
                        }

                        if (completedFile.exists()) completedFile.delete()
                        if (!partFile.renameTo(completedFile)) {
                            partFile.copyTo(completedFile, overwrite = true)
                            partFile.delete()
                        }
                        return
                    }
                }
            } finally {
                runCatching { conn?.disconnect() }
            }

            if (!retryClean) break
        }
    }
}

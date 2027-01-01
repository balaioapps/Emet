package com.example.domain

import android.content.Context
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

data class GraniteModelFiles(
    val modelFile: File,
    val tokenizerFile: File,
    val tokenizerCacheFile: File
)

data class GraniteModelDownloadState(
    val isInstalled: Boolean = false,
    val isDownloading: Boolean = false,
    val progressFraction: Float = 0f,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * Gerencia o download opcional em 1 clique do modelo semântico neural multilíngue
 * `litert-community/granite-embedding-311m-multilingual-r2` (IBM Granite 311M INT8, Apache 2.0).
 * Totalmente público/aberto no Hugging Face — zero chave de API, zero token e zero login.
 * Após baixado, roda 100% offline dentro de `filesDir/ml_granite_311m_r2/`.
 */
object GraniteModelManager {

    const val MODEL_DISPLAY_NAME = "Granite 311M Neural (PT-BR)"
    const val ESTIMATED_SIZE_MB = 368 // ~336 MB (.tflite) + ~32 MB (tokenizer.json)
    const val MODEL_URL =
        "https://huggingface.co/litert-community/granite-embedding-311m-multilingual-r2/resolve/main/granite-embedding-311m-r2_wi8fc.tflite"
    const val TOKENIZER_URL =
        "https://huggingface.co/litert-community/granite-embedding-311m-multilingual-r2/resolve/main/tokenizer.json"

    private const val DIR_NAME = "ml_granite_311m_r2"
    private const val MODEL_FILE_NAME = "granite-embedding-311m-r2_wi8fc.tflite"
    private const val TOKENIZER_FILE_NAME = "tokenizer.json"
    private const val TOKENIZER_CACHE_FILE_NAME = "tokenizer.bin"
    private const val MIN_MODEL_BYTES = 200_000_000L
    private const val MIN_TOKENIZER_BYTES = 10_000_000L
    private const val MAX_MODEL_BYTES = 450_000_000L
    private const val MAX_TOKENIZER_BYTES = 80_000_000L

    private val mutex = Mutex()
    private val _state = MutableStateFlow(GraniteModelDownloadState())
    val state: StateFlow<GraniteModelDownloadState> = _state.asStateFlow()

    fun modelRootDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME)

    fun indexCacheFile(context: Context): File =
        File(modelRootDir(context), "granite_index_v1.bin")

    fun resolveInstalledFiles(context: Context): GraniteModelFiles? {
        val dir = modelRootDir(context)
        if (!dir.isDirectory) return null
        val modelFile = File(dir, MODEL_FILE_NAME)
            .takeIf { it.isFile && it.length() >= MIN_MODEL_BYTES }
            ?: return null
        val tokenizerFile = File(dir, TOKENIZER_FILE_NAME)
            .takeIf { it.isFile && it.length() >= MIN_TOKENIZER_BYTES }
            ?: return null
        val cacheFile = File(dir, TOKENIZER_CACHE_FILE_NAME)
        return GraniteModelFiles(
            modelFile = modelFile,
            tokenizerFile = tokenizerFile,
            tokenizerCacheFile = cacheFile
        )
    }

    fun refreshState(context: Context) {
        val installed = resolveInstalledFiles(context) != null
        _state.update {
            it.copy(
                isInstalled = installed,
                statusMessage = if (installed && !it.isDownloading) {
                    "$MODEL_DISPLAY_NAME instalado e pronto offline."
                } else {
                    it.statusMessage
                }
            )
        }
    }

    suspend fun downloadAndInstall(context: Context): Result<GraniteModelFiles> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        mutex.withLock {
            resolveInstalledFiles(appContext)?.let { existing ->
                _state.update {
                    it.copy(
                        isInstalled = true,
                        isDownloading = false,
                        progressFraction = 1f,
                        statusMessage = "$MODEL_DISPLAY_NAME já instalado.",
                        errorMessage = null
                    )
                }
                return@withContext Result.success(existing)
            }

            val targetDir = modelRootDir(appContext).apply { mkdirs() }
            val stagingDir = File(appContext.cacheDir, "granite_staging_${System.currentTimeMillis()}").apply { mkdirs() }
            val tempTokenizer = File(stagingDir, TOKENIZER_FILE_NAME)
            val tempModel = File(stagingDir, MODEL_FILE_NAME)

            _state.update {
                it.copy(
                    isDownloading = true,
                    progressFraction = 0.01f,
                    statusMessage = "Conectando para baixar Granite 311M (~${ESTIMATED_SIZE_MB} MB)…",
                    errorMessage = null
                )
            }

            try {
                // 1) Baixa tokenizer.json (~32 MB)
                downloadToFile(
                    urlStr = TOKENIZER_URL,
                    targetFile = tempTokenizer,
                    maxBytes = MAX_TOKENIZER_BYTES,
                    minBytes = MIN_TOKENIZER_BYTES
                ) { downloaded, total ->
                    val frac = if (total > 0L) (downloaded.toFloat() / total.toFloat()) * 0.09f else 0.05f
                    val mb = downloaded / (1024f * 1024f)
                    _state.update {
                        it.copy(
                            progressFraction = frac.coerceIn(0.01f, 0.09f),
                            statusMessage = String.format("Baixando vocabulário multilíngue (%.1f / 32 MB)…", mb)
                        )
                    }
                }
                coroutineContext.ensureActive()

                // 2) Baixa modelo LiteRT INT8 (~336 MB)
                downloadToFile(
                    urlStr = MODEL_URL,
                    targetFile = tempModel,
                    maxBytes = MAX_MODEL_BYTES,
                    minBytes = MIN_MODEL_BYTES
                ) { downloaded, total ->
                    val frac = if (total > 0L) 0.10f + (downloaded.toFloat() / total.toFloat()) * 0.80f else 0.45f
                    val mb = downloaded / (1024f * 1024f)
                    val totalMb = if (total > 0L) total / (1024f * 1024f) else 321f
                    _state.update {
                        it.copy(
                            progressFraction = frac.coerceIn(0.10f, 0.90f),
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
                val tempCache = File(stagingDir, TOKENIZER_CACHE_FILE_NAME)
                val compiled = HuggingFaceBpeTokenizer.loadFromJsonFile(tempTokenizer)
                compiled.saveBinaryCache(tempCache)
                coroutineContext.ensureActive()

                targetDir.deleteRecursively()
                targetDir.mkdirs()
                val finalModel = File(targetDir, MODEL_FILE_NAME)
                val finalTokenizer = File(targetDir, TOKENIZER_FILE_NAME)
                val finalCache = File(targetDir, TOKENIZER_CACHE_FILE_NAME)

                if (!tempModel.renameTo(finalModel)) tempModel.copyTo(finalModel, overwrite = true)
                if (!tempTokenizer.renameTo(finalTokenizer)) tempTokenizer.copyTo(finalTokenizer, overwrite = true)
                if (tempCache.isFile) {
                    if (!tempCache.renameTo(finalCache)) tempCache.copyTo(finalCache, overwrite = true)
                }

                val resolved = resolveInstalledFiles(appContext)
                    ?: error("Falha ao validar os arquivos do modelo Granite.")

                _state.update {
                    it.copy(
                        isInstalled = true,
                        isDownloading = false,
                        progressFraction = 1f,
                        statusMessage = "Indexando acervo bíblico no Granite 311M…",
                        errorMessage = null
                    )
                }
                Result.success(resolved)
            } catch (e: Exception) {
                runCatching { targetDir.deleteRecursively() }
                val message = e.localizedMessage?.take(140) ?: "Verifique sua conexão e tente novamente."
                _state.update {
                    it.copy(
                        isInstalled = false,
                        isDownloading = false,
                        progressFraction = 0f,
                        statusMessage = null,
                        errorMessage = "Não foi possível baixar o Granite 311M: $message"
                    )
                }
                Result.failure(e)
            } finally {
                runCatching { stagingDir.deleteRecursively() }
            }
        }
    }

    suspend fun uninstall(context: Context) = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching { modelRootDir(context).deleteRecursively() }
            _state.update {
                GraniteModelDownloadState(
                    isInstalled = false,
                    isDownloading = false,
                    progressFraction = 0f,
                    statusMessage = "Modelo Granite 311M removido.",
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

    private suspend fun downloadToFile(
        urlStr: String,
        targetFile: File,
        maxBytes: Long,
        minBytes: Long,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ) {
        var currentUrl = urlStr
        var redirects = 0
        var conn: HttpURLConnection? = null
        try {
            while (redirects < 6) {
                val next = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 20_000
                    readTimeout = 35_000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "EmetBibleApp/Android")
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
                if (code !in 200..299) {
                    next.disconnect()
                    error("Servidor respondeu HTTP $code.")
                }
                conn = next
                break
            }
            val activeConn = conn ?: error("Excesso de redirecionamentos ao baixar o modelo.")
            val totalLength = activeConn.contentLengthLong
            var downloaded = 0L
            var lastReported = 0L
            val buffer = ByteArray(64 * 1024)

            activeConn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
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
                            onProgress(downloaded, totalLength)
                            lastReported = downloaded
                        }
                    }
                }
            }
            onProgress(downloaded, totalLength)
            check(downloaded >= minBytes) { "Download interrompido ou incompleto ($downloaded bytes)." }
        } finally {
            runCatching { conn?.disconnect() }
        }
    }
}

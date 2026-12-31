package com.example.domain

import android.content.Context
import android.net.Uri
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

data class GemmaModelFiles(
    val modelFile: File,
    val tokenizerFile: File
)

data class GemmaModelDownloadState(
    val isInstalled: Boolean = false,
    val isDownloading: Boolean = false,
    val progressFraction: Float = 0f,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * Gerencia o modelo opcional `litert-community/embeddinggemma-300m` (INT4/INT8 mixed-precision, ~179 MB).
 * Como o repositório oficial do Google no Hugging Face exige aceitar os termos do Gemma,
 * este gerenciador suporta tanto:
 *  1) Download autenticado com o token pessoal do usuário (enviado apenas em memória via HTTPS, nunca salvo ou logado).
 *  2) Importação local via Android Document Picker (`OpenDocument`, sem permissões amplas de armazenamento).
 */
object EmbeddingGemmaModelManager {

    const val MODEL_DISPLAY_NAME = "EmbeddingGemma-300M (PT-BR)"
    const val ESTIMATED_SIZE_MB = 179
    const val MODEL_FILE_NAME = "embeddinggemma-300M_seq256_mixed-precision.tflite"
    const val TOKENIZER_FILE_NAME = "sentencepiece.model"

    const val MODEL_DOWNLOAD_URL =
        "https://huggingface.co/litert-community/embeddinggemma-300m/resolve/main/$MODEL_FILE_NAME"
    const val TOKENIZER_DOWNLOAD_URL =
        "https://huggingface.co/litert-community/embeddinggemma-300m/resolve/main/$TOKENIZER_FILE_NAME"

    private const val DIR_NAME = "ml_embeddinggemma_300m"
    private const val MIN_MODEL_BYTES = 50_000_000L
    private const val MIN_TOKENIZER_BYTES = 500_000L
    private const val MAX_MODEL_BYTES = 450_000_000L
    private const val MAX_TOKENIZER_BYTES = 30_000_000L

    private val mutex = Mutex()
    private val _state = MutableStateFlow(GemmaModelDownloadState())
    val state: StateFlow<GemmaModelDownloadState> = _state.asStateFlow()

    fun modelRootDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME)

    fun indexCacheFile(context: Context): File =
        File(modelRootDir(context), "gemma_index_v1.bin")

    fun resolveInstalledFiles(context: Context): GemmaModelFiles? {
        val dir = modelRootDir(context)
        if (!dir.isDirectory) return null
        val modelFile = File(dir, MODEL_FILE_NAME)
            .takeIf { it.isFile && it.length() >= MIN_MODEL_BYTES }
            ?: return null
        val tokenizerFile = File(dir, TOKENIZER_FILE_NAME)
            .takeIf { it.isFile && it.length() >= MIN_TOKENIZER_BYTES }
            ?: return null
        return GemmaModelFiles(modelFile = modelFile, tokenizerFile = tokenizerFile)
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

    suspend fun downloadWithToken(context: Context, hfToken: String): Result<GemmaModelFiles> =
        withContext(Dispatchers.IO) {
            val cleanToken = hfToken.trim()
            if (cleanToken.isEmpty()) {
                val msg = "Informe seu token de leitura do Hugging Face ou importe os arquivos locais."
                _state.update { it.copy(errorMessage = msg) }
                return@withContext Result.failure(IllegalArgumentException(msg))
            }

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

                val targetDir = modelRootDir(appContext)
                val stagingDir = File(appContext.cacheDir, "gemma_staging_${System.currentTimeMillis()}").apply { mkdirs() }
                val stagedModel = File(stagingDir, MODEL_FILE_NAME)
                val stagedTok = File(stagingDir, TOKENIZER_FILE_NAME)

                _state.update {
                    it.copy(
                        isDownloading = true,
                        progressFraction = 0.02f,
                        statusMessage = "Conectando ao Hugging Face (~${ESTIMATED_SIZE_MB} MB)…",
                        errorMessage = null
                    )
                }

                try {
                    // 1) Download sentencepiece.model (~4.7 MB)
                    downloadAuthenticatedFile(
                        urlStr = TOKENIZER_DOWNLOAD_URL,
                        bearerToken = cleanToken,
                        targetFile = stagedTok,
                        minBytes = MIN_TOKENIZER_BYTES,
                        maxBytes = MAX_TOKENIZER_BYTES
                    ) { downloaded, total ->
                        val frac = if (total > 0L) (downloaded.toFloat() / total.toFloat()) * 0.06f else 0.03f
                        _state.update {
                            it.copy(
                                progressFraction = frac.coerceIn(0.02f, 0.06f),
                                statusMessage = "Baixando tokenizador sentencepiece.model…"
                            )
                        }
                    }
                    coroutineContext.ensureActive()

                    // 2) Download embeddinggemma-300M_seq256_mixed-precision.tflite (~179 MB)
                    downloadAuthenticatedFile(
                        urlStr = MODEL_DOWNLOAD_URL,
                        bearerToken = cleanToken,
                        targetFile = stagedModel,
                        minBytes = MIN_MODEL_BYTES,
                        maxBytes = MAX_MODEL_BYTES
                    ) { downloaded, total ->
                        val frac = if (total > 0L) 0.06f + (downloaded.toFloat() / total.toFloat()) * 0.90f else 0.45f
                        val mb = downloaded / (1024f * 1024f)
                        val totalMb = if (total > 0L) total / (1024f * 1024f) else ESTIMATED_SIZE_MB.toFloat()
                        _state.update {
                            it.copy(
                                progressFraction = frac.coerceIn(0.06f, 0.96f),
                                statusMessage = String.format("Baixando EmbeddingGemma (%.1f / %.0f MB)…", mb, totalMb)
                            )
                        }
                    }
                    coroutineContext.ensureActive()

                    val resolved = installFromStaging(appContext, targetDir, stagedModel, stagedTok)
                    _state.update {
                        it.copy(
                            isInstalled = true,
                            isDownloading = false,
                            progressFraction = 1f,
                            statusMessage = "Indexando acervo bíblico no EmbeddingGemma…",
                            errorMessage = null
                        )
                    }
                    Result.success(resolved)
                } catch (e: Exception) {
                    val userMsg = e.localizedMessage?.take(180) ?: "Falha ao baixar o EmbeddingGemma."
                    _state.update {
                        it.copy(
                            isInstalled = resolveInstalledFiles(appContext) != null,
                            isDownloading = false,
                            progressFraction = 0f,
                            statusMessage = null,
                            errorMessage = userMsg
                        )
                    }
                    Result.failure(e)
                } finally {
                    runCatching { stagingDir.deleteRecursively() }
                }
            }
        }

    suspend fun importLocalFiles(
        context: Context,
        modelUri: Uri,
        tokenizerUri: Uri
    ): Result<GemmaModelFiles> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        mutex.withLock {
            val targetDir = modelRootDir(appContext)
            val stagingDir = File(appContext.cacheDir, "gemma_import_${System.currentTimeMillis()}").apply { mkdirs() }
            val stagedModel = File(stagingDir, MODEL_FILE_NAME)
            val stagedTok = File(stagingDir, TOKENIZER_FILE_NAME)

            _state.update {
                it.copy(
                    isDownloading = true,
                    progressFraction = 0.08f,
                    statusMessage = "Copiando arquivos do EmbeddingGemma…",
                    errorMessage = null
                )
            }

            try {
                copyUriToFile(appContext, tokenizerUri, stagedTok, MAX_TOKENIZER_BYTES)
                check(stagedTok.length() >= MIN_TOKENIZER_BYTES) {
                    "O arquivo de tokenizador selecionado parece inválido (muito pequeno)."
                }
                _state.update {
                    it.copy(
                        progressFraction = 0.25f,
                        statusMessage = "Copiando modelo .tflite (~${ESTIMATED_SIZE_MB} MB)…"
                    )
                }

                copyUriToFile(appContext, modelUri, stagedModel, MAX_MODEL_BYTES)
                check(stagedModel.length() >= MIN_MODEL_BYTES) {
                    "O arquivo .tflite selecionado parece incompleto ou incorreto (mínimo 50 MB)."
                }

                // Validate tokenizer parses cleanly before finalizing install
                runCatching { SentencePieceTokenizer.loadFromFile(stagedTok) }
                    .getOrElse { error("Arquivo sentencepiece.model inválido ou incompatível.") }

                val resolved = installFromStaging(appContext, targetDir, stagedModel, stagedTok)
                _state.update {
                    it.copy(
                        isInstalled = true,
                        isDownloading = false,
                        progressFraction = 1f,
                        statusMessage = "Indexando acervo bíblico no EmbeddingGemma…",
                        errorMessage = null
                    )
                }
                Result.success(resolved)
            } catch (e: Exception) {
                val userMsg = e.localizedMessage?.take(180) ?: "Não foi possível importar os arquivos."
                _state.update {
                    it.copy(
                        isInstalled = resolveInstalledFiles(appContext) != null,
                        isDownloading = false,
                        progressFraction = 0f,
                        statusMessage = null,
                        errorMessage = userMsg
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
                GemmaModelDownloadState(
                    isInstalled = false,
                    isDownloading = false,
                    progressFraction = 0f,
                    statusMessage = "EmbeddingGemma removido.",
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

    private fun installFromStaging(
        context: Context,
        targetDir: File,
        stagedModel: File,
        stagedTok: File
    ): GemmaModelFiles {
        targetDir.deleteRecursively()
        targetDir.mkdirs()
        stagedModel.copyTo(File(targetDir, MODEL_FILE_NAME), overwrite = true)
        stagedTok.copyTo(File(targetDir, TOKENIZER_FILE_NAME), overwrite = true)
        return resolveInstalledFiles(context)
            ?: error("Falha ao validar os arquivos do EmbeddingGemma instalados.")
    }

    private suspend fun copyUriToFile(
        context: Context,
        uri: Uri,
        dest: File,
        maxBytes: Long
    ) {
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Não foi possível abrir o arquivo selecionado.")
        input.use { stream ->
            FileOutputStream(dest).use { out ->
                val buf = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    coroutineContext.ensureActive()
                    val r = stream.read(buf)
                    if (r < 0) break
                    out.write(buf, 0, r)
                    total += r
                    if (total > maxBytes) {
                        error("Arquivo excede o limite de segurança.")
                    }
                }
            }
        }
    }

    private suspend fun downloadAuthenticatedFile(
        urlStr: String,
        bearerToken: String,
        targetFile: File,
        minBytes: Long,
        maxBytes: Long,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ) {
        var currentUrl = urlStr
        val initialHost = URL(urlStr).host
        var redirects = 0
        var conn: HttpURLConnection? = null
        try {
            while (redirects < 6) {
                val parsed = URL(currentUrl)
                val next = (parsed.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 20_000
                    readTimeout = 45_000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "EmetBibleApp/Android")
                    // Security: only attach Hugging Face token to the original HF host, never cross-host redirects
                    if (parsed.host.equals(initialHost, ignoreCase = true)) {
                        setRequestProperty("Authorization", "Bearer $bearerToken")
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
                    currentUrl = URL(parsed, location).toString()
                    redirects++
                    continue
                }
                if (code == HttpURLConnection.HTTP_UNAUTHORIZED || code == HttpURLConnection.HTTP_FORBIDDEN) {
                    next.disconnect()
                    error("Acesso negado (HTTP $code). Aceite os termos do Gemma em huggingface.co/litert-community/embeddinggemma-300m e confira seu token de leitura.")
                }
                if (code !in 200..299) {
                    next.disconnect()
                    error("Servidor respondeu HTTP $code ao baixar o EmbeddingGemma.")
                }
                conn = next
                break
            }
            val activeConn = conn ?: error("Excesso de redirecionamentos ao baixar o EmbeddingGemma.")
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
                        if (downloaded - lastReported >= 512 * 1024) {
                            onProgress(downloaded, totalLength)
                            lastReported = downloaded
                        }
                    }
                }
            }
            onProgress(downloaded, totalLength)
            check(downloaded >= minBytes) { "Download interrompido ou arquivo incompleto." }
        } finally {
            runCatching { conn?.disconnect() }
        }
    }
}

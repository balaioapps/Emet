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
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

data class E5ModelFiles(
    val modelFile: File,
    val vocabFile: File
)

data class E5ModelDownloadState(
    val isInstalled: Boolean = false,
    val isDownloading: Boolean = false,
    val progressFraction: Float = 0f,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * Gerencia o download opcional sob demanda do modelo semântico neural multilíngue
 * `intfloat/multilingual-e5-small` (LiteRT INT8, ~117 MB, licença MIT).
 * Após baixado, roda 100% offline dentro de `filesDir/ml_e5_small_int8/`.
 */
object E5SemanticModelManager {

    const val MODEL_DISPLAY_NAME = "E5-Small Neural (PT-BR)"
    const val ESTIMATED_SIZE_MB = 117
    const val ARCHIVE_URL =
        "https://huggingface.co/BrNcO/wwt-multilingual-e5-small-int8/resolve/main/e5-small-int8.tar.bz2"

    private const val DIR_NAME = "ml_e5_small_int8"
    private const val MODEL_FILE_NAME = "model.tflite"
    private const val VOCAB_FILE_NAME = "vocab.tsv"
    private const val MIN_MODEL_BYTES = 50_000_000L
    private const val MIN_VOCAB_BYTES = 500_000L
    private const val MAX_ARCHIVE_BYTES = 260_000_000L

    private val mutex = Mutex()
    private val _state = MutableStateFlow(E5ModelDownloadState())
    val state: StateFlow<E5ModelDownloadState> = _state.asStateFlow()

    fun modelRootDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME)

    fun indexCacheFile(context: Context): File =
        File(modelRootDir(context), "e5_index_v1.bin")

    fun resolveInstalledFiles(context: Context): E5ModelFiles? {
        val dir = modelRootDir(context)
        if (!dir.isDirectory) return null
        val modelFile = File(dir, MODEL_FILE_NAME)
            .takeIf { it.isFile && it.length() >= MIN_MODEL_BYTES }
            ?: return null
        val vocabFile = File(dir, VOCAB_FILE_NAME)
            .takeIf { it.isFile && it.length() >= MIN_VOCAB_BYTES }
            ?: return null
        return E5ModelFiles(modelFile = modelFile, vocabFile = vocabFile)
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

    suspend fun downloadAndInstall(context: Context): Result<E5ModelFiles> = withContext(Dispatchers.IO) {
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
            val tempArchive = File(appContext.cacheDir, "e5-small-int8.tar.bz2.part")
            val stagingDir = File(appContext.cacheDir, "e5_staging_${System.currentTimeMillis()}").apply { mkdirs() }

            _state.update {
                it.copy(
                    isDownloading = true,
                    progressFraction = 0.02f,
                    statusMessage = "Conectando ao servidor do modelo (~${ESTIMATED_SIZE_MB} MB)…",
                    errorMessage = null
                )
            }

            try {
                downloadToFile(ARCHIVE_URL, tempArchive) { downloaded, total ->
                    val frac = if (total > 0L) (downloaded.toFloat() / total.toFloat()) * 0.78f else 0.30f
                    val mb = downloaded / (1024f * 1024f)
                    val totalMb = if (total > 0L) total / (1024f * 1024f) else ESTIMATED_SIZE_MB.toFloat()
                    _state.update {
                        it.copy(
                            progressFraction = frac.coerceIn(0.02f, 0.78f),
                            statusMessage = String.format("Baixando modelo neural (%.1f / %.0f MB)…", mb, totalMb)
                        )
                    }
                }
                coroutineContext.ensureActive()

                _state.update {
                    it.copy(
                        progressFraction = 0.82f,
                        statusMessage = "Extraindo modelo e vocabulário PT-BR…"
                    )
                }
                extractModelArchive(tempArchive, stagingDir)
                coroutineContext.ensureActive()

                val stagedModel = findFileRecursively(stagingDir, MODEL_FILE_NAME)
                    ?: error("Arquivo model.tflite não encontrado no pacote.")
                val stagedVocab = findFileRecursively(stagingDir, VOCAB_FILE_NAME)
                    ?: error("Arquivo vocab.tsv não encontrado no pacote.")

                check(stagedModel.length() >= MIN_MODEL_BYTES) {
                    "Modelo extraído parece incompleto."
                }
                check(stagedVocab.length() >= MIN_VOCAB_BYTES) {
                    "Vocabulário extraído parece incompleto."
                }

                // Atomic-style move into targetDir
                targetDir.deleteRecursively()
                targetDir.mkdirs()
                val finalModel = File(targetDir, MODEL_FILE_NAME)
                val finalVocab = File(targetDir, VOCAB_FILE_NAME)
                stagedModel.copyTo(finalModel, overwrite = true)
                stagedVocab.copyTo(finalVocab, overwrite = true)

                val resolved = resolveInstalledFiles(appContext)
                    ?: error("Falha ao validar os arquivos do modelo.")

                _state.update {
                    it.copy(
                        isInstalled = true,
                        isDownloading = false,
                        progressFraction = 1f,
                        statusMessage = "Indexando acervo bíblico no E5-Small…",
                        errorMessage = null
                    )
                }
                Result.success(resolved)
            } catch (e: Exception) {
                runCatching { targetDir.deleteRecursively() }
                val message = e.localizedMessage?.take(120) ?: "Verifique sua conexão e tente novamente."
                _state.update {
                    it.copy(
                        isInstalled = false,
                        isDownloading = false,
                        progressFraction = 0f,
                        statusMessage = null,
                        errorMessage = "Não foi possível baixar o modelo: $message"
                    )
                }
                Result.failure(e)
            } finally {
                runCatching { tempArchive.delete() }
                runCatching { stagingDir.deleteRecursively() }
            }
        }
    }

    suspend fun uninstall(context: Context) = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching { modelRootDir(context).deleteRecursively() }
            _state.update {
                E5ModelDownloadState(
                    isInstalled = false,
                    isDownloading = false,
                    progressFraction = 0f,
                    statusMessage = "Modelo neural removido. Modo leve local ativo.",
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
                    readTimeout = 30_000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "EmetBibleApp/Android")
                }
                val code = next.responseCode
                if (code in listOf(HttpURLConnection.HTTP_MOVED_PERM, HttpURLConnection.HTTP_MOVED_TEMP, HttpURLConnection.HTTP_SEE_OTHER, 307, 308)) {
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
            val buffer = ByteArray(32 * 1024)

            activeConn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (downloaded > MAX_ARCHIVE_BYTES) {
                            error("Pacote excede o limite de segurança.")
                        }
                        if (downloaded - lastReported >= 256 * 1024 || read == 0) {
                            onProgress(downloaded, totalLength)
                            lastReported = downloaded
                        }
                    }
                }
            }
            onProgress(downloaded, totalLength)
            check(downloaded > MIN_MODEL_BYTES / 2) { "Download interrompido ou incompleto." }
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    private fun extractModelArchive(archiveFile: File, destDir: File) {
        val canonicalRoot = destDir.canonicalPath + File.separator
        BufferedInputStream(FileInputStream(archiveFile), 64 * 1024).use { bis ->
            BZip2CompressorInputStream(bis, true).use { bz2 ->
                TarArchiveInputStream(bz2).use { tar ->
                    var entry = tar.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val name = entry.name.substringAfterLast('/')
                            if (name == MODEL_FILE_NAME || name == VOCAB_FILE_NAME) {
                                val outFile = File(destDir, name)
                                check(outFile.canonicalPath.startsWith(canonicalRoot)) {
                                    "Caminho inválido no pacote do modelo."
                                }
                                FileOutputStream(outFile).use { fos ->
                                    tar.copyTo(fos, bufferSize = 32 * 1024)
                                }
                            }
                        }
                        entry = tar.nextEntry
                    }
                }
            }
        }
    }

    private fun findFileRecursively(dir: File, fileName: String): File? {
        val direct = File(dir, fileName)
        if (direct.isFile) return direct
        return dir.walkTopDown().firstOrNull { it.isFile && it.name == fileName }
    }
}

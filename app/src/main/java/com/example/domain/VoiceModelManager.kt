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

data class OwnVoiceProfile(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val estimatedSizeMb: Int,
    val archiveUrl: String,
    val onnxFileName: String,
    val huggingFaceBaseUrl: String,
    val isRecommended: Boolean = false
)

data class VoiceModelFiles(
    val profile: OwnVoiceProfile,
    val modelFile: File,
    val tokensFile: File,
    val espeakDataDir: File
)

data class VoiceDownloadState(
    val installedProfileIds: Set<String> = emptySet(),
    val downloadingProfileId: String? = null,
    val progressFraction: Float = 0f,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

object OwnVoiceCatalog {
    const val DEFAULT_PROFILE_ID = "vits-piper-pt_BR-faber-medium"
    const val ESPEAK_DATA_ARCHIVE_URL =
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/espeak-ng-data.tar.bz2"

    val profiles: List<OwnVoiceProfile> = listOf(
        OwnVoiceProfile(
            id = "vits-piper-pt_BR-faber-medium",
            displayName = "Voz Emet — Faber (Natural)",
            subtitle = "Timbre masculino calmo e equilibrado para leitura devocional",
            estimatedSizeMb = 62,
            archiveUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-pt_BR-faber-medium.tar.bz2",
            onnxFileName = "pt_BR-faber-medium.onnx",
            huggingFaceBaseUrl = "https://huggingface.co/csukuangfj/vits-piper-pt_BR-faber-medium/resolve/main",
            isRecommended = true
        ),
        OwnVoiceProfile(
            id = "vits-piper-pt_BR-cadu-medium",
            displayName = "Voz Emet — Cadu (Suave)",
            subtitle = "Narração contínua acolhedora com dicção clara em PT-BR",
            estimatedSizeMb = 62,
            archiveUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-pt_BR-cadu-medium.tar.bz2",
            onnxFileName = "pt_BR-cadu-medium.onnx",
            huggingFaceBaseUrl = "https://huggingface.co/csukuangfj/vits-piper-pt_BR-cadu-medium/resolve/main"
        ),
        OwnVoiceProfile(
            id = "vits-piper-pt_BR-edresson-low",
            displayName = "Voz Emet — Edresson (Rápida)",
            subtitle = "Síntese mais rápida em aparelhos simples com dicção PT-BR",
            estimatedSizeMb = 64,
            archiveUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-pt_BR-edresson-low.tar.bz2",
            onnxFileName = "pt_BR-edresson-low.onnx",
            huggingFaceBaseUrl = "https://huggingface.co/csukuangfj/vits-piper-pt_BR-edresson-low/resolve/main"
        )
    )

    fun findById(id: String): OwnVoiceProfile =
        profiles.firstOrNull { it.id == id } ?: profiles.first()
}

class VoiceModelManager(context: Context) {

    private val appContext = context.applicationContext
    private val voicesRootDir: File = File(appContext.filesDir, "voices").apply { mkdirs() }
    private val espeakDataDir: File = File(voicesRootDir, "espeak-ng-data")
    private val downloadMutex = Mutex()

    private val _state = MutableStateFlow(VoiceDownloadState())
    val state: StateFlow<VoiceDownloadState> = _state.asStateFlow()

    init {
        refreshInstalledState()
    }

    fun refreshInstalledState() {
        val installed = OwnVoiceCatalog.profiles
            .filter { resolveModelFiles(it.id) != null }
            .map { it.id }
            .toSet()
        _state.update { it.copy(installedProfileIds = installed) }
    }

    fun isProfileInstalled(profileId: String): Boolean = resolveModelFiles(profileId) != null

    fun resolveModelFiles(profileId: String): VoiceModelFiles? {
        val profile = OwnVoiceCatalog.findById(profileId)
        val profileDir = File(voicesRootDir, profile.id)
        if (!profileDir.exists()) return null

        val modelFile = File(profileDir, profile.onnxFileName).takeIf { it.isFile && it.length() > 1_000_000L }
            ?: profileDir.listFiles()?.firstOrNull {
                it.isFile && it.extension.equals("onnx", ignoreCase = true) && it.length() > 1_000_000L
            }
            ?: return null

        val tokensFile = File(profileDir, "tokens.txt").takeIf { it.isFile && it.length() > 20L }
            ?: return null

        if (!isEspeakDataReady()) return null
        return VoiceModelFiles(
            profile = profile,
            modelFile = modelFile,
            tokensFile = tokensFile,
            espeakDataDir = espeakDataDir
        )
    }

    private fun isEspeakDataReady(): Boolean {
        if (!espeakDataDir.isDirectory) return false
        val requiredTables = listOf("phontab", "phonindex", "phondata", "intonations", "pt_dict")
        val tablesReady = requiredTables.all { name ->
            val f = File(espeakDataDir, name)
            f.isFile && f.length() > 64L
        }
        if (!tablesReady) return false
        val ptBrLang = File(espeakDataDir, "lang/roa/pt-BR")
        val ptLang = File(espeakDataDir, "lang/roa/pt")
        return (ptBrLang.isFile && ptBrLang.length() > 10L) ||
            (ptLang.isFile && ptLang.length() > 10L)
    }

    suspend fun downloadProfile(profileId: String): Result<VoiceModelFiles> = withContext(Dispatchers.IO) {
        downloadMutex.withLock {
            val profile = OwnVoiceCatalog.findById(profileId)
            resolveModelFiles(profile.id)?.let { existing ->
                refreshInstalledState()
                _state.update {
                    it.copy(
                        downloadingProfileId = null,
                        progressFraction = 1f,
                        statusMessage = "${profile.displayName} pronta.",
                        errorMessage = null
                    )
                }
                return@withContext Result.success(existing)
            }

            val profileDir = File(voicesRootDir, profile.id).apply { mkdirs() }
            val tempArchive = File(voicesRootDir, "${profile.id}.tar.bz2.part")
            val espeakTempArchive = File(voicesRootDir, "espeak-ng-data.tar.bz2.part")

            _state.update {
                it.copy(
                    downloadingProfileId = profile.id,
                    progressFraction = 0.02f,
                    statusMessage = "Baixando ${profile.displayName}...",
                    errorMessage = null
                )
            }

            try {
                val hasModelAlready = (File(profileDir, profile.onnxFileName).let { it.isFile && it.length() > 1_000_000L } ||
                    profileDir.listFiles()?.any { it.isFile && it.extension.equals("onnx", true) && it.length() > 1_000_000L } == true) &&
                    File(profileDir, "tokens.txt").let { it.isFile && it.length() > 20L }

                val archiveResult = if (hasModelAlready) {
                    Result.success(Unit)
                } else {
                    runCatching {
                    downloadToFile(profile.archiveUrl, tempArchive) { downloaded, total ->
                        val frac = if (total > 0L) (downloaded.toFloat() / total.toFloat()) * 0.72f else 0.25f
                        val mb = downloaded / (1024f * 1024f)
                        _state.update {
                            it.copy(
                                progressFraction = frac.coerceIn(0.02f, 0.72f),
                                statusMessage = String.format("Baixando voz (%.1f MB)...", mb)
                            )
                        }
                    }
                    coroutineContext.ensureActive()
                    _state.update {
                        it.copy(
                            progressFraction = 0.78f,
                            statusMessage = "Extraindo modelo neural..."
                        )
                    }
                    extractTarBz2Voice(tempArchive, profileDir, espeakDataDir)
                    }
                }

                if (archiveResult.isFailure) {
                    // Fallback: baixa arquivos crus do espelho HuggingFace se o arquivo compactado falhar
                    tempArchive.delete()
                    _state.update {
                        it.copy(
                            progressFraction = 0.15f,
                            statusMessage = "Tentando espelho alternativo da voz..."
                        )
                    }
                    val onnxTarget = File(profileDir, profile.onnxFileName)
                    val tokensTarget = File(profileDir, "tokens.txt")
                    downloadToFile("${profile.huggingFaceBaseUrl}/${profile.onnxFileName}", onnxTarget) { downloaded, total ->
                        val frac = if (total > 0L) 0.15f + (downloaded.toFloat() / total.toFloat()) * 0.65f else 0.4f
                        val mb = downloaded / (1024f * 1024f)
                        _state.update {
                            it.copy(
                                progressFraction = frac.coerceIn(0.15f, 0.80f),
                                statusMessage = String.format("Baixando modelo (%.1f MB)...", mb)
                            )
                        }
                    }
                    downloadToFile("${profile.huggingFaceBaseUrl}/tokens.txt", tokensTarget) { _, _ -> }
                }

                if (!isEspeakDataReady()) {
                    espeakDataDir.deleteRecursively()
                    _state.update {
                        it.copy(
                            progressFraction = 0.88f,
                            statusMessage = "Baixando dicionário fonético PT-BR..."
                        )
                    }
                    downloadToFile(OwnVoiceCatalog.ESPEAK_DATA_ARCHIVE_URL, espeakTempArchive) { _, _ -> }
                    extractEspeakOnly(espeakTempArchive, espeakDataDir)
                }

                val resolved = resolveModelFiles(profile.id)
                    ?: error("Arquivos da voz ficaram incompletos após a extração.")

                refreshInstalledState()
                _state.update {
                    it.copy(
                        downloadingProfileId = null,
                        progressFraction = 1f,
                        statusMessage = "${profile.displayName} pronta para uso.",
                        errorMessage = null
                    )
                }
                Result.success(resolved)
            } catch (e: Exception) {
                profileDir.deleteRecursively()
                refreshInstalledState()
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Não foi possível baixar a voz própria. Verifique sua conexão."
                _state.update {
                    it.copy(
                        downloadingProfileId = null,
                        progressFraction = 0f,
                        statusMessage = null,
                        errorMessage = msg
                    )
                }
                Result.failure(e)
            } finally {
                tempArchive.delete()
                espeakTempArchive.delete()
            }
        }
    }

    suspend fun deleteProfile(profileId: String) = withContext(Dispatchers.IO) {
        downloadMutex.withLock {
            val profileDir = File(voicesRootDir, profileId)
            profileDir.deleteRecursively()
            refreshInstalledState()
            _state.update {
                it.copy(
                    statusMessage = "Pacote de voz removido do armazenamento.",
                    errorMessage = null
                )
            }
        }
    }

    private suspend fun downloadToFile(
        urlString: String,
        destination: File,
        onProgress: (Long, Long) -> Unit
    ) {
        destination.parentFile?.mkdirs()
        val maxVoiceArchiveBytes = 250L * 1024 * 1024
        var currentUrl = NetworkSecurityValidator.validateHttpsUrl(urlString)
        var redirects = 0
        var connection: HttpURLConnection

        while (true) {
            coroutineContext.ensureActive()
            connection = (currentUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "EmetBibleReader-Android/1.0")
            }
            val code = connection.responseCode
            if (code in 300..399) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank() || redirects >= 8) {
                    throw IllegalStateException("Redirecionamento inválido ao baixar voz ($code).")
                }
                currentUrl = NetworkSecurityValidator.resolveSafeRedirectUrl(currentUrl, location)
                redirects++
                continue
            }
            if (code !in 200..299) {
                connection.disconnect()
                throw IllegalStateException("Falha HTTP $code ao baixar pacote de voz.")
            }
            break
        }

        val totalLength = connection.contentLengthLong
        if (totalLength > maxVoiceArchiveBytes) {
            connection.disconnect()
            throw IllegalStateException("O pacote de voz excede o tamanho máximo permitido.")
        }
        try {
            BufferedInputStream(connection.inputStream, 32 * 1024).use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var totalRead = 0L
                    var lastReportAt = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalRead += read
                        if (totalRead > maxVoiceArchiveBytes) {
                            throw IllegalStateException("O pacote de voz excede o tamanho máximo permitido.")
                        }
                        output.write(buffer, 0, read)
                        val now = System.currentTimeMillis()
                        if (now - lastReportAt >= 120L) {
                            lastReportAt = now
                            onProgress(totalRead, totalLength)
                        }
                    }
                    output.flush()
                    onProgress(totalRead, totalLength)
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun extractTarBz2Voice(archive: File, profileDir: File, espeakRoot: File) {
        val canonicalProfile = profileDir.canonicalPath
        val canonicalEspeak = espeakRoot.canonicalPath
        espeakRoot.mkdirs()
        val deferredLinks = mutableListOf<Pair<File, String>>()

        BZip2CompressorInputStream(BufferedInputStream(FileInputStream(archive), 32 * 1024), true).use { bzIn ->
            TarArchiveInputStream(bzIn).use { tarIn ->
                var entry = tarIn.nextEntry
                val buffer = ByteArray(32 * 1024)
                while (entry != null) {
                    val normalized = entry.name.replace('\\', '/').trimStart('/')
                    val segments = normalized.split('/').filter { it.isNotBlank() && it != "." }
                    val fileName = segments.lastOrNull().orEmpty()
                    if (fileName.isNotEmpty() && !fileName.startsWith("._") && ".." !in segments) {
                        val espeakIdx = segments.indexOf("espeak-ng-data")
                        val targetFile = when {
                            espeakIdx >= 0 -> {
                                val rel = segments.drop(espeakIdx + 1).joinToString(File.separator)
                                if (rel.isBlank()) null else File(espeakRoot, rel)
                            }
                            fileName.endsWith(".onnx", ignoreCase = true) ||
                                fileName == "tokens.txt" ||
                                fileName.endsWith(".onnx.json", ignoreCase = true) -> {
                                File(profileDir, fileName)
                            }
                            else -> null
                        }
                        if (targetFile != null) {
                            val targetCanonical = targetFile.canonicalPath
                            val allowed = targetCanonical.startsWith(canonicalProfile + File.separator) ||
                                targetCanonical.startsWith(canonicalEspeak + File.separator)
                            if (allowed) {
                                when {
                                    entry.isFile -> {
                                        targetFile.parentFile?.mkdirs()
                                        FileOutputStream(targetFile).use { out ->
                                            while (true) {
                                                val read = tarIn.read(buffer)
                                                if (read == -1) break
                                                out.write(buffer, 0, read)
                                            }
                                        }
                                    }
                                    (entry.isSymbolicLink || entry.isLink) && !entry.linkName.isNullOrBlank() -> {
                                        deferredLinks.add(targetFile to entry.linkName)
                                    }
                                }
                            }
                        }
                    }
                    entry = tarIn.nextEntry
                }
            }
        }
        materializeDeferredLinks(deferredLinks, canonicalEspeak)
    }

    private fun extractEspeakOnly(archive: File, espeakRoot: File) {
        val canonicalEspeak = espeakRoot.canonicalPath
        espeakRoot.mkdirs()
        val deferredLinks = mutableListOf<Pair<File, String>>()

        BZip2CompressorInputStream(BufferedInputStream(FileInputStream(archive), 32 * 1024), true).use { bzIn ->
            TarArchiveInputStream(bzIn).use { tarIn ->
                var entry = tarIn.nextEntry
                val buffer = ByteArray(32 * 1024)
                while (entry != null) {
                    val segments = entry.name.replace('\\', '/').trimStart('/')
                        .split('/')
                        .filter { it.isNotBlank() && it != "." }
                    if (".." !in segments && segments.isNotEmpty()) {
                        val espeakIdx = segments.indexOf("espeak-ng-data")
                        val relSegments = if (espeakIdx >= 0) segments.drop(espeakIdx + 1) else segments
                        if (relSegments.isNotEmpty()) {
                            val targetFile = File(espeakRoot, relSegments.joinToString(File.separator))
                            if (targetFile.canonicalPath.startsWith(canonicalEspeak + File.separator)) {
                                when {
                                    entry.isFile -> {
                                        targetFile.parentFile?.mkdirs()
                                        FileOutputStream(targetFile).use { out ->
                                            while (true) {
                                                val read = tarIn.read(buffer)
                                                if (read == -1) break
                                                out.write(buffer, 0, read)
                                            }
                                        }
                                    }
                                    (entry.isSymbolicLink || entry.isLink) && !entry.linkName.isNullOrBlank() -> {
                                        deferredLinks.add(targetFile to entry.linkName)
                                    }
                                }
                            }
                        }
                    }
                    entry = tarIn.nextEntry
                }
            }
        }
        materializeDeferredLinks(deferredLinks, canonicalEspeak)
    }

    private fun materializeDeferredLinks(links: List<Pair<File, String>>, canonicalRoot: String) {
        for ((destFile, rawLinkTarget) in links) {
            runCatching {
                val cleaned = rawLinkTarget.replace('\\', '/')
                val sourceCandidate = File(destFile.parentFile, cleaned).canonicalFile
                if (sourceCandidate.isFile &&
                    sourceCandidate.canonicalPath.startsWith(canonicalRoot + File.separator)
                ) {
                    destFile.parentFile?.mkdirs()
                    sourceCandidate.copyTo(destFile, overwrite = true)
                }
            }
        }
    }
}

package com.example.domain

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.PlaybackParams
import android.os.SystemClock
import com.k2fsa.sherpa.onnx.GeneratedAudio
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

class OwnNeuralVoiceEngine {

    private val engineMutex = Mutex()
    private var offlineTts: OfflineTts? = null
    private var loadedModelPath: String? = null

    @Volatile
    private var activeTrack: AudioTrack? = null

    suspend fun ensureLoaded(files: VoiceModelFiles): Result<Unit> = withContext(Dispatchers.IO) {
        engineMutex.withLock {
            if (offlineTts != null && loadedModelPath == files.modelFile.absolutePath) {
                return@withContext Result.success(Unit)
            }
            releaseInternal()
            runCatching {
                require(files.modelFile.isFile && files.modelFile.length() > 1_000_000L) {
                    "Arquivo do modelo neural ausente ou incompleto."
                }
                require(files.tokensFile.isFile && files.tokensFile.length() > 20L) {
                    "Arquivo tokens.txt ausente."
                }
                require(files.espeakDataDir.isDirectory) {
                    "Dicionário fonético espeak-ng-data não encontrado."
                }
                require(File(files.espeakDataDir, "phontab").let { it.isFile && it.length() > 64L }) {
                    "Tabelas fonéticas (phontab) ausentes. Reinstale a voz."
                }
                require(File(files.espeakDataDir, "pt_dict").let { it.isFile && it.length() > 64L }) {
                    "Dicionário fonético PT-BR (pt_dict) ausente. Reinstale a voz."
                }

                val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
                val vitsConfig = OfflineTtsVitsModelConfig(
                    model = files.modelFile.absolutePath,
                    lexicon = "",
                    tokens = files.tokensFile.absolutePath,
                    dataDir = files.espeakDataDir.absolutePath,
                    dictDir = "",
                    noiseScale = 0.667f,
                    noiseScaleW = 0.8f,
                    lengthScale = 1.0f
                )
                val modelConfig = OfflineTtsModelConfig(
                    vits = vitsConfig,
                    numThreads = threads,
                    debug = false,
                    provider = "cpu"
                )
                val ttsConfig = OfflineTtsConfig(
                    model = modelConfig,
                    maxNumSentences = 1,
                    silenceScale = 0.25f
                )
                val created = OfflineTts(assetManager = null, config = ttsConfig)
                val nativePtr = runCatching {
                    val f = OfflineTts::class.java.getDeclaredField("ptr")
                    f.isAccessible = true
                    f.getLong(created)
                }.getOrDefault(-1L)
                if (nativePtr == 0L) {
                    error("Falha ao inicializar o motor neural com os arquivos desta voz. Exclua e baixe novamente.")
                }
                val sr = runCatching { created.sampleRate() }.getOrDefault(0)
                if (sr <= 0) {
                    runCatching { created.release() }
                    error("Modelo de voz carregou com taxa de amostragem inválida ($sr Hz).")
                }
                offlineTts = created
                loadedModelPath = files.modelFile.absolutePath
            }
        }
    }

    suspend fun synthesize(
        files: VoiceModelFiles,
        text: String,
        speed: Float
    ): Result<GeneratedAudio> = withContext(Dispatchers.IO) {
        val cleanText = sanitizeSpeechText(text)
        if (cleanText.isBlank() || cleanText.none { it.isLetterOrDigit() }) {
            return@withContext Result.failure(
                IllegalArgumentException("Texto sem conteúdo falável para sintetizar.")
            )
        }

        ensureLoaded(files).getOrElse { return@withContext Result.failure(it) }

        engineMutex.withLock {
            runCatching {
                coroutineContext.ensureActive()
                val engine = offlineTts ?: error("Motor da Voz Própria não inicializado.")
                val safeSpeed = speed.coerceIn(0.6f, 1.8f)
                val generated = engine.generate(
                    text = cleanText,
                    sid = 0,
                    speed = safeSpeed
                )
                if (generated.samples.isEmpty()) {
                    error("A Voz Própria não gerou amostras de áudio para este trecho.")
                }
                if (generated.sampleRate <= 0) {
                    error("Taxa de amostragem inválida gerada pelo modelo (${generated.sampleRate} Hz).")
                }
                var peak = 0f
                for (sample in generated.samples) {
                    val a = abs(sample)
                    if (a > peak) peak = a
                }
                if (peak < 1e-5f) {
                    error("A síntese produziu áudio em silêncio absoluto. Reinstale o pacote de voz.")
                }
                generated
            }
        }
    }

    suspend fun playAudio(
        audio: GeneratedAudio,
        pitch: Float
    ) = withContext(Dispatchers.IO) {
        val samples = audio.samples
        require(samples.isNotEmpty()) { "Áudio vazio recebido para reprodução." }

        val sampleRate = audio.sampleRate.coerceIn(8_000, 48_000)

        var maxAbs = 0f
        for (sample in samples) {
            val a = abs(sample)
            if (a > maxAbs) maxAbs = a
        }
        require(maxAbs >= 1e-5f) { "Áudio silencioso recebido para reprodução." }

        val gain = if (maxAbs < 0.35f) (0.78f / maxAbs).coerceAtMost(3.2f) else 1.0f
        val pcm16 = ShortArray(samples.size) { idx ->
            (samples[idx] * gain * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()
        }

        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).let { if (it <= 0) sampleRate else it }
        val bufferBytes = (minBufBytes * 2).coerceAtLeast(16_384)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            runCatching { track.release() }
            error("Não foi possível inicializar a saída de áudio do aparelho (AudioTrack state=${track.state}).")
        }

        activeTrack = track
        try {
            runCatching { track.setVolume(AudioTrack.getMaxVolume()) }

            val safePitch = pitch.coerceIn(0.75f, 1.35f)
            val playbackStartAt = SystemClock.elapsedRealtime()
            track.play()

            if (abs(safePitch - 1.0f) > 0.02f) {
                runCatching {
                    track.playbackParams = PlaybackParams().setPitch(safePitch).setSpeed(1.0f)
                }
            }

            val chunkSize = 2048
            var offset = 0
            var zeroWriteRetries = 0
            while (offset < pcm16.size && currentCoroutineContext().isActive) {
                val count = minOf(chunkSize, pcm16.size - offset)
                val written = track.write(pcm16, offset, count, AudioTrack.WRITE_BLOCKING)
                when {
                    written > 0 -> {
                        offset += written
                        zeroWriteRetries = 0
                    }
                    written == 0 -> {
                        zeroWriteRetries++
                        if (zeroWriteRetries > 20) {
                            error("Saída de áudio travada ao enviar dados (write=0).")
                        }
                        delay(15L)
                    }
                    else -> {
                        error("Falha na escrita de áudio (código $written).")
                    }
                }
            }

            if (currentCoroutineContext().isActive) {
                val expectedTotalMs = ((pcm16.size * 1000L) / sampleRate).coerceAtLeast(180L)
                val maxWaitDeadline = playbackStartAt + expectedTotalMs + 1_200L
                val minWaitIfHeadStuck = playbackStartAt + expectedTotalMs

                while (currentCoroutineContext().isActive) {
                    val now = SystemClock.elapsedRealtime()
                    val head = runCatching { track.playbackHeadPosition.toLong() }.getOrDefault(0L)
                    if (head >= pcm16.size.toLong()) {
                        // Pequena margem para o mixer de hardware esvaziar o último bloco
                        delay(70L)
                        break
                    }
                    if (head <= 0L && now < minWaitIfHeadStuck) {
                        delay(35L)
                        continue
                    }
                    if (now >= maxWaitDeadline) {
                        break
                    }
                    delay(35L)
                }
                runCatching { track.stop() }
            }
        } catch (ce: CancellationException) {
            runCatching {
                track.pause()
                track.flush()
            }
            throw ce
        } finally {
            if (activeTrack === track) {
                activeTrack = null
            }
            runCatching { track.release() }
        }
    }

    fun stopPlaybackImmediately() {
        val track = activeTrack ?: return
        runCatching {
            track.pause()
            track.flush()
            track.stop()
        }
    }

    suspend fun release() = withContext(Dispatchers.IO) {
        stopPlaybackImmediately()
        engineMutex.withLock {
            releaseInternal()
        }
    }

    private fun releaseInternal() {
        runCatching { offlineTts?.release() }
        offlineTts = null
        loadedModelPath = null
    }

    private fun sanitizeSpeechText(raw: String): String {
        return raw
            .replace(BRACKET_REGEX, " ")
            .replace(TAG_REGEX, " ")
            .replace("“", " ")
            .replace("”", " ")
            .replace("‘", " ")
            .replace("’", " ")
            .replace("«", " ")
            .replace("»", " ")
            .replace("—", ", ")
            .replace("–", ", ")
            .replace(";", ", ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    companion object {
        private val BRACKET_REGEX = Regex("\\[.*?]")
        private val TAG_REGEX = Regex("<.*?>")
        private val WHITESPACE_REGEX = Regex("\\s+")
    }
}

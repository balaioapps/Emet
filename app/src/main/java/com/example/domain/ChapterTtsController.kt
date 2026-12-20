package com.example.domain

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import com.example.data.model.BibleVerse
import com.k2fsa.sherpa.onnx.GeneratedAudio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

enum class TtsSleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Desativado", null),
    MIN_10("10 min", 10),
    MIN_15("15 min", 15),
    MIN_30("30 min", 30),
    MIN_45("45 min", 45),
    END_OF_CHAPTER("Fim do capítulo", null)
}

data class TtsPlaybackState(
    val isReady: Boolean = false,
    val isOwnVoiceInstalled: Boolean = false,
    val isPlaying: Boolean = false,
    val isSynthesizing: Boolean = false,
    val isTestingVoice: Boolean = false,
    val isMiniPlayerVisible: Boolean = false,
    val bookId: Int = 0,
    val chapter: Int = 0,
    val bookName: String = "",
    val currentVerseNumber: Int = 1,
    val totalVerses: Int = 0,
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val selectedOwnProfileId: String = OwnVoiceCatalog.DEFAULT_PROFILE_ID,
    val announceVerseNumbers: Boolean = false,
    val versePauseMs: Long = 450L,
    val autoAdvanceChapter: Boolean = true,
    val sleepTimerOption: TtsSleepTimerOption = TtsSleepTimerOption.OFF,
    val sleepTimerRemainingSeconds: Int? = null,
    val activeEngineLabel: String = "Voz Própria não instalada",
    val statusHint: String? = null,
    val errorMessage: String? = null
) {
    val isPaused: Boolean
        get() = isMiniPlayerVisible && !isPlaying

    val passageLabel: String
        get() = if (bookName.isNotBlank()) "$bookName $chapter" else "Capítulo $chapter"

    val currentVerseIndex: Int
        get() = (currentVerseNumber - 1).coerceAtLeast(0)

    val formattedSleepRemaining: String?
        get() = when {
            sleepTimerOption == TtsSleepTimerOption.END_OF_CHAPTER -> "Fim cap."
            sleepTimerRemainingSeconds != null -> {
                val mins = sleepTimerRemainingSeconds / 60
                val secs = sleepTimerRemainingSeconds % 60
                String.format(Locale.US, "%d:%02d", mins, secs)
            }
            else -> null
        }
}

class ChapterTtsController(
    context: Context,
    private val voiceModelManager: VoiceModelManager
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val ownNeuralEngine = OwnNeuralVoiceEngine()

    private var queuedVerses: List<BibleVerse> = emptyList()
    private var currentVerseIndex: Int = 0

    private var ownPlaybackJob: Job? = null
    private var previewJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var chapterCompletionTriggeredForPass = false
    private var audioFocusRequest: AudioFocusRequest? = null

    var onChapterCompleted: ((bookId: Int, chapter: Int) -> Unit)? = null

    private val _state = MutableStateFlow(TtsPlaybackState())
    val state: StateFlow<TtsPlaybackState> = _state.asStateFlow()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            if (_state.value.isPlaying) {
                pause()
            }
        }
    }

    init {
        refreshVoiceAvailability()
    }

    private fun resolveActiveOwnModelFiles(preferredProfileId: String): VoiceModelFiles? {
        voiceModelManager.resolveModelFiles(preferredProfileId)?.let { return it }
        for (profile in OwnVoiceCatalog.profiles) {
            voiceModelManager.resolveModelFiles(profile.id)?.let { return it }
        }
        return null
    }

    fun applyPreferences(
        ownProfileId: String,
        pitch: Float,
        speechRate: Float,
        announceVerseNumbers: Boolean,
        versePauseMs: Long,
        autoAdvanceChapter: Boolean
    ) {
        val clampedPitch = pitch.coerceIn(0.75f, 1.35f)
        val clampedRate = speechRate.coerceIn(0.6f, 1.8f)
        val prev = _state.value
        val needsRestartCurrentVerse = prev.isPlaying && (
            prev.selectedOwnProfileId != ownProfileId ||
                abs(prev.pitch - clampedPitch) > 0.02f ||
                abs(prev.speechRate - clampedRate) > 0.02f ||
                prev.announceVerseNumbers != announceVerseNumbers
            )

        _state.update {
            it.copy(
                selectedOwnProfileId = ownProfileId,
                pitch = clampedPitch,
                speechRate = clampedRate,
                announceVerseNumbers = announceVerseNumbers,
                versePauseMs = versePauseMs.coerceIn(0L, 1200L),
                autoAdvanceChapter = autoAdvanceChapter
            )
        }
        refreshActiveEngineLabel()

        if (needsRestartCurrentVerse && queuedVerses.isNotEmpty()) {
            startPlaybackFromCurrentIndex(includeChapterIntro = false)
        }
    }

    fun refreshVoiceAvailability() {
        voiceModelManager.refreshInstalledState()
        refreshActiveEngineLabel()
    }

    private fun refreshActiveEngineLabel() {
        val curr = _state.value
        val ownFiles = resolveActiveOwnModelFiles(curr.selectedOwnProfileId)
        val installed = ownFiles != null
        val label = ownFiles?.profile?.displayName ?: "Voz Própria não instalada"
        val hint = if (!installed) {
            "Baixe uma Voz Própria do Emet abaixo para ouvir a Bíblia."
        } else {
            null
        }
        _state.update {
            it.copy(
                isReady = installed,
                isOwnVoiceInstalled = installed,
                selectedOwnProfileId = ownFiles?.profile?.id ?: it.selectedOwnProfileId,
                activeEngineLabel = label,
                statusHint = hint
            )
        }
    }

    fun startOrToggleChapter(
        bookId: Int,
        chapter: Int,
        bookName: String,
        verses: List<BibleVerse>,
        startVerseNumber: Int? = null,
        forcePlayNewChapter: Boolean = false
    ) {
        if (verses.isEmpty()) return
        val current = _state.value
        val sameChapter = current.bookId == bookId && current.chapter == chapter && queuedVerses.isNotEmpty()

        if (!forcePlayNewChapter && sameChapter && current.isMiniPlayerVisible && startVerseNumber == null) {
            if (current.isPlaying) {
                pause()
            } else {
                resume()
            }
            return
        }

        queuedVerses = verses.sortedBy { it.verse }
        val targetIndex = if (startVerseNumber != null) {
            queuedVerses.indexOfFirst { it.verse == startVerseNumber }.coerceAtLeast(0)
        } else {
            0
        }
        currentVerseIndex = targetIndex
        chapterCompletionTriggeredForPass = false
        _state.update {
            it.copy(
                isMiniPlayerVisible = true,
                isPlaying = false,
                bookId = bookId,
                chapter = chapter,
                bookName = bookName,
                currentVerseNumber = queuedVerses[targetIndex].verse,
                totalVerses = queuedVerses.size,
                errorMessage = null
            )
        }
        startPlaybackFromCurrentIndex(includeChapterIntro = (targetIndex == 0))
    }

    private fun startPlaybackFromCurrentIndex(includeChapterIntro: Boolean) {
        stopInternalPlaybackOnly()
        previewJob?.cancel()
        refreshVoiceAvailability()

        val ownFiles = resolveActiveOwnModelFiles(_state.value.selectedOwnProfileId)
        if (ownFiles == null) {
            abandonAudioFocus()
            _state.update {
                it.copy(
                    isPlaying = false,
                    isSynthesizing = false,
                    errorMessage = "Nenhuma Voz Própria instalada. Baixe uma voz nos ajustes de áudio."
                )
            }
            return
        }

        requestAudioFocus()
        runOwnNeuralPlayback(ownFiles, includeChapterIntro)
    }

    private fun runOwnNeuralPlayback(modelFiles: VoiceModelFiles, includeChapterIntro: Boolean) {
        ownPlaybackJob = scope.launch {
            _state.update {
                it.copy(
                    isPlaying = true,
                    isSynthesizing = true,
                    isTestingVoice = false,
                    activeEngineLabel = modelFiles.profile.displayName,
                    errorMessage = null
                )
            }

            try {
                var pendingNextAudio: Deferred<Result<GeneratedAudio>>? = null
                var includeIntroForThisVerse = includeChapterIntro

                while (isActive && currentVerseIndex in queuedVerses.indices) {
                    val verse = queuedVerses[currentVerseIndex]
                    _state.update { it.copy(currentVerseNumber = verse.verse, isPlaying = true) }

                    val spokenLine = buildSpokenLine(
                        verse = verse,
                        includeChapterIntro = includeIntroForThisVerse
                    )
                    includeIntroForThisVerse = false

                    val currentAudioResult = if (pendingNextAudio != null) {
                        val deferred = pendingNextAudio
                        pendingNextAudio = null
                        deferred.await()
                    } else {
                        _state.update { it.copy(isSynthesizing = true) }
                        ownNeuralEngine.synthesize(modelFiles, spokenLine, _state.value.speechRate)
                    }

                    val audio = currentAudioResult.getOrElse { err ->
                        pendingNextAudio?.cancel()
                        abandonAudioFocus()
                        _state.update {
                            it.copy(
                                isPlaying = false,
                                isSynthesizing = false,
                                errorMessage = err.localizedMessage ?: "Falha na síntese da Voz Própria."
                            )
                        }
                        return@launch
                    }

                    _state.update { it.copy(isSynthesizing = false) }

                    val nextIdx = currentVerseIndex + 1
                    if (nextIdx in queuedVerses.indices && pendingNextAudio == null) {
                        val nextLine = buildSpokenLine(queuedVerses[nextIdx], includeChapterIntro = false)
                        val speedSnapshot = _state.value.speechRate
                        pendingNextAudio = async(Dispatchers.IO) {
                            ownNeuralEngine.synthesize(modelFiles, nextLine, speedSnapshot)
                        }
                    }

                    val playResult = runCatching {
                        ownNeuralEngine.playAudio(audio, _state.value.pitch)
                    }
                    playResult.onFailure { err ->
                        if (err is CancellationException) throw err
                        pendingNextAudio?.cancel()
                        abandonAudioFocus()
                        _state.update {
                            it.copy(
                                isPlaying = false,
                                isSynthesizing = false,
                                errorMessage = err.localizedMessage ?: "Falha na saída de áudio do dispositivo."
                            )
                        }
                        return@launch
                    }

                    if (!isActive) break

                    if (nextIdx in queuedVerses.indices) {
                        val pauseMs = _state.value.versePauseMs
                        if (pauseMs > 0L) {
                            delay(pauseMs)
                        }
                        currentVerseIndex = nextIdx
                    } else {
                        pendingNextAudio?.cancel()
                        handleEndOfChapterReached()
                        break
                    }
                }
            } catch (_: CancellationException) {
                // Cancelamento esperado em pause/stop/skip
            }
        }
    }

    private fun buildSpokenLine(verse: BibleVerse, includeChapterIntro: Boolean): String {
        val cleanText = cleanVerseForSpeech(verse.text)
        val intro = if (includeChapterIntro && _state.value.bookName.isNotBlank()) {
            "${_state.value.bookName}, capítulo ${_state.value.chapter}. "
        } else {
            ""
        }
        val versePrefix = if (_state.value.announceVerseNumbers) {
            "Versículo ${verse.verse}. "
        } else {
            ""
        }
        return "$intro$versePrefix$cleanText".trim()
    }

    private fun cleanVerseForSpeech(raw: String): String {
        return raw
            .replace(BRACKET_REGEX, " ")
            .replace(TAG_REGEX, " ")
            .replace("—", ", ")
            .replace("–", ", ")
            .replace(";", ", ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    private fun handleEndOfChapterReached() {
        if (chapterCompletionTriggeredForPass) return
        chapterCompletionTriggeredForPass = true

        scope.launch {
            val st = _state.value
            if (st.sleepTimerOption == TtsSleepTimerOption.END_OF_CHAPTER) {
                abandonAudioFocus()
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isSynthesizing = false,
                        sleepTimerOption = TtsSleepTimerOption.OFF,
                        sleepTimerRemainingSeconds = null,
                        statusHint = "Pausado ao fim do capítulo pelo Sleep Timer"
                    )
                }
                return@launch
            }

            if (st.autoAdvanceChapter && onChapterCompleted != null) {
                onChapterCompleted?.invoke(st.bookId, st.chapter)
            } else {
                abandonAudioFocus()
                _state.update { it.copy(isPlaying = false, isSynthesizing = false) }
            }
        }
    }

    fun previewVoice(ownProfileId: String = _state.value.selectedOwnProfileId) {
        val sampleText = "Lâmpada para os meus pés é a tua palavra e luz para os meus caminhos."
        if (_state.value.isPlaying) {
            pause()
        }
        previewJob?.cancel()
        ownNeuralEngine.stopPlaybackImmediately()
        refreshVoiceAvailability()

        previewJob = scope.launch {
            val ownFiles = voiceModelManager.resolveModelFiles(ownProfileId)
            if (ownFiles == null) {
                _state.update {
                    it.copy(
                        isSynthesizing = false,
                        isTestingVoice = false,
                        errorMessage = "Baixe ou conclua a instalação desta Voz Própria antes de testar."
                    )
                }
                return@launch
            }

            requestAudioFocus()
            _state.update {
                it.copy(
                    isSynthesizing = true,
                    isTestingVoice = true,
                    errorMessage = null
                )
            }
            try {
                val res = ownNeuralEngine.synthesize(ownFiles, sampleText, _state.value.speechRate)
                _state.update { it.copy(isSynthesizing = false) }
                val audio = res.getOrElse { err ->
                    _state.update {
                        it.copy(
                            isTestingVoice = false,
                            errorMessage = err.localizedMessage ?: "Falha na síntese da Voz Própria."
                        )
                    }
                    return@launch
                }
                ownNeuralEngine.playAudio(audio, _state.value.pitch)
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Exception) {
                _state.update {
                    it.copy(
                        errorMessage = err.localizedMessage ?: "Não foi possível reproduzir o áudio de teste."
                    )
                }
            } finally {
                _state.update { it.copy(isSynthesizing = false, isTestingVoice = false) }
            }
        }
    }

    fun pause() {
        stopInternalPlaybackOnly()
        abandonAudioFocus()
        _state.update { it.copy(isPlaying = false, isSynthesizing = false) }
    }

    fun resume() {
        if (queuedVerses.isEmpty()) return
        if (currentVerseIndex !in queuedVerses.indices) {
            currentVerseIndex = 0
        }
        chapterCompletionTriggeredForPass = false
        _state.update { it.copy(isMiniPlayerVisible = true, errorMessage = null) }
        startPlaybackFromCurrentIndex(includeChapterIntro = false)
    }

    fun nextVerse() {
        if (queuedVerses.isEmpty()) return
        val next = (currentVerseIndex + 1).coerceAtMost(queuedVerses.lastIndex)
        currentVerseIndex = next
        chapterCompletionTriggeredForPass = false
        _state.update {
            it.copy(
                currentVerseNumber = queuedVerses[currentVerseIndex].verse,
                errorMessage = null
            )
        }
        startPlaybackFromCurrentIndex(includeChapterIntro = false)
    }

    fun previousVerse() {
        if (queuedVerses.isEmpty()) return
        val prev = (currentVerseIndex - 1).coerceAtLeast(0)
        currentVerseIndex = prev
        chapterCompletionTriggeredForPass = false
        _state.update {
            it.copy(
                currentVerseNumber = queuedVerses[currentVerseIndex].verse,
                errorMessage = null
            )
        }
        startPlaybackFromCurrentIndex(includeChapterIntro = false)
    }

    fun cycleSpeechRate(): Float {
        val rates = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        val curr = _state.value.speechRate
        val idx = rates.indexOfFirst { abs(it - curr) < 0.05f }
        val nextRate = rates[(if (idx >= 0) idx + 1 else 1).mod(rates.size)]
        setSpeechRate(nextRate)
        return nextRate
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 1.8f)
        _state.update { it.copy(speechRate = clamped) }
        if (_state.value.isPlaying) {
            startPlaybackFromCurrentIndex(includeChapterIntro = false)
        }
    }

    fun setSleepTimer(option: TtsSleepTimerOption) {
        sleepTimerJob?.cancel()
        when {
            option == TtsSleepTimerOption.OFF -> {
                _state.update {
                    it.copy(
                        sleepTimerOption = TtsSleepTimerOption.OFF,
                        sleepTimerRemainingSeconds = null
                    )
                }
            }
            option == TtsSleepTimerOption.END_OF_CHAPTER -> {
                _state.update {
                    it.copy(
                        sleepTimerOption = TtsSleepTimerOption.END_OF_CHAPTER,
                        sleepTimerRemainingSeconds = null
                    )
                }
            }
            option.minutes != null -> {
                val totalSecs = option.minutes * 60
                _state.update {
                    it.copy(
                        sleepTimerOption = option,
                        sleepTimerRemainingSeconds = totalSecs
                    )
                }
                sleepTimerJob = scope.launch {
                    var left = totalSecs
                    while (isActive && left > 0) {
                        delay(1_000L)
                        left -= 1
                        _state.update { it.copy(sleepTimerRemainingSeconds = left.coerceAtLeast(0)) }
                    }
                    if (isActive && left <= 0) {
                        pause()
                        _state.update {
                            it.copy(
                                sleepTimerOption = TtsSleepTimerOption.OFF,
                                sleepTimerRemainingSeconds = null,
                                statusHint = "Narração pausada pelo Sleep Timer"
                            )
                        }
                    }
                }
            }
        }
    }

    fun stopAndClose() {
        stopInternalPlaybackOnly()
        sleepTimerJob?.cancel()
        previewJob?.cancel()
        abandonAudioFocus()
        _state.update {
            it.copy(
                isPlaying = false,
                isSynthesizing = false,
                isTestingVoice = false,
                isMiniPlayerVisible = false,
                sleepTimerOption = TtsSleepTimerOption.OFF,
                sleepTimerRemainingSeconds = null
            )
        }
    }

    private fun stopInternalPlaybackOnly() {
        ownPlaybackJob?.cancel()
        ownPlaybackJob = null
        ownNeuralEngine.stopPlaybackImmediately()
    }

    private fun requestAudioFocus() {
        val manager = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .build()
                    .also { audioFocusRequest = it }
                manager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                manager.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
        }
    }

    private fun abandonAudioFocus() {
        val manager = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { manager.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                manager.abandonAudioFocus(focusChangeListener)
            }
        }
    }

    fun shutdown() {
        stopInternalPlaybackOnly()
        sleepTimerJob?.cancel()
        previewJob?.cancel()
        abandonAudioFocus()
        scope.launch {
            try {
                withContext(NonCancellable) {
                    ownNeuralEngine.release()
                }
            } finally {
                scope.cancel()
            }
        }
    }

    companion object {
        private val BRACKET_REGEX = Regex("\\[.*?]")
        private val TAG_REGEX = Regex("<.*?>")
        private val WHITESPACE_REGEX = Regex("\\s+")
    }
}

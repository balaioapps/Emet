package com.example.ui.viewmodel

import com.example.data.local.EmetSeedCatalog
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.InterlinearWord
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineVerseTrayItem
import com.example.data.model.OutlineWithTopics
import com.example.data.model.PreachingScheduleEntry
import com.example.data.model.PulpitViewMode
import com.example.data.model.SermonDeliveryLog
import com.example.data.model.SermonOutline
import com.example.data.model.SermonSeries
import com.example.data.model.VerseCommentary
import com.example.data.model.VerseVersionComparison
import com.example.data.repository.EmetRepository
import com.example.domain.LexicalDiffEngine
import com.example.domain.StrongComparisonUiState
import com.example.domain.StrongTheologicalSense
import com.example.domain.TheologicalAndTskCatalog
import com.example.domain.TheologicalDictionaryEntry
import com.example.domain.VerseShareFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class SermonAndPulpitCoordinator(
    private val scope: CoroutineScope,
    private val repository: EmetRepository,
    private val booksProvider: () -> List<BibleBook>,
    private val translationsProvider: () -> List<BibleTranslation>,
    private val primaryTranslationIdProvider: () -> String,
    private val currentLocationProvider: () -> Pair<Int, Int>,
    private val strongComparisonProvider: () -> StrongComparisonUiState,
    private val onShowMessage: (String) -> Unit,
    private val onShowUndoMessage: (String, String, () -> Unit) -> Unit = { msg, _, _ -> onShowMessage(msg) }
) {
    private val _pulpitSession = MutableStateFlow(PulpitSessionState())
    val pulpitSession: StateFlow<PulpitSessionState> = _pulpitSession.asStateFlow()

    private val _outlineDraft = MutableStateFlow(OutlineEditorDraftState())
    val outlineDraft: StateFlow<OutlineEditorDraftState> = _outlineDraft.asStateFlow()

    private val _editorBiblePane = MutableStateFlow(EditorBiblePaneState())
    val editorBiblePane: StateFlow<EditorBiblePaneState> = _editorBiblePane.asStateFlow()

    private var pulpitTimerJob: Job? = null
    private var outlineAutoSaveJob: Job? = null
    private var editorSearchJob: Job? = null
    private val outlineSaveMutex = Mutex()

    // Rotation-Safe Pulpit Session & Live Sermon Timer
    fun openPulpitMode(outlineWithTopics: OutlineWithTopics) {
        pulpitTimerJob?.cancel()
        _pulpitSession.value = PulpitSessionState(
            outlineWithTopics = outlineWithTopics,
            elapsedSeconds = 0,
            timerRunning = false,
            fontSizeSp = 22f,
            lineHeightMultiplier = 1.55f,
            amoledOverride = false
        )
    }

    fun closePulpitMode() {
        pulpitTimerJob?.cancel()
        pulpitTimerJob = null
        _pulpitSession.value = PulpitSessionState()
    }

    fun togglePulpitTimer() {
        val current = _pulpitSession.value
        if (!current.isActive) return
        val nextRunning = !current.timerRunning
        _pulpitSession.update { it.copy(timerRunning = nextRunning) }
        pulpitTimerJob?.cancel()
        if (nextRunning) {
            pulpitTimerJob = scope.launch {
                while (true) {
                    delay(1000L)
                    _pulpitSession.update { state ->
                        if (!state.timerRunning) return@update state
                        val nextSec = state.elapsedSeconds + 1
                        val targetSec = state.effectiveTargetMinutes * 60
                        val remaining = targetSec - nextSec
                        state.copy(
                            elapsedSeconds = nextSec,
                            warning5MinTriggered = state.warning5MinTriggered || (remaining in 1..300),
                            overtimeTriggered = state.overtimeTriggered || (nextSec >= targetSec)
                        )
                    }
                }
            }
        }
    }

    fun resetPulpitTimer() {
        pulpitTimerJob?.cancel()
        pulpitTimerJob = null
        _pulpitSession.update {
            it.copy(
                elapsedSeconds = 0,
                timerRunning = false,
                warning5MinTriggered = false,
                overtimeTriggered = false
            )
        }
    }

    fun adjustPulpitTargetMinutes(deltaMinutes: Int) {
        _pulpitSession.update { state ->
            val updatedMinutes = (state.effectiveTargetMinutes + deltaMinutes).coerceIn(5, 180)
            val targetSec = updatedMinutes * 60
            val remaining = targetSec - state.elapsedSeconds
            state.copy(
                targetDurationOverrideMinutes = updatedMinutes,
                warning5MinTriggered = remaining in 1..300 && state.elapsedSeconds > 0,
                overtimeTriggered = state.elapsedSeconds >= targetSec
            )
        }
    }

    fun togglePulpitCountdownMode() {
        _pulpitSession.update { it.copy(showRemainingCountdown = !it.showRemainingCountdown) }
    }

    fun togglePulpitSectionCompleted(sectionKey: String) {
        _pulpitSession.update { state ->
            val next = if (sectionKey in state.completedSectionKeys) {
                state.completedSectionKeys - sectionKey
            } else {
                state.completedSectionKeys + sectionKey
            }
            state.copy(completedSectionKeys = next)
        }
    }

    fun setPulpitViewMode(mode: PulpitViewMode) {
        _pulpitSession.update {
            it.copy(
                viewMode = mode,
                isTeleprompterActive = if (mode == PulpitViewMode.SECTION_CARDS) false else it.isTeleprompterActive
            )
        }
    }

    fun setPulpitActiveCardIndex(index: Int) {
        _pulpitSession.update { it.copy(activeCardIndex = index.coerceAtLeast(0)) }
    }

    fun togglePulpitCompactHeader() {
        _pulpitSession.update { it.copy(isCompactHeader = !it.isCompactHeader) }
    }

    fun setPulpitAllVersesExpanded(expanded: Boolean) {
        _pulpitSession.update { it.copy(allVersesExpanded = expanded) }
    }

    fun setPulpitFontSize(sizeSp: Float) {
        _pulpitSession.update { it.copy(fontSizeSp = sizeSp.coerceIn(16f, 34f)) }
    }

    fun togglePulpitLineHeight() {
        _pulpitSession.update {
            val next = when {
                it.lineHeightMultiplier < 1.5f -> 1.55f
                it.lineHeightMultiplier < 1.75f -> 1.85f
                else -> 1.35f
            }
            it.copy(lineHeightMultiplier = next)
        }
    }

    fun togglePulpitAmoled() {
        _pulpitSession.update { it.copy(amoledOverride = !it.amoledOverride) }
    }

    fun togglePulpitTeleprompter() {
        _pulpitSession.update { it.copy(isTeleprompterActive = !it.isTeleprompterActive) }
    }

    fun pausePulpitTeleprompter() {
        _pulpitSession.update {
            if (it.isTeleprompterActive) it.copy(isTeleprompterActive = false) else it
        }
    }

    fun setPulpitTeleprompterSpeed(level: Int) {
        _pulpitSession.update { it.copy(teleprompterSpeedLevel = level.coerceIn(1, 5)) }
    }

    // Rotation-Safe Outline Editor Draft & Live Bible Reference Side Pane
    fun openOutlineEditor(initial: OutlineWithTopics?) {
        val topics = if (initial == null) {
            listOf(
                OutlineTopicDraft(
                    localKey = System.nanoTime(),
                    title = "",
                    bodyRich = "",
                    linkedReferences = "",
                    strongRefs = ""
                )
            )
        } else {
            initial.sortedTopics.mapIndexed { idx, t ->
                OutlineTopicDraft(
                    localKey = if (t.id > 0) t.id else System.nanoTime() + idx,
                    title = t.title,
                    bodyRich = t.bodyRich,
                    linkedReferences = t.linkedReferences,
                    strongRefs = t.strongRefs,
                    dayLabel = t.dayLabel,
                    ministerName = t.ministerName,
                    scheduledDateLabel = t.scheduledDateLabel
                )
            }
        }
        val primaryTransId = primaryTranslationIdProvider()
        val defaultTransId = initial?.outline?.defaultTranslationId?.ifBlank { primaryTransId } ?: primaryTransId
        val showIntro = initial == null || initial.outline.introductionRich.isNotBlank()
        val showConclusion = initial == null || initial.outline.conclusionRich.isNotBlank()
        val isCampaignMode = initial != null && com.example.domain.CampaignOutlineHelper.isCampaignOutline(
            initial.outline,
            initial.sortedTopics
        )
        _outlineDraft.value = OutlineEditorDraftState(
            isOpen = true,
            outlineId = initial?.outline?.id ?: 0L,
            createdAt = initial?.outline?.createdAt ?: System.currentTimeMillis(),
            title = initial?.outline?.title.orEmpty(),
            subtitle = initial?.outline?.subtitle.orEmpty(),
            category = initial?.outline?.category ?: "Expositivo",
            baseReference = initial?.outline?.baseReference.orEmpty(),
            defaultTranslationId = defaultTransId,
            targetDurationText = (initial?.outline?.targetDurationMinutes ?: 35).toString(),
            introductionRich = initial?.outline?.introductionRich.orEmpty(),
            conclusionRich = initial?.outline?.conclusionRich.orEmpty(),
            showIntroSection = showIntro,
            showConclusionSection = showConclusion,
            showVerseTraySection = true,
            isCampaignRosterMode = isCampaignMode,
            topics = topics,
            trayItems = initial?.sortedTrayItems.orEmpty(),
            deliveryLogs = initial?.sortedDeliveryLogs.orEmpty(),
            seriesId = initial?.outline?.seriesId,
            seriesOrder = initial?.outline?.seriesOrder ?: 0,
            linkedScheduleId = null,
            insertTarget = if (topics.isNotEmpty()) OutlineInsertTarget.TOPIC(0) else OutlineInsertTarget.INTRO
        )
        val (bookId, chapter) = currentLocationProvider()
        loadEditorBibleChapter(
            translationId = defaultTransId,
            bookId = bookId,
            chapter = chapter
        )
    }

    fun openNewCampaignOutline(
        title: String,
        subtitle: String,
        baseReference: String,
        introductionRich: String,
        conclusionRich: String,
        useAsRoster: Boolean,
        slots: List<com.example.domain.CampaignDaySlot>
    ) {
        val primaryTransId = primaryTranslationIdProvider()
        val baseKey = System.nanoTime()
        val generatedTopics = slots.mapIndexed { idx, slot ->
            OutlineTopicDraft(
                localKey = baseKey + idx,
                title = slot.themeTitle.trim(),
                bodyRich = "",
                linkedReferences = "",
                strongRefs = "",
                dayLabel = slot.dayLabel.trim(),
                ministerName = if (useAsRoster) slot.ministerName.trim() else "",
                scheduledDateLabel = if (useAsRoster) slot.scheduledDateLabel.trim() else ""
            )
        }
        _outlineDraft.value = OutlineEditorDraftState(
            isOpen = true,
            outlineId = 0L,
            createdAt = System.currentTimeMillis(),
            title = title.trim(),
            subtitle = subtitle.trim(),
            category = com.example.domain.CampaignOutlineHelper.CATEGORY_CAMPAIGN,
            baseReference = baseReference.trim(),
            defaultTranslationId = primaryTransId,
            targetDurationText = "40",
            introductionRich = introductionRich.trim(),
            conclusionRich = conclusionRich.trim(),
            showIntroSection = true,
            showConclusionSection = true,
            showVerseTraySection = true,
            isCampaignRosterMode = useAsRoster,
            topics = generatedTopics,
            insertTarget = OutlineInsertTarget.TOPIC(0)
        )
        scheduleOutlineAutoSave()
        val (bookId, chapter) = currentLocationProvider()
        loadEditorBibleChapter(
            translationId = primaryTransId,
            bookId = bookId,
            chapter = chapter
        )
    }

    fun openNewOutlineInSeries(series: SermonSeries) {
        scope.launch {
            val nextOrder = repository.getNextSeriesOrder(series.id)
            val primaryTransId = primaryTranslationIdProvider()
            val starterTopics = listOf(
                OutlineTopicDraft(
                    localKey = System.nanoTime(),
                    title = "",
                    bodyRich = "",
                    linkedReferences = "",
                    strongRefs = ""
                )
            )
            _outlineDraft.value = OutlineEditorDraftState(
                isOpen = true,
                outlineId = 0L,
                createdAt = System.currentTimeMillis(),
                title = "",
                subtitle = "Parte $nextOrder · ${series.title}",
                category = "Expositivo",
                baseReference = series.basePassage,
                defaultTranslationId = primaryTransId,
                targetDurationText = "35",
                showIntroSection = true,
                showConclusionSection = true,
                showVerseTraySection = true,
                topics = starterTopics,
                seriesId = series.id,
                seriesOrder = nextOrder,
                linkedScheduleId = null,
                insertTarget = OutlineInsertTarget.TOPIC(0)
            )
            val (bookId, chapter) = currentLocationProvider()
            loadEditorBibleChapter(
                translationId = primaryTransId,
                bookId = bookId,
                chapter = chapter
            )
        }
    }

    fun openNewOutlineForSchedule(entry: PreachingScheduleEntry) {
        scope.launch {
            val nextOrder = entry.seriesId?.let { repository.getNextSeriesOrder(it) } ?: 0
            val primaryTransId = primaryTranslationIdProvider()
            val starterTopics = listOf(
                OutlineTopicDraft(
                    localKey = System.nanoTime(),
                    title = "",
                    bodyRich = "",
                    linkedReferences = "",
                    strongRefs = ""
                )
            )
            _outlineDraft.value = OutlineEditorDraftState(
                isOpen = true,
                outlineId = 0L,
                createdAt = System.currentTimeMillis(),
                title = entry.plannedTitle.ifBlank { "Mensagem · ${entry.churchOrEvent}" },
                subtitle = listOf(entry.churchOrEvent, entry.serviceType)
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                category = "Expositivo",
                baseReference = entry.baseReference,
                defaultTranslationId = primaryTransId,
                targetDurationText = entry.durationMinutes.coerceIn(15, 180).toString(),
                showIntroSection = true,
                showConclusionSection = true,
                showVerseTraySection = true,
                topics = starterTopics,
                seriesId = entry.seriesId,
                seriesOrder = nextOrder,
                linkedScheduleId = entry.id,
                insertTarget = OutlineInsertTarget.TOPIC(0)
            )
            val (bookId, chapter) = currentLocationProvider()
            loadEditorBibleChapter(
                translationId = primaryTransId,
                bookId = bookId,
                chapter = chapter
            )
        }
    }

    fun openEphemeralOutlineEditor(
        ephemeralDraft: OutlineEditorDraftState,
        anchorBookId: Int,
        anchorChapter: Int,
        enableAutoSave: Boolean = false
    ) {
        outlineAutoSaveJob?.cancel()
        _outlineDraft.value = ephemeralDraft.copy(
            isOpen = true,
            outlineId = 0L,
            autoSaveEnabled = enableAutoSave,
            isAutoSaving = false
        )
        val transId = ephemeralDraft.defaultTranslationId.ifBlank { primaryTranslationIdProvider() }
        loadEditorBibleChapter(
            translationId = transId,
            bookId = anchorBookId,
            chapter = anchorChapter
        )
        if (enableAutoSave) {
            scheduleOutlineAutoSave()
        }
    }

    fun saveEphemeralOutlineToOutlinesTab(
        ephemeral: OutlineWithTopics,
        onSaved: (Long) -> Unit = {}
    ) {
        val topics = ephemeral.sortedTopics.mapIndexed { idx, t -> t.copy(id = 0L, outlineId = 0L, orderIndex = idx) }
        val trayItems = ephemeral.sortedTrayItems.map { it.copy(id = 0L, outlineId = 0L) }
        val outline = ephemeral.outline.copy(id = 0L)
        scope.launch {
            val savedId = outlineSaveMutex.withLock {
                repository.saveOutline(outline, topics, trayItems)
            }
            onShowMessage("Devocional enviado para a aba Esboços!")
            onSaved(savedId)
        }
    }

    fun saveSermonDeliveryLog(
        outlineId: Long,
        churchOrEvent: String,
        cityOrContext: String,
        dateText: String,
        reflectionNotes: String
    ) {
        val trimmedPlace = churchOrEvent.trim()
        if (trimmedPlace.isBlank()) return
        scope.launch {
            val targetOutlineId = if (outlineId > 0L) {
                outlineId
            } else {
                persistOutlineDraftSnapshot(_outlineDraft.value) ?: return@launch
            }
            val log = SermonDeliveryLog(
                outlineId = targetOutlineId,
                churchOrEvent = trimmedPlace,
                cityOrContext = cityOrContext.trim(),
                dateText = dateText.trim(),
                reflectionNotes = reflectionNotes.trim(),
                preachedAt = System.currentTimeMillis()
            )
            val savedLogId = repository.saveDeliveryLog(log)
            val savedLog = log.copy(id = savedLogId)
            _outlineDraft.update { current ->
                if (current.isOpen && (current.outlineId == targetOutlineId || current.outlineId == 0L)) {
                    current.copy(
                        outlineId = targetOutlineId,
                        deliveryLogs = listOf(savedLog) + current.deliveryLogs
                    )
                } else {
                    current
                }
            }
            onShowMessage("Ministração em \"$trimmedPlace\" registrada no histórico!")
        }
    }

    fun deleteSermonDeliveryLog(logId: Long) {
        scope.launch {
            repository.deleteDeliveryLog(logId)
            _outlineDraft.update { current ->
                if (current.isOpen) {
                    current.copy(deliveryLogs = current.deliveryLogs.filterNot { it.id == logId })
                } else {
                    current
                }
            }
            onShowMessage("Registro de ministração removido")
        }
    }

    fun setOutlineDefaultTranslation(translationId: String) {
        _outlineDraft.update { it.copy(defaultTranslationId = translationId) }
        scheduleOutlineAutoSave()
    }

    fun closeOutlineEditor(skipPersist: Boolean = false) {
        outlineAutoSaveJob?.cancel()
        val snapshot = _outlineDraft.value
        _outlineDraft.value = OutlineEditorDraftState(isOpen = false)
        if (!skipPersist && snapshot.autoSaveEnabled && isDraftMeaningfulForSave(snapshot)) {
            scope.launch {
                persistOutlineDraftSnapshot(snapshot)
            }
        }
    }

    fun updateOutlineDraft(transform: (OutlineEditorDraftState) -> OutlineEditorDraftState) {
        val before = _outlineDraft.value
        _outlineDraft.update(transform)
        val after = _outlineDraft.value
        if (after.autoSaveEnabled && hasDraftContentChanged(before, after)) {
            scheduleOutlineAutoSave()
        }
    }

    private fun hasDraftContentChanged(a: OutlineEditorDraftState, b: OutlineEditorDraftState): Boolean {
        return a.title != b.title ||
            a.subtitle != b.subtitle ||
            a.category != b.category ||
            a.baseReference != b.baseReference ||
            a.defaultTranslationId != b.defaultTranslationId ||
            a.targetDurationText != b.targetDurationText ||
            a.introductionRich != b.introductionRich ||
            a.conclusionRich != b.conclusionRich ||
            a.seriesId != b.seriesId ||
            a.seriesOrder != b.seriesOrder ||
            a.topics != b.topics ||
            a.trayItems != b.trayItems
    }

    private fun isDraftMeaningfulForSave(draft: OutlineEditorDraftState): Boolean {
        if (!draft.isOpen) return false
        if (draft.outlineId > 0L) return true
        return draft.title.isNotBlank() ||
            draft.subtitle.isNotBlank() ||
            draft.baseReference.isNotBlank() ||
            draft.introductionRich.isNotBlank() ||
            draft.conclusionRich.isNotBlank() ||
            draft.trayItems.isNotEmpty() ||
            draft.topics.any {
                it.title.isNotBlank() ||
                    it.bodyRich.isNotBlank() ||
                    it.linkedReferences.isNotBlank() ||
                    it.strongRefs.isNotBlank() ||
                    it.dayLabel.isNotBlank() ||
                    it.ministerName.isNotBlank() ||
                    it.scheduledDateLabel.isNotBlank()
            }
    }

    private fun scheduleOutlineAutoSave() {
        val current = _outlineDraft.value
        if (!current.autoSaveEnabled || !isDraftMeaningfulForSave(current)) return
        _outlineDraft.update { it.copy(isAutoSaving = true) }
        outlineAutoSaveJob?.cancel()
        outlineAutoSaveJob = scope.launch {
            delay(320L)
            val snapshot = _outlineDraft.value
            if (snapshot.isOpen && snapshot.autoSaveEnabled) {
                persistOutlineDraftSnapshot(snapshot)
            }
        }
    }

    private suspend fun persistOutlineDraftSnapshot(draft: OutlineEditorDraftState): Long? {
        if (!draft.autoSaveEnabled || !isDraftMeaningfulForSave(draft)) return null
        return outlineSaveMutex.withLock {
            val latest = if (_outlineDraft.value.isOpen && _outlineDraft.value.createdAt == draft.createdAt) {
                _outlineDraft.value
            } else {
                draft
            }
            val resolvedTransId = latest.defaultTranslationId.ifBlank { primaryTranslationIdProvider() }
            val resolvedSeriesOrder = when {
                latest.seriesId == null -> 0
                latest.seriesOrder > 0 -> latest.seriesOrder
                else -> repository.getNextSeriesOrder(latest.seriesId)
            }
            val outline = SermonOutline(
                id = latest.outlineId,
                title = latest.title.trim().ifBlank { "Novo Esboço Bíblico" },
                subtitle = latest.subtitle.trim(),
                category = latest.category,
                baseReference = latest.baseReference.trim(),
                defaultTranslationId = resolvedTransId,
                targetDurationMinutes = latest.targetDurationText.toIntOrNull()?.coerceIn(5, 180) ?: 35,
                introductionRich = latest.introductionRich.trim(),
                conclusionRich = latest.conclusionRich.trim(),
                seriesId = latest.seriesId,
                seriesOrder = resolvedSeriesOrder,
                createdAt = latest.createdAt
            )
            val entities = latest.topics.mapIndexed { idx, t -> t.toEntity(outline.id, idx) }
            val (savedId, syncedTray) = repository.saveOutlineAndSyncTray(outline, entities, latest.trayItems)
            val pendingScheduleId = latest.linkedScheduleId
            if (pendingScheduleId != null && pendingScheduleId > 0L && savedId > 0L) {
                repository.linkOutlineToScheduleEntry(pendingScheduleId, savedId)
            }
            val now = System.currentTimeMillis()
            _outlineDraft.update { current ->
                if (current.isOpen && current.createdAt == latest.createdAt) {
                    current.copy(
                        outlineId = savedId,
                        seriesOrder = resolvedSeriesOrder,
                        linkedScheduleId = null,
                        trayItems = if (syncedTray.isNotEmpty()) syncedTray else current.trayItems,
                        isAutoSaving = false,
                        lastAutoSavedAt = now
                    )
                } else {
                    current
                }
            }
            savedId
        }
    }

    fun loadEditorBibleChapter(translationId: String, bookId: Int, chapter: Int) {
        scope.launch {
            if (!repository.isBundledTranslationReady(translationId)) {
                repository.ensureBundledTranslationReady(translationId)
            }
            val verses = repository.getChapterVersesOnce(translationId, bookId, chapter)
            val availableMap = repository.observeAvailableChaptersByBook(translationId).first()
            _editorBiblePane.update { current ->
                current.copy(
                    translationId = translationId,
                    bookId = bookId,
                    chapter = chapter,
                    verses = verses,
                    availableChaptersByBook = availableMap
                )
            }
        }
    }

    fun searchEditorBibleVerses(query: String) {
        _editorBiblePane.update { it.copy(searchQuery = query) }
        editorSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _editorBiblePane.update { it.copy(searchResults = emptyList()) }
            return
        }
        editorSearchJob = scope.launch {
            delay(180L)
            val transId = _editorBiblePane.value.translationId
            val refMatch = BibleReferenceParser.parseSimpleReferenceQuery(trimmed, booksProvider())
            if (refMatch != null) {
                val (bId, ch, vOpt) = refMatch
                val chapterVerses = repository.getChapterVersesOnce(transId, bId, ch)
                val matched = if (vOpt != null) {
                    chapterVerses.filter { it.verse == vOpt }.ifEmpty { chapterVerses }
                } else {
                    chapterVerses
                }
                if (matched.isNotEmpty()) {
                    _editorBiblePane.update { it.copy(searchResults = matched) }
                    return@launch
                }
            }
            val found = repository.searchVerses(
                translationId = transId,
                query = trimmed,
                testamentFilter = "ALL",
                ignorePunctuation = true
            )
            _editorBiblePane.update { it.copy(searchResults = found) }
        }
    }

    fun insertVerseCitationIntoDraft(verse: BibleVerse, includeFullText: Boolean = true) {
        insertMultipleVersesIntoDraft(listOf(verse), includeFullText = includeFullText)
    }

    fun addVersesToActiveOutlineTray(verses: List<BibleVerse>) {
        if (verses.isEmpty()) return
        val sorted = verses.sortedWith(compareBy({ it.bookId }, { it.chapter }, { it.verse }))
        val booksMap = booksProvider().associateBy { it.id }
        val first = sorted.first()
        val last = sorted.last()
        val trans = translationsProvider().firstOrNull { it.id == first.translationId }
        val transShort = trans?.shortName ?: first.translationId
        val refLabel = VerseShareFormatter.formatReferenceHeader(sorted, booksMap, null)
        val bodyText = if (sorted.size == 1) {
            first.text.trim()
        } else {
            sorted.joinToString(" ") { "${it.verse}. ${it.text.trim()}" }
        }
        val outlineId = _outlineDraft.value.outlineId

        scope.launch {
            val savedId = if (outlineId > 0L) {
                repository.addVerseToOutlineTray(
                    outlineId = outlineId,
                    bookId = first.bookId,
                    chapter = first.chapter,
                    verseStart = first.verse,
                    verseEnd = last.verse,
                    translationId = first.translationId,
                    translationShortName = transShort,
                    referenceLabel = refLabel,
                    verseText = bodyText
                )
            } else {
                -System.nanoTime().coerceAtLeast(1L)
            }
            val newItem = OutlineVerseTrayItem(
                id = savedId,
                outlineId = outlineId,
                bookId = first.bookId,
                chapter = first.chapter,
                verseStart = first.verse,
                verseEnd = last.verse,
                translationId = first.translationId,
                translationShortName = transShort,
                referenceLabel = refLabel,
                verseText = bodyText,
                isInserted = false,
                createdAt = System.currentTimeMillis()
            )
            if (outlineId > 0L) {
                syncTrayItemInOpenStates(outlineId, newItem)
            } else {
                _outlineDraft.update { draft ->
                    draft.copy(trayItems = listOf(newItem) + draft.trayItems)
                }
                scheduleOutlineAutoSave()
            }
            onShowMessage("$refLabel ($transShort) guardado na caixinha do esboço")
        }
    }

    fun insertTrayItemIntoDraft(
        item: OutlineVerseTrayItem,
        target: OutlineInsertTarget,
        includeFullText: Boolean
    ) {
        val trShort = item.translationShortName.ifBlank {
            translationsProvider().firstOrNull { it.id == item.translationId }?.shortName.orEmpty()
        }
        val refWithTrans = if (trShort.isNotBlank()) "${item.referenceLabel} ($trShort)" else item.referenceLabel
        val snippet = if (includeFullText) {
            "> **$refWithTrans:** \"${item.verseText.trim()}\""
        } else {
            "($refWithTrans)"
        }
        val encodedRef = LexicalDiffEngine.encodeOutlineReference(
            bookId = item.bookId,
            chapter = item.chapter,
            verse = item.verseStart,
            translationId = item.translationId.ifBlank { _outlineDraft.value.defaultTranslationId }
        )

        _outlineDraft.update { draft ->
            val nextDraft = applySnippetToDraftTarget(
                draft = draft,
                target = target,
                snippet = snippet,
                headerLabel = item.referenceLabel,
                refCodes = listOf(encodedRef),
                strongCode = item.strongCode.takeIf { it.isNotBlank() }
            )
            nextDraft.copy(
                trayItems = nextDraft.trayItems.map { tr ->
                    if (tr.id == item.id && tr.createdAt == item.createdAt) tr.copy(isInserted = true) else tr
                }
            )
        }
        if (item.id > 0L) {
            scope.launch { repository.markTrayItemInserted(item.id, true) }
        }
        scheduleOutlineAutoSave()
        val targetLabel = when (target) {
            OutlineInsertTarget.INTRO -> "Introdução"
            OutlineInsertTarget.CONCLUSION -> "Conclusão"
            is OutlineInsertTarget.TOPIC -> "Tópico ${target.index + 1}"
        }
        val modeLabel = if (includeFullText) "Texto + referência" else "Referência"
        onShowMessage("$modeLabel de $refWithTrans inserido em $targetLabel")
    }

    fun removeTrayItemFromDraft(item: OutlineVerseTrayItem) {
        _outlineDraft.update { draft ->
            draft.copy(trayItems = draft.trayItems.filterNot { it.id == item.id && it.createdAt == item.createdAt })
        }
        if (item.id > 0L) {
            scope.launch { repository.deleteTrayItem(item.id) }
        }
        scheduleOutlineAutoSave()
    }

    fun insertMultipleVersesIntoDraft(verses: List<BibleVerse>, includeFullText: Boolean = true) {
        if (verses.isEmpty()) return
        val sorted = verses.sortedWith(compareBy({ it.bookId }, { it.chapter }, { it.verse }))
        val booksMap = booksProvider().associateBy { it.id }
        val transId = sorted.first().translationId
        val transShort = translationsProvider().firstOrNull { it.id == transId }?.shortName
        val headerLabel = VerseShareFormatter.formatReferenceHeader(sorted, booksMap, null)
        val headerWithTrans = if (!transShort.isNullOrBlank()) "$headerLabel ($transShort)" else headerLabel
        val snippet = if (includeFullText) {
            VerseShareFormatter.formatForOutlineCitation(sorted, booksMap, transShort)
        } else {
            "($headerWithTrans)"
        }
        val refCodes = sorted.map {
            LexicalDiffEngine.encodeOutlineReference(it.bookId, it.chapter, it.verse, transId)
        }

        val currentTarget = _outlineDraft.value.insertTarget
        _outlineDraft.update { draft ->
            applySnippetToDraftTarget(
                draft = draft,
                target = currentTarget,
                snippet = snippet,
                headerLabel = headerLabel,
                refCodes = refCodes,
                strongCode = null
            )
        }
        scheduleOutlineAutoSave()
        val targetLabel = when (currentTarget) {
            OutlineInsertTarget.INTRO -> "Introdução"
            OutlineInsertTarget.CONCLUSION -> "Conclusão"
            is OutlineInsertTarget.TOPIC -> "Tópico ${currentTarget.index + 1}"
        }
        val modeLabel = if (includeFullText) "Texto" else "Referência"
        onShowMessage("$modeLabel ($headerWithTrans) inserido em $targetLabel")
    }

    private fun applySnippetToDraftTarget(
        draft: OutlineEditorDraftState,
        target: OutlineInsertTarget,
        snippet: String,
        headerLabel: String,
        refCodes: List<String>,
        strongCode: String?
    ): OutlineEditorDraftState {
        return when (target) {
            OutlineInsertTarget.INTRO -> {
                val updated = if (draft.introductionRich.isBlank()) snippet else "${draft.introductionRich.trimEnd()}\n\n$snippet"
                draft.copy(introductionRich = updated)
            }
            OutlineInsertTarget.CONCLUSION -> {
                val updated = if (draft.conclusionRich.isBlank()) snippet else "${draft.conclusionRich.trimEnd()}\n\n$snippet"
                draft.copy(conclusionRich = updated)
            }
            is OutlineInsertTarget.TOPIC -> {
                if (draft.topics.isEmpty()) {
                    draft.copy(
                        topics = listOf(
                            OutlineTopicDraft(
                                localKey = System.nanoTime(),
                                title = "Estudo de $headerLabel",
                                bodyRich = snippet,
                                linkedReferences = refCodes.distinct().joinToString(";"),
                                strongRefs = strongCode.orEmpty()
                            )
                        )
                    )
                } else {
                    val idx = target.index.coerceIn(0, draft.topics.lastIndex)
                    val updatedTopics = draft.topics.toMutableList()
                    val topic = updatedTopics[idx]
                    val nextBody = if (topic.bodyRich.isBlank()) snippet else "${topic.bodyRich.trimEnd()}\n\n$snippet"
                    val nextRefs = (topic.linkedReferences.split(";").filter { it.isNotBlank() } + refCodes)
                        .distinct()
                        .joinToString(";")
                    val nextStrongs = (topic.strongRefs.split(",").filter { it.isNotBlank() } + listOfNotNull(strongCode))
                        .distinct()
                        .joinToString(",")
                    updatedTopics[idx] = topic.copy(
                        bodyRich = nextBody,
                        linkedReferences = nextRefs,
                        strongRefs = nextStrongs
                    )
                    draft.copy(topics = updatedTopics)
                }
            }
        }
    }

    fun setBaseReferenceFromVerses(verses: List<BibleVerse>) {
        if (verses.isEmpty()) return
        val booksMap = booksProvider().associateBy { it.id }
        val transId = verses.first().translationId
        val transShort = translationsProvider().firstOrNull { it.id == transId }?.shortName
        val header = VerseShareFormatter.formatReferenceHeader(verses, booksMap, transShort)
        _outlineDraft.update { it.copy(baseReference = header, defaultTranslationId = transId) }
        scheduleOutlineAutoSave()
        onShowMessage("Texto-Base definido: $header")
    }

    fun saveCurrentOutlineDraft(onSaved: () -> Unit = {}) {
        val draft = _outlineDraft.value
        val resolvedTransId = draft.defaultTranslationId.ifBlank { primaryTranslationIdProvider() }
        val outline = SermonOutline(
            id = draft.outlineId,
            title = draft.title.trim().ifBlank { "Esboço sem título" },
            subtitle = draft.subtitle.trim(),
            category = draft.category,
            baseReference = draft.baseReference.trim(),
            defaultTranslationId = resolvedTransId,
            targetDurationMinutes = draft.targetDurationText.toIntOrNull()?.coerceIn(5, 180) ?: 35,
            introductionRich = draft.introductionRich.trim(),
            conclusionRich = draft.conclusionRich.trim(),
            createdAt = draft.createdAt
        )
        val entities = draft.topics.mapIndexed { idx, t -> t.toEntity(outline.id, idx) }
        saveOutline(outline, entities, draft.trayItems) {
            closeOutlineEditor(skipPersist = true)
            onSaved()
        }
    }

    fun saveOutline(
        outline: SermonOutline,
        topics: List<OutlineTopic>,
        trayItems: List<OutlineVerseTrayItem>? = null,
        onSaved: (Long) -> Unit = {}
    ) {
        outlineAutoSaveJob?.cancel()
        scope.launch {
            val id = outlineSaveMutex.withLock {
                val activeDraft = _outlineDraft.value
                val effectiveId = if (outline.id > 0L) {
                    outline.id
                } else {
                    activeDraft.takeIf { it.isOpen && it.createdAt == outline.createdAt && it.outlineId > 0L }?.outlineId ?: 0L
                }
                val resolvedOutline = outline.copy(id = effectiveId)
                val cleanTrayItems = trayItems?.map { item ->
                    if (effectiveId == 0L || item.id < 0L) item.copy(id = 0L, outlineId = effectiveId) else item
                }
                val savedId = repository.saveOutline(resolvedOutline, topics, cleanTrayItems)
                _outlineDraft.update { current ->
                    if (current.isOpen && current.createdAt == outline.createdAt) {
                        current.copy(
                            outlineId = savedId,
                            autoSaveEnabled = true,
                            isAutoSaving = false,
                            lastAutoSavedAt = System.currentTimeMillis()
                        )
                    } else {
                        current
                    }
                }
                savedId
            }
            onShowMessage("Esboço salvo")
            onSaved(id)
        }
    }

    fun deleteOutline(outlineId: Long) {
        scope.launch {
            val snapshot = repository.snapshotOutlineForUndo(outlineId)
            repository.deleteOutline(outlineId)
            if (snapshot != null) {
                onShowUndoMessage("Esboço excluído", "Desfazer") {
                    scope.launch {
                        repository.restoreOutlineSnapshot(snapshot)
                        onShowMessage("Esboço restaurado")
                    }
                }
            } else {
                onShowMessage("Esboço excluído")
            }
        }
    }

    fun duplicateOutline(source: OutlineWithTopics) {
        scope.launch {
            repository.duplicateOutline(source)
            onShowMessage("Cópia criada: ${source.outline.title} (Cópia)")
        }
    }

    private fun syncTrayItemInOpenStates(outlineId: Long, added: OutlineVerseTrayItem) {
        if (_outlineDraft.value.isOpen && _outlineDraft.value.outlineId == outlineId) {
            _outlineDraft.update { draft ->
                if (draft.trayItems.any { it.id == added.id }) draft
                else draft.copy(trayItems = listOf(added) + draft.trayItems)
            }
        }
        val activePulpit = _pulpitSession.value.outlineWithTopics
        if (_pulpitSession.value.isActive && activePulpit != null && activePulpit.outline.id == outlineId) {
            _pulpitSession.update { session ->
                val current = session.outlineWithTopics ?: return@update session
                if (current.trayItems.any { it.id == added.id }) session
                else session.copy(
                    outlineWithTopics = current.copy(trayItems = listOf(added) + current.trayItems)
                )
            }
        }
    }

    fun sendVerseToOutline(
        outlineId: Long,
        bookId: Int,
        chapter: Int,
        verse: Int,
        verseText: String,
        strongCode: String? = null,
        translationId: String = primaryTranslationIdProvider()
    ) {
        scope.launch {
            val bookName = booksProvider().firstOrNull { it.id == bookId }?.name ?: "Livro $bookId"
            val refLabel = "$bookName $chapter:$verse"
            val transShort = translationsProvider().firstOrNull { it.id == translationId }?.shortName
                ?: translationId
            if (outlineId <= 0L) {
                val now = System.currentTimeMillis()
                val newOutline = SermonOutline(
                    title = if (!strongCode.isNullOrBlank()) "Estudo Strong $strongCode · $refLabel" else "Estudo · $refLabel",
                    subtitle = if (!strongCode.isNullOrBlank()) "Termo original $strongCode" else transShort,
                    category = "Expositivo",
                    baseReference = refLabel,
                    defaultTranslationId = translationId,
                    introductionRich = verseText.trim(),
                    createdAt = now,
                    updatedAt = now
                )
                val trayItem = OutlineVerseTrayItem(
                    outlineId = 0L,
                    bookId = bookId,
                    chapter = chapter,
                    verseStart = verse,
                    verseEnd = verse,
                    translationId = translationId,
                    translationShortName = transShort,
                    referenceLabel = refLabel,
                    verseText = verseText.trim(),
                    strongCode = strongCode.orEmpty()
                )
                repository.saveOutline(newOutline, emptyList(), listOf(trayItem))
                onShowMessage("Novo esboço criado com $refLabel")
                return@launch
            }
            val savedId = repository.addVerseToOutlineTray(
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verse,
                verseEnd = verse,
                translationId = translationId,
                translationShortName = transShort,
                referenceLabel = refLabel,
                verseText = verseText,
                strongCode = strongCode
            )
            val added = OutlineVerseTrayItem(
                id = savedId,
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verse,
                verseEnd = verse,
                translationId = translationId,
                translationShortName = transShort,
                referenceLabel = refLabel,
                verseText = verseText.trim(),
                strongCode = strongCode.orEmpty()
            )
            syncTrayItemInOpenStates(outlineId, added)
            onShowMessage("$refLabel ($transShort) salvo na caixinha do esboço")
        }
    }

    fun sendMultipleVersesToOutline(outlineId: Long, verses: List<BibleVerse>) {
        if (verses.isEmpty()) return
        scope.launch {
            val sorted = verses.sortedWith(compareBy({ it.bookId }, { it.chapter }, { it.verse }))
            val booksMap = booksProvider().associateBy { it.id }
            val first = sorted.first()
            val last = sorted.last()
            val transShort = translationsProvider().firstOrNull { it.id == first.translationId }?.shortName
                ?: first.translationId
            val header = VerseShareFormatter.formatReferenceHeader(sorted, booksMap, null)
            val body = if (sorted.size == 1) {
                first.text.trim()
            } else {
                sorted.joinToString("\n") { v -> "${v.verse}. ${v.text.trim()}" }
            }
            val savedId = repository.addVerseToOutlineTray(
                outlineId = outlineId,
                bookId = first.bookId,
                chapter = first.chapter,
                verseStart = first.verse,
                verseEnd = last.verse,
                translationId = first.translationId,
                translationShortName = transShort,
                referenceLabel = header,
                verseText = body
            )
            val added = OutlineVerseTrayItem(
                id = savedId,
                outlineId = outlineId,
                bookId = first.bookId,
                chapter = first.chapter,
                verseStart = first.verse,
                verseEnd = last.verse,
                translationId = first.translationId,
                translationShortName = transShort,
                referenceLabel = header,
                verseText = body
            )
            syncTrayItemInOpenStates(outlineId, added)
            onShowMessage("$header ($transShort) salvo na caixinha do esboço")
        }
    }

    fun sendVersionComparisonToOutline(
        outlineId: Long,
        bookId: Int,
        chapter: Int,
        verse: Int,
        comparisons: List<VerseVersionComparison>
    ) {
        if (comparisons.isEmpty()) return
        scope.launch {
            val bookName = booksProvider().firstOrNull { it.id == bookId }?.name ?: "Livro $bookId"
            val refLabel = "$bookName $chapter:$verse"
            val transSummary = comparisons.joinToString("/") { it.translation.shortName }
            val body = comparisons.joinToString("\n") { item ->
                "${item.translation.shortName}: ${item.text}"
            }
            val firstTransId = comparisons.first().translation.id
            val savedId = repository.addVerseToOutlineTray(
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verse,
                verseEnd = verse,
                translationId = firstTransId,
                translationShortName = transSummary,
                referenceLabel = refLabel,
                verseText = body
            )
            val added = OutlineVerseTrayItem(
                id = savedId,
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verse,
                verseEnd = verse,
                translationId = firstTransId,
                translationShortName = transSummary,
                referenceLabel = refLabel,
                verseText = body.trim()
            )
            syncTrayItemInOpenStates(outlineId, added)
            onShowMessage("Comparativo ($transSummary) salvo na caixinha do esboço")
        }
    }

    fun sendCommentaryToOutline(
        outlineId: Long,
        bookId: Int,
        chapter: Int,
        verse: Int,
        commentary: VerseCommentary
    ) {
        scope.launch {
            val bookName = booksProvider().firstOrNull { it.id == bookId }?.name ?: "Livro $bookId"
            val baseRef = "$bookName $chapter:$verse"
            val refLabel = "$baseRef (${commentary.source})"
            val excerpt = "${commentary.title}: ${commentary.content}".trim()
            val primaryTransId = primaryTranslationIdProvider()
            if (outlineId <= 0L) {
                val now = System.currentTimeMillis()
                val newOutline = SermonOutline(
                    title = commentary.title.ifBlank { "Estudo · $baseRef" },
                    subtitle = "Comentário de ${commentary.source}",
                    category = "Expositivo",
                    baseReference = baseRef,
                    defaultTranslationId = primaryTransId,
                    createdAt = now,
                    updatedAt = now
                )
                val topic = OutlineTopic(
                    outlineId = 0L,
                    orderIndex = 0,
                    title = "${commentary.source} · ${commentary.title.ifBlank { baseRef }}",
                    bodyRich = commentary.content.trim()
                )
                val trayItem = OutlineVerseTrayItem(
                    outlineId = 0L,
                    bookId = bookId,
                    chapter = chapter,
                    verseStart = verse,
                    verseEnd = verse,
                    translationId = primaryTransId,
                    translationShortName = commentary.source,
                    referenceLabel = refLabel,
                    verseText = excerpt
                )
                repository.saveOutline(newOutline, listOf(topic), listOf(trayItem))
                onShowMessage("Novo esboço criado com comentário de ${commentary.source}")
                return@launch
            }
            val savedId = repository.addVerseToOutlineTray(
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verse,
                verseEnd = verse,
                translationId = primaryTransId,
                translationShortName = commentary.source,
                referenceLabel = refLabel,
                verseText = excerpt
            )
            val added = OutlineVerseTrayItem(
                id = savedId,
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verse,
                verseEnd = verse,
                translationId = primaryTransId,
                translationShortName = commentary.source,
                referenceLabel = refLabel,
                verseText = excerpt
            )
            syncTrayItemInOpenStates(outlineId, added)
            onShowMessage("Comentário de ${commentary.source} salvo na caixinha do esboço")
        }
    }

    fun sendAllCommentariesToOutline(
        outlineId: Long,
        bookId: Int,
        chapter: Int,
        verse: Int,
        commentaries: List<VerseCommentary>
    ) {
        if (commentaries.isEmpty()) return
        scope.launch {
            val bookName = booksProvider().firstOrNull { it.id == bookId }?.name ?: "Livro $bookId"
            val baseRef = "$bookName $chapter:$verse"
            val primaryTransId = primaryTranslationIdProvider()
            if (outlineId <= 0L) {
                val now = System.currentTimeMillis()
                val sourcesSummary = commentaries.map { it.source }.distinct().joinToString(" · ")
                val newOutline = SermonOutline(
                    title = "Comentários · $baseRef",
                    subtitle = sourcesSummary,
                    category = "Expositivo",
                    baseReference = baseRef,
                    defaultTranslationId = primaryTransId,
                    createdAt = now,
                    updatedAt = now
                )
                val topics = commentaries.mapIndexed { idx, comm ->
                    OutlineTopic(
                        outlineId = 0L,
                        orderIndex = idx,
                        title = "${comm.source} · ${comm.title.ifBlank { baseRef }}",
                        bodyRich = comm.content.trim()
                    )
                }
                val trayItems = commentaries.map { comm ->
                    OutlineVerseTrayItem(
                        outlineId = 0L,
                        bookId = bookId,
                        chapter = chapter,
                        verseStart = verse,
                        verseEnd = verse,
                        translationId = primaryTransId,
                        translationShortName = comm.source,
                        referenceLabel = "$baseRef (${comm.source})",
                        verseText = "${comm.title}: ${comm.content}".trim()
                    )
                }
                repository.saveOutline(newOutline, topics, trayItems)
                onShowMessage("Novo esboço criado com ${commentaries.size} comentário(s) de $baseRef")
                return@launch
            }
            commentaries.forEach { comm ->
                val refLabel = "$baseRef (${comm.source})"
                val excerpt = "${comm.title}: ${comm.content}".trim()
                val savedId = repository.addVerseToOutlineTray(
                    outlineId = outlineId,
                    bookId = bookId,
                    chapter = chapter,
                    verseStart = verse,
                    verseEnd = verse,
                    translationId = primaryTransId,
                    translationShortName = comm.source,
                    referenceLabel = refLabel,
                    verseText = excerpt
                )
                val added = OutlineVerseTrayItem(
                    id = savedId,
                    outlineId = outlineId,
                    bookId = bookId,
                    chapter = chapter,
                    verseStart = verse,
                    verseEnd = verse,
                    translationId = primaryTransId,
                    translationShortName = comm.source,
                    referenceLabel = refLabel,
                    verseText = excerpt
                )
                syncTrayItemInOpenStates(outlineId, added)
            }
            onShowMessage("${commentaries.size} comentário(s) de $baseRef salvo(s) na caixinha do esboço")
        }
    }

    fun sendTheologicalSynthesisToOutline(
        outlineId: Long,
        bookId: Int,
        chapter: Int,
        verse: Int,
        sense: StrongTheologicalSense?,
        interlinearWords: List<InterlinearWord>,
        verseText: String = ""
    ) {
        val matchedTerms = interlinearWords.mapNotNull { word ->
            val dict = TheologicalAndTskCatalog.findDictionaryEntryByStrongCode(word.strongCode)
            val showcase = TheologicalAndTskCatalog.findDailyHighlightByStrongCode(word.strongCode)
            if (dict != null || showcase != null) {
                Triple(
                    word,
                    dict?.termPt ?: "Sentido em Destaque (${showcase?.referenceLabel})",
                    showcase?.originalMeaning ?: dict?.summary.orEmpty()
                )
            } else {
                null
            }
        }.distinctBy { it.second }

        if (sense == null && matchedTerms.isEmpty()) return

        scope.launch {
            val bookName = booksProvider().firstOrNull { it.id == bookId }?.name ?: "Livro $bookId"
            val baseRef = "$bookName $chapter:$verse"
            val refLabel = "$baseRef · Síntese Teológica"
            val primaryTransId = primaryTranslationIdProvider()
            val strongSummary = matchedTerms.map { it.first.strongCode }.distinct().joinToString(", ")

            val body = buildString {
                sense?.let { s ->
                    if (s.title.isNotBlank()) appendLine(s.title)
                    if (s.meaningSummary.isNotBlank()) {
                        appendLine("Síntese: ${s.meaningSummary}")
                    }
                    if (s.theologicalInsight.isNotBlank()) {
                        appendLine()
                        appendLine("Aprofundamento Teológico: ${s.theologicalInsight}")
                    }
                    s.applicationOrContext?.takeIf { it.isNotBlank() }?.let { app ->
                        appendLine()
                        appendLine("Aplicação Prática: $app")
                    }
                }
                if (matchedTerms.isNotEmpty()) {
                    if (isNotEmpty()) appendLine()
                    appendLine("Termos teológicos no original:")
                    matchedTerms.forEach { (w, title, summary) ->
                        appendLine("• ${w.originalText} (${w.transliteration} · ${w.strongCode}) — $title: $summary")
                    }
                }
            }.trim()

            if (outlineId <= 0L) {
                val now = System.currentTimeMillis()
                val outlineTitle = sense?.title?.takeIf { it.isNotBlank() }
                    ?: "Síntese Teológica · $baseRef"
                val intro = buildString {
                    if (verseText.isNotBlank()) appendLine("“${verseText.trim()}” ($baseRef)")
                    sense?.meaningSummary?.takeIf { it.isNotBlank() }?.let {
                        if (isNotEmpty()) appendLine()
                        append(it)
                    }
                }.trim()
                val topics = buildList {
                    var idx = 0
                    sense?.theologicalInsight?.takeIf { it.isNotBlank() }?.let { insight ->
                        add(
                            OutlineTopic(
                                outlineId = 0L,
                                orderIndex = idx++,
                                title = "Aprofundamento Teológico",
                                bodyRich = insight
                            )
                        )
                    }
                    if (matchedTerms.isNotEmpty()) {
                        val termsBlock = matchedTerms.joinToString("\n\n") { (w, title, summary) ->
                            "**${w.originalText}** (${w.transliteration} · ${w.strongCode}) — $title\n$summary"
                        }
                        add(
                            OutlineTopic(
                                outlineId = 0L,
                                orderIndex = idx++,
                                title = "Termos Teológicos no Original",
                                bodyRich = termsBlock
                            )
                        )
                    }
                    if (isEmpty() && sense != null) {
                        add(
                            OutlineTopic(
                                outlineId = 0L,
                                orderIndex = 0,
                                title = "Síntese Doutrinária",
                                bodyRich = sense.meaningSummary
                            )
                        )
                    }
                }
                val newOutline = SermonOutline(
                    title = outlineTitle,
                    subtitle = sense?.sourceLabel?.takeIf { it.isNotBlank() } ?: "Síntese Teológica",
                    category = "Expositivo",
                    baseReference = baseRef,
                    defaultTranslationId = primaryTransId,
                    introductionRich = intro,
                    conclusionRich = sense?.applicationOrContext.orEmpty().trim(),
                    createdAt = now,
                    updatedAt = now
                )
                val trayItem = OutlineVerseTrayItem(
                    outlineId = 0L,
                    bookId = bookId,
                    chapter = chapter,
                    verseStart = verse,
                    verseEnd = verse,
                    translationId = primaryTransId,
                    translationShortName = "Síntese Teológica",
                    referenceLabel = refLabel,
                    verseText = body,
                    strongCode = strongSummary
                )
                repository.saveOutline(newOutline, topics, listOf(trayItem))
                onShowMessage("Novo esboço criado com a síntese teológica de $baseRef")
                return@launch
            }

            val savedId = repository.addVerseToOutlineTray(
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verse,
                verseEnd = verse,
                translationId = primaryTransId,
                translationShortName = "Síntese Teológica",
                referenceLabel = refLabel,
                verseText = body,
                strongCode = strongSummary.takeIf { it.isNotBlank() }
            )
            val added = OutlineVerseTrayItem(
                id = savedId,
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verse,
                verseEnd = verse,
                translationId = primaryTransId,
                translationShortName = "Síntese Teológica",
                referenceLabel = refLabel,
                verseText = body,
                strongCode = strongSummary
            )
            syncTrayItemInOpenStates(outlineId, added)
            onShowMessage("Síntese teológica de $baseRef salva na caixinha do esboço")
        }
    }

    fun sendStrongTheologicalSenseToOutline(
        outlineId: Long,
        strongCode: String,
        lemma: String,
        transliteration: String,
        sense: StrongTheologicalSense,
        bookId: Int,
        chapter: Int,
        verse: Int
    ) {
        scope.launch {
            val primaryTransId = primaryTranslationIdProvider()
            val refLabel = "Sentido Teológico · $strongCode ($lemma)"
            val body = buildString {
                appendLine("$lemma${if (transliteration.isNotBlank()) " ($transliteration)" else ""} · $strongCode")
                if (sense.title.isNotBlank()) appendLine(sense.title)
                if (sense.meaningSummary.isNotBlank()) appendLine("Síntese: ${sense.meaningSummary}")
                if (sense.theologicalInsight.isNotBlank()) {
                    appendLine()
                    appendLine("Aprofundamento: ${sense.theologicalInsight}")
                }
                sense.applicationOrContext?.takeIf { it.isNotBlank() }?.let { app ->
                    appendLine()
                    appendLine("Aplicação: $app")
                }
            }.trim()

            if (outlineId <= 0L) {
                val now = System.currentTimeMillis()
                val newOutline = SermonOutline(
                    title = "${sense.title.ifBlank { lemma }} ($strongCode)",
                    subtitle = "$lemma${if (transliteration.isNotBlank()) " · $transliteration" else ""}",
                    category = "Temático",
                    baseReference = sense.relatedReferenceLabel.orEmpty(),
                    defaultTranslationId = primaryTransId,
                    introductionRich = sense.meaningSummary.trim(),
                    conclusionRich = sense.applicationOrContext.orEmpty().trim(),
                    createdAt = now,
                    updatedAt = now
                )
                val topics = if (sense.theologicalInsight.isNotBlank()) {
                    listOf(
                        OutlineTopic(
                            outlineId = 0L,
                            orderIndex = 0,
                            title = "Sentido Teológico no Original ($strongCode)",
                            bodyRich = sense.theologicalInsight.trim()
                        )
                    )
                } else {
                    emptyList()
                }
                val trayItem = OutlineVerseTrayItem(
                    outlineId = 0L,
                    bookId = bookId,
                    chapter = chapter,
                    verseStart = verse,
                    verseEnd = verse,
                    translationId = primaryTransId,
                    translationShortName = "Sentido Teológico",
                    referenceLabel = refLabel,
                    verseText = body,
                    strongCode = strongCode
                )
                repository.saveOutline(newOutline, topics, listOf(trayItem))
                onShowMessage("Novo esboço criado com o sentido teológico de $strongCode")
                return@launch
            }

            val savedId = repository.addVerseToOutlineTray(
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verse,
                verseEnd = verse,
                translationId = primaryTransId,
                translationShortName = "Sentido Teológico",
                referenceLabel = refLabel,
                verseText = body,
                strongCode = strongCode
            )
            val added = OutlineVerseTrayItem(
                id = savedId,
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verse,
                verseEnd = verse,
                translationId = primaryTransId,
                translationShortName = "Sentido Teológico",
                referenceLabel = refLabel,
                verseText = body,
                strongCode = strongCode
            )
            syncTrayItemInOpenStates(outlineId, added)
            onShowMessage("Sentido teológico ($strongCode) salvo na caixinha do esboço")
        }
    }

    fun sendTheologicalDictionaryEntryToOutline(
        outlineId: Long,
        entry: TheologicalDictionaryEntry
    ) {
        scope.launch {
            val (curBookId, curChapter) = currentLocationProvider()
            val firstPassage = entry.keyPassages.firstOrNull()
            val bookId = firstPassage?.bookId ?: curBookId
            val chapter = firstPassage?.chapter ?: curChapter
            val verse = firstPassage?.verse ?: 1
            val refLabel = "Dicionário · ${entry.termPt}"
            val primaryTransId = primaryTranslationIdProvider()
            val body = buildString {
                append("${entry.termPt} (${entry.category})")
                if (entry.originalTerms.isNotBlank()) {
                    append("\nOriginais: ${entry.originalTerms}")
                }
                append("\n\nSíntese: ${entry.summary}")
                if (entry.biblicalTheology.isNotBlank()) {
                    append("\n\nTeologia Bíblica: ${entry.biblicalTheology}")
                }
                if (entry.homileticalApplication.isNotBlank()) {
                    append("\n\nAplicação: ${entry.homileticalApplication}")
                }
                if (entry.keyPassages.isNotEmpty()) {
                    append("\n\nPassagens-chave: ${entry.keyPassages.joinToString(", ") { it.label }}")
                }
            }.trim()
            val strongSummary = entry.strongCodes.joinToString(", ")
            if (outlineId <= 0L) {
                val now = System.currentTimeMillis()
                val newOutline = SermonOutline(
                    title = entry.termPt,
                    subtitle = entry.originalTerms.ifBlank { entry.category },
                    category = "Temático",
                    baseReference = entry.keyPassages.firstOrNull()?.label.orEmpty(),
                    defaultTranslationId = primaryTransId,
                    introductionRich = entry.summary.trim(),
                    conclusionRich = entry.homileticalApplication.trim(),
                    createdAt = now,
                    updatedAt = now
                )
                val topics = buildList {
                    if (entry.biblicalTheology.isNotBlank()) {
                        add(
                            OutlineTopic(
                                outlineId = 0L,
                                orderIndex = 0,
                                title = "Teologia Bíblica",
                                bodyRich = entry.biblicalTheology.trim()
                            )
                        )
                    }
                    if (entry.keyPassages.isNotEmpty()) {
                        add(
                            OutlineTopic(
                                outlineId = 0L,
                                orderIndex = size,
                                title = "Passagens-Chave",
                                bodyRich = entry.keyPassages.joinToString("\n") { p ->
                                    "• ${p.label}: “${p.previewPt}”"
                                }
                            )
                        )
                    }
                }
                val trayItem = OutlineVerseTrayItem(
                    outlineId = 0L,
                    bookId = bookId,
                    chapter = chapter,
                    verseStart = verse,
                    verseEnd = verse,
                    translationId = primaryTransId,
                    translationShortName = entry.category,
                    referenceLabel = refLabel,
                    verseText = body,
                    strongCode = strongSummary
                )
                repository.saveOutline(newOutline, topics, listOf(trayItem))
                onShowMessage("Novo esboço criado com verbete “${entry.termPt}”")
                return@launch
            }
            val savedId = repository.addVerseToOutlineTray(
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verse,
                verseEnd = verse,
                translationId = primaryTransId,
                translationShortName = entry.category,
                referenceLabel = refLabel,
                verseText = body,
                strongCode = strongSummary.takeIf { it.isNotBlank() }
            )
            val added = OutlineVerseTrayItem(
                id = savedId,
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verse,
                verseEnd = verse,
                translationId = primaryTransId,
                translationShortName = entry.category,
                referenceLabel = refLabel,
                verseText = body,
                strongCode = strongSummary
            )
            syncTrayItemInOpenStates(outlineId, added)
            onShowMessage("Verbete “${entry.termPt}” salvo na caixinha do esboço")
        }
    }

    fun sendStrongComparisonToOutline(outlineId: Long) {
        val state = strongComparisonProvider()
        val termA = state.termA ?: return
        val termB = state.termB ?: return
        scope.launch {
            val (curBookId, curChapter) = currentLocationProvider()
            val firstHit = state.cooccurrences.firstOrNull()
            val bookId = firstHit?.bookId ?: curBookId
            val chapter = firstHit?.chapter ?: curChapter
            val verse = firstHit?.verse ?: 1
            val refLabel = "Comparativo Strong · ${termA.code} × ${termB.code}"
            val primaryTransId = primaryTranslationIdProvider()
            val glossA = termA.topGlosses.take(4).joinToString(", ") { it.glossPt }
            val glossB = termB.topGlosses.take(4).joinToString(", ") { it.glossPt }
            val body = buildString {
                append("${termA.displayLemma} (${termA.displayTransliteration} · ${termA.code}) — ${termA.totalOccurrences}x")
                if (!termA.entry?.shortDef.isNullOrBlank()) append("\nSignificado: ${termA.entry?.shortDef}")
                if (glossA.isNotBlank()) append("\nGlosas principais: $glossA")
                append("\n\nVS\n\n")
                append("${termB.displayLemma} (${termB.displayTransliteration} · ${termB.code}) — ${termB.totalOccurrences}x")
                if (!termB.entry?.shortDef.isNullOrBlank()) append("\nSignificado: ${termB.entry?.shortDef}")
                if (glossB.isNotBlank()) append("\nGlosas principais: $glossB")
                if (state.cooccurrenceTotalCount > 0) {
                    val sampleRefs = state.cooccurrences.take(5).joinToString(", ") { it.referenceLabel }
                    append("\n\nCoocorrências no mesmo versículo (${state.cooccurrenceTotalCount}x): $sampleRefs")
                }
            }.trim()
            val combinedCodes = "${termA.code}, ${termB.code}"
            val savedId = repository.addVerseToOutlineTray(
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verse,
                verseEnd = verse,
                translationId = primaryTransId,
                translationShortName = "Strong",
                referenceLabel = refLabel,
                verseText = body,
                strongCode = combinedCodes
            )
            val added = OutlineVerseTrayItem(
                id = savedId,
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verse,
                verseEnd = verse,
                translationId = primaryTransId,
                translationShortName = "Strong",
                referenceLabel = refLabel,
                verseText = body,
                strongCode = combinedCodes
            )
            syncTrayItemInOpenStates(outlineId, added)
            onShowMessage("Comparativo ${termA.code} × ${termB.code} salvo na caixinha do esboço")
        }
    }

    suspend fun loadVerseTextForRef(
        refCode: String,
        outlineDefaultTranslationId: String? = null
    ): Pair<String, String>? {
        val parsed = LexicalDiffEngine.parseOutlineReference(refCode) ?: return null
        val primaryTransId = primaryTranslationIdProvider()
        val preferredTransId = parsed.translationId
            ?: outlineDefaultTranslationId?.takeIf { it.isNotBlank() }
            ?: primaryTransId
        val verse = repository.getSingleVerse(preferredTransId, parsed.bookId, parsed.chapter, parsed.verse)
            ?: repository.getSingleVerse(primaryTransId, parsed.bookId, parsed.chapter, parsed.verse)
            ?: repository.getSingleVerse(EmetSeedCatalog.DEFAULT_TRANSLATION_ID, parsed.bookId, parsed.chapter, parsed.verse)
            ?: return null
        val bookName = booksProvider().firstOrNull { it.id == parsed.bookId }?.name ?: "Livro ${parsed.bookId}"
        val tr = translationsProvider().firstOrNull { it.id == verse.translationId }
        val transLabel = if (tr != null) "${tr.shortName} · ${tr.fullName}" else verse.translationId
        return "$bookName ${parsed.chapter}:${parsed.verse} · $transLabel" to verse.text
    }

    suspend fun loadBasePassageForOutline(
        baseReference: String,
        outlineDefaultTranslationId: String? = null
    ): Pair<String, String>? = withContext(Dispatchers.IO) {
        val raw = baseReference.trim()
        if (raw.isBlank()) return@withContext null

        if (LexicalDiffEngine.parseOutlineReference(raw) != null) {
            return@withContext loadVerseTextForRef(raw, outlineDefaultTranslationId)
        }

        val spec = BibleReferenceParser.parseBasePassageSpec(raw, booksProvider()) ?: return@withContext null
        val primaryTransId = primaryTranslationIdProvider()
        val preferredTransId = outlineDefaultTranslationId?.takeIf { it.isNotBlank() } ?: primaryTransId
        val chapterVerses = repository.observeChapterVerses(preferredTransId, spec.book.id, spec.chapter).first()
            .ifEmpty { repository.observeChapterVerses(primaryTransId, spec.book.id, spec.chapter).first() }
            .ifEmpty { repository.observeChapterVerses(EmetSeedCatalog.DEFAULT_TRANSLATION_ID, spec.book.id, spec.chapter).first() }
        if (chapterVerses.isEmpty()) return@withContext null

        val selectedVerses = when {
            spec.startVerse != null && spec.endVerse != null ->
                chapterVerses.filter { it.verse in spec.startVerse..spec.endVerse }.take(25)
            spec.startVerse != null ->
                chapterVerses.filter { it.verse == spec.startVerse }
            else ->
                chapterVerses.take(15)
        }
        if (selectedVerses.isEmpty()) return@withContext null

        val transId = selectedVerses.first().translationId
        val tr = translationsProvider().firstOrNull { it.id == transId }
        val transLabel = tr?.shortName ?: transId
        val rangeLabel = VerseShareFormatter.formatVerseRange(selectedVerses.map { it.verse })
        val header = "${spec.book.name} ${spec.chapter}:$rangeLabel · $transLabel"
        val body = if (selectedVerses.size == 1) {
            selectedVerses.first().text.trim()
        } else {
            selectedVerses.joinToString("\n") { v -> "${v.verse}. ${v.text.trim()}" }
        }
        header to body
    }
}

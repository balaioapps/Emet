package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.EmetDatabase
import com.example.data.local.EmetSeedCatalog
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.ChapterReadProgress
import com.example.data.model.CrossReference
import com.example.data.model.DatabaseStats
import com.example.data.model.EmetAppTheme
import com.example.data.model.HighlightTheme
import com.example.data.model.InterlinearWord
import com.example.data.model.NotebookExportScope
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineVerseTrayItem
import com.example.data.model.OutlineWithTopics
import com.example.data.model.PassageHistoryEntry
import com.example.data.model.PreachingScheduleEntry
import com.example.data.model.PulpitViewMode
import com.example.data.model.ReaderFontStyle
import com.example.data.model.ReaderHorizontalMargin
import com.example.data.model.ReaderLayoutStyle
import com.example.data.model.ReaderLineSpacing
import com.example.data.model.ReaderTextAlignment
import com.example.data.model.ReadingMode
import com.example.data.model.ReadingPlanDay
import com.example.data.model.SermonOutline
import com.example.data.model.SermonSeries
import com.example.data.model.StrongEntry
import com.example.data.model.StudyResetSelection
import com.example.data.model.VerseBookmark
import com.example.data.model.VerseCommentary
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.data.model.VerseVersionComparison
import com.example.data.model.makeVerseKey
import com.example.data.repository.AssistantHistorySnapshot
import com.example.data.repository.AssistantHistoryStore
import com.example.data.repository.EmetRepository
import com.example.data.repository.ImageStudioPreferences
import com.example.data.repository.ReaderPreferences
import com.example.data.repository.SavedAssistantSession
import com.example.domain.BundledBiblesIndexProgress
import com.example.domain.ChapterTtsController
import com.example.domain.CollaborativeStudyPackage
import com.example.domain.DailyDevotionalEntry
import com.example.domain.DailyReadingReminderScheduler
import com.example.domain.DailyVerseShowcase
import com.example.domain.DeviceCalendarUiState
import com.example.domain.DevotionalCatalog
import com.example.domain.DevotionalOutlineConverter
import com.example.domain.DevotionalPeriod
import com.example.domain.GitHubCatalogItem
import com.example.domain.ImportOutcome
import com.example.domain.LexicalDiffEngine
import com.example.domain.AssistantAnswerPayload
import com.example.domain.AssistantConversationContext
import com.example.domain.AssistantMessage
import com.example.domain.AssistantModelStatus
import com.example.domain.AssistantNoteDraft
import com.example.domain.AssistantOutlineConverter
import com.example.domain.GraniteModelDownloadState
import com.example.domain.GraniteModelManager
import com.example.domain.MeteredNetworkRequiresConfirmationException
import com.example.domain.PtBrLiteRtNeuralEngine
import com.example.domain.ExtractedSourceKind
import com.example.domain.LuminaCommandAction
import com.example.domain.OfflineBiblicalAssistantEngine
import com.example.domain.OfflineDocumentTextExtractor
import com.example.domain.OfflineOutlineStructurer
import com.example.domain.PortugueseTranslator
import com.example.domain.ReadingPlanScheduleHelper
import com.example.domain.RichTextEngine
import com.example.domain.StrongComparisonUiState
import com.example.domain.StrongImageInfo
import com.example.domain.StructuredOutlinePreview
import com.example.domain.StudyExportRequest
import com.example.domain.StudyExportScope
import com.example.domain.StudyImportPreview
import com.example.domain.StudyMergeStrategy
import com.example.domain.TheologicalAndTskCatalog
import com.example.domain.TheologicalDictionaryEntry
import com.example.domain.TheologicalSynthesisPayload
import com.example.domain.TheologicalSynthesisVideoBuilder
import com.example.domain.TtsPlaybackState
import com.example.domain.TtsSleepTimerOption
import com.example.domain.VerseImageOutputFormat
import com.example.domain.VoiceDownloadState
import com.example.domain.VoiceModelManager
import com.example.widget.EmetDailyVerseWidgetProvider
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class EmetViewModel(application: Application) : AndroidViewModel(application) {

    private val database = EmetDatabase.getInstance(application)
    private val repository = EmetRepository(application, database.emetDao())
    private val assistantHistoryStore = AssistantHistoryStore(application)
    private val voiceModelManager = VoiceModelManager(application)
    private val ttsController = ChapterTtsController(application, voiceModelManager)
    val ttsState: StateFlow<TtsPlaybackState> = ttsController.state
    val voiceDownloadState: StateFlow<VoiceDownloadState> = voiceModelManager.state

    private val _isSeeded = MutableStateFlow(false)

    // Rotation-safe top-level navigation state
    private val _activeTab = MutableStateFlow(EmetNavTab.HOME)
    val activeTab: StateFlow<EmetNavTab> = _activeTab.asStateFlow()
    private val tabBackStack = ArrayDeque<EmetNavTab>()
    private val _canPopTab = MutableStateFlow(false)
    val canPopTab: StateFlow<Boolean> = _canPopTab.asStateFlow()

    data class SnackbarActionPayload(
        val id: Long,
        val message: String,
        val actionLabel: String? = null,
        val onAction: (() -> Unit)? = null
    )

    private var nextSnackbarId = 1L
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()
    private val _snackbarEvent = MutableStateFlow<SnackbarActionPayload?>(null)
    val snackbarEvent: StateFlow<SnackbarActionPayload?> = _snackbarEvent.asStateFlow()

    private val translatedChapterKeys = mutableSetOf<String>()
    @Volatile
    private var activeTranslatingChapterKey: String? = null
    private var chapterTranslationJob: Job? = null

    // Back / Forward Passage History Stack (in-session + persisted recent list)
    private val historyStack = mutableListOf<Triple<Int, Int, Int?>>()
    private var historyIndex = -1
    private val _historyNavState = MutableStateFlow(HistoryNavigationState())
    val historyNavState: StateFlow<HistoryNavigationState> = _historyNavState.asStateFlow()

    private var nextVerseScrollRequestId = 1L
    private val _pendingVerseScroll = MutableStateFlow<PendingVerseScroll?>(null)
    val pendingVerseScroll: StateFlow<PendingVerseScroll?> = _pendingVerseScroll.asStateFlow()

    // Multi-Translation Chapter Comparator
    private val _comparatorState = MutableStateFlow(ChapterComparatorState())
    val comparatorState: StateFlow<ChapterComparatorState> = _comparatorState.asStateFlow()

    // Offline 366-Day Spurgeon Devotional State
    private val _devotionalInternal = MutableStateFlow(DevotionalInternalState())
    private val _resolvedDevotionalVerse = MutableStateFlow("" to "")

    // Offline Biblical Study Assistant State (100% local, zero cloud)
    private val _assistantMessages = MutableStateFlow<List<AssistantMessage>>(emptyList())
    val assistantMessages: StateFlow<List<AssistantMessage>> = _assistantMessages.asStateFlow()
    private val _assistantBusy = MutableStateFlow(false)
    val assistantBusy: StateFlow<Boolean> = _assistantBusy.asStateFlow()
    private val _assistantContext = MutableStateFlow(AssistantConversationContext())
    val assistantContext: StateFlow<AssistantConversationContext> = _assistantContext.asStateFlow()
    private val _assistantSavedSessions = MutableStateFlow<List<SavedAssistantSession>>(emptyList())
    val assistantSavedSessions: StateFlow<List<SavedAssistantSession>> = _assistantSavedSessions.asStateFlow()
    private val _activeAssistantSessionId = MutableStateFlow<String?>(null)
    val activeAssistantSessionId: StateFlow<String?> = _activeAssistantSessionId.asStateFlow()
    val assistantModelStatus: StateFlow<AssistantModelStatus> = PtBrLiteRtNeuralEngine.status
    val graniteModelState: StateFlow<GraniteModelDownloadState> = GraniteModelManager.state
    val graniteIndexProgress: StateFlow<Float> = PtBrLiteRtNeuralEngine.graniteIndexProgress
    private var graniteModelJob: Job? = null
    private var nextAssistantMsgId = 1L
    private var activeAssistantJob: Job? = null
    private var assistantGeneration = 0L

    // Rotation-safe Smart Document/Image -> Outline Importer state
    private val _smartImporterPreview = MutableStateFlow<StructuredOutlinePreview?>(null)
    val smartImporterPreview: StateFlow<StructuredOutlinePreview?> = _smartImporterPreview.asStateFlow()
    private val _smartImporterBusy = MutableStateFlow(false)
    val smartImporterBusy: StateFlow<Boolean> = _smartImporterBusy.asStateFlow()
    private val _smartImporterStatus = MutableStateFlow("")
    val smartImporterStatus: StateFlow<String> = _smartImporterStatus.asStateFlow()
    private val _smartImporterError = MutableStateFlow<String?>(null)
    val smartImporterError: StateFlow<String?> = _smartImporterError.asStateFlow()

    val books: StateFlow<List<BibleBook>> = repository.observeBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val translations: StateFlow<List<BibleTranslation>> = repository.observeTranslations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val commentarySources: StateFlow<Set<String>> = repository.observeCommentarySources()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val allStrongEntries: StateFlow<List<StrongEntry>> = repository.observeAllStrongEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOutlines: StateFlow<List<OutlineWithTopics>> = repository.observeAllOutlines()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSeries: StateFlow<List<SermonSeries>> = repository.observeAllSermonSeries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preachingSchedule: StateFlow<List<PreachingScheduleEntry>> = repository.observeAllPreachingSchedule()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allNotes: StateFlow<List<VerseNote>> = repository.observeAllNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHighlights: StateFlow<List<VerseHighlight>> = repository.observeAllHighlights()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readingPlanDays: StateFlow<List<ReadingPlanDay>> = repository.observeAllReadingPlanDays()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completedChapters: StateFlow<List<ChapterReadProgress>> = repository.observeAllCompletedChapters()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val passageHistory: StateFlow<List<PassageHistoryEntry>> = repository.observePassageHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBookmarks: StateFlow<List<VerseBookmark>> = repository.observeAllBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val databaseStats: StateFlow<DatabaseStats> = repository.observeDatabaseStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DatabaseStats())

    private val readerPrefs = repository.readerPreferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReaderPreferences())

    val bundledBiblesProgress: StateFlow<BundledBiblesIndexProgress> =
        repository.observeBundledBiblesProgress()

    /**
     * All core PT-BR Bibles and studies are bundled offline inside the app package,
     * so the app unlocks immediately as soon as local seeding completes.
     */
    val isFullLibraryInstalled: StateFlow<Boolean> = _isSeeded.asStateFlow()

    private val chapterContentFlow = readerPrefs.flatMapLatest { prefs ->
        if (!repository.isBookInterlinearReady(prefs.bookId)) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.ensureBookInterlinearReady(prefs.bookId)
            }
        }

        val effectivePrimaryId = when {
            prefs.bookId <= 39 && prefs.primaryTranslationId == EmetSeedCatalog.SBLGNT_ID -> EmetSeedCatalog.WLC_ID
            prefs.bookId > 39 && prefs.primaryTranslationId == EmetSeedCatalog.WLC_ID -> EmetSeedCatalog.SBLGNT_ID
            else -> prefs.primaryTranslationId
        }
        val effectiveSecondaryId = when {
            prefs.bookId <= 39 && prefs.secondaryTranslationId == EmetSeedCatalog.SBLGNT_ID -> EmetSeedCatalog.WLC_ID
            prefs.bookId > 39 && prefs.secondaryTranslationId == EmetSeedCatalog.WLC_ID -> EmetSeedCatalog.SBLGNT_ID
            else -> prefs.secondaryTranslationId
        }

        if (!repository.isBundledTranslationReady(effectivePrimaryId)) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.ensureBundledTranslationReady(effectivePrimaryId)
            }
        }
        if (!repository.isBundledTranslationReady(effectiveSecondaryId)) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.ensureBundledTranslationReady(effectiveSecondaryId)
            }
        }

        val primaryFlow = repository.observeChapterVerses(effectivePrimaryId, prefs.bookId, prefs.chapter)
        val kjfFallbackFlow = repository.observeChapterVerses(EmetSeedCatalog.DEFAULT_TRANSLATION_ID, prefs.bookId, prefs.chapter)
        val secondaryFlow = repository.observeChapterVerses(effectiveSecondaryId, prefs.bookId, prefs.chapter)
        val interlinearFlow = repository.observeChapterInterlinear(prefs.bookId, prefs.chapter)
        val highlightsFlow = repository.observeChapterHighlights(prefs.bookId, prefs.chapter)
        val notesFlow = repository.observeChapterNotes(prefs.bookId, prefs.chapter)
        val crossRefsFlow = repository.observeChapterCrossReferences(prefs.bookId, prefs.chapter)
        val chaptersFlow = repository.observeAvailableChapters(effectivePrimaryId, prefs.bookId)
        val chaptersByBookFlow = repository.observeAvailableChaptersByBook(effectivePrimaryId)
        val availBooksFlow = repository.observeAvailableBookIds(effectivePrimaryId)
        val commentariesFlow = repository.observeChapterCommentaries(prefs.bookId, prefs.chapter)

        val readyBooksFlow = repository.observeReadyInterlinearBooks().map { prefs.bookId in it }

        val part1 = combine(primaryFlow, kjfFallbackFlow, secondaryFlow, interlinearFlow, highlightsFlow) { p, kjf, s, i, h ->
            ChapterPart1(if (p.isNotEmpty()) p else kjf, s, i, h)
        }
        val part2 = combine(notesFlow, crossRefsFlow, chaptersFlow, availBooksFlow) { n, x, ch, ab ->
            ChapterPart2(n, x, ch, ab)
        }
        val part3 = combine(commentariesFlow, chaptersByBookFlow, readyBooksFlow) { c, map, bookReady ->
            ChapterPart3(c, map, bookReady)
        }
        combine(part1, part2, part3) { p1, p2, p3 -> Triple(p1, p2, p3) }
    }

    val readerState: StateFlow<ReaderUiState> = combine(
        _isSeeded,
        readerPrefs,
        translations,
        books,
        chapterContentFlow
    ) { seeded, prefs, trans, bookList, (p1, p2, p3) ->
        val maxVerse = maxOf(
            p1.primaryVerses.maxOfOrNull { it.verse } ?: 0,
            p3.commentaries.filter { it.chapter == prefs.chapter }.maxOfOrNull { it.verse } ?: 0,
            1
        )
        val resolvedCommentariesMap = com.example.domain.PericopeRangeResolver.resolveChapterCommentaries(
            bookId = prefs.bookId,
            chapter = prefs.chapter,
            rawCommentaries = p3.commentaries,
            maxVerseInChapter = maxVerse
        )
        ReaderUiState(
            isReady = seeded && bookList.isNotEmpty(),
            preferences = prefs,
            translations = trans,
            books = bookList,
            availableBookIds = p2.availableBookIds.toSet(),
            availableChapters = p2.availableChapters,
            availableChaptersByBook = p3.availableChaptersByBook,
            currentBook = bookList.firstOrNull { it.id == prefs.bookId },
            primaryVerses = p1.primaryVerses,
            secondaryVerses = p1.secondaryVerses,
            interlinearByVerse = p1.interlinear.groupBy { it.verse },
            isBookInterlinearReady = p3.isBookInterlinearReady || p1.interlinear.isNotEmpty(),
            highlightsByVerse = p1.highlights.associateBy { it.verse },
            notesByVerse = p2.notes.groupBy { it.verse },
            crossRefsByVerse = p2.crossRefs.groupBy { it.fromVerse },
            commentariesByVerse = resolvedCommentariesMap.mapValues { (_, items) -> items.map { it.commentary } },
            commentaryContextByVerse = resolvedCommentariesMap
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReaderUiState())

    private val lexiconCoordinator = LexiconAndStrongCoordinator(
        scope = viewModelScope,
        repository = repository,
        readerStateProvider = { readerState.value },
        booksProvider = { books.value },
        translationsProvider = { translations.value },
        primaryTranslationIdProvider = { readerPrefs.value.primaryTranslationId },
        favoriteStrongCodesProvider = { readerPrefs.value.favoriteStrongCodes },
        allStrongEntriesProvider = { allStrongEntries.value },
        onShowMessage = ::showMessage
    )

    private val sermonCoordinator = SermonAndPulpitCoordinator(
        scope = viewModelScope,
        repository = repository,
        booksProvider = { books.value },
        translationsProvider = { translations.value },
        primaryTranslationIdProvider = { readerPrefs.value.primaryTranslationId },
        currentLocationProvider = { readerPrefs.value.bookId to readerPrefs.value.chapter },
        strongComparisonProvider = { lexiconCoordinator.strongComparisonState.value },
        onShowMessage = ::showMessage,
        onShowUndoMessage = ::showUndoMessage
    )

    private val libraryCoordinator = LibraryAndExportCoordinator(
        application = application,
        scope = viewModelScope,
        repository = repository,
        booksProvider = { books.value },
        translationsProvider = { translations.value },
        commentarySourcesProvider = { commentarySources.value },
        databaseStatsProvider = { databaseStats.value },
        allOutlinesProvider = { allOutlines.value },
        allSeriesProvider = { allSeries.value },
        allNotesProvider = { allNotes.value },
        allHighlightsProvider = { allHighlights.value },
        primaryTranslationIdProvider = { readerPrefs.value.primaryTranslationId },
        collaboratorNameProvider = { readerPrefs.value.collaboratorName },
        onShowMessage = ::showMessage,
        onSetPrimaryTranslation = ::setPrimaryTranslation,
        onRefreshLexiconSearch = { lexiconCoordinator.refreshLexiconSearch() },
        onSeriesImported = {
            seriesAndScheduleCoordinator.selectOutlinesHubTab(OutlinesHubTab.SERIES)
        }
    )

    private val seriesAndScheduleCoordinator = SeriesAndScheduleCoordinator(
        application = application,
        scope = viewModelScope,
        repository = repository,
        allOutlinesProvider = { allOutlines.value },
        allSeriesProvider = { allSeries.value },
        onShowMessage = ::showMessage
    )

    private val luminaController = LuminaBridgeController(
        application = application,
        scope = viewModelScope,
        repository = repository,
        booksProvider = { books.value },
        translationsProvider = { translations.value },
        primaryTranslationIdProvider = { readerPrefs.value.primaryTranslationId },
        collaboratorNameProvider = { readerPrefs.value.collaboratorName },
        onShowMessage = ::showMessage
    )

    val luminaState: StateFlow<LuminaUiState> = luminaController.state

    val activeOutlinesHubTab: StateFlow<OutlinesHubTab> = seriesAndScheduleCoordinator.activeOutlinesHubTab
    val deviceCalendarState: StateFlow<DeviceCalendarUiState> = seriesAndScheduleCoordinator.deviceCalendarState

    val selectedStudyVerse: StateFlow<BibleVerse?> = lexiconCoordinator.selectedStudyVerse
    val selectedVerseVersions: StateFlow<List<VerseVersionComparison>> = lexiconCoordinator.selectedVerseVersions
    val selectedVerseCrossRefTexts: StateFlow<Map<String, String>> = lexiconCoordinator.selectedVerseCrossRefTexts
    val strongSheet: StateFlow<StrongSheetState?> = lexiconCoordinator.strongSheet
    val strongComparisonState: StateFlow<StrongComparisonUiState> = lexiconCoordinator.strongComparisonState
    val lexiconState: StateFlow<LexiconSearchState> = lexiconCoordinator.lexiconState
    val isTranslatingStudy: StateFlow<Boolean> = lexiconCoordinator.isTranslatingStudy

    val pulpitSession: StateFlow<PulpitSessionState> = sermonCoordinator.pulpitSession
    val outlineDraft: StateFlow<OutlineEditorDraftState> = sermonCoordinator.outlineDraft
    val editorBiblePane: StateFlow<EditorBiblePaneState> = sermonCoordinator.editorBiblePane

    val isImporting: StateFlow<Boolean> = libraryCoordinator.isImporting
    val importProgressText: StateFlow<String> = libraryCoordinator.importProgressText
    val lastImportOutcome: StateFlow<ImportOutcome?> = libraryCoordinator.lastImportOutcome
    val libraryDownloadState: StateFlow<LibraryDownloadUiState> = libraryCoordinator.libraryDownloadState
    val completedStudyItemIds: StateFlow<Set<String>> = libraryCoordinator.completedStudyItemIds
    val studyExportRequest: StateFlow<StudyExportRequest?> = libraryCoordinator.studyExportRequest
    val pendingStudyImport: StateFlow<StudyImportPreview?> = libraryCoordinator.pendingStudyImport
    val isProcessingStudyPackage: StateFlow<Boolean> = libraryCoordinator.isProcessingStudyPackage

    val devotionalState: StateFlow<DevotionalUiState> = combine(
        _devotionalInternal,
        readerPrefs,
        _resolvedDevotionalVerse
    ) { internal, prefs, (resolvedText, resolvedTrans) ->
        val selectedEntry = DevotionalCatalog.findEntryForDate(
            entries = internal.allEntries,
            dateKey = internal.selectedDateKey,
            period = internal.selectedPeriod
        )
        val filtered = DevotionalCatalog.filterEntries(
            entries = internal.allEntries,
            monthFilter = internal.monthFilter,
            query = internal.searchQuery,
            periodFilter = internal.explorerPeriodFilter
        )
        val fallbackQuote = selectedEntry?.keyVerseQuotePt.orEmpty()
        val effectiveDateKey = selectedEntry?.dateKey ?: internal.selectedDateKey
        val canShowSuggestion = internal.showNightVigilSuggestion &&
            internal.selectedPeriod == DevotionalPeriod.MORNING &&
            !prefs.nightVigilPromptDismissed &&
            effectiveDateKey !in prefs.readEveningDevotionalKeys
        DevotionalUiState(
            isOpen = internal.isOpen,
            isLoading = internal.isLoading,
            allEntries = internal.allEntries,
            todayDateKey = internal.todayDateKey,
            selectedDateKey = effectiveDateKey,
            selectedPeriod = selectedEntry?.period ?: internal.selectedPeriod,
            selectedEntry = selectedEntry,
            resolvedBibleVerseText = resolvedText.ifBlank { fallbackQuote },
            resolvedTranslationShortName = resolvedTrans.ifBlank { "KJF" },
            readDateKeys = prefs.readDevotionalKeys,
            readEveningDateKeys = prefs.readEveningDevotionalKeys,
            nightVigilEnabled = prefs.nightVigilEnabled,
            nightVigilPromptDismissed = prefs.nightVigilPromptDismissed,
            showNightVigilSuggestion = canShowSuggestion,
            devotionalFontSizeSp = prefs.devotionalFontSizeSp,
            monthFilter = internal.monthFilter,
            explorerPeriodFilter = internal.explorerPeriodFilter,
            searchQuery = internal.searchQuery,
            filteredEntries = filtered,
            previewOutline = internal.previewOutline
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DevotionalUiState())

    init {
        PortugueseTranslator.init(application)
        viewModelScope.launch {
            val prefs = repository.readerPreferences.first()
            repository.ensureSeeded(priorityBookId = prefs.bookId)
            repository.ensureBookInterlinearReady(prefs.bookId)
            if (!repository.isBundledTranslationReady(prefs.primaryTranslationId)) {
                repository.ensureBundledTranslationReady(prefs.primaryTranslationId)
            }
            if (!prefs.initialSetupCompleted) {
                repository.markInitialSetupCompleted(true)
            }
            _isSeeded.value = true
            runCatching { ReferenceTab.valueOf(prefs.lastReferenceTab) }.getOrNull()?.let { savedRefTab ->
                lexiconCoordinator.selectReferenceTab(savedRefTab)
            }
            runCatching { OutlinesHubTab.valueOf(prefs.lastOutlinesHubTab) }.getOrNull()?.let { savedHubTab ->
                seriesAndScheduleCoordinator.selectOutlinesHubTab(savedHubTab)
            }
            lexiconCoordinator.refreshLexiconSearch()
            if (historyStack.isEmpty()) {
                historyStack.add(Triple(prefs.bookId, prefs.chapter, null))
                historyIndex = 0
                syncHistoryNavState()
            }
        }
        viewModelScope.launch(Dispatchers.Default) {
            runCatching { PtBrLiteRtNeuralEngine.ensureWarmup(application) }
        }
        viewModelScope.launch {
            val snapshot = assistantHistoryStore.load()
            if (_assistantMessages.value.isEmpty() && snapshot.sessions.isNotEmpty()) {
                _assistantSavedSessions.value = snapshot.sessions
                val activeSession = snapshot.activeSessionId?.let { id ->
                    snapshot.sessions.firstOrNull { it.id == id }
                }
                if (activeSession != null) {
                    _activeAssistantSessionId.value = activeSession.id
                    _assistantMessages.value = activeSession.messages
                    _assistantContext.value = activeSession.context
                }
                val maxId = snapshot.sessions.flatMap { it.messages }.maxOfOrNull { it.id } ?: 0L
                if (maxId >= nextAssistantMsgId) {
                    nextAssistantMsgId = maxId + 1L
                }
            }
        }
        viewModelScope.launch {
            val loadedEntries = runCatching { DevotionalCatalog.loadAll(application) }.getOrDefault(emptyList())
            val todayKey = DevotionalCatalog.todayDateKey()
            val prefs = repository.readerPreferences.first()
            val initialPeriod = DevotionalCatalog.defaultPeriodForNow(
                nightVigilEnabled = prefs.nightVigilEnabled,
                isTodayMorningRead = todayKey in prefs.readDevotionalKeys
            )
            _devotionalInternal.update {
                it.copy(
                    isLoading = false,
                    allEntries = loadedEntries,
                    todayDateKey = todayKey,
                    selectedDateKey = todayKey,
                    selectedPeriod = initialPeriod
                )
            }
        }
        viewModelScope.launch {
            combine(
                _isSeeded,
                _devotionalInternal.distinctUntilChangedBy {
                    Triple(it.allEntries.size, it.selectedDateKey, it.selectedPeriod)
                },
                readerPrefs.distinctUntilChangedBy { it.primaryTranslationId },
                translations
            ) { seeded, internal, prefs, transList ->
                Tuple4(
                    seeded,
                    internal.allEntries,
                    internal.selectedDateKey to internal.selectedPeriod,
                    prefs.primaryTranslationId to transList
                )
            }.collect { (seeded, entries, keyAndPeriod, transPair) ->
                if (!seeded || entries.isEmpty()) return@collect
                val (dateKey, period) = keyAndPeriod
                val entry = DevotionalCatalog.findEntryForDate(entries, dateKey, period) ?: return@collect
                val (primaryId, transList) = transPair
                val transMeta = transList.firstOrNull { it.id == primaryId }
                val effectiveTransId = if (transMeta != null && !transMeta.isOriginal) {
                    primaryId
                } else {
                    EmetSeedCatalog.DEFAULT_TRANSLATION_ID
                }
                val resolvedShort = transList.firstOrNull { it.id == effectiveTransId }?.shortName ?: "KJF"
                val text = withContext(Dispatchers.IO) {
                    val verseTexts = (entry.verseStart..entry.verseEnd).mapNotNull { vNum ->
                        val v = repository.getSingleVerse(effectiveTransId, entry.bookId, entry.chapter, vNum)
                            ?: repository.getSingleVerse(EmetSeedCatalog.DEFAULT_TRANSLATION_ID, entry.bookId, entry.chapter, vNum)
                        v?.text?.trim()
                    }
                    verseTexts.joinToString(" ").ifBlank { entry.keyVerseQuotePt }
                }
                _resolvedDevotionalVerse.value = text to resolvedShort
            }
        }
        ttsController.onChapterCompleted = { completedBookId, completedChapter ->
            advanceTtsToNextChapter(completedBookId, completedChapter)
        }
        viewModelScope.launch {
            repository.readerPreferences.collect { prefs ->
                ttsController.applyPreferences(
                    ownProfileId = prefs.ttsOwnVoiceId,
                    pitch = prefs.ttsPitch,
                    speechRate = prefs.ttsSpeechRate,
                    announceVerseNumbers = prefs.ttsAnnounceVerseNumbers,
                    versePauseMs = prefs.ttsVersePauseMs,
                    autoAdvanceChapter = prefs.ttsAutoAdvanceChapter
                )
                luminaController.onPreferencesObserved(
                    savedUrl = prefs.luminaServerUrl,
                    storedClientId = prefs.luminaClientId,
                    storedAuthToken = prefs.luminaAuthToken,
                    storedDeviceName = prefs.luminaDeviceName,
                    collaboratorName = prefs.collaboratorName
                )
            }
        }
        // Translate optional downloaded English commentaries silently offline (never triggering network downloads on startup)
        viewModelScope.launch {
            readerState
                .distinctUntilChangedBy { state ->
                    Triple(
                        state.isReady,
                        state.preferences.bookId to state.preferences.chapter,
                        state.commentariesByVerse.values.flatten().distinctBy { it.id }.size
                    )
                }
                .collect { state ->
                    if (!state.isReady) return@collect
                    val bookId = state.preferences.bookId
                    val chapter = state.preferences.chapter
                    val chapterKey = "$bookId:$chapter"

                    if (chapterKey in translatedChapterKeys ||
                        PortugueseTranslator.isChapterTranslated(bookId, chapter) ||
                        activeTranslatingChapterKey == chapterKey
                    ) {
                        return@collect
                    }

                    val allComm = state.commentariesByVerse.values.flatten().distinctBy { it.id }
                    if (allComm.isEmpty()) return@collect

                    val englishComm = allComm.filter { c ->
                        !PortugueseTranslator.isCommentaryTranslated(c.id) &&
                            !c.type.endsWith("_PT") &&
                            (PortugueseTranslator.looksLikeEnglish(c.content) || PortugueseTranslator.looksLikeEnglish(c.title))
                    }
                    if (englishComm.isEmpty()) {
                        translatedChapterKeys.add(chapterKey)
                        PortugueseTranslator.markChapterTranslated(bookId, chapter)
                        return@collect
                    }

                    chapterTranslationJob?.cancel()
                    activeTranslatingChapterKey = chapterKey
                    chapterTranslationJob = launch(Dispatchers.IO) {
                        try {
                            val updatedComm = ArrayList<VerseCommentary>(englishComm.size)
                            for (c in englishComm) {
                                val (translated, changed) = PortugueseTranslator.translateCommentaryIfNeeded(
                                    item = c,
                                    allowNetworkDownload = false
                                )
                                if (changed) {
                                    updatedComm.add(translated)
                                }
                            }
                            if (updatedComm.isNotEmpty()) {
                                repository.importCommentariesBatch(updatedComm)
                            }
                            translatedChapterKeys.add(chapterKey)
                            PortugueseTranslator.markChapterTranslated(bookId, chapter)
                        } finally {
                            if (activeTranslatingChapterKey == chapterKey) {
                                activeTranslatingChapterKey = null
                            }
                        }
                    }
                }
        }
    }

    fun selectTab(tab: EmetNavTab) {
        val current = _activeTab.value
        if (current != tab) {
            if (tabBackStack.lastOrNull() != current) {
                tabBackStack.addLast(current)
                while (tabBackStack.size > 24) {
                    tabBackStack.removeFirst()
                }
            }
            _activeTab.value = tab
            _canPopTab.value = tabBackStack.isNotEmpty() || tab != EmetNavTab.HOME
        }
    }

    fun navigateBackTab(): Boolean {
        while (tabBackStack.isNotEmpty()) {
            val previous = tabBackStack.removeLast()
            if (previous != _activeTab.value) {
                _activeTab.value = previous
                _canPopTab.value = tabBackStack.isNotEmpty() || previous != EmetNavTab.HOME
                return true
            }
        }
        if (_activeTab.value != EmetNavTab.HOME) {
            _activeTab.value = EmetNavTab.HOME
            _canPopTab.value = false
            return true
        }
        _canPopTab.value = false
        return false
    }

    fun clearSnackbar(expectedEventId: Long? = null) {
        if (expectedEventId != null && _snackbarEvent.value?.id != expectedEventId) return
        _snackbarMessage.value = null
        _snackbarEvent.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
        _snackbarEvent.value = SnackbarActionPayload(
            id = nextSnackbarId++,
            message = msg
        )
    }

    fun showUndoMessage(msg: String, actionLabel: String, onAction: () -> Unit) {
        _snackbarMessage.value = msg
        _snackbarEvent.value = SnackbarActionPayload(
            id = nextSnackbarId++,
            message = msg,
            actionLabel = actionLabel,
            onAction = onAction
        )
    }

    // Reader controls & theme
    fun setAppTheme(theme: EmetAppTheme) {
        viewModelScope.launch {
            repository.updateAppTheme(theme)
            EmetDailyVerseWidgetProvider.refreshAllWidgets(getApplication())
        }
    }

    fun setLastPdfStyle(styleName: String) {
        viewModelScope.launch { repository.updateLastPdfStyle(styleName) }
    }

    fun dismissBackupReminder() {
        viewModelScope.launch { repository.dismissBackupReminder() }
    }

    fun setInterlinearCompactMode(compact: Boolean) {
        viewModelScope.launch { repository.updateInterlinearCompactMode(compact) }
    }

    fun setInterlinearGrammarColors(enabled: Boolean) {
        viewModelScope.launch { repository.updateInterlinearGrammarColors(enabled) }
    }

    fun setInterlinearShowTranslit(show: Boolean) {
        viewModelScope.launch { repository.updateInterlinearShowTranslit(show) }
    }

    fun setInterlinearShowMorphTags(show: Boolean) {
        viewModelScope.launch { repository.updateInterlinearShowMorphTags(show) }
    }

    fun setDailyReadingReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            val appCtx = getApplication<Application>()
            repository.updateDailyReminderSettings(enabled, hour, minute)
            if (enabled) {
                DailyReadingReminderScheduler.scheduleDailyReminder(appCtx, hour, minute)
                val formatted = String.format(Locale.ROOT, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
                showMessage("Lembrete diário ativado para $formatted")
            } else {
                DailyReadingReminderScheduler.cancelDailyReminder(appCtx)
                showMessage("Lembrete diário desativado")
            }
        }
    }

    fun setVerseOfDayNotification(
        enabled: Boolean,
        hour: Int,
        minute: Int,
        markPromptSeen: Boolean = true,
        showFeedback: Boolean = true
    ) {
        viewModelScope.launch {
            val appCtx = getApplication<Application>()
            repository.updateVerseOfDayNotificationSettings(
                enabled = enabled,
                hour = hour,
                minute = minute,
                markPromptSeen = markPromptSeen
            )
            if (enabled) {
                DailyReadingReminderScheduler.scheduleVerseOfDayNotification(appCtx, hour, minute)
                if (showFeedback) {
                    val formatted = String.format(Locale.ROOT, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
                    showMessage("Notificação do Versículo do Dia ativada para $formatted")
                }
            } else {
                DailyReadingReminderScheduler.cancelVerseOfDayNotification(appCtx)
                if (showFeedback) {
                    showMessage("Notificação do Versículo do Dia desativada")
                }
            }
        }
    }

    private fun syncHistoryNavState() {
        _historyNavState.value = HistoryNavigationState(
            canGoBack = historyIndex > 0,
            canGoForward = historyIndex in 0 until historyStack.lastIndex
        )
    }

    fun consumePendingVerseScroll(requestId: Long) {
        if (_pendingVerseScroll.value?.requestId == requestId) {
            _pendingVerseScroll.value = null
        }
    }

    fun navigateToPassage(
        bookId: Int,
        chapter: Int,
        targetVerse: Int? = null,
        recordHistory: Boolean = true
    ) {
        lexiconCoordinator.dismissVerseStudy()
        val normalizedVerse = targetVerse?.takeIf { it > 0 }
        if (normalizedVerse != null) {
            _pendingVerseScroll.value = PendingVerseScroll(
                bookId = bookId,
                chapter = chapter,
                verse = normalizedVerse,
                requestId = nextVerseScrollRequestId++
            )
        } else {
            _pendingVerseScroll.value = null
        }
        viewModelScope.launch {
            val prefs = readerPrefs.value
            if (recordHistory) {
                val target = Triple(bookId, chapter, normalizedVerse)
                val current = historyStack.getOrNull(historyIndex)
                if (current != target) {
                    if (historyIndex in 0 until historyStack.lastIndex) {
                        historyStack.subList(historyIndex + 1, historyStack.size).clear()
                    }
                    historyStack.add(target)
                    if (historyStack.size > 60) {
                        historyStack.removeAt(0)
                    }
                    historyIndex = historyStack.lastIndex
                    syncHistoryNavState()
                }
                repository.recordPassageVisit(
                    bookId = bookId,
                    chapter = chapter,
                    verse = normalizedVerse ?: 0,
                    translationId = prefs.primaryTranslationId
                )
            }
            repository.updateReaderLocation(bookId, chapter)
            EmetDailyVerseWidgetProvider.refreshAllWidgets(getApplication())
            val isAt = bookId <= 39
            val updatedPrimary = when {
                isAt && prefs.primaryTranslationId == EmetSeedCatalog.SBLGNT_ID -> EmetSeedCatalog.WLC_ID
                !isAt && prefs.primaryTranslationId == EmetSeedCatalog.WLC_ID -> EmetSeedCatalog.SBLGNT_ID
                else -> prefs.primaryTranslationId
            }
            val updatedSecondary = when {
                isAt && prefs.secondaryTranslationId == EmetSeedCatalog.SBLGNT_ID -> EmetSeedCatalog.WLC_ID
                !isAt && prefs.secondaryTranslationId == EmetSeedCatalog.WLC_ID -> EmetSeedCatalog.SBLGNT_ID
                else -> prefs.secondaryTranslationId
            }
            if (updatedPrimary != prefs.primaryTranslationId || updatedSecondary != prefs.secondaryTranslationId) {
                repository.updateTranslations(updatedPrimary, updatedSecondary)
            }
        }
    }

    fun navigateHistoryBack() {
        if (historyIndex > 0) {
            historyIndex--
            syncHistoryNavState()
            val (b, c, v) = historyStack[historyIndex]
            navigateToPassage(b, c, targetVerse = v, recordHistory = false)
        }
    }

    fun navigateHistoryForward() {
        if (historyIndex in 0 until historyStack.lastIndex) {
            historyIndex++
            syncHistoryNavState()
            val (b, c, v) = historyStack[historyIndex]
            navigateToPassage(b, c, targetVerse = v, recordHistory = false)
        }
    }

    fun clearPassageHistory() {
        viewModelScope.launch {
            repository.clearPassageHistory()
            val prefs = readerPrefs.value
            historyStack.clear()
            historyStack.add(Triple(prefs.bookId, prefs.chapter, null))
            historyIndex = 0
            syncHistoryNavState()
            _snackbarMessage.value = "Histórico de passagens limpo"
        }
    }

    // Bookmarks / Favorites
    fun toggleBookmark(bookId: Int, chapter: Int, verse: Int = 0, label: String = "") {
        viewModelScope.launch {
            val key = makeVerseKey(bookId, chapter, verse)
            val exists = allBookmarks.value.any { it.verseKey == key }
            val bookName = books.value.firstOrNull { it.id == bookId }?.name ?: "Livro $bookId"
            val ref = if (verse > 0) "$bookName $chapter:$verse" else "$bookName $chapter"
            if (exists && label.isBlank()) {
                val previous = repository.getBookmarkOnce(key)
                repository.deleteBookmark(key)
                if (previous != null) {
                    showUndoMessage("$ref removido dos favoritos", "Desfazer") {
                        viewModelScope.launch {
                            repository.restoreBookmark(previous)
                            showMessage("$ref restaurado nos favoritos")
                        }
                    }
                } else {
                    showMessage("$ref removido dos favoritos")
                }
            } else {
                repository.saveBookmark(bookId, chapter, verse, label)
                showMessage("$ref salvo nos favoritos")
            }
        }
    }

    fun deleteBookmark(verseKey: String) {
        viewModelScope.launch {
            val previous = repository.getBookmarkOnce(verseKey)
            repository.deleteBookmark(verseKey)
            if (previous != null) {
                showUndoMessage("Favorito removido", "Desfazer") {
                    viewModelScope.launch {
                        repository.restoreBookmark(previous)
                        showMessage("Favorito restaurado")
                    }
                }
            } else {
                showMessage("Favorito removido")
            }
        }
    }

    fun updateBookmarkFolderAndTags(verseKey: String, folder: String, tags: String) {
        viewModelScope.launch {
            repository.updateBookmarkFolderAndTags(verseKey, folder, tags)
            _snackbarMessage.value = "Pasta e tags do favorito atualizadas"
        }
    }

    // Offline Chapter TTS Audio Narration (pt-BR)
    fun toggleChapterTts(startVerseNumber: Int? = null) {
        val st = readerState.value
        val bookName = st.currentBook?.name ?: "Capítulo"
        ttsController.startOrToggleChapter(
            bookId = st.preferences.bookId,
            chapter = st.preferences.chapter,
            bookName = bookName,
            verses = st.primaryVerses,
            startVerseNumber = startVerseNumber
        )
    }

    fun pauseChapterTts() = ttsController.pause()
    fun resumeChapterTts() = ttsController.resume()
    fun nextTtsVerse() = ttsController.nextVerse()
    fun previousTtsVerse() = ttsController.previousVerse()
    fun stopAndCloseChapterTts() = ttsController.stopAndClose()

    fun cycleTtsSpeechRate() {
        val next = ttsController.cycleSpeechRate()
        viewModelScope.launch { repository.updateTtsSpeechRate(next) }
    }

    fun setTtsSpeechRate(rate: Float) {
        ttsController.setSpeechRate(rate)
        viewModelScope.launch { repository.updateTtsSpeechRate(rate) }
    }

    fun setTtsPitch(pitch: Float) {
        viewModelScope.launch { repository.updateTtsPitch(pitch) }
    }

    fun selectOwnVoiceProfile(profileId: String) {
        viewModelScope.launch { repository.updateTtsOwnVoiceId(profileId) }
    }

    fun downloadOwnVoiceProfile(profileId: String) {
        viewModelScope.launch {
            val result = voiceModelManager.downloadProfile(profileId)
            result.onSuccess {
                repository.updateTtsOwnVoiceId(profileId)
                ttsController.refreshVoiceAvailability()
                _snackbarMessage.value = "Voz própria pronta para leitura!"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Falha ao baixar voz própria"
            }
        }
    }

    fun deleteOwnVoiceProfile(profileId: String) {
        viewModelScope.launch {
            voiceModelManager.deleteProfile(profileId)
            ttsController.refreshVoiceAvailability()
            _snackbarMessage.value = "Pacote de voz removido"
        }
    }

    fun setTtsAnnounceVerseNumbers(announce: Boolean) {
        viewModelScope.launch { repository.updateTtsAnnounceVerseNumbers(announce) }
    }

    fun setTtsVersePauseMs(pauseMs: Long) {
        viewModelScope.launch { repository.updateTtsVersePauseMs(pauseMs) }
    }

    fun setTtsAutoAdvanceChapter(autoAdvance: Boolean) {
        viewModelScope.launch { repository.updateTtsAutoAdvanceChapter(autoAdvance) }
    }

    fun setTtsSleepTimer(option: TtsSleepTimerOption) {
        ttsController.setSleepTimer(option)
    }

    fun previewTtsVoice(
        ownProfileId: String = ttsController.state.value.selectedOwnProfileId
    ) {
        ttsController.previewVoice(ownProfileId)
    }

    private fun advanceTtsToNextChapter(completedBookId: Int, completedChapter: Int) {
        viewModelScope.launch {
            val bookList = books.value.sortedBy { it.id }
            val currentBook = bookList.firstOrNull { it.id == completedBookId }
            val targetPair: Pair<Int, Int>? = when {
                currentBook != null && completedChapter < currentBook.chapterCount -> {
                    completedBookId to (completedChapter + 1)
                }
                else -> {
                    val nextBook = bookList.firstOrNull { it.id > completedBookId }
                    if (nextBook != null) nextBook.id to 1 else null
                }
            }

            if (targetPair == null) {
                ttsController.pause()
                _snackbarMessage.value = "Narração do livro concluída"
                return@launch
            }

            val (nextBookId, nextChapter) = targetPair
            val nextBookName = bookList.firstOrNull { it.id == nextBookId }?.name ?: "Capítulo $nextChapter"
            val prefs = readerPrefs.value
            val isAt = nextBookId <= 39
            val effectivePrimary = when {
                isAt && prefs.primaryTranslationId == EmetSeedCatalog.SBLGNT_ID -> EmetSeedCatalog.WLC_ID
                !isAt && prefs.primaryTranslationId == EmetSeedCatalog.WLC_ID -> EmetSeedCatalog.SBLGNT_ID
                else -> prefs.primaryTranslationId
            }

            navigateToPassage(nextBookId, nextChapter)
            val nextVerses = repository.getChapterVersesOnce(effectivePrimary, nextBookId, nextChapter)
            if (nextVerses.isNotEmpty()) {
                ttsController.startOrToggleChapter(
                    bookId = nextBookId,
                    chapter = nextChapter,
                    bookName = nextBookName,
                    verses = nextVerses,
                    startVerseNumber = null,
                    forcePlayNewChapter = true
                )
            } else {
                ttsController.pause()
            }
        }
    }

    // Reading Plans & Biblical Progress
    fun selectActiveReadingPlan(planId: String) {
        viewModelScope.launch { repository.updateActiveReadingPlan(planId) }
    }

    fun toggleChapterRead(bookId: Int, chapter: Int) {
        viewModelScope.launch {
            val isCurrentlyRead = completedChapters.value.any { it.bookId == bookId && it.chapter == chapter }
            repository.setChapterRead(bookId, chapter, !isCurrentlyRead)
            val bookName = books.value.firstOrNull { it.id == bookId }?.name ?: "Livro $bookId"
            _snackbarMessage.value = if (!isCurrentlyRead) {
                "$bookName $chapter marcado como lido!"
            } else {
                "Marcação de leitura removida de $bookName $chapter"
            }
        }
    }

    fun toggleReadingPlanDay(day: ReadingPlanDay) {
        viewModelScope.launch {
            val next = !day.isCompleted
            repository.setReadingPlanDayCompleted(day, next)
            if (next) {
                val anchorStart = ReadingPlanScheduleHelper.computeStartDayIndexForTargetDay(
                    targetDayNumber = day.dayNumber,
                    targetDayIndex = ReadingPlanScheduleHelper.todayLocalDayIndex()
                )
                repository.ensureReadingPlanStartEpochDayIfMissing(day.planId, anchorStart)
            }
            _snackbarMessage.value = if (next) {
                "Dia ${day.dayNumber} concluído (${day.title})!"
            } else {
                "Dia ${day.dayNumber} desmarcado"
            }
        }
    }

    /**
     * Re-aligns the reading plan schedule so the next pending day lands on today
     * ([dayOffsetFromToday] = 0) or tomorrow ([dayOffsetFromToday] = 1), without
     * losing any already completed days, and provides an Undo action.
     */
    fun rescheduleReadingPlanDates(planId: String, dayOffsetFromToday: Int = 0) {
        viewModelScope.launch {
            val planDays = readingPlanDays.value
                .filter { it.planId == planId }
                .sortedBy { it.dayNumber }
            val nextPending = planDays.firstOrNull { !it.isCompleted }
            if (nextPending == null) {
                _snackbarMessage.value = "Todos os dias deste plano já foram concluídos!"
                return@launch
            }
            val safeOffset = dayOffsetFromToday.coerceIn(0, 30)
            val previousSavedStart = readerPrefs.value.readingPlanStartEpochDays[planId]
            val targetDayIndex = ReadingPlanScheduleHelper.todayLocalDayIndex() + safeOffset
            val newStartDayIndex = ReadingPlanScheduleHelper.computeStartDayIndexForTargetDay(
                targetDayNumber = nextPending.dayNumber,
                targetDayIndex = targetDayIndex
            )
            repository.setReadingPlanStartEpochDay(planId, newStartDayIndex)
            val totalDays = planDays.lastOrNull()?.dayNumber ?: planDays.size.coerceAtLeast(1)
            val projectedEndLabel = ReadingPlanScheduleHelper.formatFullDate(
                ReadingPlanScheduleHelper.scheduledDayIndexFor(newStartDayIndex, totalDays)
            )
            val whenLabel = when (safeOffset) {
                0 -> "hoje"
                1 -> "amanhã"
                else -> ReadingPlanScheduleHelper.formatShortDate(targetDayIndex)
            }
            showUndoMessage(
                msg = "Cronograma em dia! Dia ${nextPending.dayNumber} ajustado para $whenLabel (término: $projectedEndLabel)",
                actionLabel = "Desfazer"
            ) {
                viewModelScope.launch {
                    repository.setReadingPlanStartEpochDay(planId, previousSavedStart)
                }
            }
        }
    }

    fun resetReadingPlan(planId: String) {
        viewModelScope.launch {
            repository.resetReadingPlan(planId)
            _snackbarMessage.value = "Progresso do plano reiniciado"
        }
    }

    fun resetAllReadingPlans() {
        viewModelScope.launch {
            repository.resetAllReadingPlans()
            _snackbarMessage.value = "Todos os planos de leitura foram reiniciados"
        }
    }

    fun resetBibleReadingProgress() {
        viewModelScope.launch {
            repository.clearBibleReadingProgress()
            _snackbarMessage.value = "Progresso de leitura da Bíblia zerado"
        }
    }

    fun resetDevotionalProgress() {
        viewModelScope.launch {
            repository.clearDevotionalProgress()
            _devotionalInternal.update {
                it.copy(showNightVigilSuggestion = false, previewOutline = null)
            }
            _snackbarMessage.value = "Progresso do devocional zerado"
        }
    }

    fun executeStudyReset(selection: StudyResetSelection) {
        if (!selection.hasAnySelection) return
        viewModelScope.launch {
            repository.executeStudyReset(selection)
            if (selection.resetHistoryAndRecents) {
                val targetBook = if (selection.resetFavoritesAndPreferences) 43 else readerPrefs.value.bookId
                val targetChapter = if (selection.resetFavoritesAndPreferences) 1 else readerPrefs.value.chapter
                historyStack.clear()
                historyStack.add(Triple(targetBook, targetChapter, null))
                historyIndex = 0
                syncHistoryNavState()
                activeAssistantJob?.cancel()
                assistantGeneration++
                _assistantBusy.value = false
                _assistantMessages.value = emptyList()
                _assistantContext.value = AssistantConversationContext()
                _assistantSavedSessions.value = emptyList()
                _activeAssistantSessionId.value = null
                assistantHistoryStore.clearAll()
            }
            if (selection.resetDevotionalProgress) {
                _devotionalInternal.update {
                    it.copy(
                        showNightVigilSuggestion = false,
                        previewOutline = null,
                        searchQuery = "",
                        monthFilter = null,
                        explorerPeriodFilter = null
                    )
                }
            }
            if (selection.resetFavoritesAndPreferences) {
                val appCtx = getApplication<Application>()
                DailyReadingReminderScheduler.cancelDailyReminder(appCtx)
                DailyReadingReminderScheduler.cancelVerseOfDayNotification(appCtx)
            }
            val areas = selection.selectedAreaLabels()
            _snackbarMessage.value = when {
                selection.isAllSelected -> "Tudo reiniciado! Bíblias, léxicos e comentários foram preservados."
                areas.size == 1 -> "Reiniciado: ${areas.first()}."
                else -> "Reiniciado (${areas.size} áreas): ${areas.joinToString(", ")}."
            }
        }
    }

    fun openReadingPlanDay(day: ReadingPlanDay) {
        navigateToPassage(day.bookId, day.chapter)
        selectTab(EmetNavTab.READER)
    }

    // Multi-Translation Chapter Comparator (2 to 5 installed versions with lexical diff)
    fun openChapterComparator(
        bookId: Int = readerPrefs.value.bookId,
        chapter: Int = readerPrefs.value.chapter
    ) {
        val available = translations.value
        val isOt = bookId <= 39
        val compatible = available.filter { tr ->
            when (tr.id) {
                EmetSeedCatalog.WLC_ID -> isOt
                EmetSeedCatalog.SBLGNT_ID -> !isOt
                else -> true
            }
        }
        val primary = readerPrefs.value.primaryTranslationId
        val existingSelection = _comparatorState.value.selectedTranslationIds
            .filter { id -> compatible.any { it.id == id } }
        val initialSelection = if (existingSelection.size >= 2) {
            existingSelection
        } else {
            val ptFirst = compatible.filter { !it.isOriginal }.map { it.id }
            val ordered = (listOf(primary) + ptFirst + compatible.map { it.id }).distinct()
            ordered.take(3.coerceAtMost(ordered.size))
        }
        _comparatorState.value = ChapterComparatorState(
            isOpen = true,
            bookId = bookId,
            chapter = chapter,
            selectedTranslationIds = initialSelection,
            highlightDiffs = _comparatorState.value.highlightDiffs,
            isLoading = true
        )
        loadComparatorChapterData(bookId, chapter, initialSelection)
    }

    fun toggleComparatorTranslation(translationId: String) {
        val curr = _comparatorState.value
        val next = if (translationId in curr.selectedTranslationIds) {
            if (curr.selectedTranslationIds.size <= 2) {
                _snackbarMessage.value = "Mantenha ao menos 2 traduções para comparar"
                return
            }
            curr.selectedTranslationIds - translationId
        } else {
            if (curr.selectedTranslationIds.size >= 5) {
                _snackbarMessage.value = "Selecione no máximo 5 traduções por vez"
                return
            }
            curr.selectedTranslationIds + translationId
        }
        _comparatorState.update { it.copy(selectedTranslationIds = next, isLoading = true) }
        loadComparatorChapterData(curr.bookId, curr.chapter, next)
    }

    fun toggleComparatorDiffHighlight() {
        _comparatorState.update { it.copy(highlightDiffs = !it.highlightDiffs) }
    }

    fun applyComparatorPreset(translationIds: List<String>) {
        val curr = _comparatorState.value
        val availableIds = translations.value.map { it.id }.toSet()
        val valid = translationIds.distinct().filter { it in availableIds }.take(5)
        if (valid.size < 2) {
            _snackbarMessage.value = "Este par de traduções não está disponível no momento"
            return
        }
        _comparatorState.update { it.copy(selectedTranslationIds = valid, isLoading = true) }
        loadComparatorChapterData(curr.bookId, curr.chapter, valid)
    }

    fun closeChapterComparator() {
        _comparatorState.update { it.copy(isOpen = false) }
    }

    private fun loadComparatorChapterData(bookId: Int, chapter: Int, translationIds: List<String>) {
        viewModelScope.launch {
            for (id in translationIds) {
                if (!repository.isBundledTranslationReady(id)) {
                    repository.ensureBundledTranslationReady(id)
                }
            }
            val transMap = translations.value.associateBy { it.id }
            val rows = repository.getChapterAcrossTranslations(translationIds, bookId, chapter)
            val orderIndex = translationIds.withIndex().associate { (i, id) -> id to i }
            val grouped = rows.groupBy { it.verse }.mapValues { (_, list) ->
                list.mapNotNull { v ->
                    val tr = transMap[v.translationId] ?: return@mapNotNull null
                    VerseVersionComparison(tr, v.text)
                }.sortedBy { orderIndex[it.translation.id] ?: 99 }
            }.toSortedMap()
            _comparatorState.update { it.copy(versesByNumber = grouped, isLoading = false) }
        }
    }

    fun setReadingMode(mode: ReadingMode) {
        viewModelScope.launch { repository.updateReadingMode(mode) }
    }

    fun setPrimaryTranslation(translationId: String) {
        viewModelScope.launch {
            if (!repository.isBundledTranslationReady(translationId)) {
                repository.ensureBundledTranslationReady(translationId)
            }
            val prefs = readerPrefs.value
            val targetBookId = when {
                translationId == EmetSeedCatalog.WLC_ID && prefs.bookId > 39 -> 1
                translationId == EmetSeedCatalog.SBLGNT_ID && prefs.bookId <= 39 -> 43
                else -> prefs.bookId
            }
            if (targetBookId != prefs.bookId) {
                navigateToPassage(targetBookId, 1)
            }
            val nextSecondary = if (prefs.secondaryTranslationId == translationId) {
                val isAt = targetBookId <= 39
                if (translationId == EmetSeedCatalog.DEFAULT_TRANSLATION_ID) {
                    if (isAt) EmetSeedCatalog.WLC_ID else EmetSeedCatalog.SBLGNT_ID
                } else {
                    EmetSeedCatalog.DEFAULT_TRANSLATION_ID
                }
            } else {
                prefs.secondaryTranslationId
            }
            if (!repository.isBundledTranslationReady(nextSecondary)) {
                repository.ensureBundledTranslationReady(nextSecondary)
            }
            repository.updateTranslations(translationId, nextSecondary, userInitiated = true)
        }
    }

    fun setTranslations(primaryId: String, secondaryId: String) {
        viewModelScope.launch {
            if (!repository.isBundledTranslationReady(primaryId)) {
                repository.ensureBundledTranslationReady(primaryId)
            }
            if (!repository.isBundledTranslationReady(secondaryId)) {
                repository.ensureBundledTranslationReady(secondaryId)
            }
            repository.updateTranslations(primaryId, secondaryId, userInitiated = true)
        }
    }

    fun adjustFontSize(delta: Float) {
        viewModelScope.launch { repository.updateFontSize(readerPrefs.value.fontSizeSp + delta) }
    }

    fun setFontSize(sizeSp: Float) {
        viewModelScope.launch { repository.updateFontSize(sizeSp) }
    }

    fun setReaderFontStyle(style: ReaderFontStyle) {
        viewModelScope.launch { repository.updateReaderFontStyle(style) }
    }

    fun setReaderLineSpacing(spacing: ReaderLineSpacing) {
        viewModelScope.launch { repository.updateReaderLineSpacing(spacing) }
    }

    fun setReaderTextAlignment(alignment: ReaderTextAlignment) {
        viewModelScope.launch { repository.updateReaderTextAlignment(alignment) }
    }

    fun setReaderHorizontalMargin(margin: ReaderHorizontalMargin) {
        viewModelScope.launch { repository.updateReaderHorizontalMargin(margin) }
    }

    fun setReaderLayoutStyle(style: ReaderLayoutStyle) {
        viewModelScope.launch { repository.updateReaderLayoutStyle(style) }
    }

    fun setShowVerseStudyChips(show: Boolean) {
        viewModelScope.launch { repository.updateShowVerseStudyChips(show) }
    }

    fun setKeepReaderScreenOn(keepOn: Boolean) {
        viewModelScope.launch { repository.updateKeepReaderScreenOn(keepOn) }
    }

    fun updateImageStudioPreferences(studioPrefs: ImageStudioPreferences) {
        viewModelScope.launch { repository.updateImageStudioPreferences(studioPrefs) }
    }

    fun toggleFavoriteStrong(code: String) {
        val normalized = EmetRepository.canonicalStrongCode(code)
        if (normalized.isBlank()) return
        viewModelScope.launch {
            val isNowFav = repository.toggleFavoriteStrongCode(normalized)
            _snackbarMessage.value = if (isNowFav) {
                "Strong $normalized salvo nos favoritos"
            } else {
                "Strong $normalized removido dos favoritos"
            }
            if (lexiconState.value.activeTab == ReferenceTab.LEXICONS && lexiconState.value.onlyFavoriteStrongs) {
                lexiconCoordinator.refreshLexiconSearch()
            }
        }
    }

    fun navigateAdjacentChapter(forward: Boolean) {
        val state = readerState.value
        val available = state.availableChapters
        val currentCh = state.preferences.chapter
        val currentBookId = state.preferences.bookId
        val idx = available.indexOf(currentCh)
        if (forward) {
            if (idx != -1 && idx < available.lastIndex) {
                navigateToPassage(currentBookId, available[idx + 1])
            } else {
                val sortedBooks = state.availableBookIds.sorted()
                val bIdx = sortedBooks.indexOf(currentBookId)
                if (bIdx != -1 && bIdx < sortedBooks.lastIndex) {
                    val nextBook = sortedBooks[bIdx + 1]
                    val nextChapters = state.availableChaptersByBook[nextBook].orEmpty().sorted()
                    navigateToPassage(nextBook, nextChapters.firstOrNull() ?: 1)
                }
            }
        } else {
            if (idx > 0) {
                navigateToPassage(currentBookId, available[idx - 1])
            } else {
                val sortedBooks = state.availableBookIds.sorted()
                val bIdx = sortedBooks.indexOf(currentBookId)
                if (bIdx > 0) {
                    val prevBook = sortedBooks[bIdx - 1]
                    val prevChapters = state.availableChaptersByBook[prevBook].orEmpty().sorted()
                    navigateToPassage(prevBook, prevChapters.lastOrNull() ?: 1)
                }
            }
        }
    }

    // Selected verse study, Strong sheets & Lexicon hub (delegated)
    fun selectVerseForStudy(verse: BibleVerse) = lexiconCoordinator.selectVerseForStudy(verse)
    fun dismissVerseStudy() = lexiconCoordinator.dismissVerseStudy()
    fun retryTranslateCurrentVerseStudy() = lexiconCoordinator.retryTranslateCurrentVerseStudy()
    suspend fun loadInterlinearWordsForVerse(bookId: Int, chapter: Int, verse: Int): List<InterlinearWord> =
        lexiconCoordinator.loadInterlinearWordsForVerse(bookId, chapter, verse)
    suspend fun resolveStrongImageInfo(word: InterlinearWord): StrongImageInfo =
        lexiconCoordinator.resolveStrongImageInfo(word)
    fun inspectInterlinearWord(word: InterlinearWord) = lexiconCoordinator.inspectInterlinearWord(word)
    fun inspectStrongCode(code: String, pushToTrail: Boolean = false) =
        lexiconCoordinator.inspectStrongCode(code, pushToTrail)
    fun navigateStrongTrailTo(trailIndex: Int) = lexiconCoordinator.navigateStrongTrailTo(trailIndex)
    fun filterStrongOccurrencesByBook(bookId: Int?) = lexiconCoordinator.filterStrongOccurrencesByBook(bookId)
    fun openStrongComparison(codeA: String? = null, codeB: String? = null) =
        lexiconCoordinator.openStrongComparison(codeA, codeB)
    fun setComparisonTermA(code: String) = lexiconCoordinator.setComparisonTermA(code)
    fun setComparisonTermB(code: String) = lexiconCoordinator.setComparisonTermB(code)
    fun swapComparisonTerms() = lexiconCoordinator.swapComparisonTerms()
    fun closeStrongComparison() = lexiconCoordinator.closeStrongComparison()
    suspend fun searchStrongsForComparison(query: String): List<StrongEntry> =
        lexiconCoordinator.searchStrongsForComparison(query)
    fun retryTranslateCurrentStrong() = lexiconCoordinator.retryTranslateCurrentStrong()
    fun dismissStrongSheet() = lexiconCoordinator.dismissStrongSheet()
    fun selectReferenceTab(tab: ReferenceTab, persist: Boolean = true) {
        lexiconCoordinator.selectReferenceTab(tab)
        if (persist) {
            viewModelScope.launch { repository.updateLastReferenceTab(tab.name) }
        }
    }
    fun updateLexiconQuery(query: String) = lexiconCoordinator.updateLexiconQuery(query)
    fun recordRecentSearchQuery(query: String) {
        viewModelScope.launch { repository.recordRecentSearchQuery(query) }
    }
    fun clearRecentSearchQueries() {
        viewModelScope.launch {
            repository.clearRecentSearchQueries()
            showMessage("Buscas recentes limpas")
        }
    }
    fun updateVerseTestamentFilter(filter: String) = lexiconCoordinator.updateVerseTestamentFilter(filter)
    fun updateVerseDivisionFilter(division: String) = lexiconCoordinator.updateVerseDivisionFilter(division)
    fun updateVerseBookFilter(bookId: Int?) = lexiconCoordinator.updateVerseBookFilter(bookId)
    fun toggleIgnorePunctuation() = lexiconCoordinator.toggleIgnorePunctuation()
    fun updateLexiconLanguageFilter(lang: String) = lexiconCoordinator.updateLexiconLanguageFilter(lang)
    fun toggleOnlyFavoriteStrongs() = lexiconCoordinator.toggleOnlyFavoriteStrongs()
    fun updateStrongPosFilter(pos: String) = lexiconCoordinator.updateStrongPosFilter(pos)
    fun toggleOnlyTheologicalStrongs() = lexiconCoordinator.toggleOnlyTheologicalStrongs()
    fun toggleOnlyDetailedStrongs() = lexiconCoordinator.toggleOnlyDetailedStrongs()
    fun toggleDeduplicateStrongCodes() = lexiconCoordinator.toggleDeduplicateStrongCodes()
    fun clearStrongFilters() = lexiconCoordinator.clearStrongFilters()
    fun updateTheologicalCategoryFilter(category: String) = lexiconCoordinator.updateTheologicalCategoryFilter(category)

    // Highlights & Notes
    fun setHighlight(bookId: Int, chapter: Int, verse: Int, theme: HighlightTheme?) {
        viewModelScope.launch {
            if (theme == null) {
                val previous = repository.getVerseHighlightOnce(bookId, chapter, verse)
                repository.setVerseHighlight(bookId, chapter, verse, null)
                if (previous != null) {
                    showUndoMessage("Destaque removido", "Desfazer") {
                        viewModelScope.launch {
                            repository.restoreHighlight(previous)
                            showMessage("Destaque restaurado")
                        }
                    }
                } else {
                    showMessage("Destaque removido")
                }
            } else {
                repository.setVerseHighlight(bookId, chapter, verse, theme)
                showMessage("Destaque '${theme.label}' aplicado")
            }
        }
    }

    fun saveVerseNote(note: VerseNote) {
        viewModelScope.launch {
            repository.saveNote(note)
            showMessage("Anotação salva")
        }
    }

    fun deleteVerseNote(note: VerseNote) {
        viewModelScope.launch {
            repository.deleteNote(note)
            showUndoMessage("Anotação excluída", "Desfazer") {
                viewModelScope.launch {
                    repository.saveNote(note)
                    showMessage("Anotação restaurada")
                }
            }
        }
    }

    // Pulpit mode, Outline editor & Sermon tools (delegated)
    fun openPulpitMode(outlineWithTopics: OutlineWithTopics) = sermonCoordinator.openPulpitMode(outlineWithTopics)
    fun closePulpitMode() = sermonCoordinator.closePulpitMode()
    fun togglePulpitTimer() = sermonCoordinator.togglePulpitTimer()
    fun resetPulpitTimer() = sermonCoordinator.resetPulpitTimer()
    fun adjustPulpitTargetMinutes(deltaMinutes: Int) = sermonCoordinator.adjustPulpitTargetMinutes(deltaMinutes)
    fun togglePulpitCountdownMode() = sermonCoordinator.togglePulpitCountdownMode()
    fun togglePulpitSectionCompleted(sectionKey: String) = sermonCoordinator.togglePulpitSectionCompleted(sectionKey)
    fun setPulpitViewMode(mode: PulpitViewMode) = sermonCoordinator.setPulpitViewMode(mode)
    fun setPulpitActiveCardIndex(index: Int) = sermonCoordinator.setPulpitActiveCardIndex(index)
    fun togglePulpitCompactHeader() = sermonCoordinator.togglePulpitCompactHeader()
    fun setPulpitAllVersesExpanded(expanded: Boolean) = sermonCoordinator.setPulpitAllVersesExpanded(expanded)
    fun setPulpitFontSize(sizeSp: Float) = sermonCoordinator.setPulpitFontSize(sizeSp)
    fun togglePulpitLineHeight() = sermonCoordinator.togglePulpitLineHeight()
    fun togglePulpitAmoled() = sermonCoordinator.togglePulpitAmoled()
    fun togglePulpitTeleprompter() = sermonCoordinator.togglePulpitTeleprompter()
    fun pausePulpitTeleprompter() = sermonCoordinator.pausePulpitTeleprompter()
    fun setPulpitTeleprompterSpeed(level: Int) = sermonCoordinator.setPulpitTeleprompterSpeed(level)
    fun openOutlineEditor(initial: OutlineWithTopics?) = sermonCoordinator.openOutlineEditor(initial)
    fun openNewCampaignOutline(
        title: String,
        subtitle: String,
        baseReference: String,
        introductionRich: String,
        conclusionRich: String,
        useAsRoster: Boolean,
        slots: List<com.example.domain.CampaignDaySlot>
    ) = sermonCoordinator.openNewCampaignOutline(
        title = title,
        subtitle = subtitle,
        baseReference = baseReference,
        introductionRich = introductionRich,
        conclusionRich = conclusionRich,
        useAsRoster = useAsRoster,
        slots = slots
    )
    fun saveSermonDeliveryLog(
        outlineId: Long,
        churchOrEvent: String,
        cityOrContext: String,
        dateText: String,
        reflectionNotes: String
    ) = sermonCoordinator.saveSermonDeliveryLog(outlineId, churchOrEvent, cityOrContext, dateText, reflectionNotes)
    fun deleteSermonDeliveryLog(logId: Long) = sermonCoordinator.deleteSermonDeliveryLog(logId)
    fun setOutlineDefaultTranslation(translationId: String) = sermonCoordinator.setOutlineDefaultTranslation(translationId)
    fun closeOutlineEditor(skipPersist: Boolean = false) = sermonCoordinator.closeOutlineEditor(skipPersist)
    fun updateOutlineDraft(transform: (OutlineEditorDraftState) -> OutlineEditorDraftState) =
        sermonCoordinator.updateOutlineDraft(transform)
    fun loadEditorBibleChapter(translationId: String, bookId: Int, chapter: Int) =
        sermonCoordinator.loadEditorBibleChapter(translationId, bookId, chapter)
    fun searchEditorBibleVerses(query: String) = sermonCoordinator.searchEditorBibleVerses(query)
    fun insertVerseCitationIntoDraft(verse: BibleVerse, includeFullText: Boolean = true) =
        sermonCoordinator.insertVerseCitationIntoDraft(verse, includeFullText)
    fun addVersesToActiveOutlineTray(verses: List<BibleVerse>) =
        sermonCoordinator.addVersesToActiveOutlineTray(verses)
    fun insertTrayItemIntoDraft(
        item: OutlineVerseTrayItem,
        target: OutlineInsertTarget,
        includeFullText: Boolean
    ) = sermonCoordinator.insertTrayItemIntoDraft(item, target, includeFullText)
    fun removeTrayItemFromDraft(item: OutlineVerseTrayItem) = sermonCoordinator.removeTrayItemFromDraft(item)
    fun insertMultipleVersesIntoDraft(verses: List<BibleVerse>, includeFullText: Boolean = true) =
        sermonCoordinator.insertMultipleVersesIntoDraft(verses, includeFullText)
    fun setBaseReferenceFromVerses(verses: List<BibleVerse>) = sermonCoordinator.setBaseReferenceFromVerses(verses)
    fun saveCurrentOutlineDraft(onSaved: () -> Unit = {}) = sermonCoordinator.saveCurrentOutlineDraft(onSaved)
    fun saveOutline(
        outline: SermonOutline,
        topics: List<OutlineTopic>,
        trayItems: List<OutlineVerseTrayItem>? = null,
        onSaved: (Long) -> Unit = {}
    ) = sermonCoordinator.saveOutline(outline, topics, trayItems, onSaved)
    fun deleteOutline(outlineId: Long) = sermonCoordinator.deleteOutline(outlineId)
    fun duplicateOutline(source: OutlineWithTopics) = sermonCoordinator.duplicateOutline(source)
    fun sendVerseToOutline(
        outlineId: Long,
        bookId: Int,
        chapter: Int,
        verse: Int,
        verseText: String,
        strongCode: String? = null,
        translationId: String = readerPrefs.value.primaryTranslationId
    ) = sermonCoordinator.sendVerseToOutline(outlineId, bookId, chapter, verse, verseText, strongCode, translationId)
    fun sendMultipleVersesToOutline(outlineId: Long, verses: List<BibleVerse>) =
        sermonCoordinator.sendMultipleVersesToOutline(outlineId, verses)
    fun sendVersionComparisonToOutline(
        outlineId: Long,
        bookId: Int,
        chapter: Int,
        verse: Int,
        comparisons: List<VerseVersionComparison>
    ) = sermonCoordinator.sendVersionComparisonToOutline(outlineId, bookId, chapter, verse, comparisons)
    fun sendCommentaryToOutline(
        outlineId: Long,
        bookId: Int,
        chapter: Int,
        verse: Int,
        commentary: VerseCommentary
    ) = sermonCoordinator.sendCommentaryToOutline(outlineId, bookId, chapter, verse, commentary)
    fun sendAllCommentariesToOutline(
        outlineId: Long,
        bookId: Int,
        chapter: Int,
        verse: Int,
        commentaries: List<VerseCommentary>
    ) = sermonCoordinator.sendAllCommentariesToOutline(outlineId, bookId, chapter, verse, commentaries)
    fun sendTheologicalSynthesisToOutline(
        outlineId: Long,
        bookId: Int,
        chapter: Int,
        verse: Int,
        sense: com.example.domain.StrongTheologicalSense?,
        interlinearWords: List<InterlinearWord>,
        verseText: String = ""
    ) = sermonCoordinator.sendTheologicalSynthesisToOutline(
        outlineId = outlineId,
        bookId = bookId,
        chapter = chapter,
        verse = verse,
        sense = sense,
        interlinearWords = interlinearWords,
        verseText = verseText
    )
    fun sendStrongTheologicalSenseToOutline(
        outlineId: Long,
        strongCode: String,
        lemma: String,
        transliteration: String,
        sense: com.example.domain.StrongTheologicalSense,
        bookId: Int,
        chapter: Int,
        verse: Int
    ) = sermonCoordinator.sendStrongTheologicalSenseToOutline(
        outlineId = outlineId,
        strongCode = strongCode,
        lemma = lemma,
        transliteration = transliteration,
        sense = sense,
        bookId = bookId,
        chapter = chapter,
        verse = verse
    )
    fun sendTheologicalDictionaryEntryToOutline(
        outlineId: Long,
        entry: TheologicalDictionaryEntry
    ) = sermonCoordinator.sendTheologicalDictionaryEntryToOutline(outlineId, entry)
    fun sendStrongComparisonToOutline(outlineId: Long) = sermonCoordinator.sendStrongComparisonToOutline(outlineId)
    suspend fun loadVerseTextForRef(
        refCode: String,
        outlineDefaultTranslationId: String? = null
    ): Pair<String, String>? = sermonCoordinator.loadVerseTextForRef(refCode, outlineDefaultTranslationId)
    suspend fun loadBasePassageForOutline(
        baseReference: String,
        outlineDefaultTranslationId: String? = null
    ): Pair<String, String>? = sermonCoordinator.loadBasePassageForOutline(baseReference, outlineDefaultTranslationId)

    // Sermon Series, Preaching Schedule & Bidirectional Device Calendar Actions
    fun selectOutlinesHubTab(tab: OutlinesHubTab) {
        seriesAndScheduleCoordinator.selectOutlinesHubTab(tab)
        viewModelScope.launch { repository.updateLastOutlinesHubTab(tab.name) }
    }
    fun togglePinnedOutline(outlineId: Long) {
        viewModelScope.launch {
            val isNowPinned = repository.togglePinnedOutlineId(outlineId)
            showMessage(if (isNowPinned) "Esboço fixado no topo" else "Esboço desfixado")
        }
    }
    fun openScheduleHubFromHome() {
        selectTab(EmetNavTab.OUTLINES)
        seriesAndScheduleCoordinator.selectOutlinesHubTab(OutlinesHubTab.SCHEDULE)
    }
    fun refreshDeviceCalendar() = seriesAndScheduleCoordinator.refreshDeviceCalendar()
    fun refreshDeviceCalendarIfPermitted() = seriesAndScheduleCoordinator.refreshDeviceCalendarIfPermitted()
    fun selectDeviceCalendarAccount(calendarId: Long) =
        seriesAndScheduleCoordinator.selectDeviceCalendarAccount(calendarId)
    fun setShowExternalEventsInAgenda(show: Boolean) =
        seriesAndScheduleCoordinator.setShowExternalEventsInAgenda(show)

    fun saveSermonSeries(
        id: Long = 0L,
        title: String,
        subtitle: String,
        description: String,
        basePassage: String,
        status: String,
        accentTone: String,
        onSaved: (Long) -> Unit = {}
    ) = seriesAndScheduleCoordinator.saveSermonSeries(
        id = id,
        title = title,
        subtitle = subtitle,
        description = description,
        basePassage = basePassage,
        status = status,
        accentTone = accentTone,
        onSaved = onSaved
    )

    fun deleteSermonSeries(seriesId: Long) = seriesAndScheduleCoordinator.deleteSermonSeries(seriesId)
    fun assignOutlineToSeries(outlineId: Long, seriesId: Long?) =
        seriesAndScheduleCoordinator.assignOutlineToSeries(outlineId, seriesId)
    fun sendSeriesOutlineToOutlines(source: OutlineWithTopics) =
        seriesAndScheduleCoordinator.sendSeriesOutlineToOutlines(source)
    fun moveOutlineInSeries(seriesId: Long, outlineId: Long, moveUp: Boolean) =
        seriesAndScheduleCoordinator.moveOutlineInSeries(seriesId, outlineId, moveUp)
    fun openNewOutlineInSeries(series: SermonSeries) = sermonCoordinator.openNewOutlineInSeries(series)
    fun openNewOutlineForSchedule(entry: PreachingScheduleEntry) = sermonCoordinator.openNewOutlineForSchedule(entry)

    fun savePreachingScheduleEntry(
        entry: PreachingScheduleEntry,
        syncToDeviceCalendar: Boolean,
        preferredCalendarId: Long? = null,
        onSaved: (Long) -> Unit = {}
    ) = seriesAndScheduleCoordinator.savePreachingScheduleEntry(
        entry = entry,
        syncToDeviceCalendar = syncToDeviceCalendar,
        preferredCalendarId = preferredCalendarId,
        onSaved = onSaved
    )

    fun deletePreachingScheduleEntry(
        entry: PreachingScheduleEntry,
        deleteFromDeviceCalendar: Boolean = true
    ) = seriesAndScheduleCoordinator.deletePreachingScheduleEntry(entry, deleteFromDeviceCalendar)

    fun completePreachingScheduleEntry(
        entry: PreachingScheduleEntry,
        reflectionNotes: String
    ) = seriesAndScheduleCoordinator.completePreachingScheduleEntry(entry, reflectionNotes)

    fun reopenPreachingScheduleEntry(entry: PreachingScheduleEntry) =
        seriesAndScheduleCoordinator.reopenPreachingScheduleEntry(entry)

    // Offline 366-Day Spurgeon Devotional Actions (Morning + Vigília da Noite; ephemeral unless explicitly sent to Esboços)
    fun openDevotionalReader(dateKey: String? = null, period: DevotionalPeriod? = null) {
        val fallbackPeriod = devotionalState.value.homeActivePeriod
        _devotionalInternal.update { current ->
            val targetKey = dateKey ?: current.todayDateKey.ifBlank { DevotionalCatalog.todayDateKey() }
            val targetPeriod = period ?: fallbackPeriod
            current.copy(
                isOpen = true,
                selectedDateKey = targetKey,
                selectedPeriod = targetPeriod,
                showNightVigilSuggestion = false,
                previewOutline = null
            )
        }
    }

    fun dismissDevotionalReader() {
        _devotionalInternal.update {
            it.copy(isOpen = false, showNightVigilSuggestion = false, previewOutline = null)
        }
    }

    fun selectDevotionalPeriod(period: DevotionalPeriod) {
        _devotionalInternal.update {
            it.copy(
                selectedPeriod = period,
                showNightVigilSuggestion = false,
                previewOutline = null
            )
        }
    }

    fun selectDevotionalDate(dateKey: String) {
        _devotionalInternal.update {
            it.copy(selectedDateKey = dateKey, showNightVigilSuggestion = false, previewOutline = null)
        }
    }

    fun selectDevotionalEntry(dateKey: String, period: DevotionalPeriod) {
        _devotionalInternal.update {
            it.copy(
                selectedDateKey = dateKey,
                selectedPeriod = period,
                showNightVigilSuggestion = false,
                previewOutline = null
            )
        }
    }

    fun navigateDevotionalDay(delta: Int) {
        _devotionalInternal.update { current ->
            val nextKey = DevotionalCatalog.adjacentDateKey(current.allEntries, current.selectedDateKey, delta)
            current.copy(selectedDateKey = nextKey, showNightVigilSuggestion = false, previewOutline = null)
        }
    }

    fun jumpDevotionalToToday() {
        val today = DevotionalCatalog.todayDateKey()
        _devotionalInternal.update {
            it.copy(
                todayDateKey = today,
                selectedDateKey = today,
                showNightVigilSuggestion = false,
                previewOutline = null
            )
        }
    }

    fun setDevotionalMonthFilter(month: Int?) {
        _devotionalInternal.update { it.copy(monthFilter = month) }
    }

    fun setDevotionalExplorerPeriodFilter(period: DevotionalPeriod?) {
        _devotionalInternal.update { it.copy(explorerPeriodFilter = period) }
    }

    fun updateDevotionalSearchQuery(query: String) {
        _devotionalInternal.update { it.copy(searchQuery = query) }
    }

    fun toggleDevotionalRead(
        dateKey: String,
        period: DevotionalPeriod = devotionalState.value.selectedPeriod
    ) {
        viewModelScope.launch {
            val isNowRead = repository.toggleDevotionalDayRead(dateKey, period)
            val prefs = readerPrefs.value
            if (isNowRead && period == DevotionalPeriod.MORNING) {
                val shouldSuggest = !prefs.nightVigilPromptDismissed &&
                    dateKey !in prefs.readEveningDevotionalKeys
                _devotionalInternal.update { it.copy(showNightVigilSuggestion = shouldSuggest) }
            } else {
                _devotionalInternal.update { it.copy(showNightVigilSuggestion = false) }
            }
            _snackbarMessage.value = when {
                isNowRead && period == DevotionalPeriod.EVENING -> "Vigília da Noite concluída!"
                isNowRead -> "Devocional da manhã concluído!"
                else -> "Marcação de leitura removida"
            }
        }
    }

    fun acceptNightVigilSuggestion() {
        viewModelScope.launch {
            repository.setNightVigilEnabled(true)
            repository.setNightVigilPromptDismissed(false)
            _devotionalInternal.update {
                it.copy(
                    selectedPeriod = DevotionalPeriod.EVENING,
                    showNightVigilSuggestion = false,
                    previewOutline = null
                )
            }
            _snackbarMessage.value = "Vigília da Noite ativada!"
        }
    }

    fun dismissNightVigilSuggestion() {
        viewModelScope.launch {
            repository.setNightVigilPromptDismissed(true)
            _devotionalInternal.update { it.copy(showNightVigilSuggestion = false) }
        }
    }

    fun adjustDevotionalFontSize(deltaSp: Float) {
        viewModelScope.launch {
            val next = (readerPrefs.value.devotionalFontSizeSp + deltaSp).coerceIn(15f, 24f)
            repository.updateDevotionalFontSize(next)
        }
    }

    fun buildEphemeralDevotionalOutline(entry: DailyDevotionalEntry): OutlineWithTopics {
        val st = devotionalState.value
        val booksMap = books.value.associateBy { it.id }
        val prefs = readerPrefs.value
        val activeTrans = translations.value.firstOrNull { it.id == prefs.primaryTranslationId }
        val effectiveTransId = if (activeTrans != null && !activeTrans.isOriginal) {
            activeTrans.id
        } else {
            EmetSeedCatalog.DEFAULT_TRANSLATION_ID
        }
        val effectiveShort = if (activeTrans != null && !activeTrans.isOriginal) {
            activeTrans.shortName
        } else {
            st.resolvedTranslationShortName.ifBlank { "KJF" }
        }
        val verseText = if (st.selectedEntry?.uniqueKey == entry.uniqueKey) {
            st.resolvedBibleVerseText.ifBlank { entry.keyVerseQuotePt }
        } else {
            entry.keyVerseQuotePt
        }
        return DevotionalOutlineConverter.buildEphemeralOutline(
            entry = entry,
            resolvedBibleVerseText = verseText,
            translationId = effectiveTransId,
            translationShortName = effectiveShort,
            booksById = booksMap
        )
    }

    fun generateDevotionalPreviewOutline(entry: DailyDevotionalEntry) {
        val ephemeral = buildEphemeralDevotionalOutline(entry)
        _devotionalInternal.update { it.copy(previewOutline = ephemeral) }
    }

    fun clearDevotionalPreviewOutline() {
        _devotionalInternal.update { it.copy(previewOutline = null) }
    }

    fun openDevotionalInPulpit(entry: DailyDevotionalEntry, prebuilt: OutlineWithTopics? = null) {
        val ephemeral = prebuilt ?: buildEphemeralDevotionalOutline(entry)
        sermonCoordinator.openPulpitMode(ephemeral)
    }

    fun openDevotionalInDraftEditor(entry: DailyDevotionalEntry, prebuilt: OutlineWithTopics? = null) {
        val ephemeral = prebuilt ?: buildEphemeralDevotionalOutline(entry)
        val draft = DevotionalOutlineConverter.toEphemeralDraftState(ephemeral)
        sermonCoordinator.openEphemeralOutlineEditor(
            ephemeralDraft = draft,
            anchorBookId = entry.bookId,
            anchorChapter = entry.chapter
        )
    }

    fun openEphemeralOutlineInPulpit(ephemeral: OutlineWithTopics) {
        sermonCoordinator.closeOutlineEditor(skipPersist = true)
        sermonCoordinator.openPulpitMode(ephemeral)
    }

    fun sendDevotionalToOutlinesTab(entry: DailyDevotionalEntry, prebuilt: OutlineWithTopics? = null) {
        val ephemeral = prebuilt ?: buildEphemeralDevotionalOutline(entry)
        sermonCoordinator.saveEphemeralOutlineToOutlinesTab(ephemeral)
    }

    // 100% Offline Biblical Study Assistant & Smart Document -> Outline Importer
    fun downloadGraniteNeuralModel(allowMetered: Boolean = false) {
        if (graniteModelJob?.isActive == true ||
            GraniteModelManager.state.value.isDownloading
        ) {
            return
        }
        graniteModelJob = viewModelScope.launch {
            val result = PtBrLiteRtNeuralEngine.downloadAndActivateGranite(
                context = getApplication(),
                allowMetered = allowMetered
            )
            result.onSuccess {
                showMessage("Granite 311M Neural ativado 100% offline.")
            }.onFailure { err ->
                if (err !is MeteredNetworkRequiresConfirmationException) {
                    val dlState = GraniteModelManager.state.value
                    if (dlState.hasPartialDownload) {
                        showMessage("Download pausado (${dlState.downloadedMb} MB salvos). Toque em Retomar quando quiser.")
                    } else {
                        showMessage("Não foi possível baixar o Granite 311M agora.")
                    }
                }
            }
        }
    }

    fun pauseGraniteDownload() {
        graniteModelJob?.cancel()
        graniteModelJob = null
    }

    fun dismissGraniteMeteredWarning() {
        GraniteModelManager.dismissMeteredWarning(getApplication())
    }

    fun discardGranitePartialDownload() {
        pauseGraniteDownload()
        viewModelScope.launch {
            GraniteModelManager.discardPartialDownload(getApplication())
            showMessage("Arquivos parciais do Granite removidos.")
        }
    }

    fun uninstallGraniteNeuralModel() {
        if (graniteModelJob?.isActive == true) {
            graniteModelJob?.cancel()
            graniteModelJob = null
        }
        viewModelScope.launch {
            PtBrLiteRtNeuralEngine.uninstallGranite(getApplication())
            showMessage("Granite 311M removido.")
        }
    }

    fun askOfflineAssistant(question: String) {
        val trimmed = question.trim().take(500)
        if (trimmed.isBlank() || _assistantBusy.value) return
        val gen = ++assistantGeneration
        val userMsg = AssistantMessage(
            id = nextAssistantMsgId++,
            isUser = true,
            text = trimmed
        )
        _assistantMessages.update { it + userMsg }
        persistCurrentAssistantSession()
        _assistantBusy.value = true
        activeAssistantJob?.cancel()
        activeAssistantJob = viewModelScope.launch {
            try {
                val readyBooks = books.value.ifEmpty {
                    withTimeoutOrNull(3000L) { books.first { it.isNotEmpty() } } ?: books.value
                }
                val prefs = readerPrefs.value
                val primaryId = prefs.primaryTranslationId
                val shortName = translations.value.firstOrNull { it.id == primaryId }?.shortName ?: "KJF"
                val answer = OfflineBiblicalAssistantEngine.answer(
                    context = getApplication(),
                    repository = repository,
                    question = trimmed,
                    translationId = primaryId,
                    translationShortName = shortName,
                    secondaryTranslationId = prefs.secondaryTranslationId,
                    books = readyBooks,
                    allStrongEntries = allStrongEntries.value,
                    conversationContext = _assistantContext.value
                )
                if (gen != assistantGeneration) return@launch
                _assistantContext.value = answer.updatedContext
                val botMsg = AssistantMessage(
                    id = nextAssistantMsgId++,
                    isUser = false,
                    text = answer.summary,
                    answer = answer
                )
                _assistantMessages.update { it + botMsg }
                persistCurrentAssistantSession()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w("EmetAssistant", "Offline assistant query failed", e)
                if (gen != assistantGeneration) return@launch
                val errMsg = AssistantMessage(
                    id = nextAssistantMsgId++,
                    isUser = false,
                    text = "Não foi possível concluir a consulta na base local agora. Tente novamente em instantes."
                )
                _assistantMessages.update { it + errMsg }
                persistCurrentAssistantSession()
            } finally {
                if (gen == assistantGeneration) {
                    _assistantBusy.value = false
                    activeAssistantJob = null
                }
            }
        }
    }

    private fun persistCurrentAssistantSession() {
        val currentMessages = _assistantMessages.value
        if (currentMessages.isEmpty()) return
        val sessionId = _activeAssistantSessionId.value ?: "asst_${System.currentTimeMillis()}".also {
            _activeAssistantSessionId.value = it
        }
        val firstUserQuestion = currentMessages.firstOrNull { it.isUser }?.text?.trim().orEmpty()
        val ctx = _assistantContext.value
        val title = firstUserQuestion.ifBlank { ctx.summaryLabel() }.ifBlank { "Estudo bíblico" }.take(64)
        val updatedSession = SavedAssistantSession(
            id = sessionId,
            title = title,
            updatedAtMs = currentMessages.last().timestampMs,
            messages = currentMessages,
            context = ctx
        )
        val merged = (listOf(updatedSession) + _assistantSavedSessions.value.filterNot { it.id == sessionId })
            .sortedByDescending { it.updatedAtMs }
            .take(20)
        _assistantSavedSessions.value = merged
        viewModelScope.launch {
            assistantHistoryStore.save(
                AssistantHistorySnapshot(
                    activeSessionId = sessionId,
                    sessions = merged
                )
            )
        }
    }

    fun clearAssistantContext() {
        _assistantContext.value = AssistantConversationContext()
        if (_assistantMessages.value.isNotEmpty()) {
            persistCurrentAssistantSession()
        }
    }

    fun startNewAssistantConversation() {
        val hadMessages = _assistantMessages.value.isNotEmpty()
        if (hadMessages) {
            persistCurrentAssistantSession()
        }
        assistantGeneration++
        activeAssistantJob?.cancel()
        activeAssistantJob = null
        _assistantBusy.value = false
        _assistantMessages.value = emptyList()
        _assistantContext.value = AssistantConversationContext()
        _activeAssistantSessionId.value = null
        val snapshotSessions = _assistantSavedSessions.value
        viewModelScope.launch {
            assistantHistoryStore.save(
                AssistantHistorySnapshot(
                    activeSessionId = null,
                    sessions = snapshotSessions
                )
            )
        }
        if (hadMessages) {
            showMessage("Conversa anterior salva no histórico.")
        }
    }

    fun openSavedAssistantSession(sessionId: String) {
        val target = _assistantSavedSessions.value.firstOrNull { it.id == sessionId } ?: return
        assistantGeneration++
        activeAssistantJob?.cancel()
        activeAssistantJob = null
        _assistantBusy.value = false
        _activeAssistantSessionId.value = target.id
        _assistantMessages.value = target.messages
        _assistantContext.value = target.context
        val maxId = target.messages.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextAssistantMsgId) {
            nextAssistantMsgId = maxId + 1L
        }
        val snapshotSessions = _assistantSavedSessions.value
        viewModelScope.launch {
            assistantHistoryStore.save(
                AssistantHistorySnapshot(
                    activeSessionId = target.id,
                    sessions = snapshotSessions
                )
            )
        }
    }

    fun deleteSavedAssistantSession(sessionId: String) {
        val previousSessions = _assistantSavedSessions.value
        val removed = previousSessions.firstOrNull { it.id == sessionId } ?: return
        val wasActive = _activeAssistantSessionId.value == sessionId
        val updatedSessions = previousSessions.filterNot { it.id == sessionId }
        _assistantSavedSessions.value = updatedSessions
        if (wasActive) {
            assistantGeneration++
            activeAssistantJob?.cancel()
            activeAssistantJob = null
            _assistantBusy.value = false
            _activeAssistantSessionId.value = null
            _assistantMessages.value = emptyList()
            _assistantContext.value = AssistantConversationContext()
        }
        viewModelScope.launch {
            assistantHistoryStore.save(
                AssistantHistorySnapshot(
                    activeSessionId = _activeAssistantSessionId.value,
                    sessions = updatedSessions
                )
            )
        }
        showUndoMessage("Conversa removida do histórico", "Desfazer") {
            val restored = (listOf(removed) + _assistantSavedSessions.value.filterNot { it.id == removed.id })
                .sortedByDescending { it.updatedAtMs }
                .take(20)
            _assistantSavedSessions.value = restored
            if (wasActive && _assistantMessages.value.isEmpty()) {
                _activeAssistantSessionId.value = removed.id
                _assistantMessages.value = removed.messages
                _assistantContext.value = removed.context
            }
            viewModelScope.launch {
                assistantHistoryStore.save(
                    AssistantHistorySnapshot(
                        activeSessionId = _activeAssistantSessionId.value,
                        sessions = restored
                    )
                )
            }
        }
    }

    fun clearAllAssistantHistory() {
        assistantGeneration++
        activeAssistantJob?.cancel()
        activeAssistantJob = null
        _assistantBusy.value = false
        _assistantMessages.value = emptyList()
        _assistantContext.value = AssistantConversationContext()
        _assistantSavedSessions.value = emptyList()
        _activeAssistantSessionId.value = null
        viewModelScope.launch {
            assistantHistoryStore.clearAll()
        }
        showMessage("Histórico do Assistente limpo.")
    }

    fun clearOfflineAssistant() {
        startNewAssistantConversation()
    }

    fun convertAssistantAnswerToOutline(question: String, answer: AssistantAnswerPayload) {
        val prefs = readerPrefs.value
        val primaryId = prefs.primaryTranslationId
        val shortName = translations.value.firstOrNull { it.id == primaryId }?.shortName ?: "KJF"
        val draft = AssistantOutlineConverter.buildOutlineDraft(
            question = question,
            answer = answer,
            primaryTranslationId = primaryId,
            primaryTranslationShortName = shortName
        )
        val anchorBookId = answer.verses.firstOrNull()?.bookId
            ?: answer.comparisonBookId.takeIf { it > 0 }
            ?: prefs.bookId
        val anchorChapter = answer.verses.firstOrNull()?.chapter
            ?: answer.comparisonChapter.takeIf { it > 0 }
            ?: prefs.chapter
        sermonCoordinator.openEphemeralOutlineEditor(
            ephemeralDraft = draft,
            anchorBookId = anchorBookId,
            anchorChapter = anchorChapter,
            enableAutoSave = true
        )
        _snackbarMessage.value = "Esboço estruturado a partir do Assistente e salvo automaticamente!"
    }

    fun buildAssistantNoteDraft(question: String, answer: AssistantAnswerPayload): AssistantNoteDraft {
        val prefs = readerPrefs.value
        return AssistantOutlineConverter.buildNoteDraftFromAnswer(
            question = question,
            answer = answer,
            fallbackBookId = prefs.bookId,
            fallbackChapter = prefs.chapter,
            fallbackVerse = 1
        )
    }

    fun saveAssistantAnswerAsNote(
        title: String,
        folder: String,
        tags: String,
        bookId: Int,
        chapter: Int,
        verse: Int,
        contentRich: String
    ) {
        val now = System.currentTimeMillis()
        val note = VerseNote(
            bookId = bookId.coerceAtLeast(1),
            chapter = chapter.coerceAtLeast(1),
            verse = verse.coerceAtLeast(1),
            title = title.trim().ifBlank { "Estudo Bíblico Offline" },
            contentRich = contentRich.trim(),
            tags = tags.trim(),
            folder = folder.trim(),
            createdAt = now,
            updatedAt = now
        )
        viewModelScope.launch {
            repository.saveNote(note)
            _snackbarMessage.value = "Nota salva no Caderno!"
        }
    }

    fun buildPrintableOutlineFromAssistant(question: String, answer: AssistantAnswerPayload): OutlineWithTopics {
        val prefs = readerPrefs.value
        val primaryId = prefs.primaryTranslationId
        val shortName = translations.value.firstOrNull { it.id == primaryId }?.shortName ?: "KJF"
        return AssistantOutlineConverter.buildPrintableOutline(
            question = question,
            answer = answer,
            primaryTranslationId = primaryId,
            primaryTranslationShortName = shortName
        )
    }

    suspend fun extractAndStructureDocument(
        uri: Uri,
        applyProofreading: Boolean,
        onStatus: (String) -> Unit
    ): Result<StructuredOutlinePreview> = withContext(Dispatchers.IO) {
        val extracted = OfflineDocumentTextExtractor.extractFromUri(
            context = getApplication(),
            uri = uri,
            onStatus = onStatus
        ).getOrElse { return@withContext Result.failure(it) }

        onStatus("Estruturando em esboço e identificando versículos...")
        val preview = buildAndResolveStructuredPreview(
            rawText = extracted.text,
            sourceName = extracted.sourceName,
            sourceKind = extracted.sourceKind,
            applyProofreading = applyProofreading,
            truncatedPages = extracted.truncatedPages
        )
        Result.success(preview)
    }

    suspend fun structurePastedText(
        rawText: String,
        titleHint: String,
        applyProofreading: Boolean
    ): Result<StructuredOutlinePreview> = withContext(Dispatchers.IO) {
        val clean = rawText.trim()
        if (clean.length < 5) {
            return@withContext Result.failure(IllegalArgumentException("Cole um texto com pelo menos algumas palavras."))
        }
        val combined = if (titleHint.isNotBlank() && !clean.startsWith(titleHint.trim(), ignoreCase = true)) {
            "Título: ${titleHint.trim()}\n\n$clean"
        } else {
            clean
        }
        val sourceName = titleHint.trim().ifBlank { "Texto colado" }
        val preview = buildAndResolveStructuredPreview(
            rawText = combined,
            sourceName = sourceName,
            sourceKind = ExtractedSourceKind.PASTED,
            applyProofreading = applyProofreading,
            truncatedPages = false
        )
        Result.success(preview)
    }

    private suspend fun buildAndResolveStructuredPreview(
        rawText: String,
        sourceName: String,
        sourceKind: ExtractedSourceKind,
        applyProofreading: Boolean,
        truncatedPages: Boolean
    ): StructuredOutlinePreview {
        val currentBooks = books.value
        val structured = OfflineOutlineStructurer.structure(
            rawText = rawText,
            sourceName = sourceName,
            sourceKind = sourceKind,
            books = currentBooks,
            applyProofreading = applyProofreading,
            truncatedPages = truncatedPages
        )
        val primaryId = readerPrefs.value.primaryTranslationId
        val shortName = translations.value.firstOrNull { it.id == primaryId }?.shortName ?: "KJF"
        return OfflineOutlineStructurer.resolveDetectedVerses(
            preview = structured,
            translationId = primaryId,
            translationShortName = shortName,
            loadSingleVerse = { transId, bookId, ch, v ->
                repository.getSingleVerse(transId, bookId, ch, v)
                    ?: repository.getSingleVerse(EmetSeedCatalog.DEFAULT_TRANSLATION_ID, bookId, ch, v)
            }
        )
    }

    fun importStructuredOutline(preview: StructuredOutlinePreview) {
        val primaryId = readerPrefs.value.primaryTranslationId
        val shortName = translations.value.firstOrNull { it.id == primaryId }?.shortName ?: "KJF"
        val now = System.currentTimeMillis()
        val topicsDraft = if (preview.topics.isEmpty()) {
            listOf(
                OutlineTopicDraft(
                    localKey = System.nanoTime(),
                    title = "Conteúdo Importado",
                    bodyRich = preview.processedText,
                    linkedReferences = preview.detectedRefs.joinToString("; ") { it.ref.label },
                    strongRefs = ""
                )
            )
        } else {
            preview.topics.mapIndexed { idx, t ->
                OutlineTopicDraft(
                    localKey = System.nanoTime() + idx,
                    title = t.title.trim().ifBlank { "Tópico ${idx + 1}" },
                    bodyRich = t.body.trim(),
                    linkedReferences = t.linkedReferences,
                    strongRefs = ""
                )
            }
        }
        val trayItems = preview.detectedRefs
            .filter { it.resolvedText.isNotBlank() }
            .distinctBy { it.ref.dedupeKey }
            .take(20)
            .mapIndexed { idx, item ->
                val isWholeChapter = item.ref.startVerse == null
                val vStart = item.ref.startVerse ?: 1
                val vEnd = if (isWholeChapter) 3 else (item.ref.endVerse ?: vStart).coerceAtMost(vStart + 3)
                OutlineVerseTrayItem(
                    outlineId = 0L,
                    bookId = item.ref.book.id,
                    chapter = item.ref.chapter,
                    verseStart = vStart,
                    verseEnd = vEnd,
                    translationId = primaryId,
                    translationShortName = item.translationShortName.ifBlank { shortName },
                    referenceLabel = if (isWholeChapter) "${item.ref.label}:1-3" else item.ref.label,
                    verseText = item.resolvedText,
                    createdAt = now + idx
                )
            }
        val draft = OutlineEditorDraftState(
            isOpen = true,
            outlineId = 0L,
            autoSaveEnabled = true,
            createdAt = now,
            title = preview.title.trim().ifBlank { "Esboço Importado" },
            subtitle = preview.subtitle,
            category = preview.category.ifBlank { "Temático" },
            baseReference = preview.baseReference.trim(),
            defaultTranslationId = primaryId,
            targetDurationText = "35",
            introductionRich = preview.introduction.trim(),
            conclusionRich = preview.conclusion.trim(),
            showIntroSection = preview.introduction.isNotBlank(),
            showConclusionSection = preview.conclusion.isNotBlank(),
            showVerseTraySection = true,
            topics = topicsDraft,
            trayItems = trayItems,
            insertTarget = OutlineInsertTarget.TOPIC(0)
        )
        val anchorRef = preview.detectedRefs.firstOrNull()?.ref
        sermonCoordinator.openEphemeralOutlineEditor(
            ephemeralDraft = draft,
            anchorBookId = anchorRef?.book?.id ?: 43,
            anchorChapter = anchorRef?.chapter ?: 1,
            enableAutoSave = true
        )
        clearSmartImporterState()
        _snackbarMessage.value = "Esboço estruturado aberto e salvo automaticamente!"
    }

    fun startSmartImportFromUri(uri: Uri, applyProofreading: Boolean) {
        if (_smartImporterBusy.value) return
        _smartImporterError.value = null
        _smartImporterBusy.value = true
        _smartImporterStatus.value = "Preparando leitura offline..."
        viewModelScope.launch {
            val res = extractAndStructureDocument(uri, applyProofreading) { status ->
                _smartImporterStatus.value = status
            }
            _smartImporterBusy.value = false
            res.onSuccess { _smartImporterPreview.value = it }
                .onFailure { _smartImporterError.value = it.message ?: "Não foi possível ler este arquivo." }
        }
    }

    fun startSmartImportFromPaste(rawText: String, titleHint: String, applyProofreading: Boolean) {
        if (_smartImporterBusy.value) return
        _smartImporterError.value = null
        _smartImporterBusy.value = true
        _smartImporterStatus.value = "Estruturando texto e identificando versículos..."
        viewModelScope.launch {
            val res = structurePastedText(rawText, titleHint, applyProofreading)
            _smartImporterBusy.value = false
            res.onSuccess { _smartImporterPreview.value = it }
                .onFailure { _smartImporterError.value = it.message ?: "Cole um texto válido para estruturar." }
        }
    }

    fun updateSmartImporterPreview(preview: StructuredOutlinePreview?) {
        _smartImporterPreview.value = preview
    }

    fun clearSmartImporterError() {
        _smartImporterError.value = null
    }

    fun clearSmartImporterState() {
        _smartImporterBusy.value = false
        _smartImporterStatus.value = ""
        _smartImporterError.value = null
        _smartImporterPreview.value = null
    }

    // Studio Seed Builders
    suspend fun resolveSingleVerseForStudio(
        bookId: Int,
        chapter: Int,
        verse: Int,
        preferredTranslationId: String? = null
    ): BibleVerse? {
        val primaryId = preferredTranslationId?.takeIf { it.isNotBlank() } ?: readerPrefs.value.primaryTranslationId
        return repository.getSingleVerse(primaryId, bookId, chapter, verse)
            ?: repository.getSingleVerse(readerPrefs.value.primaryTranslationId, bookId, chapter, verse)
            ?: repository.getSingleVerse(EmetSeedCatalog.DEFAULT_TRANSLATION_ID, bookId, chapter, verse)
    }

    data class MiniOutlineStudioSeed(
        val baseVerse: BibleVerse,
        val baseBook: BibleBook?,
        val title: String,
        val body: String
    )

    data class TheologicalStudioSeed(
        val baseVerse: BibleVerse,
        val baseBook: BibleBook?,
        val payload: TheologicalSynthesisPayload
    )

    data class DailyVerseStudioSeed(
        val verse: BibleVerse,
        val book: BibleBook?,
        val interlinearWords: List<InterlinearWord>,
        val presetStrongInfo: StrongImageInfo,
        val initialOutputFormat: VerseImageOutputFormat
    )

    suspend fun prepareDailyVerseStudioSeed(
        dailyVerse: DailyVerseShowcase,
        outputFormat: VerseImageOutputFormat
    ): DailyVerseStudioSeed = withContext(Dispatchers.IO) {
        val prefs = readerPrefs.value
        val resolvedVerse = resolveSingleVerseForStudio(
            bookId = dailyVerse.bookId,
            chapter = dailyVerse.chapter,
            verse = dailyVerse.verse
        ) ?: BibleVerse(
            id = 0,
            translationId = prefs.primaryTranslationId,
            bookId = dailyVerse.bookId,
            chapter = dailyVerse.chapter,
            verse = dailyVerse.verse,
            text = dailyVerse.defaultTextPt
        )
        val resolvedBook = books.value.firstOrNull { it.id == dailyVerse.bookId }
        val interlinear = loadInterlinearWordsForVerse(
            bookId = dailyVerse.bookId,
            chapter = dailyVerse.chapter,
            verse = dailyVerse.verse
        )
        val presetStrong = StrongImageInfo(
            strongCode = dailyVerse.strongCode,
            originalText = dailyVerse.originalWord,
            transliteration = dailyVerse.transliteration,
            gloss = dailyVerse.originalMeaning,
            shortExplanation = dailyVerse.originalMeaning,
            contextUsage = "Destaque exegético: ${dailyVerse.referenceLabel}",
            theologicalSense = dailyVerse.reflectionPt
        )
        DailyVerseStudioSeed(
            verse = resolvedVerse,
            book = resolvedBook,
            interlinearWords = interlinear,
            presetStrongInfo = presetStrong,
            initialOutputFormat = outputFormat
        )
    }

    suspend fun prepareTheologicalDictionaryStudioSeed(
        entry: TheologicalDictionaryEntry
    ): TheologicalStudioSeed? = withContext(Dispatchers.IO) {
        val prefs = readerPrefs.value
        val firstPassage = entry.keyPassages.firstOrNull()
        val resolvedVerse = if (firstPassage != null) {
            resolveSingleVerseForStudio(
                bookId = firstPassage.bookId,
                chapter = firstPassage.chapter,
                verse = firstPassage.verse
            )
        } else {
            null
        } ?: resolveSingleVerseForStudio(prefs.bookId, prefs.chapter, 1)
            ?: return@withContext null

        val resolvedBook = books.value.firstOrNull { it.id == resolvedVerse.bookId }
        val resolvedStrongs = entry.strongCodes.mapNotNull { code ->
            repository.getStrongByCode(code)
        }
        val payload = TheologicalSynthesisVideoBuilder.buildPayloadFromDictionaryEntry(
            entry = entry,
            resolvedStrongs = resolvedStrongs
        )
        TheologicalStudioSeed(
            baseVerse = resolvedVerse,
            baseBook = resolvedBook,
            payload = payload
        )
    }

    suspend fun prepareStrongStudioSeed(
        detail: StrongSheetState
    ): TheologicalStudioSeed? = withContext(Dispatchers.IO) {
        val prefs = readerPrefs.value
        val anchor = detail.clickedWord?.let { Triple(it.bookId, it.chapter, it.verse) }
            ?: detail.occurrences.firstOrNull()?.let { Triple(it.bookId, it.chapter, it.verse) }
            ?: Triple(prefs.bookId, prefs.chapter, 1)

        val resolvedVerse = resolveSingleVerseForStudio(
            bookId = anchor.first,
            chapter = anchor.second,
            verse = anchor.third
        ) ?: resolveSingleVerseForStudio(prefs.bookId, prefs.chapter, 1)
            ?: return@withContext null

        val resolvedBook = books.value.firstOrNull { it.id == resolvedVerse.bookId }
        val sense = TheologicalAndTskCatalog.resolveTheologicalSense(detail.entry, detail.code)
        val payload = TheologicalSynthesisVideoBuilder.buildPayloadFromStrongDetail(
            code = detail.code,
            entry = detail.entry,
            topGlosses = detail.topGlosses,
            totalOccurrences = detail.totalOccurrenceCount,
            sense = sense
        )
        TheologicalStudioSeed(
            baseVerse = resolvedVerse,
            baseBook = resolvedBook,
            payload = payload
        )
    }

    suspend fun prepareMiniOutlineStudioSeed(outlineWithTopics: OutlineWithTopics? = null): MiniOutlineStudioSeed? {
        val prefs = readerPrefs.value
        val parsed = outlineWithTopics?.outline?.baseReference
            ?.takeIf { it.isNotBlank() }
            ?.let { LexicalDiffEngine.parseOutlineReference(it) }

        val targetBookId = parsed?.bookId ?: prefs.bookId
        val targetChapter = parsed?.chapter ?: prefs.chapter
        val targetVerseNum = parsed?.verse ?: 1
        val targetTransId = parsed?.translationId
            ?: outlineWithTopics?.outline?.defaultTranslationId?.takeIf { it.isNotBlank() }
            ?: prefs.primaryTranslationId

        val resolvedVerse = resolveSingleVerseForStudio(
            bookId = targetBookId,
            chapter = targetChapter,
            verse = targetVerseNum,
            preferredTranslationId = targetTransId
        ) ?: return null

        val resolvedBook = books.value.firstOrNull { it.id == resolvedVerse.bookId }

        if (outlineWithTopics == null) {
            return MiniOutlineStudioSeed(
                baseVerse = resolvedVerse,
                baseBook = resolvedBook,
                title = "",
                body = ""
            )
        }

        val topicLines = outlineWithTopics.sortedTopics
            .mapNotNull { topic ->
                val cleanTitle = topic.title.trim()
                val cleanBody = RichTextEngine.stripMarkupForPlainText(topic.bodyRich).trim()
                when {
                    cleanTitle.isNotBlank() -> "• $cleanTitle"
                    cleanBody.isNotBlank() -> "• ${cleanBody.lineSequence().firstOrNull()?.take(90).orEmpty()}"
                    else -> null
                }
            }
        val starterBody = when {
            topicLines.isNotEmpty() -> topicLines.joinToString("\n").take(420)
            outlineWithTopics.outline.subtitle.isNotBlank() -> outlineWithTopics.outline.subtitle.trim().take(420)
            else -> RichTextEngine.stripMarkupForPlainText(outlineWithTopics.outline.introductionRich).trim().take(420)
        }

        return MiniOutlineStudioSeed(
            baseVerse = resolvedVerse,
            baseBook = resolvedBook,
            title = outlineWithTopics.outline.title.trim().take(70),
            body = starterBody
        )
    }

    // Exports, Imports & Library Downloads (delegated)
    fun exportOutlinePdfToUri(
        uri: Uri,
        outlineWithTopics: OutlineWithTopics,
        style: com.example.domain.OutlinePdfStyle = com.example.domain.OutlinePdfStyle.SERMON
    ) = libraryCoordinator.exportOutlinePdfToUri(uri, outlineWithTopics, style)

    fun createShareablePdf(
        outlineWithTopics: OutlineWithTopics,
        style: com.example.domain.OutlinePdfStyle = com.example.domain.OutlinePdfStyle.SERMON,
        onReady: (Uri) -> Unit
    ) = libraryCoordinator.createShareablePdf(outlineWithTopics, style, onReady)

    fun exportAiExamplePdfToUri(uri: Uri) =
        libraryCoordinator.exportAiExamplePdfToUri(uri)

    fun createShareableAiExamplePdf(onReady: (Uri) -> Unit) =
        libraryCoordinator.createShareableAiExamplePdf(onReady)

    fun exportSeriesPdfToUri(uri: Uri, series: SermonSeries, outlines: List<OutlineWithTopics>) =
        libraryCoordinator.exportSeriesPdfToUri(uri, series, outlines)

    fun createShareableSeriesPdf(series: SermonSeries, outlines: List<OutlineWithTopics>, onReady: (Uri) -> Unit) =
        libraryCoordinator.createShareableSeriesPdf(series, outlines, onReady)

    fun exportNotebookPdfToUri(uri: Uri, scope: NotebookExportScope) =
        libraryCoordinator.exportNotebookPdfToUri(uri, scope)

    fun createShareableNotebookPdf(scope: NotebookExportScope, onReady: (Uri) -> Unit) =
        libraryCoordinator.createShareableNotebookPdf(scope, onReady)

    fun importLocalDatabaseFiles(uris: List<Uri>) =
        libraryCoordinator.importLocalDatabaseFiles(uris)

    fun downloadCatalogItem(item: GitHubCatalogItem) =
        libraryCoordinator.downloadCatalogItem(item)

    fun downloadAllStudiesPack() =
        libraryCoordinator.downloadAllStudiesPack()

    fun openStudyExportSheet(
        scope: StudyExportScope = StudyExportScope.ALL_STUDIES,
        singleOutline: OutlineWithTopics? = null
    ) = libraryCoordinator.openStudyExportSheet(scope, singleOutline)

    fun dismissStudyExportSheet() = libraryCoordinator.dismissStudyExportSheet()
    fun dismissPendingStudyImport() = libraryCoordinator.dismissPendingStudyImport()

    fun updateCollaboratorName(name: String) {
        viewModelScope.launch { repository.updateCollaboratorName(name) }
    }

    fun buildCollaborativeStudyPackage(
        scope: StudyExportScope,
        singleOutline: OutlineWithTopics?,
        includeRelatedNotesForSingle: Boolean,
        packageTitle: String,
        authorName: String,
        revisionNote: String
    ): CollaborativeStudyPackage = libraryCoordinator.buildCollaborativeStudyPackage(
        scopeFilter = scope,
        singleOutline = singleOutline,
        includeRelatedNotesForSingle = includeRelatedNotesForSingle,
        packageTitle = packageTitle,
        authorName = authorName,
        revisionNote = revisionNote
    )

    fun exportFullVaultBackupToUri(uri: Uri) =
        libraryCoordinator.exportFullVaultBackupToUri(uri)

    fun exportStudyPackageToUri(uri: Uri, pkg: CollaborativeStudyPackage) =
        libraryCoordinator.exportStudyPackageToUri(uri, pkg)

    fun createShareableStudyPackageFile(pkg: CollaborativeStudyPackage, onReady: (Uri) -> Unit) =
        libraryCoordinator.createShareableStudyPackageFile(pkg, onReady)

    fun inspectStudyPackageUri(uri: Uri) = libraryCoordinator.inspectStudyPackageUri(uri)

    fun confirmStudyPackageImport(
        strategy: StudyMergeStrategy,
        includeOutlines: Boolean,
        includeNotes: Boolean,
        includeHighlights: Boolean
    ) = libraryCoordinator.confirmStudyPackageImport(strategy, includeOutlines, includeNotes, includeHighlights)

    // Lumina Worship Wi-Fi Bridge (emet-bridge-v1)
    fun openLuminaConnectDialog() = luminaController.openConnectDialog(fromPendingAction = false)
    fun dismissLuminaConnectDialog() = luminaController.dismissConnectDialog()
    fun testAndConnectLumina(url: String) = luminaController.testAndConnect(url, silent = false)
    fun retryLuminaPairing() = luminaController.retryPairing()
    fun cancelLuminaPairing() = luminaController.cancelWaitingAuthorization()
    fun updateLuminaDeviceName(name: String) = luminaController.updateDeviceName(name)
    fun disconnectLumina() = luminaController.disconnect()
    fun clearLuminaServer() = luminaController.clearSavedServer()
    fun scanLuminaWifi() = luminaController.startWifiScan()
    fun toggleLuminaRemoteBar() = luminaController.toggleRemoteBarExpanded()

    fun projectVersesToLumina(verses: List<BibleVerse>, nextPreview: String? = null) =
        luminaController.projectVerses(verses, nextPreview)

    fun projectReferenceToLumina(reference: String, preferredTranslationId: String? = null) =
        luminaController.projectReference(reference, preferredTranslationId)

    fun sendOutlineToLumina(outlineWithTopics: OutlineWithTopics, projectNow: Boolean) =
        luminaController.sendOutline(outlineWithTopics, projectNow)

    fun projectSlideToLumina(
        outlineTitle: String,
        blockKind: String = "point",
        label: String = "",
        headline: String,
        rawBody: String = "",
        nextPreview: String = ""
    ) = luminaController.projectSlide(outlineTitle, blockKind, label, headline, rawBody, nextPreview)

    fun sendLuminaCommand(action: LuminaCommandAction, jumpIndex: Int? = null) =
        luminaController.sendCommand(action, jumpIndex)

    override fun onCleared() {
        super.onCleared()
        luminaController.shutdown()
        ttsController.shutdown()
        PortugueseTranslator.close()
    }

    private data class ChapterPart1(
        val primaryVerses: List<BibleVerse>,
        val secondaryVerses: List<BibleVerse>,
        val interlinear: List<InterlinearWord>,
        val highlights: List<VerseHighlight>
    )

    private data class ChapterPart2(
        val notes: List<VerseNote>,
        val crossRefs: List<CrossReference>,
        val availableChapters: List<Int>,
        val availableBookIds: List<Int>
    )

    private data class ChapterPart3(
        val commentaries: List<VerseCommentary>,
        val availableChaptersByBook: Map<Int, Set<Int>>,
        val isBookInterlinearReady: Boolean
    )

    private data class DevotionalInternalState(
        val isOpen: Boolean = false,
        val isLoading: Boolean = true,
        val allEntries: List<DailyDevotionalEntry> = emptyList(),
        val todayDateKey: String = DevotionalCatalog.todayDateKey(),
        val selectedDateKey: String = DevotionalCatalog.todayDateKey(),
        val selectedPeriod: DevotionalPeriod = DevotionalPeriod.MORNING,
        val showNightVigilSuggestion: Boolean = false,
        val monthFilter: Int? = null,
        val explorerPeriodFilter: DevotionalPeriod? = null,
        val searchQuery: String = "",
        val previewOutline: OutlineWithTopics? = null
    )

    private data class Tuple4<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}

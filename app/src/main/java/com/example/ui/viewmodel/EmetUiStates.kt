package com.example.ui.viewmodel

import com.example.data.local.EmetSeedCatalog
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.CrossReference
import com.example.data.model.InterlinearWord
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineVerseTrayItem
import com.example.data.model.OutlineWithTopics
import com.example.data.model.SermonDeliveryLog
import com.example.data.model.StrongBookDistribution
import com.example.data.model.StrongEntry
import com.example.data.model.StrongGlossStat
import com.example.data.model.StrongOccurrence
import com.example.data.model.VerseCommentary
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.data.model.VerseVersionComparison
import com.example.data.repository.ReaderPreferences
import com.example.domain.DailyDevotionalEntry
import com.example.domain.DevotionalCatalog
import com.example.domain.DevotionalPeriod
import com.example.domain.MorphologyAnalysis
import com.example.domain.ResolvedVerseCommentary
import com.example.domain.StrongCooccurrenceDisplayItem
import com.example.domain.TheologicalAndTskCatalog
import com.example.domain.TheologicalDictionaryEntry

enum class EmetNavTab(val label: String) {
    HOME("Início"),
    READER("Bíblia"),
    LEXICON("Pesquisar"),
    OUTLINES("Esboços"),
    NOTEBOOK("Caderno")
}

enum class ReferenceTab(val label: String) {
    VERSES("Versos"),
    LEXICONS("Strong"),
    THEOLOGICAL_DICTIONARY("Temas"),
    ASSISTANT("Assistente")
}

enum class OutlinesHubTab(val label: String) {
    OUTLINES("Esboços"),
    SERIES("Séries"),
    SCHEDULE("Agenda")
}

data class HistoryNavigationState(
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false
)

data class PendingVerseScroll(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val requestId: Long
)

data class ReaderUiState(
    val isReady: Boolean = false,
    val preferences: ReaderPreferences = ReaderPreferences(),
    val translations: List<BibleTranslation> = emptyList(),
    val books: List<BibleBook> = emptyList(),
    val availableBookIds: Set<Int> = emptySet(),
    val availableChapters: List<Int> = emptyList(),
    val availableChaptersByBook: Map<Int, Set<Int>> = emptyMap(),
    val currentBook: BibleBook? = null,
    val primaryVerses: List<BibleVerse> = emptyList(),
    val secondaryVerses: List<BibleVerse> = emptyList(),
    val interlinearByVerse: Map<Int, List<InterlinearWord>> = emptyMap(),
    val isBookInterlinearReady: Boolean = false,
    val highlightsByVerse: Map<Int, VerseHighlight> = emptyMap(),
    val notesByVerse: Map<Int, List<VerseNote>> = emptyMap(),
    val crossRefsByVerse: Map<Int, List<CrossReference>> = emptyMap(),
    val commentariesByVerse: Map<Int, List<VerseCommentary>> = emptyMap(),
    val commentaryContextByVerse: Map<Int, List<ResolvedVerseCommentary>> = emptyMap()
)

data class StrongSheetState(
    val code: String,
    val entry: StrongEntry?,
    val clickedWord: InterlinearWord? = null,
    val morphology: MorphologyAnalysis? = null,
    val occurrences: List<StrongOccurrence> = emptyList(),
    val totalOccurrenceCount: Int = 0,
    val bookDistribution: List<StrongBookDistribution> = emptyList(),
    val topGlosses: List<StrongGlossStat> = emptyList(),
    val selectedBookFilterId: Int? = null,
    val navigationTrail: List<String> = emptyList(),
    val relatedEntries: List<StrongEntry> = emptyList()
)

data class ChapterComparatorState(
    val isOpen: Boolean = false,
    val bookId: Int = 43,
    val chapter: Int = 1,
    val selectedTranslationIds: List<String> = emptyList(),
    val versesByNumber: Map<Int, List<VerseVersionComparison>> = emptyMap(),
    val highlightDiffs: Boolean = true,
    val isLoading: Boolean = false
)

data class LexiconSearchState(
    val activeTab: ReferenceTab = ReferenceTab.VERSES,
    val query: String = "",
    val testamentFilter: String = "ALL", // ALL, AT, NT
    val divisionFilter: String = "ALL", // ALL, PENTATEUCH, HISTORICAL, WISDOM, PROPHETS, GOSPELS, EPISTLES, REVELATION
    val bookFilterId: Int? = null,
    val ignorePunctuation: Boolean = true,
    val languageFilter: String = "ALL", // ALL, HEBREW, GREEK
    val onlyFavoriteStrongs: Boolean = false,
    val posFilter: String = "ALL", // ALL, VERB, NOUN, ADJECTIVE, ADVERB
    val onlyTheological: Boolean = false,
    val onlyDetailed: Boolean = false,
    val deduplicateCodes: Boolean = true,
    val theologicalCategoryFilter: String = "Todos",
    val strongResults: List<StrongEntry> = emptyList(),
    val verseResults: List<BibleVerse> = emptyList(),
    val theologicalResults: List<TheologicalDictionaryEntry> = TheologicalAndTskCatalog.dictionaryEntries,
    val multiStrongPair: Pair<String, String>? = null,
    val multiStrongCooccurrenceTotal: Int = 0,
    val multiStrongCooccurrences: List<StrongCooccurrenceDisplayItem> = emptyList()
)

data class PulpitSessionState(
    val outlineWithTopics: OutlineWithTopics? = null,
    val elapsedSeconds: Int = 0,
    val timerRunning: Boolean = false,
    val fontSizeSp: Float = 22f,
    val lineHeightMultiplier: Float = 1.55f,
    val amoledOverride: Boolean = false,
    val warning5MinTriggered: Boolean = false,
    val overtimeTriggered: Boolean = false,
    val isTeleprompterActive: Boolean = false,
    val teleprompterSpeedLevel: Int = 2,
    val targetDurationOverrideMinutes: Int? = null,
    val showRemainingCountdown: Boolean = false,
    val completedSectionKeys: Set<String> = emptySet(),
    val viewMode: com.example.data.model.PulpitViewMode = com.example.data.model.PulpitViewMode.CONTINUOUS_SCROLL,
    val activeCardIndex: Int = 0,
    val isCompactHeader: Boolean = false,
    val allVersesExpanded: Boolean = false
) {
    val isActive: Boolean get() = outlineWithTopics != null
    val effectiveTargetMinutes: Int
        get() = (targetDurationOverrideMinutes ?: outlineWithTopics?.outline?.targetDurationMinutes ?: 35)
            .coerceIn(5, 180)
}

data class OutlineTopicDraft(
    val localKey: Long,
    val title: String,
    val bodyRich: String,
    val linkedReferences: String,
    val strongRefs: String,
    val dayLabel: String = "",
    val ministerName: String = "",
    val scheduledDateLabel: String = ""
) {
    fun toEntity(outlineId: Long, index: Int): OutlineTopic = OutlineTopic(
        id = 0,
        outlineId = outlineId,
        orderIndex = index,
        title = title.trim().ifBlank { dayLabel.trim().ifBlank { "Tópico ${index + 1}" } },
        bodyRich = bodyRich.trim(),
        linkedReferences = linkedReferences,
        strongRefs = strongRefs,
        dayLabel = dayLabel.trim(),
        ministerName = ministerName.trim(),
        scheduledDateLabel = scheduledDateLabel.trim()
    )
}

sealed interface OutlineInsertTarget {
    data object INTRO : OutlineInsertTarget
    data class TOPIC(val index: Int) : OutlineInsertTarget
    data object CONCLUSION : OutlineInsertTarget
}

data class EditorBiblePaneState(
    val translationId: String = EmetSeedCatalog.DEFAULT_TRANSLATION_ID,
    val bookId: Int = 43,
    val chapter: Int = 1,
    val verses: List<BibleVerse> = emptyList(),
    val availableChaptersByBook: Map<Int, Set<Int>> = emptyMap(),
    val searchQuery: String = "",
    val searchResults: List<BibleVerse> = emptyList()
)

data class OutlineEditorDraftState(
    val isOpen: Boolean = false,
    val outlineId: Long = 0L,
    val autoSaveEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val title: String = "",
    val subtitle: String = "",
    val category: String = "Expositivo",
    val baseReference: String = "",
    val defaultTranslationId: String = "",
    val targetDurationText: String = "35",
    val introductionRich: String = "",
    val conclusionRich: String = "",
    val showIntroSection: Boolean = true,
    val showConclusionSection: Boolean = true,
    val showVerseTraySection: Boolean = true,
    val isCampaignRosterMode: Boolean = false,
    val topics: List<OutlineTopicDraft> = emptyList(),
    val trayItems: List<OutlineVerseTrayItem> = emptyList(),
    val deliveryLogs: List<SermonDeliveryLog> = emptyList(),
    val seriesId: Long? = null,
    val seriesOrder: Int = 0,
    val linkedScheduleId: Long? = null,
    val insertTarget: OutlineInsertTarget = OutlineInsertTarget.TOPIC(0),
    val isAutoSaving: Boolean = false,
    val lastAutoSavedAt: Long = 0L
)

data class DevotionalUiState(
    val isOpen: Boolean = false,
    val isLoading: Boolean = true,
    val allEntries: List<DailyDevotionalEntry> = emptyList(),
    val todayDateKey: String = "",
    val selectedDateKey: String = "",
    val selectedPeriod: DevotionalPeriod = DevotionalPeriod.MORNING,
    val selectedEntry: DailyDevotionalEntry? = null,
    val resolvedBibleVerseText: String = "",
    val resolvedTranslationShortName: String = "",
    val readDateKeys: Set<String> = emptySet(),
    val readEveningDateKeys: Set<String> = emptySet(),
    val nightVigilEnabled: Boolean = false,
    val nightVigilPromptDismissed: Boolean = false,
    val showNightVigilSuggestion: Boolean = false,
    val devotionalFontSizeSp: Float = 18f,
    val monthFilter: Int? = null,
    val explorerPeriodFilter: DevotionalPeriod? = null,
    val searchQuery: String = "",
    val filteredEntries: List<DailyDevotionalEntry> = emptyList(),
    val previewOutline: OutlineWithTopics? = null
) {
    val todayMorningEntry: DailyDevotionalEntry?
        get() = DevotionalCatalog.findEntryForDate(allEntries, todayDateKey, DevotionalPeriod.MORNING)

    val todayEveningEntry: DailyDevotionalEntry?
        get() = DevotionalCatalog.findEntryForDate(allEntries, todayDateKey, DevotionalPeriod.EVENING)

    val selectedDayEveningEntry: DailyDevotionalEntry?
        get() = DevotionalCatalog.findEntryForDate(allEntries, selectedDateKey, DevotionalPeriod.EVENING)

    val homeActivePeriod: DevotionalPeriod
        get() = DevotionalCatalog.defaultPeriodForNow(
            nightVigilEnabled = nightVigilEnabled,
            isTodayMorningRead = todayDateKey in readDateKeys
        )

    val todayEntry: DailyDevotionalEntry?
        get() = if (homeActivePeriod == DevotionalPeriod.EVENING) {
            todayEveningEntry ?: todayMorningEntry
        } else {
            todayMorningEntry
        }

    val readCount: Int
        get() = readDateKeys.size.coerceAtMost(366)

    val eveningReadCount: Int
        get() = readEveningDateKeys.size.coerceAtMost(366)

    val totalReadCount: Int
        get() = (readCount + eveningReadCount).coerceAtMost(732)

    fun isEntryRead(entry: DailyDevotionalEntry): Boolean {
        return if (entry.period == DevotionalPeriod.EVENING) {
            entry.dateKey in readEveningDateKeys
        } else {
            entry.dateKey in readDateKeys
        }
    }
}

data class LibraryDownloadUiState(
    val isDownloading: Boolean = false,
    val activeItemId: String? = null,
    val statusText: String = "",
    val progressFraction: Float? = null,
    val queueLabel: String = ""
)

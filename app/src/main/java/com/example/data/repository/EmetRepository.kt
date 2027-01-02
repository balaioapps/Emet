package com.example.data.repository

import android.content.Context
import com.example.data.local.EmetDao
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
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineVerseTrayItem
import com.example.data.model.OutlineWithTopics
import com.example.data.model.PassageHistoryEntry
import com.example.data.model.PreachingScheduleEntry
import com.example.data.model.ReaderFontStyle
import com.example.data.model.ReaderHorizontalMargin
import com.example.data.model.ReaderLayoutStyle
import com.example.data.model.ReaderLineSpacing
import com.example.data.model.ReaderTextAlignment
import com.example.data.model.ReadingMode
import com.example.data.model.ReadingPlanDay
import com.example.data.model.SermonDeliveryLog
import com.example.data.model.SermonOutline
import com.example.data.model.SermonSeries
import com.example.data.model.StrongBookDistribution
import com.example.data.model.StrongCooccurrenceVerse
import com.example.data.model.StrongEntry
import com.example.data.model.StrongGlossStat
import com.example.data.model.StrongOccurrence
import com.example.data.model.StudyResetSelection
import com.example.data.model.VerseBookmark
import com.example.data.model.VerseCommentary
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.data.model.VerseVersionComparison
import com.example.data.model.makeVerseKey
import com.example.domain.BundledBiblesIndexProgress
import com.example.domain.BundledPortugueseStudyInstaller
import com.example.domain.CollaborativeStudyPackage
import com.example.domain.OfflineDbImporter
import com.example.domain.DevotionalPeriod
import com.example.domain.OwnVoiceCatalog
import com.example.domain.ReadingPlanCatalog
import com.example.domain.StudyImportResult
import com.example.domain.StudyMergeStrategy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Locale

data class ReaderPreferences(
    val primaryTranslationId: String = EmetSeedCatalog.DEFAULT_TRANSLATION_ID,
    val secondaryTranslationId: String = EmetSeedCatalog.DEFAULT_SECONDARY_ID,
    val bookId: Int = 43, // João
    val chapter: Int = 1,
    val readingMode: ReadingMode = ReadingMode.INTERLINEAR,
    val fontSizeSp: Float = 18f,
    val appTheme: EmetAppTheme = EmetAppTheme.SEPIA,
    val hasSeenFirstLaunchPrompt: Boolean = false,
    val initialSetupCompleted: Boolean = false,
    val hasUserSelectedPrimary: Boolean = false,
    val collaboratorName: String = "",
    val activeReadingPlanId: String = ReadingPlanCatalog.PLAN_BIBLE_365,
    val interlinearCompactMode: Boolean = false,
    val interlinearGrammarColors: Boolean = true,
    val interlinearShowTranslit: Boolean = true,
    val interlinearShowMorphTags: Boolean = true,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 7,
    val dailyReminderMinute: Int = 30,
    val verseOfDayNotificationEnabled: Boolean = false,
    val verseOfDayNotificationHour: Int = 8,
    val verseOfDayNotificationMinute: Int = 0,
    val hasSeenVerseOfDayNotificationPrompt: Boolean = false,
    val lastPdfStyle: String = "DAILY_MESSAGE",
    val lastReferenceTab: String = "VERSES",
    val lastOutlinesHubTab: String = "OUTLINES",
    val recentSearchQueries: List<String> = emptyList(),
    val pinnedOutlineIds: Set<Long> = emptySet(),
    val ttsOwnVoiceId: String = OwnVoiceCatalog.DEFAULT_PROFILE_ID,
    val ttsPitch: Float = 1.0f,
    val ttsSpeechRate: Float = 1.0f,
    val ttsAnnounceVerseNumbers: Boolean = false,
    val ttsVersePauseMs: Long = 450L,
    val ttsAutoAdvanceChapter: Boolean = true,
    val readerFontStyle: ReaderFontStyle = ReaderFontStyle.NEWSREADER,
    val readerLineSpacing: ReaderLineSpacing = ReaderLineSpacing.COMFORTABLE,
    val readerTextAlignment: ReaderTextAlignment = ReaderTextAlignment.START,
    val readerHorizontalMargin: ReaderHorizontalMargin = ReaderHorizontalMargin.MEDIUM,
    val readerLayoutStyle: ReaderLayoutStyle = ReaderLayoutStyle.CLEAN_VERSES,
    val showVerseStudyChips: Boolean = false,
    val keepReaderScreenOn: Boolean = false,
    val favoriteStrongCodes: Set<String> = emptySet(),
    val recentStrongCodes: List<String> = emptyList(),
    val readDevotionalKeys: Set<String> = emptySet(),
    val readEveningDevotionalKeys: Set<String> = emptySet(),
    val nightVigilEnabled: Boolean = false,
    val nightVigilPromptDismissed: Boolean = false,
    val devotionalFontSizeSp: Float = 18f,
    val imageStudio: ImageStudioPreferences = ImageStudioPreferences(),
    val luminaServerUrl: String = "",
    val luminaAutoConnect: Boolean = true,
    val luminaClientId: String = "",
    val luminaAuthToken: String = "",
    val luminaDeviceName: String = "",
    val lastFullBackupEpochMs: Long = 0L,
    val lastFullBackupItemCount: Int = 0,
    val backupReminderDismissedAtMs: Long = 0L,
    val readingPlanStartEpochDays: Map<String, Long> = emptyMap()
)

data class ImageStudioPreferences(
    val aspectRatioName: String = "STORY_9_16",
    val themeName: String = "DARK_SCHOLAR",
    val fontStyleName: String = "EDITORIAL_SERIF",
    val lineSpacingName: String = "COMFORTABLE",
    val textureStyleName: String = "VIGNETTE",
    val textAlignmentName: String = "CENTER",
    val frameStyleName: String = "THIN",
    val quoteStyleName: String = "CLASSIC",
    val verticalPositionName: String = "CENTER",
    val referenceStyleName: String = "CLASSIC_RULE",
    val showTranslationCode: Boolean = true,
    val ornamentStyleName: String = "NONE",
    val textScale: Float = 1.0f,
    val textShadowStyleName: String = "NONE",
    val showWatermark: Boolean = true,
    val defaultFooter: String = "",
    val videoPaceName: String = "BALANCED",
    val videoTransitionName: String = "EDITORIAL_SLIDE",
    val videoQualityName: String = "HD_720",
    val videoKenBurnsEnabled: Boolean = true,
    val videoWordSpotlightEnabled: Boolean = true,
    val videoWordAnimationName: String = if (videoWordSpotlightEnabled) "SPOTLIGHT" else "NONE",
    val savedStylesJson: String = "[]"
)

class EmetRepository(
    private val context: Context,
    private val dao: EmetDao
) {
    private val preferencesStore = ReaderPreferencesStore(context)
    private val collaborativeMerger = CollaborativeStudyMerger(dao)

    val readerPreferences: Flow<ReaderPreferences> = preferencesStore.readerPreferences

    suspend fun ensureSeeded(priorityBookId: Int = 43) = withContext(Dispatchers.IO) {
        if (dao.countBooks() < EmetSeedCatalog.books.size) {
            dao.insertBooks(EmetSeedCatalog.books)
        }

        dao.deleteCommentariesByType("MASSORETICA")

        val existingPlanDays = dao.countReadingPlanDays()
        if (existingPlanDays != ReadingPlanCatalog.EXPECTED_TOTAL_DAYS) {
            if (existingPlanDays > ReadingPlanCatalog.EXPECTED_TOTAL_DAYS) {
                dao.deleteAllReadingPlanDays()
            }
            val completeDays = ReadingPlanCatalog.buildAllCompletePlanDays(EmetSeedCatalog.books)
            completeDays.chunked(200).forEach { chunk ->
                dao.insertReadingPlanDays(chunk)
            }
        }

        val removedTranslationIds = setOf("ALM1911", "PT_LIT", "LXX_GRK", "TR_GRK", "BLIVRE")
        val protectedBundledIds = BundledPortugueseStudyInstaller.bundledBibleIds + setOf(
            EmetSeedCatalog.SBLGNT_ID,
            EmetSeedCatalog.WLC_ID
        )
        val existingTranslations = dao.getAllTranslationsOnce()
        for (tr in existingTranslations) {
            val normId = tr.id.uppercase(Locale.ROOT)
            if (normId in protectedBundledIds) continue
            if (normId in removedTranslationIds || tr.verseCount < 28_000) {
                dao.deleteVersesForTranslation(tr.id)
                dao.deleteTranslationById(tr.id)
            }
        }

        BundledPortugueseStudyInstaller.installBundledStudiesIfNeeded(
            context = context,
            dao = dao,
            priorityBookId = priorityBookId
        )

        OfflineDbImporter.importBundledAssetsIfAny(context, this@EmetRepository)
    }

    suspend fun ensureBookInterlinearReady(bookId: Int) {
        BundledPortugueseStudyInstaller.ensureBookInterlinearInstalled(context, dao, bookId)
    }

    fun isBookInterlinearReady(bookId: Int): Boolean =
        BundledPortugueseStudyInstaller.isBookInterlinearReady(bookId)

    fun observeReadyInterlinearBooks(): Flow<Set<Int>> =
        BundledPortugueseStudyInstaller.readyInterlinearBooksFlow

    suspend fun ensureBundledTranslationReady(translationId: String): Boolean =
        BundledPortugueseStudyInstaller.ensureBundledTranslationInstalled(context, dao, translationId)

    fun isBundledTranslationReady(translationId: String): Boolean =
        BundledPortugueseStudyInstaller.isBundledBibleReady(translationId)

    fun observeBundledBiblesProgress(): StateFlow<BundledBiblesIndexProgress> =
        BundledPortugueseStudyInstaller.bundledBiblesProgressFlow

    // Preferences delegates
    suspend fun markFirstLaunchPromptSeen(seen: Boolean = true) = preferencesStore.markFirstLaunchPromptSeen(seen)
    suspend fun markInitialSetupCompleted(completed: Boolean = true) = preferencesStore.markInitialSetupCompleted(completed)
    suspend fun updateReaderLocation(bookId: Int, chapter: Int) = preferencesStore.updateReaderLocation(bookId, chapter)
    suspend fun updateReadingMode(mode: ReadingMode) = preferencesStore.updateReadingMode(mode)
    suspend fun updateTranslations(primaryId: String, secondaryId: String, userInitiated: Boolean = false) =
        preferencesStore.updateTranslations(primaryId, secondaryId, userInitiated)
    suspend fun updateFontSize(sizeSp: Float) = preferencesStore.updateFontSize(sizeSp)
    suspend fun updateReaderFontStyle(style: ReaderFontStyle) = preferencesStore.updateReaderFontStyle(style)
    suspend fun updateReaderLineSpacing(spacing: ReaderLineSpacing) = preferencesStore.updateReaderLineSpacing(spacing)
    suspend fun updateReaderTextAlignment(alignment: ReaderTextAlignment) = preferencesStore.updateReaderTextAlignment(alignment)
    suspend fun updateReaderHorizontalMargin(margin: ReaderHorizontalMargin) = preferencesStore.updateReaderHorizontalMargin(margin)
    suspend fun updateReaderLayoutStyle(style: ReaderLayoutStyle) = preferencesStore.updateReaderLayoutStyle(style)
    suspend fun updateShowVerseStudyChips(show: Boolean) = preferencesStore.updateShowVerseStudyChips(show)
    suspend fun updateKeepReaderScreenOn(keepOn: Boolean) = preferencesStore.updateKeepReaderScreenOn(keepOn)
    suspend fun updateAppTheme(theme: EmetAppTheme) = preferencesStore.updateAppTheme(theme)
    suspend fun updateLastPdfStyle(styleName: String) = preferencesStore.updateLastPdfStyle(styleName)
    suspend fun updateLastReferenceTab(tabName: String) = preferencesStore.updateLastReferenceTab(tabName)
    suspend fun updateLastOutlinesHubTab(tabName: String) = preferencesStore.updateLastOutlinesHubTab(tabName)
    suspend fun recordRecentSearchQuery(query: String) = preferencesStore.recordRecentSearchQuery(query)
    suspend fun clearRecentSearchQueries() = preferencesStore.clearRecentSearchQueries()
    suspend fun togglePinnedOutlineId(outlineId: Long): Boolean = preferencesStore.togglePinnedOutlineId(outlineId)
    suspend fun recordFullBackupCompleted(itemCount: Int, timestampMs: Long = System.currentTimeMillis()) =
        preferencesStore.recordFullBackupCompleted(itemCount, timestampMs)
    suspend fun dismissBackupReminder(timestampMs: Long = System.currentTimeMillis()) =
        preferencesStore.dismissBackupReminder(timestampMs)
    suspend fun updateCollaboratorName(name: String) = preferencesStore.updateCollaboratorName(name)
    suspend fun updateActiveReadingPlan(planId: String) = preferencesStore.updateActiveReadingPlan(planId)
    suspend fun setReadingPlanStartEpochDay(planId: String, startDayIndex: Long?) =
        preferencesStore.setReadingPlanStartEpochDay(planId, startDayIndex)
    suspend fun ensureReadingPlanStartEpochDayIfMissing(planId: String, fallbackStartDayIndex: Long) =
        preferencesStore.ensureReadingPlanStartEpochDayIfMissing(planId, fallbackStartDayIndex)
    suspend fun updateInterlinearCompactMode(compact: Boolean) = preferencesStore.updateInterlinearCompactMode(compact)
    suspend fun updateInterlinearGrammarColors(enabled: Boolean) = preferencesStore.updateInterlinearGrammarColors(enabled)
    suspend fun updateInterlinearShowTranslit(show: Boolean) = preferencesStore.updateInterlinearShowTranslit(show)
    suspend fun updateInterlinearShowMorphTags(show: Boolean) = preferencesStore.updateInterlinearShowMorphTags(show)
    suspend fun updateDailyReminderSettings(enabled: Boolean, hour: Int, minute: Int) =
        preferencesStore.updateDailyReminderSettings(enabled, hour, minute)
    suspend fun updateVerseOfDayNotificationSettings(enabled: Boolean, hour: Int, minute: Int, markPromptSeen: Boolean = true) =
        preferencesStore.updateVerseOfDayNotificationSettings(enabled, hour, minute, markPromptSeen)
    suspend fun markVerseOfDayPromptSeen(seen: Boolean = true) = preferencesStore.markVerseOfDayPromptSeen(seen)
    suspend fun updateTtsOwnVoiceId(profileId: String) = preferencesStore.updateTtsOwnVoiceId(profileId)
    suspend fun updateTtsPitch(pitch: Float) = preferencesStore.updateTtsPitch(pitch)
    suspend fun updateTtsSpeechRate(rate: Float) = preferencesStore.updateTtsSpeechRate(rate)
    suspend fun updateTtsAnnounceVerseNumbers(announce: Boolean) = preferencesStore.updateTtsAnnounceVerseNumbers(announce)
    suspend fun updateTtsVersePauseMs(pauseMs: Long) = preferencesStore.updateTtsVersePauseMs(pauseMs)
    suspend fun updateTtsAutoAdvanceChapter(autoAdvance: Boolean) = preferencesStore.updateTtsAutoAdvanceChapter(autoAdvance)
    suspend fun toggleFavoriteStrongCode(rawCode: String): Boolean = preferencesStore.toggleFavoriteStrongCode(rawCode)
    suspend fun recordRecentStrongCode(rawCode: String) = preferencesStore.recordRecentStrongCode(rawCode)
    suspend fun toggleDevotionalDayRead(
        dateKey: String,
        period: DevotionalPeriod = DevotionalPeriod.MORNING
    ): Boolean = preferencesStore.toggleDevotionalDayRead(dateKey, period)
    suspend fun setNightVigilEnabled(enabled: Boolean) = preferencesStore.setNightVigilEnabled(enabled)
    suspend fun setNightVigilPromptDismissed(dismissed: Boolean) = preferencesStore.setNightVigilPromptDismissed(dismissed)
    suspend fun updateDevotionalFontSize(sizeSp: Float) = preferencesStore.updateDevotionalFontSize(sizeSp)
    suspend fun updateImageStudioPreferences(studioPrefs: ImageStudioPreferences) =
        preferencesStore.updateImageStudioPreferences(studioPrefs)
    suspend fun updateLuminaServerUrl(url: String) = preferencesStore.updateLuminaServerUrl(url)
    suspend fun updateLuminaAutoConnect(autoConnect: Boolean) = preferencesStore.updateLuminaAutoConnect(autoConnect)
    suspend fun ensureLuminaClientId(): String = preferencesStore.ensureLuminaClientId()
    suspend fun updateLuminaAuthToken(token: String) = preferencesStore.updateLuminaAuthToken(token)
    suspend fun updateLuminaDeviceName(deviceName: String) = preferencesStore.updateLuminaDeviceName(deviceName)

    // Reactive streams
    fun observeTranslations(): Flow<List<BibleTranslation>> = dao.observeTranslations()
    fun observeBooks(): Flow<List<BibleBook>> = dao.observeBooks()
    fun observeAvailableChapters(translationId: String, bookId: Int): Flow<List<Int>> =
        dao.observeAvailableChapters(translationId, bookId)
    fun observeAvailableChaptersByBook(translationId: String): Flow<Map<Int, Set<Int>>> =
        dao.observeAvailableChaptersByBook(translationId).map { pairs ->
            pairs.groupBy({ it.bookId }, { it.chapter }).mapValues { it.value.toSet() }
        }
    fun observeAvailableBookIds(translationId: String): Flow<List<Int>> =
        dao.observeAvailableBookIds(translationId)

    fun observeChapterVerses(translationId: String, bookId: Int, chapter: Int): Flow<List<BibleVerse>> =
        dao.observeChapterVerses(translationId, bookId, chapter)

    fun observeChapterInterlinear(bookId: Int, chapter: Int): Flow<List<InterlinearWord>> =
        dao.observeChapterInterlinear(bookId, chapter)

    fun observeChapterCrossReferences(bookId: Int, chapter: Int): Flow<List<CrossReference>> =
        dao.observeChapterCrossReferences(bookId, chapter)

    fun observeChapterCommentaries(bookId: Int, chapter: Int): Flow<List<VerseCommentary>> =
        dao.observeChapterCommentaries(bookId, chapter)

    fun observeChapterHighlights(bookId: Int, chapter: Int): Flow<List<VerseHighlight>> =
        dao.observeChapterHighlights(bookId, chapter)

    fun observeChapterNotes(bookId: Int, chapter: Int): Flow<List<VerseNote>> =
        dao.observeChapterNotes(bookId, chapter)

    fun observeAllHighlights(): Flow<List<VerseHighlight>> = dao.observeAllHighlights()
    fun observeAllNotes(): Flow<List<VerseNote>> = dao.observeAllNotes()
    fun observeAllStrongEntries(): Flow<List<StrongEntry>> = dao.observeAllStrongEntries()
    fun observeAllOutlines(): Flow<List<OutlineWithTopics>> = dao.observeAllOutlines()
    fun observeAllSermonSeries(): Flow<List<SermonSeries>> = dao.observeAllSermonSeries()
    fun observeAllPreachingSchedule(): Flow<List<PreachingScheduleEntry>> = dao.observeAllPreachingSchedule()
    fun observeCommentarySources(): Flow<List<String>> = dao.observeCommentarySources()
    fun observeAllReadingPlanDays(): Flow<List<ReadingPlanDay>> = dao.observeAllReadingPlanDays()
    fun observeAllCompletedChapters(): Flow<List<ChapterReadProgress>> = dao.observeAllCompletedChapters()
    fun observePassageHistory(): Flow<List<PassageHistoryEntry>> = dao.observePassageHistory()
    fun observeAllBookmarks(): Flow<List<VerseBookmark>> = dao.observeAllBookmarks()
    fun observeTrayForOutline(outlineId: Long): Flow<List<OutlineVerseTrayItem>> = dao.observeTrayForOutline(outlineId)

    fun observeDatabaseStats(): Flow<DatabaseStats> {
        val partA = combine(
            dao.observeTranslations(),
            dao.observeTotalVerseCount(),
            dao.observeTotalInterlinearCount(),
            dao.observeTotalStrongCount()
        ) { translations, verses, interlinear, strongs ->
            DatabaseStats(
                translationCount = translations.size,
                verseCount = verses,
                interlinearWordCount = interlinear,
                strongEntryCount = strongs
            )
        }
        val partB = combine(
            dao.observeTotalCommentaryCount(),
            dao.observeStrongCountByLanguage("HEBREW"),
            dao.observeStrongCountByLanguage("GREEK"),
            dao.observeTotalCrossRefCount()
        ) { comm, hebStrong, grkStrong, xrefs ->
            listOf(comm, hebStrong, grkStrong, xrefs)
        }
        val partC = combine(
            dao.observeTotalNoteCount(),
            dao.observeTotalHighlightCount(),
            dao.observeTotalOutlineCount()
        ) { noteCount, highlightCount, outlineCount ->
            Triple(noteCount, highlightCount, outlineCount)
        }
        return combine(partA, partB, partC) { a, bList, (n, h, o) ->
            a.copy(
                commentaryCount = bList[0],
                strongHebrewCount = bList[1],
                strongGreekCount = bList[2],
                crossRefCount = bList[3],
                noteCount = n,
                highlightCount = h,
                outlineCount = o
            )
        }
    }

    // Indexed Strong queries
    suspend fun getStrongByCode(code: String): StrongEntry? {
        val candidates = BibleSearchNormalizer.candidateStrongCodes(code)
        if (candidates.isEmpty()) return null
        return dao.getStrongByCodes(candidates) ?: dao.getStrongByCode(code.trim())
    }

    suspend fun getStrongOccurrences(code: String): List<StrongOccurrence> {
        val candidates = BibleSearchNormalizer.candidateStrongCodes(code)
        if (candidates.isEmpty()) return emptyList()
        return dao.getStrongOccurrencesByCodes(candidates)
    }

    suspend fun getStrongOccurrencesInBook(code: String, bookId: Int): List<StrongOccurrence> {
        val candidates = BibleSearchNormalizer.candidateStrongCodes(code)
        if (candidates.isEmpty()) return emptyList()
        return dao.getStrongOccurrencesInBookByCodes(candidates, bookId)
    }

    suspend fun getStrongTotalOccurrenceCount(code: String): Int {
        val candidates = BibleSearchNormalizer.candidateStrongCodes(code)
        if (candidates.isEmpty()) return 0
        return dao.getStrongTotalOccurrenceCountByCodes(candidates)
    }

    suspend fun getStrongBookDistribution(code: String): List<StrongBookDistribution> {
        val candidates = BibleSearchNormalizer.candidateStrongCodes(code)
        if (candidates.isEmpty()) return emptyList()
        return dao.getStrongBookDistributionByCodes(candidates)
    }

    suspend fun getStrongTopGlosses(code: String): List<StrongGlossStat> {
        val candidates = BibleSearchNormalizer.candidateStrongCodes(code)
        if (candidates.isEmpty()) return emptyList()
        return dao.getStrongTopGlossesByCodes(candidates)
    }

    suspend fun getStrongCooccurrences(
        codeA: String,
        codeB: String
    ): Pair<Int, List<StrongCooccurrenceVerse>> = withContext(Dispatchers.IO) {
        val normA = canonicalStrongCode(codeA)
        val normB = canonicalStrongCode(codeB)
        if (normA.isBlank() || normB.isBlank() || normA.equals(normB, ignoreCase = true)) {
            return@withContext 0 to emptyList()
        }
        val candidatesA = BibleSearchNormalizer.candidateStrongCodes(codeA)
        val candidatesB = BibleSearchNormalizer.candidateStrongCodes(codeB)
        if (candidatesA.isEmpty() || candidatesB.isEmpty()) {
            return@withContext 0 to emptyList()
        }
        val total = dao.countStrongCooccurrenceVersesByCodes(candidatesA, candidatesB)
        val verses = if (total > 0) dao.getStrongCooccurrenceVersesByCodes(candidatesA, candidatesB) else emptyList()
        total to verses
    }

    suspend fun searchStrong(query: String, allCached: List<StrongEntry> = emptyList()): List<StrongEntry> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext dao.searchStrongEntries("")

            val exactCodeMatch = if (STRONG_QUERY_REGEX.matches(trimmed)) {
                getStrongByCode(trimmed)
            } else {
                null
            }
            val sqlHits = dao.searchStrongEntries(trimmed)
            val combined = LinkedHashMap<String, StrongEntry>()
            exactCodeMatch?.let { combined[canonicalStrongCode(it.code)] = it }
            sqlHits.forEach { combined.putIfAbsent(canonicalStrongCode(it.code), it) }

            val normalizedNeedle = BibleSearchNormalizer.normalizeForBibleSearch(trimmed)
            val canonicalQueryCode = canonicalStrongCode(trimmed)
            if (normalizedNeedle.length >= 2 && combined.size < 40) {
                val pool = allCached.ifEmpty { dao.observeAllStrongEntries().first() }
                for (entry in pool) {
                    if (combined.size >= 120) break
                    val canonKey = canonicalStrongCode(entry.code)
                    if (canonKey in combined) continue
                    val effectiveRelated = entry.relatedStrongs.ifBlank {
                        com.example.domain.StrongFamilyCatalog.resolveRelatedCsv(entry.code)
                    }
                    val matches = BibleSearchNormalizer.normalizeForBibleSearch(entry.code).contains(normalizedNeedle) ||
                        BibleSearchNormalizer.normalizeForBibleSearch(entry.transliteration).contains(normalizedNeedle) ||
                        BibleSearchNormalizer.normalizeForBibleSearch(entry.shortDef).contains(normalizedNeedle) ||
                        BibleSearchNormalizer.normalizeForBibleSearch(entry.semanticDomain).contains(normalizedNeedle) ||
                        BibleSearchNormalizer.normalizeForBibleSearch(entry.detailedDef).contains(normalizedNeedle) ||
                        BibleSearchNormalizer.normalizeForBibleSearch(entry.bdbThayerDef).contains(normalizedNeedle) ||
                        BibleSearchNormalizer.normalizeForBibleSearch(entry.abbottSmithNotes).contains(normalizedNeedle) ||
                        BibleSearchNormalizer.normalizeForBibleSearch(entry.etymology).contains(normalizedNeedle) ||
                        BibleSearchNormalizer.normalizeForBibleSearch(entry.usageSummary).contains(normalizedNeedle) ||
                        (canonicalQueryCode.length >= 2 && effectiveRelated.contains(canonicalQueryCode, ignoreCase = true))
                    if (matches) {
                        combined[canonKey] = entry
                    }
                }
            }
            combined.values.take(120)
        }

    suspend fun getChapterAcrossTranslations(
        translationIds: List<String>,
        bookId: Int,
        chapter: Int
    ): List<BibleVerse> = withContext(Dispatchers.IO) {
        if (translationIds.isEmpty()) emptyList()
        else dao.getChapterAcrossTranslations(translationIds, bookId, chapter)
    }

    suspend fun searchVerses(
        translationId: String,
        query: String,
        testamentFilter: String = "ALL",
        divisionFilter: String = "ALL",
        bookFilterId: Int? = null,
        ignorePunctuation: Boolean = true
    ): List<BibleVerse> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        val (minBook, maxBook) = when {
            bookFilterId != null && bookFilterId in 1..66 -> bookFilterId to bookFilterId
            divisionFilter != "ALL" -> when (divisionFilter) {
                "PENTATEUCH" -> 1 to 5
                "HISTORICAL" -> 6 to 17
                "WISDOM" -> 18 to 22
                "PROPHETS" -> 23 to 39
                "GOSPELS" -> 40 to 43
                "EPISTLES" -> 44 to 65
                "REVELATION" -> 66 to 66
                else -> 1 to 66
            }
            testamentFilter == "AT" -> 1 to 39
            testamentFilter == "NT" -> 40 to 66
            else -> 1 to 66
        }

        val normalizedNeedle = if (ignorePunctuation) {
            BibleSearchNormalizer.normalizeForBibleSearch(trimmed)
        } else {
            trimmed.lowercase(Locale.ROOT)
        }
        if (normalizedNeedle.isEmpty()) return@withContext emptyList()

        val limit = 150
        val matches = ArrayList<BibleVerse>(32)
        var startBook = minBook
        while (startBook <= maxBook && matches.size < limit) {
            val endBook = minOf(startBook + 5, maxBook)
            val chunk = dao.getVersesInBookRange(translationId, startBook, endBook)
            for (verse in chunk) {
                val hit = if (!ignorePunctuation) {
                    verse.text.lowercase(Locale.ROOT).contains(normalizedNeedle)
                } else {
                    BibleSearchNormalizer.normalizeForBibleSearch(verse.text).contains(normalizedNeedle)
                }
                if (hit) {
                    matches.add(verse)
                    if (matches.size >= limit) break
                }
            }
            startBook = endBook + 1
        }
        matches
    }

    suspend fun resolveCrossRefVerseTexts(
        translationId: String,
        refs: List<CrossReference>
    ): Map<String, String> = withContext(Dispatchers.IO) {
        if (refs.isEmpty()) return@withContext emptyMap()
        val uniqueRefs = refs.distinctBy { "${it.toBookId}:${it.toChapter}:${it.toVerse}" }
        val translationOrder = if (translationId != EmetSeedCatalog.DEFAULT_TRANSLATION_ID) {
            listOf(translationId, EmetSeedCatalog.DEFAULT_TRANSLATION_ID)
        } else {
            listOf(translationId)
        }

        val verseByKey = HashMap<String, String>(uniqueRefs.size)
        val groupedByChapter = uniqueRefs.groupBy { it.toBookId to it.toChapter }
        for ((bookChapter, chapterRefs) in groupedByChapter) {
            val (bookId, chapter) = bookChapter
            val chapterVerses = dao.getChapterAcrossTranslations(translationOrder, bookId, chapter)
            if (chapterVerses.isEmpty()) continue
            val primaryByVerse = HashMap<Int, String>()
            val fallbackByVerse = HashMap<Int, String>()
            for (v in chapterVerses) {
                if (v.text.isBlank()) continue
                if (v.translationId == translationId) {
                    primaryByVerse[v.verse] = v.text.trim()
                } else if (v.translationId == EmetSeedCatalog.DEFAULT_TRANSLATION_ID) {
                    fallbackByVerse[v.verse] = v.text.trim()
                }
            }
            for (ref in chapterRefs) {
                val text = primaryByVerse[ref.toVerse] ?: fallbackByVerse[ref.toVerse]
                if (!text.isNullOrBlank()) {
                    verseByKey["${ref.toBookId}:${ref.toChapter}:${ref.toVerse}"] = text
                }
            }
        }
        verseByKey
    }

    suspend fun getSingleVerse(translationId: String, bookId: Int, chapter: Int, verse: Int): BibleVerse? =
        dao.getSingleVerse(translationId, bookId, chapter, verse)

    suspend fun getChapterVersesOnce(translationId: String, bookId: Int, chapter: Int): List<BibleVerse> =
        dao.getChapterVersesOnce(translationId, bookId, chapter)

    suspend fun getCrossReferencesForVerse(
        bookId: Int,
        chapter: Int,
        verse: Int,
        limit: Int = 12
    ): List<CrossReference> = withContext(Dispatchers.IO) {
        dao.getCrossReferencesForVerse(bookId, chapter, verse, limit)
    }

    suspend fun getCommentariesForVerse(
        bookId: Int,
        chapter: Int,
        verse: Int,
        limit: Int = 10
    ): List<VerseCommentary> = withContext(Dispatchers.IO) {
        dao.getCommentariesForVerse(bookId, chapter, verse, limit)
    }

    suspend fun searchCommentaries(query: String, limit: Int = 20): List<VerseCommentary> =
        withContext(Dispatchers.IO) {
            dao.searchCommentaries(query, limit)
        }

    suspend fun getInterlinearForVerse(
        bookId: Int,
        chapter: Int,
        verse: Int
    ): List<InterlinearWord> = withContext(Dispatchers.IO) {
        dao.getInterlinearForVerse(bookId, chapter, verse)
    }

    suspend fun getVerseAcrossAllVersions(
        bookId: Int,
        chapter: Int,
        verse: Int
    ): List<VerseVersionComparison> = withContext(Dispatchers.IO) {
        val translationsMap = dao.getAllTranslationsOnce().associateBy { it.id }
        val verses = dao.getVerseAcrossAllTranslations(bookId, chapter, verse)
        val isOt = bookId <= 39
        verses.mapNotNull { v ->
            val tr = translationsMap[v.translationId] ?: return@mapNotNull null
            val compatibleOriginal = when (tr.id) {
                EmetSeedCatalog.WLC_ID -> isOt
                EmetSeedCatalog.SBLGNT_ID -> !isOt
                else -> true
            }
            if (!compatibleOriginal) null else VerseVersionComparison(tr, v.text)
        }.sortedWith(
            compareBy<VerseVersionComparison>(
                { it.translation.isOriginal },
                { it.translation.shortName }
            )
        )
    }

    suspend fun getVerseHighlightOnce(bookId: Int, chapter: Int, verse: Int): VerseHighlight? =
        dao.getHighlightOnce(makeVerseKey(bookId, chapter, verse))

    suspend fun restoreHighlight(highlight: VerseHighlight) = dao.upsertHighlight(highlight)

    suspend fun setVerseHighlight(bookId: Int, chapter: Int, verse: Int, theme: HighlightTheme?) {
        val key = makeVerseKey(bookId, chapter, verse)
        if (theme == null) {
            dao.deleteHighlight(key)
        } else {
            dao.upsertHighlight(
                VerseHighlight(
                    verseKey = key,
                    bookId = bookId,
                    chapter = chapter,
                    verse = verse,
                    themeId = theme.id
                )
            )
        }
    }

    suspend fun saveNote(note: VerseNote): Long = dao.upsertNote(note.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteNote(note: VerseNote) = dao.deleteNote(note)

    suspend fun saveOutline(
        outline: SermonOutline,
        topics: List<OutlineTopic>,
        trayItems: List<OutlineVerseTrayItem>? = null
    ): Long = saveOutlineAndSyncTray(outline, topics, trayItems).first

    suspend fun saveOutlineAndSyncTray(
        outline: SermonOutline,
        topics: List<OutlineTopic>,
        trayItems: List<OutlineVerseTrayItem>? = null
    ): Pair<Long, List<OutlineVerseTrayItem>> {
        val savedId = dao.saveOutlineWithTopics(outline, topics)
        val syncedTray = if (trayItems != null) {
            trayItems.map { item ->
                when {
                    item.id <= 0L -> {
                        val newId = dao.insertTrayItem(item.copy(id = 0L, outlineId = savedId))
                        item.copy(id = newId, outlineId = savedId)
                    }
                    item.outlineId != savedId -> item.copy(outlineId = savedId)
                    else -> item
                }
            }
        } else {
            emptyList()
        }
        return savedId to syncedTray
    }

    data class DeletedOutlineSnapshot(
        val outlineWithTopics: OutlineWithTopics,
        val trayItems: List<OutlineVerseTrayItem>,
        val linkedScheduleEntryIds: List<Long>
    )

    suspend fun snapshotOutlineForUndo(outlineId: Long): DeletedOutlineSnapshot? = withContext(Dispatchers.IO) {
        val data = dao.getOutlineByIdOnce(outlineId) ?: return@withContext null
        val tray = dao.getTrayForOutlineOnce(outlineId)
        val scheduleIds = dao.getScheduleEntryIdsForOutline(outlineId)
        DeletedOutlineSnapshot(data, tray, scheduleIds)
    }

    suspend fun restoreOutlineSnapshot(snapshot: DeletedOutlineSnapshot): Long = withContext(Dispatchers.IO) {
        val restoredId = dao.saveOutlineWithTopics(
            snapshot.outlineWithTopics.outline,
            snapshot.outlineWithTopics.topics
        )
        if (snapshot.trayItems.isNotEmpty()) {
            dao.insertTrayItems(snapshot.trayItems.map { it.copy(outlineId = restoredId) })
        }
        snapshot.linkedScheduleEntryIds.forEach { entryId ->
            dao.linkOutlineToScheduleEntry(entryId, restoredId)
        }
        restoredId
    }

    suspend fun deleteOutline(outlineId: Long) = withContext(Dispatchers.IO) {
        dao.deleteOutlineAndUnlinkSchedule(outlineId)
    }

    suspend fun duplicateOutline(source: OutlineWithTopics): Long =
        cloneOutline(
            source = source,
            targetTitle = "${source.outline.title.trim()} (Cópia)",
            targetSeriesId = source.outline.seriesId,
            targetSeriesOrder = source.outline.seriesOrder
        )

    suspend fun copyOutlineToStandalone(source: OutlineWithTopics): Long {
        val baseTitle = source.outline.title.trim().ifBlank { "Esboço" }
        val standaloneExists = withContext(Dispatchers.IO) {
            dao.getAllOutlinesOnce().any {
                it.outline.seriesId == null && it.outline.title.trim().equals(baseTitle, ignoreCase = true)
            }
        }
        val finalTitle = if (standaloneExists) "$baseTitle (Cópia)" else baseTitle
        return cloneOutline(
            source = source,
            targetTitle = finalTitle,
            targetSeriesId = null,
            targetSeriesOrder = 0
        )
    }

    private suspend fun cloneOutline(
        source: OutlineWithTopics,
        targetTitle: String,
        targetSeriesId: Long?,
        targetSeriesOrder: Int
    ): Long {
        val now = System.currentTimeMillis()
        val copiedOutline = source.outline.copy(
            id = 0L,
            title = targetTitle,
            seriesId = targetSeriesId,
            seriesOrder = targetSeriesOrder,
            createdAt = now,
            updatedAt = now
        )
        val copiedTopics = source.sortedTopics.mapIndexed { index, topic ->
            topic.copy(id = 0L, outlineId = 0L, orderIndex = index)
        }
        val copiedTray = source.sortedTrayItems.map { item ->
            item.copy(id = 0L, outlineId = 0L, createdAt = now)
        }
        return saveOutline(copiedOutline, copiedTopics, copiedTray)
    }

    suspend fun addVerseToOutlineTray(
        outlineId: Long,
        bookId: Int,
        chapter: Int,
        verseStart: Int,
        verseEnd: Int = verseStart,
        translationId: String,
        translationShortName: String,
        referenceLabel: String,
        verseText: String,
        strongCode: String? = null
    ): Long = withContext(Dispatchers.IO) {
        dao.insertTrayItem(
            OutlineVerseTrayItem(
                outlineId = outlineId,
                bookId = bookId,
                chapter = chapter,
                verseStart = verseStart,
                verseEnd = verseEnd.coerceAtLeast(verseStart),
                translationId = translationId,
                translationShortName = translationShortName,
                referenceLabel = referenceLabel,
                verseText = verseText.trim(),
                strongCode = strongCode.orEmpty(),
                isInserted = false,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun markTrayItemInserted(itemId: Long, inserted: Boolean = true) {
        dao.markTrayItemInserted(itemId, inserted)
    }

    suspend fun deleteTrayItem(itemId: Long) {
        dao.deleteTrayItemById(itemId)
    }

    suspend fun saveDeliveryLog(log: SermonDeliveryLog): Long = withContext(Dispatchers.IO) {
        dao.insertDeliveryLog(log)
    }

    suspend fun deleteDeliveryLog(logId: Long) = withContext(Dispatchers.IO) {
        dao.deleteDeliveryLogById(logId)
    }

    // Sermon Series operations
    suspend fun saveSermonSeries(series: SermonSeries): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val stamped = if (series.id > 0L) {
            series.copy(updatedAt = now)
        } else {
            series.copy(createdAt = now, updatedAt = now)
        }
        dao.upsertSermonSeries(stamped)
    }

    suspend fun deleteSermonSeries(seriesId: Long) = withContext(Dispatchers.IO) {
        dao.deleteSermonSeriesAndUnlink(seriesId)
    }

    suspend fun assignOutlineToSeries(outlineId: Long, seriesId: Long?, explicitOrder: Int? = null) =
        withContext(Dispatchers.IO) {
            val resolvedOrder = when {
                seriesId == null -> 0
                explicitOrder != null && explicitOrder > 0 -> explicitOrder
                else -> dao.getMaxSeriesOrderForSeries(seriesId) + 1
            }
            dao.updateOutlineSeriesAssignment(outlineId, seriesId, resolvedOrder)
        }

    suspend fun reorderSeriesOutlines(seriesId: Long, orderedOutlineIds: List<Long>) =
        withContext(Dispatchers.IO) {
            dao.reorderSeriesOutlines(seriesId, orderedOutlineIds)
        }

    suspend fun getNextSeriesOrder(seriesId: Long): Int = withContext(Dispatchers.IO) {
        dao.getMaxSeriesOrderForSeries(seriesId) + 1
    }

    // Preaching Schedule operations
    suspend fun savePreachingScheduleEntry(entry: PreachingScheduleEntry): Long = withContext(Dispatchers.IO) {
        dao.upsertPreachingScheduleEntry(entry)
    }

    suspend fun deletePreachingScheduleEntry(entryId: Long) = withContext(Dispatchers.IO) {
        dao.deletePreachingScheduleEntryById(entryId)
    }

    suspend fun updateScheduleDeviceCalendarRef(entryId: Long, calendarId: Long?, eventId: Long?) =
        withContext(Dispatchers.IO) {
            dao.updateScheduleDeviceCalendarRef(entryId, calendarId, eventId)
        }

    suspend fun linkOutlineToScheduleEntry(entryId: Long, outlineId: Long) = withContext(Dispatchers.IO) {
        dao.linkOutlineToScheduleEntry(entryId, outlineId)
    }

    suspend fun completeScheduleEntry(
        entryId: Long,
        dateText: String,
        reflectionNotes: String,
        completedAt: Long = System.currentTimeMillis()
    ): Boolean = withContext(Dispatchers.IO) {
        dao.completeScheduleAndRecordLog(entryId, dateText, reflectionNotes, completedAt)
    }

    suspend fun reopenScheduleEntry(entryId: Long, existingNotes: String) = withContext(Dispatchers.IO) {
        dao.updatePreachingScheduleStatus(entryId, "SCHEDULED", 0L, existingNotes)
    }

    // Reading Plan & Chapter Progress helpers (single-query sync)
    suspend fun setChapterRead(bookId: Int, chapter: Int, isRead: Boolean) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val allDays = dao.getAllReadingPlanDaysOnce()
        if (isRead) {
            dao.upsertCompletedChapters(listOf(ChapterReadProgress(bookId, chapter, now)))
            val completedSet = dao.getAllCompletedChaptersOnce().map { it.bookId to it.chapter }.toSet()
            for (day in allDays) {
                if (day.isCompleted) continue
                val required = ReadingPlanCatalog.parsePassagesSpec(day)
                if (required.isNotEmpty() && required.all { it in completedSet }) {
                    dao.setReadingPlanDayCompleted(day.id, true, now)
                }
            }
        } else {
            dao.deleteCompletedChapter(bookId, chapter)
            val targetPair = bookId to chapter
            for (day in allDays) {
                if (!day.isCompleted) continue
                val required = ReadingPlanCatalog.parsePassagesSpec(day)
                if (targetPair in required) {
                    dao.setReadingPlanDayCompleted(day.id, false, 0L)
                }
            }
        }
    }

    suspend fun setReadingPlanDayCompleted(day: ReadingPlanDay, completed: Boolean) = withContext(Dispatchers.IO) {
        val now = if (completed) System.currentTimeMillis() else 0L
        dao.setReadingPlanDayCompleted(day.id, completed, now)
        val passages = ReadingPlanCatalog.parsePassagesSpec(day)
        if (passages.isNotEmpty()) {
            if (completed) {
                dao.upsertCompletedChapters(
                    passages.map { (b, c) -> ChapterReadProgress(b, c, now) }
                )
            } else {
                val stillCoveredChapters = dao.getAllReadingPlanDaysOnce()
                    .asSequence()
                    .filter { it.isCompleted && it.id != day.id }
                    .flatMap { ReadingPlanCatalog.parsePassagesSpec(it).asSequence() }
                    .toSet()
                for ((b, c) in passages) {
                    if ((b to c) !in stillCoveredChapters) {
                        dao.deleteCompletedChapter(b, c)
                    }
                }
            }
        }
    }

    suspend fun resetReadingPlan(planId: String) = withContext(Dispatchers.IO) {
        dao.resetReadingPlan(planId)
        preferencesStore.setReadingPlanStartEpochDay(planId, null)
    }

    suspend fun resetAllReadingPlans() = withContext(Dispatchers.IO) {
        dao.resetAllReadingPlans()
        preferencesStore.clearAllReadingPlanStartDates()
    }

    suspend fun clearBibleReadingProgress() = withContext(Dispatchers.IO) {
        dao.clearAllCompletedChapters()
    }

    suspend fun clearDevotionalProgress() {
        preferencesStore.clearDevotionalProgress()
    }

    suspend fun executeStudyReset(selection: StudyResetSelection) = withContext(Dispatchers.IO) {
        if (!selection.hasAnySelection) return@withContext
        if (selection.resetBibleProgress) {
            dao.clearAllCompletedChapters()
        }
        if (selection.resetReadingPlans) {
            dao.resetAllReadingPlans()
            preferencesStore.clearAllReadingPlanStartDates()
        }
        if (selection.resetDevotionalProgress) {
            preferencesStore.clearDevotionalProgress()
        }
        if (selection.resetHistoryAndRecents) {
            dao.clearPassageHistory()
            preferencesStore.clearRecentStrongCodes()
        }
        if (selection.resetNotesAndHighlights) {
            dao.clearNotesHighlightsAndBookmarks()
        }
        if (selection.resetOutlinesAndSchedule) {
            dao.clearOutlinesSeriesAndSchedule()
        }
        if (selection.resetFavoritesAndPreferences) {
            preferencesStore.resetStudyPreferencesToDefaults()
        }
    }

    // Passage History & Bookmarks
    suspend fun recordPassageVisit(bookId: Int, chapter: Int, verse: Int = 0, translationId: String = "") =
        withContext(Dispatchers.IO) {
            dao.insertPassageHistory(
                PassageHistoryEntry(
                    bookId = bookId,
                    chapter = chapter,
                    verse = verse,
                    translationId = translationId,
                    visitedAt = System.currentTimeMillis()
                )
            )
            dao.trimPassageHistory()
        }

    suspend fun clearPassageHistory() = withContext(Dispatchers.IO) {
        dao.clearPassageHistory()
    }

    suspend fun saveBookmark(
        bookId: Int,
        chapter: Int,
        verse: Int = 0,
        label: String = "",
        folder: String = "",
        tags: String = ""
    ) = withContext(Dispatchers.IO) {
        dao.upsertBookmark(
            VerseBookmark(
                verseKey = makeVerseKey(bookId, chapter, verse),
                bookId = bookId,
                chapter = chapter,
                verse = verse,
                label = label.trim(),
                folder = folder.trim(),
                tags = tags.trim(),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateBookmarkFolderAndTags(verseKey: String, folder: String, tags: String) =
        withContext(Dispatchers.IO) {
            dao.updateBookmarkFolderAndTags(verseKey, folder.trim(), tags.trim())
        }

    suspend fun getBookmarkOnce(verseKey: String): VerseBookmark? = withContext(Dispatchers.IO) {
        dao.getBookmarkOnce(verseKey)
    }

    suspend fun restoreBookmark(bookmark: VerseBookmark) = withContext(Dispatchers.IO) {
        dao.upsertBookmark(bookmark)
    }

    suspend fun deleteBookmark(verseKey: String) = withContext(Dispatchers.IO) {
        dao.deleteBookmark(verseKey)
    }

    suspend fun getTranslationVerseCount(translationId: String): Int =
        dao.countVersesForTranslation(translationId)

    // Batch & Streaming import helpers
    suspend fun importTranslationHeader(translation: BibleTranslation) {
        dao.insertTranslation(translation)
    }

    suspend fun insertVersesChunk(verses: List<BibleVerse>) {
        if (verses.isNotEmpty()) {
            dao.insertVerses(verses)
        }
    }

    suspend fun finalizeTranslationImport(translationId: String) {
        dao.refreshTranslationVerseCount(translationId)
    }

    suspend fun importTranslationBatch(
        translation: BibleTranslation,
        verses: List<BibleVerse>
    ) {
        dao.insertTranslation(translation)
        verses.chunked(1000).forEach { chunk ->
            dao.insertVerses(chunk)
        }
        dao.refreshTranslationVerseCount(translation.id)
    }

    suspend fun importStrongBatch(entries: List<StrongEntry>) {
        entries.chunked(250).forEach { chunk ->
            dao.insertStrongEntries(chunk)
        }
    }

    suspend fun importInterlinearBatch(words: List<InterlinearWord>) {
        words.chunked(2500).forEach { chunk ->
            dao.insertInterlinearWords(chunk)
        }
    }

    suspend fun getExistingInterlinearChapterSet(): Set<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        dao.getExistingInterlinearChapters().map { it.bookId to it.chapter }.toSet()
    }

    suspend fun importCrossReferencesBatch(items: List<CrossReference>) {
        items.chunked(1000).forEach { chunk ->
            dao.insertCrossReferences(chunk)
        }
    }

    suspend fun importCommentariesBatch(items: List<VerseCommentary>) {
        items.chunked(500).forEach { chunk ->
            dao.insertCommentaries(chunk)
        }
    }

    suspend fun clearCommentariesForSource(source: String) {
        dao.deleteCommentariesBySource(source)
    }

    // Collaborative Study Export / Import & Complete Vault Backup helpers
    suspend fun getAllOutlinesOnce(): List<OutlineWithTopics> = withContext(Dispatchers.IO) {
        dao.getAllOutlinesOnce()
    }

    suspend fun getAllSermonSeriesOnce(): List<SermonSeries> = withContext(Dispatchers.IO) {
        dao.getAllSermonSeriesOnce()
    }

    suspend fun getAllNotesOnce(): List<VerseNote> = withContext(Dispatchers.IO) {
        dao.getAllNotesOnce()
    }

    suspend fun getAllHighlightsOnce(): List<VerseHighlight> = withContext(Dispatchers.IO) {
        dao.getAllHighlightsOnce()
    }

    suspend fun getAllBookmarksOnce(): List<VerseBookmark> = withContext(Dispatchers.IO) {
        dao.getAllBookmarksOnce()
    }

    suspend fun getAllPreachingScheduleOnce(): List<PreachingScheduleEntry> = withContext(Dispatchers.IO) {
        dao.getAllPreachingScheduleOnce()
    }

    suspend fun getAllReadingPlanDaysOnce(): List<ReadingPlanDay> = withContext(Dispatchers.IO) {
        dao.getAllReadingPlanDaysOnce()
    }

    suspend fun getAllCompletedChaptersOnce(): List<ChapterReadProgress> = withContext(Dispatchers.IO) {
        dao.getAllCompletedChaptersOnce()
    }

    suspend fun applyCollaborativeStudyPackage(
        pkg: CollaborativeStudyPackage,
        strategy: StudyMergeStrategy,
        includeOutlines: Boolean,
        includeNotes: Boolean,
        includeHighlights: Boolean
    ): StudyImportResult = collaborativeMerger.apply(
        pkg = pkg,
        strategy = strategy,
        includeOutlines = includeOutlines,
        includeNotes = includeNotes,
        includeHighlights = includeHighlights
    )

    companion object {
        private val STRONG_QUERY_REGEX = Regex("^[HhGg]0*\\d+[A-Za-z]?$")

        fun canonicalStrongCode(rawCode: String): String =
            BibleSearchNormalizer.canonicalStrongCode(rawCode)
    }
}

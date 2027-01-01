package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.EmetDatabase
import com.example.data.model.BibleVerse
import com.example.data.model.ChapterReadProgress
import com.example.data.model.HighlightTheme
import com.example.data.model.OutlineTopic
import com.example.data.model.PassageHistoryEntry
import com.example.data.model.PreachingScheduleEntry
import com.example.data.model.ReadingPlanDay
import com.example.data.model.SermonOutline
import com.example.data.model.SermonSeries
import com.example.data.model.StrongEntry
import com.example.data.model.StudyResetSelection
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.data.repository.EmetRepository
import com.example.domain.DevotionalPeriod
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudyResetUnitTest {

    private lateinit var context: Context
    private lateinit var db: EmetDatabase
    private lateinit var repository: EmetRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, EmetDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = EmetRepository(context, db.emetDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun studyResetSelectionPresetsMatchExpectedFlags() {
        val progress = StudyResetSelection.progressOnly()
        assertTrue(progress.hasAnySelection)
        assertFalse(progress.isAllSelected)
        assertFalse(progress.hasDestructiveStudyContent)
        assertTrue(progress.resetBibleProgress)
        assertTrue(progress.resetReadingPlans)
        assertTrue(progress.resetDevotionalProgress)
        assertFalse(progress.resetNotesAndHighlights)

        val all = StudyResetSelection.all()
        assertTrue(all.hasAnySelection)
        assertTrue(all.isAllSelected)
        assertTrue(all.hasDestructiveStudyContent)
        assertEquals(7, all.selectedAreaLabels().size)
    }

    @Test
    fun progressResetClearsChaptersPlansAndDevotionalWhilePreservingNotesAndBible() = runBlocking {
        val dao = db.emetDao()
        // Core Bible + Strong content (must stay untouched)
        dao.insertVerses(listOf(BibleVerse(translationId = "KJF", bookId = 43, chapter = 3, verse = 16, text = "Porque Deus amou...")))
        dao.insertStrongEntries(
            listOf(
                StrongEntry(
                    code = "G0026",
                    language = "GREEK",
                    lemma = "ἀγάπη",
                    transliteration = "agapē",
                    pronunciation = "a-ga-pe",
                    shortDef = "amor",
                    detailedDef = "amor sacrificial",
                    etymology = "",
                    usageSummary = ""
                )
            )
        )

        // Progress across chapters, multiple plans, and devotional
        dao.upsertCompletedChapters(listOf(ChapterReadProgress(1, 1, 100L), ChapterReadProgress(43, 3, 200L)))
        dao.insertReadingPlanDays(
            listOf(
                ReadingPlanDay("p1_d1", "plan_a", "Plano A", "", 1, "Dia 1", 1, 1, summaryPt = "Gn 1", isCompleted = true, completedAt = 100L),
                ReadingPlanDay("p2_d1", "plan_b", "Plano B", "", 1, "Dia 1", 43, 1, summaryPt = "Jo 1", isCompleted = true, completedAt = 200L)
            )
        )
        repository.toggleDevotionalDayRead("01-01", DevotionalPeriod.MORNING)
        repository.toggleDevotionalDayRead("01-01", DevotionalPeriod.EVENING)

        // User notes + highlights (should survive progressOnly reset)
        dao.upsertNote(VerseNote(bookId = 43, chapter = 3, verse = 16, title = "Nota Jo 3:16", contentRich = "Conteúdo"))
        dao.upsertHighlight(VerseHighlight("43:3:16", 43, 3, 16, HighlightTheme.entries.first().id))

        repository.executeStudyReset(StudyResetSelection.progressOnly())

        assertTrue(dao.getAllCompletedChaptersOnce().isEmpty())
        assertTrue(dao.getAllReadingPlanDaysOnce().none { it.isCompleted })
        val prefs = repository.readerPreferences.first()
        assertTrue(prefs.readDevotionalKeys.isEmpty())
        assertTrue(prefs.readEveningDevotionalKeys.isEmpty())

        // Notes, highlights, Bible verses, and Strong entries remain intact
        assertEquals(1, dao.getAllNotesOnce().size)
        assertEquals(1, dao.getAllHighlightsOnce().size)
        assertEquals(1, dao.countVersesForTranslation("KJF"))
        assertEquals(1, dao.countStrongEntries())
    }

    @Test
    fun fullResetClearsAllUserDataWhilePreservingInstalledBiblesAndLexicons() = runBlocking {
        val dao = db.emetDao()
        dao.insertVerses(listOf(BibleVerse(translationId = "KJF", bookId = 1, chapter = 1, verse = 1, text = "No princípio...")))
        dao.insertStrongEntries(
            listOf(
                StrongEntry(
                    code = "H0430",
                    language = "HEBREW",
                    lemma = "אֱלֹהִים",
                    transliteration = "Elohim",
                    pronunciation = "e-lo-him",
                    shortDef = "Deus",
                    detailedDef = "Deus Criador",
                    etymology = "",
                    usageSummary = ""
                )
            )
        )

        dao.upsertCompletedChapters(listOf(ChapterReadProgress(1, 1, 100L)))
        dao.insertReadingPlanDays(
            listOf(ReadingPlanDay("p1_d1", "plan_a", "Plano A", "", 1, "Dia 1", 1, 1, summaryPt = "Gn 1", isCompleted = true, completedAt = 100L))
        )
        dao.insertPassageHistory(PassageHistoryEntry(bookId = 1, chapter = 1, verse = 1, translationId = "KJF"))
        dao.upsertNote(VerseNote(bookId = 1, chapter = 1, verse = 1, title = "Nota", contentRich = "Texto"))
        dao.upsertHighlight(VerseHighlight("1:1:1", 1, 1, 1, HighlightTheme.entries.first().id))
        repository.saveBookmark(1, 1, 1, "Favorito")
        val outlineId = dao.saveOutlineWithTopics(
            SermonOutline(title = "Esboço Teste"),
            listOf(OutlineTopic(outlineId = 0L, orderIndex = 0, title = "Tópico 1", bodyRich = "Corpo"))
        )
        dao.upsertSermonSeries(SermonSeries(title = "Série 1"))
        dao.upsertPreachingScheduleEntry(PreachingScheduleEntry(outlineId = outlineId, churchOrEvent = "Culto", scheduledDateMillis = 123456L))
        repository.toggleFavoriteStrongCode("H0430")
        repository.recordRecentStrongCode("H0430")
        repository.toggleDevotionalDayRead("02-02", DevotionalPeriod.MORNING)

        repository.executeStudyReset(StudyResetSelection.all())

        assertTrue(dao.getAllCompletedChaptersOnce().isEmpty())
        assertTrue(dao.getAllReadingPlanDaysOnce().none { it.isCompleted })
        assertTrue(dao.observePassageHistory().first().isEmpty())
        assertTrue(dao.getAllNotesOnce().isEmpty())
        assertTrue(dao.getAllHighlightsOnce().isEmpty())
        assertTrue(dao.getAllBookmarksOnce().isEmpty())
        assertTrue(dao.getAllOutlinesOnce().isEmpty())
        assertTrue(dao.getAllSermonSeriesOnce().isEmpty())
        assertTrue(dao.getAllPreachingScheduleOnce().isEmpty())

        val prefs = repository.readerPreferences.first()
        assertTrue(prefs.readDevotionalKeys.isEmpty())
        assertTrue(prefs.favoriteStrongCodes.isEmpty())
        assertTrue(prefs.recentStrongCodes.isEmpty())

        // Installed Bible & Strong remain intact
        assertEquals(1, dao.countVersesForTranslation("KJF"))
        assertEquals(1, dao.countStrongEntries())
    }
}

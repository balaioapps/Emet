package com.example.data.model

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "bible_translations")
data class BibleTranslation(
    @PrimaryKey val id: String,
    val shortName: String,
    val fullName: String,
    val language: String,
    val sourceLabel: String,
    val isOriginal: Boolean = false,
    val verseCount: Int = 0
)

@Entity(tableName = "bible_books")
data class BibleBook(
    @PrimaryKey val id: Int,
    val name: String,
    val abbreviation: String,
    val testament: String, // "AT" or "NT"
    val originalLanguage: String, // "HEBREW" or "GREEK"
    val chapterCount: Int
)

@Entity(
    tableName = "bible_verses",
    indices = [
        Index(value = ["translationId", "bookId", "chapter", "verse"], unique = true),
        Index(value = ["bookId", "chapter"])
    ]
)
data class BibleVerse(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val translationId: String,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val text: String
)

@Entity(
    tableName = "interlinear_words",
    indices = [
        Index(value = ["bookId", "chapter", "verse", "wordOrder"]),
        Index(value = ["strongCode"])
    ]
)
data class InterlinearWord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val wordOrder: Int,
    val originalText: String,
    val transliteration: String,
    val strongCode: String,
    val morphCode: String,
    val lemma: String,
    val glossPt: String
)

@Entity(tableName = "strong_entries")
data class StrongEntry(
    @PrimaryKey val code: String,
    val language: String, // "HEBREW" or "GREEK"
    val lemma: String,
    val transliteration: String,
    val pronunciation: String,
    val shortDef: String,
    val detailedDef: String,
    val etymology: String,
    val usageSummary: String,
    val bdbThayerDef: String = "",
    val abbottSmithNotes: String = "",
    val semanticDomain: String = "",
    val relatedStrongs: String = "" // comma-separated codes e.g. "H0539,G0225"
)

@Entity(
    tableName = "cross_references",
    indices = [Index(value = ["fromBookId", "fromChapter", "fromVerse"])]
)
data class CrossReference(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromBookId: Int,
    val fromChapter: Int,
    val fromVerse: Int,
    val toBookId: Int,
    val toChapter: Int,
    val toVerse: Int,
    val category: String,
    val note: String
)

@Entity(
    tableName = "verse_commentaries",
    indices = [Index(value = ["bookId", "chapter", "verse"])]
)
data class VerseCommentary(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val source: String, // Ex: "Matthew Henry", "Jamieson-Fausset-Brown", "Nota Massorética (WLC)"
    val type: String, // "COMENTARIO" or "MASSORETICA"
    val title: String,
    val content: String
)


@Entity(tableName = "verse_highlights")
data class VerseHighlight(
    @PrimaryKey val verseKey: String,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val themeId: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "verse_notes",
    indices = [Index(value = ["bookId", "chapter", "verse"])]
)
data class VerseNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val title: String,
    val contentRich: String,
    val tags: String = "",
    val folder: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sermon_outlines",
    indices = [Index(value = ["seriesId"])]
)
data class SermonOutline(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String = "",
    val category: String = "Expositivo",
    val baseReference: String = "",
    val targetDurationMinutes: Int = 35,
    val introductionRich: String = "",
    val conclusionRich: String = "",
    val defaultTranslationId: String = "",
    val seriesId: Long? = null,
    val seriesOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sermon_series")
data class SermonSeries(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String = "",
    val description: String = "",
    val basePassage: String = "",
    val status: String = "ACTIVE", // ACTIVE, COMPLETED, ARCHIVED
    val accentTone: String = "PRIMARY", // PRIMARY, SECONDARY, TERTIARY
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "preaching_schedule_entries",
    indices = [
        Index(value = ["scheduledDateMillis"]),
        Index(value = ["outlineId"]),
        Index(value = ["seriesId"])
    ]
)
data class PreachingScheduleEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val outlineId: Long? = null,
    val seriesId: Long? = null,
    val plannedTitle: String = "",
    val baseReference: String = "",
    val churchOrEvent: String,
    val cityOrContext: String = "",
    val serviceType: String = "Culto Domingo",
    val scheduledDateMillis: Long,
    val timeLabel: String = "19:00",
    val durationMinutes: Int = 90,
    val notes: String = "",
    val status: String = "SCHEDULED", // SCHEDULED, COMPLETED, CANCELLED
    val completedAt: Long = 0L,
    val deviceCalendarId: Long? = null,
    val deviceCalendarEventId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "outline_topics",
    foreignKeys = [
        ForeignKey(
            entity = SermonOutline::class,
            parentColumns = ["id"],
            childColumns = ["outlineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["outlineId", "orderIndex"])]
)
data class OutlineTopic(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val outlineId: Long,
    val orderIndex: Int,
    val title: String,
    val bodyRich: String,
    val linkedReferences: String = "",
    val strongRefs: String = "",
    val dayLabel: String = "",
    val ministerName: String = "",
    val scheduledDateLabel: String = ""
)

@Entity(
    tableName = "outline_verse_tray",
    foreignKeys = [
        ForeignKey(
            entity = SermonOutline::class,
            parentColumns = ["id"],
            childColumns = ["outlineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["outlineId", "createdAt"])]
)
data class OutlineVerseTrayItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val outlineId: Long,
    val bookId: Int,
    val chapter: Int,
    val verseStart: Int,
    val verseEnd: Int = verseStart,
    val translationId: String = "",
    val translationShortName: String = "",
    val referenceLabel: String,
    val verseText: String,
    val strongCode: String = "",
    val isInserted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sermon_delivery_logs",
    foreignKeys = [
        ForeignKey(
            entity = SermonOutline::class,
            parentColumns = ["id"],
            childColumns = ["outlineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["outlineId", "preachedAt"])]
)
data class SermonDeliveryLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val outlineId: Long,
    val churchOrEvent: String,
    val cityOrContext: String = "",
    val dateText: String = "",
    val reflectionNotes: String = "",
    val preachedAt: Long = System.currentTimeMillis()
)

data class OutlineWithTopics(
    @Embedded val outline: SermonOutline,
    @Relation(
        parentColumn = "id",
        entityColumn = "outlineId"
    )
    val topics: List<OutlineTopic>,
    @Relation(
        parentColumn = "id",
        entityColumn = "outlineId"
    )
    val trayItems: List<OutlineVerseTrayItem> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "outlineId"
    )
    val deliveryLogs: List<SermonDeliveryLog> = emptyList()
) {
    val sortedTopics: List<OutlineTopic>
        get() = topics.sortedBy { it.orderIndex }

    val sortedTrayItems: List<OutlineVerseTrayItem>
        get() = trayItems.sortedByDescending { it.createdAt }

    val sortedDeliveryLogs: List<SermonDeliveryLog>
        get() = deliveryLogs.sortedByDescending { it.preachedAt }
}

data class StrongOccurrence(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val originalText: String,
    val glossPt: String,
    val morphCode: String
)

data class StrongBookDistribution(
    val bookId: Int,
    val occurrenceCount: Int
)

data class StrongGlossStat(
    val glossPt: String,
    val occurrenceCount: Int
)

data class StrongCooccurrenceVerse(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val originalTextA: String,
    val glossPtA: String,
    val originalTextB: String,
    val glossPtB: String
)

data class DatabaseStats(
    val translationCount: Int = 0,
    val verseCount: Int = 0,
    val interlinearWordCount: Int = 0,
    val strongEntryCount: Int = 0,
    val strongHebrewCount: Int = 0,
    val strongGreekCount: Int = 0,
    val crossRefCount: Int = 0,
    val commentaryCount: Int = 0,
    val noteCount: Int = 0,
    val highlightCount: Int = 0,
    val outlineCount: Int = 0
)

data class BookChapterPair(
    val bookId: Int,
    val chapter: Int
)

@Entity(
    tableName = "reading_plan_days",
    indices = [Index(value = ["planId", "dayNumber"])]
)
data class ReadingPlanDay(
    @PrimaryKey val id: String,
    val planId: String,
    val planTitle: String,
    val planDescription: String,
    val dayNumber: Int,
    val title: String,
    val bookId: Int,
    val chapter: Int,
    val chapterEnd: Int = chapter,
    val passagesSpec: String = "", // semicolon-separated "bookId:chapter" pairs for multi-chapter days
    val summaryPt: String,
    val isCompleted: Boolean = false,
    val completedAt: Long = 0L
)

@Entity(
    tableName = "chapter_read_progress",
    primaryKeys = ["bookId", "chapter"]
)
data class ChapterReadProgress(
    val bookId: Int,
    val chapter: Int,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "passage_history",
    indices = [Index(value = ["visitedAt"])]
)
data class PassageHistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Int,
    val chapter: Int,
    val verse: Int = 0,
    val translationId: String = "",
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "verse_bookmarks",
    indices = [Index(value = ["createdAt"])]
)
data class VerseBookmark(
    @PrimaryKey val verseKey: String,
    val bookId: Int,
    val chapter: Int,
    val verse: Int = 0,
    val label: String = "",
    val folder: String = "",
    val tags: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class VerseVersionComparison(
    val translation: BibleTranslation,
    val text: String
)

fun makeVerseKey(bookId: Int, chapter: Int, verse: Int): String = "$bookId:$chapter:$verse"

data class StudyResetSelection(
    val resetBibleProgress: Boolean = true,
    val resetReadingPlans: Boolean = true,
    val resetDevotionalProgress: Boolean = true,
    val resetHistoryAndRecents: Boolean = false,
    val resetNotesAndHighlights: Boolean = false,
    val resetOutlinesAndSchedule: Boolean = false,
    val resetFavoritesAndPreferences: Boolean = false
) {
    val hasAnySelection: Boolean
        get() = resetBibleProgress ||
            resetReadingPlans ||
            resetDevotionalProgress ||
            resetHistoryAndRecents ||
            resetNotesAndHighlights ||
            resetOutlinesAndSchedule ||
            resetFavoritesAndPreferences

    val isAllSelected: Boolean
        get() = resetBibleProgress &&
            resetReadingPlans &&
            resetDevotionalProgress &&
            resetHistoryAndRecents &&
            resetNotesAndHighlights &&
            resetOutlinesAndSchedule &&
            resetFavoritesAndPreferences

    val hasDestructiveStudyContent: Boolean
        get() = resetNotesAndHighlights || resetOutlinesAndSchedule || resetFavoritesAndPreferences

    fun selectedAreaLabels(): List<String> = buildList {
        if (resetBibleProgress) add("progresso bíblico")
        if (resetReadingPlans) add("planos de leitura")
        if (resetDevotionalProgress) add("devocional")
        if (resetHistoryAndRecents) add("histórico")
        if (resetNotesAndHighlights) add("notas, destaques e favoritos")
        if (resetOutlinesAndSchedule) add("esboços, séries e agenda")
        if (resetFavoritesAndPreferences) add("preferências e Strongs favoritos")
    }

    companion object {
        fun progressOnly() = StudyResetSelection(
            resetBibleProgress = true,
            resetReadingPlans = true,
            resetDevotionalProgress = true,
            resetHistoryAndRecents = false,
            resetNotesAndHighlights = false,
            resetOutlinesAndSchedule = false,
            resetFavoritesAndPreferences = false
        )

        fun all() = StudyResetSelection(
            resetBibleProgress = true,
            resetReadingPlans = true,
            resetDevotionalProgress = true,
            resetHistoryAndRecents = true,
            resetNotesAndHighlights = true,
            resetOutlinesAndSchedule = true,
            resetFavoritesAndPreferences = true
        )
    }
}

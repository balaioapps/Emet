package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.ChapterReadProgress
import com.example.data.model.CrossReference
import com.example.data.model.InterlinearWord
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineVerseTrayItem
import com.example.data.model.PassageHistoryEntry
import com.example.data.model.PreachingScheduleEntry
import com.example.data.model.ReadingPlanDay
import com.example.data.model.SermonDeliveryLog
import com.example.data.model.SermonOutline
import com.example.data.model.SermonSeries
import com.example.data.model.StrongEntry
import com.example.data.model.VerseBookmark
import com.example.data.model.VerseCommentary
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote

@Database(
    entities = [
        BibleTranslation::class,
        BibleBook::class,
        BibleVerse::class,
        InterlinearWord::class,
        StrongEntry::class,
        CrossReference::class,
        VerseCommentary::class,
        VerseHighlight::class,
        VerseNote::class,
        SermonOutline::class,
        SermonSeries::class,
        PreachingScheduleEntry::class,
        OutlineTopic::class,
        OutlineVerseTrayItem::class,
        SermonDeliveryLog::class,
        ReadingPlanDay::class,
        ChapterReadProgress::class,
        PassageHistoryEntry::class,
        VerseBookmark::class
    ],
    version = 8,
    exportSchema = false
)
abstract class EmetDatabase : RoomDatabase() {
    abstract fun emetDao(): EmetDao

    companion object {
        @Volatile
        private var INSTANCE: EmetDatabase? = null

        private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
            db.query("PRAGMA table_info(`$table`)").use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIdx >= 0 && cursor.getString(nameIdx).equals(column, ignoreCase = true)) {
                        return true
                    }
                }
            }
            return false
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                if (!hasColumn(db, "strong_entries", "bdbThayerDef")) {
                    db.execSQL("ALTER TABLE `strong_entries` ADD COLUMN `bdbThayerDef` TEXT NOT NULL DEFAULT ''")
                }
                if (!hasColumn(db, "strong_entries", "abbottSmithNotes")) {
                    db.execSQL("ALTER TABLE `strong_entries` ADD COLUMN `abbottSmithNotes` TEXT NOT NULL DEFAULT ''")
                }
                if (!hasColumn(db, "strong_entries", "semanticDomain")) {
                    db.execSQL("ALTER TABLE `strong_entries` ADD COLUMN `semanticDomain` TEXT NOT NULL DEFAULT ''")
                }
                if (!hasColumn(db, "strong_entries", "relatedStrongs")) {
                    db.execSQL("ALTER TABLE `strong_entries` ADD COLUMN `relatedStrongs` TEXT NOT NULL DEFAULT ''")
                }
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `verse_commentaries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookId` INTEGER NOT NULL,
                        `chapter` INTEGER NOT NULL,
                        `verse` INTEGER NOT NULL,
                        `source` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_verse_commentaries_bookId_chapter_verse`
                    ON `verse_commentaries` (`bookId`, `chapter`, `verse`)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reading_plan_days` (
                        `id` TEXT NOT NULL,
                        `planId` TEXT NOT NULL,
                        `planTitle` TEXT NOT NULL,
                        `planDescription` TEXT NOT NULL,
                        `dayNumber` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `bookId` INTEGER NOT NULL,
                        `chapter` INTEGER NOT NULL,
                        `summaryPt` TEXT NOT NULL,
                        `isCompleted` INTEGER NOT NULL DEFAULT 0,
                        `completedAt` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_reading_plan_days_planId_dayNumber`
                    ON `reading_plan_days` (`planId`, `dayNumber`)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                if (!hasColumn(db, "sermon_outlines", "defaultTranslationId")) {
                    db.execSQL(
                        "ALTER TABLE `sermon_outlines` ADD COLUMN `defaultTranslationId` TEXT NOT NULL DEFAULT ''"
                    )
                }
                if (!hasColumn(db, "reading_plan_days", "chapterEnd")) {
                    db.execSQL(
                        "ALTER TABLE `reading_plan_days` ADD COLUMN `chapterEnd` INTEGER NOT NULL DEFAULT 0"
                    )
                }
                if (!hasColumn(db, "reading_plan_days", "passagesSpec")) {
                    db.execSQL(
                        "ALTER TABLE `reading_plan_days` ADD COLUMN `passagesSpec` TEXT NOT NULL DEFAULT ''"
                    )
                }

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `outline_verse_tray` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `outlineId` INTEGER NOT NULL,
                        `bookId` INTEGER NOT NULL,
                        `chapter` INTEGER NOT NULL,
                        `verseStart` INTEGER NOT NULL,
                        `verseEnd` INTEGER NOT NULL,
                        `translationId` TEXT NOT NULL,
                        `translationShortName` TEXT NOT NULL,
                        `referenceLabel` TEXT NOT NULL,
                        `verseText` TEXT NOT NULL,
                        `strongCode` TEXT NOT NULL,
                        `isInserted` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`outlineId`) REFERENCES `sermon_outlines`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_outline_verse_tray_outlineId_createdAt`
                    ON `outline_verse_tray` (`outlineId`, `createdAt`)
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chapter_read_progress` (
                        `bookId` INTEGER NOT NULL,
                        `chapter` INTEGER NOT NULL,
                        `completedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`bookId`, `chapter`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `passage_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookId` INTEGER NOT NULL,
                        `chapter` INTEGER NOT NULL,
                        `verse` INTEGER NOT NULL,
                        `translationId` TEXT NOT NULL,
                        `visitedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_passage_history_visitedAt`
                    ON `passage_history` (`visitedAt`)
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `verse_bookmarks` (
                        `verseKey` TEXT NOT NULL,
                        `bookId` INTEGER NOT NULL,
                        `chapter` INTEGER NOT NULL,
                        `verse` INTEGER NOT NULL,
                        `label` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`verseKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_verse_bookmarks_createdAt`
                    ON `verse_bookmarks` (`createdAt`)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `textual_variants`")
                db.execSQL("DROP TABLE IF EXISTS `encyclopedia_entries`")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                if (!hasColumn(db, "verse_notes", "folder")) {
                    db.execSQL("ALTER TABLE `verse_notes` ADD COLUMN `folder` TEXT NOT NULL DEFAULT ''")
                }
                if (!hasColumn(db, "verse_bookmarks", "folder")) {
                    db.execSQL("ALTER TABLE `verse_bookmarks` ADD COLUMN `folder` TEXT NOT NULL DEFAULT ''")
                }
                if (!hasColumn(db, "verse_bookmarks", "tags")) {
                    db.execSQL("ALTER TABLE `verse_bookmarks` ADD COLUMN `tags` TEXT NOT NULL DEFAULT ''")
                }
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sermon_delivery_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `outlineId` INTEGER NOT NULL,
                        `churchOrEvent` TEXT NOT NULL,
                        `cityOrContext` TEXT NOT NULL,
                        `dateText` TEXT NOT NULL,
                        `reflectionNotes` TEXT NOT NULL,
                        `preachedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`outlineId`) REFERENCES `sermon_outlines`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_sermon_delivery_logs_outlineId_preachedAt`
                    ON `sermon_delivery_logs` (`outlineId`, `preachedAt`)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                if (!hasColumn(db, "sermon_outlines", "seriesId")) {
                    db.execSQL("ALTER TABLE `sermon_outlines` ADD COLUMN `seriesId` INTEGER DEFAULT NULL")
                }
                if (!hasColumn(db, "sermon_outlines", "seriesOrder")) {
                    db.execSQL("ALTER TABLE `sermon_outlines` ADD COLUMN `seriesOrder` INTEGER NOT NULL DEFAULT 0")
                }
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_sermon_outlines_seriesId`
                    ON `sermon_outlines` (`seriesId`)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sermon_series` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `basePassage` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `accentTone` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `preaching_schedule_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `outlineId` INTEGER,
                        `seriesId` INTEGER,
                        `plannedTitle` TEXT NOT NULL,
                        `baseReference` TEXT NOT NULL,
                        `churchOrEvent` TEXT NOT NULL,
                        `cityOrContext` TEXT NOT NULL,
                        `serviceType` TEXT NOT NULL,
                        `scheduledDateMillis` INTEGER NOT NULL,
                        `timeLabel` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `completedAt` INTEGER NOT NULL,
                        `deviceCalendarId` INTEGER,
                        `deviceCalendarEventId` INTEGER,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_preaching_schedule_entries_scheduledDateMillis`
                    ON `preaching_schedule_entries` (`scheduledDateMillis`)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_preaching_schedule_entries_outlineId`
                    ON `preaching_schedule_entries` (`outlineId`)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_preaching_schedule_entries_seriesId`
                    ON `preaching_schedule_entries` (`seriesId`)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                if (!hasColumn(db, "outline_topics", "dayLabel")) {
                    db.execSQL("ALTER TABLE `outline_topics` ADD COLUMN `dayLabel` TEXT NOT NULL DEFAULT ''")
                }
                if (!hasColumn(db, "outline_topics", "ministerName")) {
                    db.execSQL("ALTER TABLE `outline_topics` ADD COLUMN `ministerName` TEXT NOT NULL DEFAULT ''")
                }
                if (!hasColumn(db, "outline_topics", "scheduledDateLabel")) {
                    db.execSQL("ALTER TABLE `outline_topics` ADD COLUMN `scheduledDateLabel` TEXT NOT NULL DEFAULT ''")
                }
            }
        }

        fun getInstance(context: Context): EmetDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EmetDatabase::class.java,
                    "emet_offline_study.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}


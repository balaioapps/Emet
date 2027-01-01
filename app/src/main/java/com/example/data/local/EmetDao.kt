package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.ChapterReadProgress
import com.example.data.model.CrossReference
import com.example.data.model.InterlinearWord
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineVerseTrayItem
import com.example.data.model.OutlineWithTopics
import com.example.data.model.PassageHistoryEntry
import com.example.data.model.ReadingPlanDay
import com.example.data.model.SermonDeliveryLog
import com.example.data.model.SermonOutline
import com.example.data.model.StrongBookDistribution
import com.example.data.model.StrongCooccurrenceVerse
import com.example.data.model.StrongEntry
import com.example.data.model.StrongGlossStat
import com.example.data.model.StrongOccurrence
import com.example.data.model.VerseBookmark
import com.example.data.model.VerseCommentary
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import kotlinx.coroutines.flow.Flow

@Dao
interface EmetDao {

    // Translations & Books
    @Query("SELECT * FROM bible_translations ORDER BY isOriginal ASC, shortName ASC")
    fun observeTranslations(): Flow<List<BibleTranslation>>

    @Query("SELECT * FROM bible_translations ORDER BY isOriginal ASC, shortName ASC")
    suspend fun getAllTranslationsOnce(): List<BibleTranslation>

    @Query("SELECT * FROM bible_books ORDER BY id ASC")
    fun observeBooks(): Flow<List<BibleBook>>

    @Query("SELECT * FROM bible_books ORDER BY id ASC")
    suspend fun getAllBooksOnce(): List<BibleBook>

    @Query("SELECT COUNT(*) FROM bible_books")
    suspend fun countBooks(): Int

    @Query("SELECT COUNT(*) FROM bible_verses WHERE translationId = :translationId")
    suspend fun countVersesForTranslation(translationId: String): Int

    @Query("SELECT COUNT(*) FROM bible_verses")
    fun observeTotalVerseCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM interlinear_words")
    fun observeTotalInterlinearCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM strong_entries")
    fun observeTotalStrongCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM strong_entries WHERE language = :language")
    fun observeStrongCountByLanguage(language: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM cross_references")
    fun observeTotalCrossRefCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM strong_entries")
    suspend fun countStrongEntries(): Int

    @Query("SELECT COUNT(*) FROM cross_references")
    suspend fun countCrossReferences(): Int

    @Query("SELECT COUNT(*) FROM interlinear_words")
    suspend fun countInterlinearWords(): Int

    @Query("SELECT COUNT(*) FROM verse_commentaries")
    fun observeTotalCommentaryCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM verse_notes")
    fun observeTotalNoteCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM verse_highlights")
    fun observeTotalHighlightCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sermon_outlines")
    fun observeTotalOutlineCount(): Flow<Int>

    @Query("SELECT DISTINCT chapter FROM bible_verses WHERE translationId = :translationId AND bookId = :bookId ORDER BY chapter ASC")
    fun observeAvailableChapters(translationId: String, bookId: Int): Flow<List<Int>>

    @Query("SELECT DISTINCT bookId, chapter FROM bible_verses WHERE translationId = :translationId ORDER BY bookId ASC, chapter ASC")
    fun observeAvailableChaptersByBook(translationId: String): Flow<List<com.example.data.model.BookChapterPair>>

    @Query("SELECT DISTINCT bookId FROM bible_verses WHERE translationId = :translationId ORDER BY bookId ASC")
    fun observeAvailableBookIds(translationId: String): Flow<List<Int>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranslations(items: List<BibleTranslation>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranslation(item: BibleTranslation)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(items: List<BibleBook>)

    // Verses
    @Query(
        """
        SELECT * FROM bible_verses
        WHERE translationId = :translationId AND bookId = :bookId AND chapter = :chapter
        ORDER BY verse ASC
        """
    )
    fun observeChapterVerses(translationId: String, bookId: Int, chapter: Int): Flow<List<BibleVerse>>

    @Query(
        """
        SELECT * FROM bible_verses
        WHERE translationId = :translationId AND bookId = :bookId AND chapter = :chapter
        ORDER BY verse ASC
        """
    )
    suspend fun getChapterVersesOnce(translationId: String, bookId: Int, chapter: Int): List<BibleVerse>

    @Query(
        """
        SELECT * FROM bible_verses
        WHERE translationId = :translationId AND bookId = :bookId AND chapter = :chapter AND verse = :verse
        LIMIT 1
        """
    )
    suspend fun getSingleVerse(translationId: String, bookId: Int, chapter: Int, verse: Int): BibleVerse?

    @Query(
        """
        SELECT * FROM bible_verses
        WHERE bookId = :bookId AND chapter = :chapter AND verse = :verse
        ORDER BY translationId ASC
        """
    )
    suspend fun getVerseAcrossAllTranslations(bookId: Int, chapter: Int, verse: Int): List<BibleVerse>

    @Query(
        """
        SELECT * FROM bible_verses
        WHERE translationId IN (:translationIds) AND bookId = :bookId AND chapter = :chapter
        ORDER BY verse ASC, translationId ASC
        """
    )
    suspend fun getChapterAcrossTranslations(
        translationIds: List<String>,
        bookId: Int,
        chapter: Int
    ): List<BibleVerse>

    @Query(
        """
        SELECT * FROM bible_verses
        WHERE translationId = :translationId AND text LIKE '%' || :query || '%'
        ORDER BY bookId ASC, chapter ASC, verse ASC
        LIMIT 80
        """
    )
    suspend fun searchVerses(translationId: String, query: String): List<BibleVerse>

    @Query(
        """
        SELECT * FROM bible_verses
        WHERE translationId = :translationId AND bookId BETWEEN :minBookId AND :maxBookId
        ORDER BY bookId ASC, chapter ASC, verse ASC
        """
    )
    suspend fun getVersesInBookRange(translationId: String, minBookId: Int, maxBookId: Int): List<BibleVerse>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerses(items: List<BibleVerse>)

    @Query("UPDATE bible_translations SET verseCount = (SELECT COUNT(*) FROM bible_verses WHERE translationId = :translationId) WHERE id = :translationId")
    suspend fun refreshTranslationVerseCount(translationId: String)

    @Query("DELETE FROM bible_verses WHERE translationId = :translationId")
    suspend fun deleteVersesForTranslation(translationId: String)

    @Query("DELETE FROM bible_translations WHERE id = :translationId")
    suspend fun deleteTranslationById(translationId: String)

    // Interlinear & Strong/BDB/Thayer/Abbott-Smith Lexicon
    @Query(
        """
        SELECT * FROM interlinear_words
        WHERE bookId = :bookId AND chapter = :chapter
        ORDER BY verse ASC, wordOrder ASC
        """
    )
    fun observeChapterInterlinear(bookId: Int, chapter: Int): Flow<List<InterlinearWord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInterlinearWords(items: List<InterlinearWord>)

    @Query("SELECT DISTINCT bookId, chapter FROM interlinear_words")
    suspend fun getExistingInterlinearChapters(): List<com.example.data.model.BookChapterPair>

    @Query("SELECT COUNT(*) FROM interlinear_words WHERE bookId = :bookId")
    suspend fun countBookInterlinear(bookId: Int): Int

    @Query("SELECT DISTINCT bookId FROM interlinear_words")
    suspend fun getInterlinearBookIds(): List<Int>

    @Query("DELETE FROM interlinear_words WHERE bookId = :bookId")
    suspend fun deleteInterlinearForBook(bookId: Int)

    @Transaction
    suspend fun replaceBookInterlinear(bookId: Int, items: List<InterlinearWord>) {
        deleteInterlinearForBook(bookId)
        items.chunked(2500).forEach { chunk ->
            insertInterlinearWords(chunk)
        }
    }

    @Transaction
    suspend fun replaceTranslationWithVerses(translation: BibleTranslation, verses: List<BibleVerse>) {
        insertTranslation(translation)
        deleteVersesForTranslation(translation.id)
        verses.chunked(2000).forEach { chunk ->
            insertVerses(chunk)
        }
        refreshTranslationVerseCount(translation.id)
    }

    @Transaction
    suspend fun replaceOriginalsVerses(
        wlcTranslation: BibleTranslation,
        sblgntTranslation: BibleTranslation,
        verses: List<BibleVerse>
    ) {
        insertTranslation(wlcTranslation)
        insertTranslation(sblgntTranslation)
        deleteVersesForTranslation(wlcTranslation.id)
        deleteVersesForTranslation(sblgntTranslation.id)
        verses.chunked(2000).forEach { chunk ->
            insertVerses(chunk)
        }
        refreshTranslationVerseCount(wlcTranslation.id)
        refreshTranslationVerseCount(sblgntTranslation.id)
    }

    @Query("SELECT * FROM strong_entries ORDER BY code ASC")
    fun observeAllStrongEntries(): Flow<List<StrongEntry>>

    @Query(
        """
        SELECT * FROM strong_entries
        WHERE code LIKE '%' || :query || '%'
           OR lemma LIKE '%' || :query || '%'
           OR transliteration LIKE '%' || :query || '%'
           OR shortDef LIKE '%' || :query || '%'
           OR detailedDef LIKE '%' || :query || '%'
           OR bdbThayerDef LIKE '%' || :query || '%'
           OR abbottSmithNotes LIKE '%' || :query || '%'
           OR semanticDomain LIKE '%' || :query || '%'
           OR usageSummary LIKE '%' || :query || '%'
           OR etymology LIKE '%' || :query || '%'
           OR relatedStrongs LIKE '%' || :query || '%'
        ORDER BY CASE WHEN UPPER(code) = UPPER(:query) THEN 0 ELSE 1 END, code ASC
        LIMIT 120
        """
    )
    suspend fun searchStrongEntries(query: String): List<StrongEntry>

    @Query("SELECT * FROM strong_entries WHERE UPPER(code) = UPPER(:code) LIMIT 1")
    suspend fun getStrongByCode(code: String): StrongEntry?

    @Query("SELECT * FROM strong_entries WHERE code IN (:codes) LIMIT 1")
    suspend fun getStrongByCodes(codes: List<String>): StrongEntry?

    @Query(
        """
        SELECT bookId, chapter, verse, originalText, glossPt, morphCode
        FROM interlinear_words
        WHERE UPPER(strongCode) = UPPER(:code)
        ORDER BY bookId ASC, chapter ASC, verse ASC, wordOrder ASC
        LIMIT 120
        """
    )
    suspend fun getStrongOccurrences(code: String): List<StrongOccurrence>

    @Query(
        """
        SELECT bookId, chapter, verse, originalText, glossPt, morphCode
        FROM interlinear_words
        WHERE strongCode IN (:codes)
        ORDER BY bookId ASC, chapter ASC, verse ASC, wordOrder ASC
        LIMIT 120
        """
    )
    suspend fun getStrongOccurrencesByCodes(codes: List<String>): List<StrongOccurrence>

    @Query(
        """
        SELECT bookId, chapter, verse, originalText, glossPt, morphCode
        FROM interlinear_words
        WHERE UPPER(strongCode) = UPPER(:code) AND bookId = :bookId
        ORDER BY chapter ASC, verse ASC, wordOrder ASC
        LIMIT 150
        """
    )
    suspend fun getStrongOccurrencesInBook(code: String, bookId: Int): List<StrongOccurrence>

    @Query(
        """
        SELECT bookId, chapter, verse, originalText, glossPt, morphCode
        FROM interlinear_words
        WHERE strongCode IN (:codes) AND bookId = :bookId
        ORDER BY chapter ASC, verse ASC, wordOrder ASC
        LIMIT 150
        """
    )
    suspend fun getStrongOccurrencesInBookByCodes(codes: List<String>, bookId: Int): List<StrongOccurrence>

    @Query("SELECT COUNT(*) FROM interlinear_words WHERE UPPER(strongCode) = UPPER(:code)")
    suspend fun getStrongTotalOccurrenceCount(code: String): Int

    @Query("SELECT COUNT(*) FROM interlinear_words WHERE strongCode IN (:codes)")
    suspend fun getStrongTotalOccurrenceCountByCodes(codes: List<String>): Int

    @Query(
        """
        SELECT bookId, COUNT(*) AS occurrenceCount
        FROM interlinear_words
        WHERE UPPER(strongCode) = UPPER(:code)
        GROUP BY bookId
        ORDER BY bookId ASC
        """
    )
    suspend fun getStrongBookDistribution(code: String): List<StrongBookDistribution>

    @Query(
        """
        SELECT bookId, COUNT(*) AS occurrenceCount
        FROM interlinear_words
        WHERE strongCode IN (:codes)
        GROUP BY bookId
        ORDER BY bookId ASC
        """
    )
    suspend fun getStrongBookDistributionByCodes(codes: List<String>): List<StrongBookDistribution>

    @Query(
        """
        SELECT glossPt, COUNT(*) AS occurrenceCount
        FROM interlinear_words
        WHERE UPPER(strongCode) = UPPER(:code) AND TRIM(glossPt) != ''
        GROUP BY glossPt
        ORDER BY occurrenceCount DESC
        LIMIT 8
        """
    )
    suspend fun getStrongTopGlosses(code: String): List<StrongGlossStat>

    @Query(
        """
        SELECT glossPt, COUNT(*) AS occurrenceCount
        FROM interlinear_words
        WHERE strongCode IN (:codes) AND TRIM(glossPt) != ''
        GROUP BY glossPt
        ORDER BY occurrenceCount DESC
        LIMIT 8
        """
    )
    suspend fun getStrongTopGlossesByCodes(codes: List<String>): List<StrongGlossStat>

    @Query(
        """
        SELECT a.bookId AS bookId,
               a.chapter AS chapter,
               a.verse AS verse,
               MIN(a.originalText) AS originalTextA,
               MIN(a.glossPt) AS glossPtA,
               MIN(b.originalText) AS originalTextB,
               MIN(b.glossPt) AS glossPtB
        FROM interlinear_words a
        INNER JOIN interlinear_words b
            ON a.bookId = b.bookId
           AND a.chapter = b.chapter
           AND a.verse = b.verse
        WHERE UPPER(a.strongCode) = UPPER(:codeA)
          AND UPPER(b.strongCode) = UPPER(:codeB)
        GROUP BY a.bookId, a.chapter, a.verse
        ORDER BY a.bookId ASC, a.chapter ASC, a.verse ASC
        LIMIT 80
        """
    )
    suspend fun getStrongCooccurrenceVerses(codeA: String, codeB: String): List<StrongCooccurrenceVerse>

    @Query(
        """
        SELECT a.bookId AS bookId,
               a.chapter AS chapter,
               a.verse AS verse,
               MIN(a.originalText) AS originalTextA,
               MIN(a.glossPt) AS glossPtA,
               MIN(b.originalText) AS originalTextB,
               MIN(b.glossPt) AS glossPtB
        FROM interlinear_words a
        INNER JOIN interlinear_words b
            ON a.bookId = b.bookId
           AND a.chapter = b.chapter
           AND a.verse = b.verse
        WHERE a.strongCode IN (:codesA)
          AND b.strongCode IN (:codesB)
        GROUP BY a.bookId, a.chapter, a.verse
        ORDER BY a.bookId ASC, a.chapter ASC, a.verse ASC
        LIMIT 80
        """
    )
    suspend fun getStrongCooccurrenceVersesByCodes(codesA: List<String>, codesB: List<String>): List<StrongCooccurrenceVerse>

    @Query(
        """
        SELECT COUNT(*) FROM (
            SELECT a.bookId, a.chapter, a.verse
            FROM interlinear_words a
            INNER JOIN interlinear_words b
                ON a.bookId = b.bookId
               AND a.chapter = b.chapter
               AND a.verse = b.verse
            WHERE UPPER(a.strongCode) = UPPER(:codeA)
              AND UPPER(b.strongCode) = UPPER(:codeB)
            GROUP BY a.bookId, a.chapter, a.verse
        )
        """
    )
    suspend fun countStrongCooccurrenceVerses(codeA: String, codeB: String): Int

    @Query(
        """
        SELECT COUNT(*) FROM (
            SELECT a.bookId, a.chapter, a.verse
            FROM interlinear_words a
            INNER JOIN interlinear_words b
                ON a.bookId = b.bookId
               AND a.chapter = b.chapter
               AND a.verse = b.verse
            WHERE a.strongCode IN (:codesA)
              AND b.strongCode IN (:codesB)
            GROUP BY a.bookId, a.chapter, a.verse
        )
        """
    )
    suspend fun countStrongCooccurrenceVersesByCodes(codesA: List<String>, codesB: List<String>): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStrongEntries(items: List<StrongEntry>)

    // Cross references (TSK / OpenBible)
    @Query(
        """
        SELECT * FROM cross_references
        WHERE fromBookId = :bookId AND fromChapter = :chapter
        ORDER BY fromVerse ASC, id ASC
        """
    )
    fun observeChapterCrossReferences(bookId: Int, chapter: Int): Flow<List<CrossReference>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossReferences(items: List<CrossReference>)

    // Commentaries & Masoretic Notes (includes prior-chapter pericopes that may span into :chapter)
    @Query(
        """
        SELECT * FROM verse_commentaries
        WHERE bookId = :bookId
          AND (chapter = :chapter OR (chapter < :chapter AND UPPER(type) LIKE '%PERICOPE%'))
        ORDER BY chapter ASC, verse ASC, type DESC, id ASC
        """
    )
    fun observeChapterCommentaries(bookId: Int, chapter: Int): Flow<List<VerseCommentary>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommentaries(items: List<VerseCommentary>)

    @Query("SELECT COUNT(*) FROM verse_commentaries")
    suspend fun countCommentaries(): Int

    @Query("SELECT COUNT(*) FROM verse_commentaries WHERE source = :source")
    suspend fun countCommentariesBySource(source: String): Int

    @Query("SELECT DISTINCT source FROM verse_commentaries")
    fun observeCommentarySources(): Flow<List<String>>

    @Query(
        """
        SELECT * FROM cross_references
        WHERE fromBookId = :bookId AND fromChapter = :chapter AND fromVerse = :verse
        ORDER BY id ASC
        LIMIT :limit
        """
    )
    suspend fun getCrossReferencesForVerse(bookId: Int, chapter: Int, verse: Int, limit: Int = 12): List<CrossReference>

    @Query(
        """
        SELECT * FROM verse_commentaries
        WHERE bookId = :bookId AND chapter = :chapter AND verse = :verse
        ORDER BY type DESC, id ASC
        LIMIT :limit
        """
    )
    suspend fun getCommentariesForVerse(bookId: Int, chapter: Int, verse: Int, limit: Int = 10): List<VerseCommentary>

    @Query(
        """
        SELECT * FROM verse_commentaries
        WHERE content LIKE '%' || :query || '%' OR title LIKE '%' || :query || '%'
        ORDER BY bookId ASC, chapter ASC, verse ASC
        LIMIT :limit
        """
    )
    suspend fun searchCommentaries(query: String, limit: Int = 20): List<VerseCommentary>

    @Query(
        """
        SELECT * FROM interlinear_words
        WHERE bookId = :bookId AND chapter = :chapter AND verse = :verse
        ORDER BY wordOrder ASC
        """
    )
    suspend fun getInterlinearForVerse(bookId: Int, chapter: Int, verse: Int): List<InterlinearWord>

    @Query("DELETE FROM verse_commentaries WHERE source = :source")
    suspend fun deleteCommentariesBySource(source: String)

    // Highlights
    @Query("SELECT * FROM verse_highlights WHERE bookId = :bookId AND chapter = :chapter")
    fun observeChapterHighlights(bookId: Int, chapter: Int): Flow<List<VerseHighlight>>

    @Query("SELECT * FROM verse_highlights ORDER BY updatedAt DESC")
    fun observeAllHighlights(): Flow<List<VerseHighlight>>

    @Query("SELECT * FROM verse_highlights ORDER BY updatedAt DESC")
    suspend fun getAllHighlightsOnce(): List<VerseHighlight>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHighlight(highlight: VerseHighlight)

    @Query("SELECT * FROM verse_highlights WHERE verseKey = :verseKey LIMIT 1")
    suspend fun getHighlightOnce(verseKey: String): VerseHighlight?

    @Query("DELETE FROM verse_highlights WHERE verseKey = :verseKey")
    suspend fun deleteHighlight(verseKey: String)

    // Verse Notes
    @Query("SELECT * FROM verse_notes WHERE bookId = :bookId AND chapter = :chapter ORDER BY verse ASC, updatedAt DESC")
    fun observeChapterNotes(bookId: Int, chapter: Int): Flow<List<VerseNote>>

    @Query("SELECT * FROM verse_notes ORDER BY updatedAt DESC")
    fun observeAllNotes(): Flow<List<VerseNote>>

    @Query("SELECT * FROM verse_notes ORDER BY updatedAt DESC")
    suspend fun getAllNotesOnce(): List<VerseNote>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: VerseNote): Long

    @Delete
    suspend fun deleteNote(note: VerseNote)

    // Sermon Outlines & Topics
    @Transaction
    @Query("SELECT * FROM sermon_outlines ORDER BY updatedAt DESC")
    fun observeAllOutlines(): Flow<List<OutlineWithTopics>>

    @Transaction
    @Query("SELECT * FROM sermon_outlines ORDER BY updatedAt DESC")
    suspend fun getAllOutlinesOnce(): List<OutlineWithTopics>

    @Transaction
    @Query("SELECT * FROM sermon_outlines WHERE id = :id LIMIT 1")
    fun observeOutlineById(id: Long): Flow<OutlineWithTopics?>

    @Transaction
    @Query("SELECT * FROM sermon_outlines WHERE id = :id LIMIT 1")
    suspend fun getOutlineByIdOnce(id: Long): OutlineWithTopics?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOutline(outline: SermonOutline): Long

    @Update
    suspend fun updateOutline(outline: SermonOutline)

    @Query("DELETE FROM sermon_outlines WHERE id = :outlineId")
    suspend fun deleteOutlineById(outlineId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopics(topics: List<OutlineTopic>)

    @Query("DELETE FROM outline_topics WHERE outlineId = :outlineId")
    suspend fun deleteTopicsForOutline(outlineId: Long)

    @Transaction
    suspend fun saveOutlineWithTopics(outline: SermonOutline, topics: List<OutlineTopic>): Long {
        val now = System.currentTimeMillis()
        val stamped = outline.copy(updatedAt = now)
        val id = if (stamped.id > 0L) {
            updateOutline(stamped)
            stamped.id
        } else {
            upsertOutline(stamped)
        }
        deleteTopicsForOutline(id)
        if (topics.isNotEmpty()) {
            insertTopics(
                topics.mapIndexed { idx, topic ->
                    topic.copy(id = 0, outlineId = id, orderIndex = idx)
                }
            )
        }
        return id
    }

    // Outline Verse Tray (Caixinha de Versículos)
    @Query("SELECT * FROM outline_verse_tray WHERE outlineId = :outlineId ORDER BY createdAt DESC")
    fun observeTrayForOutline(outlineId: Long): Flow<List<OutlineVerseTrayItem>>

    @Query("SELECT * FROM outline_verse_tray WHERE outlineId = :outlineId ORDER BY createdAt DESC")
    suspend fun getTrayForOutlineOnce(outlineId: Long): List<OutlineVerseTrayItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrayItem(item: OutlineVerseTrayItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrayItems(items: List<OutlineVerseTrayItem>)

    @Query("UPDATE outline_verse_tray SET isInserted = :inserted WHERE id = :itemId")
    suspend fun markTrayItemInserted(itemId: Long, inserted: Boolean = true)

    @Query("DELETE FROM outline_verse_tray WHERE id = :itemId")
    suspend fun deleteTrayItemById(itemId: Long)

    @Query("DELETE FROM outline_verse_tray WHERE outlineId = :outlineId")
    suspend fun clearTrayForOutline(outlineId: Long)

    // Sermon Preaching History Logs (Histórico de Ministrações)
    @Query("SELECT * FROM sermon_delivery_logs WHERE outlineId = :outlineId ORDER BY preachedAt DESC")
    fun observeDeliveryLogsForOutline(outlineId: Long): Flow<List<SermonDeliveryLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeliveryLog(log: SermonDeliveryLog): Long

    @Query("DELETE FROM sermon_delivery_logs WHERE id = :logId")
    suspend fun deleteDeliveryLogById(logId: Long)

    // Sermon Series (Séries de Sermões)
    @Query("SELECT * FROM sermon_series ORDER BY CASE status WHEN 'ACTIVE' THEN 0 WHEN 'COMPLETED' THEN 1 ELSE 2 END, updatedAt DESC")
    fun observeAllSermonSeries(): Flow<List<com.example.data.model.SermonSeries>>

    @Query("SELECT * FROM sermon_series WHERE id = :seriesId LIMIT 1")
    suspend fun getSermonSeriesByIdOnce(seriesId: Long): com.example.data.model.SermonSeries?

    @Query("SELECT * FROM sermon_series ORDER BY CASE status WHEN 'ACTIVE' THEN 0 WHEN 'COMPLETED' THEN 1 ELSE 2 END, updatedAt DESC")
    suspend fun getAllSermonSeriesOnce(): List<com.example.data.model.SermonSeries>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSermonSeries(series: com.example.data.model.SermonSeries): Long

    @Query("DELETE FROM sermon_series WHERE id = :seriesId")
    suspend fun deleteSermonSeriesById(seriesId: Long)

    @Query("UPDATE sermon_outlines SET seriesId = NULL, seriesOrder = 0 WHERE seriesId = :seriesId")
    suspend fun unlinkOutlinesFromSeries(seriesId: Long)

    @Query("UPDATE sermon_outlines SET seriesId = :seriesId, seriesOrder = :seriesOrder, updatedAt = :updatedAt WHERE id = :outlineId")
    suspend fun updateOutlineSeriesAssignment(
        outlineId: Long,
        seriesId: Long?,
        seriesOrder: Int,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("SELECT COALESCE(MAX(seriesOrder), 0) FROM sermon_outlines WHERE seriesId = :seriesId")
    suspend fun getMaxSeriesOrderForSeries(seriesId: Long): Int

    @Query("UPDATE preaching_schedule_entries SET seriesId = NULL WHERE seriesId = :seriesId")
    suspend fun unlinkScheduleFromSeries(seriesId: Long)

    @Query("SELECT id FROM preaching_schedule_entries WHERE outlineId = :outlineId")
    suspend fun getScheduleEntryIdsForOutline(outlineId: Long): List<Long>

    @Query("UPDATE preaching_schedule_entries SET outlineId = NULL WHERE outlineId = :outlineId")
    suspend fun unlinkScheduleFromOutline(outlineId: Long)

    @Transaction
    suspend fun deleteSermonSeriesAndUnlink(seriesId: Long) {
        unlinkOutlinesFromSeries(seriesId)
        unlinkScheduleFromSeries(seriesId)
        deleteSermonSeriesById(seriesId)
    }

    @Transaction
    suspend fun deleteOutlineAndUnlinkSchedule(outlineId: Long) {
        unlinkScheduleFromOutline(outlineId)
        deleteOutlineById(outlineId)
    }

    @Transaction
    suspend fun reorderSeriesOutlines(seriesId: Long, orderedOutlineIds: List<Long>) {
        val now = System.currentTimeMillis()
        orderedOutlineIds.forEachIndexed { idx, outlineId ->
            updateOutlineSeriesAssignment(
                outlineId = outlineId,
                seriesId = seriesId,
                seriesOrder = idx + 1,
                updatedAt = now
            )
        }
    }

    // Preaching Schedule (Agenda de Pregações)
    @Query("SELECT * FROM preaching_schedule_entries ORDER BY scheduledDateMillis ASC, id ASC")
    fun observeAllPreachingSchedule(): Flow<List<com.example.data.model.PreachingScheduleEntry>>

    @Query("SELECT * FROM preaching_schedule_entries ORDER BY scheduledDateMillis ASC, id ASC")
    suspend fun getAllPreachingScheduleOnce(): List<com.example.data.model.PreachingScheduleEntry>

    @Query("SELECT * FROM preaching_schedule_entries WHERE id = :entryId LIMIT 1")
    suspend fun getPreachingScheduleEntryByIdOnce(entryId: Long): com.example.data.model.PreachingScheduleEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreachingScheduleEntry(entry: com.example.data.model.PreachingScheduleEntry): Long

    @Query("DELETE FROM preaching_schedule_entries WHERE id = :entryId")
    suspend fun deletePreachingScheduleEntryById(entryId: Long)

    @Query("UPDATE preaching_schedule_entries SET deviceCalendarId = :calendarId, deviceCalendarEventId = :eventId WHERE id = :entryId")
    suspend fun updateScheduleDeviceCalendarRef(entryId: Long, calendarId: Long?, eventId: Long?)

    @Query("UPDATE preaching_schedule_entries SET outlineId = :outlineId WHERE id = :entryId")
    suspend fun linkOutlineToScheduleEntry(entryId: Long, outlineId: Long)

    @Query("UPDATE preaching_schedule_entries SET status = :status, completedAt = :completedAt, notes = :notes WHERE id = :entryId")
    suspend fun updatePreachingScheduleStatus(entryId: Long, status: String, completedAt: Long, notes: String)

    @Transaction
    suspend fun completeScheduleAndRecordLog(
        entryId: Long,
        dateText: String,
        reflectionNotes: String,
        completedAt: Long
    ): Boolean {
        val entry = getPreachingScheduleEntryByIdOnce(entryId) ?: return false
        val mergedNotes = reflectionNotes.trim().ifBlank { entry.notes }
        updatePreachingScheduleStatus(
            entryId = entryId,
            status = "COMPLETED",
            completedAt = completedAt,
            notes = mergedNotes
        )
        val linkedOutlineId = entry.outlineId
        if (linkedOutlineId != null && linkedOutlineId > 0L) {
            insertDeliveryLog(
                SermonDeliveryLog(
                    outlineId = linkedOutlineId,
                    churchOrEvent = entry.churchOrEvent.ifBlank { entry.serviceType },
                    cityOrContext = entry.cityOrContext,
                    dateText = dateText,
                    reflectionNotes = mergedNotes,
                    preachedAt = completedAt
                )
            )
            return true
        }
        return false
    }

    // Reading Plans (local progress)
    @Query("SELECT * FROM reading_plan_days ORDER BY planId ASC, dayNumber ASC")
    fun observeAllReadingPlanDays(): Flow<List<ReadingPlanDay>>

    @Query("SELECT * FROM reading_plan_days ORDER BY planId ASC, dayNumber ASC")
    suspend fun getAllReadingPlanDaysOnce(): List<ReadingPlanDay>

    @Query("SELECT * FROM reading_plan_days WHERE planId = :planId ORDER BY dayNumber ASC")
    suspend fun getReadingPlanDaysOnce(planId: String): List<ReadingPlanDay>

    @Query("SELECT COUNT(*) FROM reading_plan_days")
    suspend fun countReadingPlanDays(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReadingPlanDays(days: List<ReadingPlanDay>)

    @Query("UPDATE reading_plan_days SET isCompleted = :completed, completedAt = :completedAt WHERE id = :id")
    suspend fun setReadingPlanDayCompleted(id: String, completed: Boolean, completedAt: Long)

    @Query("UPDATE reading_plan_days SET isCompleted = 0, completedAt = 0 WHERE planId = :planId")
    suspend fun resetReadingPlan(planId: String)

    @Query("UPDATE reading_plan_days SET isCompleted = 0, completedAt = 0")
    suspend fun resetAllReadingPlans()

    // Granular Chapter Read Progress (1,189 chapters across 66 books)
    @Query("SELECT * FROM chapter_read_progress ORDER BY bookId ASC, chapter ASC")
    fun observeAllCompletedChapters(): Flow<List<ChapterReadProgress>>

    @Query("SELECT * FROM chapter_read_progress")
    suspend fun getAllCompletedChaptersOnce(): List<ChapterReadProgress>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletedChapters(items: List<ChapterReadProgress>)

    @Query("DELETE FROM chapter_read_progress WHERE bookId = :bookId AND chapter = :chapter")
    suspend fun deleteCompletedChapter(bookId: Int, chapter: Int)

    @Query("DELETE FROM chapter_read_progress")
    suspend fun clearAllCompletedChapters()

    // Passage History (Recent chapters & Back/Forward persistence)
    @Query("SELECT * FROM passage_history ORDER BY visitedAt DESC LIMIT 60")
    fun observePassageHistory(): Flow<List<PassageHistoryEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPassageHistory(entry: PassageHistoryEntry): Long

    @Query("DELETE FROM passage_history WHERE id NOT IN (SELECT id FROM passage_history ORDER BY visitedAt DESC LIMIT 80)")
    suspend fun trimPassageHistory()

    @Query("DELETE FROM passage_history")
    suspend fun clearPassageHistory()

    // Bookmarks / Favorites
    @Query("SELECT * FROM verse_bookmarks ORDER BY createdAt DESC")
    fun observeAllBookmarks(): Flow<List<VerseBookmark>>

    @Query("SELECT * FROM verse_bookmarks ORDER BY createdAt DESC")
    suspend fun getAllBookmarksOnce(): List<VerseBookmark>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: VerseBookmark)

    @Query("UPDATE verse_bookmarks SET folder = :folder, tags = :tags WHERE verseKey = :verseKey")
    suspend fun updateBookmarkFolderAndTags(verseKey: String, folder: String, tags: String)

    @Query("SELECT * FROM verse_bookmarks WHERE verseKey = :verseKey LIMIT 1")
    suspend fun getBookmarkOnce(verseKey: String): VerseBookmark?

    @Query("DELETE FROM verse_bookmarks WHERE verseKey = :verseKey")
    suspend fun deleteBookmark(verseKey: String)

    // User Study Reset Helpers (preserves all Bible translations, Strong lexicons, commentaries, and TSK)
    @Query("DELETE FROM verse_notes")
    suspend fun deleteAllNotes()

    @Query("DELETE FROM verse_highlights")
    suspend fun deleteAllHighlights()

    @Query("DELETE FROM verse_bookmarks")
    suspend fun deleteAllBookmarks()

    @Query("DELETE FROM outline_topics")
    suspend fun deleteAllOutlineTopics()

    @Query("DELETE FROM outline_verse_tray")
    suspend fun deleteAllOutlineTrayItems()

    @Query("DELETE FROM sermon_delivery_logs")
    suspend fun deleteAllDeliveryLogs()

    @Query("DELETE FROM sermon_outlines")
    suspend fun deleteAllOutlines()

    @Query("DELETE FROM sermon_series")
    suspend fun deleteAllSermonSeries()

    @Query("DELETE FROM preaching_schedule_entries")
    suspend fun deleteAllPreachingSchedule()

    @Transaction
    suspend fun clearNotesHighlightsAndBookmarks() {
        deleteAllNotes()
        deleteAllHighlights()
        deleteAllBookmarks()
    }

    @Transaction
    suspend fun clearOutlinesSeriesAndSchedule() {
        deleteAllOutlineTopics()
        deleteAllOutlineTrayItems()
        deleteAllDeliveryLogs()
        deleteAllPreachingSchedule()
        deleteAllOutlines()
        deleteAllSermonSeries()
    }


    // Cleanup helpers for purging removed/partial datasets on upgrade
    @Query("DELETE FROM reading_plan_days")
    suspend fun deleteAllReadingPlanDays()

    @Query("DELETE FROM verse_commentaries WHERE type = :type")
    suspend fun deleteCommentariesByType(type: String)

    @Query("DELETE FROM verse_commentaries")
    suspend fun deleteAllCommentaries()

    @Query("DELETE FROM strong_entries")
    suspend fun deleteAllStrongEntries()

    @Query("DELETE FROM cross_references")
    suspend fun deleteAllCrossReferences()

    @Query(
        """
        DELETE FROM verse_commentaries
        WHERE source IN ('Guia Devocional de Capítulo', 'Guia Exegético de Capítulo')
           OR content LIKE '1. Contexto e Tema Central (%'
           OR content LIKE '1. Exegese Histórico-Gramatical (%'
        """
    )
    suspend fun deleteBundledTemplateCommentaries()

    @Query(
        """
        DELETE FROM cross_references
        WHERE category LIKE 'Referência Temática · %'
           OR category LIKE 'TSK · %'
        """
    )
    suspend fun deleteBundledTemplateCrossReferences()

    @Query("DELETE FROM interlinear_words")
    suspend fun deleteAllInterlinearWords()

    @Transaction
    suspend fun replaceAllStrongEntries(items: List<StrongEntry>) {
        deleteAllStrongEntries()
        items.chunked(1000).forEach { chunk ->
            insertStrongEntries(chunk)
        }
    }

    @Transaction
    suspend fun replaceAllCommentaries(items: List<VerseCommentary>) {
        deleteAllCommentaries()
        items.chunked(1000).forEach { chunk ->
            insertCommentaries(chunk)
        }
    }

    @Transaction
    suspend fun replaceCommentariesForSource(source: String, items: List<VerseCommentary>) {
        deleteCommentariesBySource(source)
        items.chunked(1000).forEach { chunk ->
            insertCommentaries(chunk)
        }
    }

    @Transaction
    suspend fun replaceAllCrossReferences(items: List<CrossReference>) {
        deleteAllCrossReferences()
        items.chunked(1000).forEach { chunk ->
            insertCrossReferences(chunk)
        }
    }
}

package com.example.data.repository

import com.example.data.local.EmetDao
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineVerseTrayItem
import com.example.data.model.SermonOutline
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.data.model.makeVerseKey
import com.example.domain.CollaborativeStudyCodec
import com.example.domain.CollaborativeStudyPackage
import com.example.domain.StudyImportResult
import com.example.domain.StudyMergeStrategy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class CollaborativeStudyMerger(private val dao: EmetDao) {

    suspend fun apply(
        pkg: CollaborativeStudyPackage,
        strategy: StudyMergeStrategy,
        includeOutlines: Boolean,
        includeNotes: Boolean,
        includeHighlights: Boolean
    ): StudyImportResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val author = pkg.authorName.trim().ifBlank { "Colaborador" }
        var outlinesAdded = 0
        var outlinesMergedOrUpdated = 0
        var notesAdded = 0
        var notesMergedOrUpdated = 0
        var highlightsAdded = 0
        var highlightsUpdated = 0

        if (includeOutlines && pkg.outlines.isNotEmpty()) {
            val localOutlines = dao.getAllOutlinesOnce()
            val localByTitle = localOutlines.associateBy { CollaborativeStudyCodec.normalizeKey(it.outline.title) }

            for (inc in pkg.outlines) {
                val titleKey = CollaborativeStudyCodec.normalizeKey(inc.title)
                val existing = localByTitle[titleKey]
                when {
                    existing == null || strategy == StudyMergeStrategy.KEEP_AS_COPY -> {
                        val outlineTitle = if (existing == null) inc.title else "${inc.title} ($author)"
                        val createdAt = if (existing == null) inc.createdAt else now
                        val newOutline = SermonOutline(
                            id = 0,
                            title = outlineTitle,
                            subtitle = inc.subtitle,
                            category = inc.category,
                            baseReference = inc.baseReference,
                            defaultTranslationId = inc.defaultTranslationId,
                            targetDurationMinutes = inc.targetDurationMinutes,
                            introductionRich = inc.introductionRich,
                            conclusionRich = inc.conclusionRich,
                            createdAt = createdAt,
                            updatedAt = now
                        )
                        val newTopics = inc.topics.sortedBy { it.orderIndex }.mapIndexed { idx, t ->
                            OutlineTopic(
                                outlineId = 0,
                                orderIndex = idx,
                                title = t.title,
                                bodyRich = t.bodyRich,
                                linkedReferences = t.linkedReferences,
                                strongRefs = t.strongRefs
                            )
                        }
                        val savedId = dao.saveOutlineWithTopics(newOutline, newTopics)
                        if (inc.trayItems.isNotEmpty()) {
                            dao.insertTrayItems(
                                inc.trayItems.map { ti ->
                                    OutlineVerseTrayItem(
                                        outlineId = savedId,
                                        bookId = ti.bookId,
                                        chapter = ti.chapter,
                                        verseStart = ti.verseStart,
                                        verseEnd = ti.verseEnd,
                                        translationId = ti.translationId,
                                        translationShortName = ti.translationShortName,
                                        referenceLabel = ti.referenceLabel,
                                        verseText = ti.verseText,
                                        strongCode = ti.strongCode,
                                        isInserted = ti.isInserted,
                                        createdAt = now
                                    )
                                }
                            )
                        }
                        outlinesAdded++
                    }
                    strategy == StudyMergeStrategy.REPLACE_MATCHING -> {
                        val replaced = existing.outline.copy(
                            subtitle = inc.subtitle,
                            category = inc.category,
                            baseReference = inc.baseReference,
                            defaultTranslationId = inc.defaultTranslationId.ifBlank { existing.outline.defaultTranslationId },
                            targetDurationMinutes = inc.targetDurationMinutes,
                            introductionRich = inc.introductionRich,
                            conclusionRich = inc.conclusionRich,
                            updatedAt = now
                        )
                        val topics = inc.topics.sortedBy { it.orderIndex }.mapIndexed { idx, t ->
                            OutlineTopic(
                                outlineId = existing.outline.id,
                                orderIndex = idx,
                                title = t.title,
                                bodyRich = t.bodyRich,
                                linkedReferences = t.linkedReferences,
                                strongRefs = t.strongRefs
                            )
                        }
                        dao.saveOutlineWithTopics(replaced, topics)
                        if (inc.trayItems.isNotEmpty()) {
                            dao.clearTrayForOutline(existing.outline.id)
                            dao.insertTrayItems(
                                inc.trayItems.map { ti ->
                                    OutlineVerseTrayItem(
                                        outlineId = existing.outline.id,
                                        bookId = ti.bookId,
                                        chapter = ti.chapter,
                                        verseStart = ti.verseStart,
                                        verseEnd = ti.verseEnd,
                                        translationId = ti.translationId,
                                        translationShortName = ti.translationShortName,
                                        referenceLabel = ti.referenceLabel,
                                        verseText = ti.verseText,
                                        strongCode = ti.strongCode,
                                        isInserted = ti.isInserted,
                                        createdAt = now
                                    )
                                }
                            )
                        }
                        outlinesMergedOrUpdated++
                    }
                    else -> {
                        val (mergedOutline, mergedTopics) =
                            CollaborativeStudyCodec.mergeOutlineCollaboratively(existing, inc, author)
                        dao.saveOutlineWithTopics(mergedOutline, mergedTopics)
                        if (inc.trayItems.isNotEmpty()) {
                            val existingKeys = existing.trayItems.map {
                                "${it.bookId}:${it.chapter}:${it.verseStart}-${it.verseEnd}:${it.translationId}"
                            }.toSet()
                            val missingTray = inc.trayItems.mapNotNull { ti ->
                                val k = "${ti.bookId}:${ti.chapter}:${ti.verseStart}-${ti.verseEnd}:${ti.translationId}"
                                if (k in existingKeys) null
                                else OutlineVerseTrayItem(
                                    outlineId = existing.outline.id,
                                    bookId = ti.bookId,
                                    chapter = ti.chapter,
                                    verseStart = ti.verseStart,
                                    verseEnd = ti.verseEnd,
                                    translationId = ti.translationId,
                                    translationShortName = ti.translationShortName,
                                    referenceLabel = ti.referenceLabel,
                                    verseText = ti.verseText,
                                    strongCode = ti.strongCode,
                                    isInserted = ti.isInserted,
                                    createdAt = now
                                )
                            }
                            if (missingTray.isNotEmpty()) {
                                dao.insertTrayItems(missingTray)
                            }
                        }
                        outlinesMergedOrUpdated++
                    }
                }
            }
        }

        if (includeNotes && pkg.notes.isNotEmpty()) {
            val localNotes = dao.getAllNotesOnce()
            val localByKey = localNotes.associateBy {
                "${it.bookId}:${it.chapter}:${it.verse}:${CollaborativeStudyCodec.normalizeKey(it.title)}"
            }

            for (inc in pkg.notes) {
                val key = "${inc.bookId}:${inc.chapter}:${inc.verse}:${CollaborativeStudyCodec.normalizeKey(inc.title)}"
                val existing = localByKey[key]
                when {
                    existing == null -> {
                        dao.upsertNote(
                            VerseNote(
                                id = 0,
                                bookId = inc.bookId,
                                chapter = inc.chapter,
                                verse = inc.verse,
                                title = inc.title,
                                contentRich = inc.contentRich,
                                tags = inc.tags,
                                createdAt = inc.createdAt,
                                updatedAt = now
                            )
                        )
                        notesAdded++
                    }
                    strategy == StudyMergeStrategy.KEEP_AS_COPY -> {
                        dao.upsertNote(
                            VerseNote(
                                id = 0,
                                bookId = inc.bookId,
                                chapter = inc.chapter,
                                verse = inc.verse,
                                title = "${inc.title} ($author)",
                                contentRich = inc.contentRich,
                                tags = inc.tags,
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                        notesAdded++
                    }
                    strategy == StudyMergeStrategy.REPLACE_MATCHING -> {
                        dao.upsertNote(
                            existing.copy(
                                contentRich = inc.contentRich,
                                tags = inc.tags,
                                updatedAt = now
                            )
                        )
                        notesMergedOrUpdated++
                    }
                    else -> {
                        val localBody = existing.contentRich.trim()
                        val incBody = inc.contentRich.trim()
                        if (incBody.isNotBlank() &&
                            CollaborativeStudyCodec.normalizeKey(localBody) !=
                            CollaborativeStudyCodec.normalizeKey(incBody) &&
                            !localBody.contains(incBody, ignoreCase = true)
                        ) {
                            val combinedBody = if (incBody.contains(localBody, ignoreCase = true)) {
                                incBody
                            } else {
                                "$localBody\n\n---\n**Contribuição de $author:**\n$incBody"
                            }
                            val combinedTags = (
                                existing.tags.split(",").map { it.trim() }.filter { it.isNotBlank() } +
                                    inc.tags.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                ).distinct().joinToString(", ")
                            dao.upsertNote(
                                existing.copy(
                                    contentRich = combinedBody,
                                    tags = combinedTags,
                                    updatedAt = now
                                )
                            )
                            notesMergedOrUpdated++
                        }
                    }
                }
            }
        }

        if (includeHighlights && pkg.highlights.isNotEmpty()) {
            val localByKey = dao.getAllHighlightsOnce().associateBy { it.verseKey }
            for (inc in pkg.highlights) {
                val verseKey = makeVerseKey(inc.bookId, inc.chapter, inc.verse)
                val existing = localByKey[verseKey]
                if (existing == null) {
                    dao.upsertHighlight(
                        VerseHighlight(
                            verseKey = verseKey,
                            bookId = inc.bookId,
                            chapter = inc.chapter,
                            verse = inc.verse,
                            themeId = inc.themeId,
                            updatedAt = now
                        )
                    )
                    highlightsAdded++
                } else if (strategy == StudyMergeStrategy.REPLACE_MATCHING && existing.themeId != inc.themeId) {
                    dao.upsertHighlight(existing.copy(themeId = inc.themeId, updatedAt = now))
                    highlightsUpdated++
                }
            }
        }

        StudyImportResult(
            outlinesAdded = outlinesAdded,
            outlinesMergedOrUpdated = outlinesMergedOrUpdated,
            notesAdded = notesAdded,
            notesMergedOrUpdated = notesMergedOrUpdated,
            highlightsAdded = highlightsAdded,
            highlightsUpdated = highlightsUpdated
        )
    }
}

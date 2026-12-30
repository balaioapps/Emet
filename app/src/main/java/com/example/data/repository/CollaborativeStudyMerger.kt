package com.example.data.repository

import com.example.data.local.EmetDao
import com.example.data.model.ChapterReadProgress
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineVerseTrayItem
import com.example.data.model.PreachingScheduleEntry
import com.example.data.model.SermonDeliveryLog
import com.example.data.model.SermonOutline
import com.example.data.model.SermonSeries
import com.example.data.model.VerseBookmark
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.data.model.makeVerseKey
import com.example.domain.CollaborativeStudyCodec
import com.example.domain.CollaborativeStudyPackage
import com.example.domain.PortableOutline
import com.example.domain.RichTextEngine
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
        var seriesAdded = 0
        var outlinesAdded = 0
        var outlinesMergedOrUpdated = 0
        var notesAdded = 0
        var notesMergedOrUpdated = 0
        var highlightsAdded = 0
        var highlightsUpdated = 0
        var bookmarksAdded = 0
        var scheduleEntriesAdded = 0
        var readingProgressRestored = 0

        if (includeOutlines && (pkg.outlines.isNotEmpty() || pkg.series.isNotEmpty())) {
            val localSeries = dao.getAllSermonSeriesOnce()
            val localSeriesByTitle = localSeries.associateBy {
                CollaborativeStudyCodec.normalizeKey(it.title)
            }.toMutableMap()
            val resolvedSeriesByKey = mutableMapOf<String, Long>()
            val resolvedSeriesByTitle = mutableMapOf<String, Long>()
            val nextOrderBySeries = mutableMapOf<Long, Int>()

            for (incSeries in pkg.series) {
                val titleKey = CollaborativeStudyCodec.normalizeKey(incSeries.title)
                if (titleKey.isBlank()) continue
                val existingSeries = localSeriesByTitle[titleKey]
                val seriesId = when {
                    existingSeries == null || strategy == StudyMergeStrategy.KEEP_AS_COPY -> {
                        val finalTitle = if (existingSeries == null) incSeries.title else "${incSeries.title} ($author)"
                        val created = SermonSeries(
                            title = finalTitle,
                            subtitle = incSeries.subtitle,
                            description = incSeries.description,
                            basePassage = incSeries.basePassage,
                            status = incSeries.status,
                            accentTone = incSeries.accentTone,
                            createdAt = now,
                            updatedAt = now
                        )
                        val newId = dao.upsertSermonSeries(created)
                        localSeriesByTitle[CollaborativeStudyCodec.normalizeKey(finalTitle)] = created.copy(id = newId)
                        seriesAdded++
                        newId
                    }
                    strategy == StudyMergeStrategy.REPLACE_MATCHING -> {
                        val updated = existingSeries.copy(
                            subtitle = incSeries.subtitle,
                            description = incSeries.description,
                            basePassage = incSeries.basePassage,
                            status = incSeries.status,
                            accentTone = incSeries.accentTone,
                            updatedAt = now
                        )
                        dao.upsertSermonSeries(updated)
                        localSeriesByTitle[titleKey] = updated
                        existingSeries.id
                    }
                    else -> {
                        val merged = existingSeries.copy(
                            subtitle = existingSeries.subtitle.ifBlank { incSeries.subtitle },
                            description = existingSeries.description.ifBlank { incSeries.description },
                            basePassage = existingSeries.basePassage.ifBlank { incSeries.basePassage },
                            updatedAt = now
                        )
                        if (merged != existingSeries) {
                            dao.upsertSermonSeries(merged)
                            localSeriesByTitle[titleKey] = merged
                        }
                        existingSeries.id
                    }
                }
                if (incSeries.key.isNotBlank()) {
                    resolvedSeriesByKey[incSeries.key] = seriesId
                }
                resolvedSeriesByTitle[titleKey] = seriesId
            }

            suspend fun resolveTargetSeriesId(inc: PortableOutline): Long? {
                if (inc.seriesKey.isNotBlank()) {
                    resolvedSeriesByKey[inc.seriesKey]?.let { return it }
                }
                if (inc.seriesTitle.isBlank()) return null
                val tKey = CollaborativeStudyCodec.normalizeKey(inc.seriesTitle)
                resolvedSeriesByTitle[tKey]?.let { return it }

                val existing = localSeriesByTitle[tKey]
                val resolvedId = if (existing == null || strategy == StudyMergeStrategy.KEEP_AS_COPY) {
                    val finalTitle = if (existing == null) inc.seriesTitle.trim() else "${inc.seriesTitle.trim()} ($author)"
                    val created = SermonSeries(
                        title = finalTitle,
                        subtitle = "",
                        description = "",
                        basePassage = inc.baseReference,
                        status = "ACTIVE",
                        accentTone = "PRIMARY",
                        createdAt = now,
                        updatedAt = now
                    )
                    val newId = dao.upsertSermonSeries(created)
                    localSeriesByTitle[CollaborativeStudyCodec.normalizeKey(finalTitle)] = created.copy(id = newId)
                    seriesAdded++
                    newId
                } else {
                    existing.id
                }
                resolvedSeriesByTitle[tKey] = resolvedId
                return resolvedId
            }

            suspend fun resolveTargetSeriesOrder(seriesId: Long?, requestedOrder: Int): Int {
                if (seriesId == null) return 0
                val currentMax = nextOrderBySeries[seriesId] ?: dao.getMaxSeriesOrderForSeries(seriesId)
                val resolved = if (requestedOrder > 0) requestedOrder else currentMax + 1
                nextOrderBySeries[seriesId] = maxOf(currentMax, resolved)
                return resolved
            }

            val localOutlines = dao.getAllOutlinesOnce()
            val localByTitle = localOutlines.associateBy { CollaborativeStudyCodec.normalizeKey(it.outline.title) }
            val localStandaloneByTitle = localOutlines
                .filter { it.outline.seriesId == null }
                .associateBy { CollaborativeStudyCodec.normalizeKey(it.outline.title) }

            for (inc in pkg.outlines) {
                val targetSeriesId = resolveTargetSeriesId(inc)
                val targetSeriesOrder = resolveTargetSeriesOrder(targetSeriesId, inc.seriesOrder)
                val titleKey = CollaborativeStudyCodec.normalizeKey(inc.title)
                val existing = if (targetSeriesId != null) {
                    localOutlines.firstOrNull {
                        it.outline.seriesId == targetSeriesId &&
                            CollaborativeStudyCodec.normalizeKey(it.outline.title) == titleKey
                    } ?: localOutlines.firstOrNull {
                        it.outline.seriesId != null &&
                            CollaborativeStudyCodec.normalizeKey(it.outline.title) == titleKey
                    } ?: localByTitle[titleKey]
                } else {
                    localStandaloneByTitle[titleKey] ?: localByTitle[titleKey]
                }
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
                            seriesId = targetSeriesId,
                            seriesOrder = targetSeriesOrder,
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
                                strongRefs = t.strongRefs,
                                dayLabel = t.dayLabel,
                                ministerName = t.ministerName,
                                scheduledDateLabel = t.scheduledDateLabel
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
                        if (inc.deliveryLogs.isNotEmpty()) {
                            inc.deliveryLogs.forEach { log ->
                                dao.insertDeliveryLog(
                                    SermonDeliveryLog(
                                        outlineId = savedId,
                                        churchOrEvent = log.churchOrEvent,
                                        cityOrContext = log.cityOrContext,
                                        dateText = log.dateText,
                                        reflectionNotes = log.reflectionNotes,
                                        preachedAt = log.preachedAt
                                    )
                                )
                            }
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
                            seriesId = targetSeriesId ?: existing.outline.seriesId,
                            seriesOrder = if (targetSeriesId != null) targetSeriesOrder else existing.outline.seriesOrder,
                            updatedAt = now
                        )
                        val topics = inc.topics.sortedBy { it.orderIndex }.mapIndexed { idx, t ->
                            OutlineTopic(
                                outlineId = existing.outline.id,
                                orderIndex = idx,
                                title = t.title,
                                bodyRich = t.bodyRich,
                                linkedReferences = t.linkedReferences,
                                strongRefs = t.strongRefs,
                                dayLabel = t.dayLabel,
                                ministerName = t.ministerName,
                                scheduledDateLabel = t.scheduledDateLabel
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
                        val (mergedOutlineRaw, mergedTopics) =
                            CollaborativeStudyCodec.mergeOutlineCollaboratively(existing, inc, author)
                        val mergedOutline = if (mergedOutlineRaw.seriesId == null && targetSeriesId != null) {
                            mergedOutlineRaw.copy(seriesId = targetSeriesId, seriesOrder = targetSeriesOrder)
                        } else {
                            mergedOutlineRaw
                        }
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
                        if (inc.deliveryLogs.isNotEmpty()) {
                            val existingLogKeys = existing.deliveryLogs.map {
                                "${CollaborativeStudyCodec.normalizeKey(it.churchOrEvent)}|${it.dateText.trim()}|${it.preachedAt}"
                            }.toSet()
                            inc.deliveryLogs.forEach { log ->
                                val key = "${CollaborativeStudyCodec.normalizeKey(log.churchOrEvent)}|${log.dateText.trim()}|${log.preachedAt}"
                                if (key !in existingLogKeys) {
                                    dao.insertDeliveryLog(
                                        SermonDeliveryLog(
                                            outlineId = existing.outline.id,
                                            churchOrEvent = log.churchOrEvent,
                                            cityOrContext = log.cityOrContext,
                                            dateText = log.dateText,
                                            reflectionNotes = log.reflectionNotes,
                                            preachedAt = log.preachedAt
                                        )
                                    )
                                }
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
                                folder = inc.folder,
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
                                folder = inc.folder,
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
                                folder = inc.folder.ifBlank { existing.folder },
                                tags = inc.tags,
                                updatedAt = now
                            )
                        )
                        notesMergedOrUpdated++
                    }
                    else -> {
                        val localBody = existing.contentRich.trim()
                        val incBody = inc.contentRich.trim()
                        val localClean = RichTextEngine.stripMarkupForPlainText(localBody).trim()
                        val incClean = RichTextEngine.stripMarkupForPlainText(incBody).trim()
                        if (incBody.isNotBlank() &&
                            CollaborativeStudyCodec.normalizeKey(localBody) != CollaborativeStudyCodec.normalizeKey(incBody) &&
                            CollaborativeStudyCodec.normalizeKey(localClean) != CollaborativeStudyCodec.normalizeKey(incClean) &&
                            !localBody.contains(incBody, ignoreCase = true) &&
                            !localClean.contains(incClean, ignoreCase = true)
                        ) {
                            val combinedBody = if (incClean.contains(localClean, ignoreCase = true)) {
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
                                    folder = existing.folder.ifBlank { inc.folder },
                                    tags = combinedTags,
                                    updatedAt = now
                                )
                            )
                            notesMergedOrUpdated++
                        } else if (existing.folder.isBlank() && inc.folder.isNotBlank()) {
                            dao.upsertNote(existing.copy(folder = inc.folder, updatedAt = now))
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

        if (pkg.bookmarks.isNotEmpty()) {
            val localBookmarksByKey = dao.getAllBookmarksOnce().associateBy { it.verseKey }
            for (inc in pkg.bookmarks) {
                val verseKey = makeVerseKey(inc.bookId, inc.chapter, inc.verse)
                val existing = localBookmarksByKey[verseKey]
                if (existing == null) {
                    dao.upsertBookmark(
                        VerseBookmark(
                            verseKey = verseKey,
                            bookId = inc.bookId,
                            chapter = inc.chapter,
                            verse = inc.verse,
                            label = inc.label,
                            folder = inc.folder,
                            tags = inc.tags,
                            createdAt = inc.createdAt
                        )
                    )
                    bookmarksAdded++
                } else if (strategy == StudyMergeStrategy.REPLACE_MATCHING) {
                    dao.upsertBookmark(
                        existing.copy(
                            label = inc.label.ifBlank { existing.label },
                            folder = inc.folder.ifBlank { existing.folder },
                            tags = inc.tags.ifBlank { existing.tags }
                        )
                    )
                }
            }
        }

        if (pkg.scheduleEntries.isNotEmpty()) {
            val existingScheduleKeys = dao.getAllPreachingScheduleOnce().map {
                "${CollaborativeStudyCodec.normalizeKey(it.churchOrEvent)}|${it.scheduledDateMillis}|${CollaborativeStudyCodec.normalizeKey(it.plannedTitle)}"
            }.toMutableSet()
            val outlinesByTitle = dao.getAllOutlinesOnce().associateBy {
                CollaborativeStudyCodec.normalizeKey(it.outline.title)
            }
            val seriesByTitle = dao.getAllSermonSeriesOnce().associateBy {
                CollaborativeStudyCodec.normalizeKey(it.title)
            }
            for (inc in pkg.scheduleEntries) {
                val key = "${CollaborativeStudyCodec.normalizeKey(inc.churchOrEvent)}|${inc.scheduledDateMillis}|${CollaborativeStudyCodec.normalizeKey(inc.plannedTitle)}"
                if (key !in existingScheduleKeys) {
                    val linkedOutlineId = inc.outlineTitle.takeIf { it.isNotBlank() }
                        ?.let { outlinesByTitle[CollaborativeStudyCodec.normalizeKey(it)]?.outline?.id }
                    val linkedSeriesId = inc.seriesTitle.takeIf { it.isNotBlank() }
                        ?.let { seriesByTitle[CollaborativeStudyCodec.normalizeKey(it)]?.id }
                    dao.upsertPreachingScheduleEntry(
                        PreachingScheduleEntry(
                            outlineId = linkedOutlineId,
                            seriesId = linkedSeriesId,
                            plannedTitle = inc.plannedTitle,
                            baseReference = inc.baseReference,
                            churchOrEvent = inc.churchOrEvent,
                            cityOrContext = inc.cityOrContext,
                            serviceType = inc.serviceType,
                            scheduledDateMillis = inc.scheduledDateMillis,
                            timeLabel = inc.timeLabel,
                            durationMinutes = inc.durationMinutes,
                            notes = inc.notes,
                            status = inc.status,
                            completedAt = inc.completedAt,
                            createdAt = inc.createdAt
                        )
                    )
                    existingScheduleKeys.add(key)
                    scheduleEntriesAdded++
                }
            }
        }

        if (pkg.completedReadingDays.isNotEmpty()) {
            val localDaysById = dao.getAllReadingPlanDaysOnce().associateBy { it.id }
            for (inc in pkg.completedReadingDays) {
                val existing = localDaysById[inc.id]
                if (existing != null && !existing.isCompleted) {
                    dao.setReadingPlanDayCompleted(
                        id = inc.id,
                        completed = true,
                        completedAt = if (inc.completedAt > 0L) inc.completedAt else now
                    )
                    readingProgressRestored++
                }
            }
        }

        if (pkg.readChapters.isNotEmpty()) {
            val existingChapters = dao.getAllCompletedChaptersOnce()
                .map { it.bookId to it.chapter }
                .toSet()
            val toInsert = pkg.readChapters
                .filter { (it.bookId to it.chapter) !in existingChapters }
                .map {
                    ChapterReadProgress(
                        bookId = it.bookId,
                        chapter = it.chapter,
                        completedAt = if (it.completedAt > 0L) it.completedAt else now
                    )
                }
            if (toInsert.isNotEmpty()) {
                dao.upsertCompletedChapters(toInsert)
                readingProgressRestored += toInsert.size
            }
        }

        StudyImportResult(
            seriesAdded = seriesAdded,
            outlinesAdded = outlinesAdded,
            outlinesMergedOrUpdated = outlinesMergedOrUpdated,
            notesAdded = notesAdded,
            notesMergedOrUpdated = notesMergedOrUpdated,
            highlightsAdded = highlightsAdded,
            highlightsUpdated = highlightsUpdated,
            bookmarksAdded = bookmarksAdded,
            scheduleEntriesAdded = scheduleEntriesAdded,
            readingProgressRestored = readingProgressRestored
        )
    }
}

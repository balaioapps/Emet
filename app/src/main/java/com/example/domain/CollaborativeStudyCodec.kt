package com.example.domain

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.model.ChapterReadProgress
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineWithTopics
import com.example.data.model.PreachingScheduleEntry
import com.example.data.model.ReadingPlanDay
import com.example.data.model.SermonOutline
import com.example.data.model.SermonSeries
import com.example.data.model.VerseBookmark
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.data.model.makeVerseKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class StudyExportScope(val label: String, val description: String) {
    SINGLE_OUTLINE(
        label = "Este Esboço",
        description = "Exporta o esboço selecionado com seus tópicos e, opcionalmente, notas e destaques dos versículos citados."
    ),
    ALL_STUDIES(
        label = "Tudo (Esboços + Notas + Destaques)",
        description = "Pacote colaborativo completo com todos os seus esboços, anotações por versículo e marcações."
    ),
    OUTLINES_ONLY(
        label = "Apenas Esboços",
        description = "Todos os esboços bíblicos com introdução, tópicos, referências e conclusão."
    ),
    NOTES_AND_HIGHLIGHTS(
        label = "Apenas Notas e Destaques",
        description = "Todas as suas anotações exegéticas e marcações temáticas da Bíblia."
    )
}

enum class StudyMergeStrategy(val label: String, val description: String) {
    MERGE_COLLABORATIVE(
        label = "Mesclar colaborativamente (Recomendado)",
        description = "Combina novos tópicos e contribuições nos esboços e notas já existentes sem apagar o que você escreveu."
    ),
    KEEP_AS_COPY(
        label = "Importar como nova cópia",
        description = "Mantém seus estudos atuais intactos e cria uma cópia separada dos itens recebidos para comparar."
    ),
    REPLACE_MATCHING(
        label = "Substituir correspondentes",
        description = "Atualiza seus esboços, notas e destaques que tenham o mesmo título/versículo com a versão recebida."
    )
}

data class PortableOutlineTopic(
    val orderIndex: Int,
    val title: String,
    val bodyRich: String,
    val linkedReferences: String = "",
    val strongRefs: String = "",
    val dayLabel: String = "",
    val ministerName: String = "",
    val scheduledDateLabel: String = ""
)

data class PortableTrayItem(
    val bookId: Int,
    val chapter: Int,
    val verseStart: Int,
    val verseEnd: Int = verseStart,
    val translationId: String = "",
    val translationShortName: String = "",
    val referenceLabel: String,
    val verseText: String,
    val strongCode: String = "",
    val isInserted: Boolean = false
)

data class PortableSeries(
    val key: String = "",
    val title: String,
    val subtitle: String = "",
    val description: String = "",
    val basePassage: String = "",
    val status: String = "ACTIVE", // ACTIVE, COMPLETED, ARCHIVED
    val accentTone: String = "PRIMARY" // PRIMARY, SECONDARY, TERTIARY
)

data class PortableDeliveryLog(
    val churchOrEvent: String,
    val cityOrContext: String = "",
    val dateText: String = "",
    val reflectionNotes: String = "",
    val preachedAt: Long = System.currentTimeMillis()
)

data class PortableOutline(
    val title: String,
    val subtitle: String = "",
    val category: String = "Expositivo",
    val baseReference: String = "",
    val defaultTranslationId: String = "",
    val targetDurationMinutes: Int = 35,
    val seriesKey: String = "",
    val seriesTitle: String = "",
    val seriesOrder: Int = 0,
    val introductionRich: String = "",
    val conclusionRich: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val topics: List<PortableOutlineTopic> = emptyList(),
    val trayItems: List<PortableTrayItem> = emptyList(),
    val deliveryLogs: List<PortableDeliveryLog> = emptyList()
)

data class PortableNote(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val title: String,
    val contentRich: String,
    val folder: String = "",
    val tags: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class PortableHighlight(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val themeId: String,
    val updatedAt: Long = System.currentTimeMillis()
)

data class PortableBookmark(
    val bookId: Int,
    val chapter: Int,
    val verse: Int = 0,
    val label: String = "",
    val folder: String = "",
    val tags: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class PortableScheduleEntry(
    val outlineTitle: String = "",
    val seriesTitle: String = "",
    val plannedTitle: String = "",
    val baseReference: String = "",
    val churchOrEvent: String,
    val cityOrContext: String = "",
    val serviceType: String = "Culto Domingo",
    val scheduledDateMillis: Long,
    val timeLabel: String = "19:00",
    val durationMinutes: Int = 90,
    val notes: String = "",
    val status: String = "SCHEDULED",
    val completedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

data class PortableCompletedReadingDay(
    val id: String,
    val completedAt: Long = System.currentTimeMillis()
)

data class PortableChapterProgress(
    val bookId: Int,
    val chapter: Int,
    val completedAt: Long = System.currentTimeMillis()
)

data class CollaborativeStudyPackage(
    val format: String = FORMAT_ID,
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val packageId: String = UUID.randomUUID().toString(),
    val packageTitle: String,
    val authorName: String,
    val revisionNote: String = "",
    val revisionNumber: Int = 1,
    val contributors: List<String> = emptyList(),
    val exportedAt: Long = System.currentTimeMillis(),
    val series: List<PortableSeries> = emptyList(),
    val outlines: List<PortableOutline> = emptyList(),
    val notes: List<PortableNote> = emptyList(),
    val highlights: List<PortableHighlight> = emptyList(),
    val bookmarks: List<PortableBookmark> = emptyList(),
    val scheduleEntries: List<PortableScheduleEntry> = emptyList(),
    val completedReadingDays: List<PortableCompletedReadingDay> = emptyList(),
    val readChapters: List<PortableChapterProgress> = emptyList()
) {
    val totalItemCount: Int
        get() = series.size + outlines.size + notes.size + highlights.size +
            bookmarks.size + scheduleEntries.size + completedReadingDays.size + readChapters.size

    companion object {
        const val FORMAT_ID = "EMET_STUDY_PACKAGE"
        const val CURRENT_SCHEMA_VERSION = 2
    }
}

data class StudyImportPreview(
    val sourceFileName: String,
    val studyPackage: CollaborativeStudyPackage,
    val seriesCount: Int = 0,
    val matchingOutlinesCount: Int,
    val newOutlinesCount: Int,
    val matchingNotesCount: Int,
    val newNotesCount: Int,
    val matchingHighlightsCount: Int,
    val newHighlightsCount: Int,
    val bookmarksCount: Int = 0,
    val scheduleEntriesCount: Int = 0,
    val readingProgressCount: Int = 0
)

data class StudyImportResult(
    val seriesAdded: Int = 0,
    val outlinesAdded: Int = 0,
    val outlinesMergedOrUpdated: Int = 0,
    val notesAdded: Int = 0,
    val notesMergedOrUpdated: Int = 0,
    val highlightsAdded: Int = 0,
    val highlightsUpdated: Int = 0,
    val bookmarksAdded: Int = 0,
    val scheduleEntriesAdded: Int = 0,
    val readingProgressRestored: Int = 0
) {
    fun formatSummaryPt(): String {
        val parts = mutableListOf<String>()
        if (seriesAdded > 0) parts += "$seriesAdded série(s)"
        if (outlinesAdded > 0) parts += "$outlinesAdded esboço(s) novo(s)"
        if (outlinesMergedOrUpdated > 0) parts += "$outlinesMergedOrUpdated esboço(s) atualizado(s)"
        if (notesAdded > 0) parts += "$notesAdded nota(s) nova(s)"
        if (notesMergedOrUpdated > 0) parts += "$notesMergedOrUpdated nota(s) mesclada(s)"
        if (highlightsAdded > 0) parts += "$highlightsAdded destaque(s) novo(s)"
        if (highlightsUpdated > 0) parts += "$highlightsUpdated destaque(s) atualizado(s)"
        if (bookmarksAdded > 0) parts += "$bookmarksAdded favorito(s)"
        if (scheduleEntriesAdded > 0) parts += "$scheduleEntriesAdded agenda(s) de pregação"
        if (readingProgressRestored > 0) parts += "$readingProgressRestored progresso(s) de leitura"
        return if (parts.isEmpty()) {
            "Nenhum item novo precisou ser alterado."
        } else {
            "Restaurado com sucesso: ${parts.joinToString(", ")}."
        }
    }
}

data class StudyExportRequest(
    val scope: StudyExportScope = StudyExportScope.ALL_STUDIES,
    val singleOutline: OutlineWithTopics? = null
)

object CollaborativeStudyCodec {

    fun buildPackage(
        packageTitle: String,
        authorName: String,
        revisionNote: String,
        outlines: List<OutlineWithTopics>,
        notes: List<VerseNote>,
        highlights: List<VerseHighlight>,
        previousContributors: List<String> = emptyList(),
        revisionNumber: Int = 1,
        seriesList: List<SermonSeries> = emptyList(),
        includeAllSeries: Boolean = false,
        bookmarks: List<VerseBookmark> = emptyList(),
        scheduleEntries: List<PreachingScheduleEntry> = emptyList(),
        readingPlanDays: List<ReadingPlanDay> = emptyList(),
        completedChapters: List<ChapterReadProgress> = emptyList()
    ): CollaborativeStudyPackage {
        val cleanAuthor = authorName.trim().ifBlank { "Estudante Emet" }
        val contributors = (previousContributors + cleanAuthor)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        val seriesById = seriesList.associateBy { it.id }
        val outlineById = outlines.associateBy { it.outline.id }
        val referencedSeriesIds = outlines.mapNotNull { it.outline.seriesId }.toSet() +
            scheduleEntries.mapNotNull { it.seriesId }.toSet()
        val portableSeries = seriesList
            .filter { includeAllSeries || it.id in referencedSeriesIds }
            .map { s ->
                PortableSeries(
                    key = "series_${s.id}",
                    title = s.title,
                    subtitle = s.subtitle,
                    description = s.description,
                    basePassage = s.basePassage,
                    status = s.status,
                    accentTone = s.accentTone
                )
            }

        return CollaborativeStudyPackage(
            packageTitle = packageTitle.trim().ifBlank { "Estudo Bíblico Emet" },
            authorName = cleanAuthor,
            revisionNote = revisionNote.trim(),
            revisionNumber = revisionNumber.coerceAtLeast(1),
            contributors = contributors,
            exportedAt = System.currentTimeMillis(),
            series = portableSeries,
            outlines = outlines.map { item ->
                val linkedSeries = item.outline.seriesId?.let { seriesById[it] }
                PortableOutline(
                    title = item.outline.title,
                    subtitle = item.outline.subtitle,
                    category = item.outline.category,
                    baseReference = item.outline.baseReference,
                    defaultTranslationId = item.outline.defaultTranslationId,
                    targetDurationMinutes = item.outline.targetDurationMinutes,
                    seriesKey = linkedSeries?.let { "series_${it.id}" }.orEmpty(),
                    seriesTitle = linkedSeries?.title.orEmpty(),
                    seriesOrder = item.outline.seriesOrder,
                    introductionRich = item.outline.introductionRich,
                    conclusionRich = item.outline.conclusionRich,
                    createdAt = item.outline.createdAt,
                    updatedAt = item.outline.updatedAt,
                    topics = item.sortedTopics.mapIndexed { idx, t ->
                        PortableOutlineTopic(
                            orderIndex = idx,
                            title = t.title,
                            bodyRich = t.bodyRich,
                            linkedReferences = t.linkedReferences,
                            strongRefs = t.strongRefs,
                            dayLabel = t.dayLabel,
                            ministerName = t.ministerName,
                            scheduledDateLabel = t.scheduledDateLabel
                        )
                    },
                    trayItems = item.sortedTrayItems.map { tr ->
                        PortableTrayItem(
                            bookId = tr.bookId,
                            chapter = tr.chapter,
                            verseStart = tr.verseStart,
                            verseEnd = tr.verseEnd,
                            translationId = tr.translationId,
                            translationShortName = tr.translationShortName,
                            referenceLabel = tr.referenceLabel,
                            verseText = tr.verseText,
                            strongCode = tr.strongCode,
                            isInserted = tr.isInserted
                        )
                    },
                    deliveryLogs = item.sortedDeliveryLogs.map { log ->
                        PortableDeliveryLog(
                            churchOrEvent = log.churchOrEvent,
                            cityOrContext = log.cityOrContext,
                            dateText = log.dateText,
                            reflectionNotes = log.reflectionNotes,
                            preachedAt = log.preachedAt
                        )
                    }
                )
            },
            notes = notes.map { n ->
                PortableNote(
                    bookId = n.bookId,
                    chapter = n.chapter,
                    verse = n.verse,
                    title = n.title,
                    contentRich = n.contentRich,
                    folder = n.folder,
                    tags = n.tags,
                    createdAt = n.createdAt,
                    updatedAt = n.updatedAt
                )
            },
            highlights = highlights.map { h ->
                PortableHighlight(
                    bookId = h.bookId,
                    chapter = h.chapter,
                    verse = h.verse,
                    themeId = h.themeId,
                    updatedAt = h.updatedAt
                )
            },
            bookmarks = bookmarks.map { bm ->
                PortableBookmark(
                    bookId = bm.bookId,
                    chapter = bm.chapter,
                    verse = bm.verse,
                    label = bm.label,
                    folder = bm.folder,
                    tags = bm.tags,
                    createdAt = bm.createdAt
                )
            },
            scheduleEntries = scheduleEntries.map { entry ->
                PortableScheduleEntry(
                    outlineTitle = entry.outlineId?.let { outlineById[it]?.outline?.title }.orEmpty(),
                    seriesTitle = entry.seriesId?.let { seriesById[it]?.title }.orEmpty(),
                    plannedTitle = entry.plannedTitle,
                    baseReference = entry.baseReference,
                    churchOrEvent = entry.churchOrEvent,
                    cityOrContext = entry.cityOrContext,
                    serviceType = entry.serviceType,
                    scheduledDateMillis = entry.scheduledDateMillis,
                    timeLabel = entry.timeLabel,
                    durationMinutes = entry.durationMinutes,
                    notes = entry.notes,
                    status = entry.status,
                    completedAt = entry.completedAt,
                    createdAt = entry.createdAt
                )
            },
            completedReadingDays = readingPlanDays
                .filter { it.isCompleted }
                .map { day ->
                    PortableCompletedReadingDay(
                        id = day.id,
                        completedAt = day.completedAt
                    )
                },
            readChapters = completedChapters.map { ch ->
                PortableChapterProgress(
                    bookId = ch.bookId,
                    chapter = ch.chapter,
                    completedAt = ch.completedAt
                )
            }
        )
    }

    /**
     * Extracts verse coordinates ("bookId:chapter:verse") referenced inside an outline's linkedReferences
     * so single-outline exports can optionally include related notes and highlights.
     */
    fun extractReferencedVerseKeys(outline: OutlineWithTopics): Set<String> {
        val keys = mutableSetOf<String>()
        outline.topics.forEach { topic ->
            topic.linkedReferences
                .split(";", ",", " ")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .forEach { ref ->
                    val parts = ref.split(":")
                    if (parts.size >= 3) {
                        val b = parts[0].toIntOrNull()
                        val c = parts[1].toIntOrNull()
                        val v = parts[2].toIntOrNull()
                        if (b != null && c != null && v != null) {
                            keys.add(makeVerseKey(b, c, v))
                        }
                    }
                }
        }
        return keys
    }

    fun encodeToJson(pkg: CollaborativeStudyPackage): String {
        val root = JSONObject().apply {
            put("format", pkg.format)
            put("schemaVersion", pkg.schemaVersion)
            put("packageId", pkg.packageId)
            put("packageTitle", pkg.packageTitle)
            put("authorName", pkg.authorName)
            put("revisionNote", pkg.revisionNote)
            put("revisionNumber", pkg.revisionNumber)
            put("exportedAt", pkg.exportedAt)

            val contribArr = JSONArray()
            pkg.contributors.forEach { contribArr.put(it) }
            put("contributors", contribArr)

            if (pkg.series.isNotEmpty()) {
                val seriesArr = JSONArray()
                pkg.series.forEach { s ->
                    seriesArr.put(
                        JSONObject().apply {
                            if (s.key.isNotBlank()) put("key", s.key)
                            put("title", s.title)
                            put("subtitle", s.subtitle)
                            put("description", s.description)
                            put("basePassage", s.basePassage)
                            put("status", s.status)
                            put("accentTone", s.accentTone)
                        }
                    )
                }
                put("series", seriesArr)
            }

            val outlinesArr = JSONArray()
            pkg.outlines.forEach { o ->
                val topicsArr = JSONArray()
                o.topics.sortedBy { it.orderIndex }.forEachIndexed { idx, t ->
                    topicsArr.put(
                        JSONObject().apply {
                            put("orderIndex", idx)
                            put("title", t.title)
                            put("bodyRich", t.bodyRich)
                            put("linkedReferences", t.linkedReferences)
                            put("strongRefs", t.strongRefs)
                            if (t.dayLabel.isNotBlank()) put("dayLabel", t.dayLabel)
                            if (t.ministerName.isNotBlank()) put("ministerName", t.ministerName)
                            if (t.scheduledDateLabel.isNotBlank()) put("scheduledDateLabel", t.scheduledDateLabel)
                        }
                    )
                }
                val trayArr = JSONArray()
                o.trayItems.forEach { tr ->
                    trayArr.put(
                        JSONObject().apply {
                            put("bookId", tr.bookId)
                            put("chapter", tr.chapter)
                            put("verseStart", tr.verseStart)
                            put("verseEnd", tr.verseEnd)
                            put("translationId", tr.translationId)
                            put("translationShortName", tr.translationShortName)
                            put("referenceLabel", tr.referenceLabel)
                            put("verseText", tr.verseText)
                            put("strongCode", tr.strongCode)
                            put("isInserted", tr.isInserted)
                        }
                    )
                }
                val logsArr = JSONArray()
                o.deliveryLogs.forEach { log ->
                    logsArr.put(
                        JSONObject().apply {
                            put("churchOrEvent", log.churchOrEvent)
                            put("cityOrContext", log.cityOrContext)
                            put("dateText", log.dateText)
                            put("reflectionNotes", log.reflectionNotes)
                            put("preachedAt", log.preachedAt)
                        }
                    )
                }
                outlinesArr.put(
                    JSONObject().apply {
                        put("title", o.title)
                        put("subtitle", o.subtitle)
                        put("category", o.category)
                        put("baseReference", o.baseReference)
                        put("defaultTranslationId", o.defaultTranslationId)
                        put("targetDurationMinutes", o.targetDurationMinutes)
                        if (o.seriesKey.isNotBlank()) put("seriesKey", o.seriesKey)
                        if (o.seriesTitle.isNotBlank()) put("seriesTitle", o.seriesTitle)
                        if (o.seriesOrder > 0) put("seriesOrder", o.seriesOrder)
                        put("introductionRich", o.introductionRich)
                        put("conclusionRich", o.conclusionRich)
                        put("createdAt", o.createdAt)
                        put("updatedAt", o.updatedAt)
                        put("topics", topicsArr)
                        put("trayItems", trayArr)
                        if (logsArr.length() > 0) put("deliveryLogs", logsArr)
                    }
                )
            }
            put("outlines", outlinesArr)

            val notesArr = JSONArray()
            pkg.notes.forEach { n ->
                notesArr.put(
                    JSONObject().apply {
                        put("bookId", n.bookId)
                        put("chapter", n.chapter)
                        put("verse", n.verse)
                        put("title", n.title)
                        put("contentRich", n.contentRich)
                        if (n.folder.isNotBlank()) put("folder", n.folder)
                        put("tags", n.tags)
                        put("createdAt", n.createdAt)
                        put("updatedAt", n.updatedAt)
                    }
                )
            }
            put("notes", notesArr)

            val highlightsArr = JSONArray()
            pkg.highlights.forEach { h ->
                highlightsArr.put(
                    JSONObject().apply {
                        put("bookId", h.bookId)
                        put("chapter", h.chapter)
                        put("verse", h.verse)
                        put("themeId", h.themeId)
                        put("updatedAt", h.updatedAt)
                    }
                )
            }
            put("highlights", highlightsArr)

            if (pkg.bookmarks.isNotEmpty()) {
                val bmArr = JSONArray()
                pkg.bookmarks.forEach { bm ->
                    bmArr.put(
                        JSONObject().apply {
                            put("bookId", bm.bookId)
                            put("chapter", bm.chapter)
                            put("verse", bm.verse)
                            put("label", bm.label)
                            if (bm.folder.isNotBlank()) put("folder", bm.folder)
                            if (bm.tags.isNotBlank()) put("tags", bm.tags)
                            put("createdAt", bm.createdAt)
                        }
                    )
                }
                put("bookmarks", bmArr)
            }

            if (pkg.scheduleEntries.isNotEmpty()) {
                val schedArr = JSONArray()
                pkg.scheduleEntries.forEach { s ->
                    schedArr.put(
                        JSONObject().apply {
                            if (s.outlineTitle.isNotBlank()) put("outlineTitle", s.outlineTitle)
                            if (s.seriesTitle.isNotBlank()) put("seriesTitle", s.seriesTitle)
                            put("plannedTitle", s.plannedTitle)
                            put("baseReference", s.baseReference)
                            put("churchOrEvent", s.churchOrEvent)
                            put("cityOrContext", s.cityOrContext)
                            put("serviceType", s.serviceType)
                            put("scheduledDateMillis", s.scheduledDateMillis)
                            put("timeLabel", s.timeLabel)
                            put("durationMinutes", s.durationMinutes)
                            put("notes", s.notes)
                            put("status", s.status)
                            put("completedAt", s.completedAt)
                            put("createdAt", s.createdAt)
                        }
                    )
                }
                put("scheduleEntries", schedArr)
            }

            if (pkg.completedReadingDays.isNotEmpty()) {
                val daysArr = JSONArray()
                pkg.completedReadingDays.forEach { d ->
                    daysArr.put(
                        JSONObject().apply {
                            put("id", d.id)
                            put("completedAt", d.completedAt)
                        }
                    )
                }
                put("completedReadingDays", daysArr)
            }

            if (pkg.readChapters.isNotEmpty()) {
                val chapArr = JSONArray()
                pkg.readChapters.forEach { c ->
                    chapArr.put(
                        JSONObject().apply {
                            put("bookId", c.bookId)
                            put("chapter", c.chapter)
                            put("completedAt", c.completedAt)
                        }
                    )
                }
                put("readChapters", chapArr)
            }
        }
        return root.toString(2)
    }

    fun decodeFromJson(rawJson: String): Result<CollaborativeStudyPackage> = runCatching {
        val cleaned = rawJson.trim().removePrefix("\uFEFF")
        require(cleaned.startsWith("{")) { "O arquivo selecionado não é um pacote de estudo Emet válido." }
        val root = JSONObject(cleaned)
        val format = root.optString("format", "")
        require(format == CollaborativeStudyPackage.FORMAT_ID) {
            "Formato não reconhecido. Selecione um arquivo PDF colaborativo exportado pelo aplicativo Emet."
        }

        val contributors = mutableListOf<String>()
        val contribArr = root.optJSONArray("contributors")
        if (contribArr != null) {
            for (i in 0 until contribArr.length()) {
                val c = contribArr.optString(i).trim()
                if (c.isNotBlank()) contributors.add(c)
            }
        }

        val seriesList = mutableListOf<PortableSeries>()
        val seriesArr = root.optJSONArray("series")
        if (seriesArr != null) {
            for (i in 0 until seriesArr.length()) {
                val sObj = seriesArr.optJSONObject(i) ?: continue
                val sTitle = sObj.optString("title", "").trim()
                if (sTitle.isBlank()) continue
                val rawStatus = sObj.optString("status", "ACTIVE").trim().uppercase(Locale.ROOT)
                val validStatus = if (rawStatus in setOf("ACTIVE", "COMPLETED", "ARCHIVED")) rawStatus else "ACTIVE"
                val rawTone = sObj.optString("accentTone", "PRIMARY").trim().uppercase(Locale.ROOT)
                val validTone = if (rawTone in setOf("PRIMARY", "SECONDARY", "TERTIARY")) rawTone else "PRIMARY"
                seriesList.add(
                    PortableSeries(
                        key = sObj.optString("key", "").trim(),
                        title = sTitle,
                        subtitle = sObj.optString("subtitle", ""),
                        description = sObj.optString("description", ""),
                        basePassage = sObj.optString("basePassage", ""),
                        status = validStatus,
                        accentTone = validTone
                    )
                )
            }
        }

        val outlines = mutableListOf<PortableOutline>()
        val outlinesArr = root.optJSONArray("outlines")
        if (outlinesArr != null) {
            for (i in 0 until outlinesArr.length()) {
                val obj = outlinesArr.optJSONObject(i) ?: continue
                val topics = mutableListOf<PortableOutlineTopic>()
                val topicsArr = obj.optJSONArray("topics")
                if (topicsArr != null) {
                    for (j in 0 until topicsArr.length()) {
                        val tObj = topicsArr.optJSONObject(j) ?: continue
                        topics.add(
                            PortableOutlineTopic(
                                orderIndex = tObj.optInt("orderIndex", j),
                                title = tObj.optString("title", ""),
                                bodyRich = tObj.optString("bodyRich", ""),
                                linkedReferences = tObj.optString("linkedReferences", ""),
                                strongRefs = tObj.optString("strongRefs", ""),
                                dayLabel = tObj.optString("dayLabel", ""),
                                ministerName = tObj.optString("ministerName", ""),
                                scheduledDateLabel = tObj.optString("scheduledDateLabel", "")
                            )
                        )
                    }
                }
                val trayItems = mutableListOf<PortableTrayItem>()
                val trayArr = obj.optJSONArray("trayItems")
                if (trayArr != null) {
                    for (j in 0 until trayArr.length()) {
                        val trObj = trayArr.optJSONObject(j) ?: continue
                        val bId = trObj.optInt("bookId", 0)
                        val ch = trObj.optInt("chapter", 0)
                        val vStart = trObj.optInt("verseStart", 0)
                        if (bId in 1..66 && ch > 0 && vStart > 0) {
                            trayItems.add(
                                PortableTrayItem(
                                    bookId = bId,
                                    chapter = ch,
                                    verseStart = vStart,
                                    verseEnd = trObj.optInt("verseEnd", vStart),
                                    translationId = trObj.optString("translationId", ""),
                                    translationShortName = trObj.optString("translationShortName", ""),
                                    referenceLabel = trObj.optString("referenceLabel", ""),
                                    verseText = trObj.optString("verseText", ""),
                                    strongCode = trObj.optString("strongCode", ""),
                                    isInserted = trObj.optBoolean("isInserted", false)
                                )
                            )
                        }
                    }
                }
                val deliveryLogs = mutableListOf<PortableDeliveryLog>()
                val logsArr = obj.optJSONArray("deliveryLogs")
                if (logsArr != null) {
                    for (j in 0 until logsArr.length()) {
                        val lObj = logsArr.optJSONObject(j) ?: continue
                        val church = lObj.optString("churchOrEvent", "").trim()
                        if (church.isNotBlank()) {
                            deliveryLogs.add(
                                PortableDeliveryLog(
                                    churchOrEvent = church,
                                    cityOrContext = lObj.optString("cityOrContext", ""),
                                    dateText = lObj.optString("dateText", ""),
                                    reflectionNotes = lObj.optString("reflectionNotes", ""),
                                    preachedAt = lObj.optLong("preachedAt", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                }
                outlines.add(
                    PortableOutline(
                        title = obj.optString("title", ""),
                        subtitle = obj.optString("subtitle", ""),
                        category = obj.optString("category", ""),
                        baseReference = obj.optString("baseReference", ""),
                        defaultTranslationId = obj.optString("defaultTranslationId", ""),
                        targetDurationMinutes = obj.optInt("targetDurationMinutes", 35).coerceIn(5, 180),
                        seriesKey = obj.optString("seriesKey", "").trim(),
                        seriesTitle = obj.optString("seriesTitle", "").trim(),
                        seriesOrder = obj.optInt("seriesOrder", 0).coerceAtLeast(0),
                        introductionRich = obj.optString("introductionRich", ""),
                        conclusionRich = obj.optString("conclusionRich", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                        topics = topics.sortedBy { it.orderIndex },
                        trayItems = trayItems,
                        deliveryLogs = deliveryLogs
                    )
                )
            }
        }

        val notes = mutableListOf<PortableNote>()
        val notesArr = root.optJSONArray("notes")
        if (notesArr != null) {
            for (i in 0 until notesArr.length()) {
                val obj = notesArr.optJSONObject(i) ?: continue
                val bookId = obj.optInt("bookId", 0)
                val chapter = obj.optInt("chapter", 0)
                val verse = obj.optInt("verse", 0)
                if (bookId in 1..66 && chapter > 0 && verse > 0) {
                    notes.add(
                        PortableNote(
                            bookId = bookId,
                            chapter = chapter,
                            verse = verse,
                            title = obj.optString("title", ""),
                            contentRich = obj.optString("contentRich", ""),
                            folder = obj.optString("folder", ""),
                            tags = obj.optString("tags", ""),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }

        val highlights = mutableListOf<PortableHighlight>()
        val hlArr = root.optJSONArray("highlights")
        if (hlArr != null) {
            for (i in 0 until hlArr.length()) {
                val obj = hlArr.optJSONObject(i) ?: continue
                val bookId = obj.optInt("bookId", 0)
                val chapter = obj.optInt("chapter", 0)
                val verse = obj.optInt("verse", 0)
                val themeId = obj.optString("themeId", "")
                if (bookId in 1..66 && chapter > 0 && verse > 0 && themeId.isNotBlank()) {
                    highlights.add(
                        PortableHighlight(
                            bookId = bookId,
                            chapter = chapter,
                            verse = verse,
                            themeId = themeId,
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }

        val bookmarks = mutableListOf<PortableBookmark>()
        val bmArr = root.optJSONArray("bookmarks")
        if (bmArr != null) {
            for (i in 0 until bmArr.length()) {
                val obj = bmArr.optJSONObject(i) ?: continue
                val bookId = obj.optInt("bookId", 0)
                val chapter = obj.optInt("chapter", 0)
                if (bookId in 1..66 && chapter > 0) {
                    bookmarks.add(
                        PortableBookmark(
                            bookId = bookId,
                            chapter = chapter,
                            verse = obj.optInt("verse", 0).coerceAtLeast(0),
                            label = obj.optString("label", ""),
                            folder = obj.optString("folder", ""),
                            tags = obj.optString("tags", ""),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }

        val scheduleEntries = mutableListOf<PortableScheduleEntry>()
        val schedArr = root.optJSONArray("scheduleEntries")
        if (schedArr != null) {
            for (i in 0 until schedArr.length()) {
                val obj = schedArr.optJSONObject(i) ?: continue
                val church = obj.optString("churchOrEvent", "").trim()
                val scheduledDate = obj.optLong("scheduledDateMillis", 0L)
                if (church.isNotBlank() && scheduledDate > 0L) {
                    scheduleEntries.add(
                        PortableScheduleEntry(
                            outlineTitle = obj.optString("outlineTitle", ""),
                            seriesTitle = obj.optString("seriesTitle", ""),
                            plannedTitle = obj.optString("plannedTitle", ""),
                            baseReference = obj.optString("baseReference", ""),
                            churchOrEvent = church,
                            cityOrContext = obj.optString("cityOrContext", ""),
                            serviceType = obj.optString("serviceType", "Culto Domingo"),
                            scheduledDateMillis = scheduledDate,
                            timeLabel = obj.optString("timeLabel", "19:00"),
                            durationMinutes = obj.optInt("durationMinutes", 90).coerceIn(15, 360),
                            notes = obj.optString("notes", ""),
                            status = obj.optString("status", "SCHEDULED"),
                            completedAt = obj.optLong("completedAt", 0L),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }

        val completedReadingDays = mutableListOf<PortableCompletedReadingDay>()
        val daysArr = root.optJSONArray("completedReadingDays")
        if (daysArr != null) {
            for (i in 0 until daysArr.length()) {
                val obj = daysArr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                if (id.isNotBlank()) {
                    completedReadingDays.add(
                        PortableCompletedReadingDay(
                            id = id,
                            completedAt = obj.optLong("completedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }

        val readChapters = mutableListOf<PortableChapterProgress>()
        val chapArr = root.optJSONArray("readChapters")
        if (chapArr != null) {
            for (i in 0 until chapArr.length()) {
                val obj = chapArr.optJSONObject(i) ?: continue
                val bookId = obj.optInt("bookId", 0)
                val chapter = obj.optInt("chapter", 0)
                if (bookId in 1..66 && chapter > 0) {
                    readChapters.add(
                        PortableChapterProgress(
                            bookId = bookId,
                            chapter = chapter,
                            completedAt = obj.optLong("completedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }

        val author = root.optString("authorName", "Colaborador").ifBlank { "Colaborador" }
        val resolvedContributors = if (contributors.isEmpty()) listOf(author) else contributors

        val pkg = CollaborativeStudyPackage(
            format = format,
            schemaVersion = root.optInt("schemaVersion", 1),
            packageId = root.optString("packageId", UUID.randomUUID().toString()),
            packageTitle = root.optString("packageTitle", "Estudo Compartilhado").ifBlank { "Estudo Compartilhado" },
            authorName = author,
            revisionNote = root.optString("revisionNote", ""),
            revisionNumber = root.optInt("revisionNumber", 1).coerceAtLeast(1),
            contributors = resolvedContributors,
            exportedAt = root.optLong("exportedAt", System.currentTimeMillis()),
            series = seriesList,
            outlines = outlines,
            notes = notes,
            highlights = highlights,
            bookmarks = bookmarks,
            scheduleEntries = scheduleEntries,
            completedReadingDays = completedReadingDays,
            readChapters = readChapters
        )
        require(pkg.totalItemCount > 0) { "O arquivo selecionado não contém esboços, notas, destaques ou registros de backup." }
        pkg
    }

    fun analyzeAgainstLocal(
        sourceFileName: String,
        pkg: CollaborativeStudyPackage,
        localOutlines: List<OutlineWithTopics>,
        localNotes: List<VerseNote>,
        localHighlights: List<VerseHighlight>
    ): StudyImportPreview {
        val localOutlineKeys = localOutlines.map { normalizeKey(it.outline.title) }.toSet()
        val localNoteKeys = localNotes.map { "${it.bookId}:${it.chapter}:${it.verse}:${normalizeKey(it.title)}" }.toSet()
        val localHighlightKeys = localHighlights.map { it.verseKey }.toSet()

        val matchingOutlines = pkg.outlines.count { normalizeKey(it.title) in localOutlineKeys }
        val matchingNotes = pkg.notes.count { "${it.bookId}:${it.chapter}:${it.verse}:${normalizeKey(it.title)}" in localNoteKeys }
        val matchingHighlights = pkg.highlights.count { makeVerseKey(it.bookId, it.chapter, it.verse) in localHighlightKeys }
        val detectedSeriesCount = buildSet {
            pkg.series.forEach { if (it.title.isNotBlank()) add(normalizeKey(it.title)) }
            pkg.outlines.forEach { if (it.seriesTitle.isNotBlank()) add(normalizeKey(it.seriesTitle)) }
        }.size

        return StudyImportPreview(
            sourceFileName = sourceFileName,
            studyPackage = pkg,
            seriesCount = detectedSeriesCount,
            matchingOutlinesCount = matchingOutlines,
            newOutlinesCount = pkg.outlines.size - matchingOutlines,
            matchingNotesCount = matchingNotes,
            newNotesCount = pkg.notes.size - matchingNotes,
            matchingHighlightsCount = matchingHighlights,
            newHighlightsCount = pkg.highlights.size - matchingHighlights,
            bookmarksCount = pkg.bookmarks.size,
            scheduleEntriesCount = pkg.scheduleEntries.size,
            readingProgressCount = pkg.completedReadingDays.size + pkg.readChapters.size
        )
    }

    fun normalizeKey(raw: String): String = raw
        .trim()
        .lowercase(Locale.ROOT)
        .replace(Regex("\\s+"), " ")

    private const val PDF_JSON_START_MARKER = "%%EMET_JSON_START%%"
    private const val PDF_JSON_END_MARKER = "%%EMET_JSON_END%%"
    private const val PDF_PAGE_WIDTH = 595
    private const val PDF_PAGE_HEIGHT = 842
    private const val MAX_VISUAL_JSON_PAGES = 40

    fun suggestSafeFileName(packageTitle: String): String {
        val slug = packageTitle
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "estudo_emet" }
        return "${slug}_emet_estudo.pdf"
    }

    fun suggestVaultBackupFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(nowMillis))
        return "emet_backup_completo_$stamp.json"
    }

    /**
     * Generates a valid A4 PDF where:
     * - Page 1 contains clear Portuguese instructions on what the package is and how to import/collaborate in Emet;
     * - Remaining pages display the full JSON content in readable monospace;
     * - The exact UTF-8 JSON is also embedded via a standards-compliant PDF incremental update so Emet
     *   can read the study back losslessly when the user opens or imports the PDF.
     */
    fun encodeToPdfBytes(pkg: CollaborativeStudyPackage): ByteArray {
        val jsonText = encodeToJson(pkg)
        val marginX = 40f
        val contentWidth = PDF_PAGE_WIDTH - (marginX * 2)

        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 7.4f
            typeface = Typeface.MONOSPACE
        }

        val wrappedJsonLines = wrapMonospaceJson(jsonText, monoPaint, contentWidth)
        val linesPerJsonPage = 70
        val totalJsonChunks = ((wrappedJsonLines.size + linesPerJsonPage - 1) / linesPerJsonPage).coerceAtLeast(1)
        val renderedJsonPages = totalJsonChunks.coerceAtMost(MAX_VISUAL_JSON_PAGES)
        val isVisuallyTruncated = totalJsonChunks > MAX_VISUAL_JSON_PAGES
        val totalPages = 1 + renderedJsonPages

        val doc = PdfDocument()
        try {
            // Page 1: Instructions & Package Summary
            val coverInfo = PdfDocument.PageInfo.Builder(PDF_PAGE_WIDTH, PDF_PAGE_HEIGHT, 1).create()
            val coverPage = doc.startPage(coverInfo)
            drawInstructionsCoverPage(coverPage.canvas, pkg, totalPages)
            doc.finishPage(coverPage)

            // Pages 2..N: Structured JSON payload
            val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F1F5F9")
            }
            val headerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 0.8f
            }
            val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                textSize = 8.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val pageCounterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 8.5f
                typeface = Typeface.SANS_SERIF
                textAlign = Paint.Align.RIGHT
            }
            val noticePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#92400E")
                textSize = 8.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            for (chunkIndex in 0 until renderedJsonPages) {
                val pageNumber = chunkIndex + 2
                val info = PdfDocument.PageInfo.Builder(PDF_PAGE_WIDTH, PDF_PAGE_HEIGHT, pageNumber).create()
                val page = doc.startPage(info)
                val canvas = page.canvas

                // Top header bar
                canvas.drawRect(0f, 0f, PDF_PAGE_WIDTH.toFloat(), 40f, headerBgPaint)
                canvas.drawLine(0f, 40f, PDF_PAGE_WIDTH.toFloat(), 40f, headerBorderPaint)
                canvas.drawText(
                    "CONTEÚDO JSON DO ESTUDO · LEITURA AUTOMÁTICA PELO EMET",
                    marginX,
                    25f,
                    headerTextPaint
                )
                canvas.drawText(
                    "Página $pageNumber de $totalPages",
                    PDF_PAGE_WIDTH - marginX,
                    25f,
                    pageCounterPaint
                )

                val startLine = chunkIndex * linesPerJsonPage
                val endLine = (startLine + linesPerJsonPage).coerceAtMost(wrappedJsonLines.size)
                var y = 60f
                val lineHeight = 10.6f
                for (i in startLine until endLine) {
                    canvas.drawText(wrappedJsonLines[i], marginX, y, monoPaint)
                    y += lineHeight
                }

                if (isVisuallyTruncated && chunkIndex == renderedJsonPages - 1) {
                    canvas.drawText(
                        "Nota: visualização limitada a $MAX_VISUAL_JSON_PAGES páginas; o JSON completo está incorporado integralmente neste PDF.",
                        marginX,
                        PDF_PAGE_HEIGHT - 22f,
                        noticePaint
                    )
                }

                doc.finishPage(page)
            }

            val baseOut = ByteArrayOutputStream()
            doc.writeTo(baseOut)
            val basePdfBytes = baseOut.toByteArray()
            return appendEmbeddedJsonPayload(basePdfBytes, jsonText)
        } finally {
            doc.close()
        }
    }

    private fun drawInstructionsCoverPage(
        canvas: Canvas,
        pkg: CollaborativeStudyPackage,
        totalPages: Int
    ) {
        val marginX = 40f
        val contentWidth = PDF_PAGE_WIDTH - (marginX * 2)

        // Editorial dark header banner
        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }
        val goldAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D4A43A") }
        canvas.drawRect(0f, 0f, PDF_PAGE_WIDTH.toFloat(), 118f, headerBg)
        canvas.drawRect(0f, 114f, PDF_PAGE_WIDTH.toFloat(), 118f, goldAccent)

        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EAB308")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 21f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 11f
            typeface = Typeface.SANS_SERIF
        }

        canvas.drawText("EMET · ESTUDO BÍBLICO COLABORATIVO", marginX, 34f, eyebrowPaint)
        canvas.drawText("Pacote de Estudos em PDF", marginX, 64f, titlePaint)
        val wrappedPkgTitle = wrapParagraph(pkg.packageTitle, subtitlePaint, contentWidth).take(2)
        var headerY = 85f
        wrappedPkgTitle.forEach { line ->
            canvas.drawText(line, marginX, headerY, subtitlePaint)
            headerY += 15f
        }

        // Metadata summary box
        var y = 140f
        val dateStr = SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale("pt", "BR"))
            .format(Date(pkg.exportedAt))
        val contributorsText = pkg.contributors.ifEmpty { listOf(pkg.authorName) }.joinToString(", ")

        val metaLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val metaValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10f
            typeface = Typeface.SANS_SERIF
        }
        val noteWrapped = if (pkg.revisionNote.isNotBlank()) {
            wrapParagraph("Nota da revisão: \"${pkg.revisionNote}\"", metaValuePaint, contentWidth - 28f).take(3)
        } else {
            emptyList()
        }
        val contributorsWrapped = wrapParagraph("Colaboradores: $contributorsText", metaValuePaint, contentWidth - 28f).take(2)

        val cardHeight = 84f + (contributorsWrapped.size * 14f) + (noteWrapped.size * 14f)
        val cardRect = RectF(marginX, y, PDF_PAGE_WIDTH - marginX, y + cardHeight)
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(cardRect, 10f, 10f, cardFill)
        canvas.drawRoundRect(cardRect, 10f, 10f, cardStroke)

        var cardY = y + 22f
        canvas.drawText("RESUMO DO PACOTE", marginX + 14f, cardY, metaLabelPaint)
        cardY += 18f
        canvas.drawText("Enviado por: ${pkg.authorName}   ·   Revisão: v${pkg.revisionNumber}   ·   Data: $dateStr", marginX + 14f, cardY, metaValuePaint)
        cardY += 17f
        canvas.drawText(
            "Conteúdo incluído: ${pkg.outlines.size} esboço(s)   ·   ${pkg.notes.size} nota(s)   ·   ${pkg.highlights.size} destaque(s)",
            marginX + 14f,
            cardY,
            metaValuePaint
        )
        cardY += 17f
        contributorsWrapped.forEach { line ->
            canvas.drawText(line, marginX + 14f, cardY, metaValuePaint)
            cardY += 14f
        }
        noteWrapped.forEach { line ->
            canvas.drawText(line, marginX + 14f, cardY, metaValuePaint)
            cardY += 14f
        }

        y += cardHeight + 26f

        val sectionHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10.5f
            typeface = Typeface.SANS_SERIF
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        // Section 1: O que é este arquivo
        canvas.drawText("O que é este arquivo?", marginX, y, sectionHeadingPaint)
        y += 18f
        val introParagraph = "Este documento PDF foi gerado pelo aplicativo Emet para facilitar o compartilhamento e o aprimoramento colaborativo de estudos bíblicos — inclusive pelo WhatsApp. Ele reúne esboços, referências bíblicas, léxicos Strong, notas e destaques em formato estruturado (JSON) a partir da página 2, prontos para serem lidos automaticamente pelo aplicativo."
        wrapParagraph(introParagraph, bodyPaint, contentWidth).forEach { line ->
            canvas.drawText(line, marginX, y, bodyPaint)
            y += 15f
        }

        y += 16f

        // Section 2: Como proceder
        canvas.drawText("Como importar e colaborar no Emet", marginX, y, sectionHeadingPaint)
        y += 22f

        val steps = listOf(
            "Abra direto pelo WhatsApp ou gerenciador de arquivos" to
                "Toque neste arquivo PDF e selecione \"Abrir com Emet\". Caso prefira, salve o PDF no aparelho antes de importar.",
            "Ou importe manualmente dentro do aplicativo" to
                "No Emet, acesse a aba Esboços (ou o menu de estudos), toque em \"Importar Estudo\" e escolha este arquivo PDF.",
            "Escolha como combinar o conteúdo" to
                "Selecione \"Mesclar colaborativamente\" para unir os novos tópicos e observações sem apagar o que você já escreveu, ou importe como nova cópia para comparar.",
            "Aprimore o estudo e envie uma nova versão" to
                "Depois de revisar ou acrescentar contribuições, exporte novamente em PDF pelo Emet e encaminhe de volta para continuar o estudo em equipe."
        )

        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }
        val circleNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FACC15")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        steps.forEachIndexed { index, (stepTitle, stepDesc) ->
            val circleRadius = 11f
            val cx = marginX + circleRadius
            val cy = y - 3f
            canvas.drawCircle(cx, cy, circleRadius, circlePaint)
            canvas.drawText("${index + 1}", cx, cy + 3.8f, circleNumPaint)

            val textStartX = marginX + 32f
            val stepTextWidth = contentWidth - 32f
            canvas.drawText(stepTitle, textStartX, y, bodyBoldPaint)
            y += 15f
            wrapParagraph(stepDesc, bodyPaint, stepTextWidth).forEach { line ->
                canvas.drawText(line, textStartX, y, bodyPaint)
                y += 14.5f
            }
            y += 12f
        }

        // Bottom callout explaining the JSON pages
        val calloutTop = (y + 6f).coerceAtMost(PDF_PAGE_HEIGHT - 122f)
        val calloutRect = RectF(marginX, calloutTop, PDF_PAGE_WIDTH - marginX, calloutTop + 72f)
        val calloutFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEFCE8") }
        val calloutStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D4A43A")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(calloutRect, 8f, 8f, calloutFill)
        canvas.drawRoundRect(calloutRect, 8f, 8f, calloutStroke)

        val calloutTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#854D0E")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val calloutBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#713F12")
            textSize = 9.5f
            typeface = Typeface.SANS_SERIF
        }

        canvas.drawText("Sobre as páginas seguintes (JSON)", marginX + 12f, calloutTop + 19f, calloutTitlePaint)
        val calloutText = "A partir da página 2 está o conteúdo completo em formato JSON que o Emet lê para importar o estudo sem perda de dados. Mesmo que pareça técnico ou extenso ao abrir no leitor de PDF, basta enviá-lo normalmente pelo WhatsApp e abrir no Emet."
        var calloutY = calloutTop + 34f
        wrapParagraph(calloutText, calloutBodyPaint, contentWidth - 24f).take(3).forEach { line ->
            canvas.drawText(line, marginX + 12f, calloutY, calloutBodyPaint)
            calloutY += 13f
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
            typeface = Typeface.SANS_SERIF
        }
        val footerRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
            typeface = Typeface.SANS_SERIF
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Gerado pelo aplicativo Emet · Arquivo compatível com importação automática", marginX, PDF_PAGE_HEIGHT - 24f, footerPaint)
        canvas.drawText("Página 1 de $totalPages", PDF_PAGE_WIDTH - marginX, PDF_PAGE_HEIGHT - 24f, footerRightPaint)
    }

    private fun wrapParagraph(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        text.split('\n').forEach { paragraph ->
            val words = paragraph.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) {
                result.add("")
                return@forEach
            }
            var current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = StringBuilder(candidate)
                } else {
                    if (current.isNotEmpty()) result.add(current.toString())
                    if (paint.measureText(word) <= maxWidth) {
                        current = StringBuilder(word)
                    } else {
                        var rem = word
                        while (rem.isNotEmpty()) {
                            val count = paint.breakText(rem, true, maxWidth, null).coerceAtLeast(1)
                            result.add(rem.substring(0, count))
                            rem = rem.substring(count)
                        }
                        current = StringBuilder()
                    }
                }
            }
            if (current.isNotEmpty()) result.add(current.toString())
        }
        return result
    }

    private fun wrapMonospaceJson(jsonText: String, paint: Paint, maxWidth: Float): List<String> {
        val lines = mutableListOf<String>()
        jsonText.split('\n').forEach { rawLine ->
            val cleanLine = rawLine.trimEnd('\r')
            if (cleanLine.isEmpty()) {
                lines.add("")
            } else if (paint.measureText(cleanLine) <= maxWidth) {
                lines.add(cleanLine)
            } else {
                var remaining = cleanLine
                while (remaining.isNotEmpty()) {
                    val count = paint.breakText(remaining, true, maxWidth, null).coerceAtLeast(1)
                    lines.add(remaining.substring(0, count))
                    remaining = remaining.substring(count)
                }
            }
        }
        return lines
    }

    /**
     * Appends an ISO 32000-1 compliant PDF incremental update containing an EmbeddedFile indirect
     * object with the exact UTF-8 JSON wrapped by markers. Keeps all original xref offsets intact
     * so every standard PDF viewer (WhatsApp, Drive, Chrome, Adobe, Android PdfRenderer) opens it cleanly.
     */
    internal fun appendEmbeddedJsonPayload(basePdfBytes: ByteArray, jsonText: String): ByteArray {
        val tailStart = (basePdfBytes.size - 4096).coerceAtLeast(0)
        val tail = String(basePdfBytes, tailStart, basePdfBytes.size - tailStart, Charsets.ISO_8859_1)

        val trailerPos = tail.lastIndexOf("trailer")
        val trailerSection = if (trailerPos >= 0) tail.substring(trailerPos) else tail

        val startXrefMatch = Regex("startxref\\s+(\\d+)").findAll(trailerSection).lastOrNull()
        val sizeMatch = Regex("/Size\\s+(\\d+)").find(trailerSection)
        val rootMatch = Regex("/Root\\s+(\\d+\\s+\\d+\\s+R)").find(trailerSection)

        val prevStartXref = startXrefMatch?.groupValues?.get(1)?.toLongOrNull()
        val prevSize = sizeMatch?.groupValues?.get(1)?.toIntOrNull()
        val rootRef = rootMatch?.groupValues?.get(1)

        val payloadBytes = "$PDF_JSON_START_MARKER\n$jsonText\n$PDF_JSON_END_MARKER".toByteArray(Charsets.UTF_8)

        val out = ByteArrayOutputStream(basePdfBytes.size + payloadBytes.size + 512)
        out.write(basePdfBytes)
        if (basePdfBytes.isEmpty() || basePdfBytes.last() != '\n'.code.toByte()) {
            out.write('\n'.code)
        }

        if (trailerPos >= 0 && prevStartXref != null && prevSize != null && rootRef != null) {
            val objOffset = out.size()
            val objHeader = "$prevSize 0 obj\n<< /Type /EmbeddedFile /Subtype /application#2Fjson /Length ${payloadBytes.size} >>\nstream\n"
            out.write(objHeader.toByteArray(Charsets.ISO_8859_1))
            out.write(payloadBytes)
            out.write("\nendstream\nendobj\n".toByteArray(Charsets.ISO_8859_1))

            val newXrefOffset = out.size()
            val xrefBlock = buildString {
                append("xref\n")
                append("0 1\n")
                append("0000000000 65535 f \n")
                append("$prevSize 1\n")
                append(String.format(Locale.US, "%010d 00000 n \n", objOffset))
                append("trailer\n")
                append("<< /Size ${prevSize + 1} /Root $rootRef /Prev $prevStartXref >>\n")
                append("startxref\n")
                append("$newXrefOffset\n")
                append("%%EOF\n")
            }
            out.write(xrefBlock.toByteArray(Charsets.ISO_8859_1))
        } else {
            // Fallback if a non-standard PDF writer omits classic trailer syntax
            out.write("\n% ".toByteArray(Charsets.ISO_8859_1))
            out.write(payloadBytes)
            out.write("\n%%EOF\n".toByteArray(Charsets.ISO_8859_1))
        }

        return out.toByteArray()
    }

    internal fun extractJsonFromBytes(bytes: ByteArray): String? {
        val startMarker = PDF_JSON_START_MARKER.toByteArray(Charsets.UTF_8)
        val endMarker = PDF_JSON_END_MARKER.toByteArray(Charsets.UTF_8)

        val startIdx = indexOfBytes(bytes, startMarker, 0)
        if (startIdx >= 0) {
            val contentStart = startIdx + startMarker.size
            val endIdx = indexOfBytes(bytes, endMarker, contentStart)
            if (endIdx > contentStart) {
                return String(bytes, contentStart, endIdx - contentStart, Charsets.UTF_8).trim()
            }
        }

        // Backwards compatibility + external AI exports: allow importing plain .json / .emet.json / fenced markdown JSON
        val asText = String(bytes, Charsets.UTF_8).trim().removePrefix("\uFEFF")
        val unwrapped = stripOptionalJsonCodeFence(asText)
        if (unwrapped.startsWith("{")) {
            return unwrapped
        }
        return null
    }

    internal fun stripOptionalJsonCodeFence(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        if (firstNewline < 0) return trimmed
        val body = trimmed.substring(firstNewline + 1)
        val closingFence = body.lastIndexOf("```")
        return if (closingFence >= 0) body.substring(0, closingFence).trim() else body.trim()
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray, fromIndex: Int): Int {
        if (needle.isEmpty() || haystack.size < needle.size) return -1
        val limit = haystack.size - needle.size
        var i = fromIndex.coerceAtLeast(0)
        while (i <= limit) {
            var matched = true
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) {
                    matched = false
                    break
                }
            }
            if (matched) return i
            i++
        }
        return -1
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "estudo_emet.pdf" }
            ?: "estudo_emet.pdf"
    }

    suspend fun writeToUri(
        context: Context,
        uri: Uri,
        pkg: CollaborativeStudyPackage
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val pdfBytes = encodeToPdfBytes(pkg)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(pdfBytes)
                out.flush()
            } ?: error("Não foi possível abrir o destino do arquivo PDF.")
        }
    }

    suspend fun writeJsonBackupToUri(
        context: Context,
        uri: Uri,
        pkg: CollaborativeStudyPackage
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val jsonBytes = encodeToJson(pkg).toByteArray(Charsets.UTF_8)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(jsonBytes)
                out.flush()
            } ?: error("Não foi possível abrir o destino do arquivo de backup JSON.")
        }
    }

    private const val MAX_STUDY_FILE_BYTES = 16 * 1024 * 1024 // 16 MB safety ceiling

    private fun readBoundedBytes(context: Context, uri: Uri): ByteArray {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) {
                        val size = cursor.getLong(idx)
                        if (size > MAX_STUDY_FILE_BYTES) {
                            error("O arquivo selecionado excede o limite de segurança de 16 MB.")
                        }
                    }
                }
            }
        }.onFailure { err ->
            if (err.message?.contains("16 MB") == true) throw err
        }

        val input = context.contentResolver.openInputStream(uri)
            ?: error("Não foi possível ler o arquivo selecionado.")
        input.use { stream ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var total = 0
            while (true) {
                val read = stream.read(chunk)
                if (read < 0) break
                total += read
                if (total > MAX_STUDY_FILE_BYTES) {
                    error("O arquivo selecionado excede o limite de segurança de 16 MB.")
                }
                buffer.write(chunk, 0, read)
            }
            return buffer.toByteArray()
        }
    }

    suspend fun readFromUri(
        context: Context,
        uri: Uri
    ): Result<Pair<String, CollaborativeStudyPackage>> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = readBoundedBytes(context, uri)
            val fileName = resolveDisplayName(context, uri)
            val extractedJson = extractJsonFromBytes(bytes)
                ?: error("Este arquivo não contém um backup JSON ou estudo colaborativo do Emet.")
            val parsed = decodeFromJson(extractedJson).getOrThrow()
            fileName to parsed
        }
    }

    suspend fun createShareableFileUri(
        context: Context,
        pkg: CollaborativeStudyPackage
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, suggestSafeFileName(pkg.packageTitle))
            file.writeBytes(encodeToPdfBytes(pkg))
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }
    }

    /**
     * Pure collaborative merge logic for combining an incoming outline into a local outline
     * without losing any work from either author.
     */
    fun mergeOutlineCollaboratively(
        existing: OutlineWithTopics,
        incoming: PortableOutline,
        authorName: String
    ): Pair<SermonOutline, List<OutlineTopic>> {
        val cleanAuthor = authorName.trim().ifBlank { "Colaborador" }

        fun mergeRichSection(localText: String, incomingText: String): String {
            val l = localText.trim()
            val inc = incomingText.trim()
            if (inc.isBlank()) return l
            if (l.isBlank()) return inc
            if (normalizeKey(l) == normalizeKey(inc)) return l
            if (l.contains(inc, ignoreCase = true)) return l
            if (inc.contains(l, ignoreCase = true)) return inc
            val lClean = RichTextEngine.stripMarkupForPlainText(l).trim()
            val incClean = RichTextEngine.stripMarkupForPlainText(inc).trim()
            if (lClean.contains(incClean, ignoreCase = true)) return l
            if (incClean.contains(lClean, ignoreCase = true)) return inc
            return "$l\n\n---\n**Contribuição de $cleanAuthor:**\n$inc"
        }

        val mergedOutline = existing.outline.copy(
            subtitle = existing.outline.subtitle.ifBlank { incoming.subtitle },
            baseReference = existing.outline.baseReference.ifBlank { incoming.baseReference },
            defaultTranslationId = existing.outline.defaultTranslationId.ifBlank { incoming.defaultTranslationId },
            introductionRich = mergeRichSection(existing.outline.introductionRich, incoming.introductionRich),
            conclusionRich = mergeRichSection(existing.outline.conclusionRich, incoming.conclusionRich),
            updatedAt = System.currentTimeMillis()
        )

        val mergedTopics = existing.sortedTopics.toMutableList()

        incoming.topics.sortedBy { it.orderIndex }.forEach { incTopic ->
            val matchIndex = when {
                incTopic.dayLabel.isNotBlank() ->
                    mergedTopics.indexOfFirst { it.dayLabel.isNotBlank() && normalizeKey(it.dayLabel) == normalizeKey(incTopic.dayLabel) }
                incTopic.title.isNotBlank() ->
                    mergedTopics.indexOfFirst { it.title.isNotBlank() && normalizeKey(it.title) == normalizeKey(incTopic.title) }
                else ->
                    mergedTopics.indices.firstOrNull { it == incTopic.orderIndex } ?: -1
            }

            if (matchIndex < 0) {
                val added = OutlineTopic(
                    outlineId = existing.outline.id,
                    orderIndex = mergedTopics.size,
                    title = incTopic.title,
                    bodyRich = incTopic.bodyRich,
                    linkedReferences = incTopic.linkedReferences,
                    strongRefs = incTopic.strongRefs,
                    dayLabel = incTopic.dayLabel,
                    ministerName = incTopic.ministerName,
                    scheduledDateLabel = incTopic.scheduledDateLabel
                )
                mergedTopics.add(added)
            } else {
                val match = mergedTopics[matchIndex]
                val combinedRefs = (
                    match.linkedReferences.split(";").filter { it.isNotBlank() } +
                        incTopic.linkedReferences.split(";").filter { it.isNotBlank() }
                ).distinct().joinToString(";")
                val combinedStrongs = (
                    match.strongRefs.split(",").filter { it.isNotBlank() } +
                        incTopic.strongRefs.split(",").filter { it.isNotBlank() }
                ).distinct().joinToString(",")
                val updated = match.copy(
                    title = match.title.ifBlank { incTopic.title },
                    bodyRich = mergeRichSection(match.bodyRich, incTopic.bodyRich),
                    linkedReferences = combinedRefs,
                    strongRefs = combinedStrongs,
                    dayLabel = match.dayLabel.ifBlank { incTopic.dayLabel },
                    ministerName = match.ministerName.ifBlank { incTopic.ministerName },
                    scheduledDateLabel = match.scheduledDateLabel.ifBlank { incTopic.scheduledDateLabel }
                )
                mergedTopics[matchIndex] = updated
            }
        }

        val reindexed = mergedTopics.mapIndexed { idx, t -> t.copy(orderIndex = idx) }
        return mergedOutline to reindexed
    }
}

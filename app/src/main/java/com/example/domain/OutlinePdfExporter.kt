package com.example.domain

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import androidx.core.content.FileProvider
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineWithTopics
import com.example.data.model.SermonSeries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class OutlinePdfStyle(val labelPt: String) {
    SERMON("Modo Pregação"),
    DAILY_MESSAGE("Mensagem Diária")
}

object OutlinePdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 44f
    private const val MARGIN_TOP = 46f
    private const val MARGIN_BOTTOM = 52f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN_H * 2).toInt()

    private const val DAILY_MARGIN_H = 54f
    private const val DAILY_MARGIN_TOP = 54f
    private const val DAILY_MARGIN_BOTTOM = 56f
    private const val DAILY_CONTENT_WIDTH = (PAGE_WIDTH - DAILY_MARGIN_H * 2).toInt()

    internal fun suggestPdfFileName(
        title: String,
        style: OutlinePdfStyle = OutlinePdfStyle.SERMON
    ): String {
        val fallback = if (style == OutlinePdfStyle.DAILY_MESSAGE) "mensagem_diaria" else "esboco_emet"
        val normalized = java.text.Normalizer.normalize(title, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        val safeName = normalized
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { fallback }
            .take(36)
            .trimEnd('_')
        return if (style == OutlinePdfStyle.DAILY_MESSAGE) {
            "${safeName}_diario.pdf"
        } else {
            "${safeName}.pdf"
        }
    }

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        outlineWithTopics: OutlineWithTopics,
        booksById: Map<Int, BibleBook>,
        translationsById: Map<String, BibleTranslation> = emptyMap(),
        fallbackTranslationLabel: String = "",
        authorName: String = "",
        style: OutlinePdfStyle = OutlinePdfStyle.SERMON
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                writePdf(outlineWithTopics, booksById, translationsById, fallbackTranslationLabel, authorName, out, style)
            } ?: error("Não foi possível abrir o destino selecionado.")
        }
    }

    suspend fun exportToShareableFileUri(
        context: Context,
        outlineWithTopics: OutlineWithTopics,
        booksById: Map<Int, BibleBook>,
        translationsById: Map<String, BibleTranslation> = emptyMap(),
        fallbackTranslationLabel: String = "",
        authorName: String = "",
        style: OutlinePdfStyle = OutlinePdfStyle.SERMON
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportsDir, suggestPdfFileName(outlineWithTopics.outline.title, style))
            FileOutputStream(file).use { out ->
                writePdf(outlineWithTopics, booksById, translationsById, fallbackTranslationLabel, authorName, out, style)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    suspend fun exportSeriesToUri(
        context: Context,
        uri: Uri,
        series: SermonSeries,
        outlines: List<OutlineWithTopics>,
        booksById: Map<Int, BibleBook>,
        translationsById: Map<String, BibleTranslation> = emptyMap(),
        fallbackTranslationLabel: String = "",
        authorName: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                writeSeriesPdf(
                    series = series,
                    outlines = outlines,
                    booksById = booksById,
                    translationsById = translationsById,
                    fallbackTranslationLabel = fallbackTranslationLabel,
                    authorName = authorName,
                    outputStream = out
                )
            } ?: error("Não foi possível abrir o destino selecionado.")
        }
    }

    suspend fun exportSeriesToShareableFileUri(
        context: Context,
        series: SermonSeries,
        outlines: List<OutlineWithTopics>,
        booksById: Map<Int, BibleBook>,
        translationsById: Map<String, BibleTranslation> = emptyMap(),
        fallbackTranslationLabel: String = "",
        authorName: String = ""
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = series.title
                .lowercase(Locale.ROOT)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "serie_emet" }
                .take(36)
            val file = File(exportsDir, "serie_${safeName}.pdf")
            FileOutputStream(file).use { out ->
                writeSeriesPdf(
                    series = series,
                    outlines = outlines,
                    booksById = booksById,
                    translationsById = translationsById,
                    fallbackTranslationLabel = fallbackTranslationLabel,
                    authorName = authorName,
                    outputStream = out
                )
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    private fun writeSeriesPdf(
        series: SermonSeries,
        outlines: List<OutlineWithTopics>,
        booksById: Map<Int, BibleBook>,
        translationsById: Map<String, BibleTranslation>,
        fallbackTranslationLabel: String,
        authorName: String,
        outputStream: OutputStream
    ) {
        val ordered = outlines.sortedWith(
            compareBy<OutlineWithTopics>({ it.outline.seriesOrder }, { it.outline.createdAt })
        )
        val totalMinutes = ordered.sumOf { it.outline.targetDurationMinutes }.coerceAtLeast(35)
        val document = PdfDocument()
        try {
            val writer = PdfPageWriter(document)
            writer.drawHeaderCard(
                title = series.title.ifBlank { "Série de Sermões" },
                subtitle = series.subtitle.ifBlank {
                    "${ordered.size} ${if (ordered.size == 1) "mensagem" else "mensagens"} organizadas em apostila"
                },
                category = "Série de Sermões",
                baseReference = series.basePassage,
                durationMinutes = totalMinutes,
                translationLabel = fallbackTranslationLabel,
                authorName = authorName
            )

            if (series.description.isNotBlank()) {
                writer.drawSectionHeading("VISÃO GERAL E PROPÓSITO DA SÉRIE")
                writer.drawRichBlock(series.description)
                writer.addSpacing(10f)
            }

            if (ordered.isNotEmpty()) {
                writer.drawSectionHeading("SUMÁRIO DA SÉRIE (${ordered.size} ${if (ordered.size == 1) "PARTE" else "PARTES"})")
                ordered.forEachIndexed { idx, item ->
                    val refPart = item.outline.baseReference.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
                    val durPart = item.outline.targetDurationMinutes.takeIf { it > 0 }?.let { " ($it min)" }.orEmpty()
                    writer.drawRichBlock("- **Parte ${idx + 1}:** ${item.outline.title.ifBlank { "Parte ${idx + 1}" }}$refPart$durPart")
                }
            }

            ordered.forEachIndexed { idx, item ->
                writer.startFreshPage()
                writeOutlineBody(
                    writer = writer,
                    data = item,
                    booksById = booksById,
                    translationsById = translationsById,
                    fallbackTranslationLabel = fallbackTranslationLabel,
                    authorName = authorName,
                    categoryPrefix = "SÉRIE · PARTE ${idx + 1} DE ${ordered.size}"
                )
            }

            writer.finishCurrentPage()
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    internal fun writePdf(
        data: OutlineWithTopics,
        booksById: Map<Int, BibleBook>,
        translationsById: Map<String, BibleTranslation>,
        fallbackTranslationLabel: String,
        authorName: String,
        outputStream: OutputStream,
        style: OutlinePdfStyle = OutlinePdfStyle.SERMON
    ) {
        val document = PdfDocument()
        try {
            if (style == OutlinePdfStyle.DAILY_MESSAGE) {
                val writer = DailyMessagePdfWriter(document)
                writeDailyMessageBody(
                    writer = writer,
                    data = data,
                    booksById = booksById
                )
                writer.finishCurrentPage()
            } else {
                val writer = PdfPageWriter(document)
                writeOutlineBody(
                    writer = writer,
                    data = data,
                    booksById = booksById,
                    translationsById = translationsById,
                    fallbackTranslationLabel = fallbackTranslationLabel,
                    authorName = authorName,
                    categoryPrefix = null
                )
                writer.finishCurrentPage()
            }
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    internal data class DailyMessageHeader(
        val title: String,
        val dateLabel: String,
        val baseReference: String
    )

    internal fun buildDailyMessageHeader(
        data: OutlineWithTopics,
        booksById: Map<Int, BibleBook>,
        nowMillis: Long = System.currentTimeMillis()
    ): DailyMessageHeader {
        val outline = data.outline
        val timestamp = outline.updatedAt.takeIf { it > 0L } ?: nowMillis
        val dateLabel = SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale("pt", "BR"))
            .format(Date(timestamp))
            .lowercase(Locale("pt", "BR"))
        return DailyMessageHeader(
            title = outline.title.trim().ifBlank { "Mensagem Diária" },
            dateLabel = dateLabel,
            baseReference = cleanBaseReference(outline.baseReference, booksById)
        )
    }

    internal fun filterDailyBodyLines(raw: String): List<String> {
        val result = mutableListOf<String>()
        for (line in raw.lines()) {
            val trimmed = line.trim()
            if (trimmed.isNotEmpty() && isStageNoteLine(trimmed)) continue
            if (trimmed.isEmpty()) {
                if (result.isNotEmpty() && result.last().isNotEmpty()) {
                    result.add("")
                }
            } else {
                result.add(trimmed)
            }
        }
        while (result.isNotEmpty() && result.last().isEmpty()) {
            result.removeAt(result.lastIndex)
        }
        return result
    }

    private fun writeDailyMessageBody(
        writer: DailyMessagePdfWriter,
        data: OutlineWithTopics,
        booksById: Map<Int, BibleBook>
    ) {
        val header = buildDailyMessageHeader(data, booksById)
        writer.drawDailyHeader(
            title = header.title,
            dateLabel = header.dateLabel,
            baseReference = header.baseReference
        )

        var wroteSection = false

        val introLines = filterDailyBodyLines(data.outline.introductionRich)
        if (introLines.isNotEmpty()) {
            writer.drawRichParagraphs(introLines)
            wroteSection = true
        }

        val dailyTopics = data.sortedTopics.mapNotNull { topic ->
            val bodyLines = filterDailyBodyLines(topic.bodyRich)
            val cleanTitle = topic.title.trim()
            if (cleanTitle.isBlank() && bodyLines.isEmpty()) null else cleanTitle to bodyLines
        }

        if (dailyTopics.isNotEmpty()) {
            if (wroteSection) writer.drawOrnamentDivider()
            dailyTopics.forEachIndexed { idx, (title, bodyLines) ->
                if (idx > 0) writer.addSpacing(8f)
                if (title.isNotBlank()) {
                    writer.drawSectionTitle(title)
                }
                if (bodyLines.isNotEmpty()) {
                    writer.drawRichParagraphs(bodyLines)
                }
            }
            wroteSection = true
        }

        val conclusionLines = filterDailyBodyLines(data.outline.conclusionRich)
        if (conclusionLines.isNotEmpty()) {
            if (wroteSection) writer.drawOrnamentDivider()
            writer.drawRichParagraphs(conclusionLines, emphasizeClosing = true)
        }
    }

    private fun writeOutlineBody(
        writer: PdfPageWriter,
        data: OutlineWithTopics,
        booksById: Map<Int, BibleBook>,
        translationsById: Map<String, BibleTranslation>,
        fallbackTranslationLabel: String,
        authorName: String,
        categoryPrefix: String?
    ) {
        val outline = data.outline

        val outlineTrans = translationsById[outline.defaultTranslationId]
        val resolvedTranslationLabel = when {
            outlineTrans != null -> "${outlineTrans.shortName} (${outlineTrans.fullName})"
            outline.defaultTranslationId.isNotBlank() -> outline.defaultTranslationId
            fallbackTranslationLabel.isNotBlank() -> fallbackTranslationLabel
            else -> ""
        }

        val categoryLabel = if (!categoryPrefix.isNullOrBlank()) {
            if (outline.category.isNotBlank() && !outline.category.equals("Geral", ignoreCase = true)) {
                "$categoryPrefix · ${outline.category}"
            } else {
                categoryPrefix
            }
        } else {
            outline.category.takeIf { it.isNotBlank() && !it.equals("Geral", ignoreCase = true) }.orEmpty()
        }

        val outlineDateFormatted = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
            .format(Date(outline.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()))

        // Editorial Header Block (selectable vector text with Lumina-compatible metadata lines)
        writer.drawHeaderCard(
            title = outline.title,
            subtitle = outline.subtitle,
            category = categoryLabel,
            baseReference = cleanBaseReference(outline.baseReference, booksById),
            durationMinutes = outline.targetDurationMinutes,
            translationLabel = resolvedTranslationLabel,
            authorName = authorName,
            dateLabel = outlineDateFormatted
        )

        // 1. INÍCIO — INTRODUÇÃO (Strictly optional: omit entire section if blank)
        if (outline.introductionRich.isNotBlank()) {
            writer.drawSectionHeading("1. INÍCIO · INTRODUÇÃO DA MENSAGEM")
            writer.drawRichBlock(outline.introductionRich)
            writer.addSpacing(6f)
        }

        val topics = data.sortedTopics
        val isCampaign = CampaignOutlineHelper.isCampaignOutline(outline, topics)
        // Rule: Only draw Escala de Ministração if there is a real roster filled (has at least one assigned minister)
        val hasRealRoster = shouldDrawRosterSection(isCampaign, topics)
        if (hasRealRoster) {
            val roster = CampaignOutlineHelper.buildRosterSummary(topics)
            writer.addSpacing(6f)
            writer.drawSectionHeading(
                "ESCALA DE MINISTRAÇÃO (${roster.totalDays} DIAS · ${roster.assignedMinistersCount} MINISTRANTE(S))"
            )
            topics.forEachIndexed { idx, topic ->
                if (topic.ministerName.isNotBlank() || topic.scheduledDateLabel.isNotBlank()) {
                    val dayTag = topic.dayLabel.trim().ifBlank { "Dia ${String.format(Locale.ROOT, "%02d", idx + 1)}" }
                    val datePart = topic.scheduledDateLabel.trim().takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    val ministerPart = topic.ministerName.trim().takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()
                    val themePart = topic.title.trim().takeIf { it.isNotBlank() && !it.equals(dayTag, ignoreCase = true) }
                        ?.let { " — $it" }
                        .orEmpty()
                    writer.drawRichBlock("- **$dayTag$datePart**$ministerPart$themePart")
                }
            }
            writer.addSpacing(8f)
        }

        // 2. MEIO — DESENVOLVIMENTO DE TÓPICOS / DIAS DA CAMPANHA (Strictly optional)
        val validTopics = filterValidTopics(topics)
        if (validTopics.isNotEmpty()) {
            writer.drawSectionHeading(
                if (isCampaign) "2. MEIO · DESENVOLVIMENTO DOS DIAS DA CAMPANHA"
                else "2. MEIO · DESENVOLVIMENTO DE TÓPICOS"
            )
            validTopics.forEachIndexed { idx, topic ->
                val headingTitle = if (topic.dayLabel.isNotBlank()) {
                    val cleanTitle = topic.title.trim()
                    if (cleanTitle.isNotBlank() && !cleanTitle.equals(topic.dayLabel.trim(), ignoreCase = true)) {
                        "${topic.dayLabel.trim()} — $cleanTitle"
                    } else {
                        topic.dayLabel.trim()
                    }
                } else if (topic.title.isNotBlank()) {
                    "${idx + 1}. ${topic.title.trim()}"
                } else {
                    ""
                }
                if (headingTitle.isNotBlank()) {
                    writer.drawTopicTitle(headingTitle)
                }

                val rosterBadge = listOfNotNull(
                    topic.scheduledDateLabel.trim().takeIf { it.isNotBlank() }?.let { "Data: $it" },
                    topic.ministerName.trim().takeIf { it.isNotBlank() }?.let { "Ministrante: $it" }
                ).joinToString("   |   ")
                if (rosterBadge.isNotBlank()) {
                    writer.drawMetaRibbon(rosterBadge)
                }

                val refLabels = topic.linkedReferences.split(";")
                    .mapNotNull { formatRefCode(it, booksById) }
                val strongs = topic.strongRefs.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                if (refLabels.isNotEmpty() || strongs.isNotEmpty()) {
                    val meta = buildString {
                        if (refLabels.isNotEmpty()) append("Referências: ${refLabels.joinToString(" • ")}")
                        if (refLabels.isNotEmpty() && strongs.isNotEmpty()) append("   |   ")
                        if (strongs.isNotEmpty()) append("Strong: ${strongs.joinToString(", ")}")
                    }
                    writer.drawMetaRibbon(meta)
                }
                if (topic.bodyRich.isNotBlank()) {
                    writer.drawRichBlock(topic.bodyRich)
                }
                writer.addSpacing(10f)
            }
        }

        // 3. FIM — CONCLUSÃO (Strictly optional: omit entire section if blank)
        if (outline.conclusionRich.isNotBlank()) {
            writer.drawSectionHeading("3. FIM · CONCLUSÃO E APLICAÇÃO")
            writer.drawRichBlock(outline.conclusionRich)
            writer.addSpacing(6f)
        }

        // 4. VERSÍCULOS DE APOIO (CAIXINHA DO ESBOÇO) (Strictly optional)
        val trayItems = data.sortedTrayItems.filter { it.referenceLabel.isNotBlank() || it.verseText.isNotBlank() }
        if (trayItems.isNotEmpty()) {
            writer.addSpacing(8f)
            writer.drawSectionHeading("4. CAIXINHA DE VERSÍCULOS DE APOIO")
            trayItems.forEach { item ->
                val readableRef = LuminaOutlineMapper.formatReadableReference(item.referenceLabel, booksById)?.first
                    ?: item.referenceLabel
                if (readableRef.isNotBlank() && item.verseText.isNotBlank()) {
                    writer.drawRichBlock("$readableRef — “${item.verseText.trim()}”")
                } else if (item.verseText.isNotBlank()) {
                    writer.drawRichBlock("“${item.verseText.trim()}”")
                } else if (readableRef.isNotBlank()) {
                    writer.drawRichBlock(readableRef)
                }
            }
        }
    }

    private class PdfPageWriter(private val document: PdfDocument) {
        private var pageNumber = 0
        private var page: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var cursorY = MARGIN_TOP

        private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111622")
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        private val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        }
        private val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A611C")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        private val topicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141B29")
            textSize = 14f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10.8f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        private val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F6457")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        private val stageNotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5B21B6")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        }
        private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6A85A")
            strokeWidth = 1.4f
        }
        private val quoteBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6A85A")
            strokeWidth = 3f
        }
        private val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8F5EE")
        }

        init {
            startNewPage()
        }

        fun startFreshPage() {
            startNewPage()
        }

        private fun startNewPage() {
            finishCurrentPage()
            pageNumber += 1
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val startedPage = document.startPage(info)
            page = startedPage
            canvas = startedPage.canvas
            cursorY = MARGIN_TOP
        }

        private fun requireCanvas(): Canvas {
            val existing = canvas
            if (existing != null) return existing
            startNewPage()
            return checkNotNull(canvas) { "Falha ao inicializar página PDF." }
        }

        fun finishCurrentPage() {
            val currentPage = page ?: return
            val c = canvas ?: return
            val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date())
            c.drawLine(MARGIN_H, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN_H, PAGE_HEIGHT - 36f, dividerPaint.apply { alpha = 80 })
            dividerPaint.alpha = 255
            c.drawText("Emet · Bíblia & Exegese ($dateStr)", MARGIN_H, PAGE_HEIGHT - 22f, footerPaint)
            val pageLabel = "Página $pageNumber"
            c.drawText(pageLabel, PAGE_WIDTH - MARGIN_H - footerPaint.measureText(pageLabel), PAGE_HEIGHT - 22f, footerPaint)
            document.finishPage(currentPage)
            page = null
            canvas = null
        }

        private fun ensureSpace(heightNeeded: Float) {
            if (cursorY + heightNeeded > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage()
            }
        }

        fun addSpacing(dp: Float) {
            cursorY += dp
        }

        fun drawHeaderCard(
            title: String,
            subtitle: String,
            category: String,
            baseReference: String,
            durationMinutes: Int,
            translationLabel: String = "",
            authorName: String = "",
            dateLabel: String = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date())
        ) {
            val titleLayout = if (title.isNotBlank()) staticLayout(title, titlePaint, CONTENT_WIDTH - 24) else null
            val subLayout = if (subtitle.isNotBlank()) staticLayout(subtitle, subtitlePaint, CONTENT_WIDTH - 24) else null

            // Standalone metadata lines for clean visual scan & 100% Lumina offline PDF parsing
            val metadataLines = buildList {
                val cleanAuthor = authorName.trim()
                if (cleanAuthor.isNotBlank()) add("Pregador: $cleanAuthor")
                if (dateLabel.isNotBlank()) add("Data: $dateLabel")
                if (baseReference.isNotBlank()) add("Texto Base: $baseReference")
                if (translationLabel.isNotBlank()) add("Tradução: $translationLabel")
            }
            val metaBlockText = metadataLines.joinToString("\n")
            val transLayout = if (metaBlockText.isNotBlank()) {
                staticLayout(metaBlockText, metaPaint, CONTENT_WIDTH - 24)
            } else null

            val metaLine = buildString {
                val hasCat = category.isNotBlank() && !category.equals("Geral", ignoreCase = true)
                if (hasCat) append("EMET · ${category.uppercase(Locale.ROOT)}")
                if (hasCat && durationMinutes > 0) append("  •  ")
                if (durationMinutes > 0) append("${durationMinutes} min")
            }

            if (titleLayout == null && subLayout == null && transLayout == null && metaLine.isBlank()) {
                return
            }

            val boxHeight = 28f +
                (if (metaLine.isNotBlank()) 14f else 0f) +
                (titleLayout?.height?.plus(6f) ?: 0f) +
                (subLayout?.height?.plus(6f) ?: 0f) +
                (transLayout?.height?.plus(6f) ?: 0f) +
                8f
            ensureSpace(boxHeight + 16f)
            val c = requireCanvas()
            val rect = RectF(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY + boxHeight)
            c.drawRoundRect(rect, 8f, 8f, headerBgPaint)
            c.drawLine(MARGIN_H, cursorY, MARGIN_H, cursorY + boxHeight, quoteBarPaint)

            var innerY = cursorY + 16f
            if (metaLine.isNotBlank()) {
                c.drawText(metaLine, MARGIN_H + 14f, innerY, sectionPaint)
                innerY += 14f
            }
            if (titleLayout != null) {
                drawLayout(titleLayout, MARGIN_H + 14f, innerY)
                innerY += titleLayout.height + 6f
            }
            if (subLayout != null) {
                drawLayout(subLayout, MARGIN_H + 14f, innerY)
                innerY += subLayout.height + 6f
            }
            if (transLayout != null) {
                drawLayout(transLayout, MARGIN_H + 14f, innerY)
            }
            cursorY += boxHeight + 16f
        }

        fun drawSectionHeading(heading: String) {
            ensureSpace(34f)
            val c = requireCanvas()
            cursorY += 6f
            c.drawText(heading, MARGIN_H, cursorY + 12f, sectionPaint)
            cursorY += 18f
            c.drawLine(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY, dividerPaint)
            cursorY += 12f
        }

        fun drawTopicTitle(title: String) {
            val layout = staticLayout(title, topicPaint, CONTENT_WIDTH)
            ensureSpace(layout.height + 16f)
            drawLayout(layout, MARGIN_H, cursorY)
            cursorY += layout.height + 6f
        }

        fun drawMetaRibbon(meta: String) {
            val layout = staticLayout(meta, metaPaint, CONTENT_WIDTH)
            ensureSpace(layout.height + 8f)
            drawLayout(layout, MARGIN_H, cursorY)
            cursorY += layout.height + 8f
        }

        fun drawRichBlock(raw: String) {
            for (line in raw.lines()) {
                val trimmed = line.trim()
                if (trimmed.isEmpty()) {
                    cursorY += 6f
                    continue
                }
                when {
                    isStageNoteLine(trimmed) -> {
                        val noteBody = stripStageNotePrefix(trimmed)
                        val emittedLine = "Notas do Pregador: $noteBody"
                        val layout = staticLayout(RichTextEngine.parseSpannable(emittedLine), stageNotePaint, CONTENT_WIDTH - 18)
                        ensureSpace(layout.height + 10f)
                        drawLayout(layout, MARGIN_H + 12f, cursorY)
                        cursorY += layout.height + 7f
                    }
                    trimmed.startsWith("### ") -> {
                        val content = trimmed.removePrefix("### ")
                        val layout = staticLayout(RichTextEngine.parseSpannable(content), topicPaint, CONTENT_WIDTH)
                        ensureSpace(layout.height + 10f)
                        drawLayout(layout, MARGIN_H, cursorY)
                        cursorY += layout.height + 6f
                    }
                    trimmed.startsWith("> ") -> {
                        val rawQuote = trimmed.removePrefix("> ").trim().trim('"', '“', '”')
                        val quotedContent = "\"$rawQuote\""
                        val layout = staticLayout(RichTextEngine.parseSpannable(quotedContent), quotePaint, CONTENT_WIDTH - 22)
                        ensureSpace(layout.height + 12f)
                        requireCanvas().drawLine(MARGIN_H + 6f, cursorY, MARGIN_H + 6f, cursorY + layout.height, quoteBarPaint)
                        drawLayout(layout, MARGIN_H + 18f, cursorY)
                        cursorY += layout.height + 8f
                    }
                    trimmed.startsWith("- ") || trimmed.startsWith("• ") || (trimmed.startsWith("* ") && !trimmed.startsWith("**")) -> {
                        val content = trimmed.drop(2)
                        val spanned = SpannableStringBuilder("•  ").append(RichTextEngine.parseSpannable(content))
                        val layout = staticLayout(spanned, bodyPaint, CONTENT_WIDTH - 14)
                        ensureSpace(layout.height + 6f)
                        drawLayout(layout, MARGIN_H + 12f, cursorY)
                        cursorY += layout.height + 5f
                    }
                    else -> {
                        val layout = staticLayout(RichTextEngine.parseSpannable(trimmed), bodyPaint, CONTENT_WIDTH)
                        ensureSpace(layout.height + 6f)
                        drawLayout(layout, MARGIN_H, cursorY)
                        cursorY += layout.height + 6f
                    }
                }
            }
        }

        private fun staticLayout(text: CharSequence, paint: TextPaint, width: Int): StaticLayout {
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2.5f, 1.15f)
                .setIncludePad(false)
                .build()
        }

        private fun drawLayout(layout: StaticLayout, x: Float, y: Float) {
            val c = requireCanvas()
            c.save()
            c.translate(x, y)
            layout.draw(c)
            c.restore()
        }
    }

    /**
     * Warm, serene editorial PDF writer for daily devotional / group messages.
     * Renders only title, date, and base Scripture reference in the header, followed by
     * fluid serif prose with no preaching metadata, stage notes, or numbered sections.
     */
    private class DailyMessagePdfWriter(private val document: PdfDocument) {
        private var pageNumber = 0
        private var page: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var cursorY = DAILY_MARGIN_TOP

        private val pageBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFDF9")
        }
        private val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAF6EE")
        }
        private val accentLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C8A262")
            strokeWidth = 1.0f
        }
        private val quoteBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C8A262")
            strokeWidth = 2.4f
        }
        private val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B6053")
            textSize = 9.5f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A2520")
            textSize = 21.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        private val baseRefPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3A5A50")
            textSize = 11.2f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        private val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A2520")
            textSize = 13.6f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A2520")
            textSize = 11.6f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        private val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A423A")
            textSize = 11.4f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        private val ornamentPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B89152")
            textSize = 10.5f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A7E70")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }

        init {
            startNewPage()
        }

        private fun startNewPage() {
            finishCurrentPage()
            pageNumber += 1
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val startedPage = document.startPage(info)
            page = startedPage
            canvas = startedPage.canvas
            canvas?.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), pageBgPaint)
            cursorY = DAILY_MARGIN_TOP
        }

        private fun requireCanvas(): Canvas {
            val existing = canvas
            if (existing != null) return existing
            startNewPage()
            return checkNotNull(canvas) { "Falha ao inicializar página PDF." }
        }

        fun finishCurrentPage() {
            val currentPage = page ?: return
            val c = canvas ?: return
            accentLinePaint.alpha = 70
            c.drawLine(DAILY_MARGIN_H, PAGE_HEIGHT - 38f, PAGE_WIDTH - DAILY_MARGIN_H, PAGE_HEIGHT - 38f, accentLinePaint)
            accentLinePaint.alpha = 255
            val pageLabel = "$pageNumber"
            c.drawText(pageLabel, PAGE_WIDTH - DAILY_MARGIN_H - footerPaint.measureText(pageLabel), PAGE_HEIGHT - 23f, footerPaint)
            document.finishPage(currentPage)
            page = null
            canvas = null
        }

        private fun ensureSpace(heightNeeded: Float) {
            if (cursorY + heightNeeded > PAGE_HEIGHT - DAILY_MARGIN_BOTTOM) {
                startNewPage()
            }
        }

        fun addSpacing(dp: Float) {
            cursorY += dp
        }

        fun drawDailyHeader(
            title: String,
            dateLabel: String,
            baseReference: String
        ) {
            val innerWidth = DAILY_CONTENT_WIDTH - 40
            val dateUpper = dateLabel.uppercase(Locale("pt", "BR"))
            val dateLayout = staticLayout(dateUpper, datePaint, innerWidth, Layout.Alignment.ALIGN_CENTER)
            val titleLayout = staticLayout(title, titlePaint, innerWidth, Layout.Alignment.ALIGN_CENTER)
            val refLayout = if (baseReference.isNotBlank()) {
                staticLayout(baseReference, baseRefPaint, innerWidth, Layout.Alignment.ALIGN_CENTER)
            } else null

            val boxHeight = 26f +
                dateLayout.height + 10f +
                titleLayout.height +
                (if (refLayout != null) 22f + refLayout.height else 0f) +
                24f

            ensureSpace(boxHeight + 20f)
            val c = requireCanvas()
            val rect = RectF(DAILY_MARGIN_H, cursorY, PAGE_WIDTH - DAILY_MARGIN_H, cursorY + boxHeight)
            c.drawRoundRect(rect, 12f, 12f, headerBgPaint)

            // Soft top and bottom golden hairlines for editorial feel
            accentLinePaint.alpha = 150
            c.drawLine(DAILY_MARGIN_H + 28f, cursorY + 12f, PAGE_WIDTH - DAILY_MARGIN_H - 28f, cursorY + 12f, accentLinePaint)
            c.drawLine(DAILY_MARGIN_H + 28f, cursorY + boxHeight - 12f, PAGE_WIDTH - DAILY_MARGIN_H - 28f, cursorY + boxHeight - 12f, accentLinePaint)
            accentLinePaint.alpha = 255

            var innerY = cursorY + 24f
            drawLayout(dateLayout, DAILY_MARGIN_H + 20f, innerY)
            innerY += dateLayout.height + 10f
            drawLayout(titleLayout, DAILY_MARGIN_H + 20f, innerY)
            innerY += titleLayout.height
            if (refLayout != null) {
                innerY += 12f
                val midX = PAGE_WIDTH / 2f
                accentLinePaint.alpha = 110
                c.drawLine(midX - 34f, innerY, midX + 34f, innerY, accentLinePaint)
                accentLinePaint.alpha = 255
                innerY += 10f
                drawLayout(refLayout, DAILY_MARGIN_H + 20f, innerY)
            }

            cursorY += boxHeight + 24f
        }

        fun drawOrnamentDivider() {
            ensureSpace(26f)
            cursorY += 8f
            val c = requireCanvas()
            val midX = PAGE_WIDTH / 2f
            accentLinePaint.alpha = 85
            c.drawLine(midX - 68f, cursorY + 6f, midX - 18f, cursorY + 6f, accentLinePaint)
            c.drawLine(midX + 18f, cursorY + 6f, midX + 68f, cursorY + 6f, accentLinePaint)
            accentLinePaint.alpha = 255
            c.drawText("✦", midX, cursorY + 9.5f, ornamentPaint)
            cursorY += 24f
        }

        fun drawSectionTitle(title: String) {
            val layout = staticLayout(title, sectionTitlePaint, DAILY_CONTENT_WIDTH)
            ensureSpace(layout.height + 24f)
            drawLayout(layout, DAILY_MARGIN_H, cursorY)
            cursorY += layout.height + 8f
        }

        fun drawRichParagraphs(lines: List<String>, emphasizeClosing: Boolean = false) {
            for (line in lines) {
                if (line.isBlank()) {
                    cursorY += 8f
                    continue
                }
                when {
                    line.startsWith("### ") -> {
                        val content = line.removePrefix("### ")
                        val layout = staticLayout(
                            parseDailySpannable(content),
                            sectionTitlePaint,
                            DAILY_CONTENT_WIDTH
                        )
                        ensureSpace(layout.height + 16f)
                        cursorY += 4f
                        drawLayout(layout, DAILY_MARGIN_H, cursorY)
                        cursorY += layout.height + 7f
                    }
                    line.startsWith("> ") -> {
                        val rawQuote = line.removePrefix("> ").trim().trim('"', '“', '”')
                        val quotedContent = "“$rawQuote”"
                        val layout = staticLayout(
                            parseDailySpannable(quotedContent),
                            quotePaint,
                            DAILY_CONTENT_WIDTH - 24
                        )
                        ensureSpace(layout.height + 16f)
                        requireCanvas().drawLine(
                            DAILY_MARGIN_H + 6f,
                            cursorY + 2f,
                            DAILY_MARGIN_H + 6f,
                            cursorY + layout.height - 2f,
                            quoteBarPaint
                        )
                        drawLayout(layout, DAILY_MARGIN_H + 20f, cursorY)
                        cursorY += layout.height + 10f
                    }
                    line.startsWith("- ") || line.startsWith("• ") || (line.startsWith("* ") && !line.startsWith("**")) -> {
                        val content = line.drop(2)
                        val spanned = SpannableStringBuilder("·  ").append(parseDailySpannable(content))
                        val layout = staticLayout(spanned, bodyPaint, DAILY_CONTENT_WIDTH - 14)
                        ensureSpace(layout.height + 8f)
                        drawLayout(layout, DAILY_MARGIN_H + 12f, cursorY)
                        cursorY += layout.height + 6.5f
                    }
                    else -> {
                        val paint = if (emphasizeClosing) quotePaint else bodyPaint
                        val layout = staticLayout(parseDailySpannable(line), paint, DAILY_CONTENT_WIDTH)
                        ensureSpace(layout.height + 10f)
                        drawLayout(layout, DAILY_MARGIN_H, cursorY)
                        cursorY += layout.height + 8.5f
                    }
                }
            }
        }

        private fun parseDailySpannable(line: String): CharSequence {
            return RichTextEngine.parseSpannable(
                line = line,
                highlightBgColor = Color.parseColor("#F5EBD6"),
                highlightTextColor = Color.parseColor("#7A5820"),
                strongTextColor = Color.parseColor("#3A5A50"),
                strongBgColor = Color.parseColor("#EDF2EF")
            )
        }

        private fun staticLayout(
            text: CharSequence,
            paint: TextPaint,
            width: Int,
            alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
        ): StaticLayout {
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
                .setAlignment(alignment)
                .setLineSpacing(3.5f, 1.28f)
                .setIncludePad(false)
                .build()
        }

        private fun drawLayout(layout: StaticLayout, x: Float, y: Float) {
            val c = requireCanvas()
            c.save()
            c.translate(x, y)
            layout.draw(c)
            c.restore()
        }
    }

    internal fun formatRefCode(
        code: String,
        booksById: Map<Int, BibleBook>
    ): String? {
        val parsed = LexicalDiffEngine.parseOutlineReference(code) ?: return null
        val bookName = booksById[parsed.bookId]?.name ?: "Livro ${parsed.bookId}"
        return "$bookName ${parsed.chapter}:${parsed.verse}"
    }

    internal fun cleanBaseReference(
        baseReference: String,
        booksById: Map<Int, BibleBook>
    ): String {
        val trimmed = baseReference.trim()
        if (trimmed.isBlank()) return ""
        return LuminaOutlineMapper.formatReadableReference(trimmed, booksById)?.first ?: trimmed
    }

    internal fun isStageNoteLine(line: String): Boolean {
        val lower = line.trim().lowercase(Locale.ROOT)
        return lower.startsWith("[palco]") ||
            lower.startsWith("palco:") ||
            lower.startsWith("nota do palco:") ||
            lower.startsWith("notas do palco:") ||
            lower.startsWith("nota de palco:") ||
            lower.startsWith("notas de palco:") ||
            lower.startsWith("nota do pregador:") ||
            lower.startsWith("notas do pregador:")
    }

    internal fun stripStageNotePrefix(line: String): String {
        return line.trim()
            .replace(
                Regex(
                    """^(?:\[\s*palco\s*]|palco\s*:|notas?\s+d[eo]\s+palco\s*:|notas?\s+d[eo]\s+pregador\s*:)\s*""",
                    RegexOption.IGNORE_CASE
                ),
                ""
            )
            .trim()
    }

    internal fun shouldDrawRosterSection(isCampaign: Boolean, topics: List<OutlineTopic>): Boolean {
        return isCampaign && topics.any { it.ministerName.isNotBlank() }
    }

    internal fun filterValidTopics(topics: List<OutlineTopic>): List<OutlineTopic> {
        return topics.filter {
            it.title.isNotBlank() || it.bodyRich.isNotBlank() || it.dayLabel.isNotBlank() ||
                it.linkedReferences.isNotBlank() || it.strongRefs.isNotBlank()
        }
    }
}

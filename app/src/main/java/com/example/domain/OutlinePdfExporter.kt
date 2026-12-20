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

object OutlinePdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 44f
    private const val MARGIN_TOP = 46f
    private const val MARGIN_BOTTOM = 52f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN_H * 2).toInt()

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        outlineWithTopics: OutlineWithTopics,
        booksById: Map<Int, BibleBook>,
        translationsById: Map<String, BibleTranslation> = emptyMap(),
        fallbackTranslationLabel: String = "",
        authorName: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                writePdf(outlineWithTopics, booksById, translationsById, fallbackTranslationLabel, authorName, out)
            } ?: error("Não foi possível abrir o destino selecionado.")
        }
    }

    suspend fun exportToShareableFileUri(
        context: Context,
        outlineWithTopics: OutlineWithTopics,
        booksById: Map<Int, BibleBook>,
        translationsById: Map<String, BibleTranslation> = emptyMap(),
        fallbackTranslationLabel: String = "",
        authorName: String = ""
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = outlineWithTopics.outline.title
                .lowercase(Locale.ROOT)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "esboco_emet" }
                .take(36)
            val file = File(exportsDir, "${safeName}.pdf")
            FileOutputStream(file).use { out ->
                writePdf(outlineWithTopics, booksById, translationsById, fallbackTranslationLabel, authorName, out)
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

            writer.drawSectionHeading("SUMÁRIO DA SÉRIE (${ordered.size} ${if (ordered.size == 1) "PARTE" else "PARTES"})")
            if (ordered.isEmpty()) {
                writer.drawRichBlock("Nenhum esboço vinculado a esta série ainda.")
            } else {
                ordered.forEachIndexed { idx, item ->
                    val refPart = item.outline.baseReference.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
                    val durPart = " (${item.outline.targetDurationMinutes} min)"
                    writer.drawRichBlock("- **Parte ${idx + 1}:** ${item.outline.title.ifBlank { "Sem título" }}$refPart$durPart")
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

    private fun writePdf(
        data: OutlineWithTopics,
        booksById: Map<Int, BibleBook>,
        translationsById: Map<String, BibleTranslation>,
        fallbackTranslationLabel: String,
        authorName: String,
        outputStream: OutputStream
    ) {
        val document = PdfDocument()
        try {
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
            document.writeTo(outputStream)
        } finally {
            document.close()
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
        val defaultShort = outlineTrans?.shortName
            ?: outline.defaultTranslationId.takeIf { it.isNotBlank() }
            ?: fallbackTranslationLabel.substringBefore(" ").takeIf { it.isNotBlank() }

        val categoryLabel = if (!categoryPrefix.isNullOrBlank()) {
            "$categoryPrefix · ${outline.category}"
        } else {
            outline.category
        }

        val outlineDateFormatted = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
            .format(Date(outline.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()))

        // Editorial Header Block (real selectable vector text with Lumina-compatible metadata lines)
        writer.drawHeaderCard(
            title = outline.title.ifBlank { "Esboço Bíblico" },
            subtitle = outline.subtitle,
            category = categoryLabel,
            baseReference = cleanBaseReference(outline.baseReference, booksById),
            durationMinutes = outline.targetDurationMinutes,
            translationLabel = resolvedTranslationLabel,
            authorName = authorName,
            dateLabel = outlineDateFormatted
        )

        // 1. INÍCIO — INTRODUÇÃO
        writer.drawSectionHeading("1. INÍCIO · INTRODUÇÃO DA MENSAGEM")
        writer.drawRichBlock(outline.introductionRich.ifBlank { "Sem introdução registrada." })

        // 2. MEIO — DESENVOLVIMENTO DE TÓPICOS
        writer.drawSectionHeading("2. MEIO · DESENVOLVIMENTO DE TÓPICOS")
        val topics = data.sortedTopics
        if (topics.isEmpty()) {
            writer.drawRichBlock("Nenhum tópico adicionado.")
        } else {
            topics.forEachIndexed { idx, topic ->
                writer.drawTopicTitle("${idx + 1}. ${topic.title.ifBlank { "Tópico ${idx + 1}" }}")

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
                writer.drawRichBlock(topic.bodyRich)
                writer.addSpacing(10f)
            }
        }

        // 3. FIM — CONCLUSÃO
        writer.drawSectionHeading("3. FIM · CONCLUSÃO E APLICAÇÃO")
        writer.drawRichBlock(outline.conclusionRich.ifBlank { "Sem conclusão registrada." })

        // 4. VERSÍCULOS DE APOIO (CAIXINHA DO ESBOÇO)
        val trayItems = data.sortedTrayItems
        if (trayItems.isNotEmpty()) {
            writer.addSpacing(8f)
            writer.drawSectionHeading("4. CAIXINHA DE VERSÍCULOS DE APOIO")
            trayItems.forEach { item ->
                val readableRef = LuminaOutlineMapper.formatReadableReference(item.referenceLabel, booksById)?.first
                    ?: item.referenceLabel
                writer.drawRichBlock("$readableRef — \"${item.verseText.trim()}\"")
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
            val titleLayout = staticLayout(title, titlePaint, CONTENT_WIDTH - 24)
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

            val metaLine = "EMET · ${category.uppercase(Locale.ROOT)}  •  ${durationMinutes} min"
            val boxHeight = 36f +
                titleLayout.height +
                (subLayout?.height?.plus(6f) ?: 0f) +
                (transLayout?.height?.plus(8f) ?: 0f) +
                18f
            ensureSpace(boxHeight + 16f)
            val c = requireCanvas()
            val rect = RectF(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY + boxHeight)
            c.drawRoundRect(rect, 8f, 8f, headerBgPaint)
            c.drawLine(MARGIN_H, cursorY, MARGIN_H, cursorY + boxHeight, quoteBarPaint)

            var innerY = cursorY + 18f
            c.drawText(metaLine, MARGIN_H + 14f, innerY, sectionPaint)
            innerY += 10f
            drawLayout(titleLayout, MARGIN_H + 14f, innerY)
            innerY += titleLayout.height + 6f
            if (subLayout != null) {
                drawLayout(subLayout, MARGIN_H + 14f, innerY)
                innerY += subLayout.height + 6f
            }
            if (transLayout != null) {
                drawLayout(transLayout, MARGIN_H + 14f, innerY)
            }
            cursorY += boxHeight + 18f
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
                        val layout = staticLayout(parseSpannable(emittedLine), stageNotePaint, CONTENT_WIDTH - 18)
                        ensureSpace(layout.height + 10f)
                        drawLayout(layout, MARGIN_H + 12f, cursorY)
                        cursorY += layout.height + 7f
                    }
                    trimmed.startsWith("### ") -> {
                        val content = trimmed.removePrefix("### ")
                        val layout = staticLayout(parseSpannable(content), topicPaint, CONTENT_WIDTH)
                        ensureSpace(layout.height + 10f)
                        drawLayout(layout, MARGIN_H, cursorY)
                        cursorY += layout.height + 6f
                    }
                    trimmed.startsWith("> ") -> {
                        val rawQuote = trimmed.removePrefix("> ").trim().trim('"', '“', '”')
                        val quotedContent = "\"$rawQuote\""
                        val layout = staticLayout(parseSpannable(quotedContent), quotePaint, CONTENT_WIDTH - 22)
                        ensureSpace(layout.height + 12f)
                        requireCanvas().drawLine(MARGIN_H + 6f, cursorY, MARGIN_H + 6f, cursorY + layout.height, quoteBarPaint)
                        drawLayout(layout, MARGIN_H + 18f, cursorY)
                        cursorY += layout.height + 8f
                    }
                    trimmed.startsWith("- ") || trimmed.startsWith("• ") -> {
                        val content = trimmed.drop(2)
                        val spanned = SpannableStringBuilder("•  ").append(parseSpannable(content))
                        val layout = staticLayout(spanned, bodyPaint, CONTENT_WIDTH - 14)
                        ensureSpace(layout.height + 6f)
                        drawLayout(layout, MARGIN_H + 12f, cursorY)
                        cursorY += layout.height + 5f
                    }
                    else -> {
                        val layout = staticLayout(parseSpannable(trimmed), bodyPaint, CONTENT_WIDTH)
                        ensureSpace(layout.height + 6f)
                        drawLayout(layout, MARGIN_H, cursorY)
                        cursorY += layout.height + 6f
                    }
                }
            }
        }

        private fun parseSpannable(line: String): CharSequence {
            val builder = SpannableStringBuilder()
            val pattern = Regex("""(\*\*.*?\*\*|__.*?__|==.*?==|`.*?`|\*[^*\n]+?\*)""")
            var cursor = 0
            for (match in pattern.findAll(line)) {
                if (match.range.first > cursor) {
                    builder.append(line.substring(cursor, match.range.first))
                }
                val token = match.value
                val start = builder.length
                when {
                    token.startsWith("**") && token.endsWith("**") -> {
                        builder.append(token.substring(2, token.length - 2))
                        builder.setSpan(StyleSpan(Typeface.BOLD), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    token.startsWith("__") && token.endsWith("__") -> {
                        builder.append(token.substring(2, token.length - 2))
                        builder.setSpan(UnderlineSpan(), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    token.startsWith("==") && token.endsWith("==") -> {
                        builder.append(token.substring(2, token.length - 2))
                        builder.setSpan(BackgroundColorSpan(Color.parseColor("#FFF0C2")), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        builder.setSpan(StyleSpan(Typeface.BOLD), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    token.startsWith("`") && token.endsWith("`") -> {
                        builder.append(token.substring(1, token.length - 1))
                        builder.setSpan(TypefaceSpan("monospace"), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        builder.setSpan(StyleSpan(Typeface.BOLD), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    token.startsWith("*") && token.endsWith("*") -> {
                        builder.append(token.substring(1, token.length - 1))
                        builder.setSpan(StyleSpan(Typeface.ITALIC), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    else -> builder.append(token)
                }
                cursor = match.range.last + 1
            }
            if (cursor < line.length) builder.append(line.substring(cursor))
            return builder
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
}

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
import com.example.data.model.HighlightTheme
import com.example.data.model.NotebookExportScope
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.data.model.makeVerseKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NotebookPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 44f
    private const val MARGIN_TOP = 46f
    private const val MARGIN_BOTTOM = 52f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN_H * 2).toInt()

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        scope: NotebookExportScope,
        notes: List<VerseNote>,
        highlights: List<VerseHighlight>,
        booksById: Map<Int, BibleBook>,
        verseTextsByKey: Map<String, String>,
        translationLabel: String,
        authorName: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                writePdf(
                    scope = scope,
                    notes = notes,
                    highlights = highlights,
                    booksById = booksById,
                    verseTextsByKey = verseTextsByKey,
                    translationLabel = translationLabel,
                    authorName = authorName,
                    outputStream = out
                )
            } ?: error("Não foi possível abrir o destino selecionado.")
        }
    }

    suspend fun exportToShareableFileUri(
        context: Context,
        scope: NotebookExportScope,
        notes: List<VerseNote>,
        highlights: List<VerseHighlight>,
        booksById: Map<Int, BibleBook>,
        verseTextsByKey: Map<String, String>,
        translationLabel: String,
        authorName: String = ""
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val suffix = when (scope) {
                NotebookExportScope.ALL -> "completo"
                NotebookExportScope.NOTES_ONLY -> "anotacoes"
                NotebookExportScope.HIGHLIGHTS_ONLY -> "destaques"
            }
            val file = File(exportsDir, "caderno_emet_${suffix}.pdf")
            FileOutputStream(file).use { out ->
                writePdf(
                    scope = scope,
                    notes = notes,
                    highlights = highlights,
                    booksById = booksById,
                    verseTextsByKey = verseTextsByKey,
                    translationLabel = translationLabel,
                    authorName = authorName,
                    outputStream = out
                )
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    private fun writePdf(
        scope: NotebookExportScope,
        notes: List<VerseNote>,
        highlights: List<VerseHighlight>,
        booksById: Map<Int, BibleBook>,
        verseTextsByKey: Map<String, String>,
        translationLabel: String,
        authorName: String,
        outputStream: OutputStream
    ) {
        val document = PdfDocument()
        try {
            val writer = NotebookPageWriter(document)
            val includeNotes = scope == NotebookExportScope.ALL || scope == NotebookExportScope.NOTES_ONLY
            val includeHighlights = scope == NotebookExportScope.ALL || scope == NotebookExportScope.HIGHLIGHTS_ONLY

            val sortedNotes = notes.sortedWith(compareBy({ it.bookId }, { it.chapter }, { it.verse }, { it.updatedAt }))
            val sortedHighlights = highlights.sortedWith(compareBy({ it.bookId }, { it.chapter }, { it.verse }))

            val cleanAuthor = authorName.trim()
            val subtitle = buildString {
                append("Escopo: ${scope.label}")
                if (cleanAuthor.isNotBlank()) append("  •  Autor: $cleanAuthor")
                if (includeNotes) append("  •  ${sortedNotes.size} anotações")
                if (includeHighlights) append("  •  ${sortedHighlights.size} destaques")
                if (translationLabel.isNotBlank()) append("  •  Texto: $translationLabel")
            }

            writer.drawCoverHeader(
                title = "Caderno de Estudos Bíblicos",
                subtitle = subtitle
            )

            if (includeNotes) {
                writer.drawSectionHeading("ANOTAÇÕES EXEGÉTICAS POR PASSAGEM (${sortedNotes.size})")
                if (sortedNotes.isEmpty()) {
                    writer.drawRichBlock("Nenhuma anotação registrada até o momento.")
                } else {
                    sortedNotes.forEach { note ->
                        val bookName = booksById[note.bookId]?.name ?: "Livro ${note.bookId}"
                        val refLabel = "$bookName ${note.chapter}:${note.verse}"
                        val verseKey = makeVerseKey(note.bookId, note.chapter, note.verse)
                        val verseText = verseTextsByKey[verseKey]
                        writer.drawEntryHeading(
                            refLabel = refLabel,
                            title = note.title.ifBlank { "Nota de Estudo" },
                            tags = note.tags
                        )
                        if (!verseText.isNullOrBlank()) {
                            writer.drawScriptureQuote("“$verseText”")
                        }
                        writer.drawRichBlock(note.contentRich)
                        writer.drawEntryDivider()
                    }
                }
            }

            if (includeHighlights) {
                writer.drawSectionHeading("DESTAQUES TEMÁTICOS (${sortedHighlights.size})")
                if (sortedHighlights.isEmpty()) {
                    writer.drawRichBlock("Nenhum destaque temático salvo até o momento.")
                } else {
                    val grouped = sortedHighlights.groupBy { HighlightTheme.fromId(it.themeId) ?: HighlightTheme.PROMESSA }
                    HighlightTheme.entries.forEach { theme ->
                        val items = grouped[theme].orEmpty()
                        if (items.isNotEmpty()) {
                            writer.drawThemeBand(
                                label = "${theme.label.uppercase(Locale.ROOT)} (${items.size})",
                                description = theme.description
                            )
                            items.forEach { hl ->
                                val bookName = booksById[hl.bookId]?.name ?: "Livro ${hl.bookId}"
                                val refLabel = "$bookName ${hl.chapter}:${hl.verse}"
                                val verseText = verseTextsByKey[hl.verseKey].orEmpty()
                                writer.drawHighlightRow(refLabel, verseText)
                            }
                            writer.addSpacing(8f)
                        }
                    }
                }
            }

            writer.finishCurrentPage()
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    private class NotebookPageWriter(private val document: PdfDocument) {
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
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A611C")
            textSize = 10.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        private val entryTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141B29")
            textSize = 13f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        private val refBadgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F6457")
            textSize = 9.8f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.6f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10.2f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6A85A")
            strokeWidth = 1.3f
        }
        private val subtleDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.9f
        }
        private val quoteBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6A85A")
            strokeWidth = 2.8f
        }
        private val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8F5EE")
        }
        private val themeBandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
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
            c.drawLine(MARGIN_H, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN_H, PAGE_HEIGHT - 36f, subtleDividerPaint)
            c.drawText("Emet · Caderno de Estudos ($dateStr)", MARGIN_H, PAGE_HEIGHT - 22f, footerPaint)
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

        fun drawCoverHeader(title: String, subtitle: String) {
            val titleLayout = staticLayout(title, titlePaint, CONTENT_WIDTH - 24)
            val subLayout = staticLayout(subtitle, subtitlePaint, CONTENT_WIDTH - 24)
            val boxHeight = 32f + titleLayout.height + subLayout.height + 22f
            ensureSpace(boxHeight + 14f)
            val c = requireCanvas()
            val rect = RectF(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY + boxHeight)
            c.drawRoundRect(rect, 8f, 8f, headerBgPaint)
            c.drawLine(MARGIN_H, cursorY, MARGIN_H, cursorY + boxHeight, quoteBarPaint)

            var innerY = cursorY + 18f
            c.drawText("EMET · CADERNO DE ESTUDO E EXEGESE", MARGIN_H + 14f, innerY, sectionPaint)
            innerY += 8f
            drawLayout(titleLayout, MARGIN_H + 14f, innerY)
            innerY += titleLayout.height + 6f
            drawLayout(subLayout, MARGIN_H + 14f, innerY)
            cursorY += boxHeight + 16f
        }

        fun drawSectionHeading(heading: String) {
            ensureSpace(34f)
            val c = requireCanvas()
            cursorY += 4f
            c.drawText(heading, MARGIN_H, cursorY + 12f, sectionPaint)
            cursorY += 18f
            c.drawLine(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY, dividerPaint)
            cursorY += 12f
        }

        fun drawEntryHeading(refLabel: String, title: String, tags: String) {
            val titleLayout = staticLayout(title, entryTitlePaint, CONTENT_WIDTH)
            val metaLine = buildString {
                append(refLabel)
                if (tags.isNotBlank()) append("   •   Etiquetas: $tags")
            }
            val metaLayout = staticLayout(metaLine, refBadgePaint, CONTENT_WIDTH)
            ensureSpace(titleLayout.height + metaLayout.height + 24f)
            drawLayout(metaLayout, MARGIN_H, cursorY)
            cursorY += metaLayout.height + 3f
            drawLayout(titleLayout, MARGIN_H, cursorY)
            cursorY += titleLayout.height + 5f
        }

        fun drawScriptureQuote(quote: String) {
            val layout = staticLayout(quote, quotePaint, CONTENT_WIDTH - 20)
            ensureSpace(layout.height + 10f)
            requireCanvas().drawLine(MARGIN_H + 5f, cursorY, MARGIN_H + 5f, cursorY + layout.height, quoteBarPaint)
            drawLayout(layout, MARGIN_H + 16f, cursorY)
            cursorY += layout.height + 7f
        }

        fun drawEntryDivider() {
            cursorY += 6f
            ensureSpace(12f)
            requireCanvas().drawLine(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY, subtleDividerPaint)
            cursorY += 10f
        }

        fun drawThemeBand(label: String, description: String) {
            ensureSpace(34f)
            val c = requireCanvas()
            val rect = RectF(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY + 26f)
            c.drawRoundRect(rect, 6f, 6f, themeBandPaint)
            c.drawText("$label — $description", MARGIN_H + 10f, cursorY + 16.5f, sectionPaint)
            cursorY += 32f
        }

        fun drawHighlightRow(refLabel: String, verseText: String) {
            val content = SpannableStringBuilder()
            content.append("$refLabel — ")
            content.setSpan(StyleSpan(Typeface.BOLD), 0, content.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            content.append(verseText.ifBlank { "(Passagem salva no destaque)" })
            val layout = staticLayout(content, bodyPaint, CONTENT_WIDTH - 12)
            ensureSpace(layout.height + 8f)
            requireCanvas().drawLine(MARGIN_H + 3f, cursorY + 2f, MARGIN_H + 3f, cursorY + layout.height - 2f, quoteBarPaint)
            drawLayout(layout, MARGIN_H + 12f, cursorY)
            cursorY += layout.height + 6f
        }

        fun drawRichBlock(raw: String) {
            for (line in raw.lines()) {
                val trimmed = line.trim()
                if (trimmed.isEmpty()) {
                    cursorY += 5f
                    continue
                }
                when {
                    trimmed.startsWith("### ") -> {
                        val content = trimmed.removePrefix("### ")
                        val layout = staticLayout(parseSpannable(content), entryTitlePaint, CONTENT_WIDTH)
                        ensureSpace(layout.height + 8f)
                        drawLayout(layout, MARGIN_H, cursorY)
                        cursorY += layout.height + 5f
                    }
                    trimmed.startsWith("> ") -> {
                        val content = trimmed.removePrefix("> ")
                        val layout = staticLayout(parseSpannable(content), quotePaint, CONTENT_WIDTH - 20)
                        ensureSpace(layout.height + 10f)
                        requireCanvas().drawLine(MARGIN_H + 5f, cursorY, MARGIN_H + 5f, cursorY + layout.height, quoteBarPaint)
                        drawLayout(layout, MARGIN_H + 16f, cursorY)
                        cursorY += layout.height + 6f
                    }
                    trimmed.startsWith("- ") || trimmed.startsWith("• ") -> {
                        val content = trimmed.drop(2)
                        val spanned = SpannableStringBuilder("•  ").append(parseSpannable(content))
                        val layout = staticLayout(spanned, bodyPaint, CONTENT_WIDTH - 12)
                        ensureSpace(layout.height + 6f)
                        drawLayout(layout, MARGIN_H + 10f, cursorY)
                        cursorY += layout.height + 4f
                    }
                    else -> {
                        val layout = staticLayout(parseSpannable(trimmed), bodyPaint, CONTENT_WIDTH)
                        ensureSpace(layout.height + 6f)
                        drawLayout(layout, MARGIN_H, cursorY)
                        cursorY += layout.height + 5f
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
                .setLineSpacing(2.2f, 1.15f)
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
}

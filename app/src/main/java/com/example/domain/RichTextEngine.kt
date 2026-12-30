package com.example.domain

import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberGoldPrimary
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.HighlightPromiseBg
import com.example.ui.theme.ScholarMonoFamily
import com.example.ui.theme.SereneTealSecondary
import com.example.ui.theme.SoftMistText

enum class RichFormatAction(val shortLabel: String, val description: String) {
    BOLD("B", "Negrito"),
    ITALIC("I", "Itálico"),
    UNDERLINE("U", "Sublinhado"),
    HIGHLIGHT("Dest.", "Marca-texto"),
    HEADING("H", "Subtítulo"),
    BULLET("•", "Lista"),
    QUOTE("“ ”", "Citação"),
    STRONG("Strong", "Código Strong")
}

object RichTextEngine {

    fun applyFormat(value: TextFieldValue, action: RichFormatAction): TextFieldValue {
        val text = value.text
        val selStart = minOf(value.selection.start, value.selection.end).coerceIn(0, text.length)
        val selEnd = maxOf(value.selection.start, value.selection.end).coerceIn(0, text.length)
        val selected = text.substring(selStart, selEnd)

        return when (action) {
            RichFormatAction.BOLD -> wrapSelection(text, selStart, selEnd, selected, "**", "**", "texto em negrito")
            RichFormatAction.ITALIC -> wrapSelection(text, selStart, selEnd, selected, "*", "*", "itálico")
            RichFormatAction.UNDERLINE -> wrapSelection(text, selStart, selEnd, selected, "__", "__", "sublinhado")
            RichFormatAction.HIGHLIGHT -> wrapSelection(text, selStart, selEnd, selected, "==", "==", "destaque")
            RichFormatAction.STRONG -> wrapSelection(text, selStart, selEnd, selected, "`", "`", "G3056")
            RichFormatAction.HEADING -> prefixLine(text, selStart, selEnd, "### ")
            RichFormatAction.BULLET -> prefixLine(text, selStart, selEnd, "- ")
            RichFormatAction.QUOTE -> prefixLine(text, selStart, selEnd, "> ")
        }
    }

    private fun wrapSelection(
        text: String,
        start: Int,
        end: Int,
        selected: String,
        prefix: String,
        suffix: String,
        placeholder: String
    ): TextFieldValue {
        val inner = selected.ifEmpty { placeholder }
        val replacement = "$prefix$inner$suffix"
        val newText = text.replaceRange(start, end, replacement)
        val newCursorStart = start + prefix.length
        val newCursorEnd = newCursorStart + inner.length
        return TextFieldValue(
            text = newText,
            selection = if (selected.isEmpty()) TextRange(newCursorStart, newCursorEnd) else TextRange(newCursorEnd + suffix.length)
        )
    }

    private fun prefixLine(
        text: String,
        start: Int,
        end: Int,
        linePrefix: String
    ): TextFieldValue {
        val lineStart = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
        val newText = if (text.substring(lineStart).startsWith(linePrefix)) {
            text.removeRange(lineStart, lineStart + linePrefix.length)
        } else {
            text.substring(0, lineStart) + linePrefix + text.substring(lineStart)
        }
        val delta = newText.length - text.length
        return TextFieldValue(
            text = newText,
            selection = TextRange((end + delta).coerceIn(0, newText.length))
        )
    }

    /**
     * Unified Compose annotated string rendering.
     * Tokens (==highlight==, **bold**, *italic*, __underline__, `code`) receive targeted styles
     * without blanket overrides, guaranteeing identical rendering even on the first line.
     */
    fun renderAnnotated(
        raw: String,
        baseTextColor: Color,
        primaryAccent: Color = AmberGoldPrimary,
        secondaryAccent: Color = SereneTealSecondary,
        highlightBg: Color = HighlightPromiseBg
    ): AnnotatedString = buildAnnotatedString {
        val lines = raw.lines()
        lines.forEachIndexed { index, rawLine ->
            val trimmed = rawLine.trimStart()
            when {
                trimmed.startsWith("### ") -> {
                    val content = trimmed.removePrefix("### ")
                    val start = length
                    appendInlineTokens(content, primaryAccent, secondaryAccent, highlightBg, primaryAccent)
                    addStyle(
                        SpanStyle(
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = primaryAccent
                        ),
                        start,
                        length
                    )
                }
                trimmed.startsWith("> ") -> {
                    val content = trimmed.removePrefix("> ")
                    val start = length
                    append("❝ ")
                    appendInlineTokens(content, primaryAccent, secondaryAccent, highlightBg, SoftMistText)
                    append(" ❞")
                    addStyle(
                        SpanStyle(
                            fontFamily = EditorialSerifFamily,
                            fontStyle = FontStyle.Italic,
                            color = SoftMistText
                        ),
                        start,
                        length
                    )
                }
                trimmed.startsWith("- ") || trimmed.startsWith("• ") || (trimmed.startsWith("* ") && !trimmed.startsWith("**")) -> {
                    val content = trimmed.drop(2)
                    val bulletStart = length
                    append("  ◆  ")
                    addStyle(SpanStyle(color = primaryAccent, fontWeight = FontWeight.Bold), bulletStart, length)
                    appendInlineTokens(content, primaryAccent, secondaryAccent, highlightBg, baseTextColor)
                }
                else -> {
                    appendInlineTokens(rawLine, primaryAccent, secondaryAccent, highlightBg, baseTextColor)
                }
            }
            if (index < lines.lastIndex) append("\n")
        }
    }

    private fun AnnotatedString.Builder.appendInlineTokens(
        line: String,
        primaryAccent: Color,
        secondaryAccent: Color,
        highlightBg: Color,
        defaultTextColor: Color,
        inheritedStyle: SpanStyle = SpanStyle(color = defaultTextColor),
        depth: Int = 0
    ) {
        if (depth >= 3) {
            val start = length
            append(line)
            addStyle(inheritedStyle, start, length)
            return
        }
        val pattern = Regex("""(\*\*.*?\*\*|__.*?__|==.*?==|`.*?`|\*[^*\n]+?\*)""")
        var cursor = 0
        for (match in pattern.findAll(line)) {
            if (match.range.first > cursor) {
                val plainText = line.substring(cursor, match.range.first)
                val start = length
                append(plainText)
                addStyle(inheritedStyle, start, length)
            }
            val token = match.value
            when {
                token.startsWith("**") && token.endsWith("**") && token.length > 4 -> {
                    appendInlineTokens(
                        line = token.substring(2, token.length - 2),
                        primaryAccent = primaryAccent,
                        secondaryAccent = secondaryAccent,
                        highlightBg = highlightBg,
                        defaultTextColor = defaultTextColor,
                        inheritedStyle = inheritedStyle.merge(SpanStyle(fontWeight = FontWeight.Bold)),
                        depth = depth + 1
                    )
                }
                token.startsWith("__") && token.endsWith("__") && token.length > 4 -> {
                    appendInlineTokens(
                        line = token.substring(2, token.length - 2),
                        primaryAccent = primaryAccent,
                        secondaryAccent = secondaryAccent,
                        highlightBg = highlightBg,
                        defaultTextColor = defaultTextColor,
                        inheritedStyle = inheritedStyle.merge(SpanStyle(textDecoration = TextDecoration.Underline)),
                        depth = depth + 1
                    )
                }
                token.startsWith("==") && token.endsWith("==") && token.length > 4 -> {
                    appendInlineTokens(
                        line = token.substring(2, token.length - 2),
                        primaryAccent = primaryAccent,
                        secondaryAccent = secondaryAccent,
                        highlightBg = highlightBg,
                        defaultTextColor = defaultTextColor,
                        inheritedStyle = inheritedStyle.merge(
                            SpanStyle(
                                background = highlightBg,
                                color = primaryAccent,
                                fontWeight = FontWeight.Bold
                            )
                        ),
                        depth = depth + 1
                    )
                }
                token.startsWith("`") && token.endsWith("`") && token.length > 2 -> {
                    val inner = token.substring(1, token.length - 1)
                    val start = length
                    append(" $inner ")
                    addStyle(
                        inheritedStyle.merge(
                            SpanStyle(
                                fontFamily = ScholarMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryAccent,
                                background = Color(0xFF16312C),
                                fontSize = 12.sp
                            )
                        ),
                        start,
                        length
                    )
                }
                token.startsWith("*") && token.endsWith("*") && token.length > 2 -> {
                    appendInlineTokens(
                        line = token.substring(1, token.length - 1),
                        primaryAccent = primaryAccent,
                        secondaryAccent = secondaryAccent,
                        highlightBg = highlightBg,
                        defaultTextColor = defaultTextColor,
                        inheritedStyle = inheritedStyle.merge(SpanStyle(fontStyle = FontStyle.Italic)),
                        depth = depth + 1
                    )
                }
                else -> {
                    val start = length
                    append(token)
                    addStyle(inheritedStyle, start, length)
                }
            }
            cursor = match.range.last + 1
        }
        if (cursor < line.length) {
            val plainText = line.substring(cursor)
            val start = length
            append(plainText)
            addStyle(inheritedStyle, start, length)
        }
    }

    /**
     * Unified Spannable parsing for PDF text rendering (StaticLayout / TextPaint).
     * Matches the visual behavior of renderAnnotated: ==highlight== gets background & amber color,
     * `code` gets monospace & teal color, bold/italic/underline get exact corresponding spans.
     */
    fun parseSpannable(
        line: String,
        highlightBgColor: Int = AndroidColor.parseColor("#FFF0C2"),
        highlightTextColor: Int = AndroidColor.parseColor("#8A611C"),
        strongTextColor: Int = AndroidColor.parseColor("#0F6457"),
        strongBgColor: Int = AndroidColor.parseColor("#E6F4F1")
    ): CharSequence {
        val builder = SpannableStringBuilder()
        appendSpannableTokens(
            builder = builder,
            line = line,
            highlightBgColor = highlightBgColor,
            highlightTextColor = highlightTextColor,
            strongTextColor = strongTextColor,
            strongBgColor = strongBgColor,
            depth = 0
        )
        return builder
    }

    private fun appendSpannableTokens(
        builder: SpannableStringBuilder,
        line: String,
        highlightBgColor: Int,
        highlightTextColor: Int,
        strongTextColor: Int,
        strongBgColor: Int,
        depth: Int
    ) {
        if (depth >= 3) {
            builder.append(line)
            return
        }
        val pattern = Regex("""(\*\*.*?\*\*|__.*?__|==.*?==|`.*?`|\*[^*\n]+?\*)""")
        var cursor = 0
        for (match in pattern.findAll(line)) {
            if (match.range.first > cursor) {
                builder.append(line.substring(cursor, match.range.first))
            }
            val token = match.value
            val start = builder.length
            when {
                token.startsWith("**") && token.endsWith("**") && token.length > 4 -> {
                    appendSpannableTokens(builder, token.substring(2, token.length - 2), highlightBgColor, highlightTextColor, strongTextColor, strongBgColor, depth + 1)
                    builder.setSpan(StyleSpan(Typeface.BOLD), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                token.startsWith("__") && token.endsWith("__") && token.length > 4 -> {
                    appendSpannableTokens(builder, token.substring(2, token.length - 2), highlightBgColor, highlightTextColor, strongTextColor, strongBgColor, depth + 1)
                    builder.setSpan(UnderlineSpan(), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                token.startsWith("==") && token.endsWith("==") && token.length > 4 -> {
                    appendSpannableTokens(builder, token.substring(2, token.length - 2), highlightBgColor, highlightTextColor, strongTextColor, strongBgColor, depth + 1)
                    builder.setSpan(BackgroundColorSpan(highlightBgColor), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(ForegroundColorSpan(highlightTextColor), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(StyleSpan(Typeface.BOLD), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                token.startsWith("`") && token.endsWith("`") && token.length > 2 -> {
                    val inner = token.substring(1, token.length - 1)
                    builder.append(" $inner ")
                    builder.setSpan(TypefaceSpan("monospace"), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(ForegroundColorSpan(strongTextColor), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(BackgroundColorSpan(strongBgColor), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(StyleSpan(Typeface.BOLD), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                token.startsWith("*") && token.endsWith("*") && token.length > 2 -> {
                    appendSpannableTokens(builder, token.substring(1, token.length - 1), highlightBgColor, highlightTextColor, strongTextColor, strongBgColor, depth + 1)
                    builder.setSpan(StyleSpan(Typeface.ITALIC), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                else -> builder.append(token)
            }
            cursor = match.range.last + 1
        }
        if (cursor < line.length) {
            builder.append(line.substring(cursor))
        }
    }

    fun stripMarkupForPlainText(raw: String): String {
        return raw
            .replace(Regex("""^###\s+""", RegexOption.MULTILINE), "")
            .replace(Regex("""^>\s+""", RegexOption.MULTILINE), "“")
            .replace(Regex("""^[-*•]\s+""", RegexOption.MULTILINE), "")
            .replace(Regex("""\*\*(.*?)\*\*"""), "$1")
            .replace(Regex("""__(.*?)__"""), "$1")
            .replace(Regex("""==(.*?)=="""), "$1")
            .replace(Regex("""`(.*?)`"""), "[$1]")
            .replace(Regex("""\*([^*\n]+?)\*"""), "$1")
    }
}

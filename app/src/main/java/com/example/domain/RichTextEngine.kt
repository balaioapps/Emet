package com.example.domain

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
                    appendInlineTokens(content, primaryAccent, secondaryAccent, highlightBg)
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
                    appendInlineTokens(content, primaryAccent, secondaryAccent, highlightBg)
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
                trimmed.startsWith("- ") || trimmed.startsWith("• ") -> {
                    val content = trimmed.drop(2)
                    val bulletStart = length
                    append("  ◆  ")
                    addStyle(SpanStyle(color = primaryAccent, fontWeight = FontWeight.Bold), bulletStart, length)
                    val contentStart = length
                    appendInlineTokens(content, primaryAccent, secondaryAccent, highlightBg)
                    addStyle(SpanStyle(color = baseTextColor), contentStart, length)
                }
                else -> {
                    val start = length
                    appendInlineTokens(rawLine, primaryAccent, secondaryAccent, highlightBg)
                    addStyle(SpanStyle(color = baseTextColor), start, length)
                }
            }
            if (index < lines.lastIndex) append("\n")
        }
    }

    private fun AnnotatedString.Builder.appendInlineTokens(
        line: String,
        primaryAccent: Color,
        secondaryAccent: Color,
        highlightBg: Color
    ) {
        val pattern = Regex("""(\*\*.*?\*\*|__.*?__|==.*?==|`.*?`|\*[^*\n]+?\*)""")
        var cursor = 0
        for (match in pattern.findAll(line)) {
            if (match.range.first > cursor) {
                append(line.substring(cursor, match.range.first))
            }
            val token = match.value
            val start = length
            when {
                token.startsWith("**") && token.endsWith("**") -> {
                    append(token.substring(2, token.length - 2))
                    addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
                }
                token.startsWith("__") && token.endsWith("__") -> {
                    append(token.substring(2, token.length - 2))
                    addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, length)
                }
                token.startsWith("==") && token.endsWith("==") -> {
                    append(token.substring(2, token.length - 2))
                    addStyle(
                        SpanStyle(
                            background = highlightBg,
                            color = primaryAccent,
                            fontWeight = FontWeight.Medium
                        ),
                        start,
                        length
                    )
                }
                token.startsWith("`") && token.endsWith("`") -> {
                    append(" ${token.substring(1, token.length - 1)} ")
                    addStyle(
                        SpanStyle(
                            fontFamily = ScholarMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = secondaryAccent,
                            background = Color(0xFF16312C),
                            fontSize = 12.sp
                        ),
                        start,
                        length
                    )
                }
                token.startsWith("*") && token.endsWith("*") -> {
                    append(token.substring(1, token.length - 1))
                    addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
                }
                else -> append(token)
            }
            cursor = match.range.last + 1
        }
        if (cursor < line.length) {
            append(line.substring(cursor))
        }
    }

    fun stripMarkupForPlainText(raw: String): String {
        return raw
            .replace(Regex("""^###\s+""", RegexOption.MULTILINE), "")
            .replace(Regex("""^>\s+""", RegexOption.MULTILINE), "“")
            .replace(Regex("""\*\*(.*?)\*\*"""), "$1")
            .replace(Regex("""__(.*?)__"""), "$1")
            .replace(Regex("""==(.*?)=="""), "$1")
            .replace(Regex("""`(.*?)`"""), "[$1]")
            .replace(Regex("""\*([^*\n]+?)\*"""), "$1")
    }
}

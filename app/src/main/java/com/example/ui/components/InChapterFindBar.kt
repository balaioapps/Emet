package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.model.BibleVerse
import java.text.Normalizer
import java.util.Locale

data class ChapterSearchMatch(
    val verseNumber: Int,
    val occurrenceIndexInVerse: Int,
    val charRange: IntRange
)

/**
 * Accent- and case-insensitive in-chapter text matcher that preserves exact
 * character ranges in the original verse string (supporting both NFC and NFD text).
 */
object InChapterFindEngine {

    private val ptBrLocale = Locale("pt", "BR")

    private fun normalizeQuery(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        for (ch in decomposed) {
            if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString().lowercase(ptBrLocale)
    }

    fun findNormalizedRanges(source: String, rawQuery: String): List<IntRange> {
        val normQuery = normalizeQuery(rawQuery)
        if (normQuery.isEmpty() || source.isEmpty()) return emptyList()

        val normChars = StringBuilder(source.length)
        val origIndices = IntArray(source.length * 2)
        var normLen = 0

        for (i in source.indices) {
            val ch = source[i]
            if (Character.getType(ch) == Character.NON_SPACING_MARK.toInt()) continue
            val decomposed = Normalizer.normalize(ch.toString(), Normalizer.Form.NFD)
            for (d in decomposed) {
                if (Character.getType(d) != Character.NON_SPACING_MARK.toInt()) {
                    val lower = d.lowercase(ptBrLocale)
                    for (lc in lower) {
                        if (normLen < origIndices.size) {
                            normChars.append(lc)
                            origIndices[normLen] = i
                            normLen++
                        }
                    }
                }
            }
        }

        if (normLen < normQuery.length) return emptyList()
        val normText = normChars.toString()
        val ranges = mutableListOf<IntRange>()
        var searchFrom = 0
        while (searchFrom <= normText.length - normQuery.length) {
            val found = normText.indexOf(normQuery, searchFrom)
            if (found < 0) break
            val startOrig = origIndices[found]
            var endOrig = origIndices[found + normQuery.length - 1]
            while (endOrig + 1 < source.length &&
                Character.getType(source[endOrig + 1]) == Character.NON_SPACING_MARK.toInt()
            ) {
                endOrig++
            }
            ranges.add(startOrig..endOrig)
            searchFrom = found + normQuery.length
        }
        return ranges
    }

    fun findChapterMatches(verses: List<BibleVerse>, rawQuery: String): List<ChapterSearchMatch> {
        if (rawQuery.trim().isEmpty()) return emptyList()
        val all = mutableListOf<ChapterSearchMatch>()
        for (verse in verses) {
            val ranges = findNormalizedRanges(verse.text, rawQuery)
            ranges.forEachIndexed { occIdx, range ->
                all.add(
                    ChapterSearchMatch(
                        verseNumber = verse.verse,
                        occurrenceIndexInVerse = occIdx,
                        charRange = range
                    )
                )
            }
        }
        return all
    }
}

fun AnnotatedString.Builder.appendChapterTextWithFindHighlight(
    text: String,
    query: String,
    activeOccurrenceIndex: Int?,
    matchBg: Color,
    matchText: Color,
    activeMatchBg: Color,
    activeMatchText: Color
) {
    val ranges = InChapterFindEngine.findNormalizedRanges(text, query)
    if (ranges.isEmpty()) {
        append(text)
        return
    }
    var cursor = 0
    ranges.forEachIndexed { occIdx, range ->
        val start = range.first.coerceIn(0, text.length)
        val endExclusive = (range.last + 1).coerceIn(start, text.length)
        if (start > cursor) {
            append(text.substring(cursor, start))
        }
        val isActive = activeOccurrenceIndex == occIdx
        withStyle(
            SpanStyle(
                background = if (isActive) activeMatchBg else matchBg,
                color = if (isActive) activeMatchText else matchText,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
            )
        ) {
            append(text.substring(start, endExclusive))
        }
        cursor = endExclusive
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}

@Composable
fun buildHighlightedChapterText(
    text: String,
    query: String,
    activeOccurrenceIndex: Int?
): AnnotatedString {
    val matchBg = MaterialTheme.colorScheme.tertiaryContainer
    val matchText = MaterialTheme.colorScheme.onTertiaryContainer
    val activeMatchBg = MaterialTheme.colorScheme.tertiary
    val activeMatchText = MaterialTheme.colorScheme.onTertiary
    return remember(text, query, activeOccurrenceIndex, matchBg, matchText, activeMatchBg, activeMatchText) {
        if (query.isBlank()) {
            AnnotatedString(text)
        } else {
            buildAnnotatedString {
                appendChapterTextWithFindHighlight(
                    text = text,
                    query = query,
                    activeOccurrenceIndex = activeOccurrenceIndex,
                    matchBg = matchBg,
                    matchText = matchText,
                    activeMatchBg = activeMatchBg,
                    activeMatchText = activeMatchText
                )
            }
        }
    }
}

/**
 * Compact editorial Find-in-Chapter bar displayed directly below the Bible Reader header.
 * Supports accent-insensitive live matching, Up/Down jumping, verse indicator, and a
 * fallback jump to whole-Bible search when no matches exist in the open chapter.
 */
@Composable
fun InChapterFindBar(
    chapterLabel: String,
    query: String,
    onQueryChange: (String) -> Unit,
    matches: List<ChapterSearchMatch>,
    activeMatchIndex: Int,
    onPreviousMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onOpenGlobalSearch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val trimmedQuery = query.trim()
    val hasMatches = matches.isNotEmpty()
    val activeMatch = matches.getOrNull(activeMatchIndex)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("in_chapter_find_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        1.dp,
                        if (trimmedQuery.isNotEmpty() && !hasMatches) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FindInPage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Localizar em $chapterLabel...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = MaterialTheme.typography.bodyMedium.fontSize
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        if (hasMatches) onNextMatch()
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("chapter_find_input")
                            )
                        }

                        if (trimmedQuery.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (hasMatches) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                }
                            ) {
                                Text(
                                    text = if (hasMatches && activeMatch != null) {
                                        "${activeMatchIndex + 1}/${matches.size} · v.${activeMatch.verseNumber}"
                                    } else {
                                        "0/0"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasMatches) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                        .testTag("chapter_find_counter")
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onPreviousMatch,
                    enabled = hasMatches,
                    modifier = Modifier.testTag("chapter_find_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Ocorrência anterior",
                        tint = if (hasMatches) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        }
                    )
                }

                IconButton(
                    onClick = onNextMatch,
                    enabled = hasMatches,
                    modifier = Modifier.testTag("chapter_find_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Próxima ocorrência",
                        tint = if (hasMatches) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        }
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("chapter_find_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Fechar localização no capítulo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (trimmedQuery.length >= 2 && !hasMatches) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Nenhuma ocorrência em $chapterLabel.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onOpenGlobalSearch,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chapter_find_global_fallback_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Buscar na Bíblia", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

package com.example.ui.screens

import com.example.ui.components.FullScreenModalSurface

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.OutlineWithTopics
import com.example.data.model.PassageHistoryEntry
import com.example.data.model.VerseBookmark
import com.example.data.model.VerseVersionComparison
import com.example.domain.LexicalDiffEngine
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.viewmodel.ChapterComparatorState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryAndBookmarksSheet(
    history: List<PassageHistoryEntry>,
    bookmarks: List<VerseBookmark>,
    booksById: Map<Int, BibleBook>,
    translationsById: Map<String, BibleTranslation>,
    currentBookId: Int,
    currentChapter: Int,
    isCurrentChapterBookmarked: Boolean,
    onToggleCurrentChapterBookmark: () -> Unit,
    onJumpToPassage: (Int, Int, Int?) -> Unit,
    onClearHistory: () -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Histórico, 1 = Favoritos
    val timeFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR")) }

    FullScreenModalSurface(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Histórico e Favoritos",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(
                        onClick = onToggleCurrentChapterBookmark,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("sheet_toggle_chapter_bookmark")
                    ) {
                        Icon(
                            imageVector = if (isCurrentChapterBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isCurrentChapterBookmarked) "Cap. favoritado" else "Favoritar cap.",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_history_bookmarks_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar histórico e favoritos"
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Histórico (${history.size})") },
                    modifier = Modifier.testTag("history_tab_chip")
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Favoritos (${bookmarks.size})") },
                    modifier = Modifier.testTag("bookmarks_tab_chip")
                )
            }

            if (activeTab == 0) {
                if (history.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onClearHistory,
                            modifier = Modifier.testTag("clear_history_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Limpar histórico")
                        }
                    }
                }
                if (history.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Seu histórico de passagens visitadas aparecerá aqui automaticamente.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(history, key = { it.id }) { entry ->
                            val bookName = booksById[entry.bookId]?.name ?: "Livro ${entry.bookId}"
                            val transShort = translationsById[entry.translationId]?.shortName
                            val isCurrent = entry.bookId == currentBookId && entry.chapter == currentChapter
                            Surface(
                                onClick = {
                                    onJumpToPassage(entry.bookId, entry.chapter, entry.verse.takeIf { it > 0 })
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (entry.verse > 0) "$bookName ${entry.chapter}:${entry.verse}" else "$bookName ${entry.chapter}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = buildString {
                                                append(timeFmt.format(Date(entry.visitedAt)))
                                                if (!transShort.isNullOrBlank()) append(" · $transShort")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Abrir passagem",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (bookmarks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nenhum favorito salvo ainda. Marque capítulos ou versículos para acesso rápido.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(bookmarks, key = { it.verseKey }) { bm ->
                            val bookName = booksById[bm.bookId]?.name ?: "Livro ${bm.bookId}"
                            val label = if (bm.verse > 0) "$bookName ${bm.chapter}:${bm.verse}" else "$bookName ${bm.chapter}"
                            Surface(
                                onClick = {
                                    onJumpToPassage(bm.bookId, bm.chapter, bm.verse.takeIf { it > 0 })
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(label, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = bm.label.ifBlank { if (bm.verse > 0) "Versículo favorito" else "Capítulo favorito" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteBookmark(bm.verseKey) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Remover favorito",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Multi-Translation Chapter Comparator (2 to 5 installed versions side-by-side per verse)
 * with toggleable offline lexical diff highlighting, WhatsApp share, Copy, and Send to Outline Tray.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterComparatorModal(
    state: ChapterComparatorState,
    translations: List<BibleTranslation>,
    booksById: Map<Int, BibleBook>,
    outlines: List<OutlineWithTopics>,
    onToggleTranslation: (String) -> Unit,
    onApplyPreset: (List<String>) -> Unit = {},
    onToggleHighlightDiffs: () -> Unit,
    onShareVerseWhatsApp: (BibleVerse, String) -> Unit,
    onCopyVerse: (BibleVerse, String) -> Unit,
    onSendComparisonToOutline: (Long, Int, Int, Int, List<VerseVersionComparison>) -> Unit,
    onDismiss: () -> Unit
) {
    val book = booksById[state.bookId]
    val isOldTestament = (book?.testament ?: "NT") == "AT"
    val relevantTranslations = remember(translations, isOldTestament) {
        translations.filter { t ->
            if (!t.isOriginal) true
            else if (t.id == com.example.data.local.EmetSeedCatalog.WLC_ID) isOldTestament
            else if (t.id == com.example.data.local.EmetSeedCatalog.SBLGNT_ID) !isOldTestament
            else true
        }
    }
    val translationsById = remember(translations) { translations.associateBy { it.id } }
    val comparatorPresets = remember(relevantTranslations) {
        val availableIds = relevantTranslations.map { it.id }.toSet()
        listOf(
            Triple("literal", "Literal · KJF + ARA", listOf("KJF", "ARA")),
            Triple("equilibrio", "Equilíbrio · KJF + NVI", listOf("KJF", "NVI")),
            Triple("dinamica", "Dinâmica · NVI + NTLH + NVT", listOf("NVI", "NTLH", "NVT"))
        ).filter { (_, _, ids) -> ids.all { it in availableIds } }
    }
    var pendingSendVerse by remember { mutableStateOf<Pair<Int, List<VerseVersionComparison>>?>(null) }

    FullScreenModalSurface(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            Icons.Rounded.CompareArrows,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Comparador · ${book?.name ?: "Passagem"} ${state.chapter}",
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Compare de 2 a 5 versões com realce de diferenças.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar comparador")
                }
            }

            // Quick Presets Row
            if (comparatorPresets.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(comparatorPresets, key = { (id, _, _) -> "preset_$id" }) { (id, label, presetIds) ->
                        val isPresetActive = state.selectedTranslationIds.toSet() == presetIds.toSet()
                        FilterChip(
                            selected = isPresetActive,
                            onClick = { onApplyPreset(presetIds) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("comparator_preset_$id")
                        )
                    }
                }
            }

            // Version Selection Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(relevantTranslations, key = { it.id }) { trans ->
                    val selected = trans.id in state.selectedTranslationIds
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleTranslation(trans.id) },
                        label = { Text(trans.shortName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("comparator_version_${trans.id}")
                    )
                }
            }

            // Diff Highlight Toggle
            Surface(
                onClick = onToggleHighlightDiffs,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    ) {
                        Text(
                            text = "Realçar diferenças lexicais",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "Destaca palavras que variam em relação à 1ª tradução selecionada.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.highlightDiffs,
                        onCheckedChange = { onToggleHighlightDiffs() },
                        modifier = Modifier.testTag("comparator_diff_switch")
                    )
                }
            }

            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (state.versesByNumber.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nenhum versículo disponível para as traduções selecionadas neste capítulo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val sortedVerseNumbers = remember(state.versesByNumber) { state.versesByNumber.keys.sorted() }
                val diffBg = MaterialTheme.colorScheme.secondaryContainer
                val diffFg = MaterialTheme.colorScheme.onSecondaryContainer

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(sortedVerseNumbers, key = { it }) { verseNum ->
                        val versions = state.versesByNumber[verseNum].orEmpty()
                        val basePortuguese = versions.firstOrNull { !it.translation.isOriginal } ?: versions.firstOrNull()
                        val baseWordSet = remember(basePortuguese?.text, state.highlightDiffs) {
                            if (state.highlightDiffs && basePortuguese != null && !basePortuguese.translation.isOriginal) {
                                LexicalDiffEngine.extractNormalizedWordSet(basePortuguese.text)
                            } else emptySet()
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${book?.name ?: ""} ${state.chapter}:$verseNum",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        val firstVer = versions.firstOrNull()
                                        if (firstVer != null) {
                                            val asVerse = BibleVerse(
                                                translationId = firstVer.translation.id,
                                                bookId = state.bookId,
                                                chapter = state.chapter,
                                                verse = verseNum,
                                                text = firstVer.text
                                            )
                                            IconButton(
                                                onClick = { onCopyVerse(asVerse, firstVer.translation.shortName) }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.ContentCopy,
                                                    contentDescription = "Copiar versículo",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onShareVerseWhatsApp(asVerse, firstVer.translation.shortName) }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Share,
                                                    contentDescription = "Compartilhar no WhatsApp",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { pendingSendVerse = verseNum to versions }
                                        ) {
                                            Icon(
                                                Icons.Rounded.Inbox,
                                                contentDescription = "Enviar comparação para caixinha do esboço",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                val presentIds = versions.map { it.translation.id }.toSet()
                                val missingNames = state.selectedTranslationIds
                                    .filter { it !in presentIds }
                                    .mapNotNull { translationsById[it]?.shortName }
                                if (missingNames.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("comparator_missing_notice_$verseNum")
                                    ) {
                                        Text(
                                            text = "Sem texto em: ${missingNames.joinToString(", ")} (diferença de versificação)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                versions.forEachIndexed { idx, ver ->
                                    if (idx > 0) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                    val isRtl = ver.translation.language == "he"
                                    val isBase = ver.translation.id == basePortuguese?.translation?.id
                                    val annotated = remember(ver.text, baseWordSet, state.highlightDiffs, isBase, ver.translation.isOriginal) {
                                        if (!state.highlightDiffs || isBase || ver.translation.isOriginal || baseWordSet.isEmpty()) {
                                            buildAnnotatedString { append(ver.text) }
                                        } else {
                                            val tokens = LexicalDiffEngine.diffAgainstBase(
                                                candidateText = ver.text,
                                                baseWordSet = baseWordSet,
                                                isOriginalScript = ver.translation.isOriginal
                                            )
                                            buildAnnotatedString {
                                                tokens.forEach { tk ->
                                                    if (tk.isDifferent) {
                                                        withStyle(
                                                            SpanStyle(
                                                                background = diffBg,
                                                                color = diffFg,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                        ) {
                                                            append(tk.text)
                                                        }
                                                    } else {
                                                        append(tk.text)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (ver.translation.isOriginal) {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                            }
                                        ) {
                                            Text(
                                                text = if (isBase && state.highlightDiffs && !ver.translation.isOriginal) "${ver.translation.shortName} · Base" else ver.translation.shortName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (ver.translation.isOriginal) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        CompositionLocalProvider(
                                            LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                                        ) {
                                            Text(
                                                text = annotated,
                                                fontFamily = if (isRtl) MaterialTheme.typography.bodyLarge.fontFamily else EditorialSerifFamily,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingSendVerse?.let { (verseNum, versions) ->
        AlertDialog(
            onDismissRequest = { pendingSendVerse = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Enviar para Caixinha do Esboço") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Comparação de ${book?.name ?: ""} ${state.chapter}:$verseNum (${versions.joinToString(", ") { it.translation.shortName }})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (outlines.isEmpty()) {
                        Text(
                            text = "Nenhum esboço criado ainda. Crie um esboço na aba Esboços.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        outlines.forEach { item ->
                            OutlinedButton(
                                onClick = {
                                    onSendComparisonToOutline(item.outline.id, state.bookId, state.chapter, verseNum, versions)
                                    pendingSendVerse = null
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(item.outline.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingSendVerse = null }) { Text("Fechar") }
            }
        )
    }
}

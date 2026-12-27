package com.example.ui.screens

import com.example.ui.components.FullScreenModalSurface

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OutlineWithTopics
import com.example.data.model.StrongEntry
import com.example.domain.StrongComparisonCatalog
import com.example.domain.StrongComparisonTermSnapshot
import com.example.domain.StrongComparisonUiState
import com.example.domain.StrongCooccurrenceDisplayItem
import kotlinx.coroutines.delay

private enum class StrongPickerSlot { TERM_A, TERM_B }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StrongComparisonSheet(
    state: StrongComparisonUiState,
    outlines: List<OutlineWithTopics>,
    onSelectPair: (codeA: String, codeB: String) -> Unit,
    onChangeTermA: (String) -> Unit,
    onChangeTermB: (String) -> Unit,
    onSwapTerms: () -> Unit,
    onSearchStrong: suspend (String) -> List<StrongEntry>,
    onInspectStrong: (String) -> Unit,
    onJumpToVerse: (bookId: Int, chapter: Int, verse: Int?) -> Unit,
    onSendComparisonToOutline: (outlineId: Long) -> Unit,
    onSendCooccurrenceVerseToOutline: (outlineId: Long, item: StrongCooccurrenceDisplayItem) -> Unit,
    onDismiss: () -> Unit
) {
    var activePickerSlot by remember { mutableStateOf<StrongPickerSlot?>(null) }
    var showSendComparisonDialog by remember { mutableStateOf(false) }
    var pendingCooccurrenceForOutline by remember { mutableStateOf<StrongCooccurrenceDisplayItem?>(null) }
    var showAllCooccurrences by remember(state.termA?.code, state.termB?.code) { mutableStateOf(false) }

    FullScreenModalSurface(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("strong_comparison_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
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
                            imageVector = Icons.Rounded.CompareArrows,
                            contentDescription = "Comparador Semântico",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Comparador Semântico Strong",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Contraste léxico e coocorrência no mesmo versículo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("strong_comparison_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Fechar comparador"
                    )
                }
            }

            if (state.isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
            } else {
                HorizontalDivider(
                    modifier = Modifier.padding(top = 6.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Curated Classic Pairs Carousel
                item(key = "classic_pairs") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "PARES BÍBLICOS CLÁSSICOS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(StrongComparisonCatalog.classicPairs, key = { it.id }) { pair ->
                                val isSelected =
                                    (state.termA?.code.equals(pair.codeA, ignoreCase = true) &&
                                        state.termB?.code.equals(pair.codeB, ignoreCase = true)) ||
                                        (state.termA?.code.equals(pair.codeB, ignoreCase = true) &&
                                            state.termB?.code.equals(pair.codeA, ignoreCase = true))
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onSelectPair(pair.codeA, pair.codeB) },
                                    label = {
                                        Text(
                                            text = pair.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    modifier = Modifier.testTag("classic_pair_${pair.id}")
                                )
                            }
                        }
                    }
                }

                // Side-by-side Term A / Swap / Term B Header Selector
                item(key = "term_slots") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StrongTermSelectorCard(
                            slotLabel = "TERMO A",
                            snapshot = state.termA,
                            isPrimarySlot = true,
                            onClick = { activePickerSlot = StrongPickerSlot.TERM_A },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("comparison_term_a_selector")
                        )

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            IconButton(
                                onClick = onSwapTerms,
                                modifier = Modifier.testTag("comparison_swap_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "Inverter Termo A e Termo B",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        StrongTermSelectorCard(
                            slotLabel = "TERMO B",
                            snapshot = state.termB,
                            isPrimarySlot = false,
                            onClick = { activePickerSlot = StrongPickerSlot.TERM_B },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("comparison_term_b_selector")
                        )
                    }
                }

                val termA = state.termA
                val termB = state.termB
                if (termA != null && termB != null) {
                    // Proportional Frequency Comparison Card
                    item(key = "frequency_bar") {
                        FrequencyComparisonCard(termA = termA, termB = termB)
                    }

                    // Side-by-side Semantic & Glosses Comparison
                    item(key = "semantic_comparison") {
                        SemanticContrastCard(
                            termA = termA,
                            termB = termB,
                            onInspectStrong = { code ->
                                onDismiss()
                                onInspectStrong(code)
                            },
                            onSaveToOutline = { showSendComparisonDialog = true }
                        )
                    }

                    // Co-occurrence Section ("Onde aparecem juntos?")
                    item(key = "cooccurrence_header") {
                        CooccurrenceSectionHeader(
                            state = state,
                            termA = termA,
                            termB = termB
                        )
                    }

                    if (state.isCrossTestamentPair) {
                        item(key = "cross_testament_notice") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Ponte entre Antigo e Novo Testamento",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = "Você está comparando um termo Hebraico (${if (termA.isHebrew) termA.code else termB.code}) com um termo Grego (${if (termA.isHebrew) termB.code else termA.code}). A busca de coocorrência no mesmo versículo funciona entre pares do mesmo testamento (H+H ou G+G).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        }
                    } else if (!state.isLoading && state.cooccurrences.isEmpty()) {
                        item(key = "cooccurrence_empty") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Nenhuma coocorrência no mesmo versículo",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Os códigos ${termA.code} e ${termB.code} não aparecem juntos no mesmo versículo na base interlinear atual. Experimente pares como Graça × Fé (G5485 × G4102) ou Hesed × Emet (H2617 × H571).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else if (state.cooccurrences.isNotEmpty()) {
                        val visibleHits = if (showAllCooccurrences) {
                            state.cooccurrences
                        } else {
                            state.cooccurrences.take(12)
                        }
                        items(
                            items = visibleHits,
                            key = { "cooc_${it.bookId}_${it.chapter}_${it.verse}" }
                        ) { hit ->
                            CooccurrenceVerseCard(
                                hit = hit,
                                codeA = termA.code,
                                codeB = termB.code,
                                onJumpToVerse = {
                                    onDismiss()
                                    onJumpToVerse(hit.bookId, hit.chapter, hit.verse)
                                },
                                onAddToOutline = { pendingCooccurrenceForOutline = hit }
                            )
                        }
                        if (!showAllCooccurrences && state.cooccurrences.size > 12) {
                            item(key = "show_more_cooc") {
                                OutlinedButton(
                                    onClick = { showAllCooccurrences = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("show_all_cooccurrences_button")
                                ) {
                                    Text("Ver todos os ${state.cooccurrences.size} versículos carregados")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Strong Term Search Picker Dialog
    activePickerSlot?.let { slot ->
        StrongTermPickerDialog(
            slotTitle = if (slot == StrongPickerSlot.TERM_A) "Escolher Termo A" else "Escolher Termo B",
            onSearchStrong = onSearchStrong,
            onSelectCode = { selectedCode ->
                if (slot == StrongPickerSlot.TERM_A) {
                    onChangeTermA(selectedCode)
                } else {
                    onChangeTermB(selectedCode)
                }
                activePickerSlot = null
            },
            onDismiss = { activePickerSlot = null }
        )
    }

    // Outline Picker Dialog for Comparison Summary
    if (showSendComparisonDialog) {
        ComparisonOutlinePickerDialog(
            title = "Salvar Comparativo no Esboço",
            subtitle = "${state.termA?.code.orEmpty()} × ${state.termB?.code.orEmpty()}",
            outlines = outlines,
            onSelectOutline = { outlineId ->
                onSendComparisonToOutline(outlineId)
                showSendComparisonDialog = false
            },
            onDismiss = { showSendComparisonDialog = false }
        )
    }

    // Outline Picker Dialog for a Co-occurrence Verse
    pendingCooccurrenceForOutline?.let { hit ->
        ComparisonOutlinePickerDialog(
            title = "Enviar Coocorrência ao Esboço",
            subtitle = "${hit.referenceLabel} (${state.termA?.code.orEmpty()} + ${state.termB?.code.orEmpty()})",
            outlines = outlines,
            onSelectOutline = { outlineId ->
                onSendCooccurrenceVerseToOutline(outlineId, hit)
                pendingCooccurrenceForOutline = null
            },
            onDismiss = { pendingCooccurrenceForOutline = null }
        )
    }
}

@Composable
private fun StrongTermSelectorCard(
    slotLabel: String,
    snapshot: StrongComparisonTermSnapshot?,
    isPrimarySlot: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isPrimarySlot) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f)
    }
    val accentColor = if (isPrimarySlot) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.tertiary
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = slotLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = snapshot?.code ?: "Escolher",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = snapshot?.displayLemma ?: "—",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = snapshot?.displayTransliteration ?: "Toque para buscar",
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Trocar termo ▾",
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
        }
    }
}

@Composable
private fun FrequencyComparisonCard(
    termA: StrongComparisonTermSnapshot,
    termB: StrongComparisonTermSnapshot
) {
    val total = (termA.totalOccurrences + termB.totalOccurrences).coerceAtLeast(1)
    val fracA = (termA.totalOccurrences.toFloat() / total.toFloat()).coerceIn(0.06f, 0.94f)
    val fracB = (1f - fracA).coerceIn(0.06f, 0.94f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FREQUÊNCIA NAS ESCRITURAS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${termA.totalOccurrences}× vs ${termB.totalOccurrences}×",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(fracA)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary)
                )
                Box(
                    modifier = Modifier
                        .weight(fracB)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.tertiary)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${termA.code} (${termA.displayTransliteration}): ${termA.totalOccurrences} ocorrências",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${termB.code} (${termB.displayTransliteration}): ${termB.totalOccurrences} ocorrências",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SemanticContrastCard(
    termA: StrongComparisonTermSnapshot,
    termB: StrongComparisonTermSnapshot,
    onInspectStrong: (String) -> Unit,
    onSaveToOutline: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "CONTRASTE SEMÂNTICO E GLOSAS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TermDetailColumn(
                    snapshot = termA,
                    isPrimary = true,
                    modifier = Modifier.weight(1f)
                )
                TermDetailColumn(
                    snapshot = termB,
                    isPrimary = false,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Quick Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onInspectStrong(termA.code) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("comparison_open_term_a"),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Ver ${termA.code}",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { onInspectStrong(termB.code) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("comparison_open_term_b"),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Ver ${termB.code}",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FilledTonalButton(
                onClick = onSaveToOutline,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("comparison_save_to_outline_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar Comparativo na Caixinha do Esboço")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TermDetailColumn(
    snapshot: StrongComparisonTermSnapshot,
    isPrimary: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    val chipBg = if (isPrimary) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!snapshot.entry?.semanticDomain.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = chipBg
            ) {
                Text(
                    text = snapshot.entry?.semanticDomain.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Text(
            text = snapshot.entry?.shortDef?.takeIf { it.isNotBlank() }
                ?: snapshot.theologicalSense?.meaningSummary
                ?: "Definição não disponível localmente.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            lineHeight = 18.sp
        )

        snapshot.theologicalSense?.theologicalInsight?.takeIf { it.isNotBlank() }?.let { insight ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Nuance Teológica",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Text(
                        text = insight,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 17.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (snapshot.topGlosses.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Glosas em PT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    snapshot.topGlosses.take(5).forEach { gloss ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = "${gloss.glossPt} (${gloss.occurrenceCount})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CooccurrenceSectionHeader(
    state: StrongComparisonUiState,
    termA: StrongComparisonTermSnapshot,
    termB: StrongComparisonTermSnapshot
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Rounded.Hub,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = "Onde aparecem juntos na Bíblia",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Coocorrência de ${termA.code} + ${termB.code} no mesmo versículo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (state.canShowCooccurrence) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (state.cooccurrenceTotalCount > 0) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            ) {
                Text(
                    text = "${state.cooccurrenceTotalCount}×",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (state.cooccurrenceTotalCount > 0) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CooccurrenceVerseCard(
    hit: StrongCooccurrenceDisplayItem,
    codeA: String,
    codeB: String,
    onJumpToVerse: () -> Unit,
    onAddToOutline: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cooccurrence_card_${hit.bookId}_${hit.chapter}_${hit.verse}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = hit.referenceLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = hit.translationShortName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Highlighted original term pills for this verse
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = buildString {
                            append(codeA)
                            if (hit.originalTextA.isNotBlank()) append(" · ${hit.originalTextA}")
                            if (hit.glossPtA.isNotBlank()) append(" (“${hit.glossPtA}”)")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = buildString {
                            append(codeB)
                            if (hit.originalTextB.isNotBlank()) append(" · ${hit.originalTextB}")
                            if (hit.glossPtB.isNotBlank()) append(" (“${hit.glossPtB}”)")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (hit.verseText.isNotBlank()) {
                Text(
                    text = hit.verseText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 21.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onJumpToVerse,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ler no capítulo", style = MaterialTheme.typography.labelMedium)
                }
                FilledTonalButton(
                    onClick = onAddToOutline,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Esboço", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun StrongTermPickerDialog(
    slotTitle: String,
    onSearchStrong: suspend (String) -> List<StrongEntry>,
    onSelectCode: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var langFilter by remember { mutableStateOf("ALL") } // ALL, HEBREW, GREEK
    var results by remember { mutableStateOf<List<StrongEntry>>(emptyList()) }
    var isSearching by remember { mutableStateOf(true) }

    LaunchedEffect(query) {
        isSearching = true
        if (query.isNotBlank()) delay(140)
        results = onSearchStrong(query.trim())
        isSearching = false
    }

    val filtered = remember(results, langFilter) {
        when (langFilter) {
            "HEBREW" -> results.filter { it.language == "HEBREW" || it.code.startsWith("H", ignoreCase = true) }
            "GREEK" -> results.filter { it.language == "GREEK" || it.code.startsWith("G", ignoreCase = true) }
            else -> results
        }.take(45)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = slotTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Ex: G5485, H2617, agape, paz...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("strong_picker_search_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL" to "Todos", "HEBREW" to "Hebraico (H)", "GREEK" to "Grego (G)").forEach { (key, label) ->
                        FilterChip(
                            selected = langFilter == key,
                            onClick = { langFilter = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (isSearching) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                } else if (filtered.isEmpty()) {
                    Text(
                        text = "Nenhum termo Strong encontrado para “$query”.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.code }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectCode(entry.code) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (entry.language == "HEBREW") {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        }
                                    ) {
                                        Text(
                                            text = entry.code,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${entry.lemma} · ${entry.transliteration}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (entry.shortDef.isNotBlank()) {
                                            Text(
                                                text = entry.shortDef,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        }
    )
}

@Composable
private fun ComparisonOutlinePickerDialog(
    title: String,
    subtitle: String,
    outlines: List<OutlineWithTopics>,
    onSelectOutline: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (outlines.isEmpty()) {
                    Text(
                        text = "Nenhum esboço criado ainda. Crie um na aba Esboços para salvar estudos diretamente na Caixinha.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    outlines.forEach { item ->
                        Surface(
                            onClick = { onSelectOutline(item.outline.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = item.outline.title.ifBlank { "Esboço sem título" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.outline.baseReference.isNotBlank()) {
                                    Text(
                                        text = item.outline.baseReference,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

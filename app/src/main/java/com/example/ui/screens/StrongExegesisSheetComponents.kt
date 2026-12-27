package com.example.ui.screens

import com.example.ui.components.FullScreenModalSurface

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import com.example.data.model.BibleBook
import com.example.data.model.BibleVerse
import com.example.data.model.CrossReference
import com.example.data.model.HighlightTheme
import com.example.data.model.InterlinearWord
import com.example.data.model.OutlineWithTopics
import com.example.data.model.VerseCommentary
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.data.model.VerseVersionComparison
import com.example.data.repository.EmetRepository
import com.example.data.repository.ImageStudioPreferences
import com.example.domain.ExegeticalFormatter
import com.example.domain.LexicalSenseItem
import com.example.domain.MorphologyDecoder
import com.example.domain.PortugueseTranslator
import com.example.domain.ResolvedVerseCommentary
import com.example.domain.RichTextEngine
import com.example.domain.StrongFamilyCatalog
import com.example.domain.StrongImageInfo
import com.example.domain.StrongTheologicalSense
import com.example.domain.TheologicalAndTskCatalog
import com.example.domain.TheologicalSynthesisPayload
import com.example.domain.TheologicalSynthesisVideoBuilder
import com.example.domain.VerseImageContentMode
import com.example.domain.VerseImageOutputFormat
import com.example.ui.components.RichTextEditorCard
import com.example.ui.components.VerseImageStudioSheet
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ScholarMonoFamily
import com.example.ui.viewmodel.StrongSheetState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrongExegesisSheet(
    detail: StrongSheetState,
    booksById: Map<Int, BibleBook>,
    outlines: List<OutlineWithTopics>,
    onJumpToOccurrence: (Int, Int, Int?) -> Unit,
    onSendTermToOutline: (Long) -> Unit,
    onSendTheologicalSenseToOutline: ((Long, StrongTheologicalSense) -> Unit)? = null,
    onSelectStrongCode: (String) -> Unit = {},
    onFilterByBook: (Int?) -> Unit = {},
    onRetryTranslate: () -> Unit = {},
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onNavigateTrailTo: (Int) -> Unit = {},
    onCompareStrong: ((String) -> Unit)? = null,
    onCreateVideoFromStrong: (() -> Unit)? = null,
    onShowMessage: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    FullScreenModalSurface(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        StrongExegesisPanelContent(
            detail = detail,
            booksById = booksById,
            outlines = outlines,
            onJumpToOccurrence = onJumpToOccurrence,
            onSendTermToOutline = onSendTermToOutline,
            onSendTheologicalSenseToOutline = onSendTheologicalSenseToOutline,
            onSelectStrongCode = onSelectStrongCode,
            onFilterByBook = onFilterByBook,
            onRetryTranslate = onRetryTranslate,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onNavigateTrailTo = onNavigateTrailTo,
            onCompareStrong = onCompareStrong,
            onCreateVideoFromStrong = onCreateVideoFromStrong,
            onShowMessage = onShowMessage,
            onClosePanel = onDismiss,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StrongExegesisPanelContent(
    detail: StrongSheetState,
    booksById: Map<Int, BibleBook>,
    outlines: List<OutlineWithTopics>,
    onJumpToOccurrence: (Int, Int, Int?) -> Unit,
    onSendTermToOutline: (Long) -> Unit,
    onSendTheologicalSenseToOutline: ((Long, StrongTheologicalSense) -> Unit)? = null,
    onSelectStrongCode: (String) -> Unit = {},
    onFilterByBook: (Int?) -> Unit = {},
    onRetryTranslate: () -> Unit = {},
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onNavigateTrailTo: (Int) -> Unit = {},
    onCompareStrong: ((String) -> Unit)? = null,
    onCreateVideoFromStrong: (() -> Unit)? = null,
    onShowMessage: (String) -> Unit = {},
    onClosePanel: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val entry = detail.entry
    val word = detail.clickedWord
    val morph = detail.morphology
    val isHebrew = (entry?.language == "HEBREW") || detail.code.startsWith("H")
    var showOutlines by remember(detail.code) { mutableStateOf(false) }
    var showSenseOutlines by remember(detail.code) { mutableStateOf(false) }
    val theologicalSense = remember(entry, detail.code) {
        TheologicalAndTskCatalog.resolveTheologicalSense(entry, detail.code)
    }
    val scrollState = rememberScrollState()
    var occurrenceDisplayLimit by remember(detail.code, detail.selectedBookFilterId) { mutableIntStateOf(25) }
    LaunchedEffect(detail.code) {
        scrollState.scrollTo(0)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
            .padding(top = if (onClosePanel != null) 12.dp else 0.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // In-sheet Strong Chain Breadcrumb Navigation
        AnimatedVisibility(visible = detail.navigationTrail.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("strong_breadcrumb_trail")
            ) {
                items(detail.navigationTrail.size) { index ->
                    val prevCode = detail.navigationTrail[index]
                    Surface(
                        onClick = { onNavigateTrailTo(index) },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("strong_trail_chip_$index")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (index == detail.navigationTrail.lastIndex) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Voltar para $prevCode",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = prevCode,
                                fontFamily = ScholarMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = "›",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
                item(key = "trail_current") {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = detail.code,
                            fontFamily = ScholarMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Original Lemma Header + Favorite Star + Copy Exegetical Citation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = detail.code,
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = ScholarMonoFamily,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    val headerLanguageLabel = when {
                        morph?.language?.contains("Aramaico", ignoreCase = true) == true -> "ARAMAICO BÍBLICO"
                        isHebrew -> "HEBRAICO BÍBLICO"
                        else -> "GREGO KOINÉ"
                    }
                    Text(
                        text = headerLanguageLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = entry?.lemma ?: word?.lemma ?: word?.originalText ?: detail.code,
                    fontSize = if (isHebrew) 32.sp else 28.sp,
                    lineHeight = if (isHebrew) 42.sp else 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val translitText = (entry?.transliteration ?: word?.transliteration.orEmpty()).trim()
                val pronText = entry?.pronunciation?.trim().orEmpty()
                val showDistinctPronunciation = pronText.isNotBlank() &&
                    !pronText.equals(translitText, ignoreCase = true)
                if (translitText.isNotBlank() || showDistinctPronunciation) {
                    Text(
                        text = buildString {
                            append(translitText)
                            if (showDistinctPronunciation) {
                                if (isNotEmpty()) append("  ·  ")
                                append("/$pronText/")
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!entry?.semanticDomain.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "Domínio Semântico: ${entry.semanticDomain}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("strong_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (isFavorite) "Remover Strong dos favoritos" else "Salvar Strong nos favoritos",
                        tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        val lemmaText = entry?.lemma ?: word?.lemma ?: word?.originalText ?: detail.code
                        val translit = entry?.transliteration ?: word?.transliteration.orEmpty()
                        val formatted = buildString {
                            append("Strong ${detail.code} — $lemmaText")
                            if (translit.isNotBlank()) append(" ($translit)")
                            appendLine()
                            theologicalSense?.let { s ->
                                appendLine("Sentido Teológico (${s.title}): ${s.meaningSummary}")
                                if (s.theologicalInsight.isNotBlank()) appendLine(s.theologicalInsight)
                            }
                            entry?.shortDef?.takeIf { it.isNotBlank() }?.let { def ->
                                appendLine("Definição: ${ExegeticalFormatter.normalizeHtmlPreservingParagraphs(def)}")
                            }
                            morph?.summary?.takeIf { it.isNotBlank() }?.let { m ->
                                appendLine("Morfologia: $m")
                            }
                            if (detail.totalOccurrenceCount > 0) {
                                appendLine("Ocorrências bíblicas: ${detail.totalOccurrenceCount}")
                            }
                        }.trim()
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Ficha Strong ${detail.code}", formatted))
                        onShowMessage("Ficha exegética ${detail.code} copiada!")
                    },
                    modifier = Modifier.testTag("strong_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copiar ficha exegética Strong",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onClosePanel != null) {
                    IconButton(onClick = onClosePanel, modifier = Modifier.testTag("close_strong_side_pane")) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar ficha Strong",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Sentido Teológico Conciso (com ação discreta no cabeçalho, sem botão gigante abaixo)
        if (theologicalSense != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("strong_theological_sense_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "SENTIDO TEOLÓGICO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (onSendTheologicalSenseToOutline != null) {
                            Surface(
                                onClick = { showSenseOutlines = !showSenseOutlines },
                                shape = RoundedCornerShape(999.dp),
                                color = if (showSenseOutlines) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                                },
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("strong_sense_to_outline_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Inbox,
                                        contentDescription = "Enviar Sentido Teológico para Esboço",
                                        tint = if (showSenseOutlines) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "+ Esboço",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (showSenseOutlines) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = theologicalSense.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = theologicalSense.meaningSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (theologicalSense.theologicalInsight.isNotBlank()) {
                        Text(
                            text = theologicalSense.theologicalInsight,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    theologicalSense.applicationOrContext?.takeIf { it.isNotBlank() }?.let { appText ->
                        Text(
                            text = "Aplicação: $appText",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (theologicalSense.testamentConnections.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "CONEXÕES AT ↔ NT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                theologicalSense.testamentConnections.forEach { conn ->
                                    Surface(
                                        onClick = { onJumpToOccurrence(conn.bookId, conn.chapter, conn.verse) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("strong_sense_connection_${conn.bookId}_${conn.chapter}_${conn.verse}")
                                    ) {
                                        Text(
                                            text = "${conn.referenceLabel} · ${conn.relationLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (showSenseOutlines && onSendTheologicalSenseToOutline != null) {
                        OutlineDestinationPickerCard(
                            title = "Guardar Sentido Teológico (${detail.code}) em:",
                            outlines = outlines,
                            createNewLabel = "Criar novo esboço com este sentido teológico",
                            testTagPrefix = "strong_sense_outline",
                            onSelectOutlineId = { targetId ->
                                onSendTheologicalSenseToOutline(targetId, theologicalSense)
                                showSenseOutlines = false
                            }
                        )
                    }
                }
            }
        }

        // Morfologia Compacta: resumo claro em 1 linha + tabela detalhada opcional
        if (morph != null) {
            var showFullMorphology by remember(detail.code, morph.code) { mutableStateOf(false) }
            val hasDetails = morph.structuredFields.isNotEmpty() || morph.exegeticalTip.isNotBlank()
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GRAMÁTICA · ${morph.language.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = morph.code,
                                fontFamily = ScholarMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = morph.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (hasDetails) {
                        Surface(
                            onClick = { showFullMorphology = !showFullMorphology },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("strong_toggle_full_morphology")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (showFullMorphology) "Ocultar detalhes gramaticais" else "Ver análise completa",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = if (showFullMorphology) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = showFullMorphology) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                morph.structuredFields.forEach { (fieldLabel, fieldValue) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = fieldLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(0.45f)
                                        )
                                        Text(
                                            text = fieldValue,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(0.55f)
                                        )
                                    }
                                }
                                if (morph.exegeticalTip.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                                    ) {
                                        Text(
                                            text = morph.exegeticalTip,
                                            style = MaterialTheme.typography.bodySmall,
                                            lineHeight = 19.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Lista Única Consolidada de Definições (Strong + BDB/Thayer + Abbott-Smith sem duplicatas)
        if (entry != null) {
            val consolidated = remember(
                entry.code,
                entry.shortDef,
                entry.detailedDef,
                entry.bdbThayerDef,
                entry.abbottSmithNotes,
                entry.etymology,
                entry.usageSummary,
                isHebrew
            ) {
                ExegeticalFormatter.consolidateStrongEntry(
                    shortDef = entry.shortDef,
                    detailedDef = entry.detailedDef,
                    bdbThayerDef = entry.bdbThayerDef,
                    abbottSmithNotes = entry.abbottSmithNotes,
                    etymology = entry.etymology,
                    usageSummary = entry.usageSummary,
                    isHebrew = isHebrew
                )
            }
            val relatedCodes = remember(entry.relatedStrongs, entry.code, detail.code) {
                StrongFamilyCatalog.resolveRelatedCodes(
                    code = entry.code,
                    existingRelated = entry.relatedStrongs
                )
            }
            val relatedEntriesByCode = remember(detail.relatedEntries) {
                detail.relatedEntries.associateBy { EmetRepository.canonicalStrongCode(it.code) }
            }
            var showClassicalAdditions by remember(detail.code) { mutableStateOf(false) }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("strong_unified_definitions_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "DEFINIÇÃO & SENTIDOS LÉXICOS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (consolidated.primaryShortDef.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Sentido Principal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = consolidated.primaryShortDef,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (consolidated.unifiedSenses.isNotEmpty()) {
                        LexicalSensesList(senses = consolidated.unifiedSenses)
                    }

                    if (consolidated.etymology != null || consolidated.usageSummary != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            consolidated.etymology?.let { etym ->
                                Text(
                                    text = "Origem: $etym",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            consolidated.usageSummary?.let { usage ->
                                Text(
                                    text = "Uso bíblico: $usage",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (relatedCodes.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("strong_word_family_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "FAMÍLIA DE PALAVRAS & CONEXÕES AT ↔ NT (${relatedCodes.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            relatedCodes.forEach { relCode ->
                                val relEntry = relatedEntriesByCode[EmetRepository.canonicalStrongCode(relCode)]
                                val relMeta = StrongFamilyCatalog.describeRelation(entry.code, relCode)
                                val shortGloss = relEntry?.shortDef
                                    ?.let { ExegeticalFormatter.cleanStrongShortDef(it) }
                                    ?.substringBefore(',')
                                    ?.substringBefore(';')
                                    ?.take(28)
                                    .orEmpty()
                                val chipLabel = buildString {
                                    append(relCode)
                                    if (relEntry != null && relEntry.transliteration.isNotBlank()) {
                                        append(" · ").append(relEntry.transliteration)
                                    }
                                    if (shortGloss.isNotBlank()) {
                                        append(" — ").append(shortGloss)
                                    }
                                    if (relMeta.isCrossTestament) {
                                        append(" (AT↔NT)")
                                    }
                                }
                                Surface(
                                    onClick = { onSelectStrongCode(relCode) },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (relMeta.isCrossTestament) {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                                    } else {
                                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                                    },
                                    border = BorderStroke(
                                        0.75.dp,
                                        if (relMeta.isCrossTestament) {
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                                        } else {
                                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("strong_family_chip_$relCode")
                                ) {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (relMeta.isCrossTestament) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (consolidated.classicalAdditions.isNotEmpty()) {
                val extraCount = consolidated.classicalAdditions.size
                Surface(
                    onClick = { showClassicalAdditions = !showClassicalAdditions },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("strong_classical_sources_toggle")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Fontes clássicas adicionais ($extraCount)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (showClassicalAdditions) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (showClassicalAdditions) "Ocultar fontes clássicas" else "Ver fontes clássicas",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        AnimatedVisibility(visible = showClassicalAdditions) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                consolidated.classicalAdditions.forEach { addition ->
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = addition.sourceTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        if (addition.senses.isNotEmpty()) {
                                            LexicalSensesList(senses = addition.senses)
                                        }
                                        addition.paragraphs.forEach { para ->
                                            Text(
                                                text = para,
                                                style = MaterialTheme.typography.bodySmall,
                                                lineHeight = 20.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Verbete completo ainda não cadastrado para ${detail.code}. Você pode expandir o léxico importando um arquivo local Strong na aba Caderno.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (entry != null &&
            !PortugueseTranslator.isStrongTranslated(entry.code) &&
            (PortugueseTranslator.looksLikeEnglish(entry.shortDef) || PortugueseTranslator.looksLikeEnglish(entry.detailedDef))
        ) {
            OutlinedButton(
                onClick = onRetryTranslate,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("retry_translate_strong_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Traduzir verbete Strong para Português novamente")
            }
        }

        if (onCompareStrong != null || onCreateVideoFromStrong != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onCompareStrong != null) {
                    OutlinedButton(
                        onClick = { onCompareStrong(detail.code) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("strong_sheet_compare_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Comparar com...",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
                if (onCreateVideoFromStrong != null) {
                    FilledTonalButton(
                        onClick = onCreateVideoFromStrong,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("strong_sheet_create_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Movie,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Criar Vídeo / Arte",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { showOutlines = !showOutlines },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("strong_term_to_outline_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.Inbox, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Guardar termo Strong na Caixinha do Esboço")
        }
        if (showOutlines) {
            OutlineDestinationPickerCard(
                title = "Guardar termo ${detail.code} em:",
                outlines = outlines,
                createNewLabel = "Criar novo esboço com este termo Strong",
                testTagPrefix = "strong_term_outline",
                onSelectOutlineId = { targetId ->
                    onSendTermToOutline(targetId)
                    showOutlines = false
                }
            )
        }

        // Interactive Strong Distribution Bar Chart + Top Portuguese Glosses
        if (detail.bookDistribution.isNotEmpty() || detail.totalOccurrenceCount > 0) {
            val maxCount = (detail.bookDistribution.maxOfOrNull { it.occurrenceCount } ?: 1).coerceAtLeast(1)
            val atCount = detail.bookDistribution.filter { it.bookId <= 39 }.sumOf { it.occurrenceCount }
            val ntCount = detail.bookDistribution.filter { it.bookId >= 40 }.sumOf { it.occurrenceCount }
            val barPrimary = MaterialTheme.colorScheme.primary
            val barSelected = MaterialTheme.colorScheme.secondary
            val barTrack = MaterialTheme.colorScheme.surfaceContainerHighest

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("strong_distribution_chart_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Distribuição na Bíblia",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${detail.totalOccurrenceCount}×",
                                fontFamily = ScholarMonoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = "AT: $atCount · NT: $ntCount · Toque em um livro para filtrar as ocorrências abaixo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Interactive Horizontal Canvas Bar Chart (top 10 books)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        detail.bookDistribution.take(10).forEach { dist ->
                            val bName = booksById[dist.bookId]?.abbreviation ?: "L${dist.bookId}"
                            val isSelected = detail.selectedBookFilterId == dist.bookId
                            val ratio = (dist.occurrenceCount.toFloat() / maxCount.toFloat()).coerceIn(0.06f, 1f)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        onFilterByBook(if (isSelected) null else dist.bookId)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 5.dp)
                                    .testTag("strong_chart_book_${dist.bookId}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = bName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.width(44.dp)
                                )
                                Canvas(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(12.dp)
                                ) {
                                    val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    drawRoundRect(
                                        color = barTrack,
                                        size = size,
                                        cornerRadius = radius
                                    )
                                    drawRoundRect(
                                        color = if (isSelected) barSelected else barPrimary,
                                        size = Size(size.width * ratio, size.height),
                                        cornerRadius = radius
                                    )
                                }
                                Text(
                                    text = "${dist.occurrenceCount}",
                                    fontFamily = ScholarMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(34.dp)
                                )
                            }
                        }
                    }

                    if (detail.topGlosses.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Text(
                            text = "PRINCIPAIS TRADUÇÕES / GLOSAS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            detail.topGlosses.forEach { gl ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = "${gl.glossPt} (${gl.occurrenceCount})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (detail.occurrences.isNotEmpty() || detail.selectedBookFilterId != null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val filteredBookName = detail.selectedBookFilterId?.let { booksById[it]?.name }
                    Text(
                        text = if (filteredBookName != null) {
                            "Ocorrências em $filteredBookName (${detail.occurrences.size})"
                        } else {
                            "Ocorrências na Base Local (${detail.occurrences.size} de ${detail.totalOccurrenceCount.coerceAtLeast(detail.occurrences.size)})"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (detail.selectedBookFilterId != null) {
                        TextButton(onClick = { onFilterByBook(null) }) {
                            Text("Limpar filtro")
                        }
                    }
                }
                val visibleOccurrences = remember(detail.occurrences, occurrenceDisplayLimit) {
                    detail.occurrences.take(occurrenceDisplayLimit)
                }
                visibleOccurrences.forEach { occ ->
                    val book = booksById[occ.bookId]
                    Surface(
                        onClick = { onJumpToOccurrence(occ.bookId, occ.chapter, occ.verse) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${book?.name ?: "Livro"} ${occ.chapter}:${occ.verse}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${occ.originalText}  ·  ${occ.glossPt}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            MorphologyDecoder.compactOccurrenceLabel(occ.morphCode)?.let { readableMorph ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        text = readableMorph,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                if (detail.occurrences.size > occurrenceDisplayLimit) {
                    val remaining = detail.occurrences.size - occurrenceDisplayLimit
                    OutlinedButton(
                        onClick = { occurrenceDisplayLimit += 30 },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("strong_load_more_occurrences_button")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Mostrar mais ocorrências (${remaining.coerceAtMost(30)} de $remaining restantes)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LexicalSensesList(
    senses: List<LexicalSenseItem>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        senses.forEach { sense ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (sense.isSubSense) 16.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (sense.marker != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (sense.isSubSense) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        },
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = sense.marker,
                            fontFamily = ScholarMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (sense.isSubSense) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = sense.body,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.94f),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun OutlineDestinationPickerCard(
    title: String,
    outlines: List<OutlineWithTopics>,
    createNewLabel: String,
    testTagPrefix: String,
    onSelectOutlineId: (Long) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_picker")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            FilledTonalButton(
                onClick = { onSelectOutlineId(0L) },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_create_new")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = createNewLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (outlines.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                outlines.forEach { outlineItem ->
                    OutlinedButton(
                        onClick = { onSelectOutlineId(outlineItem.outline.id) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_target_${outlineItem.outline.id}")
                    ) {
                        Text(
                            text = "Enviar para: ${outlineItem.outline.title.ifBlank { "Esboço sem título" }}",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}



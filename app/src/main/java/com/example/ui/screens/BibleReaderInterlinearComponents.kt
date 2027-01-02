package com.example.ui.screens

import com.example.ui.components.FullScreenModalSurface

import android.Manifest
import android.app.Activity
import android.app.TimePickerDialog
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCompact
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Switch
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import com.example.data.local.EmetSeedCatalog
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.EmetAppTheme
import com.example.data.model.HighlightTheme
import com.example.data.model.InterlinearWord
import com.example.data.model.OutlineWithTopics
import com.example.data.model.ReaderFontStyle
import com.example.data.model.ReaderHorizontalMargin
import com.example.data.model.ReaderLayoutStyle
import com.example.data.model.ReaderLineSpacing
import com.example.data.model.ReaderTextAlignment
import com.example.data.model.ReadingMode
import com.example.data.model.VerseCommentary
import com.example.data.model.VerseHighlight
import com.example.domain.GrammarCategory
import com.example.domain.GrammarVisualTheme
import com.example.domain.InterlinearCompactTextBuilder
import com.example.domain.InterlinearGrammarColors
import com.example.domain.MorphologyDecoder
import com.example.data.model.VerseNote
import com.example.data.model.VerseVersionComparison
import com.example.data.repository.EmetRepository
import com.example.data.repository.ImageStudioPreferences
import com.example.domain.BookPanoramaAndHarmonyCatalog
import com.example.domain.DailyReadingReminderScheduler
import com.example.domain.DailyVerseShowcase
import com.example.domain.LuminaCommandAction
import com.example.domain.StrongImageInfo
import com.example.domain.StrongTheologicalSense
import com.example.domain.TheologicalAndTskCatalog
import com.example.domain.TtsPlaybackState
import com.example.domain.VerseShareFormatter
import com.example.ui.components.LuminaLiveControlBar
import com.example.ui.components.LuminaStatusPill
import com.example.ui.components.ReadingComfortBottomSheet
import com.example.ui.components.VerseImageStudioSheet
import com.example.ui.components.buildHighlightedChapterText
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ScholarMonoFamily
import com.example.ui.theme.toFontFamily
import com.example.ui.viewmodel.HistoryNavigationState
import com.example.ui.viewmodel.LuminaConnectionStatus
import com.example.ui.viewmodel.LuminaUiState
import com.example.ui.viewmodel.PendingVerseScroll
import com.example.ui.viewmodel.ReaderUiState
import com.example.ui.viewmodel.StrongSheetState

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InterlinearQuickControlBar(
    grammarColorsEnabled: Boolean,
    onToggleGrammarColors: () -> Unit,
    showTransliteration: Boolean,
    onToggleTransliteration: () -> Unit,
    showMorphologyTags: Boolean,
    onToggleMorphologyTags: () -> Unit,
    compactMode: Boolean,
    onToggleCompactMode: () -> Unit,
    activeRepetitionCode: String?,
    activeRepetitionCount: Int,
    onClearRepetitionHighlight: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Controle Rápido do Interlinear",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (compactMode) {
                        "Toque na palavra original ou transliterada para abrir o Strong · Cartões no modo Completo"
                    } else {
                        "Toque na palavra para ver detalhes"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = grammarColorsEnabled,
                    onClick = onToggleGrammarColors,
                    label = { Text("Cores Gramaticais", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Palette,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.secondary
                    ),
                    modifier = Modifier.testTag("toggle_interlinear_grammar_colors")
                )

                FilterChip(
                    selected = showTransliteration,
                    onClick = onToggleTransliteration,
                    label = { Text("Transliteração", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Translate,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("toggle_interlinear_transliteration")
                )

                FilterChip(
                    selected = showMorphologyTags && !compactMode,
                    enabled = !compactMode,
                    onClick = onToggleMorphologyTags,
                    label = { Text("Morfologia", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Sell,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.tertiary
                    ),
                    modifier = Modifier.testTag("toggle_interlinear_morph_tags")
                )

                FilterChip(
                    selected = compactMode,
                    onClick = onToggleCompactMode,
                    label = { Text(if (compactMode) "Compacto" else "Completo", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(
                            if (compactMode) Icons.Rounded.ViewCompact else Icons.Rounded.ViewAgenda,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("toggle_interlinear_compact_density")
                )
            }

            var showGrammarLegend by remember { mutableStateOf(false) }

            if (showGrammarLegend) {
                val legendItems = InterlinearGrammarColors.legendEntries(MaterialTheme.colorScheme)
                AlertDialog(
                    onDismissRequest = { showGrammarLegend = false },
                    modifier = Modifier.testTag("interlinear_color_legend_dialog"),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = {
                        Text(
                            text = "Legenda de Cores Gramaticais",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            legendItems.forEach { (themeStyle, description) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = themeStyle.containerColor,
                                    border = BorderStroke(1.dp, themeStyle.borderColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = themeStyle.tagBgColor
                                        ) {
                                            Text(
                                                text = themeStyle.category.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = themeStyle.tagTextColor,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = themeStyle.onContainerColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = { showGrammarLegend = false },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("close_interlinear_legend_button")
                        ) {
                            Text("Entendi")
                        }
                    }
                )
            }

            if (grammarColorsEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { showGrammarLegend = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("interlinear_color_legend_button")
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Ver legenda das cores",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (!activeRepetitionCode.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("interlinear_repetition_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Repetição destacada: $activeRepetitionCode (${activeRepetitionCount}x no capítulo)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onClearRepetitionHighlight,
                            modifier = Modifier.size(48.dp).testTag("clear_interlinear_repetition_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Limpar destaque de repetições",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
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


@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun InterlinearVerseCard(
    verse: BibleVerse,
    bookName: String = "",
    isHebrew: Boolean,
    primaryIsRtl: Boolean,
    primaryTranslationLabel: String? = null,
    fontSizeSp: Float,
    fontFamily: FontFamily = EditorialSerifFamily,
    lineHeightMultiplier: Float = 1.45f,
    highlight: VerseHighlight?,
    isSelected: Boolean = false,
    isMultiSelected: Boolean = false,
    findQuery: String = "",
    activeFindOccurrenceIndex: Int? = null,
    words: List<InterlinearWord>,
    compactMode: Boolean = false,
    grammarColorsEnabled: Boolean = true,
    showTranslit: Boolean = true,
    showMorphTags: Boolean = true,
    activeRepetitionCode: String? = null,
    chapterWordFrequencyByCode: Map<String, Int> = emptyMap(),
    isInterlinearLoading: Boolean = false,
    notesCount: Int,
    crossRefsCount: Int,
    hasCommentary: Boolean,
    onClickVerse: () -> Unit,
    onClickTheologicalSense: () -> Unit = onClickVerse,
    onLongClickVerse: () -> Unit = {},
    onClickWord: (InterlinearWord) -> Unit,
    onCopyCompactAnalysis: (() -> Unit)? = null
) {
    val theme = HighlightTheme.fromId(highlight?.themeId)
    val cardBg = if (isMultiSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = when {
        isMultiSelected || isSelected -> MaterialTheme.colorScheme.primary
        theme != null -> theme.accentColor.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val isCompactReading = compactMode && words.isNotEmpty()
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(if (isMultiSelected || isSelected) 2.dp else 1.dp, borderColor),
        modifier = if (isCompactReading) {
            Modifier
                .fillMaxWidth()
                .testTag("interlinear_compact_verse_${verse.verse}")
        } else {
            Modifier.fillMaxWidth()
        }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme?.backgroundColor ?: Color.Transparent)
                    .combinedClickable(
                        onClick = onClickVerse,
                        onLongClick = onLongClickVerse
                    )
                    .padding(horizontal = 4.dp, vertical = if (isCompactReading) 2.dp else 6.dp),
                verticalAlignment = if (isCompactReading) Alignment.CenterVertically else Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isMultiSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isMultiSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selecionado",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = "${verse.verse}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isMultiSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (!isCompactReading) {
                        val highlightedVerseText = buildHighlightedChapterText(
                            text = verse.text,
                            query = findQuery,
                            activeOccurrenceIndex = activeFindOccurrenceIndex
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides if (primaryIsRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                            Text(
                                text = highlightedVerseText,
                                fontFamily = if (primaryIsRtl) MaterialTheme.typography.bodyLarge.fontFamily else fontFamily,
                                fontSize = (fontSizeSp - 1f).coerceAtLeast(15f).sp,
                                lineHeight = ((fontSizeSp - 1f).coerceAtLeast(15f) * lineHeightMultiplier).sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val chipAlign = Modifier.align(Alignment.CenterVertically)
                        if (hasCommentary) SmallMetaChip("Comentário", MaterialTheme.colorScheme.secondary, modifier = chipAlign)
                        if (notesCount > 0) SmallMetaChip("$notesCount nota(s)", MaterialTheme.colorScheme.tertiary, modifier = chipAlign)
                        if (crossRefsCount > 0) SmallMetaChip("$crossRefsCount ref.", MaterialTheme.colorScheme.secondary, modifier = chipAlign)
                        SmallMetaChip(
                            label = "Sentido Teológico",
                            tint = MaterialTheme.colorScheme.secondary,
                            onClick = onClickTheologicalSense,
                            modifier = chipAlign
                        )
                    }
                }
            }

            if (words.isNotEmpty()) {
                AnimatedContent(
                    targetState = compactMode,
                    transitionSpec = { fadeIn(spring()) togetherWith fadeOut(spring()) },
                    label = "interlinear_mode_content"
                ) { isCompact ->
                    if (isCompact) {
                        val compactReferenceHeader = if (bookName.isNotBlank()) {
                            "$bookName ${verse.chapter}:${verse.verse}"
                        } else {
                            "${if (isHebrew) "Hebraico" else "Grego"} ${verse.chapter}:${verse.verse}"
                        }
                        InterlinearCompactComparisonBody(
                            verseNumber = verse.verse,
                            referenceHeader = compactReferenceHeader,
                            isHebrew = isHebrew,
                            fontSizeSp = fontSizeSp,
                            fontFamily = fontFamily,
                            lineHeightMultiplier = lineHeightMultiplier,
                            words = words,
                            grammarColorsEnabled = grammarColorsEnabled,
                            showTranslit = showTranslit,
                            primaryTranslationLabel = primaryTranslationLabel,
                            primaryTranslationText = verse.text,
                            primaryIsRtl = primaryIsRtl,
                            activeRepetitionCode = activeRepetitionCode,
                            onClickWord = onClickWord,
                            onClickGlossArea = onClickVerse,
                            onLongClickGlossArea = onLongClickVerse,
                            onCopyCompactAnalysis = onCopyCompactAnalysis
                        )
                    } else {
                        Column {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Spacer(modifier = Modifier.height(10.dp))

                            if (isHebrew) {
                                Text(
                                    text = "Leitura Hebraica (direita → esquerda)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }

                            InterlinearWordGrid(
                                words = words,
                                isHebrew = isHebrew,
                                grammarColorsEnabled = grammarColorsEnabled,
                                showTranslit = showTranslit,
                                showMorphTags = showMorphTags,
                                activeRepetitionCode = activeRepetitionCode,
                                chapterWordFrequencyByCode = chapterWordFrequencyByCode,
                                onClickWord = onClickWord
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Spacer(modifier = Modifier.height(8.dp))
                if (isInterlinearLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isHebrew) {
                                "Preparando análise hebraica palavra por palavra..."
                            } else {
                                "Preparando análise grega palavra por palavra..."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = "Versículo sem correspondência direta no texto crítico base (WLC/SBLGNT).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InterlinearPsalmSuperscriptionCard(
    referenceHeader: String,
    words: List<InterlinearWord>,
    compactMode: Boolean,
    grammarColorsEnabled: Boolean,
    showTranslit: Boolean,
    showMorphTags: Boolean,
    fontSizeSp: Float,
    fontFamily: FontFamily,
    lineHeightMultiplier: Float,
    activeRepetitionCode: String?,
    chapterWordFrequencyByCode: Map<String, Int>,
    onClickWord: (InterlinearWord) -> Unit,
    onCopyCompactAnalysis: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .testTag("interlinear_psalm_superscription")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "SOBRESCRITO · TÍTULO DO SALMO",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            if (compactMode) {
                InterlinearCompactComparisonBody(
                    verseNumber = 0,
                    referenceHeader = referenceHeader,
                    isHebrew = true,
                    fontSizeSp = fontSizeSp,
                    fontFamily = fontFamily,
                    lineHeightMultiplier = lineHeightMultiplier,
                    words = words,
                    grammarColorsEnabled = grammarColorsEnabled,
                    showTranslit = showTranslit,
                    primaryTranslationLabel = null,
                    primaryTranslationText = null,
                    primaryIsRtl = false,
                    activeRepetitionCode = activeRepetitionCode,
                    onClickWord = onClickWord,
                    onClickGlossArea = {},
                    onLongClickGlossArea = {},
                    onCopyCompactAnalysis = onCopyCompactAnalysis
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                InterlinearWordGrid(
                    words = words,
                    isHebrew = true,
                    grammarColorsEnabled = grammarColorsEnabled,
                    showTranslit = showTranslit,
                    showMorphTags = showMorphTags,
                    activeRepetitionCode = activeRepetitionCode,
                    chapterWordFrequencyByCode = chapterWordFrequencyByCode,
                    onClickWord = onClickWord
                )
            }
        }
    }
}

private fun buildCompactClickableWords(
    sourceSequence: String,
    spans: List<com.example.domain.InterlinearWordSpan>,
    tagPrefix: String,
    activeRepetitionCode: String?,
    primaryColor: Color,
    primaryContainer: Color,
    defaultColor: Color,
    colorScheme: ColorScheme? = null,
    grammarColorsEnabled: Boolean = false,
    defaultFontStyle: FontStyle = FontStyle.Normal,
    onClickWord: (InterlinearWord) -> Unit
): AnnotatedString = buildAnnotatedString {
    spans.forEachIndexed { index, span ->
        if (index > 0) append(" ")
        val strongClean = span.word.strongCode.trim()
        val isMatch = !activeRepetitionCode.isNullOrBlank() &&
            strongClean.isNotEmpty() &&
            strongClean.equals(activeRepetitionCode, ignoreCase = true)
        val wordColor = if (grammarColorsEnabled && colorScheme != null) {
            val category = InterlinearGrammarColors.resolveCategory(span.word.morphCode)
            InterlinearGrammarColors.resolveStyle(
                category = category,
                colorScheme = colorScheme,
                isEnabled = true,
                isRepetitionMatch = isMatch
            ).accentColor
        } else {
            defaultColor
        }
        val baseStyle = if (isMatch) {
            SpanStyle(
                color = primaryColor,
                background = primaryContainer.copy(alpha = 0.72f),
                fontWeight = FontWeight.SemiBold,
                fontStyle = defaultFontStyle,
                textDecoration = TextDecoration.Underline
            )
        } else {
            SpanStyle(
                color = wordColor,
                fontStyle = defaultFontStyle
            )
        }
        val pressedStyle = SpanStyle(
            color = primaryColor,
            background = primaryContainer.copy(alpha = 0.55f),
            fontStyle = defaultFontStyle
        )
        withLink(
            LinkAnnotation.Clickable(
                tag = "${tagPrefix}_${span.word.strongCode}_${span.word.wordOrder}",
                styles = TextLinkStyles(
                    style = baseStyle,
                    pressedStyle = pressedStyle
                ),
                linkInteractionListener = { onClickWord(span.word) }
            )
        ) {
            append(sourceSequence.substring(span.start, span.end))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InterlinearCompactComparisonBody(
    verseNumber: Int,
    referenceHeader: String,
    isHebrew: Boolean,
    fontSizeSp: Float,
    fontFamily: FontFamily,
    lineHeightMultiplier: Float,
    words: List<InterlinearWord>,
    grammarColorsEnabled: Boolean = true,
    showTranslit: Boolean = true,
    primaryTranslationLabel: String? = null,
    primaryTranslationText: String? = null,
    primaryIsRtl: Boolean = false,
    activeRepetitionCode: String?,
    onClickWord: (InterlinearWord) -> Unit,
    onClickGlossArea: () -> Unit,
    onLongClickGlossArea: () -> Unit,
    onCopyCompactAnalysis: (() -> Unit)? = null
) {
    val compactLine = remember(words) { InterlinearCompactTextBuilder.build(words) }
    val clipboardManager = LocalClipboardManager.current
    val colorScheme = MaterialTheme.colorScheme
    val primaryColor = colorScheme.primary
    val primaryContainer = colorScheme.primaryContainer
    val onSurface = colorScheme.onSurface
    val onSurfaceVariant = colorScheme.onSurfaceVariant
    val secondaryColor = colorScheme.secondary
    val dividerColor = colorScheme.outlineVariant.copy(alpha = 0.55f)

    val originalFontSize = if (isHebrew) {
        (fontSizeSp + 4f).coerceIn(20f, 30f)
    } else {
        (fontSizeSp + 1f).coerceIn(17f, 26f)
    }
    val originalLineHeight = if (isHebrew) {
        (originalFontSize * 1.62f)
    } else {
        (originalFontSize * lineHeightMultiplier.coerceAtLeast(1.48f))
    }
    val translitFontSize = (fontSizeSp - 1.5f).coerceIn(13.5f, 19f)
    val translitLineHeight = translitFontSize * 1.48f
    val glossFontSize = (fontSizeSp - 1f).coerceAtLeast(14f)
    val glossLineHeight = glossFontSize * lineHeightMultiplier.coerceAtLeast(1.48f)
    val translationFontSize = (fontSizeSp - 0.5f).coerceAtLeast(14.5f)
    val translationLineHeight = translationFontSize * lineHeightMultiplier.coerceAtLeast(1.48f)

    val originalAnnotated = remember(
        compactLine,
        activeRepetitionCode,
        colorScheme,
        grammarColorsEnabled,
        primaryColor,
        primaryContainer,
        onSurface
    ) {
        buildCompactClickableWords(
            sourceSequence = compactLine.originalSequence,
            spans = compactLine.originalSpans,
            tagPrefix = "interlinear_compact_word",
            activeRepetitionCode = activeRepetitionCode,
            primaryColor = primaryColor,
            primaryContainer = primaryContainer,
            defaultColor = onSurface,
            colorScheme = colorScheme,
            grammarColorsEnabled = grammarColorsEnabled,
            onClickWord = onClickWord
        )
    }

    val translitAnnotated = remember(
        compactLine,
        showTranslit,
        activeRepetitionCode,
        primaryColor,
        primaryContainer,
        onSurfaceVariant
    ) {
        if (!showTranslit || compactLine.transliterationSpans.isEmpty()) {
            null
        } else {
            buildCompactClickableWords(
                sourceSequence = compactLine.transliterationSequence,
                spans = compactLine.transliterationSpans,
                tagPrefix = "interlinear_compact_translit",
                activeRepetitionCode = activeRepetitionCode,
                primaryColor = primaryColor,
                primaryContainer = primaryContainer,
                defaultColor = onSurface.copy(alpha = 0.86f),
                defaultFontStyle = FontStyle.Italic,
                onClickWord = onClickWord
            )
        }
    }

    val showActiveTranslation = !primaryTranslationLabel.isNullOrBlank() && !primaryTranslationText.isNullOrBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        verseNumber == 0 && isHebrew -> "HEBRAICO · Título"
                        isHebrew -> "HEBRAICO · v.$verseNumber"
                        else -> "GREGO · v.$verseNumber"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = primaryColor
                )
                if (onCopyCompactAnalysis != null) {
                    IconButton(
                        onClick = {
                            val copiedText = InterlinearCompactTextBuilder.buildCompactCopyAnalysis(
                                referenceHeader = referenceHeader,
                                compactLine = compactLine,
                                includeTransliteration = showTranslit,
                                activeTranslationLabel = if (showActiveTranslation) primaryTranslationLabel else null,
                                activeTranslationText = if (showActiveTranslation) primaryTranslationText else null
                            )
                            clipboardManager.setText(AnnotatedString(copiedText))
                            onCopyCompactAnalysis()
                        },
                        modifier = Modifier.testTag("copy_compact_interlinear_$verseNumber")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copiar análise compacta",
                            tint = onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isHebrew) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Text(
                    text = originalAnnotated,
                    fontFamily = if (isHebrew) MaterialTheme.typography.bodyLarge.fontFamily else fontFamily,
                    fontSize = originalFontSize.sp,
                    lineHeight = originalLineHeight.sp,
                    textAlign = TextAlign.Start,
                    color = onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("interlinear_compact_original_$verseNumber")
                )
            }

            if (translitAnnotated != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "TRANSLITERAÇÃO (PRONÚNCIA)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryColor.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(3.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = translitAnnotated,
                        fontFamily = fontFamily,
                        fontSize = translitFontSize.sp,
                        lineHeight = translitLineHeight.sp,
                        color = onSurface.copy(alpha = 0.86f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("interlinear_compact_translit_$verseNumber")
                    )
                }
            }
        }

        HorizontalDivider(color = dividerColor)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .combinedClickable(
                    onClick = onClickGlossArea,
                    onLongClick = onLongClickGlossArea
                )
        ) {
            Text(
                text = "TRADUÇÃO LITERAL",
                style = MaterialTheme.typography.labelSmall,
                color = secondaryColor
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = compactLine.glossSequence,
                fontFamily = fontFamily,
                fontSize = glossFontSize.sp,
                lineHeight = glossLineHeight.sp,
                color = onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("interlinear_compact_gloss_$verseNumber")
            )
        }

        if (showActiveTranslation) {
            HorizontalDivider(color = dividerColor)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .combinedClickable(
                        onClick = onClickGlossArea,
                        onLongClick = onLongClickGlossArea
                    )
            ) {
                Text(
                    text = primaryTranslationLabel.orEmpty().uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (primaryIsRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Text(
                        text = primaryTranslationText.orEmpty(),
                        fontFamily = if (primaryIsRtl) MaterialTheme.typography.bodyLarge.fontFamily else fontFamily,
                        fontSize = translationFontSize.sp,
                        lineHeight = translationLineHeight.sp,
                        color = onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("interlinear_compact_translation_$verseNumber")
                    )
                }
            }
        }
    }
}

@Composable
private fun InterlinearWordGrid(
    words: List<InterlinearWord>,
    isHebrew: Boolean,
    grammarColorsEnabled: Boolean,
    showTranslit: Boolean,
    showMorphTags: Boolean,
    activeRepetitionCode: String?,
    chapterWordFrequencyByCode: Map<String, Int>,
    onClickWord: (InterlinearWord) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 460.dp) {
            ((maxWidth + 8.dp) / 146.dp).toInt().coerceIn(3, 6)
        } else {
            2
        }
        val rows = remember(words, columns) { words.chunked(columns) }
        val direction = if (isHebrew) LayoutDirection.Rtl else LayoutDirection.Ltr

        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEach { rowWords ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowWords.forEach { word ->
                            val strongClean = word.strongCode.trim()
                            val isMatch = !activeRepetitionCode.isNullOrBlank() &&
                                strongClean.equals(activeRepetitionCode, ignoreCase = true)
                            val freq = chapterWordFrequencyByCode[strongClean] ?: 0

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    InterlinearWordTile(
                                        word = word,
                                        isHebrew = isHebrew,
                                        compactMode = false,
                                        grammarColorsEnabled = grammarColorsEnabled,
                                        showTranslit = showTranslit,
                                        showMorphTags = showMorphTags,
                                        isRepetitionMatch = isMatch,
                                        repetitionCount = freq,
                                        onClick = { onClickWord(word) },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                        repeat(columns - rowWords.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun InterlinearWordTile(
    word: InterlinearWord,
    isHebrew: Boolean,
    compactMode: Boolean = false,
    grammarColorsEnabled: Boolean = true,
    showTranslit: Boolean = true,
    showMorphTags: Boolean = true,
    isRepetitionMatch: Boolean = false,
    repetitionCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.widthIn(min = if (compactMode) 60.dp else 72.dp, max = 152.dp)
) {
    val category = remember(word.morphCode) { InterlinearGrammarColors.resolveCategory(word.morphCode) }
    val visualTheme = InterlinearGrammarColors.resolveStyle(
        category = category,
        colorScheme = MaterialTheme.colorScheme,
        isEnabled = grammarColorsEnabled,
        isRepetitionMatch = isRepetitionMatch
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = visualTheme.containerColor,
        border = BorderStroke(
            width = if (isRepetitionMatch) 2.dp else if (grammarColorsEnabled && category != GrammarCategory.OTHER) 1.2.dp else 1.dp,
            color = visualTheme.borderColor
        ),
        modifier = modifier.testTag("interlinear_word_${word.strongCode}_${word.wordOrder}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isRepetitionMatch || (grammarColorsEnabled && category != GrammarCategory.OTHER)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(
                            if (isRepetitionMatch) visualTheme.accentColor
                            else visualTheme.accentColor.copy(alpha = 0.55f)
                        )
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compactMode) 8.dp else 10.dp,
                        vertical = if (compactMode) 6.dp else 8.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = word.strongCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isRepetitionMatch) visualTheme.onContainerColor else visualTheme.accentColor,
                        fontWeight = FontWeight.Bold
                    )
                    if (repetitionCount > 1) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isRepetitionMatch) visualTheme.tagBgColor else visualTheme.borderColor.copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = "${repetitionCount}x",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                fontWeight = FontWeight.Bold,
                                color = if (isRepetitionMatch) visualTheme.tagTextColor else visualTheme.accentColor,
                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(if (compactMode) 2.dp else 3.dp))
                Text(
                    text = word.originalText,
                    fontSize = if (isHebrew) {
                        if (compactMode) 18.sp else 20.sp
                    } else {
                        if (compactMode) 16.sp else 17.sp
                    },
                    lineHeight = if (isHebrew) 28.sp else 23.sp,
                    fontWeight = FontWeight.Medium,
                    color = visualTheme.onContainerColor,
                    textAlign = TextAlign.Center
                )
                if (showTranslit && !compactMode && word.transliteration.isNotBlank()) {
                    Text(
                        text = word.transliteration,
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = visualTheme.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(if (compactMode) 2.dp else 3.dp))
                Text(
                    text = InterlinearCompactTextBuilder.formatFullModeGloss(word.glossPt),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = visualTheme.onContainerColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                if (showMorphTags && !compactMode && category.label.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = visualTheme.tagBgColor
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = visualTheme.tagTextColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InterlinearWordQuickCardDialog(
    word: InterlinearWord,
    isHebrew: Boolean,
    grammarColorsEnabled: Boolean,
    repetitionsInChapter: List<Pair<Int, InterlinearWord>>,
    onSelectOccurrenceVerse: (Int) -> Unit,
    onOpenStrongLexicon: () -> Unit,
    onCopyAnalysis: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val category = remember(word.morphCode) { InterlinearGrammarColors.resolveCategory(word.morphCode) }
    val grammarTheme = InterlinearGrammarColors.resolveStyle(
        category = category,
        colorScheme = MaterialTheme.colorScheme,
        isEnabled = grammarColorsEnabled,
        isRepetitionMatch = false
    )
    val decodedMorph = remember(word.morphCode) { MorphologyDecoder.decode(word.morphCode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth().testTag("interlinear_word_quick_dialog"),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = word.strongCode.ifBlank { "Original" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (word.verse > 0) {
                        Text(
                            text = "v. ${word.verse}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp).testTag("close_quick_card_button")
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Fechar cartão rápido",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Word spotlight card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = grammarTheme.containerColor,
                    border = BorderStroke(1.dp, grammarTheme.borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = word.originalText,
                            fontSize = if (isHebrew) 28.sp else 24.sp,
                            lineHeight = if (isHebrew) 36.sp else 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = grammarTheme.onContainerColor,
                            textAlign = TextAlign.Center
                        )
                        if (word.transliteration.isNotBlank()) {
                            Text(
                                text = word.transliteration,
                                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                color = grammarTheme.accentColor,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (word.glossPt.isNotBlank()) {
                            Text(
                                text = "“${InterlinearCompactTextBuilder.formatFullModeGloss(word.glossPt)}”",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = grammarTheme.onContainerColor,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (!word.lemma.isNullOrBlank() && word.lemma != word.originalText) {
                            Text(
                                text = "Lema: ${word.lemma}",
                                style = MaterialTheme.typography.labelSmall,
                                color = grammarTheme.onContainerColor.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                // Morphological analysis section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Análise Morfológica",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = decodedMorph.language,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (decodedMorph.code.isNotBlank() && decodedMorph.code != "-") {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = grammarTheme.tagBgColor
                            ) {
                                Text(
                                    text = decodedMorph.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = grammarTheme.tagTextColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (decodedMorph.structuredFields.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            decodedMorph.structuredFields.forEach { (fieldLabel, fieldValue) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = fieldLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(0.44f)
                                    )
                                    Text(
                                        text = fieldValue,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(0.56f)
                                    )
                                }
                            }
                        }
                    } else if (decodedMorph.tags.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            decodedMorph.tags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (decodedMorph.exegeticalTip.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = decodedMorph.exegeticalTip,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                // Repetitions in this chapter
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val count = repetitionsInChapter.size
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Ocorrências no Capítulo",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (count > 1) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(
                                text = "${count}x no capítulo",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (count > 1) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (count > 1) {
                        Text(
                            text = "Toque em um versículo para navegar diretamente até ele:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val distinctVerses = repetitionsInChapter.map { it.first }.distinct().sorted()
                            distinctVerses.forEach { vNum ->
                                val isCurrentVerse = vNum == word.verse
                                Surface(
                                    onClick = { onSelectOccurrenceVerse(vNum) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isCurrentVerse) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCurrentVerse) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.testTag("jump_occurrence_verse_$vNum")
                                ) {
                                    Text(
                                        text = "v. $vNum",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isCurrentVerse) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Termo único neste capítulo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenStrongLexicon,
                modifier = Modifier.testTag("open_strong_from_quick_card")
            ) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Léxico Strong (${word.strongCode})")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    val textToCopy = buildString {
                        appendLine("Palavra Original: ${word.originalText}")
                        if (word.transliteration.isNotBlank()) appendLine("Transliteração: ${word.transliteration}")
                        appendLine("Código Strong: ${word.strongCode}")
                        appendLine("Significado: ${InterlinearCompactTextBuilder.formatFullModeGloss(word.glossPt)}")
                        appendLine("Classe: ${category.label}")
                        if (decodedMorph.tags.isNotEmpty()) {
                            appendLine("Morfologia: ${decodedMorph.tags.joinToString(", ")}")
                        }
                        if (decodedMorph.summary.isNotBlank()) {
                            appendLine("Resumo: ${decodedMorph.summary}")
                        }
                    }
                    clipboardManager.setText(AnnotatedString(textToCopy))
                    onCopyAnalysis(textToCopy)
                },
                modifier = Modifier.testTag("copy_quick_analysis_button")
            ) {
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copiar Análise")
            }
        }
    )
}


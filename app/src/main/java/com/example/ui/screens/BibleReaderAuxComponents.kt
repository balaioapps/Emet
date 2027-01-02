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

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ParallelVerseCard(
    verse: BibleVerse,
    secondaryVerse: BibleVerse?,
    primaryLabel: String,
    secondaryLabel: String,
    primaryIsRtl: Boolean,
    secondaryIsRtl: Boolean,
    primaryTransliteration: String? = null,
    secondaryTransliteration: String? = null,
    fontSizeSp: Float,
    fontFamily: FontFamily = EditorialSerifFamily,
    lineHeightMultiplier: Float = 1.54f,
    textAlign: TextAlign = TextAlign.Start,
    highlight: VerseHighlight?,
    isSelected: Boolean = false,
    isMultiSelected: Boolean = false,
    findQuery: String = "",
    activeFindOccurrenceIndex: Int? = null,
    notesCount: Int,
    hasCommentary: Boolean,
    onClickVerse: () -> Unit,
    onClickTheologicalSense: () -> Unit = onClickVerse,
    onLongClickVerse: () -> Unit = {}
) {
    val theme = HighlightTheme.fromId(highlight?.themeId)
    val extraMeta = buildList {
        if (isMultiSelected) add("SELECIONADO")
        if (notesCount > 0) add("$notesCount nota(s)")
        if (hasCommentary) add("Comentário")
    }.joinToString(" · ")
    val primaryHeader = if (extraMeta.isNotEmpty()) "$primaryLabel · v.${verse.verse} • $extraMeta" else "$primaryLabel · v.${verse.verse}"
    val cardBg = when {
        isMultiSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        theme != null -> theme.backgroundColor
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = when {
        isMultiSelected || isSelected -> MaterialTheme.colorScheme.primary
        theme != null -> theme.accentColor.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(if (isMultiSelected || isSelected) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClickVerse,
                onLongClick = onLongClickVerse
            )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints {
                val sideBySide = maxWidth >= 520.dp
                if (sideBySide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        ParallelColumn(
                            badge = primaryHeader,
                            text = verse.text,
                            transliteration = primaryTransliteration,
                            fontSizeSp = if (primaryIsRtl) fontSizeSp + 2f else fontSizeSp,
                            fontFamily = fontFamily,
                            lineHeightMultiplier = lineHeightMultiplier,
                            textAlign = textAlign,
                            isRtl = primaryIsRtl,
                            accent = MaterialTheme.colorScheme.primary,
                            findQuery = findQuery,
                            activeFindOccurrenceIndex = activeFindOccurrenceIndex,
                            modifier = Modifier.weight(1f)
                        )
                        ParallelColumn(
                            badge = secondaryLabel,
                            text = secondaryVerse?.text ?: "Sem texto paralelo nesta versão.",
                            transliteration = secondaryTransliteration,
                            fontSizeSp = if (secondaryIsRtl) fontSizeSp + 2f else fontSizeSp,
                            fontFamily = fontFamily,
                            lineHeightMultiplier = lineHeightMultiplier,
                            textAlign = textAlign,
                            isRtl = secondaryIsRtl,
                            accent = MaterialTheme.colorScheme.secondary,
                            findQuery = findQuery,
                            activeFindOccurrenceIndex = null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ParallelColumn(
                            badge = primaryHeader,
                            text = verse.text,
                            transliteration = primaryTransliteration,
                            fontSizeSp = if (primaryIsRtl) fontSizeSp + 2f else fontSizeSp,
                            fontFamily = fontFamily,
                            lineHeightMultiplier = lineHeightMultiplier,
                            textAlign = textAlign,
                            isRtl = primaryIsRtl,
                            accent = MaterialTheme.colorScheme.primary,
                            findQuery = findQuery,
                            activeFindOccurrenceIndex = activeFindOccurrenceIndex,
                            modifier = Modifier.fillMaxWidth()
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ParallelColumn(
                            badge = secondaryLabel,
                            text = secondaryVerse?.text ?: "Sem texto paralelo nesta versão.",
                            transliteration = secondaryTransliteration,
                            fontSizeSp = if (secondaryIsRtl) fontSizeSp + 2f else fontSizeSp - 1f,
                            fontFamily = fontFamily,
                            lineHeightMultiplier = lineHeightMultiplier,
                            textAlign = textAlign,
                            isRtl = secondaryIsRtl,
                            accent = MaterialTheme.colorScheme.secondary,
                            findQuery = findQuery,
                            activeFindOccurrenceIndex = null,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallMetaChip(
                    label = "Sentido Teológico",
                    tint = MaterialTheme.colorScheme.secondary,
                    onClick = onClickTheologicalSense
                )
            }
        }
    }
}

@Composable
internal fun ParallelColumn(
    badge: String,
    text: String,
    fontSizeSp: Float,
    fontFamily: FontFamily = EditorialSerifFamily,
    lineHeightMultiplier: Float = 1.54f,
    textAlign: TextAlign = TextAlign.Start,
    isRtl: Boolean,
    accent: Color,
    transliteration: String? = null,
    findQuery: String = "",
    activeFindOccurrenceIndex: Int? = null,
    modifier: Modifier = Modifier
) {
    val styledText = buildHighlightedChapterText(
        text = text,
        query = findQuery,
        activeOccurrenceIndex = activeFindOccurrenceIndex
    )
    Column(modifier = modifier) {
        Text(
            text = badge.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
        Spacer(modifier = Modifier.height(4.dp))
        CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Text(
                text = styledText,
                fontFamily = if (isRtl) MaterialTheme.typography.bodyLarge.fontFamily else fontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
                textAlign = if (isRtl) TextAlign.Start else textAlign,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (!transliteration.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "TRANSLITERAÇÃO (PRONÚNCIA)",
                style = MaterialTheme.typography.labelSmall,
                color = accent.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = transliteration,
                    fontFamily = fontFamily,
                    fontSize = (fontSizeSp - 2.5f).coerceIn(13.5f, 18.5f).sp,
                    lineHeight = ((fontSizeSp - 2.5f).coerceIn(13.5f, 18.5f) * 1.46f).sp,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
internal fun SmallMetaChip(
    label: String,
    tint: Color,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(6.dp),
            color = tint.copy(alpha = 0.14f),
            modifier = modifier
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
    } else {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = tint.copy(alpha = 0.14f),
            modifier = modifier
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
internal fun EmptyPassageCard(
    bookName: String,
    chapter: Int,
    translationName: String,
    availableBookChapters: List<Int>,
    onJumpToChapter: (Int) -> Unit,
    onOpenPicker: () -> Unit,
    onOpenTranslationPicker: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "$bookName $chapter não está disponível em $translationName",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Este livro não pertence ao testamento do texto original selecionado (ex.: livros do Antigo Testamento não constam no Grego NT e livros do Novo Testamento não constam no Hebraico AT). Escolha uma das traduções em português ou abra outro capítulo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (availableBookChapters.isNotEmpty()) {
                    Button(
                        onClick = { onJumpToChapter(availableBookChapters.first()) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Abrir $bookName ${availableBookChapters.first()}")
                    }
                }
                Button(
                    onClick = onOpenTranslationPicker,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Escolher versão em português")
                }
                OutlinedButton(
                    onClick = onOpenPicker,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ver capítulos disponíveis")
                }
            }
        }
    }
}

@Composable
internal fun FloatingChapterNavigatorPill(
    bookName: String,
    chapter: Int,
    isFullscreen: Boolean,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onOpenBookPicker: () -> Unit,
    onOpenFontSheet: () -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier.testTag("floating_chapter_navigator_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                onClick = onPreviousChapter,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("floating_prev_chapter_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Capítulo anterior",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Ant.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                onClick = onOpenBookPicker,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("floating_passage_picker_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "$bookName $chapter",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Escolher livro e capítulo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Surface(
                onClick = onNextChapter,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("floating_next_chapter_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Próx.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Próximo capítulo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (isFullscreen) {
                IconButton(
                    onClick = onOpenFontSheet,
                    modifier = Modifier.testTag("floating_font_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FormatSize,
                                contentDescription = "Ajustar tamanho da fonte e tema",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                onClick = onToggleFullscreen,
                shape = RoundedCornerShape(999.dp),
                color = if (isFullscreen) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("floating_toggle_fullscreen_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = if (isFullscreen) "Sair do modo tela cheia" else "Modo leitura em tela cheia",
                        tint = if (isFullscreen) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    if (isFullscreen) {
                        Text(
                            text = "Sair",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FullscreenContinuousChapterView(
    book: BibleBook?,
    chapter: Int,
    translationLabel: String,
    verses: List<BibleVerse>,
    isRtl: Boolean,
    fontSizeSp: Float,
    fontFamily: FontFamily = EditorialSerifFamily,
    lineHeightMultiplier: Float = 1.68f,
    textAlign: TextAlign = TextAlign.Start,
    horizontalMarginDp: androidx.compose.ui.unit.Dp = 22.dp,
    highlightsByVerse: Map<Int, VerseHighlight>,
    notesByVerse: Map<Int, List<VerseNote>>,
    bookmarkedVerseKeys: Set<String>,
    highlightedVerseNumber: Int? = null,
    pendingVerseScroll: PendingVerseScroll? = null,
    onFocusedVerseResolved: (Int?, Long) -> Unit = { _, _ -> },
    isCurrentChapterRead: Boolean,
    onSelectVerse: (BibleVerse) -> Unit,
    onToggleChapterRead: () -> Unit,
    onNavigateAdjacentChapter: (Boolean) -> Unit,
    onOpenBookPicker: () -> Unit,
    onExitFullscreen: () -> Unit
) {
    val versesByNumber = remember(verses) { verses.associateBy { it.verse } }
    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    // Build continuous unbroken literary prose where verses are NOT divided into individual card blocks
    val continuousAnnotatedText = remember(
        verses,
        highlightsByVerse,
        notesByVerse,
        bookmarkedVerseKeys,
        highlightedVerseNumber,
        primaryColor,
        primaryContainerColor,
        secondaryColor,
        tertiaryColor,
        onSurfaceColor
    ) {
        buildAnnotatedString {
            verses.forEachIndexed { index, verse ->
                val highlightTheme = HighlightTheme.fromId(highlightsByVerse[verse.verse]?.themeId)
                val hasNotes = notesByVerse[verse.verse].orEmpty().isNotEmpty()
                val isBookmarked = "${verse.bookId}:${verse.chapter}:${verse.verse}" in bookmarkedVerseKeys
                val isFocused = highlightedVerseNumber == verse.verse

                pushStringAnnotation(tag = "VERSE_NUM", annotation = verse.verse.toString())

                // Superscript verse number + subtle inline study badges
                withStyle(
                    SpanStyle(
                        fontFamily = ScholarMonoFamily,
                        fontSize = (fontSizeSp * 0.62f).coerceIn(11f, 16f).sp,
                        fontWeight = FontWeight.Bold,
                        color = highlightTheme?.accentColor ?: primaryColor,
                        baselineShift = BaselineShift.Superscript
                    )
                ) {
                    append("${verse.verse}")
                    if (isBookmarked) append("★")
                    if (hasNotes) append("•")
                    append("\u00A0")
                }

                // Continuous flowing verse text (with inline highlight marker if highlighted)
                withStyle(
                    SpanStyle(
                        color = onSurfaceColor,
                        background = when {
                            isFocused -> primaryContainerColor
                            highlightTheme != null -> highlightTheme.backgroundColor
                            else -> Color.Transparent
                        }
                    )
                ) {
                    append(verse.text.trim())
                }

                pop()

                if (index < verses.lastIndex) {
                    append("  ")
                }
            }
        }
    }

    val scrollState = rememberScrollState()
    var textLayoutResult by remember(book?.id, chapter) { mutableStateOf<TextLayoutResult?>(null) }
    var proseTopPx by remember(book?.id, chapter) { mutableIntStateOf(0) }

    LaunchedEffect(book?.id, chapter, verses, pendingVerseScroll, textLayoutResult, proseTopPx) {
        val target = pendingVerseScroll ?: return@LaunchedEffect
        val firstV = verses.firstOrNull() ?: return@LaunchedEffect
        if (firstV.bookId != target.bookId || firstV.chapter != target.chapter) {
            return@LaunchedEffect
        }
        val layout = textLayoutResult ?: return@LaunchedEffect
        val span = continuousAnnotatedText
            .getStringAnnotations(tag = "VERSE_NUM", start = 0, end = continuousAnnotatedText.length)
            .firstOrNull { it.item.toIntOrNull() == target.verse }
        if (span != null) {
            val line = layout.getLineForOffset(span.start)
            val lineTopPx = layout.getLineTop(line).toInt()
            scrollState.animateScrollTo((proseTopPx + lineTopPx - 24).coerceAtLeast(0))
            onFocusedVerseResolved(target.verse, target.requestId)
        } else {
            scrollState.animateScrollTo(0)
            onFocusedVerseResolved(if (target.verse == 1) 1 else null, target.requestId)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("fullscreen_continuous_reader"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(start = horizontalMarginDp, end = horizontalMarginDp, top = 18.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Minimal, distraction-free editorial chapter header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val testamentLabel = if (book?.testament == "AT") "Antigo Testamento" else "Novo Testamento"
                    Text(
                        text = "$testamentLabel · $translationLabel · Leitura Contínua",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.clickable(onClick = onOpenBookPicker)
                    ) {
                        Text(
                            text = "${book?.name ?: "Capítulo"} $chapter",
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = fontFamily,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Trocar livro ou capítulo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    onClick = onExitFullscreen,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("top_exit_fullscreen_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FullscreenExit,
                            contentDescription = "Sair da tela cheia",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Tela Normal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Continuous unbroken prose block (verses flow seamlessly without card dividers)
            CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Text(
                    text = continuousAnnotatedText,
                    fontFamily = if (isRtl) MaterialTheme.typography.bodyLarge.fontFamily else fontFamily,
                    fontSize = (if (isRtl) fontSizeSp + 2f else fontSizeSp).sp,
                    lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
                    textAlign = if (isRtl) TextAlign.Start else textAlign,
                    color = MaterialTheme.colorScheme.onSurface,
                    onTextLayout = { textLayoutResult = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            proseTopPx = coords.positionInParent().y.toInt()
                        }
                        .testTag("fullscreen_continuous_prose_text")
                        .pointerInput(continuousAnnotatedText) {
                            detectTapGestures(
                                onTap = { tapOffset ->
                                    val layout = textLayoutResult ?: return@detectTapGestures
                                    val charOffset = layout.getOffsetForPosition(tapOffset)
                                    val matchedVerseNum = continuousAnnotatedText
                                        .getStringAnnotations(
                                            tag = "VERSE_NUM",
                                            start = charOffset,
                                            end = charOffset
                                        )
                                        .firstOrNull()
                                        ?.item
                                        ?.toIntOrNull()
                                    if (matchedVerseNum != null) {
                                        versesByNumber[matchedVerseNum]?.let(onSelectVerse)
                                    }
                                }
                            )
                        }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Minimal end-of-chapter actions in fullscreen mode
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dica: toque em qualquer versículo no texto contínuo para abrir exegese ou destacar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                FilterChip(
                    selected = isCurrentChapterRead,
                    onClick = onToggleChapterRead,
                    label = {
                        Text(if (isCurrentChapterRead) "Capítulo Lido ✓" else "Marcar Lido")
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isCurrentChapterRead) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onNavigateAdjacentChapter(false) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cap. Anterior")
                }
                Button(
                    onClick = { onNavigateAdjacentChapter(true) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Próximo Cap.")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}



@Composable
internal fun ChapterTtsMiniPlayerBar(
    ttsState: TtsPlaybackState,
    onPlayPause: () -> Unit,
    onPreviousVerse: () -> Unit,
    onNextVerse: () -> Unit,
    onCycleRate: () -> Unit,
    onOpenAudioSettings: () -> Unit,
    onStop: () -> Unit
) {
    val progressFraction = if (ttsState.totalVerses > 0) {
        ((ttsState.currentVerseIndex + 1).toFloat() / ttsState.totalVerses.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 8.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .testTag("chapter_tts_mini_player")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (ttsState.isOwnVoiceInstalled) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = ttsState.errorMessage
                                ?: if (ttsState.isSynthesizing) "Preparando áudio..."
                                else ttsState.activeEngineLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ttsState.errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${ttsState.passageLabel} · v.${ttsState.currentVerseNumber} (${ttsState.currentVerseIndex + 1}/${ttsState.totalVerses.coerceAtLeast(1)})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ttsState.formattedSleepRemaining?.let { remaining ->
                        Surface(
                            onClick = onOpenAudioSettings,
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.testTag("tts_sleep_timer_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = remaining,
                                    fontFamily = ScholarMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onCycleRate,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.testTag("tts_rate_cycle_button")
                    ) {
                        Text(
                            text = "${ttsState.speechRate}x",
                            fontFamily = ScholarMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier.fillMaxWidth().height(2.5.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onOpenAudioSettings,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("tts_audio_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (ttsState.isOwnVoiceInstalled) "Voz Própria & Timer" else "Baixar Voz Própria",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onPreviousVerse,
                        enabled = ttsState.currentVerseIndex > 0
                    ) {
                        Icon(
                            Icons.Rounded.SkipPrevious,
                            contentDescription = "Versículo anterior",
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (!ttsState.isOwnVoiceInstalled) {
                                onOpenAudioSettings()
                            } else {
                                onPlayPause()
                            }
                        },
                        modifier = Modifier.testTag("tts_play_pause_button")
                    ) {
                        if (ttsState.isSynthesizing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = if (ttsState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (ttsState.isPlaying) "Pausar narração" else "Continuar narração",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(
                        onClick = onNextVerse,
                        enabled = ttsState.currentVerseIndex < ttsState.totalVerses - 1
                    ) {
                        Icon(
                            Icons.Rounded.SkipNext,
                            contentDescription = "Próximo versículo",
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onStop,
                        modifier = Modifier.testTag("tts_stop_button")
                    ) {
                        Icon(
                            Icons.Rounded.Stop,
                            contentDescription = "Parar narração",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}



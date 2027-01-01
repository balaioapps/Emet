package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.OutlineWithTopics
import com.example.domain.DailyDevotionalEntry
import com.example.domain.DevotionalEditorialFormatter
import com.example.domain.DevotionalPeriod
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ScholarMonoFamily
import com.example.ui.viewmodel.DevotionalUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DevotionalReaderOverlay(
    state: DevotionalUiState,
    onDismiss: () -> Unit,
    onSelectPeriod: (DevotionalPeriod) -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToToday: () -> Unit,
    onSelectEntry: (String, DevotionalPeriod) -> Unit,
    onSetMonthFilter: (Int?) -> Unit,
    onSetExplorerPeriodFilter: (DevotionalPeriod?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleRead: (String, DevotionalPeriod) -> Unit,
    onAcceptNightVigilSuggestion: () -> Unit,
    onDismissNightVigilSuggestion: () -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onOpenAnchorChapter: (bookId: Int, chapter: Int, verse: Int?) -> Unit,
    onShareDevotionalText: (entry: DailyDevotionalEntry, resolvedVerseText: String, translationShort: String) -> Unit,
    onGeneratePreviewOutline: (DailyDevotionalEntry) -> Unit,
    onClearPreviewOutline: () -> Unit,
    onSavePdfFromOutline: (OutlineWithTopics) -> Unit,
    onSharePdfFromOutline: (OutlineWithTopics) -> Unit,
    onOpenInPulpit: (DailyDevotionalEntry, OutlineWithTopics) -> Unit,
    onOpenInDraftEditor: (DailyDevotionalEntry, OutlineWithTopics) -> Unit,
    onSendToOutlinesTab: (DailyDevotionalEntry, OutlineWithTopics) -> Unit,
    onResetDevotionalProgress: () -> Unit = {}
) {
    var showExplorerSheet by remember { mutableStateOf(false) }
    var showResetDevotionalDialog by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val entry = state.selectedEntry
    val isEvening = state.selectedPeriod == DevotionalPeriod.EVENING

    val accentColor by animateColorAsState(
        targetValue = if (isEvening) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
        label = "devotional_accent"
    )
    val accentContainer by animateColorAsState(
        targetValue = if (isEvening) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
        label = "devotional_accent_container"
    )
    val onAccentContainer by animateColorAsState(
        targetValue = if (isEvening) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
        label = "devotional_on_accent_container"
    )

    LaunchedEffect(entry?.uniqueKey) {
        scrollState.scrollTo(0)
    }

    BackHandler {
        when {
            showExplorerSheet -> showExplorerSheet = false
            state.previewOutline != null -> onClearPreviewOutline()
            else -> onDismiss()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout)
            .testTag("devotional_reader_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Top Editorial Header
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("devotional_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_close)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEvening) {
                                        stringResource(R.string.devotional_period_evening)
                                    } else {
                                        stringResource(R.string.devotional_title_main)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = EditorialSerifFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "C. H. Spurgeon · ${state.readCount}/366 manhã · ${state.eveningReadCount}/366 vigília",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (state.selectedDateKey != state.todayDateKey && state.todayDateKey.isNotBlank()) {
                                TextButton(
                                    onClick = onJumpToToday,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("devotional_today_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Today,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Hoje", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            if (state.totalReadCount > 0) {
                                IconButton(
                                    onClick = { showResetDevotionalDialog = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("devotional_reset_progress_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = "Reiniciar progresso do devocional",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            FilledTonalButton(
                                onClick = { showExplorerSheet = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("devotional_explorer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Acervo", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    // Period Switcher: Manhã | Vigília da Noite
                    if (entry != null) {
                        val isMorningDone = state.selectedDateKey in state.readDateKeys
                        val isEveningDone = state.selectedDateKey in state.readEveningDateKeys
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DevotionalPeriodPill(
                                label = stringResource(R.string.devotional_period_morning),
                                icon = Icons.Rounded.WbSunny,
                                selected = !isEvening,
                                completed = isMorningDone,
                                activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                activeBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                onClick = { onSelectPeriod(DevotionalPeriod.MORNING) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("devotional_period_morning_tab")
                            )
                            DevotionalPeriodPill(
                                label = stringResource(R.string.devotional_period_evening),
                                icon = Icons.Rounded.NightsStay,
                                selected = isEvening,
                                completed = isEveningDone,
                                activeContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                activeContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                activeBorderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.50f),
                                onClick = { onSelectPeriod(DevotionalPeriod.EVENING) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("devotional_period_evening_tab")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))

                        // Day Switcher Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = onPreviousDay,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("devotional_prev_day_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_devotional_prev_day)
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showExplorerSheet = true }
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${entry.dateLabelPt} · Dia ${entry.dayOfYear}/366",
                                    fontFamily = ScholarMonoFamily,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                                val isToday = entry.dateKey == state.todayDateKey
                                if (isToday) {
                                    Text(
                                        text = if (isEvening) "Vigília de hoje" else "Leitura de hoje",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            IconButton(
                                onClick = onNextDay,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("devotional_next_day_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = stringResource(R.string.cd_devotional_next_day)
                                )
                            }
                        }
                    }
                }
            }

            if (state.isLoading || entry == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = accentColor)
                        Text(
                            text = "Carregando devocional offline...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val isRead = state.isEntryRead(entry)
                val displayVerseText = state.resolvedBibleVerseText.ifBlank { entry.keyVerseQuotePt }
                val transShort = state.resolvedTranslationShortName.ifBlank { "KJF" }
                val fontSizeSp = state.devotionalFontSizeSp.coerceIn(15f, 24f)
                val editorialBlocks = remember(entry.uniqueKey) {
                    DevotionalEditorialFormatter.formatBlocks(entry.paragraphsPt)
                }
                val cdDecreaseFont = stringResource(R.string.cd_devotional_font_decrease)
                val cdIncreaseFont = stringResource(R.string.cd_devotional_font_increase)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(entry.uniqueKey) {
                            var cumulativeDragX = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { cumulativeDragX = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    cumulativeDragX += dragAmount
                                },
                                onDragEnd = {
                                    when {
                                        cumulativeDragX < -115f -> onNextDay()
                                        cumulativeDragX > 115f -> onPreviousDay()
                                    }
                                    cumulativeDragX = 0f
                                },
                                onDragCancel = { cumulativeDragX = 0f }
                            )
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .align(Alignment.TopCenter)
                            .fillMaxHeight()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 22.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // Editorial Reading Bar: Reading time + Typography size controls (A- / A+)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = accentContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isEvening) Icons.Rounded.NightsStay else Icons.Rounded.WbSunny,
                                            contentDescription = null,
                                            tint = onAccentContainer,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = entry.period.labelPt.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp,
                                            color = onAccentContainer
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${entry.estimatedReadingMinutes} min",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Font Size Adjuster (48dp touch targets)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onAdjustFontSize(-1f) },
                                        enabled = fontSizeSp > 15f,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .semantics { contentDescription = cdDecreaseFont }
                                            .testTag("devotional_font_decrease_button")
                                    ) {
                                        Text(
                                            text = "A-",
                                            fontFamily = EditorialSerifFamily,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (fontSizeSp > 15f) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                            }
                                        )
                                    }
                                    Text(
                                        text = "${fontSizeSp.roundToInt()}",
                                        fontFamily = ScholarMonoFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accentColor,
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                    IconButton(
                                        onClick = { onAdjustFontSize(1f) },
                                        enabled = fontSizeSp < 24f,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .semantics { contentDescription = cdIncreaseFont }
                                            .testTag("devotional_font_increase_button")
                                    ) {
                                        Text(
                                            text = "A+",
                                            fontFamily = EditorialSerifFamily,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (fontSizeSp < 24f) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Devotional Headline
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = entry.titlePt,
                                fontFamily = EditorialSerifFamily,
                                fontSize = (fontSizeSp + 8f).coerceIn(24f, 31f).sp,
                                lineHeight = ((fontSizeSp + 8f).coerceIn(24f, 31f) * 1.26f).sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )

                            // Theme tags + Read pill
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isRead) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = accentContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Concluído",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = onAccentContainer
                                            )
                                        }
                                    }
                                }
                                entry.themeTags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Anchor Scripture Epigraph Card (Editorial Classic left accent rule)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(accentColor)
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "${entry.scriptureRefPt} · $transShort",
                                        fontFamily = ScholarMonoFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor
                                    )
                                    Text(
                                        text = "“$displayVerseText”",
                                        fontFamily = EditorialSerifFamily,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = (fontSizeSp + 0.5f).sp,
                                        lineHeight = ((fontSizeSp + 0.5f) * 1.54f).sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    TextButton(
                                        onClick = { onOpenAnchorChapter(entry.bookId, entry.chapter, entry.verseStart) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .align(Alignment.End)
                                            .heightIn(min = 48.dp)
                                            .testTag("devotional_open_bible_chapter_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Abrir capítulo na Bíblia",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = accentColor
                                        )
                                    }
                                }
                            }
                        }

                        // Classic Editorial Meditation Body (Short serif paragraphs + poetic hymn stanzas)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("devotional_editorial_body")
                        ) {
                            editorialBlocks.forEach { block ->
                                if (block.isPoetic) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .height(IntrinsicSize.Min)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.5.dp)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(accentColor.copy(alpha = 0.55f))
                                        )
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Text(
                                            text = block.text,
                                            fontFamily = EditorialSerifFamily,
                                            fontStyle = FontStyle.Italic,
                                            fontSize = (fontSizeSp - 0.5f).coerceAtLeast(14.5f).sp,
                                            lineHeight = ((fontSizeSp - 0.5f).coerceAtLeast(14.5f) * 1.56f).sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = block.text,
                                        fontFamily = EditorialSerifFamily,
                                        fontSize = fontSizeSp.sp,
                                        lineHeight = (fontSizeSp * 1.62f).sp,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Subtle Classic Editorial End-Mark
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                            Text(
                                text = "✦  C. H. SPURGEON  ✦",
                                fontFamily = ScholarMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                textAlign = TextAlign.Center
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                        }

                        // Reading Completion + Share Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val readButtonColors = if (isRead) {
                                ButtonDefaults.filledTonalButtonColors(
                                    containerColor = accentContainer,
                                    contentColor = onAccentContainer
                                )
                            } else {
                                ButtonDefaults.filledTonalButtonColors()
                            }
                            FilledTonalButton(
                                onClick = { onToggleRead(entry.dateKey, entry.period) },
                                colors = readButtonColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("devotional_toggle_read_button")
                            ) {
                                Icon(
                                    imageVector = if (isRead) Icons.Rounded.CheckCircle else Icons.Rounded.TaskAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isRead -> "Concluído"
                                        isEvening -> "Concluir vigília"
                                        else -> "Concluir manhã"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = { onShareDevotionalText(entry, displayVerseText, transShort) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("devotional_share_text_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Compartilhar",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }

                        // Discreet Post-Morning "Vigília da Noite" Suggestion Card
                        AnimatedVisibility(
                            visible = state.showNightVigilSuggestion,
                            enter = expandVertically(
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            ) + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            NightVigilSuggestionCard(
                                eveningPreview = state.selectedDayEveningEntry,
                                onAccept = onAcceptNightVigilSuggestion,
                                onDismiss = onDismissNightVigilSuggestion
                            )
                        }

                        if (state.previewOutline == null) {
                            Button(
                                onClick = { onGeneratePreviewOutline(entry) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("devotional_structure_outline_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Estruturar p/ Pregação & PDF",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        // Structured Sermon Preview Panel (Ephemeral in Memory until Explicitly Sent to Esboços)
                        val previewOutline = state.previewOutline
                        AnimatedVisibility(visible = previewOutline != null) {
                            if (previewOutline != null) {
                                DevotionalSermonPreviewCard(
                                    entry = entry,
                                    preview = previewOutline,
                                    onDismissPreview = onClearPreviewOutline,
                                    onSavePdf = { onSavePdfFromOutline(previewOutline) },
                                    onSharePdf = { onSharePdfFromOutline(previewOutline) },
                                    onOpenPulpit = { onOpenInPulpit(entry, previewOutline) },
                                    onEditDraft = { onOpenInDraftEditor(entry, previewOutline) },
                                    onSendToOutlinesTab = { onSendToOutlinesTab(entry, previewOutline) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    if (showExplorerSheet) {
        DevotionalExplorerBottomSheet(
            state = state,
            onSelectEntry = { dateKey, period ->
                onSelectEntry(dateKey, period)
                showExplorerSheet = false
            },
            onSetMonthFilter = onSetMonthFilter,
            onSetPeriodFilter = onSetExplorerPeriodFilter,
            onSearchQueryChange = onSearchQueryChange,
            onDismiss = { showExplorerSheet = false }
        )
    }

    if (showResetDevotionalDialog) {
        AlertDialog(
            onDismissRequest = { showResetDevotionalDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Reiniciar progresso do devocional?") },
            text = {
                Text(
                    "Todos os ${state.readCount} dia(s) da manhã e ${state.eveningReadCount} dia(s) da vigília marcados como lidos serão zerados."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetDevotionalProgress()
                        showResetDevotionalDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Reiniciar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDevotionalDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun DevotionalPeriodPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    completed: Boolean,
    activeContainerColor: androidx.compose.ui.graphics.Color,
    activeContentColor: androidx.compose.ui.graphics.Color,
    activeBorderColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) activeContainerColor else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.75.dp,
            color = if (selected) activeBorderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) activeContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) activeContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (completed) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (selected) activeContentColor else MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

@Composable
private fun NightVigilSuggestionCard(
    eveningPreview: DailyDevotionalEntry?,
    onAccept: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("devotional_night_vigil_suggestion_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.NightsStay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.devotional_night_vigil_prompt_title),
                        fontFamily = EditorialSerifFamily,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.devotional_night_vigil_prompt_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (eveningPreview != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Meditação noturna · ${eveningPreview.scriptureRefPt}",
                            fontFamily = ScholarMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = eveningPreview.titlePt,
                            fontFamily = EditorialSerifFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onAccept,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("devotional_accept_night_vigil_button")
                ) {
                    Text(
                        text = stringResource(R.string.devotional_night_vigil_prompt_accept),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("devotional_dismiss_night_vigil_button")
                ) {
                    Text(
                        text = stringResource(R.string.devotional_night_vigil_prompt_dismiss),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

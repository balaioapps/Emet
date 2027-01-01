package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.EmetAppTheme
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineVerseTrayItem
import com.example.data.model.OutlineWithTopics
import com.example.data.model.PulpitViewMode
import com.example.data.model.ReaderFontStyle
import com.example.domain.LexicalDiffEngine
import com.example.domain.RichTextEngine
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.EmetTheme
import com.example.ui.theme.ScholarMonoFamily
import com.example.ui.theme.toFontFamily
import com.example.ui.viewmodel.PulpitSessionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface PulpitSectionItem {
    val key: String
    val pillLabel: String

    data class Intro(val rawText: String) : PulpitSectionItem {
        override val key: String = "intro"
        override val pillLabel: String = "Introdução"
    }

    data class Topic(val index: Int, val topic: OutlineTopic) : PulpitSectionItem {
        override val key: String = "topic_${topic.id}_$index"
        override val pillLabel: String = topic.dayLabel.trim().ifBlank { "Tópico ${romanNumeral(index + 1)}" }
    }

    data class Conclusion(val rawText: String) : PulpitSectionItem {
        override val key: String = "conclusion"
        override val pillLabel: String = "Conclusão"
    }

    data class SupportTray(val items: List<OutlineVerseTrayItem>) : PulpitSectionItem {
        override val key: String = "tray"
        override val pillLabel: String = "Caixinha (${items.size})"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PulpitModeScreen(
    session: PulpitSessionState,
    currentGlobalTheme: EmetAppTheme,
    readerFontStyle: ReaderFontStyle = ReaderFontStyle.NEWSREADER,
    books: List<BibleBook>,
    translations: List<BibleTranslation> = emptyList(),
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onAdjustTargetMinutes: (Int) -> Unit = {},
    onToggleCountdownMode: () -> Unit = {},
    onToggleSectionCompleted: (String) -> Unit = {},
    onSetViewMode: (PulpitViewMode) -> Unit = {},
    onSetActiveCardIndex: (Int) -> Unit = {},
    onToggleCompactHeader: () -> Unit = {},
    onSetAllVersesExpanded: (Boolean) -> Unit = {},
    onSetFontSize: (Float) -> Unit,
    onToggleLineHeight: () -> Unit,
    onToggleAmoled: () -> Unit,
    onToggleTeleprompter: () -> Unit = {},
    onPauseTeleprompter: () -> Unit = {},
    onSetTeleprompterSpeed: (Int) -> Unit = {},
    onResolveVerse: suspend (String) -> Pair<String, String>?,
    onResolveBasePassage: (suspend (String) -> Pair<String, String>?)? = null,
    onInspectStrong: (String) -> Unit,
    onSaveDeliveryLog: (Long, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onClose: () -> Unit,
    luminaState: com.example.ui.viewmodel.LuminaUiState = com.example.ui.viewmodel.LuminaUiState(),
    onOpenLuminaConnect: () -> Unit = {},
    onSendOutlineToLumina: (OutlineWithTopics, Boolean) -> Unit = { _, _ -> },
    onProjectSlideToLumina: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onProjectReferenceToLumina: (String) -> Unit = {},
    onSendLuminaCommand: (com.example.domain.LuminaCommandAction, Int?) -> Unit = { _, _ -> },
    onToggleLuminaRemoteBar: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val outlineWithTopics = session.outlineWithTopics ?: return
    val effectiveTheme = if (session.amoledOverride) EmetAppTheme.AMOLED else currentGlobalTheme
    val deliveryFontFamily = readerFontStyle.toFontFamily()

    EmetTheme(appTheme = effectiveTheme) {
        val context = LocalContext.current
        val haptic = LocalHapticFeedback.current
        val scope = rememberCoroutineScope()
        val listState = rememberLazyListState()
        val booksById = remember(books) { books.associateBy { it.id } }
        val translationsById = remember(translations) { translations.associateBy { it.id } }

        var keepScreenOn by remember { mutableStateOf(true) }
        var showControlsDrawer by remember { mutableStateOf(false) }
        var showPostSermonDialog by remember { mutableStateOf(false) }
        var showConfirmExitDialog by remember { mutableStateOf(false) }
        val latestFontSizeSp by rememberUpdatedState(session.fontSizeSp)
        val expandedVerses = remember { mutableStateMapOf<String, Pair<String, String>>() }
        var basePassageExpanded by remember(outlineWithTopics.outline.id) { mutableStateOf(false) }
        var basePassageData by remember(outlineWithTopics.outline.id) { mutableStateOf<Pair<String, String>?>(null) }
        var basePassageAttempted by remember(outlineWithTopics.outline.id) { mutableStateOf(false) }

        val topics = outlineWithTopics.sortedTopics
        val outline = outlineWithTopics.outline
        val hasIntro = outline.introductionRich.isNotBlank()
        val hasConclusion = outline.conclusionRich.isNotBlank()
        val trayItems = outlineWithTopics.sortedTrayItems

        val sections = remember(outline, topics, trayItems) {
            buildList {
                if (hasIntro) add(PulpitSectionItem.Intro(outline.introductionRich))
                topics.forEachIndexed { idx, topic ->
                    val hasContent = topic.title.isNotBlank() ||
                        topic.bodyRich.isNotBlank() ||
                        topic.dayLabel.isNotBlank() ||
                        topic.linkedReferences.isNotBlank() ||
                        topic.strongRefs.isNotBlank()
                    if (hasContent) {
                        add(PulpitSectionItem.Topic(idx, topic))
                    }
                }
                if (hasConclusion) add(PulpitSectionItem.Conclusion(outline.conclusionRich))
                val validTray = trayItems.filter { it.referenceLabel.isNotBlank() || it.verseText.isNotBlank() }
                if (validTray.isNotEmpty()) add(PulpitSectionItem.SupportTray(validTray))
            }
        }

        val allLinkedRefCodes = remember(topics) {
            topics.flatMap { topic ->
                topic.linkedReferences.split(";").map { it.trim() }.filter { it.isNotEmpty() }
            }.distinct()
        }

        val activeUncompletedKey = remember(sections, session.completedSectionKeys) {
            sections.firstOrNull { it.key !in session.completedSectionKeys }?.key
        }

        val completedCount = remember(sections, session.completedSectionKeys) {
            sections.count { it.key in session.completedSectionKeys }
        }
        val remainingSectionsCount = (sections.size - completedCount).coerceAtLeast(0)

        fun toggleBasePassage() {
            onPauseTeleprompter()
            if (basePassageExpanded) {
                basePassageExpanded = false
            } else {
                basePassageExpanded = true
                if (basePassageData == null && !basePassageAttempted && onResolveBasePassage != null) {
                    scope.launch {
                        val resolved = onResolveBasePassage(outline.baseReference)
                        basePassageData = resolved
                        basePassageAttempted = true
                    }
                }
            }
        }

        fun requestClosePulpit() {
            when {
                session.elapsedSeconds >= 60 && outline.id > 0L -> {
                    if (session.timerRunning) onToggleTimer()
                    onPauseTeleprompter()
                    showPostSermonDialog = true
                }
                session.timerRunning || session.elapsedSeconds > 0 -> {
                    onPauseTeleprompter()
                    showConfirmExitDialog = true
                }
                else -> onClose()
            }
        }

        BackHandler(onBack = ::requestClosePulpit)

        // Bulk expand/collapse all verses when toggled
        LaunchedEffect(session.allVersesExpanded, allLinkedRefCodes) {
            if (session.allVersesExpanded) {
                allLinkedRefCodes.forEach { ref ->
                    if (!expandedVerses.containsKey(ref)) {
                        val resolved = onResolveVerse(ref)
                        if (resolved != null) {
                            expandedVerses[ref] = resolved
                        }
                    }
                }
            } else if (expandedVerses.isNotEmpty() && allLinkedRefCodes.isNotEmpty()) {
                expandedVerses.clear()
            }
        }

        // Smooth continuous Teleprompter auto-scroll loop (only in continuous scroll mode)
        LaunchedEffect(session.isTeleprompterActive, session.teleprompterSpeedLevel, session.viewMode) {
            if (!session.isTeleprompterActive || session.viewMode != PulpitViewMode.CONTINUOUS_SCROLL) {
                return@LaunchedEffect
            }
            val pxPerTick = when (session.teleprompterSpeedLevel) {
                1 -> 0.85f
                2 -> 1.45f
                3 -> 2.35f
                4 -> 3.50f
                5 -> 5.20f
                else -> 1.45f
            }
            while (session.isTeleprompterActive && session.viewMode == PulpitViewMode.CONTINUOUS_SCROLL) {
                if (!listState.canScrollForward) {
                    onPauseTeleprompter()
                    break
                }
                val consumed = listState.scrollBy(pxPerTick)
                if (consumed == 0f && !listState.canScrollForward) {
                    onPauseTeleprompter()
                    break
                }
                delay(28L)
            }
        }

        val targetSeconds = session.effectiveTargetMinutes * 60
        val elapsedSeconds = session.elapsedSeconds
        val progress = (elapsedSeconds.toFloat() / targetSeconds.toFloat()).coerceIn(0f, 1f)
        val isOvertime = elapsedSeconds > targetSeconds
        val remainingSeconds = targetSeconds - elapsedSeconds
        val isNearEnd = !isOvertime && remainingSeconds in 1..300 && elapsedSeconds > 0

        // Gentle haptic feedback when entering last 5 minutes or overtime
        LaunchedEffect(session.warning5MinTriggered) {
            if (session.warning5MinTriggered) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
        LaunchedEffect(session.overtimeTriggered) {
            if (session.overtimeTriggered) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }

        val pulseTransition = rememberInfiniteTransition(label = "overtime_pulse")
        val overtimeAlpha by pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.45f,
            animationSpec = infiniteRepeatable(
                animation = tween(750),
                repeatMode = RepeatMode.Reverse
            ),
            label = "overtime_alpha"
        )

        // Keep screen awake during Pulpit Mode
        DisposableEffect(keepScreenOn) {
            val window = (context as? Activity)?.window
            if (keepScreenOn) {
                window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            onDispose {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        val timerColor = when {
            isOvertime -> MaterialTheme.colorScheme.error
            isNearEnd -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.secondary
        }

        val timerDisplayText = remember(elapsedSeconds, targetSeconds, session.showRemainingCountdown) {
            if (session.showRemainingCountdown) {
                if (elapsedSeconds > targetSeconds) {
                    "+${formatTime(elapsedSeconds - targetSeconds)}"
                } else {
                    "−${formatTime(targetSeconds - elapsedSeconds)}"
                }
            } else {
                "${formatTime(elapsedSeconds)} / ${formatTime(targetSeconds)}"
            }
        }

        val fontSizeSp = session.fontSizeSp
        val lineMult = session.lineHeightMultiplier

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Pulpit Control & Smart Traffic-Light Timer Bar
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 4.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (session.isCompactHeader) {
                        // Compact Focus Mode: single spacious row with Back, Timer, Play/Pause, Expand
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = ::requestClosePulpit,
                                modifier = Modifier.testTag("pulpit_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Sair do Modo Púlpito")
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleCountdownMode() }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("pulpit_timer_toggle_mode"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = timerDisplayText,
                                    fontFamily = ScholarMonoFamily,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = timerColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .alpha(if (isOvertime) overtimeAlpha else 1f)
                                        .testTag("pulpit_timer_text")
                                )
                                if (sections.isNotEmpty()) {
                                    Text(
                                        text = "$completedCount/${sections.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                if (isOvertime) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.alpha(overtimeAlpha)
                                    ) {
                                        Text(
                                            text = "+${formatTime(elapsedSeconds - targetSeconds)}",
                                            fontFamily = ScholarMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onToggleTimer,
                                modifier = Modifier.testTag("pulpit_timer_toggle")
                            ) {
                                Icon(
                                    imageVector = if (session.timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (session.timerRunning) "Pausar cronômetro" else "Iniciar cronômetro",
                                    tint = timerColor
                                )
                            }
                            IconButton(
                                onClick = { onToggleCompactHeader() },
                                modifier = Modifier.testTag("pulpit_compact_header_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Expandir controles do púlpito",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        // Row 1: Navigation, Pulpit status/pace badges, and display actions
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, end = 4.dp, top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                IconButton(
                                    onClick = ::requestClosePulpit,
                                    modifier = Modifier.testTag("pulpit_back_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Sair do Modo Púlpito")
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (session.showRemainingCountdown) "RESTANTE" else "PÚLPITO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (sections.isNotEmpty()) {
                                            Text(
                                                text = "$completedCount/${sections.size} pts",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        if (remainingSectionsCount > 0 && !isOvertime && remainingSeconds > 0) {
                                            val minsPerPoint = (remainingSeconds / 60f) / remainingSectionsCount.toFloat()
                                            val isTightPace = minsPerPoint < 3f && elapsedSeconds > 0
                                            val paceLabel = if (minsPerPoint < 1f) {
                                                "<1m/pt"
                                            } else {
                                                "~${minsPerPoint.toInt().coerceAtLeast(1)}m/pt"
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isTightPace) {
                                                    MaterialTheme.colorScheme.errorContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                },
                                                modifier = Modifier.testTag("pulpit_pace_badge")
                                            ) {
                                                Text(
                                                    text = paceLabel,
                                                    fontFamily = ScholarMonoFamily,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isTightPace) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isTightPace) {
                                                        MaterialTheme.colorScheme.error
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { showControlsDrawer = !showControlsDrawer },
                                    modifier = Modifier.testTag("pulpit_font_toggle")
                                ) {
                                    Icon(
                                        Icons.Rounded.FormatSize,
                                        contentDescription = "Ajustar fonte e tempo",
                                        tint = if (showControlsDrawer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = onOpenLuminaConnect,
                                    modifier = Modifier.testTag("pulpit_lumina_connect_btn")
                                ) {
                                    Icon(
                                        imageVector = if (luminaState.isOnline) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                                        contentDescription = "Conectar ao Lumina Worship",
                                        tint = when (luminaState.connectionStatus) {
                                            com.example.ui.viewmodel.LuminaConnectionStatus.ONLINE -> MaterialTheme.colorScheme.primary
                                            com.example.ui.viewmodel.LuminaConnectionStatus.AWAITING_AUTHORIZATION -> MaterialTheme.colorScheme.tertiary
                                            com.example.ui.viewmodel.LuminaConnectionStatus.OFFLINE,
                                            com.example.ui.viewmodel.LuminaConnectionStatus.PAIRING_REJECTED -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                IconButton(
                                    onClick = onToggleAmoled,
                                    modifier = Modifier.testTag("pulpit_amoled_toggle")
                                ) {
                                    Icon(
                                        Icons.Rounded.Contrast,
                                        contentDescription = "Alternar Preto AMOLED no Púlpito",
                                        tint = if (session.amoledOverride) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        showControlsDrawer = false
                                        onToggleCompactHeader()
                                    },
                                    modifier = Modifier.testTag("pulpit_compact_header_toggle")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Recolher barra (Modo Foco)",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Row 2: Dedicated full-width Timer Pill so 00:00 / 45:00 never wraps
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onToggleCountdownMode() }
                                        .padding(vertical = 8.dp)
                                        .testTag("pulpit_timer_toggle_mode"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = timerDisplayText,
                                        fontFamily = ScholarMonoFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = timerColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .alpha(if (isOvertime) overtimeAlpha else 1f)
                                            .testTag("pulpit_timer_text")
                                    )
                                    if (isNearEnd) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "5 min",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (isOvertime) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            modifier = Modifier.alpha(overtimeAlpha)
                                        ) {
                                            Text(
                                                text = "+${formatTime(elapsedSeconds - targetSeconds)}",
                                                fontFamily = ScholarMonoFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = onToggleTimer,
                                        modifier = Modifier.testTag("pulpit_timer_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (session.timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (session.timerRunning) "Pausar cronômetro" else "Iniciar cronômetro",
                                            tint = timerColor
                                        )
                                    }
                                    IconButton(
                                        onClick = onResetTimer,
                                        modifier = Modifier.testTag("pulpit_timer_reset")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = "Zerar cronômetro",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Expandable Controls Drawer: Font size, Line height, ±5 min target adjust, Keep screen on
                    AnimatedVisibility(visible = !session.isCompactHeader && showControlsDrawer) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${fontSizeSp.toInt()} sp",
                                    fontFamily = ScholarMonoFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Slider(
                                    value = fontSizeSp,
                                    onValueChange = onSetFontSize,
                                    valueRange = 16f..34f,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pulpit_font_slider")
                                )
                                Surface(
                                    onClick = onToggleLineHeight,
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.testTag("pulpit_line_spacing_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.FormatLineSpacing, contentDescription = "Entrelinha", modifier = Modifier.size(15.dp))
                                        Text("${lineMult}×", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Meta: ${session.effectiveTargetMinutes} min",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        onClick = { onAdjustTargetMinutes(-5) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.testTag("pulpit_minus_5_min")
                                    ) {
                                        Text(
                                            text = "−5m",
                                            fontFamily = ScholarMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = { onAdjustTargetMinutes(5) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.testTag("pulpit_plus_5_min")
                                    ) {
                                        Text(
                                            text = "+5m",
                                            fontFamily = ScholarMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { keepScreenOn = !keepScreenOn },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (keepScreenOn) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.testTag("pulpit_wake_toggle")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.LightMode,
                                            contentDescription = "Tela sempre acesa",
                                            tint = if (keepScreenOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (keepScreenOn) "Tela acesa" else "Tela normal",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (keepScreenOn) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                com.example.ui.components.LuminaStatusPill(
                                    state = luminaState,
                                    onClick = onOpenLuminaConnect,
                                    testTag = "pulpit_drawer_lumina_pill"
                                )
                                FilledTonalButton(
                                    onClick = { onSendOutlineToLumina(outlineWithTopics, false) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pulpit_send_outline_lumina_btn")
                                ) {
                                    Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Enviar esboço", style = MaterialTheme.typography.labelMedium)
                                }
                                Button(
                                    onClick = { onSendOutlineToLumina(outlineWithTopics, true) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pulpit_project_cover_lumina_btn")
                                ) {
                                    Icon(Icons.Rounded.Tv, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Projetar capa", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    // Delivery Mode Bar (Scroll vs Cards, Teleprompter, Expand All Verses, Quick Jump Pills)
                    AnimatedVisibility(visible = !session.isCompactHeader) {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // View Mode switcher pill (Rolagem ↔ Cartões)
                            item {
                                val isCardMode = session.viewMode == PulpitViewMode.SECTION_CARDS
                                Surface(
                                    onClick = {
                                        onSetViewMode(
                                            if (isCardMode) PulpitViewMode.CONTINUOUS_SCROLL else PulpitViewMode.SECTION_CARDS
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isCardMode) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("pulpit_view_mode_toggle")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isCardMode) Icons.Rounded.ViewCarousel else Icons.Rounded.ViewAgenda,
                                            contentDescription = "Alternar modo Rolagem ou Cartões",
                                            tint = if (isCardMode) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (isCardMode) "Cartões" else "Rolagem",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCardMode) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            // Teleprompter controls (only in scroll mode)
                            if (session.viewMode == PulpitViewMode.CONTINUOUS_SCROLL) {
                                item {
                                    Surface(
                                        onClick = onToggleTeleprompter,
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (session.isTeleprompterActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .testTag("pulpit_teleprompter_toggle")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (session.isTeleprompterActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (session.isTeleprompterActive) "Pausar Teleprompter" else "Ativar Teleprompter",
                                                tint = if (session.isTeleprompterActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = if (session.isTeleprompterActive) "Rolando" else "Teleprompter",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (session.isTeleprompterActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                                item {
                                    Surface(
                                        onClick = {
                                            val nextSpeed = if (session.teleprompterSpeedLevel >= 5) 1 else session.teleprompterSpeedLevel + 1
                                            onSetTeleprompterSpeed(nextSpeed)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .testTag("pulpit_teleprompter_speed_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Speed,
                                                contentDescription = "Velocidade do Teleprompter",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "${session.teleprompterSpeedLevel}x",
                                                fontFamily = ScholarMonoFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                            // Expand/Collapse all topic verses pill
                            if (allLinkedRefCodes.isNotEmpty()) {
                                item {
                                    Surface(
                                        onClick = {
                                            onPauseTeleprompter()
                                            onSetAllVersesExpanded(!session.allVersesExpanded)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (session.allVersesExpanded) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .testTag("pulpit_expand_all_verses_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.MenuBook,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (session.allVersesExpanded) "Ocultar versos" else "Abrir versos (${allLinkedRefCodes.size})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (session.allVersesExpanded) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                Surface(
                                    onClick = { onSendOutlineToLumina(outlineWithTopics, false) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (luminaState.isOnline) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        if (luminaState.isOnline) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 38.dp)
                                        .testTag("pulpit_quick_lumina_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (luminaState.isOnline) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Enviar Lumina",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (luminaState.isOnline) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            // Quick Section Jump Pills with completion status
                            itemsIndexed(sections, key = { _, section -> section.key }) { idx, section ->
                                val isDone = section.key in session.completedSectionKeys
                                val isActiveSection = if (session.viewMode == PulpitViewMode.SECTION_CARDS) {
                                    idx == session.activeCardIndex.coerceIn(0, (sections.size - 1).coerceAtLeast(0))
                                } else {
                                    section.key == activeUncompletedKey
                                }
                                QuickJumpPill(
                                    label = if (isDone) "✓ ${section.pillLabel}" else section.pillLabel,
                                    isActive = isActiveSection,
                                    isDone = isDone,
                                    onClick = {
                                        onPauseTeleprompter()
                                        if (session.viewMode == PulpitViewMode.SECTION_CARDS) {
                                            onSetActiveCardIndex(idx)
                                        } else {
                                            scope.launch { listState.animateScrollToItem(idx + 1) }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        color = timerColor,
                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
            }

            // Delivery Canvas: Either Continuous Scroll or Focused Section Cards (supports two-finger pinch-to-zoom font size)
            AnimatedContent(
                targetState = session.viewMode,
                transitionSpec = { fadeIn(spring()) togetherWith fadeOut(spring()) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            var pendingScale = 1f
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    val zoom = event.calculateZoom()
                                    if (zoom.isFinite() && zoom != 1f) {
                                        pendingScale *= zoom
                                        if (pendingScale > 1.06f || pendingScale < 0.94f) {
                                            val updated = (latestFontSizeSp * pendingScale).coerceIn(16f, 34f)
                                            onSetFontSize(updated)
                                            pendingScale = 1f
                                        }
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
                label = "pulpit_delivery_mode"
            ) { mode ->
                if (mode == PulpitViewMode.SECTION_CARDS && sections.isNotEmpty()) {
                    val safeIdx = session.activeCardIndex.coerceIn(0, sections.lastIndex)
                    val currentSection = sections[safeIdx]
                    val isDone = currentSection.key in session.completedSectionKeys
                    val cardScrollState = rememberScrollState()
                    LaunchedEffect(safeIdx) {
                        cardScrollState.scrollTo(0)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(safeIdx, sections.size) {
                                var totalDragX = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { totalDragX = 0f },
                                    onDragCancel = { totalDragX = 0f },
                                    onHorizontalDrag = { _, dragAmount ->
                                        totalDragX += dragAmount
                                    },
                                    onDragEnd = {
                                        if (totalDragX <= -90f && safeIdx < sections.lastIndex) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetActiveCardIndex(safeIdx + 1)
                                        } else if (totalDragX >= 90f && safeIdx > 0) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetActiveCardIndex(safeIdx - 1)
                                        }
                                        totalDragX = 0f
                                    }
                                )
                            },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 780.dp)
                                .fillMaxWidth()
                                .verticalScroll(cardScrollState)
                                .padding(horizontal = 22.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Visual clickable progress segments across all pulpit sections
                            if (sections.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pulpit_card_step_trail"),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    sections.forEachIndexed { segIdx, seg ->
                                        val segActive = segIdx == safeIdx
                                        val segDone = seg.key in session.completedSectionKeys
                                        val segColor = when {
                                            segActive -> MaterialTheme.colorScheme.primary
                                            segDone -> MaterialTheme.colorScheme.secondary
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(if (segActive) 7.dp else 5.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(segColor)
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSetActiveCardIndex(segIdx)
                                                }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${outline.title} · Parte ${safeIdx + 1} de ${sections.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (sections.size > 1) {
                                        Text(
                                            text = "Deslize para o lado ou use os botões abaixo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                SectionCheckPill(
                                    isCompleted = isDone,
                                    onToggle = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleSectionCompleted(currentSection.key)
                                    }
                                )
                            }

                            if (outline.baseReference.isNotBlank() && onResolveBasePassage != null) {
                                PulpitBasePassageExpandableCard(
                                    baseReference = outline.baseReference,
                                    isExpanded = basePassageExpanded,
                                    resolvedPassage = basePassageData,
                                    wasAttempted = basePassageAttempted,
                                    fontSizeSp = fontSizeSp,
                                    lineMultiplier = lineMult,
                                    fontFamily = deliveryFontFamily,
                                    onToggle = ::toggleBasePassage,
                                    onProjectToLumina = { onProjectReferenceToLumina(outline.baseReference) }
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            val nextSectionPreview = sections.getOrNull(safeIdx + 1)?.pillLabel.orEmpty()
                            PulpitSectionCardBody(
                                section = currentSection,
                                outlineTitle = outline.title,
                                nextSectionPreview = nextSectionPreview,
                                fontSizeSp = fontSizeSp,
                                lineMultiplier = lineMult,
                                fontFamily = deliveryFontFamily,
                                booksById = booksById,
                                translationsById = translationsById,
                                expandedVerses = expandedVerses,
                                onToggleVerse = { ref ->
                                    if (expandedVerses.containsKey(ref)) {
                                        expandedVerses.remove(ref)
                                    } else {
                                        scope.launch {
                                            val resolved = onResolveVerse(ref)
                                            if (resolved != null) expandedVerses[ref] = resolved
                                        }
                                    }
                                },
                                onInspectStrong = onInspectStrong,
                                onProjectSlide = { blockKind, label, headline, rawBody, nextPreview ->
                                    onProjectSlideToLumina(outline.title, blockKind, label, headline, rawBody, nextPreview)
                                },
                                onProjectReference = onProjectReferenceToLumina
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                        }

                        // Large Ergonomic Pulpit Card Footer Controls (52.dp touch height)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .widthIn(max = 780.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onSetActiveCardIndex((safeIdx - 1).coerceAtLeast(0)) },
                                    enabled = safeIdx > 0,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("pulpit_card_prev")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Anterior")
                                }
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (!isDone) {
                                            onToggleSectionCompleted(currentSection.key)
                                        }
                                        if (safeIdx < sections.lastIndex) {
                                            onSetActiveCardIndex(safeIdx + 1)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1.35f)
                                        .heightIn(min = 52.dp)
                                        .testTag("pulpit_card_next")
                                ) {
                                    Text(if (safeIdx < sections.lastIndex) "Concluir & Próximo" else "Concluir Ponto")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = if (safeIdx < sections.lastIndex) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // CONTINUOUS SCROLL CANVAS
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .widthIn(max = 780.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            // Index 0: Title Banner (with Translation Badge)
                            item(key = "pulpit_header") {
                                val outlineTrans = translationsById[outline.defaultTranslationId]
                                    ?: translations.firstOrNull { !it.isOriginal }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val headerCategoryAndRef = buildList {
                                        if (outline.category.isNotBlank() && !outline.category.equals("Geral", ignoreCase = true)) {
                                            add(outline.category.uppercase())
                                        }
                                        if (outline.baseReference.isNotBlank()) {
                                            add(outline.baseReference)
                                        }
                                    }.joinToString("  ·  ")
                                    if (headerCategoryAndRef.isNotBlank()) {
                                        Text(
                                            text = headerCategoryAndRef,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (outlineTrans != null) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = "Tradução: ${outlineTrans.shortName} · ${outlineTrans.fullName}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = outline.title,
                                        fontFamily = deliveryFontFamily,
                                        fontSize = (fontSizeSp + 8f).sp,
                                        lineHeight = ((fontSizeSp + 8f) * 1.25f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    if (outline.subtitle.isNotBlank()) {
                                        Text(
                                            text = outline.subtitle,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (outline.baseReference.isNotBlank() && onResolveBasePassage != null) {
                                        PulpitBasePassageExpandableCard(
                                            baseReference = outline.baseReference,
                                            isExpanded = basePassageExpanded,
                                            resolvedPassage = basePassageData,
                                            wasAttempted = basePassageAttempted,
                                            fontSizeSp = fontSizeSp,
                                            lineMultiplier = lineMult,
                                            fontFamily = deliveryFontFamily,
                                            onToggle = ::toggleBasePassage,
                                            onProjectToLumina = { onProjectReferenceToLumina(outline.baseReference) }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                }
                            }

                            // Unified Ordered Sections with Active Focus Accent + Preached Checklist
                            itemsIndexed(sections, key = { _, s -> s.key }) { sIdx, section ->
                                val isCompleted = section.key in session.completedSectionKeys
                                val isCurrentActive = section.key == activeUncompletedKey
                                val containerColor = when {
                                    isCurrentActive -> MaterialTheme.colorScheme.surfaceContainerLow
                                    else -> MaterialTheme.colorScheme.background
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = containerColor,
                                    border = if (isCurrentActive) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (isCompleted) 0.50f else 1f)
                                        .testTag("pulpit_section_${section.key}")
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        if (isCurrentActive) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(vertical = 12.dp, horizontal = 4.dp)
                                                    .width(4.dp)
                                                    .height(42.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(
                                                    horizontal = if (isCurrentActive) 12.dp else 4.dp,
                                                    vertical = if (isCurrentActive) 12.dp else 4.dp
                                                ),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (isCurrentActive) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer
                                                    ) {
                                                        Text(
                                                            text = "PONTO ATUAL",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                } else {
                                                    Spacer(modifier = Modifier.width(1.dp))
                                                }
                                                SectionCheckPill(
                                                    isCompleted = isCompleted,
                                                    onToggle = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onToggleSectionCompleted(section.key)
                                                    }
                                                )
                                            }

                                            val nextSectionPreview = sections.getOrNull(sIdx + 1)?.pillLabel.orEmpty()
                                            PulpitSectionCardBody(
                                                section = section,
                                                outlineTitle = outline.title,
                                                nextSectionPreview = nextSectionPreview,
                                                fontSizeSp = fontSizeSp,
                                                lineMultiplier = lineMult,
                                                fontFamily = deliveryFontFamily,
                                                booksById = booksById,
                                                translationsById = translationsById,
                                                expandedVerses = expandedVerses,
                                                onToggleVerse = { ref ->
                                                    onPauseTeleprompter()
                                                    if (expandedVerses.containsKey(ref)) {
                                                        expandedVerses.remove(ref)
                                                    } else {
                                                        scope.launch {
                                                            val resolved = onResolveVerse(ref)
                                                            if (resolved != null) expandedVerses[ref] = resolved
                                                        }
                                                    }
                                                },
                                                onInspectStrong = { code ->
                                                    onPauseTeleprompter()
                                                    onInspectStrong(code)
                                                },
                                                onProjectSlide = { blockKind, label, headline, rawBody, nextPreview ->
                                                    onPauseTeleprompter()
                                                    onProjectSlideToLumina(outline.title, blockKind, label, headline, rawBody, nextPreview)
                                                },
                                                onProjectReference = { refStr ->
                                                    onPauseTeleprompter()
                                                    onProjectReferenceToLumina(refStr)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "pulpit_bottom_spacer") {
                                Spacer(modifier = Modifier.height(44.dp))
                            }
                        }
                    }
                }
            }

            com.example.ui.components.LuminaLiveControlBar(
                state = luminaState,
                onCommand = onSendLuminaCommand,
                onOpenConnectDialog = onOpenLuminaConnect,
                onToggleExpanded = onToggleLuminaRemoteBar,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        // Quick Post-Sermon Delivery Log Prompt (shown when closing after >= 1 min preaching)
        if (showPostSermonDialog) {
            val todayFormatted = remember {
                SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date())
            }
            val actualMinutes = ((session.elapsedSeconds + 30) / 60).coerceAtLeast(1)
            var churchInput by remember { mutableStateOf("") }
            var cityInput by remember { mutableStateOf("") }
            var notesInput by remember { mutableStateOf("Duração real no púlpito: $actualMinutes min") }

            AlertDialog(
                onDismissRequest = { showPostSermonDialog = false },
                title = { Text("Registrar esta ministração?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Você ministrou \"${outline.title}\" por ${formatTime(session.elapsedSeconds)}. Deseja salvar no histórico \"Onde preguei\"?",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = churchInput,
                            onValueChange = { churchInput = it },
                            label = { Text("Igreja ou evento") },
                            placeholder = { Text("Ex.: Culto de Domingo / EBD") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = cityInput,
                            onValueChange = { cityInput = it },
                            label = { Text("Cidade ou contexto (opcional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = notesInput,
                            onValueChange = { notesInput = it },
                            label = { Text("Observação ($todayFormatted)") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onSaveDeliveryLog(
                                outline.id,
                                churchInput.trim().ifBlank { "Ministração no Púlpito" },
                                cityInput.trim(),
                                todayFormatted,
                                notesInput.trim()
                            )
                            showPostSermonDialog = false
                            onClose()
                        },
                        modifier = Modifier.testTag("pulpit_save_log_and_exit")
                    ) {
                        Text("Salvar e sair")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showPostSermonDialog = false
                            onClose()
                        },
                        modifier = Modifier.testTag("pulpit_exit_without_log")
                    ) {
                        Text("Sair sem registrar")
                    }
                }
            )
        }

        if (showConfirmExitDialog) {
            AlertDialog(
                onDismissRequest = { showConfirmExitDialog = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                title = {
                    Text(
                        text = "Sair do Modo Púlpito?",
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "O cronômetro está em andamento. Deseja continuar pregando ou encerrar agora?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { showConfirmExitDialog = false },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pulpit_confirm_stay_button")
                    ) {
                        Text("Continuar")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showConfirmExitDialog = false
                            if (session.timerRunning) onToggleTimer()
                            onClose()
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pulpit_confirm_exit_button")
                    ) {
                        Text("Sair")
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PulpitSectionCardBody(
    section: PulpitSectionItem,
    outlineTitle: String,
    nextSectionPreview: String,
    fontSizeSp: Float,
    lineMultiplier: Float,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    booksById: Map<Int, BibleBook>,
    translationsById: Map<String, BibleTranslation>,
    expandedVerses: Map<String, Pair<String, String>>,
    onToggleVerse: (String) -> Unit,
    onInspectStrong: (String) -> Unit,
    onProjectSlide: (blockKind: String, label: String, headline: String, rawBody: String, nextPreview: String) -> Unit,
    onProjectReference: (String) -> Unit
) {
    when (section) {
        is PulpitSectionItem.Intro -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PulpitSectionBlock(
                    badge = "1 · INTRODUÇÃO",
                    rawText = section.rawText,
                    fontSizeSp = fontSizeSp,
                    lineMultiplier = lineMultiplier
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(
                        onClick = {
                            onProjectSlide("point", "Introdução", "Introdução", section.rawText, nextSectionPreview)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pulpit_project_slide_intro")
                    ) {
                        Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Projetar este slide agora", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        is PulpitSectionItem.Topic -> {
            val topic = section.topic
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val hasRosterMeta = topic.dayLabel.isNotBlank() || topic.ministerName.isNotBlank() || topic.scheduledDateLabel.isNotBlank()
                if (hasRosterMeta) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (topic.dayLabel.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = topic.dayLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (topic.scheduledDateLabel.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = topic.scheduledDateLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (topic.ministerName.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "Ministrante: ${topic.ministerName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
                val topicHeading = when {
                    topic.dayLabel.isNotBlank() && topic.title.isNotBlank() && !topic.dayLabel.equals(topic.title, ignoreCase = true) ->
                        "${topic.dayLabel.trim()} — ${topic.title.trim()}"
                    topic.dayLabel.isNotBlank() -> topic.dayLabel.trim()
                    topic.title.isNotBlank() -> "${romanNumeral(section.index + 1)}. ${topic.title.trim()}"
                    else -> ""
                }
                if (topicHeading.isNotBlank()) {
                    Text(
                        text = topicHeading,
                        fontFamily = fontFamily,
                        fontSize = (fontSizeSp + 4f).sp,
                        lineHeight = ((fontSizeSp + 4f) * 1.3f).sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                val refCodes = topic.linkedReferences.split(";").map { it.trim() }.filter { it.isNotEmpty() }
                val strongCodes = topic.strongRefs.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                if (refCodes.isNotEmpty() || strongCodes.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        refCodes.forEach { ref ->
                            val label = formatShortRef(ref, booksById, translationsById)
                            val cleanRef = formatShortRef(ref, booksById, emptyMap())
                            val isExpanded = expandedVerses.containsKey(ref)
                            Surface(
                                onClick = { onToggleVerse(ref) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isExpanded) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = if (isExpanded) "▾ $label" else "▸ Ler $label",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                            Surface(
                                onClick = { onProjectReference(cleanRef) },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("pulpit_project_chip_ref_${section.index}_$ref")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Cast,
                                        contentDescription = "Projetar $cleanRef no Lumina",
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Projetar",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                        strongCodes.forEach { st ->
                            Surface(
                                onClick = { onInspectStrong(st) },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = st,
                                    fontFamily = ScholarMonoFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                refCodes.forEach { ref ->
                    val resolved = expandedVerses[ref]
                    val cleanRef = formatShortRef(ref, booksById, emptyMap())
                    AnimatedVisibility(visible = resolved != null) {
                        resolved?.let { (refTitle, verseText) ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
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
                                        Text(refTitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                        TextButton(
                                            onClick = { onProjectReference(cleanRef) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("pulpit_project_expanded_ref_${section.index}_$ref")
                                        ) {
                                            Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Projetar no Lumina", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                    Text(
                                        text = "“$verseText”",
                                        fontFamily = fontFamily,
                                        fontSize = fontSizeSp.sp,
                                        lineHeight = (fontSizeSp * lineMultiplier).sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                if (topic.bodyRich.isNotBlank()) {
                    Text(
                        text = RichTextEngine.renderAnnotated(
                            raw = topic.bodyRich,
                            baseTextColor = MaterialTheme.colorScheme.onBackground
                        ),
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * lineMultiplier).sp
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    FilledTonalButton(
                        onClick = {
                            onProjectSlide(
                                "point",
                                "Ponto ${String.format(Locale.ROOT, "%02d", section.index + 1)}",
                                topic.title.ifBlank { "Tópico ${section.index + 1}" },
                                topic.bodyRich,
                                nextSectionPreview
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pulpit_project_slide_topic_${section.index}")
                    ) {
                        Icon(Icons.Rounded.Tv, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Projetar este slide agora", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        is PulpitSectionItem.Conclusion -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PulpitSectionBlock(
                    badge = "3 · CONCLUSÃO E APLICAÇÃO",
                    rawText = section.rawText,
                    fontSizeSp = fontSizeSp,
                    lineMultiplier = lineMultiplier
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(
                        onClick = {
                            onProjectSlide("point", "Conclusão", "Conclusão e Aplicação", section.rawText, nextSectionPreview)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pulpit_project_slide_conclusion")
                    ) {
                        Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Projetar este slide agora", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        is PulpitSectionItem.SupportTray -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Inbox,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "4 · CAIXINHA DE VERSÍCULOS DE APOIO (${section.items.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                section.items.forEach { item ->
                    val transShort = item.translationShortName.ifBlank {
                        translationsById[item.translationId]?.shortName.orEmpty()
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = item.referenceLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (transShort.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = transShort,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                TextButton(
                                    onClick = { onProjectReference(item.referenceLabel) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pulpit_project_tray_${item.id}")
                                ) {
                                    Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Projetar no Lumina", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Text(
                                text = "“${item.verseText}”",
                                fontFamily = fontFamily,
                                fontSize = (fontSizeSp - 1f).coerceAtLeast(15f).sp,
                                lineHeight = ((fontSizeSp - 1f).coerceAtLeast(15f) * lineMultiplier).sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCheckPill(
    isCompleted: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(8.dp),
        color = if (isCompleted) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (isCompleted) "Desmarcar tópico ministrado" else "Marcar tópico como ministrado",
                tint = if (isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isCompleted) "Ministrado" else "Marcar feito",
                style = MaterialTheme.typography.labelSmall,
                color = if (isCompleted) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickJumpPill(
    label: String,
    isActive: Boolean = false,
    isDone: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = when {
            isActive -> MaterialTheme.colorScheme.primaryContainer
            isDone -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier.heightIn(min = 38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    isActive -> MaterialTheme.colorScheme.onPrimaryContainer
                    isDone -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun PulpitSectionBlock(
    badge: String,
    rawText: String,
    fontSizeSp: Float,
    lineMultiplier: Float
) {
    if (rawText.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (badge.isNotBlank()) {
            Text(badge, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        }
        Text(
            text = RichTextEngine.renderAnnotated(
                raw = rawText,
                baseTextColor = MaterialTheme.colorScheme.onBackground
            ),
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * lineMultiplier).sp
        )
    }
}

private fun formatTime(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return "%02d:%02d".format(m, s)
}

private fun formatShortRef(
    refCode: String,
    booksById: Map<Int, BibleBook>,
    translationsById: Map<String, BibleTranslation> = emptyMap()
): String {
    val parsed = LexicalDiffEngine.parseOutlineReference(refCode) ?: return refCode
    val bookAbbr = booksById[parsed.bookId]?.abbreviation ?: "L${parsed.bookId}"
    val trShort = parsed.translationId?.let { translationsById[it]?.shortName }
    return if (!trShort.isNullOrBlank()) {
        "$bookAbbr ${parsed.chapter}:${parsed.verse} ($trShort)"
    } else {
        "$bookAbbr ${parsed.chapter}:${parsed.verse}"
    }
}

private fun romanNumeral(n: Int): String = when (n) {
    1 -> "I"
    2 -> "II"
    3 -> "III"
    4 -> "IV"
    5 -> "V"
    6 -> "VI"
    7 -> "VII"
    else -> n.toString()
}

@Composable
private fun PulpitBasePassageExpandableCard(
    baseReference: String,
    isExpanded: Boolean,
    resolvedPassage: Pair<String, String>?,
    wasAttempted: Boolean,
    fontSizeSp: Float,
    lineMultiplier: Float,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    onToggle: () -> Unit,
    onProjectToLumina: () -> Unit = {}
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onToggle,
                shape = RoundedCornerShape(10.dp),
                color = if (isExpanded) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    1.dp,
                    if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("pulpit_base_passage_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isExpanded) {
                            "▾ Ocultar Texto-Base: $baseReference"
                        } else {
                            "▸ Ler Texto-Base: $baseReference"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isExpanded) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = onProjectToLumina,
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pulpit_project_base_passage_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cast,
                        contentDescription = "Projetar $baseReference no Lumina",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Projetar",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pulpit_base_passage_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (resolvedPassage != null) {
                        Text(
                            text = resolvedPassage.first,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = resolvedPassage.second,
                            fontFamily = fontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * lineMultiplier).sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    } else if (wasAttempted) {
                        Text(
                            text = "Não foi possível localizar “$baseReference” automaticamente. Use o formato Livro Capítulo:Versículo (ex.: João 1:1–5).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Carregando Texto-Base...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

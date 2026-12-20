package com.example.ui.components

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewHeadline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EmetAppTheme
import com.example.data.model.ReaderFontStyle
import com.example.data.model.ReaderHorizontalMargin
import com.example.data.model.ReaderLayoutStyle
import com.example.data.model.ReaderLineSpacing
import com.example.data.model.ReaderTextAlignment
import com.example.data.repository.ReaderPreferences
import com.example.domain.DailyReadingReminderScheduler
import com.example.ui.screens.ThemeSwatchSelector
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ScholarMonoFamily
import com.example.ui.theme.toFontFamily
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingComfortBottomSheet(
    preferences: ReaderPreferences,
    activeVoiceLabel: String,
    onOpenVoiceSettings: () -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSelectFontStyle: (ReaderFontStyle) -> Unit,
    onSelectLineSpacing: (ReaderLineSpacing) -> Unit,
    onSelectTextAlignment: (ReaderTextAlignment) -> Unit,
    onSelectHorizontalMargin: (ReaderHorizontalMargin) -> Unit,
    onSelectLayoutStyle: (ReaderLayoutStyle) -> Unit,
    onSetShowVerseStudyChips: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSelectTheme: (EmetAppTheme) -> Unit,
    onUpdateVerseOfDayNotification: (Boolean, Int, Int) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Texto, 1 = Tema & Foco, 2 = Voz & Avisos
    var pendingEnableTime by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val formattedVotdTime = remember(
        preferences.verseOfDayNotificationHour,
        preferences.verseOfDayNotificationMinute
    ) {
        String.format(
            Locale.ROOT,
            "%02d:%02d",
            preferences.verseOfDayNotificationHour.coerceIn(0, 23),
            preferences.verseOfDayNotificationMinute.coerceIn(0, 59)
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingEnableTime
            ?: (preferences.verseOfDayNotificationHour to preferences.verseOfDayNotificationMinute)
        pendingEnableTime = null
        if (granted) {
            onUpdateVerseOfDayNotification(true, target.first, target.second)
        } else {
            onUpdateVerseOfDayNotification(false, target.first, target.second)
            onShowMessage("Permissão de notificações necessária para enviar o Versículo do Dia.")
        }
    }

    fun applyVotdSchedule(enable: Boolean, h: Int, m: Int) {
        if (!enable) {
            onUpdateVerseOfDayNotification(false, h, m)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !DailyReadingReminderScheduler.hasNotificationPermission(context)
        ) {
            pendingEnableTime = h to m
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onUpdateVerseOfDayNotification(true, h, m)
        }
    }

    val previewFontFamily = preferences.readerFontStyle.toFontFamily()
    val previewAlign = if (preferences.readerTextAlignment == ReaderTextAlignment.JUSTIFY) {
        TextAlign.Justify
    } else {
        TextAlign.Start
    }

    FullScreenModalSurface(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp)
                .padding(top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact Header
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(9.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Conforto de Leitura",
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${preferences.readerFontStyle.label} · ${preferences.fontSizeSp.toInt()} sp · ${preferences.appTheme.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Fechar conforto de leitura",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Pinned Live Editorial Preview Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reading_comfort_live_preview")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = (preferences.readerHorizontalMargin.horizontalDp * 0.78f).dp,
                            vertical = 12.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "PRÉVIA · SALMOS 119:105 · ${preferences.readerLayoutStyle.label.uppercase(Locale.ROOT)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    fontFamily = ScholarMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    baselineShift = BaselineShift.Superscript
                                )
                            ) {
                                append("105  ")
                            }
                            append("Lâmpada para os meus pés é a tua palavra, e luz para o meu caminho.")
                            if (preferences.readerLayoutStyle == ReaderLayoutStyle.CONTINUOUS_PROSE) {
                                append("  ")
                                withStyle(
                                    SpanStyle(
                                        fontFamily = ScholarMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        baselineShift = BaselineShift.Superscript
                                    )
                                ) {
                                    append("106  ")
                                }
                                append("Jurei, e o cumprirei, que guardarei os teus justos juízos.")
                            }
                        },
                        fontFamily = previewFontFamily,
                        fontSize = preferences.fontSizeSp.coerceIn(14f, 25f).sp,
                        lineHeight = (preferences.fontSizeSp.coerceIn(14f, 25f) * preferences.readerLineSpacing.multiplier).sp,
                        textAlign = previewAlign,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (preferences.showVerseStudyChips && preferences.readerLayoutStyle != ReaderLayoutStyle.CONTINUOUS_PROSE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PreviewMiniBadge("Originais · Strong")
                            PreviewMiniBadge("Sentido Teológico")
                        }
                    }
                }
            }

            // 3-Tab Tonal Segmented Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        0 to "Texto & Página",
                        1 to "Tema & Foco",
                        2 to "Voz & Avisos"
                    ).forEach { (tabIdx, tabLabel) ->
                        val selected = activeTab == tabIdx
                        Surface(
                            onClick = { activeTab = tabIdx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .testTag("appearance_tab_$tabIdx")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tabLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Scrollable Tab Content
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                label = "reading_comfort_tabs"
            ) { tab ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (tab) {
                        0 -> {
                            // PAGE LAYOUT STYLE
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "ESTILO DA PÁGINA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ReaderLayoutStyle.entries.forEach { style ->
                                        val selected = preferences.readerLayoutStyle == style
                                        val icon = when (style) {
                                            ReaderLayoutStyle.CLEAN_VERSES -> Icons.Rounded.ViewHeadline
                                            ReaderLayoutStyle.CONTINUOUS_PROSE -> Icons.Rounded.AutoStories
                                            ReaderLayoutStyle.CARDS -> Icons.Rounded.ViewAgenda
                                        }
                                        Surface(
                                            onClick = { onSelectLayoutStyle(style) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(
                                                width = if (selected) 1.25.dp else 0.75.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 56.dp)
                                                .testTag("layout_style_${style.id.lowercase()}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = style.label,
                                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = style.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = preferences.readerLayoutStyle.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // FONT FAMILY SPECIMENS
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "FAMÍLIA TIPOGRÁFICA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ReaderFontStyle.entries.forEach { fontStyle ->
                                        val selected = preferences.readerFontStyle == fontStyle
                                        Surface(
                                            onClick = { onSelectFontStyle(fontStyle) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(
                                                width = if (selected) 1.25.dp else 0.75.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 66.dp)
                                                .testTag("font_style_${fontStyle.id.lowercase()}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "Aa",
                                                    fontFamily = fontStyle.toFontFamily(),
                                                    fontSize = 21.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = fontStyle.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = preferences.readerFontStyle.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // FONT SIZE SLIDER + QUICK STEPPERS
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "TAMANHO DO TEXTO",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${preferences.fontSizeSp.toInt()} sp",
                                            fontFamily = ScholarMonoFamily,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onSetFontSize((preferences.fontSizeSp - 1f).coerceIn(14f, 30f)) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("font_size_decrease")
                                        ) { Text("A−") }
                                        Slider(
                                            value = preferences.fontSizeSp.coerceIn(14f, 30f),
                                            onValueChange = { onSetFontSize(it) },
                                            valueRange = 14f..30f,
                                            steps = 15,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("font_size_slider")
                                        )
                                        Button(
                                            onClick = { onSetFontSize((preferences.fontSizeSp + 1f).coerceIn(14f, 30f)) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("font_size_increase")
                                        ) { Text("A+") }
                                    }
                                }
                            }

                            // LINE SPACING, MARGINS & ALIGNMENT
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "ENTRELINHA, MARGENS E ALINHAMENTO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ReaderLineSpacing.entries.forEach { spacing ->
                                        SegmentedOptionPill(
                                            label = "${spacing.label} (${spacing.multiplier}×)",
                                            selected = preferences.readerLineSpacing == spacing,
                                            onClick = { onSelectLineSpacing(spacing) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("line_spacing_${spacing.id.lowercase()}")
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ReaderHorizontalMargin.entries.forEach { margin ->
                                        SegmentedOptionPill(
                                            label = "Margem ${margin.label}",
                                            selected = preferences.readerHorizontalMargin == margin,
                                            onClick = { onSelectHorizontalMargin(margin) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("margin_${margin.id.lowercase()}")
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ReaderTextAlignment.entries.forEach { alignment ->
                                        val selected = preferences.readerTextAlignment == alignment
                                        Surface(
                                            onClick = { onSelectTextAlignment(alignment) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(
                                                0.75.dp,
                                                if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 44.dp)
                                                .testTag("text_align_${alignment.id.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (alignment == ReaderTextAlignment.JUSTIFY) {
                                                        Icons.Rounded.FormatAlignJustify
                                                    } else {
                                                        Icons.AutoMirrored.Rounded.FormatAlignLeft
                                                    },
                                                    contentDescription = alignment.label,
                                                    tint = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = alignment.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // 7 THEMES SWATCH SELECTOR
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "AMBIENTE DE LEITURA (${EmetAppTheme.entries.size} TEMAS)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                ThemeSwatchSelector(
                                    currentTheme = preferences.appTheme,
                                    onSelectTheme = onSelectTheme,
                                    testTagPrefix = "theme_option"
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${preferences.appTheme.label}: ${preferences.appTheme.description}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            // FOCUS & SCREEN COMFORT TOGGLES
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "FOCO E CONFORTO VISUAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    onClick = { onSetShowVerseStudyChips(!preferences.showVerseStudyChips) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.Tag,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "Exibir etiquetas de estudo nos versículos",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "Mesmo ocultas, tocar no versículo abre Strong e Sentido Teológico",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = preferences.showVerseStudyChips,
                                            onCheckedChange = onSetShowVerseStudyChips,
                                            modifier = Modifier.testTag("toggle_verse_study_chips")
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { onSetKeepScreenOn(!preferences.keepReaderScreenOn) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.LightMode,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "Manter tela acesa na leitura",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "Evita que a tela apague durante meditação e estudo prolongado",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = preferences.keepReaderScreenOn,
                                            onCheckedChange = onSetKeepScreenOn,
                                            modifier = Modifier.testTag("toggle_keep_reader_screen_on")
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            // VOICE & DAILY VERSE NOTIFICATION
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "VOZ PRÓPRIA E NARRAÇÃO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Ajuste velocidade, tom da voz, pausas entre versículos e temporizador para dormir.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = onOpenVoiceSettings,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("appearance_open_voice_settings_button")
                                    ) {
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Voz Própria, Tom e Timer ($activeVoiceLabel)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "NOTIFICAÇÃO DO VERSÍCULO DO DIA",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        onClick = {
                                            applyVotdSchedule(
                                                !preferences.verseOfDayNotificationEnabled,
                                                preferences.verseOfDayNotificationHour,
                                                preferences.verseOfDayNotificationMinute
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.NotificationsActive,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = if (preferences.verseOfDayNotificationEnabled) {
                                                            "Ativa diariamente às $formattedVotdTime"
                                                        } else {
                                                            "Receber versículo diário com termo original"
                                                        },
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = "Personalize lembretes completos em Caderno & Ajustes",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Switch(
                                                checked = preferences.verseOfDayNotificationEnabled,
                                                onCheckedChange = { checked ->
                                                    applyVotdSchedule(
                                                        checked,
                                                        preferences.verseOfDayNotificationHour,
                                                        preferences.verseOfDayNotificationMinute
                                                    )
                                                },
                                                modifier = Modifier.testTag("appearance_sheet_votd_switch")
                                            )
                                        }
                                    }
                                    if (preferences.verseOfDayNotificationEnabled) {
                                        OutlinedButton(
                                            onClick = {
                                                TimePickerDialog(
                                                    context,
                                                    { _, pickedH, pickedM ->
                                                        applyVotdSchedule(true, pickedH, pickedM)
                                                    },
                                                    preferences.verseOfDayNotificationHour,
                                                    preferences.verseOfDayNotificationMinute,
                                                    true
                                                ).show()
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("appearance_sheet_votd_time_button")
                                        ) {
                                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Alterar horário ($formattedVotdTime)")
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
}

@Composable
private fun PreviewMiniBadge(label: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SegmentedOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            0.75.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.heightIn(min = 44.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

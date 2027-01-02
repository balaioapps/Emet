package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BibleBook
import com.example.data.model.ChapterReadProgress
import com.example.data.model.EmetAppTheme
import com.example.data.model.HighlightTheme
import com.example.data.model.ReadingPlanDay
import com.example.data.model.StudyResetSelection
import com.example.data.model.VerseBookmark
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.domain.BiblicalDivision
import com.example.domain.BookPanoramaAndHarmonyCatalog
import com.example.domain.DailyReadingReminderScheduler
import com.example.domain.ReadingPlanCatalog
import com.example.domain.ReadingPlanScheduleHelper
import com.example.domain.TheologicalAndTskCatalog
import com.example.ui.components.ReadingPlanCatchUpBanner
import com.example.ui.components.ReadingPlanDayDateBadge
import com.example.ui.components.ReadingPlanScheduleInfoRow
import com.example.ui.theme.EditorialSerifFamily
import kotlin.math.roundToInt

/**
 * Reusable 7-theme visual selector with live palette swatches (background + accent + text).
 * Used both in the Reader Appearance Sheet and in the Notebook Settings Card.
 */
@Composable
fun ThemeSwatchSelector(
    currentTheme: EmetAppTheme,
    onSelectTheme: (EmetAppTheme) -> Unit,
    testTagPrefix: String = "theme_option",
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(EmetAppTheme.entries, key = { it.id }) { theme ->
            val selected = currentTheme == theme
            Surface(
                onClick = { onSelectTheme(theme) },
                shape = RoundedCornerShape(16.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 0.75.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .width(108.dp)
                    .testTag("${testTagPrefix}_${theme.id.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(theme.previewBg)
                            .border(
                                width = 1.25.dp,
                                color = theme.previewAccent.copy(alpha = 0.85f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Aa",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = theme.previewText
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(theme.previewAccent)
                        )
                    }
                    Text(
                        text = theme.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * LazyListScope extension rendering the full Reading Plans, Streak, Exegetical Study Stats,
 * 8 Canonical Divisions & Interactive 66-Book Bible Progress Matrix directly inside
 * NotebookAndBasesScreen's LazyColumn (zero nested scroll conflicts).
 */
@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.readingPlansAndProgressItems(
    activePlanId: String,
    planDays: List<ReadingPlanDay>,
    completedChapters: List<ChapterReadProgress>,
    books: List<BibleBook>,
    notes: List<VerseNote> = emptyList(),
    highlights: List<VerseHighlight> = emptyList(),
    outlinesCount: Int = 0,
    bookmarksCount: Int = 0,
    selectedInspectorBookId: Int? = null,
    onSelectInspectorBookId: (Int?) -> Unit = {},
    inspectorChapterTapAction: String = "TOGGLE", // "TOGGLE" or "OPEN"
    onChangeInspectorChapterTapAction: (String) -> Unit = {},
    onToggleChapterRead: (Int, Int) -> Unit = { _, _ -> },
    onSelectPlan: (String) -> Unit,
    onOpenPlanDay: (ReadingPlanDay) -> Unit,
    onTogglePlanDay: (ReadingPlanDay, Boolean) -> Unit,
    savedPlanStartEpochDay: Long? = null,
    onCatchUpPlanToday: () -> Unit = {},
    onRequestReschedulePlan: () -> Unit = {},
    onRequestResetPlan: () -> Unit,
    onOpenResetCenter: (StudyResetSelection) -> Unit = {},
    onJumpToBook: (Int, Int) -> Unit,
    dayFilter: String,
    onChangeDayFilter: (String) -> Unit,
    visibleDayLimit: Int,
    onShowMoreDays: () -> Unit,
    bookTestamentFilter: String,
    onChangeBookTestamentFilter: (String) -> Unit,
    dailyReminderEnabled: Boolean = false,
    dailyReminderHour: Int = 7,
    dailyReminderMinute: Int = 30,
    onUpdateDailyReminder: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onShowMessage: (String) -> Unit = {}
) {
    val activePlanMeta = ReadingPlanCatalog.plans.firstOrNull { it.id == activePlanId }
        ?: ReadingPlanCatalog.plans.first()
    val activePlanDays = planDays
        .filter { it.planId == activePlanMeta.id }
        .sortedBy { it.dayNumber }
    val completedChaptersSet = completedChapters.map { it.bookId to it.chapter }.toSet()
    val completedDaysCount = activePlanDays.count { it.isCompleted }
    val planFraction = if (activePlanDays.isNotEmpty()) completedDaysCount.toFloat() / activePlanDays.size else 0f
    val nextPendingDay = activePlanDays.firstOrNull { !it.isCompleted }
    val scheduleSummary = ReadingPlanScheduleHelper.buildSummary(
        planDays = activePlanDays,
        savedStartDayIndex = savedPlanStartEpochDay
    )
    val streakDays = ReadingPlanCatalog.computeReadingStreakDays(completedChapters, planDays)

    val totalReadCount = completedChaptersSet.size
    val totalBibleFraction = (totalReadCount.toFloat() / ReadingPlanCatalog.TOTAL_BIBLE_CHAPTERS).coerceIn(0f, 1f)
    val atBooks = books.filter { it.testament == "AT" }
    val ntBooks = books.filter { it.testament == "NT" }
    val atTotal = atBooks.sumOf { it.chapterCount }.coerceAtLeast(1)
    val ntTotal = ntBooks.sumOf { it.chapterCount }.coerceAtLeast(1)
    val atRead = completedChaptersSet.count { (b, _) -> b <= 39 }
    val ntRead = completedChaptersSet.count { (b, _) -> b >= 40 }
    val completedBooksCount = books.count { book ->
        book.chapterCount > 0 && (1..book.chapterCount).all { ch -> (book.id to ch) in completedChaptersSet }
    }

    // 1. Overall Bible Progress & Streak Hero Card
    item(key = "progress_hero_card") {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Progresso Bíblico",
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$totalReadCount de ${ReadingPlanCatalog.TOTAL_BIBLE_CHAPTERS} capítulos lidos · $completedBooksCount/66 livros completos",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Sequência de leitura",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = when (streakDays) {
                                        0 -> "Comece sua sequência hoje"
                                        1 -> "1 dia seguido de leitura"
                                        else -> "$streakDays dias seguidos de leitura"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Circular Progress Ring
                    val ringPrimary = MaterialTheme.colorScheme.primary
                    val ringTrack = MaterialTheme.colorScheme.surfaceContainerHighest
                    Box(
                        modifier = Modifier.size(76.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(76.dp)) {
                            val strokeWidth = 8.dp.toPx()
                            val inset = strokeWidth / 2f
                            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                            drawArc(
                                color = ringTrack,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringPrimary,
                                startAngle = -90f,
                                sweepAngle = 360f * totalBibleFraction,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${(totalBibleFraction * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // AT & NT breakdown bars
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TestamentProgressMiniBar(
                        label = "Antigo Test.",
                        read = atRead,
                        total = atTotal,
                        modifier = Modifier.weight(1f)
                    )
                    TestamentProgressMiniBar(
                        label = "Novo Test.",
                        read = ntRead,
                        total = ntTotal,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Daily Reading Goal Progress (Meta Diária)
                val visualStats = TheologicalAndTskCatalog.computeReadingVisualStats(completedChapters, books)
                val dailyGoalFraction = (visualStats.chaptersReadToday.toFloat() / visualStats.dailyGoalChapters.coerceAtLeast(1)).coerceIn(0f, 1f)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "META DIÁRIA DE LEITURA",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Recorde: ${visualStats.bestStreakDays} dia(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Text(
                                text = "${visualStats.chaptersReadToday}/${visualStats.dailyGoalChapters} capítulos hoje",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { dailyGoalFraction },
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }

                OutlinedButton(
                    onClick = { onOpenResetCenter(StudyResetSelection.progressOnly()) },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("progress_hero_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Reiniciar progresso (Bíblia, planos, devocional)...",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // 1.5 Daily Reading Plan Reminder Card
    item(key = "daily_reading_reminder_card") {
        DailyReadingReminderCard(
            enabled = dailyReminderEnabled,
            hour = dailyReminderHour,
            minute = dailyReminderMinute,
            activePlanTitle = activePlanMeta.title,
            nextPendingDay = nextPendingDay,
            onUpdateReminder = onUpdateDailyReminder,
            onShowMessage = onShowMessage
        )
    }

    // 2. Exegetical Study Statistics Dashboard (Notes, Highlights by Theme, Outlines, Top Studied Books)
    item(key = "study_stats_dashboard") {
        val booksById = books.associateBy { it.id }
        val topStudiedBooks = books.mapNotNull { b ->
            val noteCount = notes.count { it.bookId == b.id }
            val hlCount = highlights.count { it.bookId == b.id }
            val readCh = completedChaptersSet.count { it.first == b.id }
            val score = noteCount * 3 + hlCount * 2 + readCh
            if (score > 0) Triple(b, score, "$noteCount notas · $hlCount destaques · $readCh/${b.chapterCount} caps.") else null
        }.sortedByDescending { it.second }.take(5)

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Estatísticas de Estudo Exegético",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )

                // 4 Summary Metric Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudyStatMetricPill(
                        value = "${notes.size}",
                        label = "Notas",
                        modifier = Modifier.weight(1f)
                    )
                    StudyStatMetricPill(
                        value = "${highlights.size}",
                        label = "Destaques",
                        modifier = Modifier.weight(1f)
                    )
                    StudyStatMetricPill(
                        value = "$outlinesCount",
                        label = "Esboços",
                        modifier = Modifier.weight(1f)
                    )
                    StudyStatMetricPill(
                        value = "$bookmarksCount",
                        label = "Favoritos",
                        modifier = Modifier.weight(1f)
                    )
                }

                // 6 Highlight Themes Distribution
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "DISTRIBUIÇÃO POR TEMA DE DESTAQUE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val totalHl = highlights.size.coerceAtLeast(1)
                    HighlightTheme.entries.forEach { theme ->
                        val count = highlights.count { it.themeId == theme.id }
                        val fraction = (count.toFloat() / totalHl).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(theme.accentColor)
                            )
                            Text(
                                text = theme.label,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.width(88.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LinearProgressIndicator(
                                progress = { fraction },
                                color = theme.accentColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(26.dp)
                            )
                        }
                    }
                }

                // Top 5 Most Studied Books
                if (topStudiedBooks.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "LIVROS MAIS ESTUDADOS & ANOTADOS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        topStudiedBooks.forEach { (book, _, summary) ->
                            val nextCh = (1..book.chapterCount).firstOrNull { (book.id to it) !in completedChaptersSet } ?: 1
                            Surface(
                                onClick = { onJumpToBook(book.id, nextCh) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = book.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = summary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Abrir ${book.name}",
                                        tint = MaterialTheme.colorScheme.primary,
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

    // 3. Canonical Divisions Progress (8 Biblical Divisions)
    item(key = "canonical_divisions_progress") {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Progresso por Divisões Canônicas",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.Bold
                )
                BiblicalDivision.entries.forEach { div ->
                    val divBooks = books.filter { it.id in div.bookRange }
                    val divTotalCh = divBooks.sumOf { it.chapterCount }.coerceAtLeast(1)
                    val divReadCh = completedChaptersSet.count { (bId, _) -> bId in div.bookRange }
                    val divFraction = (divReadCh.toFloat() / divTotalCh).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${div.label} (${div.testament})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$divReadCh/$divTotalCh caps. (${(divFraction * 100f).roundToInt()}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { divFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }
        }
    }

    // 4. Interactive 66-Book Visual Progress Map + Chapter Matrix Inspector
    item(key = "books_progress_grid") {
        val visibleBooks = when (bookTestamentFilter) {
            "AT" -> atBooks
            "NT" -> ntBooks
            else -> books
        }
        val effectiveSelectedBookId = selectedInspectorBookId ?: visibleBooks.firstOrNull()?.id ?: 1
        val selectedBook = books.firstOrNull { it.id == effectiveSelectedBookId }
        val selectedBookPanorama = BookPanoramaAndHarmonyCatalog.getBookPanorama(effectiveSelectedBookId)

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mapa dos 66 Livros",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL" to "Todos", "AT" to "AT", "NT" to "NT").forEach { (id, lbl) ->
                            FilterChip(
                                selected = bookTestamentFilter == id,
                                onClick = { onChangeBookTestamentFilter(id) },
                                label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                Text(
                    text = "Toque em qualquer livro abaixo para inspecionar sua matriz de capítulos, marcar capítulos lidos ou abrir no Leitor:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    visibleBooks.forEach { book ->
                        val readInBook = completedChaptersSet.count { (b, _) -> b == book.id }
                        val complete = readInBook >= book.chapterCount && book.chapterCount > 0
                        val partial = readInBook > 0 && !complete
                        val isInspected = book.id == effectiveSelectedBookId
                        Surface(
                            onClick = { onSelectInspectorBookId(book.id) },
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                complete -> MaterialTheme.colorScheme.primary
                                partial -> MaterialTheme.colorScheme.primaryContainer
                                isInspected -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                width = if (isInspected) 2.dp else 1.dp,
                                color = when {
                                    isInspected -> MaterialTheme.colorScheme.secondary
                                    complete -> MaterialTheme.colorScheme.primary
                                    partial -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier.testTag("map_book_cell_${book.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = book.abbreviation,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (complete || partial || isInspected) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        complete -> MaterialTheme.colorScheme.onPrimary
                                        partial -> MaterialTheme.colorScheme.onPrimaryContainer
                                        isInspected -> MaterialTheme.colorScheme.onSecondaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = "$readInBook/${book.chapterCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        complete -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                        partial -> MaterialTheme.colorScheme.primary
                                        isInspected -> MaterialTheme.colorScheme.onSecondaryContainer
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                // Interactive Chapter Matrix Inspector for the Selected Book
                if (selectedBook != null) {
                    val readInSelected = completedChaptersSet.count { (b, _) -> b == selectedBook.id }
                    val nextUnreadCh = (1..selectedBook.chapterCount)
                        .firstOrNull { (selectedBook.id to it) !in completedChaptersSet } ?: 1

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${selectedBook.name} · $readInSelected de ${selectedBook.chapterCount} capítulos lidos",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (selectedBookPanorama != null) {
                                        Text(
                                            text = selectedBookPanorama.centralTheme,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onJumpToBook(selectedBook.id, nextUnreadCh) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("Ler Cap. $nextUnreadCh", style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            // Mode Switcher for tapping chapter cells
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    "TOGGLE" to "Toque = Marcar/Desmarcar Lido",
                                    "OPEN" to "Toque = Abrir no Leitor"
                                ).forEach { (modeId, modeLabel) ->
                                    val sel = inspectorChapterTapAction == modeId
                                    Surface(
                                        onClick = { onChangeInspectorChapterTapAction(modeId) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (sel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            0.75.dp,
                                            if (sel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 42.dp)
                                    ) {
                                        Text(
                                            text = modeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (sel) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            // Chapter Numbers Matrix (1..chapterCount)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                (1..selectedBook.chapterCount).forEach { ch ->
                                    val isRead = (selectedBook.id to ch) in completedChaptersSet
                                    Surface(
                                        onClick = {
                                            if (inspectorChapterTapAction == "OPEN") {
                                                onJumpToBook(selectedBook.id, ch)
                                            } else {
                                                onToggleChapterRead(selectedBook.id, ch)
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isRead) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            0.75.dp,
                                            if (isRead) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "$ch",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isRead) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isRead) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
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

    // 5. Plan Selector Chips (Whole-Bible Multi-Speed Plans + Thematic Plans)
    item(key = "reading_plan_selector") {
        val wholeBiblePlans = remember { ReadingPlanCatalog.plans.filter { it.isWholeBible } }
        val thematicPlans = remember { ReadingPlanCatalog.plans.filter { !it.isWholeBible } }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "BÍBLIA INTEIRA — ESCOLHA SEU RITMO (1.189 CAPÍTULOS)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(wholeBiblePlans, key = { it.id }) { meta ->
                    val selected = meta.id == activePlanId
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectPlan(meta.id) },
                        label = {
                            val pace = meta.dailyPaceLabel.takeIf { it.isNotBlank() }
                            Text(
                                text = if (pace != null) "${meta.shortLabel} · $pace" else meta.shortLabel,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("reading_plan_chip_${meta.id}")
                    )
                }
            }
            Text(
                text = "PLANOS TEMÁTICOS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(thematicPlans, key = { it.id }) { meta ->
                    val selected = meta.id == activePlanId
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectPlan(meta.id) },
                        label = {
                            val pace = meta.dailyPaceLabel.takeIf { it.isNotBlank() }
                            Text(
                                text = if (pace != null) "${meta.shortLabel} · $pace" else meta.shortLabel,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.testTag("reading_plan_chip_${meta.id}")
                    )
                }
            }
        }
    }

    // 6. Active Plan Overview + Next Reading Action Card
    item(key = "active_plan_hero") {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activePlanMeta.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = activePlanMeta.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (nextPendingDay != null) {
                        IconButton(
                            onClick = onRequestReschedulePlan,
                            modifier = Modifier.testTag("reschedule_reading_plan_button")
                        ) {
                            Icon(
                                Icons.Rounded.EventRepeat,
                                contentDescription = "Reajustar datas do plano",
                                tint = if (scheduleSummary.overdueCount > 0) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    }
                    IconButton(
                        onClick = onRequestResetPlan,
                        modifier = Modifier.testTag("reset_reading_plan_button")
                    ) {
                        Icon(
                            Icons.Rounded.RestartAlt,
                            contentDescription = "Reiniciar plano",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { planFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
                val paceSuffix = activePlanMeta.dailyPaceLabel.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                Text(
                    text = "$completedDaysCount de ${activePlanDays.size} dias concluídos (${(planFraction * 100f).roundToInt()}%) · ${activePlanMeta.totalChapters} capítulos$paceSuffix",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                if (activePlanDays.isNotEmpty()) {
                    ReadingPlanScheduleInfoRow(summary = scheduleSummary)
                }

                ReadingPlanCatchUpBanner(
                    summary = scheduleSummary,
                    completedDaysCount = completedDaysCount,
                    onCatchUpToday = onCatchUpPlanToday,
                    onOpenRescheduleOptions = onRequestReschedulePlan
                )

                if (nextPendingDay != null) {
                    val nextDayScheduledIndex = ReadingPlanScheduleHelper.scheduledDayIndexFor(
                        startDayIndex = scheduleSummary.startDayIndex,
                        dayNumber = nextPendingDay.dayNumber
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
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
                                    text = "PRÓXIMA LEITURA · DIA ${nextPendingDay.dayNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                ReadingPlanDayDateBadge(
                                    scheduledDayIndex = nextDayScheduledIndex,
                                    todayDayIndex = scheduleSummary.todayDayIndex,
                                    isCompleted = false
                                )
                            }
                            Text(
                                text = nextPendingDay.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = nextPendingDay.summaryPt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onOpenPlanDay(nextPendingDay) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_next_reading_button")
                                ) {
                                    Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Abrir leitura")
                                }
                                OutlinedButton(
                                    onClick = { onTogglePlanDay(nextPendingDay, true) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("complete_next_reading_button")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Concluir dia")
                                }
                            }
                        }
                    }
                } else if (activePlanDays.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Parabéns! Você concluiu todos os ${activePlanDays.size} dias deste plano de leitura.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }

    // 5. Plan Days Checklist Filter + Paginated List
    val effectiveDayFilter = if (dayFilter == "OVERDUE" && scheduleSummary.overdueCount == 0) {
        "PENDING"
    } else {
        dayFilter
    }
    item(key = "plan_days_filter") {
        val pendingDaysCount = activePlanDays.count { !it.isCompleted }
        val filterOptions = buildList {
            if (scheduleSummary.overdueCount > 0) {
                add("OVERDUE" to "Atrasados (${scheduleSummary.overdueCount})")
            }
            add("PENDING" to "Pendentes ($pendingDaysCount)")
            add("DONE" to "Concluídos ($completedDaysCount)")
            add("ALL" to "Todos (${activePlanDays.size})")
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(filterOptions, key = { it.first }) { (id, label) ->
                FilterChip(
                    selected = effectiveDayFilter == id,
                    onClick = { onChangeDayFilter(id) },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    colors = if (id == "OVERDUE") {
                        FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    } else {
                        FilterChipDefaults.filterChipColors()
                    },
                    modifier = Modifier.testTag("reading_plan_filter_${id.lowercase()}")
                )
            }
        }
    }

    val filteredDays = when (effectiveDayFilter) {
        "OVERDUE" -> activePlanDays.filter { day ->
            !day.isCompleted && ReadingPlanScheduleHelper.scheduledDayIndexFor(
                scheduleSummary.startDayIndex,
                day.dayNumber
            ) < scheduleSummary.todayDayIndex
        }
        "PENDING" -> activePlanDays.filter { !it.isCompleted }
        "DONE" -> activePlanDays.filter { it.isCompleted }
        else -> activePlanDays
    }
    val visibleDays = filteredDays.take(visibleDayLimit)

    if (visibleDays.isEmpty()) {
        item(key = "empty_plan_days") {
            Text(
                text = if (effectiveDayFilter == "DONE") {
                    "Nenhum dia concluído ainda neste plano."
                } else {
                    "Todos os dias deste filtro foram concluídos."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
            )
        }
    } else {
        items(visibleDays, key = { it.id }) { day ->
            val scheduledIndex = ReadingPlanScheduleHelper.scheduledDayIndexFor(
                startDayIndex = scheduleSummary.startDayIndex,
                dayNumber = day.dayNumber
            )
            val isOverdueDay = !day.isCompleted && scheduledIndex < scheduleSummary.todayDayIndex
            Surface(
                onClick = { onOpenPlanDay(day) },
                shape = RoundedCornerShape(12.dp),
                color = when {
                    day.isCompleted -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                    isOverdueDay -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.22f)
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        day.isCompleted -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                        isOverdueDay -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = { onTogglePlanDay(day, !day.isCompleted) },
                        modifier = Modifier.testTag("toggle_plan_day_${day.dayNumber}")
                    ) {
                        Icon(
                            imageVector = if (day.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (day.isCompleted) "Desmarcar dia ${day.dayNumber}" else "Marcar dia ${day.dayNumber} como concluído",
                            tint = if (day.isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Dia ${day.dayNumber} · ${day.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            ReadingPlanDayDateBadge(
                                scheduledDayIndex = scheduledIndex,
                                todayDayIndex = scheduleSummary.todayDayIndex,
                                isCompleted = day.isCompleted
                            )
                        }
                        Text(
                            text = day.summaryPt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Abrir passagem",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (filteredDays.size > visibleDays.size) {
            item(key = "show_more_plan_days") {
                OutlinedButton(
                    onClick = onShowMoreDays,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text("Mostrar mais dias (${filteredDays.size - visibleDays.size} restantes)")
                }
            }
        }
    }
}

@Composable
private fun TestamentProgressMiniBar(
    label: String,
    read: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    val fraction = (read.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "$read/$total",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}

@Composable
private fun StudyStatMetricPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * LazyListScope extension for the Bookmarks ("Favoritos") tab in NotebookAndBasesScreen,
 * including custom Folder & Tag filter chips and a 1-tap Folder/Tags editor trigger.
 */
fun LazyListScope.bookmarksTabItems(
    bookmarks: List<VerseBookmark>,
    booksById: Map<Int, BibleBook>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedFolder: String? = null,
    onSelectFolder: (String?) -> Unit = {},
    selectedTag: String? = null,
    onSelectTag: (String?) -> Unit = {},
    onRequestEditFolderAndTags: (VerseBookmark) -> Unit = {},
    onJumpToPassage: (Int, Int, Int?) -> Unit,
    onDeleteBookmark: (String) -> Unit
) {
    val allFolders = bookmarks.map { it.folder.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
    val allTags = bookmarks
        .flatMap { it.tags.split(",").map { t -> t.trim() } }
        .filter { it.isNotEmpty() }
        .distinct()
        .sorted()

    item(key = "bookmarks_search_and_folders") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Filtrar favoritos por livro, pasta, tag ou rótulo...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bookmarks_search_input")
            )

            if (allFolders.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedFolder == null,
                            onClick = { onSelectFolder(null) },
                            label = { Text("Todas as Pastas", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    items(allFolders) { folderName ->
                        FilterChip(
                            selected = selectedFolder == folderName,
                            onClick = {
                                onSelectFolder(if (selectedFolder == folderName) null else folderName)
                            },
                            label = { Text("Pasta: $folderName", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            if (allTags.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTag == null,
                            onClick = { onSelectTag(null) },
                            label = { Text("Todas as Tags", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    items(allTags) { tagName ->
                        FilterChip(
                            selected = selectedTag == tagName,
                            onClick = {
                                onSelectTag(if (selectedTag == tagName) null else tagName)
                            },
                            label = { Text("#$tagName", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                }
            }
        }
    }

    val filtered = bookmarks.filter { bm ->
        val folderMatch = selectedFolder == null || bm.folder.trim().equals(selectedFolder, ignoreCase = true)
        val tagMatch = selectedTag == null || bm.tags.split(",").any { it.trim().equals(selectedTag, ignoreCase = true) }
        val q = searchQuery.trim().lowercase()
        val queryMatch = if (q.isEmpty()) {
            true
        } else {
            val bookName = booksById[bm.bookId]?.name.orEmpty().lowercase()
            bookName.contains(q) ||
                bm.label.lowercase().contains(q) ||
                bm.folder.lowercase().contains(q) ||
                bm.tags.lowercase().contains(q) ||
                "${bm.chapter}:${bm.verse}".contains(q)
        }
        folderMatch && tagMatch && queryMatch
    }

    if (filtered.isEmpty()) {
        item(key = "bookmarks_empty") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.Bookmark,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = if (bookmarks.isEmpty()) {
                        "Nenhum favorito salvo ainda. Toque no ícone de favorito no leitor ou no painel do versículo para marcar passagens importantes."
                    } else {
                        "Nenhum favorito corresponde ao filtro de pasta, tag ou busca."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        items(filtered, key = { it.verseKey }) { bm ->
            val bookName = booksById[bm.bookId]?.name ?: "Livro ${bm.bookId}"
            val refLabel = if (bm.verse > 0) "$bookName ${bm.chapter}:${bm.verse}" else "$bookName ${bm.chapter}"
            Card(
                onClick = { onJumpToPassage(bm.bookId, bm.chapter, bm.verse.takeIf { it > 0 }) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                            Icon(
                                Icons.Rounded.Bookmark,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(refLabel, style = MaterialTheme.typography.titleMedium)
                                if (bm.label.isNotBlank()) {
                                    Text(
                                        text = bm.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = if (bm.verse > 0) "Versículo favorito" else "Capítulo favorito",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = { onRequestEditFolderAndTags(bm) },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .testTag("edit_bookmark_folder_${bm.verseKey}")
                            ) {
                                Text(
                                    text = "Pasta / Tags",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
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

                    if (bm.folder.isNotBlank() || bm.tags.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (bm.folder.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "Pasta: ${bm.folder}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (bm.tags.isNotBlank()) {
                                Text(
                                    text = "Tags: ${bm.tags}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResetReadingPlanConfirmDialog(
    planTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onOpenAdvancedReset: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Reiniciar plano?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Os dias marcados como concluídos em \"$planTitle\" voltarão ao início. Seu progresso geral de capítulos lidos na Bíblia será mantido.")
                if (onOpenAdvancedReset != null) {
                    TextButton(
                        onClick = onOpenAdvancedReset,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reset_plan_advanced_options_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reiniciar Bíblia, todos os planos, devocional ou tudo...")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Reiniciar plano") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyReadingReminderCard(
    enabled: Boolean,
    hour: Int,
    minute: Int,
    activePlanTitle: String,
    nextPendingDay: ReadingPlanDay?,
    onUpdateReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var pendingTimeForPermission by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val formattedTime = remember(hour, minute) {
        String.format(java.util.Locale.ROOT, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val requested = pendingTimeForPermission ?: (hour to minute)
        pendingTimeForPermission = null
        if (granted) {
            DailyReadingReminderScheduler.scheduleDailyReminder(context, requested.first, requested.second)
            onUpdateReminder(true, requested.first, requested.second)
            val timeStr = String.format(java.util.Locale.ROOT, "%02d:%02d", requested.first, requested.second)
            onShowMessage("Lembrete diário ativado para $timeStr.")
        } else {
            onUpdateReminder(false, requested.first, requested.second)
            onShowMessage("Permissão de notificações necessária para enviar o lembrete diário.")
        }
    }

    fun applySchedule(newEnabled: Boolean, newHour: Int, newMinute: Int) {
        val h = newHour.coerceIn(0, 23)
        val m = newMinute.coerceIn(0, 59)
        if (!newEnabled) {
            DailyReadingReminderScheduler.cancelDailyReminder(context)
            onUpdateReminder(false, h, m)
            onShowMessage("Lembrete diário desativado.")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !DailyReadingReminderScheduler.hasNotificationPermission(context)
        ) {
            pendingTimeForPermission = h to m
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            DailyReadingReminderScheduler.scheduleDailyReminder(context, h, m)
            onUpdateReminder(true, h, m)
            val timeStr = String.format(java.util.Locale.ROOT, "%02d:%02d", h, m)
            onShowMessage("Lembrete diário agendado para $timeStr.")
        }
    }

    fun openTimePicker() {
        TimePickerDialog(
            context,
            { _, pickedHour, pickedMinute ->
                applySchedule(true, pickedHour, pickedMinute)
            },
            hour.coerceIn(0, 23),
            minute.coerceIn(0, 59),
            true
        ).show()
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("daily_reminder_card"),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            0.75.dp,
            if (enabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { applySchedule(!enabled, hour, minute) },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (enabled) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (enabled) {
                                    Icons.Rounded.NotificationsActive
                                } else {
                                    Icons.Rounded.NotificationsOff
                                },
                                contentDescription = if (enabled) "Lembrete diário ativo" else "Lembrete diário desativado",
                                tint = if (enabled) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Lembrete diário de leitura",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (enabled) {
                                "Todo dia às $formattedTime · $activePlanTitle"
                            } else {
                                "Receba a leitura do dia no seu horário preferido"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = enabled,
                    onCheckedChange = { checked ->
                        applySchedule(checked, hour, minute)
                    },
                    modifier = Modifier.testTag("daily_reminder_switch")
                )
            }

            if (enabled && nextPendingDay != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Próximo envio: Dia ${nextPendingDay.dayNumber} — ${nextPendingDay.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val presets = remember {
                    listOf(
                        7 to 0,
                        12 to 30,
                        20 to 0
                    )
                }
                presets.forEach { (presetHour, presetMinute) ->
                    val label = String.format(java.util.Locale.ROOT, "%02d:%02d", presetHour, presetMinute)
                    val isSelected = enabled && hour == presetHour && minute == presetMinute
                    FilterChip(
                        selected = isSelected,
                        onClick = { applySchedule(true, presetHour, presetMinute) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("daily_reminder_preset_${presetHour}_$presetMinute")
                    )
                }
                OutlinedButton(
                    onClick = { openTimePicker() },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("daily_reminder_time_picker_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (enabled) "Alterar ($formattedTime)" else "Outro horário...",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}


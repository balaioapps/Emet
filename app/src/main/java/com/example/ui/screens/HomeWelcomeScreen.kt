package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.WarningAmber
import com.example.data.model.BibleBook
import com.example.data.model.ChapterReadProgress
import com.example.data.model.OutlineWithTopics
import com.example.data.model.PreachingScheduleEntry
import com.example.data.model.ReadingPlanDay
import com.example.domain.DailyDevotionalEntry
import com.example.domain.DailyVerseShowcase
import com.example.domain.DeviceCalendarBridge
import com.example.domain.DevotionalPeriod
import com.example.domain.ReadingPlanCatalog
import com.example.domain.TheologicalAndTskCatalog
import com.example.domain.VerseImageOutputFormat
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ScholarMonoFamily
import com.example.ui.viewmodel.ReaderUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun HomeWelcomeScreen(
    readerState: ReaderUiState,
    userName: String,
    outlines: List<OutlineWithTopics>,
    activeReadingPlanId: String,
    readingPlanDays: List<ReadingPlanDay>,
    completedChapters: List<ChapterReadProgress>,
    completedChaptersSet: Set<Pair<Int, Int>>,
    devotionalEntry: DailyDevotionalEntry? = null,
    devotionalReadCount: Int = 0,
    devotionalEveningReadCount: Int = 0,
    nightVigilEnabled: Boolean = false,
    isTodayDevotionalRead: Boolean = false,
    onOpenDevotional: () -> Unit = {},
    onOpenDevotionalPeriod: (DevotionalPeriod) -> Unit = { onOpenDevotional() },
    onToggleTodayDevotionalRead: (String, DevotionalPeriod) -> Unit = { _, _ -> },
    onEditUserName: () -> Unit,
    onContinueReading: () -> Unit,
    onJumpToPassage: (bookId: Int, chapter: Int, verse: Int?) -> Unit,
    onOpenDailyVerseStudio: (DailyVerseShowcase, VerseImageOutputFormat) -> Unit,
    onInspectStrongCode: (String) -> Unit,
    onOpenReadingPlanDay: (ReadingPlanDay) -> Unit,
    onToggleReadingPlanDay: (ReadingPlanDay) -> Unit,
    onOpenReadingPlansInNotebook: () -> Unit,
    onCreateNewOutline: () -> Unit,
    onEditOutline: (OutlineWithTopics) -> Unit,
    onOpenPulpit: (OutlineWithTopics) -> Unit,
    onViewAllOutlines: () -> Unit,
    nextPreachingEntry: PreachingScheduleEntry? = null,
    nextPreachingConflictsCount: Int = 0,
    onOpenScheduleTab: () -> Unit = {},
    needsUserName: Boolean = false,
    needsVerseOfDayPrompt: Boolean = false,
    onOpenVerseOfDaySetup: () -> Unit = {},
    onDismissWelcomeSetupBanner: () -> Unit = {},
    onQuickSearch: () -> Unit = {},
    onQuickWhatsAppImport: () -> Unit = {},
    onQuickAssistant: () -> Unit = {},
    pinnedOutlineIds: Set<Long> = emptySet()
) {
    val dailyVerse = remember { TheologicalAndTskCatalog.getDailyVerseForToday() }
    val booksById = remember(readerState.books) { readerState.books.associateBy { it.id } }
    val primaryTrans = remember(readerState.translations, readerState.preferences.primaryTranslationId) {
        readerState.translations.firstOrNull { it.id == readerState.preferences.primaryTranslationId }
    }
    val completedDays = remember(readingPlanDays) {
        readingPlanDays.filter { it.isCompleted }
    }
    val streakDays = remember(completedChapters, completedDays) {
        ReadingPlanCatalog.computeReadingStreakDays(completedChapters, completedDays)
    }
    val recentOutlines = remember(outlines, pinnedOutlineIds) {
        outlines.sortedWith(
            compareByDescending<OutlineWithTopics> { it.outline.id in pinnedOutlineIds }
                .thenByDescending { it.outline.updatedAt }
        ).take(3)
    }

    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        contentVisible = true
    }

    // Theme-aware sanctuary horizon backdrop that visually distinguishes the Home screen
    val bgColor = MaterialTheme.colorScheme.background
    val primaryGlow = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
    val tertiaryGlow = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f)
    val secondaryGlow = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.18f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to primaryGlow.copy(alpha = 0.24f),
                            0.28f to Color.Transparent
                        )
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tertiaryGlow, Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.08f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.92f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondaryGlow, Color.Transparent),
                        center = Offset(size.width * 0.08f, size.height * 0.42f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.08f, size.height * 0.42f)
                )
            }
            .testTag("home_welcome_screen")
    ) {
        val isWide = maxWidth >= 700.dp
        val horizontalPad = if (isWide) 24.dp else 16.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = 18.dp,
                bottom = 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "home_header") {
                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                        slideInVertically(initialOffsetY = { -16 })
                ) {
                    HomeEditorialHeader(
                        userName = userName,
                        streakDays = streakDays,
                        devotionalReadCount = devotionalReadCount,
                        outlinesCount = outlines.size,
                        hasDevotional = devotionalEntry != null,
                        onEditUserName = onEditUserName,
                        onOpenDevotional = onOpenDevotional,
                        onContinueReading = onContinueReading,
                        onViewAllOutlines = onViewAllOutlines,
                        onOpenScheduleTab = onOpenScheduleTab
                    )
                }
            }

            item(key = "home_quick_actions") {
                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                        slideInVertically(initialOffsetY = { 10 })
                ) {
                    HomeQuickActionsStrip(
                        onQuickSearch = onQuickSearch,
                        onCreateNewOutline = onCreateNewOutline,
                        onQuickWhatsAppImport = onQuickWhatsAppImport,
                        onQuickAssistant = onQuickAssistant
                    )
                }
            }

            if (needsUserName || needsVerseOfDayPrompt) {
                item(key = "home_welcome_setup_banner") {
                    AnimatedVisibility(
                        visible = contentVisible,
                        enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                            slideInVertically(initialOffsetY = { 14 })
                    ) {
                        HomeWelcomeSetupBanner(
                            needsUserName = needsUserName,
                            needsVerseOfDayPrompt = needsVerseOfDayPrompt,
                            onEditUserName = onEditUserName,
                            onOpenVerseOfDaySetup = onOpenVerseOfDaySetup,
                            onDismiss = onDismissWelcomeSetupBanner
                        )
                    }
                }
            }

            if (devotionalEntry != null) {
                item(key = "home_daily_devotional") {
                    AnimatedVisibility(
                        visible = contentVisible,
                        enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                            slideInVertically(initialOffsetY = { 20 })
                    ) {
                        HomeDailyDevotionalCard(
                            entry = devotionalEntry,
                            readCount = devotionalReadCount,
                            eveningReadCount = devotionalEveningReadCount,
                            nightVigilEnabled = nightVigilEnabled,
                            isReadToday = isTodayDevotionalRead,
                            onOpenDevotional = { onOpenDevotionalPeriod(devotionalEntry.period) },
                            onOpenOtherPeriod = {
                                val other = if (devotionalEntry.period == DevotionalPeriod.EVENING) {
                                    DevotionalPeriod.MORNING
                                } else {
                                    DevotionalPeriod.EVENING
                                }
                                onOpenDevotionalPeriod(other)
                            },
                            onToggleRead = { onToggleTodayDevotionalRead(devotionalEntry.dateKey, devotionalEntry.period) }
                        )
                    }
                }
            }

            item(key = "home_section_daily_word") {
                HomeEditorialSectionDivider(
                    label = "PALAVRA DO DIA",
                    accentColor = MaterialTheme.colorScheme.primary
                )
            }

            item(key = "home_daily_verse") {
                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                        slideInVertically(initialOffsetY = { 24 })
                ) {
                    HomeDailyVerseCard(
                        dailyVerse = dailyVerse,
                        onOpenArte = { onOpenDailyVerseStudio(dailyVerse, VerseImageOutputFormat.PNG) },
                        onOpenVideo = { onOpenDailyVerseStudio(dailyVerse, VerseImageOutputFormat.VIDEO_MP4) },
                        onReadChapter = { onJumpToPassage(dailyVerse.bookId, dailyVerse.chapter, dailyVerse.verse) },
                        onInspectStrong = { onInspectStrongCode(dailyVerse.strongCode) }
                    )
                }
            }

            item(key = "home_section_journey") {
                HomeEditorialSectionDivider(
                    label = "JORNADA DE LEITURA",
                    accentColor = MaterialTheme.colorScheme.secondary
                )
            }

            item(key = "home_reading_and_plan") {
                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(spring(stiffness = Spring.StiffnessLow)) +
                        slideInVertically(initialOffsetY = { 26 })
                ) {
                    val activeBook = readerState.currentBook ?: booksById[readerState.preferences.bookId]
                    val activeChapter = readerState.preferences.chapter
                    val bookTotalChapters = activeBook?.chapterCount ?: 1
                    val bookReadCount = remember(completedChaptersSet, activeBook?.id) {
                        val bId = activeBook?.id ?: return@remember 0
                        completedChaptersSet.count { it.first == bId }
                    }

                    val activePlanMeta = remember(activeReadingPlanId) {
                        ReadingPlanCatalog.plans.firstOrNull { it.id == activeReadingPlanId }
                            ?: ReadingPlanCatalog.plans.first()
                    }
                    val activePlanDays = remember(readingPlanDays, activePlanMeta.id) {
                        readingPlanDays.filter { it.planId == activePlanMeta.id }.sortedBy { it.dayNumber }
                    }
                    val planCompletedCount = remember(activePlanDays) {
                        activePlanDays.count { it.isCompleted }
                    }
                    val nextPlanDay = remember(activePlanDays) {
                        activePlanDays.firstOrNull { !it.isCompleted } ?: activePlanDays.lastOrNull()
                    }

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            HomeContinueReadingCard(
                                book = activeBook,
                                chapter = activeChapter,
                                translationLabel = primaryTrans?.shortName ?: "King James Fiel",
                                isChapterRead = (activeBook?.id to activeChapter) in completedChaptersSet,
                                bookReadCount = bookReadCount,
                                bookTotalChapters = bookTotalChapters,
                                onContinueReading = onContinueReading,
                                modifier = Modifier.weight(1f)
                            )
                            HomeReadingPlanCard(
                                planTitle = activePlanMeta.shortLabel,
                                totalDays = activePlanDays.size.coerceAtLeast(activePlanMeta.totalDays),
                                completedDaysCount = planCompletedCount,
                                nextDay = nextPlanDay,
                                booksById = booksById,
                                onOpenDay = onOpenReadingPlanDay,
                                onToggleDay = onToggleReadingPlanDay,
                                onManagePlans = onOpenReadingPlansInNotebook,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            HomeContinueReadingCard(
                                book = activeBook,
                                chapter = activeChapter,
                                translationLabel = primaryTrans?.shortName ?: "King James Fiel",
                                isChapterRead = (activeBook?.id to activeChapter) in completedChaptersSet,
                                bookReadCount = bookReadCount,
                                bookTotalChapters = bookTotalChapters,
                                onContinueReading = onContinueReading,
                                modifier = Modifier.fillMaxWidth()
                            )
                            HomeReadingPlanCard(
                                planTitle = activePlanMeta.shortLabel,
                                totalDays = activePlanDays.size.coerceAtLeast(activePlanMeta.totalDays),
                                completedDaysCount = planCompletedCount,
                                nextDay = nextPlanDay,
                                booksById = booksById,
                                onOpenDay = onOpenReadingPlanDay,
                                onToggleDay = onToggleReadingPlanDay,
                                onManagePlans = onOpenReadingPlansInNotebook,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item(key = "home_section_pulpit") {
                HomeEditorialSectionDivider(
                    label = "MINISTÉRIO & PÚLPITO",
                    accentColor = MaterialTheme.colorScheme.primary
                )
            }

            item(key = "home_recent_outlines") {
                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(spring(stiffness = Spring.StiffnessLow)) +
                        slideInVertically(initialOffsetY = { 32 })
                ) {
                    HomeRecentOutlinesSection(
                        recentOutlines = recentOutlines,
                        pinnedOutlineIds = pinnedOutlineIds,
                        allOutlines = outlines,
                        totalOutlinesCount = outlines.size,
                        nextPreachingEntry = nextPreachingEntry,
                        nextPreachingConflictsCount = nextPreachingConflictsCount,
                        onOpenScheduleTab = onOpenScheduleTab,
                        onCreateNewOutline = onCreateNewOutline,
                        onEditOutline = onEditOutline,
                        onOpenPulpit = onOpenPulpit,
                        onViewAllOutlines = onViewAllOutlines
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeEditorialSectionDivider(
    label: String,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
            color = accentColor
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = accentColor.copy(alpha = 0.22f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeEditorialHeader(
    userName: String,
    streakDays: Int,
    devotionalReadCount: Int,
    outlinesCount: Int,
    hasDevotional: Boolean,
    onEditUserName: () -> Unit,
    onOpenDevotional: () -> Unit,
    onContinueReading: () -> Unit,
    onViewAllOutlines: () -> Unit,
    onOpenScheduleTab: () -> Unit = {}
) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = remember(hour) {
        when (hour) {
            in 5..11 -> "Bom dia"
            in 12..17 -> "Boa tarde"
            else -> "Boa noite"
        }
    }
    val periodLabel = remember(hour) {
        when (hour) {
            in 5..11 -> "MANHÃ NA PALAVRA"
            in 12..17 -> "TARDE DE ESTUDO"
            else -> "VIGÍLIA NOTURNA"
        }
    }
    val periodIcon: ImageVector = remember(hour) {
        when (hour) {
            in 5..11 -> Icons.Rounded.WbTwilight
            in 12..17 -> Icons.Rounded.LightMode
            else -> Icons.Rounded.NightsStay
        }
    }
    val formattedDate = remember {
        val localePt = Locale("pt", "BR")
        val raw = SimpleDateFormat("EEEE, d 'de' MMMM", localePt).format(Date())
        raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(localePt) else it.toString() }
    }
    var currentTime by remember {
        val localePt = Locale("pt", "BR")
        mutableStateOf(SimpleDateFormat("HH:mm", localePt).format(Date()))
    }
    LaunchedEffect(Unit) {
        val localePt = Locale("pt", "BR")
        while (isActive) {
            val nowStr = SimpleDateFormat("HH:mm", localePt).format(Date())
            if (nowStr != currentTime) {
                currentTime = nowStr
            }
            delay(10000L)
        }
    }
    val cleanName = userName.trim()
    val greetingText = if (cleanName.isNotBlank()) {
        "$greeting, $cleanName"
    } else {
        "$greeting no Emet"
    }

    val heroGradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.95f)
        )
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_editorial_header")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroGradient)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = periodIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = periodLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .padding(vertical = 2.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
                    tonalElevation = 3.dp,
                    modifier = Modifier
                        .size(54.dp)
                        .clickable(onClick = onEditUserName)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_emet_icon_1796345792120),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onEditUserName)
                            .testTag("home_edit_user_name_trigger")
                    ) {
                        Text(
                            text = greetingText,
                            fontFamily = EditorialSerifFamily,
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = if (cleanName.isNotBlank()) "Editar nome" else "Informar nome",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            onClick = onOpenScheduleTab,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_header_agenda_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = "Abrir Agenda",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Agenda",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_header_clock_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = "Horário atual",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = currentTime,
                                    fontFamily = ScholarMonoFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Compact Home-only Sanctuary Pulse strip (wraps cleanly so no chip ever clips at the edge)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomePulsePill(
                    icon = Icons.Rounded.LocalFireDepartment,
                    label = if (streakDays > 0) "${streakDays}d seguidos" else "Ritmo diário",
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onContinueReading,
                    testTag = "home_streak_pill"
                )
                if (hasDevotional) {
                    HomePulsePill(
                        icon = Icons.Rounded.AutoStories,
                        label = "$devotionalReadCount/366 devocionais",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenDevotional,
                        testTag = "home_devotional_pulse_pill"
                    )
                }
                HomePulsePill(
                    icon = Icons.Rounded.Description,
                    label = if (outlinesCount == 1) "1 esboço" else "$outlinesCount esboços",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    onClick = onViewAllOutlines,
                    testTag = "home_outlines_pulse_pill"
                )
            }
        }
    }
}

@Composable
private fun HomePulsePill(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        modifier = Modifier
            .heightIn(min = 34.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeDailyVerseCard(
    dailyVerse: DailyVerseShowcase,
    onOpenArte: () -> Unit,
    onOpenVideo: () -> Unit,
    onReadChapter: () -> Unit,
    onInspectStrong: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val cardBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceContainer,
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
            MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.34f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_daily_verse_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.10f), Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.16f),
                            radius = size.width * 0.48f
                        ),
                        radius = size.width * 0.48f,
                        center = Offset(size.width * 0.92f, size.height * 0.16f)
                    )
                }
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "VERSÍCULO DO DIA",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.62f)
                ) {
                    Text(
                        text = dailyVerse.referenceLabel,
                        fontFamily = ScholarMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            val verseAnnotated = remember(dailyVerse.defaultTextPt, dailyVerse.effectiveTargetWord) {
                val full = "“${dailyVerse.defaultTextPt}”"
                val target = dailyVerse.effectiveTargetWord.trim()
                if (target.isBlank()) {
                    AnnotatedString(full)
                } else {
                    buildAnnotatedString {
                        val idx = full.indexOf(target, ignoreCase = true)
                        if (idx >= 0) {
                            append(full.substring(0, idx))
                            withStyle(
                                SpanStyle(
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor
                                )
                            ) {
                                append(full.substring(idx, idx + target.length))
                            }
                            append(full.substring(idx + target.length))
                        } else {
                            append(full)
                        }
                    }
                }
            }

            Text(
                text = verseAnnotated,
                fontFamily = EditorialSerifFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 20.sp,
                lineHeight = 30.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                onClick = onInspectStrong,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_daily_verse_strong_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val termHeader = if (dailyVerse.effectiveTargetWord.isNotBlank()) {
                            "Palavra no versículo: “${dailyVerse.effectiveTargetWord}”"
                        } else {
                            "Palavra em destaque no versículo:"
                        }
                        Text(
                            text = termHeader,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${dailyVerse.originalWord} · ${dailyVerse.transliteration}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = dailyVerse.strongCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "Significado: ${dailyVerse.originalMeaning}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Abrir exegese de ${dailyVerse.strongCode}",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (dailyVerse.reflectionPt.isNotBlank()) {
                Text(
                    text = dailyVerse.reflectionPt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.sp
                )
            }

            var showMediaExtras by remember(dailyVerse.bookId, dailyVerse.chapter, dailyVerse.verse) {
                mutableStateOf(false)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onReadChapter,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("home_daily_verse_read_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ler capítulo", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { showMediaExtras = !showMediaExtras },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_daily_verse_media_extras_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showMediaExtras) "Ocultar mídia" else "Mídia & Extras",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }

            AnimatedVisibility(visible = showMediaExtras) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenArte,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_daily_verse_art_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Criar Arte", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }

                    FilledTonalButton(
                        onClick = onOpenVideo,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_daily_verse_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Criar Vídeo", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeDailyDevotionalCard(
    entry: DailyDevotionalEntry,
    readCount: Int,
    eveningReadCount: Int,
    nightVigilEnabled: Boolean,
    isReadToday: Boolean,
    onOpenDevotional: () -> Unit,
    onOpenOtherPeriod: () -> Unit,
    onToggleRead: () -> Unit
) {
    val isEvening = entry.period == DevotionalPeriod.EVENING
    val accentColor = if (isEvening) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
    val onAccentColor = if (isEvening) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSecondary
    val accentContainer = if (isEvening) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer
    val onAccentContainer = if (isEvening) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow

    val devotionalBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceContainer,
            accentContainer.copy(alpha = 0.28f),
            surfaceColor
        )
    )

    Card(
        onClick = onOpenDevotional,
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        border = BorderStroke(
            width = if (isReadToday) 1.25.dp else 1.dp,
            color = if (isReadToday) accentColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_daily_devotional_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(devotionalBrush)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.09f), Color.Transparent),
                            center = Offset(size.width * 0.90f, size.height * 0.16f),
                            radius = size.width * 0.48f
                        ),
                        radius = size.width * 0.48f,
                        center = Offset(size.width * 0.90f, size.height * 0.16f)
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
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
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isEvening) "VIGÍLIA · SPURGEON" else "MANHÃ · SPURGEON",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    color = onAccentContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "${entry.dateLabelPt} · ${entry.dayOfYear}/366",
                            fontFamily = ScholarMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = entry.titlePt,
                        fontFamily = EditorialSerifFamily,
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.60f)
                    ) {
                        Text(
                            text = "${entry.period.labelPt} · ${entry.scriptureRefPt}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                val previewParagraph = entry.paragraphsPt.firstOrNull().orEmpty()
                if (previewParagraph.isNotBlank()) {
                    Text(
                        text = previewParagraph,
                        fontFamily = EditorialSerifFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 20.sp
                    )
                }

                val totalDone = readCount + eveningReadCount
                if (totalDone > 0) {
                    val showBoth = nightVigilEnabled || eveningReadCount > 0
                    val progressFraction = if (showBoth) {
                        (totalDone.toFloat() / 732f).coerceIn(0f, 1f)
                    } else {
                        (readCount.toFloat() / 366f).coerceIn(0f, 1f)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            color = accentColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Text(
                            text = if (showBoth) {
                                "$readCount/366 manhãs · $eveningReadCount/366 vigílias concluídas"
                            } else {
                                "$readCount de 366 devocionais concluídos"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenDevotional,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = onAccentColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_devotional_open_button")
                    ) {
                        Text(
                            text = if (isEvening) "Ler Vigília" else "Ler Meditação",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = onToggleRead,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_devotional_toggle_read_button")
                    ) {
                        Icon(
                            imageVector = if (isReadToday) Icons.Rounded.CheckCircle else Icons.Rounded.TaskAlt,
                            contentDescription = if (isReadToday) "Devocional de hoje lido" else "Marcar devocional de hoje como lido",
                            tint = if (isReadToday) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isReadToday) "Lido" else "Concluir",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }

                if (nightVigilEnabled) {
                    TextButton(
                        onClick = onOpenOtherPeriod,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .align(Alignment.End)
                            .heightIn(min = 48.dp)
                            .testTag("home_devotional_switch_period_button")
                    ) {
                        Icon(
                            imageVector = if (isEvening) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isEvening) "Abrir leitura da Manhã" else "Abrir Vigília da Noite",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeContinueReadingCard(
    book: BibleBook?,
    chapter: Int,
    translationLabel: String,
    isChapterRead: Boolean,
    bookReadCount: Int,
    bookTotalChapters: Int,
    onContinueReading: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bookName = book?.name ?: "Bíblia Sagrada"
    val progressFraction = if (bookTotalChapters > 0) {
        (bookReadCount.toFloat() / bookTotalChapters.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val cardBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceContainer,
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f),
            MaterialTheme.colorScheme.surfaceContainerLow
        )
    )

    Card(
        onClick = onContinueReading,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier.testTag("home_continue_reading_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "CONTINUAR LEITURA",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = translationLabel,
                        fontFamily = ScholarMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "$bookName $chapter",
                    fontFamily = EditorialSerifFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isChapterRead) {
                        "Capítulo concluído · $bookReadCount de $bookTotalChapters em $bookName"
                    } else {
                        "$bookReadCount de $bookTotalChapters capítulos lidos neste livro"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            FilledTonalButton(
                onClick = onContinueReading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("home_continue_reading_button")
            ) {
                Text("Continuar leitura", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeReadingPlanCard(
    planTitle: String,
    totalDays: Int,
    completedDaysCount: Int,
    nextDay: ReadingPlanDay?,
    booksById: Map<Int, BibleBook>,
    onOpenDay: (ReadingPlanDay) -> Unit,
    onToggleDay: (ReadingPlanDay) -> Unit,
    onManagePlans: () -> Unit,
    modifier: Modifier = Modifier
) {
    val planFraction = if (totalDays > 0) {
        (completedDaysCount.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val allFinished = nextDay != null && nextDay.isCompleted && completedDaysCount >= totalDays

    val planBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.34f),
            MaterialTheme.colorScheme.surfaceContainerLow
        )
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.34f)),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier.testTag("home_reading_plan_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(planBrush)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        imageVector = Icons.Rounded.Today,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "PLANO DE LEITURA",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.62f)
                ) {
                    Text(
                        text = "$completedDaysCount/$totalDays dias",
                        fontFamily = ScholarMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (nextDay == null) {
                Text(
                    text = planTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Escolha ou acompanhe seu ritmo diário de leitura bíblica.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onManagePlans,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Escolher plano")
                }
            } else if (allFinished) {
                Text(
                    text = "$planTitle concluído!",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Parabéns por completar todos os $totalDays dias deste plano.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { 1f },
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
                OutlinedButton(
                    onClick = onManagePlans,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Explorar outros planos")
                }
            } else {
                val dayPassagesLabel = remember(nextDay, booksById) {
                    val slice = ReadingPlanCatalog.parsePassagesSpec(nextDay)
                    ReadingPlanCatalog.formatChapterSlice(slice, booksById)
                        .ifBlank { nextDay.title }
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "$planTitle · Dia ${nextDay.dayNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = dayPassagesLabel,
                        fontFamily = EditorialSerifFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                LinearProgressIndicator(
                    progress = { planFraction },
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onOpenDay(nextDay) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_plan_open_today_button")
                    ) {
                        Text("Ler hoje", style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = { onToggleDay(nextDay) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_plan_toggle_done_button")
                    ) {
                        Icon(
                            imageVector = if (nextDay.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.TaskAlt,
                            contentDescription = "Concluir dia do plano",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Feito", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeRecentOutlinesSection(
    recentOutlines: List<OutlineWithTopics>,
    pinnedOutlineIds: Set<Long> = emptySet(),
    allOutlines: List<OutlineWithTopics>,
    totalOutlinesCount: Int,
    nextPreachingEntry: PreachingScheduleEntry?,
    nextPreachingConflictsCount: Int,
    onOpenScheduleTab: () -> Unit,
    onCreateNewOutline: () -> Unit,
    onEditOutline: (OutlineWithTopics) -> Unit,
    onOpenPulpit: (OutlineWithTopics) -> Unit,
    onViewAllOutlines: () -> Unit
) {
    val linkedNextOutline = remember(nextPreachingEntry, allOutlines) {
        nextPreachingEntry?.outlineId?.let { oid -> allOutlines.firstOrNull { it.outline.id == oid } }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_recent_outlines_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Esboços & Sermões",
                        fontFamily = EditorialSerifFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (totalOutlinesCount > 0) {
                            "$totalOutlinesCount esboço(s) salvo(s) na sua biblioteca"
                        } else {
                            "Organize mensagens expositivas e pregue no Modo Púlpito"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (totalOutlinesCount > 0) {
                    TextButton(
                        onClick = onViewAllOutlines,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_view_all_outlines_button")
                    ) {
                        Text("Ver todos")
                    }
                }
            }

            if (nextPreachingEntry != null) {
                val proximity = remember(nextPreachingEntry.scheduledDateMillis) {
                    DeviceCalendarBridge.formatProximityBadge(nextPreachingEntry.scheduledDateMillis)
                }
                val dateLabel = remember(nextPreachingEntry.scheduledDateMillis) {
                    DeviceCalendarBridge.formatShortDayHeaderPtBr(nextPreachingEntry.scheduledDateMillis)
                }
                Surface(
                    onClick = onOpenScheduleTab,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(
                        1.dp,
                        if (nextPreachingConflictsCount > 0) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_next_preaching_banner")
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
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                val typeBadge = nextPreachingEntry.serviceType.ifBlank { "Compromisso" }
                                Text(
                                    text = "${typeBadge.uppercase()} · ${proximity.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            if (nextPreachingConflictsCount > 0) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = "Conflito de horário detectado",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        val bannerTitle = linkedNextOutline?.outline?.title
                            ?: nextPreachingEntry.plannedTitle.ifBlank { nextPreachingEntry.churchOrEvent }
                        Text(
                            text = bannerTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        val locationPart = listOf(nextPreachingEntry.churchOrEvent, nextPreachingEntry.cityOrContext)
                            .filter { it.isNotBlank() && !it.equals(bannerTitle, ignoreCase = true) }
                            .joinToString(" · ")
                        Text(
                            text = buildString {
                                append("$dateLabel às ${nextPreachingEntry.timeLabel}")
                                if (locationPart.isNotBlank()) append(" · $locationPart")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (linkedNextOutline != null) {
                                FilledTonalButton(
                                    onClick = { onOpenPulpit(linkedNextOutline) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 40.dp)
                                ) {
                                    Text("Abrir Púlpito", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            TextButton(
                                onClick = onOpenScheduleTab,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Text("Ver Agenda", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onCreateNewOutline,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("home_new_outline_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Novo sermão", style = MaterialTheme.typography.labelLarge)
            }

            if (recentOutlines.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = "Nenhum esboço criado ainda. Comece um sermão agora com versículos, tópicos e modo púlpito.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentOutlines.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onEditOutline(item) }
                                .padding(horizontal = 6.dp, vertical = 10.dp)
                                .testTag("home_recent_outline_item_${item.outline.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (item.outline.id in pinnedOutlineIds) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = "Fixado no topo",
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = item.outline.title.ifBlank { "Sermão sem título" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (item.outline.baseReference.isNotBlank()) {
                                        Text(
                                            text = item.outline.baseReference,
                                            fontFamily = ScholarMonoFamily,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${item.topics.size} tópico(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "${item.outline.targetDurationMinutes}m",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Surface(
                                onClick = { onOpenPulpit(item) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_recent_outline_pulpit_${item.outline.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.RecordVoiceOver,
                                        contentDescription = "Abrir ${item.outline.title} no Modo Púlpito",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(21.dp)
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

@Composable
private fun HomeQuickActionsStrip(
    onQuickSearch: () -> Unit,
    onCreateNewOutline: () -> Unit,
    onQuickWhatsAppImport: () -> Unit,
    onQuickAssistant: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("home_quick_actions_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HomeQuickActionPill(
            icon = Icons.Rounded.Search,
            label = "Buscar",
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            iconTint = MaterialTheme.colorScheme.primary,
            testTag = "home_quick_action_search",
            onClick = onQuickSearch
        )
        HomeQuickActionPill(
            icon = Icons.Rounded.Add,
            label = "Novo esboço",
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            iconTint = MaterialTheme.colorScheme.primary,
            testTag = "home_quick_action_new_outline",
            onClick = onCreateNewOutline
        )
        HomeQuickActionPill(
            icon = Icons.Rounded.DocumentScanner,
            label = "Colar do WhatsApp",
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            iconTint = MaterialTheme.colorScheme.secondary,
            testTag = "home_quick_action_whatsapp",
            onClick = onQuickWhatsAppImport
        )
        HomeQuickActionPill(
            icon = Icons.Rounded.AutoAwesome,
            label = "Assistente",
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            iconTint = MaterialTheme.colorScheme.tertiary,
            testTag = "home_quick_action_assistant",
            onClick = onQuickAssistant
        )
    }
}

@Composable
private fun HomeQuickActionPill(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    iconTint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeWelcomeSetupBanner(
    needsUserName: Boolean,
    needsVerseOfDayPrompt: Boolean,
    onEditUserName: () -> Unit,
    onOpenVerseOfDaySetup: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_welcome_setup_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Personalize seu Emet quando quiser",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Explore à vontade — nada aqui bloqueia sua leitura.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                androidx.compose.material3.IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("home_welcome_banner_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Fechar aviso",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (needsUserName) {
                    FilledTonalButton(
                        onClick = onEditUserName,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_welcome_set_name_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Definir nome")
                    }
                }
                if (needsVerseOfDayPrompt) {
                    OutlinedButton(
                        onClick = onOpenVerseOfDaySetup,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_welcome_verse_notif_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ativar Versículo do Dia")
                    }
                }
            }
        }
    }
}


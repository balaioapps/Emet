package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.ChapterReadProgress
import com.example.data.model.DatabaseStats
import com.example.data.model.EmetAppTheme
import com.example.data.model.HighlightTheme
import com.example.data.model.NotebookExportScope
import com.example.data.model.ReadingPlanDay
import com.example.data.model.StudyResetSelection
import com.example.data.model.VerseBookmark
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.domain.DailyReadingReminderScheduler
import com.example.domain.GitHubCatalogItem
import com.example.domain.ImportOutcome
import com.example.domain.ReadingPlanCatalog
import com.example.domain.ReadingPlanScheduleHelper
import com.example.domain.RichTextEngine
import com.example.domain.StudyCrossLinkEngine
import com.example.ui.components.BackupGentleReminderBanner
import com.example.ui.components.BackupStatusStrip
import com.example.ui.components.HomeWidgetSettingsCard
import com.example.ui.components.RescheduleReadingPlanDialog
import com.example.ui.components.ResetProgressAndDataDialog
import com.example.ui.components.ResetProgressAndDataSettingsCard
import com.example.ui.components.StudyResetSummaryCounts
import com.example.ui.components.shouldShowBackupReminder
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.viewmodel.LibraryDownloadUiState
import com.example.ui.viewmodel.LuminaConnectionStatus
import com.example.ui.viewmodel.LuminaUiState
import java.text.NumberFormat
import java.util.Locale

private fun formatPtBrCount(value: Int): String =
    NumberFormat.getIntegerInstance(Locale("pt", "BR")).format(value)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotebookAndBasesScreen(
    stats: DatabaseStats,
    translations: List<BibleTranslation>,
    installedCommentarySources: Set<String>,
    completedStudyItemIds: Set<String>,
    notes: List<VerseNote>,
    highlights: List<VerseHighlight>,
    outlinesCount: Int = 0,
    books: List<BibleBook>,
    currentTheme: EmetAppTheme,
    isImporting: Boolean,
    importProgressText: String = "",
    lastImportOutcome: ImportOutcome?,
    libraryDownloadState: LibraryDownloadUiState,
    onSelectAppTheme: (EmetAppTheme) -> Unit,
    onDownloadCatalogItem: (GitHubCatalogItem) -> Unit,
    onDownloadAllStudiesPack: () -> Unit,
    onLaunchFileImport: () -> Unit,
    onActivateTranslation: (String) -> Unit = {},
    onSaveNotebookPdf: (NotebookExportScope) -> Unit = {},
    onShareNotebookPdf: (NotebookExportScope) -> Unit = {},
    onExportFullVaultBackup: () -> Unit = {},
    onExportCollaborativeStudies: () -> Unit = {},
    onImportCollaborativeStudy: () -> Unit = {},
    onJumpToPassage: (Int, Int, Int?) -> Unit,
    onOpenStrong: (String) -> Unit = {},
    onDeleteNote: (VerseNote) -> Unit,
    onSaveNote: (VerseNote) -> Unit = {},
    onUpdateBookmarkFolderAndTags: (String, String, String) -> Unit = { _, _, _ -> },
    activeReadingPlanId: String = ReadingPlanCatalog.PLAN_BIBLE_365,
    readingPlanDays: List<ReadingPlanDay> = emptyList(),
    readingPlanStartEpochDays: Map<String, Long> = emptyMap(),
    completedChapters: List<ChapterReadProgress> = emptyList(),
    bookmarks: List<VerseBookmark> = emptyList(),
    onSelectReadingPlan: (String) -> Unit = {},
    onOpenReadingPlanDay: (ReadingPlanDay) -> Unit = {},
    onToggleReadingPlanDay: (ReadingPlanDay, Boolean) -> Unit = { _, _ -> },
    onToggleChapterRead: (Int, Int) -> Unit = { _, _ -> },
    onRescheduleReadingPlan: (String, Int) -> Unit = { _, _ -> },
    onResetReadingPlan: (String) -> Unit = {},
    onDeleteBookmark: (String) -> Unit = {},
    dailyReminderEnabled: Boolean = false,
    dailyReminderHour: Int = 7,
    dailyReminderMinute: Int = 30,
    onUpdateDailyReminder: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    verseOfDayNotifEnabled: Boolean = false,
    verseOfDayNotifHour: Int = 8,
    verseOfDayNotifMinute: Int = 0,
    onUpdateVerseOfDayNotification: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    ttsActiveEngineLabel: String = "",
    hasOwnVoiceDownloaded: Boolean = false,
    isUsingOwnVoice: Boolean = false,
    onOpenAudioSettings: () -> Unit = {},
    luminaState: LuminaUiState = LuminaUiState(),
    onOpenLuminaConnect: () -> Unit = {},
    lastFullBackupEpochMs: Long = 0L,
    lastFullBackupItemCount: Int = 0,
    backupReminderDismissedAtMs: Long = 0L,
    onDismissBackupReminder: () -> Unit = {},
    resetCounts: StudyResetSummaryCounts = StudyResetSummaryCounts(),
    onExecuteStudyReset: (StudyResetSelection) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Progresso & Planos, 1 = Notas, 2 = Destaques, 3 = Favoritos, 4 = Biblioteca & Ajustes
    var librarySubSection by remember { mutableIntStateOf(0) } // 0 = Traduções & Downloads, 1 = Configurações & Tema, 2 = Backup & Acervo
    var showStudyExportTools by remember { mutableStateOf(false) }
    var highlightFilter by remember { mutableStateOf<String?>(null) }
    var exportScope by remember { mutableStateOf(NotebookExportScope.ALL) }
    var pendingDeleteNote by remember { mutableStateOf<VerseNote?>(null) }
    var editingFolderTagsNote by remember { mutableStateOf<VerseNote?>(null) }
    var editingFolderTagsBookmark by remember { mutableStateOf<VerseBookmark?>(null) }
    var notesSearchQuery by remember { mutableStateOf("") }
    var selectedNoteFolder by remember { mutableStateOf<String?>(null) }
    var selectedNoteTag by remember { mutableStateOf<String?>(null) }
    var showResetPlanDialog by remember { mutableStateOf(false) }
    var showReschedulePlanDialog by remember { mutableStateOf(false) }
    var pendingResetDialogInitialSelection by remember { mutableStateOf<StudyResetSelection?>(null) }
    var planDayFilter by remember(activeReadingPlanId) { mutableStateOf("PENDING") }
    var visiblePlanDaysLimit by remember(activeReadingPlanId, planDayFilter) { mutableIntStateOf(20) }
    var bookProgressTestamentFilter by remember { mutableStateOf("ALL") }
    var selectedInspectorBookId by remember { mutableStateOf<Int?>(1) }
    var inspectorChapterTapAction by remember { mutableStateOf("TOGGLE") }
    var bookmarksSearchQuery by remember { mutableStateOf("") }
    var selectedBookmarkFolder by remember { mutableStateOf<String?>(null) }
    var selectedBookmarkTag by remember { mutableStateOf<String?>(null) }
    val booksById = remember(books) { books.associateBy { it.id } }

    BackHandler(enabled = activeTab != 0 || (activeTab == 4 && librarySubSection != 0)) {
        if (activeTab == 4 && librarySubSection != 0) {
            librarySubSection = 0
        } else {
            activeTab = 0
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Theme-Adaptive Editorial Header
            item(key = "hero_banner") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Caderno & Biblioteca",
                                    fontFamily = EditorialSerifFamily,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${formatPtBrCount(stats.translationCount)} versões · ${formatPtBrCount(stats.verseCount)} versículos · ${formatPtBrCount(stats.strongEntryCount)} léxicos · ${formatPtBrCount(stats.commentaryCount)} comentários",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    activeTab = 4
                                    librarySubSection = 1
                                },
                                modifier = Modifier.testTag("notebook_open_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Abrir configurações e tema",
                                    tint = if (activeTab == 4 && librarySubSection == 1) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                    }
                }
            }

            // Clean Borderless Tonal Tab Strip
            item(key = "tab_pills") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = listOf(
                        0 to "Progresso & Planos",
                        1 to "Minhas Notas (${notes.size})",
                        2 to "Destaques (${highlights.size})",
                        3 to "Favoritos (${bookmarks.size})",
                        4 to "Biblioteca & Ajustes"
                    )
                    items(tabs) { (idx, label) ->
                        val selected = activeTab == idx
                        Surface(
                            onClick = { activeTab = idx },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("notebook_tab_$idx")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            val coreStudyCount = outlinesCount + notes.size + highlights.size + bookmarks.size
            val showBackupNudge = activeTab != 4 && shouldShowBackupReminder(
                lastFullBackupEpochMs = lastFullBackupEpochMs,
                lastFullBackupItemCount = lastFullBackupItemCount,
                backupReminderDismissedAtMs = backupReminderDismissedAtMs,
                currentStudyItemCount = coreStudyCount
            )
            if (showBackupNudge) {
                item(key = "backup_gentle_reminder_banner") {
                    BackupGentleReminderBanner(
                        lastFullBackupEpochMs = lastFullBackupEpochMs,
                        lastFullBackupItemCount = lastFullBackupItemCount,
                        currentStudyItemCount = coreStudyCount,
                        onBackupNow = onExportFullVaultBackup,
                        onDismissReminder = onDismissBackupReminder
                    )
                }
            }

            when (activeTab) {
                0 -> {
                    readingPlansAndProgressItems(
                        activePlanId = activeReadingPlanId,
                        planDays = readingPlanDays,
                        completedChapters = completedChapters,
                        books = books,
                        notes = notes,
                        highlights = highlights,
                        outlinesCount = outlinesCount,
                        bookmarksCount = bookmarks.size,
                        selectedInspectorBookId = selectedInspectorBookId,
                        onSelectInspectorBookId = { selectedInspectorBookId = it },
                        inspectorChapterTapAction = inspectorChapterTapAction,
                        onChangeInspectorChapterTapAction = { inspectorChapterTapAction = it },
                        onToggleChapterRead = onToggleChapterRead,
                        onSelectPlan = onSelectReadingPlan,
                        onOpenPlanDay = onOpenReadingPlanDay,
                        onTogglePlanDay = onToggleReadingPlanDay,
                        savedPlanStartEpochDay = readingPlanStartEpochDays[activeReadingPlanId],
                        onCatchUpPlanToday = {
                            onRescheduleReadingPlan(activeReadingPlanId, 0)
                            if (planDayFilter == "OVERDUE") {
                                planDayFilter = "PENDING"
                            }
                        },
                        onRequestReschedulePlan = { showReschedulePlanDialog = true },
                        onRequestResetPlan = { showResetPlanDialog = true },
                        onOpenResetCenter = { initialSel ->
                            pendingResetDialogInitialSelection = initialSel
                        },
                        onJumpToBook = { bId, ch -> onJumpToPassage(bId, ch, null) },
                        dayFilter = planDayFilter,
                        onChangeDayFilter = { planDayFilter = it },
                        visibleDayLimit = visiblePlanDaysLimit,
                        onShowMoreDays = { visiblePlanDaysLimit += 30 },
                        bookTestamentFilter = bookProgressTestamentFilter,
                        onChangeBookTestamentFilter = { bookProgressTestamentFilter = it },
                        dailyReminderEnabled = dailyReminderEnabled,
                        dailyReminderHour = dailyReminderHour,
                        dailyReminderMinute = dailyReminderMinute,
                        onUpdateDailyReminder = onUpdateDailyReminder,
                        onShowMessage = onShowMessage
                    )
                }

                1 -> {
                    val allNoteFolders = notes.map { it.folder.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
                    val allNoteTags = notes
                        .flatMap { it.tags.split(",").map { t -> t.trim() } }
                        .filter { it.isNotEmpty() }
                        .distinct()
                        .sorted()

                    // Compact Collapsible Export & Backup Strip so Notes appear immediately
                    item(key = "compact_export_toggle_notes") {
                        CompactNotebookExportStrip(
                            expanded = showStudyExportTools,
                            onToggleExpand = { showStudyExportTools = !showStudyExportTools },
                            scope = exportScope,
                            onSelectScope = { exportScope = it },
                            onSavePdf = { onSaveNotebookPdf(exportScope) },
                            onSharePdf = { onShareNotebookPdf(exportScope) },
                            outlinesCount = outlinesCount,
                            notesCount = notes.size,
                            highlightsCount = highlights.size,
                            onExportStudies = onExportCollaborativeStudies,
                            onImportStudy = onImportCollaborativeStudy
                        )
                    }

                    // Search + Folder & Tag Filter Chips for Notes
                    if (notes.isNotEmpty()) {
                        item(key = "notes_search_and_folder_filters") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = notesSearchQuery,
                                    onValueChange = { notesSearchQuery = it },
                                    placeholder = { Text("Filtrar notas por título, pasta, tag ou conteúdo...") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("notes_search_input")
                                )

                                if (allNoteFolders.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        item {
                                            FilterChip(
                                                selected = selectedNoteFolder == null,
                                                onClick = { selectedNoteFolder = null },
                                                label = { Text("Todas as Pastas", style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                        items(allNoteFolders, key = { it }) { folderName ->
                                            FilterChip(
                                                selected = selectedNoteFolder == folderName,
                                                onClick = {
                                                    selectedNoteFolder = if (selectedNoteFolder == folderName) null else folderName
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

                                if (allNoteTags.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        item {
                                            FilterChip(
                                                selected = selectedNoteTag == null,
                                                onClick = { selectedNoteTag = null },
                                                label = { Text("Todas as Tags", style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                        items(allNoteTags, key = { it }) { tagName ->
                                            FilterChip(
                                                selected = selectedNoteTag == tagName,
                                                onClick = {
                                                    selectedNoteTag = if (selectedNoteTag == tagName) null else tagName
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
                    }

                    val filteredNotes = notes.filter { note ->
                        val folderMatch = selectedNoteFolder == null || note.folder.trim().equals(selectedNoteFolder, ignoreCase = true)
                        val tagMatch = selectedNoteTag == null || note.tags.split(",").any { it.trim().equals(selectedNoteTag, ignoreCase = true) }
                        val q = notesSearchQuery.trim().lowercase()
                        val queryMatch = if (q.isEmpty()) {
                            true
                        } else {
                            val bookName = booksById[note.bookId]?.name.orEmpty().lowercase()
                            bookName.contains(q) ||
                                note.title.lowercase().contains(q) ||
                                note.contentRich.lowercase().contains(q) ||
                                note.folder.lowercase().contains(q) ||
                                note.tags.lowercase().contains(q)
                        }
                        folderMatch && tagMatch && queryMatch
                    }

                    if (filteredNotes.isEmpty()) {
                        item {
                            EmptyNotebookHint(
                                text = if (notes.isEmpty()) {
                                    "Nenhuma anotação salva ainda. Toque em qualquer versículo na aba Bíblia para registrar uma nota exegética."
                                } else {
                                    "Nenhuma anotação corresponde ao filtro de pasta, tag ou busca."
                                }
                            )
                        }
                    } else {
                        items(filteredNotes, key = { it.id }) { note ->
                            val book = booksById[note.bookId]
                            Card(
                                onClick = { onJumpToPassage(note.bookId, note.chapter, note.verse) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.22f)
                                ),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f)
                                            ) {
                                                Text(
                                                    text = "Nota pessoal",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = "${book?.name ?: "Livro"} ${note.chapter}:${note.verse}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                onClick = { editingFolderTagsNote = note },
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .heightIn(min = 36.dp)
                                                    .testTag("edit_note_folder_${note.id}")
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "Pasta / Tags",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { pendingDeleteNote = note }) {
                                                Icon(
                                                    Icons.Rounded.Delete,
                                                    contentDescription = "Excluir nota",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = note.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = RichTextEngine.renderAnnotated(
                                            raw = note.contentRich,
                                            baseTextColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    val detectedLinks = remember(note.id, note.contentRich) {
                                        val extracted = StudyCrossLinkEngine.extractStudyLinks(note.contentRich)
                                        extracted.copy(
                                            verseLinks = extracted.verseLinks.filterNot {
                                                it.bookId == note.bookId && it.chapter == note.chapter && it.verseStart == note.verse && it.verseEnd == note.verse
                                            }
                                        )
                                    }
                                    if (!detectedLinks.isEmpty) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            detectedLinks.verseLinks.take(6).forEach { refLink ->
                                                Surface(
                                                    onClick = { onJumpToPassage(refLink.bookId, refLink.chapter, refLink.verseStart) },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("note_link_verse_${note.id}_${refLink.bookId}_${refLink.chapter}_${refLink.verseStart}")
                                                ) {
                                                    Text(
                                                        text = refLink.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                            detectedLinks.strongLinks.take(6).forEach { strongLink ->
                                                Surface(
                                                    onClick = { onOpenStrong(strongLink.code) },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("note_link_strong_${note.id}_${strongLink.code}")
                                                ) {
                                                    Text(
                                                        text = "Strong ${strongLink.code}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (note.folder.isNotBlank() || note.tags.isNotBlank()) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (note.folder.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                                ) {
                                                    Text(
                                                        text = "Pasta: ${note.folder}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (note.tags.isNotBlank()) {
                                                Text(
                                                    text = "#${note.tags.replace(",", " · #").replace(" ", "")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Compact Collapsible Export & Backup Strip + Theme Filter Chips
                    item(key = "compact_export_toggle_highlights") {
                        CompactNotebookExportStrip(
                            expanded = showStudyExportTools,
                            onToggleExpand = { showStudyExportTools = !showStudyExportTools },
                            scope = exportScope,
                            onSelectScope = { exportScope = it },
                            onSavePdf = { onSaveNotebookPdf(exportScope) },
                            onSharePdf = { onShareNotebookPdf(exportScope) },
                            outlinesCount = outlinesCount,
                            notesCount = notes.size,
                            highlightsCount = highlights.size,
                            onExportStudies = onExportCollaborativeStudies,
                            onImportStudy = onImportCollaborativeStudy
                        )
                    }

                    item(key = "highlight_filters") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = highlightFilter == null,
                                    onClick = { highlightFilter = null },
                                    label = { Text("Todos") }
                                )
                            }
                            items(HighlightTheme.entries) { theme ->
                                FilterChip(
                                    selected = highlightFilter == theme.id,
                                    onClick = { highlightFilter = theme.id },
                                    label = { Text(theme.label) }
                                )
                            }
                        }
                    }
                    val filteredHighlights = if (highlightFilter == null) highlights else highlights.filter { it.themeId == highlightFilter }
                    if (filteredHighlights.isEmpty()) {
                        item {
                            EmptyNotebookHint(
                                text = "Nenhum versículo destacado neste tema. Toque em um versículo durante a leitura para aplicar o marca-texto temático."
                            )
                        }
                    } else {
                        items(filteredHighlights, key = { it.verseKey }) { hl ->
                            val theme = HighlightTheme.fromId(hl.themeId) ?: HighlightTheme.PROMESSA
                            val book = booksById[hl.bookId]
                            Card(
                                onClick = { onJumpToPassage(hl.bookId, hl.chapter, hl.verse) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                colors = CardDefaults.cardColors(containerColor = theme.backgroundColor),
                                border = BorderStroke(1.dp, theme.accentColor.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(theme.accentColor)
                                        )
                                        Column {
                                            Text(
                                                "${book?.name ?: "Livro"} ${hl.chapter}:${hl.verse}",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                "${theme.label} · ${theme.description}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Abrir passagem", tint = theme.accentColor)
                                }
                            }
                        }
                    }
                }

                3 -> {
                    bookmarksTabItems(
                        bookmarks = bookmarks,
                        booksById = booksById,
                        searchQuery = bookmarksSearchQuery,
                        onSearchQueryChange = { bookmarksSearchQuery = it },
                        selectedFolder = selectedBookmarkFolder,
                        onSelectFolder = { selectedBookmarkFolder = it },
                        selectedTag = selectedBookmarkTag,
                        onSelectTag = { selectedBookmarkTag = it },
                        onRequestEditFolderAndTags = { bm -> editingFolderTagsBookmark = bm },
                        onJumpToPassage = onJumpToPassage,
                        onDeleteBookmark = onDeleteBookmark
                    )
                }

                4 -> {
                    // Clean Unified 3-Section Segmented Track inside "Biblioteca & Ajustes"
                    item(key = "library_subsection_pills") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    0 to "Versões & Extras",
                                    1 to "Configurações",
                                    2 to "Backup & Acervo"
                                ).forEach { (subIdx, subLabel) ->
                                    val sel = librarySubSection == subIdx
                                    Surface(
                                        onClick = { librarySubSection = subIdx },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (sel) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 38.dp)
                                            .testTag("library_subsection_$subIdx")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = subLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (sel) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    when (librarySubSection) {
                        0 -> {
                            item(key = "own_voice_downloads_card") {
                                OwnVoiceLibraryCard(
                                    activeEngineLabel = ttsActiveEngineLabel,
                                    hasOwnVoiceDownloaded = hasOwnVoiceDownloaded,
                                    isUsingOwnVoice = isUsingOwnVoice,
                                    onOpenAudioSettings = onOpenAudioSettings
                                )
                            }

                            // Installed Offline Translations
                            item(key = "installed_translations") {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("Traduções & Textos Originais Instalados (${translations.size})", style = MaterialTheme.typography.titleMedium)
                                        translations.forEachIndexed { idx, trans ->
                                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                            Surface(
                                                onClick = { onActivateTranslation(trans.id) },
                                                color = Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 4.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(trans.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                        Text(
                                                            "${trans.shortName} · ${trans.sourceLabel}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                                        border = BorderStroke(
                                                            1.dp,
                                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                                                        )
                                                    ) {
                                                        Text(
                                                            text = if (trans.verseCount > 0) "Abrir (${formatPtBrCount(trans.verseCount)} v.)" else "Abrir",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.secondary,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Offline Library Download Center
                            item(key = "library_download_center") {
                                LibraryDownloadCenterCard(
                                    translations = translations,
                                    stats = stats,
                                    installedCommentarySources = installedCommentarySources,
                                    completedStudyItemIds = completedStudyItemIds,
                                    downloadState = libraryDownloadState,
                                    isImportingLocal = isImporting,
                                    importProgressText = importProgressText,
                                    lastImportOutcome = lastImportOutcome,
                                    onDownloadCatalogItem = onDownloadCatalogItem,
                                    onDownloadAllStudiesPack = onDownloadAllStudiesPack,
                                    onActivateTranslation = onActivateTranslation,
                                    onLaunchLocalFileImport = onLaunchFileImport
                                )
                            }
                        }

                        1 -> {
                            item(key = "lumina_bridge_settings_card") {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(
                                        1.dp,
                                        if (luminaState.isOnline) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (luminaState.isOnline) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Projeção no Telão · Lumina Worship",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = when (luminaState.connectionStatus) {
                                                        LuminaConnectionStatus.ONLINE -> "Online · ${luminaState.savedBaseUrl}"
                                                        LuminaConnectionStatus.AWAITING_AUTHORIZATION -> "Aguardando autorização no Lumina..."
                                                        LuminaConnectionStatus.PAIRING_REJECTED -> "Acesso recusado no Lumina — toque para solicitar novamente"
                                                        LuminaConnectionStatus.OFFLINE -> "Sem resposta · ${luminaState.savedBaseUrl}"
                                                        LuminaConnectionStatus.CONNECTING -> "Conectando em ${luminaState.savedBaseUrl}..."
                                                        LuminaConnectionStatus.DISCONNECTED ->
                                                            if (luminaState.savedBaseUrl.isNotBlank()) "Salvo: ${luminaState.savedBaseUrl}"
                                                            else "Conecte na mesma rede Wi-Fi (protocolo emet-bridge-v1)"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = onOpenLuminaConnect,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_lumina_connect_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Cast,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (luminaState.isOnline) "Gerenciar Conexão Lumina" else "Conectar ao Lumina Worship"
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "own_voice_settings_card") {
                                OwnVoiceLibraryCard(
                                    activeEngineLabel = ttsActiveEngineLabel,
                                    hasOwnVoiceDownloaded = hasOwnVoiceDownloaded,
                                    isUsingOwnVoice = isUsingOwnVoice,
                                    onOpenAudioSettings = onOpenAudioSettings
                                )
                            }

                            // Daily Notifications Settings Card (Versículo do Dia + Lembrete do Plano)
                            item(key = "notifications_settings_card") {
                                NotificationSettingsCard(
                                    verseOfDayEnabled = verseOfDayNotifEnabled,
                                    verseOfDayHour = verseOfDayNotifHour,
                                    verseOfDayMinute = verseOfDayNotifMinute,
                                    onUpdateVerseOfDay = onUpdateVerseOfDayNotification,
                                    dailyReminderEnabled = dailyReminderEnabled,
                                    dailyReminderHour = dailyReminderHour,
                                    dailyReminderMinute = dailyReminderMinute,
                                    onUpdateDailyReminder = onUpdateDailyReminder,
                                    onShowMessage = onShowMessage
                                )
                            }

                            // Home Screen Widget Card (Versículo do Dia + Devocional + Continuar Leitura)
                            item(key = "home_widget_settings_card") {
                                HomeWidgetSettingsCard(
                                    onShowMessage = onShowMessage
                                )
                            }

                            // 7-Theme Appearance Selector Card
                            item(key = "theme_switcher_card") {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Column {
                                                Text("Tema Visual de Leitura (${EmetAppTheme.entries.size} opções)", style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = "${currentTheme.label} · ${currentTheme.description}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        ThemeSwatchSelector(
                                            currentTheme = currentTheme,
                                            onSelectTheme = onSelectAppTheme,
                                            testTagPrefix = "notebook_theme"
                                        )
                                    }
                                }
                            }

                            // Reset Center Card (Bible progress, reading plans, devotional, history, and all study data)
                            item(key = "reset_progress_and_data_settings_card") {
                                ResetProgressAndDataSettingsCard(
                                    counts = resetCounts,
                                    onOpenResetDialog = { initialSel ->
                                        pendingResetDialogInitialSelection = initialSel
                                    }
                                )
                            }
                        }

                        2 -> {
                            // One-Tap Complete Study Vault Backup & Restore (.json)
                            item(key = "full_vault_backup_card") {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .testTag("full_vault_backup_card"),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Backup,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Backup Completo em 1 Toque (.json)",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontFamily = EditorialSerifFamily,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "Proteja todo o seu estudo em um único arquivo: esboços, séries, notas (com pastas), destaques, favoritos, agenda de pregações e progresso de leitura.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer
                                        ) {
                                            Text(
                                                text = "$outlinesCount esboço(s) · ${notes.size} nota(s) · ${highlights.size} destaque(s) · ${bookmarks.size} favorito(s) · ${completedChapters.size} cap. lidos",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }

                                        BackupStatusStrip(
                                            lastFullBackupEpochMs = lastFullBackupEpochMs,
                                            lastFullBackupItemCount = lastFullBackupItemCount,
                                            currentStudyItemCount = coreStudyCount
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = onExportFullVaultBackup,
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("export_full_vault_backup_button")
                                            ) {
                                                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Salvar Backup", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            OutlinedButton(
                                                onClick = onImportCollaborativeStudy,
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("restore_full_vault_backup_button")
                                            ) {
                                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Restaurar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }

                            // Collaborative Studies Export / Import Hub + PDF Export
                            item(key = "collaborative_hub_library") {
                                CollaborativeStudyHubCard(
                                    outlinesCount = outlinesCount,
                                    notesCount = notes.size,
                                    highlightsCount = highlights.size,
                                    onExportStudies = onExportCollaborativeStudies,
                                    onImportStudy = onImportCollaborativeStudy,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }

                            item(key = "notebook_pdf_card_backup") {
                                NotebookPdfExportCard(
                                    scope = exportScope,
                                    onSelectScope = { exportScope = it },
                                    onSavePdf = { onSaveNotebookPdf(exportScope) },
                                    onSharePdf = { onShareNotebookPdf(exportScope) }
                                )
                            }

                            // Complete Offline Scholarly Sources Summary Card
                            item(key = "scholarly_sources_summary") {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            "Acervo Exegético Completo",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        ScholarSourceItem(
                                            title = "Bíblias Completas & Originais (${stats.translationCount} versões · ${stats.verseCount} versículos)",
                                            desc = "Traduções completas em português (66 livros), Hebraico Massorético (WLC) do Antigo Testamento e Grego Crítico (SBLGNT) do Novo Testamento com leitura interlinear."
                                        )
                                        ScholarSourceItem(
                                            title = "Léxicos Strong Completos (${stats.strongEntryCount} verbetes)",
                                            desc = "${stats.strongHebrewCount} verbetes de Strong Hebraico e ${stats.strongGreekCount} de Strong Grego enriquecidos em PT-BR com transliteração, estatísticas bíblicas e definições."
                                        )
                                        ScholarSourceItem(
                                            title = "Comentários Bíblicos em PT-BR (${stats.commentaryCount} registros)",
                                            desc = "Inclui Aquifer / Tyndale (66 livros, CC BY-SA 4.0) e Pais da Igreja · Catena em Atos e João (CC BY 4.0 · neuu-org, obras patrísticas em domínio público). Mais 12 clássicos (Calvino, Scofield, Genebra, Matthew Henry, Barnes, Lutero, etc.) disponíveis para download."
                                        )
                                        ScholarSourceItem(
                                            title = "Referências Cruzadas TSK (${stats.crossRefCount} conexões)",
                                            desc = if (stats.crossRefCount > 0) {
                                                "Base clássica Treasury of Scripture Knowledge (OpenBible · CC BY) instalada offline de fábrica nos 66 livros para navegação imediata entre passagens paralelas."
                                            } else {
                                                "Carregando base offline de referências cruzadas TSK..."
                                            }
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

    pendingDeleteNote?.let { note ->
        ConfirmDeleteDialog(
            title = "Excluir anotação?",
            message = "A anotação \"${note.title}\" será removida permanentemente do seu caderno local.",
            onConfirm = {
                onDeleteNote(note)
                pendingDeleteNote = null
            },
            onDismiss = { pendingDeleteNote = null }
        )
    }

    if (showResetPlanDialog) {
        val activeMeta = ReadingPlanCatalog.plans.firstOrNull { it.id == activeReadingPlanId }
        ResetReadingPlanConfirmDialog(
            planTitle = activeMeta?.title ?: "Plano de Leitura",
            onConfirm = {
                onResetReadingPlan(activeReadingPlanId)
                showResetPlanDialog = false
            },
            onDismiss = { showResetPlanDialog = false },
            onOpenAdvancedReset = {
                showResetPlanDialog = false
                pendingResetDialogInitialSelection = StudyResetSelection.progressOnly()
            }
        )
    }

    if (showReschedulePlanDialog) {
        val activeMeta = ReadingPlanCatalog.plans.firstOrNull { it.id == activeReadingPlanId }
        val activeDays = readingPlanDays
            .filter { it.planId == activeReadingPlanId }
            .sortedBy { it.dayNumber }
        val summary = ReadingPlanScheduleHelper.buildSummary(
            planDays = activeDays,
            savedStartDayIndex = readingPlanStartEpochDays[activeReadingPlanId]
        )
        RescheduleReadingPlanDialog(
            planTitle = activeMeta?.title ?: "Plano de Leitura",
            totalDays = activeDays.lastOrNull()?.dayNumber ?: activeDays.size,
            completedDaysCount = activeDays.count { it.isCompleted },
            summary = summary,
            onRescheduleToday = {
                onRescheduleReadingPlan(activeReadingPlanId, 0)
                if (planDayFilter == "OVERDUE") {
                    planDayFilter = "PENDING"
                }
                showReschedulePlanDialog = false
            },
            onRescheduleTomorrow = {
                onRescheduleReadingPlan(activeReadingPlanId, 1)
                if (planDayFilter == "OVERDUE") {
                    planDayFilter = "PENDING"
                }
                showReschedulePlanDialog = false
            },
            onDismiss = { showReschedulePlanDialog = false }
        )
    }

    pendingResetDialogInitialSelection?.let { initialSelection ->
        ResetProgressAndDataDialog(
            initialSelection = initialSelection,
            counts = resetCounts,
            onConfirmReset = { confirmedSelection ->
                onExecuteStudyReset(confirmedSelection)
                pendingResetDialogInitialSelection = null
            },
            onDismiss = { pendingResetDialogInitialSelection = null }
        )
    }

    editingFolderTagsNote?.let { note ->
        val existingFolders = remember(notes, bookmarks) {
            (notes.map { it.folder.trim() } + bookmarks.map { it.folder.trim() })
                .filter { it.isNotEmpty() }
                .distinct()
                .sorted()
        }
        FolderAndTagsEditorDialog(
            itemTitle = note.title,
            initialFolder = note.folder,
            initialTags = note.tags,
            existingFolders = existingFolders,
            onSave = { newFolder, newTags ->
                onSaveNote(note.copy(folder = newFolder, tags = newTags))
                editingFolderTagsNote = null
            },
            onDismiss = { editingFolderTagsNote = null }
        )
    }

    editingFolderTagsBookmark?.let { bm ->
        val bookName = booksById[bm.bookId]?.name ?: "Livro ${bm.bookId}"
        val refLabel = if (bm.verse > 0) "$bookName ${bm.chapter}:${bm.verse}" else "$bookName ${bm.chapter}"
        val existingFolders = remember(notes, bookmarks) {
            (notes.map { it.folder.trim() } + bookmarks.map { it.folder.trim() })
                .filter { it.isNotEmpty() }
                .distinct()
                .sorted()
        }
        FolderAndTagsEditorDialog(
            itemTitle = refLabel,
            initialFolder = bm.folder,
            initialTags = bm.tags,
            existingFolders = existingFolders,
            onSave = { newFolder, newTags ->
                onUpdateBookmarkFolderAndTags(bm.verseKey, newFolder, newTags)
                editingFolderTagsBookmark = null
            },
            onDismiss = { editingFolderTagsBookmark = null }
        )
    }
}

@Composable
private fun FolderAndTagsEditorDialog(
    itemTitle: String,
    initialFolder: String,
    initialTags: String,
    existingFolders: List<String>,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var folderInput by remember(initialFolder) { mutableStateOf(initialFolder) }
    var tagsInput by remember(initialTags) { mutableStateOf(initialTags) }
    val suggestedFolders = remember(existingFolders) {
        (existingFolders + listOf("Homilética", "Exegese", "Devocional", "Doutrina")).distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Organizar Pasta & Tags", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = itemTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = folderInput,
                    onValueChange = { folderInput = it },
                    label = { Text("Pasta / Caderno (opcional)") },
                    placeholder = { Text("Ex: Homilética, Romanos, Escola Bíblica...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("folder_editor_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Sugestões de pastas rápidas:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(suggestedFolders) { suggested ->
                            FilterChip(
                                selected = folderInput.trim().equals(suggested, ignoreCase = true),
                                onClick = { folderInput = suggested },
                                label = { Text(suggested, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    label = { Text("Tags personalizadas (separadas por vírgula)") },
                    placeholder = { Text("Ex: Fé, Justificação, Aliança") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tags_editor_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(folderInput.trim(), tagsInput.trim()) },
                modifier = Modifier.testTag("save_folder_tags_button")
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun CompactNotebookExportStrip(
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    scope: NotebookExportScope,
    onSelectScope: (NotebookExportScope) -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    outlinesCount: Int,
    notesCount: Int,
    highlightsCount: Int,
    onExportStudies: () -> Unit,
    onImportStudy: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = onToggleExpand,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Exportar PDF ou Compartilhar Pacote de Estudos",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (expanded) "Ocultar ▴" else "Abrir ▾",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        if (expanded) {
            NotebookPdfExportCard(
                scope = scope,
                onSelectScope = onSelectScope,
                onSavePdf = onSavePdf,
                onSharePdf = onSharePdf
            )
            CollaborativeStudyHubCard(
                outlinesCount = outlinesCount,
                notesCount = notesCount,
                highlightsCount = highlightsCount,
                onExportStudies = onExportStudies,
                onImportStudy = onImportStudy
            )
        }
    }
}

@Composable
private fun NotebookPdfExportCard(
    scope: NotebookExportScope,
    onSelectScope: (NotebookExportScope) -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Column {
                    Text("Exportar Caderno de Estudos em PDF", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Gere um relatório A4 editorial com suas notas e destaques bíblicos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(NotebookExportScope.entries) { item ->
                    FilterChip(
                        selected = scope == item,
                        onClick = { onSelectScope(item) },
                        label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSavePdf,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("notebook_save_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Salvar PDF")
                }
                OutlinedButton(
                    onClick = onSharePdf,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("notebook_share_pdf_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Compartilhar")
                }
            }
        }
    }
}

@Composable
private fun OwnVoiceLibraryCard(
    activeEngineLabel: String,
    hasOwnVoiceDownloaded: Boolean,
    isUsingOwnVoice: Boolean,
    onOpenAudioSettings: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("notebook_own_voice_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Voz Própria do Emet (Neural)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = when {
                                isUsingOwnVoice -> "Ativa agora: $activeEngineLabel"
                                hasOwnVoiceDownloaded -> "Voz própria pronta para uso ($activeEngineLabel)"
                                else -> "Baixe a voz neural exclusiva (~26–62 MB) para ouvir toda a Bíblia"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Button(
                onClick = onOpenAudioSettings,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notebook_open_own_voice_button")
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasOwnVoiceDownloaded) {
                        "Gerenciar Voz Própria, Tom e Temporizador"
                    } else {
                        "Baixar e Configurar Voz Própria"
                    }
                )
            }
        }
    }
}

@Composable
private fun ScholarSourceItem(title: String, desc: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyNotebookHint(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotificationSettingsCard(
    verseOfDayEnabled: Boolean,
    verseOfDayHour: Int,
    verseOfDayMinute: Int,
    onUpdateVerseOfDay: (Boolean, Int, Int) -> Unit,
    dailyReminderEnabled: Boolean,
    dailyReminderHour: Int,
    dailyReminderMinute: Int,
    onUpdateDailyReminder: (Boolean, Int, Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var pendingPermissionTarget by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingPermissionTarget
        pendingPermissionTarget = null
        if (pending == null) return@rememberLauncherForActivityResult
        val (targetType, h, m) = pending
        if (granted) {
            if (targetType == "VOTD") {
                onUpdateVerseOfDay(true, h, m)
            } else {
                DailyReadingReminderScheduler.scheduleDailyReminder(context, h, m)
                onUpdateDailyReminder(true, h, m)
            }
        } else {
            onShowMessage("Permissão de notificações necessária para enviar lembretes.")
        }
    }

    fun requestOrApplyVotd(enable: Boolean, h: Int, m: Int) {
        val safeH = h.coerceIn(0, 23)
        val safeM = m.coerceIn(0, 59)
        if (!enable) {
            onUpdateVerseOfDay(false, safeH, safeM)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !DailyReadingReminderScheduler.hasNotificationPermission(context)
        ) {
            pendingPermissionTarget = Triple("VOTD", safeH, safeM)
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onUpdateVerseOfDay(true, safeH, safeM)
        }
    }

    fun requestOrApplyDailyPlan(enable: Boolean, h: Int, m: Int) {
        val safeH = h.coerceIn(0, 23)
        val safeM = m.coerceIn(0, 59)
        if (!enable) {
            DailyReadingReminderScheduler.cancelDailyReminder(context)
            onUpdateDailyReminder(false, safeH, safeM)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !DailyReadingReminderScheduler.hasNotificationPermission(context)
        ) {
            pendingPermissionTarget = Triple("PLAN", safeH, safeM)
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            DailyReadingReminderScheduler.scheduleDailyReminder(context, safeH, safeM)
            onUpdateDailyReminder(true, safeH, safeM)
        }
    }

    val votdTimeText = String.format(java.util.Locale.ROOT, "%02d:%02d", verseOfDayHour.coerceIn(0, 23), verseOfDayMinute.coerceIn(0, 59))
    val planTimeText = String.format(java.util.Locale.ROOT, "%02d:%02d", dailyReminderHour.coerceIn(0, 23), dailyReminderMinute.coerceIn(0, 59))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("settings_notifications_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (verseOfDayEnabled || dailyReminderEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text("Notificações Diárias", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Ative ou ajuste a qualquer momento o Versículo do Dia e o lembrete do seu plano de leitura.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Versículo do Dia
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (verseOfDayEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                ),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Versículo do Dia",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (verseOfDayEnabled) {
                                    "Ativo diariamente às $votdTimeText (com termo original)"
                                } else {
                                    "Desativado · receba o versículo e o significado Strong"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = verseOfDayEnabled,
                            onCheckedChange = { checked ->
                                requestOrApplyVotd(checked, verseOfDayHour, verseOfDayMinute)
                            },
                            modifier = Modifier.testTag("settings_votd_switch")
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(7 to 0, 8 to 0, 12 to 0, 20 to 0).forEach { (h, m) ->
                            val lbl = String.format(java.util.Locale.ROOT, "%02d:%02d", h, m)
                            val sel = verseOfDayEnabled && verseOfDayHour == h && verseOfDayMinute == m
                            FilterChip(
                                selected = sel,
                                onClick = { requestOrApplyVotd(true, h, m) },
                                label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("settings_votd_preset_${h}_$m")
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, pickedH, pickedM -> requestOrApplyVotd(true, pickedH, pickedM) },
                                    verseOfDayHour.coerceIn(0, 23),
                                    verseOfDayMinute.coerceIn(0, 59),
                                    true
                                ).show()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("settings_votd_time_picker_button")
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (verseOfDayEnabled) "Alterar ($votdTimeText)" else "Horário...", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // 2. Lembrete do Plano de Leitura
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (dailyReminderEnabled) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                ),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lembrete do Plano de Leitura",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (dailyReminderEnabled) {
                                    "Ativo diariamente às $planTimeText"
                                } else {
                                    "Desativado · lembrete para concluir os capítulos do dia"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = dailyReminderEnabled,
                            onCheckedChange = { checked ->
                                requestOrApplyDailyPlan(checked, dailyReminderHour, dailyReminderMinute)
                            },
                            modifier = Modifier.testTag("settings_daily_reminder_switch")
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(7 to 0, 12 to 30, 20 to 0).forEach { (h, m) ->
                            val lbl = String.format(java.util.Locale.ROOT, "%02d:%02d", h, m)
                            val sel = dailyReminderEnabled && dailyReminderHour == h && dailyReminderMinute == m
                            FilterChip(
                                selected = sel,
                                onClick = { requestOrApplyDailyPlan(true, h, m) },
                                label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("settings_plan_preset_${h}_$m")
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, pickedH, pickedM -> requestOrApplyDailyPlan(true, pickedH, pickedM) },
                                    dailyReminderHour.coerceIn(0, 23),
                                    dailyReminderMinute.coerceIn(0, 59),
                                    true
                                ).show()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("settings_daily_reminder_time_picker_button")
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (dailyReminderEnabled) "Alterar ($planTimeText)" else "Horário...", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

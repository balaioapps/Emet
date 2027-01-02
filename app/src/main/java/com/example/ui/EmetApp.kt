package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.EmetAppTheme
import com.example.data.model.NotebookExportScope
import com.example.data.model.OutlineWithTopics
import com.example.data.model.SermonSeries
import com.example.data.repository.EmetRepository
import com.example.domain.AiOutlineExamplePdfExporter
import com.example.domain.CollaborativeStudyCodec
import com.example.domain.CollaborativeStudyPackage
import com.example.domain.DailyReadingReminderScheduler
import com.example.domain.DeviceCalendarBridge
import com.example.domain.OutlinePdfExporter
import com.example.domain.OutlinePdfStyle
import com.example.domain.StudyExportScope
import com.example.domain.VerseImageContentMode
import com.example.domain.VerseImageOutputFormat
import com.example.domain.VerseShareFormatter
import com.example.ui.components.AudioSettingsBottomSheet
import com.example.ui.components.CampaignBuildResult
import com.example.ui.components.LuminaConnectDialog
import com.example.ui.components.StudyResetSummaryCounts
import com.example.ui.components.VerseImageStudioSheet
import com.example.ui.screens.BibleReaderScreen
import com.example.ui.screens.ChapterComparatorModal
import com.example.ui.screens.DevotionalReaderOverlay
import com.example.ui.screens.HistoryAndBookmarksSheet
import com.example.ui.screens.HomeWelcomeScreen
import com.example.ui.screens.LexiconScreen
import com.example.ui.screens.NotebookAndBasesScreen
import com.example.ui.screens.OutlineEditorScreen
import com.example.ui.screens.OutlinesListScreen
import com.example.ui.screens.PulpitModeScreen
import com.example.ui.screens.StrongComparisonSheet
import com.example.ui.screens.StrongExegesisSheet
import com.example.ui.screens.StudyExportSheet
import com.example.ui.screens.StudyImportPreviewSheet
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.EmetTheme
import com.example.ui.viewmodel.EmetNavTab
import com.example.ui.viewmodel.EmetViewModel
import com.example.ui.viewmodel.OutlinesHubTab
import com.example.ui.viewmodel.ReaderUiState
import com.example.ui.viewmodel.ReferenceTab
import com.example.widget.EmetDailyVerseWidgetProvider
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Locale

private fun EmetNavTab.iconPair(): Pair<ImageVector, ImageVector> = when (this) {
    EmetNavTab.HOME -> Icons.Rounded.Home to Icons.Outlined.Home
    EmetNavTab.READER -> Icons.AutoMirrored.Rounded.MenuBook to Icons.AutoMirrored.Outlined.MenuBook
    EmetNavTab.LEXICON -> Icons.Rounded.Search to Icons.Outlined.Search
    EmetNavTab.OUTLINES -> Icons.Rounded.Description to Icons.Outlined.Description
    EmetNavTab.NOTEBOOK -> Icons.Rounded.Bookmarks to Icons.Outlined.Bookmarks
}

@Composable
fun EmetApp(
    incomingStudyUri: Uri? = null,
    onConsumeIncomingStudyUri: () -> Unit = {},
    incomingReminderTarget: Triple<Int, Int, Int?>? = null,
    onConsumeIncomingReminderTarget: () -> Unit = {},
    incomingWidgetAction: String? = null,
    onConsumeIncomingWidgetAction: () -> Unit = {},
    incomingSharedText: Pair<String, String>? = null,
    onConsumeIncomingSharedText: () -> Unit = {},
    onThemeChanged: (isLightTheme: Boolean) -> Unit = {},
    viewModel: EmetViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val readerState by viewModel.readerState.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val canPopTab by viewModel.canPopTab.collectAsStateWithLifecycle()

    // Scoped boolean flags so 1 Hz pulpit timers, editor typing, searches, and downloads
    // never trigger full-tree recompositions at the root Scaffold.
    val pulpitActiveAndAmoled by remember(viewModel) {
        viewModel.pulpitSession.map { it.isActive to it.amoledOverride }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false to false)
    val isPulpitActive = pulpitActiveAndAmoled.first
    val isPulpitAmoled = pulpitActiveAndAmoled.second

    val isOutlineEditorOpen by remember(viewModel) {
        viewModel.outlineDraft.map { it.isOpen }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    val isStrongSheetOpen by remember(viewModel) {
        viewModel.strongSheet.map { it != null }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    val isStrongComparisonOpen by remember(viewModel) {
        viewModel.strongComparisonState.map { it.isOpen }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    val isChapterComparatorOpen by remember(viewModel) {
        viewModel.comparatorState.map { it.isOpen }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    val hasStudyExportRequest by remember(viewModel) {
        viewModel.studyExportRequest.map { it != null }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    val hasPendingStudyImport by remember(viewModel) {
        viewModel.pendingStudyImport.map { it != null }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    val isDevotionalOpen by remember(viewModel) {
        viewModel.devotionalState.map { it.isOpen }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    val isLuminaDialogOpen by remember(viewModel) {
        viewModel.luminaState.map { it.isConnectDialogOpen }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    var showHistorySheet by remember { mutableStateOf(false) }
    var showAudioSettingsSheet by remember { mutableStateOf(false) }
    var miniOutlineStudioSeed by remember { mutableStateOf<EmetViewModel.MiniOutlineStudioSeed?>(null) }
    var theologicalStudioSeed by remember { mutableStateOf<EmetViewModel.TheologicalStudioSeed?>(null) }
    var dailyVerseStudioSeed by remember { mutableStateOf<EmetViewModel.DailyVerseStudioSeed?>(null) }
    var pendingPdfExportOutline by remember { mutableStateOf<OutlineWithTopics?>(null) }
    var pendingPdfExportStyle by remember { mutableStateOf(OutlinePdfStyle.SERMON) }
    var pendingPdfStyleRequest by remember { mutableStateOf<Pair<OutlineWithTopics, Boolean>?>(null) }
    var pendingPdfExportSeries by remember { mutableStateOf<Pair<SermonSeries, List<OutlineWithTopics>>?>(null) }
    var pendingNotebookPdfScope by remember { mutableStateOf<NotebookExportScope?>(null) }
    var pendingStudyPackageExport by remember { mutableStateOf<CollaborativeStudyPackage?>(null) }
    var dismissedNamePromptThisSession by rememberSaveable { mutableStateOf(false) }
    var dismissedWelcomeBannerThisSession by rememberSaveable { mutableStateOf(false) }
    var showEditUserNameDialog by remember { mutableStateOf(false) }
    var showVerseOfDayOptInDialog by remember { mutableStateOf(false) }
    var pendingOpenSmartImporter by rememberSaveable { mutableStateOf(false) }
    var pendingSharedTextTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingSharedTextBody by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingSharedTextNonce by rememberSaveable { mutableIntStateOf(0) }
    var lastBackPressTimeMs by remember { mutableLongStateOf(0L) }

    val needsInitialNameBanner = readerState.isReady &&
        readerState.preferences.collaboratorName.isBlank() &&
        !dismissedNamePromptThisSession &&
        !dismissedWelcomeBannerThisSession
    val needsVerseOfDayBanner = readerState.isReady &&
        !readerState.preferences.hasSeenVerseOfDayNotificationPrompt &&
        !dismissedWelcomeBannerThisSession

    // Top-level BackHandler: child composables (sheets, fullscreen, outline editor, sub-tabs, passage history)
    // register their own BackHandlers AFTER this one so they intercept first. When none of them are active,
    // this handler pops the navigation tab stack or requires a double-back press before closing the app.
    BackHandler(enabled = readerState.isReady) {
        when {
            pendingPdfStyleRequest != null -> pendingPdfStyleRequest = null
            isLuminaDialogOpen -> viewModel.dismissLuminaConnectDialog()
            showEditUserNameDialog -> showEditUserNameDialog = false
            showVerseOfDayOptInDialog -> showVerseOfDayOptInDialog = false
            dailyVerseStudioSeed != null -> dailyVerseStudioSeed = null
            theologicalStudioSeed != null -> theologicalStudioSeed = null
            miniOutlineStudioSeed != null -> miniOutlineStudioSeed = null
            isStrongComparisonOpen -> viewModel.closeStrongComparison()
            showAudioSettingsSheet -> showAudioSettingsSheet = false
            showHistorySheet -> showHistorySheet = false
            isChapterComparatorOpen -> viewModel.closeChapterComparator()
            hasStudyExportRequest -> viewModel.dismissStudyExportSheet()
            hasPendingStudyImport -> viewModel.dismissPendingStudyImport()
            isStrongSheetOpen -> viewModel.dismissStrongSheet()
            isDevotionalOpen -> viewModel.dismissDevotionalReader()
            canPopTab -> viewModel.navigateBackTab()
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressTimeMs <= 2200L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackPressTimeMs = now
                    viewModel.showMessage("Pressione Voltar novamente para sair do aplicativo")
                }
            }
        }
    }

    val currentTheme = readerState.preferences.appTheme
    val effectiveIsLight = currentTheme.isLight && !(isPulpitActive && isPulpitAmoled)

    LaunchedEffect(effectiveIsLight) {
        onThemeChanged(effectiveIsLight)
    }

    LaunchedEffect(incomingStudyUri, readerState.isReady) {
        if (incomingStudyUri != null && readerState.isReady) {
            viewModel.inspectStudyPackageUri(incomingStudyUri)
            onConsumeIncomingStudyUri()
        }
    }

    LaunchedEffect(incomingReminderTarget, readerState.isReady) {
        val target = incomingReminderTarget
        if (target != null && readerState.isReady) {
            viewModel.navigateToPassage(target.first, target.second, target.third)
            viewModel.selectTab(EmetNavTab.READER)
            onConsumeIncomingReminderTarget()
        }
    }

    LaunchedEffect(incomingWidgetAction, readerState.isReady) {
        val action = incomingWidgetAction
        if (action != null && readerState.isReady) {
            when (action) {
                EmetDailyVerseWidgetProvider.WIDGET_ACTION_OPEN_DEVOTIONAL -> {
                    viewModel.openDevotionalReader()
                }
                EmetDailyVerseWidgetProvider.WIDGET_ACTION_CONTINUE_READING -> {
                    viewModel.selectTab(EmetNavTab.READER)
                }
            }
            onConsumeIncomingWidgetAction()
        }
    }

    LaunchedEffect(incomingSharedText, readerState.isReady) {
        val shared = incomingSharedText
        if (shared != null && readerState.isReady) {
            pendingSharedTextTitle = shared.first
            pendingSharedTextBody = shared.second
            pendingSharedTextNonce += 1
            pendingOpenSmartImporter = true
            viewModel.selectOutlinesHubTab(OutlinesHubTab.OUTLINES)
            viewModel.selectTab(EmetNavTab.OUTLINES)
            onConsumeIncomingSharedText()
        }
    }

    // SAF Launcher for Multi-File / ZIP Local SQLite / JSON / TSV Import (Zero storage permissions)
    val openLocalDbLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importLocalDatabaseFiles(uris)
        }
    }

    // SAF Launcher for Exporting Sermon Outline / Daily Message as PDF
    val createOutlinePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val target = pendingPdfExportOutline
        val targetStyle = pendingPdfExportStyle
        pendingPdfExportOutline = null
        pendingPdfExportStyle = OutlinePdfStyle.SERMON
        if (uri != null && target != null) {
            viewModel.exportOutlinePdfToUri(uri, target, targetStyle)
        }
    }

    // SAF Launcher for Exporting Study Notebook as PDF
    val createNotebookPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val targetScope = pendingNotebookPdfScope
        pendingNotebookPdfScope = null
        if (uri != null && targetScope != null) {
            viewModel.exportNotebookPdfToUri(uri, targetScope)
        }
    }

    // SAF Launcher for Exporting Sermon Series Booklet as PDF
    val createSeriesPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val target = pendingPdfExportSeries
        pendingPdfExportSeries = null
        if (uri != null && target != null) {
            viewModel.exportSeriesPdfToUri(uri, target.first, target.second)
        }
    }

    // SAF Launcher for Exporting External AI Outline Example PDF
    val createAiExamplePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.exportAiExamplePdfToUri(uri)
        }
    }

    fun triggerSaveAiExamplePdf() {
        createAiExamplePdfLauncher.launch(AiOutlineExamplePdfExporter.SUGGESTED_FILE_NAME)
    }

    fun triggerShareAiExamplePdf() {
        viewModel.createShareableAiExamplePdf { fileUri ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, fileUri)
                putExtra(Intent.EXTRA_SUBJECT, "Modelo de Esboço Emet para IA Externa")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Compartilhar PDF Modelo para IA Externa"))
        }
    }

    fun performSaveOutlinePdf(outline: OutlineWithTopics, style: OutlinePdfStyle) {
        pendingPdfExportOutline = outline
        pendingPdfExportStyle = style
        createOutlinePdfLauncher.launch(OutlinePdfExporter.suggestPdfFileName(outline.outline.title, style))
    }

    fun performShareOutlinePdf(outline: OutlineWithTopics, style: OutlinePdfStyle) {
        viewModel.createShareablePdf(outline, style) { fileUri ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, fileUri)
                putExtra(Intent.EXTRA_SUBJECT, outline.outline.title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooserTitle = if (style == OutlinePdfStyle.DAILY_MESSAGE) {
                "Compartilhar Mensagem Diária (PDF)"
            } else {
                "Compartilhar Esboço em PDF"
            }
            context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
        }
    }

    fun triggerSaveOutlinePdf(outline: OutlineWithTopics) {
        pendingPdfStyleRequest = outline to false
    }

    fun triggerShareOutlinePdf(outline: OutlineWithTopics) {
        pendingPdfStyleRequest = outline to true
    }

    fun triggerSaveSeriesPdf(series: SermonSeries, outlines: List<OutlineWithTopics>) {
        pendingPdfExportSeries = series to outlines
        val safeName = series.title
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "serie_emet" }
        createSeriesPdfLauncher.launch("serie_${safeName}.pdf")
    }

    fun triggerShareSeriesPdf(series: SermonSeries, outlines: List<OutlineWithTopics>) {
        viewModel.createShareableSeriesPdf(series, outlines) { fileUri ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, fileUri)
                putExtra(Intent.EXTRA_SUBJECT, "Série: ${series.title}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Compartilhar Apostila da Série (PDF)"))
        }
    }

    fun triggerSaveNotebookPdf(scope: NotebookExportScope) {
        pendingNotebookPdfScope = scope
        val suffix = when (scope) {
            NotebookExportScope.ALL -> "completo"
            NotebookExportScope.NOTES_ONLY -> "anotacoes"
            NotebookExportScope.HIGHLIGHTS_ONLY -> "destaques"
        }
        createNotebookPdfLauncher.launch("caderno_emet_$suffix.pdf")
    }

    fun triggerShareNotebookPdf(scope: NotebookExportScope) {
        viewModel.createShareableNotebookPdf(scope) { fileUri ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, fileUri)
                putExtra(Intent.EXTRA_SUBJECT, "Caderno de Estudos Emet")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Compartilhar Caderno em PDF"))
        }
    }

    // SAF Launcher for Exporting Collaborative Study Package (PDF with instructions + JSON)
    val createStudyPackageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val pkg = pendingStudyPackageExport
        pendingStudyPackageExport = null
        if (uri != null && pkg != null) {
            viewModel.exportStudyPackageToUri(uri, pkg)
        }
    }

    // SAF Launcher for Importing Collaborative Study Package (PDF or legacy .emet.json)
    val openStudyPackageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectStudyPackageUri(uri)
        }
    }

    // SAF Launcher for One-Tap Complete Study Vault Backup (.json)
    val createVaultBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportFullVaultBackupToUri(uri)
        }
    }

    fun triggerFullVaultBackup() {
        createVaultBackupLauncher.launch(CollaborativeStudyCodec.suggestVaultBackupFileName())
    }

    fun launchStudyFilePicker() {
        openStudyPackageLauncher.launch(arrayOf("application/pdf", "application/json", "application/octet-stream", "*/*"))
    }

    fun triggerSaveStudyPackage(pkg: CollaborativeStudyPackage) {
        pendingStudyPackageExport = pkg
        createStudyPackageLauncher.launch(CollaborativeStudyCodec.suggestSafeFileName(pkg.packageTitle))
    }

    fun triggerShareStudyPackage(pkg: CollaborativeStudyPackage, preferWhatsApp: Boolean) {
        viewModel.createShareableStudyPackageFile(pkg) { fileUri ->
            val caption = buildString {
                append("Estudo colaborativo do Emet (PDF): *${pkg.packageTitle}*")
                if (pkg.authorName.isNotBlank()) append(" (por ${pkg.authorName})")
                if (pkg.revisionNote.isNotBlank()) append("\nRevisão: ${pkg.revisionNote}")
                append("\nAbra este PDF no aplicativo Emet para importar e colaborar (veja as instruções na 1ª página).")
            }
            val baseIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, fileUri)
                putExtra(Intent.EXTRA_SUBJECT, pkg.packageTitle)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (preferWhatsApp) {
                val pm = context.packageManager
                val waPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
                val targetPkg = waPackages.firstOrNull { candidate ->
                    runCatching { pm.getPackageInfo(candidate, 0) }.isSuccess
                }
                if (targetPkg != null) {
                    val waIntent = Intent(baseIntent).apply { setPackage(targetPkg) }
                    runCatching {
                        context.startActivity(waIntent)
                        return@createShareableStudyPackageFile
                    }
                }
            }
            context.startActivity(Intent.createChooser(baseIntent, "Enviar Estudo Colaborativo (PDF)"))
        }
    }

    EmetSnackbarEffect(viewModel = viewModel, snackbarHostState = snackbarHostState)

    var isReaderFullscreen by remember { mutableStateOf(false) }
    val isFullScreenSubView = isPulpitActive || isOutlineEditorOpen || isDevotionalOpen ||
        (activeTab == EmetNavTab.READER && isReaderFullscreen)
    val booksById = remember(readerState.books) { readerState.books.associateBy { it.id } }
    val translationsById = remember(readerState.translations) { readerState.translations.associateBy { it.id } }

    EmetTheme(appTheme = currentTheme) {
        when {
            !readerState.isReady -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.windowInsetsPadding(WindowInsets.displayCutout)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Preparando a biblioteca do Emet...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            else -> BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 700.dp && !isFullScreenSubView

                Scaffold(
                    contentWindowInsets = WindowInsets.displayCutout.union(WindowInsets.ime),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!isFullScreenSubView && !useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                tonalElevation = 4.dp,
                                windowInsets = WindowInsets.displayCutout.only(
                                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                                )
                            ) {
                                EmetNavTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    val (selIcon, unselIcon) = tab.iconPair()
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) selIcon else unselIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                windowInsets = WindowInsets.displayCutout.only(
                                    WindowInsetsSides.Start + WindowInsetsSides.Vertical
                                ),
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                EmetNavTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    val (selIcon, unselIcon) = tab.iconPair()
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) selIcon else unselIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when {
                                isPulpitActive -> {
                                    PulpitRouteSlot(
                                        viewModel = viewModel,
                                        currentTheme = currentTheme,
                                        readerState = readerState
                                    )
                                }
                                isOutlineEditorOpen -> {
                                    OutlineEditorRouteSlot(
                                        viewModel = viewModel,
                                        readerState = readerState,
                                        booksById = booksById,
                                        translationsById = translationsById,
                                        onTriggerSaveOutlinePdf = ::triggerSaveOutlinePdf,
                                        onTriggerShareOutlinePdf = ::triggerShareOutlinePdf,
                                        onSetMiniOutlineSeed = { miniOutlineStudioSeed = it }
                                    )
                                }
                                activeTab == EmetNavTab.HOME -> {
                                    HomeRouteSlot(
                                        viewModel = viewModel,
                                        readerState = readerState,
                                        needsUserName = needsInitialNameBanner,
                                        needsVerseOfDayPrompt = needsVerseOfDayBanner,
                                        onEditUserName = { showEditUserNameDialog = true },
                                        onOpenVerseOfDaySetup = { showVerseOfDayOptInDialog = true },
                                        onDismissWelcomeSetupBanner = {
                                            dismissedWelcomeBannerThisSession = true
                                            dismissedNamePromptThisSession = true
                                            if (!readerState.preferences.hasSeenVerseOfDayNotificationPrompt) {
                                                viewModel.setVerseOfDayNotification(
                                                    enabled = false,
                                                    hour = readerState.preferences.verseOfDayNotificationHour,
                                                    minute = readerState.preferences.verseOfDayNotificationMinute,
                                                    markPromptSeen = true,
                                                    showFeedback = false
                                                )
                                            }
                                        },
                                        onQuickSearch = {
                                            viewModel.selectReferenceTab(ReferenceTab.VERSES, persist = false)
                                            viewModel.selectTab(EmetNavTab.LEXICON)
                                        },
                                        onQuickWhatsAppImport = {
                                            pendingOpenSmartImporter = true
                                            viewModel.selectTab(EmetNavTab.OUTLINES)
                                        },
                                        onQuickAssistant = {
                                            viewModel.selectReferenceTab(ReferenceTab.ASSISTANT, persist = false)
                                            viewModel.selectTab(EmetNavTab.LEXICON)
                                        },
                                        onSetDailyVerseSeed = { dailyVerseStudioSeed = it }
                                    )
                                }
                                activeTab == EmetNavTab.READER -> {
                                    ReaderRouteSlot(
                                        viewModel = viewModel,
                                        readerState = readerState,
                                        booksById = booksById,
                                        isReaderFullscreen = isReaderFullscreen,
                                        onToggleReaderFullscreen = { isReaderFullscreen = !isReaderFullscreen },
                                        onOpenHistorySheet = { showHistorySheet = true },
                                        onOpenAudioSettingsSheet = { showAudioSettingsSheet = true },
                                        onSetTheologicalSeed = { theologicalStudioSeed = it }
                                    )
                                }
                                activeTab == EmetNavTab.LEXICON -> {
                                    LexiconRouteSlot(
                                        viewModel = viewModel,
                                        readerState = readerState,
                                        onSetTheologicalSeed = { theologicalStudioSeed = it },
                                        onTriggerSaveOutlinePdf = ::triggerSaveOutlinePdf,
                                        onTriggerShareOutlinePdf = ::triggerShareOutlinePdf
                                    )
                                }
                                activeTab == EmetNavTab.OUTLINES -> {
                                    OutlinesRouteSlot(
                                        viewModel = viewModel,
                                        readerState = readerState,
                                        booksById = booksById,
                                        translationsById = translationsById,
                                        onTriggerSaveOutlinePdf = ::triggerSaveOutlinePdf,
                                        onTriggerShareOutlinePdf = ::triggerShareOutlinePdf,
                                        onTriggerSaveSeriesPdf = ::triggerSaveSeriesPdf,
                                        onTriggerShareSeriesPdf = ::triggerShareSeriesPdf,
                                        onTriggerSaveAiExamplePdf = ::triggerSaveAiExamplePdf,
                                        onTriggerShareAiExamplePdf = ::triggerShareAiExamplePdf,
                                        onLaunchStudyFilePicker = ::launchStudyFilePicker,
                                        onSetMiniOutlineSeed = { miniOutlineStudioSeed = it },
                                        openSmartImporterImmediately = pendingOpenSmartImporter,
                                        onConsumeOpenSmartImporter = { pendingOpenSmartImporter = false },
                                        incomingSharedTextTitle = pendingSharedTextTitle,
                                        incomingSharedTextBody = pendingSharedTextBody,
                                        incomingSharedTextNonce = pendingSharedTextNonce,
                                        onConsumeIncomingSharedText = {
                                            pendingSharedTextTitle = null
                                            pendingSharedTextBody = null
                                        }
                                    )
                                }
                                activeTab == EmetNavTab.NOTEBOOK -> {
                                    NotebookRouteSlot(
                                        viewModel = viewModel,
                                        readerState = readerState,
                                        currentTheme = currentTheme,
                                        onLaunchFileImport = { openLocalDbLauncher.launch(arrayOf("*/*")) },
                                        onSaveNotebookPdf = ::triggerSaveNotebookPdf,
                                        onShareNotebookPdf = ::triggerShareNotebookPdf,
                                        onExportFullVaultBackup = ::triggerFullVaultBackup,
                                        onImportCollaborativeStudy = ::launchStudyFilePicker,
                                        onOpenAudioSettings = { showAudioSettingsSheet = true }
                                    )
                                }
                            }

                            if (showAudioSettingsSheet) {
                                AudioSettingsOverlay(
                                    viewModel = viewModel,
                                    onDismiss = { showAudioSettingsSheet = false }
                                )
                            }

                            miniOutlineStudioSeed?.let { seed ->
                                VerseImageStudioSheet(
                                    verse = seed.baseVerse,
                                    verses = listOf(seed.baseVerse),
                                    book = seed.baseBook,
                                    initialMode = VerseImageContentMode.MINI_OUTLINE,
                                    initialMiniOutlineTitle = seed.title,
                                    initialMiniOutlineBody = seed.body,
                                    availableBooks = readerState.books,
                                    onResolveBaseVerse = { bId, ch, v ->
                                        viewModel.resolveSingleVerseForStudio(bId, ch, v)
                                    },
                                    initialStudioPrefs = readerState.preferences.imageStudio,
                                    onPersistStudioPrefs = viewModel::updateImageStudioPreferences,
                                    onShowMessage = viewModel::showMessage,
                                    onDismiss = { miniOutlineStudioSeed = null }
                                )
                            }

                            theologicalStudioSeed?.let { seed ->
                                VerseImageStudioSheet(
                                    verse = seed.baseVerse,
                                    verses = listOf(seed.baseVerse),
                                    book = seed.baseBook,
                                    initialMode = VerseImageContentMode.THEOLOGICAL_SYNTHESIS,
                                    initialOutputFormat = VerseImageOutputFormat.VIDEO_MP4,
                                    initialSynthesisPayload = seed.payload,
                                    availableBooks = readerState.books,
                                    onResolveBaseVerse = { bId, ch, v ->
                                        viewModel.resolveSingleVerseForStudio(bId, ch, v)
                                    },
                                    initialStudioPrefs = readerState.preferences.imageStudio,
                                    onPersistStudioPrefs = viewModel::updateImageStudioPreferences,
                                    onShowMessage = viewModel::showMessage,
                                    onDismiss = { theologicalStudioSeed = null }
                                )
                            }

                            dailyVerseStudioSeed?.let { seed ->
                                VerseImageStudioSheet(
                                    verse = seed.verse,
                                    verses = listOf(seed.verse),
                                    book = seed.book,
                                    interlinearWords = seed.interlinearWords,
                                    presetStrongInfo = seed.presetStrongInfo,
                                    onLoadVerseInterlinear = viewModel::loadInterlinearWordsForVerse,
                                    onResolveStrongInfo = viewModel::resolveStrongImageInfo,
                                    initialMode = VerseImageContentMode.VERSE,
                                    initialOutputFormat = seed.initialOutputFormat,
                                    availableBooks = readerState.books,
                                    onResolveBaseVerse = { bId, ch, v ->
                                        viewModel.resolveSingleVerseForStudio(bId, ch, v)
                                    },
                                    initialStudioPrefs = readerState.preferences.imageStudio,
                                    onPersistStudioPrefs = viewModel::updateImageStudioPreferences,
                                    onShowMessage = viewModel::showMessage,
                                    onDismiss = { dailyVerseStudioSeed = null }
                                )
                            }

                            if (isStrongComparisonOpen) {
                                StrongComparisonOverlay(
                                    viewModel = viewModel,
                                    readerState = readerState
                                )
                            }

                            if (showHistorySheet) {
                                HistoryAndBookmarksOverlay(
                                    viewModel = viewModel,
                                    readerState = readerState,
                                    booksById = booksById,
                                    translationsById = translationsById,
                                    onDismiss = { showHistorySheet = false }
                                )
                            }

                            if (isChapterComparatorOpen) {
                                ChapterComparatorOverlay(
                                    viewModel = viewModel,
                                    readerState = readerState,
                                    booksById = booksById
                                )
                            }

                            if (isStrongSheetOpen && (activeTab != EmetNavTab.READER || isPulpitActive)) {
                                GlobalStrongSheetOverlay(
                                    viewModel = viewModel,
                                    readerState = readerState,
                                    booksById = booksById,
                                    onSetTheologicalSeed = { theologicalStudioSeed = it }
                                )
                            }

                            if (hasStudyExportRequest || hasPendingStudyImport) {
                                StudyPackageOverlays(
                                    viewModel = viewModel,
                                    collaboratorName = readerState.preferences.collaboratorName,
                                    onShareStudyPackage = ::triggerShareStudyPackage,
                                    onSaveStudyPackage = ::triggerSaveStudyPackage
                                )
                            }

                            if (!isPulpitActive && !isOutlineEditorOpen && isDevotionalOpen) {
                                DevotionalReaderOverlaySlot(
                                    viewModel = viewModel,
                                    onSavePdf = ::triggerSaveOutlinePdf,
                                    onSharePdf = ::triggerShareOutlinePdf
                                )
                            }

                            if (isLuminaDialogOpen) {
                                val dialogLuminaState by viewModel.luminaState.collectAsStateWithLifecycle()
                                LuminaConnectDialog(
                                    state = dialogLuminaState,
                                    onTestAndConnect = viewModel::testAndConnectLumina,
                                    onDisconnect = viewModel::disconnectLumina,
                                    onClearSaved = viewModel::clearLuminaServer,
                                    onScanWifi = viewModel::scanLuminaWifi,
                                    onDismiss = viewModel::dismissLuminaConnectDialog,
                                    onRetryPairing = viewModel::retryLuminaPairing,
                                    onCancelPairing = viewModel::cancelLuminaPairing,
                                    onUpdateDeviceName = viewModel::updateLuminaDeviceName
                                )
                            }

                            pendingPdfStyleRequest?.let { (targetOutline, isShare) ->
                                val rememberedStyle = remember(readerState.preferences.lastPdfStyle) {
                                    runCatching { OutlinePdfStyle.valueOf(readerState.preferences.lastPdfStyle) }
                                        .getOrDefault(OutlinePdfStyle.DAILY_MESSAGE)
                                }
                                PdfStyleChooserDialog(
                                    isShareAction = isShare,
                                    lastUsedStyle = rememberedStyle,
                                    onDismiss = { pendingPdfStyleRequest = null },
                                    onSelectStyle = { chosenStyle ->
                                        pendingPdfStyleRequest = null
                                        viewModel.setLastPdfStyle(chosenStyle.name)
                                        if (isShare) {
                                            performShareOutlinePdf(targetOutline, chosenStyle)
                                        } else {
                                            performSaveOutlinePdf(targetOutline, chosenStyle)
                                        }
                                    }
                                )
                            }

                            // On-demand Name edit dialog (no longer blocks first launch)
                            if (showEditUserNameDialog) {
                                WelcomeUserNameDialog(
                                    initialName = readerState.preferences.collaboratorName,
                                    isInitialPrompt = readerState.preferences.collaboratorName.isBlank(),
                                    onConfirmName = { cleanName ->
                                        viewModel.updateCollaboratorName(cleanName)
                                        dismissedNamePromptThisSession = true
                                        showEditUserNameDialog = false
                                        viewModel.showMessage("Prazer em receber você, $cleanName!")
                                    },
                                    onDismiss = {
                                        showEditUserNameDialog = false
                                    }
                                )
                            }

                            // On-demand Verse of the Day notification opt-in (triggered from Home banner)
                            if (showVerseOfDayOptInDialog) {
                                VerseOfDayFirstLaunchDialog(
                                    initialHour = readerState.preferences.verseOfDayNotificationHour,
                                    initialMinute = readerState.preferences.verseOfDayNotificationMinute,
                                    onConfirmEnable = { h, m ->
                                        showVerseOfDayOptInDialog = false
                                        viewModel.setVerseOfDayNotification(
                                            enabled = true,
                                            hour = h,
                                            minute = m,
                                            markPromptSeen = true,
                                            showFeedback = true
                                        )
                                    },
                                    onPermissionDenied = { h, m ->
                                        showVerseOfDayOptInDialog = false
                                        viewModel.setVerseOfDayNotification(
                                            enabled = false,
                                            hour = h,
                                            minute = m,
                                            markPromptSeen = true,
                                            showFeedback = false
                                        )
                                        viewModel.showMessage("Sem permissão de notificações. Você pode ativar depois nas Configurações.")
                                    },
                                    onDismissDecline = { h, m ->
                                        showVerseOfDayOptInDialog = false
                                        viewModel.setVerseOfDayNotification(
                                            enabled = false,
                                            hour = h,
                                            minute = m,
                                            markPromptSeen = true,
                                            showFeedback = false
                                        )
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

@Composable
private fun EmetSnackbarEffect(
    viewModel: EmetViewModel,
    snackbarHostState: SnackbarHostState
) {
    val snackbarEvent by viewModel.snackbarEvent.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    LaunchedEffect(snackbarEvent?.id) {
        val event = snackbarEvent ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        val result = snackbarHostState.showSnackbar(
            message = event.message,
            actionLabel = event.actionLabel,
            duration = if (event.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
        )
        viewModel.clearSnackbar(event.id)
        if (result == SnackbarResult.ActionPerformed) {
            event.onAction?.invoke()
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        val currentEvent = snackbarEvent
        if (currentEvent != null && currentEvent.message == msg) {
            return@LaunchedEffect
        }
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }
}

@Composable
private fun PulpitRouteSlot(
    viewModel: EmetViewModel,
    currentTheme: EmetAppTheme,
    readerState: ReaderUiState
) {
    val pulpitSession by viewModel.pulpitSession.collectAsStateWithLifecycle()
    val luminaState by viewModel.luminaState.collectAsStateWithLifecycle()
    val outlineDefaultTrans = pulpitSession.outlineWithTopics?.outline?.defaultTranslationId
    PulpitModeScreen(
        session = pulpitSession,
        currentGlobalTheme = currentTheme,
        readerFontStyle = readerState.preferences.readerFontStyle,
        books = readerState.books,
        translations = readerState.translations,
        onToggleTimer = viewModel::togglePulpitTimer,
        onResetTimer = viewModel::resetPulpitTimer,
        onAdjustTargetMinutes = viewModel::adjustPulpitTargetMinutes,
        onToggleCountdownMode = viewModel::togglePulpitCountdownMode,
        onToggleSectionCompleted = viewModel::togglePulpitSectionCompleted,
        onSetViewMode = viewModel::setPulpitViewMode,
        onSetActiveCardIndex = viewModel::setPulpitActiveCardIndex,
        onToggleCompactHeader = viewModel::togglePulpitCompactHeader,
        onSetAllVersesExpanded = viewModel::setPulpitAllVersesExpanded,
        onSetFontSize = viewModel::setPulpitFontSize,
        onToggleLineHeight = viewModel::togglePulpitLineHeight,
        onToggleAmoled = viewModel::togglePulpitAmoled,
        onToggleTeleprompter = viewModel::togglePulpitTeleprompter,
        onPauseTeleprompter = viewModel::pausePulpitTeleprompter,
        onSetTeleprompterSpeed = viewModel::setPulpitTeleprompterSpeed,
        onResolveVerse = { ref -> viewModel.loadVerseTextForRef(ref, outlineDefaultTrans) },
        onResolveBasePassage = { baseRef -> viewModel.loadBasePassageForOutline(baseRef, outlineDefaultTrans) },
        onInspectStrong = { code -> viewModel.inspectStrongCode(code) },
        onSaveDeliveryLog = viewModel::saveSermonDeliveryLog,
        onClose = viewModel::closePulpitMode,
        luminaState = luminaState,
        onOpenLuminaConnect = viewModel::openLuminaConnectDialog,
        onSendOutlineToLumina = viewModel::sendOutlineToLumina,
        onProjectSlideToLumina = viewModel::projectSlideToLumina,
        onProjectReferenceToLumina = { ref -> viewModel.projectReferenceToLumina(ref, outlineDefaultTrans) },
        onSendLuminaCommand = viewModel::sendLuminaCommand,
        onToggleLuminaRemoteBar = viewModel::toggleLuminaRemoteBar
    )
}

@Composable
private fun OutlineEditorRouteSlot(
    viewModel: EmetViewModel,
    readerState: ReaderUiState,
    booksById: Map<Int, BibleBook>,
    translationsById: Map<String, BibleTranslation>,
    onTriggerSaveOutlinePdf: (OutlineWithTopics) -> Unit,
    onTriggerShareOutlinePdf: (OutlineWithTopics) -> Unit,
    onSetMiniOutlineSeed: (EmetViewModel.MiniOutlineStudioSeed) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val outlineDraft by viewModel.outlineDraft.collectAsStateWithLifecycle()
    val editorBiblePane by viewModel.editorBiblePane.collectAsStateWithLifecycle()
    val allSeries by viewModel.allSeries.collectAsStateWithLifecycle()
    val luminaState by viewModel.luminaState.collectAsStateWithLifecycle()

    OutlineEditorScreen(
        draft = outlineDraft,
        biblePane = editorBiblePane,
        books = readerState.books,
        translations = readerState.translations,
        seriesList = allSeries,
        onUpdateDraft = viewModel::updateOutlineDraft,
        onSelectDefaultTranslation = viewModel::setOutlineDefaultTranslation,
        onChangeBibleChapter = viewModel::loadEditorBibleChapter,
        onSearchBibleVerses = viewModel::searchEditorBibleVerses,
        onInsertVerseCitation = viewModel::insertVerseCitationIntoDraft,
        onInsertMultipleVerses = viewModel::insertMultipleVersesIntoDraft,
        onAddVersesToTray = viewModel::addVersesToActiveOutlineTray,
        onInsertTrayItem = viewModel::insertTrayItemIntoDraft,
        onRemoveTrayItem = viewModel::removeTrayItemFromDraft,
        onSetBaseReference = viewModel::setBaseReferenceFromVerses,
        onBack = viewModel::closeOutlineEditor,
        onSave = { outline, topics, trayItems, openPulpitAfter ->
            val currentLogs = outlineDraft.deliveryLogs
            viewModel.saveOutline(outline, topics, trayItems) { savedId ->
                val saved = OutlineWithTopics(
                    outline = outline.copy(id = savedId),
                    topics = topics.map { it.copy(outlineId = savedId) },
                    trayItems = trayItems.map { it.copy(outlineId = savedId) },
                    deliveryLogs = currentLogs.map { it.copy(outlineId = savedId) }
                )
                viewModel.closeOutlineEditor(skipPersist = true)
                if (openPulpitAfter) {
                    viewModel.openPulpitMode(saved)
                }
            }
        },
        onOpenPulpitEphemeral = viewModel::openEphemeralOutlineInPulpit,
        onExportPdf = onTriggerSaveOutlinePdf,
        onSharePdf = onTriggerShareOutlinePdf,
        onShareWhatsAppText = { item ->
            val msg = VerseShareFormatter.formatOutlineForWhatsApp(item, booksById, translationsById)
            VerseShareFormatter.shareToWhatsApp(context, msg)
        },
        onCopyOutlineText = { item ->
            val plain = VerseShareFormatter.formatOutlinePlainText(item, booksById, translationsById)
            VerseShareFormatter.copyToClipboard(context, "Esboço Emet", plain)
            viewModel.showMessage("Esboço copiado em texto formatado!")
        },
        onCreateMiniOutlineFromEditor = { item ->
            scope.launch {
                val seed = viewModel.prepareMiniOutlineStudioSeed(item)
                if (seed != null) {
                    onSetMiniOutlineSeed(seed)
                } else {
                    viewModel.showMessage("Não foi possível resolver o versículo-base do esboço.")
                }
            }
        },
        onShareCollaborative = { item ->
            viewModel.openStudyExportSheet(
                scope = StudyExportScope.SINGLE_OUTLINE,
                singleOutline = item
            )
        },
        onAddDeliveryLog = viewModel::saveSermonDeliveryLog,
        onDeleteDeliveryLog = viewModel::deleteSermonDeliveryLog,
        luminaState = luminaState,
        onOpenLuminaConnect = viewModel::openLuminaConnectDialog,
        onSendOutlineToLumina = viewModel::sendOutlineToLumina,
        onProjectSlideToLumina = viewModel::projectSlideToLumina,
        onProjectReferenceToLumina = { ref ->
            viewModel.projectReferenceToLumina(ref, outlineDraft.defaultTranslationId)
        },
        onSendLuminaCommand = viewModel::sendLuminaCommand,
        onToggleLuminaRemoteBar = viewModel::toggleLuminaRemoteBar
    )
}

@Composable
private fun HomeRouteSlot(
    viewModel: EmetViewModel,
    readerState: ReaderUiState,
    needsUserName: Boolean,
    needsVerseOfDayPrompt: Boolean,
    onEditUserName: () -> Unit,
    onOpenVerseOfDaySetup: () -> Unit,
    onDismissWelcomeSetupBanner: () -> Unit,
    onQuickSearch: () -> Unit,
    onQuickWhatsAppImport: () -> Unit,
    onQuickAssistant: () -> Unit,
    onSetDailyVerseSeed: (EmetViewModel.DailyVerseStudioSeed) -> Unit
) {
    val scope = rememberCoroutineScope()
    val allOutlines by viewModel.allOutlines.collectAsStateWithLifecycle()
    val preachingSchedule by viewModel.preachingSchedule.collectAsStateWithLifecycle()
    val deviceCalendarState by viewModel.deviceCalendarState.collectAsStateWithLifecycle()
    val readingPlanDays by viewModel.readingPlanDays.collectAsStateWithLifecycle()
    val completedChapters by viewModel.completedChapters.collectAsStateWithLifecycle()
    val devotionalState by viewModel.devotionalState.collectAsStateWithLifecycle()
    val completedChaptersSet = remember(completedChapters) {
        completedChapters.map { it.bookId to it.chapter }.toSet()
    }
    val todayDevotional = devotionalState.todayEntry
    val nextPreachingEntry = remember(preachingSchedule) {
        val todayStart = DeviceCalendarBridge.startOfDayMillis(System.currentTimeMillis())
        preachingSchedule
            .filter { it.status == "SCHEDULED" && it.scheduledDateMillis >= todayStart }
            .minByOrNull { it.scheduledDateMillis }
    }
    val nextPreachingConflictsCount = remember(nextPreachingEntry, deviceCalendarState.events, preachingSchedule) {
        if (nextPreachingEntry == null) {
            0
        } else {
            DeviceCalendarBridge.findTimeConflicts(
                startMillis = nextPreachingEntry.scheduledDateMillis,
                durationMinutes = nextPreachingEntry.durationMinutes,
                deviceEvents = deviceCalendarState.events,
                localEntries = preachingSchedule,
                excludeScheduleId = nextPreachingEntry.id,
                excludeDeviceEventId = nextPreachingEntry.deviceCalendarEventId
            ).size
        }
    }

    HomeWelcomeScreen(
        readerState = readerState,
        userName = readerState.preferences.collaboratorName,
        outlines = allOutlines,
        activeReadingPlanId = readerState.preferences.activeReadingPlanId,
        readingPlanDays = readingPlanDays,
        completedChapters = completedChapters,
        completedChaptersSet = completedChaptersSet,
        devotionalEntry = todayDevotional,
        devotionalReadCount = devotionalState.readCount,
        devotionalEveningReadCount = devotionalState.eveningReadCount,
        nightVigilEnabled = devotionalState.nightVigilEnabled,
        isTodayDevotionalRead = todayDevotional?.let { devotionalState.isEntryRead(it) } == true,
        onOpenDevotional = { viewModel.openDevotionalReader() },
        onOpenDevotionalPeriod = { period -> viewModel.openDevotionalReader(period = period) },
        onToggleTodayDevotionalRead = { dateKey, period -> viewModel.toggleDevotionalRead(dateKey, period) },
        onEditUserName = onEditUserName,
        onContinueReading = { viewModel.selectTab(EmetNavTab.READER) },
        onJumpToPassage = { bId, ch, v ->
            viewModel.navigateToPassage(bId, ch, v)
            viewModel.selectTab(EmetNavTab.READER)
        },
        onOpenDailyVerseStudio = { dailyVerse, format ->
            scope.launch {
                onSetDailyVerseSeed(
                    viewModel.prepareDailyVerseStudioSeed(
                        dailyVerse = dailyVerse,
                        outputFormat = format
                    )
                )
            }
        },
        onInspectStrongCode = { code ->
            viewModel.inspectStrongCode(code, pushToTrail = false)
        },
        onOpenReadingPlanDay = viewModel::openReadingPlanDay,
        onToggleReadingPlanDay = { day -> viewModel.toggleReadingPlanDay(day) },
        onOpenReadingPlansInNotebook = { viewModel.selectTab(EmetNavTab.NOTEBOOK) },
        onCreateNewOutline = { viewModel.openOutlineEditor(null) },
        onEditOutline = { item -> viewModel.openOutlineEditor(item) },
        onOpenPulpit = { item -> viewModel.openPulpitMode(item) },
        onViewAllOutlines = { viewModel.selectTab(EmetNavTab.OUTLINES) },
        nextPreachingEntry = nextPreachingEntry,
        nextPreachingConflictsCount = nextPreachingConflictsCount,
        onOpenScheduleTab = viewModel::openScheduleHubFromHome,
        needsUserName = needsUserName,
        needsVerseOfDayPrompt = needsVerseOfDayPrompt,
        onOpenVerseOfDaySetup = onOpenVerseOfDaySetup,
        onDismissWelcomeSetupBanner = onDismissWelcomeSetupBanner,
        onQuickSearch = onQuickSearch,
        onQuickWhatsAppImport = onQuickWhatsAppImport,
        onQuickAssistant = onQuickAssistant,
        pinnedOutlineIds = readerState.preferences.pinnedOutlineIds
    )
}

@Composable
private fun DevotionalReaderOverlaySlot(
    viewModel: EmetViewModel,
    onSavePdf: (OutlineWithTopics) -> Unit,
    onSharePdf: (OutlineWithTopics) -> Unit
) {
    val context = LocalContext.current
    val devotionalState by viewModel.devotionalState.collectAsStateWithLifecycle()

    DevotionalReaderOverlay(
        state = devotionalState,
        onDismiss = viewModel::dismissDevotionalReader,
        onSelectPeriod = viewModel::selectDevotionalPeriod,
        onPreviousDay = { viewModel.navigateDevotionalDay(-1) },
        onNextDay = { viewModel.navigateDevotionalDay(1) },
        onJumpToToday = viewModel::jumpDevotionalToToday,
        onSelectEntry = viewModel::selectDevotionalEntry,
        onSetMonthFilter = viewModel::setDevotionalMonthFilter,
        onSetExplorerPeriodFilter = viewModel::setDevotionalExplorerPeriodFilter,
        onSearchQueryChange = viewModel::updateDevotionalSearchQuery,
        onToggleRead = viewModel::toggleDevotionalRead,
        onAcceptNightVigilSuggestion = viewModel::acceptNightVigilSuggestion,
        onDismissNightVigilSuggestion = viewModel::dismissNightVigilSuggestion,
        onAdjustFontSize = viewModel::adjustDevotionalFontSize,
        onOpenAnchorChapter = { bookId, chapter, verse ->
            viewModel.dismissDevotionalReader()
            viewModel.navigateToPassage(bookId, chapter, verse)
            viewModel.selectTab(EmetNavTab.READER)
        },
        onShareDevotionalText = { entry, resolvedVerseText, transShort ->
            val formatted = buildString {
                appendLine("Manhã e Noite (${entry.period.labelPt}) — C. H. Spurgeon (${entry.dateLabelPt})")
                appendLine(entry.titlePt)
                appendLine()
                appendLine("“$resolvedVerseText” — ${entry.scriptureRefPt} ($transShort)")
                appendLine()
                entry.paragraphsPt.forEach { p ->
                    appendLine(p)
                    appendLine()
                }
                append("Compartilhado pelo aplicativo Emet")
            }.trim()
            VerseShareFormatter.shareGeneric(context, formatted)
        },
        onGeneratePreviewOutline = viewModel::generateDevotionalPreviewOutline,
        onClearPreviewOutline = viewModel::clearDevotionalPreviewOutline,
        onSavePdfFromOutline = onSavePdf,
        onSharePdfFromOutline = onSharePdf,
        onOpenInPulpit = { entry, outline ->
            viewModel.openDevotionalInPulpit(entry, outline)
        },
        onOpenInDraftEditor = { entry, outline ->
            viewModel.openDevotionalInDraftEditor(entry, outline)
        },
        onSendToOutlinesTab = { entry, outline ->
            viewModel.sendDevotionalToOutlinesTab(entry, outline)
        },
        onResetDevotionalProgress = viewModel::resetDevotionalProgress
    )
}

@Composable
private fun ReaderRouteSlot(
    viewModel: EmetViewModel,
    readerState: ReaderUiState,
    booksById: Map<Int, BibleBook>,
    isReaderFullscreen: Boolean,
    onToggleReaderFullscreen: () -> Unit,
    onOpenHistorySheet: () -> Unit,
    onOpenAudioSettingsSheet: () -> Unit,
    onSetTheologicalSeed: (EmetViewModel.TheologicalStudioSeed) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allOutlines by viewModel.allOutlines.collectAsStateWithLifecycle()
    val selectedStudyVerse by viewModel.selectedStudyVerse.collectAsStateWithLifecycle()
    val selectedVerseVersions by viewModel.selectedVerseVersions.collectAsStateWithLifecycle()
    val selectedVerseCrossRefTexts by viewModel.selectedVerseCrossRefTexts.collectAsStateWithLifecycle()
    val strongSheet by viewModel.strongSheet.collectAsStateWithLifecycle()
    val isTranslatingStudy by viewModel.isTranslatingStudy.collectAsStateWithLifecycle()
    val historyNavState by viewModel.historyNavState.collectAsStateWithLifecycle()
    val completedChapters by viewModel.completedChapters.collectAsStateWithLifecycle()
    val allBookmarks by viewModel.allBookmarks.collectAsStateWithLifecycle()
    val allNotes by viewModel.allNotes.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val luminaState by viewModel.luminaState.collectAsStateWithLifecycle()
    val pendingVerseScroll by viewModel.pendingVerseScroll.collectAsStateWithLifecycle()

    val completedChaptersSet = remember(completedChapters) {
        completedChapters.map { it.bookId to it.chapter }.toSet()
    }
    val bookmarkedVerseKeys = remember(allBookmarks) {
        allBookmarks.map { it.verseKey }.toSet()
    }
    val currentChapterKey = "${readerState.preferences.bookId}:${readerState.preferences.chapter}:0"

    BibleReaderScreen(
        state = readerState,
        outlines = allOutlines,
        allNotes = allNotes,
        onOpenOutline = { outline ->
            viewModel.openOutlineEditor(outline)
            viewModel.selectTab(EmetNavTab.OUTLINES)
        },
        selectedStudyVerse = selectedStudyVerse,
        selectedVerseVersions = selectedVerseVersions,
        strongSheet = strongSheet,
        onSelectPassage = { bId, ch, v -> viewModel.navigateToPassage(bId, ch, v) },
        pendingVerseScroll = pendingVerseScroll,
        onConsumePendingVerseScroll = viewModel::consumePendingVerseScroll,
        onSelectReadingMode = viewModel::setReadingMode,
        onSelectPrimaryTranslation = viewModel::setPrimaryTranslation,
        onSelectTranslations = viewModel::setTranslations,
        onAdjustFontSize = viewModel::adjustFontSize,
        onSelectAppTheme = viewModel::setAppTheme,
        onNavigateAdjacentChapter = viewModel::navigateAdjacentChapter,
        onSelectStudyVerse = viewModel::selectVerseForStudy,
        onDismissStudyVerse = viewModel::dismissVerseStudy,
        onInspectWord = viewModel::inspectInterlinearWord,
        onInspectStrongCode = { code ->
            viewModel.inspectStrongCode(code, pushToTrail = strongSheet != null)
        },
        onDismissStrongSheet = viewModel::dismissStrongSheet,
        onSetHighlight = viewModel::setHighlight,
        onSaveNote = viewModel::saveVerseNote,
        onDeleteNote = viewModel::deleteVerseNote,
        onSendVerseToOutline = { outlineId, bId, ch, v, txt, sc ->
            viewModel.sendVerseToOutline(
                outlineId = outlineId,
                bookId = bId,
                chapter = ch,
                verse = v,
                verseText = txt,
                strongCode = sc,
                translationId = readerState.preferences.primaryTranslationId
            )
        },
        onSendComparisonToOutline = viewModel::sendVersionComparisonToOutline,
        onSendCommentaryToOutline = viewModel::sendCommentaryToOutline,
        onSendAllCommentariesToOutline = viewModel::sendAllCommentariesToOutline,
        onSendSynthesisToOutline = viewModel::sendTheologicalSynthesisToOutline,
        onSendStrongSenseToOutline = viewModel::sendStrongTheologicalSenseToOutline,
        onOpenImporter = { viewModel.selectTab(EmetNavTab.NOTEBOOK) },
        onOpenSearch = {
            viewModel.selectReferenceTab(ReferenceTab.VERSES, persist = false)
            viewModel.selectTab(EmetNavTab.LEXICON)
        },
        isTranslatingStudy = isTranslatingStudy,
        onShareVersesWhatsApp = { verses, transName ->
            val message = VerseShareFormatter.formatForWhatsApp(
                verses = verses,
                booksById = booksById,
                translationShortName = transName
            )
            VerseShareFormatter.shareToWhatsApp(context, message)
        },
        onCopyVerses = { verses, transName ->
            val plain = VerseShareFormatter.formatPlainText(
                verses = verses,
                booksById = booksById,
                translationShortName = transName
            )
            VerseShareFormatter.copyToClipboard(context, "Versículos Emet", plain)
            viewModel.showMessage("${verses.size} versículo(s) copiado(s)!")
        },
        onShareVersesGeneric = { verses, transName ->
            val plain = VerseShareFormatter.formatPlainText(
                verses = verses,
                booksById = booksById,
                translationShortName = transName
            )
            VerseShareFormatter.shareGeneric(context, plain)
        },
        onSendMultipleVersesToOutline = viewModel::sendMultipleVersesToOutline,
        historyNavState = historyNavState,
        isCurrentChapterRead = (readerState.preferences.bookId to readerState.preferences.chapter) in completedChaptersSet,
        completedChaptersSet = completedChaptersSet,
        isCurrentChapterBookmarked = currentChapterKey in bookmarkedVerseKeys,
        bookmarkedVerseKeys = bookmarkedVerseKeys,
        onHistoryBack = viewModel::navigateHistoryBack,
        onHistoryForward = viewModel::navigateHistoryForward,
        onOpenHistorySheet = onOpenHistorySheet,
        onOpenChapterComparator = {
            viewModel.openChapterComparator(
                readerState.preferences.bookId,
                readerState.preferences.chapter
            )
        },
        onToggleChapterRead = {
            viewModel.toggleChapterRead(
                readerState.preferences.bookId,
                readerState.preferences.chapter
            )
        },
        onToggleBookmark = viewModel::toggleBookmark,
        onRetryTranslateStudy = viewModel::retryTranslateCurrentVerseStudy,
        onFilterStrongByBook = viewModel::filterStrongOccurrencesByBook,
        onRetryTranslateStrong = viewModel::retryTranslateCurrentStrong,
        isFullscreenReading = isReaderFullscreen,
        onToggleFullscreenReading = onToggleReaderFullscreen,
        ttsState = ttsState,
        onToggleTts = {
            if (!ttsState.isOwnVoiceInstalled) {
                onOpenAudioSettingsSheet()
            } else {
                viewModel.toggleChapterTts()
            }
        },
        onPauseTts = viewModel::pauseChapterTts,
        onResumeTts = viewModel::resumeChapterTts,
        onNextTtsVerse = viewModel::nextTtsVerse,
        onPreviousTtsVerse = viewModel::previousTtsVerse,
        onCycleTtsRate = viewModel::cycleTtsSpeechRate,
        onStopTts = viewModel::stopAndCloseChapterTts,
        onOpenAudioSettings = onOpenAudioSettingsSheet,
        onResolveStrongImageInfo = viewModel::resolveStrongImageInfo,
        onLoadInterlinearForVerse = viewModel::loadInterlinearWordsForVerse,
        onUpdateVerseOfDayNotification = { enabled, h, m ->
            viewModel.setVerseOfDayNotification(enabled, h, m)
        },
        onSetInterlinearCompactMode = viewModel::setInterlinearCompactMode,
        onSetInterlinearGrammarColors = viewModel::setInterlinearGrammarColors,
        onSetInterlinearShowTranslit = viewModel::setInterlinearShowTranslit,
        onSetInterlinearShowMorphTags = viewModel::setInterlinearShowMorphTags,
        onSetFontSize = viewModel::setFontSize,
        onSelectFontStyle = viewModel::setReaderFontStyle,
        onSelectLineSpacing = viewModel::setReaderLineSpacing,
        onSelectTextAlignment = viewModel::setReaderTextAlignment,
        onSelectHorizontalMargin = viewModel::setReaderHorizontalMargin,
        onSelectLayoutStyle = viewModel::setReaderLayoutStyle,
        onSetShowVerseStudyChips = viewModel::setShowVerseStudyChips,
        onSetKeepReaderScreenOn = viewModel::setKeepReaderScreenOn,
        selectedVerseCrossRefTexts = selectedVerseCrossRefTexts,
        onToggleFavoriteStrong = viewModel::toggleFavoriteStrong,
        onNavigateStrongTrailTo = viewModel::navigateStrongTrailTo,
        onCompareStrong = { code ->
            viewModel.dismissStrongSheet()
            viewModel.openStrongComparison(codeA = code)
        },
        onCreateVideoFromStrong = { detail ->
            scope.launch {
                val seed = viewModel.prepareStrongStudioSeed(detail)
                if (seed != null) {
                    viewModel.dismissStrongSheet()
                    onSetTheologicalSeed(seed)
                } else {
                    viewModel.showMessage("Não foi possível carregar um versículo-base para o Estúdio.")
                }
            }
        },
        onResolveBaseVerseForStudio = { bId, ch, v ->
            viewModel.resolveSingleVerseForStudio(bId, ch, v)
        },
        onSaveImageStudioPrefs = viewModel::updateImageStudioPreferences,
        luminaState = luminaState,
        onOpenLuminaConnect = viewModel::openLuminaConnectDialog,
        onProjectVersesToLumina = { verses -> viewModel.projectVersesToLumina(verses) },
        onProjectReferenceToLumina = { ref ->
            viewModel.projectReferenceToLumina(ref, readerState.preferences.primaryTranslationId)
        },
        onSendLuminaCommand = viewModel::sendLuminaCommand,
        onToggleLuminaRemoteBar = viewModel::toggleLuminaRemoteBar,
        onShowMessage = viewModel::showMessage
    )
}

@Composable
private fun LexiconRouteSlot(
    viewModel: EmetViewModel,
    readerState: ReaderUiState,
    onSetTheologicalSeed: (EmetViewModel.TheologicalStudioSeed) -> Unit,
    onTriggerSaveOutlinePdf: (OutlineWithTopics) -> Unit = {},
    onTriggerShareOutlinePdf: (OutlineWithTopics) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val lexiconState by viewModel.lexiconState.collectAsStateWithLifecycle()
    val allStrongEntries by viewModel.allStrongEntries.collectAsStateWithLifecycle()
    val allOutlines by viewModel.allOutlines.collectAsStateWithLifecycle()
    val assistantMessages by viewModel.assistantMessages.collectAsStateWithLifecycle()
    val assistantBusy by viewModel.assistantBusy.collectAsStateWithLifecycle()
    val assistantContext by viewModel.assistantContext.collectAsStateWithLifecycle()
    val assistantSavedSessions by viewModel.assistantSavedSessions.collectAsStateWithLifecycle()
    val activeAssistantSessionId by viewModel.activeAssistantSessionId.collectAsStateWithLifecycle()
    val assistantModelStatus by viewModel.assistantModelStatus.collectAsStateWithLifecycle()
    val graniteModelState by viewModel.graniteModelState.collectAsStateWithLifecycle()
    val graniteIndexProgress by viewModel.graniteIndexProgress.collectAsStateWithLifecycle()

    val activeTransName = readerState.translations
        .firstOrNull { it.id == readerState.preferences.primaryTranslationId }
        ?.shortName ?: "King James Fiel"

    LexiconScreen(
        searchState = lexiconState,
        activeTranslationName = activeTransName,
        allEntriesFallback = allStrongEntries,
        books = readerState.books,
        favoriteStrongCodes = readerState.preferences.favoriteStrongCodes,
        recentStrongCodes = readerState.preferences.recentStrongCodes,
        recentSearchQueries = readerState.preferences.recentSearchQueries,
        onRecordRecentQuery = viewModel::recordRecentSearchQuery,
        onClearRecentQueries = viewModel::clearRecentSearchQueries,
        outlines = allOutlines,
        onSelectTab = viewModel::selectReferenceTab,
        onQueryChange = viewModel::updateLexiconQuery,
        onTestamentFilterChange = viewModel::updateVerseTestamentFilter,
        onDivisionFilterChange = viewModel::updateVerseDivisionFilter,
        onBookFilterChange = viewModel::updateVerseBookFilter,
        onToggleIgnorePunctuation = viewModel::toggleIgnorePunctuation,
        onLanguageFilterChange = viewModel::updateLexiconLanguageFilter,
        onToggleOnlyFavoriteStrongs = viewModel::toggleOnlyFavoriteStrongs,
        onPosFilterChange = viewModel::updateStrongPosFilter,
        onToggleOnlyTheologicalStrongs = viewModel::toggleOnlyTheologicalStrongs,
        onToggleOnlyDetailedStrongs = viewModel::toggleOnlyDetailedStrongs,
        onToggleDeduplicateStrongCodes = viewModel::toggleDeduplicateStrongCodes,
        onClearStrongFilters = viewModel::clearStrongFilters,
        onToggleFavoriteStrong = viewModel::toggleFavoriteStrong,
        onTheologicalCategoryChange = viewModel::updateTheologicalCategoryFilter,
        onSelectStrong = { code -> viewModel.inspectStrongCode(code, pushToTrail = false) },
        onJumpToVerse = { bookId, ch, v ->
            viewModel.navigateToPassage(bookId, ch, v)
            viewModel.selectTab(EmetNavTab.READER)
        },
        onSendVerseToOutline = { outlineId, verse ->
            viewModel.sendVerseToOutline(
                outlineId = outlineId,
                bookId = verse.bookId,
                chapter = verse.chapter,
                verse = verse.verse,
                verseText = verse.text,
                strongCode = null,
                translationId = readerState.preferences.primaryTranslationId
            )
        },
        onOpenStrongComparison = { viewModel.openStrongComparison() },
        onOpenStrongComparisonPair = { codeA, codeB ->
            viewModel.openStrongComparison(codeA = codeA, codeB = codeB)
        },
        onSendDictionaryEntryToOutline = { outlineId, entry ->
            viewModel.sendTheologicalDictionaryEntryToOutline(outlineId, entry)
        },
        onCreateVideoFromDictionaryEntry = { entry ->
            scope.launch {
                val seed = viewModel.prepareTheologicalDictionaryStudioSeed(entry)
                if (seed != null) {
                    onSetTheologicalSeed(seed)
                } else {
                    viewModel.showMessage("Não foi possível preparar o roteiro de vídeo para este verbete.")
                }
            }
        },
        assistantMessages = assistantMessages,
        assistantBusy = assistantBusy,
        assistantContext = assistantContext,
        assistantSavedSessions = assistantSavedSessions,
        activeAssistantSessionId = activeAssistantSessionId,
        assistantModelStatus = assistantModelStatus,
        graniteModelState = graniteModelState,
        graniteIndexProgress = graniteIndexProgress,
        onDownloadGraniteModel = { allowMetered -> viewModel.downloadGraniteNeuralModel(allowMetered) },
        onPauseGraniteDownload = viewModel::pauseGraniteDownload,
        onDismissGraniteMeteredWarning = viewModel::dismissGraniteMeteredWarning,
        onDiscardGranitePartialDownload = viewModel::discardGranitePartialDownload,
        onUninstallGraniteModel = viewModel::uninstallGraniteNeuralModel,
        onAskAssistant = viewModel::askOfflineAssistant,
        onClearAssistant = viewModel::startNewAssistantConversation,
        onSelectAssistantSession = viewModel::openSavedAssistantSession,
        onDeleteAssistantSession = viewModel::deleteSavedAssistantSession,
        onClearAllAssistantHistory = viewModel::clearAllAssistantHistory,
        onClearAssistantContext = viewModel::clearAssistantContext,
        onConvertAssistantToOutline = viewModel::convertAssistantAnswerToOutline,
        onBuildAssistantNoteDraft = viewModel::buildAssistantNoteDraft,
        onSaveAssistantAsNote = viewModel::saveAssistantAnswerAsNote,
        onSaveAssistantPdf = { q, ans ->
            onTriggerSaveOutlinePdf(viewModel.buildPrintableOutlineFromAssistant(q, ans))
        },
        onShareAssistantPdf = { q, ans ->
            onTriggerShareOutlinePdf(viewModel.buildPrintableOutlineFromAssistant(q, ans))
        },
        onCompareVerseFromAssistant = { bookId, chapter ->
            viewModel.openChapterComparator(bookId, chapter)
        },
        onAssistantCopied = { msg -> viewModel.showMessage(msg) }
    )
}

@Composable
private fun OutlinesRouteSlot(
    viewModel: EmetViewModel,
    readerState: ReaderUiState,
    booksById: Map<Int, BibleBook>,
    translationsById: Map<String, BibleTranslation>,
    onTriggerSaveOutlinePdf: (OutlineWithTopics) -> Unit,
    onTriggerShareOutlinePdf: (OutlineWithTopics) -> Unit,
    onTriggerSaveSeriesPdf: (SermonSeries, List<OutlineWithTopics>) -> Unit,
    onTriggerShareSeriesPdf: (SermonSeries, List<OutlineWithTopics>) -> Unit,
    onTriggerSaveAiExamplePdf: () -> Unit,
    onTriggerShareAiExamplePdf: () -> Unit,
    onLaunchStudyFilePicker: () -> Unit,
    onSetMiniOutlineSeed: (EmetViewModel.MiniOutlineStudioSeed) -> Unit,
    openSmartImporterImmediately: Boolean = false,
    onConsumeOpenSmartImporter: () -> Unit = {},
    incomingSharedTextTitle: String? = null,
    incomingSharedTextBody: String? = null,
    incomingSharedTextNonce: Int = 0,
    onConsumeIncomingSharedText: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allOutlines by viewModel.allOutlines.collectAsStateWithLifecycle()
    val allSeries by viewModel.allSeries.collectAsStateWithLifecycle()
    val preachingSchedule by viewModel.preachingSchedule.collectAsStateWithLifecycle()
    val activeHubTab by viewModel.activeOutlinesHubTab.collectAsStateWithLifecycle()
    val deviceCalendarState by viewModel.deviceCalendarState.collectAsStateWithLifecycle()
    val luminaState by viewModel.luminaState.collectAsStateWithLifecycle()
    val smartPreview by viewModel.smartImporterPreview.collectAsStateWithLifecycle()
    val smartBusy by viewModel.smartImporterBusy.collectAsStateWithLifecycle()
    val smartStatus by viewModel.smartImporterStatus.collectAsStateWithLifecycle()
    val smartError by viewModel.smartImporterError.collectAsStateWithLifecycle()
    var showSmartImporter by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(openSmartImporterImmediately, incomingSharedTextNonce) {
        if (openSmartImporterImmediately || !incomingSharedTextBody.isNullOrBlank()) {
            showSmartImporter = true
            if (openSmartImporterImmediately) {
                onConsumeOpenSmartImporter()
            }
        }
    }

    if (showSmartImporter) {
        com.example.ui.screens.SmartOutlineImporterSheet(
            preview = smartPreview,
            isProcessing = smartBusy,
            statusText = smartStatus,
            errorMessage = smartError,
            onPreviewChange = viewModel::updateSmartImporterPreview,
            onClearError = viewModel::clearSmartImporterError,
            onDismiss = {
                showSmartImporter = false
                viewModel.clearSmartImporterState()
                onConsumeIncomingSharedText()
            },
            onProcessDocumentUri = viewModel::startSmartImportFromUri,
            onProcessPastedText = viewModel::startSmartImportFromPaste,
            onConfirmImport = { preview ->
                showSmartImporter = false
                viewModel.importStructuredOutline(preview)
                onConsumeIncomingSharedText()
            },
            initialSharedTextTitle = incomingSharedTextTitle,
            initialSharedTextBody = incomingSharedTextBody,
            initialSharedTextNonce = incomingSharedTextNonce,
            onConsumeInitialSharedText = onConsumeIncomingSharedText
        )
    }

    OutlinesListScreen(
        outlines = allOutlines,
        pinnedOutlineIds = readerState.preferences.pinnedOutlineIds,
        onTogglePinOutline = viewModel::togglePinnedOutline,
        translations = readerState.translations,
        seriesList = allSeries,
        scheduleEntries = preachingSchedule,
        activeHubTab = activeHubTab,
        deviceCalendarState = deviceCalendarState,
        onSelectHubTab = viewModel::selectOutlinesHubTab,
        onRefreshDeviceCalendar = viewModel::refreshDeviceCalendar,
        onSelectDeviceCalendarAccount = viewModel::selectDeviceCalendarAccount,
        onToggleShowExternalEvents = viewModel::setShowExternalEventsInAgenda,
        onSaveSeries = { id, title, subtitle, desc, basePassage, status, accentTone ->
            viewModel.saveSermonSeries(id, title, subtitle, desc, basePassage, status, accentTone)
        },
        onDeleteSeries = viewModel::deleteSermonSeries,
        onAssignOutlineToSeries = viewModel::assignOutlineToSeries,
        onSendSeriesOutlineToOutlines = viewModel::sendSeriesOutlineToOutlines,
        onMoveOutlineInSeries = viewModel::moveOutlineInSeries,
        onCreateOutlineInSeries = viewModel::openNewOutlineInSeries,
        onCreateOutlineForSchedule = viewModel::openNewOutlineForSchedule,
        onSaveScheduleEntry = { entry, sync, calId ->
            viewModel.savePreachingScheduleEntry(entry, sync, calId)
        },
        onDeleteScheduleEntry = { entry -> viewModel.deletePreachingScheduleEntry(entry, true) },
        onCompleteScheduleEntry = viewModel::completePreachingScheduleEntry,
        onReopenScheduleEntry = viewModel::reopenPreachingScheduleEntry,
        onSaveSeriesPdf = onTriggerSaveSeriesPdf,
        onShareSeriesPdf = onTriggerShareSeriesPdf,
        onCreateNew = { viewModel.openOutlineEditor(null) },
        onCreateCampaign = { build: CampaignBuildResult ->
            viewModel.openNewCampaignOutline(
                title = build.title,
                subtitle = build.subtitle,
                baseReference = build.baseReference,
                introductionRich = build.introductionRich,
                conclusionRich = build.conclusionRich,
                useAsRoster = build.useAsRoster,
                slots = build.slots
            )
        },
        onSaveAiExamplePdf = onTriggerSaveAiExamplePdf,
        onShareAiExamplePdf = onTriggerShareAiExamplePdf,
        onEditOutline = { item -> viewModel.openOutlineEditor(item) },
        onOpenPulpit = { item -> viewModel.openPulpitMode(item) },
        onDuplicateOutline = viewModel::duplicateOutline,
        onSavePdf = onTriggerSaveOutlinePdf,
        onSharePdf = onTriggerShareOutlinePdf,
        onShareWhatsAppText = { item ->
            val msg = VerseShareFormatter.formatOutlineForWhatsApp(item, booksById, translationsById)
            VerseShareFormatter.shareToWhatsApp(context, msg)
        },
        onCopyOutlineText = { item ->
            val plain = VerseShareFormatter.formatOutlinePlainText(item, booksById, translationsById)
            VerseShareFormatter.copyToClipboard(context, "Esboço Emet", plain)
            viewModel.showMessage("Esboço copiado em texto formatado!")
        },
        onShareCollaborativeOutline = { item ->
            viewModel.openStudyExportSheet(
                scope = StudyExportScope.SINGLE_OUTLINE,
                singleOutline = item
            )
        },
        onExportAllStudies = {
            viewModel.openStudyExportSheet(scope = StudyExportScope.ALL_STUDIES)
        },
        onImportStudyFile = onLaunchStudyFilePicker,
        onOpenSmartImporter = { showSmartImporter = true },
        onCreateMiniOutlineImage = {
            scope.launch {
                val seed = viewModel.prepareMiniOutlineStudioSeed(null)
                if (seed != null) {
                    onSetMiniOutlineSeed(seed)
                } else {
                    viewModel.showMessage("Selecione ou importe uma Bíblia para escolher o versículo-base.")
                }
            }
        },
        onCreateImageFromOutline = { item ->
            scope.launch {
                val seed = viewModel.prepareMiniOutlineStudioSeed(item)
                if (seed != null) {
                    onSetMiniOutlineSeed(seed)
                } else {
                    viewModel.showMessage("Não foi possível resolver o versículo-base do esboço.")
                }
            }
        },
        onDeleteOutline = viewModel::deleteOutline,
        onAddDeliveryLog = viewModel::saveSermonDeliveryLog,
        onDeleteDeliveryLog = viewModel::deleteSermonDeliveryLog,
        luminaState = luminaState,
        onOpenLuminaConnect = viewModel::openLuminaConnectDialog,
        onSendOutlineToLumina = viewModel::sendOutlineToLumina,
        onSendLuminaCommand = viewModel::sendLuminaCommand,
        onToggleLuminaRemoteBar = viewModel::toggleLuminaRemoteBar
    )
}

@Composable
private fun NotebookRouteSlot(
    viewModel: EmetViewModel,
    readerState: ReaderUiState,
    currentTheme: EmetAppTheme,
    onLaunchFileImport: () -> Unit,
    onSaveNotebookPdf: (NotebookExportScope) -> Unit,
    onShareNotebookPdf: (NotebookExportScope) -> Unit,
    onExportFullVaultBackup: () -> Unit,
    onImportCollaborativeStudy: () -> Unit,
    onOpenAudioSettings: () -> Unit
) {
    val databaseStats by viewModel.databaseStats.collectAsStateWithLifecycle()
    val commentarySources by viewModel.commentarySources.collectAsStateWithLifecycle()
    val completedStudyItemIds by viewModel.completedStudyItemIds.collectAsStateWithLifecycle()
    val allNotes by viewModel.allNotes.collectAsStateWithLifecycle()
    val allHighlights by viewModel.allHighlights.collectAsStateWithLifecycle()
    val allOutlines by viewModel.allOutlines.collectAsStateWithLifecycle()
    val isImporting by viewModel.isImporting.collectAsStateWithLifecycle()
    val importProgressText by viewModel.importProgressText.collectAsStateWithLifecycle()
    val lastImportOutcome by viewModel.lastImportOutcome.collectAsStateWithLifecycle()
    val libraryDownloadState by viewModel.libraryDownloadState.collectAsStateWithLifecycle()
    val readingPlanDays by viewModel.readingPlanDays.collectAsStateWithLifecycle()
    val completedChapters by viewModel.completedChapters.collectAsStateWithLifecycle()
    val allBookmarks by viewModel.allBookmarks.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val voiceDownloadState by viewModel.voiceDownloadState.collectAsStateWithLifecycle()
    val luminaState by viewModel.luminaState.collectAsStateWithLifecycle()
    val allSeries by viewModel.allSeries.collectAsStateWithLifecycle()
    val preachingSchedule by viewModel.preachingSchedule.collectAsStateWithLifecycle()
    val passageHistory by viewModel.passageHistory.collectAsStateWithLifecycle()
    val devotionalState by viewModel.devotionalState.collectAsStateWithLifecycle()

    val resetCounts = remember(
        completedChapters.size,
        readingPlanDays,
        devotionalState.totalReadCount,
        passageHistory.size,
        allNotes.size,
        allHighlights.size,
        allBookmarks.size,
        allOutlines.size,
        allSeries.size,
        preachingSchedule.size
    ) {
        StudyResetSummaryCounts(
            completedChaptersCount = completedChapters.size,
            completedPlanDaysCount = readingPlanDays.count { it.isCompleted },
            devotionalReadCount = devotionalState.totalReadCount,
            historyCount = passageHistory.size,
            notesCount = allNotes.size,
            highlightsCount = allHighlights.size,
            bookmarksCount = allBookmarks.size,
            outlinesCount = allOutlines.size,
            seriesCount = allSeries.size,
            scheduleCount = preachingSchedule.size
        )
    }

    NotebookAndBasesScreen(
        stats = databaseStats,
        translations = readerState.translations,
        installedCommentarySources = commentarySources,
        completedStudyItemIds = completedStudyItemIds,
        notes = allNotes,
        highlights = allHighlights,
        outlinesCount = allOutlines.size,
        books = readerState.books,
        currentTheme = currentTheme,
        isImporting = isImporting,
        importProgressText = importProgressText,
        lastImportOutcome = lastImportOutcome,
        libraryDownloadState = libraryDownloadState,
        onSelectAppTheme = viewModel::setAppTheme,
        onDownloadCatalogItem = viewModel::downloadCatalogItem,
        onDownloadAllStudiesPack = viewModel::downloadAllStudiesPack,
        onLaunchFileImport = onLaunchFileImport,
        onActivateTranslation = { translationId ->
            viewModel.setPrimaryTranslation(translationId)
            viewModel.selectTab(EmetNavTab.READER)
        },
        onSaveNotebookPdf = onSaveNotebookPdf,
        onShareNotebookPdf = onShareNotebookPdf,
        onExportFullVaultBackup = onExportFullVaultBackup,
        onExportCollaborativeStudies = {
            viewModel.openStudyExportSheet(scope = StudyExportScope.ALL_STUDIES)
        },
        onImportCollaborativeStudy = onImportCollaborativeStudy,
        onJumpToPassage = { bookId, ch, v ->
            viewModel.navigateToPassage(bookId, ch, v)
            viewModel.selectTab(EmetNavTab.READER)
        },
        onOpenStrong = { code ->
            viewModel.inspectStrongCode(code)
            viewModel.selectTab(EmetNavTab.READER)
        },
        onDeleteNote = viewModel::deleteVerseNote,
        onSaveNote = viewModel::saveVerseNote,
        activeReadingPlanId = readerState.preferences.activeReadingPlanId,
        readingPlanDays = readingPlanDays,
        readingPlanStartEpochDays = readerState.preferences.readingPlanStartEpochDays,
        completedChapters = completedChapters,
        bookmarks = allBookmarks,
        onSelectReadingPlan = viewModel::selectActiveReadingPlan,
        onOpenReadingPlanDay = viewModel::openReadingPlanDay,
        onToggleReadingPlanDay = { day, _ -> viewModel.toggleReadingPlanDay(day) },
        onToggleChapterRead = viewModel::toggleChapterRead,
        onRescheduleReadingPlan = viewModel::rescheduleReadingPlanDates,
        onResetReadingPlan = viewModel::resetReadingPlan,
        onDeleteBookmark = viewModel::deleteBookmark,
        onUpdateBookmarkFolderAndTags = viewModel::updateBookmarkFolderAndTags,
        dailyReminderEnabled = readerState.preferences.dailyReminderEnabled,
        dailyReminderHour = readerState.preferences.dailyReminderHour,
        dailyReminderMinute = readerState.preferences.dailyReminderMinute,
        onUpdateDailyReminder = viewModel::setDailyReadingReminder,
        verseOfDayNotifEnabled = readerState.preferences.verseOfDayNotificationEnabled,
        verseOfDayNotifHour = readerState.preferences.verseOfDayNotificationHour,
        verseOfDayNotifMinute = readerState.preferences.verseOfDayNotificationMinute,
        onUpdateVerseOfDayNotification = { enabled, h, m ->
            viewModel.setVerseOfDayNotification(enabled, h, m)
        },
        ttsActiveEngineLabel = ttsState.activeEngineLabel,
        hasOwnVoiceDownloaded = voiceDownloadState.installedProfileIds.isNotEmpty(),
        isUsingOwnVoice = ttsState.isOwnVoiceInstalled,
        onOpenAudioSettings = onOpenAudioSettings,
        luminaState = luminaState,
        onOpenLuminaConnect = viewModel::openLuminaConnectDialog,
        lastFullBackupEpochMs = readerState.preferences.lastFullBackupEpochMs,
        lastFullBackupItemCount = readerState.preferences.lastFullBackupItemCount,
        backupReminderDismissedAtMs = readerState.preferences.backupReminderDismissedAtMs,
        onDismissBackupReminder = viewModel::dismissBackupReminder,
        resetCounts = resetCounts,
        onExecuteStudyReset = viewModel::executeStudyReset,
        onShowMessage = viewModel::showMessage
    )
}

@Composable
private fun AudioSettingsOverlay(
    viewModel: EmetViewModel,
    onDismiss: () -> Unit
) {
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val voiceDownloadState by viewModel.voiceDownloadState.collectAsStateWithLifecycle()
    AudioSettingsBottomSheet(
        ttsState = ttsState,
        voiceDownloadState = voiceDownloadState,
        onDismiss = onDismiss,
        onSelectOwnVoice = viewModel::selectOwnVoiceProfile,
        onDownloadOwnVoice = viewModel::downloadOwnVoiceProfile,
        onDeleteOwnVoice = viewModel::deleteOwnVoiceProfile,
        onSetPitch = viewModel::setTtsPitch,
        onSetSpeechRate = viewModel::setTtsSpeechRate,
        onSetAnnounceVerseNumbers = viewModel::setTtsAnnounceVerseNumbers,
        onSetVersePauseMs = viewModel::setTtsVersePauseMs,
        onSetAutoAdvanceChapter = viewModel::setTtsAutoAdvanceChapter,
        onSetSleepTimer = viewModel::setTtsSleepTimer,
        onPreviewVoice = viewModel::previewTtsVoice
    )
}

@Composable
private fun StrongComparisonOverlay(
    viewModel: EmetViewModel,
    readerState: ReaderUiState
) {
    val strongComparisonState by viewModel.strongComparisonState.collectAsStateWithLifecycle()
    val allOutlines by viewModel.allOutlines.collectAsStateWithLifecycle()
    StrongComparisonSheet(
        state = strongComparisonState,
        outlines = allOutlines,
        onSelectPair = { codeA, codeB ->
            viewModel.openStrongComparison(codeA = codeA, codeB = codeB)
        },
        onChangeTermA = viewModel::setComparisonTermA,
        onChangeTermB = viewModel::setComparisonTermB,
        onSwapTerms = viewModel::swapComparisonTerms,
        onSearchStrong = viewModel::searchStrongsForComparison,
        onInspectStrong = { code ->
            viewModel.inspectStrongCode(code, pushToTrail = false)
        },
        onJumpToVerse = { bId, ch, v ->
            viewModel.closeStrongComparison()
            viewModel.navigateToPassage(bId, ch, v)
            viewModel.selectTab(EmetNavTab.READER)
        },
        onSendComparisonToOutline = viewModel::sendStrongComparisonToOutline,
        onSendCooccurrenceVerseToOutline = { outlineId, hit ->
            val codes = listOfNotNull(
                strongComparisonState.termA?.code,
                strongComparisonState.termB?.code
            ).joinToString(", ")
            val annotatedText = buildString {
                append(hit.verseText.ifBlank { hit.referenceLabel })
                append("\n[Coocorrência: ")
                append(strongComparisonState.termA?.code.orEmpty())
                if (hit.originalTextA.isNotBlank()) append(" ${hit.originalTextA}")
                append(" + ")
                append(strongComparisonState.termB?.code.orEmpty())
                if (hit.originalTextB.isNotBlank()) append(" ${hit.originalTextB}")
                append("]")
            }
            viewModel.sendVerseToOutline(
                outlineId = outlineId,
                bookId = hit.bookId,
                chapter = hit.chapter,
                verse = hit.verse,
                verseText = annotatedText,
                strongCode = codes.takeIf { it.isNotBlank() },
                translationId = readerState.preferences.primaryTranslationId
            )
        },
        onDismiss = viewModel::closeStrongComparison
    )
}

@Composable
private fun HistoryAndBookmarksOverlay(
    viewModel: EmetViewModel,
    readerState: ReaderUiState,
    booksById: Map<Int, BibleBook>,
    translationsById: Map<String, BibleTranslation>,
    onDismiss: () -> Unit
) {
    val passageHistory by viewModel.passageHistory.collectAsStateWithLifecycle()
    val allBookmarks by viewModel.allBookmarks.collectAsStateWithLifecycle()
    val bookmarkedVerseKeys = remember(allBookmarks) { allBookmarks.map { it.verseKey }.toSet() }
    val currentChapterKey = "${readerState.preferences.bookId}:${readerState.preferences.chapter}:0"
    val currentBookName = booksById[readerState.preferences.bookId]?.name ?: "Capítulo"

    HistoryAndBookmarksSheet(
        history = passageHistory,
        bookmarks = allBookmarks,
        booksById = booksById,
        translationsById = translationsById,
        currentBookId = readerState.preferences.bookId,
        currentChapter = readerState.preferences.chapter,
        isCurrentChapterBookmarked = currentChapterKey in bookmarkedVerseKeys,
        onToggleCurrentChapterBookmark = {
            viewModel.toggleBookmark(
                bookId = readerState.preferences.bookId,
                chapter = readerState.preferences.chapter,
                verse = 0,
                label = "$currentBookName ${readerState.preferences.chapter}"
            )
        },
        onJumpToPassage = { bId, ch, v ->
            viewModel.navigateToPassage(bId, ch, v)
            viewModel.selectTab(EmetNavTab.READER)
        },
        onClearHistory = viewModel::clearPassageHistory,
        onDeleteBookmark = viewModel::deleteBookmark,
        onDismiss = onDismiss
    )
}

@Composable
private fun ChapterComparatorOverlay(
    viewModel: EmetViewModel,
    readerState: ReaderUiState,
    booksById: Map<Int, BibleBook>
) {
    val context = LocalContext.current
    val comparatorState by viewModel.comparatorState.collectAsStateWithLifecycle()
    val allOutlines by viewModel.allOutlines.collectAsStateWithLifecycle()

    ChapterComparatorModal(
        state = comparatorState,
        translations = readerState.translations,
        booksById = booksById,
        outlines = allOutlines,
        onToggleTranslation = viewModel::toggleComparatorTranslation,
        onApplyPreset = viewModel::applyComparatorPreset,
        onToggleHighlightDiffs = viewModel::toggleComparatorDiffHighlight,
        onShareVerseWhatsApp = { verse, transName ->
            val msg = VerseShareFormatter.formatForWhatsApp(
                verses = listOf(verse),
                booksById = booksById,
                translationShortName = transName
            )
            VerseShareFormatter.shareToWhatsApp(context, msg)
        },
        onCopyVerse = { verse, transName ->
            val plain = VerseShareFormatter.formatPlainText(
                verses = listOf(verse),
                booksById = booksById,
                translationShortName = transName
            )
            VerseShareFormatter.copyToClipboard(context, "Versículo Emet", plain)
            viewModel.showMessage("Versículo copiado!")
        },
        onSendComparisonToOutline = viewModel::sendVersionComparisonToOutline,
        onDismiss = viewModel::closeChapterComparator
    )
}

@Composable
private fun GlobalStrongSheetOverlay(
    viewModel: EmetViewModel,
    readerState: ReaderUiState,
    booksById: Map<Int, BibleBook>,
    onSetTheologicalSeed: (EmetViewModel.TheologicalStudioSeed) -> Unit
) {
    val scope = rememberCoroutineScope()
    val strongSheet by viewModel.strongSheet.collectAsStateWithLifecycle()
    val allOutlines by viewModel.allOutlines.collectAsStateWithLifecycle()

    strongSheet?.let { detail ->
        StrongExegesisSheet(
            detail = detail,
            booksById = booksById,
            outlines = allOutlines,
            onJumpToOccurrence = { bId, ch, v ->
                viewModel.dismissStrongSheet()
                viewModel.closePulpitMode()
                viewModel.navigateToPassage(bId, ch, v)
                viewModel.selectTab(EmetNavTab.READER)
            },
            onSendTermToOutline = { outlineId ->
                val entry = detail.entry
                val summary = "**${entry?.lemma ?: detail.code}** (`${detail.code}`) — ${entry?.shortDef.orEmpty()}"
                viewModel.sendVerseToOutline(
                    outlineId = outlineId,
                    bookId = readerState.preferences.bookId,
                    chapter = readerState.preferences.chapter,
                    verse = 1,
                    verseText = summary,
                    strongCode = detail.code,
                    translationId = readerState.preferences.primaryTranslationId
                )
                viewModel.dismissStrongSheet()
            },
            onSendTheologicalSenseToOutline = { outlineId, sense ->
                val entry = detail.entry
                val word = detail.clickedWord
                viewModel.sendStrongTheologicalSenseToOutline(
                    outlineId = outlineId,
                    strongCode = detail.code,
                    lemma = entry?.lemma ?: word?.lemma ?: word?.originalText ?: detail.code,
                    transliteration = entry?.transliteration ?: word?.transliteration.orEmpty(),
                    sense = sense,
                    bookId = word?.bookId ?: readerState.preferences.bookId,
                    chapter = word?.chapter ?: readerState.preferences.chapter,
                    verse = word?.verse ?: 1
                )
            },
            onSelectStrongCode = { code -> viewModel.inspectStrongCode(code, pushToTrail = true) },
            onFilterByBook = viewModel::filterStrongOccurrencesByBook,
            onRetryTranslate = viewModel::retryTranslateCurrentStrong,
            isFavorite = EmetRepository.canonicalStrongCode(detail.code) in readerState.preferences.favoriteStrongCodes,
            onToggleFavorite = { viewModel.toggleFavoriteStrong(detail.code) },
            onNavigateTrailTo = viewModel::navigateStrongTrailTo,
            onCompareStrong = { code ->
                viewModel.dismissStrongSheet()
                viewModel.openStrongComparison(codeA = code)
            },
            onCreateVideoFromStrong = {
                scope.launch {
                    val seed = viewModel.prepareStrongStudioSeed(detail)
                    if (seed != null) {
                        viewModel.dismissStrongSheet()
                        onSetTheologicalSeed(seed)
                    } else {
                        viewModel.showMessage("Não foi possível carregar um versículo-base para o Estúdio.")
                    }
                }
            },
            onShowMessage = viewModel::showMessage,
            onDismiss = viewModel::dismissStrongSheet
        )
    }
}

@Composable
private fun StudyPackageOverlays(
    viewModel: EmetViewModel,
    collaboratorName: String,
    onShareStudyPackage: (CollaborativeStudyPackage, Boolean) -> Unit,
    onSaveStudyPackage: (CollaborativeStudyPackage) -> Unit
) {
    val studyExportRequest by viewModel.studyExportRequest.collectAsStateWithLifecycle()
    val pendingStudyImport by viewModel.pendingStudyImport.collectAsStateWithLifecycle()
    val isProcessingStudyPackage by viewModel.isProcessingStudyPackage.collectAsStateWithLifecycle()
    val allOutlines by viewModel.allOutlines.collectAsStateWithLifecycle()
    val allNotes by viewModel.allNotes.collectAsStateWithLifecycle()
    val allHighlights by viewModel.allHighlights.collectAsStateWithLifecycle()

    studyExportRequest?.let { req ->
        StudyExportSheet(
            request = req,
            defaultAuthorName = collaboratorName,
            allOutlines = allOutlines,
            allNotes = allNotes,
            allHighlights = allHighlights,
            isProcessing = isProcessingStudyPackage,
            onShareWhatsApp = { scope, single, includeRel, title, author, revNote ->
                val pkg = viewModel.buildCollaborativeStudyPackage(
                    scope = scope,
                    singleOutline = single,
                    includeRelatedNotesForSingle = includeRel,
                    packageTitle = title,
                    authorName = author,
                    revisionNote = revNote
                )
                onShareStudyPackage(pkg, true)
            },
            onShareFile = { scope, single, includeRel, title, author, revNote ->
                val pkg = viewModel.buildCollaborativeStudyPackage(
                    scope = scope,
                    singleOutline = single,
                    includeRelatedNotesForSingle = includeRel,
                    packageTitle = title,
                    authorName = author,
                    revisionNote = revNote
                )
                onShareStudyPackage(pkg, false)
            },
            onSaveFile = { scope, single, includeRel, title, author, revNote ->
                val pkg = viewModel.buildCollaborativeStudyPackage(
                    scope = scope,
                    singleOutline = single,
                    includeRelatedNotesForSingle = includeRel,
                    packageTitle = title,
                    authorName = author,
                    revisionNote = revNote
                )
                onSaveStudyPackage(pkg)
            },
            onDismiss = viewModel::dismissStudyExportSheet
        )
    }

    pendingStudyImport?.let { preview ->
        StudyImportPreviewSheet(
            preview = preview,
            isProcessing = isProcessingStudyPackage,
            onConfirmImport = viewModel::confirmStudyPackageImport,
            onDismiss = viewModel::dismissPendingStudyImport
        )
    }
}

@Composable
private fun WelcomeUserNameDialog(
    initialName: String,
    isInitialPrompt: Boolean,
    onConfirmName: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember(initialName) { mutableStateOf(initialName) }
    val cleanInput = nameInput.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.testTag("welcome_user_name_dialog"),
        icon = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.size(48.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_emet_icon_1796345792120),
                    contentDescription = stringResource(R.string.cd_app_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        },
        title = {
            Text(
                text = if (isInitialPrompt) "Como podemos chamar você?" else "Seu nome no Emet",
                style = MaterialTheme.typography.titleLarge,
                fontFamily = EditorialSerifFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isInitialPrompt) {
                        "Informe seu nome para personalizar sua recepção no Início e preencher automaticamente a autoria dos seus esboços e PDFs."
                    } else {
                        "Atualize como você prefere ser saudado no Início e identificado nos seus estudos e PDFs."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { raw ->
                        if (raw.length <= 48) nameInput = raw
                    },
                    label = { Text("Seu nome") },
                    placeholder = { Text("Ex.: João, Pr. Marcos, Maria...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (cleanInput.isNotEmpty()) {
                                onConfirmName(cleanInput)
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("welcome_user_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmName(cleanInput) },
                enabled = cleanInput.isNotEmpty(),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("welcome_user_name_confirm_button")
            ) {
                Text(if (isInitialPrompt) "Salvar nome" else "Atualizar")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("welcome_user_name_skip_button")
            ) {
                Text(if (isInitialPrompt) "Agora não" else "Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerseOfDayFirstLaunchDialog(
    initialHour: Int,
    initialMinute: Int,
    onConfirmEnable: (Int, Int) -> Unit,
    onPermissionDenied: (Int, Int) -> Unit,
    onDismissDecline: (Int, Int) -> Unit
) {
    val context = LocalContext.current
    var selectedHour by remember { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
    var selectedMinute by remember { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onConfirmEnable(selectedHour, selectedMinute)
        } else {
            onPermissionDenied(selectedHour, selectedMinute)
        }
    }

    AlertDialog(
        onDismissRequest = { onDismissDecline(selectedHour, selectedMinute) },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.testTag("verse_of_day_optin_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Receber o Versículo do Dia?",
                style = MaterialTheme.typography.titleLarge,
                fontFamily = EditorialSerifFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Deseja receber uma notificação diária com o Versículo do Dia e o significado da palavra no original (Hebraico/Grego)?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Escolha o horário preferido:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            7 to 0,
                            8 to 0,
                            12 to 0,
                            20 to 0
                        ).forEach { (h, m) ->
                            val label = String.format(Locale.ROOT, "%02d:%02d", h, m)
                            val selected = selectedHour == h && selectedMinute == m
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedHour = h
                                    selectedMinute = m
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("votd_optin_preset_${h}_$m")
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "Você pode ativar, desativar ou alterar o horário a qualquer momento em Caderno › Biblioteca & Ajustes › Configurações & Tema.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !DailyReadingReminderScheduler.hasNotificationPermission(context)
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onConfirmEnable(selectedHour, selectedMinute)
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("votd_optin_confirm_button")
            ) {
                Text("Sim, receber")
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onDismissDecline(selectedHour, selectedMinute) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("votd_optin_dismiss_button")
            ) {
                Text("Agora não")
            }
        }
    )
}

@Composable
private fun PdfStyleChooserDialog(
    isShareAction: Boolean,
    lastUsedStyle: OutlinePdfStyle,
    onDismiss: () -> Unit,
    onSelectStyle: (OutlinePdfStyle) -> Unit
) {
    val orderedStyles = remember(lastUsedStyle) {
        if (lastUsedStyle == OutlinePdfStyle.SERMON) {
            listOf(OutlinePdfStyle.SERMON, OutlinePdfStyle.DAILY_MESSAGE)
        } else {
            listOf(OutlinePdfStyle.DAILY_MESSAGE, OutlinePdfStyle.SERMON)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.testTag("pdf_style_chooser_dialog"),
        title = {
            Text(
                text = if (isShareAction) "Compartilhar PDF" else "Salvar PDF",
                style = MaterialTheme.typography.titleLarge,
                fontFamily = EditorialSerifFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Escolha o formato do documento (seu último usado fica destacado):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                orderedStyles.forEach { style ->
                    val isLastUsed = style == lastUsedStyle
                    if (style == OutlinePdfStyle.DAILY_MESSAGE) {
                        PdfStyleOptionCard(
                            icon = Icons.Rounded.WbSunny,
                            title = "Mensagem Diária",
                            description = "Editorial suave em serifa · Só título, data e texto-base, sem pregador, tempo ou numeração.",
                            highlight = isLastUsed,
                            badgeText = if (isLastUsed) "Último usado" else null,
                            testTag = "pdf_style_daily_message",
                            onClick = { onSelectStyle(OutlinePdfStyle.DAILY_MESSAGE) }
                        )
                    } else {
                        PdfStyleOptionCard(
                            icon = Icons.Rounded.RecordVoiceOver,
                            title = "Modo Pregação",
                            description = "Roteiro completo · Pregador, tempo estimado, tópicos numerados e referências técnicas.",
                            highlight = isLastUsed,
                            badgeText = if (isLastUsed) "Último usado" else null,
                            testTag = "pdf_style_sermon",
                            onClick = { onSelectStyle(OutlinePdfStyle.SERMON) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pdf_style_cancel_button")
            ) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun PdfStyleOptionCard(
    icon: ImageVector,
    title: String,
    description: String,
    highlight: Boolean,
    badgeText: String? = null,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (highlight) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (highlight) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (highlight) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (badgeText != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

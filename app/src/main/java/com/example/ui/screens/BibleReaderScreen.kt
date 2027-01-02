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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.material.icons.rounded.FindInPage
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.runtime.rememberUpdatedState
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
import com.example.ui.components.InChapterFindBar
import com.example.ui.components.InChapterFindEngine
import com.example.ui.components.LuminaLiveControlBar
import com.example.ui.components.LuminaStatusPill
import com.example.ui.components.ReadingComfortBottomSheet
import com.example.ui.components.VerseImageStudioSheet
import com.example.ui.components.appendChapterTextWithFindHighlight
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ScholarMonoFamily
import com.example.ui.theme.toFontFamily
import com.example.ui.viewmodel.HistoryNavigationState
import com.example.ui.viewmodel.LuminaConnectionStatus
import com.example.ui.viewmodel.LuminaUiState
import com.example.ui.viewmodel.PendingVerseScroll
import com.example.ui.viewmodel.ReaderUiState
import com.example.ui.viewmodel.StrongSheetState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleReaderScreen(
    state: ReaderUiState,
    outlines: List<OutlineWithTopics>,
    selectedStudyVerse: BibleVerse?,
    selectedVerseVersions: List<VerseVersionComparison>,
    strongSheet: StrongSheetState?,
    onSelectPassage: (Int, Int, Int?) -> Unit,
    onSelectReadingMode: (ReadingMode) -> Unit,
    onSelectPrimaryTranslation: (String) -> Unit,
    onSelectTranslations: (String, String) -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onSelectAppTheme: (EmetAppTheme) -> Unit,
    onNavigateAdjacentChapter: (Boolean) -> Unit,
    onSelectStudyVerse: (BibleVerse) -> Unit,
    onDismissStudyVerse: () -> Unit,
    onInspectWord: (InterlinearWord) -> Unit,
    onInspectStrongCode: (String) -> Unit,
    onDismissStrongSheet: () -> Unit,
    onSetHighlight: (Int, Int, Int, HighlightTheme?) -> Unit,
    onSaveNote: (VerseNote) -> Unit,
    onDeleteNote: (VerseNote) -> Unit,
    onSendVerseToOutline: (Long, Int, Int, Int, String, String?) -> Unit,
    onSendComparisonToOutline: (Long, Int, Int, Int, List<VerseVersionComparison>) -> Unit,
    onSendCommentaryToOutline: (Long, Int, Int, Int, VerseCommentary) -> Unit,
    onSendAllCommentariesToOutline: (Long, Int, Int, Int, List<VerseCommentary>) -> Unit = { _, _, _, _, _ -> },
    onSendSynthesisToOutline: (Long, Int, Int, Int, StrongTheologicalSense?, List<InterlinearWord>, String) -> Unit = { _, _, _, _, _, _, _ -> },
    onSendStrongSenseToOutline: (Long, String, String, String, StrongTheologicalSense, Int, Int, Int) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onOpenImporter: () -> Unit = {},
    isTranslatingStudy: Boolean = false,
    onShareVersesWhatsApp: (List<BibleVerse>, String) -> Unit = { _, _ -> },
    onCopyVerses: (List<BibleVerse>, String) -> Unit = { _, _ -> },
    onShareVersesGeneric: (List<BibleVerse>, String) -> Unit = { _, _ -> },
    onSendMultipleVersesToOutline: (Long, List<BibleVerse>) -> Unit = { _, _ -> },
    historyNavState: HistoryNavigationState = HistoryNavigationState(),
    isCurrentChapterRead: Boolean = false,
    isCurrentChapterBookmarked: Boolean = false,
    bookmarkedVerseKeys: Set<String> = emptySet(),
    completedChaptersSet: Set<Pair<Int, Int>> = emptySet(),
    onHistoryBack: () -> Unit = {},
    onHistoryForward: () -> Unit = {},
    onOpenHistorySheet: () -> Unit = {},
    onOpenChapterComparator: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onToggleChapterRead: (Boolean) -> Unit = {},
    onToggleBookmark: (Int, Int, Int, String) -> Unit = { _, _, _, _ -> },
    onRetryTranslateStudy: () -> Unit = {},
    onFilterStrongByBook: (Int?) -> Unit = {},
    onRetryTranslateStrong: () -> Unit = {},
    isFullscreenReading: Boolean = false,
    onToggleFullscreenReading: () -> Unit = {},
    ttsState: TtsPlaybackState = TtsPlaybackState(),
    onToggleTts: () -> Unit = {},
    onPauseTts: () -> Unit = {},
    onResumeTts: () -> Unit = {},
    onNextTtsVerse: () -> Unit = {},
    onPreviousTtsVerse: () -> Unit = {},
    onCycleTtsRate: () -> Unit = {},
    onStopTts: () -> Unit = {},
    onOpenAudioSettings: () -> Unit = {},
    onResolveStrongImageInfo: suspend (InterlinearWord) -> StrongImageInfo? = { null },
    onLoadInterlinearForVerse: suspend (Int, Int, Int) -> List<InterlinearWord> = { _, _, _ -> emptyList() },
    onUpdateVerseOfDayNotification: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onSetInterlinearCompactMode: (Boolean) -> Unit = {},
    onSetInterlinearGrammarColors: (Boolean) -> Unit = {},
    onSetInterlinearShowTranslit: (Boolean) -> Unit = {},
    onSetInterlinearShowMorphTags: (Boolean) -> Unit = {},
    onSetFontSize: (Float) -> Unit = {},
    onSelectFontStyle: (ReaderFontStyle) -> Unit = {},
    onSelectLineSpacing: (ReaderLineSpacing) -> Unit = {},
    onSelectTextAlignment: (ReaderTextAlignment) -> Unit = {},
    onSelectHorizontalMargin: (ReaderHorizontalMargin) -> Unit = {},
    onSelectLayoutStyle: (ReaderLayoutStyle) -> Unit = {},
    onSetShowVerseStudyChips: (Boolean) -> Unit = {},
    onSetKeepReaderScreenOn: (Boolean) -> Unit = {},
    selectedVerseCrossRefTexts: Map<String, String> = emptyMap(),
    onToggleFavoriteStrong: (String) -> Unit = {},
    onNavigateStrongTrailTo: (Int) -> Unit = {},
    onCompareStrong: ((String) -> Unit)? = null,
    onCreateVideoFromStrong: ((StrongSheetState) -> Unit)? = null,
    onResolveBaseVerseForStudio: (suspend (Int, Int, Int) -> BibleVerse?)? = null,
    onSaveImageStudioPrefs: (ImageStudioPreferences) -> Unit = {},
    luminaState: LuminaUiState = LuminaUiState(),
    onOpenLuminaConnect: () -> Unit = {},
    onProjectVersesToLumina: (List<BibleVerse>) -> Unit = {},
    onProjectReferenceToLumina: (String) -> Unit = {},
    onSendLuminaCommand: (LuminaCommandAction, Int?) -> Unit = { _, _ -> },
    onToggleLuminaRemoteBar: () -> Unit = {},
    pendingVerseScroll: PendingVerseScroll? = null,
    onConsumePendingVerseScroll: (Long) -> Unit = {},
    allNotes: List<VerseNote> = emptyList(),
    onOpenOutline: ((OutlineWithTopics) -> Unit)? = null,
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    DisposableEffect(state.preferences.keepReaderScreenOn) {
        val window = (context as? Activity)?.window
        if (state.preferences.keepReaderScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val readerFontFamily = state.preferences.readerFontStyle.toFontFamily()
    val readerLineMultiplier = state.preferences.readerLineSpacing.multiplier
    val readerTextAlign = if (state.preferences.readerTextAlignment == ReaderTextAlignment.JUSTIFY) {
        TextAlign.Justify
    } else {
        TextAlign.Start
    }
    val readerHorizontalMarginDp = state.preferences.readerHorizontalMargin.horizontalDp.dp

    var showBookPicker by remember { mutableStateOf(false) }
    var showTranslationPicker by remember { mutableStateOf(false) }
    var showFontSheet by remember { mutableStateOf(false) }
    var showReaderOverflowMenu by remember { mutableStateOf(false) }
    var showPanoramaSheet by remember { mutableStateOf(false) }
    val dailyVerse = remember { TheologicalAndTskCatalog.getDailyVerseForToday() }
    var panoramaInitialBookId by remember { mutableIntStateOf(state.preferences.bookId) }
    var panoramaInitialTab by remember { mutableIntStateOf(0) }
    var localPendingScroll by remember { mutableStateOf<PendingVerseScroll?>(null) }
    val nextLocalScrollId = remember { longArrayOf(-1L) }
    LaunchedEffect(pendingVerseScroll?.requestId) {
        if (pendingVerseScroll != null) {
            localPendingScroll = null
        }
    }
    val effectivePendingScroll = localPendingScroll ?: pendingVerseScroll
    fun queueLocalVerseScroll(bookId: Int, chapter: Int, verse: Int) {
        localPendingScroll = PendingVerseScroll(
            bookId = bookId,
            chapter = chapter,
            verse = verse,
            requestId = nextLocalScrollId[0]--
        )
    }
    fun consumeScrollRequest(requestId: Long) {
        if (pendingVerseScroll?.requestId == requestId) {
            onConsumePendingVerseScroll(requestId)
        }
        if (localPendingScroll?.requestId == requestId) {
            localPendingScroll = null
        }
    }
    var focusedTargetVerse by remember(state.preferences.bookId, state.preferences.chapter) {
        mutableStateOf<Int?>(null)
    }
    var verseStudyInitialTab by remember { mutableIntStateOf(0) }
    var activeQuickWord by remember(state.preferences.bookId, state.preferences.chapter) {
        mutableStateOf<InterlinearWord?>(null)
    }
    var activeRepetitionCode by remember(state.preferences.bookId, state.preferences.chapter) {
        mutableStateOf<String?>(null)
    }

    val chapterWordFrequencyByCode = remember(state.interlinearByVerse) {
        val counts = mutableMapOf<String, Int>()
        state.interlinearByVerse.values.forEach { words ->
            words.forEach { word ->
                val code = word.strongCode.trim()
                if (code.isNotEmpty()) {
                    counts[code] = (counts[code] ?: 0) + 1
                }
            }
        }
        counts
    }

    val activeWordOccurrences = remember(state.interlinearByVerse, activeRepetitionCode) {
        val target = activeRepetitionCode?.trim() ?: return@remember emptyList<Pair<Int, InterlinearWord>>()
        if (target.isBlank()) return@remember emptyList()
        state.interlinearByVerse.entries
            .sortedBy { it.key }
            .flatMap { (vNum, words) ->
                words.filter { it.strongCode.trim().equals(target, ignoreCase = true) }
                    .map { vNum to it }
            }
    }

    var multiSelectMode by remember(
        state.preferences.bookId,
        state.preferences.chapter,
        state.preferences.primaryTranslationId
    ) { mutableStateOf(false) }
    var selectedVerseNums by remember(
        state.preferences.bookId,
        state.preferences.chapter,
        state.preferences.primaryTranslationId
    ) { mutableStateOf<Set<Int>>(emptySet()) }
    var showMultiSendOutlineDialog by remember { mutableStateOf(false) }
    var imageStudioVerses by remember { mutableStateOf<List<BibleVerse>>(emptyList()) }
    var imageStudioDailyShowcase by remember { mutableStateOf<DailyVerseShowcase?>(null) }

    val currentBook = state.currentBook
    val booksById = remember(state.books) { state.books.associateBy { it.id } }
    val effectivePrimaryId = remember(state.preferences.primaryTranslationId, state.preferences.bookId) {
        when {
            state.preferences.bookId <= 39 && state.preferences.primaryTranslationId == EmetSeedCatalog.SBLGNT_ID -> EmetSeedCatalog.WLC_ID
            state.preferences.bookId > 39 && state.preferences.primaryTranslationId == EmetSeedCatalog.WLC_ID -> EmetSeedCatalog.SBLGNT_ID
            else -> state.preferences.primaryTranslationId
        }
    }
    val effectiveSecondaryId = remember(state.preferences.secondaryTranslationId, state.preferences.bookId) {
        when {
            state.preferences.bookId <= 39 && state.preferences.secondaryTranslationId == EmetSeedCatalog.SBLGNT_ID -> EmetSeedCatalog.WLC_ID
            state.preferences.bookId > 39 && state.preferences.secondaryTranslationId == EmetSeedCatalog.WLC_ID -> EmetSeedCatalog.SBLGNT_ID
            else -> state.preferences.secondaryTranslationId
        }
    }
    val primaryTrans = remember(state.translations, effectivePrimaryId) {
        state.translations.firstOrNull { it.id == effectivePrimaryId }
    }
    val secondaryTrans = remember(state.translations, effectiveSecondaryId) {
        state.translations.firstOrNull { it.id == effectiveSecondaryId }
    }
    val primaryIsRtl = primaryTrans?.language == "he"
    val isPrimaryOriginal = effectivePrimaryId == EmetSeedCatalog.WLC_ID ||
        effectivePrimaryId == EmetSeedCatalog.SBLGNT_ID
    val isSecondaryOriginal = effectiveSecondaryId == EmetSeedCatalog.WLC_ID ||
        effectiveSecondaryId == EmetSeedCatalog.SBLGNT_ID

    val isSelectionActive = multiSelectMode || selectedVerseNums.isNotEmpty()
    val selectedVerses = remember(state.primaryVerses, selectedVerseNums) {
        state.primaryVerses.filter { it.verse in selectedVerseNums }.sortedBy { it.verse }
    }
    fun toggleVerseSelection(verseNum: Int) {
        val updated = if (verseNum in selectedVerseNums) {
            selectedVerseNums - verseNum
        } else {
            selectedVerseNums + verseNum
        }
        selectedVerseNums = updated
        if (updated.isNotEmpty()) {
            multiSelectMode = true
        }
    }
    fun clearSelection() {
        selectedVerseNums = emptySet()
        multiSelectMode = false
    }

    var isFindInChapterOpen by remember { mutableStateOf(false) }
    var chapterFindQuery by remember(state.preferences.bookId, state.preferences.chapter) {
        mutableStateOf("")
    }
    val chapterFindMatches = remember(state.primaryVerses, chapterFindQuery, isFindInChapterOpen) {
        if (!isFindInChapterOpen) {
            emptyList()
        } else {
            InChapterFindEngine.findChapterMatches(state.primaryVerses, chapterFindQuery)
        }
    }
    var activeFindMatchIndex by remember(
        state.preferences.bookId,
        state.preferences.chapter,
        chapterFindQuery
    ) {
        mutableIntStateOf(0)
    }
    val safeActiveFindIndex = if (chapterFindMatches.isEmpty()) {
        0
    } else {
        activeFindMatchIndex.coerceIn(0, chapterFindMatches.lastIndex)
    }
    val activeFindMatch = chapterFindMatches.getOrNull(safeActiveFindIndex)
    val effectiveFindQuery = if (isFindInChapterOpen) chapterFindQuery.trim() else ""

    LaunchedEffect(
        isFindInChapterOpen,
        state.preferences.bookId,
        state.preferences.chapter,
        chapterFindQuery,
        safeActiveFindIndex,
        activeFindMatch?.verseNumber
    ) {
        if (isFindInChapterOpen && activeFindMatch != null) {
            queueLocalVerseScroll(
                bookId = state.preferences.bookId,
                chapter = state.preferences.chapter,
                verse = activeFindMatch.verseNumber
            )
        }
    }

    BackHandler(
        enabled = isFindInChapterOpen ||
            activeQuickWord != null ||
            isSelectionActive ||
            isFullscreenReading ||
            strongSheet != null ||
            selectedStudyVerse != null ||
            historyNavState.canGoBack
    ) {
        when {
            isFindInChapterOpen -> {
                isFindInChapterOpen = false
                chapterFindQuery = ""
            }
            activeQuickWord != null -> activeQuickWord = null
            isSelectionActive -> clearSelection()
            isFullscreenReading -> onToggleFullscreenReading()
            strongSheet != null -> onDismissStrongSheet()
            selectedStudyVerse != null -> onDismissStudyVerse()
            historyNavState.canGoBack -> onHistoryBack()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        val isSplitScreen = maxWidth >= 700.dp && !isFullscreenReading

        Column(modifier = Modifier.fillMaxSize()) {
            // Clean Editorial Top Header (hidden in Fullscreen Distraction-Free Reading Mode)
            AnimatedVisibility(
                visible = !isFullscreenReading,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 12.dp,
                                vertical = 8.dp
                            )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                // Unified Passage Capsule (< | Book Ch v | > on wide screens; clean spacious [Book Ch v] on phones)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.weight(1f, fill = false)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isSplitScreen) {
                                            Surface(
                                                onClick = { onNavigateAdjacentChapter(false) },
                                                shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp),
                                                color = Color.Transparent,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("prev_chapter_top_button")
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                                        contentDescription = "Capítulo anterior",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }

                                            VerticalDivider(
                                                modifier = Modifier.height(20.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                            )
                                        }

                                        Surface(
                                            onClick = { showBookPicker = true },
                                            shape = if (isSplitScreen) RoundedCornerShape(0.dp) else RoundedCornerShape(14.dp),
                                            color = Color.Transparent,
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .heightIn(min = 48.dp)
                                                .testTag("passage_selector_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(
                                                    horizontal = if (isSplitScreen) 8.dp else 12.dp,
                                                    vertical = 9.dp
                                                ),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "${currentBook?.name ?: "João"} ${state.preferences.chapter}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                                    contentDescription = "Selecionar livro, capítulo e versículo",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        if (isSplitScreen) {
                                            VerticalDivider(
                                                modifier = Modifier.height(20.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                            )

                                            Surface(
                                                onClick = { onNavigateAdjacentChapter(true) },
                                                shape = RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp),
                                                color = Color.Transparent,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("next_chapter_top_button")
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                        contentDescription = "Próximo capítulo",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Primary Bible version switcher pill (compact acronym on phones so passage capsule never clips)
                                val compactTransLabel = primaryTrans?.id?.uppercase() ?: "KJF"
                                Surface(
                                    onClick = { showTranslationPicker = true },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("translation_selector_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = if (isSplitScreen) 10.dp else 7.dp,
                                            vertical = 9.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = if (isSplitScreen) (primaryTrans?.shortName ?: "King James Fiel") else compactTransLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Trocar versão da Bíblia",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                // Inline compact Reading Modes in Tablet/Landscape header
                                if (isSplitScreen) {
                                    Spacer(modifier = Modifier.width(2.dp))
                                    ReadingMode.entries.forEach { mode ->
                                        val selected = state.preferences.readingMode == mode
                                        Surface(
                                            onClick = { onSelectReadingMode(mode) },
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier.testTag("mode_${mode.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = when (mode) {
                                                        ReadingMode.READING -> Icons.AutoMirrored.Rounded.MenuBook
                                                        ReadingMode.INTERLINEAR -> Icons.Rounded.Translate
                                                        ReadingMode.PARALLEL -> Icons.AutoMirrored.Rounded.CompareArrows
                                                    },
                                                    contentDescription = mode.label,
                                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = mode.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                // Quick Search shortcut right in the reading bar
                                IconButton(
                                    onClick = onOpenSearch,
                                    modifier = Modifier.testTag("reader_quick_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Buscar na Bíblia e no léxico",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (isSplitScreen) {
                                    IconButton(
                                        onClick = {
                                            isFindInChapterOpen = !isFindInChapterOpen
                                            if (!isFindInChapterOpen) chapterFindQuery = ""
                                        },
                                        modifier = Modifier.testTag("reader_find_in_chapter_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FindInPage,
                                            contentDescription = "Localizar palavra neste capítulo",
                                            tint = if (isFindInChapterOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Offline Chapter TTS Audio Narration Toggle
                                val isNarratingCurrent = (ttsState.isPlaying || ttsState.isPaused) &&
                                    ttsState.bookId == state.preferences.bookId &&
                                    ttsState.chapter == state.preferences.chapter
                                IconButton(
                                    onClick = onToggleTts,
                                    modifier = Modifier.testTag("toggle_chapter_tts_button")
                                ) {
                                    Icon(
                                        imageVector = if (ttsState.isPlaying && isNarratingCurrent) Icons.Rounded.Pause else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = if (ttsState.isPlaying && isNarratingCurrent) "Pausar leitura em voz alta" else "Ouvir capítulo em voz alta",
                                        tint = if (isNarratingCurrent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                    )
                                }

                                if (isSplitScreen) {
                                    LuminaStatusPill(
                                        state = luminaState,
                                        onClick = onOpenLuminaConnect,
                                        testTag = "reader_lumina_pill"
                                    )

                                    IconButton(
                                        onClick = onOpenAudioSettings,
                                        modifier = Modifier.testTag("open_voice_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = "Narração em Áudio e Temporizador",
                                            tint = if (ttsState.isOwnVoiceInstalled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    IconButton(
                                        onClick = onToggleFullscreenReading,
                                        modifier = Modifier.testTag("toggle_fullscreen_reading_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Fullscreen,
                                            contentDescription = "Ler em tela cheia sem distrações",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            if (isSelectionActive) clearSelection() else multiSelectMode = true
                                        },
                                        modifier = Modifier.testTag("toggle_multi_select_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Checklist,
                                            contentDescription = if (isSelectionActive) "Sair da seleção de versículos" else "Selecionar vários versículos",
                                            tint = if (isSelectionActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    IconButton(
                                        onClick = { showFontSheet = true },
                                        modifier = Modifier.testTag("font_size_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FormatSize,
                                            contentDescription = "Estúdio de conforto de leitura, fonte e tema",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Box {
                                        IconButton(
                                            onClick = { showReaderOverflowMenu = true },
                                            modifier = Modifier.testTag("reader_more_actions_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = "Mais opções de leitura",
                                                tint = if (isSelectionActive || luminaState.isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showReaderOverflowMenu,
                                            onDismissRequest = { showReaderOverflowMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        if (isFindInChapterOpen) "Fechar busca no capítulo" else "Localizar no capítulo"
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.FindInPage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                },
                                                onClick = {
                                                    showReaderOverflowMenu = false
                                                    isFindInChapterOpen = !isFindInChapterOpen
                                                    if (!isFindInChapterOpen) chapterFindQuery = ""
                                                },
                                                modifier = Modifier.testTag("reader_find_in_chapter_menu_item")
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Fonte, Tema & Conforto") },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.FormatSize, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                },
                                                onClick = {
                                                    showReaderOverflowMenu = false
                                                    showFontSheet = true
                                                },
                                                modifier = Modifier.testTag("font_size_button")
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Leitura em Tela Cheia") },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.Fullscreen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                },
                                                onClick = {
                                                    showReaderOverflowMenu = false
                                                    onToggleFullscreenReading()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    Text(if (isSelectionActive) "Sair da seleção" else "Selecionar vários versículos")
                                                },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.Checklist, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                },
                                                onClick = {
                                                    showReaderOverflowMenu = false
                                                    if (isSelectionActive) clearSelection() else multiSelectMode = true
                                                }
                                            )
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                            DropdownMenuItem(
                                                text = { Text("Comparar versões do capítulo") },
                                                leadingIcon = {
                                                    Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                },
                                                onClick = {
                                                    showReaderOverflowMenu = false
                                                    onOpenChapterComparator()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Voz Própria & Sleep Timer") },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                                },
                                                onClick = {
                                                    showReaderOverflowMenu = false
                                                    onOpenAudioSettings()
                                                }
                                            )
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        if (luminaState.isOnline) "Lumina Worship (Online)" else "Conectar ao Lumina Worship"
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (luminaState.isOnline) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                },
                                                onClick = {
                                                    showReaderOverflowMenu = false
                                                    onOpenLuminaConnect()
                                                },
                                                modifier = Modifier.testTag("reader_overflow_lumina_item")
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Versículo do Dia · Arte") },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                                },
                                                onClick = {
                                                    showReaderOverflowMenu = false
                                                    imageStudioDailyShowcase = dailyVerse
                                                    imageStudioVerses = listOf(
                                                        BibleVerse(
                                                            id = 0,
                                                            translationId = state.preferences.primaryTranslationId,
                                                            bookId = dailyVerse.bookId,
                                                            chapter = dailyVerse.chapter,
                                                            verse = dailyVerse.verse,
                                                            text = dailyVerse.defaultTextPt
                                                        )
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Compact segmented mode track on phones
                        if (!isSplitScreen) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ReadingMode.entries.forEach { mode ->
                                        val selected = state.preferences.readingMode == mode
                                        Surface(
                                            onClick = { onSelectReadingMode(mode) },
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                            tonalElevation = if (selected) 2.dp else 0.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 36.dp)
                                                .testTag("mode_${mode.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = when (mode) {
                                                        ReadingMode.READING -> Icons.AutoMirrored.Rounded.MenuBook
                                                        ReadingMode.INTERLINEAR -> Icons.Rounded.Translate
                                                        ReadingMode.PARALLEL -> Icons.AutoMirrored.Rounded.CompareArrows
                                                    },
                                                    contentDescription = mode.label,
                                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = mode.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (state.preferences.readingMode == ReadingMode.PARALLEL && state.translations.size >= 2) {
                            Spacer(modifier = Modifier.height(6.dp))
                            ParallelTranslationBar(
                                translations = state.translations,
                                isOldTestament = (currentBook?.testament ?: "NT") == "AT",
                                primaryId = effectivePrimaryId,
                                secondaryId = effectiveSecondaryId,
                                onSelectTranslations = onSelectTranslations
                            )
                        }

                        if (isSelectionActive && selectedVerseNums.isEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Toque nos versículos para marcar e compartilhar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { clearSelection() },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) {
                                        Text("Cancelar", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        if (isTranslatingStudy) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Traduzindo estudos deste capítulo para Português (PT-BR)...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isFindInChapterOpen && !isFullscreenReading,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                InChapterFindBar(
                    chapterLabel = "${currentBook?.name ?: "Capítulo"} ${state.preferences.chapter}",
                    query = chapterFindQuery,
                    onQueryChange = { updated ->
                        chapterFindQuery = updated
                        activeFindMatchIndex = 0
                    },
                    matches = chapterFindMatches,
                    activeMatchIndex = safeActiveFindIndex,
                    onPreviousMatch = {
                        if (chapterFindMatches.isNotEmpty()) {
                            activeFindMatchIndex = if (safeActiveFindIndex <= 0) {
                                chapterFindMatches.lastIndex
                            } else {
                                safeActiveFindIndex - 1
                            }
                        }
                    },
                    onNextMatch = {
                        if (chapterFindMatches.isNotEmpty()) {
                            activeFindMatchIndex = (safeActiveFindIndex + 1) % chapterFindMatches.size
                        }
                    },
                    onOpenGlobalSearch = {
                        isFindInChapterOpen = false
                        onOpenSearch()
                    },
                    onClose = {
                        isFindInChapterOpen = false
                        chapterFindQuery = ""
                    }
                )
            }

            // Main Body: Split-Screen Workstation (>= 700.dp) or Single-Column Mobile / Fullscreen
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Scripture Column with Floating Controls
                Box(
                    modifier = Modifier
                        .weight(if (isSplitScreen) 0.57f else 1f)
                        .fillMaxHeight()
                ) {
                    var showFloatingNavigator by remember(
                        state.preferences.bookId,
                        state.preferences.chapter,
                        state.preferences.readingMode,
                        isFullscreenReading
                    ) {
                        mutableStateOf(true)
                    }

                    AnimatedContent(
                        targetState = listOf(
                            state.preferences.readingMode,
                            state.preferences.bookId,
                            state.preferences.chapter,
                            isFullscreenReading
                        ),
                        transitionSpec = { fadeIn(spring()) togetherWith fadeOut(spring()) },
                        modifier = Modifier.fillMaxSize(),
                        label = "reader_content"
                    ) { targetList ->
                        val mode = targetList[0] as ReadingMode
                        val branchBookId = targetList[1] as Int
                        val branchChapter = targetList[2] as Int
                        val fullscreenActive = targetList[3] as Boolean
                        val isLiveBranch = branchBookId == state.preferences.bookId && branchChapter == state.preferences.chapter
                        if (state.primaryVerses.isEmpty()) {
                            val fallbackChapters = state.availableChaptersByBook[state.preferences.bookId].orEmpty().sorted()
                            EmptyPassageCard(
                                bookName = currentBook?.name ?: "Passagem",
                                chapter = state.preferences.chapter,
                                translationName = primaryTrans?.shortName ?: "versão atual",
                                availableBookChapters = fallbackChapters,
                                onJumpToChapter = { ch -> onSelectPassage(state.preferences.bookId, ch, null) },
                                onOpenPicker = { showBookPicker = true },
                                onOpenTranslationPicker = { showTranslationPicker = true }
                            )
                        } else if (fullscreenActive) {
                            // DISTRACTION-FREE FULLSCREEN CONTINUOUS READING MODE
                            // Verses flow as continuous literary text (NOT divided into separate card blocks)
                            val activeTtsVerse = if ((ttsState.isPlaying || ttsState.isPaused) &&
                                ttsState.bookId == state.preferences.bookId &&
                                ttsState.chapter == state.preferences.chapter
                            ) ttsState.currentVerseNumber else null
                            FullscreenContinuousChapterView(
                                book = currentBook,
                                chapter = state.preferences.chapter,
                                translationLabel = primaryTrans?.shortName ?: "King James Fiel",
                                verses = state.primaryVerses,
                                isRtl = primaryIsRtl,
                                fontSizeSp = state.preferences.fontSizeSp,
                                fontFamily = readerFontFamily,
                                lineHeightMultiplier = readerLineMultiplier,
                                textAlign = readerTextAlign,
                                horizontalMarginDp = readerHorizontalMarginDp,
                                highlightsByVerse = state.highlightsByVerse,
                                notesByVerse = state.notesByVerse,
                                bookmarkedVerseKeys = bookmarkedVerseKeys,
                                highlightedVerseNumber = activeTtsVerse ?: focusedTargetVerse,
                                pendingVerseScroll = if (isLiveBranch) effectivePendingScroll else null,
                                onFocusedVerseResolved = { resolvedVerse, requestId ->
                                    if (resolvedVerse != null) {
                                        focusedTargetVerse = resolvedVerse
                                    }
                                    consumeScrollRequest(requestId)
                                },
                                isCurrentChapterRead = isCurrentChapterRead,
                                onSelectVerse = onSelectStudyVerse,
                                onToggleChapterRead = { onToggleChapterRead(!isCurrentChapterRead) },
                                onNavigateAdjacentChapter = onNavigateAdjacentChapter,
                                onOpenBookPicker = { showBookPicker = true },
                                onExitFullscreen = onToggleFullscreenReading
                            )
                        } else {
                            val readerListState = rememberLazyListState()
                            val chapterHarmonyEvents = remember(state.preferences.bookId, state.preferences.chapter) {
                                BookPanoramaAndHarmonyCatalog.getHarmonyEventsForChapter(
                                    state.preferences.bookId,
                                    state.preferences.chapter
                                )
                            }
                            val isCleanReadingMode = mode == ReadingMode.READING &&
                                state.preferences.readerLayoutStyle == ReaderLayoutStyle.CLEAN_VERSES
                            val isInlineProseMode = mode == ReadingMode.READING &&
                                state.preferences.readerLayoutStyle == ReaderLayoutStyle.CONTINUOUS_PROSE &&
                                !isSelectionActive &&
                                !isPrimaryOriginal
                            var inlineProseLayout by remember(branchBookId, branchChapter, isInlineProseMode) {
                                mutableStateOf<Triple<Pair<Int, Int>, AnnotatedString, TextLayoutResult>?>(null)
                            }

                            LaunchedEffect(readerListState, state.preferences.bookId, state.preferences.chapter) {
                                var prevIndex = readerListState.firstVisibleItemIndex
                                var prevOffset = readerListState.firstVisibleItemScrollOffset
                                snapshotFlow {
                                    Triple(
                                        readerListState.firstVisibleItemIndex,
                                        readerListState.firstVisibleItemScrollOffset,
                                        readerListState.canScrollForward
                                    )
                                }.collect { (currIndex, currOffset, canScrollForward) ->
                                    when {
                                        currIndex == 0 && currOffset < 48 -> showFloatingNavigator = true
                                        !canScrollForward -> showFloatingNavigator = true
                                        currIndex > prevIndex || (currIndex == prevIndex && currOffset > prevOffset + 22) -> {
                                            showFloatingNavigator = false
                                        }
                                        currIndex < prevIndex || (currIndex == prevIndex && currOffset < prevOffset - 18) -> {
                                            showFloatingNavigator = true
                                        }
                                    }
                                    prevIndex = currIndex
                                    prevOffset = currOffset
                                }
                            }

                            val chapterScrollProgress by remember {
                                derivedStateOf {
                                    val total = readerListState.layoutInfo.totalItemsCount
                                    if (total <= 1) 0f
                                    else {
                                        val lastVisible = readerListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                        ((lastVisible + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                    }
                                }
                            }

                            LaunchedEffect(
                                isLiveBranch,
                                state.preferences.bookId,
                                state.preferences.chapter,
                                state.primaryVerses,
                                effectivePendingScroll,
                                isInlineProseMode,
                                inlineProseLayout
                            ) {
                                if (!isLiveBranch) return@LaunchedEffect
                                val target = effectivePendingScroll ?: return@LaunchedEffect
                                if (target.bookId != state.preferences.bookId || target.chapter != state.preferences.chapter) {
                                    return@LaunchedEffect
                                }
                                val firstVerse = state.primaryVerses.firstOrNull() ?: return@LaunchedEffect
                                if (firstVerse.bookId != target.bookId || firstVerse.chapter != target.chapter) {
                                    return@LaunchedEffect
                                }
                                val headerItemsCount = 1 + if (chapterHarmonyEvents.isNotEmpty()) 1 else 0
                                if (isInlineProseMode) {
                                    val layoutEntry = inlineProseLayout
                                    if (layoutEntry == null || layoutEntry.first != (target.bookId to target.chapter)) {
                                        readerListState.scrollToItem(headerItemsCount)
                                        return@LaunchedEffect
                                    }
                                    val annotatedText = layoutEntry.second
                                    val layout = layoutEntry.third
                                    val span = annotatedText
                                        .getStringAnnotations(tag = "VERSE_NUM", start = 0, end = annotatedText.length)
                                        .firstOrNull { it.item.toIntOrNull() == target.verse }
                                    if (span != null) {
                                        val line = layout.getLineForOffset(span.start)
                                        val lineTopPx = layout.getLineTop(line).toInt()
                                        readerListState.animateScrollToItem(
                                            index = headerItemsCount,
                                            scrollOffset = (lineTopPx - 24).coerceAtLeast(0)
                                        )
                                        focusedTargetVerse = target.verse
                                    } else if (target.verse == 1) {
                                        readerListState.animateScrollToItem(0)
                                        focusedTargetVerse = 1
                                    }
                                    consumeScrollRequest(target.requestId)
                                } else {
                                    val verseIdx = state.primaryVerses.indexOfFirst { it.verse == target.verse }
                                    if (verseIdx >= 0) {
                                        val targetItemIndex = (verseIdx + headerItemsCount).coerceAtLeast(0)
                                        readerListState.animateScrollToItem(targetItemIndex)
                                        focusedTargetVerse = target.verse
                                    } else if (target.verse == 1) {
                                        readerListState.animateScrollToItem(0)
                                        focusedTargetVerse = 1
                                    }
                                    consumeScrollRequest(target.requestId)
                                }
                            }

                            // Auto-scroll and highlight active verse during offline TTS chapter narration
                            LaunchedEffect(
                                ttsState.isPlaying,
                                ttsState.bookId,
                                ttsState.chapter,
                                ttsState.currentVerseNumber
                            ) {
                                if (ttsState.isPlaying &&
                                    ttsState.bookId == state.preferences.bookId &&
                                    ttsState.chapter == state.preferences.chapter
                                ) {
                                    val targetV = ttsState.currentVerseNumber
                                    focusedTargetVerse = targetV
                                    val verseIdx = state.primaryVerses.indexOfFirst { it.verse == targetV }
                                    if (verseIdx >= 0) {
                                        val headerItemsCount = 1 + if (chapterHarmonyEvents.isNotEmpty()) 1 else 0
                                        val targetItemIndex = (verseIdx + headerItemsCount).coerceAtLeast(0)
                                        readerListState.animateScrollToItem(targetItemIndex)
                                    }
                                }
                            }

                            val swipeModifier = if (mode != ReadingMode.INTERLINEAR && !isSelectionActive) {
                                Modifier.pointerInput(mode, state.preferences.bookId, state.preferences.chapter) {
                                    var cumulativeDragX = 0f
                                    detectHorizontalDragGestures(
                                        onDragStart = { cumulativeDragX = 0f },
                                        onHorizontalDrag = { _, dragAmount ->
                                            cumulativeDragX += dragAmount
                                        },
                                        onDragEnd = {
                                            when {
                                                cumulativeDragX < -125f -> onNavigateAdjacentChapter(true)
                                                cumulativeDragX > 125f -> onNavigateAdjacentChapter(false)
                                            }
                                            cumulativeDragX = 0f
                                        },
                                        onDragCancel = { cumulativeDragX = 0f }
                                    )
                                }
                            } else {
                                Modifier
                            }

                            val latestReaderFontSize by rememberUpdatedState(state.preferences.fontSizeSp)
                            val pinchZoomModifier = Modifier.pointerInput(Unit) {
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
                                                    val updated = (latestReaderFontSize * pendingScale).coerceIn(14f, 30f)
                                                    onSetFontSize(updated)
                                                    pendingScale = 1f
                                                }
                                                event.changes.forEach { it.consume() }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(swipeModifier)
                                    .then(pinchZoomModifier)
                            ) {
                                if (state.primaryVerses.isNotEmpty()) {
                                    LinearProgressIndicator(
                                        progress = { chapterScrollProgress },
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.5.dp)
                                            .testTag("chapter_reading_progress_bar")
                                    )
                                }

                                LazyColumn(
                                    state = readerListState,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentPadding = PaddingValues(
                                        start = readerHorizontalMarginDp,
                                        end = readerHorizontalMarginDp,
                                        top = 14.dp,
                                        bottom = if (ttsState.isMiniPlayerVisible) 196.dp else 112.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(if (isCleanReadingMode) 6.dp else 12.dp)
                                ) {
                                    item(key = "chapter_banner") {
                                        ChapterHeaderBanner(
                                            book = currentBook,
                                            chapter = state.preferences.chapter,
                                            translationLabel = primaryTrans?.shortName ?: "King James Fiel",
                                            mode = mode,
                                            isCurrentChapterRead = isCurrentChapterRead,
                                            interlinearCompactMode = state.preferences.interlinearCompactMode,
                                            onToggleInterlinearCompactMode = {
                                                onSetInterlinearCompactMode(!state.preferences.interlinearCompactMode)
                                            },
                                            interlinearGrammarColors = state.preferences.interlinearGrammarColors,
                                            onToggleInterlinearGrammarColors = {
                                                onSetInterlinearGrammarColors(!state.preferences.interlinearGrammarColors)
                                            },
                                            interlinearShowTranslit = state.preferences.interlinearShowTranslit,
                                            onToggleInterlinearShowTranslit = {
                                                onSetInterlinearShowTranslit(!state.preferences.interlinearShowTranslit)
                                            },
                                            interlinearShowMorphTags = state.preferences.interlinearShowMorphTags,
                                            onToggleInterlinearShowMorphTags = {
                                                onSetInterlinearShowMorphTags(!state.preferences.interlinearShowMorphTags)
                                            },
                                            activeRepetitionCode = activeRepetitionCode,
                                            activeRepetitionCount = activeRepetitionCode?.let { chapterWordFrequencyByCode[it] } ?: 0,
                                            onClearRepetitionHighlight = { activeRepetitionCode = null },
                                            isFindInChapterOpen = isFindInChapterOpen,
                                            onToggleFindInChapter = {
                                                isFindInChapterOpen = !isFindInChapterOpen
                                                if (!isFindInChapterOpen) chapterFindQuery = ""
                                            },
                                            onOpenPanorama = {
                                                panoramaInitialBookId = state.preferences.bookId
                                                panoramaInitialTab = 0
                                                showPanoramaSheet = true
                                            }
                                        )
                                    }

                                if (chapterHarmonyEvents.isNotEmpty()) {
                                    item(key = "gospel_harmony_banner") {
                                        GospelHarmonyChapterBanner(
                                            currentBookId = state.preferences.bookId,
                                            currentChapter = state.preferences.chapter,
                                            harmonyEvents = chapterHarmonyEvents,
                                            onJumpToParallel = { bId, ch, vStart ->
                                                onSelectPassage(bId, ch, vStart)
                                            },
                                            onOpenFullHarmony = {
                                                panoramaInitialBookId = state.preferences.bookId
                                                panoramaInitialTab = 1
                                                showPanoramaSheet = true
                                            }
                                        )
                                    }
                                }

                                if (isInlineProseMode) {
                                    item(key = "inline_continuous_prose_${state.preferences.bookId}_${state.preferences.chapter}") {
                                        val activeTtsVerse = if ((ttsState.isPlaying || ttsState.isPaused) &&
                                            ttsState.bookId == state.preferences.bookId &&
                                            ttsState.chapter == state.preferences.chapter
                                        ) ttsState.currentVerseNumber else null
                                        InlineContinuousProseBlock(
                                            verses = state.primaryVerses,
                                            isRtl = primaryIsRtl,
                                            fontSizeSp = state.preferences.fontSizeSp,
                                            fontFamily = readerFontFamily,
                                            lineHeightMultiplier = readerLineMultiplier,
                                            textAlign = readerTextAlign,
                                            highlightsByVerse = state.highlightsByVerse,
                                            notesByVerse = state.notesByVerse,
                                            bookmarkedVerseKeys = bookmarkedVerseKeys,
                                            highlightedVerseNumber = activeTtsVerse ?: activeFindMatch?.verseNumber ?: focusedTargetVerse,
                                            findQuery = effectiveFindQuery,
                                            activeFindVerseNumber = activeFindMatch?.verseNumber,
                                            activeFindOccurrenceIndex = activeFindMatch?.occurrenceIndexInVerse,
                                            onLayoutReady = { text, layout ->
                                                val fv = state.primaryVerses.firstOrNull()
                                                if (fv != null) {
                                                    inlineProseLayout = Triple(fv.bookId to fv.chapter, text, layout)
                                                }
                                            },
                                            onSelectVerse = { verse ->
                                                verseStudyInitialTab = 0
                                                onSelectStudyVerse(verse)
                                            },
                                            onLongClickVerse = { verse ->
                                                toggleVerseSelection(verse.verse)
                                            }
                                        )
                                    }
                                } else {
                                    val psalmSuperscription = state.interlinearByVerse[0].orEmpty()
                                    if (state.preferences.readingMode == ReadingMode.INTERLINEAR && psalmSuperscription.isNotEmpty()) {
                                        val psFirst = psalmSuperscription.first()
                                        item(key = "interlinear_psalm_superscription_${psFirst.bookId}_${psFirst.chapter}") {
                                            InterlinearPsalmSuperscriptionCard(
                                                referenceHeader = "${currentBook?.name ?: "Salmos"} ${psFirst.chapter} (Título)",
                                                words = psalmSuperscription,
                                                compactMode = state.preferences.interlinearCompactMode,
                                                grammarColorsEnabled = state.preferences.interlinearGrammarColors,
                                                showTranslit = state.preferences.interlinearShowTranslit,
                                                showMorphTags = state.preferences.interlinearShowMorphTags,
                                                fontSizeSp = state.preferences.fontSizeSp,
                                                fontFamily = readerFontFamily,
                                                lineHeightMultiplier = readerLineMultiplier,
                                                activeRepetitionCode = activeRepetitionCode,
                                                chapterWordFrequencyByCode = chapterWordFrequencyByCode,
                                                onClickWord = { word ->
                                                    activeQuickWord = word
                                                    activeRepetitionCode = word.strongCode.trim()
                                                },
                                                onCopyCompactAnalysis = {
                                                    onShowMessage("Análise compacta copiada.")
                                                }
                                            )
                                        }
                                    }
                                    items(state.primaryVerses, key = { "${it.translationId}_${it.bookId}_${it.chapter}_${it.verse}" }) { verse ->
                                        val highlight = state.highlightsByVerse[verse.verse]
                                        val notes = state.notesByVerse[verse.verse].orEmpty()
                                        val crossRefs = state.crossRefsByVerse[verse.verse].orEmpty()
                                        val commentaries = state.commentariesByVerse[verse.verse].orEmpty()
                                        val interlinear = state.interlinearByVerse[verse.verse].orEmpty()
                                        val secondaryVerse = state.secondaryVerses.firstOrNull { it.verse == verse.verse }
                                        val hasCommentary = commentaries.isNotEmpty()
                                        val isBookmarked = "${verse.bookId}:${verse.chapter}:${verse.verse}" in bookmarkedVerseKeys
                                        val isTtsCurrentVerse = (ttsState.isPlaying || ttsState.isPaused) &&
                                            ttsState.bookId == verse.bookId &&
                                            ttsState.chapter == verse.chapter &&
                                            ttsState.currentVerseNumber == verse.verse
                                        val isSelected = (isSplitScreen && selectedStudyVerse?.verse == verse.verse &&
                                            selectedStudyVerse.bookId == verse.bookId &&
                                            selectedStudyVerse.chapter == verse.chapter) ||
                                            (focusedTargetVerse == verse.verse) ||
                                            isTtsCurrentVerse
                                        val isMultiSelected = verse.verse in selectedVerseNums
                                        val handleVerseClick = {
                                            if (isSelectionActive) {
                                                toggleVerseSelection(verse.verse)
                                            } else {
                                                verseStudyInitialTab = 0
                                                onSelectStudyVerse(verse)
                                            }
                                        }
                                        val handleVerseOriginaisClick = {
                                            if (isSelectionActive) {
                                                toggleVerseSelection(verse.verse)
                                            } else {
                                                verseStudyInitialTab = 1
                                                onSelectStudyVerse(verse)
                                            }
                                        }
                                        val handleVerseLongClick = {
                                            toggleVerseSelection(verse.verse)
                                        }

                                        val verseTransliteration = remember(interlinear, isPrimaryOriginal, isSecondaryOriginal, mode) {
                                            if (interlinear.isNotEmpty() && (isPrimaryOriginal || (mode == ReadingMode.PARALLEL && isSecondaryOriginal))) {
                                                InterlinearCompactTextBuilder.build(interlinear)
                                                    .transliterationSequence
                                                    .takeIf { it.isNotBlank() }
                                            } else {
                                                null
                                            }
                                        }

                                        val verseActiveOccurrence = if (activeFindMatch?.verseNumber == verse.verse) {
                                            activeFindMatch.occurrenceIndexInVerse
                                        } else {
                                            null
                                        }
                                        when (mode) {
                                            ReadingMode.READING -> {
                                                if (isCleanReadingMode) {
                                                    CleanReadingVerseRow(
                                                        verse = verse,
                                                        isRtl = primaryIsRtl,
                                                        transliteration = if (isPrimaryOriginal) verseTransliteration else null,
                                                        fontSizeSp = state.preferences.fontSizeSp,
                                                        fontFamily = readerFontFamily,
                                                        lineHeightMultiplier = readerLineMultiplier,
                                                        textAlign = readerTextAlign,
                                                        highlight = highlight,
                                                        isSelected = isSelected || activeFindMatch?.verseNumber == verse.verse,
                                                        isMultiSelected = isMultiSelected,
                                                        selectionModeActive = isSelectionActive,
                                                        findQuery = effectiveFindQuery,
                                                        activeFindOccurrenceIndex = verseActiveOccurrence,
                                                        isBookmarked = isBookmarked,
                                                        notesCount = notes.size,
                                                        crossRefsCount = crossRefs.size,
                                                        hasCommentary = hasCommentary,
                                                        hasInterlinear = interlinear.isNotEmpty(),
                                                        showStudyChips = state.preferences.showVerseStudyChips,
                                                        onClick = handleVerseClick,
                                                        onClickOriginais = handleVerseOriginaisClick,
                                                        onClickTheologicalSense = handleVerseOriginaisClick,
                                                        onLongClick = handleVerseLongClick
                                                    )
                                                } else {
                                                    ReadingVerseCard(
                                                        verse = verse,
                                                        isRtl = primaryIsRtl,
                                                        transliteration = if (isPrimaryOriginal) verseTransliteration else null,
                                                        fontSizeSp = state.preferences.fontSizeSp,
                                                        fontFamily = readerFontFamily,
                                                        lineHeightMultiplier = readerLineMultiplier,
                                                        textAlign = readerTextAlign,
                                                        highlight = highlight,
                                                        isSelected = isSelected || activeFindMatch?.verseNumber == verse.verse,
                                                        isMultiSelected = isMultiSelected,
                                                        selectionModeActive = isSelectionActive,
                                                        findQuery = effectiveFindQuery,
                                                        activeFindOccurrenceIndex = verseActiveOccurrence,
                                                        isBookmarked = isBookmarked,
                                                        notesCount = notes.size,
                                                        crossRefsCount = crossRefs.size,
                                                        hasCommentary = hasCommentary,
                                                        hasInterlinear = interlinear.isNotEmpty(),
                                                        showStudyChips = state.preferences.showVerseStudyChips,
                                                        onClick = handleVerseClick,
                                                        onClickOriginais = handleVerseOriginaisClick,
                                                        onClickTheologicalSense = handleVerseOriginaisClick,
                                                        onLongClick = handleVerseLongClick
                                                    )
                                                }
                                            }
                                            ReadingMode.INTERLINEAR -> {
                                                val compactTranslationLabel = when {
                                                    isPrimaryOriginal -> null
                                                    effectivePrimaryId == "KJA" -> "KJA"
                                                    else -> primaryTrans?.shortName?.trim()?.takeIf { it.isNotEmpty() }
                                                        ?: effectivePrimaryId
                                                }
                                                InterlinearVerseCard(
                                                    verse = verse,
                                                    bookName = currentBook?.name.orEmpty(),
                                                    isHebrew = currentBook?.originalLanguage == "HEBREW",
                                                    primaryIsRtl = primaryIsRtl,
                                                    primaryTranslationLabel = compactTranslationLabel,
                                                    fontSizeSp = state.preferences.fontSizeSp,
                                                    fontFamily = readerFontFamily,
                                                    lineHeightMultiplier = readerLineMultiplier,
                                                    highlight = highlight,
                                                    isSelected = isSelected || activeFindMatch?.verseNumber == verse.verse,
                                                    isMultiSelected = isMultiSelected,
                                                    findQuery = effectiveFindQuery,
                                                    activeFindOccurrenceIndex = verseActiveOccurrence,
                                                    words = interlinear,
                                                    compactMode = state.preferences.interlinearCompactMode,
                                                    grammarColorsEnabled = state.preferences.interlinearGrammarColors,
                                                    showTranslit = state.preferences.interlinearShowTranslit,
                                                    showMorphTags = state.preferences.interlinearShowMorphTags,
                                                    activeRepetitionCode = activeRepetitionCode,
                                                    chapterWordFrequencyByCode = chapterWordFrequencyByCode,
                                                    isInterlinearLoading = !state.isBookInterlinearReady,
                                                    notesCount = notes.size,
                                                    crossRefsCount = crossRefs.size,
                                                    hasCommentary = hasCommentary,
                                                    onClickVerse = handleVerseClick,
                                                    onClickTheologicalSense = handleVerseOriginaisClick,
                                                    onLongClickVerse = handleVerseLongClick,
                                                    onClickWord = { word ->
                                                        activeQuickWord = word
                                                        activeRepetitionCode = word.strongCode.trim()
                                                    },
                                                    onCopyCompactAnalysis = {
                                                        onShowMessage("Análise compacta copiada.")
                                                    }
                                                )
                                            }
                                            ReadingMode.PARALLEL -> {
                                                ParallelVerseCard(
                                                    verse = verse,
                                                    secondaryVerse = secondaryVerse,
                                                    primaryLabel = primaryTrans?.shortName ?: "Principal",
                                                    secondaryLabel = secondaryTrans?.shortName ?: "Original",
                                                    primaryIsRtl = primaryIsRtl,
                                                    secondaryIsRtl = secondaryTrans?.language == "he",
                                                    primaryTransliteration = if (isPrimaryOriginal) verseTransliteration else null,
                                                    secondaryTransliteration = if (isSecondaryOriginal) verseTransliteration else null,
                                                    fontSizeSp = state.preferences.fontSizeSp,
                                                    fontFamily = readerFontFamily,
                                                    lineHeightMultiplier = readerLineMultiplier,
                                                    textAlign = readerTextAlign,
                                                    highlight = highlight,
                                                    isSelected = isSelected || activeFindMatch?.verseNumber == verse.verse,
                                                    isMultiSelected = isMultiSelected,
                                                    findQuery = effectiveFindQuery,
                                                    activeFindOccurrenceIndex = verseActiveOccurrence,
                                                    notesCount = notes.size,
                                                    hasCommentary = hasCommentary,
                                                    onClickVerse = handleVerseClick,
                                                    onClickTheologicalSense = handleVerseOriginaisClick,
                                                    onLongClickVerse = handleVerseLongClick
                                                )
                                            }
                                        }
                                    }
                                }

                                item(key = "chapter_footer_toolbar") {
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp, bottom = 20.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                        ),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            // 1. Mark Chapter Read Button
                                            Surface(
                                                onClick = { onToggleChapterRead(!isCurrentChapterRead) },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isCurrentChapterRead) {
                                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainer
                                                },
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isCurrentChapterRead) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("toggle_chapter_read_card")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isCurrentChapterRead) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                        contentDescription = null,
                                                        tint = if (isCurrentChapterRead) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = if (isCurrentChapterRead) {
                                                                "Capítulo concluído ✓"
                                                            } else {
                                                                "Marcar ${currentBook?.name ?: "capítulo"} ${state.preferences.chapter} como lido"
                                                            },
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = if (isCurrentChapterRead) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(
                                                            text = if (isCurrentChapterRead) {
                                                                "Contabilizado no seu progresso bíblico e planos de leitura."
                                                            } else {
                                                                "Atualiza seu progresso dos 1.189 capítulos e sequência diária."
                                                            },
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }

                                            // 2. Chapter Study & Navigation Tools Row (Panorama, Comparar, Favoritar, Histórico)
                                            Text(
                                                text = "FERRAMENTAS DO CAPÍTULO",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    onClick = {
                                                        panoramaInitialBookId = state.preferences.bookId
                                                        panoramaInitialTab = 0
                                                        showPanoramaSheet = true
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("open_panorama_button")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.AutoStories,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = if (BookPanoramaAndHarmonyCatalog.isGospelBook(state.preferences.bookId)) {
                                                                "Panorama & Harm."
                                                            } else {
                                                                "Panorama do Livro"
                                                            },
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }

                                                Surface(
                                                    onClick = onOpenChapterComparator,
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("open_comparator_button")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center
                                                    ) {
                                                        Icon(
                                                            Icons.AutoMirrored.Rounded.CompareArrows,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.secondary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = "Comparar Versões",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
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
                                                Surface(
                                                    onClick = {
                                                        onToggleBookmark(
                                                            state.preferences.bookId,
                                                            state.preferences.chapter,
                                                            0,
                                                            "${currentBook?.name ?: "Capítulo"} ${state.preferences.chapter}"
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (isCurrentChapterBookmarked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isCurrentChapterBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_chapter_bookmark_button")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isCurrentChapterBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                            contentDescription = null,
                                                            tint = if (isCurrentChapterBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = if (isCurrentChapterBookmarked) "Capítulo Favorito" else "Favoritar Cap.",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (isCurrentChapterBookmarked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }

                                                Surface(
                                                    onClick = onHistoryBack,
                                                    enabled = historyNavState.canGoBack,
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    modifier = Modifier.testTag("history_back_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                        contentDescription = "Voltar histórico",
                                                        tint = if (historyNavState.canGoBack) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp).size(16.dp)
                                                    )
                                                }

                                                Surface(
                                                    onClick = onOpenHistorySheet,
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    modifier = Modifier.testTag("open_history_sheet_button")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.History,
                                                            contentDescription = "Histórico",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Text(
                                                            text = "Histórico",
                                                            style = MaterialTheme.typography.labelMedium
                                                        )
                                                    }
                                                }

                                                Surface(
                                                    onClick = onHistoryForward,
                                                    enabled = historyNavState.canGoForward,
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    modifier = Modifier.testTag("history_forward_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                        contentDescription = "Avançar histórico",
                                                        tint = if (historyNavState.canGoForward) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp).size(16.dp)
                                                    )
                                                }
                                            }

                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                            // 3. Prev / Next Chapter Navigation Row
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { onNavigateAdjacentChapter(false) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("prev_chapter_button")
                                                ) {
                                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Cap. Anterior")
                                                }
                                                Button(
                                                    onClick = { onNavigateAdjacentChapter(true) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("next_chapter_button")
                                                ) {
                                                    Text("Próximo Cap.")
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            }
                        }
                    }

                    // Persistent Floating Bottom Chapter Navigation & Fullscreen Pill + Offline TTS Mini-Player
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedVisibility(
                            visible = ttsState.isMiniPlayerVisible,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut()
                        ) {
                            ChapterTtsMiniPlayerBar(
                                ttsState = ttsState,
                                onPlayPause = {
                                    if (ttsState.isPlaying) onPauseTts() else onResumeTts()
                                },
                                onPreviousVerse = onPreviousTtsVerse,
                                onNextVerse = onNextTtsVerse,
                                onCycleRate = onCycleTtsRate,
                                onOpenAudioSettings = onOpenAudioSettings,
                                onStop = onStopTts
                            )
                        }

                        AnimatedVisibility(
                            visible = state.primaryVerses.isNotEmpty() && selectedVerses.isEmpty() && showFloatingNavigator,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut()
                        ) {
                            FloatingChapterNavigatorPill(
                                bookName = currentBook?.name ?: "João",
                                chapter = state.preferences.chapter,
                                isFullscreen = isFullscreenReading,
                                onPreviousChapter = { onNavigateAdjacentChapter(false) },
                                onNextChapter = { onNavigateAdjacentChapter(true) },
                                onOpenBookPicker = { showBookPicker = true },
                                onOpenFontSheet = { showFontSheet = true },
                                onToggleFullscreen = onToggleFullscreenReading
                            )
                        }
                    }
                }

                // Permanent Docked Side Study Pane on Tablets & Landscape (>= 700.dp)
                if (isSplitScreen) {
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .weight(0.43f)
                            .fillMaxHeight()
                            .testTag("reader_split_study_pane")
                    ) {
                        when {
                            strongSheet != null -> {
                                StrongExegesisPanelContent(
                                    detail = strongSheet,
                                    booksById = booksById,
                                    outlines = outlines,
                                    onJumpToOccurrence = { bId, ch, v ->
                                        onDismissStrongSheet()
                                        onSelectPassage(bId, ch, v)
                                    },
                                    onSendTermToOutline = { outlineId ->
                                        val word = strongSheet.clickedWord
                                        val entry = strongSheet.entry
                                        val summary = buildString {
                                            append("**${entry?.lemma ?: word?.originalText ?: strongSheet.code}** (`${strongSheet.code}`)")
                                            if (entry != null) append(" — *${entry.transliteration}*: ${entry.shortDef}")
                                        }
                                        onSendVerseToOutline(
                                            outlineId,
                                            word?.bookId ?: state.preferences.bookId,
                                            word?.chapter ?: state.preferences.chapter,
                                            word?.verse ?: 1,
                                            summary,
                                            strongSheet.code
                                        )
                                    },
                                    onSendTheologicalSenseToOutline = { outlineId, sense ->
                                        val word = strongSheet.clickedWord
                                        val entry = strongSheet.entry
                                        onSendStrongSenseToOutline(
                                            outlineId,
                                            strongSheet.code,
                                            entry?.lemma ?: word?.lemma ?: word?.originalText ?: strongSheet.code,
                                            entry?.transliteration ?: word?.transliteration.orEmpty(),
                                            sense,
                                            word?.bookId ?: state.preferences.bookId,
                                            word?.chapter ?: state.preferences.chapter,
                                            word?.verse ?: 1
                                        )
                                    },
                                    onSelectStrongCode = onInspectStrongCode,
                                    onFilterByBook = onFilterStrongByBook,
                                    onRetryTranslate = onRetryTranslateStrong,
                                    isFavorite = EmetRepository.canonicalStrongCode(strongSheet.code) in state.preferences.favoriteStrongCodes,
                                    onToggleFavorite = { onToggleFavoriteStrong(strongSheet.code) },
                                    onNavigateTrailTo = onNavigateStrongTrailTo,
                                    onCompareStrong = onCompareStrong,
                                    onCreateVideoFromStrong = onCreateVideoFromStrong?.let { cb ->
                                        { cb(strongSheet) }
                                    },
                                    onShowMessage = onShowMessage,
                                    onClosePanel = onDismissStrongSheet
                                )
                            }
                            selectedStudyVerse != null -> {
                                val verseBmKey = "${selectedStudyVerse.bookId}:${selectedStudyVerse.chapter}:${selectedStudyVerse.verse}"
                                VerseStudyPanelContent(
                                    verse = selectedStudyVerse,
                                    book = currentBook,
                                    booksById = booksById,
                                    currentHighlight = state.highlightsByVerse[selectedStudyVerse.verse],
                                    notes = state.notesByVerse[selectedStudyVerse.verse].orEmpty(),
                                    crossRefs = state.crossRefsByVerse[selectedStudyVerse.verse].orEmpty(),
                                    commentaries = state.commentariesByVerse[selectedStudyVerse.verse].orEmpty(),
                                    resolvedCommentaries = state.commentaryContextByVerse[selectedStudyVerse.verse].orEmpty(),
                                    versionComparisons = selectedVerseVersions,
                                    outlines = outlines,
                                    onSetHighlight = { theme ->
                                        onSetHighlight(selectedStudyVerse.bookId, selectedStudyVerse.chapter, selectedStudyVerse.verse, theme)
                                    },
                                    onSaveNote = onSaveNote,
                                    onDeleteNote = onDeleteNote,
                                    onJumpToPassage = { bId, ch, v -> onSelectPassage(bId, ch, v) },
                                    onSendToOutline = { outlineId ->
                                        onSendVerseToOutline(
                                            outlineId,
                                            selectedStudyVerse.bookId,
                                            selectedStudyVerse.chapter,
                                            selectedStudyVerse.verse,
                                            selectedStudyVerse.text,
                                            null
                                        )
                                    },
                                    onSendComparisonToOutline = { outlineId ->
                                        onSendComparisonToOutline(
                                            outlineId,
                                            selectedStudyVerse.bookId,
                                            selectedStudyVerse.chapter,
                                            selectedStudyVerse.verse,
                                            selectedVerseVersions
                                        )
                                    },
                                    onSendCommentaryToOutline = { outlineId, comm ->
                                        onSendCommentaryToOutline(
                                            outlineId,
                                            selectedStudyVerse.bookId,
                                            selectedStudyVerse.chapter,
                                            selectedStudyVerse.verse,
                                            comm
                                        )
                                    },
                                    onSendAllCommentariesToOutline = { outlineId, comms ->
                                        onSendAllCommentariesToOutline(
                                            outlineId,
                                            selectedStudyVerse.bookId,
                                            selectedStudyVerse.chapter,
                                            selectedStudyVerse.verse,
                                            comms
                                        )
                                    },
                                    onSendSynthesisToOutline = { outlineId, sense, words ->
                                        onSendSynthesisToOutline(
                                            outlineId,
                                            selectedStudyVerse.bookId,
                                            selectedStudyVerse.chapter,
                                            selectedStudyVerse.verse,
                                            sense,
                                            words,
                                            selectedStudyVerse.text
                                        )
                                    },
                                    onSendCrossRefToOutline = { outlineId, bId, ch, v, preview ->
                                        onSendVerseToOutline(outlineId, bId, ch, v, preview, null)
                                    },
                                    isTranslatingStudy = isTranslatingStudy,
                                    isBookmarked = verseBmKey in bookmarkedVerseKeys,
                                    interlinearWords = state.interlinearByVerse[selectedStudyVerse.verse].orEmpty(),
                                    isInterlinearLoading = !state.isBookInterlinearReady,
                                    initialTab = verseStudyInitialTab,
                                    onInspectWord = onInspectWord,
                                    onOpenInterlinearMode = {
                                        onSelectReadingMode(ReadingMode.INTERLINEAR)
                                    },
                                    onToggleBookmark = {
                                        onToggleBookmark(
                                            selectedStudyVerse.bookId,
                                            selectedStudyVerse.chapter,
                                            selectedStudyVerse.verse,
                                            selectedStudyVerse.text.take(80)
                                        )
                                    },
                                    onRetryTranslateStudy = onRetryTranslateStudy,
                                    onResolveStrongImageInfo = onResolveStrongImageInfo,
                                    crossRefVerseTexts = selectedVerseCrossRefTexts,
                                    availableBooks = state.books,
                                    onResolveBaseVerseForStudio = onResolveBaseVerseForStudio,
                                    imageStudioPrefs = state.preferences.imageStudio,
                                    onSaveImageStudioPrefs = onSaveImageStudioPrefs,
                                    onShowMessage = onShowMessage,
                                    onProjectVerseToLumina = {
                                        onProjectVersesToLumina(listOf(selectedStudyVerse))
                                    },
                                    onProjectCrossRefToLumina = { refLabel ->
                                        onProjectReferenceToLumina(refLabel)
                                    },
                                    allNotes = allNotes,
                                    onInspectStrongCode = onInspectStrongCode,
                                    onOpenOutline = onOpenOutline,
                                    onClosePanel = onDismissStudyVerse
                                )
                            }
                            else -> {
                                ChapterStudySummaryPane(
                                    state = state,
                                    onSelectVerse = onSelectStudyVerse
                                )
                            }
                        }
                    }
                }
            }

            // Pinned Multi-Verse Share & Action Bar (Projetar, WhatsApp, Copy, Share, Send to Outline)
            AnimatedVisibility(
                visible = selectedVerses.isNotEmpty(),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                val transShortName = primaryTrans?.shortName ?: "Bíblia"
                val rangeHeader = VerseShareFormatter.formatReferenceHeader(
                    verses = selectedVerses,
                    booksById = booksById,
                    translationShortName = transShortName
                )
                MultiVerseSelectionBar(
                    selectedCount = selectedVerses.size,
                    totalInChapter = state.primaryVerses.size,
                    referenceSummary = rangeHeader,
                    onSelectAll = {
                        selectedVerseNums = state.primaryVerses.map { it.verse }.toSet()
                        multiSelectMode = true
                    },
                    onClear = { clearSelection() },
                    onShareWhatsApp = {
                        onShareVersesWhatsApp(selectedVerses, transShortName)
                        clearSelection()
                    },
                    onCopy = {
                        onCopyVerses(selectedVerses, transShortName)
                        clearSelection()
                    },
                    onShareGeneric = {
                        onShareVersesGeneric(selectedVerses, transShortName)
                        clearSelection()
                    },
                    onOpenImageStudio = {
                        imageStudioDailyShowcase = null
                        imageStudioVerses = selectedVerses.toList()
                        clearSelection()
                    },
                    onSendToOutline = {
                        showMultiSendOutlineDialog = true
                    },
                    onProjectLumina = {
                        onProjectVersesToLumina(selectedVerses.toList())
                        clearSelection()
                    }
                )
            }

            if (!isFullscreenReading) {
                LuminaLiveControlBar(
                    state = luminaState,
                    onCommand = onSendLuminaCommand,
                    onOpenConnectDialog = onOpenLuminaConnect,
                    onToggleExpanded = onToggleLuminaRemoteBar,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        if (imageStudioVerses.isNotEmpty()) {
            val targetVerse = imageStudioVerses.first()
            val targetBook = booksById[targetVerse.bookId] ?: currentBook
            val targetInterlinear = if (
                targetVerse.bookId == state.preferences.bookId &&
                targetVerse.chapter == state.preferences.chapter
            ) {
                state.interlinearByVerse[targetVerse.verse].orEmpty()
            } else {
                emptyList()
            }
            val targetCommentaries = if (
                targetVerse.bookId == state.preferences.bookId &&
                targetVerse.chapter == state.preferences.chapter
            ) {
                state.commentariesByVerse[targetVerse.verse].orEmpty()
            } else {
                emptyList()
            }
            val presetStrong = imageStudioDailyShowcase?.let { dv ->
                StrongImageInfo(
                    strongCode = dv.strongCode,
                    originalText = dv.originalWord,
                    transliteration = dv.transliteration,
                    gloss = dv.originalMeaning,
                    shortExplanation = dv.originalMeaning,
                    contextUsage = "Destaque exegético: ${dv.referenceLabel}",
                    theologicalSense = dv.reflectionPt
                )
            }
            VerseImageStudioSheet(
                verse = targetVerse,
                verses = imageStudioVerses,
                book = targetBook,
                interlinearWords = targetInterlinear,
                commentaries = targetCommentaries,
                presetStrongInfo = presetStrong,
                onLoadVerseInterlinear = onLoadInterlinearForVerse,
                onResolveStrongInfo = onResolveStrongImageInfo,
                availableBooks = state.books,
                onResolveBaseVerse = onResolveBaseVerseForStudio,
                initialStudioPrefs = state.preferences.imageStudio,
                onPersistStudioPrefs = onSaveImageStudioPrefs,
                onShowMessage = onShowMessage,
                onDismiss = {
                    imageStudioVerses = emptyList()
                    imageStudioDailyShowcase = null
                }
            )
        }

        // 3-Step Book -> Chapter -> Verse Picker Sheet
        if (showBookPicker) {
            BookChapterVersePickerSheet(
                books = state.books,
                currentBookId = state.preferences.bookId,
                currentChapter = state.preferences.chapter,
                completedChaptersSet = completedChaptersSet,
                onSelectPassage = { bId, ch, v ->
                    showBookPicker = false
                    onSelectPassage(bId, ch, v)
                },
                onOpenPanoramaForBook = { bookId ->
                    panoramaInitialBookId = bookId
                    panoramaInitialTab = 0
                    showPanoramaSheet = true
                },
                onDismiss = { showBookPicker = false }
            )
        }

        // Exegetical Panorama of the 66 Books & 4-Gospel Harmony Sheet
        if (showPanoramaSheet) {
            BookPanoramaAndHarmonySheet(
                books = state.books,
                initialBookId = panoramaInitialBookId,
                currentChapter = state.preferences.chapter,
                initialTab = panoramaInitialTab,
                onJumpToPassage = { bId, ch, v ->
                    showPanoramaSheet = false
                    onSelectPassage(bId, ch, v)
                },
                onDismiss = { showPanoramaSheet = false }
            )
        }

        // Primary Translation Switcher Sheet
        if (showTranslationPicker) {
            TranslationPickerSheet(
                translations = state.translations,
                selectedId = effectivePrimaryId,
                isOldTestament = (currentBook?.testament ?: "NT") == "AT",
                onSelect = { id ->
                    showTranslationPicker = false
                    onSelectPrimaryTranslation(id)
                },
                onDismiss = { showTranslationPicker = false }
            )
        }

        // Reading Comfort Studio Sheet (Typography, Margins, Alignment, Layout, Theme & Voice)
        if (showFontSheet) {
            ReadingComfortBottomSheet(
                preferences = state.preferences,
                activeVoiceLabel = ttsState.activeEngineLabel,
                onOpenVoiceSettings = {
                    showFontSheet = false
                    onOpenAudioSettings()
                },
                onSetFontSize = { size ->
                    onSetFontSize(size)
                },
                onSelectFontStyle = onSelectFontStyle,
                onSelectLineSpacing = onSelectLineSpacing,
                onSelectTextAlignment = onSelectTextAlignment,
                onSelectHorizontalMargin = onSelectHorizontalMargin,
                onSelectLayoutStyle = onSelectLayoutStyle,
                onSetShowVerseStudyChips = onSetShowVerseStudyChips,
                onSetKeepScreenOn = onSetKeepReaderScreenOn,
                onSelectTheme = onSelectAppTheme,
                onUpdateVerseOfDayNotification = onUpdateVerseOfDayNotification,
                onShowMessage = onShowMessage,
                onDismiss = { showFontSheet = false }
            )
        }

        // Mobile-only Modal Bottom Sheets (on >= 700.dp these render in the docked side pane instead)
        if (!isSplitScreen) {
            selectedStudyVerse?.let { verse ->
                VerseStudySheet(
                    verse = verse,
                    book = currentBook,
                    booksById = booksById,
                    currentHighlight = state.highlightsByVerse[verse.verse],
                    notes = state.notesByVerse[verse.verse].orEmpty(),
                    crossRefs = state.crossRefsByVerse[verse.verse].orEmpty(),
                    commentaries = state.commentariesByVerse[verse.verse].orEmpty(),
                    resolvedCommentaries = state.commentaryContextByVerse[verse.verse].orEmpty(),
                    versionComparisons = selectedVerseVersions,
                    outlines = outlines,
                    onSetHighlight = { theme -> onSetHighlight(verse.bookId, verse.chapter, verse.verse, theme) },
                    onSaveNote = onSaveNote,
                    onDeleteNote = onDeleteNote,
                    onJumpToPassage = { bId, ch, v ->
                        onDismissStudyVerse()
                        onSelectPassage(bId, ch, v)
                    },
                    onSendToOutline = { outlineId ->
                        onSendVerseToOutline(outlineId, verse.bookId, verse.chapter, verse.verse, verse.text, null)
                        onDismissStudyVerse()
                    },
                    onSendComparisonToOutline = { outlineId ->
                        onSendComparisonToOutline(outlineId, verse.bookId, verse.chapter, verse.verse, selectedVerseVersions)
                        onDismissStudyVerse()
                    },
                    onSendCommentaryToOutline = { outlineId, comm ->
                        onSendCommentaryToOutline(outlineId, verse.bookId, verse.chapter, verse.verse, comm)
                    },
                    onSendAllCommentariesToOutline = { outlineId, comms ->
                        onSendAllCommentariesToOutline(outlineId, verse.bookId, verse.chapter, verse.verse, comms)
                    },
                    onSendSynthesisToOutline = { outlineId, sense, words ->
                        onSendSynthesisToOutline(outlineId, verse.bookId, verse.chapter, verse.verse, sense, words, verse.text)
                    },
                    onSendCrossRefToOutline = { outlineId, bId, ch, v, preview ->
                        onSendVerseToOutline(outlineId, bId, ch, v, preview, null)
                        onDismissStudyVerse()
                    },
                    isTranslatingStudy = isTranslatingStudy,
                    isBookmarked = "${verse.bookId}:${verse.chapter}:${verse.verse}" in bookmarkedVerseKeys,
                    interlinearWords = state.interlinearByVerse[verse.verse].orEmpty(),
                    isInterlinearLoading = !state.isBookInterlinearReady,
                    initialTab = verseStudyInitialTab,
                    onInspectWord = onInspectWord,
                    onOpenInterlinearMode = {
                        onDismissStudyVerse()
                        onSelectReadingMode(ReadingMode.INTERLINEAR)
                    },
                    onToggleBookmark = {
                        onToggleBookmark(verse.bookId, verse.chapter, verse.verse, verse.text.take(80))
                    },
                    onRetryTranslateStudy = onRetryTranslateStudy,
                    onResolveStrongImageInfo = onResolveStrongImageInfo,
                    crossRefVerseTexts = selectedVerseCrossRefTexts,
                    availableBooks = state.books,
                    onResolveBaseVerseForStudio = onResolveBaseVerseForStudio,
                    imageStudioPrefs = state.preferences.imageStudio,
                    onSaveImageStudioPrefs = onSaveImageStudioPrefs,
                    onShowMessage = onShowMessage,
                    onProjectVerseToLumina = {
                        onProjectVersesToLumina(listOf(verse))
                    },
                    onProjectCrossRefToLumina = { refLabel ->
                        onProjectReferenceToLumina(refLabel)
                    },
                    allNotes = allNotes,
                    onInspectStrongCode = { code ->
                        onDismissStudyVerse()
                        onInspectStrongCode(code)
                    },
                    onOpenOutline = onOpenOutline?.let { openOutlineFn ->
                        { outlineItem ->
                            onDismissStudyVerse()
                            openOutlineFn(outlineItem)
                        }
                    },
                    onDismiss = onDismissStudyVerse
                )
            }

            strongSheet?.let { detail ->
                StrongExegesisSheet(
                    detail = detail,
                    booksById = booksById,
                    outlines = outlines,
                    onJumpToOccurrence = { bId, ch, v ->
                        onDismissStrongSheet()
                        onSelectPassage(bId, ch, v)
                    },
                    onSendTermToOutline = { outlineId ->
                        val word = detail.clickedWord
                        val entry = detail.entry
                        val summary = buildString {
                            append("**${entry?.lemma ?: word?.originalText ?: detail.code}** (`${detail.code}`)")
                            if (entry != null) append(" — *${entry.transliteration}*: ${entry.shortDef}")
                        }
                        onSendVerseToOutline(
                            outlineId,
                            word?.bookId ?: state.preferences.bookId,
                            word?.chapter ?: state.preferences.chapter,
                            word?.verse ?: 1,
                            summary,
                            detail.code
                        )
                        onDismissStrongSheet()
                    },
                    onSendTheologicalSenseToOutline = { outlineId, sense ->
                        val word = detail.clickedWord
                        val entry = detail.entry
                        onSendStrongSenseToOutline(
                            outlineId,
                            detail.code,
                            entry?.lemma ?: word?.lemma ?: word?.originalText ?: detail.code,
                            entry?.transliteration ?: word?.transliteration.orEmpty(),
                            sense,
                            word?.bookId ?: state.preferences.bookId,
                            word?.chapter ?: state.preferences.chapter,
                            word?.verse ?: 1
                        )
                    },
                    onSelectStrongCode = onInspectStrongCode,
                    onFilterByBook = onFilterStrongByBook,
                    onRetryTranslate = onRetryTranslateStrong,
                    isFavorite = EmetRepository.canonicalStrongCode(detail.code) in state.preferences.favoriteStrongCodes,
                    onToggleFavorite = { onToggleFavoriteStrong(detail.code) },
                    onNavigateTrailTo = onNavigateStrongTrailTo,
                    onCompareStrong = onCompareStrong,
                    onCreateVideoFromStrong = onCreateVideoFromStrong?.let { cb ->
                        { cb(detail) }
                    },
                    onShowMessage = onShowMessage,
                    onDismiss = onDismissStrongSheet
                )
            }

            activeQuickWord?.let { word ->
                InterlinearWordQuickCardDialog(
                    word = word,
                    isHebrew = currentBook?.originalLanguage == "HEBREW",
                    grammarColorsEnabled = state.preferences.interlinearGrammarColors,
                    repetitionsInChapter = activeWordOccurrences,
                    onSelectOccurrenceVerse = { vNum ->
                        activeQuickWord = null
                        queueLocalVerseScroll(state.preferences.bookId, state.preferences.chapter, vNum)
                    },
                    onOpenStrongLexicon = {
                        activeQuickWord = null
                        onInspectWord(word)
                    },
                    onCopyAnalysis = { _ ->
                        onShowMessage("Análise morfológica copiada.")
                    },
                    onDismiss = { activeQuickWord = null }
                )
            }
        }

        // Dialog to send multiple selected verses to an existing sermon outline's Caixinha
        if (showMultiSendOutlineDialog && selectedVerses.isNotEmpty()) {
            val refHeader = VerseShareFormatter.formatReferenceHeader(
                verses = selectedVerses,
                booksById = booksById,
                translationShortName = primaryTrans?.shortName
            )
            AlertDialog(
                onDismissRequest = { showMultiSendOutlineDialog = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                title = {
                    Text(
                        text = "Enviar para Caixinha do Esboço",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "Passagem selecionada: $refHeader",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (outlines.isEmpty()) {
                            Text(
                                text = "Nenhum esboço criado ainda. Crie um na aba Esboços para enviar versículos diretamente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            outlines.forEach { item ->
                                OutlinedButton(
                                    onClick = {
                                        onSendMultipleVersesToOutline(item.outline.id, selectedVerses)
                                        showMultiSendOutlineDialog = false
                                        clearSelection()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = item.outline.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showMultiSendOutlineDialog = false }) {
                        Text("Fechar")
                    }
                }
            )
        }
    }
}

@Composable
private fun MultiVerseSelectionBar(
    selectedCount: Int,
    totalInChapter: Int,
    referenceSummary: String,
    onSelectAll: () -> Unit,
    onClear: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onCopy: () -> Unit,
    onShareGeneric: () -> Unit,
    onOpenImageStudio: () -> Unit,
    onSendToOutline: () -> Unit,
    onProjectLumina: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("multi_verse_action_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$selectedCount versículo(s) selecionado(s)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = referenceSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (selectedCount < totalInChapter) {
                        TextButton(
                            onClick = onSelectAll,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("select_all_verses_button")
                        ) {
                            Text("Todos", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.testTag("clear_multi_select_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Limpar seleção",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenImageStudio,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 44.dp)
                        .testTag("multi_bar_open_image_studio_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Arte 9:16",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onShareWhatsApp,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1B8A4B),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 44.dp)
                        .testTag("share_whatsapp_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "WhatsApp",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }

                FilledTonalButton(
                    onClick = onCopy,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(0.95f)
                        .heightIn(min = 44.dp)
                        .testTag("copy_verses_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copiar", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }

                FilledTonalButton(
                    onClick = onSendToOutline,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(0.95f)
                        .heightIn(min = 44.dp)
                        .testTag("send_multi_to_outline_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Esboço", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }

                IconButton(
                    onClick = onShareGeneric,
                    modifier = Modifier.testTag("share_generic_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Compartilhar em outro aplicativo",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            FilledTonalButton(
                onClick = onProjectLumina,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("multi_bar_project_lumina_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cast,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Projetar no Lumina",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChapterStudySummaryPane(
    state: ReaderUiState,
    onSelectVerse: (BibleVerse) -> Unit
) {
    val bookName = state.currentBook?.name ?: "Capítulo"
    val totalComments = state.commentariesByVerse.values.flatten().distinctBy { it.id }.size
    val totalCrossRefs = state.crossRefsByVerse.values.sumOf { it.size }
    val totalNotes = state.notesByVerse.values.sumOf { it.size }
    val totalInterlinear = state.interlinearByVerse.values.sumOf { it.size }
    val richVerses = remember(state.primaryVerses, state.commentariesByVerse, state.notesByVerse, state.crossRefsByVerse) {
        state.primaryVerses.filter { v ->
            state.commentariesByVerse[v.verse].orEmpty().isNotEmpty() ||
                state.notesByVerse[v.verse].orEmpty().isNotEmpty() ||
                state.crossRefsByVerse[v.verse].orEmpty().isNotEmpty()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "PAINEL DE ESTUDO · TELA DIVIDIDA",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary
        )
        Text(
            text = "$bookName ${state.preferences.chapter}",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Toque em qualquer versículo à esquerda para abrir anotações, comparativo em todas as versões, comentários teológicos e referências cruzadas aqui ao lado. No modo Interlinear, toque em qualquer palavra hebraica ou grega para abrir o léxico Strong completo.",
            style = MaterialTheme.typography.bodySmall,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallMetaChip("$totalInterlinear palavras originais", MaterialTheme.colorScheme.primary)
            SmallMetaChip("$totalComments comentários", MaterialTheme.colorScheme.secondary)
            SmallMetaChip("$totalCrossRefs referências", MaterialTheme.colorScheme.tertiary)
            SmallMetaChip("$totalNotes anotações", MaterialTheme.colorScheme.primary)
        }

        if (richVerses.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "Versículos com estudo neste capítulo",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            richVerses.take(10).forEach { verse ->
                val cCount = state.commentariesByVerse[verse.verse].orEmpty().size
                val nCount = state.notesByVerse[verse.verse].orEmpty().size
                val rCount = state.crossRefsByVerse[verse.verse].orEmpty().size
                Surface(
                    onClick = { onSelectVerse(verse) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$bookName ${verse.chapter}:${verse.verse}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = buildList {
                                    if (cCount > 0) add("$cCount com.")
                                    if (rCount > 0) add("$rCount ref.")
                                    if (nCount > 0) add("$nCount nota")
                                }.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Text(
                            text = verse.text,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TranslationPickerSheet(
    translations: List<BibleTranslation>,
    selectedId: String,
    isOldTestament: Boolean,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val preferredOrder = listOf("KJF", "NVI", "NVT", "ARA", "ARC", "ACF", "KJA", "NAA", "NTLH", "AA")
    val portugueseVersions = translations
        .filter { !it.isOriginal }
        .sortedBy { trans ->
            val idx = preferredOrder.indexOf(trans.id.uppercase())
            if (idx >= 0) idx else 100
        }
    val originalVersions = translations
        .filter { it.isOriginal }
        .sortedBy { trans ->
            when {
                isOldTestament && trans.id == EmetSeedCatalog.WLC_ID -> 0
                !isOldTestament && trans.id == EmetSeedCatalog.SBLGNT_ID -> 0
                else -> 1
            }
        }

    FullScreenModalSurface(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Versões da Bíblia e Originais",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_translation_picker_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar seletor de versões")
                }
            }
            Text(
                "Escolha entre 10 traduções da Bíblia em português ou os textos originais em hebraico e grego.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("TRADUÇÕES EM PORTUGUÊS (${portugueseVersions.size})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            portugueseVersions.forEach { trans ->
                TranslationOptionRow(
                    translation = trans,
                    selected = trans.id == selectedId,
                    onClick = { onSelect(trans.id) }
                )
            }

            if (originalVersions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "TEXTOS ORIGINAIS (HEBRAICO AT & GREGO NT)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                originalVersions.forEach { trans ->
                    TranslationOptionRow(
                        translation = trans,
                        selected = trans.id == selectedId,
                        onClick = { onSelect(trans.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TranslationOptionRow(
    translation: BibleTranslation,
    selected: Boolean,
    onClick: () -> Unit
) {
    val badgeLabel = if (translation.verseCount > 0) {
        "${translation.verseCount} versículos"
    } else {
        "Disponível ao tocar"
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pick_translation_${translation.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = translation.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${translation.shortName} · ${translation.sourceLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selecionada",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ParallelTranslationBar(
    translations: List<BibleTranslation>,
    isOldTestament: Boolean,
    primaryId: String,
    secondaryId: String,
    onSelectTranslations: (String, String) -> Unit
) {
    val compatible = remember(translations, isOldTestament, primaryId) {
        translations.filter { trans ->
            if (trans.id == primaryId) return@filter false
            when (trans.id) {
                EmetSeedCatalog.WLC_ID -> isOldTestament
                EmetSeedCatalog.SBLGNT_ID -> !isOldTestament
                else -> true
            }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "Comparar:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(compatible, key = { it.id }) { trans ->
                FilterChip(
                    selected = trans.id == secondaryId,
                    onClick = { onSelectTranslations(primaryId, trans.id) },
                    label = { Text(trans.shortName, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                )
            }
        }
    }
}

@Composable
private fun ChapterHeaderBanner(
    book: BibleBook?,
    chapter: Int,
    translationLabel: String,
    mode: ReadingMode,
    isCurrentChapterRead: Boolean = false,
    interlinearCompactMode: Boolean = false,
    onToggleInterlinearCompactMode: () -> Unit = {},
    interlinearGrammarColors: Boolean = true,
    onToggleInterlinearGrammarColors: () -> Unit = {},
    interlinearShowTranslit: Boolean = true,
    onToggleInterlinearShowTranslit: () -> Unit = {},
    interlinearShowMorphTags: Boolean = true,
    onToggleInterlinearShowMorphTags: () -> Unit = {},
    activeRepetitionCode: String? = null,
    activeRepetitionCount: Int = 0,
    onClearRepetitionHighlight: () -> Unit = {},
    isFindInChapterOpen: Boolean = false,
    onToggleFindInChapter: () -> Unit = {},
    onOpenPanorama: () -> Unit = {}
) {
    val origLangLabel = if (book?.originalLanguage == "HEBREW") {
        "Hebraico (WLC)"
    } else {
        "Grego (SBLGNT)"
    }
    Column(modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${book?.name ?: "João"} $chapter",
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${book?.testament ?: "NT"} · $translationLabel · $origLangLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isCurrentChapterRead) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "✓ Lido",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onToggleFindInChapter,
                    modifier = Modifier.testTag("chapter_banner_find_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FindInPage,
                        contentDescription = "Localizar palavra neste capítulo",
                        tint = if (isFindInChapterOpen) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Surface(
                    onClick = onOpenPanorama,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AutoStories,
                            contentDescription = "Panorama do livro",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Panorama",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        if (mode == ReadingMode.INTERLINEAR) {
            Spacer(modifier = Modifier.height(8.dp))
            InterlinearQuickControlBar(
                grammarColorsEnabled = interlinearGrammarColors,
                onToggleGrammarColors = onToggleInterlinearGrammarColors,
                showTransliteration = interlinearShowTranslit,
                onToggleTransliteration = onToggleInterlinearShowTranslit,
                showMorphologyTags = interlinearShowMorphTags,
                onToggleMorphologyTags = onToggleInterlinearShowMorphTags,
                compactMode = interlinearCompactMode,
                onToggleCompactMode = onToggleInterlinearCompactMode,
                activeRepetitionCode = activeRepetitionCode,
                activeRepetitionCount = activeRepetitionCount,
                onClearRepetitionHighlight = onClearRepetitionHighlight
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun CleanReadingVerseRow(
    verse: BibleVerse,
    isRtl: Boolean,
    transliteration: String? = null,
    fontSizeSp: Float,
    fontFamily: FontFamily,
    lineHeightMultiplier: Float,
    textAlign: TextAlign,
    highlight: VerseHighlight?,
    isSelected: Boolean = false,
    isMultiSelected: Boolean = false,
    selectionModeActive: Boolean = false,
    findQuery: String = "",
    activeFindOccurrenceIndex: Int? = null,
    isBookmarked: Boolean = false,
    notesCount: Int,
    crossRefsCount: Int,
    hasCommentary: Boolean,
    hasInterlinear: Boolean,
    showStudyChips: Boolean = false,
    onClick: () -> Unit,
    onClickOriginais: () -> Unit = onClick,
    onClickTheologicalSense: () -> Unit = onClickOriginais,
    onLongClick: () -> Unit = {}
) {
    val theme = HighlightTheme.fromId(highlight?.themeId)
    val matchBg = MaterialTheme.colorScheme.tertiaryContainer
    val matchText = MaterialTheme.colorScheme.onTertiaryContainer
    val activeMatchBg = MaterialTheme.colorScheme.tertiary
    val activeMatchText = MaterialTheme.colorScheme.onTertiary
    val bgColor = when {
        isMultiSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
        theme != null -> theme.backgroundColor
        else -> Color.Transparent
    }
    val accentBarColor = when {
        isMultiSelected || isSelected -> MaterialTheme.colorScheme.primary
        theme != null -> theme.accentColor
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 6.dp, vertical = 7.dp)
            .testTag("verse_card_${verse.verse}"),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (accentBarColor != Color.Transparent) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .width(3.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentBarColor)
            )
        }
        if (selectionModeActive || isMultiSelected) {
            Icon(
                imageVector = if (isMultiSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Check,
                contentDescription = if (isMultiSelected) "Versículo selecionado" else "Toque para selecionar",
                tint = if (isMultiSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .padding(top = 3.dp)
                    .size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontFamily = ScholarMonoFamily,
                                fontSize = (fontSizeSp * 0.62f).coerceIn(11f, 15f).sp,
                                fontWeight = FontWeight.Bold,
                                color = theme?.accentColor ?: MaterialTheme.colorScheme.primary,
                                baselineShift = BaselineShift.Superscript
                            )
                        ) {
                            append("${verse.verse}")
                            if (!showStudyChips) {
                                if (isBookmarked) append("★")
                                if (notesCount > 0) append("•")
                            }
                            append("  ")
                        }
                        if (findQuery.isBlank()) {
                            append(verse.text)
                        } else {
                            appendChapterTextWithFindHighlight(
                                text = verse.text,
                                query = findQuery,
                                activeOccurrenceIndex = activeFindOccurrenceIndex,
                                matchBg = matchBg,
                                matchText = matchText,
                                activeMatchBg = activeMatchBg,
                                activeMatchText = activeMatchText
                            )
                        }
                    },
                    fontFamily = if (isRtl) MaterialTheme.typography.bodyLarge.fontFamily else fontFamily,
                    fontSize = (if (isRtl) fontSizeSp + 2f else fontSizeSp).sp,
                    lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
                    textAlign = if (isRtl) TextAlign.Start else textAlign,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (!transliteration.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(5.dp))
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
            if (showStudyChips) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val chipAlign = Modifier.align(Alignment.CenterVertically)
                    if (theme != null) SmallMetaChip(label = theme.label, tint = theme.accentColor, modifier = chipAlign)
                    if (hasCommentary) SmallMetaChip(label = "Comentário", tint = MaterialTheme.colorScheme.secondary, modifier = chipAlign)
                    if (notesCount > 0) SmallMetaChip(label = "$notesCount nota(s)", tint = MaterialTheme.colorScheme.tertiary, modifier = chipAlign)
                    if (crossRefsCount > 0) SmallMetaChip(label = "$crossRefsCount ref.", tint = MaterialTheme.colorScheme.secondary, modifier = chipAlign)
                    if (hasInterlinear) {
                        SmallMetaChip(
                            label = "Originais · Strong",
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = onClickOriginais,
                            modifier = chipAlign
                        )
                    }
                    SmallMetaChip(
                        label = "Sentido Teológico",
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = onClickTheologicalSense,
                        modifier = chipAlign
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineContinuousProseBlock(
    verses: List<BibleVerse>,
    isRtl: Boolean,
    fontSizeSp: Float,
    fontFamily: FontFamily,
    lineHeightMultiplier: Float,
    textAlign: TextAlign,
    highlightsByVerse: Map<Int, VerseHighlight>,
    notesByVerse: Map<Int, List<VerseNote>>,
    bookmarkedVerseKeys: Set<String>,
    highlightedVerseNumber: Int?,
    findQuery: String = "",
    activeFindVerseNumber: Int? = null,
    activeFindOccurrenceIndex: Int? = null,
    onLayoutReady: (AnnotatedString, TextLayoutResult) -> Unit = { _, _ -> },
    onSelectVerse: (BibleVerse) -> Unit,
    onLongClickVerse: (BibleVerse) -> Unit
) {
    val versesByNumber = remember(verses) { verses.associateBy { it.verse } }
    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val onSurfaceColor = MaterialTheme.colorScheme.onBackground
    val matchBg = MaterialTheme.colorScheme.tertiaryContainer
    val matchText = MaterialTheme.colorScheme.onTertiaryContainer
    val activeMatchBg = MaterialTheme.colorScheme.tertiary
    val activeMatchText = MaterialTheme.colorScheme.onTertiary

    val proseText = remember(
        verses,
        highlightsByVerse,
        notesByVerse,
        bookmarkedVerseKeys,
        highlightedVerseNumber,
        findQuery,
        activeFindVerseNumber,
        activeFindOccurrenceIndex,
        primaryColor,
        primaryContainerColor,
        onSurfaceColor,
        matchBg,
        matchText,
        activeMatchBg,
        activeMatchText,
        fontSizeSp
    ) {
        buildAnnotatedString {
            verses.forEachIndexed { index, verse ->
                val highlightTheme = HighlightTheme.fromId(highlightsByVerse[verse.verse]?.themeId)
                val hasNotes = notesByVerse[verse.verse].orEmpty().isNotEmpty()
                val isBookmarked = "${verse.bookId}:${verse.chapter}:${verse.verse}" in bookmarkedVerseKeys
                val isFocused = highlightedVerseNumber == verse.verse

                pushStringAnnotation(tag = "VERSE_NUM", annotation = verse.verse.toString())
                withStyle(
                    SpanStyle(
                        fontFamily = ScholarMonoFamily,
                        fontSize = (fontSizeSp * 0.62f).coerceIn(11f, 15f).sp,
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
                    val cleanVerseText = verse.text.trim()
                    if (findQuery.isBlank()) {
                        append(cleanVerseText)
                    } else {
                        appendChapterTextWithFindHighlight(
                            text = cleanVerseText,
                            query = findQuery,
                            activeOccurrenceIndex = if (activeFindVerseNumber == verse.verse) activeFindOccurrenceIndex else null,
                            matchBg = matchBg,
                            matchText = matchText,
                            activeMatchBg = activeMatchBg,
                            activeMatchText = activeMatchText
                        )
                    }
                }
                pop()
                if (index < verses.lastIndex) append("  ")
            }
        }
    }

    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Text(
            text = proseText,
            fontFamily = if (isRtl) MaterialTheme.typography.bodyLarge.fontFamily else fontFamily,
            fontSize = (if (isRtl) fontSizeSp + 2f else fontSizeSp).sp,
            lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
            textAlign = if (isRtl) TextAlign.Start else textAlign,
            color = onSurfaceColor,
            onTextLayout = {
                textLayoutResult = it
                onLayoutReady(proseText, it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("inline_continuous_prose_text")
                .pointerInput(proseText) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            val layout = textLayoutResult ?: return@detectTapGestures
                            val charOffset = layout.getOffsetForPosition(tapOffset)
                            val matchedVerseNum = proseText
                                .getStringAnnotations(tag = "VERSE_NUM", start = charOffset, end = charOffset)
                                .firstOrNull()?.item?.toIntOrNull()
                            if (matchedVerseNum != null) {
                                versesByNumber[matchedVerseNum]?.let(onSelectVerse)
                            }
                        },
                        onLongPress = { tapOffset ->
                            val layout = textLayoutResult ?: return@detectTapGestures
                            val charOffset = layout.getOffsetForPosition(tapOffset)
                            val matchedVerseNum = proseText
                                .getStringAnnotations(tag = "VERSE_NUM", start = charOffset, end = charOffset)
                                .firstOrNull()?.item?.toIntOrNull()
                            if (matchedVerseNum != null) {
                                versesByNumber[matchedVerseNum]?.let(onLongClickVerse)
                            }
                        }
                    )
                }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ReadingVerseCard(
    verse: BibleVerse,
    isRtl: Boolean,
    transliteration: String? = null,
    fontSizeSp: Float,
    fontFamily: FontFamily = EditorialSerifFamily,
    lineHeightMultiplier: Float = 1.54f,
    textAlign: TextAlign = TextAlign.Start,
    highlight: VerseHighlight?,
    isSelected: Boolean = false,
    isMultiSelected: Boolean = false,
    selectionModeActive: Boolean = false,
    findQuery: String = "",
    activeFindOccurrenceIndex: Int? = null,
    isBookmarked: Boolean = false,
    notesCount: Int,
    crossRefsCount: Int,
    hasCommentary: Boolean,
    hasInterlinear: Boolean,
    showStudyChips: Boolean = true,
    onClick: () -> Unit,
    onClickOriginais: () -> Unit = onClick,
    onClickTheologicalSense: () -> Unit = onClickOriginais,
    onLongClick: () -> Unit = {}
) {
    val theme = HighlightTheme.fromId(highlight?.themeId)
    val matchBg = MaterialTheme.colorScheme.tertiaryContainer
    val matchText = MaterialTheme.colorScheme.onTertiaryContainer
    val activeMatchBg = MaterialTheme.colorScheme.tertiary
    val activeMatchText = MaterialTheme.colorScheme.onTertiary
    val bgColor = when {
        isMultiSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        theme != null -> theme.backgroundColor
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = when {
        isMultiSelected || isSelected -> MaterialTheme.colorScheme.primary
        theme != null -> theme.accentColor.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (isMultiSelected || isSelected) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("verse_card_${verse.verse}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectionModeActive || isMultiSelected) {
                    Icon(
                        imageVector = if (isMultiSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Check,
                        contentDescription = if (isMultiSelected) "Versículo selecionado" else "Toque para selecionar",
                        tint = if (isMultiSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .size(18.dp)
                    )
                }
                CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    fontFamily = ScholarMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme?.accentColor ?: MaterialTheme.colorScheme.primary,
                                    baselineShift = BaselineShift.Superscript
                                )
                            ) {
                                append("${verse.verse}")
                                if (!showStudyChips) {
                                    if (isBookmarked) append("★")
                                    if (notesCount > 0) append("•")
                                }
                                append("  ")
                            }
                            if (findQuery.isBlank()) {
                                append(verse.text)
                            } else {
                                appendChapterTextWithFindHighlight(
                                    text = verse.text,
                                    query = findQuery,
                                    activeOccurrenceIndex = activeFindOccurrenceIndex,
                                    matchBg = matchBg,
                                    matchText = matchText,
                                    activeMatchBg = activeMatchBg,
                                    activeMatchText = activeMatchText
                                )
                            }
                        },
                        fontFamily = if (isRtl) MaterialTheme.typography.bodyLarge.fontFamily else fontFamily,
                        fontSize = (if (isRtl) fontSizeSp + 2f else fontSizeSp).sp,
                        lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
                        textAlign = if (isRtl) TextAlign.Start else textAlign,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (!transliteration.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "TRANSLITERAÇÃO (PRONÚNCIA)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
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

            if (showStudyChips || theme != null || notesCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val chipAlign = Modifier.align(Alignment.CenterVertically)
                    if (theme != null) SmallMetaChip(label = theme.label, tint = theme.accentColor, modifier = chipAlign)
                    if (notesCount > 0) SmallMetaChip(label = "$notesCount nota(s)", tint = MaterialTheme.colorScheme.tertiary, modifier = chipAlign)
                    if (showStudyChips) {
                        if (hasCommentary) SmallMetaChip(label = "Comentário", tint = MaterialTheme.colorScheme.secondary, modifier = chipAlign)
                        if (crossRefsCount > 0) SmallMetaChip(label = "$crossRefsCount ref.", tint = MaterialTheme.colorScheme.secondary, modifier = chipAlign)
                        if (hasInterlinear) {
                            SmallMetaChip(
                                label = "Originais · Strong",
                                tint = MaterialTheme.colorScheme.primary,
                                onClick = onClickOriginais,
                                modifier = chipAlign
                            )
                        }
                        SmallMetaChip(
                            label = "Sentido Teológico",
                            tint = MaterialTheme.colorScheme.secondary,
                            onClick = onClickTheologicalSense,
                            modifier = chipAlign
                        )
                    }
                }
            }
        }
    }
}


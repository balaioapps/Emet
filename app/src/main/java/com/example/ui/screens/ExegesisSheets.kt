package com.example.ui.screens

import com.example.ui.components.FullScreenModalSurface

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import com.example.data.model.BibleBook
import com.example.data.model.BibleVerse
import com.example.data.model.CrossReference
import com.example.data.model.HighlightTheme
import com.example.data.model.InterlinearWord
import com.example.data.model.OutlineWithTopics
import com.example.data.model.VerseCommentary
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.data.model.VerseVersionComparison
import com.example.data.repository.EmetRepository
import com.example.data.repository.ImageStudioPreferences
import com.example.domain.ExegeticalFormatter
import com.example.domain.LexicalSenseItem
import com.example.domain.MorphologyDecoder
import com.example.domain.PortugueseTranslator
import com.example.domain.ResolvedVerseCommentary
import com.example.domain.RichTextEngine
import com.example.domain.StrongFamilyCatalog
import com.example.domain.StrongImageInfo
import com.example.domain.StrongTheologicalSense
import com.example.domain.TheologicalAndTskCatalog
import com.example.domain.TheologicalSynthesisPayload
import com.example.domain.TheologicalSynthesisVideoBuilder
import com.example.domain.VerseImageContentMode
import com.example.domain.VerseImageOutputFormat
import com.example.ui.components.RichTextEditorCard
import com.example.ui.components.VerseImageStudioSheet
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ScholarMonoFamily
import com.example.ui.viewmodel.StrongSheetState

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String = "Excluir",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_delete_button")
            ) {
                Text("Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseStudySheet(
    verse: BibleVerse,
    book: BibleBook?,
    booksById: Map<Int, BibleBook>,
    currentHighlight: VerseHighlight?,
    notes: List<VerseNote>,
    crossRefs: List<CrossReference>,
    commentaries: List<VerseCommentary>,
    resolvedCommentaries: List<ResolvedVerseCommentary> = emptyList(),
    versionComparisons: List<VerseVersionComparison>,
    outlines: List<OutlineWithTopics>,
    onSetHighlight: (HighlightTheme?) -> Unit,
    onSaveNote: (VerseNote) -> Unit,
    onDeleteNote: (VerseNote) -> Unit,
    onJumpToPassage: (Int, Int, Int?) -> Unit,
    onSendToOutline: (Long) -> Unit,
    onSendComparisonToOutline: (Long) -> Unit,
    onSendCommentaryToOutline: (Long, VerseCommentary) -> Unit,
    onSendAllCommentariesToOutline: ((Long, List<VerseCommentary>) -> Unit)? = null,
    onSendSynthesisToOutline: ((Long, StrongTheologicalSense?, List<InterlinearWord>) -> Unit)? = null,
    onSendCrossRefToOutline: ((Long, Int, Int, Int, String) -> Unit)? = null,
    isTranslatingStudy: Boolean = false,
    isBookmarked: Boolean = false,
    interlinearWords: List<InterlinearWord> = emptyList(),
    isInterlinearLoading: Boolean = false,
    initialTab: Int = 0,
    onInspectWord: (InterlinearWord) -> Unit = {},
    onOpenInterlinearMode: () -> Unit = {},
    onToggleBookmark: () -> Unit = {},
    onRetryTranslateStudy: () -> Unit = {},
    onResolveStrongImageInfo: suspend (InterlinearWord) -> StrongImageInfo? = { null },
    crossRefVerseTexts: Map<String, String> = emptyMap(),
    availableBooks: List<BibleBook> = emptyList(),
    onResolveBaseVerseForStudio: (suspend (Int, Int, Int) -> BibleVerse?)? = null,
    imageStudioPrefs: ImageStudioPreferences = ImageStudioPreferences(),
    onSaveImageStudioPrefs: (ImageStudioPreferences) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onProjectVerseToLumina: (() -> Unit)? = null,
    onProjectCrossRefToLumina: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    FullScreenModalSurface(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        VerseStudyPanelContent(
            verse = verse,
            book = book,
            booksById = booksById,
            currentHighlight = currentHighlight,
            notes = notes,
            crossRefs = crossRefs,
            commentaries = commentaries,
            resolvedCommentaries = resolvedCommentaries,
            versionComparisons = versionComparisons,
            outlines = outlines,
            onSetHighlight = onSetHighlight,
            onSaveNote = onSaveNote,
            onDeleteNote = onDeleteNote,
            onJumpToPassage = onJumpToPassage,
            onSendToOutline = onSendToOutline,
            onSendComparisonToOutline = onSendComparisonToOutline,
            onSendCommentaryToOutline = onSendCommentaryToOutline,
            onSendAllCommentariesToOutline = onSendAllCommentariesToOutline,
            onSendSynthesisToOutline = onSendSynthesisToOutline,
            onSendCrossRefToOutline = onSendCrossRefToOutline,
            isTranslatingStudy = isTranslatingStudy,
            isBookmarked = isBookmarked,
            interlinearWords = interlinearWords,
            isInterlinearLoading = isInterlinearLoading,
            initialTab = initialTab,
            onInspectWord = onInspectWord,
            onOpenInterlinearMode = onOpenInterlinearMode,
            onToggleBookmark = onToggleBookmark,
            onRetryTranslateStudy = onRetryTranslateStudy,
            onResolveStrongImageInfo = onResolveStrongImageInfo,
            crossRefVerseTexts = crossRefVerseTexts,
            availableBooks = availableBooks,
            onResolveBaseVerseForStudio = onResolveBaseVerseForStudio,
            imageStudioPrefs = imageStudioPrefs,
            onSaveImageStudioPrefs = onSaveImageStudioPrefs,
            onShowMessage = onShowMessage,
            onProjectVerseToLumina = onProjectVerseToLumina,
            onProjectCrossRefToLumina = onProjectCrossRefToLumina,
            onClosePanel = onDismiss,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VerseStudyPanelContent(
    verse: BibleVerse,
    book: BibleBook?,
    booksById: Map<Int, BibleBook>,
    currentHighlight: VerseHighlight?,
    notes: List<VerseNote>,
    crossRefs: List<CrossReference>,
    commentaries: List<VerseCommentary>,
    resolvedCommentaries: List<ResolvedVerseCommentary> = emptyList(),
    versionComparisons: List<VerseVersionComparison>,
    outlines: List<OutlineWithTopics>,
    onSetHighlight: (HighlightTheme?) -> Unit,
    onSaveNote: (VerseNote) -> Unit,
    onDeleteNote: (VerseNote) -> Unit,
    onJumpToPassage: (Int, Int, Int?) -> Unit,
    onSendToOutline: (Long) -> Unit,
    onSendComparisonToOutline: (Long) -> Unit,
    onSendCommentaryToOutline: (Long, VerseCommentary) -> Unit,
    onSendAllCommentariesToOutline: ((Long, List<VerseCommentary>) -> Unit)? = null,
    onSendSynthesisToOutline: ((Long, StrongTheologicalSense?, List<InterlinearWord>) -> Unit)? = null,
    onSendCrossRefToOutline: ((Long, Int, Int, Int, String) -> Unit)? = null,
    isTranslatingStudy: Boolean = false,
    isBookmarked: Boolean = false,
    interlinearWords: List<InterlinearWord> = emptyList(),
    isInterlinearLoading: Boolean = false,
    initialTab: Int = 0,
    onInspectWord: (InterlinearWord) -> Unit = {},
    onOpenInterlinearMode: () -> Unit = {},
    onToggleBookmark: () -> Unit = {},
    onRetryTranslateStudy: () -> Unit = {},
    onResolveStrongImageInfo: suspend (InterlinearWord) -> StrongImageInfo? = { null },
    crossRefVerseTexts: Map<String, String> = emptyMap(),
    availableBooks: List<BibleBook> = emptyList(),
    onResolveBaseVerseForStudio: (suspend (Int, Int, Int) -> BibleVerse?)? = null,
    imageStudioPrefs: ImageStudioPreferences = ImageStudioPreferences(),
    onSaveImageStudioPrefs: (ImageStudioPreferences) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onProjectVerseToLumina: (() -> Unit)? = null,
    onProjectCrossRefToLumina: ((String) -> Unit)? = null,
    onClosePanel: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by remember(verse.bookId, verse.chapter, verse.verse, initialTab) {
        mutableIntStateOf(initialTab.coerceIn(0, 4))
    }
    var editingNote by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf<VerseNote?>(null) }
    var isCreatingNote by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf(false) }
    var selectedNoteId by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf<Long?>(null) }
    var noteTitle by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf("") }
    var noteFolder by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf("") }
    var noteTags by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf("") }
    var noteContent by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf(TextFieldValue("")) }
    var showOutlinePicker by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf(false) }
    var showImageStudio by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf(false) }
    var launchStudioAsSynthesisVideo by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf(false) }
    var pendingSynthesisPayload by remember(verse.bookId, verse.chapter, verse.verse) {
        mutableStateOf<TheologicalSynthesisPayload?>(null)
    }
    var showCompareOutlinePicker by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf(false) }
    var commentaryForOutline by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf<VerseCommentary?>(null) }
    var showAllCommentariesOutlinePicker by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf(false) }
    var showHeaderSynthesisOutlinePicker by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf(false) }
    var headerSynthesisExpanded by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf(false) }
    var crossRefForOutline by remember(verse.bookId, verse.chapter, verse.verse) { mutableStateOf<CrossReference?>(null) }
    var pendingDeleteNote by remember { mutableStateOf<VerseNote?>(null) }

    val resolvedTskRefs = remember(verse.bookId, verse.chapter, verse.verse, verse.text, crossRefs) {
        TheologicalAndTskCatalog.resolveTskCrossReferencesForVerse(
            bookId = verse.bookId,
            chapter = verse.chapter,
            verse = verse.verse,
            verseText = verse.text,
            dbCrossRefs = crossRefs
        )
    }
    val resolvedVerseSense = remember(verse.bookId, verse.chapter, verse.verse, verse.text, interlinearWords, commentaries) {
        TheologicalAndTskCatalog.resolveVerseTheologicalSense(
            bookId = verse.bookId,
            chapter = verse.chapter,
            verse = verse.verse,
            verseText = verse.text,
            interlinearWords = interlinearWords,
            commentaries = commentaries
        )
    }

    fun openSynthesisVideoStudio() {
        val built = TheologicalSynthesisVideoBuilder.buildPayload(
            verse = verse,
            bookName = book?.name ?: "Livro",
            sense = resolvedVerseSense,
            interlinearWords = interlinearWords,
            commentaries = commentaries
        )
        if (built != null) {
            pendingSynthesisPayload = built
            launchStudioAsSynthesisVideo = true
            showImageStudio = true
        } else {
            onShowMessage("Nenhuma síntese teológica disponível para este versículo.")
        }
    }

    if (showImageStudio) {
        VerseImageStudioSheet(
            verse = verse,
            book = book,
            interlinearWords = interlinearWords,
            commentaries = commentaries,
            onResolveStrongInfo = onResolveStrongImageInfo,
            initialMode = if (launchStudioAsSynthesisVideo && pendingSynthesisPayload != null) {
                VerseImageContentMode.THEOLOGICAL_SYNTHESIS
            } else {
                VerseImageContentMode.VERSE
            },
            initialOutputFormat = if (launchStudioAsSynthesisVideo && pendingSynthesisPayload != null) {
                VerseImageOutputFormat.VIDEO_MP4
            } else {
                VerseImageOutputFormat.PNG
            },
            initialSynthesisPayload = pendingSynthesisPayload,
            availableBooks = availableBooks,
            onResolveBaseVerse = onResolveBaseVerseForStudio,
            initialStudioPrefs = imageStudioPrefs,
            onPersistStudioPrefs = onSaveImageStudioPrefs,
            onShowMessage = onShowMessage,
            onDismiss = {
                showImageStudio = false
                launchStudioAsSynthesisVideo = false
                pendingSynthesisPayload = null
            }
        )
    }

    val focusedNote = remember(notes, selectedNoteId) {
        notes.firstOrNull { it.id == selectedNoteId } ?: notes.firstOrNull()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = if (onClosePanel != null) 12.dp else 0.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Quick Actions (Projetar · Arte · + Esboço · Favoritar)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${book?.name ?: "Livro"} ${verse.chapter}:${verse.verse}",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("verse_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remover versículo dos favoritos" else "Salvar versículo nos favoritos",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (onClosePanel != null) {
                        IconButton(onClick = onClosePanel, modifier = Modifier.testTag("close_study_side_pane")) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Fechar estudo do versículo",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onProjectVerseToLumina != null) {
                    Surface(
                        onClick = onProjectVerseToLumina,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 38.dp)
                            .testTag("verse_study_project_lumina_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Cast,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Projetar no Lumina",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Surface(
                    onClick = { showImageStudio = true },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 38.dp)
                        .testTag("open_verse_image_studio_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Imagem",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Surface(
                    onClick = { showOutlinePicker = !showOutlinePicker },
                    shape = RoundedCornerShape(10.dp),
                    color = if (showOutlinePicker) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 38.dp)
                        .testTag("verse_study_add_outline_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Inbox,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "+ Esboço",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (showOutlinePicker) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Text(
                text = "“${verse.text}”",
                fontFamily = EditorialSerifFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 15.5.sp,
                lineHeight = 22.5.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Expandable Outline Tray Picker (only visible when "+ Esboço" is tapped)
            if (showOutlinePicker) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Enviar para a Caixinha do Esboço:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (outlines.isEmpty()) {
                            Text(
                                "Crie um esboço na aba Esboços primeiro.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            outlines.forEach { item ->
                                OutlinedButton(
                                    onClick = {
                                        onSendToOutline(item.outline.id)
                                        showOutlinePicker = false
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        "Adicionar a: ${item.outline.title}",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact Circular Swatch Highlighter Bar
            val activeTheme = remember(currentHighlight?.themeId) {
                HighlightTheme.entries.firstOrNull { it.id == currentHighlight?.themeId }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HighlightTheme.entries.forEach { theme ->
                            val active = currentHighlight?.themeId == theme.id
                            IconButton(
                                onClick = { onSetHighlight(if (active) null else theme) },
                                modifier = Modifier.testTag("highlight_swatch_${theme.id}")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (active) theme.backgroundColor else Color.Transparent,
                                    border = BorderStroke(
                                        width = if (active) 2.dp else 1.dp,
                                        color = if (active) theme.accentColor else theme.accentColor.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(theme.accentColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                            if (active) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = theme.label,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = activeTheme?.label ?: "Marcar",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (activeTheme != null) FontWeight.SemiBold else FontWeight.Normal,
                            color = activeTheme?.accentColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        if (activeTheme != null) {
                            Surface(
                                onClick = { onSetHighlight(null) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remover marcação",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Síntese Teológica em pílula recolhível para não empurrar as abas de estudo para baixo
            resolvedVerseSense?.let { verseSense ->
                Surface(
                    onClick = { headerSynthesisExpanded = !headerSynthesisExpanded },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("verse_header_theological_sense_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Síntese Teológica · ${verseSense.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (headerSynthesisExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (headerSynthesisExpanded) "Recolher síntese teológica" else "Expandir síntese teológica",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        AnimatedVisibility(visible = headerSynthesisExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = verseSense.meaningSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 19.sp
                                )
                                if (verseSense.theologicalInsight.isNotBlank()) {
                                    Text(
                                        text = verseSense.theologicalInsight,
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 19.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (verseSense.combinedTerms.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "TERMOS-CHAVE NO ORIGINAL",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            verseSense.combinedTerms.forEach { term ->
                                                val matchedWord = interlinearWords.firstOrNull { w ->
                                                    EmetRepository.canonicalStrongCode(w.strongCode) == term.strongCode
                                                }
                                                Surface(
                                                    onClick = {
                                                        if (matchedWord != null) {
                                                            onInspectWord(matchedWord)
                                                        } else {
                                                            activeTab = 1
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("synthesis_term_chip_${term.strongCode}")
                                                ) {
                                                    Text(
                                                        text = "${term.strongCode} · ${term.originalText} (${term.transliteration}) — ${term.termTitlePt}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (verseSense.testamentConnections.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "CONEXÕES AT ↔ NT",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                        verseSense.testamentConnections.forEach { conn ->
                                            Surface(
                                                onClick = { onJumpToPassage(conn.bookId, conn.chapter, conn.verse) },
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.52f),
                                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.32f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("synthesis_connection_${conn.bookId}_${conn.chapter}_${conn.verse}")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = conn.referenceLabel,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                                        )
                                                        Text(
                                                            text = conn.relationLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.tertiary
                                                        )
                                                    }
                                                    Text(
                                                        text = conn.summaryPt,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        lineHeight = 17.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (onSendSynthesisToOutline != null) {
                                        Surface(
                                            onClick = { showHeaderSynthesisOutlinePicker = !showHeaderSynthesisOutlinePicker },
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (showHeaderSynthesisOutlinePicker) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                            },
                                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("header_synthesis_to_outline_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Inbox,
                                                    contentDescription = "Enviar síntese teológica para esboço",
                                                    tint = if (showHeaderSynthesisOutlinePicker) {
                                                        MaterialTheme.colorScheme.onSecondary
                                                    } else {
                                                        MaterialTheme.colorScheme.secondary
                                                    },
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "+ Esboço",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (showHeaderSynthesisOutlinePicker) {
                                                        MaterialTheme.colorScheme.onSecondary
                                                    } else {
                                                        MaterialTheme.colorScheme.secondary
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        onClick = { openSynthesisVideoStudio() },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("header_synthesis_to_video_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Movie,
                                                contentDescription = "Transformar síntese teológica em vídeo",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Vídeo",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { activeTab = 1 },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Ver no Strong →",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                if (showHeaderSynthesisOutlinePicker && onSendSynthesisToOutline != null) {
                                    OutlineDestinationPickerCard(
                                        title = "Enviar Síntese Teológica para:",
                                        outlines = outlines,
                                        createNewLabel = "Criar novo esboço com esta síntese",
                                        testTagPrefix = "header_synthesis_outline",
                                        onSelectOutlineId = { targetId ->
                                            onSendSynthesisToOutline(targetId, resolvedVerseSense, interlinearWords)
                                            showHeaderSynthesisOutlinePicker = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5-Tab Exegesis Pill Track (Minhas Notas · Strong · Versões · Comentários · Referências)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf(
                    0 to "Minhas Notas (${notes.size})",
                    1 to "Strong (${interlinearWords.size})",
                    2 to "Versões (${versionComparisons.size})",
                    3 to "Comentários (${commentaries.size})",
                    4 to "Refs. (${resolvedTskRefs.size})"
                )
                items(tabs, key = { it.first }) { (idx, label) ->
                    val selected = activeTab == idx
                    Surface(
                        onClick = { activeTab = idx },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        tonalElevation = if (selected) 2.dp else 0.dp,
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("verse_sheet_tab_$idx")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (isTranslatingStudy) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Traduzindo comentários e léxicos para Português (PT-BR)...",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        when (activeTab) {
            0 -> {
                // Minhas Notas (conteúdo autoral do usuário, visual claramente separado de Comentários)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Minhas Notas (${notes.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        if (!isCreatingNote && editingNote == null) {
                            FilledTonalButton(
                                onClick = {
                                    isCreatingNote = true
                                    noteTitle = ""
                                    noteFolder = ""
                                    noteTags = ""
                                    noteContent = TextFieldValue("")
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("verse_new_note_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Nova nota", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    if (isCreatingNote || editingNote != null) {
                        OutlinedTextField(
                            value = noteTitle,
                            onValueChange = { noteTitle = it },
                            label = { Text("Título da anotação exegética") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = noteFolder,
                                onValueChange = { noteFolder = it },
                                label = { Text("Pasta (ex: Homilética)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = noteTags,
                                onValueChange = { noteTags = it },
                                label = { Text("Tags (ex: Fé, Graça)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        RichTextEditorCard(
                            label = "Conteúdo da anotação",
                            value = noteContent,
                            onValueChange = { noteContent = it },
                            placeholder = "Escreva observações exegéticas, termos originais e aplicações...",
                            minHeightDp = 110,
                            testTagPrefix = "verse_note"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    isCreatingNote = false
                                    editingNote = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) { Text("Cancelar") }
                            Button(
                                onClick = {
                                    if (noteContent.text.isNotBlank()) {
                                        val base = editingNote
                                        onSaveNote(
                                            VerseNote(
                                                id = base?.id ?: 0,
                                                bookId = verse.bookId,
                                                chapter = verse.chapter,
                                                verse = verse.verse,
                                                title = noteTitle.ifBlank { "Nota em ${book?.abbreviation ?: ""} ${verse.chapter}:${verse.verse}" },
                                                contentRich = noteContent.text,
                                                tags = noteTags.trim(),
                                                folder = noteFolder.trim(),
                                                createdAt = base?.createdAt ?: System.currentTimeMillis()
                                            )
                                        )
                                        isCreatingNote = false
                                        editingNote = null
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) { Text("Salvar nota") }
                        }
                    } else if (notes.isNotEmpty()) {
                        notes.forEachIndexed { idx, note ->
                            val isSelected = selectedNoteId == note.id || (selectedNoteId == null && idx == 0)
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.24f)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.dp else 0.75.dp,
                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = if (isSelected) 0.55f else 0.30f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (idx == 0) Modifier.testTag("focused_verse_note_card")
                                        else Modifier.testTag("verse_note_card_${note.id}")
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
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
                                                text = note.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TextButton(
                                                onClick = {
                                                    selectedNoteId = note.id
                                                    editingNote = note
                                                    isCreatingNote = false
                                                    noteTitle = note.title
                                                    noteFolder = note.folder
                                                    noteTags = note.tags
                                                    noteContent = TextFieldValue(note.contentRich)
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("Editar") }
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
                                        text = RichTextEngine.renderAnnotated(
                                            raw = note.contentRich,
                                            baseTextColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        lineHeight = 22.sp
                                    )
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
                    } else {
                        SheetEmptyState(
                            icon = Icons.Rounded.EditNote,
                            title = "Nenhuma nota pessoal neste versículo",
                            subtitle = "Toque em \"+ Nova nota\" acima para escrever suas observações de estudo ou pregacão."
                        )
                    }
                }
            }

            1 -> {
                // Strong & Original Hebrew/Greek Words Tab — vai direto às palavras originais sem bloco duplicado de Síntese
                val isHebrew = book?.originalLanguage == "HEBREW"
                val verseTheologicalMatches = remember(interlinearWords) {
                    interlinearWords.mapNotNull { word ->
                        val dict = TheologicalAndTskCatalog.findDictionaryEntryByStrongCode(word.strongCode)
                        val showcase = TheologicalAndTskCatalog.findDailyHighlightByStrongCode(word.strongCode)
                        if (dict != null || showcase != null) {
                            Triple(
                                word,
                                dict?.termPt ?: "Sentido em Destaque (${showcase?.referenceLabel})",
                                showcase?.originalMeaning ?: dict?.summary.orEmpty()
                            )
                        } else {
                            null
                        }
                    }.distinctBy { it.second }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Palavras Originais (${interlinearWords.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        TextButton(
                            onClick = onOpenInterlinearMode,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("verse_sheet_open_interlinear_mode")
                        ) {
                            Text("Modo Interlinear", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Text(
                        text = "Toque em uma palavra para abrir definições Strong, morfologia e ocorrências:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    when {
                        interlinearWords.isEmpty() && isInterlinearLoading -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Carregando palavras originais e códigos Strong...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        interlinearWords.isEmpty() -> {
                            SheetEmptyState(
                                icon = Icons.Rounded.Translate,
                                title = "Sem análise Strong para este versículo",
                                subtitle = "Este versículo não possui correspondência direta no texto base interlinear (WLC/SBLGNT)."
                            )
                        }
                        else -> {
                            var showAllInterlinearWords by remember(verse.bookId, verse.chapter, verse.verse) {
                                mutableStateOf(false)
                            }
                            val keyInterlinearWords = remember(interlinearWords) {
                                interlinearWords.filter { TheologicalAndTskCatalog.isKeyInterlinearWord(it) }
                                    .ifEmpty { interlinearWords }
                            }
                            val displayedWords = if (showAllInterlinearWords) interlinearWords else keyInterlinearWords

                            if (keyInterlinearWords.size < interlinearWords.size) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilterChip(
                                        selected = !showAllInterlinearWords,
                                        onClick = { showAllInterlinearWords = false },
                                        label = { Text("Termos-chave (${keyInterlinearWords.size})") },
                                        modifier = Modifier.testTag("interlinear_filter_key_terms")
                                    )
                                    FilterChip(
                                        selected = showAllInterlinearWords,
                                        onClick = { showAllInterlinearWords = true },
                                        label = { Text("Todas (${interlinearWords.size})") },
                                        modifier = Modifier.testTag("interlinear_filter_all_words")
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                displayedWords.forEach { word ->
                                    val posLabel = remember(word.morphCode) {
                                        MorphologyDecoder.shortPosLabel(word.morphCode)
                                    }
                                    Surface(
                                        onClick = { onInspectWord(word) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)),
                                        modifier = Modifier.testTag("verse_sheet_strong_word_${word.strongCode}_${word.wordOrder}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = word.strongCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = word.originalText,
                                                fontSize = if (isHebrew) 19.sp else 17.sp,
                                                lineHeight = if (isHebrew) 25.sp else 22.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (word.transliteration.isNotBlank()) {
                                                Text(
                                                    text = word.transliteration,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = word.glossPt,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (!posLabel.isNullOrBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                                ) {
                                                    Text(
                                                        text = posLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (verseTheologicalMatches.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Temas teológicos neste versículo",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    verseTheologicalMatches.forEach { (matchedWord, title, _) ->
                                        Surface(
                                            onClick = { onInspectWord(matchedWord) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "${matchedWord.strongCode} · $title",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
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

            2 -> {
                // Multi-Version Comparator Tab
                if (versionComparisons.isEmpty()) {
                    SheetEmptyState(
                        icon = Icons.Rounded.Translate,
                        title = "Comparando versões locais...",
                        subtitle = "Todas as traduções em português instaladas (incluindo NVI, NVT, ARA, ARC, ACF e King James importadas) e os manuscritos originais aparecem aqui."
                    )
                } else {
                    val portugueseList = versionComparisons.filter { !it.translation.isOriginal }
                    val originalList = versionComparisons.filter { it.translation.isOriginal }

                    if (outlines.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = { showCompareOutlinePicker = !showCompareOutlinePicker },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("send_comparison_to_outline_button")
                        ) {
                            Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enviar comparativo completo ao esboço")
                        }
                        if (showCompareOutlinePicker) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                outlines.forEach { item ->
                                    OutlinedButton(
                                        onClick = {
                                            onSendComparisonToOutline(item.outline.id)
                                            showCompareOutlinePicker = false
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            "Enviar para: ${item.outline.title}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (portugueseList.isNotEmpty()) {
                        Text(
                            text = "TRADUÇÕES EM PORTUGUÊS (${portugueseList.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        portugueseList.forEach { comp ->
                            VersionComparisonCard(
                                comparison = comp,
                                accentColor = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (originalList.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Text(
                            text = "TEXTOS ORIGINAIS E TESTEMUNHOS (${originalList.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        originalList.forEach { comp ->
                            VersionComparisonCard(
                                comparison = comp,
                                accentColor = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            3 -> {
                // Comentários Bíblicos (claramente separados de Minhas Notas, exibindo nota do versículo e contexto da perícope)
                val effectiveResolvedCommentaries = remember(resolvedCommentaries, commentaries) {
                    if (resolvedCommentaries.isNotEmpty()) {
                        resolvedCommentaries
                    } else {
                        commentaries.map { c ->
                            ResolvedVerseCommentary(
                                commentary = c,
                                isPericopeContext = c.type.contains("PERICOPE", ignoreCase = true),
                                rangeLabel = null
                            )
                        }
                    }
                }
                if (effectiveResolvedCommentaries.isEmpty()) {
                    SheetEmptyState(
                        icon = Icons.Rounded.AutoStories,
                        title = "Sem comentário bíblico neste versículo",
                        subtitle = "Este versículo não possui comentário Aquifer / Tyndale (PT-BR). Módulos adicionais podem ser baixados na aba Caderno > Biblioteca."
                    )
                } else {
                    var expandedCommentaryIds by remember(verse.bookId, verse.chapter, verse.verse, effectiveResolvedCommentaries) {
                        val defaultExpanded = effectiveResolvedCommentaries
                            .firstOrNull { !it.isPericopeContext }
                            ?.commentary?.id
                            ?: effectiveResolvedCommentaries.firstOrNull()?.commentary?.id
                        mutableStateOf(setOfNotNull(defaultExpanded))
                    }
                    val hasUntranslated = remember(effectiveResolvedCommentaries) {
                        effectiveResolvedCommentaries.any { item ->
                            val it = item.commentary
                            !PortugueseTranslator.isCommentaryTranslated(it.id) &&
                                !it.type.endsWith("_PT") &&
                                (PortugueseTranslator.looksLikeEnglish(it.content) || PortugueseTranslator.looksLikeEnglish(it.title))
                        }
                    }
                    if (hasUntranslated && !isTranslatingStudy) {
                        OutlinedButton(
                            onClick = onRetryTranslateStudy,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("retry_translate_commentary_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Traduzir comentários para Português novamente")
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Comentários Bíblicos (${effectiveResolvedCommentaries.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            if (effectiveResolvedCommentaries.size > 1 && onSendAllCommentariesToOutline != null) {
                                Surface(
                                    onClick = { showAllCommentariesOutlinePicker = !showAllCommentariesOutlinePicker },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (showAllCommentariesOutlinePicker) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("send_all_commentaries_to_outline_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Inbox,
                                            contentDescription = "Enviar todos os comentários para esboço",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "+ Todos (${effectiveResolvedCommentaries.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }

                        if (showAllCommentariesOutlinePicker && onSendAllCommentariesToOutline != null) {
                            OutlineDestinationPickerCard(
                                title = "Enviar todos os ${effectiveResolvedCommentaries.size} comentários para:",
                                outlines = outlines,
                                createNewLabel = "Criar novo esboço com todos os comentários",
                                testTagPrefix = "all_commentaries_outline",
                                onSelectOutlineId = { targetId ->
                                    onSendAllCommentariesToOutline(
                                        targetId,
                                        effectiveResolvedCommentaries.map { it.commentary }
                                    )
                                    showAllCommentariesOutlinePicker = false
                                }
                            )
                        }

                        effectiveResolvedCommentaries.forEach { item ->
                            val comm = item.commentary
                            val accentColor = if (item.isPericopeContext) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            }
                            val isExpanded = comm.id in expandedCommentaryIds
                            val paragraphs = remember(comm.content) {
                                ExegeticalFormatter.formatCommentaryParagraphs(comm.content)
                            }
                            Card(
                                onClick = {
                                    expandedCommentaryIds = if (isExpanded) {
                                        expandedCommentaryIds - comm.id
                                    } else {
                                        expandedCommentaryIds + comm.id
                                    }
                                },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("commentary_card_${comm.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = accentColor.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = comm.source,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = accentColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (item.isPericopeContext) {
                                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                                                } else {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                                }
                                            ) {
                                                Text(
                                                    text = if (item.isPericopeContext) {
                                                        item.rangeLabel?.let { "Contexto da passagem · $it" } ?: "Contexto da passagem"
                                                    } else {
                                                        "Nota deste versículo"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (item.isPericopeContext) {
                                                        MaterialTheme.colorScheme.onTertiaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    },
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Surface(
                                                onClick = {
                                                    commentaryForOutline = if (commentaryForOutline?.id == comm.id) null else comm
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (commentaryForOutline?.id == comm.id) {
                                                    MaterialTheme.colorScheme.secondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("commentary_to_outline_button_${comm.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Inbox,
                                                        contentDescription = "Enviar comentário para esboço",
                                                        tint = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = "+ Esboço",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = if (isExpanded) "Recolher comentário" else "Expandir comentário",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = comm.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    if (!isExpanded && paragraphs.isNotEmpty()) {
                                        Text(
                                            text = paragraphs.first(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                            paragraphs.forEach { paragraph ->
                                                if (paragraph.startsWith("•")) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        Text(
                                                            text = "•",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = accentColor
                                                        )
                                                        Text(
                                                            text = paragraph.removePrefix("•").trim(),
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            lineHeight = 23.sp,
                                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.94f),
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                } else {
                                                    Text(
                                                        text = paragraph,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        lineHeight = 23.sp,
                                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.94f)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (commentaryForOutline?.id == comm.id) {
                                        OutlineDestinationPickerCard(
                                            title = "Guardar comentário (${comm.source}) em:",
                                            outlines = outlines,
                                            createNewLabel = "Criar novo esboço com este comentário",
                                            testTagPrefix = "commentary_${comm.id}_outline",
                                            onSelectOutlineId = { targetId ->
                                                onSendCommentaryToOutline(targetId, comm)
                                                commentaryForOutline = null
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            4 -> {
                // Enriched Clickable TSK Cross References Tab with real offline verse texts, filters & 1-tap copy
                var tskTestamentFilter by remember(verse.id) { mutableStateOf("ALL") }
                var tskCategoryFilter by remember(verse.id) { mutableStateOf("Todas") }
                val distinctCategories = remember(resolvedTskRefs) {
                    listOf("Todas") + resolvedTskRefs.map { it.category }.filter { it.isNotBlank() }.distinct()
                }
                val filteredTskRefs = remember(resolvedTskRefs, tskTestamentFilter, tskCategoryFilter) {
                    resolvedTskRefs.filter { xref ->
                        val matchesTestament = when (tskTestamentFilter) {
                            "AT" -> xref.toBookId <= 39
                            "NT" -> xref.toBookId >= 40
                            else -> true
                        }
                        val matchesCat = tskCategoryFilter == "Todas" || xref.category == tskCategoryFilter
                        matchesTestament && matchesCat
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Referências Temáticas (${filteredTskRefs.size}/${resolvedTskRefs.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (filteredTskRefs.isNotEmpty()) {
                            Surface(
                                onClick = {
                                    val baseRef = "${book?.name ?: "Livro"} ${verse.chapter}:${verse.verse}"
                                    val formatted = buildString {
                                        appendLine("Referências Cruzadas TSK — $baseRef")
                                        appendLine()
                                        filteredTskRefs.forEach { xref ->
                                            val bName = booksById[xref.toBookId]?.name ?: "Livro ${xref.toBookId}"
                                            val key = "${xref.toBookId}:${xref.toChapter}:${xref.toVerse}"
                                            val actualText = crossRefVerseTexts[key]?.takeIf { it.isNotBlank() }
                                            append("• $bName ${xref.toChapter}:${xref.toVerse}")
                                            if (xref.category.isNotBlank()) append(" [${xref.category}]")
                                            appendLine()
                                            if (actualText != null) {
                                                appendLine("  “$actualText”")
                                            }
                                            if (xref.note.isNotBlank() && xref.note != actualText) {
                                                appendLine("  Conexão: ${xref.note}")
                                            }
                                        }
                                    }.trim()
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Referências TSK", formatted))
                                    onShowMessage("${filteredTskRefs.size} referência(s) TSK copiada(s)!")
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.testTag("copy_tsk_list_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copiar referências TSK",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Copiar",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Passagens paralelas do Tesouro de Conhecimento das Escrituras (TSK) com o texto bíblico completo. Toque para abrir o capítulo ou enviar ao esboço:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Testament & Category filter bar
                    if (resolvedTskRefs.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("ALL" to "Todas", "AT" to "AT", "NT" to "NT")) { (id, label) ->
                                FilterChip(
                                    selected = tskTestamentFilter == id,
                                    onClick = { tskTestamentFilter = id },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("tsk_testament_filter_${id.lowercase()}")
                                )
                            }
                            if (distinctCategories.size > 2) {
                                items(distinctCategories.drop(1)) { cat ->
                                    FilterChip(
                                        selected = tskCategoryFilter == cat,
                                        onClick = {
                                            tskCategoryFilter = if (tskCategoryFilter == cat) "Todas" else cat
                                        },
                                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    )
                                }
                            }
                        }
                    }

                    if (filteredTskRefs.isEmpty()) {
                        SheetEmptyState(
                            icon = Icons.Rounded.Link,
                            title = "Nenhuma referência neste filtro",
                            subtitle = "Limpe o filtro de Testamento ou categoria para ver todas as ${resolvedTskRefs.size} conexões TSK."
                        )
                    } else {
                        filteredTskRefs.forEachIndexed { idx, xref ->
                            val targetBook = booksById[xref.toBookId]
                            val bookLabel = targetBook?.name ?: "Livro ${xref.toBookId}"
                            val refLabel = "$bookLabel ${xref.toChapter}:${xref.toVerse}"
                            val isPickerOpen = crossRefForOutline == xref
                            val resolvedVerseKey = "${xref.toBookId}:${xref.toChapter}:${xref.toVerse}"
                            val realOfflineVerseText = crossRefVerseTexts[resolvedVerseKey]?.takeIf { it.isNotBlank() }

                            Surface(
                                onClick = { onJumpToPassage(xref.toBookId, xref.toChapter, xref.toVerse) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tsk_cross_ref_card_$idx")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                            Text(
                                                text = refLabel,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = xref.category,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (onProjectCrossRefToLumina != null) {
                                                Surface(
                                                    onClick = { onProjectCrossRefToLumina(refLabel) },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("tsk_project_lumina_button_$idx")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.Cast,
                                                            contentDescription = "Projetar $refLabel no Lumina",
                                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = "Projetar",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                                        )
                                                    }
                                                }
                                            }
                                            if (outlines.isNotEmpty() && onSendCrossRefToOutline != null) {
                                                Surface(
                                                    onClick = {
                                                        crossRefForOutline = if (isPickerOpen) null else xref
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isPickerOpen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Text(
                                                        text = "+ Esboço",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                            Surface(
                                                onClick = { onJumpToPassage(xref.toBookId, xref.toChapter, xref.toVerse) },
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(
                                                        text = "Abrir",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                    Icon(
                                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                                        contentDescription = "Ir para $refLabel",
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (realOfflineVerseText != null) {
                                        Text(
                                            text = "“$realOfflineVerseText”",
                                            fontFamily = EditorialSerifFamily,
                                            fontSize = 14.5.sp,
                                            lineHeight = 21.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (xref.note.isNotBlank() && !xref.note.equals(realOfflineVerseText, ignoreCase = true)) {
                                            Text(
                                                text = "Conexão: ${xref.note}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontStyle = FontStyle.Italic,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "“${xref.note}”",
                                            fontFamily = EditorialSerifFamily,
                                            fontStyle = FontStyle.Italic,
                                            fontSize = 14.sp,
                                            lineHeight = 20.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    if (isPickerOpen && onSendCrossRefToOutline != null) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Text(
                                                text = "Enviar referência paralela ($refLabel) para o esboço:",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            outlines.forEach { outlineItem ->
                                                OutlinedButton(
                                                    onClick = {
                                                        onSendCrossRefToOutline(
                                                            outlineItem.outline.id,
                                                            xref.toBookId,
                                                            xref.toChapter,
                                                            xref.toVerse,
                                                            realOfflineVerseText ?: xref.note
                                                        )
                                                        crossRefForOutline = null
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = "Enviar para: ${outlineItem.outline.title}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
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
        }
    }

    pendingDeleteNote?.let { noteToDelete ->
        ConfirmDeleteDialog(
            title = "Excluir anotação?",
            message = "A anotação \"${noteToDelete.title}\" será removida permanentemente do seu caderno local.",
            onConfirm = {
                onDeleteNote(noteToDelete)
                pendingDeleteNote = null
            },
            onDismiss = { pendingDeleteNote = null }
        )
    }
}

@Composable
private fun VersionComparisonCard(
    comparison: VerseVersionComparison,
    accentColor: Color
) {
    val isRtl = comparison.translation.language == "he"
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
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
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accentColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = comparison.translation.shortName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = comparison.translation.sourceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Text(
                    text = comparison.text,
                    fontFamily = if (isRtl) MaterialTheme.typography.bodyLarge.fontFamily else EditorialSerifFamily,
                    fontSize = if (isRtl) 18.sp else 15.5.sp,
                    lineHeight = if (isRtl) 27.sp else 23.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}


@Composable
private fun SheetEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrongExegesisSheet(
    detail: StrongSheetState,
    booksById: Map<Int, BibleBook>,
    outlines: List<OutlineWithTopics>,
    onJumpToOccurrence: (Int, Int, Int?) -> Unit,
    onSendTermToOutline: (Long) -> Unit,
    onSendTheologicalSenseToOutline: ((Long, StrongTheologicalSense) -> Unit)? = null,
    onSelectStrongCode: (String) -> Unit = {},
    onFilterByBook: (Int?) -> Unit = {},
    onRetryTranslate: () -> Unit = {},
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onNavigateTrailTo: (Int) -> Unit = {},
    onCompareStrong: ((String) -> Unit)? = null,
    onCreateVideoFromStrong: (() -> Unit)? = null,
    onShowMessage: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    FullScreenModalSurface(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        StrongExegesisPanelContent(
            detail = detail,
            booksById = booksById,
            outlines = outlines,
            onJumpToOccurrence = onJumpToOccurrence,
            onSendTermToOutline = onSendTermToOutline,
            onSendTheologicalSenseToOutline = onSendTheologicalSenseToOutline,
            onSelectStrongCode = onSelectStrongCode,
            onFilterByBook = onFilterByBook,
            onRetryTranslate = onRetryTranslate,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onNavigateTrailTo = onNavigateTrailTo,
            onCompareStrong = onCompareStrong,
            onCreateVideoFromStrong = onCreateVideoFromStrong,
            onShowMessage = onShowMessage,
            onClosePanel = onDismiss,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StrongExegesisPanelContent(
    detail: StrongSheetState,
    booksById: Map<Int, BibleBook>,
    outlines: List<OutlineWithTopics>,
    onJumpToOccurrence: (Int, Int, Int?) -> Unit,
    onSendTermToOutline: (Long) -> Unit,
    onSendTheologicalSenseToOutline: ((Long, StrongTheologicalSense) -> Unit)? = null,
    onSelectStrongCode: (String) -> Unit = {},
    onFilterByBook: (Int?) -> Unit = {},
    onRetryTranslate: () -> Unit = {},
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onNavigateTrailTo: (Int) -> Unit = {},
    onCompareStrong: ((String) -> Unit)? = null,
    onCreateVideoFromStrong: (() -> Unit)? = null,
    onShowMessage: (String) -> Unit = {},
    onClosePanel: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val entry = detail.entry
    val word = detail.clickedWord
    val morph = detail.morphology
    val isHebrew = (entry?.language == "HEBREW") || detail.code.startsWith("H")
    var showOutlines by remember(detail.code) { mutableStateOf(false) }
    var showSenseOutlines by remember(detail.code) { mutableStateOf(false) }
    val theologicalSense = remember(entry, detail.code) {
        TheologicalAndTskCatalog.resolveTheologicalSense(entry, detail.code)
    }
    val scrollState = rememberScrollState()
    var occurrenceDisplayLimit by remember(detail.code, detail.selectedBookFilterId) { mutableIntStateOf(25) }
    LaunchedEffect(detail.code) {
        scrollState.scrollTo(0)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
            .padding(top = if (onClosePanel != null) 12.dp else 0.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // In-sheet Strong Chain Breadcrumb Navigation
        AnimatedVisibility(visible = detail.navigationTrail.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("strong_breadcrumb_trail")
            ) {
                items(detail.navigationTrail.size) { index ->
                    val prevCode = detail.navigationTrail[index]
                    Surface(
                        onClick = { onNavigateTrailTo(index) },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("strong_trail_chip_$index")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (index == detail.navigationTrail.lastIndex) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Voltar para $prevCode",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = prevCode,
                                fontFamily = ScholarMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = "›",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
                item(key = "trail_current") {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = detail.code,
                            fontFamily = ScholarMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Original Lemma Header + Favorite Star + Copy Exegetical Citation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = detail.code,
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = ScholarMonoFamily,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    val headerLanguageLabel = when {
                        morph?.language?.contains("Aramaico", ignoreCase = true) == true -> "ARAMAICO BÍBLICO"
                        isHebrew -> "HEBRAICO BÍBLICO"
                        else -> "GREGO KOINÉ"
                    }
                    Text(
                        text = headerLanguageLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = entry?.lemma ?: word?.lemma ?: word?.originalText ?: detail.code,
                    fontSize = if (isHebrew) 32.sp else 28.sp,
                    lineHeight = if (isHebrew) 42.sp else 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val translitText = (entry?.transliteration ?: word?.transliteration.orEmpty()).trim()
                val pronText = entry?.pronunciation?.trim().orEmpty()
                val showDistinctPronunciation = pronText.isNotBlank() &&
                    !pronText.equals(translitText, ignoreCase = true)
                if (translitText.isNotBlank() || showDistinctPronunciation) {
                    Text(
                        text = buildString {
                            append(translitText)
                            if (showDistinctPronunciation) {
                                if (isNotEmpty()) append("  ·  ")
                                append("/$pronText/")
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!entry?.semanticDomain.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "Domínio Semântico: ${entry.semanticDomain}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("strong_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (isFavorite) "Remover Strong dos favoritos" else "Salvar Strong nos favoritos",
                        tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        val lemmaText = entry?.lemma ?: word?.lemma ?: word?.originalText ?: detail.code
                        val translit = entry?.transliteration ?: word?.transliteration.orEmpty()
                        val formatted = buildString {
                            append("Strong ${detail.code} — $lemmaText")
                            if (translit.isNotBlank()) append(" ($translit)")
                            appendLine()
                            theologicalSense?.let { s ->
                                appendLine("Sentido Teológico (${s.title}): ${s.meaningSummary}")
                                if (s.theologicalInsight.isNotBlank()) appendLine(s.theologicalInsight)
                            }
                            entry?.shortDef?.takeIf { it.isNotBlank() }?.let { def ->
                                appendLine("Definição: ${ExegeticalFormatter.normalizeHtmlPreservingParagraphs(def)}")
                            }
                            morph?.summary?.takeIf { it.isNotBlank() }?.let { m ->
                                appendLine("Morfologia: $m")
                            }
                            if (detail.totalOccurrenceCount > 0) {
                                appendLine("Ocorrências bíblicas: ${detail.totalOccurrenceCount}")
                            }
                        }.trim()
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Ficha Strong ${detail.code}", formatted))
                        onShowMessage("Ficha exegética ${detail.code} copiada!")
                    },
                    modifier = Modifier.testTag("strong_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copiar ficha exegética Strong",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onClosePanel != null) {
                    IconButton(onClick = onClosePanel, modifier = Modifier.testTag("close_strong_side_pane")) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar ficha Strong",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Sentido Teológico Conciso (com ação discreta no cabeçalho, sem botão gigante abaixo)
        if (theologicalSense != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("strong_theological_sense_card")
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "SENTIDO TEOLÓGICO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (onSendTheologicalSenseToOutline != null) {
                            Surface(
                                onClick = { showSenseOutlines = !showSenseOutlines },
                                shape = RoundedCornerShape(999.dp),
                                color = if (showSenseOutlines) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                                },
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("strong_sense_to_outline_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Inbox,
                                        contentDescription = "Enviar Sentido Teológico para Esboço",
                                        tint = if (showSenseOutlines) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "+ Esboço",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (showSenseOutlines) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = theologicalSense.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = theologicalSense.meaningSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (theologicalSense.theologicalInsight.isNotBlank()) {
                        Text(
                            text = theologicalSense.theologicalInsight,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    theologicalSense.applicationOrContext?.takeIf { it.isNotBlank() }?.let { appText ->
                        Text(
                            text = "Aplicação: $appText",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (theologicalSense.testamentConnections.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "CONEXÕES AT ↔ NT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                theologicalSense.testamentConnections.forEach { conn ->
                                    Surface(
                                        onClick = { onJumpToOccurrence(conn.bookId, conn.chapter, conn.verse) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("strong_sense_connection_${conn.bookId}_${conn.chapter}_${conn.verse}")
                                    ) {
                                        Text(
                                            text = "${conn.referenceLabel} · ${conn.relationLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (showSenseOutlines && onSendTheologicalSenseToOutline != null) {
                        OutlineDestinationPickerCard(
                            title = "Guardar Sentido Teológico (${detail.code}) em:",
                            outlines = outlines,
                            createNewLabel = "Criar novo esboço com este sentido teológico",
                            testTagPrefix = "strong_sense_outline",
                            onSelectOutlineId = { targetId ->
                                onSendTheologicalSenseToOutline(targetId, theologicalSense)
                                showSenseOutlines = false
                            }
                        )
                    }
                }
            }
        }

        // Morfologia Compacta: resumo claro em 1 linha + tabela detalhada opcional
        if (morph != null) {
            var showFullMorphology by remember(detail.code, morph.code) { mutableStateOf(false) }
            val hasDetails = morph.structuredFields.isNotEmpty() || morph.exegeticalTip.isNotBlank()
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GRAMÁTICA · ${morph.language.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = morph.code,
                                fontFamily = ScholarMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = morph.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (hasDetails) {
                        Surface(
                            onClick = { showFullMorphology = !showFullMorphology },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("strong_toggle_full_morphology")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (showFullMorphology) "Ocultar detalhes gramaticais" else "Ver análise completa",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = if (showFullMorphology) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = showFullMorphology) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                morph.structuredFields.forEach { (fieldLabel, fieldValue) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = fieldLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(0.45f)
                                        )
                                        Text(
                                            text = fieldValue,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(0.55f)
                                        )
                                    }
                                }
                                if (morph.exegeticalTip.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                                    ) {
                                        Text(
                                            text = morph.exegeticalTip,
                                            style = MaterialTheme.typography.bodySmall,
                                            lineHeight = 19.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Lista Única Consolidada de Definições (Strong + BDB/Thayer + Abbott-Smith sem duplicatas)
        if (entry != null) {
            val consolidated = remember(
                entry.code,
                entry.shortDef,
                entry.detailedDef,
                entry.bdbThayerDef,
                entry.abbottSmithNotes,
                entry.etymology,
                entry.usageSummary,
                isHebrew
            ) {
                ExegeticalFormatter.consolidateStrongEntry(
                    shortDef = entry.shortDef,
                    detailedDef = entry.detailedDef,
                    bdbThayerDef = entry.bdbThayerDef,
                    abbottSmithNotes = entry.abbottSmithNotes,
                    etymology = entry.etymology,
                    usageSummary = entry.usageSummary,
                    isHebrew = isHebrew
                )
            }
            val relatedCodes = remember(entry.relatedStrongs, entry.code, detail.code) {
                StrongFamilyCatalog.resolveRelatedCodes(
                    code = entry.code,
                    existingRelated = entry.relatedStrongs
                )
            }
            val relatedEntriesByCode = remember(detail.relatedEntries) {
                detail.relatedEntries.associateBy { EmetRepository.canonicalStrongCode(it.code) }
            }
            var showClassicalAdditions by remember(detail.code) { mutableStateOf(false) }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("strong_unified_definitions_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "DEFINIÇÃO & SENTIDOS LÉXICOS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (consolidated.primaryShortDef.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Sentido Principal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = consolidated.primaryShortDef,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (consolidated.unifiedSenses.isNotEmpty()) {
                        LexicalSensesList(senses = consolidated.unifiedSenses)
                    }

                    if (consolidated.etymology != null || consolidated.usageSummary != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            consolidated.etymology?.let { etym ->
                                Text(
                                    text = "Origem: $etym",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            consolidated.usageSummary?.let { usage ->
                                Text(
                                    text = "Uso bíblico: $usage",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (relatedCodes.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("strong_word_family_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "FAMÍLIA DE PALAVRAS & CONEXÕES AT ↔ NT (${relatedCodes.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            relatedCodes.forEach { relCode ->
                                val relEntry = relatedEntriesByCode[EmetRepository.canonicalStrongCode(relCode)]
                                val relMeta = StrongFamilyCatalog.describeRelation(entry.code, relCode)
                                val shortGloss = relEntry?.shortDef
                                    ?.let { ExegeticalFormatter.cleanStrongShortDef(it) }
                                    ?.substringBefore(',')
                                    ?.substringBefore(';')
                                    ?.take(28)
                                    .orEmpty()
                                val chipLabel = buildString {
                                    append(relCode)
                                    if (relEntry != null && relEntry.transliteration.isNotBlank()) {
                                        append(" · ").append(relEntry.transliteration)
                                    }
                                    if (shortGloss.isNotBlank()) {
                                        append(" — ").append(shortGloss)
                                    }
                                    if (relMeta.isCrossTestament) {
                                        append(" (AT↔NT)")
                                    }
                                }
                                Surface(
                                    onClick = { onSelectStrongCode(relCode) },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (relMeta.isCrossTestament) {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                                    } else {
                                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                                    },
                                    border = BorderStroke(
                                        0.75.dp,
                                        if (relMeta.isCrossTestament) {
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                                        } else {
                                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("strong_family_chip_$relCode")
                                ) {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (relMeta.isCrossTestament) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (consolidated.classicalAdditions.isNotEmpty()) {
                val extraCount = consolidated.classicalAdditions.size
                Surface(
                    onClick = { showClassicalAdditions = !showClassicalAdditions },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("strong_classical_sources_toggle")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Fontes clássicas adicionais ($extraCount)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (showClassicalAdditions) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (showClassicalAdditions) "Ocultar fontes clássicas" else "Ver fontes clássicas",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        AnimatedVisibility(visible = showClassicalAdditions) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                consolidated.classicalAdditions.forEach { addition ->
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = addition.sourceTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        if (addition.senses.isNotEmpty()) {
                                            LexicalSensesList(senses = addition.senses)
                                        }
                                        addition.paragraphs.forEach { para ->
                                            Text(
                                                text = para,
                                                style = MaterialTheme.typography.bodySmall,
                                                lineHeight = 20.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Verbete completo ainda não cadastrado para ${detail.code}. Você pode expandir o léxico importando um arquivo local Strong na aba Caderno.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (entry != null &&
            !PortugueseTranslator.isStrongTranslated(entry.code) &&
            (PortugueseTranslator.looksLikeEnglish(entry.shortDef) || PortugueseTranslator.looksLikeEnglish(entry.detailedDef))
        ) {
            OutlinedButton(
                onClick = onRetryTranslate,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("retry_translate_strong_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Traduzir verbete Strong para Português novamente")
            }
        }

        if (onCompareStrong != null || onCreateVideoFromStrong != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onCompareStrong != null) {
                    OutlinedButton(
                        onClick = { onCompareStrong(detail.code) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("strong_sheet_compare_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CompareArrows,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Comparar com...",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
                if (onCreateVideoFromStrong != null) {
                    FilledTonalButton(
                        onClick = onCreateVideoFromStrong,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("strong_sheet_create_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Movie,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Criar Vídeo / Arte",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { showOutlines = !showOutlines },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("strong_term_to_outline_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.Inbox, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Guardar termo Strong na Caixinha do Esboço")
        }
        if (showOutlines) {
            OutlineDestinationPickerCard(
                title = "Guardar termo ${detail.code} em:",
                outlines = outlines,
                createNewLabel = "Criar novo esboço com este termo Strong",
                testTagPrefix = "strong_term_outline",
                onSelectOutlineId = { targetId ->
                    onSendTermToOutline(targetId)
                    showOutlines = false
                }
            )
        }

        // Interactive Strong Distribution Bar Chart + Top Portuguese Glosses
        if (detail.bookDistribution.isNotEmpty() || detail.totalOccurrenceCount > 0) {
            val maxCount = (detail.bookDistribution.maxOfOrNull { it.occurrenceCount } ?: 1).coerceAtLeast(1)
            val atCount = detail.bookDistribution.filter { it.bookId <= 39 }.sumOf { it.occurrenceCount }
            val ntCount = detail.bookDistribution.filter { it.bookId >= 40 }.sumOf { it.occurrenceCount }
            val barPrimary = MaterialTheme.colorScheme.primary
            val barSelected = MaterialTheme.colorScheme.secondary
            val barTrack = MaterialTheme.colorScheme.surfaceContainerHighest

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("strong_distribution_chart_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Distribuição na Bíblia",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${detail.totalOccurrenceCount}×",
                                fontFamily = ScholarMonoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = "AT: $atCount · NT: $ntCount · Toque em um livro para filtrar as ocorrências abaixo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Interactive Horizontal Canvas Bar Chart (top 10 books)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        detail.bookDistribution.take(10).forEach { dist ->
                            val bName = booksById[dist.bookId]?.abbreviation ?: "L${dist.bookId}"
                            val isSelected = detail.selectedBookFilterId == dist.bookId
                            val ratio = (dist.occurrenceCount.toFloat() / maxCount.toFloat()).coerceIn(0.06f, 1f)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        onFilterByBook(if (isSelected) null else dist.bookId)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 5.dp)
                                    .testTag("strong_chart_book_${dist.bookId}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = bName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.width(44.dp)
                                )
                                Canvas(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(12.dp)
                                ) {
                                    val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    drawRoundRect(
                                        color = barTrack,
                                        size = size,
                                        cornerRadius = radius
                                    )
                                    drawRoundRect(
                                        color = if (isSelected) barSelected else barPrimary,
                                        size = Size(size.width * ratio, size.height),
                                        cornerRadius = radius
                                    )
                                }
                                Text(
                                    text = "${dist.occurrenceCount}",
                                    fontFamily = ScholarMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(34.dp)
                                )
                            }
                        }
                    }

                    if (detail.topGlosses.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Text(
                            text = "PRINCIPAIS TRADUÇÕES / GLOSAS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            detail.topGlosses.forEach { gl ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = "${gl.glossPt} (${gl.occurrenceCount})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (detail.occurrences.isNotEmpty() || detail.selectedBookFilterId != null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val filteredBookName = detail.selectedBookFilterId?.let { booksById[it]?.name }
                    Text(
                        text = if (filteredBookName != null) {
                            "Ocorrências em $filteredBookName (${detail.occurrences.size})"
                        } else {
                            "Ocorrências na Base Local (${detail.occurrences.size} de ${detail.totalOccurrenceCount.coerceAtLeast(detail.occurrences.size)})"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (detail.selectedBookFilterId != null) {
                        TextButton(onClick = { onFilterByBook(null) }) {
                            Text("Limpar filtro")
                        }
                    }
                }
                val visibleOccurrences = remember(detail.occurrences, occurrenceDisplayLimit) {
                    detail.occurrences.take(occurrenceDisplayLimit)
                }
                visibleOccurrences.forEach { occ ->
                    val book = booksById[occ.bookId]
                    Surface(
                        onClick = { onJumpToOccurrence(occ.bookId, occ.chapter, occ.verse) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${book?.name ?: "Livro"} ${occ.chapter}:${occ.verse}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${occ.originalText}  ·  ${occ.glossPt}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            MorphologyDecoder.compactOccurrenceLabel(occ.morphCode)?.let { readableMorph ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        text = readableMorph,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                if (detail.occurrences.size > occurrenceDisplayLimit) {
                    val remaining = detail.occurrences.size - occurrenceDisplayLimit
                    OutlinedButton(
                        onClick = { occurrenceDisplayLimit += 30 },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("strong_load_more_occurrences_button")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Mostrar mais ocorrências (${remaining.coerceAtMost(30)} de $remaining restantes)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LexicalSensesList(
    senses: List<LexicalSenseItem>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        senses.forEach { sense ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (sense.isSubSense) 16.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (sense.marker != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (sense.isSubSense) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        },
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = sense.marker,
                            fontFamily = ScholarMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (sense.isSubSense) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = sense.body,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.94f),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun OutlineDestinationPickerCard(
    title: String,
    outlines: List<OutlineWithTopics>,
    createNewLabel: String,
    testTagPrefix: String,
    onSelectOutlineId: (Long) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_picker")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            FilledTonalButton(
                onClick = { onSelectOutlineId(0L) },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_create_new")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = createNewLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (outlines.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                outlines.forEach { outlineItem ->
                    OutlinedButton(
                        onClick = { onSelectOutlineId(outlineItem.outline.id) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_target_${outlineItem.outline.id}")
                    ) {
                        Text(
                            text = "Enviar para: ${outlineItem.outline.title.ifBlank { "Esboço sem título" }}",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}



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
import com.example.domain.StudyCrossLinkEngine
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
    allNotes: List<VerseNote> = emptyList(),
    onInspectStrongCode: (String) -> Unit = {},
    onOpenOutline: ((OutlineWithTopics) -> Unit)? = null,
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
            allNotes = allNotes,
            onInspectStrongCode = onInspectStrongCode,
            onOpenOutline = onOpenOutline,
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
    allNotes: List<VerseNote> = emptyList(),
    onInspectStrongCode: (String) -> Unit = {},
    onOpenOutline: ((OutlineWithTopics) -> Unit)? = null,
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
                                    val detectedNoteLinks = remember(note.id, note.contentRich) {
                                        val extracted = StudyCrossLinkEngine.extractStudyLinks(note.contentRich)
                                        extracted.copy(
                                            verseLinks = extracted.verseLinks.filterNot {
                                                it.bookId == verse.bookId && it.chapter == verse.chapter && it.verseStart == verse.verse && it.verseEnd == verse.verse
                                            }
                                        )
                                    }
                                    if (!detectedNoteLinks.isEmpty) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            detectedNoteLinks.verseLinks.take(6).forEach { refLink ->
                                                Surface(
                                                    onClick = { onJumpToPassage(refLink.bookId, refLink.chapter, refLink.verseStart) },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("sheet_note_link_verse_${note.id}_${refLink.bookId}_${refLink.chapter}_${refLink.verseStart}")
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
                                            detectedNoteLinks.strongLinks.take(6).forEach { strongLink ->
                                                Surface(
                                                    onClick = { onInspectStrongCode(strongLink.code) },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("sheet_note_link_strong_${note.id}_${strongLink.code}")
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
                    } else {
                        SheetEmptyState(
                            icon = Icons.Rounded.EditNote,
                            title = "Nenhuma nota pessoal neste versículo",
                            subtitle = "Toque em \"+ Nova nota\" acima para escrever suas observações de estudo ou pregação."
                        )
                    }

                    // Bidirectional Backlinks: "Onde citei este versículo" (Esboços & Outras Notas)
                    val verseBacklinks = remember(verse.bookId, verse.chapter, verse.verse, allNotes, outlines) {
                        StudyCrossLinkEngine.findBacklinksForVerse(
                            bookId = verse.bookId,
                            chapter = verse.chapter,
                            verse = verse.verse,
                            allNotes = allNotes,
                            allOutlines = outlines
                        )
                    }
                    if (!verseBacklinks.isEmpty) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            ),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("verse_backlinks_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Citado nos seus Estudos (${verseBacklinks.totalCount})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                verseBacklinks.citingOutlines.forEach { citingOutline ->
                                    Surface(
                                        onClick = { onOpenOutline?.invoke(citingOutline) },
                                        enabled = onOpenOutline != null,
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("backlink_outline_${citingOutline.outline.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = "Esboço",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = citingOutline.outline.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (citingOutline.outline.baseReference.isNotBlank()) {
                                                    Text(
                                                        text = citingOutline.outline.baseReference,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = "Abrir esboço ${citingOutline.outline.title}",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                verseBacklinks.citingNotes.forEach { citingNote ->
                                    val noteBookName = booksById[citingNote.bookId]?.abbreviation ?: "L${citingNote.bookId}"
                                    Surface(
                                        onClick = { onJumpToPassage(citingNote.bookId, citingNote.chapter, citingNote.verse) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("backlink_note_${citingNote.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.tertiaryContainer
                                            ) {
                                                Text(
                                                    text = "$noteBookName ${citingNote.chapter}:${citingNote.verse}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = citingNote.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = "Ir para nota em $noteBookName ${citingNote.chapter}:${citingNote.verse}",
                                                tint = MaterialTheme.colorScheme.tertiary,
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
                        subtitle = "Este versículo não possui notas offline (Aquifer / Tyndale ou Pais da Igreja). Baixe clássicos como Matthew Henry, Calvino ou Scofield em Caderno > Biblioteca."
                    )
                } else {
                    val commentarySources = remember(effectiveResolvedCommentaries) {
                        effectiveResolvedCommentaries.map { it.commentary.source }.distinct()
                    }
                    var selectedCommentarySource by remember(verse.bookId, verse.chapter, verse.verse, commentarySources) {
                        mutableStateOf<String?>(null)
                    }
                    val visibleCommentaries = remember(effectiveResolvedCommentaries, selectedCommentarySource) {
                        if (selectedCommentarySource == null) {
                            effectiveResolvedCommentaries
                        } else {
                            effectiveResolvedCommentaries.filter { it.commentary.source == selectedCommentarySource }
                        }
                    }
                    var expandedCommentaryIds by remember(verse.bookId, verse.chapter, verse.verse, visibleCommentaries) {
                        val defaultExpanded = visibleCommentaries
                            .firstOrNull { !it.isPericopeContext }
                            ?.commentary?.id
                            ?: visibleCommentaries.firstOrNull()?.commentary?.id
                        mutableStateOf(setOfNotNull(defaultExpanded))
                    }
                    val hasUntranslated = remember(visibleCommentaries) {
                        visibleCommentaries.any { item ->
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
                                    text = "Comentários Bíblicos (${visibleCommentaries.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            if (visibleCommentaries.size > 1 && onSendAllCommentariesToOutline != null) {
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
                                            text = "+ Todos (${visibleCommentaries.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }

                        if (commentarySources.size > 1) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item(key = "all_sources") {
                                    FilterChip(
                                        selected = selectedCommentarySource == null,
                                        onClick = { selectedCommentarySource = null },
                                        label = {
                                            Text("Todos (${effectiveResolvedCommentaries.size})")
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("commentary_source_chip_all")
                                    )
                                }
                                items(commentarySources, key = { it }) { src ->
                                    val count = effectiveResolvedCommentaries.count { it.commentary.source == src }
                                    val shortLabel = src
                                        .substringBefore(" (")
                                        .trim()
                                    val chipTag = shortLabel.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                                    FilterChip(
                                        selected = selectedCommentarySource == src,
                                        onClick = {
                                            selectedCommentarySource = if (selectedCommentarySource == src) null else src
                                        },
                                        label = {
                                            Text("$shortLabel ($count)")
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("commentary_source_chip_$chipTag")
                                    )
                                }
                            }
                        }

                        if (showAllCommentariesOutlinePicker && onSendAllCommentariesToOutline != null) {
                            OutlineDestinationPickerCard(
                                title = "Enviar todos os ${visibleCommentaries.size} comentários para:",
                                outlines = outlines,
                                createNewLabel = "Criar novo esboço com todos os comentários",
                                testTagPrefix = "all_commentaries_outline",
                                onSelectOutlineId = { targetId ->
                                    onSendAllCommentariesToOutline(
                                        targetId,
                                        visibleCommentaries.map { it.commentary }
                                    )
                                    showAllCommentariesOutlinePicker = false
                                }
                            )
                        }

                        visibleCommentaries.forEach { item ->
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
internal fun VersionComparisonCard(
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
internal fun SheetEmptyState(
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


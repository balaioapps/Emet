package com.example.ui.components

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.BibleBook
import com.example.data.model.BibleVerse
import com.example.data.model.InterlinearWord
import com.example.data.model.VerseCommentary
import com.example.data.repository.ImageStudioPreferences
import com.example.domain.MiniOutlineCategorySeal
import com.example.domain.MiniOutlineVideoExporter
import com.example.domain.SavedStudioStyle
import com.example.domain.StrongImageInfo
import com.example.domain.StudioSmartHighlighter
import com.example.domain.TheologicalSynthesisPayload
import com.example.domain.TheologicalSynthesisVideoBuilder
import com.example.domain.VerseImageAspectRatio
import com.example.domain.VerseImageBackgroundTheme
import com.example.domain.VerseImageConfig
import com.example.domain.VerseImageContentMode
import com.example.domain.VerseImageFontStyle
import com.example.domain.VerseImageFrameStyle
import com.example.domain.VerseImageGenerator
import com.example.domain.VerseImageLineSpacing
import com.example.domain.VerseImageOrnamentStyle
import com.example.domain.VerseImageOutputFormat
import com.example.domain.VerseImagePreset
import com.example.domain.VerseImageQuoteStyle
import com.example.domain.VerseImageReferenceStyle
import com.example.domain.VerseImageTextAlignment
import com.example.domain.VerseImageTextShadowStyle
import com.example.domain.VerseImageTextureStyle
import com.example.domain.VerseImageVerticalPosition
import com.example.domain.VideoPaceMode
import com.example.domain.VideoQualityTier
import com.example.domain.VideoTransitionStyle
import com.example.domain.VideoWordAnimationStyle
import com.example.domain.WordMarkup
import com.example.domain.WordMarkupColor
import com.example.domain.WordMarkupStyle
import com.example.domain.WordSizeScale
import com.example.ui.screens.BookChapterVersePickerSheet
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ScholarMonoFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

private enum class StudioControlTab(val label: String, val tagSuffix: String) {
    CONTENT("Conteúdo", "content"),
    STYLE("Estilo", "style"),
    BACKGROUND("Fundo", "background"),
    VIDEO("Vídeo", "video")
}

private data class StudioStyleSnapshot(
    val customPhotoUri: Uri?,
    val backgroundTheme: VerseImageBackgroundTheme,
    val textureStyle: VerseImageTextureStyle,
    val frameStyle: VerseImageFrameStyle,
    val fontStyle: VerseImageFontStyle,
    val lineSpacing: VerseImageLineSpacing,
    val textAlignment: VerseImageTextAlignment,
    val textScale: Float,
    val textShadowStyle: VerseImageTextShadowStyle,
    val verticalPosition: VerseImageVerticalPosition,
    val quoteStyle: VerseImageQuoteStyle,
    val referenceStyle: VerseImageReferenceStyle,
    val showTranslationCode: Boolean,
    val ornamentStyle: VerseImageOrnamentStyle,
    val footerText: String,
    val videoPace: VideoPaceMode,
    val videoTransition: VideoTransitionStyle,
    val videoQuality: VideoQualityTier,
    val videoKenBurnsEnabled: Boolean,
    val videoWordAnimation: VideoWordAnimationStyle
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseImageStudioSheet(
    verse: BibleVerse,
    verses: List<BibleVerse> = listOf(verse),
    book: BibleBook?,
    interlinearWords: List<InterlinearWord> = emptyList(),
    commentaries: List<VerseCommentary> = emptyList(),
    @Suppress("UNUSED_PARAMETER") presetStrongInfo: StrongImageInfo? = null,
    @Suppress("UNUSED_PARAMETER") onLoadVerseInterlinear: (suspend (bookId: Int, chapter: Int, verse: Int) -> List<InterlinearWord>)? = null,
    @Suppress("UNUSED_PARAMETER") onResolveStrongInfo: suspend (InterlinearWord) -> StrongImageInfo? = { null },
    initialMode: VerseImageContentMode = VerseImageContentMode.VERSE,
    initialOutputFormat: VerseImageOutputFormat = VerseImageOutputFormat.PNG,
    initialMiniOutlineTitle: String = "",
    initialMiniOutlineBody: String = "",
    initialSynthesisPayload: TheologicalSynthesisPayload? = null,
    availableBooks: List<BibleBook> = emptyList(),
    onResolveBaseVerse: (suspend (bookId: Int, chapter: Int, verse: Int) -> BibleVerse?)? = null,
    initialStudioPrefs: ImageStudioPreferences = ImageStudioPreferences(),
    onPersistStudioPrefs: (ImageStudioPreferences) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val autoSynthesisPayload = remember(initialSynthesisPayload, verse, book, interlinearWords, commentaries) {
        initialSynthesisPayload ?: TheologicalSynthesisVideoBuilder.buildPayload(
            verse = verse,
            bookName = book?.name ?: "Livro",
            sense = null,
            interlinearWords = interlinearWords,
            commentaries = commentaries
        )
    }
    var synthesisPayload by remember(autoSynthesisPayload) {
        mutableStateOf(autoSynthesisPayload)
    }

    var contentMode by remember(initialMode) { mutableStateOf(initialMode) }
    var outputFormat by remember(initialOutputFormat) { mutableStateOf(initialOutputFormat) }
    var miniOutlineTitle by remember(initialMiniOutlineTitle) { mutableStateOf(initialMiniOutlineTitle.take(70)) }
    var miniOutlineBody by remember(initialMiniOutlineBody) { mutableStateOf(initialMiniOutlineBody.take(420)) }
    var showBaseVerseTextInMiniOutline by remember { mutableStateOf(false) }
    var categorySeal by remember(initialMode) {
        mutableStateOf(
            if (initialMode == VerseImageContentMode.THEOLOGICAL_SYNTHESIS) {
                MiniOutlineCategorySeal.EXEGESE
            } else {
                MiniOutlineCategorySeal.PASSAPORTE
            }
        )
    }
    var passportStyleEnabled by remember { mutableStateOf(true) }
    var customCategorySealText by remember { mutableStateOf("") }

    var customBaseVerse by remember(verse) { mutableStateOf<BibleVerse?>(null) }
    var customBaseBook by remember(book) { mutableStateOf<BibleBook?>(null) }
    var showBaseVersePicker by remember { mutableStateOf(false) }

    val effectiveSingleVerse = customBaseVerse ?: verse
    val effectiveBook = customBaseBook ?: book

    val normalizedVerses = remember(effectiveSingleVerse, verses, customBaseVerse) {
        if (customBaseVerse == null && verses.size > 1) verses.sortedBy { it.verse } else listOf(effectiveSingleVerse)
    }
    var useAllSelectedVerses by remember(normalizedVerses) {
        mutableStateOf(normalizedVerses.size > 1)
    }
    val activeVerses = remember(normalizedVerses, useAllSelectedVerses, effectiveSingleVerse) {
        if (useAllSelectedVerses && normalizedVerses.size > 1) normalizedVerses else listOf(effectiveSingleVerse)
    }
    val activePassageText = remember(activeVerses) {
        VerseImageGenerator.formatMultiVerseText(activeVerses)
    }
    val referenceText = remember(effectiveBook, activeVerses) {
        VerseImageGenerator.formatMultiVerseReference(effectiveBook?.name ?: "Livro", activeVerses)
    }
    val words = remember(contentMode, activePassageText, miniOutlineBody) {
        val source = if (contentMode == VerseImageContentMode.MINI_OUTLINE) {
            miniOutlineBody.trim()
        } else {
            activePassageText
        }
        if (source.isBlank()) emptyList() else VerseImageGenerator.tokenizeVerseWords(source)
    }

    var activeControlTab by rememberSaveable(initialMode, initialOutputFormat) {
        mutableStateOf(
            when {
                initialMode == VerseImageContentMode.THEOLOGICAL_SYNTHESIS -> StudioControlTab.CONTENT
                initialMode == VerseImageContentMode.MINI_OUTLINE -> StudioControlTab.CONTENT
                initialOutputFormat == VerseImageOutputFormat.VIDEO_MP4 -> StudioControlTab.VIDEO
                else -> StudioControlTab.STYLE
            }
        )
    }
    var selectedStyle by remember { mutableStateOf(WordMarkupStyle.CIRCLE) }
    var selectedColor by remember { mutableStateOf(WordMarkupColor.GOLD) }
    var selectedSizeScale by remember { mutableStateOf(WordSizeScale.NORMAL) }
    var selectedBold by remember { mutableStateOf(true) }
    var isRangeSelectionMode by remember { mutableStateOf(false) }
    var rangeAnchorIndex by remember(contentMode, activePassageText, miniOutlineBody) { mutableStateOf<Int?>(null) }
    var verseWordMarkups by remember(activePassageText) { mutableStateOf<Map<Int, WordMarkup>>(emptyMap()) }
    var miniOutlineWordMarkups by remember { mutableStateOf<Map<Int, WordMarkup>>(emptyMap()) }

    LaunchedEffect(miniOutlineBody) {
        val maxWords = if (miniOutlineBody.isBlank()) 0 else VerseImageGenerator.tokenizeVerseWords(miniOutlineBody).size
        if (miniOutlineWordMarkups.keys.any { it >= maxWords }) {
            miniOutlineWordMarkups = miniOutlineWordMarkups.filterKeys { it < maxWords }
        }
    }

    val activeWordMarkups = if (contentMode == VerseImageContentMode.MINI_OUTLINE) {
        miniOutlineWordMarkups
    } else {
        verseWordMarkups
    }

    var aspectRatio by remember { mutableStateOf(VerseImageAspectRatio.fromName(initialStudioPrefs.aspectRatioName)) }
    var backgroundTheme by remember { mutableStateOf(VerseImageBackgroundTheme.fromName(initialStudioPrefs.themeName)) }
    var textureStyle by remember { mutableStateOf(VerseImageTextureStyle.fromName(initialStudioPrefs.textureStyleName)) }
    var customPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var dimOverlayAlpha by remember { mutableFloatStateOf(0.55f) }
    var fontStyle by remember { mutableStateOf(VerseImageFontStyle.fromName(initialStudioPrefs.fontStyleName)) }
    var lineSpacing by remember { mutableStateOf(VerseImageLineSpacing.fromName(initialStudioPrefs.lineSpacingName)) }
    var textAlignment by remember { mutableStateOf(VerseImageTextAlignment.fromName(initialStudioPrefs.textAlignmentName)) }
    var textScale by remember { mutableFloatStateOf(initialStudioPrefs.textScale.coerceIn(0.80f, 1.25f)) }
    var textShadowStyle by remember { mutableStateOf(VerseImageTextShadowStyle.fromName(initialStudioPrefs.textShadowStyleName)) }
    var frameStyle by remember { mutableStateOf(VerseImageFrameStyle.fromName(initialStudioPrefs.frameStyleName)) }
    var quoteStyle by remember { mutableStateOf(VerseImageQuoteStyle.fromName(initialStudioPrefs.quoteStyleName)) }
    var verticalPosition by remember { mutableStateOf(VerseImageVerticalPosition.fromName(initialStudioPrefs.verticalPositionName)) }
    var referenceStyle by remember { mutableStateOf(VerseImageReferenceStyle.fromName(initialStudioPrefs.referenceStyleName)) }
    var showTranslationCode by remember { mutableStateOf(initialStudioPrefs.showTranslationCode) }
    var ornamentStyle by remember { mutableStateOf(VerseImageOrnamentStyle.fromName(initialStudioPrefs.ornamentStyleName)) }
    var videoPace by remember { mutableStateOf(VideoPaceMode.fromName(initialStudioPrefs.videoPaceName)) }
    var videoTransition by remember { mutableStateOf(VideoTransitionStyle.fromName(initialStudioPrefs.videoTransitionName)) }
    var videoQuality by remember { mutableStateOf(VideoQualityTier.fromName(initialStudioPrefs.videoQualityName)) }
    var videoKenBurnsEnabled by remember { mutableStateOf(initialStudioPrefs.videoKenBurnsEnabled) }
    var videoWordAnimation by remember {
        mutableStateOf(
            VideoWordAnimationStyle.fromName(
                initialStudioPrefs.videoWordAnimationName,
                initialStudioPrefs.videoWordSpotlightEnabled
            )
        )
    }

    var footerText by remember { mutableStateOf(initialStudioPrefs.defaultFooter) }
    var savedStyles by remember(initialStudioPrefs.savedStylesJson) {
        mutableStateOf(SavedStudioStyle.decodeList(initialStudioPrefs.savedStylesJson))
    }
    var undoStyleSnapshot by remember { mutableStateOf<StudioStyleSnapshot?>(null) }
    var showSaveStyleDialog by remember { mutableStateOf(false) }
    var newStyleNameInput by remember { mutableStateOf("") }
    var showFullscreenImagePreview by remember { mutableStateOf(false) }

    var isSharing by remember { mutableStateOf(false) }
    var isSavingGallery by remember { mutableStateOf(false) }
    var videoExportProgress by remember { mutableStateOf<Float?>(null) }
    var saveFeedbackMessage by remember { mutableStateOf<String?>(null) }

    var isVideoPlaying by remember { mutableStateOf(true) }
    var isVideoLooping by remember { mutableStateOf(true) }
    var isScrubbingSlider by remember { mutableStateOf(false) }
    var showFullscreenVideoPreview by remember { mutableStateOf(false) }
    var videoElapsedMs by remember { mutableLongStateOf(0L) }
    var videoScrubTrigger by remember { mutableIntStateOf(0) }

    fun captureStyleSnapshot(): StudioStyleSnapshot = StudioStyleSnapshot(
        customPhotoUri = customPhotoUri,
        backgroundTheme = backgroundTheme,
        textureStyle = textureStyle,
        frameStyle = frameStyle,
        fontStyle = fontStyle,
        lineSpacing = lineSpacing,
        textAlignment = textAlignment,
        textScale = textScale,
        textShadowStyle = textShadowStyle,
        verticalPosition = verticalPosition,
        quoteStyle = quoteStyle,
        referenceStyle = referenceStyle,
        showTranslationCode = showTranslationCode,
        ornamentStyle = ornamentStyle,
        footerText = footerText,
        videoPace = videoPace,
        videoTransition = videoTransition,
        videoQuality = videoQuality,
        videoKenBurnsEnabled = videoKenBurnsEnabled,
        videoWordAnimation = videoWordAnimation
    )

    fun restoreStyleSnapshot(snap: StudioStyleSnapshot) {
        customPhotoUri = snap.customPhotoUri
        backgroundTheme = snap.backgroundTheme
        textureStyle = snap.textureStyle
        frameStyle = snap.frameStyle
        fontStyle = snap.fontStyle
        lineSpacing = snap.lineSpacing
        textAlignment = snap.textAlignment
        textScale = snap.textScale
        textShadowStyle = snap.textShadowStyle
        verticalPosition = snap.verticalPosition
        quoteStyle = snap.quoteStyle
        referenceStyle = snap.referenceStyle
        showTranslationCode = snap.showTranslationCode
        ornamentStyle = snap.ornamentStyle
        footerText = snap.footerText
        videoPace = snap.videoPace
        videoTransition = snap.videoTransition
        videoQuality = snap.videoQuality
        videoKenBurnsEnabled = snap.videoKenBurnsEnabled
        videoWordAnimation = snap.videoWordAnimation
    }

    fun applySavedStyle(style: SavedStudioStyle) {
        customPhotoUri = null
        backgroundTheme = VerseImageBackgroundTheme.fromName(style.themeName)
        textureStyle = VerseImageTextureStyle.fromName(style.textureStyleName)
        frameStyle = VerseImageFrameStyle.fromName(style.frameStyleName)
        fontStyle = VerseImageFontStyle.fromName(style.fontStyleName)
        lineSpacing = VerseImageLineSpacing.fromName(style.lineSpacingName)
        textAlignment = VerseImageTextAlignment.fromName(style.textAlignmentName)
        textScale = style.textScale.coerceIn(0.80f, 1.25f)
        textShadowStyle = VerseImageTextShadowStyle.fromName(style.textShadowStyleName)
        verticalPosition = VerseImageVerticalPosition.fromName(style.verticalPositionName)
        quoteStyle = VerseImageQuoteStyle.fromName(style.quoteStyleName)
        referenceStyle = VerseImageReferenceStyle.fromName(style.referenceStyleName)
        showTranslationCode = style.showTranslationCode
        ornamentStyle = VerseImageOrnamentStyle.fromName(style.ornamentStyleName)
        footerText = style.defaultFooter.take(65)
        videoPace = VideoPaceMode.fromName(style.videoPaceName)
        videoTransition = VideoTransitionStyle.fromName(style.videoTransitionName)
        videoQuality = VideoQualityTier.fromName(style.videoQualityName)
        videoKenBurnsEnabled = style.videoKenBurnsEnabled
        videoWordAnimation = VideoWordAnimationStyle.fromName(
            style.videoWordAnimationName,
            style.videoWordSpotlightEnabled
        )
    }

    fun buildCurrentPrefs(overrideStyles: List<SavedStudioStyle> = savedStyles): ImageStudioPreferences =
        ImageStudioPreferences(
            aspectRatioName = aspectRatio.name,
            themeName = backgroundTheme.name,
            fontStyleName = fontStyle.name,
            lineSpacingName = lineSpacing.name,
            textureStyleName = textureStyle.name,
            textAlignmentName = textAlignment.name,
            frameStyleName = frameStyle.name,
            quoteStyleName = quoteStyle.name,
            verticalPositionName = verticalPosition.name,
            referenceStyleName = referenceStyle.name,
            showTranslationCode = showTranslationCode,
            ornamentStyleName = ornamentStyle.name,
            textScale = textScale,
            textShadowStyleName = textShadowStyle.name,
            showWatermark = true,
            defaultFooter = footerText.trim(),
            videoPaceName = videoPace.name,
            videoTransitionName = videoTransition.name,
            videoQualityName = videoQuality.name,
            videoKenBurnsEnabled = videoKenBurnsEnabled,
            videoWordSpotlightEnabled = videoWordAnimation != VideoWordAnimationStyle.NONE,
            videoWordAnimationName = videoWordAnimation.name,
            savedStylesJson = SavedStudioStyle.encodeList(overrideStyles)
        )

    LaunchedEffect(
        aspectRatio,
        backgroundTheme,
        fontStyle,
        lineSpacing,
        textureStyle,
        textAlignment,
        frameStyle,
        quoteStyle,
        verticalPosition,
        referenceStyle,
        showTranslationCode,
        ornamentStyle,
        textScale,
        textShadowStyle,
        footerText,
        videoPace,
        videoTransition,
        videoQuality,
        videoKenBurnsEnabled,
        videoWordAnimation
    ) {
        delay(280L)
        onPersistStudioPrefs(buildCurrentPrefs())
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            customPhotoUri = uri
            if (textShadowStyle == VerseImageTextShadowStyle.NONE) {
                textShadowStyle = VerseImageTextShadowStyle.SOFT
            }
        }
    }

    val currentConfig = remember(
        activePassageText,
        referenceText,
        effectiveSingleVerse.translationId,
        aspectRatio,
        activeWordMarkups,
        backgroundTheme,
        textureStyle,
        customPhotoUri,
        dimOverlayAlpha,
        fontStyle,
        lineSpacing,
        textAlignment,
        textScale,
        textShadowStyle,
        frameStyle,
        quoteStyle,
        verticalPosition,
        referenceStyle,
        showTranslationCode,
        ornamentStyle,
        footerText,
        contentMode,
        miniOutlineTitle,
        miniOutlineBody,
        showBaseVerseTextInMiniOutline,
        categorySeal,
        passportStyleEnabled,
        customCategorySealText,
        videoPace,
        videoTransition,
        videoQuality,
        videoKenBurnsEnabled,
        videoWordAnimation,
        synthesisPayload
    ) {
        VerseImageConfig(
            verseText = activePassageText,
            referenceText = referenceText,
            translationCode = effectiveSingleVerse.translationId,
            aspectRatio = aspectRatio,
            wordMarkups = activeWordMarkups,
            backgroundTheme = backgroundTheme,
            textureStyle = textureStyle,
            customBackgroundUri = customPhotoUri,
            dimOverlayAlpha = dimOverlayAlpha,
            fontStyle = fontStyle,
            lineSpacing = lineSpacing,
            textAlignment = textAlignment,
            textScale = textScale,
            textShadowStyle = textShadowStyle,
            frameStyle = frameStyle,
            quoteStyle = quoteStyle,
            verticalPosition = verticalPosition,
            referenceStyle = referenceStyle,
            showTranslationCode = showTranslationCode,
            ornamentStyle = ornamentStyle,
            showWatermark = true,
            footerText = footerText,
            contentMode = contentMode,
            miniOutlineTitle = miniOutlineTitle,
            miniOutlineBody = miniOutlineBody,
            showBaseVerseTextInMiniOutline = showBaseVerseTextInMiniOutline,
            categorySeal = categorySeal,
            passportStyleEnabled = passportStyleEnabled,
            customCategorySealText = customCategorySealText,
            videoPace = videoPace,
            videoTransition = videoTransition,
            videoQuality = videoQuality,
            videoKenBurnsEnabled = videoKenBurnsEnabled,
            videoWordSpotlightEnabled = videoWordAnimation != VideoWordAnimationStyle.NONE,
            videoWordAnimation = videoWordAnimation,
            synthesisPayload = synthesisPayload
        )
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri: Uri? ->
        if (uri != null) {
            isSavingGallery = true
            scope.launch {
                val res = VerseImageGenerator.saveVerseImageToUri(context, uri, currentConfig)
                isSavingGallery = false
                res.onSuccess { msg ->
                    saveFeedbackMessage = msg
                    onShowMessage(msg)
                }.onFailure { err ->
                    val errMsg = err.message ?: "Não foi possível salvar a imagem."
                    saveFeedbackMessage = errMsg
                    onShowMessage(errMsg)
                }
            }
        }
    }

    val createVideoDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4")
    ) { uri: Uri? ->
        if (uri != null) {
            isSavingGallery = true
            videoExportProgress = 0f
            scope.launch {
                val res = MiniOutlineVideoExporter.saveVideoToUri(context, uri, currentConfig) { p ->
                    videoExportProgress = p
                }
                isSavingGallery = false
                videoExportProgress = null
                res.onSuccess { msg ->
                    saveFeedbackMessage = msg
                    onShowMessage(msg)
                }.onFailure { err ->
                    val errMsg = err.message ?: "Não foi possível salvar o vídeo MP4."
                    saveFeedbackMessage = errMsg
                    onShowMessage(errMsg)
                }
            }
        }
    }

    val isVideoPreviewMode = outputFormat == VerseImageOutputFormat.VIDEO_MP4
    val passportTimeline = remember(currentConfig, isVideoPreviewMode) {
        if (isVideoPreviewMode) MiniOutlineVideoExporter.buildTimeline(currentConfig) else null
    }

    var previewResources by remember { mutableStateOf<MiniOutlineVideoExporter.ExportRenderResources?>(null) }
    LaunchedEffect(
        isVideoPreviewMode,
        aspectRatio,
        backgroundTheme,
        textureStyle,
        customPhotoUri,
        dimOverlayAlpha,
        frameStyle,
        fontStyle,
        footerText
    ) {
        if (!isVideoPreviewMode) {
            previewResources?.recycle()
            previewResources = null
            return@LaunchedEffect
        }
        val built = withContext(Dispatchers.Default) {
            runCatching {
                MiniOutlineVideoExporter.preparePreviewResources(context, currentConfig)
            }.getOrNull()
        }
        val old = previewResources
        previewResources = built
        old?.recycle()
    }
    DisposableEffect(Unit) {
        onDispose {
            previewResources?.recycle()
            previewResources = null
        }
    }

    var previewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(currentConfig, isVideoPreviewMode) {
        if (isVideoPreviewMode) return@LaunchedEffect
        if (previewBitmap != null) {
            delay(75L)
        }
        val rendered = withContext(Dispatchers.Default) {
            runCatching {
                VerseImageGenerator.renderVerseBitmap(context, currentConfig, previewMode = true)
            }.getOrNull()
        }
        if (rendered != null) {
            previewBitmap = rendered
        }
    }

    LaunchedEffect(
        isVideoPreviewMode,
        previewResources,
        currentConfig,
        passportTimeline,
        isVideoPlaying,
        isVideoLooping,
        isScrubbingSlider,
        videoScrubTrigger
    ) {
        val resources = previewResources ?: return@LaunchedEffect
        val timeline = passportTimeline ?: return@LaunchedEffect
        if (!isVideoPreviewMode) return@LaunchedEffect

        val totalMs = timeline.totalDurationMs.coerceAtLeast(1000L)
        var bufA: android.graphics.Bitmap? = null
        var bufB: android.graphics.Bitmap? = null
        var useA = true

        suspend fun drawStep(atMs: Long) {
            val targetBuf = if (useA) bufA else bufB
            val rendered = withContext(Dispatchers.Default) {
                runCatching {
                    MiniOutlineVideoExporter.renderPreviewFrame(
                        resources = resources,
                        config = currentConfig,
                        timeline = timeline,
                        elapsedMs = atMs,
                        reusableTarget = targetBuf
                    )
                }.getOrNull()
            }
            if (rendered != null) {
                if (useA) bufA = rendered else bufB = rendered
                useA = !useA
                previewBitmap = rendered
            }
        }

        drawStep(videoElapsedMs.coerceIn(0L, totalMs))
        while (isVideoPlaying && !isScrubbingSlider) {
            delay(42L)
            val rawNext = videoElapsedMs + 42L
            if (rawNext >= totalMs) {
                if (isVideoLooping) {
                    videoElapsedMs = rawNext % totalMs
                    drawStep(videoElapsedMs)
                } else {
                    videoElapsedMs = totalMs
                    drawStep(totalMs)
                    isVideoPlaying = false
                    break
                }
            } else {
                videoElapsedMs = rawNext
                drawStep(rawNext)
            }
        }
    }

    FullScreenModalSurface(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        val visibleControlTabs = remember(isVideoPreviewMode) {
            if (isVideoPreviewMode) {
                listOf(
                    StudioControlTab.CONTENT,
                    StudioControlTab.STYLE,
                    StudioControlTab.BACKGROUND,
                    StudioControlTab.VIDEO
                )
            } else {
                listOf(
                    StudioControlTab.CONTENT,
                    StudioControlTab.STYLE,
                    StudioControlTab.BACKGROUND
                )
            }
        }
        if (activeControlTab !in visibleControlTabs) {
            activeControlTab = StudioControlTab.STYLE
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp)
        ) {
            // 1. Pinned Compact Studio Top Bar + Unified Mode/Format Switcher
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Estúdio de Arte & Vídeo",
                            fontFamily = EditorialSerifFamily,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = buildString {
                                when (contentMode) {
                                    VerseImageContentMode.THEOLOGICAL_SYNTHESIS -> append("Síntese · $referenceText")
                                    VerseImageContentMode.MINI_OUTLINE -> append("Mini Esboço · $referenceText")
                                    VerseImageContentMode.VERSE -> append(referenceText)
                                }
                                append(" · ")
                                if (isVideoPreviewMode) {
                                    append("MP4 ${videoQuality.shortBadge} · ${aspectRatio.badge}")
                                } else {
                                    append("PNG ${aspectRatio.badge} (${aspectRatio.widthPx}×${aspectRatio.heightPx})")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_verse_image_studio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar estúdio de imagem",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Cohesive Mode & Output Format Bar
                val visibleContentModes = remember(synthesisPayload, contentMode) {
                    if (synthesisPayload != null || contentMode == VerseImageContentMode.THEOLOGICAL_SYNTHESIS) {
                        listOf(
                            VerseImageContentMode.VERSE,
                            VerseImageContentMode.MINI_OUTLINE,
                            VerseImageContentMode.THEOLOGICAL_SYNTHESIS
                        )
                    } else {
                        listOf(
                            VerseImageContentMode.VERSE,
                            VerseImageContentMode.MINI_OUTLINE
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.weight(1.45f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            visibleContentModes.forEach { modeOption ->
                                val active = contentMode == modeOption
                                Surface(
                                    onClick = {
                                        contentMode = modeOption
                                        rangeAnchorIndex = null
                                        if (modeOption == VerseImageContentMode.MINI_OUTLINE ||
                                            modeOption == VerseImageContentMode.THEOLOGICAL_SYNTHESIS
                                        ) {
                                            activeControlTab = StudioControlTab.CONTENT
                                        }
                                        if (outputFormat == VerseImageOutputFormat.VIDEO_MP4) {
                                            videoElapsedMs = 0L
                                            videoScrubTrigger++
                                        }
                                    },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .testTag("studio_mode_${modeOption.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = when (modeOption) {
                                                VerseImageContentMode.THEOLOGICAL_SYNTHESIS -> "Síntese"
                                                VerseImageContentMode.MINI_OUTLINE -> "Esboço"
                                                VerseImageContentMode.VERSE -> "Versículo"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            VerseImageOutputFormat.entries.forEach { fmt ->
                                val picked = outputFormat == fmt
                                val fmtIcon = if (fmt == VerseImageOutputFormat.VIDEO_MP4) {
                                    Icons.Rounded.Movie
                                } else {
                                    Icons.Rounded.Image
                                }
                                Surface(
                                    onClick = {
                                        outputFormat = fmt
                                        if (fmt == VerseImageOutputFormat.VIDEO_MP4) {
                                            if (contentMode == VerseImageContentMode.MINI_OUTLINE) {
                                                passportStyleEnabled = true
                                            }
                                            activeControlTab = StudioControlTab.VIDEO
                                            isVideoPlaying = true
                                            videoElapsedMs = 0L
                                            videoScrubTrigger++
                                        } else if (activeControlTab == StudioControlTab.VIDEO) {
                                            activeControlTab = StudioControlTab.STYLE
                                        }
                                    },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (picked) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .testTag("output_format_${fmt.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = fmtIcon,
                                            contentDescription = null,
                                            tint = if (picked) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (fmt == VerseImageOutputFormat.VIDEO_MP4) "MP4" else "PNG",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                            color = if (picked) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Shared Live Preview Aspect Animation
            val animatedAspect by animateFloatAsState(
                targetValue = aspectRatio.previewRatio,
                animationSpec = spring(stiffness = 380f),
                label = "studio_preview_aspect"
            )

            // Helper lambda blocks for Preview Card, Quick Actions Rail, Video Transport, and Tab Controls
            @Composable
            fun PreviewCardSurface(modifier: Modifier = Modifier) {
                Box(
                    modifier = modifier,
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 6.dp,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .aspectRatio(animatedAspect)
                            .fillMaxSize()
                            .clickable {
                                if (isVideoPreviewMode) {
                                    showFullscreenVideoPreview = true
                                } else if (previewBitmap != null) {
                                    showFullscreenImagePreview = true
                                }
                            }
                            .testTag("studio_live_preview_surface")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            val bmp = previewBitmap
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = if (isVideoPreviewMode) {
                                        "Pré-visualização do vídeo ${aspectRatio.badge}. Toque para tela cheia"
                                    } else {
                                        "Pré-visualização da imagem ${aspectRatio.badge}. Toque para ampliar"
                                    },
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isVideoPreviewMode) Icons.Rounded.Fullscreen else Icons.Rounded.ZoomIn,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .padding(5.dp)
                                        .size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            @Composable
            fun VideoTransportCard(compact: Boolean) {
                val timeline = passportTimeline ?: return
                val totalDurationMs = timeline.totalDurationMs.coerceAtLeast(1L)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = if (compact) 4.dp else 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (!isVideoPlaying && videoElapsedMs >= totalDurationMs) {
                                        videoElapsedMs = 0L
                                    }
                                    isVideoPlaying = !isVideoPlaying
                                },
                                modifier = Modifier
                                    .size(if (compact) 40.dp else 48.dp)
                                    .testTag("video_preview_play_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (isVideoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isVideoPlaying) "Pausar vídeo" else "Reproduzir vídeo",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    videoElapsedMs = 0L
                                    isVideoPlaying = true
                                    videoScrubTrigger++
                                },
                                modifier = Modifier
                                    .size(if (compact) 40.dp else 48.dp)
                                    .testTag("video_preview_restart_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = "Reiniciar vídeo",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { isVideoLooping = !isVideoLooping },
                                modifier = Modifier
                                    .size(if (compact) 40.dp else 48.dp)
                                    .testTag("video_preview_loop_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Repeat,
                                    contentDescription = if (isVideoLooping) "Repetição contínua ativa" else "Repetição contínua desativada",
                                    tint = if (isVideoLooping) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%.1fs / %.1fs",
                                    videoElapsedMs / 1000f,
                                    totalDurationMs / 1000f
                                ),
                                fontFamily = ScholarMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(
                                onClick = { showFullscreenVideoPreview = true },
                                modifier = Modifier
                                    .size(if (compact) 40.dp else 48.dp)
                                    .testTag("video_preview_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = "Prévia em tela cheia",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Slider(
                            value = videoElapsedMs.toFloat().coerceIn(0f, totalDurationMs.toFloat()),
                            onValueChange = { nextVal ->
                                isScrubbingSlider = true
                                videoElapsedMs = nextVal.toLong().coerceIn(0L, totalDurationMs)
                                videoScrubTrigger++
                            },
                            onValueChangeFinished = {
                                isScrubbingSlider = false
                                videoScrubTrigger++
                            },
                            valueRange = 0f..totalDurationMs.toFloat(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .testTag("video_timeline_slider")
                        )
                    }
                }
            }

            fun triggerRandomStyle() {
                undoStyleSnapshot = captureStyleSnapshot()
                val randomStyle = VerseImageGenerator.generateRandomHarmonicStyle(
                    currentTheme = backgroundTheme,
                    currentFont = fontStyle
                )
                customPhotoUri = null
                backgroundTheme = randomStyle.theme
                fontStyle = randomStyle.fontStyle
                lineSpacing = randomStyle.lineSpacing
                textureStyle = randomStyle.textureStyle
                textAlignment = randomStyle.textAlignment
                frameStyle = randomStyle.frameStyle
                quoteStyle = randomStyle.quoteStyle
                verticalPosition = randomStyle.verticalPosition
                referenceStyle = randomStyle.referenceStyle
                ornamentStyle = randomStyle.ornamentStyle
            }

            @Composable
            fun ControlTabStrip() {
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
                        visibleControlTabs.forEach { tab ->
                            val selected = activeControlTab == tab
                            Surface(
                                onClick = { activeControlTab = tab },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .testTag("studio_tab_${tab.tagSuffix}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            @Composable
            fun ScrollableTabBody(modifier: Modifier = Modifier) {
                Column(
                    modifier = modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (activeControlTab) {
                        StudioControlTab.CONTENT -> {
                            if (contentMode == VerseImageContentMode.VERSE && normalizedVerses.size > 1) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = useAllSelectedVerses,
                                        onClick = { useAllSelectedVerses = true },
                                        label = { Text("${normalizedVerses.size} versículos juntos") },
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("studio_mode_multi_verse")
                                    )
                                    FilterChip(
                                        selected = !useAllSelectedVerses,
                                        onClick = { useAllSelectedVerses = false },
                                        label = { Text("Só v.${effectiveSingleVerse.verse}") },
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("studio_mode_single_verse")
                                    )
                                }
                            }

                            val activePayload = synthesisPayload
                            if (contentMode == VerseImageContentMode.THEOLOGICAL_SYNTHESIS && activePayload != null) {
                                Column(
                                    modifier = Modifier.testTag("studio_section_${StudioSection.SYNTHESIS.name.lowercase()}"),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StudioTabSectionHeading(
                                        icon = Icons.Rounded.AutoAwesome,
                                        title = "Roteiro da Síntese Teológica",
                                        subtitle = "${activePayload.activeTopics.size} tópicos · ${activePayload.activeOriginalTerms.size} originais"
                                    )
                                    TheologicalSynthesisSectionContent(
                                        payload = activePayload,
                                        baseReferenceLabel = referenceText,
                                        canResetToAuto = autoSynthesisPayload != null && activePayload != autoSynthesisPayload,
                                        onUpdatePayload = { updated ->
                                            synthesisPayload = updated
                                            videoScrubTrigger++
                                        },
                                        onResetToAuto = {
                                            autoSynthesisPayload?.let { original ->
                                                synthesisPayload = original
                                                videoElapsedMs = 0L
                                                videoScrubTrigger++
                                            }
                                        }
                                    )
                                }
                                HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                            }

                            if (contentMode == VerseImageContentMode.MINI_OUTLINE) {
                                Column(
                                    modifier = Modifier.testTag("studio_section_${StudioSection.MINI_OUTLINE.name.lowercase()}"),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StudioTabSectionHeading(
                                        icon = Icons.Rounded.EditNote,
                                        title = "Mini Esboço & Versículo-Base",
                                        subtitle = "Base: $referenceText${if (miniOutlineBody.isNotBlank()) " · ${miniOutlineBody.length}/420" else ""}"
                                    )
                                    MiniOutlineSectionContent(
                                        baseReferenceLabel = referenceText,
                                        baseVerseText = activePassageText,
                                        canChangeBaseVerse = availableBooks.isNotEmpty() && onResolveBaseVerse != null,
                                        showBaseVerseText = showBaseVerseTextInMiniOutline,
                                        categorySeal = categorySeal,
                                        passportStyleEnabled = passportStyleEnabled,
                                        customCategorySealText = customCategorySealText,
                                        titleText = miniOutlineTitle,
                                        bodyText = miniOutlineBody,
                                        onChangeBaseVerseClick = { showBaseVersePicker = true },
                                        onToggleShowBaseVerse = { showBaseVerseTextInMiniOutline = it },
                                        onSelectCategorySeal = { categorySeal = it },
                                        onCustomCategorySealTextChange = { customCategorySealText = it },
                                        onTogglePassportStyle = { enabled -> passportStyleEnabled = enabled },
                                        onTitleChange = { miniOutlineTitle = it },
                                        onBodyChange = { miniOutlineBody = it },
                                        onApplyTemplate = { tpl ->
                                            miniOutlineTitle = tpl.title
                                            miniOutlineBody = tpl.body
                                            if (passportStyleEnabled) {
                                                categorySeal = tpl.suggestedSeal
                                                customCategorySealText = tpl.suggestedSeal.badgeText
                                            }
                                            if (isVideoPreviewMode) {
                                                videoElapsedMs = 0L
                                                videoScrubTrigger++
                                            }
                                        }
                                    )
                                }
                                HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                            }

                            Column(
                                modifier = Modifier.testTag("studio_section_${StudioSection.WORDS.name.lowercase()}"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioTabSectionHeading(
                                    icon = Icons.Rounded.AutoFixHigh,
                                    title = "Destaque nas Palavras",
                                    subtitle = if (activeWordMarkups.isEmpty()) {
                                        "Toque nas palavras para grifar, circular ou ampliar"
                                    } else {
                                        "${activeWordMarkups.size} palavra(s) destacada(s) · ${selectedStyle.label}"
                                    }
                                )
                                if (words.isEmpty()) {
                                    Text(
                                        text = "Digite sua frase ou tópicos acima para destacar palavras aqui.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    WordMarkupSectionContent(
                                        words = words,
                                        wordMarkups = activeWordMarkups,
                                        selectedStyle = selectedStyle,
                                        selectedColor = selectedColor,
                                        selectedSizeScale = selectedSizeScale,
                                        selectedBold = selectedBold,
                                        isRangeSelectionMode = isRangeSelectionMode,
                                        rangeAnchorIndex = rangeAnchorIndex,
                                        onSelectStyle = { selectedStyle = it },
                                        onSelectColor = { selectedColor = it },
                                        onSelectSizeScale = { selectedSizeScale = it },
                                        onToggleBold = { selectedBold = !selectedBold },
                                        onSetRangeSelectionMode = { mode ->
                                            isRangeSelectionMode = mode
                                            rangeAnchorIndex = null
                                        },
                                        onSuggestSmartHighlights = {
                                            val suggested = StudioSmartHighlighter.suggestHighlightIndices(words)
                                            if (suggested.isNotEmpty()) {
                                                val desired = WordMarkup(
                                                    style = selectedStyle,
                                                    color = selectedColor,
                                                    sizeScale = selectedSizeScale,
                                                    isBold = selectedBold
                                                )
                                                val updates = suggested.associateWith { desired }
                                                if (contentMode == VerseImageContentMode.MINI_OUTLINE) {
                                                    miniOutlineWordMarkups = miniOutlineWordMarkups + updates
                                                } else {
                                                    verseWordMarkups = verseWordMarkups + updates
                                                }
                                                onShowMessage("${suggested.size} palavra(s)-chave destacada(s).")
                                            }
                                        },
                                        onClearMarkups = {
                                            if (contentMode == VerseImageContentMode.MINI_OUTLINE) {
                                                miniOutlineWordMarkups = emptyMap()
                                            } else {
                                                verseWordMarkups = emptyMap()
                                            }
                                            rangeAnchorIndex = null
                                        },
                                        onTapWord = { idx, existing ->
                                            val desired = WordMarkup(
                                                style = selectedStyle,
                                                color = selectedColor,
                                                sizeScale = selectedSizeScale,
                                                isBold = selectedBold
                                            )
                                            val currentMap = if (contentMode == VerseImageContentMode.MINI_OUTLINE) {
                                                miniOutlineWordMarkups
                                            } else {
                                                verseWordMarkups
                                            }
                                            val updatedMap = if (isRangeSelectionMode) {
                                                val anchor = rangeAnchorIndex
                                                if (anchor == null) {
                                                    rangeAnchorIndex = idx
                                                    currentMap
                                                } else {
                                                    val start = minOf(anchor, idx)
                                                    val end = maxOf(anchor, idx)
                                                    val rangeUpdates = (start..end).associateWith { desired }
                                                    rangeAnchorIndex = null
                                                    currentMap + rangeUpdates
                                                }
                                            } else {
                                                if (existing == desired) currentMap - idx else currentMap + (idx to desired)
                                            }
                                            if (contentMode == VerseImageContentMode.MINI_OUTLINE) {
                                                miniOutlineWordMarkups = updatedMap
                                            } else {
                                                verseWordMarkups = updatedMap
                                            }
                                        }
                                    )
                                }
                            }

                            HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                            Column(
                                modifier = Modifier.testTag("studio_section_${StudioSection.FOOTER.name.lowercase()}"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioTabSectionHeading(
                                    icon = Icons.Rounded.FormatQuote,
                                    title = "Rodapé & Assinatura",
                                    subtitle = footerText.trim().ifBlank { "Opcional: @suaigreja ou frase curta" }
                                )
                                FooterSectionContent(
                                    footerText = footerText,
                                    onFooterChange = { footerText = it }
                                )
                            }
                        }

                        StudioControlTab.STYLE -> {
                            Column(
                                modifier = Modifier.testTag("studio_section_${StudioSection.PRESETS.name.lowercase()}"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioTabSectionHeading(
                                    icon = Icons.Rounded.Style,
                                    title = "Modelos Prontos & Meus Estilos",
                                    subtitle = "${VerseImagePreset.entries.size} estilos · Atual: ${if (customPhotoUri != null) "Foto" else backgroundTheme.label}"
                                )
                                PresetsSectionContent(
                                    customPhotoUri = customPhotoUri,
                                    backgroundTheme = backgroundTheme,
                                    fontStyle = fontStyle,
                                    textureStyle = textureStyle,
                                    textAlignment = textAlignment,
                                    frameStyle = frameStyle,
                                    quoteStyle = quoteStyle,
                                    referenceStyle = referenceStyle,
                                    ornamentStyle = ornamentStyle,
                                    savedStyles = savedStyles,
                                    onSaveCurrentStyleClick = {
                                        newStyleNameInput = "${backgroundTheme.label} · ${fontStyle.label}".take(28)
                                        showSaveStyleDialog = true
                                    },
                                    onApplySavedStyle = { style ->
                                        undoStyleSnapshot = captureStyleSnapshot()
                                        applySavedStyle(style)
                                    },
                                    onDeleteSavedStyle = { style ->
                                        val updated = savedStyles.filterNot { it.id == style.id }
                                        savedStyles = updated
                                        onPersistStudioPrefs(buildCurrentPrefs(updated))
                                        onShowMessage("Estilo “${style.name}” removido.")
                                    },
                                    onApplyPreset = { preset ->
                                        undoStyleSnapshot = captureStyleSnapshot()
                                        customPhotoUri = null
                                        backgroundTheme = preset.theme
                                        fontStyle = preset.fontStyle
                                        lineSpacing = preset.lineSpacing
                                        textureStyle = preset.textureStyle
                                        textAlignment = preset.textAlignment
                                        frameStyle = preset.frameStyle
                                        quoteStyle = preset.quoteStyle
                                        verticalPosition = preset.verticalPosition
                                        referenceStyle = preset.referenceStyle
                                        ornamentStyle = preset.ornamentStyle
                                    }
                                )
                            }

                            HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                            Column(
                                modifier = Modifier.testTag("studio_section_${StudioSection.TYPOGRAPHY.name.lowercase()}"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioTabSectionHeading(
                                    icon = Icons.Rounded.TextFields,
                                    title = "Tipografia & Texto",
                                    subtitle = "${fontStyle.label} · ${(textScale * 100).toInt()}% · Entrelinha ${lineSpacing.label}"
                                )
                                TypographySectionContent(
                                    fontStyle = fontStyle,
                                    textScale = textScale,
                                    lineSpacing = lineSpacing,
                                    textAlignment = textAlignment,
                                    verticalPosition = verticalPosition,
                                    quoteStyle = quoteStyle,
                                    textShadowStyle = textShadowStyle,
                                    onSelectFontStyle = { fontStyle = it },
                                    onChangeTextScale = { textScale = it },
                                    onSelectLineSpacing = { lineSpacing = it },
                                    onSelectTextAlignment = { textAlignment = it },
                                    onSelectVerticalPosition = { verticalPosition = it },
                                    onSelectQuoteStyle = { quoteStyle = it },
                                    onSelectTextShadowStyle = { textShadowStyle = it }
                                )
                            }

                            HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                            Column(
                                modifier = Modifier.testTag("studio_section_${StudioSection.REFERENCE_ORNAMENTS.name.lowercase()}"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioTabSectionHeading(
                                    icon = Icons.Rounded.BookmarkBorder,
                                    title = "Referência & Ornamentos",
                                    subtitle = "Ref: ${referenceStyle.label} · Selo: ${ornamentStyle.label}"
                                )
                                ReferenceAndOrnamentSectionContent(
                                    referenceStyle = referenceStyle,
                                    showTranslationCode = showTranslationCode,
                                    ornamentStyle = ornamentStyle,
                                    onSelectReferenceStyle = { referenceStyle = it },
                                    onToggleShowTranslationCode = { showTranslationCode = it },
                                    onSelectOrnamentStyle = { ornamentStyle = it }
                                )
                            }
                        }

                        StudioControlTab.BACKGROUND -> {
                            Column(
                                modifier = Modifier.testTag("studio_section_${StudioSection.BACKGROUND_FRAME.name.lowercase()}"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioTabSectionHeading(
                                    icon = Icons.Rounded.Palette,
                                    title = "Fundo, Textura & Moldura",
                                    subtitle = "${if (customPhotoUri != null) "Foto da galeria" else backgroundTheme.label} · ${textureStyle.label} · ${frameStyle.label}"
                                )
                                BackgroundAndFrameSectionContent(
                                    backgroundTheme = backgroundTheme,
                                    customPhotoUri = customPhotoUri,
                                    dimOverlayAlpha = dimOverlayAlpha,
                                    textureStyle = textureStyle,
                                    frameStyle = frameStyle,
                                    onSelectTheme = { theme ->
                                        customPhotoUri = null
                                        backgroundTheme = theme
                                    },
                                    onPickGalleryPhoto = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onClearCustomPhoto = { customPhotoUri = null },
                                    onChangeDimAlpha = { dimOverlayAlpha = it },
                                    onSelectTextureStyle = { textureStyle = it },
                                    onSelectFrameStyle = { frameStyle = it }
                                )
                            }
                        }

                        StudioControlTab.VIDEO -> {
                            passportTimeline?.let { timeline ->
                                val activeSceneIdx = timeline.scenes.indexOfFirst { videoElapsedMs < it.endMs }
                                    .let { if (it < 0) timeline.scenes.lastIndex else it }
                                    .coerceAtLeast(0)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Cenas do Vídeo",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        itemsIndexed(timeline.scenes) { idx, scene ->
                                            val activeScene = idx == activeSceneIdx
                                            FilterChip(
                                                selected = activeScene,
                                                onClick = {
                                                    videoElapsedMs = (scene.startMs + 280L).coerceAtMost(scene.endMs - 40L)
                                                    videoScrubTrigger++
                                                },
                                                label = {
                                                    Text(
                                                        text = scene.shortLabel,
                                                        fontWeight = if (activeScene) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 44.dp)
                                                    .testTag("video_scene_pill_$idx")
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                            }

                            Column(
                                modifier = Modifier.testTag("studio_section_${StudioSection.VIDEO.name.lowercase()}"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioTabSectionHeading(
                                    icon = Icons.Rounded.SlowMotionVideo,
                                    title = "Vídeo, Ritmo & Movimento",
                                    subtitle = "${videoPace.label} · ${videoQuality.shortBadge}"
                                )
                                VideoStudioSectionContent(
                                    contentMode = contentMode,
                                    videoPace = videoPace,
                                    videoTransition = videoTransition,
                                    videoQuality = videoQuality,
                                    videoKenBurnsEnabled = videoKenBurnsEnabled,
                                    videoWordAnimation = videoWordAnimation,
                                    categorySeal = categorySeal,
                                    customCategorySealText = customCategorySealText,
                                    onSelectVideoPace = {
                                        videoPace = it
                                        videoElapsedMs = 0L
                                        videoScrubTrigger++
                                    },
                                    onSelectVideoTransition = { videoTransition = it },
                                    onSelectVideoQuality = { videoQuality = it },
                                    onToggleKenBurns = { videoKenBurnsEnabled = it },
                                    onSelectWordAnimation = { nextAnim ->
                                        videoWordAnimation = nextAnim
                                        val scenes = passportTimeline?.scenes
                                        if (scenes != null && scenes.size > 1) {
                                            val activeIdx = scenes.indexOfFirst { videoElapsedMs < it.endMs }
                                            if (activeIdx <= 0) {
                                                videoElapsedMs = (scenes[1].startMs + 220L).coerceAtMost(scenes[1].endMs - 80L)
                                            }
                                            isVideoPlaying = true
                                            videoScrubTrigger++
                                        }
                                    },
                                    onSelectCategorySeal = {
                                        categorySeal = it
                                        if (it == MiniOutlineCategorySeal.NONE) {
                                            customCategorySealText = ""
                                        } else if (customCategorySealText.isBlank()) {
                                            customCategorySealText = it.badgeText
                                        }
                                    },
                                    onCustomCategorySealTextChange = { customCategorySealText = it }
                                )
                            }
                        }
                    }
                }
            }

            // 2. Adaptive Workspace: Two-Pane on Tablets (>=700dp), Pinned Preview + Scrollable Tabs on Phones
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                val isWideStudio = maxWidth >= 700.dp
                if (isWideStudio) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight()
                                .padding(bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PreviewCardSurface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                            if (isVideoPreviewMode && passportTimeline != null) {
                                VideoTransportCard(compact = false)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VerseImageAspectRatio.entries.forEach { option ->
                                    val picked = aspectRatio == option
                                    Surface(
                                        onClick = { aspectRatio = option },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (picked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 42.dp)
                                            .testTag("aspect_ratio_${option.name.lowercase()}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = option.badge,
                                                fontFamily = ScholarMonoFamily,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (picked) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { triggerRandomStyle() },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("random_style_button")
                                ) {
                                    Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Aleatório", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                if (undoStyleSnapshot != null) {
                                    OutlinedButton(
                                        onClick = {
                                            undoStyleSnapshot?.let { snap ->
                                                restoreStyleSnapshot(snap)
                                                undoStyleSnapshot = null
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("undo_style_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Desfazer", modifier = Modifier.size(16.dp))
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        newStyleNameInput = "${backgroundTheme.label} · ${fontStyle.label}".take(28)
                                        showSaveStyleDialog = true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .testTag("quick_save_style_button")
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Salvar", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight()
                        ) {
                            ControlTabStrip()
                            ScrollableTabBody(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        }
                    }
                } else {
                    val portraitPreviewHeight = when {
                        maxHeight < 480.dp -> 140.dp
                        isVideoPreviewMode -> 166.dp
                        else -> 192.dp
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Pinned Preview + Quick Format/Style Side Rail
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PreviewCardSurface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(portraitPreviewHeight)
                                )

                                Column(
                                    modifier = Modifier.width(114.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Compact Aspect Ratio Segment
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            VerseImageAspectRatio.entries.forEach { option ->
                                                val picked = aspectRatio == option
                                                Surface(
                                                    onClick = { aspectRatio = option },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (picked) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 36.dp)
                                                        .testTag("aspect_ratio_${option.name.lowercase()}")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = option.badge,
                                                            fontFamily = ScholarMonoFamily,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (picked) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    FilledTonalButton(
                                        onClick = { triggerRandomStyle() },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 40.dp)
                                            .testTag("random_style_button")
                                    ) {
                                        Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Aleatório", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (undoStyleSnapshot != null) {
                                            OutlinedButton(
                                                onClick = {
                                                    undoStyleSnapshot?.let { snap ->
                                                        restoreStyleSnapshot(snap)
                                                        undoStyleSnapshot = null
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(0.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 40.dp)
                                                    .testTag("undo_style_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                                    contentDescription = "Desfazer",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                newStyleNameInput = "${backgroundTheme.label} · ${fontStyle.label}".take(28)
                                                showSaveStyleDialog = true
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1.4f)
                                                .heightIn(min = 40.dp)
                                                .testTag("quick_save_style_button")
                                        ) {
                                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Salvar", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        }
                                    }
                                }
                            }

                            if (isVideoPreviewMode && passportTimeline != null) {
                                VideoTransportCard(compact = true)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        ControlTabStrip()
                        ScrollableTabBody(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }
                }
            }

            // 3. Barra fixa inferior de Exportação (Salvar Galeria + Compartilhar PNG ou MP4)
            HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            saveFeedbackMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
            videoExportProgress?.let { prog ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when (contentMode) {
                                VerseImageContentMode.THEOLOGICAL_SYNTHESIS -> "Renderizando vídeo MP4 (Síntese Teológica)..."
                                VerseImageContentMode.MINI_OUTLINE -> "Renderizando vídeo MP4 (Mini Esboço)..."
                                VerseImageContentMode.VERSE -> "Renderizando vídeo MP4 (Versículo)..."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${(prog * 100).toInt()}%",
                            fontFamily = ScholarMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { prog.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (!isSavingGallery && !isSharing) {
                            if (isVideoPreviewMode) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    isSavingGallery = true
                                    videoExportProgress = 0f
                                    scope.launch {
                                        val res = MiniOutlineVideoExporter.saveVideoToGallery(context, currentConfig) { p ->
                                            videoExportProgress = p
                                        }
                                        isSavingGallery = false
                                        videoExportProgress = null
                                        res.onSuccess { msg ->
                                            saveFeedbackMessage = msg
                                            onShowMessage(msg)
                                        }.onFailure { err ->
                                            val errMsg = err.message ?: "Não foi possível salvar o vídeo MP4."
                                            saveFeedbackMessage = errMsg
                                            onShowMessage(errMsg)
                                        }
                                    }
                                } else {
                                    val safeRef = referenceText.replace(Regex("[^A-Za-z0-9]+"), "_")
                                    val prefix = when (contentMode) {
                                        VerseImageContentMode.THEOLOGICAL_SYNTHESIS -> "emet_sintese"
                                        VerseImageContentMode.MINI_OUTLINE -> "emet_esboco"
                                        VerseImageContentMode.VERSE -> "emet_versiculo"
                                    }
                                    createVideoDocumentLauncher.launch("${prefix}_${safeRef}_${aspectRatio.fileTag}.mp4")
                                }
                            } else {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    isSavingGallery = true
                                    scope.launch {
                                        val res = VerseImageGenerator.saveVerseImageToGallery(context, currentConfig)
                                        isSavingGallery = false
                                        res.onSuccess { msg ->
                                            saveFeedbackMessage = msg
                                            onShowMessage(msg)
                                        }.onFailure { err ->
                                            val errMsg = err.message ?: "Não foi possível salvar na galeria."
                                            saveFeedbackMessage = errMsg
                                            onShowMessage(errMsg)
                                        }
                                    }
                                } else {
                                    val safeRef = referenceText.replace(Regex("[^A-Za-z0-9]+"), "_")
                                    createDocumentLauncher.launch("emet_${safeRef}_${aspectRatio.fileTag}.png")
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("save_verse_image_gallery_button")
                ) {
                    if (isSavingGallery) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isVideoPreviewMode) "Salvar MP4" else "Salvar Galeria",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = {
                        if (!isSharing && !isSavingGallery) {
                            isSharing = true
                            if (isVideoPreviewMode) {
                                videoExportProgress = 0f
                            }
                            scope.launch {
                                try {
                                    val shareRes = if (isVideoPreviewMode) {
                                        MiniOutlineVideoExporter.shareVideo(context, currentConfig) { p ->
                                            videoExportProgress = p
                                        }
                                    } else {
                                        VerseImageGenerator.shareVerseImage(context, currentConfig)
                                    }
                                    shareRes.onFailure { err ->
                                        val errMsg = err.message ?: if (isVideoPreviewMode) {
                                            "Não foi possível compartilhar o vídeo MP4."
                                        } else {
                                            "Não foi possível compartilhar a imagem."
                                        }
                                        saveFeedbackMessage = errMsg
                                        onShowMessage(errMsg)
                                    }
                                } finally {
                                    isSharing = false
                                    videoExportProgress = null
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("share_verse_image_9x16_button")
                ) {
                    if (isSharing) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isVideoPreviewMode) "Compartilhar MP4" else "Compartilhar ${aspectRatio.badge}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showBaseVersePicker && availableBooks.isNotEmpty() && onResolveBaseVerse != null) {
        BookChapterVersePickerSheet(
            books = availableBooks,
            currentBookId = effectiveSingleVerse.bookId,
            currentChapter = effectiveSingleVerse.chapter,
            onSelectPassage = { bId, ch, v ->
                showBaseVersePicker = false
                val targetVerseNum = (v ?: 1).coerceAtLeast(1)
                scope.launch {
                    val resolved = onResolveBaseVerse(bId, ch, targetVerseNum)
                    if (resolved != null) {
                        customBaseVerse = resolved
                        customBaseBook = availableBooks.firstOrNull { it.id == bId }
                    } else {
                        onShowMessage("Não foi possível carregar esse versículo-base.")
                    }
                }
            },
            onDismiss = { showBaseVersePicker = false }
        )
    }

    if (showFullscreenVideoPreview && isVideoPreviewMode && passportTimeline != null) {
        val fsTotalMs = passportTimeline.totalDurationMs.coerceAtLeast(1L)
        val fsActiveSceneIdx = passportTimeline.scenes.indexOfFirst { videoElapsedMs < it.endMs }
            .let { if (it < 0) passportTimeline.scenes.lastIndex else it }
            .coerceAtLeast(0)
        FullScreenModalSurface(
            onDismissRequest = { showFullscreenVideoPreview = false },
            containerColor = Color(0xFF0A0D12)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A0D12))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (contentMode) {
                                VerseImageContentMode.THEOLOGICAL_SYNTHESIS -> "Prévia · Síntese ($referenceText)"
                                VerseImageContentMode.MINI_OUTLINE -> "Prévia · Mini Esboço"
                                VerseImageContentMode.VERSE -> "Prévia · $referenceText"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${videoQuality.shortBadge} · ${videoPace.label}${if (videoWordAnimation != VideoWordAnimationStyle.NONE) " · ${videoWordAnimation.label}" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    IconButton(
                        onClick = { showFullscreenVideoPreview = false },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_fullscreen_video_preview_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar prévia em tela cheia",
                            tint = Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = 12.dp,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .aspectRatio(aspectRatio.previewRatio)
                            .fillMaxSize()
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Prévia em tela cheia do vídeo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Color.White)
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (!isVideoPlaying && videoElapsedMs >= fsTotalMs) {
                                        videoElapsedMs = 0L
                                    }
                                    isVideoPlaying = !isVideoPlaying
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("fullscreen_video_play_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (isVideoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isVideoPlaying) "Pausar vídeo" else "Reproduzir vídeo",
                                    tint = Color.White
                                )
                            }
                            IconButton(
                                onClick = {
                                    videoElapsedMs = 0L
                                    isVideoPlaying = true
                                    videoScrubTrigger++
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("fullscreen_video_restart_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = "Reiniciar vídeo",
                                    tint = Color.White
                                )
                            }
                            IconButton(
                                onClick = { isVideoLooping = !isVideoLooping },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("fullscreen_video_loop_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Repeat,
                                    contentDescription = if (isVideoLooping) "Repetição contínua ativa" else "Repetição contínua desativada",
                                    tint = if (isVideoLooping) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.55f)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%.1fs / %.1fs",
                                    videoElapsedMs / 1000f,
                                    fsTotalMs / 1000f
                                ),
                                fontFamily = ScholarMonoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }

                        Slider(
                            value = videoElapsedMs.toFloat().coerceIn(0f, fsTotalMs.toFloat()),
                            onValueChange = { nextVal ->
                                isScrubbingSlider = true
                                videoElapsedMs = nextVal.toLong().coerceIn(0L, fsTotalMs)
                                videoScrubTrigger++
                            },
                            onValueChangeFinished = {
                                isScrubbingSlider = false
                                videoScrubTrigger++
                            },
                            valueRange = 0f..fsTotalMs.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fullscreen_video_timeline_slider")
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(passportTimeline.scenes) { idx, scene ->
                                val activeScene = idx == fsActiveSceneIdx
                                FilterChip(
                                    selected = activeScene,
                                    onClick = {
                                        videoElapsedMs = (scene.startMs + 280L).coerceAtMost(scene.endMs - 40L)
                                        videoScrubTrigger++
                                    },
                                    label = {
                                        Text(
                                            text = scene.shortLabel,
                                            fontWeight = if (activeScene) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("fullscreen_video_scene_pill_$idx")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveStyleDialog) {
        AlertDialog(
            onDismissRequest = { showSaveStyleDialog = false },
            title = { Text("Salvar Estilo Pessoal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Guarda tema, textura, moldura, fonte, sombra do texto, rodapé e ritmo de vídeo para reutilizar em 1 toque.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newStyleNameInput,
                        onValueChange = { newStyleNameInput = it.take(28) },
                        label = { Text("Nome do estilo") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_style_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalName = newStyleNameInput.trim().ifBlank { backgroundTheme.label }.take(28)
                        val newEntry = SavedStudioStyle(
                            id = UUID.randomUUID().toString().take(12),
                            name = finalName,
                            themeName = backgroundTheme.name,
                            textureStyleName = textureStyle.name,
                            frameStyleName = frameStyle.name,
                            fontStyleName = fontStyle.name,
                            lineSpacingName = lineSpacing.name,
                            textAlignmentName = textAlignment.name,
                            textScale = textScale,
                            textShadowStyleName = textShadowStyle.name,
                            verticalPositionName = verticalPosition.name,
                            quoteStyleName = quoteStyle.name,
                            referenceStyleName = referenceStyle.name,
                            showTranslationCode = showTranslationCode,
                            ornamentStyleName = ornamentStyle.name,
                            defaultFooter = footerText.trim(),
                            videoPaceName = videoPace.name,
                            videoTransitionName = videoTransition.name,
                            videoQualityName = videoQuality.name,
                            videoKenBurnsEnabled = videoKenBurnsEnabled,
                            videoWordSpotlightEnabled = videoWordAnimation != VideoWordAnimationStyle.NONE,
                            videoWordAnimationName = videoWordAnimation.name
                        )
                        val updated = (listOf(newEntry) + savedStyles).take(24)
                        savedStyles = updated
                        onPersistStudioPrefs(buildCurrentPrefs(updated))
                        showSaveStyleDialog = false
                        onShowMessage("Estilo “$finalName” salvo em Meus Estilos.")
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_save_style_button")
                ) {
                    Text("Salvar Estilo")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSaveStyleDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showFullscreenImagePreview && !isVideoPreviewMode) {
        FullScreenModalSurface(
            onDismissRequest = { showFullscreenImagePreview = false },
            containerColor = Color(0xFF0A0D12)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A0D12))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (contentMode) {
                                VerseImageContentMode.THEOLOGICAL_SYNTHESIS -> "Prévia PNG · Síntese ($referenceText)"
                                VerseImageContentMode.MINI_OUTLINE -> "Prévia PNG · Mini Esboço"
                                VerseImageContentMode.VERSE -> "Prévia PNG · $referenceText"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${aspectRatio.badge} (${aspectRatio.widthPx}×${aspectRatio.heightPx}) · ${backgroundTheme.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    IconButton(
                        onClick = { showFullscreenImagePreview = false },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_fullscreen_image_preview_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar prévia ampliada da imagem",
                            tint = Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = 12.dp,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .aspectRatio(aspectRatio.previewRatio)
                            .fillMaxSize()
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Imagem ampliada ${aspectRatio.badge}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioTabSectionHeading(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


package com.example.domain

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin

object MiniOutlineVideoExporter {

    sealed class PassportScene {
        abstract val startMs: Long
        abstract val durationMs: Long
        abstract val shortLabel: String

        val endMs: Long get() = startMs + durationMs

        data class CoverScene(
            override val startMs: Long,
            override val durationMs: Long,
            val title: String,
            val subtitleRef: String,
            val topicCount: Int,
            val isVerseMode: Boolean = false,
            val isSynthesisMode: Boolean = false,
            val subtitleCountLabel: String? = null
        ) : PassportScene() {
            override val shortLabel: String = "Capa"
        }

        data class TopicScene(
            override val startMs: Long,
            override val durationMs: Long,
            val number: Int,
            val total: Int,
            val text: String,
            val wordIndices: List<Int>
        ) : PassportScene() {
            override val shortLabel: String = String.format(Locale.US, "%02d", number)
        }

        data class VersePhraseScene(
            override val startMs: Long,
            override val durationMs: Long,
            val partIndex: Int,
            val totalParts: Int,
            val text: String,
            val wordIndices: List<Int>,
            val referenceLabel: String
        ) : PassportScene() {
            override val shortLabel: String = if (totalParts <= 1) "Texto" else "Parte $partIndex"
        }

        data class BaseVerseScene(
            override val startMs: Long,
            override val durationMs: Long,
            val referenceLabel: String,
            val verseText: String,
            val useWordMarkups: Boolean = false
        ) : PassportScene() {
            override val shortLabel: String = "Versículo"
        }

        data class OriginalTermScene(
            override val startMs: Long,
            override val durationMs: Long,
            val index: Int,
            val total: Int,
            val originalText: String,
            val transliteration: String,
            val strongCode: String,
            val termTitlePt: String,
            val meaningSummary: String,
            val isHebrew: Boolean,
            val referenceLabel: String
        ) : PassportScene() {
            override val shortLabel: String = strongCode.ifBlank { "Orig. $index" }
        }

        data class ApplicationScene(
            override val startMs: Long,
            override val durationMs: Long,
            val text: String,
            val referenceLabel: String
        ) : PassportScene() {
            override val shortLabel: String = "Aplicação"
        }
    }

    data class PassportTimeline(
        val scenes: List<PassportScene>,
        val totalDurationMs: Long
    )

    internal data class WordCharSpan(
        val lineIndex: Int,
        val rect: RectF,
        val charRightXs: FloatArray
    )

    internal data class CachedSceneText(
        val brightLayout: StaticLayout,
        val dimLayout: StaticLayout,
        val wordSpans: List<WordCharSpan>,
        val totalChars: Int = wordSpans.sumOf { it.charRightXs.size }
    )

    internal class ExportRenderResources(
        val backgroundLayer: Bitmap,
        val frameWatermarkOverlay: Bitmap,
        val colors: StudioResolvedColors,
        val fonts: StudioFontBundle,
        val width: Int,
        val height: Int,
        val scale: Float
    ) {
        val bgMatrix = Matrix()
        val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val sharedFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val sharedStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val sharedTextPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val sharedRect = RectF()
        val sharedPath = Path()

        private val coverCache = HashMap<String, StaticLayout>()
        private val textCache = HashMap<String, CachedSceneText>()

        fun getOrBuildCoverLayout(key: String, builder: () -> StaticLayout): StaticLayout {
            return coverCache.getOrPut(key, builder)
        }

        fun getOrBuildSceneText(key: String, builder: () -> CachedSceneText): CachedSceneText {
            return textCache.getOrPut(key, builder)
        }

        fun recycle() {
            coverCache.clear()
            textCache.clear()
            if (!backgroundLayer.isRecycled) backgroundLayer.recycle()
            if (!frameWatermarkOverlay.isRecycled) frameWatermarkOverlay.recycle()
        }
    }

    fun videoDimensions(
        aspectRatio: VerseImageAspectRatio,
        quality: VideoQualityTier = VideoQualityTier.HD_720
    ): Pair<Int, Int> = when (quality) {
        VideoQualityTier.HD_720 -> when (aspectRatio) {
            VerseImageAspectRatio.STORY_9_16 -> 720 to 1280
            VerseImageAspectRatio.FEED_4_5 -> 720 to 896
            VerseImageAspectRatio.SQUARE_1_1 -> 720 to 720
        }
        VideoQualityTier.FHD_1080 -> when (aspectRatio) {
            VerseImageAspectRatio.STORY_9_16 -> 1088 to 1920
            VerseImageAspectRatio.FEED_4_5 -> 1088 to 1344
            VerseImageAspectRatio.SQUARE_1_1 -> 1088 to 1088
        }
    }

    fun previewDimensions(aspectRatio: VerseImageAspectRatio): Pair<Int, Int> = when (aspectRatio) {
        VerseImageAspectRatio.STORY_9_16 -> 540 to 960
        VerseImageAspectRatio.FEED_4_5 -> 540 to 675
        VerseImageAspectRatio.SQUARE_1_1 -> 540 to 540
    }

    private fun scaledMs(baseMs: Long, pace: VideoPaceMode): Long =
        (baseMs * pace.durationMultiplier).roundToLong().coerceAtLeast(1150L)

    fun buildTimeline(config: VerseImageConfig): PassportTimeline {
        val rawRefUpper = config.referenceText.uppercase(Locale.getDefault())
        val rawTransUpper = config.translationCode.uppercase(Locale.getDefault())
        val fullRefLabel = if (config.showTranslationCode && rawTransUpper.isNotBlank()) {
            "$rawRefUpper · $rawTransUpper"
        } else {
            rawRefUpper
        }

        val pace = config.videoPace
        val scenes = mutableListOf<PassportScene>()
        var cursorMs = 0L

        if (config.contentMode == VerseImageContentMode.VERSE) {
            val cleanVerse = config.verseText.trim()
            val allWords = VerseImageGenerator.tokenizeVerseWords(cleanVerse)

            val coverDur = scaledMs(1950L, pace)
            scenes.add(
                PassportScene.CoverScene(
                    startMs = cursorMs,
                    durationMs = coverDur,
                    title = config.referenceText.ifBlank { "Palavra Bíblica" },
                    subtitleRef = if (config.showTranslationCode && rawTransUpper.isNotBlank()) {
                        "TRADUÇÃO $rawTransUpper"
                    } else {
                        "ESCRITURAS SAGRADAS"
                    },
                    topicCount = 0,
                    isVerseMode = true
                )
            )
            cursorMs += coverDur

            if (allWords.size > 14) {
                val phraseChunks = splitVerseIntoPhraseChunks(allWords)
                phraseChunks.forEachIndexed { idx, chunk ->
                    val chunkText = chunk.joinToString(" ") { it.second }
                    val chunkIndices = chunk.map { it.first }
                    val dur = scaledMs(2300L + ((chunkText.length - 45).coerceAtLeast(0) * 14L).coerceAtMost(1500L), pace)
                    scenes.add(
                        PassportScene.VersePhraseScene(
                            startMs = cursorMs,
                            durationMs = dur,
                            partIndex = idx + 1,
                            totalParts = phraseChunks.size,
                            text = chunkText,
                            wordIndices = chunkIndices,
                            referenceLabel = fullRefLabel
                        )
                    )
                    cursorMs += dur
                }
            }

            // Cena final inclui tempo extra de leitura + janela de encerramento suave
            val finalDur = scaledMs(3550L + ((cleanVerse.length - 80).coerceAtLeast(0) * 13L).coerceAtMost(1850L), pace)
            scenes.add(
                PassportScene.BaseVerseScene(
                    startMs = cursorMs,
                    durationMs = finalDur,
                    referenceLabel = fullRefLabel,
                    verseText = cleanVerse,
                    useWordMarkups = true
                )
            )
            cursorMs += finalDur
            return PassportTimeline(scenes = scenes, totalDurationMs = cursorMs)
        }

        if (config.contentMode == VerseImageContentMode.THEOLOGICAL_SYNTHESIS) {
            val payload = config.synthesisPayload
            val cleanVerse = config.verseText.trim()
            val topics = payload?.activeTopics.orEmpty()
            val terms = payload?.activeOriginalTerms.orEmpty()
            val hasApp = payload?.hasActiveApplication == true

            val coverParts = mutableListOf<String>()
            if (topics.isNotEmpty()) {
                coverParts.add(if (topics.size == 1) "1 tópico" else "${topics.size} tópicos")
            }
            if (terms.isNotEmpty()) {
                coverParts.add(if (terms.size == 1) "1 termo original" else "${terms.size} termos originais")
            }
            if (hasApp) {
                coverParts.add("aplicação prática")
            }

            // 1. Capa da Síntese Teológica
            val coverDur = scaledMs(2300L, pace)
            scenes.add(
                PassportScene.CoverScene(
                    startMs = cursorMs,
                    durationMs = coverDur,
                    title = payload?.title?.trim()?.takeIf { it.isNotBlank() }
                        ?: config.referenceText.ifBlank { "Síntese Teológica" },
                    subtitleRef = fullRefLabel,
                    topicCount = topics.size + terms.size,
                    isVerseMode = false,
                    isSynthesisMode = true,
                    subtitleCountLabel = coverParts.joinToString(" · ").takeIf { it.isNotBlank() }
                )
            )
            cursorMs += coverDur

            // 2. Versículo-base logo após a capa
            if (cleanVerse.isNotBlank()) {
                val allWords = VerseImageGenerator.tokenizeVerseWords(cleanVerse)
                if (allWords.size > 24) {
                    val phraseChunks = splitVerseIntoPhraseChunks(allWords)
                    phraseChunks.forEachIndexed { idx, chunk ->
                        val chunkText = chunk.joinToString(" ") { it.second }
                        val chunkIndices = chunk.map { it.first }
                        val dur = scaledMs(2350L + ((chunkText.length - 45).coerceAtLeast(0) * 14L).coerceAtMost(1450L), pace)
                        scenes.add(
                            PassportScene.VersePhraseScene(
                                startMs = cursorMs,
                                durationMs = dur,
                                partIndex = idx + 1,
                                totalParts = phraseChunks.size,
                                text = chunkText,
                                wordIndices = chunkIndices,
                                referenceLabel = fullRefLabel
                            )
                        )
                        cursorMs += dur
                    }
                } else {
                    val verseDur = scaledMs(3000L + ((cleanVerse.length - 80).coerceAtLeast(0) * 13L).coerceAtMost(1600L), pace)
                    scenes.add(
                        PassportScene.BaseVerseScene(
                            startMs = cursorMs,
                            durationMs = verseDur,
                            referenceLabel = fullRefLabel,
                            verseText = cleanVerse,
                            useWordMarkups = false
                        )
                    )
                    cursorMs += verseDur
                }
            }

            // 3. Tópicos Doutrinários da Síntese
            topics.forEachIndexed { idx, topicText ->
                val extraMs = ((topicText.length - 55).coerceAtLeast(0) * 15L).coerceAtMost(1600L)
                val dur = scaledMs(2650L + extraMs, pace)
                scenes.add(
                    PassportScene.TopicScene(
                        startMs = cursorMs,
                        durationMs = dur,
                        number = idx + 1,
                        total = topics.size,
                        text = topicText,
                        wordIndices = emptyList()
                    )
                )
                cursorMs += dur
            }

            // 4. Termos Teológicos no Original (Hebraico / Grego + Strong)
            terms.forEachIndexed { idx, term ->
                val extraMs = ((term.meaningSummary.length - 60).coerceAtLeast(0) * 15L).coerceAtMost(1750L)
                val dur = scaledMs(3050L + extraMs, pace)
                scenes.add(
                    PassportScene.OriginalTermScene(
                        startMs = cursorMs,
                        durationMs = dur,
                        index = idx + 1,
                        total = terms.size,
                        originalText = term.originalText,
                        transliteration = term.transliteration,
                        strongCode = term.strongCode,
                        termTitlePt = term.termTitlePt,
                        meaningSummary = term.meaningSummary,
                        isHebrew = term.isHebrew,
                        referenceLabel = fullRefLabel
                    )
                )
                cursorMs += dur
            }

            // 5. Aplicação Prática (encerramento com janela suave estendida)
            if (hasApp && payload != null) {
                val appText = payload.applicationText.trim()
                val extraMs = ((appText.length - 65).coerceAtLeast(0) * 14L).coerceAtMost(1700L)
                val appDur = scaledMs(3500L + extraMs, pace)
                scenes.add(
                    PassportScene.ApplicationScene(
                        startMs = cursorMs,
                        durationMs = appDur,
                        text = appText,
                        referenceLabel = fullRefLabel
                    )
                )
                cursorMs += appDur
            }

            return PassportTimeline(scenes = scenes, totalDurationMs = cursorMs)
        }

        val rawBody = config.miniOutlineBody.trim().take(420)
        val rawTitle = config.miniOutlineTitle.trim().take(70)

        data class ParsedTopic(val text: String, val wordIndices: List<Int>)

        val parsedTopics = mutableListOf<ParsedTopic>()
        if (rawBody.isNotBlank()) {
            val rawLines = rawBody.split('\n')
            var runningWordIndex = 0
            for (rawLine in rawLines) {
                val trimmedLine = rawLine.trim()
                if (trimmedLine.isEmpty()) continue
                val lineTokens = trimmedLine.split(Regex("[ \\t]+")).filter { it.isNotBlank() }
                val startIdx = runningWordIndex
                runningWordIndex += lineTokens.size

                if (lineTokens.isEmpty()) continue
                val firstTok = lineTokens.first()
                val dropFirst = firstTok == "•" ||
                    firstTok == "-" ||
                    firstTok == "*" ||
                    firstTok.matches(Regex("^\\d+[.)]$"))
                val displayTokens = if (dropFirst && lineTokens.size > 1) lineTokens.drop(1) else lineTokens
                val displayIndices = if (dropFirst && lineTokens.size > 1) {
                    ((startIdx + 1) until (startIdx + lineTokens.size)).toList()
                } else {
                    (startIdx until (startIdx + lineTokens.size)).toList()
                }
                val topicText = displayTokens.joinToString(" ").trim()
                if (topicText.isNotEmpty() && parsedTopics.size < 10) {
                    parsedTopics.add(ParsedTopic(topicText, displayIndices))
                }
            }
        }

        if (parsedTopics.isEmpty()) {
            parsedTopics.add(
                ParsedTopic(
                    text = "Escreva sua mensagem ou tópicos para gerar suas cenas animadas.",
                    wordIndices = emptyList()
                )
            )
        }

        val coverTitle = rawTitle.ifBlank { config.referenceText.ifBlank { "Mini Esboço" } }
        val coverDur = scaledMs(2400L, pace)
        scenes.add(
            PassportScene.CoverScene(
                startMs = cursorMs,
                durationMs = coverDur,
                title = coverTitle,
                subtitleRef = fullRefLabel,
                topicCount = parsedTopics.size,
                isVerseMode = false
            )
        )
        cursorMs += coverDur

        parsedTopics.forEachIndexed { idx, topic ->
            val extraMs = ((topic.text.length - 50).coerceAtLeast(0) * 14L).coerceAtMost(1400L)
            val dur = scaledMs(2450L + extraMs, pace)
            scenes.add(
                PassportScene.TopicScene(
                    startMs = cursorMs,
                    durationMs = dur,
                    number = idx + 1,
                    total = parsedTopics.size,
                    text = topic.text,
                    wordIndices = topic.wordIndices
                )
            )
            cursorMs += dur
        }

        val verseText = config.verseText.trim()
        val verseExtraMs = ((verseText.length - 80).coerceAtLeast(0) * 13L).coerceAtMost(1650L)
        val verseDur = scaledMs(3400L + verseExtraMs, pace)
        scenes.add(
            PassportScene.BaseVerseScene(
                startMs = cursorMs,
                durationMs = verseDur,
                referenceLabel = fullRefLabel,
                verseText = verseText,
                useWordMarkups = false
            )
        )
        cursorMs += verseDur

        return PassportTimeline(scenes = scenes, totalDurationMs = cursorMs)
    }

    private fun splitVerseIntoPhraseChunks(words: List<String>): List<List<Pair<Int, String>>> {
        val chunks = mutableListOf<MutableList<Pair<Int, String>>>()
        var current = mutableListOf<Pair<Int, String>>()
        val sentenceEnders = charArrayOf('.', ';', '!', '?')

        words.forEachIndexed { idx, w ->
            current.add(idx to w)
            val endsSentence = w.lastOrNull()?.let { it in sentenceEnders } == true
            val endsPause = w.endsWith(',') || w.endsWith(':')
            val shouldSplit = when {
                endsSentence && current.size >= 5 -> true
                endsPause && current.size >= 9 -> true
                current.size >= 15 -> true
                else -> false
            }
            if (shouldSplit && chunks.size < 5) {
                chunks.add(current)
                current = mutableListOf()
            }
        }
        if (current.isNotEmpty()) {
            if (current.size <= 3 && chunks.isNotEmpty()) {
                chunks.last().addAll(current)
            } else {
                chunks.add(current)
            }
        }
        return chunks
    }

    internal fun preparePreviewResources(
        context: Context,
        config: VerseImageConfig
    ): ExportRenderResources {
        val (w, h) = previewDimensions(config.aspectRatio)
        val s = w.toFloat() / 1080f
        return buildRenderResources(context, config, w, h, s)
    }

    private fun buildRenderResources(
        context: Context,
        config: VerseImageConfig,
        w: Int,
        h: Int,
        s: Float
    ): ExportRenderResources {
        val (bgLayer, colors) = VerseImageGenerator.buildSceneBackdropBitmap(
            context = context,
            config = config,
            width = w,
            height = h,
            s = s,
            includeStaticFooterAndWatermark = false,
            includeFrame = false
        )
        val overlayLayer = VerseImageGenerator.buildFrameAndWatermarkOverlayBitmap(
            context = context,
            config = config,
            colors = colors,
            width = w,
            height = h,
            s = s
        )
        val fonts = VerseImageGenerator.resolveFontBundle(context, config.fontStyle)
        return ExportRenderResources(bgLayer, overlayLayer, colors, fonts, w, h, s)
    }

    internal fun renderPreviewFrame(
        resources: ExportRenderResources,
        config: VerseImageConfig,
        timeline: PassportTimeline,
        elapsedMs: Long,
        reusableTarget: Bitmap? = null
    ): Bitmap {
        val out = if (reusableTarget != null &&
            !reusableTarget.isRecycled &&
            reusableTarget.width == resources.width &&
            reusableTarget.height == resources.height
        ) {
            reusableTarget
        } else {
            Bitmap.createBitmap(resources.width, resources.height, Bitmap.Config.ARGB_8888)
        }
        val canvas = Canvas(out)
        renderAnimatedFrame(canvas, resources, config, timeline, elapsedMs)
        return out
    }

    private fun easeOutCubic(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return 1f - (1f - c).pow(3f)
    }

    private fun easeInOutSine(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return (0.5 - 0.5 * cos(PI * c)).toFloat()
    }

    private fun renderAnimatedFrame(
        canvas: Canvas,
        res: ExportRenderResources,
        config: VerseImageConfig,
        timeline: PassportTimeline,
        rawElapsedMs: Long
    ) {
        val w = res.width.toFloat()
        val h = res.height.toFloat()
        val s = res.scale
        val colors = res.colors
        val fonts = res.fonts
        val isEditorialLeft = config.textAlignment == VerseImageTextAlignment.EDITORIAL_LEFT

        val totalMs = timeline.totalDurationMs.coerceAtLeast(1L)
        val elapsedMs = rawElapsedMs.coerceIn(0L, totalMs)
        val globalProgress = elapsedMs.toFloat() / totalMs.toFloat()

        // Camada 1: Fundo + textura com efeito Ken Burns seguro (zoom >= 1.045x evita bordas vazias ao deslocar)
        if (config.videoKenBurnsEnabled) {
            val kbZoom = 1.045f + 0.065f * easeInOutSine(globalProgress)
            val maxPanX = w * (kbZoom - 1f) * 0.42f
            val maxPanY = h * (kbZoom - 1f) * 0.42f
            val panX = sin(globalProgress * PI).toFloat() * (-maxPanX * 0.65f)
            val panY = (0.5f - globalProgress) * (maxPanY * 1.3f)
            res.bgMatrix.reset()
            res.bgMatrix.setScale(kbZoom, kbZoom, w * 0.5f, h * 0.46f)
            res.bgMatrix.postTranslate(panX, panY)
            canvas.drawBitmap(res.backgroundLayer, res.bgMatrix, res.filterPaint)
        } else {
            canvas.drawBitmap(res.backgroundLayer, 0f, 0f, null)
        }

        // Descobre cena ativa e progresso local antes das camadas atmosféricas
        val activeSceneIdx = timeline.scenes.indexOfFirst { elapsedMs < it.endMs }
            .let { if (it < 0) timeline.scenes.lastIndex else it }
            .coerceAtLeast(0)
        val scene = timeline.scenes[activeSceneIdx]
        val isFinalScene = activeSceneIdx == timeline.scenes.lastIndex
        val sceneLocalMs = (elapsedMs - scene.startMs).coerceIn(0L, scene.durationMs)
        val sceneProgress = (sceneLocalMs.toFloat() / scene.durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

        val enterDurationMs = (420f / config.videoPace.transitionSpeedMultiplier).coerceIn(240f, 640f)
        val enterT = easeOutCubic((sceneLocalMs / enterDurationMs).coerceIn(0f, 1f))

        // Janela suave de transição entre cenas e encerramento mais longo e gracioso na última cena
        val exitFadeWindowMs = if (isFinalScene) 620L else 250L
        val exitFade = if (scene.durationMs > exitFadeWindowMs + 300L && sceneLocalMs > scene.durationMs - exitFadeWindowMs) {
            easeInOutSine(((scene.durationMs - sceneLocalMs).toFloat() / exitFadeWindowMs.toFloat()).coerceIn(0f, 1f))
        } else {
            1f
        }
        val sceneAlpha = (enterT * exitFade).coerceIn(0f, 1f)

        // Camada 2: Luz atmosférica em duas profundidades + varredura luminosa de transição
        drawAmbientKineticLayer(
            canvas = canvas,
            res = res,
            width = w,
            height = h,
            s = s,
            textureStyle = config.textureStyle,
            accentColor = colors.accentColor,
            isDark = colors.isDark,
            globalProgress = globalProgress,
            sceneLocalProgress = sceneProgress,
            isClosingBeat = isFinalScene && sceneLocalMs > scene.durationMs - exitFadeWindowMs,
            closingProgress = if (isFinalScene) (1f - exitFade) else 0f
        )

        // Camada 3: Moldura fixa + Rodapé + Assinatura EMET sempre nítidos
        canvas.drawBitmap(res.frameWatermarkOverlay, 0f, 0f, null)

        // Camada 4: Barra segmentada de progresso no topo com ponto luminoso na cena ativa
        drawTopStoryProgressBar(
            canvas = canvas,
            res = res,
            width = w,
            s = s,
            totalSegments = timeline.scenes.size,
            activeIndex = activeSceneIdx,
            activeFraction = sceneProgress,
            accentColor = colors.accentColor,
            secondaryColor = colors.secondaryTextColor
        )

        val topSafeY = when (config.aspectRatio) {
            VerseImageAspectRatio.STORY_9_16 -> 164f * s
            VerseImageAspectRatio.FEED_4_5 -> 136f * s
            VerseImageAspectRatio.SQUARE_1_1 -> 114f * s
        }
        val bottomReserve = if (config.footerText.trim().isNotEmpty()) 210f * s else 155f * s
        val contentAreaHeight = (h - bottomReserve - topSafeY).coerceAtLeast(160f * s)
        val contentWidth = if (isEditorialLeft) 800f * s else 840f * s
        val leftMargin = if (isEditorialLeft) 140f * s else (w - contentWidth) / 2f

        val lineRevealProgress = if (config.videoTransition == VideoTransitionStyle.LINE_REVEAL) {
            val revealSpan = (enterDurationMs * 1.40f).coerceAtMost(scene.durationMs * 0.55f)
            easeOutCubic((sceneLocalMs / revealSpan).coerceIn(0f, 1f))
        } else {
            1f
        }

        // Progresso dedicado para iluminação palavra por palavra (0f..1f dentro da janela de leitura)
        val spotlightEndFrac = if (isFinalScene) 0.74f else 0.80f
        val spotlightProgress = ((sceneProgress - 0.05f) / (spotlightEndFrac - 0.05f)).coerceIn(0f, 1f)

        canvas.save()
        when (config.videoTransition) {
            VideoTransitionStyle.EDITORIAL_SLIDE -> {
                val exitLift = if (exitFade < 1f) -(1f - exitFade) * (16f * s) else 0f
                canvas.translate(0f, (1f - enterT) * (28f * s) + exitLift)
            }
            VideoTransitionStyle.PASSPORT_ZOOM -> {
                val enterScale = 0.91f + 0.09f * enterT
                val holdDrift = 1.0f + 0.025f * (1f - exitFade)
                val combined = enterScale * holdDrift
                canvas.scale(combined, combined, w * 0.5f, topSafeY + contentAreaHeight * 0.48f)
            }
            VideoTransitionStyle.LINE_REVEAL -> {
                canvas.translate(0f, (1f - enterT) * (14f * s))
            }
        }

        when (scene) {
            is PassportScene.CoverScene -> {
                drawCoverScene(
                    canvas = canvas,
                    res = res,
                    scene = scene,
                    sceneKey = "cover_${activeSceneIdx}_${scene.title}_${config.textScale}_${config.textAlignment.name}_${config.textShadowStyle.name}_${contentWidth.toInt()}",
                    config = config,
                    colors = colors,
                    fonts = fonts,
                    w = w,
                    topSafeY = topSafeY,
                    contentAreaHeight = contentAreaHeight,
                    contentWidth = contentWidth,
                    leftMargin = leftMargin,
                    isEditorialLeft = isEditorialLeft,
                    enterT = enterT,
                    alpha = sceneAlpha,
                    s = s
                )
            }
            is PassportScene.TopicScene -> {
                drawTopicScene(
                    canvas = canvas,
                    res = res,
                    scene = scene,
                    sceneKey = "topic_${activeSceneIdx}_${scene.text.hashCode()}_${config.textScale}_${config.lineSpacing.name}_${config.textAlignment.name}_${config.textShadowStyle.name}_${config.wordMarkups.hashCode()}_${contentWidth.toInt()}",
                    config = config,
                    colors = colors,
                    fonts = fonts,
                    w = w,
                    h = h,
                    topSafeY = topSafeY,
                    contentAreaHeight = contentAreaHeight,
                    contentWidth = contentWidth,
                    leftMargin = leftMargin,
                    isEditorialLeft = isEditorialLeft,
                    enterT = enterT,
                    lineRevealProgress = lineRevealProgress,
                    spotlightProgress = spotlightProgress,
                    alpha = sceneAlpha,
                    s = s
                )
            }
            is PassportScene.VersePhraseScene -> {
                drawVersePhraseScene(
                    canvas = canvas,
                    res = res,
                    scene = scene,
                    sceneKey = "phrase_${activeSceneIdx}_${scene.text.hashCode()}_${config.textScale}_${config.lineSpacing.name}_${config.textAlignment.name}_${config.textShadowStyle.name}_${config.wordMarkups.hashCode()}_${contentWidth.toInt()}",
                    config = config,
                    colors = colors,
                    fonts = fonts,
                    w = w,
                    h = h,
                    topSafeY = topSafeY,
                    contentAreaHeight = contentAreaHeight,
                    contentWidth = contentWidth,
                    leftMargin = leftMargin,
                    isEditorialLeft = isEditorialLeft,
                    enterT = enterT,
                    lineRevealProgress = lineRevealProgress,
                    spotlightProgress = spotlightProgress,
                    alpha = sceneAlpha,
                    s = s
                )
            }
            is PassportScene.BaseVerseScene -> {
                drawBaseVerseScene(
                    canvas = canvas,
                    res = res,
                    scene = scene,
                    sceneKey = "base_${activeSceneIdx}_${scene.verseText.hashCode()}_${scene.useWordMarkups}_${config.textScale}_${config.textAlignment.name}_${config.textShadowStyle.name}_${config.wordMarkups.hashCode()}_${contentWidth.toInt()}",
                    config = config,
                    colors = colors,
                    fonts = fonts,
                    w = w,
                    topSafeY = topSafeY,
                    contentAreaHeight = contentAreaHeight,
                    contentWidth = contentWidth,
                    leftMargin = leftMargin,
                    isEditorialLeft = isEditorialLeft,
                    enterT = enterT,
                    lineRevealProgress = lineRevealProgress,
                    spotlightProgress = spotlightProgress,
                    alpha = sceneAlpha,
                    s = s
                )
            }
            is PassportScene.OriginalTermScene -> {
                drawOriginalTermScene(
                    canvas = canvas,
                    res = res,
                    scene = scene,
                    sceneKey = "orig_${activeSceneIdx}_${scene.strongCode}_${scene.meaningSummary.hashCode()}_${config.textScale}_${config.lineSpacing.name}_${config.textAlignment.name}_${config.textShadowStyle.name}_${contentWidth.toInt()}",
                    config = config,
                    colors = colors,
                    fonts = fonts,
                    w = w,
                    h = h,
                    topSafeY = topSafeY,
                    contentAreaHeight = contentAreaHeight,
                    contentWidth = contentWidth,
                    leftMargin = leftMargin,
                    isEditorialLeft = isEditorialLeft,
                    enterT = enterT,
                    lineRevealProgress = lineRevealProgress,
                    spotlightProgress = spotlightProgress,
                    alpha = sceneAlpha,
                    s = s
                )
            }
            is PassportScene.ApplicationScene -> {
                drawApplicationScene(
                    canvas = canvas,
                    res = res,
                    scene = scene,
                    sceneKey = "app_${activeSceneIdx}_${scene.text.hashCode()}_${config.textScale}_${config.lineSpacing.name}_${config.textAlignment.name}_${config.textShadowStyle.name}_${contentWidth.toInt()}",
                    config = config,
                    colors = colors,
                    fonts = fonts,
                    w = w,
                    topSafeY = topSafeY,
                    contentAreaHeight = contentAreaHeight,
                    contentWidth = contentWidth,
                    leftMargin = leftMargin,
                    isEditorialLeft = isEditorialLeft,
                    enterT = enterT,
                    lineRevealProgress = lineRevealProgress,
                    spotlightProgress = spotlightProgress,
                    alpha = sceneAlpha,
                    s = s
                )
            }
        }

        canvas.restore()

        // Selo discreto no encerramento suave para que o final respire com elegância
        if (isFinalScene && exitFade < 0.85f) {
            val finaleAlpha = ((0.85f - exitFade) / 0.85f).coerceIn(0f, 1f)
            val finalePaint = res.sharedTextPaint.apply {
                typeface = fonts.monoBold
                textSize = 20f * s
                letterSpacing = 0.24f
                textAlign = Paint.Align.CENTER
                color = VerseImageGenerator.withAlpha(colors.accentColor, (165 * finaleAlpha).toInt())
            }
            canvas.drawText("EMET · PALAVRA VIVA", w * 0.5f, topSafeY + contentAreaHeight * 0.50f, finalePaint)
        }
    }

    private fun buildWordSpans(
        renderedText: CharSequence,
        leadingOffset: Int,
        layout: StaticLayout
    ): List<WordCharSpan> {
        val totalLen = renderedText.length
        val trailingLimit = (totalLen - leadingOffset).coerceAtLeast(leadingOffset)
        val spans = mutableListOf<WordCharSpan>()
        var idx = leadingOffset
        while (idx < trailingLimit) {
            while (idx < trailingLimit && renderedText[idx].isWhitespace()) idx++
            if (idx >= trailingLimit) break
            val start = idx
            while (idx < trailingLimit && !renderedText[idx].isWhitespace()) idx++
            val end = idx
            val line = layout.getLineForOffset(start.coerceIn(0, totalLen))
            val lineVisibleEnd = layout.getLineVisibleEnd(line)
            val safeEnd = end.coerceIn(start, lineVisibleEnd)
            val x1 = layout.getPrimaryHorizontal(start)
            val x2 = layout.getPrimaryHorizontal(safeEnd)
            val charCount = (safeEnd - start).coerceAtLeast(1)
            val charRights = FloatArray(charCount) { charOffset ->
                val targetOff = (start + charOffset + 1).coerceIn(start, lineVisibleEnd)
                layout.getPrimaryHorizontal(targetOff)
            }
            spans.add(
                WordCharSpan(
                    lineIndex = line,
                    rect = RectF(
                        min(x1, x2),
                        layout.getLineTop(line).toFloat(),
                        max(x1, x2),
                        layout.getLineBottom(line).toFloat()
                    ),
                    charRightXs = charRights
                )
            )
        }
        return spans
    }

    private fun drawCachedTextBlock(
        canvas: Canvas,
        res: ExportRenderResources,
        cached: CachedSceneText,
        x: Float,
        y: Float,
        widthLimit: Float,
        lineRevealProgress: Float,
        wordAnimation: VideoWordAnimationStyle,
        spotlightProgress: Float,
        alpha: Float,
        accentColor: Int,
        s: Float
    ) {
        val needsLayerAlpha = alpha < 0.995f
        val saveId = if (needsLayerAlpha) {
            canvas.saveLayerAlpha(
                x - 28f * s,
                y - 16f * s,
                x + widthLimit + 28f * s,
                y + cached.brightLayout.height + 24f * s,
                (alpha * 255).toInt().coerceIn(0, 255)
            )
        } else {
            -1
        }

        val lineRevealActive = lineRevealProgress < 0.995f &&
            cached.brightLayout.lineCount > 1 &&
            wordAnimation == VideoWordAnimationStyle.NONE

        if (wordAnimation == VideoWordAnimationStyle.NONE || cached.wordSpans.isEmpty() || lineRevealActive) {
            drawStaticLayoutWithReveal(
                canvas = canvas,
                layout = cached.brightLayout,
                x = x,
                y = y,
                lineRevealProgress = lineRevealProgress,
                widthLimit = widthLimit,
                s = s
            )
        } else {
            val wordCount = cached.wordSpans.size
            val totalH = cached.brightLayout.height.toFloat()

            when (wordAnimation) {
                VideoWordAnimationStyle.NONE -> Unit

                VideoWordAnimationStyle.SPOTLIGHT -> {
                    if (spotlightProgress >= 0.995f) {
                        canvas.save()
                        canvas.translate(x, y)
                        cached.brightLayout.draw(canvas)
                        canvas.restore()
                    } else {
                        val cursor = (spotlightProgress * wordCount).coerceIn(0f, (wordCount - 0.001f).coerceAtLeast(0f))
                        val activeIdx = cursor.toInt().coerceIn(0, wordCount - 1)
                        val wordSubFrac = (cursor - activeIdx).coerceIn(0f, 1f)
                        val activeWord = cached.wordSpans[activeIdx]

                        // 1. Halo suave + sublinhado animado sob a palavra em foco
                        val pill = res.sharedRect
                        pill.set(
                            x + activeWord.rect.left - 7f * s,
                            y + activeWord.rect.top - 1f * s,
                            x + activeWord.rect.right + 7f * s,
                            y + activeWord.rect.bottom + 1f * s
                        )
                        res.sharedFillPaint.color = VerseImageGenerator.withAlpha(accentColor, 48)
                        canvas.drawRoundRect(pill, 10f * s, 10f * s, res.sharedFillPaint)

                        val sweepRight = x + activeWord.rect.left + (activeWord.rect.width().coerceAtLeast(6f * s)) * easeOutCubic(wordSubFrac)
                        res.sharedFillPaint.color = VerseImageGenerator.withAlpha(accentColor, 200)
                        canvas.drawRoundRect(
                            x + activeWord.rect.left,
                            y + activeWord.rect.bottom - 3.5f * s,
                            sweepRight,
                            y + activeWord.rect.bottom + 0.5f * s,
                            2f * s,
                            2f * s,
                            res.sharedFillPaint
                        )

                        val activeLine = activeWord.lineIndex
                        val lineTop = cached.brightLayout.getLineTop(activeLine).toFloat()
                        val lineBottom = cached.brightLayout.getLineBottom(activeLine).toFloat()
                        val splitX = activeWord.rect.right + 2f * s

                        if (activeLine > 0) {
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.clipRect(-12f * s, 0f, widthLimit + 12f * s, lineTop)
                            cached.brightLayout.draw(canvas)
                            canvas.restore()
                        }
                        canvas.save()
                        canvas.translate(x, y)
                        canvas.clipRect(-12f * s, lineTop, splitX, lineBottom)
                        cached.brightLayout.draw(canvas)
                        canvas.restore()

                        canvas.save()
                        canvas.translate(x, y)
                        canvas.clipRect(splitX, lineTop, widthLimit + 12f * s, lineBottom)
                        cached.dimLayout.draw(canvas)
                        canvas.restore()

                        if (lineBottom < totalH) {
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.clipRect(-12f * s, lineBottom, widthLimit + 12f * s, totalH + 8f * s)
                            cached.dimLayout.draw(canvas)
                            canvas.restore()
                        }
                    }
                }

                VideoWordAnimationStyle.TYPEWRITER_CHARS -> {
                    if (spotlightProgress >= 0.995f) {
                        canvas.save()
                        canvas.translate(x, y)
                        cached.brightLayout.draw(canvas)
                        canvas.restore()
                    } else {
                        val totalChars = cached.totalChars.coerceAtLeast(wordCount)
                        val revealedChars = (spotlightProgress * totalChars).toInt().coerceIn(0, totalChars)

                        val cursorLocalX: Float
                        val cursorLineTop: Float
                        val cursorLineBottom: Float

                        if (revealedChars <= 0) {
                            val firstWord = cached.wordSpans[0]
                            cursorLocalX = firstWord.rect.left
                            cursorLineTop = firstWord.rect.top
                            cursorLineBottom = firstWord.rect.bottom
                        } else {
                            var remaining = revealedChars
                            var activeWordIdx = 0
                            var charsInActiveWord = 1
                            for (i in cached.wordSpans.indices) {
                                val len = cached.wordSpans[i].charRightXs.size
                                if (remaining <= len) {
                                    activeWordIdx = i
                                    charsInActiveWord = remaining
                                    break
                                }
                                remaining -= len
                            }

                            val activeWord = cached.wordSpans[activeWordIdx]
                            val activeLine = activeWord.lineIndex
                            val lineTop = cached.brightLayout.getLineTop(activeLine).toFloat()
                            val lineBottom = cached.brightLayout.getLineBottom(activeLine).toFloat()
                            val charX = activeWord.charRightXs[(charsInActiveWord - 1).coerceIn(0, activeWord.charRightXs.lastIndex)]
                            val clipRight = if (activeWordIdx == wordCount - 1 && revealedChars >= totalChars) {
                                widthLimit + 12f * s
                            } else {
                                charX + 1.5f * s
                            }

                            if (activeLine > 0) {
                                canvas.save()
                                canvas.translate(x, y)
                                canvas.clipRect(-12f * s, 0f, widthLimit + 12f * s, lineTop)
                                cached.brightLayout.draw(canvas)
                                canvas.restore()
                            }
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.clipRect(-12f * s, lineTop, clipRight, lineBottom + 2f * s)
                            cached.brightLayout.draw(canvas)
                            canvas.restore()

                            cursorLocalX = charX + 3f * s
                            cursorLineTop = lineTop
                            cursorLineBottom = lineBottom
                        }

                        // Cursor discreto na cor de destaque com suavização ao concluir
                        val blinkPhase = (spotlightProgress * 18f) % 1f
                        val blinkFactor = if (blinkPhase < 0.70f) 1f else 0.25f
                        val endFade = if (spotlightProgress > 0.93f) ((0.995f - spotlightProgress) / 0.065f).coerceIn(0f, 1f) else 1f
                        val cursorAlpha = (215f * blinkFactor * endFade).toInt().coerceIn(0, 255)
                        if (cursorAlpha > 4) {
                            val lineH = (cursorLineBottom - cursorLineTop).coerceAtLeast(12f * s)
                            res.sharedFillPaint.color = VerseImageGenerator.withAlpha(accentColor, cursorAlpha)
                            res.sharedRect.set(
                                x + cursorLocalX,
                                y + cursorLineTop + lineH * 0.14f,
                                x + cursorLocalX + 2.8f * s,
                                y + cursorLineBottom - lineH * 0.14f
                            )
                            canvas.drawRoundRect(res.sharedRect, 1.5f * s, 1.5f * s, res.sharedFillPaint)
                        }
                    }
                }

                VideoWordAnimationStyle.TYPEWRITER_WORDS -> {
                    if (spotlightProgress >= 0.995f) {
                        canvas.save()
                        canvas.translate(x, y)
                        cached.brightLayout.draw(canvas)
                        canvas.restore()
                    } else if (spotlightProgress > 0.005f) {
                        val cursor = (spotlightProgress * wordCount).coerceIn(0f, (wordCount - 0.0001f).coerceAtLeast(0f))
                        val activeIdx = cursor.toInt().coerceIn(0, wordCount - 1)
                        val subFrac = (cursor - activeIdx).coerceIn(0f, 1f)
                        val activeWord = cached.wordSpans[activeIdx]
                        val activeLine = activeWord.lineIndex
                        val lineTop = cached.brightLayout.getLineTop(activeLine).toFloat()
                        val lineBottom = cached.brightLayout.getLineBottom(activeLine).toFloat()

                        // 1. Palavras anteriores já assentadas (visíveis sem texto futuro)
                        if (activeLine > 0) {
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.clipRect(-12f * s, 0f, widthLimit + 12f * s, lineTop)
                            cached.brightLayout.draw(canvas)
                            canvas.restore()
                        }
                        if (activeIdx > 0 && cached.wordSpans[activeIdx - 1].lineIndex == activeLine) {
                            val settledSplitX = activeWord.rect.left - 1f * s
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.clipRect(-12f * s, lineTop, settledSplitX, lineBottom + 2f * s)
                            cached.brightLayout.draw(canvas)
                            canvas.restore()
                        }

                        // 2. Palavra recém-chegada com entrada suave e micro-assentamento
                        val arriveEased = easeOutCubic((subFrac / 0.52f).coerceIn(0f, 1f))
                        val wordLeftClip = if (activeIdx == 0) -12f * s else activeWord.rect.left - 1f * s
                        val wordRightClip = if (activeIdx == wordCount - 1) widthLimit + 12f * s else activeWord.rect.right + 1.5f * s
                        val wordDy = (1f - arriveEased) * (5f * s)
                        val wordScale = 0.96f + 0.04f * arriveEased
                        val cx = activeWord.rect.centerX()
                        val cy = activeWord.rect.centerY()

                        val wordLayer = canvas.saveLayerAlpha(
                            x + wordLeftClip - 4f * s,
                            y + lineTop - 4f * s,
                            x + wordRightClip + 4f * s,
                            y + lineBottom + 8f * s,
                            (arriveEased * 255f).toInt().coerceIn(0, 255)
                        )
                        canvas.translate(x, y + wordDy)
                        canvas.scale(wordScale, wordScale, cx, cy)
                        canvas.clipRect(wordLeftClip, lineTop, wordRightClip, lineBottom + 2f * s)
                        cached.brightLayout.draw(canvas)
                        canvas.restoreToCount(wordLayer)

                        // 3. Cursor discreto na extremidade da última palavra revelada
                        val endFade = if (spotlightProgress > 0.93f) ((0.995f - spotlightProgress) / 0.065f).coerceIn(0f, 1f) else 1f
                        val caretAlpha = (180f * arriveEased * endFade).toInt().coerceIn(0, 255)
                        if (caretAlpha > 4) {
                            val lineH = (lineBottom - lineTop).coerceAtLeast(12f * s)
                            res.sharedFillPaint.color = VerseImageGenerator.withAlpha(accentColor, caretAlpha)
                            res.sharedRect.set(
                                x + activeWord.rect.right + 3.5f * s,
                                y + lineTop + lineH * 0.16f,
                                x + activeWord.rect.right + 6f * s,
                                y + lineBottom - lineH * 0.16f
                            )
                            canvas.drawRoundRect(res.sharedRect, 1.5f * s, 1.5f * s, res.sharedFillPaint)
                        }
                    }
                }

                VideoWordAnimationStyle.WORD_FADE -> {
                    if (spotlightProgress >= 0.995f) {
                        canvas.save()
                        canvas.translate(x, y)
                        cached.brightLayout.draw(canvas)
                        canvas.restore()
                    } else if (spotlightProgress > 0.004f) {
                        val windowWords = 2.4f
                        val head = spotlightProgress * (wordCount + windowWords)

                        var settledCount = 0
                        while (settledCount < wordCount) {
                            val frac = ((head - settledCount) / windowWords).coerceIn(0f, 1f)
                            if (frac < 0.99f) break
                            settledCount++
                        }

                        // Bloco único para todas as palavras já em 100% de opacidade
                        if (settledCount > 0) {
                            val lastSettled = cached.wordSpans[settledCount - 1]
                            val settledLine = lastSettled.lineIndex
                            val sLineTop = cached.brightLayout.getLineTop(settledLine).toFloat()
                            val sLineBottom = cached.brightLayout.getLineBottom(settledLine).toFloat()
                            if (settledLine > 0) {
                                canvas.save()
                                canvas.translate(x, y)
                                canvas.clipRect(-12f * s, 0f, widthLimit + 12f * s, sLineTop)
                                cached.brightLayout.draw(canvas)
                                canvas.restore()
                            }
                            val sSplitRight = if (settledCount == wordCount) widthLimit + 12f * s else lastSettled.rect.right + 1f * s
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.clipRect(-12f * s, sLineTop, sSplitRight, sLineBottom + 2f * s)
                            cached.brightLayout.draw(canvas)
                            canvas.restore()
                        }

                        // Janela deslizante de 2-3 palavras entrando em fade suave + micro-elevação
                        for (i in settledCount until wordCount) {
                            val rawFrac = ((head - i) / windowWords).coerceIn(0f, 1f)
                            if (rawFrac <= 0.01f) break
                            val eased = easeOutCubic(rawFrac)
                            val wSpan = cached.wordSpans[i]
                            val lTop = cached.brightLayout.getLineTop(wSpan.lineIndex).toFloat()
                            val lBot = cached.brightLayout.getLineBottom(wSpan.lineIndex).toFloat()
                            val leftClip = if (i == 0) -12f * s else wSpan.rect.left - 1f * s
                            val rightClip = if (i == wordCount - 1 && rawFrac >= 0.98f) widthLimit + 12f * s else wSpan.rect.right + 1.5f * s
                            val dy = (1f - eased) * (6f * s)

                            val wordLayer = canvas.saveLayerAlpha(
                                x + leftClip - 4f * s,
                                y + lTop - 4f * s,
                                x + rightClip + 4f * s,
                                y + lBot + 8f * s,
                                (eased * 255f).toInt().coerceIn(0, 255)
                            )
                            canvas.translate(x, y + dy)
                            canvas.clipRect(leftClip, lTop, rightClip, lBot + 2f * s)
                            cached.brightLayout.draw(canvas)
                            canvas.restoreToCount(wordLayer)
                        }
                    }
                }

                VideoWordAnimationStyle.WORD_PULSE -> {
                    if (spotlightProgress >= 0.995f) {
                        canvas.save()
                        canvas.translate(x, y)
                        cached.brightLayout.draw(canvas)
                        canvas.restore()
                    } else {
                        val cursor = (spotlightProgress * wordCount).coerceIn(0f, (wordCount - 0.001f).coerceAtLeast(0f))
                        val activeIdx = cursor.toInt().coerceIn(0, wordCount - 1)
                        val wordSubFrac = (cursor - activeIdx).coerceIn(0f, 1f)
                        val activeWord = cached.wordSpans[activeIdx]
                        val activeLine = activeWord.lineIndex
                        val lineTop = cached.brightLayout.getLineTop(activeLine).toFloat()
                        val lineBottom = cached.brightLayout.getLineBottom(activeLine).toFloat()

                        val wordLeft = activeWord.rect.left - 1f * s
                        val wordRight = activeWord.rect.right + 1f * s

                        // 1. Resto do texto nítido ao redor da palavra ativa (4 retângulos sem overlap)
                        if (activeLine > 0) {
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.clipRect(-12f * s, 0f, widthLimit + 12f * s, lineTop)
                            cached.brightLayout.draw(canvas)
                            canvas.restore()
                        }
                        if (wordLeft > -12f * s) {
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.clipRect(-12f * s, lineTop, wordLeft, lineBottom)
                            cached.brightLayout.draw(canvas)
                            canvas.restore()
                        }
                        if (wordRight < widthLimit + 12f * s) {
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.clipRect(wordRight, lineTop, widthLimit + 12f * s, lineBottom)
                            cached.brightLayout.draw(canvas)
                            canvas.restore()
                        }
                        if (lineBottom < totalH) {
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.clipRect(-12f * s, lineBottom, widthLimit + 12f * s, totalH + 8f * s)
                            cached.brightLayout.draw(canvas)
                            canvas.restore()
                        }

                        // 2. Pulso suave na palavra ativa + traço de destaque abaixo
                        val pulseBell = sin(wordSubFrac * PI).toFloat().coerceIn(0f, 1f)
                        val pulseScale = 1f + 0.14f * pulseBell
                        val cx = activeWord.rect.centerX()
                        val cy = activeWord.rect.centerY()

                        canvas.save()
                        canvas.translate(x, y)
                        canvas.scale(pulseScale, pulseScale, cx, cy)
                        canvas.clipRect(wordLeft, lineTop, wordRight, lineBottom)
                        cached.brightLayout.draw(canvas)
                        canvas.restore()

                        val barPad = 3f * s * pulseBell
                        val barAlpha = (140 + (95 * pulseBell).toInt()).coerceIn(0, 255)
                        res.sharedFillPaint.color = VerseImageGenerator.withAlpha(accentColor, barAlpha)
                        res.sharedRect.set(
                            x + activeWord.rect.left - barPad,
                            y + activeWord.rect.bottom - 2.5f * s,
                            x + activeWord.rect.right + barPad,
                            y + activeWord.rect.bottom + 1.5f * s
                        )
                        canvas.drawRoundRect(res.sharedRect, 2f * s, 2f * s, res.sharedFillPaint)
                    }
                }

                VideoWordAnimationStyle.COLOR_MARKER -> {
                    val isComplete = spotlightProgress >= 0.995f
                    val cursor = (spotlightProgress * wordCount).coerceIn(0f, (wordCount - 0.001f).coerceAtLeast(0f))
                    val activeIdx = if (isComplete) wordCount - 1 else cursor.toInt().coerceIn(0, wordCount - 1)
                    val wordSubFrac = if (isComplete) 1f else (cursor - activeIdx).coerceIn(0f, 1f)
                    val activeWord = cached.wordSpans[activeIdx]
                    val activeLine = activeWord.lineIndex

                    // 1. Preenchimento contínuo por linha atrás das palavras já marcadas
                    res.sharedFillPaint.color = VerseImageGenerator.withAlpha(accentColor, 82)
                    var idx = 0
                    while (idx <= activeIdx) {
                        val line = cached.wordSpans[idx].lineIndex
                        val firstSpan = cached.wordSpans[idx]
                        var lastIdxOnLine = idx
                        while (lastIdxOnLine + 1 <= activeIdx && cached.wordSpans[lastIdxOnLine + 1].lineIndex == line) {
                            lastIdxOnLine++
                        }
                        val lastSpan = cached.wordSpans[lastIdxOnLine]
                        val rightX = if (!isComplete && lastIdxOnLine == activeIdx) {
                            val prevRight = if (activeIdx > idx) cached.wordSpans[activeIdx - 1].rect.right else activeWord.rect.left
                            val activeSweep = activeWord.rect.left + activeWord.rect.width().coerceAtLeast(4f * s) * easeOutCubic(wordSubFrac)
                            max(prevRight, activeSweep)
                        } else {
                            lastSpan.rect.right
                        }

                        res.sharedRect.set(
                            x + firstSpan.rect.left - 6f * s,
                            y + firstSpan.rect.top + 1.5f * s,
                            x + rightX + 6f * s,
                            y + lastSpan.rect.bottom - 1.5f * s
                        )
                        canvas.drawRoundRect(res.sharedRect, 9f * s, 9f * s, res.sharedFillPaint)

                        if (!isComplete && lastIdxOnLine == activeIdx) {
                            // Borda guia sutil no avanço do marcador ativo
                            res.sharedFillPaint.color = VerseImageGenerator.withAlpha(accentColor, 155)
                            canvas.drawRoundRect(
                                x + (rightX + 3f * s),
                                y + activeWord.rect.top + 3f * s,
                                x + (rightX + 6.5f * s),
                                y + activeWord.rect.bottom - 3f * s,
                                2f * s,
                                2f * s,
                                res.sharedFillPaint
                            )
                            res.sharedFillPaint.color = VerseImageGenerator.withAlpha(accentColor, 82)
                        }

                        idx = lastIdxOnLine + 1
                    }

                    // 2. Texto nítido sobre o marcador colorido
                    if (isComplete) {
                        canvas.save()
                        canvas.translate(x, y)
                        cached.brightLayout.draw(canvas)
                        canvas.restore()
                    } else {
                        val lineTop = cached.brightLayout.getLineTop(activeLine).toFloat()
                        val lineBottom = cached.brightLayout.getLineBottom(activeLine).toFloat()
                        val splitX = activeWord.rect.right + 2f * s
                        if (activeLine > 0) {
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.clipRect(-12f * s, 0f, widthLimit + 12f * s, lineTop)
                            cached.brightLayout.draw(canvas)
                            canvas.restore()
                        }
                        canvas.save()
                        canvas.translate(x, y)
                        canvas.clipRect(-12f * s, lineTop, splitX, lineBottom)
                        cached.brightLayout.draw(canvas)
                        canvas.restore()

                        canvas.save()
                        canvas.translate(x, y)
                        canvas.clipRect(splitX, lineTop, widthLimit + 12f * s, lineBottom)
                        cached.dimLayout.draw(canvas)
                        canvas.restore()

                        if (lineBottom < totalH) {
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.clipRect(-12f * s, lineBottom, widthLimit + 12f * s, totalH + 8f * s)
                            cached.dimLayout.draw(canvas)
                            canvas.restore()
                        }
                    }
                }
            }
        }

        if (needsLayerAlpha && saveId >= 0) {
            canvas.restoreToCount(saveId)
        }
    }

    private fun drawStaticLayoutWithReveal(
        canvas: Canvas,
        layout: StaticLayout,
        x: Float,
        y: Float,
        lineRevealProgress: Float,
        widthLimit: Float,
        s: Float
    ) {
        if (lineRevealProgress >= 0.995f || layout.lineCount <= 1) {
            canvas.save()
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
            return
        }
        val lines = layout.lineCount
        val perLineSpan = 1f / lines.toFloat()
        for (lineIdx in 0 until lines) {
            val lineStartFrac = lineIdx * perLineSpan * 0.65f
            val localFrac = ((lineRevealProgress - lineStartFrac) / (1f - lineStartFrac).coerceAtLeast(0.15f))
                .coerceIn(0f, 1f)
            if (localFrac <= 0.01f) continue
            val eased = easeOutCubic(localFrac)
            val top = layout.getLineTop(lineIdx).toFloat()
            val bottom = layout.getLineBottom(lineIdx).toFloat() + 4f * s
            val dy = (1f - eased) * (10f * s)

            canvas.save()
            canvas.translate(x, y + dy)
            canvas.clipRect(-8f * s, top, widthLimit * eased + 16f * s, bottom)
            layout.draw(canvas)
            canvas.restore()
        }
    }

    private fun drawAmbientKineticLayer(
        canvas: Canvas,
        res: ExportRenderResources,
        width: Float,
        height: Float,
        s: Float,
        textureStyle: VerseImageTextureStyle,
        accentColor: Int,
        isDark: Boolean,
        globalProgress: Float,
        sceneLocalProgress: Float,
        isClosingBeat: Boolean,
        closingProgress: Float
    ) {
        val phase = globalProgress * 2.0 * PI
        val orbX = width * (0.5f + 0.16f * cos(phase).toFloat())
        val orbY = height * (0.44f + 0.08f * sin(phase * 1.5).toFloat())

        val orbPaint = res.sharedFillPaint
        orbPaint.shader = RadialGradient(
            orbX,
            orbY,
            max(width, height) * 0.48f,
            VerseImageGenerator.withAlpha(accentColor, if (isDark) 40 else 28),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, orbPaint)
        orbPaint.shader = null

        // Varredura diagonal sutil nos primeiros 25% da cena
        if (sceneLocalProgress < 0.28f) {
            val sweepFrac = (sceneLocalProgress / 0.28f).coerceIn(0f, 1f)
            val sweepX = -width * 0.35f + width * 1.7f * easeOutCubic(sweepFrac)
            val sweepAlpha = ((1f - sweepFrac) * (if (isDark) 22 else 18)).toInt()
            orbPaint.shader = LinearGradient(
                sweepX - width * 0.18f,
                0f,
                sweepX + width * 0.18f,
                height * 0.65f,
                intArrayOf(Color.TRANSPARENT, VerseImageGenerator.withAlpha(accentColor, sweepAlpha), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width, height, orbPaint)
            orbPaint.shader = null
        }

        when (textureStyle) {
            VerseImageTextureStyle.CELESTIAL_LIGHT,
            VerseImageTextureStyle.SOFT_SUNBEAM,
            VerseImageTextureStyle.LIGHT_PRISM -> {
                val shift = sin(phase * 0.8).toFloat() * width * 0.10f
                orbPaint.shader = LinearGradient(
                    shift,
                    0f,
                    width * 0.85f + shift,
                    height * 0.78f,
                    VerseImageGenerator.withAlpha(accentColor, if (isDark) 34 else 46),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
                val cone = res.sharedPath
                cone.reset()
                cone.moveTo(width * 0.24f + shift, 0f)
                cone.lineTo(width * 0.62f + shift, 0f)
                cone.lineTo(width * 0.96f, height * 0.86f)
                cone.lineTo(width * 0.06f, height * 0.86f)
                cone.close()
                canvas.drawPath(cone, orbPaint)
                orbPaint.shader = null
            }
            VerseImageTextureStyle.SOFT_AURORA -> {
                val waveShift = sin(phase).toFloat() * height * 0.04f
                orbPaint.shader = LinearGradient(
                    0f,
                    height * 0.12f + waveShift,
                    width,
                    height * 0.44f - waveShift,
                    intArrayOf(
                        Color.TRANSPARENT,
                        VerseImageGenerator.withAlpha(accentColor, if (isDark) 44 else 34),
                        Color.TRANSPARENT
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, height * 0.06f, width, height * 0.52f, orbPaint)
                orbPaint.shader = null
            }
            VerseImageTextureStyle.STAINED_GLASS,
            VerseImageTextureStyle.SACRED_HALO -> {
                val haloR = max(width, height) * (0.28f + 0.04f * sin(phase).toFloat())
                orbPaint.shader = RadialGradient(
                    width * 0.5f,
                    height * 0.36f,
                    haloR,
                    VerseImageGenerator.withAlpha(accentColor, if (isDark) 36 else 28),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(width * 0.5f, height * 0.36f, haloR, orbPaint)
                orbPaint.shader = null
            }
            VerseImageTextureStyle.STARRY_NIGHT -> {
                var starSeed = 4099L
                fun nextStar(): Float {
                    starSeed = (starSeed * 1664525L + 1013904223L) and 0xFFFFFFFFL
                    return (starSeed and 0xFFFFL).toFloat() / 65535f
                }
                val starPath = res.sharedPath
                repeat(12) { idx ->
                    val sx = (0.08f + nextStar() * 0.84f) * width
                    val sy = (0.08f + nextStar() * 0.78f) * height
                    val pulse = 0.25f + 0.75f * easeInOutSine(((globalProgress * 4f + idx * 0.23f) % 1f))
                    val rOut = (7f + pulse * 6f) * s
                    val rIn = 1.6f * s
                    orbPaint.color = VerseImageGenerator.withAlpha(accentColor, (pulse * if (isDark) 135 else 98).toInt())
                    starPath.reset()
                    starPath.moveTo(sx, sy - rOut)
                    starPath.lineTo(sx + rIn, sy - rIn)
                    starPath.lineTo(sx + rOut, sy)
                    starPath.lineTo(sx + rIn, sy + rIn)
                    starPath.lineTo(sx, sy + rOut)
                    starPath.lineTo(sx - rIn, sy + rIn)
                    starPath.lineTo(sx - rOut, sy)
                    starPath.lineTo(sx - rIn, sy - rIn)
                    starPath.close()
                    canvas.drawPath(starPath, orbPaint)
                }
            }
            else -> Unit
        }

        // Camada de profundidade 1: Bokeh grande suave em movimento lento
        var bokehSeed = 19283L
        fun nextBokeh(): Float {
            bokehSeed = (bokehSeed * 1664525L + 1013904223L) and 0xFFFFFFFFL
            return (bokehSeed and 0xFFFFL).toFloat() / 65535f
        }
        repeat(5) { idx ->
            val bx = (0.12f + nextBokeh() * 0.76f) * width + cos(phase + idx * 1.1).toFloat() * 18f * s
            val by = (0.14f + nextBokeh() * 0.72f) * height + sin(phase + idx * 0.8).toFloat() * 20f * s
            val radius = (34f + nextBokeh() * 28f) * s
            orbPaint.color = VerseImageGenerator.withAlpha(accentColor, if (isDark) 14 else 11)
            canvas.drawCircle(bx, by, radius, orbPaint)
        }

        // Camada de profundidade 2: Partículas luminosas em ascensão contínua
        var seed = 73917L
        fun nextF(): Float {
            seed = (seed * 1664525L + 1013904223L) and 0xFFFFFFFFL
            return (seed and 0xFFFFL).toFloat() / 65535f
        }
        val moteCount = if (textureStyle == VerseImageTextureStyle.GOLDEN_DUST) 24 else 16
        repeat(moteCount) { idx ->
            val baseX = (0.08f + nextF() * 0.84f) * width
            val baseY = nextF()
            val speed = 0.14f + nextF() * 0.18f
            val yFrac = ((baseY - globalProgress * speed) % 1f + 1f) % 1f
            val driftX = sin(phase + idx * 0.9).toFloat() * 12f * s
            val radius = (if (textureStyle == VerseImageTextureStyle.GOLDEN_DUST && idx % 4 == 0) 4.4f else 2.2f + nextF() * 3.2f) * s
            val pulseAlpha = ((0.35f + 0.65f * easeInOutSine(((globalProgress * 3f + idx * 0.17f) % 1f))) *
                (if (isDark) 86 else 60)).toInt()
            orbPaint.color = VerseImageGenerator.withAlpha(accentColor, pulseAlpha)
            canvas.drawCircle(baseX + driftX, yFrac * height, radius, orbPaint)
        }

        // Vinheta de respiração sutil no encerramento suave
        if (isClosingBeat && closingProgress > 0.01f) {
            orbPaint.shader = RadialGradient(
                width * 0.5f,
                height * 0.5f,
                max(width, height) * 0.75f,
                Color.TRANSPARENT,
                Color.argb((68 * closingProgress).toInt().coerceIn(0, 80), 0, 0, 0),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width, height, orbPaint)
            orbPaint.shader = null
        }
    }

    private fun drawTopStoryProgressBar(
        canvas: Canvas,
        res: ExportRenderResources,
        width: Float,
        s: Float,
        totalSegments: Int,
        activeIndex: Int,
        activeFraction: Float,
        accentColor: Int,
        secondaryColor: Int
    ) {
        if (totalSegments <= 0) return
        val sidePad = 82f * s
        val barTop = 86f * s
        val barHeight = 6f * s
        val gap = 10f * s
        val totalBarWidth = (width - sidePad * 2f).coerceAtLeast(120f * s)
        val segWidth = ((totalBarWidth - gap * (totalSegments - 1)) / totalSegments).coerceAtLeast(8f * s)

        val paint = res.sharedFillPaint
        val rect = res.sharedRect

        for (i in 0 until totalSegments) {
            val left = sidePad + i * (segWidth + gap)
            rect.set(left, barTop, left + segWidth, barTop + barHeight)
            paint.color = VerseImageGenerator.withAlpha(secondaryColor, 65)
            canvas.drawRoundRect(rect, barHeight / 2f, barHeight / 2f, paint)

            val fillFrac = when {
                i < activeIndex -> 1f
                i == activeIndex -> activeFraction.coerceIn(0f, 1f)
                else -> 0f
            }
            if (fillFrac > 0.01f) {
                val fillRight = left + segWidth * fillFrac
                rect.set(left, barTop, fillRight, barTop + barHeight)
                paint.color = accentColor
                canvas.drawRoundRect(rect, barHeight / 2f, barHeight / 2f, paint)

                if (i == activeIndex) {
                    paint.color = VerseImageGenerator.withAlpha(accentColor, 110)
                    canvas.drawCircle(fillRight, barTop + barHeight / 2f, barHeight * 1.15f, paint)
                }
            }
        }
    }

    private fun drawCategorySealBadge(
        canvas: Canvas,
        res: ExportRenderResources,
        label: String,
        leftMargin: Float,
        canvasWidth: Float,
        topY: Float,
        isEditorialLeft: Boolean,
        accentColor: Int,
        cardSurfaceColor: Int,
        monoBold: Typeface,
        alpha: Float,
        s: Float
    ): Float {
        if (label.isBlank()) return 0f
        val alphaInt = (255 * alpha).toInt().coerceIn(0, 255)
        val sealPaint = res.sharedTextPaint.apply {
            typeface = monoBold
            textSize = 19.5f * s
            color = VerseImageGenerator.withAlpha(accentColor, alphaInt)
            letterSpacing = 0.14f
            textAlign = Paint.Align.LEFT
        }
        val dotR = 4.5f * s
        val dotGap = 11f * s
        val padH = 22f * s
        val pillH = 44f * s
        val textW = sealPaint.measureText(label)
        val pillW = padH * 2f + dotR * 2f + dotGap + textW
        val pillLeft = if (isEditorialLeft) leftMargin else (canvasWidth - pillW) / 2f
        val pillRect = res.sharedRect
        pillRect.set(pillLeft, topY, pillLeft + pillW, topY + pillH)

        val fillAlpha = (Color.alpha(cardSurfaceColor) * alpha).toInt().coerceAtLeast((28 * alpha).toInt())
        res.sharedFillPaint.color = VerseImageGenerator.withAlpha(cardSurfaceColor, fillAlpha)
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, res.sharedFillPaint)

        res.sharedStrokePaint.strokeWidth = 1.8f * s
        res.sharedStrokePaint.color = VerseImageGenerator.withAlpha(accentColor, (185 * alpha).toInt())
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, res.sharedStrokePaint)

        res.sharedFillPaint.color = VerseImageGenerator.withAlpha(accentColor, alphaInt)
        canvas.drawCircle(pillRect.left + padH + dotR, pillRect.centerY(), dotR, res.sharedFillPaint)

        val fm = sealPaint.fontMetrics
        val baseline = pillRect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(label, pillRect.left + padH + dotR * 2f + dotGap, baseline, sealPaint)
        return pillH
    }

    private fun drawCoverScene(
        canvas: Canvas,
        res: ExportRenderResources,
        scene: PassportScene.CoverScene,
        sceneKey: String,
        config: VerseImageConfig,
        colors: StudioResolvedColors,
        fonts: StudioFontBundle,
        w: Float,
        topSafeY: Float,
        contentAreaHeight: Float,
        contentWidth: Float,
        leftMargin: Float,
        isEditorialLeft: Boolean,
        enterT: Float,
        alpha: Float,
        s: Float
    ) {
        val alphaInt = (255 * alpha).toInt().coerceIn(0, 255)
        val hasSeal = when {
            scene.isSynthesisMode -> true
            else -> config.isCategorySealVisible
        }
        val sealText = when {
            scene.isSynthesisMode -> "SÍNTESE TEOLÓGICA"
            config.customCategorySealText.isNotBlank() -> config.customCategorySealText.trim()
            config.categorySeal != MiniOutlineCategorySeal.NONE -> config.categorySeal.badgeText
            scene.isVerseMode && config.passportStyleEnabled -> "PALAVRA BÍBLICA"
            else -> ""
        }
        val effectiveShowSeal = hasSeal && sealText.isNotBlank()

        val titleSize = (when {
            scene.title.length <= 24 -> 68f
            scene.title.length <= 44 -> 56f
            else -> 46f
        }) * config.textScale.coerceIn(0.85f, 1.2f) * s

        val titleLayout = res.getOrBuildCoverLayout(sceneKey) {
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.boldTypeface
                textSize = titleSize
                color = colors.primaryTextColor
                VerseImageGenerator.applyTextShadow(
                    paint = this,
                    shadowStyle = config.textShadowStyle,
                    isDarkSurface = colors.isDark,
                    usingCustomPhoto = colors.usingCustomPhoto,
                    s = s,
                    strengthFactor = 1.0f
                )
            }
            StaticLayout.Builder.obtain(
                scene.title,
                0,
                scene.title.length,
                titlePaint,
                contentWidth.toInt().coerceAtLeast(120)
            )
                .setAlignment(if (isEditorialLeft) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, 1.12f)
                .setIncludePad(false)
                .build()
        }

        val ornamentH = if (config.ornamentStyle != VerseImageOrnamentStyle.NONE) 52f * s else 0f
        val sealH = if (effectiveShowSeal) 44f * s else 0f
        val sealGap = if (effectiveShowSeal) 32f * s else 0f
        val ruleGap = 34f * s
        val refH = 46f * s
        val showCountLine = !scene.subtitleCountLabel.isNullOrBlank() || scene.topicCount > 1
        val countH = if (showCountLine) 42f * s else 0f

        val totalH = ornamentH + sealH + sealGap + titleLayout.height + ruleGap + refH + countH
        val startY = topSafeY + ((contentAreaHeight - totalH) / 2f).coerceAtLeast(0f)

        var cursorY = startY
        if (config.ornamentStyle != VerseImageOrnamentStyle.NONE) {
            val ox = if (isEditorialLeft) leftMargin + 22f * s else w / 2f
            VerseImageGenerator.drawEditorialOrnament(
                canvas = canvas,
                centerX = ox,
                centerY = cursorY + 18f * s,
                ornamentStyle = config.ornamentStyle,
                accentColor = VerseImageGenerator.withAlpha(colors.accentColor, alphaInt),
                s = s
            )
            cursorY += ornamentH
        }

        if (effectiveShowSeal) {
            drawCategorySealBadge(
                canvas = canvas,
                res = res,
                label = sealText,
                leftMargin = leftMargin,
                canvasWidth = w,
                topY = cursorY,
                isEditorialLeft = isEditorialLeft,
                accentColor = colors.accentColor,
                cardSurfaceColor = colors.cardSurfaceColor,
                monoBold = fonts.monoBold,
                alpha = alpha,
                s = s
            )
            cursorY += sealH + sealGap
        }

        val titleX = if (isEditorialLeft) leftMargin else (w - titleLayout.width) / 2f
        val saveTitleLayer = if (alpha < 0.995f) {
            canvas.saveLayerAlpha(
                titleX - 12f * s,
                cursorY - 8f * s,
                titleX + titleLayout.width + 12f * s,
                cursorY + titleLayout.height + 8f * s,
                alphaInt
            )
        } else {
            -1
        }
        canvas.save()
        canvas.translate(titleX, cursorY)
        titleLayout.draw(canvas)
        canvas.restore()
        if (saveTitleLayer >= 0) canvas.restoreToCount(saveTitleLayer)
        cursorY += titleLayout.height + 24f * s

        val fullRuleW = 140f * s * enterT
        res.sharedStrokePaint.strokeWidth = 3.5f * s
        res.sharedStrokePaint.strokeCap = Paint.Cap.ROUND
        res.sharedStrokePaint.color = VerseImageGenerator.withAlpha(colors.accentColor, (210 * alpha).toInt())
        if (isEditorialLeft) {
            canvas.drawLine(leftMargin, cursorY, leftMargin + fullRuleW, cursorY, res.sharedStrokePaint)
        } else {
            canvas.drawLine(w / 2f - fullRuleW / 2f, cursorY, w / 2f + fullRuleW / 2f, cursorY, res.sharedStrokePaint)
        }
        cursorY += ruleGap

        val refX = if (isEditorialLeft) leftMargin else w / 2f
        val refPaint = res.sharedTextPaint.apply {
            typeface = fonts.monoBold
            textSize = 24f * s
            color = VerseImageGenerator.withAlpha(colors.accentColor, alphaInt)
            letterSpacing = 0.14f
            textAlign = if (isEditorialLeft) Paint.Align.LEFT else Paint.Align.CENTER
        }
        canvas.drawText(scene.subtitleRef, refX, cursorY + 20f * s, refPaint)

        if (showCountLine) {
            val countPaint = res.sharedTextPaint.apply {
                typeface = fonts.sansBold
                textSize = 21f * s
                letterSpacing = 0f
                color = VerseImageGenerator.withAlpha(colors.secondaryTextColor, (195 * alpha).toInt())
                textAlign = if (isEditorialLeft) Paint.Align.LEFT else Paint.Align.CENTER
            }
            canvas.drawText(
                scene.subtitleCountLabel ?: "${scene.topicCount} pontos em sequência",
                refX,
                cursorY + 62f * s,
                countPaint
            )
        }
    }

    private fun buildCachedSceneText(
        rawText: String,
        leadingCharOffset: Int,
        wordIndices: List<Int>,
        wordMarkups: Map<Int, WordMarkup>,
        regularTypeface: Typeface,
        textSize: Float,
        primaryTextColor: Int,
        isDarkSurface: Boolean,
        usingCustomPhoto: Boolean,
        textShadowStyle: VerseImageTextShadowStyle,
        alignment: Layout.Alignment,
        lineMult: Float,
        widthInt: Int,
        s: Float
    ): CachedSceneText {
        val brightCharSeq = buildStyledWordSpannable(
            text = rawText,
            wordIndices = wordIndices,
            wordMarkups = wordMarkups,
            leadingCharOffset = leadingCharOffset,
            dimAlphaFactor = 1.0f
        )
        val dimCharSeq = buildStyledWordSpannable(
            text = rawText,
            wordIndices = wordIndices,
            wordMarkups = wordMarkups,
            leadingCharOffset = leadingCharOffset,
            dimAlphaFactor = 0.44f
        )

        val brightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            this.textSize = textSize
            color = primaryTextColor
            VerseImageGenerator.applyTextShadow(
                paint = this,
                shadowStyle = textShadowStyle,
                isDarkSurface = isDarkSurface,
                usingCustomPhoto = usingCustomPhoto,
                s = s,
                strengthFactor = 1.0f
            )
        }
        val dimPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            this.textSize = textSize
            color = VerseImageGenerator.withAlpha(primaryTextColor, (Color.alpha(primaryTextColor) * 0.44f).toInt())
        }

        val brightLayout = StaticLayout.Builder.obtain(brightCharSeq, 0, brightCharSeq.length, brightPaint, widthInt)
            .setAlignment(alignment)
            .setLineSpacing(0f, lineMult)
            .setIncludePad(false)
            .build()
        val dimLayout = StaticLayout.Builder.obtain(dimCharSeq, 0, dimCharSeq.length, dimPaint, widthInt)
            .setAlignment(alignment)
            .setLineSpacing(0f, lineMult)
            .setIncludePad(false)
            .build()
        val spans = buildWordSpans(brightCharSeq, leadingCharOffset, brightLayout)

        return CachedSceneText(brightLayout, dimLayout, spans)
    }

    private fun drawTopicScene(
        canvas: Canvas,
        res: ExportRenderResources,
        scene: PassportScene.TopicScene,
        sceneKey: String,
        config: VerseImageConfig,
        colors: StudioResolvedColors,
        fonts: StudioFontBundle,
        w: Float,
        h: Float,
        topSafeY: Float,
        contentAreaHeight: Float,
        contentWidth: Float,
        leftMargin: Float,
        isEditorialLeft: Boolean,
        enterT: Float,
        lineRevealProgress: Float,
        spotlightProgress: Float,
        alpha: Float,
        s: Float
    ) {
        val alphaInt = (255 * alpha).toInt().coerceIn(0, 255)
        val numFormatted = String.format(Locale.US, "%02d", scene.number)
        val totalFormatted = String.format(Locale.US, "%02d", scene.total)

        val ghostNumPaint = res.sharedTextPaint.apply {
            typeface = fonts.monoBold
            textSize = 310f * s
            letterSpacing = 0f
            color = VerseImageGenerator.withAlpha(colors.accentColor, (24 * alpha).toInt())
            textAlign = if (isEditorialLeft) Paint.Align.RIGHT else Paint.Align.CENTER
        }
        val ghostX = if (isEditorialLeft) w - 90f * s else w / 2f
        val ghostY = h * 0.43f + (1f - enterT) * 20f * s
        canvas.save()
        val ghostScale = 0.92f + 0.08f * enterT
        canvas.scale(ghostScale, ghostScale, ghostX, ghostY)
        canvas.drawText(numFormatted, ghostX, ghostY, ghostNumPaint)
        canvas.restore()

        val bodyTextSize = (when {
            scene.text.length <= 65 -> 50f
            scene.text.length <= 130 -> 43f
            scene.text.length <= 210 -> 37f
            else -> 32f
        }) * config.textScale.coerceIn(0.82f, 1.22f) * s

        val lineMult = when (config.lineSpacing) {
            VerseImageLineSpacing.COMPACT -> 1.14f
            VerseImageLineSpacing.COMFORTABLE -> 1.24f
            VerseImageLineSpacing.AIRY -> 1.36f
        }

        val cachedText = res.getOrBuildSceneText(sceneKey) {
            buildCachedSceneText(
                rawText = scene.text,
                leadingCharOffset = 0,
                wordIndices = scene.wordIndices,
                wordMarkups = config.wordMarkups,
                regularTypeface = fonts.regularTypeface,
                textSize = bodyTextSize,
                primaryTextColor = colors.primaryTextColor,
                isDarkSurface = colors.isDark,
                usingCustomPhoto = colors.usingCustomPhoto,
                textShadowStyle = config.textShadowStyle,
                alignment = if (isEditorialLeft) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER,
                lineMult = lineMult,
                widthInt = contentWidth.toInt().coerceAtLeast(120),
                s = s
            )
        }
        val bodyLayout = cachedText.brightLayout

        val hasSeal = config.isCategorySealVisible
        val sealText = config.effectiveCategorySealText
        val effectiveShowSeal = hasSeal && sealText.isNotBlank()
        val sealH = if (effectiveShowSeal) 44f * s else 0f
        val sealGap = if (effectiveShowSeal) 26f * s else 0f
        val bigNumBlockH = 122f * s
        val ruleGap = 32f * s
        val refGap = 38f * s

        val totalH = sealH + sealGap + bigNumBlockH + ruleGap + bodyLayout.height + refGap + 30f * s
        val startY = topSafeY + ((contentAreaHeight - totalH) / 2f).coerceAtLeast(0f)
        var cursorY = startY

        if (effectiveShowSeal) {
            drawCategorySealBadge(
                canvas = canvas,
                res = res,
                label = sealText,
                leftMargin = leftMargin,
                canvasWidth = w,
                topY = cursorY,
                isEditorialLeft = isEditorialLeft,
                accentColor = colors.accentColor,
                cardSurfaceColor = colors.cardSurfaceColor,
                monoBold = fonts.monoBold,
                alpha = alpha,
                s = s
            )
            cursorY += sealH + sealGap
        }

        val numAnchorX = if (isEditorialLeft) leftMargin else w / 2f
        val bigNumPaint = res.sharedTextPaint.apply {
            typeface = fonts.monoBold
            textSize = 96f * s * (0.88f + 0.12f * enterT)
            letterSpacing = 0f
            color = VerseImageGenerator.withAlpha(colors.accentColor, alphaInt)
            textAlign = if (isEditorialLeft) Paint.Align.LEFT else Paint.Align.CENTER
        }
        canvas.drawText(numFormatted, numAnchorX, cursorY + 84f * s, bigNumPaint)

        if (scene.total > 1) {
            val subPaint = res.sharedTextPaint.apply {
                typeface = fonts.monoBold
                textSize = 20f * s
                color = VerseImageGenerator.withAlpha(colors.secondaryTextColor, (205 * alpha).toInt())
                letterSpacing = 0.14f
                textAlign = if (isEditorialLeft) Paint.Align.LEFT else Paint.Align.CENTER
            }
            canvas.drawText(
                "TÓPICO $numFormatted DE $totalFormatted",
                numAnchorX,
                cursorY + 114f * s,
                subPaint
            )
        }
        cursorY += bigNumBlockH + 14f * s

        res.sharedStrokePaint.strokeWidth = 3f * s
        res.sharedStrokePaint.strokeCap = Paint.Cap.ROUND
        res.sharedStrokePaint.color = VerseImageGenerator.withAlpha(colors.accentColor, (190 * alpha).toInt())
        val divW = 100f * s * enterT
        if (isEditorialLeft) {
            canvas.drawLine(leftMargin, cursorY, leftMargin + divW, cursorY, res.sharedStrokePaint)
        } else {
            canvas.drawLine(w / 2f - divW / 2f, cursorY, w / 2f + divW / 2f, cursorY, res.sharedStrokePaint)
        }
        cursorY += ruleGap

        if (isEditorialLeft) {
            res.sharedFillPaint.color = VerseImageGenerator.withAlpha(colors.accentColor, (200 * alpha).toInt())
            val barX = leftMargin - 26f * s
            res.sharedRect.set(barX, cursorY + 4f * s, barX + 5f * s, cursorY + bodyLayout.height - 4f * s)
            canvas.drawRoundRect(res.sharedRect, 3f * s, 3f * s, res.sharedFillPaint)
        }

        val bodyX = if (isEditorialLeft) leftMargin else (w - bodyLayout.width) / 2f
        drawCachedTextBlock(
            canvas = canvas,
            res = res,
            cached = cachedText,
            x = bodyX,
            y = cursorY,
            widthLimit = contentWidth,
            lineRevealProgress = lineRevealProgress,
            wordAnimation = config.videoWordAnimation,
            spotlightProgress = spotlightProgress,
            alpha = alpha,
            accentColor = colors.accentColor,
            s = s
        )
        cursorY += bodyLayout.height + refGap

        val refLabel = config.referenceText.uppercase(Locale.getDefault())
        val refPaint = res.sharedTextPaint.apply {
            typeface = fonts.monoBold
            textSize = 21f * s
            color = VerseImageGenerator.withAlpha(colors.secondaryTextColor, (195 * alpha).toInt())
            letterSpacing = 0.14f
            textAlign = if (isEditorialLeft) Paint.Align.LEFT else Paint.Align.CENTER
        }
        canvas.drawText(refLabel, if (isEditorialLeft) leftMargin else w / 2f, cursorY, refPaint)
    }

    private fun drawVersePhraseScene(
        canvas: Canvas,
        res: ExportRenderResources,
        scene: PassportScene.VersePhraseScene,
        sceneKey: String,
        config: VerseImageConfig,
        colors: StudioResolvedColors,
        fonts: StudioFontBundle,
        w: Float,
        h: Float,
        topSafeY: Float,
        contentAreaHeight: Float,
        contentWidth: Float,
        leftMargin: Float,
        isEditorialLeft: Boolean,
        enterT: Float,
        lineRevealProgress: Float,
        spotlightProgress: Float,
        alpha: Float,
        s: Float
    ) {
        val alphaInt = (255 * alpha).toInt().coerceIn(0, 255)
        val ghostLabel = String.format(Locale.US, "%02d", scene.partIndex)
        val ghostPaint = res.sharedTextPaint.apply {
            typeface = fonts.serifBold
            textSize = 240f * s
            letterSpacing = 0f
            color = VerseImageGenerator.withAlpha(colors.accentColor, (20 * alpha).toInt())
            textAlign = if (isEditorialLeft) Paint.Align.RIGHT else Paint.Align.CENTER
        }
        canvas.drawText(
            ghostLabel,
            if (isEditorialLeft) w - 90f * s else w / 2f,
            h * 0.42f,
            ghostPaint
        )

        val bodySize = (when {
            scene.text.length <= 55 -> 52f
            scene.text.length <= 105 -> 44f
            else -> 38f
        }) * config.textScale.coerceIn(0.84f, 1.20f) * s

        val lineMult = when (config.lineSpacing) {
            VerseImageLineSpacing.COMPACT -> 1.15f
            VerseImageLineSpacing.COMFORTABLE -> 1.25f
            VerseImageLineSpacing.AIRY -> 1.38f
        }

        val cachedText = res.getOrBuildSceneText(sceneKey) {
            buildCachedSceneText(
                rawText = scene.text,
                leadingCharOffset = 0,
                wordIndices = scene.wordIndices,
                wordMarkups = config.wordMarkups,
                regularTypeface = fonts.regularTypeface,
                textSize = bodySize,
                primaryTextColor = colors.primaryTextColor,
                isDarkSurface = colors.isDark,
                usingCustomPhoto = colors.usingCustomPhoto,
                textShadowStyle = config.textShadowStyle,
                alignment = if (isEditorialLeft) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER,
                lineMult = lineMult,
                widthInt = contentWidth.toInt().coerceAtLeast(120),
                s = s
            )
        }
        val bodyLayout = cachedText.brightLayout

        val pillH = 44f * s
        val pillGap = 28f * s
        val refGap = 36f * s
        val totalH = pillH + pillGap + bodyLayout.height + refGap + 30f * s
        val startY = topSafeY + ((contentAreaHeight - totalH) / 2f).coerceAtLeast(0f)
        var cursorY = startY

        drawCategorySealBadge(
            canvas = canvas,
            res = res,
            label = if (scene.totalParts > 1) "PARTE ${scene.partIndex} DE ${scene.totalParts}" else "LEITURA",
            leftMargin = leftMargin,
            canvasWidth = w,
            topY = cursorY,
            isEditorialLeft = isEditorialLeft,
            accentColor = colors.accentColor,
            cardSurfaceColor = colors.cardSurfaceColor,
            monoBold = fonts.monoBold,
            alpha = alpha,
            s = s
        )
        cursorY += pillH + pillGap

        val bodyX = if (isEditorialLeft) leftMargin else (w - bodyLayout.width) / 2f
        drawCachedTextBlock(
            canvas = canvas,
            res = res,
            cached = cachedText,
            x = bodyX,
            y = cursorY,
            widthLimit = contentWidth,
            lineRevealProgress = lineRevealProgress,
            wordAnimation = config.videoWordAnimation,
            spotlightProgress = spotlightProgress,
            alpha = alpha,
            accentColor = colors.accentColor,
            s = s
        )
        cursorY += bodyLayout.height + refGap

        val refPaint = res.sharedTextPaint.apply {
            typeface = fonts.monoBold
            textSize = 21f * s
            color = VerseImageGenerator.withAlpha(colors.secondaryTextColor, (200 * alpha).toInt())
            letterSpacing = 0.14f
            textAlign = if (isEditorialLeft) Paint.Align.LEFT else Paint.Align.CENTER
        }
        canvas.drawText(
            scene.referenceLabel,
            if (isEditorialLeft) leftMargin else w / 2f,
            cursorY + (1f - enterT) * 10f * s,
            refPaint
        )
    }

    private fun drawBaseVerseScene(
        canvas: Canvas,
        res: ExportRenderResources,
        scene: PassportScene.BaseVerseScene,
        sceneKey: String,
        config: VerseImageConfig,
        colors: StudioResolvedColors,
        fonts: StudioFontBundle,
        w: Float,
        topSafeY: Float,
        contentAreaHeight: Float,
        contentWidth: Float,
        leftMargin: Float,
        isEditorialLeft: Boolean,
        enterT: Float,
        lineRevealProgress: Float,
        spotlightProgress: Float,
        alpha: Float,
        s: Float
    ) {
        val alphaInt = (255 * alpha).toInt().coerceIn(0, 255)
        val rawVerse = scene.verseText.ifBlank { scene.referenceLabel }
        val wrappedVerse = "“$rawVerse”"

        val verseSize = (when {
            wrappedVerse.length <= 105 -> 44f
            wrappedVerse.length <= 190 -> 37f
            wrappedVerse.length <= 300 -> 31f
            else -> 27f
        }) * config.textScale.coerceIn(0.84f, 1.18f) * s

        val cardPaddingH = 34f * s
        val innerWidth = (contentWidth - cardPaddingH * 2f).toInt().coerceAtLeast(120)

        val cachedText = res.getOrBuildSceneText(sceneKey) {
            val wordsCount = VerseImageGenerator.tokenizeVerseWords(rawVerse).size
            buildCachedSceneText(
                rawText = wrappedVerse,
                leadingCharOffset = 1,
                wordIndices = if (scene.useWordMarkups) (0 until wordsCount).toList() else emptyList(),
                wordMarkups = if (scene.useWordMarkups) config.wordMarkups else emptyMap(),
                regularTypeface = fonts.regularTypeface,
                textSize = verseSize,
                primaryTextColor = colors.primaryTextColor,
                isDarkSurface = colors.isDark,
                usingCustomPhoto = false,
                textShadowStyle = config.textShadowStyle,
                alignment = if (isEditorialLeft) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER,
                lineMult = 1.24f,
                widthInt = innerWidth,
                s = s
            )
        }
        val verseLayout = cachedText.brightLayout

        val eyebrowH = 44f * s
        val cardPaddingV = 36f * s
        val cardH = verseLayout.height + cardPaddingV * 2f
        val gapAfterEyebrow = 28f * s
        val gapBeforeRef = 32f * s
        val refH = 36f * s

        val totalH = eyebrowH + gapAfterEyebrow + cardH + gapBeforeRef + refH
        val startY = topSafeY + ((contentAreaHeight - totalH) / 2f).coerceAtLeast(0f)
        var cursorY = startY

        val eyebrowLabel = if (config.contentMode == VerseImageContentMode.VERSE) {
            "TEXTO COMPLETO"
        } else {
            "VERSÍCULO-BASE"
        }
        drawCategorySealBadge(
            canvas = canvas,
            res = res,
            label = eyebrowLabel,
            leftMargin = leftMargin,
            canvasWidth = w,
            topY = cursorY,
            isEditorialLeft = isEditorialLeft,
            accentColor = colors.accentColor,
            cardSurfaceColor = colors.cardSurfaceColor,
            monoBold = fonts.monoBold,
            alpha = alpha,
            s = s
        )
        cursorY += eyebrowH + gapAfterEyebrow

        val cardLeft = if (isEditorialLeft) leftMargin else (w - contentWidth) / 2f
        val cardRect = RectF(cardLeft, cursorY, cardLeft + contentWidth, cursorY + cardH)
        val fillAlpha = (Color.alpha(colors.cardSurfaceColor) * alpha).toInt().coerceAtLeast((36 * alpha).toInt())
        res.sharedFillPaint.color = VerseImageGenerator.withAlpha(colors.cardSurfaceColor, fillAlpha)
        res.sharedStrokePaint.strokeWidth = 2f * s
        res.sharedStrokePaint.color = VerseImageGenerator.withAlpha(colors.accentColor, (150 * alpha).toInt())
        canvas.drawRoundRect(cardRect, 22f * s, 22f * s, res.sharedFillPaint)
        canvas.drawRoundRect(cardRect, 22f * s, 22f * s, res.sharedStrokePaint)

        val textX = if (isEditorialLeft) {
            cardRect.left + cardPaddingH
        } else {
            cardRect.left + (contentWidth - verseLayout.width) / 2f
        }
        drawCachedTextBlock(
            canvas = canvas,
            res = res,
            cached = cachedText,
            x = textX,
            y = cardRect.top + cardPaddingV,
            widthLimit = innerWidth.toFloat(),
            lineRevealProgress = lineRevealProgress,
            wordAnimation = config.videoWordAnimation,
            spotlightProgress = spotlightProgress,
            alpha = alpha,
            accentColor = colors.accentColor,
            s = s
        )

        cursorY += cardH + gapBeforeRef

        val refPaint = res.sharedTextPaint.apply {
            typeface = fonts.monoBold
            textSize = 24f * s
            color = VerseImageGenerator.withAlpha(colors.accentColor, alphaInt)
            letterSpacing = 0.14f
            textAlign = if (isEditorialLeft) Paint.Align.LEFT else Paint.Align.CENTER
        }
        val refX = if (isEditorialLeft) leftMargin else w / 2f
        canvas.drawText(scene.referenceLabel, refX, cursorY + 18f * s * enterT, refPaint)
    }

    private fun drawOriginalTermScene(
        canvas: Canvas,
        res: ExportRenderResources,
        scene: PassportScene.OriginalTermScene,
        sceneKey: String,
        config: VerseImageConfig,
        colors: StudioResolvedColors,
        fonts: StudioFontBundle,
        w: Float,
        h: Float,
        topSafeY: Float,
        contentAreaHeight: Float,
        contentWidth: Float,
        leftMargin: Float,
        isEditorialLeft: Boolean,
        enterT: Float,
        lineRevealProgress: Float,
        spotlightProgress: Float,
        alpha: Float,
        s: Float
    ) {
        val alphaInt = (255 * alpha).toInt().coerceIn(0, 255)
        val anchorX = if (isEditorialLeft) leftMargin else w / 2f
        val compact = config.aspectRatio == VerseImageAspectRatio.SQUARE_1_1

        // Marca d'água sutil do código Strong no fundo
        if (scene.strongCode.isNotBlank()) {
            val ghostPaint = res.sharedTextPaint.apply {
                typeface = fonts.monoBold
                textSize = (if (compact) 150f else 195f) * s
                letterSpacing = 0.04f
                color = VerseImageGenerator.withAlpha(colors.accentColor, (20 * alpha).toInt())
                textAlign = if (isEditorialLeft) Paint.Align.RIGHT else Paint.Align.CENTER
            }
            val gx = if (isEditorialLeft) w - 76f * s else w / 2f
            val gy = h * 0.42f + (1f - enterT) * 18f * s
            canvas.save()
            val gScale = 0.94f + 0.06f * enterT
            canvas.scale(gScale, gScale, gx, gy)
            canvas.drawText(scene.strongCode, gx, gy, ghostPaint)
            canvas.restore()
        }

        val meaningSize = (when {
            scene.meaningSummary.length <= 75 -> if (compact) 38f else 42f
            scene.meaningSummary.length <= 145 -> if (compact) 33f else 36f
            else -> if (compact) 28f else 31f
        }) * config.textScale.coerceIn(0.84f, 1.18f) * s

        val lineMult = when (config.lineSpacing) {
            VerseImageLineSpacing.COMPACT -> 1.14f
            VerseImageLineSpacing.COMFORTABLE -> 1.24f
            VerseImageLineSpacing.AIRY -> 1.34f
        }

        val cardPaddingH = 32f * s
        val innerWidth = (contentWidth - cardPaddingH * 2f).toInt().coerceAtLeast(120)
        val cachedMeaning = res.getOrBuildSceneText(sceneKey) {
            buildCachedSceneText(
                rawText = scene.meaningSummary.ifBlank { scene.termTitlePt },
                leadingCharOffset = 0,
                wordIndices = emptyList(),
                wordMarkups = emptyMap(),
                regularTypeface = fonts.regularTypeface,
                textSize = meaningSize,
                primaryTextColor = colors.primaryTextColor,
                isDarkSurface = colors.isDark,
                usingCustomPhoto = false,
                textShadowStyle = config.textShadowStyle,
                alignment = if (isEditorialLeft) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER,
                lineMult = lineMult,
                widthInt = innerWidth,
                s = s
            )
        }
        val meaningLayout = cachedMeaning.brightLayout

        val hasOriginal = scene.originalText.isNotBlank()
        val heroSize = (when {
            scene.originalText.length <= 8 -> if (compact) 76f else 90f
            scene.originalText.length <= 16 -> if (compact) 62f else 74f
            else -> if (compact) 48f else 56f
        }) * config.textScale.coerceIn(0.85f, 1.16f) * s

        val subLine = buildString {
            if (scene.transliteration.isNotBlank()) append(scene.transliteration)
            if (scene.termTitlePt.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(scene.termTitlePt)
            }
        }

        val sealH = 44f * s
        val sealGap = (if (compact) 18f else 26f) * s
        val heroBlockH = if (hasOriginal) heroSize * 1.18f else 0f
        val subLineH = if (subLine.isNotBlank()) 38f * s else 0f
        val ruleGap = (if (compact) 20f else 28f) * s
        val cardPaddingV = (if (compact) 24f else 32f) * s
        val cardH = meaningLayout.height + cardPaddingV * 2f
        val refGap = (if (compact) 22f else 30f) * s
        val refH = 30f * s

        val totalH = sealH + sealGap + heroBlockH + subLineH + ruleGap + cardH + refGap + refH
        val startY = topSafeY + ((contentAreaHeight - totalH) / 2f).coerceAtLeast(0f)
        var cursorY = startY

        val langLabel = if (scene.isHebrew) "HEBRAICO" else "GREGO"
        val badgeLabel = buildString {
            append(langLabel)
            if (scene.strongCode.isNotBlank()) append(" · ${scene.strongCode}")
            if (scene.total > 1) append(" (${scene.index}/${scene.total})")
        }
        drawCategorySealBadge(
            canvas = canvas,
            res = res,
            label = badgeLabel,
            leftMargin = leftMargin,
            canvasWidth = w,
            topY = cursorY,
            isEditorialLeft = isEditorialLeft,
            accentColor = colors.accentColor,
            cardSurfaceColor = colors.cardSurfaceColor,
            monoBold = fonts.monoBold,
            alpha = alpha,
            s = s
        )
        cursorY += sealH + sealGap

        if (hasOriginal) {
            val origPaint = res.sharedTextPaint.apply {
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textSize = heroSize * (0.90f + 0.10f * enterT)
                letterSpacing = 0f
                color = VerseImageGenerator.withAlpha(colors.primaryTextColor, alphaInt)
                textAlign = if (isEditorialLeft) Paint.Align.LEFT else Paint.Align.CENTER
                VerseImageGenerator.applyTextShadow(
                    paint = this,
                    shadowStyle = config.textShadowStyle,
                    isDarkSurface = colors.isDark,
                    usingCustomPhoto = colors.usingCustomPhoto,
                    s = s,
                    strengthFactor = 1.0f
                )
            }
            val fm = origPaint.fontMetrics
            val baseline = cursorY + heroBlockH * 0.54f - (fm.ascent + fm.descent) / 2f
            canvas.drawText(scene.originalText, anchorX, baseline, origPaint)
            origPaint.clearShadowLayer()
            cursorY += heroBlockH
        }

        if (subLine.isNotBlank()) {
            val subPaint = res.sharedTextPaint.apply {
                typeface = fonts.sansBold
                textSize = (if (compact) 24f else 27f) * s
                letterSpacing = 0.02f
                color = VerseImageGenerator.withAlpha(colors.accentColor, alphaInt)
                textAlign = if (isEditorialLeft) Paint.Align.LEFT else Paint.Align.CENTER
            }
            canvas.drawText(subLine.take(54), anchorX, cursorY + 24f * s, subPaint)
            cursorY += subLineH
        }

        val ruleW = 112f * s * enterT
        res.sharedStrokePaint.strokeWidth = 3f * s
        res.sharedStrokePaint.strokeCap = Paint.Cap.ROUND
        res.sharedStrokePaint.color = VerseImageGenerator.withAlpha(colors.accentColor, (195 * alpha).toInt())
        val ruleY = cursorY + ruleGap * 0.35f
        if (isEditorialLeft) {
            canvas.drawLine(leftMargin, ruleY, leftMargin + ruleW, ruleY, res.sharedStrokePaint)
        } else {
            canvas.drawLine(w / 2f - ruleW / 2f, ruleY, w / 2f + ruleW / 2f, ruleY, res.sharedStrokePaint)
        }
        cursorY += ruleGap

        val cardLeft = if (isEditorialLeft) leftMargin else (w - contentWidth) / 2f
        val cardRect = RectF(cardLeft, cursorY, cardLeft + contentWidth, cursorY + cardH)
        val fillAlpha = (Color.alpha(colors.cardSurfaceColor) * alpha).toInt().coerceAtLeast((36 * alpha).toInt())
        res.sharedFillPaint.color = VerseImageGenerator.withAlpha(colors.cardSurfaceColor, fillAlpha)
        res.sharedStrokePaint.strokeWidth = 2f * s
        res.sharedStrokePaint.color = VerseImageGenerator.withAlpha(colors.accentColor, (150 * alpha).toInt())
        canvas.drawRoundRect(cardRect, 22f * s, 22f * s, res.sharedFillPaint)
        canvas.drawRoundRect(cardRect, 22f * s, 22f * s, res.sharedStrokePaint)

        val meaningX = if (isEditorialLeft) {
            cardRect.left + cardPaddingH
        } else {
            cardRect.left + (contentWidth - meaningLayout.width) / 2f
        }
        drawCachedTextBlock(
            canvas = canvas,
            res = res,
            cached = cachedMeaning,
            x = meaningX,
            y = cardRect.top + cardPaddingV,
            widthLimit = innerWidth.toFloat(),
            lineRevealProgress = lineRevealProgress,
            wordAnimation = config.videoWordAnimation,
            spotlightProgress = spotlightProgress,
            alpha = alpha,
            accentColor = colors.accentColor,
            s = s
        )
        cursorY += cardH + refGap

        val refPaint = res.sharedTextPaint.apply {
            typeface = fonts.monoBold
            textSize = 21f * s
            color = VerseImageGenerator.withAlpha(colors.secondaryTextColor, (200 * alpha).toInt())
            letterSpacing = 0.14f
            textAlign = if (isEditorialLeft) Paint.Align.LEFT else Paint.Align.CENTER
        }
        canvas.drawText(scene.referenceLabel, anchorX, cursorY + 12f * s, refPaint)
    }

    private fun drawApplicationScene(
        canvas: Canvas,
        res: ExportRenderResources,
        scene: PassportScene.ApplicationScene,
        sceneKey: String,
        config: VerseImageConfig,
        colors: StudioResolvedColors,
        fonts: StudioFontBundle,
        w: Float,
        topSafeY: Float,
        contentAreaHeight: Float,
        contentWidth: Float,
        leftMargin: Float,
        isEditorialLeft: Boolean,
        enterT: Float,
        lineRevealProgress: Float,
        spotlightProgress: Float,
        alpha: Float,
        s: Float
    ) {
        val alphaInt = (255 * alpha).toInt().coerceIn(0, 255)
        val anchorX = if (isEditorialLeft) leftMargin else w / 2f
        val compact = config.aspectRatio == VerseImageAspectRatio.SQUARE_1_1

        val bodySize = (when {
            scene.text.length <= 85 -> if (compact) 40f else 46f
            scene.text.length <= 160 -> if (compact) 35f else 39f
            else -> if (compact) 29f else 33f
        }) * config.textScale.coerceIn(0.84f, 1.18f) * s

        val lineMult = when (config.lineSpacing) {
            VerseImageLineSpacing.COMPACT -> 1.15f
            VerseImageLineSpacing.COMFORTABLE -> 1.25f
            VerseImageLineSpacing.AIRY -> 1.36f
        }

        val cardPaddingH = 34f * s
        val innerWidth = (contentWidth - cardPaddingH * 2f).toInt().coerceAtLeast(120)
        val cachedText = res.getOrBuildSceneText(sceneKey) {
            buildCachedSceneText(
                rawText = scene.text,
                leadingCharOffset = 0,
                wordIndices = emptyList(),
                wordMarkups = emptyMap(),
                regularTypeface = fonts.regularTypeface,
                textSize = bodySize,
                primaryTextColor = colors.primaryTextColor,
                isDarkSurface = colors.isDark,
                usingCustomPhoto = false,
                textShadowStyle = config.textShadowStyle,
                alignment = if (isEditorialLeft) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER,
                lineMult = lineMult,
                widthInt = innerWidth,
                s = s
            )
        }
        val bodyLayout = cachedText.brightLayout

        val sealH = 44f * s
        val sealGap = 28f * s
        val cardPaddingV = 36f * s
        val cardH = bodyLayout.height + cardPaddingV * 2f
        val refGap = 32f * s
        val refH = 34f * s

        val totalH = sealH + sealGap + cardH + refGap + refH
        val startY = topSafeY + ((contentAreaHeight - totalH) / 2f).coerceAtLeast(0f)
        var cursorY = startY

        drawCategorySealBadge(
            canvas = canvas,
            res = res,
            label = "APLICAÇÃO PRÁTICA",
            leftMargin = leftMargin,
            canvasWidth = w,
            topY = cursorY,
            isEditorialLeft = isEditorialLeft,
            accentColor = colors.accentColor,
            cardSurfaceColor = colors.cardSurfaceColor,
            monoBold = fonts.monoBold,
            alpha = alpha,
            s = s
        )
        cursorY += sealH + sealGap

        val cardLeft = if (isEditorialLeft) leftMargin else (w - contentWidth) / 2f
        val cardRect = RectF(cardLeft, cursorY, cardLeft + contentWidth, cursorY + cardH)
        val fillAlpha = (Color.alpha(colors.cardSurfaceColor) * alpha).toInt().coerceAtLeast((40 * alpha).toInt())
        res.sharedFillPaint.color = VerseImageGenerator.withAlpha(colors.cardSurfaceColor, fillAlpha)
        res.sharedStrokePaint.strokeWidth = 2.2f * s
        res.sharedStrokePaint.color = VerseImageGenerator.withAlpha(colors.accentColor, (175 * alpha).toInt())
        canvas.drawRoundRect(cardRect, 24f * s, 24f * s, res.sharedFillPaint)
        canvas.drawRoundRect(cardRect, 24f * s, 24f * s, res.sharedStrokePaint)

        // Filete de destaque superior dentro do cartão de aplicação
        val topAccentW = 84f * s * enterT
        res.sharedFillPaint.color = VerseImageGenerator.withAlpha(colors.accentColor, (215 * alpha).toInt())
        val accentStartX = if (isEditorialLeft) cardRect.left + cardPaddingH else cardRect.centerX() - topAccentW / 2f
        res.sharedRect.set(
            accentStartX,
            cardRect.top + 14f * s,
            accentStartX + topAccentW,
            cardRect.top + 18f * s
        )
        canvas.drawRoundRect(res.sharedRect, 2f * s, 2f * s, res.sharedFillPaint)

        val textX = if (isEditorialLeft) {
            cardRect.left + cardPaddingH
        } else {
            cardRect.left + (contentWidth - bodyLayout.width) / 2f
        }
        drawCachedTextBlock(
            canvas = canvas,
            res = res,
            cached = cachedText,
            x = textX,
            y = cardRect.top + cardPaddingV + 4f * s,
            widthLimit = innerWidth.toFloat(),
            lineRevealProgress = lineRevealProgress,
            wordAnimation = config.videoWordAnimation,
            spotlightProgress = spotlightProgress,
            alpha = alpha,
            accentColor = colors.accentColor,
            s = s
        )
        cursorY += cardH + refGap

        val refPaint = res.sharedTextPaint.apply {
            typeface = fonts.monoBold
            textSize = 23f * s
            color = VerseImageGenerator.withAlpha(colors.accentColor, alphaInt)
            letterSpacing = 0.14f
            textAlign = if (isEditorialLeft) Paint.Align.LEFT else Paint.Align.CENTER
        }
        canvas.drawText(scene.referenceLabel, anchorX, cursorY + 16f * s * enterT, refPaint)
    }

    private fun buildStyledWordSpannable(
        text: String,
        wordIndices: List<Int>,
        wordMarkups: Map<Int, WordMarkup>,
        leadingCharOffset: Int = 0,
        dimAlphaFactor: Float = 1.0f
    ): CharSequence {
        if (wordMarkups.isEmpty() || wordIndices.isEmpty()) return text
        val coreText = if (leadingCharOffset > 0 && text.length > leadingCharOffset * 2) {
            text.substring(leadingCharOffset, text.length - leadingCharOffset)
        } else {
            text
        }
        val tokens = coreText.split(Regex("[ \\t]+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return text

        val builder = SpannableStringBuilder()
        if (leadingCharOffset > 0) {
            builder.append(text.substring(0, leadingCharOffset))
        }
        tokens.forEachIndexed { idx, token ->
            if (idx > 0) builder.append(' ')
            val start = builder.length
            builder.append(token)
            val end = builder.length
            val globalIdx = wordIndices.getOrNull(idx)
            val markup = globalIdx?.let { wordMarkups[it] }
            if (markup != null) {
                if (markup.isBold) {
                    builder.setSpan(StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                if (markup.sizeScale != WordSizeScale.NORMAL) {
                    builder.setSpan(
                        RelativeSizeSpan(markup.sizeScale.multiplier.coerceAtMost(1.32f)),
                        start,
                        end,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
                if (markup.style != WordMarkupStyle.NONE) {
                    val baseColor = markup.color.colorInt
                    val tinted = VerseImageGenerator.withAlpha(
                        baseColor,
                        (Color.alpha(baseColor) * dimAlphaFactor).toInt().coerceIn(0, 255)
                    )
                    builder.setSpan(
                        ForegroundColorSpan(tinted),
                        start,
                        end,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
        }
        if (leadingCharOffset > 0 && text.length > leadingCharOffset) {
            builder.append(text.substring(text.length - leadingCharOffset))
        }
        return builder
    }

    suspend fun exportMp4File(
        context: Context,
        config: VerseImageConfig,
        outFile: File,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            outFile.parentFile?.mkdirs()
            val quality = config.videoQuality
            val fps = quality.fps
            val bitrateBps = quality.bitrateBps
            val (width, height) = videoDimensions(config.aspectRatio, quality)
            val scale = width.toFloat() / 1080f
            val timeline = buildTimeline(config)
            val totalFrames = max(fps, ((timeline.totalDurationMs * fps) / 1000L).toInt())

            val resources = buildRenderResources(context, config, width, height, scale)
            onProgress(0.03f)

            var encoder: MediaCodec? = null
            var muxer: MediaMuxer? = null
            var inputSurface: android.view.Surface? = null
            var muxerStarted = false
            var videoTrackIndex = -1
            var muxedFrameCount = 0L

            try {
                val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                    setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                    setInteger(MediaFormat.KEY_BIT_RATE, bitrateBps)
                    setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                    setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                }

                encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
                encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                inputSurface = encoder.createInputSurface()
                encoder.start()

                muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                val bufferInfo = MediaCodec.BufferInfo()

                fun drainEncoder(endOfStream: Boolean) {
                    val activeEncoder = encoder ?: return
                    val activeMuxer = muxer ?: return
                    if (endOfStream) {
                        activeEncoder.signalEndOfInputStream()
                    }
                    val timeoutUs = if (endOfStream) 10_000L else 0L
                    var eosIterations = 0
                    while (true) {
                        val outputIndex = activeEncoder.dequeueOutputBuffer(bufferInfo, timeoutUs)
                        when {
                            outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                                if (!endOfStream) break
                                eosIterations++
                                if (eosIterations > 180) break
                            }
                            outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                if (!muxerStarted) {
                                    videoTrackIndex = activeMuxer.addTrack(activeEncoder.outputFormat)
                                    activeMuxer.start()
                                    muxerStarted = true
                                }
                            }
                            outputIndex >= 0 -> {
                                val encodedData = activeEncoder.getOutputBuffer(outputIndex)
                                if (encodedData != null) {
                                    val isCodecConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                                    if (!isCodecConfig && bufferInfo.size > 0 && muxerStarted && videoTrackIndex >= 0) {
                                        encodedData.position(bufferInfo.offset)
                                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                        val ptsUs = (muxedFrameCount * 1_000_000L) / fps
                                        bufferInfo.presentationTimeUs = ptsUs
                                        activeMuxer.writeSampleData(videoTrackIndex, encodedData, bufferInfo)
                                        muxedFrameCount++
                                    }
                                }
                                activeEncoder.releaseOutputBuffer(outputIndex, false)
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                    break
                                }
                            }
                        }
                    }
                }

                for (frameIdx in 0 until totalFrames) {
                    val elapsedMs = (frameIdx.toLong() * 1000L) / fps
                    val canvas = inputSurface.lockCanvas(null)
                    try {
                        renderAnimatedFrame(canvas, resources, config, timeline, elapsedMs)
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                    drainEncoder(endOfStream = false)
                    onProgress((0.04f + 0.92f * ((frameIdx + 1).toFloat() / totalFrames.toFloat())).coerceIn(0.04f, 0.96f))
                }

                drainEncoder(endOfStream = true)
                onProgress(1f)
                outFile
            } finally {
                resources.recycle()
                runCatching { inputSurface?.release() }
                runCatching { encoder?.stop() }
                runCatching { encoder?.release() }
                runCatching {
                    if (muxerStarted) {
                        muxer?.stop()
                    }
                }
                runCatching { muxer?.release() }
            }
        }
    }

    suspend fun saveVideoToGallery(
        context: Context,
        config: VerseImageConfig,
        onProgress: (Float) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val tempFile = File(exportDir, "tmp_emet_video_${System.currentTimeMillis()}.mp4")
            var insertedUri: Uri? = null
            try {
                exportMp4File(context, config, tempFile, onProgress).getOrThrow()

                val prefix = when (config.contentMode) {
                    VerseImageContentMode.VERSE -> "emet_verso"
                    VerseImageContentMode.THEOLOGICAL_SYNTHESIS -> "emet_sintese"
                    VerseImageContentMode.MINI_OUTLINE -> "emet_passaporte"
                }
                val fileName = "${prefix}_${config.aspectRatio.fileTag}_${System.currentTimeMillis()}.mp4"
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Emet")
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                }
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Não foi possível criar arquivo de vídeo na galeria.")
                insertedUri = uri

                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(tempFile).use { input ->
                        input.copyTo(out)
                    }
                    out.flush()
                } ?: error("Falha ao abrir fluxo de saída para o vídeo.")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                insertedUri = null
                "Vídeo MP4 (${config.videoQuality.shortBadge} · ${config.aspectRatio.badge}) salvo na Galeria!"
            } catch (err: Throwable) {
                insertedUri?.let { orphan ->
                    runCatching { context.contentResolver.delete(orphan, null, null) }
                }
                throw err
            } finally {
                runCatching { tempFile.delete() }
            }
        }
    }

    suspend fun saveVideoToUri(
        context: Context,
        uri: Uri,
        config: VerseImageConfig,
        onProgress: (Float) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val tempFile = File(exportDir, "tmp_emet_video_saf_${System.currentTimeMillis()}.mp4")
            try {
                exportMp4File(context, config, tempFile, onProgress).getOrThrow()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(tempFile).use { input ->
                        input.copyTo(out)
                    }
                    out.flush()
                } ?: error("Não foi possível gravar o vídeo no arquivo escolhido.")
                "Vídeo MP4 (${config.videoQuality.shortBadge} · ${config.aspectRatio.badge}) salvo com sucesso!"
            } finally {
                runCatching { tempFile.delete() }
            }
        }
    }

    suspend fun shareVideo(
        context: Context,
        config: VerseImageConfig,
        onProgress: (Float) -> Unit = {}
    ): Result<Unit> = runCatching {
        val uri = withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            exportDir.listFiles()?.filter {
                (it.name.startsWith("emet_passaporte_") ||
                    it.name.startsWith("emet_verso_") ||
                    it.name.startsWith("emet_sintese_")) &&
                    it.name.endsWith(".mp4")
            }?.forEach { runCatching { it.delete() } }

            val prefix = when (config.contentMode) {
                VerseImageContentMode.VERSE -> "emet_verso"
                VerseImageContentMode.THEOLOGICAL_SYNTHESIS -> "emet_sintese"
                VerseImageContentMode.MINI_OUTLINE -> "emet_passaporte"
            }
            val outFile = File(exportDir, "${prefix}_${config.aspectRatio.fileTag}_${System.currentTimeMillis()}.mp4")
            exportMp4File(context, config, outFile, onProgress).getOrThrow()
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
        }

        val shareBodyText = when (config.contentMode) {
            VerseImageContentMode.VERSE ->
                "“${config.verseText}” — ${config.referenceText} (${config.translationCode})"
            VerseImageContentMode.THEOLOGICAL_SYNTHESIS -> buildString {
                val p = config.synthesisPayload
                if (p != null && p.title.isNotBlank()) appendLine("Síntese Teológica: ${p.title}")
                append("Base: ${config.referenceText} (${config.translationCode})")
            }
            VerseImageContentMode.MINI_OUTLINE -> buildString {
                if (config.miniOutlineTitle.isNotBlank()) appendLine(config.miniOutlineTitle.trim())
                if (config.miniOutlineBody.isNotBlank()) appendLine(config.miniOutlineBody.trim())
                append("Base: ${config.referenceText} (${config.translationCode})")
            }
        }
        val chooserTitle = when (config.contentMode) {
            VerseImageContentMode.VERSE -> "Compartilhar vídeo do versículo (${config.aspectRatio.badge})"
            VerseImageContentMode.THEOLOGICAL_SYNTHESIS -> "Compartilhar vídeo da Síntese Teológica (${config.aspectRatio.badge})"
            VerseImageContentMode.MINI_OUTLINE -> "Compartilhar vídeo do Mini Esboço (${config.aspectRatio.badge})"
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareBodyText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

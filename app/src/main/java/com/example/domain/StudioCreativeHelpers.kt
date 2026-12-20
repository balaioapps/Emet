package com.example.domain

import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import kotlin.math.abs

enum class VerseImageTextShadowStyle(val label: String) {
    NONE("Limpo"),
    SOFT("Suave"),
    STRONG("Forte");

    companion object {
        fun fromName(name: String?): VerseImageTextShadowStyle =
            entries.firstOrNull { it.name == name } ?: NONE
    }
}

data class SavedStudioStyle(
    val id: String,
    val name: String,
    val themeName: String,
    val textureStyleName: String,
    val frameStyleName: String,
    val fontStyleName: String,
    val lineSpacingName: String,
    val textAlignmentName: String,
    val textScale: Float,
    val textShadowStyleName: String,
    val verticalPositionName: String,
    val quoteStyleName: String,
    val referenceStyleName: String,
    val showTranslationCode: Boolean,
    val ornamentStyleName: String,
    val defaultFooter: String,
    val videoPaceName: String,
    val videoTransitionName: String,
    val videoQualityName: String,
    val videoKenBurnsEnabled: Boolean,
    val videoWordSpotlightEnabled: Boolean,
    val videoWordAnimationName: String = if (videoWordSpotlightEnabled) {
        VideoWordAnimationStyle.SPOTLIGHT.name
    } else {
        VideoWordAnimationStyle.NONE.name
    }
) {
    companion object {
        fun encodeList(styles: List<SavedStudioStyle>): String {
            val arr = JSONArray()
            styles.take(24).forEach { style ->
                arr.put(
                    JSONObject().apply {
                        put("id", style.id)
                        put("name", style.name)
                        put("themeName", style.themeName)
                        put("textureStyleName", style.textureStyleName)
                        put("frameStyleName", style.frameStyleName)
                        put("fontStyleName", style.fontStyleName)
                        put("lineSpacingName", style.lineSpacingName)
                        put("textAlignmentName", style.textAlignmentName)
                        put("textScale", style.textScale.toDouble())
                        put("textShadowStyleName", style.textShadowStyleName)
                        put("verticalPositionName", style.verticalPositionName)
                        put("quoteStyleName", style.quoteStyleName)
                        put("referenceStyleName", style.referenceStyleName)
                        put("showTranslationCode", style.showTranslationCode)
                        put("ornamentStyleName", style.ornamentStyleName)
                        put("defaultFooter", style.defaultFooter)
                        put("videoPaceName", style.videoPaceName)
                        put("videoTransitionName", style.videoTransitionName)
                        put("videoQualityName", style.videoQualityName)
                        put("videoKenBurnsEnabled", style.videoKenBurnsEnabled)
                        put("videoWordSpotlightEnabled", style.videoWordSpotlightEnabled)
                        put("videoWordAnimationName", style.videoWordAnimationName)
                    }
                )
            }
            return arr.toString()
        }

        fun decodeList(rawJson: String?): List<SavedStudioStyle> {
            if (rawJson.isNullOrBlank()) return emptyList()
            val arr = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptyList()
            val result = mutableListOf<SavedStudioStyle>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val name = obj.optString("name").trim()
                if (id.isEmpty() || name.isEmpty()) continue
                val legacySpotlight = obj.optBoolean("videoWordSpotlightEnabled", true)
                val defaultAnimName = if (legacySpotlight) {
                    VideoWordAnimationStyle.SPOTLIGHT.name
                } else {
                    VideoWordAnimationStyle.NONE.name
                }
                val resolvedAnimName = obj.optString("videoWordAnimationName", defaultAnimName)
                    .ifBlank { defaultAnimName }
                result.add(
                    SavedStudioStyle(
                        id = id,
                        name = name.take(28),
                        themeName = obj.optString("themeName", VerseImageBackgroundTheme.DARK_SCHOLAR.name),
                        textureStyleName = obj.optString("textureStyleName", VerseImageTextureStyle.VIGNETTE.name),
                        frameStyleName = obj.optString("frameStyleName", VerseImageFrameStyle.THIN.name),
                        fontStyleName = obj.optString("fontStyleName", VerseImageFontStyle.EDITORIAL_SERIF.name),
                        lineSpacingName = obj.optString("lineSpacingName", VerseImageLineSpacing.COMFORTABLE.name),
                        textAlignmentName = obj.optString("textAlignmentName", VerseImageTextAlignment.CENTER.name),
                        textScale = obj.optDouble("textScale", 1.0).toFloat().coerceIn(0.80f, 1.25f),
                        textShadowStyleName = obj.optString("textShadowStyleName", VerseImageTextShadowStyle.NONE.name),
                        verticalPositionName = obj.optString("verticalPositionName", VerseImageVerticalPosition.CENTER.name),
                        quoteStyleName = obj.optString("quoteStyleName", VerseImageQuoteStyle.CLASSIC.name),
                        referenceStyleName = obj.optString("referenceStyleName", VerseImageReferenceStyle.CLASSIC_RULE.name),
                        showTranslationCode = obj.optBoolean("showTranslationCode", true),
                        ornamentStyleName = obj.optString("ornamentStyleName", VerseImageOrnamentStyle.NONE.name),
                        defaultFooter = obj.optString("defaultFooter", "").take(65),
                        videoPaceName = obj.optString("videoPaceName", VideoPaceMode.BALANCED.name),
                        videoTransitionName = obj.optString("videoTransitionName", VideoTransitionStyle.EDITORIAL_SLIDE.name),
                        videoQualityName = obj.optString("videoQualityName", VideoQualityTier.HD_720.name),
                        videoKenBurnsEnabled = obj.optBoolean("videoKenBurnsEnabled", true),
                        videoWordSpotlightEnabled = legacySpotlight,
                        videoWordAnimationName = resolvedAnimName
                    )
                )
            }
            return result
        }
    }
}

enum class MiniOutlineTemplate(
    val shortLabel: String,
    val title: String,
    val body: String,
    val suggestedSeal: MiniOutlineCategorySeal
) {
    THREE_POINTS(
        shortLabel = "3 Pontos",
        title = "Três Verdades do Texto",
        body = "• Deus revela Seu propósito nesta palavra\n• Cristo é o centro vivo da promessa\n• Caminhemos hoje em fé e obediência",
        suggestedSeal = MiniOutlineCategorySeal.PREGACAO
    ),
    OBSERVE_APPLY(
        shortLabel = "Obs · Aplicação",
        title = "Do Texto à Vida Diária",
        body = "• O que a Escritura declara com clareza\n• O que revela sobre o caráter de Deus\n• Um passo fiel para praticar hoje",
        suggestedSeal = MiniOutlineCategorySeal.ESTUDO
    ),
    PROMISE_RESPONSE(
        shortLabel = "Promessa",
        title = "Promessa e Resposta",
        body = "• A promessa segura que o Senhor sustenta\n• A postura humilde que Ele espera de nós\n• Descansar na fidelidade divina hoje",
        suggestedSeal = MiniOutlineCategorySeal.DEVOCIONAL
    ),
    PRAYER_MEDITATION(
        shortLabel = "Meditação",
        title = "Meditação e Oração",
        body = "• Diante das lutas, Deus permanece soberano\n• Sua graça renova nossas forças\n• Senhor, alinha meu coração à Tua Palavra",
        suggestedSeal = MiniOutlineCategorySeal.REFLEXAO
    )
}

object StudioSmartHighlighter {

    private val portugueseStopwords = setOf(
        "a", "o", "as", "os", "um", "uma", "uns", "umas",
        "de", "do", "da", "dos", "das", "em", "no", "na", "nos", "nas",
        "por", "pelo", "pela", "pelos", "pelas", "para", "pra", "com", "sem",
        "sob", "sobre", "entre", "ate", "desde", "apos", "perante",
        "e", "ou", "mas", "porem", "contudo", "todavia", "pois", "porque",
        "que", "quem", "qual", "quais", "cujo", "cuja", "quando", "onde", "como",
        "se", "nao", "nem", "sim", "ja", "ainda", "tambem", "assim", "entao",
        "ao", "aos", "a", "as", "lhe", "lhes", "me", "te", "nos", "vos",
        "eu", "tu", "ele", "ela", "eles", "elas", "voce", "voces",
        "meu", "minha", "meus", "minhas", "teu", "tua", "teus", "tuas",
        "seu", "sua", "seus", "suas", "nosso", "nossa", "nossos", "nossas",
        "este", "esta", "estes", "estas", "esse", "essa", "esses", "essas",
        "aquele", "aquela", "aqueles", "aquelas", "isto", "isso", "aquilo",
        "tudo", "todo", "toda", "todos", "todas", "muito", "muita", "muitos",
        "pouco", "mais", "menos", "bem", "mal", "cada", "outro", "outra",
        "ser", "sou", "es", "e", "somos", "sao", "era", "eram", "foi", "foram",
        "seja", "sejam", "esta", "estao", "estava", "estavam", "tem", "tem", "tinha",
        "ha", "havia", "houve", "disse", "diz", "dizer", "fazer", "fez", "faz",
        "vai", "vao", "veio", "vir", "pode", "podem", "deve", "devem"
    )

    private val theologicalPriorityWords = setOf(
        "deus", "senhor", "jesus", "cristo", "espirito", "santo", "santa",
        "pai", "filho", "amor", "graca", "fe", "esperanca", "verdade",
        "vida", "luz", "paz", "salvacao", "palavra", "escritura", "promessa",
        "coracao", "justica", "misericordia", "gloria", "eterno", "eterna",
        "caminho", "forca", "oracao", "alianca", "perdao", "reino", "fiel",
        "fidelidade", "sabedoria", "alegria", "consolo", "redencao", "cruz",
        "ressurreicao", "bondade", "santidade", "proposito", "obediencia",
        "confianca", "libertacao", "refugio", "rocha", "pastor", "amigo"
    )

    private val superscriptRegex = Regex("[⁰¹²³⁴⁵⁶⁷⁸⁹]+")

    private fun normalizeToken(raw: String): String {
        val noSup = raw.replace(superscriptRegex, "")
        val trimmed = noSup.trim { ch ->
            !ch.isLetterOrDigit()
        }
        val decomposed = Normalizer.normalize(trimmed.lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    fun suggestHighlightIndices(words: List<String>): Set<Int> {
        if (words.isEmpty()) return emptySet()
        val targetCount = when {
            words.size <= 4 -> 1
            words.size <= 10 -> 2
            words.size <= 22 -> 3
            words.size <= 38 -> 4
            else -> 5
        }

        data class ScoredWord(val index: Int, val score: Int)

        val candidates = words.mapIndexedNotNull { idx, raw ->
            val norm = normalizeToken(raw)
            if (norm.length <= 2 || norm in portugueseStopwords) return@mapIndexedNotNull null
            if (norm.all { it.isDigit() }) return@mapIndexedNotNull null

            var score = norm.length * 3
            if (norm in theologicalPriorityWords) score += 28
            if (raw.firstOrNull()?.isUpperCase() == true && idx > 0) score += 10
            if (raw.endsWith('!') || raw.endsWith('?') || raw.endsWith('.') || raw.endsWith(';')) score += 4
            ScoredWord(idx, score)
        }.sortedByDescending { it.score }

        if (candidates.isEmpty()) {
            val fallbackIdx = words.indices.maxByOrNull { normalizeToken(words[it]).length } ?: 0
            return setOf(fallbackIdx)
        }

        val chosen = mutableListOf<Int>()
        for (cand in candidates) {
            if (chosen.size >= targetCount) break
            if (chosen.none { abs(it - cand.index) <= 1 }) {
                chosen.add(cand.index)
            }
        }
        if (chosen.size < targetCount) {
            for (cand in candidates) {
                if (chosen.size >= targetCount) break
                if (cand.index !in chosen) {
                    chosen.add(cand.index)
                }
            }
        }
        return chosen.sorted().toSet()
    }
}

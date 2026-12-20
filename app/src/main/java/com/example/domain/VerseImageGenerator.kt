package com.example.domain

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.BibleVerse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

enum class VerseImageContentMode(val label: String) {
    VERSE("Versículo"),
    MINI_OUTLINE("Mini Esboço"),
    THEOLOGICAL_SYNTHESIS("Síntese")
}

enum class VerseImageOutputFormat(val label: String) {
    PNG("Imagem PNG"),
    VIDEO_MP4("Vídeo MP4")
}

enum class MiniOutlineCategorySeal(
    val label: String,
    val badgeText: String
) {
    NONE("Sem selo", ""),
    PASSAPORTE("Passaporte", "PASSAPORTE · MINI ESBOÇO"),
    DEVOCIONAL("Devocional", "DEVOCIONAL"),
    ESTUDO("Estudo", "ESTUDO BÍBLICO"),
    PREGACAO("Pregação", "ESBOÇO DE PREGAÇÃO"),
    EXEGESE("Exegese", "EXEGESE"),
    REFLEXAO("Reflexão", "REFLEXÃO"),
    PALAVRA("Palavra", "PALAVRA DO DIA");

    companion object {
        fun fromName(name: String?): MiniOutlineCategorySeal =
            entries.firstOrNull { it.name == name } ?: DEVOCIONAL
    }
}

enum class VideoPaceMode(
    val label: String,
    val durationMultiplier: Float,
    val transitionSpeedMultiplier: Float
) {
    FAST("Rápido", 0.72f, 1.35f),
    BALANCED("Equilibrado", 1.0f, 1.0f),
    CONTEMPLATIVE("Contemplativo", 1.42f, 0.78f);

    companion object {
        fun fromName(name: String?): VideoPaceMode =
            entries.firstOrNull { it.name == name } ?: BALANCED
    }
}

enum class VideoTransitionStyle(val label: String) {
    EDITORIAL_SLIDE("Deslize Editorial"),
    PASSPORT_ZOOM("Zoom Passaporte"),
    LINE_REVEAL("Revelação Progressiva");

    companion object {
        fun fromName(name: String?): VideoTransitionStyle =
            entries.firstOrNull { it.name == name } ?: EDITORIAL_SLIDE
    }
}

enum class VideoQualityTier(
    val label: String,
    val shortBadge: String,
    val fps: Int,
    val bitrateBps: Int
) {
    HD_720("HD 720p · 24 fps", "720p", 24, 4_500_000),
    FHD_1080("Full HD 1080p · 30 fps", "1080p", 30, 8_200_000);

    companion object {
        fun fromName(name: String?): VideoQualityTier =
            entries.firstOrNull { it.name == name } ?: HD_720
    }
}

enum class VideoWordAnimationStyle(val label: String) {
    NONE("Sem animação"),
    SPOTLIGHT("Holofote"),
    TYPEWRITER_CHARS("Máquina (Letras)"),
    TYPEWRITER_WORDS("Máquina (Palavras)"),
    WORD_FADE("Fade Suave"),
    WORD_PULSE("Pulso & Traço"),
    COLOR_MARKER("Marcador Vivo");

    companion object {
        fun fromName(name: String?, fallbackEnabled: Boolean = true): VideoWordAnimationStyle {
            val matched = entries.firstOrNull { it.name == name }
            if (matched != null) return matched
            return if (fallbackEnabled) SPOTLIGHT else NONE
        }
    }
}

enum class WordMarkupStyle(val label: String) {
    NONE("Só Tamanho"),
    TEXT_COLOR("Cor"),
    CIRCLE("Circular"),
    UNDERLINE("Sublinhar"),
    HIGHLIGHT("Grifar"),
    SOFT_PILL("Pílula"),
    DOUBLE_UNDERLINE("Duplo Traço")
}

enum class WordSizeScale(
    val label: String,
    val multiplier: Float
) {
    NORMAL("Normal", 1.0f),
    LARGE("Maior", 1.32f),
    XLARGE("Destaque", 1.62f)
}

enum class WordMarkupColor(
    val label: String,
    val colorInt: Int
) {
    GOLD("Ouro", 0xFFE5B842.toInt()),
    CRIMSON("Carmim", 0xFFE5484D.toInt()),
    COBALT("Azul", 0xFF3B82F6.toInt()),
    EMERALD("Verde", 0xFF10B981.toInt()),
    AMBER("Âmbar", 0xFFF59E0B.toInt()),
    VIOLET("Violeta", 0xFFA855F7.toInt()),
    CORAL_ROSE("Coral Rosé", 0xFFF43F5E.toInt()),
    TEAL("Turquesa", 0xFF14B8A6.toInt()),
    CHAMPAGNE("Champanhe", 0xFFE6D5B8.toInt()),
    OLIVE("Oliva", 0xFF84CC16.toInt()),
    INK_DARK("Escuro", 0xFF1E1B18.toInt()),
    PURE_WHITE("Branco", 0xFFFFFFFF.toInt())
}

data class WordMarkup(
    val style: WordMarkupStyle = WordMarkupStyle.CIRCLE,
    val color: WordMarkupColor = WordMarkupColor.GOLD,
    val sizeScale: WordSizeScale = WordSizeScale.NORMAL,
    val isBold: Boolean = true
)

enum class VerseImageAspectRatio(
    val label: String,
    val badge: String,
    val fileTag: String,
    val widthPx: Int,
    val heightPx: Int,
    val previewRatio: Float
) {
    STORY_9_16("Stories", "9:16", "9x16", 2160, 3840, 9f / 16f),
    FEED_4_5("Feed", "4:5", "4x5", 2160, 2700, 4f / 5f),
    SQUARE_1_1("Quadrado", "1:1", "1x1", 2160, 2160, 1f);

    companion object {
        fun fromName(name: String?): VerseImageAspectRatio =
            entries.firstOrNull { it.name == name } ?: STORY_9_16
    }
}

enum class VerseImageFontStyle(val label: String) {
    EDITORIAL_SERIF("Newsreader"),
    LITERATA("Literata"),
    MODERN_SANS("Moderna"),
    CLASSIC("Clássica"),
    DISPLAY_SERIF("Display"),
    CALLIGRAPHIC("Caligráfica"),
    LITERARY("Literária");

    companion object {
        fun fromName(name: String?): VerseImageFontStyle =
            entries.firstOrNull { it.name == name } ?: EDITORIAL_SERIF
    }
}

enum class VerseImageLineSpacing(
    val label: String,
    val multiplier: Float
) {
    COMPACT("Compacta", 0.30f),
    COMFORTABLE("Confortável", 0.44f),
    AIRY("Ampla", 0.62f);

    companion object {
        fun fromName(name: String?): VerseImageLineSpacing =
            entries.firstOrNull { it.name == name } ?: COMFORTABLE
    }
}

enum class VerseImageTextureStyle(val label: String) {
    NONE("Limpo"),
    VIGNETTE("Vinheta"),
    CELESTIAL_LIGHT("Luz Celestial"),
    SOFT_SUNBEAM("Raios de Luz"),
    SOFT_MIST("Névoa Suave"),
    GOLDEN_DUST("Poeira Dourada"),
    SOFT_AURORA("Aurora Suave"),
    LIGHT_PRISM("Prisma"),
    SACRED_HALO("Halo Sacro"),
    SACRED_GEOMETRY("Geometria"),
    STAINED_GLASS("Vitral Sacro"),
    STARRY_NIGHT("Estrelado"),
    PAPER_GRAIN("Papel"),
    AGED_PARCHMENT("Pergaminho"),
    FINE_LINEN("Linho Fino"),
    SUBTLE_MARBLE("Mármore Sutil"),
    BOTANICAL_SILHOUETTE("Botânico"),
    BORDER_GLOW("Brilho Borda");

    companion object {
        fun fromName(name: String?): VerseImageTextureStyle =
            entries.firstOrNull { it.name == name } ?: VIGNETTE
    }
}

enum class VerseImageTextAlignment(val label: String) {
    CENTER("Centralizado"),
    EDITORIAL_LEFT("Editorial");

    companion object {
        fun fromName(name: String?): VerseImageTextAlignment =
            entries.firstOrNull { it.name == name } ?: CENTER
    }
}

enum class VerseImageFrameStyle(val label: String) {
    THIN("Fina"),
    DOUBLE("Dupla"),
    CORNERS("Cantoneiras"),
    NONE("Sem moldura"),
    SACRED_ARCH("Arco Sacro"),
    ORNATE_DOTS("Pontos"),
    BOTANICAL_WREATH("Coroa"),
    MINIMAL_ACCENT("Lateral");

    companion object {
        fun fromName(name: String?): VerseImageFrameStyle =
            entries.firstOrNull { it.name == name } ?: THIN
    }
}

enum class VerseImageQuoteStyle(val label: String) {
    CLASSIC("Clássicas"),
    SUBTLE("Discretas"),
    NONE("Ocultas");

    companion object {
        fun fromName(name: String?): VerseImageQuoteStyle =
            entries.firstOrNull { it.name == name } ?: CLASSIC
    }
}

enum class VerseImageVerticalPosition(val label: String) {
    TOP("Topo"),
    CENTER("Centro"),
    BOTTOM("Base");

    companion object {
        fun fromName(name: String?): VerseImageVerticalPosition =
            entries.firstOrNull { it.name == name } ?: CENTER
    }
}

enum class VerseImageReferenceStyle(val label: String) {
    CLASSIC_RULE("Clássico"),
    CAPSULE("Cápsula"),
    MINIMAL("Minimalista"),
    TOP_BADGE("No Topo"),
    SIDE_SIGNATURE("Assinatura");

    companion object {
        fun fromName(name: String?): VerseImageReferenceStyle =
            entries.firstOrNull { it.name == name } ?: CLASSIC_RULE
    }
}

enum class VerseImageOrnamentStyle(val label: String) {
    NONE("Nenhum"),
    DISCREET_CROSS("Cruz"),
    BOTANICAL_BRANCH("Ramo"),
    STAR_LIGHT("Estrela"),
    EMET_SEAL("Selo");

    companion object {
        fun fromName(name: String?): VerseImageOrnamentStyle =
            entries.firstOrNull { it.name == name } ?: NONE
    }
}

enum class VerseImagePreset(
    val label: String,
    val theme: VerseImageBackgroundTheme,
    val fontStyle: VerseImageFontStyle,
    val textureStyle: VerseImageTextureStyle,
    val textAlignment: VerseImageTextAlignment,
    val frameStyle: VerseImageFrameStyle,
    val quoteStyle: VerseImageQuoteStyle,
    val verticalPosition: VerseImageVerticalPosition,
    val lineSpacing: VerseImageLineSpacing = VerseImageLineSpacing.COMFORTABLE,
    val referenceStyle: VerseImageReferenceStyle = VerseImageReferenceStyle.CLASSIC_RULE,
    val ornamentStyle: VerseImageOrnamentStyle = VerseImageOrnamentStyle.NONE
) {
    PARCHMENT_CLASSIC(
        label = "Pergaminho",
        theme = VerseImageBackgroundTheme.PARCHMENT,
        fontStyle = VerseImageFontStyle.LITERATA,
        textureStyle = VerseImageTextureStyle.PAPER_GRAIN,
        textAlignment = VerseImageTextAlignment.CENTER,
        frameStyle = VerseImageFrameStyle.DOUBLE,
        quoteStyle = VerseImageQuoteStyle.CLASSIC,
        verticalPosition = VerseImageVerticalPosition.CENTER
    ),
    NIGHT_GOLD(
        label = "Noite Dourada",
        theme = VerseImageBackgroundTheme.DARK_SCHOLAR,
        fontStyle = VerseImageFontStyle.EDITORIAL_SERIF,
        textureStyle = VerseImageTextureStyle.VIGNETTE,
        textAlignment = VerseImageTextAlignment.CENTER,
        frameStyle = VerseImageFrameStyle.CORNERS,
        quoteStyle = VerseImageQuoteStyle.CLASSIC,
        verticalPosition = VerseImageVerticalPosition.CENTER
    ),
    MARBLE_EDITORIAL(
        label = "Mármore",
        theme = VerseImageBackgroundTheme.MARBLE_LIGHT,
        fontStyle = VerseImageFontStyle.LITERATA,
        textureStyle = VerseImageTextureStyle.PAPER_GRAIN,
        textAlignment = VerseImageTextAlignment.EDITORIAL_LEFT,
        frameStyle = VerseImageFrameStyle.THIN,
        quoteStyle = VerseImageQuoteStyle.SUBTLE,
        verticalPosition = VerseImageVerticalPosition.CENTER
    ),
    SAPPHIRE_EXEGESIS(
        label = "Safira Sacro",
        theme = VerseImageBackgroundTheme.MIDNIGHT_SAPPHIRE,
        fontStyle = VerseImageFontStyle.EDITORIAL_SERIF,
        textureStyle = VerseImageTextureStyle.SACRED_HALO,
        textAlignment = VerseImageTextAlignment.CENTER,
        frameStyle = VerseImageFrameStyle.THIN,
        quoteStyle = VerseImageQuoteStyle.CLASSIC,
        verticalPosition = VerseImageVerticalPosition.CENTER,
        ornamentStyle = VerseImageOrnamentStyle.STAR_LIGHT
    ),
    BURGUNDY_CLASSIC(
        label = "Borgonha",
        theme = VerseImageBackgroundTheme.CLASSIC_BURGUNDY,
        fontStyle = VerseImageFontStyle.CLASSIC,
        textureStyle = VerseImageTextureStyle.VIGNETTE,
        textAlignment = VerseImageTextAlignment.CENTER,
        frameStyle = VerseImageFrameStyle.DOUBLE,
        quoteStyle = VerseImageQuoteStyle.CLASSIC,
        verticalPosition = VerseImageVerticalPosition.CENTER
    ),
    CODEX_SEPIA(
        label = "Códice",
        theme = VerseImageBackgroundTheme.ANTIQUE_SEPIA,
        fontStyle = VerseImageFontStyle.LITERATA,
        textureStyle = VerseImageTextureStyle.PAPER_GRAIN,
        textAlignment = VerseImageTextAlignment.EDITORIAL_LEFT,
        frameStyle = VerseImageFrameStyle.CORNERS,
        quoteStyle = VerseImageQuoteStyle.NONE,
        verticalPosition = VerseImageVerticalPosition.CENTER,
        referenceStyle = VerseImageReferenceStyle.SIDE_SIGNATURE
    ),
    MODERN_MINIMAL(
        label = "Minimalista",
        theme = VerseImageBackgroundTheme.TWILIGHT_GRADIENT,
        fontStyle = VerseImageFontStyle.MODERN_SANS,
        textureStyle = VerseImageTextureStyle.VIGNETTE,
        textAlignment = VerseImageTextAlignment.EDITORIAL_LEFT,
        frameStyle = VerseImageFrameStyle.NONE,
        quoteStyle = VerseImageQuoteStyle.NONE,
        verticalPosition = VerseImageVerticalPosition.CENTER,
        referenceStyle = VerseImageReferenceStyle.MINIMAL
    ),
    AMBER_PULPIT(
        label = "Púlpito Âmbar",
        theme = VerseImageBackgroundTheme.TERRACOTTA_GRADIENT,
        fontStyle = VerseImageFontStyle.EDITORIAL_SERIF,
        textureStyle = VerseImageTextureStyle.SACRED_HALO,
        textAlignment = VerseImageTextAlignment.CENTER,
        frameStyle = VerseImageFrameStyle.THIN,
        quoteStyle = VerseImageQuoteStyle.SUBTLE,
        verticalPosition = VerseImageVerticalPosition.CENTER
    ),
    MODERN_DARK(
        label = "Moderno Escuro",
        theme = VerseImageBackgroundTheme.CHARCOAL_SLATE,
        fontStyle = VerseImageFontStyle.MODERN_SANS,
        textureStyle = VerseImageTextureStyle.BORDER_GLOW,
        textAlignment = VerseImageTextAlignment.EDITORIAL_LEFT,
        frameStyle = VerseImageFrameStyle.MINIMAL_ACCENT,
        quoteStyle = VerseImageQuoteStyle.NONE,
        verticalPosition = VerseImageVerticalPosition.CENTER,
        lineSpacing = VerseImageLineSpacing.AIRY,
        referenceStyle = VerseImageReferenceStyle.CAPSULE,
        ornamentStyle = VerseImageOrnamentStyle.STAR_LIGHT
    ),
    AURORA_PASTEL(
        label = "Aurora Rosé",
        theme = VerseImageBackgroundTheme.DAWN_ROSE,
        fontStyle = VerseImageFontStyle.CALLIGRAPHIC,
        textureStyle = VerseImageTextureStyle.SOFT_SUNBEAM,
        textAlignment = VerseImageTextAlignment.CENTER,
        frameStyle = VerseImageFrameStyle.THIN,
        quoteStyle = VerseImageQuoteStyle.CLASSIC,
        verticalPosition = VerseImageVerticalPosition.CENTER,
        lineSpacing = VerseImageLineSpacing.AIRY,
        referenceStyle = VerseImageReferenceStyle.TOP_BADGE,
        ornamentStyle = VerseImageOrnamentStyle.BOTANICAL_BRANCH
    ),
    BOTANICAL_SAGE(
        label = "Botânico",
        theme = VerseImageBackgroundTheme.MINT_BOTANICAL,
        fontStyle = VerseImageFontStyle.LITERARY,
        textureStyle = VerseImageTextureStyle.BOTANICAL_SILHOUETTE,
        textAlignment = VerseImageTextAlignment.CENTER,
        frameStyle = VerseImageFrameStyle.BOTANICAL_WREATH,
        quoteStyle = VerseImageQuoteStyle.SUBTLE,
        verticalPosition = VerseImageVerticalPosition.CENTER,
        lineSpacing = VerseImageLineSpacing.COMFORTABLE,
        referenceStyle = VerseImageReferenceStyle.CLASSIC_RULE,
        ornamentStyle = VerseImageOrnamentStyle.BOTANICAL_BRANCH
    ),
    ROYAL_PAPYRUS(
        label = "Papiro Real",
        theme = VerseImageBackgroundTheme.PAPYRUS_IVORY,
        fontStyle = VerseImageFontStyle.DISPLAY_SERIF,
        textureStyle = VerseImageTextureStyle.PAPER_GRAIN,
        textAlignment = VerseImageTextAlignment.CENTER,
        frameStyle = VerseImageFrameStyle.ORNATE_DOTS,
        quoteStyle = VerseImageQuoteStyle.CLASSIC,
        verticalPosition = VerseImageVerticalPosition.CENTER,
        lineSpacing = VerseImageLineSpacing.COMFORTABLE,
        referenceStyle = VerseImageReferenceStyle.CLASSIC_RULE,
        ornamentStyle = VerseImageOrnamentStyle.EMET_SEAL
    ),
    CATHEDRAL_NIGHT(
        label = "Catedral",
        theme = VerseImageBackgroundTheme.MIDNIGHT_PLUM,
        fontStyle = VerseImageFontStyle.CALLIGRAPHIC,
        textureStyle = VerseImageTextureStyle.SACRED_HALO,
        textAlignment = VerseImageTextAlignment.CENTER,
        frameStyle = VerseImageFrameStyle.SACRED_ARCH,
        quoteStyle = VerseImageQuoteStyle.SUBTLE,
        verticalPosition = VerseImageVerticalPosition.CENTER,
        lineSpacing = VerseImageLineSpacing.AIRY,
        referenceStyle = VerseImageReferenceStyle.TOP_BADGE,
        ornamentStyle = VerseImageOrnamentStyle.DISCREET_CROSS
    ),
    OCEAN_EDITORIAL(
        label = "Oceano Vivo",
        theme = VerseImageBackgroundTheme.OCEAN_INDIGO,
        fontStyle = VerseImageFontStyle.DISPLAY_SERIF,
        textureStyle = VerseImageTextureStyle.SACRED_GEOMETRY,
        textAlignment = VerseImageTextAlignment.EDITORIAL_LEFT,
        frameStyle = VerseImageFrameStyle.ORNATE_DOTS,
        quoteStyle = VerseImageQuoteStyle.NONE,
        verticalPosition = VerseImageVerticalPosition.CENTER,
        lineSpacing = VerseImageLineSpacing.COMFORTABLE,
        referenceStyle = VerseImageReferenceStyle.SIDE_SIGNATURE,
        ornamentStyle = VerseImageOrnamentStyle.STAR_LIGHT
    )
}

@Suppress("unused")
data class StrongImageInfo(
    val strongCode: String = "",
    val originalText: String = "",
    val transliteration: String = "",
    val gloss: String = "",
    val shortExplanation: String = "",
    val morphology: String = "",
    val contextUsage: String = "",
    val theologicalSense: String = ""
)

enum class VerseImageBackgroundTheme(
    val label: String,
    val bgStartColor: Int,
    val bgEndColor: Int,
    val primaryTextColor: Int,
    val secondaryTextColor: Int,
    val accentColor: Int,
    val cardSurfaceColor: Int,
    val isDark: Boolean
) {
    PARCHMENT(
        label = "Pergaminho",
        bgStartColor = 0xFFFBF5E6.toInt(),
        bgEndColor = 0xFFEADBC0.toInt(),
        primaryTextColor = 0xFF1F1912.toInt(),
        secondaryTextColor = 0xFF5D4C38.toInt(),
        accentColor = 0xFF8B5E20.toInt(),
        cardSurfaceColor = 0x228B5E20,
        isDark = false
    ),
    MARBLE_LIGHT(
        label = "Mármore",
        bgStartColor = 0xFFFAF7F0.toInt(),
        bgEndColor = 0xFFEDE6D8.toInt(),
        primaryTextColor = 0xFF1F1B16.toInt(),
        secondaryTextColor = 0xFF5D5348.toInt(),
        accentColor = 0xFF9A6B24.toInt(),
        cardSurfaceColor = 0x1E9A6B24,
        isDark = false
    ),
    ANTIQUE_SEPIA(
        label = "Sépia Antigo",
        bgStartColor = 0xFFF2E6D0.toInt(),
        bgEndColor = 0xFFDDC7A1.toInt(),
        primaryTextColor = 0xFF2B1D12.toInt(),
        secondaryTextColor = 0xFF6B523A.toInt(),
        accentColor = 0xFF8C4E22.toInt(),
        cardSurfaceColor = 0x228C4E22,
        isDark = false
    ),
    PAPYRUS_IVORY(
        label = "Marfim Papiro",
        bgStartColor = 0xFFFCF9F2.toInt(),
        bgEndColor = 0xFFE9E2D0.toInt(),
        primaryTextColor = 0xFF1E1D1A.toInt(),
        secondaryTextColor = 0xFF5A5245.toInt(),
        accentColor = 0xFF8F6A32.toInt(),
        cardSurfaceColor = 0x208F6A32,
        isDark = false
    ),
    DAWN_ROSE(
        label = "Aurora Rosé",
        bgStartColor = 0xFFFBF0EE.toInt(),
        bgEndColor = 0xFFEED6D3.toInt(),
        primaryTextColor = 0xFF2E1A1E.toInt(),
        secondaryTextColor = 0xFF6D4C53.toInt(),
        accentColor = 0xFF9E475B.toInt(),
        cardSurfaceColor = 0x209E475B,
        isDark = false
    ),
    MINT_BOTANICAL(
        label = "Menta Botânica",
        bgStartColor = 0xFFECF4EE.toInt(),
        bgEndColor = 0xFFD2E4D6.toInt(),
        primaryTextColor = 0xFF15261B.toInt(),
        secondaryTextColor = 0xFF425E4C.toInt(),
        accentColor = 0xFF2D6A4F.toInt(),
        cardSurfaceColor = 0x202D6A4F,
        isDark = false
    ),
    DARK_SCHOLAR(
        label = "Noite Exegética",
        bgStartColor = 0xFF141821.toInt(),
        bgEndColor = 0xFF090B10.toInt(),
        primaryTextColor = 0xFFF5F1E8.toInt(),
        secondaryTextColor = 0xFFA9B4C7.toInt(),
        accentColor = 0xFFE5B842.toInt(),
        cardSurfaceColor = 0x26E5B842,
        isDark = true
    ),
    MIDNIGHT_SAPPHIRE(
        label = "Safira",
        bgStartColor = 0xFF0E1F3D.toInt(),
        bgEndColor = 0xFF060E1E.toInt(),
        primaryTextColor = 0xFFF5F8FF.toInt(),
        secondaryTextColor = 0xFFA9BCD9.toInt(),
        accentColor = 0xFFE8C15A.toInt(),
        cardSurfaceColor = 0x26E8C15A,
        isDark = true
    ),
    CLASSIC_BURGUNDY(
        label = "Borgonha",
        bgStartColor = 0xFF3E131E.toInt(),
        bgEndColor = 0xFF1A070C.toInt(),
        primaryTextColor = 0xFFFBF2EA.toInt(),
        secondaryTextColor = 0xFFDEC0B7.toInt(),
        accentColor = 0xFFE6BA7A.toInt(),
        cardSurfaceColor = 0x26E6BA7A,
        isDark = true
    ),
    ROYAL_GOLD(
        label = "Dourado",
        bgStartColor = 0xFF281E12.toInt(),
        bgEndColor = 0xFF120D07.toInt(),
        primaryTextColor = 0xFFFFF8EC.toInt(),
        secondaryTextColor = 0xFFE2C792.toInt(),
        accentColor = 0xFFF0C451.toInt(),
        cardSurfaceColor = 0x29F0C451,
        isDark = true
    ),
    OLIVE_PAPYRUS(
        label = "Oliva",
        bgStartColor = 0xFF17251C.toInt(),
        bgEndColor = 0xFF0C140F.toInt(),
        primaryTextColor = 0xFFF2F6F0.toInt(),
        secondaryTextColor = 0xFFA8C2B0.toInt(),
        accentColor = 0xFF76C893.toInt(),
        cardSurfaceColor = 0x2676C893,
        isDark = true
    ),
    TWILIGHT_GRADIENT(
        label = "Degradê Real",
        bgStartColor = 0xFF1B283B.toInt(),
        bgEndColor = 0xFF2B1932.toInt(),
        primaryTextColor = 0xFFF8F5FA.toInt(),
        secondaryTextColor = 0xFFC7B9D4.toInt(),
        accentColor = 0xFFEAB658.toInt(),
        cardSurfaceColor = 0x26EAB658,
        isDark = true
    ),
    TERRACOTTA_GRADIENT(
        label = "Degradê Âmbar",
        bgStartColor = 0xFF3B1E16.toInt(),
        bgEndColor = 0xFF1A0C09.toInt(),
        primaryTextColor = 0xFFFDF5F2.toInt(),
        secondaryTextColor = 0xFFE2B8AE.toInt(),
        accentColor = 0xFFF4A261.toInt(),
        cardSurfaceColor = 0x26F4A261,
        isDark = true
    ),
    EMERALD_SANCTUARY(
        label = "Esmeralda",
        bgStartColor = 0xFF0F2A24.toInt(),
        bgEndColor = 0xFF061411.toInt(),
        primaryTextColor = 0xFFF4F8F6.toInt(),
        secondaryTextColor = 0xFFA9C9BF.toInt(),
        accentColor = 0xFFE9C46A.toInt(),
        cardSurfaceColor = 0x26E9C46A,
        isDark = true
    ),
    MIDNIGHT_PLUM(
        label = "Ameixa Noturna",
        bgStartColor = 0xFF26142B.toInt(),
        bgEndColor = 0xFF110715.toInt(),
        primaryTextColor = 0xFFFAF2FA.toInt(),
        secondaryTextColor = 0xFFD2B8D8.toInt(),
        accentColor = 0xFFE9B872.toInt(),
        cardSurfaceColor = 0x26E9B872,
        isDark = true
    ),
    CHARCOAL_SLATE(
        label = "Ardósia Carvão",
        bgStartColor = 0xFF1E2229.toInt(),
        bgEndColor = 0xFF101216.toInt(),
        primaryTextColor = 0xFFF8FAFC.toInt(),
        secondaryTextColor = 0xFF94A3B8.toInt(),
        accentColor = 0xFFF59E0B.toInt(),
        cardSurfaceColor = 0x26F59E0B,
        isDark = true
    ),
    OCEAN_INDIGO(
        label = "Índigo Oceano",
        bgStartColor = 0xFF112238.toInt(),
        bgEndColor = 0xFF081221.toInt(),
        primaryTextColor = 0xFFF0F7FF.toInt(),
        secondaryTextColor = 0xFFA6C3E0.toInt(),
        accentColor = 0xFF5EEAD4.toInt(),
        cardSurfaceColor = 0x265EEAD4,
        isDark = true
    ),
    CEDAR_SUNSET(
        label = "Cedro Pôr do Sol",
        bgStartColor = 0xFF4A2318.toInt(),
        bgEndColor = 0xFF200D08.toInt(),
        primaryTextColor = 0xFFFFF5EE.toInt(),
        secondaryTextColor = 0xFFE7C2B4.toInt(),
        accentColor = 0xFFFBBF24.toInt(),
        cardSurfaceColor = 0x26FBBF24,
        isDark = true
    );

    companion object {
        fun fromName(name: String?): VerseImageBackgroundTheme =
            entries.firstOrNull { it.name == name } ?: DARK_SCHOLAR
    }
}

data class VerseImageStyleCombination(
    val theme: VerseImageBackgroundTheme,
    val fontStyle: VerseImageFontStyle,
    val lineSpacing: VerseImageLineSpacing,
    val textureStyle: VerseImageTextureStyle,
    val textAlignment: VerseImageTextAlignment,
    val frameStyle: VerseImageFrameStyle,
    val quoteStyle: VerseImageQuoteStyle,
    val verticalPosition: VerseImageVerticalPosition,
    val referenceStyle: VerseImageReferenceStyle,
    val ornamentStyle: VerseImageOrnamentStyle
)

data class VerseImageConfig(
    val verseText: String,
    val referenceText: String,
    val translationCode: String,
    val aspectRatio: VerseImageAspectRatio = VerseImageAspectRatio.STORY_9_16,
    val wordMarkups: Map<Int, WordMarkup> = emptyMap(),
    val backgroundTheme: VerseImageBackgroundTheme = VerseImageBackgroundTheme.DARK_SCHOLAR,
    val textureStyle: VerseImageTextureStyle = VerseImageTextureStyle.VIGNETTE,
    val customBackgroundUri: Uri? = null,
    val dimOverlayAlpha: Float = 0.55f,
    val fontStyle: VerseImageFontStyle = VerseImageFontStyle.EDITORIAL_SERIF,
    val lineSpacing: VerseImageLineSpacing = VerseImageLineSpacing.COMFORTABLE,
    val textAlignment: VerseImageTextAlignment = VerseImageTextAlignment.CENTER,
    val textScale: Float = 1.0f,
    val textShadowStyle: VerseImageTextShadowStyle = VerseImageTextShadowStyle.NONE,
    val frameStyle: VerseImageFrameStyle = VerseImageFrameStyle.THIN,
    val quoteStyle: VerseImageQuoteStyle = VerseImageQuoteStyle.CLASSIC,
    val verticalPosition: VerseImageVerticalPosition = VerseImageVerticalPosition.CENTER,
    val referenceStyle: VerseImageReferenceStyle = VerseImageReferenceStyle.CLASSIC_RULE,
    val showTranslationCode: Boolean = true,
    val ornamentStyle: VerseImageOrnamentStyle = VerseImageOrnamentStyle.NONE,
    val showWatermark: Boolean = true,
    val footerText: String = "",
    val contentMode: VerseImageContentMode = VerseImageContentMode.VERSE,
    val miniOutlineTitle: String = "",
    val miniOutlineBody: String = "",
    val showBaseVerseTextInMiniOutline: Boolean = false,
    val categorySeal: MiniOutlineCategorySeal = MiniOutlineCategorySeal.DEVOCIONAL,
    val passportStyleEnabled: Boolean = true,
    val customCategorySealText: String = "",
    val videoPace: VideoPaceMode = VideoPaceMode.BALANCED,
    val videoTransition: VideoTransitionStyle = VideoTransitionStyle.EDITORIAL_SLIDE,
    val videoQuality: VideoQualityTier = VideoQualityTier.HD_720,
    val videoKenBurnsEnabled: Boolean = true,
    val videoWordSpotlightEnabled: Boolean = true,
    val videoWordAnimation: VideoWordAnimationStyle = if (videoWordSpotlightEnabled) VideoWordAnimationStyle.SPOTLIGHT else VideoWordAnimationStyle.NONE,
    val synthesisPayload: TheologicalSynthesisPayload? = null
) {
    val effectiveCategorySealText: String
        get() {
            if (customCategorySealText.isNotBlank()) return customCategorySealText.trim()
            return categorySeal.badgeText
        }

    val isCategorySealVisible: Boolean
        get() {
            if (!passportStyleEnabled) return false
            if (categorySeal == MiniOutlineCategorySeal.NONE && customCategorySealText.isBlank()) return false
            return effectiveCategorySealText.isNotBlank()
        }
}

internal data class StudioResolvedColors(
    val primaryTextColor: Int,
    val secondaryTextColor: Int,
    val accentColor: Int,
    val cardSurfaceColor: Int,
    val isDark: Boolean,
    val usingCustomPhoto: Boolean
)

internal data class StudioFontBundle(
    val serifRegular: Typeface,
    val serifBold: Typeface,
    val regularTypeface: Typeface,
    val boldTypeface: Typeface,
    val sansRegular: Typeface,
    val sansBold: Typeface,
    val classicRegular: Typeface,
    val monoBold: Typeface
)

object VerseImageGenerator {

    private val trailingPunctuationChars = charArrayOf(',', '.', ';', ':', '!', '?', '”', '"', ')')

    internal fun applyTextShadow(
        paint: Paint,
        shadowStyle: VerseImageTextShadowStyle,
        isDarkSurface: Boolean,
        usingCustomPhoto: Boolean,
        s: Float,
        strengthFactor: Float = 1.0f
    ) {
        when (shadowStyle) {
            VerseImageTextShadowStyle.NONE -> {
                if (usingCustomPhoto) {
                    paint.setShadowLayer(7f * s * strengthFactor, 0f, 2.5f * s * strengthFactor, Color.argb(120, 0, 0, 0))
                } else {
                    paint.clearShadowLayer()
                }
            }
            VerseImageTextShadowStyle.SOFT -> {
                val radius = 7.5f * s * strengthFactor
                val dy = 2.6f * s * strengthFactor
                val shadowColor = if (isDarkSurface || usingCustomPhoto) {
                    Color.argb(150, 0, 0, 0)
                } else {
                    Color.argb(54, 24, 18, 12)
                }
                paint.setShadowLayer(radius, 0f, dy, shadowColor)
            }
            VerseImageTextShadowStyle.STRONG -> {
                val radius = 14.5f * s * strengthFactor
                val dy = 4.2f * s * strengthFactor
                val shadowColor = if (isDarkSurface || usingCustomPhoto) {
                    Color.argb(220, 0, 0, 0)
                } else {
                    Color.argb(95, 20, 14, 10)
                }
                paint.setShadowLayer(radius, 0f, dy, shadowColor)
            }
        }
    }

    fun tokenizeVerseWords(verseText: String): List<String> {
        return verseText
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
    }

    private fun toSuperscriptDigits(number: Int): String {
        val map = charArrayOf('⁰', '¹', '²', '³', '⁴', '⁵', '⁶', '⁷', '⁸', '⁹')
        return number.toString().map { ch ->
            val digit = ch.digitToIntOrNull()
            if (digit != null) map[digit] else ch
        }.joinToString("")
    }

    fun formatMultiVerseText(verses: List<BibleVerse>): String {
        val sorted = verses.sortedBy { it.verse }
        if (sorted.size <= 1) return sorted.firstOrNull()?.text.orEmpty()
        return sorted.joinToString(" ") { v ->
            "${toSuperscriptDigits(v.verse)}${v.text.trim()}"
        }
    }

    fun formatMultiVerseReference(bookName: String, verses: List<BibleVerse>): String {
        val sorted = verses.sortedBy { it.verse }
        if (sorted.isEmpty()) return bookName
        val ch = sorted.first().chapter
        if (sorted.size == 1) return "$bookName $ch:${sorted.first().verse}"
        val nums = sorted.map { it.verse }
        val isContiguous = nums.zipWithNext().all { (a, b) -> b == a + 1 }
        return if (isContiguous) {
            "$bookName $ch:${nums.first()}-${nums.last()}"
        } else {
            "$bookName $ch:${nums.joinToString(", ")}"
        }
    }

    /**
     * Gera uma combinação visual harmônica e legível diferente da atual,
     * variando fundo, fonte, textura, moldura, estilo de referência, ornamento e alinhamento.
     */
    fun generateRandomHarmonicStyle(
        currentTheme: VerseImageBackgroundTheme,
        currentFont: VerseImageFontStyle
    ): VerseImageStyleCombination {
        val themePool = VerseImageBackgroundTheme.entries.filter { it != currentTheme }
        val pickedTheme = themePool.randomOrNull() ?: VerseImageBackgroundTheme.entries.random()

        val fontPool = VerseImageFontStyle.entries.filter { it != currentFont }
        val pickedFont = fontPool.randomOrNull() ?: VerseImageFontStyle.entries.random()

        val alignment = if (Random.nextFloat() < 0.38f) {
            VerseImageTextAlignment.EDITORIAL_LEFT
        } else {
            VerseImageTextAlignment.CENTER
        }

        val texture = when {
            pickedTheme == VerseImageBackgroundTheme.MINT_BOTANICAL -> listOf(
                VerseImageTextureStyle.BOTANICAL_SILHOUETTE,
                VerseImageTextureStyle.SOFT_SUNBEAM,
                VerseImageTextureStyle.SOFT_MIST,
                VerseImageTextureStyle.FINE_LINEN,
                VerseImageTextureStyle.PAPER_GRAIN
            ).random()
            !pickedTheme.isDark -> listOf(
                VerseImageTextureStyle.PAPER_GRAIN,
                VerseImageTextureStyle.AGED_PARCHMENT,
                VerseImageTextureStyle.FINE_LINEN,
                VerseImageTextureStyle.SUBTLE_MARBLE,
                VerseImageTextureStyle.SOFT_SUNBEAM,
                VerseImageTextureStyle.CELESTIAL_LIGHT,
                VerseImageTextureStyle.VIGNETTE,
                VerseImageTextureStyle.BOTANICAL_SILHOUETTE
            ).random()
            else -> listOf(
                VerseImageTextureStyle.VIGNETTE,
                VerseImageTextureStyle.CELESTIAL_LIGHT,
                VerseImageTextureStyle.SOFT_MIST,
                VerseImageTextureStyle.GOLDEN_DUST,
                VerseImageTextureStyle.SOFT_AURORA,
                VerseImageTextureStyle.LIGHT_PRISM,
                VerseImageTextureStyle.SACRED_HALO,
                VerseImageTextureStyle.SACRED_GEOMETRY,
                VerseImageTextureStyle.STAINED_GLASS,
                VerseImageTextureStyle.STARRY_NIGHT,
                VerseImageTextureStyle.BORDER_GLOW,
                VerseImageTextureStyle.SOFT_SUNBEAM
            ).random()
        }

        val frame = when {
            alignment == VerseImageTextAlignment.EDITORIAL_LEFT -> listOf(
                VerseImageFrameStyle.NONE,
                VerseImageFrameStyle.MINIMAL_ACCENT,
                VerseImageFrameStyle.THIN,
                VerseImageFrameStyle.ORNATE_DOTS
            ).random()
            pickedTheme == VerseImageBackgroundTheme.MINT_BOTANICAL ||
                pickedTheme == VerseImageBackgroundTheme.DAWN_ROSE -> listOf(
                VerseImageFrameStyle.BOTANICAL_WREATH,
                VerseImageFrameStyle.THIN,
                VerseImageFrameStyle.ORNATE_DOTS,
                VerseImageFrameStyle.DOUBLE
            ).random()
            else -> listOf(
                VerseImageFrameStyle.THIN,
                VerseImageFrameStyle.DOUBLE,
                VerseImageFrameStyle.CORNERS,
                VerseImageFrameStyle.SACRED_ARCH,
                VerseImageFrameStyle.ORNATE_DOTS,
                VerseImageFrameStyle.NONE
            ).random()
        }

        val quoteStyle = if (pickedFont == VerseImageFontStyle.MODERN_SANS) {
            listOf(VerseImageQuoteStyle.NONE, VerseImageQuoteStyle.SUBTLE).random()
        } else {
            VerseImageQuoteStyle.entries.random()
        }

        val referenceStyle = if (alignment == VerseImageTextAlignment.EDITORIAL_LEFT) {
            listOf(
                VerseImageReferenceStyle.CLASSIC_RULE,
                VerseImageReferenceStyle.CAPSULE,
                VerseImageReferenceStyle.MINIMAL,
                VerseImageReferenceStyle.TOP_BADGE,
                VerseImageReferenceStyle.SIDE_SIGNATURE
            ).random()
        } else {
            VerseImageReferenceStyle.entries.random()
        }

        val ornamentStyle = if (referenceStyle == VerseImageReferenceStyle.TOP_BADGE && Random.nextBoolean()) {
            VerseImageOrnamentStyle.NONE
        } else {
            VerseImageOrnamentStyle.entries.random()
        }

        val lineSpacing = listOf(
            VerseImageLineSpacing.COMFORTABLE,
            VerseImageLineSpacing.AIRY,
            VerseImageLineSpacing.COMPACT
        ).random()

        val verticalPos = if (Random.nextFloat() < 0.72f) {
            VerseImageVerticalPosition.CENTER
        } else {
            VerseImageVerticalPosition.entries.random()
        }

        return VerseImageStyleCombination(
            theme = pickedTheme,
            fontStyle = pickedFont,
            lineSpacing = lineSpacing,
            textureStyle = texture,
            textAlignment = alignment,
            frameStyle = frame,
            quoteStyle = quoteStyle,
            verticalPosition = verticalPos,
            referenceStyle = referenceStyle,
            ornamentStyle = ornamentStyle
        )
    }

    fun render9x16Bitmap(context: Context, config: VerseImageConfig): Bitmap =
        renderVerseBitmap(context, config, previewMode = false)

    internal fun resolveFontBundle(
        context: Context,
        fontStyle: VerseImageFontStyle
    ): StudioFontBundle {
        val newsreaderBase = runCatching { ResourcesCompat.getFont(context, R.font.newsreader) }.getOrNull()
        val literataBase = runCatching { ResourcesCompat.getFont(context, R.font.literata) }.getOrNull()
        val jakartaBase = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull()
        val jetbrainsBase = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
        val playfairBase = runCatching { ResourcesCompat.getFont(context, R.font.playfair_display) }.getOrNull()
        val cormorantBase = runCatching { ResourcesCompat.getFont(context, R.font.cormorant_garamond) }.getOrNull()
        val loraBase = runCatching { ResourcesCompat.getFont(context, R.font.lora) }.getOrNull()

        val serifRegular = newsreaderBase ?: Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        val serifBold = Typeface.create(serifRegular, Typeface.BOLD)
        val literataRegular = literataBase ?: serifRegular
        val literataBold = Typeface.create(literataRegular, Typeface.BOLD)
        val sansRegular = jakartaBase ?: Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        val sansBold = Typeface.create(sansRegular, Typeface.BOLD)
        val classicRegular = Typeface.create(serifRegular, Typeface.ITALIC)
        val classicBold = Typeface.create(serifRegular, Typeface.BOLD_ITALIC)
        val playfairRegular = playfairBase ?: serifRegular
        val playfairBold = Typeface.create(playfairRegular, Typeface.BOLD)
        val cormorantRegular = cormorantBase ?: serifRegular
        val cormorantBold = Typeface.create(cormorantRegular, Typeface.BOLD)
        val loraRegular = loraBase ?: serifRegular
        val loraBold = Typeface.create(loraRegular, Typeface.BOLD)
        val monoBold = Typeface.create(jetbrainsBase ?: Typeface.MONOSPACE, Typeface.BOLD)

        val regularTypeface = when (fontStyle) {
            VerseImageFontStyle.EDITORIAL_SERIF -> serifRegular
            VerseImageFontStyle.LITERATA -> literataRegular
            VerseImageFontStyle.MODERN_SANS -> sansRegular
            VerseImageFontStyle.CLASSIC -> classicRegular
            VerseImageFontStyle.DISPLAY_SERIF -> playfairRegular
            VerseImageFontStyle.CALLIGRAPHIC -> cormorantRegular
            VerseImageFontStyle.LITERARY -> loraRegular
        }
        val boldTypeface = when (fontStyle) {
            VerseImageFontStyle.EDITORIAL_SERIF -> serifBold
            VerseImageFontStyle.LITERATA -> literataBold
            VerseImageFontStyle.MODERN_SANS -> sansBold
            VerseImageFontStyle.CLASSIC -> classicBold
            VerseImageFontStyle.DISPLAY_SERIF -> playfairBold
            VerseImageFontStyle.CALLIGRAPHIC -> cormorantBold
            VerseImageFontStyle.LITERARY -> loraBold
        }
        return StudioFontBundle(
            serifRegular = serifRegular,
            serifBold = serifBold,
            regularTypeface = regularTypeface,
            boldTypeface = boldTypeface,
            sansRegular = sansRegular,
            sansBold = sansBold,
            classicRegular = classicRegular,
            monoBold = monoBold
        )
    }

    internal fun buildSceneBackdropBitmap(
        context: Context,
        config: VerseImageConfig,
        width: Int,
        height: Int,
        s: Float,
        includeStaticFooterAndWatermark: Boolean,
        includeFrame: Boolean = true
    ): Pair<Bitmap, StudioResolvedColors> {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val theme = config.backgroundTheme
        val usingCustomPhoto = config.customBackgroundUri != null &&
            drawCustomPhotoBackground(context, canvas, width, height, config.customBackgroundUri, config.dimOverlayAlpha)

        if (!usingCustomPhoto) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    width.toFloat(),
                    height.toFloat(),
                    theme.bgStartColor,
                    theme.bgEndColor,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
        }

        val resolvedColors = StudioResolvedColors(
            primaryTextColor = if (usingCustomPhoto) Color.WHITE else theme.primaryTextColor,
            secondaryTextColor = if (usingCustomPhoto) 0xFFE2E8F0.toInt() else theme.secondaryTextColor,
            accentColor = if (usingCustomPhoto) WordMarkupColor.GOLD.colorInt else theme.accentColor,
            cardSurfaceColor = if (usingCustomPhoto) Color.argb(115, 16, 20, 28) else theme.cardSurfaceColor,
            isDark = if (usingCustomPhoto) true else theme.isDark,
            usingCustomPhoto = usingCustomPhoto
        )

        drawAtmosphericTexture(
            canvas = canvas,
            width = width,
            height = height,
            textureStyle = config.textureStyle,
            accentColor = resolvedColors.accentColor,
            isDark = resolvedColors.isDark,
            s = s
        )

        if (includeFrame) {
            drawDecorativeFrame(canvas, width, height, config.frameStyle, resolvedColors.accentColor, s)
        }

        if (includeStaticFooterAndWatermark) {
            drawStaticFooterAndWatermark(context, canvas, config, resolvedColors, width, height, s)
        }

        return bitmap to resolvedColors
    }

    internal fun buildFrameAndWatermarkOverlayBitmap(
        context: Context,
        config: VerseImageConfig,
        colors: StudioResolvedColors,
        width: Int,
        height: Int,
        s: Float
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawDecorativeFrame(canvas, width, height, config.frameStyle, colors.accentColor, s)
        drawStaticFooterAndWatermark(context, canvas, config, colors, width, height, s)
        return bitmap
    }

    private fun drawStaticFooterAndWatermark(
        context: Context,
        canvas: Canvas,
        config: VerseImageConfig,
        colors: StudioResolvedColors,
        width: Int,
        height: Int,
        s: Float
    ) {
        val fonts = resolveFontBundle(context, config.fontStyle)
        val cleanFooter = config.footerText.trim()
        if (cleanFooter.isNotEmpty()) {
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.sansBold
                textSize = 26f * s
                color = colors.primaryTextColor
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                cleanFooter.take(65),
                width / 2f,
                height - 146f * s,
                footerPaint
            )
        }
        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.monoBold
            textSize = 18.5f * s
            color = withAlpha(colors.secondaryTextColor, 155)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.18f
        }
        canvas.drawText(
            "EMET  ·  BÍBLIA & EXEGESE",
            width / 2f,
            height - 92f * s,
            watermarkPaint
        )
    }

    /**
     * Renderiza o card editorial limpo (9:16, 4:5 ou 1:1) focado apenas no versículo ou Mini Esboço,
     * destaques de palavras, referência bíblica, ornamento sutil, rodapé opcional e assinatura Emet.
     */
    fun renderVerseBitmap(
        context: Context,
        config: VerseImageConfig,
        previewMode: Boolean = false
    ): Bitmap {
        val ratio = config.aspectRatio
        val s = if (previewMode) 1f else 2f
        val canvasWidth = if (previewMode) ratio.widthPx / 2 else ratio.widthPx
        val canvasHeight = if (previewMode) ratio.heightPx / 2 else ratio.heightPx
        val isEditorialLeft = config.textAlignment == VerseImageTextAlignment.EDITORIAL_LEFT

        val (bitmap, resolvedColors) = buildSceneBackdropBitmap(
            context = context,
            config = config,
            width = canvasWidth,
            height = canvasHeight,
            s = s,
            includeStaticFooterAndWatermark = false
        )
        val canvas = Canvas(bitmap)

        val primaryTextColor = resolvedColors.primaryTextColor
        val secondaryTextColor = resolvedColors.secondaryTextColor
        val accentColor = resolvedColors.accentColor
        val cardSurfaceColor = resolvedColors.cardSurfaceColor
        val isDarkSurface = resolvedColors.isDark
        val usingCustomPhoto = resolvedColors.usingCustomPhoto

        val fonts = resolveFontBundle(context, config.fontStyle)
        val serifBold = fonts.serifBold
        val sansBold = fonts.sansBold
        val classicRegular = fonts.classicRegular
        val monoBold = fonts.monoBold
        val verseRegularTypeface = fonts.regularTypeface
        val verseBoldTypeface = fonts.boldTypeface

        val editorialLeftX = 148f * s
        val rawRefUpper = config.referenceText.uppercase(Locale.getDefault())
        val rawTransUpper = config.translationCode.uppercase(Locale.getDefault())
        val refLabelText = when (config.referenceStyle) {
            VerseImageReferenceStyle.SIDE_SIGNATURE -> {
                val baseRef = config.referenceText
                if (config.showTranslationCode && config.translationCode.isNotBlank()) {
                    "— $baseRef · $rawTransUpper"
                } else {
                    "— $baseRef"
                }
            }
            else -> {
                if (config.showTranslationCode && rawTransUpper.isNotBlank()) {
                    "$rawRefUpper  ·  $rawTransUpper"
                } else {
                    rawRefUpper
                }
            }
        }

        val refTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (config.referenceStyle == VerseImageReferenceStyle.SIDE_SIGNATURE) {
                verseBoldTypeface
            } else {
                monoBold
            }
            textSize = when (config.referenceStyle) {
                VerseImageReferenceStyle.SIDE_SIGNATURE -> 27f * s
                VerseImageReferenceStyle.CAPSULE -> 23f * s
                else -> 26f * s
            }
            color = if (config.referenceStyle == VerseImageReferenceStyle.MINIMAL) {
                secondaryTextColor
            } else {
                accentColor
            }
            textAlign = when {
                config.referenceStyle == VerseImageReferenceStyle.SIDE_SIGNATURE && !isEditorialLeft -> Paint.Align.RIGHT
                isEditorialLeft -> Paint.Align.LEFT
                else -> Paint.Align.CENTER
            }
            letterSpacing = if (config.referenceStyle == VerseImageReferenceStyle.SIDE_SIGNATURE) 0.03f else 0.14f
            applyTextShadow(
                paint = this,
                shadowStyle = config.textShadowStyle,
                isDarkSurface = isDarkSurface,
                usingCustomPhoto = usingCustomPhoto,
                s = s,
                strengthFactor = 0.72f
            )
        }

        val isSynthesisMode = config.contentMode == VerseImageContentMode.THEOLOGICAL_SYNTHESIS
        val isMiniOutline = config.contentMode == VerseImageContentMode.MINI_OUTLINE || isSynthesisMode
        val cleanMiniTitle = when {
            isSynthesisMode -> config.synthesisPayload?.title?.trim()?.take(72).orEmpty()
            isMiniOutline -> config.miniOutlineTitle.trim().take(70)
            else -> ""
        }
        val cleanMiniBody = when {
            isSynthesisMode -> config.synthesisPayload?.buildStaticCardBody().orEmpty()
            isMiniOutline -> config.miniOutlineBody.trim().take(420)
            else -> ""
        }
        val isMiniOutlinePlaceholder = isMiniOutline && cleanMiniBody.isBlank() && cleanMiniTitle.isBlank()
        val displayBodySource = when {
            !isMiniOutline -> config.verseText
            isMiniOutlinePlaceholder -> "Escreva sua frase, reflexão ou tópicos curtos..."
            else -> cleanMiniBody
        }
        val showBaseVerseCallout = isMiniOutline &&
            (config.showBaseVerseTextInMiniOutline || isSynthesisMode) &&
            config.verseText.isNotBlank()

        val words = if (displayBodySource.isBlank()) emptyList() else tokenizeVerseWords(displayBodySource)
        val bodyCharCount = displayBodySource.length
        val combinedCharCount = if (isMiniOutline) {
            cleanMiniTitle.length + bodyCharCount + (if (showBaseVerseCallout) (config.verseText.length * 0.55f).toInt() else 0)
        } else {
            bodyCharCount
        }
        val hasAnyScaledWord = !isMiniOutlinePlaceholder &&
            config.wordMarkups.values.any { it.sizeScale != WordSizeScale.NORMAL }
        val formatCompactFactor = when (ratio) {
            VerseImageAspectRatio.STORY_9_16 -> 1.0f
            VerseImageAspectRatio.FEED_4_5 -> 0.90f
            VerseImageAspectRatio.SQUARE_1_1 -> 0.80f
        }
        val spacingScaleGuard = if (config.lineSpacing == VerseImageLineSpacing.AIRY && combinedCharCount > 210) 0.92f else 1.0f
        val userScale = config.textScale.coerceIn(0.80f, 1.25f)
        val rawBaseFont = (when {
            combinedCharCount <= 95 -> if (isMiniOutline) 52f else 60f
            combinedCharCount <= 165 -> if (isMiniOutline) 45f else 51f
            combinedCharCount <= 260 -> if (isMiniOutline) 38f else 43f
            combinedCharCount <= 380 -> if (isMiniOutline) 33f else 37f
            combinedCharCount <= 520 -> 29f
            else -> 25f
        }) * (if (hasAnyScaledWord) 0.94f else 1.0f) * formatCompactFactor * spacingScaleGuard * userScale * s
        val maxContentWidth = if (isEditorialLeft) 800f * s else 840f * s
        val showCategorySealPill = isMiniOutline && config.isCategorySealVisible
        val categorySealAllowance = if (showCategorySealPill) {
            if (ratio == VerseImageAspectRatio.SQUARE_1_1) 52f * s else 62f * s
        } else {
            0f
        }
        val rawParagraphCountsForStyle = if (isMiniOutline && !isMiniOutlinePlaceholder) {
            displayBodySource
                .trim()
                .split('\n')
                .map { it.trim().split(Regex("[ \\t]+")).count { tok -> tok.isNotBlank() } }
                .filter { it > 0 }
        } else {
            emptyList()
        }
        val usePassportTopicBadges = isMiniOutline &&
            config.passportStyleEnabled &&
            !isMiniOutlinePlaceholder &&
            rawParagraphCountsForStyle.size >= 2
        val passportBadgeWidth = if (usePassportTopicBadges) 44f * s else 0f
        val passportBadgeGap = if (usePassportTopicBadges) 14f * s else 0f
        val effectiveWrapWidth = (maxContentWidth - passportBadgeWidth - passportBadgeGap).coerceAtLeast(360f * s)

        data class PositionedWord(
            val index: Int,
            val rawWord: String,
            val width: Float,
            val markup: WordMarkup?,
            val ascent: Float,
            val descent: Float,
            val paint: Paint
        )

        data class WrappedBodyLine(
            val words: List<PositionedWord>,
            val isNewParagraph: Boolean = false,
            val passportNumber: Int? = null
        )

        data class LineMetricsInfo(
            val maxAscent: Float,
            val maxDescent: Float,
            val hasBoxDecoration: Boolean,
            val isNewParagraph: Boolean
        )

        data class MeasuredBodyBlock(
            val baseFontSize: Float,
            val spaceWidth: Float,
            val baseMeasurePaint: Paint,
            val lines: List<WrappedBodyLine>,
            val lineBaselinesRel: List<Float>,
            val bodyBlockHeight: Float,
            val titleLayout: StaticLayout?,
            val titleSectionHeight: Float,
            val baseVerseLayout: StaticLayout?,
            val baseVerseBoxHeight: Float,
            val totalCenterBlockHeight: Float
        )

        val cleanFooter = config.footerText.trim()
        val topSafeY = when (ratio) {
            VerseImageAspectRatio.STORY_9_16 -> 145f * s
            VerseImageAspectRatio.FEED_4_5 -> 112f * s
            VerseImageAspectRatio.SQUARE_1_1 -> 92f * s
        }
        val bottomReserve = if (cleanFooter.isNotEmpty()) 215f * s else 150f * s
        val bottomSafeY = canvasHeight - bottomReserve
        val availableHeight = (bottomSafeY - topSafeY).coerceAtLeast(100f * s)

        val ornamentAllowance = if (config.ornamentStyle != VerseImageOrnamentStyle.NONE) {
            if (ratio == VerseImageAspectRatio.SQUARE_1_1) 52f * s else 64f * s
        } else {
            0f
        }
        val topRefAllowance = if (config.referenceStyle == VerseImageReferenceStyle.TOP_BADGE) {
            if (ratio == VerseImageAspectRatio.SQUARE_1_1) 66f * s else 78f * s
        } else {
            0f
        }
        val effectiveQuoteStyle = if (isMiniOutline) VerseImageQuoteStyle.NONE else config.quoteStyle
        val quoteAllowance = when (effectiveQuoteStyle) {
            VerseImageQuoteStyle.CLASSIC -> if (ratio == VerseImageAspectRatio.SQUARE_1_1) 62f * s else 86f * s
            VerseImageQuoteStyle.SUBTLE -> 46f * s
            VerseImageQuoteStyle.NONE -> 0f
        }
        val bottomRefSpacing = when (config.referenceStyle) {
            VerseImageReferenceStyle.TOP_BADGE -> 0f
            VerseImageReferenceStyle.CAPSULE -> if (ratio == VerseImageAspectRatio.SQUARE_1_1) 92f * s else 110f * s
            else -> if (ratio == VerseImageAspectRatio.SQUARE_1_1) 76f * s else 96f * s
        }

        fun measureBlockAtScale(scaleAdjust: Float): MeasuredBodyBlock {
            val fontSize = rawBaseFont * scaleAdjust
            fun buildWordPaint(markup: WordMarkup?): Paint {
                val scaleMul = markup?.sizeScale?.multiplier ?: 1.0f
                val isBold = markup?.isBold ?: false
                return Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = if (isBold) verseBoldTypeface else verseRegularTypeface
                    textSize = fontSize * scaleMul
                }
            }

            val baseMeasurePaint = buildWordPaint(null)
            val spaceWidth = baseMeasurePaint.measureText(" ") * 1.15f

            val positionedAll = words.mapIndexed { index, word ->
                val markup = if (isMiniOutlinePlaceholder) null else config.wordMarkups[index]
                val p = buildWordPaint(markup)
                val metrics = p.fontMetrics
                PositionedWord(
                    index = index,
                    rawWord = word,
                    width = p.measureText(word),
                    markup = markup,
                    ascent = metrics.ascent,
                    descent = metrics.descent,
                    paint = p
                )
            }

            val lines = mutableListOf<WrappedBodyLine>()
            if (positionedAll.isNotEmpty()) {
                val paragraphWordCounts: List<Int> = if (isMiniOutline && !isMiniOutlinePlaceholder) {
                    displayBodySource
                        .trim()
                        .split('\n')
                        .map { paraLine ->
                            paraLine.trim().split(Regex("[ \\t]+")).count { it.isNotBlank() }
                        }
                        .filter { it > 0 }
                } else {
                    listOf(positionedAll.size)
                }

                var globalOffset = 0
                paragraphWordCounts.forEachIndexed { paraIndex, paraCount ->
                    val paraSlice = positionedAll.subList(
                        globalOffset,
                        (globalOffset + paraCount).coerceAtMost(positionedAll.size)
                    )
                    globalOffset += paraSlice.size

                    // Agrupa palavras consecutivas com o mesmo destaque visual (style + color)
                    val groupedUnits = mutableListOf<List<PositionedWord>>()
                    var unitIdx = 0
                    while (unitIdx < paraSlice.size) {
                        val first = paraSlice[unitIdx]
                        val firstVisualKey = first.markup?.takeIf { it.style != WordMarkupStyle.NONE }
                            ?.let { it.style to it.color }
                        if (firstVisualKey == null) {
                            groupedUnits.add(listOf(first))
                            unitIdx++
                        } else {
                            val run = mutableListOf(first)
                            var nextIdx = unitIdx + 1
                            while (nextIdx < paraSlice.size) {
                                val nextKey = paraSlice[nextIdx].markup?.takeIf { it.style != WordMarkupStyle.NONE }
                                    ?.let { it.style to it.color }
                                if (nextKey == firstVisualKey) {
                                    run.add(paraSlice[nextIdx])
                                    nextIdx++
                                } else {
                                    break
                                }
                            }
                            groupedUnits.add(run)
                            unitIdx = nextIdx
                        }
                    }

                    var isFirstVisualLineOfPara = paraIndex > 0
                    var pendingPassportNumber: Int? = if (usePassportTopicBadges) paraIndex + 1 else null
                    var currentLine = mutableListOf<PositionedWord>()
                    var currentLineWidth = 0f

                    for (unit in groupedUnits) {
                        val unitTotalWidth = unit.foldIndexed(0f) { idx, acc, w ->
                            acc + w.width + if (idx > 0) spaceWidth else 0f
                        }
                        if (unit.size > 1 && unitTotalWidth <= effectiveWrapWidth) {
                            val needed = if (currentLine.isEmpty()) unitTotalWidth else spaceWidth + unitTotalWidth
                            if (currentLine.isNotEmpty() && currentLineWidth + needed > effectiveWrapWidth) {
                                lines.add(
                                    WrappedBodyLine(
                                        words = currentLine,
                                        isNewParagraph = isFirstVisualLineOfPara,
                                        passportNumber = pendingPassportNumber
                                    )
                                )
                                isFirstVisualLineOfPara = false
                                pendingPassportNumber = null
                                currentLine = mutableListOf()
                                currentLineWidth = 0f
                            }
                            unit.forEach { w ->
                                currentLine.add(w)
                                currentLineWidth += if (currentLine.size == 1) w.width else spaceWidth + w.width
                            }
                        } else {
                            for (w in unit) {
                                val addedWidth = if (currentLine.isEmpty()) w.width else spaceWidth + w.width
                                if (currentLine.isNotEmpty() && currentLineWidth + addedWidth > effectiveWrapWidth) {
                                    lines.add(
                                        WrappedBodyLine(
                                            words = currentLine,
                                            isNewParagraph = isFirstVisualLineOfPara,
                                            passportNumber = pendingPassportNumber
                                        )
                                    )
                                    isFirstVisualLineOfPara = false
                                    pendingPassportNumber = null
                                    currentLine = mutableListOf()
                                    currentLineWidth = 0f
                                }
                                currentLine.add(w)
                                currentLineWidth += if (currentLine.size == 1) w.width else spaceWidth + w.width
                            }
                        }
                    }
                    if (currentLine.isNotEmpty()) {
                        lines.add(
                            WrappedBodyLine(
                                words = currentLine,
                                isNewParagraph = isFirstVisualLineOfPara,
                                passportNumber = pendingPassportNumber
                            )
                        )
                    }
                }
            }

            val lineMetricsList = lines.map { wrappedLine ->
                val lineWords = wrappedLine.words
                val maxAsc = lineWords.minOfOrNull { it.ascent } ?: baseMeasurePaint.fontMetrics.ascent
                val maxDesc = lineWords.maxOfOrNull { it.descent } ?: baseMeasurePaint.fontMetrics.descent
                val hasDeco = lineWords.any {
                    val st = it.markup?.style
                    st == WordMarkupStyle.CIRCLE ||
                        st == WordMarkupStyle.HIGHLIGHT ||
                        st == WordMarkupStyle.SOFT_PILL ||
                        st == WordMarkupStyle.UNDERLINE ||
                        st == WordMarkupStyle.DOUBLE_UNDERLINE
                }
                LineMetricsInfo(maxAsc, maxDesc, hasDeco, wrappedLine.isNewParagraph)
            }

            val interLineGap = fontSize * config.lineSpacing.multiplier
            val paragraphExtraGap = fontSize * 0.26f
            val lineBaselinesRel = mutableListOf<Float>()
            var cursorRelY = 0f
            lineMetricsList.forEachIndexed { idx, info ->
                val topAllowance = (-info.maxAscent) + if (info.hasBoxDecoration) 16f * s else 4f * s
                if (idx == 0) {
                    cursorRelY = topAllowance
                } else {
                    val prevInfo = lineMetricsList[idx - 1]
                    val prevBottom = prevInfo.maxDescent + if (prevInfo.hasBoxDecoration) 18f * s else 4f * s
                    val paraGap = if (info.isNewParagraph) paragraphExtraGap else 0f
                    cursorRelY += prevBottom + interLineGap + paraGap + topAllowance
                }
                lineBaselinesRel.add(cursorRelY)
            }
            val lastLineBottomPad = (lineMetricsList.lastOrNull()?.let {
                it.maxDescent + if (it.hasBoxDecoration) 18f * s else 6f * s
            } ?: 0f)
            val bodyBlockHeight = if (lines.isEmpty()) 0f else (lineBaselinesRel.lastOrNull() ?: 0f) + lastLineBottomPad

            val titleLayout: StaticLayout? = if (cleanMiniTitle.isNotEmpty()) {
                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = verseBoldTypeface
                    textSize = (fontSize * 1.14f).coerceIn(28f * s, 56f * s)
                    color = accentColor
                    applyTextShadow(
                        paint = this,
                        shadowStyle = config.textShadowStyle,
                        isDarkSurface = isDarkSurface,
                        usingCustomPhoto = usingCustomPhoto,
                        s = s,
                        strengthFactor = 0.88f
                    )
                }
                StaticLayout.Builder.obtain(
                    cleanMiniTitle,
                    0,
                    cleanMiniTitle.length,
                    titlePaint,
                    maxContentWidth.toInt().coerceAtLeast(100)
                )
                    .setAlignment(if (isEditorialLeft) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(0f, 1.12f)
                    .setIncludePad(false)
                    .build()
            } else {
                null
            }
            val titleSectionHeight = if (titleLayout != null) {
                titleLayout.height + (if (lines.isNotEmpty()) 28f * s else 10f * s)
            } else {
                0f
            }

            val baseVerseLayout: StaticLayout? = if (showBaseVerseCallout) {
                val baseVerseLen = config.verseText.length
                val bvFontSize = (when {
                    baseVerseLen > 240 -> 20f
                    baseVerseLen > 145 -> 22.5f
                    else -> 25f
                }) * formatCompactFactor * scaleAdjust * s
                val bvPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = classicRegular
                    textSize = bvFontSize.coerceAtLeast(18f * s)
                    color = withAlpha(primaryTextColor, 224)
                    applyTextShadow(
                        paint = this,
                        shadowStyle = config.textShadowStyle,
                        isDarkSurface = isDarkSurface,
                        usingCustomPhoto = false,
                        s = s,
                        strengthFactor = 0.6f
                    )
                }
                val quotedBase = "“${config.verseText.trim()}”"
                val innerWidth = (maxContentWidth - 48f * s).toInt().coerceAtLeast(120)
                StaticLayout.Builder.obtain(
                    quotedBase,
                    0,
                    quotedBase.length,
                    bvPaint,
                    innerWidth
                )
                    .setAlignment(if (isEditorialLeft) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(0f, 1.24f)
                    .setIncludePad(false)
                    .build()
            } else {
                null
            }
            val baseVerseBoxHeight = if (baseVerseLayout != null) {
                val topGap = if (config.referenceStyle == VerseImageReferenceStyle.TOP_BADGE) 26f * s else 14f * s
                topGap + baseVerseLayout.height + 32f * s
            } else {
                0f
            }

            val totalHeight = ornamentAllowance + topRefAllowance + categorySealAllowance + titleSectionHeight +
                quoteAllowance + bodyBlockHeight + bottomRefSpacing + baseVerseBoxHeight

            return MeasuredBodyBlock(
                baseFontSize = fontSize,
                spaceWidth = spaceWidth,
                baseMeasurePaint = baseMeasurePaint,
                lines = lines,
                lineBaselinesRel = lineBaselinesRel,
                bodyBlockHeight = bodyBlockHeight,
                titleLayout = titleLayout,
                titleSectionHeight = titleSectionHeight,
                baseVerseLayout = baseVerseLayout,
                baseVerseBoxHeight = baseVerseBoxHeight,
                totalCenterBlockHeight = totalHeight
            )
        }

        val initialMeasure = measureBlockAtScale(1.0f)
        val measured = if (isMiniOutline && initialMeasure.totalCenterBlockHeight > availableHeight) {
            val shrinkFactor = (availableHeight / initialMeasure.totalCenterBlockHeight).coerceIn(0.66f, 0.96f)
            measureBlockAtScale(shrinkFactor)
        } else {
            initialMeasure
        }

        val baseFontSize = measured.baseFontSize
        val spaceWidth = measured.spaceWidth
        val lines = measured.lines
        val lineBaselinesRel = measured.lineBaselinesRel
        val verseBlockHeight = measured.bodyBlockHeight
        val titleLayout = measured.titleLayout
        val titleSectionHeight = measured.titleSectionHeight
        val baseVerseLayout = measured.baseVerseLayout
        val totalCenterBlockHeight = measured.totalCenterBlockHeight

        val startY = when (config.verticalPosition) {
            VerseImageVerticalPosition.TOP -> topSafeY + 22f * s
            VerseImageVerticalPosition.CENTER -> {
                val centered = topSafeY + (availableHeight - totalCenterBlockHeight) / 2f
                centered.coerceIn(topSafeY, (bottomSafeY - totalCenterBlockHeight).coerceAtLeast(topSafeY))
            }
            VerseImageVerticalPosition.BOTTOM -> {
                (bottomSafeY - totalCenterBlockHeight - 16f * s).coerceAtLeast(topSafeY)
            }
        }

        val anchorX = if (isEditorialLeft) editorialLeftX else canvasWidth / 2f

        // Ornamento sutil no topo do conjunto
        if (config.ornamentStyle != VerseImageOrnamentStyle.NONE) {
            val ornamentCenterX = if (isEditorialLeft) editorialLeftX + 18f * s else canvasWidth / 2f
            val ornamentCenterY = startY + ornamentAllowance * 0.42f
            drawEditorialOrnament(
                canvas = canvas,
                centerX = ornamentCenterX,
                centerY = ornamentCenterY,
                ornamentStyle = config.ornamentStyle,
                accentColor = accentColor,
                s = s
            )
        }

        // Referência no topo (se estilo = TOP_BADGE)
        if (config.referenceStyle == VerseImageReferenceStyle.TOP_BADGE) {
            val topRefY = startY + ornamentAllowance + 24f * s
            drawReferenceBadge(
                canvas = canvas,
                refText = refLabelText,
                refPaint = refTextPaint,
                refStyle = VerseImageReferenceStyle.TOP_BADGE,
                isEditorialLeft = isEditorialLeft,
                editorialLeftX = editorialLeftX,
                canvasWidth = canvasWidth,
                anchorY = topRefY,
                accentColor = accentColor,
                cardSurfaceColor = cardSurfaceColor,
                s = s
            )
        }

        // Selo de categoria estilo Passaporte no Mini Esboço
        val sealStartY = startY + ornamentAllowance + topRefAllowance
        if (showCategorySealPill) {
            val sealLabel = config.effectiveCategorySealText
            val sealTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = monoBold
                textSize = 18.5f * s
                color = accentColor
                letterSpacing = 0.14f
            }
            val dotRadius = 4f * s
            val dotGap = 10f * s
            val padH = 20f * s
            val pillHeight = 40f * s
            val textW = sealTextPaint.measureText(sealLabel)
            val pillW = padH * 2f + dotRadius * 2f + dotGap + textW
            val pillLeft = if (isEditorialLeft) editorialLeftX else (canvasWidth - pillW) / 2f
            val pillRect = RectF(pillLeft, sealStartY, pillLeft + pillW, sealStartY + pillHeight)

            val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = cardSurfaceColor
            }
            val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f * s
                color = withAlpha(accentColor, 175)
            }
            canvas.drawRoundRect(pillRect, pillHeight / 2f, pillHeight / 2f, pillFill)
            canvas.drawRoundRect(pillRect, pillHeight / 2f, pillHeight / 2f, pillStroke)

            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = accentColor
            }
            canvas.drawCircle(pillRect.left + padH + dotRadius, pillRect.centerY(), dotRadius, dotPaint)

            val sealFm = sealTextPaint.fontMetrics
            val sealBaseline = pillRect.centerY() - (sealFm.ascent + sealFm.descent) / 2f
            canvas.drawText(sealLabel, pillRect.left + padH + dotRadius * 2f + dotGap, sealBaseline, sealTextPaint)
        }

        // Título opcional do Mini Esboço
        val titleStartY = sealStartY + categorySealAllowance
        if (titleLayout != null) {
            val titleX = if (isEditorialLeft) editorialLeftX else (canvasWidth - titleLayout.width) / 2f
            canvas.save()
            canvas.translate(titleX, titleStartY)
            titleLayout.draw(canvas)
            canvas.restore()

            if (lines.isNotEmpty()) {
                val titleRulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.6f * s
                    strokeCap = Paint.Cap.ROUND
                    color = withAlpha(accentColor, 130)
                }
                val ruleY = titleStartY + titleLayout.height + 12f * s
                if (isEditorialLeft) {
                    canvas.drawLine(editorialLeftX, ruleY, editorialLeftX + 76f * s, ruleY, titleRulePaint)
                } else {
                    canvas.drawLine(canvasWidth / 2f - 44f * s, ruleY, canvasWidth / 2f + 44f * s, ruleY, titleRulePaint)
                }
            }
        }

        // Aspas decorativas de abertura (apenas no modo Versículo)
        val quotesStartY = titleStartY + titleSectionHeight
        val quoteAlign = if (isEditorialLeft) Paint.Align.LEFT else Paint.Align.CENTER
        when (effectiveQuoteStyle) {
            VerseImageQuoteStyle.CLASSIC -> {
                val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = serifBold
                    textSize = (if (ratio == VerseImageAspectRatio.SQUARE_1_1) 104f else 132f) * s
                    color = withAlpha(accentColor, 95)
                    textAlign = quoteAlign
                }
                canvas.drawText("“", anchorX, quotesStartY + (if (ratio == VerseImageAspectRatio.SQUARE_1_1) 54f else 68f) * s, quotePaint)
            }
            VerseImageQuoteStyle.SUBTLE -> {
                val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = sansBold
                    textSize = 50f * s
                    color = withAlpha(accentColor, 140)
                    textAlign = quoteAlign
                }
                canvas.drawText("“  ”", anchorX, quotesStartY + 36f * s, quotePaint)
            }
            VerseImageQuoteStyle.NONE -> Unit
        }

        val verseTopY = quotesStartY + quoteAllowance

        // Editorial-Left signature vertical accent bar beside the verse/body block
        if (isEditorialLeft && verseBlockHeight > 20f) {
            val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = withAlpha(accentColor, 200)
            }
            val barX = editorialLeftX - 30f * s
            canvas.drawRoundRect(
                RectF(barX, verseTopY + 8f * s, barX + 5.5f * s, verseTopY + verseBlockHeight - 6f * s),
                3f * s,
                3f * s,
                rulePaint
            )
        }

        data class LineSpanSegment(
            val words: List<PositionedWord>,
            val markup: WordMarkup?,
            val startX: Float,
            val fullEndX: Float,
            val coreEndX: Float,
            val segAscent: Float,
            val segDescent: Float
        )

        lines.forEachIndexed { lineIdx, wrappedLine ->
            val lineWords = wrappedLine.words
            val baselineY = verseTopY + lineBaselinesRel[lineIdx]
            val totalLineWidth = lineWords.foldIndexed(0f) { idx, acc, item ->
                acc + item.width + if (idx > 0) spaceWidth else 0f
            }
            val passportBadgeNum = wrappedLine.passportNumber
            val lineStartX = when {
                isEditorialLeft && usePassportTopicBadges -> editorialLeftX + passportBadgeWidth + passportBadgeGap
                isEditorialLeft -> editorialLeftX
                passportBadgeNum != null -> {
                    val combinedWidth = passportBadgeWidth + passportBadgeGap + totalLineWidth
                    (canvasWidth - combinedWidth) / 2f + passportBadgeWidth + passportBadgeGap
                }
                else -> (canvasWidth - totalLineWidth) / 2f
            }

            if (passportBadgeNum != null) {
                val badgeLeft = lineStartX - passportBadgeGap - passportBadgeWidth
                val badgeHeight = 32f * s
                val badgeCenterY = baselineY - baseFontSize * 0.34f
                val badgeRect = RectF(
                    badgeLeft,
                    badgeCenterY - badgeHeight / 2f,
                    badgeLeft + passportBadgeWidth,
                    badgeCenterY + badgeHeight / 2f
                )
                val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = withAlpha(accentColor, 34)
                }
                val badgeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.6f * s
                    color = withAlpha(accentColor, 175)
                }
                canvas.drawRoundRect(badgeRect, 10f * s, 10f * s, badgeFill)
                canvas.drawRoundRect(badgeRect, 10f * s, 10f * s, badgeBorder)

                val numText = String.format(Locale.US, "%02d", passportBadgeNum)
                val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = monoBold
                    textSize = 18.5f * s
                    color = accentColor
                    textAlign = Paint.Align.CENTER
                }
                val numFm = numPaint.fontMetrics
                canvas.drawText(
                    numText,
                    badgeRect.centerX(),
                    badgeRect.centerY() - (numFm.ascent + numFm.descent) / 2f,
                    numPaint
                )
            }

            val wordStartXs = FloatArray(lineWords.size)
            var runningX = lineStartX
            lineWords.forEachIndexed { idx, item ->
                wordStartXs[idx] = runningX
                runningX += item.width + spaceWidth
            }

            // Agrupa palavras adjacentes na linha com a mesma personalização visual
            val segments = mutableListOf<LineSpanSegment>()
            var i = 0
            while (i < lineWords.size) {
                val firstWord = lineWords[i]
                val targetMarkup = firstWord.markup
                val targetVisualKey = targetMarkup?.takeIf { it.style != WordMarkupStyle.NONE }
                    ?.let { it.style to it.color }
                val segWords = mutableListOf(firstWord)
                var j = i + 1
                if (targetVisualKey != null) {
                    while (j < lineWords.size) {
                        val nextKey = lineWords[j].markup?.takeIf { it.style != WordMarkupStyle.NONE }
                            ?.let { it.style to it.color }
                        if (nextKey == targetVisualKey) {
                            segWords.add(lineWords[j])
                            j++
                        } else {
                            break
                        }
                    }
                }
                val segStartX = wordStartXs[i]
                val lastIdx = j - 1
                val lastWord = lineWords[lastIdx]
                val lastWordStartX = wordStartXs[lastIdx]
                val segFullEndX = lastWordStartX + lastWord.width

                val lastCoreText = lastWord.rawWord.trimEnd(*trailingPunctuationChars)
                val lastCoreWidth = if (lastCoreText.isNotEmpty()) {
                    lastWord.paint.measureText(lastCoreText)
                } else {
                    lastWord.width
                }
                val segCoreEndX = lastWordStartX + lastCoreWidth

                val segAscent = segWords.minOf { it.ascent }
                val segDescent = segWords.maxOf { it.descent }

                segments.add(
                    LineSpanSegment(
                        words = segWords,
                        markup = targetMarkup,
                        startX = segStartX,
                        fullEndX = segFullEndX,
                        coreEndX = segCoreEndX,
                        segAscent = segAscent,
                        segDescent = segDescent
                    )
                )
                i = j
            }

            // 1. Marcações unificadas por segmento
            for (segment in segments) {
                val markup = segment.markup ?: continue
                if (markup.style == WordMarkupStyle.NONE || markup.style == WordMarkupStyle.TEXT_COLOR) continue

                val topOffset = segment.segAscent * 0.88f
                val bottomOffset = segment.segDescent * 0.95f
                val spanRect = RectF(
                    segment.startX - 10f * s,
                    baselineY + topOffset - 8f * s,
                    segment.coreEndX + 10f * s,
                    baselineY + bottomOffset + 10f * s
                )

                when (markup.style) {
                    WordMarkupStyle.HIGHLIGHT -> {
                        val hlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.FILL
                            color = withAlpha(markup.color.colorInt, 115)
                        }
                        val hlRect = RectF(
                            spanRect.left - 2f * s,
                            spanRect.top + 4f * s,
                            spanRect.right + 2f * s,
                            spanRect.bottom - 2f * s
                        )
                        canvas.drawRoundRect(hlRect, 14f * s, 14f * s, hlPaint)

                        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.FILL
                            color = withAlpha(markup.color.colorInt, 215)
                        }
                        canvas.drawRoundRect(
                            RectF(hlRect.left, hlRect.bottom - 5.5f * s, hlRect.right, hlRect.bottom),
                            4f * s,
                            4f * s,
                            barPaint
                        )
                    }

                    WordMarkupStyle.SOFT_PILL -> {
                        val pillRect = RectF(
                            spanRect.left - 6f * s,
                            spanRect.top + 2f * s,
                            spanRect.right + 6f * s,
                            spanRect.bottom + 2f * s
                        )
                        val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.FILL
                            color = withAlpha(markup.color.colorInt, 52)
                        }
                        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 2.6f * s
                            color = withAlpha(markup.color.colorInt, 200)
                        }
                        val cornerR = pillRect.height() * 0.48f
                        canvas.drawRoundRect(pillRect, cornerR, cornerR, pillFill)
                        canvas.drawRoundRect(pillRect, cornerR, cornerR, pillStroke)
                    }

                    WordMarkupStyle.UNDERLINE -> {
                        val ulStartX = segment.startX - 2f * s
                        val ulEndX = segment.coreEndX + 2f * s
                        val ulY = baselineY + bottomOffset + 6f * s

                        val mainLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 6f * s
                            strokeCap = Paint.Cap.ROUND
                            color = markup.color.colorInt
                        }
                        canvas.drawLine(ulStartX, ulY, ulEndX, ulY, mainLinePaint)

                        val secondLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 2.8f * s
                            strokeCap = Paint.Cap.ROUND
                            color = withAlpha(markup.color.colorInt, 155)
                        }
                        canvas.drawLine(ulStartX + 4f * s, ulY + 4.5f * s, ulEndX - 2f * s, ulY + 3f * s, secondLinePaint)
                    }

                    WordMarkupStyle.DOUBLE_UNDERLINE -> {
                        val ulStartX = segment.startX - 2f * s
                        val ulEndX = segment.coreEndX + 2f * s
                        val ulY = baselineY + bottomOffset + 5f * s

                        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 3.6f * s
                            strokeCap = Paint.Cap.ROUND
                            color = markup.color.colorInt
                        }
                        canvas.drawLine(ulStartX, ulY, ulEndX, ulY, linePaint)
                        linePaint.color = withAlpha(markup.color.colorInt, 200)
                        canvas.drawLine(ulStartX, ulY + 7.5f * s, ulEndX, ulY + 7.5f * s, linePaint)
                    }

                    WordMarkupStyle.CIRCLE -> {
                        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 6.5f * s
                            strokeCap = Paint.Cap.ROUND
                            color = markup.color.colorInt
                        }
                        val isMultiWord = segment.words.size > 1 || (spanRect.width() > spanRect.height() * 2.4f)
                        val padX = if (isMultiWord) 18f * s else 12f * s
                        val padY = if (isMultiWord) 12f * s else 10f * s
                        val ovalRect = RectF(
                            spanRect.left - padX,
                            spanRect.top - padY,
                            spanRect.right + padX,
                            spanRect.bottom + padY
                        )
                        canvas.save()
                        val cx = ovalRect.centerX()
                        val cy = ovalRect.centerY()
                        val tiltAngle = if (isMultiWord) -1.0f else -1.8f
                        canvas.rotate(tiltAngle, cx, cy)

                        if (isMultiWord) {
                            val rx = ovalRect.height() * 0.85f
                            val ry = ovalRect.height() * 0.54f
                            canvas.drawRoundRect(ovalRect, rx, ry, circlePaint)

                            circlePaint.strokeWidth = 3.2f * s
                            circlePaint.color = withAlpha(markup.color.colorInt, 150)
                            val secondRect = RectF(
                                ovalRect.left - 3f * s,
                                ovalRect.top + 2.5f * s,
                                ovalRect.right + 4f * s,
                                ovalRect.bottom + 3f * s
                            )
                            canvas.rotate(1.8f, cx, cy)
                            canvas.drawRoundRect(secondRect, rx, ry, circlePaint)
                        } else {
                            canvas.drawOval(ovalRect, circlePaint)

                            circlePaint.strokeWidth = 3.2f * s
                            circlePaint.color = withAlpha(markup.color.colorInt, 150)
                            val secondOval = RectF(
                                ovalRect.left - 3f * s,
                                ovalRect.top + 2f * s,
                                ovalRect.right + 4f * s,
                                ovalRect.bottom + 3f * s
                            )
                            canvas.rotate(3.1f, cx, cy)
                            canvas.drawArc(secondOval, 12f, 335f, false, circlePaint)
                        }
                        canvas.restore()
                    }

                    WordMarkupStyle.TEXT_COLOR, WordMarkupStyle.NONE -> Unit
                }
            }

            // 2. Desenha cada palavra
            lineWords.forEachIndexed { idx, item ->
                val markup = item.markup
                val drawPaint = Paint(item.paint).apply {
                    color = when {
                        isMiniOutlinePlaceholder -> withAlpha(secondaryTextColor, 175)
                        markup?.style == WordMarkupStyle.TEXT_COLOR -> markup.color.colorInt
                        else -> primaryTextColor
                    }
                    applyTextShadow(
                        paint = this,
                        shadowStyle = config.textShadowStyle,
                        isDarkSurface = isDarkSurface,
                        usingCustomPhoto = usingCustomPhoto,
                        s = s,
                        strengthFactor = 1.0f
                    )
                }
                canvas.drawText(item.rawWord, wordStartXs[idx], baselineY, drawPaint)
            }
        }

        // Referência abaixo do texto principal (todos os estilos exceto TOP_BADGE)
        if (config.referenceStyle != VerseImageReferenceStyle.TOP_BADGE) {
            val refSectionY = verseTopY + verseBlockHeight + (if (ratio == VerseImageAspectRatio.SQUARE_1_1) 24f else 34f) * s
            drawReferenceBadge(
                canvas = canvas,
                refText = refLabelText,
                refPaint = refTextPaint,
                refStyle = config.referenceStyle,
                isEditorialLeft = isEditorialLeft,
                editorialLeftX = editorialLeftX,
                canvasWidth = canvasWidth,
                anchorY = refSectionY,
                accentColor = accentColor,
                cardSurfaceColor = cardSurfaceColor,
                s = s
            )
        }

        // Bloco opcional do versículo-base completo no modo Mini Esboço
        if (baseVerseLayout != null) {
            val topGap = if (config.referenceStyle == VerseImageReferenceStyle.TOP_BADGE) 26f * s else 14f * s
            val boxTopY = verseTopY + verseBlockHeight + bottomRefSpacing + topGap
            val cardWidth = maxContentWidth
            val cardLeft = if (isEditorialLeft) editorialLeftX else (canvasWidth - cardWidth) / 2f
            val cardBottom = boxTopY + baseVerseLayout.height + 30f * s
            val cardRect = RectF(cardLeft, boxTopY, cardLeft + cardWidth, cardBottom)

            val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = cardSurfaceColor
            }
            val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f * s
                color = withAlpha(accentColor, 115)
            }
            canvas.drawRoundRect(cardRect, 18f * s, 18f * s, cardFill)
            canvas.drawRoundRect(cardRect, 18f * s, 18f * s, cardBorder)

            val accentPill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = withAlpha(accentColor, 200)
            }
            if (isEditorialLeft) {
                canvas.drawRoundRect(
                    RectF(cardRect.left + 10f * s, cardRect.top + 14f * s, cardRect.left + 14.5f * s, cardRect.bottom - 14f * s),
                    2.5f * s,
                    2.5f * s,
                    accentPill
                )
            }

            val textStartX = if (isEditorialLeft) {
                cardRect.left + 26f * s
            } else {
                cardRect.left + (cardWidth - baseVerseLayout.width) / 2f
            }
            canvas.save()
            canvas.translate(textStartX, cardRect.top + 15f * s)
            baseVerseLayout.draw(canvas)
            canvas.restore()
        }

        // Rodapé personalizado opcional
        if (cleanFooter.isNotEmpty()) {
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansBold
                textSize = 28f * s
                color = primaryTextColor
                textAlign = Paint.Align.CENTER
                applyTextShadow(
                    paint = this,
                    shadowStyle = config.textShadowStyle,
                    isDarkSurface = isDarkSurface,
                    usingCustomPhoto = usingCustomPhoto,
                    s = s,
                    strengthFactor = 0.7f
                )
            }
            val footerY = canvasHeight - 154f * s
            canvas.drawText(
                cleanFooter.take(65),
                canvasWidth / 2f,
                footerY,
                footerPaint
            )
        }

        // Assinatura permanente do Emet na borda inferior
        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoBold
            textSize = 19f * s
            color = withAlpha(secondaryTextColor, 150)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.18f
        }
        canvas.drawText(
            "EMET  ·  BÍBLIA & EXEGESE",
            canvasWidth / 2f,
            canvasHeight - 96f * s,
            watermarkPaint
        )

        return bitmap
    }

    internal fun drawReferenceBadge(
        canvas: Canvas,
        refText: String,
        refPaint: Paint,
        refStyle: VerseImageReferenceStyle,
        isEditorialLeft: Boolean,
        editorialLeftX: Float,
        canvasWidth: Int,
        anchorY: Float,
        accentColor: Int,
        cardSurfaceColor: Int,
        s: Float
    ) {
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f * s
            strokeCap = Paint.Cap.ROUND
            color = withAlpha(accentColor, 170)
        }

        when (refStyle) {
            VerseImageReferenceStyle.CLASSIC_RULE -> {
                if (isEditorialLeft) {
                    canvas.drawLine(editorialLeftX, anchorY, editorialLeftX + 140f * s, anchorY, dividerPaint)
                    canvas.drawText(refText, editorialLeftX, anchorY + 48f * s, refPaint)
                } else {
                    canvas.drawLine(canvasWidth / 2f - 95f * s, anchorY, canvasWidth / 2f + 95f * s, anchorY, dividerPaint)
                    canvas.drawText(refText, canvasWidth / 2f, anchorY + 50f * s, refPaint)
                }
            }
            VerseImageReferenceStyle.CAPSULE -> {
                val textWidth = refPaint.measureText(refText)
                val padX = 28f * s
                val pillHeight = 52f * s
                val pillWidth = textWidth + padX * 2f
                val pillLeft = if (isEditorialLeft) editorialLeftX else (canvasWidth - pillWidth) / 2f
                val pillTop = anchorY + 4f * s
                val pillRect = RectF(pillLeft, pillTop, pillLeft + pillWidth, pillTop + pillHeight)

                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.FILL
                    color = cardSurfaceColor
                }
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 2f * s
                    color = withAlpha(accentColor, 165)
                }
                canvas.drawRoundRect(pillRect, pillHeight / 2f, pillHeight / 2f, fillPaint)
                canvas.drawRoundRect(pillRect, pillHeight / 2f, pillHeight / 2f, strokePaint)

                val savedAlign = refPaint.textAlign
                refPaint.textAlign = Paint.Align.CENTER
                val fm = refPaint.fontMetrics
                val textBaseline = pillRect.centerY() - (fm.ascent + fm.descent) / 2f
                canvas.drawText(refText, pillRect.centerX(), textBaseline, refPaint)
                refPaint.textAlign = savedAlign
            }
            VerseImageReferenceStyle.MINIMAL -> {
                val x = if (isEditorialLeft) editorialLeftX else canvasWidth / 2f
                canvas.drawText(refText, x, anchorY + 34f * s, refPaint)
            }
            VerseImageReferenceStyle.TOP_BADGE -> {
                if (isEditorialLeft) {
                    canvas.drawText(refText, editorialLeftX, anchorY, refPaint)
                    canvas.drawLine(editorialLeftX, anchorY + 18f * s, editorialLeftX + 110f * s, anchorY + 18f * s, dividerPaint)
                } else {
                    canvas.drawText(refText, canvasWidth / 2f, anchorY, refPaint)
                    canvas.drawLine(
                        canvasWidth / 2f - 70f * s,
                        anchorY + 18f * s,
                        canvasWidth / 2f + 70f * s,
                        anchorY + 18f * s,
                        dividerPaint
                    )
                }
            }
            VerseImageReferenceStyle.SIDE_SIGNATURE -> {
                val x = if (isEditorialLeft) editorialLeftX else canvasWidth - 148f * s
                canvas.drawText(refText, x, anchorY + 38f * s, refPaint)
            }
        }
    }

    internal fun drawEditorialOrnament(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        ornamentStyle: VerseImageOrnamentStyle,
        accentColor: Int,
        s: Float
    ) {
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f * s
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = withAlpha(accentColor, 200)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = withAlpha(accentColor, 185)
        }

        when (ornamentStyle) {
            VerseImageOrnamentStyle.NONE -> Unit
            VerseImageOrnamentStyle.DISCREET_CROSS -> {
                val top = centerY - 18f * s
                val bottom = centerY + 22f * s
                val barY = centerY - 5f * s
                val halfArm = 13f * s
                canvas.drawLine(centerX, top, centerX, bottom, strokePaint)
                canvas.drawLine(centerX - halfArm, barY, centerX + halfArm, barY, strokePaint)
            }
            VerseImageOrnamentStyle.BOTANICAL_BRANCH -> {
                // Haste central horizontal curva com pequenas folhas simétricas
                val stemSpan = 34f * s
                canvas.drawLine(centerX - stemSpan, centerY + 2f * s, centerX + stemSpan, centerY + 2f * s, strokePaint)
                val leafOffsets = listOf(-18f * s, 0f, 18f * s)
                leafOffsets.forEachIndexed { idx, dx ->
                    val leafSize = if (idx == 1) 9f * s else 7.5f * s
                    val upLeaf = Path().apply {
                        moveTo(centerX + dx, centerY + 2f * s)
                        quadTo(centerX + dx - leafSize * 0.4f, centerY - leafSize, centerX + dx + leafSize, centerY - leafSize * 1.1f)
                        quadTo(centerX + dx + leafSize * 0.6f, centerY - leafSize * 0.2f, centerX + dx, centerY + 2f * s)
                    }
                    canvas.drawPath(upLeaf, fillPaint)
                }
                canvas.drawCircle(centerX, centerY + 2f * s, 3f * s, fillPaint)
            }
            VerseImageOrnamentStyle.STAR_LIGHT -> {
                val rOuter = 17f * s
                val rInner = 4.5f * s
                val starPath = Path().apply {
                    moveTo(centerX, centerY - rOuter)
                    lineTo(centerX + rInner, centerY - rInner)
                    lineTo(centerX + rOuter, centerY)
                    lineTo(centerX + rInner, centerY + rInner)
                    lineTo(centerX, centerY + rOuter)
                    lineTo(centerX - rInner, centerY + rInner)
                    lineTo(centerX - rOuter, centerY)
                    lineTo(centerX - rInner, centerY - rInner)
                    close()
                }
                canvas.drawPath(starPath, fillPaint)
                canvas.drawCircle(centerX - 24f * s, centerY, 2.2f * s, fillPaint)
                canvas.drawCircle(centerX + 24f * s, centerY, 2.2f * s, fillPaint)
            }
            VerseImageOrnamentStyle.EMET_SEAL -> {
                val r = 16f * s
                val diamond = Path().apply {
                    moveTo(centerX, centerY - r)
                    lineTo(centerX + r, centerY)
                    lineTo(centerX, centerY + r)
                    lineTo(centerX - r, centerY)
                    close()
                }
                canvas.drawPath(diamond, strokePaint)
                canvas.drawCircle(centerX, centerY, 4.2f * s, fillPaint)
                canvas.drawLine(centerX - 34f * s, centerY, centerX - 22f * s, centerY, strokePaint)
                canvas.drawLine(centerX + 22f * s, centerY, centerX + 34f * s, centerY, strokePaint)
            }
        }
    }

    internal fun drawAtmosphericTexture(
        canvas: Canvas,
        width: Int,
        height: Int,
        textureStyle: VerseImageTextureStyle,
        accentColor: Int,
        isDark: Boolean,
        s: Float
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        when (textureStyle) {
            VerseImageTextureStyle.NONE -> Unit
            VerseImageTextureStyle.VIGNETTE -> {
                val centerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w * 0.5f,
                        h * 0.42f,
                        max(w, h) * 0.68f,
                        if (isDark) withAlpha(accentColor, 26) else Color.argb(24, 255, 255, 255),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, centerGlow)

                val edgeShade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w * 0.5f,
                        h * 0.5f,
                        max(w, h) * 0.72f,
                        Color.TRANSPARENT,
                        if (isDark) Color.argb(120, 0, 0, 0) else Color.argb(42, 65, 45, 20),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, edgeShade)
            }
            VerseImageTextureStyle.PAPER_GRAIN -> {
                val fiberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.2f * s
                    color = if (isDark) Color.argb(16, 255, 255, 255) else Color.argb(22, 110, 82, 48)
                }
                var seed = 48271L
                fun nextFloat(): Float {
                    seed = (seed * 1664525L + 1013904223L) and 0xFFFFFFFFL
                    return (seed and 0xFFFFL).toFloat() / 65535f
                }
                repeat(95) {
                    val x = nextFloat() * w
                    val y = nextFloat() * h
                    val len = (24f + nextFloat() * 72f) * s
                    val dy = (nextFloat() - 0.5f) * 8f * s
                    canvas.drawLine(x, y, x + len, y + dy, fiberPaint)
                }
                val speckPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = if (isDark) Color.argb(18, 255, 248, 232) else Color.argb(24, 92, 68, 36)
                }
                repeat(420) {
                    val cx = nextFloat() * w
                    val cy = nextFloat() * h
                    val r = (0.7f + nextFloat() * 1.4f) * s
                    canvas.drawCircle(cx, cy, r, speckPaint)
                }
            }
            VerseImageTextureStyle.SACRED_HALO -> {
                val cx = w * 0.5f
                val cy = h * 0.44f
                val haloGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx,
                        cy,
                        w * 0.56f,
                        withAlpha(accentColor, if (isDark) 40 else 28),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, haloGlow)

                val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.8f * s
                    color = withAlpha(accentColor, if (isDark) 52 else 46)
                }
                canvas.drawCircle(cx, cy, w * 0.34f, ringPaint)
                ringPaint.strokeWidth = 1.1f * s
                ringPaint.color = withAlpha(accentColor, if (isDark) 32 else 28)
                canvas.drawCircle(cx, cy, w * 0.41f, ringPaint)

                val archLeft = w * 0.14f
                val archRight = w * 0.86f
                val archTop = h * 0.12f
                val archBottom = h * 0.88f
                canvas.drawRoundRect(
                    RectF(archLeft, archTop, archRight, archBottom),
                    (archRight - archLeft) * 0.5f,
                    (archRight - archLeft) * 0.5f,
                    ringPaint
                )
            }
            VerseImageTextureStyle.SOFT_SUNBEAM -> {
                val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f,
                        0f,
                        w * 0.78f,
                        h * 0.75f,
                        if (isDark) withAlpha(accentColor, 46) else Color.argb(65, 255, 255, 255),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, beamPaint)

                val secondaryBeam = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = if (isDark) withAlpha(accentColor, 14) else Color.argb(26, 255, 255, 255)
                }
                val ray1 = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w * 0.42f, 0f)
                    lineTo(w * 0.92f, h * 0.88f)
                    lineTo(w * 0.58f, h)
                    close()
                }
                canvas.drawPath(ray1, secondaryBeam)
            }
            VerseImageTextureStyle.SACRED_GEOMETRY -> {
                val geoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.3f * s
                    color = withAlpha(accentColor, if (isDark) 30 else 28)
                }
                val cx = w * 0.5f
                val cy = h * 0.48f
                val r1 = w * 0.36f
                val r2 = w * 0.25f
                canvas.drawCircle(cx, cy, r1, geoPaint)
                canvas.drawCircle(cx, cy, r2, geoPaint)

                // Octagrama / losangos sutis
                for (angleDeg in listOf(0.0, 45.0)) {
                    val rad = Math.toRadians(angleDeg)
                    val pts = FloatArray(8)
                    for (k in 0 until 4) {
                        val a = rad + Math.PI * 0.5 * k
                        pts[k * 2] = cx + (r1 * cos(a)).toFloat()
                        pts[k * 2 + 1] = cy + (r1 * sin(a)).toFloat()
                    }
                    val p = Path().apply {
                        moveTo(pts[0], pts[1])
                        lineTo(pts[2], pts[3])
                        lineTo(pts[4], pts[5])
                        lineTo(pts[6], pts[7])
                        close()
                    }
                    canvas.drawPath(p, geoPaint)
                }
            }
            VerseImageTextureStyle.BOTANICAL_SILHOUETTE -> {
                val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.4f * s
                    strokeCap = Paint.Cap.ROUND
                    color = withAlpha(accentColor, if (isDark) 42 else 46)
                }
                val leafFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = withAlpha(accentColor, if (isDark) 24 else 28)
                }

                // Ramo delicado no canto superior direito
                val trStem = Path().apply {
                    moveTo(w * 0.96f, h * 0.04f)
                    quadTo(w * 0.78f, h * 0.14f, w * 0.72f, h * 0.25f)
                }
                canvas.drawPath(trStem, stemPaint)
                listOf(
                    Triple(w * 0.87f, h * 0.09f, -25f),
                    Triple(w * 0.81f, h * 0.15f, 35f),
                    Triple(w * 0.75f, h * 0.21f, -35f)
                ).forEach { (lx, ly, rot) ->
                    canvas.save()
                    canvas.rotate(rot, lx, ly)
                    canvas.drawOval(RectF(lx - 22f * s, ly - 9f * s, lx + 22f * s, ly + 9f * s), leafFill)
                    canvas.restore()
                }

                // Ramo espelhado no canto inferior esquerdo
                val blStem = Path().apply {
                    moveTo(w * 0.04f, h * 0.96f)
                    quadTo(w * 0.22f, h * 0.86f, w * 0.28f, h * 0.75f)
                }
                canvas.drawPath(blStem, stemPaint)
                listOf(
                    Triple(w * 0.13f, h * 0.91f, -25f),
                    Triple(w * 0.19f, h * 0.85f, 35f),
                    Triple(w * 0.25f, h * 0.79f, -35f)
                ).forEach { (lx, ly, rot) ->
                    canvas.save()
                    canvas.rotate(rot, lx, ly)
                    canvas.drawOval(RectF(lx - 22f * s, ly - 9f * s, lx + 22f * s, ly + 9f * s), leafFill)
                    canvas.restore()
                }
            }
            VerseImageTextureStyle.BORDER_GLOW -> {
                val glowStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 28f * s
                    color = withAlpha(accentColor, if (isDark) 24 else 22)
                }
                canvas.drawRoundRect(
                    RectF(28f * s, 28f * s, w - 28f * s, h - 28f * s),
                    42f * s,
                    42f * s,
                    glowStroke
                )
                glowStroke.strokeWidth = 10f * s
                glowStroke.color = withAlpha(accentColor, if (isDark) 38 else 32)
                canvas.drawRoundRect(
                    RectF(28f * s, 28f * s, w - 28f * s, h - 28f * s),
                    42f * s,
                    42f * s,
                    glowStroke
                )
            }
            VerseImageTextureStyle.CELESTIAL_LIGHT -> {
                val topCrest = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w * 0.5f,
                        -h * 0.04f,
                        h * 0.62f,
                        if (isDark) withAlpha(accentColor, 82) else Color.argb(110, 255, 255, 245),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, topCrest)

                val shaftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        w * 0.5f,
                        0f,
                        w * 0.5f,
                        h * 0.80f,
                        if (isDark) Color.argb(38, 255, 248, 224) else Color.argb(65, 255, 255, 255),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                val cone = Path().apply {
                    moveTo(w * 0.34f, 0f)
                    lineTo(w * 0.66f, 0f)
                    lineTo(w * 0.96f, h * 0.85f)
                    lineTo(w * 0.04f, h * 0.85f)
                    close()
                }
                canvas.drawPath(cone, shaftPaint)
            }
            VerseImageTextureStyle.SOFT_MIST -> {
                val mistBase = if (isDark) Color.argb(32, 232, 240, 255) else Color.argb(72, 255, 255, 255)
                val accentMist = withAlpha(accentColor, if (isDark) 26 else 22)
                val clouds = listOf(
                    Triple(w * 0.25f, h * 0.78f, w * 0.58f to mistBase),
                    Triple(w * 0.78f, h * 0.72f, w * 0.52f to accentMist),
                    Triple(w * 0.50f, h * 0.90f, w * 0.75f to mistBase),
                    Triple(w * 0.16f, h * 0.30f, w * 0.44f to accentMist)
                )
                clouds.forEach { (cx, cy, pair) ->
                    val (rad, col) = pair
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            cx,
                            cy,
                            rad,
                            col,
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, p)
                }
            }
            VerseImageTextureStyle.GOLDEN_DUST -> {
                val warmAmbient = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w * 0.5f,
                        h * 0.52f,
                        max(w, h) * 0.65f,
                        withAlpha(accentColor, if (isDark) 24 else 18),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, warmAmbient)

                var seed = 918273L
                fun nextF(): Float {
                    seed = (seed * 1664525L + 1013904223L) and 0xFFFFFFFFL
                    return (seed and 0xFFFFL).toFloat() / 65535f
                }
                repeat(46) { idx ->
                    val px = (0.06f + nextF() * 0.88f) * w
                    val py = (0.06f + nextF() * 0.88f) * h
                    val r = (if (idx % 5 == 0) 9f + nextF() * 14f else 2f + nextF() * 5.5f) * s
                    val alpha = if (idx % 5 == 0) (if (isDark) 34 else 28) else (if (isDark) 82 else 64)
                    val bokehPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            px,
                            py,
                            r * 2.1f,
                            withAlpha(accentColor, alpha),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(px, py, r * 2.1f, bokehPaint)
                }
            }
            VerseImageTextureStyle.AGED_PARCHMENT -> {
                val edgeBurn = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w * 0.5f,
                        h * 0.5f,
                        max(w, h) * 0.72f,
                        Color.TRANSPARENT,
                        if (isDark) Color.argb(95, 18, 10, 4) else Color.argb(66, 134, 96, 48),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, edgeBurn)

                val strataPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.4f * s
                    color = if (isDark) Color.argb(14, 245, 224, 185) else Color.argb(24, 128, 86, 42)
                }
                var seed = 55317L
                fun nextF(): Float {
                    seed = (seed * 1664525L + 1013904223L) and 0xFFFFFFFFL
                    return (seed and 0xFFFFL).toFloat() / 65535f
                }
                repeat(48) {
                    val y = nextF() * h
                    val xStart = nextF() * w * 0.4f
                    val len = (0.25f + nextF() * 0.55f) * w
                    canvas.drawLine(xStart, y, (xStart + len).coerceAtMost(w), y + (nextF() - 0.5f) * 6f * s, strataPaint)
                }
                val blotchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = if (isDark) Color.argb(14, 210, 172, 118) else Color.argb(18, 146, 104, 52)
                }
                repeat(16) {
                    val bx = nextF() * w
                    val by = nextF() * h
                    val br = (18f + nextF() * 44f) * s
                    canvas.drawCircle(bx, by, br, blotchPaint)
                }
            }
            VerseImageTextureStyle.FINE_LINEN -> {
                val threadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1f * s
                    color = if (isDark) Color.argb(14, 255, 255, 255) else Color.argb(18, 90, 74, 52)
                }
                val step = 18f * s
                var x = 0f
                while (x <= w) {
                    canvas.drawLine(x, 0f, x, h, threadPaint)
                    x += step
                }
                var y = 0f
                while (y <= h) {
                    canvas.drawLine(0f, y, w, y, threadPaint)
                    y += step
                }
            }
            VerseImageTextureStyle.SUBTLE_MARBLE -> {
                val veinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                }
                val veins = listOf(
                    Triple(0.05f, 0.22f, 2.8f),
                    Triple(0.18f, 0.58f, 1.8f),
                    Triple(0.02f, 0.80f, 2.3f),
                    Triple(0.45f, 0.12f, 1.5f)
                )
                veins.forEachIndexed { idx, (sxFactor, syFactor, thickness) ->
                    veinPaint.strokeWidth = thickness * s
                    veinPaint.color = if (idx % 2 == 0) {
                        withAlpha(accentColor, if (isDark) 28 else 32)
                    } else {
                        if (isDark) Color.argb(20, 255, 255, 255) else Color.argb(24, 120, 110, 96)
                    }
                    val p = Path().apply {
                        moveTo(w * sxFactor, h * syFactor)
                        cubicTo(
                            w * (sxFactor + 0.28f),
                            h * (syFactor - 0.12f),
                            w * (sxFactor + 0.52f),
                            h * (syFactor + 0.18f),
                            w * (sxFactor + 0.92f).coerceAtMost(w),
                            h * (syFactor - 0.08f)
                        )
                    }
                    canvas.drawPath(p, veinPaint)
                }
            }
            VerseImageTextureStyle.SOFT_AURORA -> {
                val ribbon1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f,
                        h * 0.08f,
                        w,
                        h * 0.45f,
                        intArrayOf(
                            Color.TRANSPARENT,
                            withAlpha(accentColor, if (isDark) 48 else 40),
                            if (isDark) Color.argb(38, 94, 234, 212) else Color.argb(32, 120, 180, 240),
                            Color.TRANSPARENT
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                val wave1 = Path().apply {
                    moveTo(0f, h * 0.14f)
                    cubicTo(w * 0.30f, h * 0.04f, w * 0.65f, h * 0.32f, w, h * 0.16f)
                    lineTo(w, h * 0.44f)
                    cubicTo(w * 0.68f, h * 0.56f, w * 0.32f, h * 0.28f, 0f, h * 0.40f)
                    close()
                }
                canvas.drawPath(wave1, ribbon1)

                val ribbon2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        w,
                        h * 0.55f,
                        0f,
                        h * 0.92f,
                        Color.TRANSPARENT,
                        withAlpha(accentColor, if (isDark) 32 else 24),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, h * 0.52f, w, h, ribbon2)
            }
            VerseImageTextureStyle.LIGHT_PRISM -> {
                val bandColors = listOf(
                    withAlpha(accentColor, if (isDark) 26 else 24),
                    if (isDark) Color.argb(18, 255, 255, 255) else Color.argb(36, 255, 255, 255),
                    withAlpha(accentColor, if (isDark) 16 else 18)
                )
                val offsets = listOf(-0.15f, 0.14f, 0.46f)
                offsets.forEachIndexed { idx, xOff ->
                    val prismPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        color = bandColors[idx]
                    }
                    val band = Path().apply {
                        moveTo(w * xOff, 0f)
                        lineTo(w * (xOff + 0.22f), 0f)
                        lineTo(w * (xOff + 0.76f), h)
                        lineTo(w * (xOff + 0.50f), h)
                        close()
                    }
                    canvas.drawPath(band, prismPaint)
                }
            }
            VerseImageTextureStyle.STAINED_GLASS -> {
                val leadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2f * s
                    color = withAlpha(accentColor, if (isDark) 34 else 38)
                }
                val paneFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = withAlpha(accentColor, if (isDark) 16 else 14)
                }
                val cx = w * 0.5f
                val cy = h * 0.34f
                val outerR = w * 0.42f
                canvas.drawCircle(cx, cy, outerR, paneFill)
                canvas.drawCircle(cx, cy, outerR, leadPaint)
                canvas.drawCircle(cx, cy, outerR * 0.62f, leadPaint)
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    canvas.drawLine(
                        cx + (outerR * 0.22f * cos(angle)).toFloat(),
                        cy + (outerR * 0.22f * sin(angle)).toFloat(),
                        cx + (outerR * cos(angle)).toFloat(),
                        cy + (outerR * sin(angle)).toFloat(),
                        leadPaint
                    )
                }
                canvas.drawLine(w * 0.14f, h * 0.76f, w * 0.86f, h * 0.76f, leadPaint)
            }
            VerseImageTextureStyle.STARRY_NIGHT -> {
                var seed = 202612L
                fun nextF(): Float {
                    seed = (seed * 1664525L + 1013904223L) and 0xFFFFFFFFL
                    return (seed and 0xFFFFL).toFloat() / 65535f
                }
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                }
                repeat(55) { idx ->
                    val sx = (0.06f + nextF() * 0.88f) * w
                    val sy = (0.05f + nextF() * 0.86f) * h
                    val r = (1.2f + nextF() * 2.3f) * s
                    dotPaint.color = if (idx % 3 == 0) {
                        withAlpha(accentColor, if (isDark) 115 else 95)
                    } else {
                        if (isDark) Color.argb(95, 245, 250, 255) else Color.argb(85, 110, 92, 62)
                    }
                    canvas.drawCircle(sx, sy, r, dotPaint)

                    if (idx % 9 == 0) {
                        val rOut = 9f * s
                        val rIn = 2.1f * s
                        val star = Path().apply {
                            moveTo(sx, sy - rOut)
                            lineTo(sx + rIn, sy - rIn)
                            lineTo(sx + rOut, sy)
                            lineTo(sx + rIn, sy + rIn)
                            lineTo(sx, sy + rOut)
                            lineTo(sx - rIn, sy + rIn)
                            lineTo(sx - rOut, sy)
                            lineTo(sx - rIn, sy - rIn)
                            close()
                        }
                        canvas.drawPath(star, dotPaint)
                    }
                }
            }
        }
    }

    internal fun drawDecorativeFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        frameStyle: VerseImageFrameStyle,
        accentColor: Int,
        s: Float
    ) {
        when (frameStyle) {
            VerseImageFrameStyle.NONE -> Unit
            VerseImageFrameStyle.THIN -> {
                val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.5f * s
                    color = withAlpha(accentColor, 85)
                }
                val m = 54f * s
                canvas.drawRoundRect(
                    RectF(m, m, width - m, height - m),
                    36f * s,
                    36f * s,
                    framePaint
                )
            }
            VerseImageFrameStyle.DOUBLE -> {
                val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f * s
                    color = withAlpha(accentColor, 105)
                }
                val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.6f * s
                    color = withAlpha(accentColor, 70)
                }
                val m1 = 48f * s
                val m2 = 64f * s
                canvas.drawRoundRect(RectF(m1, m1, width - m1, height - m1), 38f * s, 38f * s, outerPaint)
                canvas.drawRoundRect(RectF(m2, m2, width - m2, height - m2), 30f * s, 30f * s, innerPaint)
            }
            VerseImageFrameStyle.CORNERS -> {
                val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4.2f * s
                    strokeCap = Paint.Cap.ROUND
                    color = withAlpha(accentColor, 155)
                }
                val thinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.5f * s
                    color = withAlpha(accentColor, 55)
                }
                val m = 54f * s
                val arm = 88f * s
                canvas.drawRect(m + 8f * s, m + 8f * s, width - m - 8f * s, height - m - 8f * s, thinPaint)

                canvas.drawLine(m, m + arm, m, m, cornerPaint)
                canvas.drawLine(m, m, m + arm, m, cornerPaint)
                canvas.drawLine(width - m - arm, m, width - m, m, cornerPaint)
                canvas.drawLine(width - m, m, width - m, m + arm, cornerPaint)
                canvas.drawLine(m, height - m - arm, m, height - m, cornerPaint)
                canvas.drawLine(m, height - m, m + arm, height - m, cornerPaint)
                canvas.drawLine(width - m - arm, height - m, width - m, height - m, cornerPaint)
                canvas.drawLine(width - m, height - m - arm, width - m, height - m, cornerPaint)
            }
            VerseImageFrameStyle.SACRED_ARCH -> {
                val archPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.6f * s
                    color = withAlpha(accentColor, 115)
                }
                val m = 60f * s
                val archRect = RectF(m, m, width - m, height - m)
                val topRadius = (width - 2 * m) * 0.45f
                val path = Path().apply {
                    moveTo(archRect.left, archRect.bottom - 24f * s)
                    lineTo(archRect.left, archRect.top + topRadius)
                    arcTo(
                        RectF(archRect.left, archRect.top, archRect.right, archRect.top + topRadius * 2f),
                        180f,
                        180f,
                        false
                    )
                    lineTo(archRect.right, archRect.bottom - 24f * s)
                    quadTo(archRect.right, archRect.bottom, archRect.right - 24f * s, archRect.bottom)
                    lineTo(archRect.left + 24f * s, archRect.bottom)
                    quadTo(archRect.left, archRect.bottom, archRect.left, archRect.bottom - 24f * s)
                    close()
                }
                canvas.drawPath(path, archPaint)
            }
            VerseImageFrameStyle.ORNATE_DOTS -> {
                val m = 58f * s
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2f * s
                    color = withAlpha(accentColor, 90)
                }
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = withAlpha(accentColor, 175)
                }
                canvas.drawRect(m, m, width - m, height - m, linePaint)
                val corners = listOf(
                    m to m,
                    (width - m) to m,
                    m to (height - m),
                    (width - m) to (height - m)
                )
                corners.forEach { (cx, cy) ->
                    canvas.drawCircle(cx, cy, 6.5f * s, dotPaint)
                }
                // Pontos centrais nas bordas superior e inferior
                canvas.drawCircle(width / 2f, m, 5f * s, dotPaint)
                canvas.drawCircle(width / 2f, height - m, 5f * s, dotPaint)
            }
            VerseImageFrameStyle.BOTANICAL_WREATH -> {
                val m = 54f * s
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.8f * s
                    color = withAlpha(accentColor, 78)
                }
                val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = withAlpha(accentColor, 145)
                }
                canvas.drawRoundRect(RectF(m, m, width - m, height - m), 32f * s, 32f * s, linePaint)
                val corners = listOf(
                    Triple(m + 20f * s, m + 20f * s, -45f),
                    Triple(width - m - 20f * s, m + 20f * s, 45f),
                    Triple(m + 20f * s, height - m - 20f * s, 45f),
                    Triple(width - m - 20f * s, height - m - 20f * s, -45f)
                )
                corners.forEach { (cx, cy, angle) ->
                    canvas.save()
                    canvas.rotate(angle, cx, cy)
                    canvas.drawOval(RectF(cx - 14f * s, cy - 5.5f * s, cx + 14f * s, cy + 5.5f * s), leafPaint)
                    canvas.restore()
                }
            }
            VerseImageFrameStyle.MINIMAL_ACCENT -> {
                val accentBar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = withAlpha(accentColor, 155)
                }
                val barTop = height * 0.14f
                val barBottom = height * 0.86f
                val m = 48f * s
                canvas.drawRoundRect(RectF(m, barTop, m + 6f * s, barBottom), 3f * s, 3f * s, accentBar)
                canvas.drawRoundRect(RectF(width - m - 6f * s, barTop, width - m, barBottom), 3f * s, 3f * s, accentBar)
            }
        }
    }

    private fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        if (srcHeight > reqHeight || srcWidth > reqWidth) {
            val halfHeight = srcHeight / 2
            val halfWidth = srcWidth / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun readExifOrientation(context: Context, uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun drawCustomPhotoBackground(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        uri: Uri,
        dimAlpha: Float
    ): Boolean {
        var decodedBitmap: Bitmap? = null
        var orientedBitmap: Bitmap? = null
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) return false

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(origW, origH, width, height)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            decodedBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return false

            val orientation = readExifOrientation(context, uri)
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
            }
            val activeBitmap = if (!matrix.isIdentity) {
                orientedBitmap = Bitmap.createBitmap(
                    decodedBitmap,
                    0,
                    0,
                    decodedBitmap.width,
                    decodedBitmap.height,
                    matrix,
                    true
                )
                orientedBitmap
            } else {
                decodedBitmap
            }

            val srcW = activeBitmap.width.toFloat()
            val srcH = activeBitmap.height.toFloat()
            if (srcW <= 0f || srcH <= 0f) return false

            val scale = max(width / srcW, height / srcH)
            val scaledW = srcW * scale
            val scaledH = srcH * scale
            val left = (width - scaledW) / 2f
            val top = (height - scaledH) / 2f

            val destRect = RectF(left, top, left + scaledW, top + scaledH)
            val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(activeBitmap, null, destRect, bitmapPaint)

            val alphaInt = (dimAlpha.coerceIn(0f, 0.90f) * 255).toInt()
            val dimPaint = Paint().apply {
                style = Paint.Style.FILL
                color = Color.argb(alphaInt, 8, 10, 15)
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dimPaint)
            true
        } catch (_: Throwable) {
            false
        } finally {
            if (orientedBitmap != null && orientedBitmap != decodedBitmap && !orientedBitmap.isRecycled) {
                orientedBitmap.recycle()
            }
            if (decodedBitmap != null && !decodedBitmap.isRecycled) {
                decodedBitmap.recycle()
            }
        }
    }

    internal fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(
            alpha.coerceIn(0, 255),
            Color.red(color),
            Color.green(color),
            Color.blue(color)
        )
    }

    /**
     * Salva a imagem em Ultra HD (9:16, 4:5 ou 1:1) diretamente na Galeria (Pictures/Emet)
     * usando MediaStore sem solicitar permissões invasivas no Android 10+ (API 29+).
     */
    suspend fun saveVerseImageToGallery(context: Context, config: VerseImageConfig): Result<String> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = renderVerseBitmap(context, config, previewMode = false)
                var insertedUri: Uri? = null
                try {
                    val fileName = "emet_${config.aspectRatio.fileTag}_${System.currentTimeMillis()}.png"
                    val resolver = context.contentResolver
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Emet")
                            put(MediaStore.Images.Media.IS_PENDING, 1)
                        }
                    }
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("Não foi possível criar arquivo na galeria.")
                    insertedUri = uri

                    resolver.openOutputStream(uri)?.use { out ->
                        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                            "Falha ao gravar PNG na galeria."
                        }
                        out.flush()
                    } ?: error("Falha ao abrir fluxo de saída na galeria.")

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                    }
                    insertedUri = null
                    "Imagem (${config.aspectRatio.badge}) salva na Galeria (Pictures/Emet)!"
                } catch (err: Throwable) {
                    insertedUri?.let { orphan ->
                        runCatching { context.contentResolver.delete(orphan, null, null) }
                    }
                    throw err
                } finally {
                    if (!bitmap.isRecycled) {
                        bitmap.recycle()
                    }
                }
            }
        }
    }

    /**
     * Fallback SAF sem permissões para Android 7–9 (API 24–28): grava o PNG no URI escolhido pelo usuário.
     */
    suspend fun saveVerseImageToUri(context: Context, uri: Uri, config: VerseImageConfig): Result<String> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = renderVerseBitmap(context, config, previewMode = false)
                try {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                            "Falha ao gravar PNG."
                        }
                        out.flush()
                    } ?: error("Não foi possível gravar o arquivo escolhido.")
                    "Imagem (${config.aspectRatio.badge}) salva com sucesso!"
                } finally {
                    if (!bitmap.isRecycled) {
                        bitmap.recycle()
                    }
                }
            }
        }
    }

    suspend fun shareVerseImage(context: Context, config: VerseImageConfig): Result<Unit> {
        return runCatching {
            val uri = withContext(Dispatchers.IO) {
                val bitmap = renderVerseBitmap(context, config, previewMode = false)
                try {
                    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                    exportDir.listFiles()?.filter { it.name.startsWith("emet_story_") || it.name.startsWith("emet_card_") }?.forEach {
                        runCatching { it.delete() }
                    }
                    val outFile = File(exportDir, "emet_card_${config.aspectRatio.fileTag}_${System.currentTimeMillis()}.png")
                    FileOutputStream(outFile).use { out ->
                        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                            "Falha ao preparar imagem para compartilhamento."
                        }
                        out.flush()
                    }
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        outFile
                    )
                } finally {
                    if (!bitmap.isRecycled) {
                        bitmap.recycle()
                    }
                }
            }

            val shareBodyText = if (config.contentMode == VerseImageContentMode.MINI_OUTLINE) {
                buildString {
                    if (config.miniOutlineTitle.isNotBlank()) appendLine(config.miniOutlineTitle.trim())
                    if (config.miniOutlineBody.isNotBlank()) appendLine(config.miniOutlineBody.trim())
                    append("Base: ${config.referenceText} (${config.translationCode})")
                }
            } else {
                "“${config.verseText}” — ${config.referenceText} (${config.translationCode})"
            }
            val chooserTitle = if (config.contentMode == VerseImageContentMode.MINI_OUTLINE) {
                "Compartilhar mini esboço como imagem (${config.aspectRatio.badge})"
            } else {
                "Compartilhar versículo como imagem (${config.aspectRatio.badge})"
            }

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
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
}

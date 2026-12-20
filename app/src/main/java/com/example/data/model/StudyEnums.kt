package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.HighlightApplicationAccent
import com.example.ui.theme.HighlightApplicationBg
import com.example.ui.theme.HighlightDoctrineAccent
import com.example.ui.theme.HighlightDoctrineBg
import com.example.ui.theme.HighlightKeywordAccent
import com.example.ui.theme.HighlightKeywordBg
import com.example.ui.theme.HighlightPromiseAccent
import com.example.ui.theme.HighlightPromiseBg
import com.example.ui.theme.HighlightProphecyAccent
import com.example.ui.theme.HighlightProphecyBg
import com.example.ui.theme.HighlightWarningAccent
import com.example.ui.theme.HighlightWarningBg

enum class ReadingMode(val label: String) {
    READING("Leitura"),
    INTERLINEAR("Interlinear"),
    PARALLEL("Paralelo")
}

enum class ReaderFontStyle(val id: String, val label: String, val description: String) {
    NEWSREADER("NEWSREADER", "Editorial", "Newsreader clássica"),
    LITERATA("LITERATA", "Literária", "Literata para leitura longa"),
    SANS_CLEAN("SANS_CLEAN", "Moderna", "Plus Jakarta sem serifa");

    companion object {
        fun fromId(id: String?): ReaderFontStyle =
            entries.firstOrNull { it.id == id } ?: NEWSREADER
    }
}

enum class ReaderLineSpacing(val id: String, val label: String, val multiplier: Float) {
    COMPACT("COMPACT", "Compacta", 1.38f),
    COMFORTABLE("COMFORTABLE", "Confortável", 1.56f),
    RELAXED("RELAXED", "Ampla", 1.78f);

    companion object {
        fun fromId(id: String?): ReaderLineSpacing =
            entries.firstOrNull { it.id == id } ?: COMFORTABLE
    }
}

enum class ReaderTextAlignment(val id: String, val label: String) {
    START("START", "À esquerda"),
    JUSTIFY("JUSTIFY", "Justificado");

    companion object {
        fun fromId(id: String?): ReaderTextAlignment =
            entries.firstOrNull { it.id == id } ?: START
    }
}

enum class ReaderHorizontalMargin(val id: String, val label: String, val horizontalDp: Int) {
    NARROW("NARROW", "Estreita", 12),
    MEDIUM("MEDIUM", "Média", 18),
    WIDE("WIDE", "Ampla", 26);

    companion object {
        fun fromId(id: String?): ReaderHorizontalMargin =
            entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class ReaderLayoutStyle(val id: String, val label: String, val description: String) {
    CARDS("CARDS", "Cartões", "Versículos em cartões de estudo"),
    CLEAN_VERSES("CLEAN_VERSES", "Limpo", "Visual leve sem bordas pesadas"),
    CONTINUOUS_PROSE("CONTINUOUS_PROSE", "Prosa", "Texto contínuo como Bíblia impressa");

    companion object {
        fun fromId(id: String?): ReaderLayoutStyle =
            entries.firstOrNull { it.id == id } ?: CLEAN_VERSES
    }
}

enum class PulpitViewMode(val label: String) {
    CONTINUOUS_SCROLL("Rolagem"),
    SECTION_CARDS("Cartões")
}

enum class EmetAppTheme(
    val id: String,
    val label: String,
    val description: String,
    val isLight: Boolean,
    val previewBg: Color,
    val previewAccent: Color,
    val previewText: Color
) {
    NOCTURNAL(
        id = "NOCTURNAL",
        label = "Noturno Focado",
        description = "Obsidiana suave com ouro âmbar",
        isLight = false,
        previewBg = com.example.ui.theme.ObsidianBg,
        previewAccent = com.example.ui.theme.AmberGoldPrimary,
        previewText = com.example.ui.theme.WarmIvoryText
    ),
    AMOLED(
        id = "AMOLED",
        label = "Preto AMOLED",
        description = "Preto puro para economia e contraste máximo",
        isLight = false,
        previewBg = com.example.ui.theme.AmoledBg,
        previewAccent = com.example.ui.theme.AmoledAmberPrimary,
        previewText = com.example.ui.theme.AmoledIvoryText
    ),
    SEPIA(
        id = "SEPIA",
        label = "Pergaminho Sépia",
        description = "Papel clássico aquecido para leitura diurna",
        isLight = true,
        previewBg = com.example.ui.theme.SepiaBg,
        previewAccent = com.example.ui.theme.SepiaBronzePrimary,
        previewText = com.example.ui.theme.SepiaInkText
    ),
    PAPER_LIGHT(
        id = "PAPER_LIGHT",
        label = "Papel Claro Clássico",
        description = "Editorial branco suave com tinta grafite e azul-marinho",
        isLight = true,
        previewBg = com.example.ui.theme.PaperBg,
        previewAccent = com.example.ui.theme.PaperNavyPrimary,
        previewText = com.example.ui.theme.PaperInkText
    ),
    FOREST_NIGHT(
        id = "FOREST_NIGHT",
        label = "Verde Floresta",
        description = "Pinho noturno profundo com ouro-oliva descansado",
        isLight = false,
        previewBg = com.example.ui.theme.ForestBg,
        previewAccent = com.example.ui.theme.ForestGoldPrimary,
        previewText = com.example.ui.theme.ForestIvoryText
    ),
    MIDNIGHT_SAPPHIRE(
        id = "MIDNIGHT_SAPPHIRE",
        label = "Safira Meia-Noite",
        description = "Azul-noite profundo com destaque celeste e ouro",
        isLight = false,
        previewBg = com.example.ui.theme.SapphireBg,
        previewAccent = com.example.ui.theme.SapphireSkyPrimary,
        previewText = com.example.ui.theme.SapphireIceText
    ),
    CLASSIC_BURGUNDY(
        id = "CLASSIC_BURGUNDY",
        label = "Borgonha Clássico",
        description = "Inspirado em Bíblias encadernadas em couro e ouro velho",
        isLight = false,
        previewBg = com.example.ui.theme.BurgundyBg,
        previewAccent = com.example.ui.theme.BurgundyGoldPrimary,
        previewText = com.example.ui.theme.BurgundyCreamText
    );

    companion object {
        fun fromId(id: String?): EmetAppTheme =
            entries.firstOrNull { it.id == id } ?: SEPIA
    }
}

enum class NotebookExportScope(val label: String) {
    ALL("Tudo"),
    NOTES_ONLY("Apenas Anotações"),
    HIGHLIGHTS_ONLY("Apenas Destaques")
}

enum class HighlightTheme(
    val id: String,
    val label: String,
    val description: String,
    val backgroundColor: Color,
    val accentColor: Color
) {
    PROMESSA(
        id = "PROMESSA",
        label = "Promessa",
        description = "Promessas e alianças divinas",
        backgroundColor = HighlightPromiseBg,
        accentColor = HighlightPromiseAccent
    ),
    DOUTRINA(
        id = "DOUTRINA",
        label = "Doutrina",
        description = "Fundamentos teológicos",
        backgroundColor = HighlightDoctrineBg,
        accentColor = HighlightDoctrineAccent
    ),
    PROFECIA(
        id = "PROFECIA",
        label = "Profecia",
        description = "Cumprimento e escatologia",
        backgroundColor = HighlightProphecyBg,
        accentColor = HighlightProphecyAccent
    ),
    APLICACAO(
        id = "APLICACAO",
        label = "Aplicação",
        description = "Prática devocional e ética",
        backgroundColor = HighlightApplicationBg,
        accentColor = HighlightApplicationAccent
    ),
    ALERTA(
        id = "ALERTA",
        label = "Exortação",
        description = "Advertências e chamado",
        backgroundColor = HighlightWarningBg,
        accentColor = HighlightWarningAccent
    ),
    CHAVE(
        id = "CHAVE",
        label = "Palavra-Chave",
        description = "Termos centrais nos originais",
        backgroundColor = HighlightKeywordBg,
        accentColor = HighlightKeywordAccent
    );

    companion object {
        fun fromId(id: String?): HighlightTheme? = entries.firstOrNull { it.id == id }
    }
}

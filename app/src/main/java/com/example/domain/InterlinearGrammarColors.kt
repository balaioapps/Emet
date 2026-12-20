package com.example.domain

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

enum class GrammarCategory(val label: String) {
    VERB("Verbo"),
    NOUN("Substantivo"),
    PROPER_NOUN("Nome Próprio"),
    ADJECTIVE("Adjetivo"),
    ADVERB("Advérbio"),
    PRONOUN("Pronome"),
    PREPOSITION("Preposição"),
    CONJUNCTION("Conjunção"),
    PARTICLE("Partícula"),
    ARTICLE("Artigo"),
    INTERJECTION("Interjeição"),
    OTHER("Termo")
}

data class GrammarVisualTheme(
    val category: GrammarCategory,
    val containerColor: Color,
    val onContainerColor: Color,
    val borderColor: Color,
    val tagBgColor: Color,
    val tagTextColor: Color,
    val accentColor: Color
)

object InterlinearGrammarColors {

    fun resolveCategory(morphCode: String): GrammarCategory {
        val label = MorphologyDecoder.shortPosLabel(morphCode) ?: return GrammarCategory.OTHER
        return when (label) {
            "Verbo" -> GrammarCategory.VERB
            "Substantivo" -> GrammarCategory.NOUN
            "Nome Próprio" -> GrammarCategory.PROPER_NOUN
            "Adjetivo" -> GrammarCategory.ADJECTIVE
            "Advérbio" -> GrammarCategory.ADVERB
            "Pronome" -> GrammarCategory.PRONOUN
            "Preposição" -> GrammarCategory.PREPOSITION
            "Conjunção" -> GrammarCategory.CONJUNCTION
            "Partícula" -> GrammarCategory.PARTICLE
            "Artigo" -> GrammarCategory.ARTICLE
            "Interjeição" -> GrammarCategory.INTERJECTION
            else -> GrammarCategory.OTHER
        }
    }

    fun resolveStyle(
        category: GrammarCategory,
        colorScheme: ColorScheme,
        isEnabled: Boolean = true,
        isRepetitionMatch: Boolean = false
    ): GrammarVisualTheme {
        if (isRepetitionMatch) {
            return GrammarVisualTheme(
                category = category,
                containerColor = colorScheme.primaryContainer.copy(alpha = 0.85f),
                onContainerColor = colorScheme.onPrimaryContainer,
                borderColor = colorScheme.primary,
                tagBgColor = colorScheme.primary,
                tagTextColor = colorScheme.onPrimary,
                accentColor = colorScheme.primary
            )
        }

        if (!isEnabled) {
            val neutralBorder = colorScheme.outlineVariant.copy(alpha = 0.5f)
            return GrammarVisualTheme(
                category = category,
                containerColor = colorScheme.surfaceContainer,
                onContainerColor = colorScheme.onSurface,
                borderColor = neutralBorder,
                tagBgColor = colorScheme.surfaceContainerHighest,
                tagTextColor = colorScheme.onSurfaceVariant,
                accentColor = colorScheme.primary
            )
        }

        return when (category) {
            GrammarCategory.VERB -> {
                // Secondary / warm action hue
                GrammarVisualTheme(
                    category = category,
                    containerColor = colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    onContainerColor = colorScheme.onSecondaryContainer,
                    borderColor = colorScheme.secondary.copy(alpha = 0.45f),
                    tagBgColor = colorScheme.secondaryContainer,
                    tagTextColor = colorScheme.secondary,
                    accentColor = colorScheme.secondary
                )
            }
            GrammarCategory.NOUN, GrammarCategory.PROPER_NOUN -> {
                // Primary / institutional entity hue
                GrammarVisualTheme(
                    category = category,
                    containerColor = colorScheme.primaryContainer.copy(alpha = 0.55f),
                    onContainerColor = colorScheme.onPrimaryContainer,
                    borderColor = colorScheme.primary.copy(alpha = 0.40f),
                    tagBgColor = colorScheme.primaryContainer,
                    tagTextColor = colorScheme.primary,
                    accentColor = colorScheme.primary
                )
            }
            GrammarCategory.ADJECTIVE -> {
                // Tertiary / qualitative hue
                GrammarVisualTheme(
                    category = category,
                    containerColor = colorScheme.tertiaryContainer.copy(alpha = 0.60f),
                    onContainerColor = colorScheme.onTertiaryContainer,
                    borderColor = colorScheme.tertiary.copy(alpha = 0.40f),
                    tagBgColor = colorScheme.tertiaryContainer,
                    tagTextColor = colorScheme.tertiary,
                    accentColor = colorScheme.tertiary
                )
            }
            GrammarCategory.ADVERB -> {
                GrammarVisualTheme(
                    category = category,
                    containerColor = colorScheme.surfaceContainerHigh,
                    onContainerColor = colorScheme.onSurface,
                    borderColor = colorScheme.tertiary.copy(alpha = 0.30f),
                    tagBgColor = colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                    tagTextColor = colorScheme.tertiary,
                    accentColor = colorScheme.tertiary
                )
            }
            GrammarCategory.PRONOUN -> {
                GrammarVisualTheme(
                    category = category,
                    containerColor = colorScheme.surfaceContainerHigh,
                    onContainerColor = colorScheme.onSurface,
                    borderColor = colorScheme.primary.copy(alpha = 0.25f),
                    tagBgColor = colorScheme.surfaceContainerHighest,
                    tagTextColor = colorScheme.primary,
                    accentColor = colorScheme.primary
                )
            }
            GrammarCategory.PREPOSITION, GrammarCategory.CONJUNCTION, GrammarCategory.ARTICLE, GrammarCategory.PARTICLE -> {
                // Functional syntax connectors: subdued neutral so main words shine
                GrammarVisualTheme(
                    category = category,
                    containerColor = colorScheme.surfaceContainer.copy(alpha = 0.85f),
                    onContainerColor = colorScheme.onSurfaceVariant,
                    borderColor = colorScheme.outlineVariant.copy(alpha = 0.4f),
                    tagBgColor = colorScheme.surfaceContainerHighest,
                    tagTextColor = colorScheme.onSurfaceVariant,
                    accentColor = colorScheme.onSurfaceVariant
                )
            }
            GrammarCategory.INTERJECTION -> {
                GrammarVisualTheme(
                    category = category,
                    containerColor = colorScheme.errorContainer.copy(alpha = 0.45f),
                    onContainerColor = colorScheme.onErrorContainer,
                    borderColor = colorScheme.error.copy(alpha = 0.35f),
                    tagBgColor = colorScheme.errorContainer,
                    tagTextColor = colorScheme.error,
                    accentColor = colorScheme.error
                )
            }
            GrammarCategory.OTHER -> {
                GrammarVisualTheme(
                    category = category,
                    containerColor = colorScheme.surfaceContainer,
                    onContainerColor = colorScheme.onSurface,
                    borderColor = colorScheme.outlineVariant.copy(alpha = 0.4f),
                    tagBgColor = colorScheme.surfaceContainerHighest,
                    tagTextColor = colorScheme.onSurfaceVariant,
                    accentColor = colorScheme.primary
                )
            }
        }
    }

    /**
     * Lista ordenada das classes gramaticais principais para exibição na legenda de cores
     * do Modo Interlinear, respeitando o tema visual ativo (Claro, Sépia, Escuro, AMOLED).
     */
    fun legendEntries(colorScheme: ColorScheme): List<Pair<GrammarVisualTheme, String>> = listOf(
        resolveStyle(GrammarCategory.VERB, colorScheme, isEnabled = true) to
            "Ações, estados e tempos verbais (núcleo da narrativa)",
        resolveStyle(GrammarCategory.NOUN, colorScheme, isEnabled = true) to
            "Substantivos comuns e nomes próprios (pessoas, lugares, conceitos)",
        resolveStyle(GrammarCategory.ADJECTIVE, colorScheme, isEnabled = true) to
            "Adjetivos, atributos e numerais qualificadores",
        resolveStyle(GrammarCategory.ADVERB, colorScheme, isEnabled = true) to
            "Advérbios de modo, tempo, lugar e intensidade",
        resolveStyle(GrammarCategory.PRONOUN, colorScheme, isEnabled = true) to
            "Pronomes pessoais, relativos, demonstrativos e interrogativos",
        resolveStyle(GrammarCategory.PREPOSITION, colorScheme, isEnabled = true) to
            "Conectores sintáticos (preposições, conjunções, artigos e partículas)",
        resolveStyle(GrammarCategory.INTERJECTION, colorScheme, isEnabled = true) to
            "Interjeições e exclamações solenes ('Ai!', 'Eis!', 'Ó!')"
    )
}

package com.example.domain

import com.example.data.model.InterlinearWord

/**
 * Intervalo de caracteres dentro da linha contínua do texto original que
 * corresponde a uma palavra específica do interlinear.
 */
data class InterlinearWordSpan(
    val start: Int,
    val end: Int,
    val word: InterlinearWord
)

/**
 * Representação em texto corrido de um versículo no modo Compacto do Interlinear:
 * texto original contínuo (com mapeamento de clique por palavra) e glosas literais
 * em português na mesma ordem de leitura.
 */
data class InterlinearCompactLine(
    val originalSequence: String,
    val originalSpans: List<InterlinearWordSpan>,
    val glossSequence: String,
    val transliterationSequence: String = "",
    val transliterationSpans: List<InterlinearWordSpan> = emptyList()
)

/**
 * Utilitário puro (testável na JVM) para montar a leitura compacta sem blocos
 * do modo Interlinear, preservando o mapeamento exato de cada palavra original
 * e transliterada para a abertura do cartão rápido e da ficha Strong.
 */
object InterlinearCompactTextBuilder {

    private val whitespaceRegex = Regex("""\s+""")
    private val spaceBeforePunctRegex = Regex("""\s+([,.;:!?])""")
    private val objectMarkerRegex = Regex("""^obj\.?$""", RegexOption.IGNORE_CASE)
    private val eObjWithSuffixRegex = Regex("""^(e\s+)obj\.?(\s+.+)$""", RegexOption.IGNORE_CASE)
    private val eObjOnlyRegex = Regex("""^(e\s+)obj\.?$""", RegexOption.IGNORE_CASE)
    private val objWithSuffixRegex = Regex("""^obj\.?(\s+.+)$""", RegexOption.IGNORE_CASE)
    private val standaloneObjRegex = Regex("""\bobj\.?(?!\s+dir\.)\b""", RegexOption.IGNORE_CASE)

    fun build(words: List<InterlinearWord>): InterlinearCompactLine {
        if (words.isEmpty()) {
            return InterlinearCompactLine(
                originalSequence = "",
                originalSpans = emptyList(),
                glossSequence = "",
                transliterationSequence = "",
                transliterationSpans = emptyList()
            )
        }

        val ordered = words.sortedBy { it.wordOrder }
        val originalBuilder = StringBuilder()
        val spans = ArrayList<InterlinearWordSpan>(ordered.size)
        val translitBuilder = StringBuilder()
        val translitSpans = ArrayList<InterlinearWordSpan>(ordered.size)
        val glossTokens = ArrayList<String>(ordered.size)

        for (word in ordered) {
            val origToken = word.originalText.trim()
            if (origToken.isNotEmpty()) {
                if (originalBuilder.isNotEmpty()) {
                    originalBuilder.append(' ')
                }
                val start = originalBuilder.length
                originalBuilder.append(origToken)
                val end = originalBuilder.length
                spans.add(InterlinearWordSpan(start = start, end = end, word = word))
            }

            val translitToken = word.transliteration
                .replace("`", "")
                .replace(whitespaceRegex, " ")
                .trim()
            if (translitToken.isNotEmpty()) {
                if (translitBuilder.isNotEmpty()) {
                    translitBuilder.append(' ')
                }
                val start = translitBuilder.length
                translitBuilder.append(translitToken)
                val end = translitBuilder.length
                translitSpans.add(InterlinearWordSpan(start = start, end = end, word = word))
            }

            val cleanedGloss = cleanGlossToken(word.glossPt)
            if (cleanedGloss.isNotEmpty()) {
                glossTokens.add(cleanedGloss)
            }
        }

        val glossSequence = glossTokens
            .joinToString(" ")
            .replace(whitespaceRegex, " ")
            .replace(spaceBeforePunctRegex, "$1")
            .trim()

        return InterlinearCompactLine(
            originalSequence = originalBuilder.toString(),
            originalSpans = spans,
            glossSequence = glossSequence,
            transliterationSequence = translitBuilder.toString(),
            transliterationSpans = translitSpans
        )
    }

    /**
     * Monta o texto de cópia da análise compacta contendo original, transliteração
     * (quando visível), tradução literal e a tradução principal em uso.
     */
    fun buildCompactCopyAnalysis(
        referenceHeader: String,
        compactLine: InterlinearCompactLine,
        includeTransliteration: Boolean,
        activeTranslationLabel: String? = null,
        activeTranslationText: String? = null
    ): String = buildString {
        if (referenceHeader.isNotBlank()) {
            appendLine(referenceHeader.trim())
        }
        if (compactLine.originalSequence.isNotBlank()) {
            appendLine("Original: ${compactLine.originalSequence}")
        }
        if (includeTransliteration && compactLine.transliterationSequence.isNotBlank()) {
            appendLine("Transliteração: ${compactLine.transliterationSequence}")
        }
        if (compactLine.glossSequence.isNotBlank()) {
            appendLine("Tradução literal: ${compactLine.glossSequence}")
        }
        if (!activeTranslationLabel.isNullOrBlank() && !activeTranslationText.isNullOrBlank()) {
            appendLine("${activeTranslationLabel.trim().uppercase()}: ${activeTranslationText.trim()}")
        }
    }.trim()

    /**
     * Formata glosas para o modo Completo (blocos), cartão rápido e cópia de análise,
     * substituindo o marcador bruto em inglês "obj" por rótulo claro em português.
     */
    fun formatFullModeGloss(raw: String): String {
        val normalized = raw
            .replace("`", "")
            .replace(whitespaceRegex, " ")
            .trim()
        if (normalized.isEmpty()) return ""
        if (objectMarkerRegex.matches(normalized)) return "obj. dir."
        val eObjWithSuffix = eObjWithSuffixRegex.matchEntire(normalized)
        if (eObjWithSuffix != null) {
            return "${eObjWithSuffix.groupValues[1]}obj. dir. · ${eObjWithSuffix.groupValues[2].trim()}"
                .replace(whitespaceRegex, " ")
                .trim()
        }
        val eObjOnly = eObjOnlyRegex.matchEntire(normalized)
        if (eObjOnly != null) {
            return "${eObjOnly.groupValues[1]}obj. dir.".replace(whitespaceRegex, " ").trim()
        }
        val objWithSuffix = objWithSuffixRegex.matchEntire(normalized)
        if (objWithSuffix != null) {
            return "obj. dir. · ${objWithSuffix.groupValues[1].trim()}"
                .replace(whitespaceRegex, " ")
                .trim()
        }
        return normalized
            .replace(standaloneObjRegex, "obj. dir.")
            .replace(whitespaceRegex, " ")
            .trim()
    }

    private fun cleanGlossToken(raw: String): String {
        val normalized = raw
            .replace("`", "")
            .replace(whitespaceRegex, " ")
            .trim()
        if (normalized.isEmpty()) return ""
        if (objectMarkerRegex.matches(normalized)) return ""
        // Remove eventual marcador "obj" final quando vier após conjunção/preposição (ex.: "e obj" -> "e")
        val withoutTrailingObj = normalized
            .replace(Regex("""\s+obj\.?$""", RegexOption.IGNORE_CASE), "")
            .trim()
        return if (withoutTrailingObj.isEmpty() || objectMarkerRegex.matches(withoutTrailingObj)) {
            ""
        } else {
            withoutTrailingObj
        }
    }
}

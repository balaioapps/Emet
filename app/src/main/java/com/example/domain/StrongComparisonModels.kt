package com.example.domain

import com.example.data.model.StrongEntry
import com.example.data.model.StrongGlossStat

data class StrongClassicPair(
    val id: String,
    val label: String,
    val subtitle: String,
    val codeA: String,
    val codeB: String
)

data class StrongComparisonTermSnapshot(
    val code: String,
    val entry: StrongEntry? = null,
    val totalOccurrences: Int = 0,
    val topGlosses: List<StrongGlossStat> = emptyList(),
    val theologicalSense: StrongTheologicalSense? = null
) {
    val isHebrew: Boolean
        get() = entry?.language == "HEBREW" || code.startsWith("H", ignoreCase = true)

    val displayLemma: String
        get() = entry?.lemma?.takeIf { it.isNotBlank() } ?: code

    val displayTransliteration: String
        get() = entry?.transliteration?.takeIf { it.isNotBlank() } ?: code
}

data class StrongCooccurrenceDisplayItem(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val referenceLabel: String,
    val verseText: String,
    val translationShortName: String,
    val originalTextA: String,
    val glossPtA: String,
    val originalTextB: String,
    val glossPtB: String
)

data class StrongComparisonUiState(
    val isOpen: Boolean = false,
    val isLoading: Boolean = false,
    val termA: StrongComparisonTermSnapshot? = null,
    val termB: StrongComparisonTermSnapshot? = null,
    val cooccurrenceTotalCount: Int = 0,
    val cooccurrences: List<StrongCooccurrenceDisplayItem> = emptyList(),
    val isCrossTestamentPair: Boolean = false
) {
    val canShowCooccurrence: Boolean
        get() = termA != null && termB != null &&
            !termA.code.equals(termB.code, ignoreCase = true) &&
            !isCrossTestamentPair
}

object StrongComparisonCatalog {
    val classicPairs: List<StrongClassicPair> = listOf(
        StrongClassicPair(
            id = "charis_pistis",
            label = "Graça × Fé",
            subtitle = "G5485 × G4102 · Favor imerecido e confiança salvífica",
            codeA = "G5485",
            codeB = "G4102"
        ),
        StrongClassicPair(
            id = "hesed_emet",
            label = "Hesed × Emet",
            subtitle = "H2617 × H571 · Amor leal da aliança e verdade/fidelidade",
            codeA = "H2617",
            codeB = "H571"
        ),
        StrongClassicPair(
            id = "agape_phileo",
            label = "Ágape × Fileo",
            subtitle = "G26 × G5368 · Amor sacrificial e afeto fraternal",
            codeA = "G26",
            codeB = "G5368"
        ),
        StrongClassicPair(
            id = "pneuma_dynamis",
            label = "Espírito × Poder",
            subtitle = "G4151 × G1411 · Pneuma e Dynamis no testemunho do Reino",
            codeA = "G4151",
            codeB = "G1411"
        ),
        StrongClassicPair(
            id = "logos_rhema",
            label = "Logos × Rhema",
            subtitle = "G3056 × G4487 · Palavra eterna e palavra proferida",
            codeA = "G3056",
            codeB = "G4487"
        ),
        StrongClassicPair(
            id = "kairos_chronos",
            label = "Kairós × Chrónos",
            subtitle = "G2540 × G5550 · Tempo oportuno de Deus e tempo cronológico",
            codeA = "G2540",
            codeB = "G5550"
        ),
        StrongClassicPair(
            id = "ruach_nephesh",
            label = "Ruach × Nephesh",
            subtitle = "H7307 × H5315 · Sopro/Espírito e alma/ser vivente",
            codeA = "H7307",
            codeB = "H5315"
        ),
        StrongClassicPair(
            id = "shalom_eirene",
            label = "Shalom × Eirēnē",
            subtitle = "H7965 × G1515 · Ponte AT × NT sobre a paz de Deus",
            codeA = "H7965",
            codeB = "G1515"
        )
    )
}

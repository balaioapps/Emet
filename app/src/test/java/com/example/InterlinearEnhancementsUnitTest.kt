package com.example

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.model.InterlinearWord
import com.example.data.model.StrongEntry
import com.example.domain.GrammarCategory
import com.example.domain.InterlinearGrammarColors
import com.example.domain.MorphologyDecoder
import com.example.domain.TheologicalAndTskCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InterlinearEnhancementsUnitTest {

    private fun mockColorScheme(): ColorScheme {
        return ColorScheme(
            primary = Color(0xFF1976D2),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFBBDEFB),
            onPrimaryContainer = Color(0xFF0D47A1),
            inversePrimary = Color(0xFF90CAF9),
            secondary = Color(0xFFE65100),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFFE0B2),
            onSecondaryContainer = Color(0xFFE65100),
            tertiary = Color(0xFF2E7D32),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFC8E6C9),
            onTertiaryContainer = Color(0xFF1B5E20),
            background = Color(0xFFFAFAFA),
            onBackground = Color(0xFF121212),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF121212),
            surfaceVariant = Color(0xFFEEEEEE),
            onSurfaceVariant = Color(0xFF616161),
            surfaceTint = Color(0xFF1976D2),
            inverseSurface = Color(0xFF212121),
            inverseOnSurface = Color(0xFFF5F5F5),
            error = Color(0xFFD32F2F),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFCDD2),
            onErrorContainer = Color(0xFFB71C1C),
            outline = Color(0xFF757575),
            outlineVariant = Color(0xFFBDBDBD),
            scrim = Color(0xFF000000),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFE0E0E0),
            surfaceContainer = Color(0xFFF5F5F5),
            surfaceContainerHigh = Color(0xFFEEEEEE),
            surfaceContainerHighest = Color(0xFFE0E0E0),
            surfaceContainerLow = Color(0xFFFAFAFA),
            surfaceContainerLowest = Color(0xFFFFFFFF)
        )
    }

    @Test
    fun resolvesCategoriesForGreekRobinsonCodes() {
        assertEquals(GrammarCategory.VERB, InterlinearGrammarColors.resolveCategory("V-AAI-3S"))
        assertEquals(GrammarCategory.NOUN, InterlinearGrammarColors.resolveCategory("N-NSM"))
        assertEquals(GrammarCategory.PROPER_NOUN, InterlinearGrammarColors.resolveCategory("N-PRI"))
        assertEquals(GrammarCategory.ADJECTIVE, InterlinearGrammarColors.resolveCategory("A-NSM"))
        assertEquals(GrammarCategory.ADVERB, InterlinearGrammarColors.resolveCategory("ADV"))
        assertEquals(GrammarCategory.PRONOUN, InterlinearGrammarColors.resolveCategory("P-NSM"))
        assertEquals(GrammarCategory.PREPOSITION, InterlinearGrammarColors.resolveCategory("PREP"))
        assertEquals(GrammarCategory.CONJUNCTION, InterlinearGrammarColors.resolveCategory("CONJ"))
        assertEquals(GrammarCategory.ARTICLE, InterlinearGrammarColors.resolveCategory("T-NSM"))
    }

    @Test
    fun resolvesCategoriesForHebrewWlcCodes() {
        assertEquals(GrammarCategory.VERB, InterlinearGrammarColors.resolveCategory("HVqp3ms"))
        assertEquals(GrammarCategory.NOUN, InterlinearGrammarColors.resolveCategory("HNcmpa"))
        assertEquals(GrammarCategory.PROPER_NOUN, InterlinearGrammarColors.resolveCategory("HNp"))
        assertEquals(GrammarCategory.ADJECTIVE, InterlinearGrammarColors.resolveCategory("HAafsa"))
        assertEquals(GrammarCategory.ADVERB, InterlinearGrammarColors.resolveCategory("HD"))
        assertEquals(GrammarCategory.PREPOSITION, InterlinearGrammarColors.resolveCategory("HR"))
        assertEquals(GrammarCategory.CONJUNCTION, InterlinearGrammarColors.resolveCategory("HC"))
    }

    @Test
    fun repetitionMatchOverridesCategoryStyling() {
        val colorScheme = mockColorScheme()
        val verbStyle = InterlinearGrammarColors.resolveStyle(
            category = GrammarCategory.VERB,
            colorScheme = colorScheme,
            isEnabled = true,
            isRepetitionMatch = false
        )
        val repetitionStyle = InterlinearGrammarColors.resolveStyle(
            category = GrammarCategory.VERB,
            colorScheme = colorScheme,
            isEnabled = true,
            isRepetitionMatch = true
        )

        assertEquals(colorScheme.primary, repetitionStyle.borderColor)
        assertEquals(colorScheme.onPrimary, repetitionStyle.tagTextColor)
        assertNotEquals(verbStyle.borderColor, repetitionStyle.borderColor)
    }

    @Test
    fun disabledGrammarColorsUsesNeutralSurface() {
        val colorScheme = mockColorScheme()
        val disabledStyle = InterlinearGrammarColors.resolveStyle(
            category = GrammarCategory.NOUN,
            colorScheme = colorScheme,
            isEnabled = false,
            isRepetitionMatch = false
        )

        assertEquals(colorScheme.surfaceContainer, disabledStyle.containerColor)
        assertEquals(colorScheme.onSurface, disabledStyle.onContainerColor)
    }

    @Test
    fun correctlyAggregatesChapterWordFrequenciesAndOccurrences() {
        val word1 = InterlinearWord(
            bookId = 1, chapter = 1, verse = 1, wordOrder = 1,
            originalText = "בְּרֵאשִׁ֖ית", transliteration = "bereshit", strongCode = "H7225",
            morphCode = "HNp", lemma = "רֵאשִׁית", glossPt = "no princípio"
        )
        val word2 = InterlinearWord(
            bookId = 1, chapter = 1, verse = 1, wordOrder = 2,
            originalText = "בָּרָ֣א", transliteration = "bara", strongCode = "H1254",
            morphCode = "HVqp3ms", lemma = "בָּרָא", glossPt = "criou"
        )
        val word3 = InterlinearWord(
            bookId = 1, chapter = 1, verse = 1, wordOrder = 3,
            originalText = "אֱלֹהִ֑ים", transliteration = "elohim", strongCode = "H0430",
            morphCode = "HNcmpa", lemma = "אֱלֹהִים", glossPt = "Deus"
        )
        val word4 = InterlinearWord(
            bookId = 1, chapter = 1, verse = 21, wordOrder = 2,
            originalText = "וַיִּבְרָ֣א", transliteration = "vayivra", strongCode = "H1254",
            morphCode = "HVqw3ms", lemma = "בָּרָא", glossPt = "e criou"
        )
        val word5 = InterlinearWord(
            bookId = 1, chapter = 1, verse = 27, wordOrder = 2,
            originalText = "וַיִּבְרָ֨א", transliteration = "vayivra", strongCode = "H1254",
            morphCode = "HVqw3ms", lemma = "בָּרָא", glossPt = "e criou"
        )

        val chapterMap = mapOf(
            1 to listOf(word1, word2, word3),
            21 to listOf(word4),
            27 to listOf(word5)
        )

        // Frequency calculation
        val frequencies = mutableMapOf<String, Int>()
        chapterMap.values.forEach { words ->
            words.forEach { w ->
                val code = w.strongCode.trim()
                if (code.isNotEmpty()) {
                    frequencies[code] = (frequencies[code] ?: 0) + 1
                }
            }
        }

        assertEquals(1, frequencies["H7225"])
        assertEquals(3, frequencies["H1254"])
        assertEquals(1, frequencies["H0430"])

        // Occurrences matching active code "H1254"
        val activeTarget = "H1254"
        val occurrences = chapterMap.entries
            .sortedBy { it.key }
            .flatMap { (vNum, words) ->
                words.filter { it.strongCode.trim().equals(activeTarget, ignoreCase = true) }
                    .map { vNum to it }
            }

        assertEquals(3, occurrences.size)
        assertEquals(listOf(1, 21, 27), occurrences.map { it.first })
    }

    @Test
    fun lexiconTabIsNamedPesquisar() {
        assertEquals("Pesquisar", com.example.ui.viewmodel.EmetNavTab.LEXICON.label)
    }

    @Test
    fun dailyVerseShowcaseHasTargetWordInText() {
        val today = TheologicalAndTskCatalog.getDailyVerseForToday()
        assertTrue(today.effectiveTargetWord.isNotBlank())
        assertTrue(today.targetWordInText.isNotBlank())
        assertTrue(today.defaultTextPt.contains(today.effectiveTargetWord, ignoreCase = true))
        assertTrue(today.defaultTextPt.contains(today.targetWordInText, ignoreCase = true))
    }

    @Test
    fun decodesHebrewOshbWithLowercaseConjunctionAndSpecialForms() {
        val wayyiqtol = MorphologyDecoder.decode("Hc/Vqw3ms")
        assertEquals("Hebraico Bíblico", wayyiqtol.language)
        assertTrue(wayyiqtol.structuredFields.any { it.second.contains("Vav Consecutivo") })
        assertTrue(wayyiqtol.structuredFields.any { it.second.contains("Qal") })
        assertTrue(wayyiqtol.structuredFields.any { it.second.contains("Wayyiqtol") })
        assertEquals(GrammarCategory.VERB, InterlinearGrammarColors.resolveCategory("Hc/Vqw3ms"))

        val prepArt = MorphologyDecoder.decode("HRd/Ncmpa")
        assertTrue(prepArt.structuredFields.any { it.second.contains("Preposição + Artigo") })
        assertEquals(GrammarCategory.NOUN, InterlinearGrammarColors.resolveCategory("HRd/Ncmpa"))

        val interj = MorphologyDecoder.decode("HTj")
        assertEquals(GrammarCategory.INTERJECTION, InterlinearGrammarColors.resolveCategory("HTj"))
        assertTrue(interj.tags.contains("Interjeição"))

        val volitive = MorphologyDecoder.decode("HC/Vqu1cp")
        assertTrue(volitive.structuredFields.any { it.second.contains("Volitivo") })
    }

    @Test
    fun decodesBiblicalAramaicOshbWithoutMisclassifyingAsGreek() {
        val nounEmphatic = MorphologyDecoder.decode("ANcbsd/Ta")
        assertEquals("Aramaico Bíblico", nounEmphatic.language)
        assertTrue(nounEmphatic.structuredFields.any { it.second.contains("Enfático") })
        assertEquals(GrammarCategory.NOUN, InterlinearGrammarColors.resolveCategory("ANcbsd/Ta"))

        val peilVerb = MorphologyDecoder.decode("AVQp3ms")
        assertEquals("Aramaico Bíblico", peilVerb.language)
        assertTrue(peilVerb.structuredFields.any { it.second.contains("Peil") })

        val hitpeelVerb = MorphologyDecoder.decode("AVui2mp")
        assertEquals("Aramaico Bíblico", hitpeelVerb.language)
        assertTrue(hitpeelVerb.structuredFields.any { it.second.contains("Hitpeel") })

        val conj = MorphologyDecoder.decode("AC")
        assertEquals("Aramaico Bíblico", conj.language)
        assertEquals(GrammarCategory.CONJUNCTION, InterlinearGrammarColors.resolveCategory("AC"))
    }

    @Test
    fun decodesGreekConditionalInterjectionAndCompoundCrasisCodes() {
        val cond = MorphologyDecoder.decode("COND")
        assertEquals("Grego Koiné", cond.language)
        assertTrue(cond.tags.contains("Conjunção Condicional"))
        assertEquals(GrammarCategory.CONJUNCTION, InterlinearGrammarColors.resolveCategory("COND"))

        val inj = MorphologyDecoder.decode("INJ")
        assertEquals(GrammarCategory.INTERJECTION, InterlinearGrammarColors.resolveCategory("INJ"))
        assertTrue(inj.tags.contains("Interjeição"))

        val crasis = MorphologyDecoder.decode("P-1NS + G2532=CONJ")
        assertEquals("Grego Koiné", crasis.language)
        assertTrue(crasis.structuredFields.any { it.first.contains("Crase") })
        assertEquals(GrammarCategory.PRONOUN, InterlinearGrammarColors.resolveCategory("P-1NS + G2532=CONJ"))

        val aramInNt = MorphologyDecoder.decode("ARAM")
        assertEquals("Aramaico Bíblico", aramInNt.language)
    }

    @Test
    fun theologicalSenseReturnsOnlyCuratedEntriesAndNeverDuplicatesRawStrong() {
        val curatedEntry = StrongEntry(
            code = "G0026",
            language = "GREEK",
            lemma = "ἀγάπη",
            transliteration = "agapē",
            pronunciation = "agapē",
            shortDef = "Amor, caridade",
            detailedDef = "Amor abnegado e pactual.",
            bdbThayerDef = "",
            abbottSmithNotes = "",
            semanticDomain = "Amor",
            etymology = "",
            usageSummary = ""
        )
        val curatedSense = TheologicalAndTskCatalog.resolveTheologicalSense(curatedEntry, "G0026")
        assertNotNull(curatedSense)
        assertTrue(curatedSense!!.sourceLabel.contains("Dicionário Teológico"))

        val nonCuratedEntry = StrongEntry(
            code = "G4999",
            language = "GREEK",
            lemma = "σύντροφος",
            transliteration = "syntrophos",
            pronunciation = "syntrophos",
            shortDef = "Criado junto, irmão de criação",
            detailedDef = "Alguém educado ou criado na mesma casa desde a infância, companheiro próximo na corte.",
            bdbThayerDef = "",
            abbottSmithNotes = "",
            semanticDomain = "Relacionamentos familiares",
            etymology = "",
            usageSummary = ""
        )
        val nonCuratedSense = TheologicalAndTskCatalog.resolveTheologicalSense(nonCuratedEntry, "G4999")
        assertNull(nonCuratedSense)
    }

    @Test
    fun grammarLegendContainsAllMainClasses() {
        val legend = InterlinearGrammarColors.legendEntries(mockColorScheme())
        assertEquals(7, legend.size)
        assertTrue(legend.any { it.first.category == GrammarCategory.VERB })
        assertTrue(legend.any { it.first.category == GrammarCategory.NOUN })
        assertTrue(legend.any { it.first.category == GrammarCategory.INTERJECTION })
    }
}

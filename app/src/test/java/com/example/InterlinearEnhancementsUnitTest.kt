package com.example

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.model.InterlinearWord
import com.example.data.model.StrongEntry
import com.example.data.repository.EmetRepository
import com.example.domain.BiblicalCitationsCatalog
import com.example.domain.GrammarCategory
import com.example.domain.InterlinearGrammarColors
import com.example.domain.MorphologyDecoder
import com.example.domain.StrongFilterEngine
import com.example.domain.StrongPosFilter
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

    @Test
    fun sanitizedInterlinearAssetsHaveZeroPlaceholdersAndNaturalGlosses() {
        val assetsDir = listOf(
            java.io.File("src/main/assets/estudos_ptbr/interlinear_books"),
            java.io.File("app/src/main/assets/estudos_ptbr/interlinear_books")
        ).firstOrNull { it.isDirectory }
        assertNotNull("Diretório de assets interlineares não encontrado", assetsDir)

        var totalRows = 0
        var emptyGloss = 0
        var vocabFallback = 0
        var fazerPron = 0
        var coracaoFem = 0
        var umFem = 0
        var ntMixedEnglish = 0
        var eleGerouTu = 0
        var badCols = 0
        val spotChecks = mutableMapOf<String, String>()
        val fazerPronRegex = Regex("""\bfazer\s+(eu|tu|ele|ela|eles|elas|nós|vós)\b""", RegexOption.IGNORE_CASE)
        val coracaoFemRegex = Regex("""\b(sua|minha|tua|nossa|vossa|a|da|na|pela|uma|toda)\s+coração\b""", RegexOption.IGNORE_CASE)
        val umFemRegex = Regex("""\bum\s+(nação|terra|mulher|cidade|árvore|aliança|bênção)\b""", RegexOption.IGNORE_CASE)
        val ntMixedEnglishRegex = Regex("""\b(hardness|recovery\s+de\s+sight|pavement|mismatch|navegar\s+straight)\b""", RegexOption.IGNORE_CASE)

        val expectedSpotKeys = setOf(
            "1:1:1:2", "1:1:2:2", "1:1:2:3", "1:1:2:4", "1:1:2:11",
            "1:2:6:5", "1:2:9:1", "1:17:20:17",
            "5:32:18:2",
            "19:23:1:4", "19:23:2:3", "19:23:2:7",
            "23:53:5:9",
            "30:1:2:4", "30:1:2:7", "30:1:2:11",
            "30:3:3:1", "30:3:3:6", "30:3:4:1", "30:3:4:3",
            "40:1:1:5", "40:19:8:7",
            "43:3:16:10", "43:3:16:14", "43:19:13:20",
            "47:6:14:3"
        )

        for (bookId in 1..66) {
            val file = java.io.File(assetsDir!!, "book_$bookId.tsv.gz")
            assertTrue("Arquivo ausente: ${file.name}", file.isFile)
            java.util.zip.GZIPInputStream(file.inputStream()).bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.forEach { line ->
                    val cols = line.split('\t')
                    if (cols.size != 10) {
                        badCols++
                        return@forEach
                    }
                    totalRows++
                    val gloss = cols[9].trim()
                    if (gloss.isEmpty()) emptyGloss++
                    if (gloss.contains("vocábulo bíblico", ignoreCase = true)) vocabFallback++
                    if (fazerPronRegex.containsMatchIn(gloss)) fazerPron++
                    if (coracaoFemRegex.containsMatchIn(gloss)) coracaoFem++
                    if (umFemRegex.containsMatchIn(gloss)) umFem++
                    if (ntMixedEnglishRegex.containsMatchIn(gloss)) ntMixedEnglish++
                    if (gloss.contains("o qual ele gerou tu", ignoreCase = true)) eleGerouTu++
                    val key = "${cols[0]}:${cols[1]}:${cols[2]}:${cols[3]}"
                    if (key in expectedSpotKeys) {
                        spotChecks[key] = gloss
                    }
                }
            }
        }

        assertEquals(447379, totalRows)
        assertEquals(0, badCols)
        assertEquals(0, emptyGloss)
        assertEquals(0, vocabFallback)
        assertEquals(0, fazerPron)
        assertEquals(0, coracaoFem)
        assertEquals(0, umFem)
        assertEquals(0, ntMixedEnglish)
        assertEquals(0, eleGerouTu)

        assertEquals("criou", spotChecks["1:1:1:2"])
        assertEquals("era", spotChecks["1:1:2:2"])
        assertEquals("sem forma", spotChecks["1:1:2:3"])
        assertEquals("e vazia", spotChecks["1:1:2:4"])
        assertEquals("pairava", spotChecks["1:1:2:11"])
        assertEquals("e regava", spotChecks["1:2:6:5"])
        assertEquals("e fez brotar", spotChecks["1:2:9:1"])
        assertEquals("para uma nação", spotChecks["1:17:20:17"])
        assertEquals("que te gerou", spotChecks["5:32:18:2"])
        assertEquals("faltarei", spotChecks["19:23:1:4"])
        assertEquals("faz-me repousar", spotChecks["19:23:2:3"])
        assertEquals("me conduz", spotChecks["19:23:2:7"])
        assertEquals("e por suas pisaduras", spotChecks["23:53:5:9"])
        assertEquals("rugirá", spotChecks["30:1:2:4"])
        assertEquals("sua voz", spotChecks["30:1:2:7"])
        assertEquals("e murchará", spotChecks["30:1:2:11"])
        assertEquals("acaso andarão?", spotChecks["30:3:3:1"])
        assertEquals("combinem", spotChecks["30:3:3:6"])
        assertEquals("rugirá", spotChecks["30:3:4:1"])
        assertEquals("na floresta", spotChecks["30:3:4:3"])
        assertEquals("filho", spotChecks["40:1:1:5"])
        assertEquals("pela dureza de coração", spotChecks["40:19:8:7"])
        assertEquals("filho", spotChecks["43:3:16:10"])
        assertEquals("deu", spotChecks["43:3:16:14"])
        assertEquals("o pavimento de pedras", spotChecks["43:19:13:20"])
        assertEquals("em jugo desigual", spotChecks["47:6:14:3"])
    }

    @Test
    fun strongLexiconHasNoEnglishOnlyFixedEntries() {
        val strongFile = listOf(
            java.io.File("src/main/assets/estudos_ptbr/strong_lexicon_ptbr.tsv.gz"),
            java.io.File("app/src/main/assets/estudos_ptbr/strong_lexicon_ptbr.tsv.gz")
        ).firstOrNull { it.isFile }
        assertNotNull("Arquivo strong_lexicon_ptbr.tsv.gz não encontrado", strongFile)

        val fixedEnglish = setOf(
            "abhor", "weakness", "tear", "plunder", "suffer",
            "slaughter", "labor", "roar", "hunger", "ponder",
            "thunder", "repair", "border", "wither", "corner"
        )
        var englishOnlyCount = 0
        var totalEntries = 0
        java.util.zip.GZIPInputStream(strongFile!!.inputStream()).bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEach { line ->
                val cols = line.split('\t')
                if (cols.size >= 5) {
                    totalEntries++
                    if (cols[4].trim().lowercase() in fixedEnglish) {
                        englishOnlyCount++
                    }
                }
            }
        }
        assertEquals(14294, totalEntries)
        assertEquals(0, englishOnlyCount)
    }

    @Test
    fun morphologyDecoderHandlesGentileTagImpersonalVoiceAndDemonstrative() {
        assertEquals("Nome Próprio", MorphologyDecoder.shortPosLabel("N-NPM-LG"))
        val impersonal = MorphologyDecoder.decode("V-AQN")
        assertTrue(impersonal.structuredFields.any { it.second.contains("Impessoal") })
        val demonstrative = MorphologyDecoder.decode("HTm")
        assertFalse(demonstrative.tags.any { it.contains("(Eis)") })
        assertTrue(demonstrative.tags.any { it == "Partícula Demonstrativa" })
    }

    @Test
    fun fullDatabaseAuditFixesAreVerified() {
        val baseDir = listOf(
            java.io.File("src/main/assets/estudos_ptbr"),
            java.io.File("app/src/main/assets/estudos_ptbr")
        ).firstOrNull { it.isDirectory }
        assertNotNull("Diretório estudos_ptbr não encontrado", baseDir)

        fun readGzipLines(relPath: String): List<String> =
            java.util.zip.GZIPInputStream(java.io.File(baseDir!!, relPath).inputStream())
                .bufferedReader(Charsets.UTF_8).use { it.readLines() }

        // 1. KJF: no pipe, no &nbsp;, no double spaces
        val kjfLines = readGzipLines("kjf_bible_ptbr.tsv.gz")
        assertEquals(31102, kjfLines.size)
        assertTrue(kjfLines.none { val t = it.split('\t')[3]; '|' in t || "&nbsp;" in t || "  " in t })

        // 2. KJA: no stray asterisk
        val kjaLines = readGzipLines("bibles/kja_bible_ptbr.tsv.gz")
        assertTrue(kjaLines.none { '*' in it.split('\t')[3] })

        // 3. NTLH: no phantom 2Sm chapters > 24 and 0 duplicates
        val ntlhSeen = mutableSetOf<String>()
        var ntlhMax2Sm = 0
        var ntlhDups = 0
        readGzipLines("bibles/ntlh_bible_ptbr.tsv.gz").forEach { line ->
            val c = line.split('\t')
            if (!ntlhSeen.add("${c[0]}:${c[1]}:${c[2]}")) ntlhDups++
            if (c[0] == "10") ntlhMax2Sm = maxOf(ntlhMax2Sm, c[1].toInt())
        }
        assertEquals(24, ntlhMax2Sm)
        assertEquals(0, ntlhDups)

        // 4. NAA: 0 duplicates and shifted verses restored
        val naaSeen = mutableSetOf<String>()
        var naaDups = 0
        readGzipLines("bibles/naa_bible_ptbr.tsv.gz").forEach { line ->
            val c = line.split('\t')
            if (!naaSeen.add("${c[0]}:${c[1]}:${c[2]}")) naaDups++
        }
        assertEquals(0, naaDups)
        assertTrue("10:22:51" in naaSeen)
        assertTrue("19:110:6" in naaSeen)
        assertTrue("23:4:5" in naaSeen)

        // 5. NVT: 0 duplicates and Sl 119:130 present
        val nvtSeen = mutableSetOf<String>()
        var nvtDups = 0
        readGzipLines("bibles/nvt_bible_ptbr.tsv.gz").forEach { line ->
            val c = line.split('\t')
            if (!nvtSeen.add("${c[0]}:${c[1]}:${c[2]}")) nvtDups++
        }
        assertEquals(0, nvtDups)
        assertTrue("19:119:130" in nvtSeen)

        // 6. Spurgeon: 04-17 and 04-20 translated to PT-BR
        val spJson = java.util.zip.GZIPInputStream(java.io.File(baseDir!!, "spurgeon_morning_evening_ptbr.json.gz").inputStream())
            .bufferedReader(Charsets.UTF_8).use { it.readText() }
        assertFalse(spJson.contains("If you have truly come to Jesus"))
        assertFalse(spJson.contains("That through death He might destroy"))
        assertTrue(spJson.contains("Para que pela morte destruísse aquele que tinha o poder da morte"))

        // 7. Strong: 0 'Vocábulo bíblico' and 0 backticks
        val strongLines = readGzipLines("strong_lexicon_ptbr.tsv.gz")
        assertTrue(strongLines.none { it.contains("vocábulo bíblico", ignoreCase = true) })
        assertTrue(strongLines.none { val c = it.split('\t'); '`' in c[4] || '`' in c[5] })
        assertTrue(strongLines.none { it.startsWith("H9014\t") && it.split('\t')[3].isBlank() })

        // 8. Template study files removed; real Aquifer / Tyndale notes preserved
        assertFalse(java.io.File(baseDir, "commentaries_ptbr.tsv.gz").exists())
        assertFalse(java.io.File(baseDir, "tsk_crossrefs_ptbr.tsv.gz").exists())
        val aquiferLines = readGzipLines("aquifer_study_notes_ptbr.tsv.gz")
        assertEquals(16921, aquiferLines.size)

        // 9. Strong: 0 bare generic POS shortDefs and classic entries enriched
        val barePos = setOf(
            "adjetivo", "substantivo feminino", "substantivo masculino",
            "substantivo neutro", "verbo", "advérbio", "adverbio"
        )
        val strongByCode = mutableMapOf<String, String>()
        var barePosCount = 0
        strongLines.forEach { line ->
            val c = line.split('\t')
            if (c.size >= 5) {
                val sd = c[4].trim()
                if (sd.lowercase() in barePos) barePosCount++
                strongByCode[c[0]] = sd
            }
        }
        assertEquals(0, barePosCount)
        assertEquals("És, tu és (forma de eimí)", strongByCode["G1488"])
        assertEquals("É, está (forma de eimí)", strongByCode["G2076"])
        assertEquals("Melhor, superior, mais excelente", strongByCode["G2909"])
        assertEquals("Manso, humilde, gentil", strongByCode["G4239"])
        assertEquals("Seiscentos e sessenta e seis (666)", strongByCode["G5516"])
        assertEquals("Murmurador, mexeriqueiro, caluniador", strongByCode["H5372"])

        // Strong: 0 English remnants & 0 canonical duplicate rows
        assertNotNull(strongByCode["G239"])
        assertNotNull(strongByCode["G687"])
        assertNotNull(strongByCode["G848"])
        assertNotNull(strongByCode["G933"])
        assertFalse(strongByCode.containsKey("G0239"))
        assertFalse(strongByCode.containsKey("G0687"))
        assertFalse(strongByCode.containsKey("G0848"))
        assertFalse(strongByCode.containsKey("G0933"))
        assertFalse(strongByCode["G8498"]!!.contains("entirely", ignoreCase = true))
        assertFalse(strongByCode["G9026"]!!.contains("root", ignoreCase = true))
        assertFalse(strongByCode["G6846"]!!.contains("entirely", ignoreCase = true))
        assertFalse(strongByCode["G8497"]!!.contains("purple", ignoreCase = true))

        val strongGroupedByCanon = strongLines.map { it.split('\t') }
            .filter { it.size >= 6 }
            .groupBy { EmetRepository.canonicalStrongCode(it[0]) }
        val divergingStrongPairs = strongGroupedByCanon.values.count { grp ->
            grp.size > 1 && (grp.map { it[4] }.toSet().size > 1 || grp.map { it[5] }.toSet().size > 1)
        }
        assertEquals(0, divergingStrongPairs)

        // 10. Interlinear: 0 backticks, 0 underneath, 0 colon, 0 que o qual, 0 o rainha + pass 1 & pass 2 conjugated AT/NT spot checks
        val conjChecks = mutableMapOf<String, String>()
        val targetConjKeys = setOf(
            "1:1:4:7", "1:1:11:3", "1:1:22:6", "1:1:26:3", "1:2:2:7", "1:2:15:1", "1:2:17:6",
            "40:1:20:17", "40:1:22:6", "40:1:24:8", "40:1:24:16",
            "40:2:5:11", "40:2:6:16", "40:2:8:8", "40:2:8:21", "40:2:9:6", "40:2:9:20", "40:3:12:9", "40:4:6:27"
        )
        for (bookId in 1..66) {
            val lines = readGzipLines("interlinear_books/book_$bookId.tsv.gz")
            lines.forEach { line ->
                val c = line.split('\t')
                val g = c[9]
                assertFalse("Crase residual em livro $bookId: $g", '`' in g)
                assertFalse("Inglês 'underneath' em livro $bookId: $g", g.contains("underneath", ignoreCase = true))
                assertFalse("Inglês 'bem news' em livro $bookId: $g", g.contains("bem news", ignoreCase = true))
                assertFalse("':' residual em livro $bookId: $g", ':' in g)
                assertFalse("'que o qual' em livro $bookId: $g", g.contains("que o qual", ignoreCase = true))
                assertFalse("'o rainha' em livro $bookId: $g", g.contains("o rainha", ignoreCase = true))
                val key = "${c[0]}:${c[1]}:${c[2]}:${c[3]}"
                if (key in targetConjKeys) conjChecks[key] = g
            }
        }
        assertEquals("e separou", conjChecks["1:1:4:7"])
        assertEquals("brote", conjChecks["1:1:11:3"])
        assertEquals("e multiplicai", conjChecks["1:1:22:6"])
        assertEquals("faremos", conjChecks["1:1:26:3"])
        assertEquals("fez", conjChecks["1:2:2:7"])
        assertEquals("e tomou", conjChecks["1:2:15:1"])
        assertEquals("comerás", conjChecks["1:2:17:6"])
        assertEquals("temas", conjChecks["40:1:20:17"])
        assertEquals("seja cumprido", conjChecks["40:1:22:6"])
        assertEquals("fez", conjChecks["40:1:24:8"])
        assertEquals("recebeu", conjChecks["40:1:24:16"])
        assertEquals("foi escrito", conjChecks["40:2:5:11"])
        assertEquals("sairá", conjChecks["40:2:6:16"])
        assertEquals("descobri", conjChecks["40:2:8:8"])
        assertEquals("adore", conjChecks["40:2:8:21"])
        assertEquals("viajaram", conjChecks["40:2:9:6"])
        assertEquals("permaneceu em pé", conjChecks["40:2:9:20"])
        assertEquals("limpará", conjChecks["40:3:12:9"])
        assertEquals("firas", conjChecks["40:4:6:27"])
    }

    @Test
    fun theologicalCatalogAndBidirectionalCitationsAreVerified() {
        val baseDir = listOf(
            java.io.File("src/main/assets/estudos_ptbr"),
            java.io.File("app/src/main/assets/estudos_ptbr")
        ).firstOrNull { it.isDirectory }
        assertNotNull(baseDir)

        val kjfKeys = java.util.zip.GZIPInputStream(java.io.File(baseDir!!, "kjf_bible_ptbr.tsv.gz").inputStream())
            .bufferedReader(Charsets.UTF_8)
            .useLines { lines ->
                lines.map { line ->
                    val c = line.split('\t')
                    "${c[0]}:${c[1]}:${c[2]}"
                }.toSet()
            }

        // 1. 100 unique theological dictionary entries with valid categories and real verse links
        val entries = TheologicalAndTskCatalog.dictionaryEntries
        assertEquals(100, entries.size)
        assertEquals(100, entries.map { it.id }.toSet().size)
        val validCategories = TheologicalAndTskCatalog.categories.toSet()
        for (entry in entries) {
            assertTrue("Categoria inválida em ${entry.id}: ${entry.category}", entry.category in validCategories)
            assertTrue("Sem Strong em ${entry.id}", entry.strongCodes.isNotEmpty())
            for (p in entry.keyPassages) {
                val refKey = "${p.bookId}:${p.chapter}:${p.verse}"
                assertTrue("Passagem inexistente na KJF ($refKey) em ${entry.id}", refKey in kjfKeys)
            }
        }

        // 2. Every bidirectional citation pair exists in KJF and resolves in both directions
        assertTrue(BiblicalCitationsCatalog.pairs.size >= 110)
        for (pair in BiblicalCitationsCatalog.pairs) {
            val srcKey = "${pair.sourceBookId}:${pair.sourceChapter}:${pair.sourceVerse}"
            val dstKey = "${pair.targetBookId}:${pair.targetChapter}:${pair.targetVerse}"
            assertTrue("Origem inexistente na KJF: $srcKey", srcKey in kjfKeys)
            assertTrue("Destino inexistente na KJF: $dstKey", dstKey in kjfKeys)
        }

        // 3. Priority & bidirectionality in resolveTskCrossReferencesForVerse
        val isa53Refs = TheologicalAndTskCatalog.resolveTskCrossReferencesForVerse(23, 53, 5, "", emptyList())
        assertTrue(isa53Refs.first().toBookId == 60 && isa53Refs.first().toChapter == 2 && isa53Refs.first().toVerse == 24)
        val pet2Refs = TheologicalAndTskCatalog.resolveTskCrossReferencesForVerse(60, 2, 24, "", emptyList())
        assertTrue(pet2Refs.any { it.toBookId == 23 && it.toChapter == 53 && it.toVerse == 5 })

        val ps110Refs = TheologicalAndTskCatalog.resolveTskCrossReferencesForVerse(19, 110, 1, "", emptyList())
        assertTrue(ps110Refs.any { it.toBookId == 40 && it.toChapter == 22 && it.toVerse == 44 })
        assertTrue(ps110Refs.any { it.toBookId == 58 && it.toChapter == 1 && it.toVerse == 13 })

        // 4. Historical book fallback points to Josue 1:8 (bookId = 6), never Juizes 1:8 (bookId = 7)
        val histFallback = TheologicalAndTskCatalog.resolveTskCrossReferencesForVerse(8, 2, 4, "texto neutro", emptyList())
        assertTrue(histFallback.any { it.toBookId == 6 && it.toChapter == 1 && it.toVerse == 8 })
        assertTrue(histFallback.none { it.toBookId == 7 && it.toChapter == 1 && it.toVerse == 8 })
    }

    @Test
    fun strongFilterEngineDeduplicatesFiltersAndRanksCorrectly() {
        val unpadded = StrongEntry(
            code = "G26", language = "GREEK", lemma = "ἀγάπη", transliteration = "agape",
            pronunciation = "", shortDef = "Amor", detailedDef = "", etymology = "", usageSummary = ""
        )
        val padded = StrongEntry(
            code = "G0026", language = "GREEK", lemma = "ἀγάπη", transliteration = "agapē",
            pronunciation = "", shortDef = "Amor, caridade (substantivo)",
            detailedDef = "Amor pactual, abnegado e sacrificial demonstrado por Deus em Cristo aos crentes.",
            etymology = "", usageSummary = "substantivo feminino",
            bdbThayerDef = "Thayer: amor divino e fraternal."
        )
        val verbEntry = StrongEntry(
            code = "G0025", language = "GREEK", lemma = "ἀγαπάω", transliteration = "agapaō",
            pronunciation = "", shortDef = "Amar (verbo)", detailedDef = "Ação de amar com fidelidade.",
            etymology = "", usageSummary = "verbo"
        )

        val deduped = StrongFilterEngine.applyFilters(
            entries = listOf(unpadded, padded, verbEntry),
            query = "G26",
            languageFilter = "GREEK",
            onlyFavorites = false,
            favoriteCodes = emptySet(),
            posFilter = StrongPosFilter.ALL.id,
            onlyTheological = false,
            onlyDetailed = false,
            deduplicateCodes = true
        )
        assertEquals(listOf("G0026", "G0025"), deduped.map { it.code })

        val verbsOnly = StrongFilterEngine.applyFilters(
            entries = listOf(padded, verbEntry),
            query = "",
            languageFilter = "ALL",
            onlyFavorites = false,
            favoriteCodes = emptySet(),
            posFilter = StrongPosFilter.VERB.id,
            onlyTheological = false,
            onlyDetailed = false,
            deduplicateCodes = true
        )
        assertEquals(listOf("G0025"), verbsOnly.map { it.code })

        val detailedOnly = StrongFilterEngine.applyFilters(
            entries = listOf(unpadded, padded, verbEntry),
            query = "",
            languageFilter = "ALL",
            onlyFavorites = false,
            favoriteCodes = emptySet(),
            posFilter = StrongPosFilter.ALL.id,
            onlyTheological = true,
            onlyDetailed = true,
            deduplicateCodes = true
        )
        assertEquals(listOf("G0026"), detailedOnly.map { it.code })
    }

    @Test
    fun consolidateStrongEntryDeduplicatesOverlappingDefinitionsAndCompactsMorphology() {
        val consolidated = com.example.domain.ExegeticalFormatter.consolidateStrongEntry(
            shortDef = "Amor incondicional, benevolência divina",
            detailedDef = "1) Amor incondicional, benevolência divina. 2) Afeição sacrificial voltada ao bem do próximo.",
            bdbThayerDef = "1) Amor incondicional, benevolência divina; 2) Banquete fraternal de amor (Ágape).",
            abbottSmithNotes = "Amor incondicional, benevolência divina.\nNo Novo Testamento, descreve a entrega voluntária em favor de outro.",
            etymology = "Derivado de agapáō",
            usageSummary = "Morfologia: G:N-F · Usado 116 vezes no NT",
            isHebrew = false
        )

        assertEquals("Amor incondicional, benevolência divina", consolidated.primaryShortDef)
        assertEquals(1, consolidated.unifiedSenses.size)
        assertTrue(consolidated.unifiedSenses.first().body.contains("Afeição sacrificial"))
        assertEquals("Derivado de agapáō", consolidated.etymology)
        assertEquals("Usado 116 vezes no NT", consolidated.usageSummary)
        assertEquals(2, consolidated.classicalAdditions.size)
        assertTrue(consolidated.classicalAdditions[0].senses.single().body.contains("Banquete fraternal"))
        assertTrue(consolidated.classicalAdditions[1].paragraphs.single().contains("entrega voluntária"))

        // Quando detailedDef repete o shortDef, o BDB/Thayer é promovido para a lista principal sem duplicata
        val promoted = com.example.domain.ExegeticalFormatter.consolidateStrongEntry(
            shortDef = "Misericórdia, amor leal",
            detailedDef = "Misericórdia, amor leal.",
            bdbThayerDef = "1) Bondade pactual; 2) Fidelidade inabalável.",
            abbottSmithNotes = "",
            etymology = "",
            usageSummary = "",
            isHebrew = true
        )
        assertEquals(2, promoted.unifiedSenses.size)
        assertTrue(promoted.classicalAdditions.isEmpty())

        val morphOcc = MorphologyDecoder.compactOccurrenceLabel("V-AAI-3S")
        assertNotNull(morphOcc)
        assertTrue(morphOcc!!.contains("Verbo"))
        assertFalse(morphOcc.contains("V-AAI-3S"))
    }

    @Test
    fun strongFamilyAndLexicalCleanupAreVerified() {
        val chesedFamily = com.example.domain.StrongFamilyCatalog.resolveRelatedCodes("H2617")
        assertTrue("H2617 deve conectar com G5485", "G5485" in chesedFamily)
        val charisFamily = com.example.domain.StrongFamilyCatalog.resolveRelatedCodes("G5485")
        assertTrue("G5485 deve conectar com H2617", "H2617" in charisFamily)

        val relMeta = com.example.domain.StrongFamilyCatalog.describeRelation("H2617", "G5485")
        assertTrue(relMeta.isCrossTestament)

        val cleaned = com.example.domain.ExegeticalFormatter.cleanStrongShortDef(
            "Definição Strong: `favor` imerecido (noun) de Deus;"
        )
        assertFalse(cleaned.contains("Definição Strong"))
        assertFalse(cleaned.contains("`"))
        assertFalse(cleaned.contains("(noun)"))
        assertTrue(cleaned.contains("(substantivo)"))
        assertTrue(cleaned.startsWith("Favor"))

        val chesedEntry = StrongEntry(
            code = "H2617", language = "HEBREW", lemma = "חֶסֶד", transliteration = "chesed",
            pronunciation = "che-sed", shortDef = "Benignidade, amor leal",
            detailedDef = "Fidelidade pactual e misericórdia constante.",
            etymology = "",
            usageSummary = "",
            semanticDomain = "Graça e Aliança",
            relatedStrongs = chesedFamily.joinToString(",")
        )
        val unrelatedEntry = StrongEntry(
            code = "H9991", language = "HEBREW", lemma = "שָׁוְא", transliteration = "shav",
            pronunciation = "shav", shortDef = "Vazio",
            detailedDef = "Mentioned alongside chesed in unrelated discussion.",
            etymology = "",
            usageSummary = "",
            semanticDomain = "Geral"
        )
        val ranked = StrongFilterEngine.applyFilters(
            entries = listOf(unrelatedEntry, chesedEntry),
            query = "Graça e Aliança",
            languageFilter = "ALL",
            onlyFavorites = false,
            favoriteCodes = emptySet(),
            posFilter = StrongPosFilter.ALL.id,
            onlyTheological = false,
            onlyDetailed = false,
            deduplicateCodes = true
        )
        assertEquals(listOf("H2617", "H9991"), ranked.map { it.code })
    }

    @Test
    fun pericopeRangeResolverExpandsSameAndCrossChapterPericopes() {
        val crossPericope = com.example.data.model.VerseCommentary(
            id = 10L, bookId = 1, chapter = 1, verse = 1,
            source = "Aquifer / Tyndale (PT-BR)", type = "ESTUDO_AOSN_PERICOPE_PT",
            title = "Gênesis 1.1–2.3",
            content = "A criação em seis dias e o descanso no sétimo."
        )
        val sameChPericope = com.example.data.model.VerseCommentary(
            id = 11L, bookId = 1, chapter = 1, verse = 14,
            source = "Aquifer / Tyndale (PT-BR)", type = "ESTUDO_AOSN_PERICOPE_PT",
            title = "Gênesis 1.14–31",
            content = "Os luzeiros e a criação da humanidade."
        )
        val verseSpecific = com.example.data.model.VerseCommentary(
            id = 12L, bookId = 1, chapter = 1, verse = 27,
            source = "Aquifer / Tyndale (PT-BR)", type = "ESTUDO_AOSN_VERSO_PT",
            title = "Gênesis 1.27",
            content = "Imagem de Deus no homem e na mulher."
        )

        val ch1 = com.example.domain.PericopeRangeResolver.resolveChapterCommentaries(
            bookId = 1, chapter = 1,
            rawCommentaries = listOf(crossPericope, sameChPericope, verseSpecific),
            maxVerseInChapter = 31
        )
        // v.13 tem só a perícope 1.1–2.3; v.27 tem nota do verso + 1.14–31 + 1.1–2.3 nessa ordem
        assertEquals(listOf(10L), ch1[13]?.map { it.commentary.id })
        assertEquals(listOf(12L, 11L, 10L), ch1[27]?.map { it.commentary.id })
        assertFalse(ch1[27]!![0].isPericopeContext)
        assertTrue(ch1[27]!![1].isPericopeContext)
        assertEquals("v. 14–31", ch1[27]!![1].rangeLabel)
        assertEquals("1:1–2:3", ch1[27]!![2].rangeLabel)

        val ch2 = com.example.domain.PericopeRangeResolver.resolveChapterCommentaries(
            bookId = 1, chapter = 2,
            rawCommentaries = listOf(crossPericope, sameChPericope),
            maxVerseInChapter = 25
        )
        assertEquals(listOf(10L), ch2[3]?.map { it.commentary.id })
        assertTrue(ch2[4].isNullOrEmpty())
    }

    @Test
    fun commentaryFormattingAndUncutTheologicalSynthesisAreVerified() {
        val rawNote = "Deus é santo e fiel (cp. Rm 5.1; cf. Is 6.3). • primeiro ponto sobre a graça salvadora • segundo ponto sobre a aliança eterna (1) Chamado ao arrependimento. (2) Vida em santidade."
        val formatted = com.example.domain.ExegeticalFormatter.formatCommentaryParagraphs(rawNote)
        assertTrue(formatted.any { it.startsWith("• Primeiro ponto") })
        assertTrue(formatted.any { it.startsWith("• Segundo ponto") })
        assertTrue(formatted.any { it.startsWith("(1)") })
        assertTrue(formatted.any { it.startsWith("(2)") })
        // cp. não deve quebrar a primeira frase ao meio
        assertTrue(formatted.first().contains("cp. Rm 5.1"))

        val longSentence = "A justificação pela fé declara o pecador justo diante do santo tribunal de Deus exclusivamente pelos méritos de Cristo Jesus na cruz, assegurando paz eterna com o Pai e libertando a consciência humana de toda acusação e condenação sob a antiga aliança da Lei mosaica."
        val longCommentary = com.example.data.model.VerseCommentary(
            id = 99L, bookId = 45, chapter = 4, verse = 5,
            source = "Aquifer / Tyndale (PT-BR)", type = "ESTUDO_AOSN_VERSO_PT",
            title = "Romanos 4.5",
            content = "$longSentence A fé confia plenamente na promessa redentora de Deus."
        )
        val noteSense = TheologicalAndTskCatalog.resolveVerseTheologicalSense(
            bookId = 45, chapter = 4, verse = 5,
            commentaries = listOf(longCommentary)
        )
        assertNotNull(noteSense)
        assertFalse("Síntese não deve ser truncada com reticências", noteSense!!.meaningSummary.contains("…"))
        assertTrue(noteSense.meaningSummary.contains("Lei mosaica."))
        assertNotEquals("Romanos 4.5", noteSense.title)

        // Combinação de múltiplos termos + conexões AT ↔ NT
        val multiTermWords = listOf(
            InterlinearWord(
                bookId = 43, chapter = 1, verse = 17, wordOrder = 1,
                originalText = "χάρις", transliteration = "charis",
                strongCode = "G5485", morphCode = "N-NSF", lemma = "χάρις", glossPt = "graça"
            ),
            InterlinearWord(
                bookId = 43, chapter = 1, verse = 17, wordOrder = 2,
                originalText = "ἀλήθεια", transliteration = "aletheia",
                strongCode = "G0225", morphCode = "N-NSF", lemma = "ἀλήθεια", glossPt = "verdade"
            )
        )
        val multiSense = TheologicalAndTskCatalog.resolveVerseTheologicalSense(
            bookId = 43, chapter = 1, verse = 17,
            interlinearWords = multiTermWords
        )
        assertNotNull(multiSense)
        assertTrue(multiSense!!.combinedTerms.size >= 2)
        assertTrue(multiSense.title.contains("·"))
        assertTrue(multiSense.testamentConnections.isNotEmpty())
    }

    @Test
    fun stepBibleRebuiltInterlinearAndStrongRegressionAreVerified() {
        val baseDir = listOf(
            java.io.File("src/main/assets/estudos_ptbr"),
            java.io.File("app/src/main/assets/estudos_ptbr")
        ).firstOrNull { it.isDirectory }
        assertNotNull("Diretório estudos_ptbr não encontrado", baseDir)

        fun readGzip(rel: String): List<String> =
            java.util.zip.GZIPInputStream(java.io.File(baseDir!!, rel).inputStream())
                .bufferedReader(Charsets.UTF_8).use { it.readLines() }

        val strongMap = readGzip("strong_lexicon_ptbr.tsv.gz")
            .map { it.split('\t') }
            .filter { it.size >= 9 }
            .associateBy { it[0] }
        assertEquals(14294, strongMap.size)
        assertEquals("Para, em, rumo a", strongMap["G1519"]!![4])
        assertEquals("Ovelha, ovelhas", strongMap["G4263"]!![4])
        assertEquals("Cheio, repleto, completo", strongMap["G4134"]!![4])
        assertEquals("Como, assim como, enquanto", strongMap["G5613"]!![4])
        assertEquals("Terra sedenta, lugar árido", strongMap["H6774"]!![4])
        assertFalse(strongMap["G1000"]!![4].contains(","))
        assertFalse(strongMap["G1004"]!![4].contains(","))
        assertFalse(strongMap["G1012"]!![4].contains(","))
        assertFalse(strongMap["G1016"]!![4].contains(","))

        val john = readGzip("interlinear_books/book_43.tsv.gz").map { it.split('\t') }
        val johnMap = john.associateBy { "${it[1]}:${it[2]}:${it[3]}" }
        assertEquals("cheio", johnMap["1:14:20"]!![9])
        assertEquals("como", johnMap["1:14:16"]!![9])
        assertEquals("dele", johnMap["1:14:14"]!![9])
        assertEquals("ovelha", johnMap["10:15:17"]!![9])
        assertEquals("outro", johnMap["10:16:2"]!![9])
        assertEquals("ovelha", johnMap["10:16:3"]!![9])
        assertEquals("aprisco", johnMap["10:16:10"]!![9])
        assertEquals("rebanho", johnMap["10:16:24"]!![9])
        assertEquals("pastor", johnMap["10:16:26"]!![9])
        assertTrue(john.none { '¶' in it[4] })
        assertTrue(john.none { it[9].contains("homem de verdade", ignoreCase = true) })

        val isa = readGzip("interlinear_books/book_23.tsv.gz").map { it.split('\t') }
        val isaMap = isa.associateBy { "${it[1]}:${it[2]}:${it[3]}" }
        assertEquals("e terra sedenta", isaMap["35:7:4"]!![9])
        assertEquals("para fontes de", isaMap["35:7:5"]!![9])
    }

    @Test
    fun interlinearCompactTextBuilderPreservesSpansAndCleansGlossSequence() {
        val hebrewWords = listOf(
            InterlinearWord(
                bookId = 1, chapter = 1, verse = 1, wordOrder = 3,
                originalText = "אֱלֹהִ֑ים", transliteration = "Elohim",
                strongCode = "H0430", morphCode = "HNcmpa", lemma = "אֱלֹהִים", glossPt = "Deus"
            ),
            InterlinearWord(
                bookId = 1, chapter = 1, verse = 1, wordOrder = 1,
                originalText = "בְּרֵאשִׁ֖ית", transliteration = "bereshit",
                strongCode = "H7225", morphCode = "HR/Ncfsa", lemma = "רֵאשִׁית", glossPt = "no princípio"
            ),
            InterlinearWord(
                bookId = 1, chapter = 1, verse = 1, wordOrder = 4,
                originalText = "אֵ֥ת", transliteration = "et",
                strongCode = "H0853", morphCode = "HTo", lemma = "אֵת", glossPt = "obj"
            ),
            InterlinearWord(
                bookId = 1, chapter = 1, verse = 1, wordOrder = 2,
                originalText = "בָּרָ֣א", transliteration = "bara",
                strongCode = "H1254", morphCode = "HVqp3ms", lemma = "בָּרָא", glossPt = "criou"
            ),
            InterlinearWord(
                bookId = 1, chapter = 1, verse = 1, wordOrder = 5,
                originalText = "הַשָּׁמַ֖יִם", transliteration = "hashamayim",
                strongCode = "H8064", morphCode = "HTd/Ncmpa", lemma = "שָׁמַיִם", glossPt = "os céus"
            ),
            InterlinearWord(
                bookId = 1, chapter = 1, verse = 1, wordOrder = 6,
                originalText = "וְאֵ֥ת", transliteration = "veet",
                strongCode = "H0853", morphCode = "HC/To", lemma = "אֵת", glossPt = "e obj"
            ),
            InterlinearWord(
                bookId = 1, chapter = 1, verse = 1, wordOrder = 7,
                originalText = "הָאָֽרֶץ׃", transliteration = "haaretz",
                strongCode = "H0776", morphCode = "HTd/Ncfsa", lemma = "אֶרֶץ", glossPt = "a terra"
            )
        )

        val hebLine = com.example.domain.InterlinearCompactTextBuilder.build(hebrewWords)
        assertEquals(7, hebLine.originalSpans.size)
        assertEquals("no princípio criou Deus os céus e a terra", hebLine.glossSequence)
        assertEquals("bereshit bara Elohim et hashamayim veet haaretz", hebLine.transliterationSequence)
        assertEquals(7, hebLine.transliterationSpans.size)
        for (span in hebLine.originalSpans) {
            assertEquals(
                span.word.originalText,
                hebLine.originalSequence.substring(span.start, span.end)
            )
        }
        for (span in hebLine.transliterationSpans) {
            assertEquals(
                span.word.transliteration,
                hebLine.transliterationSequence.substring(span.start, span.end)
            )
        }
        assertEquals("H7225", hebLine.originalSpans.first().word.strongCode)
        assertEquals("H0776", hebLine.originalSpans.last().word.strongCode)

        val greekWords = listOf(
            InterlinearWord(
                bookId = 43, chapter = 1, verse = 1, wordOrder = 1,
                originalText = "Ἐν", transliteration = "En",
                strongCode = "G1722", morphCode = "PREP", lemma = "ἐν", glossPt = "no"
            ),
            InterlinearWord(
                bookId = 43, chapter = 1, verse = 1, wordOrder = 2,
                originalText = "ἀρχῇ", transliteration = "arche",
                strongCode = "G0746", morphCode = "N-DSF", lemma = "ἀρχή", glossPt = "princípio"
            ),
            InterlinearWord(
                bookId = 43, chapter = 1, verse = 1, wordOrder = 3,
                originalText = "ἦν", transliteration = "en",
                strongCode = "G1510", morphCode = "V-IAI-3S", lemma = "εἰμί", glossPt = "era"
            ),
            InterlinearWord(
                bookId = 43, chapter = 1, verse = 1, wordOrder = 4,
                originalText = "ὁ", transliteration = "ho",
                strongCode = "G3588", morphCode = "T-NSM", lemma = "ὁ", glossPt = "o"
            ),
            InterlinearWord(
                bookId = 43, chapter = 1, verse = 1, wordOrder = 5,
                originalText = "λόγος,", transliteration = "logos",
                strongCode = "G3056", morphCode = "N-NSM", lemma = "λόγος", glossPt = "palavra"
            )
        )

        val grkLine = com.example.domain.InterlinearCompactTextBuilder.build(greekWords)
        assertEquals("Ἐν ἀρχῇ ἦν ὁ λόγος,", grkLine.originalSequence)
        assertEquals("En arche en ho logos", grkLine.transliterationSequence)
        assertEquals(5, grkLine.transliterationSpans.size)
        assertEquals("no princípio era o palavra", grkLine.glossSequence)
        assertEquals(5, grkLine.originalSpans.size)
        assertEquals("G3056", grkLine.originalSpans.last().word.strongCode)
        assertEquals(
            "λόγος,",
            grkLine.originalSequence.substring(
                grkLine.originalSpans.last().start,
                grkLine.originalSpans.last().end
            )
        )
        assertEquals(
            "logos",
            grkLine.transliterationSequence.substring(
                grkLine.transliterationSpans.last().start,
                grkLine.transliterationSpans.last().end
            )
        )

        val emptyLine = com.example.domain.InterlinearCompactTextBuilder.build(emptyList())
        assertEquals("", emptyLine.originalSequence)
        assertEquals("", emptyLine.glossSequence)
        assertTrue(emptyLine.originalSpans.isEmpty())
    }

    @Test
    fun auditStep1CriticalDataFixesAreVerified() {
        val baseDir = listOf(
            java.io.File("src/main/assets/estudos_ptbr"),
            java.io.File("app/src/main/assets/estudos_ptbr")
        ).firstOrNull { it.isDirectory }
        assertNotNull("Diretório estudos_ptbr não encontrado", baseDir)

        fun readGzip(rel: String): List<String> =
            java.util.zip.GZIPInputStream(java.io.File(baseDir!!, rel).inputStream())
                .bufferedReader(Charsets.UTF_8).use { it.readLines() }

        val strongRows = readGzip("strong_lexicon_ptbr.tsv.gz").map { it.split('\t') }
        val strongMap = strongRows.associateBy { it[0] }
        assertEquals(14294, strongRows.size)
        val canonSet = strongRows.map { EmetRepository.canonicalStrongCode(it[0]) }.toSet()
        assertEquals("Duplicatas canônicas detectadas no Strong", strongRows.size, canonSet.size)
        assertTrue(strongRows.none { it[4].contains("contra contra", ignoreCase = true) })
        assertTrue(strongRows.none { it[4].contains("não, não, não", ignoreCase = true) })
        assertTrue(strongRows.none { it[7].contains("Forte PT-BR", ignoreCase = true) })
        assertEquals("Sobre, em, acima de, em direção a, contra, diante de", strongMap["G1909"]!![4])
        assertEquals("Vontade, desejo, propósito, beneplácito", strongMap["G2307"]!![4])
        assertEquals("Amonita (descendente de Amom)", strongMap["H5984"]!![4])
        assertEquals("Israelita (descendente de Israel)", strongMap["H3481"]!![4])
        assertEquals("Escritura, texto sagrado, escrito", strongMap["G1124"]!![4])
        assertEquals("Coxo, manco, aleijado", strongMap["G5560"]!![4])
        assertEquals("Coxo, manco, aleijado", strongMap["H6455"]!![4])
        assertEquals("Eles, elas, aqueles, aquelas", strongMap["H1992"]!![4])
        assertEquals("Nós", strongMap["H587"]!![4])
        assertEquals("Etíope (Nome próprio bíblico)", strongMap["G128"]!![4])
        assertEquals("Cristão (Nome próprio bíblico)", strongMap["G5546"]!![4])
        assertEquals("Marcador de objeto direto (אֵת)", strongMap["H853"]!![4])

        val usedCodes = HashSet<String>()
        val nononoRegex = Regex("""(?:não,\s*){2,}não""", RegexOption.IGNORE_CASE)
        for (bookId in 1..66) {
            val rows = readGzip("interlinear_books/book_$bookId.tsv.gz").map { it.split('\t') }
            for (r in rows) {
                usedCodes += r[6].trim().uppercase().replace(Regex("""^([HG])0+(\d+)"""), "$1$2")
                val g = r[9]
                assertFalse("Loop 'não, não, não' em livro $bookId ${r[1]}:${r[2]} -> $g", nononoRegex.containsMatchIn(g))
                assertFalse("Loop 'Deus, Deus, Deus' em livro $bookId ${r[1]}:${r[2]}", g.equals("Deus, Deus, Deus", ignoreCase = true))
                assertFalse("'Ponham-na na morte' em livro $bookId ${r[1]}:${r[2]}", g.contains("Ponham-na na morte", ignoreCase = true))
                assertFalse("'uma droga' em livro $bookId ${r[1]}:${r[2]}", g.contains("uma droga", ignoreCase = true))
                assertFalse("'amonite' em inglês em livro $bookId ${r[1]}:${r[2]}", Regex("""\bamonites?\b""", RegexOption.IGNORE_CASE).containsMatchIn(g))
            }
        }
        val placeholderRegex = Regex("""^Termo (grego|hebraico|aramaico|da língua original)""", RegexOption.IGNORE_CASE)
        for (r in strongRows) {
            assertFalse("Placeholder restante em Strong ${r[0]}: ${r[4]}", placeholderRegex.containsMatchIn(r[4]))
        }
        val strongCanonSet = strongRows.map { EmetRepository.canonicalStrongCode(it[0]) }.toSet()
        val missingUsed = usedCodes.filter {
            val padded = it.replace(Regex("""^([HG])(\d+)([A-Z]?)$""")) { m ->
                "${m.groupValues[1]}${m.groupValues[2].padStart(4, '0')}${m.groupValues[3]}"
            }
            padded !in strongCanonSet
        }
        assertTrue("Strongs usados no interlinear ausentes no léxico: $missingUsed", missingUsed.isEmpty())
    }

    @Test
    fun auditStep3InterlinearAndOriginalsPolishAreVerified() {
        val baseDir = listOf(
            java.io.File("src/main/assets/estudos_ptbr"),
            java.io.File("app/src/main/assets/estudos_ptbr")
        ).firstOrNull { it.isDirectory }
        assertNotNull("Diretório estudos_ptbr não encontrado", baseDir)

        fun readGzip(rel: String): List<String> =
            java.util.zip.GZIPInputStream(java.io.File(baseDir!!, rel).inputStream())
                .bufferedReader(Charsets.UTF_8).use { it.readLines() }

        val origLines = readGzip("originals_verses_ptbr.tsv.gz")
        assertEquals(31210, origLines.size)
        assertTrue("Marcas '¶' residuais nos originais", origLines.none { '¶' in it })

        val badContractionRegex = Regex("""(?<![\p{L}\p{N}])(por a|por o|por as|por os|de a|de o|de as|de os|em a|em o|em as|em os|ao terra|ao casa|ao mulher|ao luz|ao cidade|ao rainha|ao mãe|ao esposa|ao alma)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
        var psalmSuperscriptionVerses = 0
        for (b in 1..66) {
            val rows = readGzip("interlinear_books/book_$b.tsv.gz").map { it.split('\t') }
            val v0Set = HashSet<String>()
            for (r in rows) {
                if (r[2] == "0") v0Set += r[1]
                val g = r[9]
                assertFalse("Colchete solto em livro $b ${r[1]}:${r[2]} -> $g", '[' in g || ']' in g)
                assertFalse("Contração quebrada em livro $b ${r[1]}:${r[2]} -> $g", badContractionRegex.containsMatchIn(g))
                assertFalse("Barra em glosa livro $b ${r[1]}:${r[2]} -> $g", '/' in g)
                if (!(b == 2 && r[1] == "4" && r[2] == "2")) {
                    assertFalse("'O que é isso?' corrompido em livro $b ${r[1]}:${r[2]} -> $g", g.contains("o que é isso?", ignoreCase = true))
                }
            }
            if (b == 19) psalmSuperscriptionVerses = v0Set.size
        }
        assertEquals(116, psalmSuperscriptionVerses)

        assertEquals("obj. dir.", com.example.domain.InterlinearCompactTextBuilder.formatFullModeGloss("obj"))
        assertEquals("e obj. dir.", com.example.domain.InterlinearCompactTextBuilder.formatFullModeGloss("e obj"))
        assertEquals("obj. dir. · eles", com.example.domain.InterlinearCompactTextBuilder.formatFullModeGloss("obj eles"))
        assertEquals("e obj. dir. · me", com.example.domain.InterlinearCompactTextBuilder.formatFullModeGloss("e obj me"))
        assertEquals("no princípio", com.example.domain.InterlinearCompactTextBuilder.formatFullModeGloss("no princípio"))
    }

    @Test
    fun auditStep4StrongLexicalEnrichmentIsVerified() {
        val baseDir = listOf(
            java.io.File("src/main/assets/estudos_ptbr"),
            java.io.File("app/src/main/assets/estudos_ptbr")
        ).firstOrNull { it.isDirectory }
        assertNotNull("Diretório estudos_ptbr não encontrado", baseDir)

        val rows = java.util.zip.GZIPInputStream(java.io.File(baseDir!!, "strong_lexicon_ptbr.tsv.gz").inputStream())
            .bufferedReader(Charsets.UTF_8).use { it.readLines() }
            .map { it.split('\t') }
        val byCode = rows.associateBy { it[0] }

        assertEquals(14294, rows.size)
        assertTrue("Todas as linhas devem ter 11 colunas (incluindo BDB/Thayer e Abbott-Smith)", rows.all { it.size == 11 })

        // No unbalanced parens or broken leading punctuation in shortDef
        for (r in rows) {
            val sd = r[4].trim()
            assertEquals("Parênteses desbalanceados em ${r[0]}: $sd", sd.count { it == '(' }, sd.count { it == ')' })
            assertTrue("Início inválido em ${r[0]}: $sd", sd.isEmpty() || sd[0] !in "-–—:,;/(")
        }

        // Fixed high-frequency mistranslations
        assertEquals("Cidade, povoação fortificada, metrópole", byCode["H5892"]!![4])
        assertEquals("Casa, templo, família, morada, dinastia", byCode["H1004"]!![4])
        assertTrue(byCode["H1004"]!![7].contains("Substantivo masculino"))
        assertEquals("Ele, ela, aquele, aquilo, o mesmo", byCode["H1931"]!![4])
        assertEquals("Levantar-se, erguer-se, estabelecer, cumprir", byCode["H6965"]!![4])
        assertEquals("Ele, ela, isso, mesmo, próprio", byCode["G846"]!![4])
        assertEquals("Para, a, até, em direção a, junto a", byCode["H413"]!![4])
        assertEquals("Que, porque, pois, visto que", byCode["G3754"]!![4])
        assertEquals("Este, esta, isto, esse, essa", byCode["G3778"]!![4])
        assertEquals("Assim, desse modo, igualmente, tão", byCode["G3779"]!![4])
        assertEquals("Obra, feito, trabalho, ação, criação", byCode["H4639"]!![4])

        // Multi-sense + classical lexicon coverage
        val multiSenseCount = rows.count { "1. " in it[5] && "2. " in it[5] }
        val classicalCount = rows.count { it[9].isNotBlank() && it[10].isNotBlank() }
        assertTrue("Esperado >= 220 verbetes multi-acepção, obtido $multiSenseCount", multiSenseCount >= 220)
        assertTrue("Esperado >= 160 verbetes com notas BDB/Thayer e Abbott-Smith, obtido $classicalCount", classicalCount >= 160)

        // Flagship theological entries include distinct classical notes for ExegeticalFormatter
        for (code in listOf("G26", "G3056", "G4102", "H3068", "H2617", "H7965", "H6944")) {
            val r = byCode[code]!!
            assertTrue("BDB/Thayer ausente em $code", r[9].isNotBlank())
            assertTrue("Abbott-Smith/Etimologia ausente em $code", r[10].isNotBlank())
            val view = com.example.domain.ExegeticalFormatter.consolidateStrongEntry(
                shortDef = r[4],
                detailedDef = r[5].replace("\\n", "\n"),
                bdbThayerDef = r[9].replace("\\n", "\n"),
                abbottSmithNotes = r[10].replace("\\n", "\n"),
                etymology = r[6],
                usageSummary = r[7],
                isHebrew = code.startsWith("H")
            )
            assertTrue("Acepções unificadas vazias em $code", view.unifiedSenses.isNotEmpty())
            assertTrue("Seções clássicas ausentes em $code", view.classicalAdditions.isNotEmpty())
        }
    }

    @Test
    fun auditAllImprovementsRegressionIsVerified() {
        val baseDir = listOf(
            java.io.File("src/main/assets/estudos_ptbr"),
            java.io.File("app/src/main/assets/estudos_ptbr")
        ).firstOrNull { it.isDirectory }
        assertNotNull("Diretório estudos_ptbr não encontrado", baseDir)

        fun readGzip(rel: String): List<String> =
            java.util.zip.GZIPInputStream(java.io.File(baseDir!!, rel).inputStream())
                .bufferedReader(Charsets.UTF_8).use { it.readLines() }

        // 1. All 11 remaining English-stopword glosses in interlinear_books fixed
        val fixedGlossExpectations = mapOf(
            "6:12:23:3" to "da região de",
            "9:25:18:13" to "seás de",
            "11:4:11:4" to "região de",
            "12:9:3:11" to "te ungi",
            "12:9:6:15" to "te ungi",
            "12:9:12:15" to "te ungi",
            "19:69:2:2" to "em lodo de",
            "20:8:16:6" to "juízes de",
            "23:15:1:12" to "Quir de",
            "23:40:23:4" to "juízes de",
            "24:21:13:5" to "rocha de"
        )
        val forbiddenEnglishFragments = listOf(
            "eu unto tu", "em mire of", "o rock of", "-juizes of", "naftath of", "seahs of", "kir of"
        )
        val actualFixedGlosses = mutableMapOf<String, String>()
        for (bookId in listOf(6, 9, 11, 12, 19, 20, 23, 24)) {
            val rows = readGzip("interlinear_books/book_$bookId.tsv.gz").map { it.split('\t') }
            for (r in rows) {
                val key = "${r[0]}:${r[1]}:${r[2]}:${r[3]}"
                val g = r[9]
                if (key in fixedGlossExpectations) {
                    actualFixedGlosses[key] = g
                }
                val gl = g.lowercase()
                for (bad in forbiddenEnglishFragments) {
                    assertFalse("Resíduo em inglês '$bad' em $key -> $g", gl.contains(bad))
                }
            }
        }
        assertEquals(fixedGlossExpectations.size, actualFixedGlosses.size)
        for ((key, expected) in fixedGlossExpectations) {
            assertEquals("Glosa corrigida divergente em $key", expected, actualFixedGlosses[key])
        }

        // 2. Top-400 Strong enrichment + mistranslation fixes
        val rows = readGzip("strong_lexicon_ptbr.tsv.gz").map { it.split('\t') }
        val byCode = rows.associateBy { it[0] }
        val multiSenseCount = rows.count { "1. " in it[5] && "2. " in it[5] }
        val classicalCount = rows.count { it.size >= 11 && it[9].isNotBlank() && it[10].isNotBlank() }
        assertTrue("Esperado >= 430 verbetes multi-acepção, obtido $multiSenseCount", multiSenseCount >= 430)
        assertTrue("Esperado >= 370 verbetes com notas clássicas, obtido $classicalCount", classicalCount >= 370)

        assertTrue(byCode["H4057"]!![4].contains("deserto", ignoreCase = true))
        assertTrue(byCode["H7704"]!![4].contains("campo", ignoreCase = true))
        assertTrue(byCode["H6030"]!![4].contains("responder", ignoreCase = true))
        assertTrue(byCode["H899"]!![4].contains("veste", ignoreCase = true))
        assertTrue(byCode["H1540"]!![4].contains("revelar", ignoreCase = true))
        assertTrue(byCode["H7130"]!![4].contains("íntimo", ignoreCase = true))
        assertTrue(byCode["G2147"]!![4].contains("encontrar", ignoreCase = true))
        assertTrue(byCode["H1984"]!![4].contains("louvar", ignoreCase = true))
        assertTrue(byCode["H4150"]!![4].contains("tempo determinado", ignoreCase = true))

        // 3. Compact copy analysis formatting (with transliteration + active translation)
        val line = com.example.domain.InterlinearCompactTextBuilder.build(
            listOf(
                InterlinearWord(
                    bookId = 43, chapter = 1, verse = 1, wordOrder = 1,
                    originalText = "Ἐν", transliteration = "En",
                    strongCode = "G1722", morphCode = "PREP", lemma = "ἐν", glossPt = "no"
                ),
                InterlinearWord(
                    bookId = 43, chapter = 1, verse = 1, wordOrder = 2,
                    originalText = "ἀρχῇ", transliteration = "arche",
                    strongCode = "G0746", morphCode = "N-DSF", lemma = "ἀρχή", glossPt = "princípio"
                )
            )
        )
        val copiedWithAll = com.example.domain.InterlinearCompactTextBuilder.buildCompactCopyAnalysis(
            referenceHeader = "João 1:1",
            compactLine = line,
            includeTransliteration = true,
            activeTranslationLabel = "kja",
            activeTranslationText = "No princípio era o Verbo"
        )
        assertTrue(copiedWithAll.contains("João 1:1"))
        assertTrue(copiedWithAll.contains("Original: Ἐν ἀρχῇ"))
        assertTrue(copiedWithAll.contains("Transliteração: En arche"))
        assertTrue(copiedWithAll.contains("Tradução literal: no princípio"))
        assertTrue(copiedWithAll.contains("KJA: No princípio era o Verbo"))

        val copiedNoTranslit = com.example.domain.InterlinearCompactTextBuilder.buildCompactCopyAnalysis(
            referenceHeader = "João 1:1",
            compactLine = line,
            includeTransliteration = false,
            activeTranslationLabel = null,
            activeTranslationText = null
        )
        assertFalse(copiedNoTranslit.contains("Transliteração:"))
        assertFalse(copiedNoTranslit.contains("KJA:"))

        // 4. KJA shortName standardized in BundledPortugueseStudyInstaller and OfflineDbImporter
        val installerSrc = java.io.File(baseDir!!.parentFile!!.parentFile!!, "java/com/example/domain/BundledPortugueseStudyInstaller.kt").readText()
        val importerSrc = java.io.File(baseDir.parentFile!!.parentFile!!, "java/com/example/domain/OfflineDbImporter.kt").readText()
        assertFalse("Rótulo legado 'King James' encontrado em BundledPortugueseStudyInstaller", installerSrc.contains("\"King James\""))
        assertFalse("Rótulo legado 'King James' encontrado em OfflineDbImporter", importerSrc.contains("\"King James\""))
    }
}


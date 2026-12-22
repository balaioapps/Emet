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
        assertEquals(21568, totalEntries)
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

        // Strong: 0 English remnants & 0 diverging canonical duplicate pairs
        assertEquals(strongByCode["G0239"], strongByCode["G239"])
        assertEquals(strongByCode["G0687"], strongByCode["G687"])
        assertEquals(strongByCode["G0848"], strongByCode["G848"])
        assertEquals(strongByCode["G0933"], strongByCode["G933"])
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
}

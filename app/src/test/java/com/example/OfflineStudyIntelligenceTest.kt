package com.example

import com.example.data.model.BibleBook
import com.example.data.model.BibleVerse
import com.example.data.model.VerseCommentary
import com.example.domain.AssistantActiveRef
import com.example.domain.AssistantAnswerPayload
import com.example.domain.AssistantCommentaryHit
import com.example.domain.AssistantConversationContext
import com.example.domain.AssistantDictHit
import com.example.domain.AssistantFollowUpIntent
import com.example.domain.AssistantOutlineConverter
import com.example.domain.AssistantPanoramaHit
import com.example.domain.AssistantPersonalNoteHit
import com.example.domain.AssistantStrongHit
import com.example.domain.AssistantTranslationComparison
import com.example.domain.AssistantVerseHit
import com.example.domain.AssistantModelStatus
import com.example.domain.BiblicalCharacterCatalog
import com.example.domain.E5LiteRtBackend
import com.example.domain.EmbeddingGemmaBackend
import com.example.domain.ExtractedSourceKind
import com.example.domain.OfflineBiblicalAssistantEngine
import com.example.domain.OfflineNarrativeSynthesizer
import com.example.domain.OfflineOutlineStructurer
import com.example.domain.OfflinePortugueseProofreader
import com.example.domain.OfflineReferenceDetector
import com.example.domain.PersonQuestionAspect
import com.example.domain.PtBrLiteRtNeuralEngine
import com.example.domain.SentencePieceTokenizer
import com.example.domain.XlmrUnigramTokenizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OfflineStudyIntelligenceTest {

    private val sampleBooks = listOf(
        BibleBook(1, "Gênesis", "Gn", "AT", "HEBREW", 50),
        BibleBook(18, "Jó", "Jó", "AT", "HEBREW", 42),
        BibleBook(19, "Salmos", "Sl", "AT", "HEBREW", 150),
        BibleBook(43, "João", "Jo", "NT", "GREEK", 21),
        BibleBook(45, "Romanos", "Rm", "NT", "GREEK", 16),
        BibleBook(46, "1 Coríntios", "1Co", "NT", "GREEK", 16),
        BibleBook(50, "Filipenses", "Fp", "NT", "GREEK", 4)
    )

    @Test
    fun proofreaderFixesSafePortugueseErrors() {
        val raw = "nao  devemos   perder a fe ,pois deus e fiel e tambem nao esquece nossa oracao ."
        val result = OfflinePortugueseProofreader.proofread(raw)

        assertTrue(result.totalFixes > 0)
        assertTrue("Expected accented não: ${result.text}", result.text.contains("Não") || result.text.contains("não"))
        assertTrue("Expected accented fé: ${result.text}", result.text.contains("fé"))
        assertTrue("Expected accented também: ${result.text}", result.text.contains("também"))
        assertTrue("Expected accented oração: ${result.text}", result.text.contains("oração"))
        assertTrue("Expected no space before comma: ${result.text}", !result.text.contains(" ,"))
        assertTrue("Expected no space before period: ${result.text}", !result.text.contains(" ."))
    }

    @Test
    fun referenceDetectorDistinguishesJobFromJohnAndHandlesRanges() {
        val text = "Leia Jó 1:21 e compare com Jo 3:16-18, além de Sl 23, 1Co 13:4 e Rm 8:28."
        val refs = OfflineReferenceDetector.detectAll(text, sampleBooks)
        val labels = refs.map { it.label }

        assertTrue("Should detect Jó 1:21, got $labels", "Jó 1:21" in labels)
        assertTrue("Should detect João 3:16-18, got $labels", "João 3:16-18" in labels)
        assertTrue("Should detect Salmos 23, got $labels", "Salmos 23" in labels)
        assertTrue("Should detect 1 Coríntios 13:4, got $labels", "1 Coríntios 13:4" in labels)
        assertTrue("Should detect Romanos 8:28, got $labels", "Romanos 8:28" in labels)
    }

    @Test
    fun outlineStructurerOrganizesTextWithoutInventingContent() {
        val raw = """
            A Paz que Excede Todo Entendimento
            Texto-base: Filipenses 4:6-7

            Introdução:
            Vivemos dias dificeis, mas a oracao traz descanso verdadeiro.

            1. Entregar a ansiedade a Deus
            Conforme Fp 4:6, nao devemos andar ansiosos por coisa alguma.

            2. Receber a paz que guarda o coracao
            Romanos 8:28 confirma que Deus opera em todas as coisas.

            Conclusão:
            Permaneça firme na fe e na oracao.
        """.trimIndent()

        val preview = OfflineOutlineStructurer.structure(
            rawText = raw,
            sourceName = "sermao_paz.txt",
            sourceKind = ExtractedSourceKind.TXT,
            books = sampleBooks,
            applyProofreading = true
        )

        assertEquals("A Paz que Excede Todo Entendimento", preview.title)
        assertEquals("Filipenses 4:6-7", preview.baseReference)
        assertTrue(preview.introduction.contains("oração"))
        assertEquals(2, preview.topics.size)
        assertEquals("Entregar a ansiedade a Deus", preview.topics[0].title)
        assertTrue(preview.topics[0].linkedReferences.contains("Filipenses 4:6"))
        assertTrue(preview.topics[1].linkedReferences.contains("Romanos 8:28"))
        assertTrue(preview.conclusion.contains("fé"))
        assertTrue(preview.proofreadFixesCount > 0)
    }

    @Test
    fun referenceDetectorHandlesOrdinalsAndNfdDecomposedAccents() {
        val nfdJohn = "Joa\u0303o 3:16 e 1\u00aa Joa\u0303o 4:8, 2\u00ba Tm 3:16"
        val books = sampleBooks + listOf(
            com.example.data.model.BibleBook(55, "2 Timóteo", "2Tm", "NT", "GREEK", 4),
            com.example.data.model.BibleBook(62, "1 João", "1Jo", "NT", "GREEK", 5)
        )
        val refs = OfflineReferenceDetector.detectAll(nfdJohn, books)
        val labels = refs.map { it.label }

        assertTrue("Expected João 3:16 in $labels", "João 3:16" in labels)
        assertTrue("Expected 1 João 4:8 in $labels", "1 João 4:8" in labels)
        assertTrue("Expected 2 Timóteo 3:16 in $labels", "2 Timóteo 3:16" in labels)
    }

    @Test
    fun outlineStructurerHandlesRomanSectionsAndDashTopics() {
        val raw = """
            I. Introdução
            Saudacao inicial aos irmaos.

            1 - O PROPÓSITO DE DEUS
            Salmos 23 mostra o cuidado do Pastor.

            II. CONCLUSÃO
            Andemos em paz.
        """.trimIndent()

        val preview = OfflineOutlineStructurer.structure(
            rawText = raw,
            sourceName = "roman.txt",
            sourceKind = ExtractedSourceKind.TXT,
            books = sampleBooks,
            applyProofreading = true
        )

        assertTrue(preview.introduction.contains("irmãos"))
        assertEquals(1, preview.topics.size)
        assertEquals("O Propósito de Deus", preview.topics[0].title)
        assertTrue(preview.conclusion.contains("Andemos em paz"))
    }

    @Test
    fun assistantFollowUpIntentAndContextDetectionWorkAccurately() {
        val origIntent = OfflineBiblicalAssistantEngine.classifyFollowUpIntent("E no original grego?")
        assertEquals(AssistantFollowUpIntent.ORIGINAL, origIntent)
        assertTrue(OfflineBiblicalAssistantEngine.isFollowUpQuery("E no original grego?", origIntent, emptyList()))

        val notesIntent = OfflineBiblicalAssistantEngine.classifyFollowUpIntent("O que tenho no Caderno?")
        assertEquals(AssistantFollowUpIntent.PERSONAL_NOTES, notesIntent)
        assertTrue(
            OfflineBiblicalAssistantEngine.isFollowUpQuery(
                "O que tenho no Caderno?",
                notesIntent,
                emptyList()
            )
        )

        val compIntent = OfflineBiblicalAssistantEngine.classifyFollowUpIntent("Compare nas traduções")
        assertEquals(AssistantFollowUpIntent.TRANSLATIONS, compIntent)
        assertTrue(OfflineBiblicalAssistantEngine.isFollowUpQuery("Compare nas traduções", compIntent, emptyList()))

        val freshTopicKw = OfflineBiblicalAssistantEngine.extractKeywords("O que significa graça no grego?")
        assertTrue("Expected graça in $freshTopicKw", freshTopicKw.any { it.contains("graç") || it.contains("grac") })
        assertFalse(
            OfflineBiblicalAssistantEngine.isFollowUpQuery(
                "O que significa graça no grego?",
                AssistantFollowUpIntent.ORIGINAL,
                freshTopicKw
            )
        )
    }

    @Test
    fun assistantExpandsStemsAndSynonymsWithoutHallucination() {
        val expanded = OfflineBiblicalAssistantEngine.expandWithSynonyms(
            listOf("perdoar", "desânimo", "santificação")
        )
        assertTrue("Expected perdão/misericórdia cluster: $expanded", expanded.any { it.contains("perd") || it.contains("miseric") })
        assertTrue("Expected consolo/sofrimento cluster: $expanded", expanded.any { it.contains("consolo") || it.contains("sofri") || it.contains("esperanc") })
        assertTrue("Expected santidade/santo cluster: $expanded", expanded.any { it.contains("sant") })
    }

    @Test
    fun assistantBalancesCommentariesAcrossTraditions() {
        val pool = listOf(
            VerseCommentary(1, 43, 3, 16, "Aquifer Study Notes", "COMENTARIO", "A1", "Aquifer 1"),
            VerseCommentary(2, 43, 3, 16, "Aquifer Study Notes", "COMENTARIO", "A2", "Aquifer 2"),
            VerseCommentary(3, 43, 3, 16, "Aquifer Study Notes", "COMENTARIO", "A3", "Aquifer 3"),
            VerseCommentary(4, 43, 3, 16, "Catena Patrística (Crisóstomo)", "COMENTARIO", "P1", "Patrística 1"),
            VerseCommentary(5, 19, 23, 1, "Nota Massorética (WLC)", "MASSORETICA", "M1", "Massorética 1")
        )
        val balanced = OfflineBiblicalAssistantEngine.balanceCommentaries(pool, limit = 3)
        assertEquals(3, balanced.size)
        assertTrue(balanced.any { it.source.contains("Aquifer") })
        assertTrue(balanced.any { it.source.contains("Catena") })
        assertTrue(balanced.any { it.type == "MASSORETICA" })
    }

    @Test
    fun assistantSearchesUnifiedTheologicalDictionaryWithAccentNormalization() {
        val hits = OfflineBiblicalAssistantEngine.searchUnifiedDictionary(listOf("justificacao"))
        assertTrue("Should find Justificação even without accents, got ${hits.map { it.termPt }}", hits.isNotEmpty())
        assertTrue(hits.any { it.termPt.contains("Justific", ignoreCase = true) })
    }

    @Test
    fun assistantOutlineConverterBuildsCompleteAutoSavedDraftFromGroundTruth() {
        val payload = AssistantAnswerPayload(
            summary = "Análise offline de João 3:16.",
            sourceBadges = listOf("KJF", "Strong", "Aquifer", "Caderno"),
            verses = listOf(
                AssistantVerseHit(
                    bookId = 43,
                    chapter = 3,
                    verse = 16,
                    referenceLabel = "João 3:16",
                    text = "Porque Deus amou o mundo de tal maneira...",
                    translationShortName = "KJF"
                )
            ),
            comparisonReferenceLabel = "João 3:16",
            comparisonBookId = 43,
            comparisonChapter = 3,
            comparisonVerse = 16,
            translationComparisons = listOf(
                AssistantTranslationComparison("pt-kjf", "KJF", "King James Fiel", "Porque Deus amou o mundo...", false),
                AssistantTranslationComparison("pt-arc", "ARC", "Almeida Revista e Corrigida", "Porque Deus amou o mundo de tal maneira...", false)
            ),
            personalNotes = listOf(
                AssistantPersonalNoteHit(43, 3, 16, "João 3:16", "Amor de Deus", "Anotação pessoal no caderno.", highlightThemeLabel = "Promessa")
            ),
            strongEntries = listOf(
                AssistantStrongHit("G0025", "ἀγαπάω", "agapao", "Grego", "Amar incondicionalmente")
            ),
            dictionaryEntries = listOf(
                AssistantDictHit("Graça (Charis)", "Soteriologia", "χάρις", listOf("G5485"), "Favor imerecido de Deus.")
            ),
            commentaries = listOf(
                AssistantCommentaryHit("Aquifer", "João 3:16", "Amor sacrificial", "Deus entrega o Filho.", 43, 3, 16, "Aquifer")
            ),
            bookPanoramas = listOf(
                AssistantPanoramaHit(43, "João", "Evangelhos", "Apóstolo João", "c. 85–95 d.C.", "Igrejas da Ásia", "Divindade de Cristo", "Pisteuo")
            ),
            updatedContext = AssistantConversationContext(
                activeRefs = listOf(AssistantActiveRef(43, 3, 16, 16, "João 3:16")),
                activeStrongCodes = listOf("G0025")
            )
        )

        val draft = AssistantOutlineConverter.buildOutlineDraft(
            question = "Explique João 3:16",
            answer = payload,
            primaryTranslationId = "pt-kjf",
            primaryTranslationShortName = "KJF",
            now = 1_700_000_000_000L
        )

        assertTrue(draft.isOpen)
        assertTrue(draft.autoSaveEnabled)
        assertEquals("João 3:16 (KJF)", draft.baseReference)
        assertTrue(draft.introductionRich.contains("Porque Deus amou o mundo de tal maneira..."))
        assertTrue(draft.introductionRich.contains("Apóstolo João"))
        assertTrue(draft.introductionRich.contains("Amor de Deus"))
        assertTrue(draft.topics.size >= 3)
        assertTrue(draft.topics.any { it.strongRefs.contains("G0025") })
        assertTrue(draft.trayItems.any { it.referenceLabel == "João 3:16" })
    }

    @Test
    fun detectorIdentifiesBookMentionsSafelyWithoutChapterNumbers() {
        val books = sampleBooks + listOf(
            BibleBook(8, "Rute", "Rt", "AT", "HEBREW", 4),
            BibleBook(44, "Atos", "At", "NT", "GREEK", 28),
            BibleBook(66, "Apocalipse", "Ap", "NT", "GREEK", 22)
        )

        assertEquals(45, OfflineReferenceDetector.detectMentionedBook("Quem escreveu Romanos?", books)?.id)
        assertEquals(66, OfflineReferenceDetector.detectMentionedBook("Qual o tema de Apocalipse?", books)?.id)
        assertEquals(8, OfflineReferenceDetector.detectMentionedBook("Contexto do livro de Rute", books)?.id)
        assertEquals(18, OfflineReferenceDetector.detectMentionedBook("Qual o contexto de Jó?", books)?.id)
        // Common Portuguese word "atos" without a book cue should not falsely trigger Acts
        assertNull(OfflineReferenceDetector.detectMentionedBook("Como ter atos de amor e perdão?", books))
    }

    @Test
    fun detectorResolvesRelativeFollowUpReferencesAcrossVersesAndChapters() {
        val booksById = sampleBooks.associateBy { it.id }
        val activeJohn316 = AssistantActiveRef(43, 3, 16, 16, "João 3:16")

        val nextVerse = OfflineReferenceDetector.resolveRelativeFollowUpRef("E o verso seguinte?", activeJohn316, booksById)
        assertEquals("João 3:17", nextVerse?.label)

        val prevVerse = OfflineReferenceDetector.resolveRelativeFollowUpRef("Verso anterior", activeJohn316, booksById)
        assertEquals("João 3:15", prevVerse?.label)

        val explicitVerse = OfflineReferenceDetector.resolveRelativeFollowUpRef("e o versículo 20?", activeJohn316, booksById)
        assertEquals("João 3:20", explicitVerse?.label)

        val explicitChapter = OfflineReferenceDetector.resolveRelativeFollowUpRef("e no capítulo 8?", activeJohn316, booksById)
        assertEquals("João 8", explicitChapter?.label)

        val endOfCh3 = AssistantActiveRef(43, 3, 36, 36, "João 3:36")
        val rolledOver = OfflineReferenceDetector.resolveRelativeFollowUpRef("próximo versículo", endOfCh3, booksById)
        assertEquals("João 4:1", rolledOver?.label)
    }

    @Test
    fun assistantInflectionsAndMultiTermRankingBeatGenesisOrder() {
        val inflections = OfflineBiblicalAssistantEngine.generatePortugueseInflections("perdoar")
        assertTrue("Expected conjugated/stem forms in $inflections", inflections.any { it.startsWith("perdo") })

        val pluralInflections = OfflineBiblicalAssistantEngine.generatePortugueseInflections("corações")
        assertTrue("Expected singular coracao in $pluralInflections", "coracao" in pluralInflections)

        val genesisSingleHit = BibleVerse(
            translationId = "pt-kjf",
            bookId = 1,
            chapter = 15,
            verse = 1,
            text = "E invocou ali o nome do Senhor em oração diante do altar."
        )
        val philMultiHit = BibleVerse(
            translationId = "pt-kjf",
            bookId = 50,
            chapter = 4,
            verse = 6,
            text = "Não estejais inquietos por coisa alguma; antes as vossas petições sejam conhecidas diante de Deus pela oração e súplica."
        )
        val keyPassageHit = BibleVerse(
            translationId = "pt-kjf",
            bookId = 43,
            chapter = 14,
            verse = 27,
            text = "Deixo-vos a paz, a minha paz vos dou; não vo-la dou como o mundo a dá."
        )

        val ranked = OfflineBiblicalAssistantEngine.scoreAndRankThematicVerses(
            candidates = listOf(genesisSingleHit, philMultiHit, keyPassageHit),
            coreKeywords = listOf("inquietos", "oração"),
            expandedTerms = listOf("ansiedade", "paz"),
            keyPassageKeys = setOf("43:14:27"),
            personalNoteKeys = emptySet(),
            booksById = sampleBooks.associateBy { it.id },
            translationShortName = "KJF",
            limit = 5
        )

        assertEquals(3, ranked.size)
        // Filipenses 4:6 matches BOTH core terms -> must rank #1 ahead of Genesis 15:1!
        assertEquals("Filipenses 4:6", ranked[0].referenceLabel)
        assertTrue(ranked[0].badge.contains("Combina 2 termos"))
        // João 14:27 is a curated key passage + synonym -> ranks ahead of unrelated Genesis verse
        assertEquals("João 14:27", ranked[1].referenceLabel)
        assertEquals("Passagem-chave", ranked[1].badge)
    }

    @Test
    fun assistantSynthesizesDirectGroundedSummariesPerIntent() {
        val origSummary = OfflineBiblicalAssistantEngine.synthesizeReferenceSummary(
            primaryRefLabel = "João 3:16",
            anchorLabel = "João 3:16",
            translationShortName = "KJF",
            focusIntent = AssistantFollowUpIntent.ORIGINAL,
            isContextFollowUp = true,
            verses = listOf(AssistantVerseHit(43, 3, 16, "João 3:16", "Porque Deus amou...", "KJF")),
            comparisons = emptyList(),
            personalNotes = emptyList(),
            strongEntries = listOf(AssistantStrongHit("G0025", "ἀγαπάω", "agapao", "Grego", "amar incondicionalmente")),
            commentaries = emptyList(),
            panoramas = emptyList(),
            harmonyEvents = emptyList(),
            citations = emptyList(),
            crossReferences = emptyList(),
            devotionals = emptyList()
        )
        assertTrue("Expected Strong lemma directly in summary: $origSummary", origSummary.contains("G0025") && origSummary.contains("agapao"))

        val topicSummary = OfflineBiblicalAssistantEngine.synthesizeTopicSummary(
            searchedLabel = "graça",
            focusIntent = AssistantFollowUpIntent.DICTIONARY,
            isContextFollowUp = false,
            prefersOriginal = false,
            verses = listOf(AssistantVerseHit(49, 2, 8, "Efésios 2:8", "Porque pela graça sois salvos...", "KJF")),
            comparisons = emptyList(),
            personalNotes = emptyList(),
            strongEntries = emptyList(),
            dictionaryEntries = listOf(
                AssistantDictHit("Graça (Charis)", "Soteriologia", "χάρις", listOf("G5485"), "Favor imerecido de Deus aos pecadores.")
            ),
            commentaries = emptyList(),
            panoramas = emptyList(),
            badges = listOf("1 verbete(s)", "1 versículo(s)")
        )
        assertTrue("Expected dictionary definition in summary: $topicSummary", topicSummary.contains("Favor imerecido"))
        assertTrue("Expected highlighted ref in summary: $topicSummary", topicSummary.contains("Efésios 2:8"))
    }

    @Test
    fun detectorHandlesFuzzyBookTyposAndCrossBookFollowUpCues() {
        val books = sampleBooks + listOf(
            BibleBook(40, "Mateus", "Mt", "NT", "GREEK", 28),
            BibleBook(41, "Marcos", "Mc", "NT", "GREEK", 16),
            BibleBook(42, "Lucas", "Lc", "NT", "GREEK", 24),
            BibleBook(66, "Apocalipse", "Ap", "NT", "GREEK", 22)
        )

        assertEquals(66, OfflineReferenceDetector.detectMentionedBook("Qual o tema de apocalipce?", books)?.id)
        assertEquals(50, OfflineReferenceDetector.detectMentionedBook("Resumo de felipenses", books)?.id)

        assertTrue(OfflineReferenceDetector.isCrossBookFollowUpCue("e em Mateus?"))
        assertTrue(OfflineReferenceDetector.isCrossBookFollowUpCue("como Lucas conta?"))
        assertTrue(OfflineReferenceDetector.isCrossBookFollowUpCue("e em Romanos?"))
        assertEquals(42, OfflineReferenceDetector.detectMentionedBook("como Lucas conta?", books)?.id)
        assertEquals(40, OfflineReferenceDetector.detectMentionedBook("e em Mateus?", books)?.id)
        // Regular sentence mentioning a proper name without cross-book or book cue must not match Gospel book
        assertNull(OfflineReferenceDetector.detectMentionedBook("Lucas foi ao culto ontem", books))
    }

    @Test
    fun assistantSelectsWholeChapterKeyVersesInCanonicalOrder() {
        val verses = (1..16).map { v ->
            BibleVerse(
                translationId = "pt-kjf",
                bookId = 45,
                chapter = 8,
                verse = v,
                text = "Texto de exemplo do versículo $v com extensão suficiente para estudo bíblico."
            )
        }
        val selection = OfflineBiblicalAssistantEngine.selectWholeChapterKeyVerses(
            chapterVerses = verses,
            bookName = "Romanos",
            translationShortName = "KJF",
            panoramaKeyVerse = 1,
            dictKeyVerses = setOf(14),
            cadernoVerses = setOf(9),
            citationVerses = setOf(11),
            maxHighlights = 6
        )

        assertEquals(6, selection.highlightedVerses.size)
        val nums = selection.highlightedVerses.map { it.verse }
        assertTrue("Expected panorama key verse 1 in $nums", 1 in nums)
        assertTrue("Expected Caderno verse 9 in $nums", 9 in nums)
        assertTrue("Expected citation verse 11 in $nums", 11 in nums)
        assertTrue("Expected dictionary verse 14 in $nums", 14 in nums)
        assertEquals("Highlights should be sorted canonically", nums.sorted(), nums)
        assertEquals(1, selection.topAnchorVerse)
    }

    @Test
    fun assistantRanksStrongHitsByExactGlossAndDictLinkBeforeDetailedDef() {
        val buriedMention = com.example.data.model.StrongEntry(
            code = "G0001",
            language = "GREEK",
            lemma = "ἄλφα",
            transliteration = "alpha",
            pronunciation = "al-fah",
            shortDef = "primeira letra",
            detailedDef = "Usado também em saudações desejando paz e graça.",
            etymology = "",
            usageSummary = ""
        )
        val exactPeace = com.example.data.model.StrongEntry(
            code = "G1515",
            language = "GREEK",
            lemma = "εἰρήνη",
            transliteration = "eirene",
            pronunciation = "i-ray-nay",
            shortDef = "paz, tranquilidade, harmonia",
            detailedDef = "Estado de paz espiritual com Deus.",
            etymology = "",
            usageSummary = ""
        )

        val ranked = OfflineBiblicalAssistantEngine.scoreAndRankStrongHits(
            entries = listOf(buriedMention, exactPeace),
            queryTerms = listOf("paz"),
            preferredDictCodes = setOf("G1515"),
            limit = 4
        )
        assertEquals(2, ranked.size)
        assertEquals("G1515", ranked[0].code)
    }

    @Test
    fun assistantMatchesHarmonyEventsAndExactCompoundPhrasesAndFuzzyDict() {
        val harmony = OfflineBiblicalAssistantEngine.searchHarmonyEventsByQuery(
            rawQuestion = "Onde está o sermão do monte?",
            keywords = listOf("sermão", "monte")
        )
        assertTrue("Expected Sermon on the Mount harmony event", harmony.any { it.id == "sermao_monte_planicie" })

        val fuzzyDict = OfflineBiblicalAssistantEngine.searchUnifiedDictionary(listOf("justificassao"))
        assertTrue("Expected Justificação via bounded typo tolerance, got ${fuzzyDict.map { it.termPt }}",
            fuzzyDict.any { it.termPt.contains("Justific", ignoreCase = true) }
        )

        val looseMatch = BibleVerse(
            translationId = "pt-kjf",
            bookId = 1,
            chapter = 4,
            verse = 2,
            text = "O pastor cuidava das ovelhas e tudo era bom."
        )
        val exactPhrase = BibleVerse(
            translationId = "pt-kjf",
            bookId = 43,
            chapter = 10,
            verse = 11,
            text = "Eu sou o bom pastor; o bom pastor dá a sua vida pelas ovelhas."
        )
        val ranked = OfflineBiblicalAssistantEngine.scoreAndRankThematicVerses(
            candidates = listOf(looseMatch, exactPhrase),
            coreKeywords = listOf("bom", "pastor"),
            expandedTerms = emptyList(),
            keyPassageKeys = emptySet(),
            personalNoteKeys = emptySet(),
            booksById = sampleBooks.associateBy { it.id },
            translationShortName = "KJF",
            limit = 5,
            exactPhrases = listOf("bom pastor")
        )
        assertEquals("João 10:11", ranked[0].referenceLabel)
        assertEquals("Frase exata", ranked[0].badge)
    }

    private fun resolveMlAsset(name: String): File {
        val candidates = listOf(
            File("src/main/assets/ml_ptbr/$name"),
            File("app/src/main/assets/ml_ptbr/$name")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Missing ML asset in test runner: $name (checked ${candidates.map { it.absolutePath }})")
    }

    private fun warmUpRealTfliteAssetsForTest() {
        val config = resolveMlAsset("emet_ptbr_config.json").readText(Charsets.UTF_8)
        val semBytes = resolveMlAsset("emet_ptbr_semantic.tflite").readBytes()
        val intBytes = resolveMlAsset("emet_ptbr_intent.tflite").readBytes()
        PtBrLiteRtNeuralEngine.initializeFromStreamsForTest(config, semBytes, intBytes)
    }

    @Test
    fun ptBrLiteRtTfliteModelsEncodeSemanticsAndClassifyNaturalIntent() {
        warmUpRealTfliteAssetsForTest()

        // 1) Semantic proximity on bundled .tflite weights
        val qExhausted = PtBrLiteRtNeuralEngine.encodeSemanticBlocking("estou esgotado e sem forças para continuar")
        val vRest = PtBrLiteRtNeuralEngine.encodeSemanticBlocking("descanso, paz, consolo para a alma cansada e abatida")
        val vMoney = PtBrLiteRtNeuralEngine.encodeSemanticBlocking("dinheiro, riquezas, ofertas, dízimo e mordomia financeira")
        assertTrue("Semantic output must be non-empty", qExhausted.isNotEmpty())
        val simRest = PtBrLiteRtNeuralEngine.cosineSimilarity(qExhausted, vRest)
        val simMoney = PtBrLiteRtNeuralEngine.cosineSimilarity(qExhausted, vMoney)
        assertTrue("Expected exhausted query closer to rest ($simRest) than money ($simMoney)", simRest > simMoney + 0.25f)

        val semanticDictHits = PtBrLiteRtNeuralEngine.searchSemanticDictionary(qExhausted, limit = 4, minSimilarity = 0.25f)
        assertTrue("Expected semantic dictionary hits from TFLite index", semanticDictHits.isNotEmpty())

        // 2) Natural intent + tone classification on bundled .tflite classifier
        val comp = PtBrLiteRtNeuralEngine.classifyIntentBlocking("Qual a diferença entre graça e misericórdia?")
        assertNotNull(comp)
        assertTrue("Expected comparative flag for difference query, got $comp", comp!!.isComparative)

        val causal = PtBrLiteRtNeuralEngine.classifyIntentBlocking("Por que Deus permite tanto sofrimento?")
        assertNotNull(causal)
        assertTrue("Expected causal flag for why query, got $causal", causal!!.isCausalWhy)

        val pastoral = PtBrLiteRtNeuralEngine.classifyIntentBlocking("Estou muito ansioso e não consigo dormir à noite")
        assertNotNull(pastoral)
        assertTrue("Expected pastoral counsel flag, got $pastoral", pastoral!!.isPastoralCounsel)

        val original = PtBrLiteRtNeuralEngine.classifyIntentBlocking("Qual é a palavra grega usada para graça?")
        assertNotNull(original)
        assertEquals(AssistantFollowUpIntent.ORIGINAL, original!!.suggestedFocusIntent)
    }

    @Test
    fun extractiveQaPicksAnsweringSentenceAndSynthesizerBuildsMultiParagraphNarrative() {
        warmUpRealTfliteAssetsForTest()

        val commentary = "Este texto abre a segunda seção da carta escrita em Éfeso durante o inverno. " +
            "Paulo relembra brevemente a saudação inicial aos leitores da Ásia Menor. " +
            "A razão pela qual Deus permite a provação é produzir perseverança e caráter aprovado no crente."
        val query = "Por que Deus permite a provação?"
        val qVec = PtBrLiteRtNeuralEngine.encodeSemanticBlocking(query)
        val extracted = OfflineNarrativeSynthesizer.extractBestPassage(
            text = commentary,
            queryTerms = listOf("Deus", "provação"),
            queryVector = qVec,
            isCausalWhy = true,
            maxChars = 175
        )
        assertTrue(
            "Expected extractive QA to select sentence 3 explaining 'provação', got: $extracted",
            extracted.contains("produzir perseverança")
        )

        // Multi-paragraph synthesis for comparative question
        val compIntent = PtBrLiteRtNeuralEngine.classifyIntentBlocking("Qual a diferença entre graça e misericórdia?")
        val narrative = OfflineNarrativeSynthesizer.synthesizeTopicNarrative(
            searchedLabel = "graça, misericórdia",
            focusIntent = AssistantFollowUpIntent.NONE,
            neuralIntent = compIntent,
            isContextFollowUp = false,
            prefersOriginal = false,
            verses = listOf(
                AssistantVerseHit(49, 2, 8, "Efésios 2:8", "Porque pela graça sois salvos, por meio da fé.", "KJF")
            ),
            comparisons = emptyList(),
            personalNotes = emptyList(),
            strongEntries = listOf(
                AssistantStrongHit("G5485", "χάρις", "charis", "Grego", "favor imerecido"),
                AssistantStrongHit("G1656", "ἔλεος", "eleos", "Grego", "compaixão ativa")
            ),
            dictionaryEntries = listOf(
                AssistantDictHit("Graça", "Soteriologia", "χάρις", listOf("G5485"), "Favor imerecido concedido ao culpado."),
                AssistantDictHit("Misericórdia", "Atributos", "ἔλεος", listOf("G1656"), "Compaixão que retém o juízo merecido.")
            ),
            commentaries = listOf(
                AssistantCommentaryHit("Aquifer", "Efésios 2:8", "Salvação", "A graça dá o que não merecemos; a misericórdia poupa do que merecíamos.", 49, 2, 8, "Aquifer")
            ),
            panoramas = emptyList(),
            devotionals = emptyList(),
            badges = listOf("2 verbete(s)", "1 versículo(s)", "1 comentário(s)")
        )
        assertTrue("Expected multi-paragraph narrative, got:\n$narrative", narrative.contains("\n\n"))
        assertTrue("Expected comparison contrast in narrative, got:\n$narrative", narrative.contains("Graça") && narrative.contains("Misericórdia"))
    }

    @Test
    fun auditedShortKeywordFeWholeWordMatchingAndConceptualComparisonIntentWork() {
        val kws = OfflineBiblicalAssistantEngine.extractKeywords("Qual a diferença entre fé e obras?")
        assertTrue("Expected short word 'fé' preserved in $kws", kws.any { it == "fé" || it == "fe" })

        val dictFe = OfflineBiblicalAssistantEngine.searchUnifiedDictionary(listOf("fe"))
        assertTrue("Expected dictionary match for 'fe', got ${dictFe.map { it.termPt }}", dictFe.isNotEmpty())

        val falseSubstringVerse = BibleVerse(
            translationId = "pt-kjf",
            bookId = 1,
            chapter = 1,
            verse = 31,
            text = "E viu Deus tudo quanto tinha feito, e eis que era muito bom."
        )
        val realFaithVerse = BibleVerse(
            translationId = "pt-kjf",
            bookId = 58,
            chapter = 11,
            verse = 1,
            text = "Ora, a fé é o firme fundamento das coisas que se esperam."
        )
        val booksWithHebrews = sampleBooks + BibleBook(58, "Hebreus", "Hb", "NT", "GREEK", 13)
        val ranked = OfflineBiblicalAssistantEngine.scoreAndRankThematicVerses(
            candidates = listOf(falseSubstringVerse, realFaithVerse),
            coreKeywords = listOf("fé"),
            expandedTerms = emptyList(),
            keyPassageKeys = emptySet(),
            personalNoteKeys = emptySet(),
            booksById = booksWithHebrews.associateBy { it.id },
            translationShortName = "KJF",
            limit = 5
        )
        assertEquals(1, ranked.size)
        assertEquals("Hebreus 11:1", ranked[0].referenceLabel)

        // Conceptual comparison must NOT hijack UI into Translation Comparison view
        assertEquals(
            AssistantFollowUpIntent.NONE,
            OfflineBiblicalAssistantEngine.classifyFollowUpIntent("Compare fé e obras")
        )
        assertEquals(
            AssistantFollowUpIntent.TRANSLATIONS,
            OfflineBiblicalAssistantEngine.classifyFollowUpIntent("Compare nas traduções")
        )
        assertEquals(
            AssistantFollowUpIntent.TRANSLATIONS,
            OfflineBiblicalAssistantEngine.classifyFollowUpIntent("Compare Romanos 8:28 nas traduções")
        )
    }

    @Test
    fun auditedBookOverviewStrongSynthesisAndSemanticPanoramaWork() {
        warmUpRealTfliteAssetsForTest()

        val qJust = PtBrLiteRtNeuralEngine.encodeSemanticBlocking("justificação pela fé e evangelho de Deus")
        val panHits = PtBrLiteRtNeuralEngine.searchSemanticPanorama(qJust, limit = 3, minSimilarity = 0.25f)
        assertTrue("Expected semantic panorama recommendations from TFLite index", panHits.isNotEmpty())

        val bookNarrative = OfflineNarrativeSynthesizer.synthesizeBookOverviewNarrative(
            bookName = "Romanos",
            panorama = AssistantPanoramaHit(
                bookId = 45,
                bookName = "Romanos",
                divisionLabel = "Cartas Paulinas",
                author = "Apóstolo Paulo",
                dateRange = "c. 57 d.C.",
                audienceAndContext = "Igreja em Roma",
                centralTheme = "A justiça de Deus revelada no evangelho pela fé.",
                keyWordOriginal = "dikaiosyne"
            ),
            keyVerseChapter = 1,
            keyVerseNumber = 17,
            topicKeywordsInBook = listOf("fé"),
            focusIntent = AssistantFollowUpIntent.NONE,
            neuralIntent = null,
            isContextFollowUp = true,
            verses = listOf(
                AssistantVerseHit(45, 1, 17, "Romanos 1:17", "O justo viverá pela fé.", "KJF")
            ),
            comparisons = emptyList(),
            commentaries = listOf(
                AssistantCommentaryHit("Aquifer", "Romanos 1:17", "Justiça pela fé", "Paulo resume toda a carta nesse versículo-chave.", 45, 1, 17, "Aquifer")
            ),
            strongEntries = emptyList(),
            personalNotes = emptyList(),
            badges = listOf("Panorama de Romanos", "1 versículo(s)")
        )
        assertTrue("Expected multi-paragraph book overview narrative", bookNarrative.contains("\n\n"))
        assertTrue("Expected context transition in Romanos", bookNarrative.contains("Romanos 1:17"))

        val strongNarrative = OfflineNarrativeSynthesizer.synthesizeStrongNarrative(
            strongCodes = listOf("G4102"),
            strongHits = listOf(AssistantStrongHit("G4102", "πίστις", "pistis", "Grego", "fé, confiança firme")),
            dictHits = listOf(AssistantDictHit("Fé", "Soteriologia", "πίστις", listOf("G4102"), "Confiança salvadora em Deus.")),
            verseHits = listOf(AssistantVerseHit(58, 11, 1, "Hebreus 11:1", "Ora, a fé é o firme fundamento...", "KJF")),
            personalNotes = emptyList(),
            isContextFollowUp = false
        )
        assertTrue("Expected multi-paragraph Strong narrative", strongNarrative.contains("\n\n"))
        assertTrue(strongNarrative.contains("G4102") && strongNarrative.contains("Hebreus 11:1"))

        val shortTermExtract = OfflineNarrativeSynthesizer.extractBestPassage(
            text = "Este capítulo descreve costumes antigos do templo em Jerusalém. A fé verdadeira descansa na promessa de Deus mesmo diante das provações.",
            queryTerms = listOf("fé"),
            maxChars = 110
        )
        assertTrue("Expected short term 'fé' to rank sentence 2, got: $shortTermExtract", shortTermExtract.contains("promessa de Deus"))
    }

    @Test
    fun personQueryJesabelBlocksOovNoiseRecoversSpellingAndSkipsEnglishInNarrative() {
        warmUpRealTfliteAssetsForTest()

        // 1) "era" must be filtered out as auxiliary verb stopword -> only ["jesabel"] remains
        val kws = OfflineBiblicalAssistantEngine.extractKeywords("quem era jesabel?")
        assertEquals(listOf("jesabel"), kws)

        // 2) Person query detection distinguishes biographical query from book-authorship query
        assertTrue(OfflineBiblicalAssistantEngine.isPersonBiographicalQuery("quem era jesabel?"))
        assertTrue(OfflineBiblicalAssistantEngine.isPersonBiographicalQuery("Quem foi Davi?"))
        assertFalse(OfflineBiblicalAssistantEngine.isPersonBiographicalQuery("Quem escreveu Romanos?"))

        // 3) Out-of-vocabulary proper name must NOT activate topical concept signal
        assertFalse(
            "Expected no topical concept signal for 'quem era jesabel?'",
            PtBrLiteRtNeuralEngine.hasTopicalConceptSignal("quem era jesabel?")
        )
        assertTrue(
            "Expected topical concept signal for pastoral query",
            PtBrLiteRtNeuralEngine.hasTopicalConceptSignal("estou esgotado e sem forças para continuar")
        )

        // 4) Phonetic biblical spelling recovery turns "jesabel" -> "jezabel"
        val variants = OfflineBiblicalAssistantEngine.generateBiblicalSpellingVariants("jesabel")
        assertTrue("Expected 'jezabel' in variants $variants", "jezabel" in variants)

        // 5) Unmatched keyPassage must NOT leak into verse hits when core term doesn't match
        val unrelatedKeyPassage = BibleVerse(
            translationId = "pt-kjf",
            bookId = 5,
            chapter = 7,
            verse = 7,
            text = "Não vos teve o Senhor afeição porque fôsseis mais numerosos."
        )
        val realJezabelVerse = BibleVerse(
            translationId = "pt-kjf",
            bookId = 11,
            chapter = 16,
            verse = 31,
            text = "E tomou por mulher a Jezabel, filha de Etbaal, rei dos sidônios."
        )
        val booksWith1Kings = sampleBooks + BibleBook(11, "1 Reis", "1Rs", "AT", "HEBREW", 22)
        val ranked = OfflineBiblicalAssistantEngine.scoreAndRankThematicVerses(
            candidates = listOf(unrelatedKeyPassage, realJezabelVerse),
            coreKeywords = listOf("jezabel"),
            expandedTerms = emptyList(),
            keyPassageKeys = setOf("5:7:7"),
            personalNoteKeys = emptySet(),
            booksById = booksWith1Kings.associateBy { it.id },
            translationShortName = "KJF",
            limit = 5
        )
        assertEquals(1, ranked.size)
        assertEquals("1 Reis 16:31", ranked[0].referenceLabel)

        // 6) PT-BR narrative skips raw English Matthew Henry text and avoids duplicate '(Comentário)'
        val narrative = OfflineNarrativeSynthesizer.synthesizeTopicNarrative(
            searchedLabel = "jezabel",
            focusIntent = AssistantFollowUpIntent.NONE,
            neuralIntent = null,
            isContextFollowUp = false,
            prefersOriginal = false,
            verses = listOf(
                AssistantVerseHit(11, 16, 31, "1 Reis 16:31", "E tomou por mulher a Jezabel, filha de Etbaal.", "KJF")
            ),
            comparisons = emptyList(),
            personalNotes = emptyList(),
            strongEntries = emptyList(),
            dictionaryEntries = emptyList(),
            commentaries = listOf(
                AssistantCommentaryHit(
                    source = "Matthew Henry (Versículo a Versículo)",
                    referenceLabel = "Gênesis 1:1",
                    title = "",
                    excerpt = "Concerning this the pagan philosophers wretchedly blundered, and became vain in their imaginations, some asserting the world's eternity.",
                    bookId = 1,
                    chapter = 1,
                    verse = 1,
                    traditionLabel = "Comentário"
                )
            ),
            panoramas = emptyList(),
            devotionals = emptyList(),
            badges = listOf("1 versículo(s)", "1 comentário(s)")
        )
        assertFalse("English commentary must not pollute PT-BR narrative:\n$narrative", narrative.contains("pagan philosophers"))
        assertFalse("Must not duplicate '(Comentário)' label:\n$narrative", narrative.contains("(Comentário)"))
        assertTrue("Expected real 1 Reis 16:31 quote:\n$narrative", narrative.contains("1 Reis 16:31"))
    }

    @Test
    fun biblicalCharacterCatalogFollowUpsAndMultiChapterDiversityWork() {
        // 1) Alias & typo resolution
        assertEquals("jezabel", BiblicalCharacterCatalog.findInKeywords(listOf("gezabel"), "quem era gezabel?")?.id)
        assertEquals("jezabel", BiblicalCharacterCatalog.findInKeywords(listOf("jesabel"), "quem era jesabel?")?.id)
        assertEquals("jezabel", BiblicalCharacterCatalog.findInKeywords(listOf("jezabel"), "Jezabel")?.id)
        assertEquals("davi", BiblicalCharacterCatalog.findInKeywords(listOf("davi"), "quem foi davi?")?.id)
        assertEquals("joao_batista", BiblicalCharacterCatalog.findInKeywords(listOf("joao", "batista"), "quem era joão batista?")?.id)

        // 2) Biographical aspect detection
        assertEquals(PersonQuestionAspect.WHO, BiblicalCharacterCatalog.detectAspect("quem era gezabel?"))
        assertEquals(PersonQuestionAspect.ACTIONS, BiblicalCharacterCatalog.detectAspect("o que ela fez?"))
        assertEquals(PersonQuestionAspect.END, BiblicalCharacterCatalog.detectAspect("como ela morreu?"))
        assertEquals(PersonQuestionAspect.LESSON, BiblicalCharacterCatalog.detectAspect("qual a lição?"))

        // 3) Narrative pronoun follow-up detection
        assertTrue(BiblicalCharacterCatalog.isNarrativePronounFollowUp("o que ela fez?"))
        assertTrue(BiblicalCharacterCatalog.isNarrativePronounFollowUp("como ele morreu?"))
        assertTrue(BiblicalCharacterCatalog.isNarrativePronounFollowUp("e depois?"))
        assertFalse(BiblicalCharacterCatalog.isNarrativePronounFollowUp("E no original?"))
        assertFalse(BiblicalCharacterCatalog.isNarrativePronounFollowUp("versículos sobre ansiedade"))

        // 4) Context pill prioritizes active person name over generic Strong codes
        val ctx = AssistantConversationContext(
            activeRefs = listOf(AssistantActiveRef(11, 16, 31, 31, "1 Reis 16:31")),
            activeStrongCodes = listOf("H1961", "H7043"),
            activeTopicKeywords = listOf("jezabel"),
            activePersonId = "jezabel",
            activePersonName = "Jezabel",
            lastPersonAspect = PersonQuestionAspect.WHO.name
        )
        assertEquals("Jezabel · 1 Reis 16:31", ctx.summaryLabel())

        // 5) Generic grammatical Strong codes are filtered and circular proper-name defs are omitted in narrative prose
        assertTrue("H1961" in OfflineBiblicalAssistantEngine.genericStrongCodes)
        assertTrue("G1510" in OfflineBiblicalAssistantEngine.genericStrongCodes)
        assertFalse("H2617" in OfflineBiblicalAssistantEngine.genericStrongCodes)
        val refNarrative = OfflineNarrativeSynthesizer.synthesizeReferenceNarrative(
            primaryRefLabel = "1 Reis 16:31",
            anchorLabel = "1 Reis 16:31",
            translationShortName = "KJF",
            focusIntent = AssistantFollowUpIntent.NONE,
            isContextFollowUp = false,
            verses = listOf(AssistantVerseHit(11, 16, 31, "1 Reis 16:31", "E tomou por mulher Jezabel.", "KJF")),
            comparisons = emptyList(),
            personalNotes = emptyList(),
            strongEntries = listOf(AssistantStrongHit("H0348", "אִיזֶבֶל", "Iyzebel", "Hebraico", "Jezabel (Nome próprio bíblico)")),
            commentaries = emptyList(),
            panoramas = emptyList(),
            harmonyEvents = emptyList(),
            citations = emptyList(),
            crossReferences = emptyList(),
            devotionals = emptyList()
        )
        assertFalse("Circular proper-name Strong definition must be omitted from narrative:\n$refNarrative", refNarrative.contains("Nome próprio bíblico"))

        // 6) Multi-chapter diversity and anchor exclusion avoid repeating 1 Reis 16:31
        val books = sampleBooks + listOf(
            BibleBook(11, "1 Reis", "1Rs", "AT", "HEBREW", 22),
            BibleBook(12, "2 Reis", "2Rs", "AT", "HEBREW", 25)
        )
        val candidates = listOf(
            BibleVerse(translationId = "pt-kjf", bookId = 11, chapter = 16, verse = 31, text = "E tomou por esposa Jezabel, filha de Etbaal."),
            BibleVerse(translationId = "pt-kjf", bookId = 11, chapter = 16, verse = 32, text = "E levantou altar onde Jezabel servia a Baal."),
            BibleVerse(translationId = "pt-kjf", bookId = 11, chapter = 18, verse = 4, text = "Porque sucedeu que, destruindo Jezabel os profetas do Senhor, Obadias escondeu cem."),
            BibleVerse(translationId = "pt-kjf", bookId = 11, chapter = 21, verse = 7, text = "E Jezabel, sua mulher, lhe disse: eu te darei a vinha de Nabote."),
            BibleVerse(translationId = "pt-kjf", bookId = 12, chapter = 9, verse = 33, text = "E ela morreu quando Jeú entrou e Jezabel foi lançada da janela.")
        )
        val diversified = OfflineBiblicalAssistantEngine.scoreAndRankThematicVerses(
            candidates = candidates,
            coreKeywords = listOf("jezabel"),
            expandedTerms = emptyList(),
            keyPassageKeys = emptySet(),
            personalNoteKeys = emptySet(),
            booksById = books.associateBy { it.id },
            translationShortName = "KJF",
            limit = 3,
            diversifyByChapter = true,
            excludeRefKeys = setOf("11:16:31"),
            boostNarrativeTerms = listOf("destruindo", "matou", "morreu", "lancada")
        )
        assertEquals(3, diversified.size)
        assertTrue("Excluded verse 1 Reis 16:31 must not repeat", diversified.none { it.referenceLabel == "1 Reis 16:31" })
        val chapters = diversified.map { "${it.bookId}:${it.chapter}" }.toSet()
        assertEquals("Expected 3 distinct chapters, got: ${diversified.map { it.referenceLabel }}", 3, chapters.size)
    }

    @Test
    fun xlmrTokenizerAndE5IndexCacheRoundTripWork() {
        val tsv = listOf(
            "<s>\t0.0",
            "<pad>\t0.0",
            "</s>\t0.0",
            "<unk>\t0.0",
            "\u2581query\t-2.1",
            ":\t-1.5",
            "\u2581\t-1.0",
            "\u2581amor\t-2.0",
            "\u2581de\t-1.2",
            "\u2581Deus\t-1.8",
            "a\t-4.5",
            "m\t-4.8",
            "o\t-4.2",
            "r\t-4.4",
            "\u2581fe\t-2.2",
            "\u2581fé\t-2.1"
        ).joinToString("\n")

        val tokenizer = XlmrUnigramTokenizer.loadFromTsvText(tsv)
        assertEquals(0, tokenizer.bosId)
        assertEquals(1, tokenizer.padId)
        assertEquals(2, tokenizer.eosId)
        assertEquals(3, tokenizer.unkId)

        val encoded = tokenizer.encode("query: amor de Deus", maxLength = 16)
        assertEquals(16, encoded.inputIds.size)
        assertEquals(16, encoded.attentionMask.size)
        assertEquals(0L, encoded.inputIds[0]) // <s>
        assertEquals(4L, encoded.inputIds[1]) // ▁query
        assertEquals(7L, encoded.inputIds[3]) // ▁amor preferred over char split
        assertEquals(8L, encoded.inputIds[4]) // ▁de
        assertEquals(9L, encoded.inputIds[5]) // ▁Deus
        assertEquals(2L, encoded.inputIds[encoded.activeTokenCount - 1]) // </s>
        assertEquals(1L, encoded.attentionMask[encoded.activeTokenCount - 1])
        assertEquals(0L, encoded.attentionMask[encoded.activeTokenCount])
        assertEquals(1L, encoded.inputIds[encoded.activeTokenCount]) // <pad>

        // Verify binary vector cache save/load round-trip
        val tmpFile = File.createTempFile("e5_cache_test", ".bin")
        try {
            val dim = 4
            val original = E5LiteRtBackend.CachedE5Index(
                dictVectors = mapOf("graca" to floatArrayOf(0.5f, 0.5f, 0.5f, 0.5f)),
                panoramaVectors = mapOf(45 to floatArrayOf(0.1f, 0.2f, 0.3f, 0.4f)),
                harmonyVectors = mapOf("ev1" to floatArrayOf(0.25f, 0.25f, 0.25f, 0.75f)),
                characterVectors = mapOf("jezabel" to floatArrayOf(0.8f, 0.1f, 0.2f, 0.3f)),
                devotionalVectors = mapOf(0 to floatArrayOf(0.9f, 0.0f, 0.1f, 0.2f))
            )
            E5LiteRtBackend.saveIndexCache(tmpFile, original, dim)
            val loaded = E5LiteRtBackend.loadIndexCache(
                file = tmpFile,
                expectedDim = dim,
                expectedDictCount = 1,
                expectedPanoramaCount = 1,
                expectedHarmonyCount = 1,
                expectedCharacterCount = 1,
                expectedDevotionalCount = 1
            )
            assertNotNull(loaded)
            assertEquals(0.8f, loaded!!.characterVectors["jezabel"]!![0], 1e-6f)
            assertEquals(0.4f, loaded.panoramaVectors[45]!![3], 1e-6f)
            assertNull(
                "Cache mismatch in counts must invalidate cleanly",
                E5LiteRtBackend.loadIndexCache(tmpFile, dim, 2, 1, 1, 1, 1)
            )
        } finally {
            tmpFile.delete()
        }

        assertTrue(AssistantModelStatus.READY_E5_NEURAL.barLabel.contains("E5"))
        assertTrue(AssistantModelStatus.DOWNLOADING_E5.barLabel.contains("E5"))
    }

    @Test
    fun embeddingGemmaTokenizerPromptsAndCacheIsolationWork() {
        // Minimal protobuf encoder matching sentencepiece_model.proto
        fun writeVarint(out: java.io.ByteArrayOutputStream, value: Int) {
            var v = value
            while ((v and 0x7F.inv()) != 0) {
                out.write((v and 0x7F) or 0x80)
                v = v ushr 7
            }
            out.write(v and 0x7F)
        }
        fun writeTag(out: java.io.ByteArrayOutputStream, fieldNumber: Int, wireType: Int) {
            writeVarint(out, (fieldNumber shl 3) or wireType)
        }
        fun writeBytesField(out: java.io.ByteArrayOutputStream, fieldNumber: Int, payload: ByteArray) {
            writeTag(out, fieldNumber, 2)
            writeVarint(out, payload.size)
            out.write(payload)
        }
        fun writeFloatField(out: java.io.ByteArrayOutputStream, fieldNumber: Int, f: Float) {
            writeTag(out, fieldNumber, 5)
            val bb = java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putFloat(f)
            out.write(bb.array())
        }
        fun writeIntField(out: java.io.ByteArrayOutputStream, fieldNumber: Int, v: Int) {
            writeTag(out, fieldNumber, 0)
            writeVarint(out, v)
        }
        fun addPiece(root: java.io.ByteArrayOutputStream, piece: String, score: Float, type: Int = 1) {
            val sub = java.io.ByteArrayOutputStream()
            writeBytesField(sub, 1, piece.toByteArray(Charsets.UTF_8))
            writeFloatField(sub, 2, score)
            writeIntField(sub, 3, type)
            writeBytesField(root, 1, sub.toByteArray())
        }

        val proto = java.io.ByteArrayOutputStream()
        // Gemma-style special IDs: 0=<pad>, 1=<eos>, 2=<bos>, 3=<unk>
        addPiece(proto, "<pad>", 0f, 3)
        addPiece(proto, "<eos>", 0f, 3)
        addPiece(proto, "<bos>", 0f, 3)
        addPiece(proto, "<unk>", 0f, 2)
        // Normal pieces for BPE merge test: "▁amor" beats char split
        addPiece(proto, "\u2581", -1f)       // 4
        addPiece(proto, "a", -2f)            // 5
        addPiece(proto, "m", -2f)            // 6
        addPiece(proto, "o", -2f)            // 7
        addPiece(proto, "r", -2f)            // 8
        addPiece(proto, "\u2581a", -0.8f)    // 9
        addPiece(proto, "mo", -0.5f)         // 10 (highest merge)
        addPiece(proto, "mor", -0.7f)        // 11
        addPiece(proto, "\u2581amor", -0.9f) // 12
        // Byte fallback token for 'é' (0xC3 0xA9)
        addPiece(proto, "<0xC3>", -5f, 6)    // 13
        addPiece(proto, "<0xA9>", -5f, 6)    // 14

        // TrainerSpec (field 2): model_type=BPE(2), byte_fallback=true(35), unk=3(40), bos=2(41), eos=1(42), pad=0(43)
        val trainer = java.io.ByteArrayOutputStream()
        writeIntField(trainer, 3, 2)
        writeIntField(trainer, 35, 1)
        writeIntField(trainer, 40, 3)
        writeIntField(trainer, 41, 2)
        writeIntField(trainer, 42, 1)
        writeIntField(trainer, 43, 0)
        writeBytesField(proto, 2, trainer.toByteArray())

        // NormalizerSpec (field 3): add_dummy_prefix=true(3), remove_extra_whitespaces=true(4), escape_whitespaces=true(5)
        val norm = java.io.ByteArrayOutputStream()
        writeIntField(norm, 3, 1)
        writeIntField(norm, 4, 1)
        writeIntField(norm, 5, 1)
        writeBytesField(proto, 3, norm.toByteArray())

        val tok = SentencePieceTokenizer.loadFromBytes(proto.toByteArray())
        assertEquals(0, tok.padId)
        assertEquals(1, tok.eosId)
        assertEquals(2, tok.bosId)
        assertEquals(3, tok.unkId)

        val seq = tok.encode("amor", maxLength = 10)
        assertEquals(2L, seq.inputIds[0]) // <bos>
        assertEquals(12L, seq.inputIds[1]) // ▁amor merged via BPE
        assertEquals(1L, seq.inputIds[2]) // <eos>
        assertEquals(0L, seq.inputIds[3]) // <pad>
        assertEquals(3, seq.activeTokenCount)

        // Byte fallback encodes UTF-8 'é' into <0xC3>, <0xA9> instead of <unk>
        val accentSeq = tok.encode("é", maxLength = 10)
        assertEquals(2L, accentSeq.inputIds[0]) // <bos>
        assertEquals(4L, accentSeq.inputIds[1]) // ▁ dummy prefix
        assertEquals(13L, accentSeq.inputIds[2]) // <0xC3>
        assertEquals(14L, accentSeq.inputIds[3]) // <0xA9>
        assertEquals(1L, accentSeq.inputIds[4]) // <eos>

        // Asymmetric EmbeddingGemma task prompts
        assertEquals(
            "task: search result | query: quem era jezabel?",
            EmbeddingGemmaBackend.formatQueryPrompt("  quem era jezabel? ")
        )
        assertEquals(
            "title: none | text: Graça imerecida.",
            EmbeddingGemmaBackend.formatPassagePrompt("Graça imerecida.")
        )
        assertEquals(
            "title: Graça | text: Favor imerecido de Deus.",
            EmbeddingGemmaBackend.formatPassagePrompt("Favor imerecido de Deus.", title = "Graça")
        )

        // 768-dim cache round-trip and magic isolation vs E5 cache
        val tmpFile = File.createTempFile("gemma_cache_test", ".bin")
        try {
            val dim = 768
            val vec = FloatArray(dim) { i -> if (i == 0) 0.75f else 0.001f }
            val idx = E5LiteRtBackend.CachedE5Index(
                dictVectors = mapOf("graca" to vec),
                panoramaVectors = mapOf(1 to vec),
                harmonyVectors = mapOf("h1" to vec),
                characterVectors = mapOf("jezabel" to vec),
                devotionalVectors = mapOf(0 to vec)
            )
            E5LiteRtBackend.saveIndexCache(tmpFile, idx, dim, magic = EmbeddingGemmaBackend.CACHE_MAGIC)
            // Reading with E5 magic must return null (no cross-model corruption)
            assertNull(E5LiteRtBackend.loadIndexCache(tmpFile, dim, 1, 1, 1, 1, 1))
            // Reading with Gemma magic succeeds
            val loaded = E5LiteRtBackend.loadIndexCache(
                file = tmpFile,
                expectedDim = dim,
                expectedDictCount = 1,
                expectedPanoramaCount = 1,
                expectedHarmonyCount = 1,
                expectedCharacterCount = 1,
                expectedDevotionalCount = 1,
                expectedMagic = EmbeddingGemmaBackend.CACHE_MAGIC
            )
            assertNotNull(loaded)
            assertEquals(768, loaded!!.characterVectors["jezabel"]!!.size)
            assertEquals(0.75f, loaded.characterVectors["jezabel"]!![0], 1e-6f)
        } finally {
            tmpFile.delete()
        }

        assertTrue(AssistantModelStatus.READY_EMBEDDING_GEMMA.barLabel.contains("Gemma"))
        assertTrue(AssistantModelStatus.DOWNLOADING_GEMMA.barLabel.contains("Gemma"))
    }
}

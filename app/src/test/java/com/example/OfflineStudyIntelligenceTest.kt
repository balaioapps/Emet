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
import com.example.domain.ExtractedSourceKind
import com.example.domain.OfflineBiblicalAssistantEngine
import com.example.domain.OfflineOutlineStructurer
import com.example.domain.OfflinePortugueseProofreader
import com.example.domain.OfflineReferenceDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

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
}


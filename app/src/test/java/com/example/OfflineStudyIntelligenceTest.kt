package com.example

import com.example.data.model.BibleBook
import com.example.domain.ExtractedSourceKind
import com.example.domain.OfflineOutlineStructurer
import com.example.domain.OfflinePortugueseProofreader
import com.example.domain.OfflineReferenceDetector
import org.junit.Assert.assertEquals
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
}

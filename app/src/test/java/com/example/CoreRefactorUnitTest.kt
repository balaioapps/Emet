package com.example

import com.example.data.local.EmetSeedCatalog
import com.example.data.repository.BibleSearchNormalizer
import com.example.domain.LexicalDiffEngine
import com.example.domain.PortugueseTranslator
import com.example.ui.viewmodel.BibleReferenceParser
import com.example.ui.viewmodel.PulpitSessionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreRefactorUnitTest {

    @Test
    fun bibleSearchNormalizer_canonicalizesStrongCodesAndNormalizesAccents() {
        assertEquals("G0026", BibleSearchNormalizer.canonicalStrongCode("g26"))
        assertEquals("H0430A", BibleSearchNormalizer.canonicalStrongCode(" h00430a "))
        assertEquals("joao oracao salvacao", BibleSearchNormalizer.normalizeForBibleSearch("João, Oração & Salvação!"))
    }

    @Test
    fun bibleReferenceParser_parsesAccentedPortugueseBooksAndRanges() {
        val books = EmetSeedCatalog.books
        val simple = BibleReferenceParser.parseSimpleReferenceQuery("joao 3:16", books)
        assertNotNull(simple)
        assertEquals(43, simple!!.first)
        assertEquals(3, simple.second)
        assertEquals(16, simple.third)

        val range = BibleReferenceParser.parseBasePassageSpec("Salmos 23:1-6", books)
        assertNotNull(range)
        assertEquals(19, range!!.book.id)
        assertEquals(23, range.chapter)
        assertEquals(1, range.startVerse)
        assertEquals(6, range.endVerse)
    }

    @Test
    fun lexicalDiffEngine_encodesAndParsesOutlineReferences() {
        val encoded = LexicalDiffEngine.encodeOutlineReference(43, 3, 16, "KJF")
        assertEquals("43:3:16:KJF", encoded)
        val parsed = LexicalDiffEngine.parseOutlineReference(encoded)
        assertNotNull(parsed)
        assertEquals(43, parsed!!.bookId)
        assertEquals(3, parsed.chapter)
        assertEquals(16, parsed.verse)
        assertEquals("KJF", parsed.translationId)
    }

    @Test
    fun portugueseTranslator_detectsEnglishVsPortugueseProperly() {
        assertTrue(PortugueseTranslator.looksLikeEnglish("The Lord is my shepherd, I shall not want because he leads beside the still waters."))
        assertFalse(PortugueseTranslator.looksLikeEnglish("O Senhor é o meu pastor, nada me faltará junto às águas tranquilas."))
    }

    @Test
    fun pulpitSessionState_clampsEffectiveTargetMinutes() {
        assertEquals(35, PulpitSessionState().effectiveTargetMinutes)
        assertEquals(5, PulpitSessionState(targetDurationOverrideMinutes = 1).effectiveTargetMinutes)
        assertEquals(180, PulpitSessionState(targetDurationOverrideMinutes = 999).effectiveTargetMinutes)
    }
}

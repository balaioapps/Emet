package com.example

import com.example.data.local.EmetSeedCatalog
import com.example.domain.DevotionalCatalog
import com.example.domain.DevotionalOutlineConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.zip.GZIPInputStream

class DevotionalUnitTest {

    private fun loadBundledDevotionals() = run {
        val candidates = listOf(
            File("src/main/assets/estudos_ptbr/spurgeon_morning_evening_ptbr.json.gz"),
            File("app/src/main/assets/estudos_ptbr/spurgeon_morning_evening_ptbr.json.gz")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Bundled devotional asset not found in test working dir: ${File(".").absolutePath}")
        file.inputStream().use { raw ->
            DevotionalCatalog.parseStream(raw)
        }
    }

    @Test
    fun parseStream_supportsBothGzippedAndPlainJsonBytes() {
        val sampleJson = """[{"d":1,"m":1,"md":1,"dk":"01-01","dl":"1 de Janeiro","t":"Título","r":"Salmos 1:1","b":19,"c":1,"vs":1,"ve":1,"q":"Bem-aventurado","p":["Parágrafo 1."],"tg":["Fé"]}]"""
        val plainParsed = DevotionalCatalog.parseStream(sampleJson.byteInputStream())
        assertEquals(1, plainParsed.size)
        assertEquals("01-01", plainParsed.first().dateKey)

        val gzipBytes = java.io.ByteArrayOutputStream().use { baos ->
            java.util.zip.GZIPOutputStream(baos).use { gz ->
                gz.write(sampleJson.toByteArray(StandardCharsets.UTF_8))
            }
            baos.toByteArray()
        }
        val gzParsed = DevotionalCatalog.parseStream(gzipBytes.inputStream())
        assertEquals(1, gzParsed.size)
        assertEquals("01-01", gzParsed.first().dateKey)
    }

    @Test
    fun bundledAsset_containsAll366ValidPortugueseDaysIncludingLeapDay() {
        val entries = loadBundledDevotionals()
        assertEquals(366, entries.size)
        assertEquals(366, entries.map { it.dateKey }.distinct().size)

        val feb29 = entries.firstOrNull { it.dateKey == "02-29" }
        assertNotNull(feb29)
        assertEquals(2, feb29!!.month)
        assertEquals(29, feb29.dayOfMonth)
        assertTrue(feb29.titlePt.isNotBlank())
        assertTrue(feb29.paragraphsPt.isNotEmpty())

        entries.forEach { entry ->
            assertTrue("Empty title for ${entry.dateKey}", entry.titlePt.isNotBlank())
            assertTrue("Empty ref for ${entry.dateKey}", entry.scriptureRefPt.isNotBlank())
            assertTrue("Empty quote for ${entry.dateKey}", entry.keyVerseQuotePt.isNotBlank())
            assertTrue("Empty paragraphs for ${entry.dateKey}", entry.paragraphsPt.isNotEmpty())
            assertTrue("Invalid bookId ${entry.bookId} for ${entry.dateKey}", entry.bookId in 1..66)
            assertTrue("Invalid chapter ${entry.chapter} for ${entry.dateKey}", entry.chapter >= 1)
            assertTrue("Invalid verseStart ${entry.verseStart} for ${entry.dateKey}", entry.verseStart >= 1)
            assertFalse("Header leaked in ${entry.dateKey}", entry.paragraphsPt.any { "Morning Reading" in it })
        }
    }

    @Test
    fun adjacentNavigationAndFiltering_handleYearWrapLeapDayAndPortugueseAccents() {
        val entries = loadBundledDevotionals()

        assertEquals("01-01", DevotionalCatalog.adjacentDateKey(entries, "12-31", +1))
        assertEquals("12-31", DevotionalCatalog.adjacentDateKey(entries, "01-01", -1))
        assertEquals("02-29", DevotionalCatalog.adjacentDateKey(entries, "02-28", +1))
        assertEquals("03-01", DevotionalCatalog.adjacentDateKey(entries, "02-29", +1))

        val febEntries = DevotionalCatalog.filterEntries(entries, monthFilter = 2, query = "")
        assertEquals(29, febEntries.size)

        val prayerMatches = DevotionalCatalog.filterEntries(entries, monthFilter = null, query = "oracao")
        assertTrue(prayerMatches.isNotEmpty())
        assertTrue(prayerMatches.any { it.dateKey == "01-02" })
    }

    @Test
    fun outlineConverter_buildsStructuredEphemeralOutlineAndDisablesAutoSave() {
        val entries = loadBundledDevotionals()
        val jan2 = entries.first { it.dateKey == "01-02" }
        val booksById = EmetSeedCatalog.books.associateBy { it.id }

        val ephemeral = DevotionalOutlineConverter.buildEphemeralOutline(
            entry = jan2,
            resolvedBibleVerseText = jan2.keyVerseQuotePt,
            translationId = EmetSeedCatalog.DEFAULT_TRANSLATION_ID,
            translationShortName = "KJF",
            booksById = booksById
        )

        // Must never hold a persisted Room ID
        assertEquals(0L, ephemeral.outline.id)
        assertEquals("Devocional", ephemeral.outline.category)
        assertTrue(ephemeral.outline.title.isNotBlank())
        assertTrue(ephemeral.outline.baseReference.contains("Colossenses 4:2"))
        assertTrue(ephemeral.outline.introductionRich.isNotBlank())
        assertTrue(ephemeral.outline.conclusionRich.contains("Aplicação Pastoral"))
        assertTrue(ephemeral.topics.isNotEmpty())
        assertEquals(1, ephemeral.trayItems.size)
        assertTrue(ephemeral.trayItems.first().id < 0L)
        assertEquals(0L, ephemeral.trayItems.first().outlineId)

        // Draft state converted from ephemeral outline MUST disable auto-save
        val draft = DevotionalOutlineConverter.toEphemeralDraftState(ephemeral)
        assertTrue(draft.isOpen)
        assertEquals(0L, draft.outlineId)
        assertFalse(draft.autoSaveEnabled)
        assertEquals(ephemeral.topics.size, draft.topics.size)
        assertEquals(ephemeral.trayItems.size, draft.trayItems.size)
    }
}

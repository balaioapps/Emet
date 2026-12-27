package com.example

import com.example.data.local.EmetSeedCatalog
import com.example.domain.DevotionalCatalog
import com.example.domain.DevotionalEditorialFormatter
import com.example.domain.DevotionalOutlineConverter
import com.example.domain.DevotionalPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Calendar

class DevotionalUnitTest {

    private fun resolveAsset(fileName: String): File {
        val candidates = listOf(
            File("src/main/assets/estudos_ptbr/$fileName"),
            File("app/src/main/assets/estudos_ptbr/$fileName")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Bundled devotional asset $fileName not found in test working dir: ${File(".").absolutePath}")
    }

    private fun loadBundledDevotionals() = resolveAsset("spurgeon_morning_evening_ptbr.json.gz")
        .inputStream()
        .use { raw -> DevotionalCatalog.parseStream(raw, defaultPeriod = DevotionalPeriod.MORNING) }

    private fun loadBundledEveningDevotionals() = resolveAsset("spurgeon_evening_ptbr.json.gz")
        .inputStream()
        .use { raw -> DevotionalCatalog.parseStream(raw, defaultPeriod = DevotionalPeriod.EVENING) }

    @Test
    fun parseStream_supportsBothGzippedAndPlainJsonBytes() {
        val sampleJson = """[{"d":1,"m":1,"md":1,"dk":"01-01","dl":"1 de Janeiro","pr":"E","t":"Título","r":"Salmos 1:1","b":19,"c":1,"vs":1,"ve":1,"q":"Bem-aventurado","p":["Parágrafo 1."],"tg":["Fé"]}]"""
        val plainParsed = DevotionalCatalog.parseStream(sampleJson.byteInputStream())
        assertEquals(1, plainParsed.size)
        assertEquals("01-01", plainParsed.first().dateKey)
        assertEquals(DevotionalPeriod.EVENING, plainParsed.first().period)

        val gzipBytes = java.io.ByteArrayOutputStream().use { baos ->
            java.util.zip.GZIPOutputStream(baos).use { gz ->
                gz.write(sampleJson.toByteArray(StandardCharsets.UTF_8))
            }
            baos.toByteArray()
        }
        val gzParsed = DevotionalCatalog.parseStream(gzipBytes.inputStream())
        assertEquals(1, gzParsed.size)
        assertEquals("01-01", gzParsed.first().dateKey)
        assertEquals(DevotionalPeriod.EVENING, gzParsed.first().period)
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
        assertEquals(DevotionalPeriod.MORNING, feb29.period)
        assertTrue(feb29.titlePt.isNotBlank())
        assertTrue(feb29.paragraphsPt.size >= 3)

        entries.forEach { entry ->
            assertEquals(DevotionalPeriod.MORNING, entry.period)
            assertTrue("Empty title for ${entry.dateKey}", entry.titlePt.isNotBlank())
            assertTrue("Empty ref for ${entry.dateKey}", entry.scriptureRefPt.isNotBlank())
            assertTrue("Empty quote for ${entry.dateKey}", entry.keyVerseQuotePt.isNotBlank())
            assertTrue("Morning ${entry.dateKey} should have >= 3 editorial paragraphs", entry.paragraphsPt.size >= 3)
            assertTrue(
                "Morning ${entry.dateKey} has wall-of-text paragraph (>650 chars)",
                entry.paragraphsPt.all { it.length <= 650 }
            )
            assertTrue("Invalid bookId ${entry.bookId} for ${entry.dateKey}", entry.bookId in 1..66)
            assertTrue("Invalid chapter ${entry.chapter} for ${entry.dateKey}", entry.chapter >= 1)
            assertTrue("Invalid verseStart ${entry.verseStart} for ${entry.dateKey}", entry.verseStart >= 1)
            assertFalse("Header leaked in ${entry.dateKey}", entry.paragraphsPt.any { "Morning Reading" in it })
        }
    }

    @Test
    fun bundledEveningAsset_containsAll366ValidVigiliaDaNoiteDays() {
        val eveningEntries = loadBundledEveningDevotionals()
        assertEquals(366, eveningEntries.size)
        assertEquals(366, eveningEntries.map { it.dateKey }.distinct().size)

        val feb29 = eveningEntries.firstOrNull { it.dateKey == "02-29" }
        assertNotNull(feb29)
        assertEquals(DevotionalPeriod.EVENING, feb29!!.period)

        val jan1 = eveningEntries.first { it.dateKey == "01-01" }
        assertEquals(22, jan1.bookId) // Cânticos 1:4
        assertEquals(1, jan1.chapter)
        assertEquals(4, jan1.verseStart)

        eveningEntries.forEach { entry ->
            assertEquals(DevotionalPeriod.EVENING, entry.period)
            assertTrue("Empty title for evening ${entry.dateKey}", entry.titlePt.isNotBlank())
            assertTrue("Empty ref for evening ${entry.dateKey}", entry.scriptureRefPt.isNotBlank())
            assertTrue("Empty quote for evening ${entry.dateKey}", entry.keyVerseQuotePt.isNotBlank())
            assertTrue("Evening ${entry.dateKey} should have >= 3 editorial paragraphs", entry.paragraphsPt.size >= 3)
            assertTrue(
                "Evening ${entry.dateKey} has wall-of-text paragraph (>650 chars)",
                entry.paragraphsPt.all { it.length <= 650 }
            )
            assertTrue("Invalid bookId ${entry.bookId} for evening ${entry.dateKey}", entry.bookId in 1..66)
            assertTrue("Invalid chapter ${entry.chapter} for evening ${entry.dateKey}", entry.chapter >= 1)
            assertTrue("Invalid verseStart ${entry.verseStart} for evening ${entry.dateKey}", entry.verseStart >= 1)
            assertFalse("Header leaked in evening ${entry.dateKey}", entry.paragraphsPt.any { "Go To Morning Reading" in it || "Evening Reading" in it })
        }
    }

    @Test
    fun editorialFormatter_preservesPoeticStanzasAndSplitsLegacyLongParagraphs() {
        val longWall = buildString {
            repeat(6) { idx ->
                append("Esta é a sentença número ${idx + 1} de uma meditação devocional clássica que convida o coração ao descanso em Cristo. ")
            }
        }.trim()
        val poem = "Rocha eterna foi rasgada\nPara mim, ó Salvador!\nEsconder-me eu desejo\nNo Teu lado, meu Senhor."

        val blocks = DevotionalEditorialFormatter.formatBlocks(listOf(longWall, poem))
        assertTrue("Long legacy wall should split into multiple paragraphs", blocks.count { !it.isPoetic } >= 2)
        val poeticBlocks = blocks.filter { it.isPoetic }
        assertEquals(1, poeticBlocks.size)
        assertTrue(poeticBlocks.first().text.contains("Rocha eterna"))
    }

    @Test
    fun adjacentNavigationPeriodLookupAndFiltering_handle732EntriesCleanly() {
        val morning = loadBundledDevotionals()
        val evening = loadBundledEveningDevotionals()
        val all = morning + evening
        assertEquals(732, all.size)

        assertEquals("01-01", DevotionalCatalog.adjacentDateKey(all, "12-31", +1))
        assertEquals("12-31", DevotionalCatalog.adjacentDateKey(all, "01-01", -1))
        assertEquals("02-29", DevotionalCatalog.adjacentDateKey(all, "02-28", +1))
        assertEquals("03-01", DevotionalCatalog.adjacentDateKey(all, "02-29", +1))

        val jan1Morning = DevotionalCatalog.findEntryForDate(all, "01-01", DevotionalPeriod.MORNING)
        val jan1Evening = DevotionalCatalog.findEntryForDate(all, "01-01", DevotionalPeriod.EVENING)
        assertEquals(DevotionalPeriod.MORNING, jan1Morning?.period)
        assertEquals(DevotionalPeriod.EVENING, jan1Evening?.period)
        assertTrue(jan1Morning?.titlePt != jan1Evening?.titlePt)

        val febAll = DevotionalCatalog.filterEntries(all, monthFilter = 2, query = "", periodFilter = null)
        assertEquals(58, febAll.size)

        val febEvening = DevotionalCatalog.filterEntries(all, monthFilter = 2, query = "", periodFilter = DevotionalPeriod.EVENING)
        assertEquals(29, febEvening.size)

        val prayerMatches = DevotionalCatalog.filterEntries(morning, monthFilter = null, query = "oracao")
        assertTrue(prayerMatches.isNotEmpty())
        assertTrue(prayerMatches.any { it.dateKey == "01-02" })

        val morningCal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 8) }
        val nightCal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 20) }
        assertEquals(
            DevotionalPeriod.MORNING,
            DevotionalCatalog.defaultPeriodForNow(nightVigilEnabled = false, isTodayMorningRead = true, calendar = nightCal)
        )
        assertEquals(
            DevotionalPeriod.MORNING,
            DevotionalCatalog.defaultPeriodForNow(nightVigilEnabled = true, isTodayMorningRead = false, calendar = morningCal)
        )
        assertEquals(
            DevotionalPeriod.EVENING,
            DevotionalCatalog.defaultPeriodForNow(nightVigilEnabled = true, isTodayMorningRead = true, calendar = morningCal)
        )
        assertEquals(
            DevotionalPeriod.EVENING,
            DevotionalCatalog.defaultPeriodForNow(nightVigilEnabled = true, isTodayMorningRead = false, calendar = nightCal)
        )
    }

    @Test
    fun outlineConverter_buildsStructuredEphemeralOutlineForMorningAndVigiliaDaNoite() {
        val morning = loadBundledDevotionals()
        val evening = loadBundledEveningDevotionals()
        val jan2Morning = morning.first { it.dateKey == "01-02" }
        val jan1Evening = evening.first { it.dateKey == "01-01" }
        val booksById = EmetSeedCatalog.books.associateBy { it.id }

        val ephemeral = DevotionalOutlineConverter.buildEphemeralOutline(
            entry = jan2Morning,
            resolvedBibleVerseText = jan2Morning.keyVerseQuotePt,
            translationId = EmetSeedCatalog.DEFAULT_TRANSLATION_ID,
            translationShortName = "KJF",
            booksById = booksById
        )

        assertEquals(0L, ephemeral.outline.id)
        assertEquals("Devocional", ephemeral.outline.category)
        assertTrue(ephemeral.outline.title.isNotBlank())
        assertTrue(ephemeral.outline.subtitle.contains("Manhã"))
        assertTrue(ephemeral.outline.baseReference.contains("Colossenses 4:2"))
        assertTrue(ephemeral.outline.introductionRich.isNotBlank())
        assertTrue(ephemeral.outline.conclusionRich.contains("Aplicação Pastoral"))
        assertTrue(ephemeral.topics.isNotEmpty())
        assertEquals(1, ephemeral.trayItems.size)
        assertTrue(ephemeral.trayItems.first().id < 0L)
        assertEquals(0L, ephemeral.trayItems.first().outlineId)

        val draft = DevotionalOutlineConverter.toEphemeralDraftState(ephemeral)
        assertTrue(draft.isOpen)
        assertEquals(0L, draft.outlineId)
        assertFalse(draft.autoSaveEnabled)
        assertEquals(ephemeral.topics.size, draft.topics.size)
        assertEquals(ephemeral.trayItems.size, draft.trayItems.size)

        val eveningOutline = DevotionalOutlineConverter.buildEphemeralOutline(
            entry = jan1Evening,
            resolvedBibleVerseText = jan1Evening.keyVerseQuotePt,
            translationId = EmetSeedCatalog.DEFAULT_TRANSLATION_ID,
            translationShortName = "KJF",
            booksById = booksById
        )
        assertTrue(eveningOutline.outline.subtitle.contains("Vigília da Noite"))
        assertTrue(eveningOutline.outline.introductionRich.contains("Vigília da Noite"))
        assertTrue(eveningOutline.topics.isNotEmpty())
    }
}

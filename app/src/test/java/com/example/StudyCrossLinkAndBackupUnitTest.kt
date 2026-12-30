package com.example

import com.example.data.model.ChapterReadProgress
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineVerseTrayItem
import com.example.data.model.OutlineWithTopics
import com.example.data.model.PreachingScheduleEntry
import com.example.data.model.ReadingPlanDay
import com.example.data.model.SermonDeliveryLog
import com.example.data.model.SermonOutline
import com.example.data.model.SermonSeries
import com.example.data.model.VerseBookmark
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.domain.CollaborativeStudyCodec
import com.example.domain.StudyCrossLinkEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StudyCrossLinkAndBackupUnitTest {

    @Test
    fun extractStudyLinks_detectsPortugueseVerseRefsRangesAndStrongs() {
        val text = "Veja **Rm 8:28**, compare com 1Co 13:4-7, Sl 23.1, Jó 19:25 e João 3:16. " +
            "Termos chave: G0025 (agapao), G4102 e H02617 (chesed)."
        val links = StudyCrossLinkEngine.extractStudyLinks(text)

        assertEquals(5, links.verseLinks.size)
        assertEquals(45, links.verseLinks[0].bookId) // Romanos
        assertEquals(8, links.verseLinks[0].chapter)
        assertEquals(28, links.verseLinks[0].verseStart)

        assertEquals(46, links.verseLinks[1].bookId) // 1 Coríntios
        assertEquals(13, links.verseLinks[1].chapter)
        assertEquals(4, links.verseLinks[1].verseStart)
        assertEquals(7, links.verseLinks[1].verseEnd)
        assertTrue(links.verseLinks[1].containsVerse(46, 13, 6))

        assertEquals(19, links.verseLinks[2].bookId) // Salmos
        assertEquals(18, links.verseLinks[3].bookId) // Jó
        assertEquals(43, links.verseLinks[4].bookId) // João

        assertEquals(listOf("G25", "G4102", "H2617"), links.strongLinks.map { it.code })
    }

    @Test
    fun findBacklinksForVerse_findsCitingNotesAndOutlinesAcrossRangesAndTray() {
        val anchorNote = VerseNote(
            id = 1,
            bookId = 45,
            chapter = 8,
            verse = 28,
            title = "Nota no proprio Rm 8:28",
            contentRich = "Texto de Rm 8:28 aqui."
        )
        val citingNote = VerseNote(
            id = 2,
            bookId = 1,
            chapter = 50,
            verse = 20,
            title = "Providência de José",
            contentRich = "Paralelo direto no NT em Rm 8:28-30 sobre o propósito eterno."
        )
        val unrelatedNote = VerseNote(
            id = 3,
            bookId = 19,
            chapter = 23,
            verse = 1,
            title = "Bom Pastor",
            contentRich = "Confira Jo 10:11."
        )

        val outlineByBody = OutlineWithTopics(
            outline = SermonOutline(
                id = 10,
                title = "Soberania e Graça",
                baseReference = "Gn 50:20"
            ),
            topics = listOf(
                OutlineTopic(
                    id = 100,
                    outlineId = 10,
                    orderIndex = 0,
                    title = "Promessa no NT",
                    bodyRich = "Paulo ecoa esse princípio em Romanos 8:28."
                )
            )
        )
        val outlineByTray = OutlineWithTopics(
            outline = SermonOutline(
                id = 11,
                title = "Esperança na Aflição",
                baseReference = "Rm 8:18"
            ),
            topics = emptyList(),
            trayItems = listOf(
                OutlineVerseTrayItem(
                    id = 200,
                    outlineId = 11,
                    bookId = 45,
                    chapter = 8,
                    verseStart = 26,
                    verseEnd = 30,
                    referenceLabel = "Rm 8:26-30",
                    verseText = "Sabemos que todas as coisas cooperam..."
                )
            )
        )

        val backlinks = StudyCrossLinkEngine.findBacklinksForVerse(
            bookId = 45,
            chapter = 8,
            verse = 28,
            allNotes = listOf(anchorNote, citingNote, unrelatedNote),
            allOutlines = listOf(outlineByBody, outlineByTray)
        )

        assertEquals(listOf(2L), backlinks.citingNotes.map { it.id })
        assertEquals(listOf(10L, 11L), backlinks.citingOutlines.map { it.outline.id })
        assertEquals(3, backlinks.totalCount)
    }

    @Test
    fun parseMultiStrongQuery_handlesVariousSeparatorsAndRejectsInvalid() {
        assertEquals("G25" to "G4102", StudyCrossLinkEngine.parseMultiStrongQuery("G25 + G4102"))
        assertEquals("H2617" to "H571", StudyCrossLinkEngine.parseMultiStrongQuery("h02617, h00571"))
        assertEquals("G5485" to "G225", StudyCrossLinkEngine.parseMultiStrongQuery("G5485 G225"))
        assertEquals("H2617" to "H6664", StudyCrossLinkEngine.parseMultiStrongQuery("H2617 e H6664"))
        assertNull(StudyCrossLinkEngine.parseMultiStrongQuery("G25"))
        assertNull(StudyCrossLinkEngine.parseMultiStrongQuery("G25 + G25"))
        assertNull(StudyCrossLinkEngine.parseMultiStrongQuery("amor e graça"))
    }

    @Test
    fun collaborativeStudyCodec_v2VaultRoundTripPreservesAllUserStudyData() {
        val series = SermonSeries(id = 7, title = "Série Romanos", basePassage = "Rm 1-8")
        val outline = OutlineWithTopics(
            outline = SermonOutline(
                id = 12,
                title = "Justificação pela Fé",
                baseReference = "Rm 3:21-26",
                seriesId = 7,
                seriesOrder = 1
            ),
            topics = listOf(
                OutlineTopic(id = 1, outlineId = 12, orderIndex = 0, title = "I. A Justiça de Deus", bodyRich = "Conteúdo")
            ),
            deliveryLogs = listOf(
                SermonDeliveryLog(
                    id = 9,
                    outlineId = 12,
                    churchOrEvent = "Igreja Central",
                    cityOrContext = "São Paulo",
                    dateText = "12/04/2026",
                    reflectionNotes = "Boa recepção",
                    preachedAt = 1_770_000_000_000L
                )
            )
        )
        val note = VerseNote(
            id = 5,
            bookId = 45,
            chapter = 8,
            verse = 28,
            title = "Nota Exegética",
            contentRich = "Ver H2617 e Gn 50:20.",
            folder = "Exegese",
            tags = "Providência, Fé"
        )
        val highlight = VerseHighlight(
            verseKey = "45:8:28",
            bookId = 45,
            chapter = 8,
            verse = 28,
            themeId = "PROMISE"
        )
        val bookmark = VerseBookmark(
            verseKey = "43:3:16",
            bookId = 43,
            chapter = 3,
            verse = 16,
            label = "Amor de Deus",
            folder = "Evangelho",
            tags = "Salvação"
        )
        val schedule = PreachingScheduleEntry(
            id = 3,
            outlineId = 12,
            seriesId = 7,
            plannedTitle = "Justificação pela Fé",
            baseReference = "Rm 3:21-26",
            churchOrEvent = "Culto Domingo Noite",
            scheduledDateMillis = 1_780_000_000_000L
        )
        val readingDay = ReadingPlanDay(
            id = "bible_365_day_1",
            planId = "bible_365",
            planTitle = "Bíblia em 1 Ano",
            planDescription = "",
            dayNumber = 1,
            title = "Dia 1",
            bookId = 1,
            chapter = 1,
            summaryPt = "Criação",
            isCompleted = true,
            completedAt = 1_775_000_000_000L
        )
        val readChapter = ChapterReadProgress(bookId = 1, chapter = 1, completedAt = 1_775_000_000_000L)

        val pkg = CollaborativeStudyCodec.buildPackage(
            packageTitle = "Backup Completo Emet",
            authorName = "Estudioso",
            revisionNote = "Teste v2",
            outlines = listOf(outline),
            notes = listOf(note),
            highlights = listOf(highlight),
            seriesList = listOf(series),
            includeAllSeries = true,
            bookmarks = listOf(bookmark),
            scheduleEntries = listOf(schedule),
            readingPlanDays = listOf(readingDay),
            completedChapters = listOf(readChapter)
        )

        val json = CollaborativeStudyCodec.encodeToJson(pkg)
        val decoded = CollaborativeStudyCodec.decodeFromJson(json).getOrNull()
        assertNotNull(decoded)
        decoded!!

        assertEquals(2, decoded.schemaVersion)
        assertEquals(1, decoded.series.size)
        assertEquals(1, decoded.outlines.size)
        assertEquals(1, decoded.outlines.first().deliveryLogs.size)
        assertEquals("Igreja Central", decoded.outlines.first().deliveryLogs.first().churchOrEvent)
        assertEquals("Exegese", decoded.notes.first().folder)
        assertEquals(1, decoded.bookmarks.size)
        assertEquals("Evangelho", decoded.bookmarks.first().folder)
        assertEquals(1, decoded.scheduleEntries.size)
        assertEquals("Justificação pela Fé", decoded.scheduleEntries.first().outlineTitle)
        assertEquals(1, decoded.completedReadingDays.size)
        assertEquals("bible_365_day_1", decoded.completedReadingDays.first().id)
        assertEquals(1, decoded.readChapters.size)
        assertTrue(CollaborativeStudyCodec.suggestVaultBackupFileName().endsWith(".json"))
    }

    @Test
    fun collaborativeStudyCodec_decodesLegacyV1JsonWithoutVaultFields() {
        val legacyV1Json = """
            {
              "format": "EMET_STUDY_PACKAGE",
              "schemaVersion": 1,
              "packageTitle": "Estudo v1",
              "authorName": "Pastor João",
              "notes": [
                {
                  "bookId": 43,
                  "chapter": 3,
                  "verse": 16,
                  "title": "Amor",
                  "contentRich": "G25 agapao",
                  "tags": "Graça"
                }
              ]
            }
        """.trimIndent()

        val decoded = CollaborativeStudyCodec.decodeFromJson(legacyV1Json).getOrNull()
        assertNotNull(decoded)
        decoded!!
        assertEquals(1, decoded.schemaVersion)
        assertEquals(1, decoded.notes.size)
        assertEquals("", decoded.notes.first().folder)
        assertTrue(decoded.bookmarks.isEmpty())
        assertTrue(decoded.scheduleEntries.isEmpty())
        assertTrue(decoded.readChapters.isEmpty())
    }
}

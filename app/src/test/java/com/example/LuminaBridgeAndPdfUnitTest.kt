package com.example

import com.example.data.local.EmetSeedCatalog
import com.example.data.model.BibleTranslation
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineVerseTrayItem
import com.example.data.model.OutlineWithTopics
import com.example.data.model.SermonOutline
import com.example.domain.LuminaBridgeProtocol
import com.example.domain.LuminaCommandAction
import com.example.domain.LuminaOutlineBlock
import com.example.domain.LuminaOutlineMapper
import com.example.domain.LuminaPairStatus
import com.example.domain.LuminaProjectSlidePayload
import com.example.domain.LuminaProjectVersePayload
import com.example.domain.OutlinePdfExporter
import com.example.domain.OutlinePdfStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LuminaBridgeAndPdfUnitTest {

    @Test
    fun normalizeAndValidateBaseUrl_acceptsLanDefaultsAndRejectsPublicHttp() {
        val noScheme = LuminaBridgeProtocol.normalizeAndValidateBaseUrl("192.168.1.50").getOrThrow()
        assertEquals("http://192.168.1.50:3791", noScheme)

        val webDevPort = LuminaBridgeProtocol.normalizeAndValidateBaseUrl("http://10.0.0.12:3000/").getOrThrow()
        assertEquals("http://10.0.0.12:3000", webDevPort)

        val localMdns = LuminaBridgeProtocol.normalizeAndValidateBaseUrl("lumina-igreja.local:3791").getOrThrow()
        assertEquals("http://lumina-igreja.local:3791", localMdns)

        val publicHttp = LuminaBridgeProtocol.normalizeAndValidateBaseUrl("http://example.com:3791")
        assertTrue(publicHttp.isFailure)

        assertEquals(
            "http://192.168.1.50:3000",
            LuminaBridgeProtocol.switchPort("http://192.168.1.50:3791", 3000)
        )
    }

    @Test
    fun normalizeTranslationCode_supportsAllFifteenLuminaTranslationsAndAliases() {
        val expected15 = listOf("NVI", "ARA", "NTLH", "ACF", "ARC", "NVT", "NAA", "KJA", "A21", "NBV", "VFL", "MSG", "TB", "OL", "CNBB")
        assertEquals(expected15, LuminaBridgeProtocol.SUPPORTED_TRANSLATIONS)
        expected15.forEach { code ->
            assertEquals(code, LuminaBridgeProtocol.normalizeTranslationCode(code))
        }
        assertEquals("ACF", LuminaBridgeProtocol.normalizeTranslationCode("KJF"))
        assertEquals("ARA", LuminaBridgeProtocol.normalizeTranslationCode("aa"))
        assertEquals("A21", LuminaBridgeProtocol.normalizeTranslationCode("AS21"))
        assertEquals("NVI", LuminaBridgeProtocol.normalizeTranslationCode("desconhecida"))
    }

    @Test
    fun discoverAndUdpAndPairingCodecs_parseAndSerializeAccurately() {
        val discoverRaw = """
            {
              "ok": true,
              "app": "Lumina Worship",
              "pairingRequired": true,
              "authorized": false,
              "port": 3791,
              "discoveryUdpPort": 37920,
              "lanUrls": ["http://192.168.1.88:3791"],
              "translations": ["NVI", "ARA", "KJA", "CNBB"]
            }
        """.trimIndent()
        val discover = LuminaBridgeProtocol.parseDiscoverJson(discoverRaw)
        assertTrue(discover.ok)
        assertTrue(discover.pairingRequired)
        assertFalse(discover.authorized)
        assertEquals(37920, discover.discoveryUdpPort)
        assertEquals(listOf("http://192.168.1.88:3791"), discover.lanUrls)

        val udpHosts = LuminaBridgeProtocol.parseUdpDiscoveryJson(
            """{"ok":true,"app":"Lumina Worship","port":3791,"lanUrls":["http://192.168.0.44:3791"]}""",
            senderHost = "192.168.0.44"
        )
        assertEquals(1, udpHosts.size)
        assertEquals("http://192.168.0.44:3791", udpHosts.first().baseUrl)
        assertEquals("UDP", udpHosts.first().source)

        val udpFallbackHosts = LuminaBridgeProtocol.parseUdpDiscoveryJson(
            """{"ok":true,"port":3000}""",
            senderHost = "10.0.0.15"
        )
        assertEquals(1, udpFallbackHosts.size)
        assertEquals("http://10.0.0.15:3000", udpFallbackHosts.first().baseUrl)

        val pairReq = LuminaBridgeProtocol.serializePairRequestPayload("emet-abc-123", "Emet - Pr. Marcos")
        assertEquals("emet-abc-123", pairReq.getString("clientId"))
        assertEquals("Emet - Pr. Marcos", pairReq.getString("deviceName"))

        val pendingPair = LuminaBridgeProtocol.parsePairResponseJson("""{"ok":true,"requestId":"req-99","status":"pending"}""")
        assertEquals(LuminaPairStatus.PENDING, pendingPair.status)
        assertEquals("req-99", pendingPair.requestId)

        val approvedPair = LuminaBridgeProtocol.parsePairResponseJson("""{"ok":true,"status":"approved","token":"tok_xyz_789"}""")
        assertEquals(LuminaPairStatus.APPROVED, approvedPair.status)
        assertEquals("tok_xyz_789", approvedPair.token)

        val rejectedPair = LuminaBridgeProtocol.parsePairResponseJson("""{"ok":false,"status":"rejected","error":"Recusado"}""")
        assertEquals(LuminaPairStatus.REJECTED, rejectedPair.status)

        val candidates = LuminaBridgeProtocol.buildSubnetCandidateIps("192.168.15.")
        assertEquals("127.0.0.1", candidates.first())
        assertTrue(candidates.contains("192.168.15.1"))
        assertTrue(candidates.contains("192.168.0.254"))
        assertTrue(candidates.contains("192.168.1.254"))
        assertTrue(candidates.contains("10.0.0.254"))
    }

    @Test
    fun parseStatusJson_extractsLiveSnapshotAndCues() {
        val raw = """
            {
              "ok": true,
              "app": "Lumina Worship",
              "protocol": "emet-bridge-v1",
              "port": 3791,
              "lanUrls": ["http://192.168.1.50:3791"],
              "operatorConnected": true,
              "translations": ["NVI", "ARA", "NTLH", "ACF"],
              "liveSnapshot": {
                "updatedAt": 1700000000000,
                "modeLabel": "Esboço Emet",
                "title": "A Graça que Transforma",
                "subtitle": "Efésios 2:8-9",
                "activeIndex": 1,
                "currentText": "Salvos pela graça mediante a fé",
                "nextText": "Não vem das obras",
                "cues": [
                  { "index": 0, "label": "Capa", "text": "A Graça que Transforma" },
                  { "index": 1, "label": "01", "text": "Salvos pela graça" }
                ],
                "blackout": false,
                "clearText": false,
                "logoMode": true,
                "canPrev": true,
                "canNext": true
              }
            }
        """.trimIndent()

        val status = LuminaBridgeProtocol.parseStatusJson(raw)
        assertTrue(status.ok)
        assertEquals("emet-bridge-v1", status.protocol)
        assertTrue(status.operatorConnected)
        assertEquals(listOf("NVI", "ARA", "NTLH", "ACF"), status.translations)
        assertNotNull(status.liveSnapshot)
        val snap = status.liveSnapshot!!
        assertEquals(1, snap.activeIndex)
        assertEquals("Salvos pela graça mediante a fé", snap.currentText)
        assertTrue(snap.logoMode)
        assertTrue(snap.canPrev)
        assertEquals(2, snap.cues.size)
        assertEquals("Capa", snap.cues[0].label)
    }

    @Test
    fun serializeVerseSlideAndCommandPayloads_matchesBridgeContract() {
        val verseJson = LuminaBridgeProtocol.serializeProjectVersePayload(
            LuminaProjectVersePayload(
                reference = "João 3:16-18",
                bookId = 43,
                chapter = 3,
                startVerse = 16,
                endVerse = 18,
                translation = "KJA",
                text = "16 Porque Deus amou...",
                nextPreview = "19 E a condenação é esta..."
            )
        )
        assertEquals(43, verseJson.getInt("bookId"))
        assertEquals(16, verseJson.getInt("startVerse"))
        assertEquals(18, verseJson.getInt("endVerse"))
        assertEquals("KJA", verseJson.getString("translation"))
        assertEquals("16 Porque Deus amou...", verseJson.getString("text"))

        val slideJson = LuminaBridgeProtocol.serializeProjectSlidePayload(
            LuminaProjectSlidePayload(
                outlineTitle = "Fé Viva",
                preacher = "Pr. Marcos",
                blockKind = "point",
                label = "Ponto 01",
                headline = "A fé opera pelo amor",
                body = "Não é mera teoria.",
                stageNotes = "Chamar equipe de louvor ao final"
            )
        )
        assertEquals("Fé Viva", slideJson.getString("outlineTitle"))
        assertEquals("point", slideJson.getString("blockKind"))
        assertEquals("Chamar equipe de louvor ao final", slideJson.getString("stageNotes"))

        val jumpJson = LuminaBridgeProtocol.serializeCommandPayload(LuminaCommandAction.JUMP, 3)
        assertEquals("JUMP", jumpJson.getString("action"))
        assertEquals(3, jumpJson.getInt("index"))

        val blackoutJson = LuminaBridgeProtocol.serializeCommandPayload(LuminaCommandAction.BLACKOUT)
        assertEquals("TOGGLE_BLACKOUT", blackoutJson.getString("action"))
        assertFalse(blackoutJson.has("index"))

        val clearJson = LuminaBridgeProtocol.serializeCommandPayload(LuminaCommandAction.CLEAR)
        assertEquals("TOGGLE_CLEAR", clearJson.getString("action"))

        val logoJson = LuminaBridgeProtocol.serializeCommandPayload(LuminaCommandAction.LOGO)
        assertEquals("TOGGLE_LOGO", logoJson.getString("action"))
    }

    @Test
    fun outlineMapper_separatesStageNotesAndQuotesAndBuildsBlocks() {
        val parsed = LuminaOutlineMapper.extractStageAndQuotes(
            """
            **Deus** sustenta os seus filhos.
            > "A fé vê o invisível."
            [Palco] Olhar para a congregação e pausar 5s
            Notas do Pregador: Ler o verso 8 com ênfase
            """.trimIndent()
        )

        assertTrue(parsed.publicBody.contains("Deus sustenta os seus filhos."))
        assertTrue(parsed.publicBody.contains("\"A fé vê o invisível.\""))
        assertFalse(parsed.publicBody.contains("Olhar para a congregação"))
        assertTrue(parsed.stageNotes.contains("Olhar para a congregação e pausar 5s"))
        assertTrue(parsed.stageNotes.contains("Ler o verso 8 com ênfase"))
        assertEquals(listOf("A fé vê o invisível."), parsed.quotes)

        val booksById = EmetSeedCatalog.books.associateBy { it.id }
        val translationsById = mapOf(
            "KJF" to BibleTranslation(
                id = "KJF",
                shortName = "KJF",
                fullName = "King James Fiel",
                language = "pt",
                sourceLabel = "Integrada"
            )
        )
        val outlineWithTopics = OutlineWithTopics(
            outline = SermonOutline(
                id = 10L,
                title = "Graça Soberana",
                subtitle = "Culto de Domingo",
                baseReference = "Efésios 2:8-9",
                defaultTranslationId = "KJF",
                introductionRich = "Todos necessitam da graça.",
                conclusionRich = "Creia hoje mesmo."
            ),
            topics = listOf(
                OutlineTopic(
                    id = 1L,
                    outlineId = 10L,
                    orderIndex = 0,
                    title = "Salvação é Dom",
                    bodyRich = "> \"Nada trazemos em nossas mãos.\"\n[Palco] Falar devagar",
                    linkedReferences = "45:8:1:KJF"
                )
            ),
            trayItems = listOf(
                OutlineVerseTrayItem(
                    id = 2L,
                    outlineId = 10L,
                    bookId = 43,
                    chapter = 3,
                    verseStart = 16,
                    verseEnd = 16,
                    referenceLabel = "João 3:16",
                    verseText = "Porque Deus amou o mundo de tal maneira..."
                )
            )
        )

        val payload = LuminaOutlineMapper.buildOutlinePayload(
            outlineWithTopics = outlineWithTopics,
            booksById = booksById,
            translationsById = translationsById,
            preacherName = "Pr. Paulo",
            projectNow = true
        )

        assertEquals("Graça Soberana", payload.title)
        assertEquals("Pr. Paulo", payload.preacher)
        assertEquals("ACF", payload.translation)
        assertTrue(payload.projectNow)
        assertTrue(payload.blocks.any { it is LuminaOutlineBlock.Cover })
        assertTrue(payload.blocks.any { it is LuminaOutlineBlock.Point && it.stageNotes.contains("Falar devagar") })
        assertTrue(payload.blocks.any { it is LuminaOutlineBlock.Quote && it.headline == "Nada trazemos em nossas mãos." })
        assertTrue(payload.blocks.any { it is LuminaOutlineBlock.Scripture && it.coordinates?.bookId == 45 })
        assertTrue(payload.blocks.any { it is LuminaOutlineBlock.Scripture && it.coordinates?.bookId == 43 })

        val serialized = LuminaBridgeProtocol.serializeOutlinePayload(payload)
        assertEquals("Graça Soberana", serialized.getString("title"))
        assertTrue(serialized.getBoolean("addToService"))
        assertTrue(serialized.getBoolean("projectCoverNow"))
        assertTrue(serialized.getBoolean("projectNow"))
        assertTrue(serialized.getJSONArray("blocks").length() >= 6)
    }

    @Test
    fun outlinePdfExporter_identifiesStageNotesAndFormatsBookReferencesCleanly() {
        assertTrue(OutlinePdfExporter.isStageNoteLine("[Palco] Chamar piano"))
        assertTrue(OutlinePdfExporter.isStageNoteLine("Notas do Pregador: Abrir Bíblia"))
        assertFalse(OutlinePdfExporter.isStageNoteLine("1. Primeiro ponto do sermão"))
        assertEquals("Chamar piano", OutlinePdfExporter.stripStageNotePrefix("[Palco] Chamar piano"))

        val booksById = EmetSeedCatalog.books.associateBy { it.id }
        assertEquals("João 3:16", OutlinePdfExporter.formatRefCode("43:3:16:KJF", booksById))
        assertEquals("Salmos 23:1-6", OutlinePdfExporter.cleanBaseReference("Sl 23:1-6", booksById))
    }

    @Test
    fun dailyMessagePdf_formatsHeaderFiltersStageNotesAndSuggestsFileName() {
        assertEquals(
            "paz_em_meio_a_tempestade_diario.pdf",
            OutlinePdfExporter.suggestPdfFileName("Paz em Meio à Tempestade", OutlinePdfStyle.DAILY_MESSAGE)
        )
        assertEquals(
            "mensagem_diaria_diario.pdf",
            OutlinePdfExporter.suggestPdfFileName("   ", OutlinePdfStyle.DAILY_MESSAGE)
        )
        assertEquals(
            "paz_em_meio_a_tempestade.pdf",
            OutlinePdfExporter.suggestPdfFileName("Paz em Meio à Tempestade", OutlinePdfStyle.SERMON)
        )

        val booksById = EmetSeedCatalog.books.associateBy { it.id }
        val sample = OutlineWithTopics(
            outline = SermonOutline(
                id = 1L,
                title = "Descanso em Deus",
                subtitle = "Culto de Quarta",
                category = "Expositivo",
                baseReference = "Sl 23:1-3",
                targetDurationMinutes = 40,
                updatedAt = 1_767_268_800_000L // 2026-01-01 UTC
            ),
            topics = listOf(
                OutlineTopic(
                    id = 1L,
                    outlineId = 1L,
                    orderIndex = 0,
                    title = "O cuidado do Pastor",
                    bodyRich = "Ele nos conduz com mansidão.\n[Palco] Falar com voz suave\n\n\nNotas do Pregador: Pausa\n> \"O Senhor é o meu pastor.\""
                )
            )
        )

        val header = OutlinePdfExporter.buildDailyMessageHeader(sample, booksById)
        assertEquals("Descanso em Deus", header.title)
        assertEquals("Salmos 23:1-3", header.baseReference)
        assertTrue(header.dateLabel.contains("de"))

        val filtered = OutlinePdfExporter.filterDailyBodyLines(sample.topics.first().bodyRich)
        assertEquals(
            listOf(
                "Ele nos conduz com mansidão.",
                "",
                "> \"O Senhor é o meu pastor.\""
            ),
            filtered
        )
    }
}

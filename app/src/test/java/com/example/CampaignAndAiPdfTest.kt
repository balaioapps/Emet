package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import java.util.concurrent.atomic.AtomicInteger
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.EmetDatabase
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineWithTopics
import com.example.data.model.SermonOutline
import com.example.data.model.SermonSeries
import com.example.data.repository.CollaborativeStudyMerger
import com.example.data.repository.EmetRepository
import com.example.domain.AiOutlineExamplePdfExporter
import com.example.domain.CampaignOutlineHelper
import com.example.domain.CampaignPreset
import com.example.domain.CampaignRecurrence
import com.example.domain.CollaborativeStudyCodec
import com.example.domain.CollaborativeStudyPackage
import com.example.domain.LuminaOutlineBlock
import com.example.domain.LuminaOutlineMapper
import com.example.domain.PortableOutline
import com.example.domain.PortableOutlineTopic
import com.example.domain.PortableSeries
import com.example.domain.StudyMergeStrategy
import com.example.domain.VerseShareFormatter
import com.example.ui.components.AiExamplePdfExportDialog
import com.example.ui.components.CampaignBuildResult
import com.example.ui.components.CampaignOutlineBuilderDialog
import com.example.ui.screens.OutlinesListScreen
import com.example.ui.screens.SermonSeriesDetailOverlay
import com.example.ui.theme.EmetTheme
import com.example.ui.viewmodel.OutlinesHubTab
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import com.example.domain.OutlinePdfExporter
import com.example.domain.PortableHighlight
import com.example.domain.PortableNote
import com.example.domain.RichTextEngine
import com.example.domain.StudyImportPreview
import com.example.ui.screens.StudyImportPreviewSheet
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CampaignAndAiPdfTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun campaignHelper_generatesSevenFridaysAndTwelveDaysOfPlantingWithDates() {
        val fridays = CampaignOutlineHelper.generateDaySlots(
            preset = CampaignPreset.SEVEN_FRIDAYS,
            dayCount = 7,
            recurrence = CampaignRecurrence.WEEKLY,
            startDateText = "05/06/2026",
            timeLabel = "19h30",
            useSampleThemes = true
        )
        assertEquals(7, fridays.size)
        assertEquals("1ª Sexta-feira", fridays[0].dayLabel)
        assertEquals("7ª Sexta-feira", fridays[6].dayLabel)
        assertTrue(fridays[0].scheduledDateLabel.contains("05/06"))
        assertTrue(fridays[1].scheduledDateLabel.contains("12/06"))
        assertTrue(fridays[0].scheduledDateLabel.contains("19h30"))
        assertTrue(fridays[0].themeTitle.isNotBlank())

        val planting = CampaignOutlineHelper.generateDaySlots(
            preset = CampaignPreset.TWELVE_DAYS_PLANTING,
            dayCount = 12,
            recurrence = CampaignRecurrence.DAILY,
            startDateText = "01/07/2026",
            timeLabel = "20h00",
            useSampleThemes = true
        )
        assertEquals(12, planting.size)
        assertEquals("Dia 01", planting[0].dayLabel)
        assertEquals("Dia 12", planting[11].dayLabel)
        assertTrue(planting[0].scheduledDateLabel.contains("01/07"))
        assertTrue(planting[11].scheduledDateLabel.contains("12/07"))

        assertEquals(
            "8ª Sexta-feira",
            CampaignOutlineHelper.suggestNextDayLabel(fridays.map { it.dayLabel }, 8)
        )
        assertEquals(
            "Dia 13",
            CampaignOutlineHelper.suggestNextDayLabel(planting.map { it.dayLabel }, 13)
        )
    }

    @Test
    fun collaborativeCodec_roundTripsCampaignRosterFieldsAndStripsMarkdownFences() {
        val pkg = CollaborativeStudyPackage(
            packageTitle = "Campanha 12 Dias",
            authorName = "Pr. Marcos",
            exportedAt = 1_750_000_000_000L,
            outlines = listOf(
                PortableOutline(
                    title = "12 Dias de Plantio",
                    subtitle = "12 dias · Escala",
                    category = CampaignOutlineHelper.CATEGORY_CAMPAIGN,
                    baseReference = "Gálatas 6:7-9",
                    defaultTranslationId = "nvi",
                    targetDurationMinutes = 40,
                    introductionRich = "Introdução",
                    conclusionRich = "Conclusão",
                    topics = listOf(
                        PortableOutlineTopic(
                            orderIndex = 0,
                            title = "Preparando a Terra",
                            bodyRich = "Texto do primeiro dia",
                            linkedReferences = "48:6:7",
                            strongRefs = "G4687",
                            dayLabel = "Dia 01",
                            ministerName = "Pr. Marcos Oliveira",
                            scheduledDateLabel = "01/07 · 20h"
                        ),
                        PortableOutlineTopic(
                            orderIndex = 1,
                            title = "Semente da Fé",
                            bodyRich = "Texto do segundo dia",
                            dayLabel = "Dia 02",
                            ministerName = "Pra. Ana Costa",
                            scheduledDateLabel = "02/07 · 20h"
                        )
                    )
                )
            )
        )

        val encodedJson = CollaborativeStudyCodec.encodeToJson(pkg)
        val fencedBytes = "```json\n$encodedJson\n```".toByteArray(StandardCharsets.UTF_8)
        val extracted = CollaborativeStudyCodec.extractJsonFromBytes(fencedBytes)
        assertNotNull(extracted)

        val decoded = CollaborativeStudyCodec.decodeFromJson(extracted!!).getOrThrow()
        assertEquals(1, decoded.outlines.size)
        val topics = decoded.outlines.first().topics
        assertEquals(2, topics.size)
        assertEquals("Dia 01", topics[0].dayLabel)
        assertEquals("Pr. Marcos Oliveira", topics[0].ministerName)
        assertEquals("01/07 · 20h", topics[0].scheduledDateLabel)
        assertEquals("Pra. Ana Costa", topics[1].ministerName)
    }

    @Test
    fun aiExamplePdfExporter_buildsImportableSeriesCampaignSingleNotesHighlightsAndEmbedsIntoPdf() {
        val pkg = AiOutlineExamplePdfExporter.buildExampleStudyPackage("Pr. Teste")
        assertEquals(1, pkg.series.size)
        assertEquals(5, pkg.outlines.size)
        assertEquals(2, pkg.notes.size)
        assertEquals(3, pkg.highlights.size)

        val encodedJson = CollaborativeStudyCodec.encodeToJson(pkg)
        val minimalPdf = "%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\ntrailer\n<< /Size 2 /Root 1 0 R >>\nstartxref\n9\n%%EOF\n"
            .toByteArray(StandardCharsets.ISO_8859_1)
        val embeddedPdf = CollaborativeStudyCodec.appendEmbeddedJsonPayload(minimalPdf, encodedJson)
        assertTrue(embeddedPdf.size > minimalPdf.size)
        assertEquals("%PDF-", String(embeddedPdf.copyOfRange(0, 5), StandardCharsets.ISO_8859_1))

        val extractedJson = CollaborativeStudyCodec.extractJsonFromBytes(embeddedPdf)
        assertNotNull("Embedded PDF must yield importable Emet JSON payload", extractedJson)

        val decoded = CollaborativeStudyCodec.decodeFromJson(extractedJson!!).getOrThrow()
        assertEquals(1, decoded.series.size)
        assertEquals(5, decoded.outlines.size)
        assertEquals(2, decoded.notes.size)
        assertEquals(3, decoded.highlights.size)

        val series = decoded.series.first()
        assertEquals("serie_7_sextas_colheita", series.key)
        assertEquals("ACTIVE", series.status)
        assertEquals("PRIMARY", series.accentTone)

        val seriesOutlines = decoded.outlines.filter { it.seriesKey == series.key }
        assertEquals(3, seriesOutlines.size)
        assertEquals(listOf(1, 2, 3), seriesOutlines.map { it.seriesOrder })
        assertTrue(seriesOutlines[0].trayItems.isNotEmpty())
        assertEquals("1ª Sexta-feira", seriesOutlines[0].topics.first().dayLabel)

        val standaloneCampaign = decoded.outlines.first {
            it.seriesKey.isBlank() && it.category == CampaignOutlineHelper.CATEGORY_CAMPAIGN
        }
        assertEquals(12, standaloneCampaign.topics.size)
        assertEquals("Dia 01", standaloneCampaign.topics[0].dayLabel)
        assertEquals("Dia 12", standaloneCampaign.topics[11].dayLabel)
        assertTrue(standaloneCampaign.topics.all { it.ministerName.isNotBlank() && it.scheduledDateLabel.isNotBlank() })

        val single = decoded.outlines.first { it.category == "Expositivo" }
        assertEquals(3, single.topics.size)
        assertTrue(single.introductionRich.contains("[palco]"))
        assertTrue(single.topics.first().strongRefs.contains("G5485"))
        assertEquals(1, single.trayItems.size)

        val preview = CollaborativeStudyCodec.analyzeAgainstLocal(
            sourceFileName = AiOutlineExamplePdfExporter.SUGGESTED_FILE_NAME,
            pkg = decoded,
            localOutlines = emptyList(),
            localNotes = emptyList(),
            localHighlights = emptyList()
        )
        assertEquals(1, preview.seriesCount)
        assertEquals(5, preview.newOutlinesCount)
    }

    @Test
    fun collaborativeMerger_createsAndLinksSeriesFromSeriesArrayAndFallbackSeriesTitle() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, EmetDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.emetDao()
            val merger = CollaborativeStudyMerger(dao)

            val aiPackage = AiOutlineExamplePdfExporter.buildExampleStudyPackage("IA Externa").let { base ->
                base.copy(
                    outlines = base.outlines + PortableOutline(
                        title = "Culto Avulso em Série Sem Declaração",
                        category = "Campanha",
                        seriesTitle = "Série Criada Pelo Título",
                        topics = listOf(
                            PortableOutlineTopic(
                                orderIndex = 0,
                                title = "Dia Único",
                                bodyRich = "Conteúdo de teste",
                                dayLabel = "1º Dia",
                                ministerName = "Pr. Carlos"
                            )
                        )
                    )
                )
            }

            val result = merger.apply(
                pkg = aiPackage,
                strategy = StudyMergeStrategy.MERGE_COLLABORATIVE,
                includeOutlines = true,
                includeNotes = true,
                includeHighlights = true
            )

            assertEquals(2, result.seriesAdded)
            assertEquals(6, result.outlinesAdded)
            assertEquals(2, result.notesAdded)
            assertEquals(3, result.highlightsAdded)

            val storedSeries = dao.getAllSermonSeriesOnce()
            assertEquals(2, storedSeries.size)
            val mainSeries = storedSeries.first { it.title == "Série: 7 Sextas-feiras da Colheita" }
            val fallbackSeries = storedSeries.first { it.title == "Série Criada Pelo Título" }

            val storedOutlines = dao.getAllOutlinesOnce()
            val linkedMain = storedOutlines
                .filter { it.outline.seriesId == mainSeries.id }
                .sortedBy { it.outline.seriesOrder }
            assertEquals(3, linkedMain.size)
            assertEquals(listOf(1, 2, 3), linkedMain.map { it.outline.seriesOrder })

            val linkedFallback = storedOutlines.filter { it.outline.seriesId == fallbackSeries.id }
            assertEquals(1, linkedFallback.size)
            assertEquals(1, linkedFallback.first().outline.seriesOrder)
        } finally {
            db.close()
        }
    }

    @Test
    fun shareFormatterRosterSummaryAndLumina_includeCampaignRosterDetails() {
        val outline = SermonOutline(
            id = 42L,
            title = "7 Sextas-feiras de Restauração",
            subtitle = "7 dias · Escala",
            category = CampaignOutlineHelper.CATEGORY_CAMPAIGN,
            baseReference = "Joel 2:25",
            defaultTranslationId = "nvi",
            targetDurationMinutes = 40,
            introductionRich = "Propósito geral da campanha.",
            conclusionRich = "Encerramento em gratidão."
        )
        val topics = listOf(
            OutlineTopic(
                id = 1L,
                outlineId = 42L,
                orderIndex = 0,
                title = "Restaurando o Altar",
                bodyRich = "Mensagem do dia 1.",
                dayLabel = "1ª Sexta-feira",
                ministerName = "Pr. Lucas Almeida",
                scheduledDateLabel = "Sex 05/06 · 19h30"
            ),
            OutlineTopic(
                id = 2L,
                outlineId = 42L,
                orderIndex = 1,
                title = "Restaurando a Família",
                bodyRich = "Mensagem do dia 2.",
                dayLabel = "2ª Sexta-feira",
                ministerName = "Pra. Débora Silva",
                scheduledDateLabel = "Sex 12/06 · 19h30"
            )
        )
        val item = OutlineWithTopics(outline = outline, topics = topics)

        assertTrue(CampaignOutlineHelper.isCampaignOutline(outline, topics))
        val summary = CampaignOutlineHelper.buildRosterSummary(topics)
        assertEquals(2, summary.totalDays)
        assertEquals(2, summary.assignedMinistersCount)
        assertEquals(listOf("Pr. Lucas Almeida", "Pra. Débora Silva"), summary.uniqueMinisters)

        val whatsapp = VerseShareFormatter.formatOutlineForWhatsApp(item, emptyMap(), emptyMap())
        assertTrue(whatsapp.contains("Escala da Campanha"))
        assertTrue(whatsapp.contains("1ª Sexta-feira"))
        assertTrue(whatsapp.contains("Pr. Lucas Almeida"))
        assertTrue(whatsapp.contains("Pra. Débora Silva"))

        val plain = VerseShareFormatter.formatOutlinePlainText(item, emptyMap(), emptyMap())
        assertTrue(plain.contains("ESCALA DA CAMPANHA"))
        assertTrue(plain.contains("Ministrante: Pr. Lucas Almeida"))

        val luminaPayload = LuminaOutlineMapper.buildOutlinePayload(
            outlineWithTopics = item,
            booksById = emptyMap(),
            translationsById = emptyMap(),
            preacherName = "Igreja"
        )
        val firstTopicBlock = luminaPayload.blocks
            .filterIsInstance<LuminaOutlineBlock.Point>()
            .first { it.headline == "Restaurando o Altar" }
        assertEquals("1ª Sexta-feira", firstTopicBlock.label)
        assertTrue(firstTopicBlock.stageNotes.contains("Pr. Lucas Almeida"))
    }

    @Test
    fun campaignBuilderDialog_switchesPresetAssignsMinisterAndConfirmsResult() {
        val resultRef = AtomicReference<CampaignBuildResult?>(null)

        composeTestRule.setContent {
            EmetTheme {
                CampaignOutlineBuilderDialog(
                    onDismiss = {},
                    onConfirm = { resultRef.set(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("campaign_builder_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("campaign_preset_twelve_days_planting")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("campaign_slot_minister_0")
            .performScrollTo()
            .performTextClearance()
        composeTestRule.onNodeWithTag("campaign_slot_minister_0")
            .performTextInput("Pr. Daniel Rocha")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("campaign_builder_confirm_button").performClick()
        composeTestRule.waitForIdle()

        val result = resultRef.get()
        assertNotNull(result)
        assertEquals(12, result!!.slots.size)
        assertTrue(result.useAsRoster)
        assertEquals("Dia 01", result.slots[0].dayLabel)
        assertEquals("Pr. Daniel Rocha", result.slots[0].ministerName)
    }

    @Test
    fun aiExamplePdfDialog_triggersShareAndSaveCallbacks() {
        val shareClicked = AtomicBoolean(false)
        val saveClicked = AtomicBoolean(false)

        composeTestRule.setContent {
            EmetTheme {
                AiExamplePdfExportDialog(
                    onSavePdf = { saveClicked.set(true) },
                    onSharePdf = { shareClicked.set(true) },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ai_example_pdf_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_example_pdf_share_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(shareClicked.get())
        assertFalse(saveClicked.get())

        composeTestRule.onNodeWithTag("ai_example_pdf_save_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(saveClicked.get())
    }

    @Test
    fun repository_copyOutlineToStandaloneKeepsSeriesIntactAndAssignMovesToSeries() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, EmetDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.emetDao()
            val repository = EmetRepository(context, dao)

            val seriesId = repository.saveSermonSeries(
                SermonSeries(title = "Série 7 Sextas", basePassage = "Salmos 126:5-6")
            )
            val seriesOutlineId = repository.saveOutline(
                outline = SermonOutline(
                    title = "1ª Sexta: Preparando a Terra",
                    category = CampaignOutlineHelper.CATEGORY_CAMPAIGN,
                    seriesId = seriesId,
                    seriesOrder = 1
                ),
                topics = listOf(OutlineTopic(outlineId = 0L, orderIndex = 0, title = "Ponto 1", bodyRich = "Corpo"))
            )
            val standaloneId = repository.saveOutline(
                outline = SermonOutline(title = "Sermão Avulso", category = "Expositivo"),
                topics = listOf(OutlineTopic(outlineId = 0L, orderIndex = 0, title = "Tópico A", bodyRich = "Texto A"))
            )

            val allBefore = dao.getAllOutlinesOnce()
            val seriesOutline = allBefore.first { it.outline.id == seriesOutlineId }

            val copiedStandaloneId = repository.copyOutlineToStandalone(seriesOutline)
            val afterCopy = dao.getAllOutlinesOnce()
            val copied = afterCopy.first { it.outline.id == copiedStandaloneId }
            val originalStillInSeries = afterCopy.first { it.outline.id == seriesOutlineId }

            assertNull(copied.outline.seriesId)
            assertEquals("1ª Sexta: Preparando a Terra", copied.outline.title)
            assertEquals(seriesId, originalStillInSeries.outline.seriesId)
            assertEquals(1, copied.topics.size)

            repository.assignOutlineToSeries(standaloneId, seriesId)
            val moved = dao.getAllOutlinesOnce().first { it.outline.id == standaloneId }
            assertEquals(seriesId, moved.outline.seriesId)
            assertEquals(2, moved.outline.seriesOrder)
        } finally {
            db.close()
        }
    }

    @Test
    @Config(qualifiers = "w412dp-h915dp")
    fun outlinesScreen_hidesSeriesOutlinesFromOutlinesTabAndSupportsSendingToSeries() {
        val series = SermonSeries(id = 10L, title = "Série Vida no Espírito", basePassage = "Gálatas 5")
        val seriesOutline = OutlineWithTopics(
            outline = SermonOutline(
                id = 101L,
                title = "Culto 1 da Série",
                seriesId = 10L,
                seriesOrder = 1
            ),
            topics = emptyList()
        )
        val standaloneOutline = OutlineWithTopics(
            outline = SermonOutline(
                id = 202L,
                title = "Esboço Avulso",
                seriesId = null
            ),
            topics = emptyList()
        )
        val assignedCall = AtomicReference<Pair<Long, Long?>?>(null)

        composeTestRule.setContent {
            EmetTheme {
                OutlinesListScreen(
                    outlines = listOf(seriesOutline, standaloneOutline),
                    seriesList = listOf(series),
                    activeHubTab = OutlinesHubTab.OUTLINES,
                    onAssignOutlineToSeries = { oid, sid -> assignedCall.set(oid to sid) },
                    onCreateNew = {},
                    onEditOutline = {},
                    onOpenPulpit = {},
                    onSavePdf = {},
                    onSharePdf = {},
                    onDeleteOutline = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("outline_card_202").assertIsDisplayed()
        composeTestRule.onNodeWithTag("outline_card_101").assertDoesNotExist()

        composeTestRule.onNodeWithTag("outline_more_btn_202")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("outline_send_to_series_202").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("send_outline_to_series_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("send_outline_to_series_choice_10").performClick()
        composeTestRule.waitForIdle()

        assertEquals(202L to 10L, assignedCall.get())
    }

    @Test
    @Config(qualifiers = "w412dp-h915dp")
    fun seriesDetailOverlay_allowsSendingMinistrationToOutlinesAndLinkingStandaloneOutline() {
        val series = SermonSeries(id = 10L, title = "Série Vida no Espírito", basePassage = "Gálatas 5")
        val seriesOutline = OutlineWithTopics(
            outline = SermonOutline(
                id = 101L,
                title = "Culto 1 da Série",
                seriesId = 10L,
                seriesOrder = 1
            ),
            topics = emptyList()
        )
        val standaloneOutline = OutlineWithTopics(
            outline = SermonOutline(
                id = 202L,
                title = "Esboço Avulso",
                seriesId = null
            ),
            topics = emptyList()
        )
        val sentToOutlinesRef = AtomicReference<OutlineWithTopics?>(null)
        val linkedCall = AtomicReference<Pair<Long, Long?>?>(null)

        composeTestRule.setContent {
            EmetTheme {
                SermonSeriesDetailOverlay(
                    series = series,
                    allOutlines = listOf(seriesOutline, standaloneOutline),
                    scheduleEntries = emptyList(),
                    onBack = {},
                    onEditSeries = {},
                    onDeleteSeries = {},
                    onCreateOutlineInSeries = {},
                    onAssignOutlineToSeries = { oid, sid -> linkedCall.set(oid to sid) },
                    onSendOutlineToOutlines = { sentToOutlinesRef.set(it) },
                    onMoveOutline = { _, _, _ -> },
                    onEditOutline = {},
                    onOpenPulpit = {},
                    onScheduleSeriesOutline = {},
                    onSaveSeriesPdf = { _, _ -> },
                    onShareSeriesPdf = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("series_outline_item_101").assertIsDisplayed()
        composeTestRule.onNodeWithTag("series_send_to_outlines_101")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(101L, sentToOutlinesRef.get()?.outline?.id)

        composeTestRule.onNodeWithTag("series_link_existing_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("series_link_candidate_202").performClick()
        composeTestRule.waitForIdle()
        assertEquals(202L to 10L, linkedCall.get())
    }

    @Test
    @Config(qualifiers = "w412dp-h915dp")
    fun outlinesScreen_hidesAiPdfButtonAndRevealsMenuAfterFiveSecondHoldOnNewOutline() {
        val createNewCount = AtomicInteger(0)

        composeTestRule.setContent {
            EmetTheme {
                OutlinesListScreen(
                    outlines = emptyList(),
                    seriesList = emptyList(),
                    activeHubTab = OutlinesHubTab.OUTLINES,
                    onCreateNew = { createNewCount.incrementAndGet() },
                    onEditOutline = {},
                    onOpenPulpit = {},
                    onSavePdf = {},
                    onSharePdf = {},
                    onDeleteOutline = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Visible quick button must be removed
        composeTestRule.onNodeWithTag("outlines_quick_ai_pdf_button").assertDoesNotExist()

        // Short tap (< 5s) creates a new outline normally and keeps AI PDF menu hidden
        composeTestRule.onNodeWithTag("new_outline_fab").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, createNewCount.get())
        composeTestRule.onNodeWithTag("ai_example_pdf_dialog").assertDoesNotExist()

        // Holding for 3 seconds (< 5s) still triggers normal action on release
        composeTestRule.onNodeWithTag("new_outline_fab").performTouchInput {
            down(center)
            advanceEventTime(3_000L)
            up()
        }
        composeTestRule.waitForIdle()
        assertEquals(2, createNewCount.get())
        composeTestRule.onNodeWithTag("ai_example_pdf_dialog").assertDoesNotExist()

        // Holding for 5 seconds reveals the hidden AI PDF menu without creating a new outline
        composeTestRule.onNodeWithTag("new_outline_fab").performTouchInput {
            down(center)
            advanceEventTime(5_100L)
            up()
        }
        composeTestRule.waitForIdle()
        assertEquals(2, createNewCount.get())
        composeTestRule.onNodeWithTag("ai_example_pdf_dialog").assertIsDisplayed()

        // Close dialog and confirm overflow menu also omits AI PDF entry
        composeTestRule.onNodeWithTag("ai_example_pdf_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_example_pdf_share_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_example_pdf_save_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("outlines_header_more_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("outlines_ai_example_pdf_menu_item").assertDoesNotExist()
        composeTestRule.onNodeWithTag("outlines_new_campaign_menu_item").assertIsDisplayed()
    }

    @Test
    fun richTextEngine_rendersIdenticalStylesOnFirstLineAndPdfSpannable() {
        // Line 1 begins immediately with highlight token
        val line1 = "==Destaque na primeira linha== e texto normal subsequente"
        val annotated = RichTextEngine.renderAnnotated(
            raw = line1,
            baseTextColor = androidx.compose.ui.graphics.Color(0xFF1E293B)
        )
        assertEquals("Destaque na primeira linha e texto normal subsequente", annotated.text)
        val spanStyles = annotated.spanStyles
        assertTrue("AnnotatedString must have span styles applied", spanStyles.isNotEmpty())
        val firstSpan = spanStyles.first()
        assertEquals(0, firstSpan.start)
        assertEquals("Destaque na primeira linha".length, firstSpan.end)

        // PDF Spannable
        val spannable = RichTextEngine.parseSpannable("==Destaque== **Negrito** *Itálico* __Sublinhado__ `G3056`")
        assertTrue(spannable is android.text.Spanned)
        val spanned = spannable as android.text.Spanned
        val bgSpans = spanned.getSpans(0, spanned.length, android.text.style.BackgroundColorSpan::class.java)
        assertTrue("Must contain background highlight and monospace spans", bgSpans.isNotEmpty())
        val styleSpans = spanned.getSpans(0, spanned.length, android.text.style.StyleSpan::class.java)
        assertTrue("Must contain bold and italic style spans", styleSpans.isNotEmpty())

        // Plain text stripping
        val plain = RichTextEngine.stripMarkupForPlainText("- **Ponto 1:** ==destaque== com `G3056`")
        assertEquals("Ponto 1: destaque com [G3056]", plain)
    }

    @Test
    fun outlinePdfExporter_omitsEmptySectionsAndDoesNotSynthesizeRosters() {
        val emptyTopics = listOf(
            OutlineTopic(
                outlineId = 1L,
                orderIndex = 0,
                title = "",
                bodyRich = "",
                dayLabel = "",
                ministerName = "",
                scheduledDateLabel = ""
            )
        )
        // Empty topics are filtered out completely so no phantom topic headers or blocks appear
        val filtered = OutlinePdfExporter.filterValidTopics(emptyTopics)
        assertTrue("Empty topics must be filtered out without creating phantom blocks", filtered.isEmpty())

        val validTopics = listOf(
            OutlineTopic(
                outlineId = 1L,
                orderIndex = 0,
                title = "Graça Soberana",
                bodyRich = "Conteúdo rico",
                dayLabel = "Dia 01",
                ministerName = "",
                scheduledDateLabel = ""
            )
        )
        val filteredValid = OutlinePdfExporter.filterValidTopics(validTopics)
        assertEquals(1, filteredValid.size)

        // Campaign outline with NO ministers assigned: should NOT draw roster section or synthesize 'A definir'
        val campaignNoMinisters = (1..3).map {
            OutlineTopic(
                outlineId = 2L,
                orderIndex = it - 1,
                title = "Semana $it",
                bodyRich = "Corpo $it",
                dayLabel = "Semana $it",
                ministerName = "", // No minister assigned!
                scheduledDateLabel = ""
            )
        }
        assertFalse(
            "Must not draw Escala de Ministração when no minister is assigned",
            OutlinePdfExporter.shouldDrawRosterSection(isCampaign = true, topics = campaignNoMinisters)
        )

        // Campaign outline with assigned minister: draws Escala de Ministração
        val campaignWithMinisters = listOf(
            OutlineTopic(
                outlineId = 2L,
                orderIndex = 0,
                title = "Abertura",
                bodyRich = "Corpo",
                dayLabel = "1ª Sexta",
                ministerName = "Pr. João",
                scheduledDateLabel = "01/10/2026"
            )
        )
        assertTrue(
            "Must draw Escala de Ministração when real ministers are assigned",
            OutlinePdfExporter.shouldDrawRosterSection(isCampaign = true, topics = campaignWithMinisters)
        )

        // Standard non-campaign outline should never draw roster section
        assertFalse(
            "Non-campaign outlines must never draw roster section",
            OutlinePdfExporter.shouldDrawRosterSection(isCampaign = false, topics = campaignWithMinisters)
        )
    }

    @Test
    fun collaborativeCodecAndMerger_preservesExactKeysAndDeduplicatesOnReimport() = runBlocking {
        val rawJsonWithoutFallbacks = """
            {
              "format": "EMET_STUDY_PACKAGE",
              "schemaVersion": 1,
              "packageTitle": "Estudo Fiel",
              "authorName": "Pr. João",
              "outlines": [
                {
                  "title": "",
                  "category": "",
                  "introductionRich": "",
                  "conclusionRich": "",
                  "topics": [
                    {
                      "orderIndex": 0,
                      "title": "",
                      "bodyRich": "Texto do tópico 1",
                      "dayLabel": "Dia 01"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val decoded = CollaborativeStudyCodec.decodeFromJson(rawJsonWithoutFallbacks).getOrThrow()
        val outline = decoded.outlines.first()
        assertEquals("", outline.title)
        assertEquals("", outline.category)
        assertEquals("", outline.topics.first().title)
        assertEquals("Dia 01", outline.topics.first().dayLabel)

        // Database merge deduplication test
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, EmetDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.emetDao()
            val merger = CollaborativeStudyMerger(dao)

            val initialPackage = CollaborativeStudyPackage(
                packageTitle = "Pacote Teste",
                authorName = "Pr. Carlos",
                revisionNote = "",
                revisionNumber = 1,
                outlines = listOf(
                    PortableOutline(
                        title = "Esboço Único",
                        introductionRich = "Introdução A",
                        conclusionRich = "Conclusão B",
                        topics = listOf(
                            PortableOutlineTopic(
                                orderIndex = 0,
                                title = "Ponto 1",
                                bodyRich = "Conteúdo 1",
                                dayLabel = "Dia 01"
                            )
                        )
                    )
                )
            )

            // First import
            merger.apply(
                pkg = initialPackage,
                strategy = StudyMergeStrategy.MERGE_COLLABORATIVE,
                includeOutlines = true,
                includeNotes = true,
                includeHighlights = true
            )
            val outlinesAfterFirst = dao.getAllOutlinesOnce()
            assertEquals(1, outlinesAfterFirst.size)
            assertEquals(1, outlinesAfterFirst.first().topics.size)

            // Re-importing the identical package collaboratively MUST NOT duplicate topics or concatenate identical blocks
            merger.apply(
                pkg = initialPackage,
                strategy = StudyMergeStrategy.MERGE_COLLABORATIVE,
                includeOutlines = true,
                includeNotes = true,
                includeHighlights = true
            )
            val outlinesAfterSecond = dao.getAllOutlinesOnce()
            assertEquals(1, outlinesAfterSecond.size)
            val mergedOutline = outlinesAfterSecond.first()
            assertEquals(1, mergedOutline.topics.size)
            assertFalse(
                "Must not append duplicate contribution header when content is unchanged",
                mergedOutline.outline.introductionRich.contains("Contribuição de")
            )
            assertEquals("Introdução A", mergedOutline.outline.introductionRich)
            assertEquals("Conclusão B", mergedOutline.outline.conclusionRich)
            assertEquals("Conteúdo 1", mergedOutline.topics.first().bodyRich)
        } finally {
            db.close()
        }
    }

    @Test
    fun studyImportPreviewSheet_alwaysPresentsExplicitStrategyChoices() {
        val dummyPackage = CollaborativeStudyPackage(
            packageTitle = "Estudo Pacote",
            authorName = "Pr. Lucas",
            revisionNote = "",
            revisionNumber = 1,
            outlines = listOf(
                PortableOutline(title = "Esboço Novo", topics = emptyList())
            )
        )
        val previewNoMatches = StudyImportPreview(
            sourceFileName = "estudo.pdf",
            studyPackage = dummyPackage,
            seriesCount = 0,
            matchingOutlinesCount = 0, // No matching items!
            newOutlinesCount = 1,
            matchingNotesCount = 0,
            newNotesCount = 0,
            matchingHighlightsCount = 0,
            newHighlightsCount = 0
        )

        composeTestRule.setContent {
            EmetTheme {
                StudyImportPreviewSheet(
                    preview = previewNoMatches,
                    isProcessing = false,
                    onConfirmImport = { _, _, _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // All 3 strategies must be explicitly present and selectable even with 0 matches
        composeTestRule.onNodeWithTag("merge_strategy_replace_matching").assertExists()
        composeTestRule.onNodeWithTag("merge_strategy_keep_as_copy").assertExists()
        composeTestRule.onNodeWithTag("merge_strategy_merge_collaborative").assertExists()
    }
}

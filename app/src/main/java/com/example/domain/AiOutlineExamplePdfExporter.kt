package com.example.domain

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.local.EmetSeedCatalog
import com.example.data.model.HighlightTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a comprehensive AI-ready reference PDF ("modelo_esboco_emet_ia.pdf") covering ALL Emet options:
 * 1. Direct AI system/user instructions & ready-to-use prompts for Series (recommended for multi-day campaigns),
 *    Single-Outline Campaign Rosters, Single-Service Outlines, and full Study Packages (Tray, Notes, Highlights)
 * 2. Complete EMET_STUDY_PACKAGE field & enum specification (Categories, 15+ Translations, HighlightThemes, Series Status/Tone)
 * 3. Full RichTextEngine & Lumina Worship projection syntax guide (**bold**, *italic*, __underline__, ==highlight==,
 *    `Strong`, ### heading, - list, > quote -> slide, [palco] -> stage-only note)
 * 4. Complete 66-book Bible reference ID catalog (1..66) for linkedReferences, trayItems, notes and highlights
 * 5. Visual walkthroughs of Series, Campaign Roster, and Expository Outline + full importable JSON payload
 *    (printed visually and embedded invisibly inside the PDF for instant lossless testing inside Emet).
 */
object AiOutlineExamplePdfExporter {

    const val SUGGESTED_FILE_NAME = "modelo_esboco_emet_ia.pdf"

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 38f
    private const val MARGIN_TOP = 40f
    private const val MARGIN_BOTTOM = 46f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN_H * 2).toInt()
    private val PT_BR_LOCALE = Locale.forLanguageTag("pt-BR")

    fun buildExampleStudyPackage(authorName: String = "Equipe Emet"): CollaborativeStudyPackage {
        val cleanAuthor = authorName.trim().ifBlank { "Equipe Emet" }
        val now = System.currentTimeMillis()

        val campaignSeries = PortableSeries(
            key = "serie_7_sextas_colheita",
            title = "Série: 7 Sextas-feiras da Colheita",
            subtitle = "Modelo recomendado para campanhas de vários dias (1 esboço completo por culto + escala)",
            description = "Propósito semanal de 7 sextas-feiras em consagração, Palavra e oração familiar baseado em Salmos 126:5-6.",
            basePassage = "Salmos 126:5-6",
            status = "ACTIVE",
            accentTone = "PRIMARY"
        )

        val seriesDay1Outline = PortableOutline(
            title = "1ª Sexta: Preparando a Terra do Coração",
            subtitle = "Sex 05/06 · 19h30 · Ministrante: Pr. João Silva",
            category = CampaignOutlineHelper.CATEGORY_CAMPAIGN,
            baseReference = "Oséias 10:12",
            defaultTranslationId = "NVI",
            targetDurationMinutes = 40,
            seriesKey = campaignSeries.key,
            seriesTitle = campaignSeries.title,
            seriesOrder = 1,
            introductionRich = "Abrimos nossa campanha de **7 sextas-feiras** preparando o terreno espiritual antes de esperar frutos.\n==Sem preparo de solo não existe colheita sustentável== (`H5215` — lavrar terra virgem).\n[palco] Ler Salmos 126:5-6 e Oséias 10:12 com toda a igreja em pé.",
            conclusionRich = "A colheita futura começa no altar de arrependimento hoje.\n> Quem ara o coração com sinceridade prepara espaço para a chuva do Senhor.\n[palco] Chamar as famílias ao altar para oração de consagração da campanha.",
            createdAt = now,
            updatedAt = now,
            topics = listOf(
                PortableOutlineTopic(
                    orderIndex = 0,
                    dayLabel = "1ª Sexta-feira",
                    scheduledDateLabel = "Sex 05/06 · 19h30",
                    ministerName = "Pr. João Silva",
                    title = "Rompendo a Terra Endurecida",
                    bodyRich = "### O chamado para lavrar\n- **Arrependimento vivo:** tirar pedras de mágoa e indiferença (Oséias 10:12).\n- **Semente de justiça (`H6666` tsedakah):** decisões coerentes com o Evangelho.\n> Deus não derrama avivamento sobre o comodismo.",
                    linkedReferences = "28:10:12;19:126:5",
                    strongRefs = "H5215,H6666"
                ),
                PortableOutlineTopic(
                    orderIndex = 1,
                    dayLabel = "1ª Sexta-feira",
                    scheduledDateLabel = "Sex 05/06 · 19h30",
                    ministerName = "Pr. João Silva",
                    title = "Alinhando a Casa e o Altar Familiar",
                    bodyRich = "- **Prioridade espiritual:** devolver à Palavra o centro da mesa.\n- **Unidade doméstica:** perdoar antes de semear em oração (Mateus 5:23-24).\n[palco] Dar 30 segundos de silêncio para reconciliação interior.",
                    linkedReferences = "40:5:23;6:24:15",
                    strongRefs = "H2232,H0571"
                )
            ),
            trayItems = listOf(
                PortableTrayItem(
                    bookId = 28,
                    chapter = 10,
                    verseStart = 12,
                    verseEnd = 12,
                    translationId = "NVI",
                    translationShortName = "NVI",
                    referenceLabel = "Oséias 10:12",
                    verseText = "Semeiem para vocês a justiça, colham o fruto da lealdade, e façam arar o seu terreno não lavrado.",
                    strongCode = "H5215",
                    isInserted = true
                ),
                PortableTrayItem(
                    bookId = 19,
                    chapter = 126,
                    verseStart = 5,
                    verseEnd = 6,
                    translationId = "NVI",
                    translationShortName = "NVI",
                    referenceLabel = "Salmos 126:5-6",
                    verseText = "Aqueles que semeiam com lágrimas, com cantos de alegria colherão.",
                    strongCode = "H2232",
                    isInserted = false
                )
            )
        )

        val seriesDay2Outline = PortableOutline(
            title = "2ª Sexta: A Semente da Palavra que Não Falha",
            subtitle = "Sex 12/06 · 19h30 · Ministrante: Pra. Maria Oliveira",
            category = CampaignOutlineHelper.CATEGORY_CAMPAIGN,
            baseReference = "Lucas 8:15",
            defaultTranslationId = "NVT",
            targetDurationMinutes = 45,
            seriesKey = campaignSeries.key,
            seriesTitle = campaignSeries.title,
            seriesOrder = 2,
            introductionRich = "Na segunda sexta-feira da série, observamos como a **boa semente** (`G4690` *sperma*) produz cem por um quando guardada com __perseverança__.\n[palco] Confirmar a leitura de Lucas 8:11-15 no telão do Lumina.",
            conclusionRich = "Guarde a Palavra no coração bom e honesto até que ela frutifique.\n> A colheita começa invisível debaixo da terra.",
            createdAt = now,
            updatedAt = now,
            topics = listOf(
                PortableOutlineTopic(
                    orderIndex = 0,
                    dayLabel = "2ª Sexta-feira",
                    scheduledDateLabel = "Sex 12/06 · 19h30",
                    ministerName = "Pra. Maria Oliveira",
                    title = "Ouvir, Reter e Praticar a Palavra",
                    bodyRich = "- **Palavra viva (`G3056` logos):** não é apenas informação; é vida gerada pelo Espírito.\n- **Proteção contra distrações:** sufocar espinhos de ansiedade (Lucas 8:14).",
                    linkedReferences = "42:8:15;23:55:11",
                    strongRefs = "G3056,G4690"
                ),
                PortableOutlineTopic(
                    orderIndex = 1,
                    dayLabel = "2ª Sexta-feira",
                    scheduledDateLabel = "Sex 12/06 · 19h30",
                    ministerName = "Pra. Maria Oliveira",
                    title = "Frutificar com Perseverança",
                    bodyRich = "- **Constância (`G5281` hupomone):** permanecer firme mesmo antes de ver brotos (Gálatas 6:9).\n[palco] Convidar quem precisa de renovo na leitura bíblica diária a levantar a mão.",
                    linkedReferences = "48:6:9",
                    strongRefs = "G5281"
                )
            )
        )

        val seriesDay3Outline = PortableOutline(
            title = "3ª Sexta: Regando a Promessa com Oração",
            subtitle = "Sex 19/06 · 19h30 · Ministrante: Ev. Lucas Mendes",
            category = CampaignOutlineHelper.CATEGORY_CAMPAIGN,
            baseReference = "1 Reis 18:43",
            defaultTranslationId = "ARA",
            targetDurationMinutes = 40,
            seriesKey = campaignSeries.key,
            seriesTitle = campaignSeries.title,
            seriesOrder = 3,
            introductionRich = "Elias orou sete vezes até ver uma nuvem do tamanho da mão de um homem.\n*Na 3ª sexta, aprendemos que a intercessão rega o que a Palavra plantou.*\n[palco] Exemplo modelo com 3 partes da série; replique seriesOrder 4..7 para completar os 7 cultos.",
            conclusionRich = "Não pare na sexta subida ao monte: continue orando até a chuva cair.\n> A oração perseverante transforma promessa em testemunho.",
            createdAt = now,
            updatedAt = now,
            topics = listOf(
                PortableOutlineTopic(
                    orderIndex = 0,
                    dayLabel = "3ª Sexta-feira",
                    scheduledDateLabel = "Sex 19/06 · 19h30",
                    ministerName = "Ev. Lucas Mendes",
                    title = "Subir ao Monte e Olhar para o Céu",
                    bodyRich = "- **Oração expectante:** enviar o servo sete vezes até discernir o sinal (1 Reis 18:43-44).\n- **Concordância da igreja:** clamando em unidade (Atos 4:31).",
                    linkedReferences = "11:18:43;44:4:31",
                    strongRefs = "G4335"
                )
            )
        )

        val singleOutlineCampaign = PortableOutline(
            title = "Campanha Única: 12 Dias de Plantio e Clamor",
            subtitle = "Modelo alternativo em 1 único esboço com escala completa dos 12 dias",
            category = CampaignOutlineHelper.CATEGORY_CAMPAIGN,
            baseReference = "Salmos 126:5-6",
            defaultTranslationId = "NVI",
            targetDurationMinutes = 45,
            introductionRich = "Propósito diário de **12 dias consecutivos**, consagrando cada mês do ano ao Senhor com uma escala integrada de ministrantes.\n[palco] Ideal quando você prefere acompanhar toda a campanha e a escala em um único esboço.",
            conclusionRich = "Bênção sacerdotal sobre os doze meses consagrados.\n> Cada mês plantado em oração será colhido com gratidão.",
            createdAt = now,
            updatedAt = now,
            topics = listOf(
                PortableOutlineTopic(0, "Primícias e Novos Começos (Mês 1)", "- Consagração do início do ano diante de Deus (Provérbios 3:9).", "20:3:9", "H7225", "Dia 01", "Pr. João Silva", "01/07 · 19h30"),
                PortableOutlineTopic(1, "Coração Ensinável e Direção (Mês 2)", "- Pedindo discernimento e passos firmes (Salmos 25:4-5).", "19:25:4", "H0571", "Dia 02", "Pra. Maria Oliveira", "02/07 · 19h30"),
                PortableOutlineTopic(2, "Cura e Restauração Interior (Mês 3)", "- O Senhor sara os quebrantados de coração (Salmos 147:3).", "19:147:3", "H7495", "Dia 03", "Ev. Lucas Mendes", "03/07 · 19h30"),
                PortableOutlineTopic(3, "Sabedoria nas Decisões (Mês 4)", "- Clamor por sabedoria do alto para projetos e escolhas (Tiago 1:5).", "59:1:5", "G4678", "Dia 04", "Dc. Rafael Costa", "04/07 · 19h30"),
                PortableOutlineTopic(4, "Proteção na Família (Mês 5)", "- Cobertura espiritual sobre pais e filhos (Salmos 121:7-8).", "19:121:7", "H8104", "Dia 05", "Pra. Ana Beatriz", "05/07 · 19h00"),
                PortableOutlineTopic(5, "Firmeza nas Provações (Mês 6)", "- Permanecer inabalável sobre a Rocha (1 Coríntios 15:58).", "46:15:58", "G5281", "Dia 06", "Pr. André Souza", "06/07 · 19h30"),
                PortableOutlineTopic(6, "Fome pela Palavra e Avivamento (Mês 7)", "- Renovo espiritual no meio do ano (Habacuque 3:2).", "35:3:2", "H2421", "Dia 07", "Pr. João Silva", "07/07 · 19h30"),
                PortableOutlineTopic(7, "Portas Abertas e Provisão (Mês 8)", "- Deus supre todas as necessidades segundo sua glória (Filipenses 4:19).", "50:4:19", "G4137", "Dia 08", "Dc. Tiago Lima", "08/07 · 19h30"),
                PortableOutlineTopic(8, "Fruto do Espírito no Caráter (Mês 9)", "- Amor, alegria e paz manifestos no cotidiano (Gálatas 5:22).", "48:5:22", "G0026", "Dia 09", "Pra. Maria Oliveira", "09/07 · 19h30"),
                PortableOutlineTopic(9, "Vigor e Alegria no Serviço (Mês 10)", "- A alegria do Senhor é a nossa força (Neemias 8:10).", "16:8:10", "H2304", "Dia 10", "Ev. Lucas Mendes", "10/07 · 19h30"),
                PortableOutlineTopic(10, "Gratidão e Generosidade (Mês 11)", "- Coração agradecido que transborda em generosidade (2 Coríntios 9:11).", "47:9:11", "G5485", "Dia 11", "Pra. Ana Beatriz", "11/07 · 19h30"),
                PortableOutlineTopic(11, "Colheita Abundante e Coroação (Mês 12)", "- Coroando o ano com bondade e frutos duradouros (Salmos 65:11).\n[palco] Culto de encerramento com testemunhos.", "19:65:11;19:126:6", "H2896", "Dia 12", "Pr. João Silva", "12/07 · 19h00")
            )
        )

        val singleSermonOutline = PortableOutline(
            title = "A Graça que Transforma",
            subtitle = "Sermão expositivo completo com toda a formatação e recursos do Emet",
            category = "Expositivo",
            baseReference = "Efésios 2:8-10",
            defaultTranslationId = "NVI",
            targetDurationMinutes = 35,
            introductionRich = "### Panorama da Perícope\nO apóstolo Paulo resume o coração do evangelho em três versículos: ==a salvação não é conquista humana, mas dom soberano de Deus==.\n[palco] Ler Efésios 2:8-10 pausadamente e destacar **graça**, *fé* e __obras__.",
            conclusionRich = "Não trabalhamos **para** ser salvos; trabalhamos **porque** fomos salvos pela graça.\n> Somos feitura dEle, criados em Cristo Jesus para boas obras.",
            createdAt = now,
            updatedAt = now,
            topics = listOf(
                PortableOutlineTopic(
                    orderIndex = 0,
                    title = "A Origem da Salvação: Pela Graça",
                    bodyRich = "- **Graça (`G5485` charis):** favor imerecido concedido ao pecador.\n- **Iniciativa divina:** Deus nos vivificou quando estávamos mortos (Efésios 2:4-5).\n> A graça elimina o orgulho e acende a adoração.",
                    linkedReferences = "49:2:8;45:3:24",
                    strongRefs = "G5485"
                ),
                PortableOutlineTopic(
                    orderIndex = 1,
                    title = "O Meio da Salvação: Mediante a Fé",
                    bodyRich = "- **Fé (`G4102` pistis):** confiança viva na obra suficiente de Cristo.\n- **Sem glória própria:** nenhum mérito humano pode comprar o perdão (Efésios 2:9).",
                    linkedReferences = "49:2:9;45:5:1",
                    strongRefs = "G4102"
                ),
                PortableOutlineTopic(
                    orderIndex = 2,
                    title = "O Propósito da Salvação: Boas Obras Preparadas",
                    bodyRich = "- **Feitura (`G4161` poiema):** obra-prima moldada pelas mãos de Deus.\n- **Vocação prática:** viver com __integridade__, amor e serviço diário (Efésios 2:10).\n[palco] Conduzir oração de consagração prática para a semana.",
                    linkedReferences = "49:2:10;40:5:16",
                    strongRefs = "G4161"
                )
            ),
            trayItems = listOf(
                PortableTrayItem(
                    bookId = 49,
                    chapter = 2,
                    verseStart = 8,
                    verseEnd = 10,
                    translationId = "NVI",
                    translationShortName = "NVI",
                    referenceLabel = "Efésios 2:8-10",
                    verseText = "Pois vocês são salvos pela graça, por meio da fé, e isto não vem de vocês, é dom de Deus.",
                    strongCode = "G5485",
                    isInserted = true
                )
            )
        )

        val sampleNotes = listOf(
            PortableNote(
                bookId = 49,
                chapter = 2,
                verse = 8,
                title = "Exegese de Charis (Graça) e Dôron (Dom)",
                contentRich = "O pronome neutro **'isto'** (*touto*) abrange todo o pacote da salvação pela graça mediante a fé (`G5485` + `G4102`). Nada procede do mérito humano.",
                tags = "graça, soteriologia, efésios",
                createdAt = now,
                updatedAt = now
            ),
            PortableNote(
                bookId = 19,
                chapter = 126,
                verse = 5,
                title = "Chave Pastoral para Campanhas",
                contentRich = "A metáfora agrícola do **semeador** indica lágrimas no momento do plantio, mas certeza matemática da colheita na fidelidade da aliança.",
                tags = "campanha, colheita, salmos",
                createdAt = now,
                updatedAt = now
            )
        )

        val sampleHighlights = listOf(
            PortableHighlight(bookId = 49, chapter = 2, verse = 8, themeId = HighlightTheme.DOUTRINA.id, updatedAt = now),
            PortableHighlight(bookId = 19, chapter = 126, verse = 5, themeId = HighlightTheme.PROMESSA.id, updatedAt = now),
            PortableHighlight(bookId = 28, chapter = 10, verse = 12, themeId = HighlightTheme.APLICACAO.id, updatedAt = now)
        )

        return CollaborativeStudyPackage(
            packageTitle = "Modelo Completo de Esboços e Séries Emet (IA Externa)",
            authorName = cleanAuthor,
            revisionNote = "Guia oficial completo: Série de Esboços (3 partes), Campanha Única (12 dias c/ escala), Sermão Expositivo, Bandeja, Anotações e Destaques.",
            revisionNumber = 2,
            contributors = listOf(cleanAuthor),
            exportedAt = now,
            series = listOf(campaignSeries),
            outlines = listOf(
                seriesDay1Outline,
                seriesDay2Outline,
                seriesDay3Outline,
                singleOutlineCampaign,
                singleSermonOutline
            ),
            notes = sampleNotes,
            highlights = sampleHighlights
        )
    }

    fun generateExamplePdfBytes(authorName: String = "Equipe Emet"): ByteArray {
        val examplePkg = buildExampleStudyPackage(authorName)
        val exampleJson = CollaborativeStudyCodec.encodeToJson(examplePkg)
        val baseOut = ByteArrayOutputStream()
        val document = PdfDocument()
        try {
            val writer = GuidePdfWriter(document)
            writeGuideContent(writer, examplePkg, exampleJson)
            writer.finishCurrentPage()
            document.writeTo(baseOut)
        } finally {
            document.close()
        }
        return CollaborativeStudyCodec.appendEmbeddedJsonPayload(baseOut.toByteArray(), exampleJson)
    }

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        authorName: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val pdfBytes = generateExamplePdfBytes(authorName)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(pdfBytes)
                out.flush()
            } ?: error("Não foi possível abrir o destino selecionado.")
        }
    }

    suspend fun exportToShareableFileUri(
        context: Context,
        authorName: String = ""
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportsDir, SUGGESTED_FILE_NAME)
            file.writeBytes(generateExamplePdfBytes(authorName))
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    private fun writeGuideContent(
        writer: GuidePdfWriter,
        pkg: CollaborativeStudyPackage,
        jsonText: String
    ) {
        // =========================================================================
        // PAGE 1: AI Instructions, Architecture Choice (Series vs Single), Prompts
        // =========================================================================
        writer.drawHeroBanner(
            badge = "EMET · BÍBLIA, EXEGESE & PÚLPITO  |  ESPECIFICAÇÃO COMPLETA PARA IA EXTERNA",
            title = "Guia Oficial Completo: Séries, Campanhas, Escalas & Estudos",
            subtitle = "Anexe este PDF no ChatGPT, Gemini, Claude ou qualquer IA para gerar Séries de Esboços (recomendado para campanhas de vários dias), Esboços Únicos com Escala, Notas e Destaques prontos para importar no Emet."
        )

        writer.drawSectionHeading("1. ESCOLHA A ARQUITETURA CERTA PARA O PEDIDO DO USUÁRIO")
        writer.drawBodyParagraph(
            "O Emet suporta 4 modos complementares dentro do mesmo pacote JSON (\"EMET_STUDY_PACKAGE\"). Sempre analise o pedido do usuário e escolha a melhor estrutura:"
        )
        writer.drawCalloutCard(
            title = "MODO A · SÉRIE DE ESBOÇOS (RECOMENDADO para Campanhas, Congressos e Semanas de Oração)",
            meta = "1 objeto em \"series[]\" + N esboços completos em \"outlines[]\" vinculados via seriesKey / seriesTitle / seriesOrder",
            body = "POR QUE É O MELHOR PARA CAMPANHAS DE VÁRIOS DIAS: Em vez de espremer 7, 12 ou 21 mensagens em um só esboço, cada dia vira um ESBOÇO COMPLETO INDEPENDENTE com sua própria Introdução, 3 a 5 Tópicos exegéticos detalhados, Bandeja de Versículos (trayItems), Notas de Palco [palco], Cronômetro e Conclusão. Ao importar, os cultos da série ficam exclusivos na aba \"Séries\" na ordem exata (seriesOrder: 1, 2, 3...), sem ir para a aba \"Esboços\", mantendo a escala (dayLabel, scheduledDateLabel, ministerName) em cada culto!"
        )
        writer.drawBullet(
            "MODO B · CAMPANHA EM 1 ESBOÇO ÚNICO (Painel + Escala): Crie 1 único esboço com \"category\": \"Campanha\", onde cada item de \"topics[]\" representa um dia com \"dayLabel\", \"scheduledDateLabel\" e \"ministerName\". Ideal quando o usuário pede uma visão resumida ou uma escala única."
        )
        writer.drawBullet(
            "MODO C · SERMÃO / ESTUDO INDIVIDUAL: Para pregações isoladas, crie 1 esboço usando \"Expositivo\", \"Temático\", \"Textual\", \"Estudo Bíblico\" ou \"Devocional\"."
        )
        writer.drawBullet(
            "MODO D · PACOTE COMPLETO DE ESTUDO: Qualquer pacote pode também incluir versículos pré-selecionados na bandeja de cada esboço (\"trayItems[]\"), anotações exegéticas vinculadas a versículos (\"notes[]\") e marcações coloridas da Bíblia (\"highlights[]\")."
        )

        writer.drawSectionHeading("2. PROMPTS PRONTOS PARA COPIAR E USAR COM ESTE PDF")
        writer.drawBullet(
            "PARA SÉRIE DE CAMPANHA (RECOMENDADO): \"Com base neste PDF oficial do Emet, crie uma SÉRIE DE ESBOÇOS para uma campanha de [7 sextas-feiras / 12 dias] sobre [tema], com a escala [Dia -> Nome], onde cada dia tenha um esboço completo com introdução, 3 tópicos profundos, referências no padrão bookId:cap:verso, Strong, [palco] e conclusão. Entregue o arquivo .json no formato EMET_STUDY_PACKAGE v1.\""
        )
        writer.drawBullet(
            "PARA ESCALA RESUMIDA EM 1 ESBOÇO: \"Com base neste PDF do Emet, gere 1 esboço de Campanha (category: Campanha) de [X dias] sobre [tema] com dayLabel, scheduledDateLabel e ministerName em cada tópico, pronto em JSON EMET_STUDY_PACKAGE.\""
        )
        writer.drawBullet(
            "PARA SERMÃO + EXEGESE: \"Com base neste PDF do Emet, crie um esboço Expositivo sobre [texto] incluindo notas de versículo (notes), destaques (highlights) e versículos na bandeja (trayItems) em JSON EMET_STUDY_PACKAGE.\""
        )

        // =========================================================================
        // PAGE 2: Exhaustive Reference of ALL Fields, Enums and Valid Options
        // =========================================================================
        writer.startFreshPage()
        writer.drawSectionHeading("3. ESPECIFICAÇÃO COMPLETA DE TODOS OS CAMPOS E OPÇÕES DO JSON")
        writer.drawBodyParagraph(
            "Regra de Ouro para a IA: entregue JSON puro (UTF-8), válido, sem comentários // e seguindo exatamente estas chaves. Campos opcionais podem ficar como string vazia \"\" ou lista vazia []."
        )

        writer.drawCalloutCard(
            title = "RAIZ DO ARQUIVO (CollaborativeStudyPackage)",
            meta = "Obrigatório: \"format\": \"EMET_STUDY_PACKAGE\", \"schemaVersion\": 1",
            body = "• format: \"EMET_STUDY_PACKAGE\" (exato)  |  schemaVersion: 1\n" +
                "• packageId: UUID ou identificador único string  |  packageTitle: Título do pacote\n" +
                "• authorName: Nome do pregador/IA/equipe  |  revisionNote: Resumo desta entrega\n" +
                "• revisionNumber: inteiro >= 1  |  contributors: [\"Autor\"]  |  exportedAt: timestamp ms (epoch)\n" +
                "• Arrays aceitos na raiz: \"series\": [...], \"outlines\": [...], \"notes\": [...], \"highlights\": [...]"
        )

        writer.drawCalloutCard(
            title = "SÉRIES DE ESBOÇOS — \"series\": [ { ... } ]",
            meta = "Agrupa múltiplos esboços na aba Séries e permite exportar apostila em PDF no Emet",
            body = "• key: slug único para vínculo (ex.: \"serie_7_sextas\")\n" +
                "• title: Título da Série (ex.: \"7 Sextas-feiras da Colheita\")\n" +
                "• subtitle: Subtítulo descritivo  |  description: Propósito geral da série\n" +
                "• basePassage: Texto-base da série (ex.: \"Salmos 126:5-6\")\n" +
                "• status (valores exatos): \"ACTIVE\" (Ativa) | \"COMPLETED\" (Concluída) | \"ARCHIVED\" (Arquivada)\n" +
                "• accentTone (valores exatos): \"PRIMARY\" (Ouro) | \"SECONDARY\" (Sálvia) | \"TERTIARY\" (Terracota)\n" +
                "DICA: Mesmo se \"series[]\" for omitido, basta preencher \"seriesTitle\" nos esboços que o Emet cria a série automaticamente!"
        )

        writer.drawCalloutCard(
            title = "ESBOÇOS — \"outlines\": [ { ... } ]  &  TÓPICOS — \"topics\": [ { ... } ]",
            meta = "Todas as categorias, 18 traduções e campos de escala/púlpito aceitos",
            body = "• category (6 oficiais): \"Expositivo\" | \"Temático\" | \"Textual\" | \"Estudo Bíblico\" | \"Devocional\" | \"Campanha\"\n" +
                "• defaultTranslationId: \"KJF\" | \"NVI\" | \"NVT\" | \"ARA\" | \"ARC\" | \"ACF\" | \"KJA\" | \"NAA\" | \"NTLH\" | \"A21\" | \"NBV\" | \"VFL\" | \"MSG\" | \"TB\" | \"OL\" | \"CNBB\" | \"WLC_HEB\" | \"SBLGNT\"\n" +
                "• targetDurationMinutes: inteiro de 5 a 180 (ex.: 35, 40, 60)\n" +
                "• Vínculo com Série: \"seriesKey\": \"...\", \"seriesTitle\": \"...\", \"seriesOrder\": 1, 2, 3...\n" +
                "• Campos em outlines[i]: title, subtitle, category, baseReference, defaultTranslationId, targetDurationMinutes, seriesKey, seriesTitle, seriesOrder, introductionRich, conclusionRich, createdAt, updatedAt, topics[], trayItems[]\n" +
                "• Campos em topics[j]: orderIndex (0,1,2...), title, bodyRich, linkedReferences (\"bookId:cap:ver;...\"), strongRefs (\"H0571,G3056\"), dayLabel (ex.: \"1ª Sexta-feira\", \"Dia 01\"), scheduledDateLabel (ex.: \"Sex 05/06 · 19h30\"), ministerName (ex.: \"Pr. João Silva\")"
        )

        writer.drawCalloutCard(
            title = "BANDEJA (\"trayItems[]\"), ANOTAÇÕES (\"notes[]\") & DESTAQUES (\"highlights[]\")",
            meta = "Integração completa com Bíblia, Léxico Strong, Caderno e Projeção",
            body = "• trayItems[] (dentro de cada outline): bookId (1..66), chapter, verseStart, verseEnd, translationId, translationShortName, referenceLabel, verseText, strongCode, isInserted (boolean)\n" +
                "• notes[] (na raiz): bookId (1..66), chapter, verse, title, contentRich, tags (vírgula: \"graça, fé\"), createdAt, updatedAt\n" +
                "• highlights[] (na raiz): bookId (1..66), chapter, verse, updatedAt, themeId (6 oficiais): \"PROMESSA\" | \"DOUTRINA\" | \"PROFECIA\" | \"APLICACAO\" | \"ALERTA\" | \"CHAVE\""
        )

        // =========================================================================
        // PAGE 3: Rich Text Syntax (RichTextEngine) + Lumina Worship Projection Mapping
        // =========================================================================
        writer.startFreshPage()
        writer.drawSectionHeading("4. SINTAXE COMPLETA DE FORMATAÇÃO RICA & PROJEÇÃO (LUMINA WORSHIP)")
        writer.drawBodyParagraph(
            "Os campos introductionRich, conclusionRich, topics[].bodyRich e notes[].contentRich usam o motor RichTextEngine do Emet, integrado diretamente ao Modo Púlpito, PDF e projeção Wi-Fi no Lumina Worship:"
        )

        writer.drawCalloutCard(
            title = "TODAS AS 9 MARCAÇÕES SUPORTADAS NO EMET",
            meta = "Use livremente dentro de introductionRich, conclusionRich, bodyRich e contentRich",
            body = "1. Negrito:  **texto importante**\n" +
                "2. Itálico:  *ênfase ou termo original*\n" +
                "3. Sublinhado:  __ideia central__\n" +
                "4. Marca-texto dourado:  ==frase-chave destacada==\n" +
                "5. Pílula Strong inline:  `G5485` ou `H0571`  (fica em fonte monoespaçada com destaque no púlpito)\n" +
                "6. Subtítulo de seção (início da linha):  ### Título da Subseção\n" +
                "7. Item de lista (início da linha):  - Texto do ponto  (ou • Texto do ponto)\n" +
                "8. Frase de impacto / Citação (início da linha):  > Frase marcante!  (Aceita também: Citação:, Destaque:, Frase:)\n" +
                "9. Nota exclusiva de Palco (início da linha):  [palco] Instrução para o pregador  (Aceita: Palco:, Nota do palco:, Nota do pregador:)"
        )

        writer.drawSectionHeading("5. COMO O EMET ENVIA PARA O TELÃO DO LUMINA WORSHIP")
        writer.drawBullet("Capa (cover): Usa outline.title, baseReference e nome do pregador.")
        writer.drawBullet("Texto-Base e Referências (scripture): Toda referência válida em baseReference, linkedReferences (\"bookId:cap:ver\") e trayItems vira um slide bíblico pronto na versão escolhida (suporte às 15 versões: NVI, ARA, NTLH, ACF, ARC, NVT, NAA, KJA, A21, NBV, VFL, MSG, TB, OL, CNBB).")
        writer.drawBullet("Blocos de Ensino (point): Cada item de topics[] envia label (usa topic.dayLabel em campanhas ou \"Ponto 01\" em cultos), headline (topic.title), body (sem os comandos [palco]) e stageNotes (junta data/ministrante da escala + linhas [palco] visíveis APENAS na tela do pregador!).")
        writer.drawBullet("Slides de Citação (quote): Toda linha começando com \"> \" vira automaticamente um slide destacado de citação para a igreja.")
        writer.drawBullet("Como importar o JSON no Emet: Salve o arquivo como nome_estudo.json (UTF-8) -> abra o Emet -> Estúdio de Esboços -> Menu (⋮) -> Importar estudo (.emet / JSON). Funciona até se o JSON vier dentro de ```json ... ```!")

        // =========================================================================
        // PAGE 4: Complete 66-Book Bible Catalog (IDs 1..66)
        // =========================================================================
        writer.startFreshPage()
        writer.drawSectionHeading("6. TABELA OFICIAL DOS 66 LIVROS DA BÍBLIA (bookId 1 a 66)")
        writer.drawBodyParagraph(
            "Use exatamente estes IDs inteiros (1 a 66) nos campos linkedReferences (\"bookId:capítulo:versículo;...\"), trayItems[].bookId, notes[].bookId e highlights[].bookId. Nunca adivinhe o número de um livro!"
        )
        writer.drawBooksCatalogColumns(EmetSeedCatalog.books.map { "${String.format(Locale.US, "%02d", it.id)} · ${it.name} (${it.abbreviation})" })

        // =========================================================================
        // PAGES 5-6: Visual Examples of Series, Single-Outline Campaign & Expository
        // =========================================================================
        writer.startFreshPage()
        val series = pkg.series.first()
        val seriesOutlines = pkg.outlines.filter { it.seriesKey == series.key }
        writer.drawSectionHeading("7. EXEMPLO VISUAL A · SÉRIE DE ESBOÇOS (RECOMENDADO P/ CAMPANHAS)")
        writer.drawCalloutCard(
            title = "${series.title}  [${series.status} · ${series.accentTone}]",
            meta = "Chave: ${series.key}  |  Passagem: ${series.basePassage}  |  ${seriesOutlines.size} esboços exemplificados (expanda para 7, 12, 21...)",
            body = "${series.subtitle}\n${series.description}"
        )
        seriesOutlines.forEach { o ->
            val firstTopic = o.topics.firstOrNull()
            val roster = listOfNotNull(
                firstTopic?.dayLabel?.takeIf { it.isNotBlank() },
                firstTopic?.scheduledDateLabel?.takeIf { it.isNotBlank() },
                firstTopic?.ministerName?.takeIf { it.isNotBlank() }?.let { "Ministrante: $it" }
            ).joinToString(" · ")
            writer.drawMiniDayCard(
                header = "Parte ${o.seriesOrder}: ${o.title}",
                meta = "${o.baseReference} (${o.defaultTranslationId}, ${o.targetDurationMinutes} min)  |  $roster  |  ${o.topics.size} tópicos + ${o.trayItems.size} na bandeja",
                body = firstTopic?.bodyRich ?: o.introductionRich
            )
        }

        val campaignSingle = pkg.outlines.first { it.seriesKey.isBlank() && it.category == CampaignOutlineHelper.CATEGORY_CAMPAIGN }
        writer.drawSectionHeading("8. EXEMPLO VISUAL B · CAMPANHA ÚNICA DE 12 DIAS COM ESCALA INTEGRADA")
        writer.drawCalloutCard(
            title = campaignSingle.title,
            meta = "Categoria: ${campaignSingle.category}  |  Texto-Base: ${campaignSingle.baseReference}  |  ${campaignSingle.topics.size} dias com escala",
            body = campaignSingle.introductionRich
        )
        campaignSingle.topics.forEach { t ->
            writer.drawBullet("${t.dayLabel} (${t.scheduledDateLabel}) — ${t.ministerName} — ${t.title} [${t.linkedReferences} | ${t.strongRefs}]")
        }

        val singleExpository = pkg.outlines.first { it.category == "Expositivo" }
        writer.drawSectionHeading("9. EXEMPLO VISUAL C · SERMÃO EXPOSITIVO + NOTAS + DESTAQUES + BANDEJA")
        writer.drawCalloutCard(
            title = singleExpository.title,
            meta = "Categoria: ${singleExpository.category}  |  Texto-Base: ${singleExpository.baseReference}  |  ${pkg.notes.size} notas · ${pkg.highlights.size} destaques · ${singleExpository.trayItems.size} na bandeja",
            body = singleExpository.introductionRich
        )
        singleExpository.topics.forEachIndexed { idx, t ->
            writer.drawMiniDayCard(
                header = "${idx + 1}. ${t.title}",
                meta = "Refs: ${t.linkedReferences}  |  Strong: ${t.strongRefs}",
                body = t.bodyRich
            )
        }

        // =========================================================================
        // PAGES 7+: Complete JSON Payload (Printed + Embedded invisibly in PDF)
        // =========================================================================
        writer.startFreshPage()
        writer.drawSectionHeading("10. JSON COMPLETO OFICIAL PARA IMPORTAÇÃO DIRETA (EMET_STUDY_PACKAGE)")
        writer.drawBodyParagraph(
            "O JSON abaixo contém todos os elementos acima (Série com 3 Esboços completos + Campanha Única de 12 dias + Sermão Expositivo + Bandeja + Notas + Destaques). Este próprio arquivo PDF também carrega este pacote embutido para você testar a importação direta dentro do Emet agora mesmo!"
        )
        writer.drawMonospaceBlock(jsonText)
    }

    private class GuidePdfWriter(private val document: PdfDocument) {
        private var pageNumber = 0
        private var page: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var cursorY = MARGIN_TOP

        private val heroBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }
        private val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EAB308")
            strokeWidth = 2f
        }
        private val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8F5EE") }
        private val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        private val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FACC15")
            textSize = 8.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        private val heroTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 16.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        private val heroSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A611C")
            textSize = 10.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.05f
        }
        private val subHeadingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val catalogPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 7.5f
            typeface = Typeface.MONOSPACE
        }
        private val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F6457")
            textSize = 8.4f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        private val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 7.2f
            typeface = Typeface.MONOSPACE
        }
        private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.0f
            typeface = Typeface.SANS_SERIF
        }

        init {
            startNewPage()
        }

        fun startFreshPage() {
            startNewPage()
        }

        private fun startNewPage() {
            finishCurrentPage()
            pageNumber += 1
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val started = document.startPage(info)
            page = started
            canvas = started.canvas
            cursorY = MARGIN_TOP
        }

        private fun requireCanvas(): Canvas {
            canvas?.let { return it }
            startNewPage()
            return checkNotNull(canvas)
        }

        fun finishCurrentPage() {
            val current = page ?: return
            val c = canvas ?: return
            val dateStr = SimpleDateFormat("dd/MM/yyyy", PT_BR_LOCALE).format(Date())
            c.drawLine(MARGIN_H, PAGE_HEIGHT - 32f, PAGE_WIDTH - MARGIN_H, PAGE_HEIGHT - 32f, cardStrokePaint)
            c.drawText("Emet · Guia Completo de Esboços & Séries para IA Externa ($dateStr)", MARGIN_H, PAGE_HEIGHT - 19f, footerPaint)
            val label = "Página $pageNumber"
            c.drawText(label, PAGE_WIDTH - MARGIN_H - footerPaint.measureText(label), PAGE_HEIGHT - 19f, footerPaint)
            document.finishPage(current)
            page = null
            canvas = null
        }

        private fun ensureSpace(heightNeeded: Float) {
            if (cursorY + heightNeeded > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage()
            }
        }

        fun drawHeroBanner(badge: String, title: String, subtitle: String) {
            val badgeLayout = staticLayout(badge, badgePaint, CONTENT_WIDTH - 28)
            val titleLayout = staticLayout(title, heroTitlePaint, CONTENT_WIDTH - 28)
            val subLayout = staticLayout(subtitle, heroSubPaint, CONTENT_WIDTH - 28)
            val boxHeight = 14f + badgeLayout.height + 6f + titleLayout.height + 6f + subLayout.height + 14f
            ensureSpace(boxHeight + 10f)
            val c = requireCanvas()
            val rect = RectF(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY + boxHeight)
            c.drawRoundRect(rect, 10f, 10f, heroBgPaint)
            c.drawLine(MARGIN_H + 14f, cursorY + boxHeight - 1f, PAGE_WIDTH - MARGIN_H - 14f, cursorY + boxHeight - 1f, goldPaint)

            var innerY = cursorY + 13f
            drawLayout(badgeLayout, MARGIN_H + 14f, innerY)
            innerY += badgeLayout.height + 6f
            drawLayout(titleLayout, MARGIN_H + 14f, innerY)
            innerY += titleLayout.height + 6f
            drawLayout(subLayout, MARGIN_H + 14f, innerY)
            cursorY += boxHeight + 12f
        }

        fun drawSectionHeading(title: String) {
            ensureSpace(26f)
            val c = requireCanvas()
            cursorY += 3f
            c.drawText(title, MARGIN_H, cursorY + 11f, sectionPaint)
            cursorY += 15f
            c.drawLine(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY, goldPaint)
            cursorY += 9f
        }

        fun drawBodyParagraph(text: String) {
            val layout = staticLayout(text, bodyPaint, CONTENT_WIDTH)
            ensureSpace(layout.height + 6f)
            drawLayout(layout, MARGIN_H, cursorY)
            cursorY += layout.height + 6f
        }

        fun drawBullet(text: String) {
            val layout = staticLayout("•  $text", bodyPaint, CONTENT_WIDTH - 8)
            ensureSpace(layout.height + 4f)
            drawLayout(layout, MARGIN_H + 6f, cursorY)
            cursorY += layout.height + 4f
        }

        fun drawCalloutCard(title: String, meta: String, body: String) {
            val titleLayout = staticLayout(title, subHeadingPaint, CONTENT_WIDTH - 22)
            val metaLayout = staticLayout(meta, metaPaint, CONTENT_WIDTH - 22)
            val bodyLayout = staticLayout(body, bodyPaint, CONTENT_WIDTH - 22)
            val boxHeight = 11f + titleLayout.height + 3f + metaLayout.height + 5f + bodyLayout.height + 11f
            ensureSpace(boxHeight + 8f)
            val c = requireCanvas()
            val rect = RectF(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY + boxHeight)
            c.drawRoundRect(rect, 8f, 8f, cardBgPaint)
            c.drawRoundRect(rect, 8f, 8f, cardStrokePaint)

            var innerY = cursorY + 9f
            drawLayout(titleLayout, MARGIN_H + 11f, innerY)
            innerY += titleLayout.height + 3f
            drawLayout(metaLayout, MARGIN_H + 11f, innerY)
            innerY += metaLayout.height + 5f
            drawLayout(bodyLayout, MARGIN_H + 11f, innerY)
            cursorY += boxHeight + 8f
        }

        fun drawMiniDayCard(header: String, meta: String, body: String) {
            val headerLayout = staticLayout(header, subHeadingPaint, CONTENT_WIDTH - 20)
            val metaLayout = staticLayout(meta, metaPaint, CONTENT_WIDTH - 20)
            val bodyLayout = staticLayout(body, bodyPaint, CONTENT_WIDTH - 20)
            val boxHeight = 10f + headerLayout.height + 3f + metaLayout.height + 4f + bodyLayout.height + 9f
            ensureSpace(boxHeight + 7f)
            val c = requireCanvas()
            val rect = RectF(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY + boxHeight)
            c.drawRoundRect(rect, 7f, 7f, cardStrokePaint)
            c.drawLine(MARGIN_H, cursorY + 4f, MARGIN_H, cursorY + boxHeight - 4f, goldPaint)

            var innerY = cursorY + 8f
            drawLayout(headerLayout, MARGIN_H + 10f, innerY)
            innerY += headerLayout.height + 3f
            drawLayout(metaLayout, MARGIN_H + 10f, innerY)
            innerY += metaLayout.height + 4f
            drawLayout(bodyLayout, MARGIN_H + 10f, innerY)
            cursorY += boxHeight + 7f
        }

        fun drawBooksCatalogColumns(entries: List<String>) {
            val columns = 3
            val rowsPerCol = (entries.size + columns - 1) / columns
            val colWidth = CONTENT_WIDTH.toFloat() / columns
            val rowHeight = 14.2f
            val totalHeight = rowsPerCol * rowHeight + 16f
            ensureSpace(totalHeight)
            val c = requireCanvas()

            val rect = RectF(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY + totalHeight)
            c.drawRoundRect(rect, 8f, 8f, cardBgPaint)
            c.drawRoundRect(rect, 8f, 8f, cardStrokePaint)

            val startY = cursorY + 18f
            for (col in 0 until columns) {
                val x = MARGIN_H + 10f + (col * colWidth)
                for (row in 0 until rowsPerCol) {
                    val idx = col * rowsPerCol + row
                    if (idx < entries.size) {
                        val y = startY + (row * rowHeight)
                        c.drawText(entries[idx], x, y, catalogPaint)
                    }
                }
            }
            cursorY += totalHeight + 10f
        }

        fun drawMonospaceBlock(raw: String) {
            val maxW = CONTENT_WIDTH.toFloat()
            val lineHeight = 9.8f
            raw.lines().forEach { rawLine ->
                val clean = rawLine.trimEnd('\r')
                if (clean.isEmpty()) {
                    ensureSpace(lineHeight)
                    cursorY += lineHeight
                } else {
                    var remaining = clean
                    while (remaining.isNotEmpty()) {
                        val count = monoPaint.breakText(remaining, true, maxW, null).coerceAtLeast(1)
                        val chunk = remaining.substring(0, count)
                        ensureSpace(lineHeight + 2f)
                        requireCanvas().drawText(chunk, MARGIN_H, cursorY + 8f, monoPaint)
                        cursorY += lineHeight
                        remaining = remaining.substring(count)
                    }
                }
            }
        }

        private fun staticLayout(text: CharSequence, paint: TextPaint, width: Int): StaticLayout {
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(1.5f, 1.10f)
                .setIncludePad(false)
                .build()
        }

        private fun drawLayout(layout: StaticLayout, x: Float, y: Float) {
            val c = requireCanvas()
            c.save()
            c.translate(x, y)
            layout.draw(c)
            c.restore()
        }
    }
}

package com.example.domain

import com.example.data.model.BibleBook
import java.text.Normalizer
import java.util.Locale

enum class BiblicalDivision(
    val id: String,
    val label: String,
    val shortLabel: String,
    val testament: String,
    val bookRange: IntRange
) {
    PENTATEUCO("PENTATEUCO", "Pentateuco (Torá)", "Pentateuco", "AT", 1..5),
    HISTORICOS("HISTORICOS", "Livros Históricos", "Históricos", "AT", 6..17),
    POETICOS("POETICOS", "Poéticos e Sabedoria", "Poéticos", "AT", 18..22),
    PROFETAS_MAIORES("PROFETAS_MAIORES", "Profetas Maiores", "Prof. Maiores", "AT", 23..27),
    PROFETAS_MENORES("PROFETAS_MENORES", "Profetas Menores", "Prof. Menores", "AT", 28..39),
    EVANGELHOS_ATOS("EVANGELHOS_ATOS", "Evangelhos e Atos", "Evangelhos/Atos", "NT", 40..44),
    CARTAS_PAULINAS("CARTAS_PAULINAS", "Cartas Paulinas", "Paulinas", "NT", 45..57),
    CARTAS_GERAIS_APOC("CARTAS_GERAIS_APOC", "Cartas Gerais e Apocalipse", "Gerais/Apoc.", "NT", 58..66);

    companion object {
        fun forBook(bookId: Int): BiblicalDivision =
            entries.firstOrNull { bookId in it.bookRange } ?: EVANGELHOS_ATOS
    }
}

data class BookStructureSection(
    val title: String,
    val chapterStart: Int,
    val chapterEnd: Int,
    val summary: String
) {
    val rangeLabel: String
        get() = if (chapterStart == chapterEnd) "Cap. $chapterStart" else "Caps. $chapterStart–$chapterEnd"
}

data class BookPanoramaEntry(
    val bookId: Int,
    val author: String,
    val dateRange: String,
    val audienceAndContext: String,
    val centralTheme: String,
    val keyWordOriginal: String,
    val keyVerseChapter: Int,
    val keyVerseNumber: Int,
    val keyVerseTextPt: String,
    val sections: List<BookStructureSection>
) {
    val division: BiblicalDivision
        get() = BiblicalDivision.forBook(bookId)
}

data class GospelParallelPassage(
    val bookId: Int,
    val bookAbbrev: String,
    val bookName: String,
    val chapter: Int,
    val verseStart: Int,
    val verseEnd: Int = verseStart
) {
    val label: String
        get() = if (verseStart == verseEnd) {
            "$bookAbbrev $chapter:$verseStart"
        } else {
            "$bookAbbrev $chapter:$verseStart-$verseEnd"
        }
}

data class GospelHarmonyEvent(
    val id: String,
    val periodLabel: String,
    val title: String,
    val summaryPt: String,
    val passages: List<GospelParallelPassage>
)

data class QuickReferenceTarget(
    val book: BibleBook,
    val chapter: Int,
    val verse: Int? = null
) {
    val displayLabel: String
        get() = if (verse != null) "${book.name} $chapter:$verse" else "${book.name} $chapter"
}

object BookPanoramaAndHarmonyCatalog {

    // Canonical verse counts for all 1,189 chapters across all 66 Bible books
    private val chapterVerseCountsByBook: Map<Int, IntArray> = mapOf(
        1 to intArrayOf(31,25,24,26,32,22,24,22,29,32,32,20,18,24,21,16,27,33,38,18,34,24,20,67,34,35,46,22,35,43,55,32,20,31,29,43,36,30,23,23,57,38,34,34,28,34,31,22,33,26),
        2 to intArrayOf(22,25,22,31,23,30,25,32,35,29,10,51,22,31,27,36,16,27,25,26,36,31,33,18,40,37,21,43,46,38,18,35,23,35,35,38,29,31,43,38),
        3 to intArrayOf(17,16,17,35,19,30,38,36,24,20,47,8,59,57,33,34,16,30,37,27,24,33,44,23,55,46,34),
        4 to intArrayOf(54,34,51,49,31,27,89,26,23,36,35,16,33,45,41,50,13,32,22,29,35,41,30,25,18,65,23,31,40,16,54,42,56,29,34,13),
        5 to intArrayOf(46,37,29,49,33,25,26,20,29,22,32,32,18,29,23,22,20,22,21,20,23,30,25,22,19,19,26,68,29,20,30,52,29,12),
        6 to intArrayOf(18,24,17,24,15,27,26,35,27,43,23,24,33,15,63,10,18,28,51,9,45,34,16,33),
        7 to intArrayOf(36,23,31,24,31,40,25,35,57,18,40,15,25,20,20,31,13,31,30,48,25),
        8 to intArrayOf(22,23,18,22),
        9 to intArrayOf(28,36,21,22,12,21,17,22,27,27,15,25,23,52,35,23,58,30,24,42,15,23,29,22,44,25,12,25,11,31,13),
        10 to intArrayOf(27,32,39,12,25,23,29,18,13,19,27,31,39,33,37,23,29,33,43,26,22,51,39,25),
        11 to intArrayOf(53,46,28,34,18,38,51,66,28,29,43,33,34,31,34,34,24,46,21,43,29,53),
        12 to intArrayOf(18,25,27,44,27,33,20,29,37,36,21,21,25,29,38,20,41,37,37,21,26,20,37,20,30),
        13 to intArrayOf(54,55,24,43,26,81,40,40,44,14,47,40,14,17,29,43,27,17,19,8,30,19,32,31,31,32,34,21,30),
        14 to intArrayOf(17,18,17,22,14,42,22,18,31,19,23,16,22,15,19,14,19,34,11,37,20,12,21,27,28,23,9,27,36,27,21,33,25,33,27,23),
        15 to intArrayOf(11,70,13,24,17,22,28,36,15,44),
        16 to intArrayOf(11,20,32,23,19,19,73,18,38,39,36,47,31),
        17 to intArrayOf(22,23,15,17,14,14,10,17,32,3),
        18 to intArrayOf(22,13,26,21,27,30,21,22,35,22,20,25,28,22,35,22,16,21,29,29,34,30,17,25,6,14,23,28,25,31,40,22,33,37,16,33,24,41,30,24,34,17),
        19 to intArrayOf(6,12,8,8,12,10,17,9,20,18,7,8,6,7,5,11,15,50,14,9,13,31,6,10,22,12,14,9,11,12,24,11,22,22,28,12,40,22,13,17,13,11,5,26,17,11,9,14,20,23,19,9,6,7,23,13,11,11,17,12,8,12,11,10,13,20,7,35,36,5,24,20,28,23,10,12,20,72,13,19,16,8,18,12,13,17,7,18,52,17,16,15,5,23,11,13,12,9,9,5,8,28,22,35,45,48,43,13,31,7,10,10,9,8,18,19,2,29,176,7,8,9,4,8,5,6,5,6,8,8,3,18,3,3,21,26,9,8,24,13,10,7,12,15,21,10,20,14,9,6),
        20 to intArrayOf(33,22,35,27,23,35,27,36,18,32,31,28,25,35,33,33,28,24,29,30,31,29,35,34,28,28,27,28,27,33,31),
        21 to intArrayOf(18,26,22,16,20,12,29,17,18,20,10,14),
        22 to intArrayOf(17,17,11,16,16,13,13,14),
        23 to intArrayOf(31,22,26,6,30,13,25,22,21,34,16,6,22,32,9,14,14,7,25,6,17,25,18,23,12,21,13,29,24,33,9,20,24,17,10,22,38,22,8,31,29,25,28,28,25,13,15,22,26,11,23,15,12,17,13,12,21,14,21,22,11,12,19,12,25,24),
        24 to intArrayOf(19,37,25,31,31,30,34,22,26,25,23,17,27,22,21,21,27,23,15,18,14,30,40,10,38,24,22,17,32,24,40,44,26,22,19,32,21,28,18,16,18,22,13,30,5,28,7,47,39,46,64,34),
        25 to intArrayOf(22,22,66,22,22),
        26 to intArrayOf(28,10,27,17,17,14,27,18,11,22,25,28,23,23,8,63,24,32,14,49,32,31,49,27,17,21,36,26,21,26,18,32,33,31,15,38,28,23,29,49,26,20,27,31,25,24,23,35),
        27 to intArrayOf(21,49,30,37,31,28,28,27,27,21,45,13),
        28 to intArrayOf(11,23,5,19,15,11,16,14,17,15,12,14,16,9),
        29 to intArrayOf(20,32,21),
        30 to intArrayOf(15,16,15,13,27,14,17,14,15),
        31 to intArrayOf(21),
        32 to intArrayOf(17,10,10,11),
        33 to intArrayOf(16,13,12,13,15,16,20),
        34 to intArrayOf(15,13,19),
        35 to intArrayOf(17,20,19),
        36 to intArrayOf(18,15,20),
        37 to intArrayOf(15,23),
        38 to intArrayOf(21,13,10,14,11,15,14,23,17,12,17,14,9,21),
        39 to intArrayOf(14,17,18,6),
        40 to intArrayOf(25,23,17,25,48,34,29,34,38,42,30,50,58,36,39,28,27,35,30,34,46,46,39,51,46,75,66,20),
        41 to intArrayOf(45,28,35,41,43,56,37,38,50,52,33,44,37,72,47,20),
        42 to intArrayOf(80,52,38,44,39,49,50,56,62,42,54,59,35,35,32,31,37,43,48,47,38,71,56,53),
        43 to intArrayOf(51,25,36,54,47,71,53,59,41,42,57,50,38,31,27,33,26,40,42,31,25),
        44 to intArrayOf(26,47,26,37,42,15,60,40,43,48,30,25,52,28,41,40,34,28,41,38,40,30,35,27,27,32,44,31),
        45 to intArrayOf(32,29,31,25,21,23,25,39,33,21,36,21,14,23,33,27),
        46 to intArrayOf(31,16,23,21,13,20,40,13,27,33,34,31,13,40,58,24),
        47 to intArrayOf(24,17,18,18,21,18,16,24,15,18,33,21,14),
        48 to intArrayOf(24,21,29,31,26,18),
        49 to intArrayOf(23,22,21,32,33,24),
        50 to intArrayOf(30,30,21,23),
        51 to intArrayOf(29,23,25,18),
        52 to intArrayOf(10,20,13,18,28),
        53 to intArrayOf(12,17,18),
        54 to intArrayOf(20,15,16,16,25,21),
        55 to intArrayOf(18,26,17,22),
        56 to intArrayOf(16,15,15),
        57 to intArrayOf(25),
        58 to intArrayOf(14,18,19,16,14,20,28,13,28,39,40,29,25),
        59 to intArrayOf(27,26,18,17,20),
        60 to intArrayOf(25,25,22,19,14),
        61 to intArrayOf(21,22,18),
        62 to intArrayOf(10,29,24,21,21),
        63 to intArrayOf(13),
        64 to intArrayOf(14),
        65 to intArrayOf(25),
        66 to intArrayOf(20,29,22,11,14,17,17,13,21,11,19,17,18,20,8,21,18,24,21,15,27,21)
    )

    fun getCanonicalVerseCount(bookId: Int, chapter: Int): Int {
        val counts = chapterVerseCountsByBook[bookId] ?: return 30
        val idx = (chapter - 1).coerceIn(0, counts.lastIndex)
        return counts[idx]
    }

    private fun normalizeToken(raw: String): String {
        val nfd = Normalizer.normalize(raw.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return nfd.replace(Regex("[\\p{InCombiningDiacriticalMarks}]"), "")
    }

    /**
     * Parses a quick reference typed by the user in the search bar (e.g., "Jo 3:16", "Sl 23", "1Co 13:4", "Romanos 8 28").
     */
    fun parseQuickReference(rawQuery: String, books: List<BibleBook>): QuickReferenceTarget? {
        val cleaned = rawQuery.trim()
        if (cleaned.length < 2) return null
        val match = Regex("^([1-3]?\\s*[A-Za-zÀ-ÿ]+)\\.?\\s+(\\d{1,3})(?:\\s*[:.,\\s]\\s*(\\d{1,3}))?$")
            .find(cleaned) ?: return null

        val bookToken = normalizeToken(match.groupValues[1]).replace(" ", "")
        val chapterRaw = match.groupValues[2].toIntOrNull() ?: return null
        val verseRaw = match.groupValues[3].takeIf { it.isNotBlank() }?.toIntOrNull()

        val matchedBook = books.firstOrNull { b ->
            normalizeToken(b.abbreviation).replace(" ", "") == bookToken ||
                normalizeToken(b.name).replace(" ", "") == bookToken
        } ?: books.firstOrNull { b ->
            normalizeToken(b.name).replace(" ", "").startsWith(bookToken) ||
                normalizeToken(b.abbreviation).replace(" ", "").startsWith(bookToken)
        } ?: return null

        val validChapter = chapterRaw.coerceIn(1, matchedBook.chapterCount)
        val maxVerse = getCanonicalVerseCount(matchedBook.id, validChapter)
        val validVerse = verseRaw?.coerceIn(1, maxVerse)
        return QuickReferenceTarget(book = matchedBook, chapter = validChapter, verse = validVerse)
    }

    // Complete Exegetical Panorama for all 66 Bible books
    private val panoramasByBookId: Map<Int, BookPanoramaEntry> = listOf(
        BookPanoramaEntry(
            bookId = 1,
            author = "Moisés",
            dateRange = "c. 1446–1406 a.C.",
            audienceAndContext = "Povo de Israel liberto do Egito, preparando-se para conhecer suas origens e a aliança patriarcal.",
            centralTheme = "A soberania do Deus Criador na criação, queda e eleição pactual da família de Abraão.",
            keyWordOriginal = "Bereshit (בְּרֵאשִׁית · H7225 — No princípio) / Berit (בְּרִית · H1285 — Aliança)",
            keyVerseChapter = 1,
            keyVerseNumber = 1,
            keyVerseTextPt = "No princípio criou Deus os céus e a terra.",
            sections = listOf(
                BookStructureSection("História Primordial: Criação, Queda e Dilúvio", 1, 11, "Origem do cosmos, entrada do pecado, juízo das águas e dispersão em Babel."),
                BookStructureSection("Ciclo de Abraão: Chamado e Aliança da Promessa", 12, 25, "Justificação pela fé, promessa da semente e prova de Moriah."),
                BookStructureSection("Ciclo de Isaque e Jacó: O Nascimento das 12 Tribos", 26, 36, "A graça soberana que transforma Jacó em Israel."),
                BookStructureSection("Ciclo de José: Providência Divina no Egito", 37, 50, "Preservação da família da aliança para cumprir o plano redentor.")
            )
        ),
        BookPanoramaEntry(
            bookId = 2,
            author = "Moisés",
            dateRange = "c. 1446–1406 a.C.",
            audienceAndContext = "Israel no deserto do Sinai após a libertação da escravidão egípcia.",
            centralTheme = "Redenção pelo sangue do Cordeiro, aliança no Sinai e habitação da glória de YHWH no Tabernáculo.",
            keyWordOriginal = "Ga'al (גָּאַל · H1350 — Redimir) / Kavod (כָּבוֹד · H3519 — Glória)",
            keyVerseChapter = 3,
            keyVerseNumber = 14,
            keyVerseTextPt = "Disse Deus a Moisés: EU SOU O QUE SOU.",
            sections = listOf(
                BookStructureSection("Libertação do Egito e a Páscoa", 1, 18, "Chamado de Moisés, as dez pragas, a Páscoa e a travessia do Mar Vermelho."),
                BookStructureSection("A Aliança e a Lei no Monte Sinai", 19, 24, "O Decálogo e o Livro da Aliança selados com sangue."),
                BookStructureSection("O Projeto e a Construção do Tabernáculo", 25, 40, "Santuário terrestre onde a Shekinah de Deus habita no meio do Seu povo.")
            )
        ),
        BookPanoramaEntry(
            bookId = 3,
            author = "Moisés",
            dateRange = "c. 1445–1406 a.C.",
            audienceAndContext = "Nação sacerdotal acampada no Sinai recebendo instruções de culto e santidade.",
            centralTheme = "A santidade de Deus exigindo expiação pelo sangue e pureza ética de Seu povo.",
            keyWordOriginal = "Qadosh (קָדוֹשׁ · H6918 — Santo) / Kipper (כָּפַר · H3722 — Fazer expiação)",
            keyVerseChapter = 19,
            keyVerseNumber = 2,
            keyVerseTextPt = "Santos sereis, porque eu, o SENHOR vosso Deus, sou santo.",
            sections = listOf(
                BookStructureSection("As Cinco Ofertas e o Sacerdócio Aarônico", 1, 10, "Holocausto, manjares, paz, pecado e culpa, e consagração dos sacerdotes."),
                BookStructureSection("Leis de Pureza e o Dia da Expiação (Yom Kippur)", 11, 16, "Distinção entre puro e impuro, culminando na expiação nacional no Santo dos Santos."),
                BookStructureSection("O Código de Santidade e as Festas do SENHOR", 17, 27, "Ética da santidade no cotidiano, calendário litúrgico e bênçãos/votos.")
            )
        ),
        BookPanoramaEntry(
            bookId = 4,
            author = "Moisés",
            dateRange = "c. 1406 a.C.",
            audienceAndContext = "Segunda geração do Êxodo nas campinas de Moabe às portas de Canaã.",
            centralTheme = "A fidelidade de Deus no deserto apesar da murmuração e incredulidade humana.",
            keyWordOriginal = "Bamidbar (בְּמִדְבַּר · H4057 — No deserto)",
            keyVerseChapter = 6,
            keyVerseNumber = 24,
            keyVerseTextPt = "O SENHOR te abençoe e te guarde; o SENHOR faça resplandecer o seu rosto sobre ti.",
            sections = listOf(
                BookStructureSection("Censo e Ordem do Acampamento no Sinai", 1, 10, "Organização das tribos e dos levitas ao redor do Tabernáculo."),
                BookStructureSection("Revolta em Cades-Barneia e 38 Anos no Deserto", 11, 21, "Incredulidade dos espias, juízo da primeira geração e a serpente de bronze."),
                BookStructureSection("Preparação da Nova Geração nas Campinas de Moabe", 22, 36, "Oráculos de Balaão, novo censo e instruções para a herança da terra.")
            )
        ),
        BookPanoramaEntry(
            bookId = 5,
            author = "Moisés",
            dateRange = "c. 1406 a.C.",
            audienceAndContext = "Nova geração de Israel prestes a cruzar o Jordão sob a liderança de Josué.",
            centralTheme = "Renovação da aliança: amar e obedecer a YHWH de todo o coração na terra prometida.",
            keyWordOriginal = "Shema (שְׁמַע · H8085 — Ouve) / Ahav (אָהַב · H0157 — Amar)",
            keyVerseChapter = 6,
            keyVerseNumber = 4,
            keyVerseTextPt = "Ouve, Israel, o SENHOR nosso Deus é o único SENHOR.",
            sections = listOf(
                BookStructureSection("Primeiro Discurso: Memória da Fidelidade de Deus", 1, 4, "Revisão histórica desde Horebe até Moabe."),
                BookStructureSection("Segundo Discurso: O Shemá e as Estipulações da Aliança", 5, 26, "Exposição do Decálogo, culto centralizado e justiça comunitária."),
                BookStructureSection("Terceiro Discurso: Bênçãos, Maldições e Sucessão", 27, 34, "Escolha entre vida e morte, cântico de Moisés e transição para Josué.")
            )
        ),
        BookPanoramaEntry(
            bookId = 6,
            author = "Josué",
            dateRange = "c. 1390–1375 a.C.",
            audienceAndContext = "Tribos de Israel estabelecendo-se em Canaã após o cumprimento da promessa a Abraão.",
            centralTheme = "A fidelidade de YHWH em conceder a terra prometida e o chamado à coragem e obediência.",
            keyWordOriginal = "Chazaq (חָזַק · H2388 — Sê forte) / Nachalah (נַחֲלָה · H5159 — Herança)",
            keyVerseChapter = 1,
            keyVerseNumber = 9,
            keyVerseTextPt = "Não to mandei eu? Esforça-te, e tem bom ânimo; não pasmes, nem te espantes.",
            sections = listOf(
                BookStructureSection("Travessia do Jordão e Conquista da Terra", 1, 12, "Queda de Jericó, campanhas do sul e do norte sob o comando do Senhor."),
                BookStructureSection("Repartição da Herança Tribal e Cidades de Refúgio", 13, 21, "Distribuição territorial às 12 tribos e cidades levíticas."),
                BookStructureSection("Renovação da Aliança em Siquém", 22, 24, "Discurso final de Josué: 'Eu e a minha casa serviremos ao SENHOR'.")
            )
        ),
        BookPanoramaEntry(
            bookId = 7,
            author = "Tradição profética (Samuel)",
            dateRange = "c. 1050–1000 a.C.",
            audienceAndContext = "Israel refletindo sobre o caos espiritual do período pré-monárquico.",
            centralTheme = "O ciclo de apostasia, opressão, clamor e livramento pela graça de Deus.",
            keyWordOriginal = "Shaphat (שָׁפַט · H8199 — Julgar / Libertar)",
            keyVerseChapter = 21,
            keyVerseNumber = 25,
            keyVerseTextPt = "Naqueles dias não havia rei em Israel; porém cada um fazia o que parecia reto aos seus olhos.",
            sections = listOf(
                BookStructureSection("Conquista Incompleta e Raízes da Apostasia", 1, 3, "Fracasso em expulsar a idolatria cananeia."),
                BookStructureSection("Ciclos dos Juízes Libertadores", 4, 16, "Débora, Gideão, Jefté e Sansão usados apesar de suas fragilidades."),
                BookStructureSection("Colapso Moral e Religioso das Tribos", 17, 21, "Idolatria de Mica e guerra civil em Gibeá demonstrando a necessidade de um Rei justo.")
            )
        ),
        BookPanoramaEntry(
            bookId = 8,
            author = "Tradição profética (Samuel)",
            dateRange = "c. 1010–970 a.C.",
            audienceAndContext = "Israel no início da dinastia davídica, celebrando a providência divina na linhagem real.",
            centralTheme = "O amor leal (Chesed) e a redenção pelo Parente Resgatador (Go'el), preparando a genealogia de Davi e do Messias.",
            keyWordOriginal = "Go'el (גֹּאֵל · H1350 — Resgatador) / Chesed (חֶסֶד · H2617 — Bondade fiel)",
            keyVerseChapter = 1,
            keyVerseNumber = 16,
            keyVerseTextPt = "Para onde quer que tu fores, irei eu... o teu povo é o meu povo, o teu Deus é o meu Deus.",
            sections = listOf(
                BookStructureSection("Fidelidade de Rute no Retorno a Belém", 1, 1, "Aliança de amor entre Rute e Noemi em meio ao luto."),
                BookStructureSection("Graça nos Campos de Boaz", 2, 3, "Providência e proteção sob as asas do Deus de Israel."),
                BookStructureSection("Redenção na Porta da Cidade e Linhagem de Davi", 4, 4, "Boaz assume o resgate e nasce Obede, avô do rei Davi.")
            )
        ),
        BookPanoramaEntry(
            bookId = 9,
            author = "Samuel, Gade e Natã",
            dateRange = "c. 930 a.C.",
            audienceAndContext = "Israel na transição da teocracia tribal para a monarquia.",
            centralTheme = "Deus exalta os humildes e escolhe um rei segundo o Seu coração, rejeitando a soberba.",
            keyWordOriginal = "Mashach (מָשַׁח · H4886 — Ungir) / Levav (לֵבָב · H3824 — Coração)",
            keyVerseChapter = 16,
            keyVerseNumber = 7,
            keyVerseTextPt = "O homem vê o que está diante dos olhos, porém o SENHOR olha para o coração.",
            sections = listOf(
                BookStructureSection("Samuel: O Último Juiz e Profeta da Transição", 1, 7, "Oração de Ana, chamado de Samuel e vitória em Ebenézer."),
                BookStructureSection("Ascensão e Rejeição do Rei Saul", 8, 15, "Pedido por um rei humano e desobediência de Saul."),
                BookStructureSection("Unção de Davi e Preparação no Exílio", 16, 31, "Davi e Golias, aliança com Jônatas e perseverança até a morte de Saul.")
            )
        ),
        BookPanoramaEntry(
            bookId = 10,
            author = "Gade, Natã e cronistas reais",
            dateRange = "c. 930 a.C.",
            audienceAndContext = "Povo da aliança contemplando o reinado de Davi e a promessa do trono eterno.",
            centralTheme = "A Aliança Davídica: a promessa de um Reino e Descendente eterno, mesmo diante da falha humana e disciplina.",
            keyWordOriginal = "Mamlakah (מַמְלָכָה · H4467 — Reino) / Berit Olam (Aliança Eterna)",
            keyVerseChapter = 7,
            keyVerseNumber = 16,
            keyVerseTextPt = "Porém a tua casa e o teu reino serão firmados para sempre diante de ti; teu trono será firme para sempre.",
            sections = listOf(
                BookStructureSection("Unificação do Reino e a Aliança Davídica", 1, 10, "Conquista de Jerusalém, transporte da Arca e a grande promessa de 2Sm 7."),
                BookStructureSection("Queda, Arrependimento e Consequências Familiares", 11, 20, "Pecado com Bate-Seba, confronto de Natã e revolta de Absalão."),
                BookStructureSection("Epílogo Teológico: Cânticos e Últimas Palavras de Davi", 21, 24, "Salmo de livramento, valentes de Davi e o altar na eira de Araúna.")
            )
        ),
        BookPanoramaEntry(
            bookId = 11,
            author = "Tradição profética (Jeremias / cronistas)",
            dateRange = "c. 560–540 a.C.",
            audienceAndContext = "Exilados de Judá avaliando a glória do Templo de Salomão e as causas do cativeiro.",
            centralTheme = "A fidelidade à aliança traz sabedoria e bênção; a idolatria divide o reino, mas YHWH preserva Seu remanescente profético.",
            keyWordOriginal = "Chokmah (חָכְמָה · H2451 — Sabedoria) / Bayit (בַּיִת · H1004 — Casa/Templo)",
            keyVerseChapter = 18,
            keyVerseNumber = 21,
            keyVerseTextPt = "Se o SENHOR é Deus, segui-o; e se Baal, segui-o.",
            sections = listOf(
                BookStructureSection("Reinado de Salomão e Dedicação do Templo", 1, 11, "Sabedoria, construção do Templo e declínio por alianças idólatras."),
                BookStructureSection("Cisma do Reino: Israel (Norte) e Judá (Sul)", 12, 16, "Idolatria de Jeroboão e instabilidade dinástica."),
                BookStructureSection("Ministério Profético de Elias contra o Baalim", 17, 22, "Confronto no Monte Carmelo e a voz mansa e delicada em Horebe.")
            )
        ),
        BookPanoramaEntry(
            bookId = 12,
            author = "Tradição profética (Jeremias / cronistas)",
            dateRange = "c. 560–540 a.C.",
            audienceAndContext = "Comunidade exílica compreendendo o juízo justo de Deus sobre Samaria e Jerusalém.",
            centralTheme = "O cumprimento da palavra profética: juízo sobre a apostasia persistente e esperança na preservação da linha davídica.",
            keyWordOriginal = "Davar YHWH (דְּבַר־יְהוָה · H1697 — Palavra do SENHOR)",
            keyVerseChapter = 17,
            keyVerseNumber = 13,
            keyVerseTextPt = "O SENHOR advertiu a Israel e a Judá, pelo ministério de todos os profetas e de todos os videntes, dizendo: Voltai de vossos maus caminhos.",
            sections = listOf(
                BookStructureSection("Ministério de Eliseu e Sinais da Graça", 1, 8, "Sucessão de Elias, milagres de provisão e cura de Naamã."),
                BookStructureSection("Declínio e Queda do Reino do Norte (Assíria, 722 a.C.)", 9, 17, "Revolução de Jeú e exílio de Israel por rejeitar a aliança."),
                BookStructureSection("Reavivamentos de Ezequias e Josias e o Exílio Babilônico", 18, 25, "Reformas em Judá, descoberta do Livro da Lei e queda de Jerusalém em 586 a.C.")
            )
        ),
        BookPanoramaEntry(
            bookId = 13,
            author = "Esdras (o Cronista)",
            dateRange = "c. 450–425 a.C.",
            audienceAndContext = "Comunidade pós-exílica reconstruindo sua identidade em torno do Templo e da promessa davídica.",
            centralTheme = "A continuidade da aliança desde Adão até Davi e a centralidade da adoração e da Arca no reino de Deus.",
            keyWordOriginal = "Darash (דָּרַשׁ · H1875 — Buscar ao SENHOR)",
            keyVerseChapter = 29,
            keyVerseNumber = 11,
            keyVerseTextPt = "Tua é, SENHOR, a magnificência, e o poder, e a honra, e a vitória, e a majestade.",
            sections = listOf(
                BookStructureSection("Genealogias da Aliança: De Adão às Doze Tribos", 1, 9, "Raízes históricas e sacerdotais do povo de Deus."),
                BookStructureSection("Reinado de Davi e a Centralidade da Arca", 10, 21, "Conquista de Sião, aliança eterna e cânticos de louvor."),
                BookStructureSection("Organização Litúrgica e Preparativos para o Templo", 22, 29, "Ordens dos levitas, músicos, ofertas voluntárias e transição para Salomão.")
            )
        ),
        BookPanoramaEntry(
            bookId = 14,
            author = "Esdras (o Cronista)",
            dateRange = "c. 450–425 a.C.",
            audienceAndContext = "Judá pós-exílico chamado a buscar a face de Deus em humildade e fidelidade ao culto do Templo.",
            centralTheme = "O verdadeiro avivamento nasce da humildade, oração, retorno à Palavra e restauração da adoração no Templo.",
            keyWordOriginal = "Kana (כָּנַע · H3665 — Humilhar-se) / Shalom (שָׁלוֹם · H7965)",
            keyVerseChapter = 7,
            keyVerseNumber = 14,
            keyVerseTextPt = "E se o meu povo, que se chama pelo meu nome, se humilhar, e orar, e buscar a minha face... então eu ouvirei dos céus.",
            sections = listOf(
                BookStructureSection("Salomão e a Glória do Templo em Jerusalém", 1, 9, "Construção, consagração e resposta divina com fogo e glória."),
                BookStructureSection("Reis de Judá: Ciclos de Reforma e Apostasia", 10, 36, "Destaque para os avivamentos de Asa, Josafá, Ezequias e Josias, até o decreto de Ciro.")
            )
        ),
        BookPanoramaEntry(
            bookId = 15,
            author = "Esdras",
            dateRange = "c. 440 a.C.",
            audienceAndContext = "Remanescente que retornou da Babilônia para reedificar o altar, o Templo e a vida sob a Torá.",
            centralTheme = "A fidelidade de Deus em restaurar Seu povo do exílio pelo poder de Sua Palavra e do Espírito.",
            keyWordOriginal = "Banah (בָּנָה · H1129 — Reedificar) / Torah (תּוֹרָה · H8451 — Lei/Instrução)",
            keyVerseChapter = 7,
            keyVerseNumber = 10,
            keyVerseTextPt = "Porque Esdras tinha preparado o seu coração para buscar a lei do SENHOR e para a cumprir, e para ensinar em Israel.",
            sections = listOf(
                BookStructureSection("Primeiro Retorno com Zorobabel e Reedificação do Templo", 1, 6, "Decreto de Ciro, reconstrução do altar, vitória sobre a oposição e celebração da Páscoa."),
                BookStructureSection("Segundo Retorno com Esdras e Reforma Espiritual", 7, 10, "Ensino da Lei, oração penitencial e purificação da comunidade.")
            )
        ),
        BookPanoramaEntry(
            bookId = 16,
            author = "Neemias (compilado com Esdras)",
            dateRange = "c. 430–420 a.C.",
            audienceAndContext = "Comunidade de Jerusalém reconstruindo os muros físicos e espirituais da cidade santa.",
            centralTheme = "Oração constante, liderança corajosa e renovação da aliança diante da leitura pública da Escritura.",
            keyWordOriginal = "Chomah (חוֹמָה · H2346 — Muro) / Zakar (זָכַר · H2142 — Lembra-te)",
            keyVerseChapter = 8,
            keyVerseNumber = 10,
            keyVerseTextPt = "Não vos entristeçais; porque a alegria do SENHOR é a vossa força.",
            sections = listOf(
                BookStructureSection("Reconstrução dos Muros de Jerusalém em 52 Dias", 1, 7, "Oração de Neemias, superação das ameaças externas e justiça interna."),
                BookStructureSection("Leitura da Lei por Esdras e Renovação da Aliança", 8, 10, "Grande avivamento na Praça das Águas, confissão nacional e pacto assinado."),
                BookStructureSection("Dedicação dos Muros e Reformas Finais", 11, 13, "Repovoamento de Jerusalém, coros de ação de graças e zelo pelo sábado e pelo Templo.")
            )
        ),
        BookPanoramaEntry(
            bookId = 17,
            author = "Autor judeu persa (associado a Mardoqueu)",
            dateRange = "c. 465–435 a.C.",
            audienceAndContext = "Judeus na diáspora persa enfrentando ameaças de extermínio.",
            centralTheme = "A providência invisível de Deus que reverte o decreto de morte em livramento para o Seu povo.",
            keyWordOriginal = "Haphak (הָפַךְ · H2015 — Reverter/Transformar)",
            keyVerseChapter = 4,
            keyVerseNumber = 14,
            keyVerseTextPt = "E quem sabe se para tal tempo como este chegaste a este reino?",
            sections = listOf(
                BookStructureSection("Ascensão de Ester e a Conspiração de Hamã", 1, 5, "Elevação providencial de Ester e intercessão com jejum."),
                BookStructureSection("A Grande Reversão e a Instituição de Purim", 6, 10, "Queda de Hamã, vitória dos judeus e memória perpétua do livramento.")
            )
        ),
        BookPanoramaEntry(
            bookId = 18,
            author = "Desconhecido (tradição sapiencial antiga)",
            dateRange = "Contexto patriarcal (c. 2000–1500 a.C.)",
            audienceAndContext = "Adoradores que enfrentam o mistério do sofrimento do justo sob a soberania de Deus.",
            centralTheme = "A sabedoria e soberania insondáveis de Deus no sofrimento do justo e a fé que adora sem barganha.",
            keyWordOriginal = "Chokmah (חָכְמָה · H2451 — Sabedoria) / Go'el (גֹּאֵל · H1350 — Redentor)",
            keyVerseChapter = 19,
            keyVerseNumber = 25,
            keyVerseTextPt = "Porque eu sei que o meu Redentor vive, e que por fim se levantará sobre a terra.",
            sections = listOf(
                BookStructureSection("Prólogo no Céu e na Terra: A Prova de Jó", 1, 2, "Integridade de Jó diante da perda total."),
                BookStructureSection("Três Ciclos de Debates com os Amigos e oHino à Sabedoria", 3, 31, "Insuficiência da teologia retributiva rígida e clamor de Jó por um Mediador."),
                BookStructureSection("Discursos de Eliú e Resposta de YHWH do Redemoinho", 32, 42, "Revelação da majestade do Criador, arrependimento reverente e restauração em dobro.")
            )
        ),
        BookPanoramaEntry(
            bookId = 19,
            author = "Davi, Asafe, Filhos de Corá, Salomão, Moisés e outros",
            dateRange = "c. 1440–450 a.C.",
            audienceAndContext = "Hinário e livro de orações do Templo e de toda a comunidade da fé.",
            centralTheme = "Louvor, lamento, confiança e esperança messiânica diante do Rei eterno em todas as estações da alma.",
            keyWordOriginal = "Tehillim (תְּהִלִּים · H8416 — Louvores) / Chesed (חֶסֶד · H2617)",
            keyVerseChapter = 23,
            keyVerseNumber = 1,
            keyVerseTextPt = "O SENHOR é o meu pastor, nada me faltará.",
            sections = listOf(
                BookStructureSection("Livro I (Sl 1–41): O Homem Bem-Aventurado e o Rei Ungido", 1, 41, "Salmos majoritariamente davídicos de confiança, lamento e profecia messiânica."),
                BookStructureSection("Livro II e III (Sl 42–89): Anseio pelo Santuário e Crise da Aliança", 42, 89, "Salmos de Corá e Asafe exaltando o governo universal de Deus."),
                BookStructureSection("Livro IV e V (Sl 90–150): YHWH Reina e o Grande Hallel Final", 90, 150, "Cânticos de romagem, exaltação da Torá (Sl 119) e sinfonia cósmica de louvor.")
            )
        ),
        BookPanoramaEntry(
            bookId = 20,
            author = "Salomão, Agur e Lemuel",
            dateRange = "c. 970–700 a.C.",
            audienceAndContext = "Jovens, líderes e discípulos buscando viver com discernimento prático diante de Deus.",
            centralTheme = "O temor do SENHOR é o princípio da sabedoria aplicada à língua, ao trabalho, à família e à justiça.",
            keyWordOriginal = "Yir'at YHWH (יִרְאַת יְהוָה · H3374 — Temor do SENHOR)",
            keyVerseChapter = 1,
            keyVerseNumber = 7,
            keyVerseTextPt = "O temor do SENHOR é o princípio do conhecimento; os loucos desprezam a sabedoria e a instrução.",
            sections = listOf(
                BookStructureSection("Discursos Paternos e o Chamado da Senhora Sabedoria", 1, 9, "Contraste entre o caminho da Sabedoria e a sedução da insensatez."),
                BookStructureSection("Coleções de Provérbios de Salomão e dos Sábios", 10, 29, "Sentenças éticas sobre integridade, humildade, diligência e retidão."),
                BookStructureSection("Palavras de Agur, Lemuel e o Poema da Mulher Virtuosa", 30, 31, "Sabedoria humilde, justiça real e a sabedoria encarnada no lar.")
            )
        ),
        BookPanoramaEntry(
            bookId = 21,
            author = "Qohelet (tradicionalmente Salomão)",
            dateRange = "c. 935 a.C.",
            audienceAndContext = "Pessoas confrontadas com a brevidade e os enigmas da vida 'debaixo do sol'.",
            centralTheme = "Sem Deus, toda conquista terrena é sopro passageiro (Hevel); a verdadeira plenitude está em temer a Deus.",
            keyWordOriginal = "Hevel (הֶבֶל · H1892 — Sopro / Vaidade / Efemeridade)",
            keyVerseChapter = 12,
            keyVerseNumber = 13,
            keyVerseTextPt = "De tudo o que se tem ouvido, o fim é: Teme a Deus, e guarda os seus mandamentos; porque isto é o dever de todo o homem.",
            sections = listOf(
                BookStructureSection("Investigação da Vida 'Debaixo do Sol'", 1, 6, "Limites do prazer, das riquezas, do trabalho e do tempo humano."),
                BookStructureSection("Sabedoria Prática Diante do Mistério e da Eternidade", 7, 12, "Gratidão pelas dádivas diárias e lembrança do Criador antes do juízo final.")
            )
        ),
        BookPanoramaEntry(
            bookId = 22,
            author = "Salomão",
            dateRange = "c. 965 a.C.",
            audienceAndContext = "Povo da aliança celebrando a beleza e a pureza do amor conjugal instituído pelo Criador.",
            centralTheme = "A força inabalável do amor pactual, reflexo da comunhão íntima entre o Rei e sua amada.",
            keyWordOriginal = "Ahavah (אַהֲבָה · H0160 — Amor) / Dod (דּוֹד · H1730 — Amado)",
            keyVerseChapter = 8,
            keyVerseNumber = 6,
            keyVerseTextPt = "Põe-me como selo sobre o teu coração... porque o amor é forte como a morte.",
            sections = listOf(
                BookStructureSection("Anseio, Encontro e Cortejo Real", 1, 3, "Deleite mútuo e celebração das bodas."),
                BookStructureSection("União, Busca e Selo Indestrutível do Amor", 4, 8, "Jardim fechado, superação da ausência e chama que as muitas águas não apagam.")
            )
        ),
        BookPanoramaEntry(
            bookId = 23,
            author = "Isaías, filho de Amoz",
            dateRange = "c. 740–681 a.C.",
            audienceAndContext = "Judá diante da crise assíria e, profeticamente, os cativos na Babilônia aguardando a redenção messiânica.",
            centralTheme = "O Santo de Israel julga a soberba humana e envia o Emanuel e Servo Sofredor para inaugurar novos céus e nova terra.",
            keyWordOriginal = "Qadosh Yisrael (O Santo de Israel) / Yeshuah (יְשׁוּעָה · H3444 — Salvação)",
            keyVerseChapter = 53,
            keyVerseNumber = 5,
            keyVerseTextPt = "Mas ele foi ferido por causa das nossas transgressões, e moído por causa das nossas iniquidades; o castigo que nos traz a paz estava sobre ele.",
            sections = listOf(
                BookStructureSection("Livro do Juízo e das Promessas do Emanuel", 1, 35, "Visão do trono (Is 6), profecias do Filho real (Is 7–11), oráculos às nações e apocalipse de Isaías."),
                BookStructureSection("Interlúdio Histórico: Ezequias e o Livramento de Jerusalém", 36, 39, "Senaqueribe derrotado e prenúncio do exílio babilônico."),
                BookStructureSection("Livro da Consolação, os Cânticos do Servo e a Nova Criação", 40, 66, "Incomparabilidade de YHWH, expiação substitutiva do Servo (Is 53) e glória futura de Sião.")
            )
        ),
        BookPanoramaEntry(
            bookId = 24,
            author = "Jeremias (secretariado por Baruque)",
            dateRange = "c. 627–580 a.C.",
            audienceAndContext = "Últimas décadas de Judá antes e durante a destruição de Jerusalém pela Babilônia.",
            centralTheme = "O juízo inevitável sobre a falsa religião e a promessa da Nova Aliança gravada no coração.",
            keyWordOriginal = "Shuv (שׁוּב · H7725 — Voltar/Converter-se) / Berit Chadashah (Nova Aliança)",
            keyVerseChapter = 31,
            keyVerseNumber = 33,
            keyVerseTextPt = "Porei a minha lei no seu interior, e a escreverei no seu coração; e eu serei o seu Deus e eles serão o meu povo.",
            sections = listOf(
                BookStructureSection("Vocação de Jeremias e Profecias de Advertência a Judá", 1, 29, "Denúncia da idolatria, sermão do Templo, parábola do oleiro e carta aos exilados."),
                BookStructureSection("O Livro da Consolação e a Promessa da Nova Aliança", 30, 33, "Restauração futura, perdão dos pecados e renovação interior."),
                BookStructureSection("Queda de Jerusalém e Oráculos às Nações", 34, 52, "Cerco babilônico, ministério ao remanescente e soberania de Deus sobre Babilônia.")
            )
        ),
        BookPanoramaEntry(
            bookId = 25,
            author = "Jeremias",
            dateRange = "c. 586 a.C.",
            audienceAndContext = "Sobreviventes do cerco e destruição de Jerusalém lamentando as ruínas do Templo.",
            centralTheme = "Em meio à dor mais profunda do juízo, as misericórdias e a fidelidade do SENHOR renovam-se a cada manhã.",
            keyWordOriginal = "Emunah (אֱמוּנָה · H0530 — Fidelidade) / Rachamim (רַחֲמִים · H7356 — Compaixões)",
            keyVerseChapter = 3,
            keyVerseNumber = 22,
            keyVerseTextPt = "As misericórdias do SENHOR são a causa de não sermos consumidos, porque as suas compaixões não têm fim.",
            sections = listOf(
                BookStructureSection("Primeiro e Segundo Poemas Acrósticos: Desolação de Sião", 1, 2, "A cidade solitária e a justa ira do Senhor."),
                BookStructureSection("Terceiro Poema (Centro Teológico): Esperança na Fidelidade Divina", 3, 3, "Do abismo da aflição à confiança na bondade fiel de YHWH."),
                BookStructureSection("Quarto e Quinto Poemas: Confissão e Súplica por Restauração", 4, 5, "Clamor final: 'Converte-nos a ti, SENHOR, e seremos convertidos'.")
            )
        ),
        BookPanoramaEntry(
            bookId = 26,
            author = "Ezequiel, filho de Buzi",
            dateRange = "c. 593–571 a.C.",
            audienceAndContext = "Exilados judeus junto ao rio Quebar na Babilônia.",
            centralTheme = "A glória do SENHOR que se retira do templo profanado, regenera Seu povo com um coração novo e retorna para habitar para sempre.",
            keyWordOriginal = "Kavod YHWH (Glória do SENHOR) / Ruach (רוּחַ · H7307 — Espírito)",
            keyVerseChapter = 36,
            keyVerseNumber = 26,
            keyVerseTextPt = "E dar-vos-ei um coração novo, e porei dentro de vós um espírito novo; e tirarei da vossa carne o coração de pedra.",
            sections = listOf(
                BookStructureSection("Chamado na Visão da Carruagem e Juízo sobre Jerusalém", 1, 24, "A sentinela de Israel, sinais proféticos e saída da glória do Templo."),
                BookStructureSection("Oráculos de Juízo contra as Nações Vizinhas", 25, 32, "Soberania universal de YHWH sobre Tiro, Sidom e Egito."),
                BookStructureSection("Restauração de Israel, Vale de Ossos Secos e Novo Templo", 33, 48, "O Bom Pastor (Ez 34), novo coração (Ez 36), ressurreição nacional (Ez 37) e ”O SENHOR Está Ali“ (YHWH Shammah).")
            )
        ),
        BookPanoramaEntry(
            bookId = 27,
            author = "Daniel",
            dateRange = "c. 605–536 a.C.",
            audienceAndContext = "Judeus no exílio babilônico e persa sob impérios mundiais sucessivos.",
            centralTheme = "O Deus Altíssimo domina sobre os reinos dos homens e estabelecerá o Reino eterno do Filho do Homem.",
            keyWordOriginal = "Malkut (מַלְכוּת · H4437 — Reino) / Bar Enash (Filho do Homem)",
            keyVerseChapter = 2,
            keyVerseNumber = 44,
            keyVerseTextPt = "O Deus do céu levantará um reino que não será jamais destruído.",
            sections = listOf(
                BookStructureSection("Fidelidade na Corte da Babilônia e da Pérsia", 1, 6, "Fornalha ardente, humilhação de Nabucodonosor, escrita na parede e cova dos leões."),
                BookStructureSection("Visões Apocalípticas dos Impérios e do Reino Messiânico", 7, 12, "O Ancião de Dias e o Filho do Homem (Dn 7), as Setenta Semanas (Dn 9) e a ressurreição final (Dn 12).")
            )
        ),
        BookPanoramaEntry(
            bookId = 28,
            author = "Oséias, filho de Beeri",
            dateRange = "c. 755–715 a.C.",
            audienceAndContext = "Reino do Norte (Israel/Efraim) nas últimas décadas antes da queda de Samaria.",
            centralTheme = "O amor pactual incansável de Deus que resgata Sua esposa infiel e a atrai de volta com cordas de amor.",
            keyWordOriginal = "Chesed (חֶסֶד · H2617 — Amor leal) / Da'at Elohim (Conhecimento de Deus)",
            keyVerseChapter = 6,
            keyVerseNumber = 6,
            keyVerseTextPt = "Porque eu quero a misericórdia, e não o sacrifício; e o conhecimento de Deus, mais do que os holocaustos.",
            sections = listOf(
                BookStructureSection("Casamento Profético de Oséias e Gômer", 1, 3, "Sinal vivo do adultério espiritual de Israel e do resgate gracioso de Deus."),
                BookStructureSection("Processo Judicial da Aliança e Chamado ao Arrependimento", 4, 14, "Denúncia da idolatria e promessa de cura e restauração final.")
            )
        ),
        BookPanoramaEntry(
            bookId = 29,
            author = "Joel, filho de Petuel",
            dateRange = "c. 835–500 a.C.",
            audienceAndContext = "Judá atingido por uma devastadora praga de gafanhotos e seca.",
            centralTheme = "O Dia do SENHOR: chamado ao arrependimento sincero e promessa do derramamento do Espírito sobre toda a carne.",
            keyWordOriginal = "Yom YHWH (Dia do SENHOR) / Ruach (רוּחַ · H7307 — Espírito)",
            keyVerseChapter = 2,
            keyVerseNumber = 28,
            keyVerseTextPt = "E há de ser que, depois, derramarei o meu Espírito sobre toda a carne.",
            sections = listOf(
                BookStructureSection("A Praga de Gafanhotos como Prefiguração do Dia do SENHOR", 1, 2, "Rasgai o vosso coração, e não as vossas vestes."),
                BookStructureSection("Derramamento do Espírito e Juízo Final das Nações", 2, 3, "Promessa pentecostal e restauração gloriosa de Sião.")
            )
        ),
        BookPanoramaEntry(
            bookId = 30,
            author = "Amós de Tecoa",
            dateRange = "c. 760–750 a.C.",
            audienceAndContext = "Reino do Norte durante a prosperidade material e corrupção social sob Jeroboão II.",
            centralTheme = "A verdadeira adoração exige justiça e retidão; privilégio religioso sem justiça atrai o juízo do Leão de Sião.",
            keyWordOriginal = "Mishpat (מִשְׁפָּט · H4941 — Juízo/Justiça) / Tzedaqah (צְדָקָה · H6666 — Retidão)",
            keyVerseChapter = 5,
            keyVerseNumber = 24,
            keyVerseTextPt = "Corra, porém, o juízo como as águas, e a justiça como o ribeiro impetuoso.",
            sections = listOf(
                BookStructureSection("Oito Oráculos contra as Nações e contra Israel", 1, 2, "Responsabilidade moral universal diante do Juiz da terra."),
                BookStructureSection("Três Sermões de Acusação contra a Opressão e o Culto Vazio", 3, 6, "Busca ao Senhor acima de rituais hipócritas."),
                BookStructureSection("Cinco Visões de Juízo e a Restauração da Tenda de Davi", 7, 9, "O prumo de Deus e a promessa messiânica final.")
            )
        ),
        BookPanoramaEntry(
            bookId = 31,
            author = "Obadias",
            dateRange = "c. 586 a.C.",
            audienceAndContext = "Judá após a traição de Edom durante o saque babilônico de Jerusalém.",
            centralTheme = "Deus abate a soberba de Edom que se alegrou com a calamidade de seu irmão Jacó, e o Reino pertencerá ao SENHOR.",
            keyWordOriginal = "Zadown (זָדוֹן · H2087 — Soberba)",
            keyVerseChapter = 1,
            keyVerseNumber = 15,
            keyVerseTextPt = "Porque o dia do SENHOR está perto, sobre todas as nações; como tu fizeste, assim se fará contigo.",
            sections = listOf(
                BookStructureSection("Sentença contra a Arrogância e Violência de Edom", 1, 1, "Queda dos que confiam nas fendas das rochas e triunfo final do monte Sião.")
            )
        ),
        BookPanoramaEntry(
            bookId = 32,
            author = "Jonas, filho de Amitai",
            dateRange = "c. 780–750 a.C.",
            audienceAndContext = "Israel confrontado com seu exclusivismo diante da misericórdia de Deus pelas nações gentias.",
            centralTheme = "A soberana compaixão de YHWH que alcança até os inimigos arrependidos e corrige o coração estreito do Seu profeta.",
            keyWordOriginal = "Chus (חוּס · H2347 — Compadecer-se) / Yeshuatah la-YHWH (Ao SENHOR pertence a salvação)",
            keyVerseChapter = 2,
            keyVerseNumber = 9,
            keyVerseTextPt = "Ao SENHOR pertence a salvação!",
            sections = listOf(
                BookStructureSection("Fuga do Profeta, Tempestade e Oração no Abismo", 1, 2, "Disciplina misericordiosa e livramento pelo grande peixe."),
                BookStructureSection("Arrependimento de Nínive e a Lição da Compaixão Divina", 3, 4, "Graça sobre a grande cidade e pergunta final de Deus a Jonas.")
            )
        ),
        BookPanoramaEntry(
            bookId = 33,
            author = "Miquéias de Moresete",
            dateRange = "c. 735–700 a.C.",
            audienceAndContext = "Povo comum de Judá sofrendo injustiça nas mãos de líderes, juízes e falsos profetas.",
            centralTheme = "Quem é semelhante a YHWH? Ele julga a opressão, requer justiça e misericórdia, e levantará de Belém o Governante eterno.",
            keyWordOriginal = "Mi-kamoka (Quem é semelhante a Ti?) / Chesed (חֶסֶד · H2617)",
            keyVerseChapter = 6,
            keyVerseNumber = 8,
            keyVerseTextPt = "Que pratiques a justiça, e ames a benignidade, e andes humildemente com o teu Deus.",
            sections = listOf(
                BookStructureSection("Primeiro Ciclo: Juízo sobre Samaria e Jerusalém", 1, 2, "Denúncia da cobiça e promessa do Pastor que reúne o remanescente."),
                BookStructureSection("Segundo Ciclo: O Monte da Casa do SENHOR e o Messias de Belém", 3, 5, "Paz universal e nascimento do Rei eterno em Belém Efrata (Mq 5:2)."),
                BookStructureSection("Terceiro Ciclo: Contenda da Aliança e Perdão Incomparável", 6, 7, "Deus lança todos os nossos pecados nas profundezas do mar.")
            )
        ),
        BookPanoramaEntry(
            bookId = 34,
            author = "Naum de Elcós",
            dateRange = "c. 663–612 a.C.",
            audienceAndContext = "Judá oprimido pela crueldade do império assírio, um século após o avivamento do tempo de Jonas.",
            centralTheme = "O SENHOR é tardio em irar-se, mas não tem o culpado por inocente: consolação para Judá mediante a queda definitiva de Nínive.",
            keyWordOriginal = "Nacham (נָחַם · H5162 — Consolar) / Maoz (מָעוֹז · H4581 — Fortaleza)",
            keyVerseChapter = 1,
            keyVerseNumber = 7,
            keyVerseTextPt = "O SENHOR é bom, ele serve de fortaleza no dia da angústia, e conhece os que confiam nele.",
            sections = listOf(
                BookStructureSection("Hino da Majestade e Bondade do Juiz Divino", 1, 1, "Refúgio para os fiéis e decreto contra o opressor."),
                BookStructureSection("O Cerco e a Ruína Irreversível de Nínive", 2, 3, "Fim da cidade sanguinária e boas-novas de paz sobre os montes de Judá.")
            )
        ),
        BookPanoramaEntry(
            bookId = 35,
            author = "Habacuque",
            dateRange = "c. 609–598 a.C.",
            audienceAndContext = "Judá perplexo diante do avanço iminente do império caldeu (babilônico).",
            centralTheme = "Do questionamento angustiado à adoração inabalável: o justo viverá pela sua fé.",
            keyWordOriginal = "Emunah (אֱמוּנָה · H0530 — Fé / Fidelidade)",
            keyVerseChapter = 2,
            keyVerseNumber = 4,
            keyVerseTextPt = "Mas o justo pela sua fé viverá.",
            sections = listOf(
                BookStructureSection("Diálogo do Profeta na Torre de Vigia com Deus", 1, 2, "Por que Deus permite a injustiça e usa os caldeus? Os cinco 'ais' contra o opressor."),
                BookStructureSection("Oração-Salmo de Triunfo e Confiança Incondicional", 3, 3, "Ainda que a figueira não floresça, todavia eu me alegrarei no SENHOR.")
            )
        ),
        BookPanoramaEntry(
            bookId = 36,
            author = "Sofonias (bisneto do rei Ezequias)",
            dateRange = "c. 640–621 a.C.",
            audienceAndContext = "Judá no início do reinado de Josias, antes da grande reforma espiritual.",
            centralTheme = "O grande Dia do SENHOR purifica através do juízo e preserva um remanescente humilde sobre o qual Deus exulta com cânticos.",
            keyWordOriginal = "She'erit (שְׁאֵרִית · H7611 — Remanescente)",
            keyVerseChapter = 3,
            keyVerseNumber = 17,
            keyVerseTextPt = "O SENHOR teu Deus está no meio de ti, poderoso para te salvar; ele se deleitará em ti com alegria.",
            sections = listOf(
                BookStructureSection("O Dia do Juízo Universal sobre Judá e as Nações", 1, 2, "Chamado a buscar a mansidão e a justiça."),
                BookStructureSection("Purificação de Jerusalém e o Cântico de Amor de Deus", 3, 3, "Transformação dos lábios dos povos e regozijo do Rei no meio de Sião.")
            )
        ),
        BookPanoramaEntry(
            bookId = 37,
            author = "Ageu",
            dateRange = "520 a.C. (agosto a dezembro)",
            audienceAndContext = "Comunidade pós-exílica que havia paralisado a obra do Segundo Templo por 16 anos.",
            centralTheme = "Colocar a Casa e o Reino de Deus em primeiro lugar: a glória desta última casa será maior que a da primeira.",
            keyWordOriginal = "Sim levavkem (Considerai os vossos caminhos) / Kavod (כָּבוֹד · H3519 — Glória)",
            keyVerseChapter = 2,
            keyVerseNumber = 9,
            keyVerseTextPt = "A glória desta última casa será maior do que a da primeira, diz o SENHOR dos Exércitos; e neste lugar darei a paz.",
            sections = listOf(
                BookStructureSection("Quatro Mensagens Datadas para Reerguer o Templo", 1, 2, "Chamado à prioridade espiritual, encorajamento pela presença do Espírito e promessa messiânica a Zorobabel.")
            )
        ),
        BookPanoramaEntry(
            bookId = 38,
            author = "Zacarias, filho de Berequias",
            dateRange = "520–480 a.C.",
            audienceAndContext = "Retornados do exílio reconstruindo o Templo e aguardando a plena redenção messiânica.",
            centralTheme = "Não por força nem por violência, mas pelo Espírito do SENHOR: visões da restauração de Sião e da vinda do Rei humilde e traspassado.",
            keyWordOriginal = "Tzemach (צֶמַח · H6780 — O Renovo) / Ruach (רוּחַ · H7307)",
            keyVerseChapter = 4,
            keyVerseNumber = 6,
            keyVerseTextPt = "Não por força nem por violência, mas sim pelo meu Espírito, diz o SENHOR dos Exércitos.",
            sections = listOf(
                BookStructureSection("Oito Visões Noturnas e Coroação Simbólica de Josué", 1, 8, "Consolo a Jerusalém, purificação sacerdotal e o Renovo real-sacerdotal."),
                BookStructureSection("Oráculos Messiânicos: O Rei Humilde, o Pastor Traspassado e o Reino Universal", 9, 14, "Entrada triunfal (Zc 9:9), olhar para Aquele a quem traspassaram (Zc 12:10) e santidade total ao Senhor.")
            )
        ),
        BookPanoramaEntry(
            bookId = 39,
            author = "Malaquias",
            dateRange = "c. 430 a.C.",
            audienceAndContext = "Comunidade pós-exílica caída no formalismo religioso, ceticismo e quebra de alianças.",
            centralTheme = "Honrar ao Senhor com adoração íntegra, fidelidade conjugal e dízimos, aguardando o Sol da Justiça e Seu precursor.",
            keyWordOriginal = "Mal'aki (מַלְאָכִי · H4401 — Meu mensageiro) / Ahav (אָהַב · H0157 — Eu vos amei)",
            keyVerseChapter = 4,
            keyVerseNumber = 2,
            keyVerseTextPt = "Mas para vós, os que temeis o meu nome, nascerá o sol da justiça, e curação trará nas suas asas.",
            sections = listOf(
                BookStructureSection("Seis Disputas Pactualmente Estruturadas entre Deus e Israel", 1, 4, "Amor eletivo de Deus, pureza do sacerdócio, aliança do matrimônio, fidelidade nos dízimos e promessa de Elias antes do Dia do Senhor.")
            )
        ),
        BookPanoramaEntry(
            bookId = 40,
            author = "Mateus (Levi, o apóstolo)",
            dateRange = "c. 55–65 d.C.",
            audienceAndContext = "Cristãos judeus e gentios aprendendo que Jesus é o Messias prometido na Lei e nos Profetas.",
            centralTheme = "Jesus, o Filho de Davi e Filho de Abraão, é o Rei Messiânico e Emanuel que inaugura o Reino dos Céus.",
            keyWordOriginal = "Basileia tōn Ouranōn (βασιλεία τῶν οὐρανῶν · G0932 — Reino dos Céus) / Plēroō (πληρόω · G4137 — Cumprir)",
            keyVerseChapter = 28,
            keyVerseNumber = 19,
            keyVerseTextPt = "Portanto ide, fazei discípulos de todas as nações, batizando-os em nome do Pai, e do Filho, e do Espírito Santo.",
            sections = listOf(
                BookStructureSection("Origem, Infância e Inauguração do Ministério do Rei", 1, 4, "Genealogia real, nascimento do Emanuel, batismo e vitória no deserto."),
                BookStructureSection("Cinco Grandes Discursos do Reino e Sinais Messiânicos", 5, 25, "Sermão do Monte (5–7), Missão (10), Parábolas (13), Comunidade (18) e Escatologia (24–25)."),
                BookStructureSection("Paixão, Ressurreição e a Grande Comissão", 26, 28, "Ceia da Nova Aliança, cruz, túmulo vazio e autoridade suprema de Cristo.")
            )
        ),
        BookPanoramaEntry(
            bookId = 41,
            author = "João Marcos (intérprete do apóstolo Pedro)",
            dateRange = "c. 55–64 d.C.",
            audienceAndContext = "Cristãos em Roma enfrentando perseguição e chamados a seguir o Servo Sofredor.",
            centralTheme = "Jesus, o Filho de Deus, age com poder soberano mas revela Sua messianidade suprema no caminho da cruz como resgate por muitos.",
            keyWordOriginal = "Euthys (εὐθύς · G2112 — Imediatamente) / Diakoneō (διακονέω · G1247 — Servir)",
            keyVerseChapter = 10,
            keyVerseNumber = 45,
            keyVerseTextPt = "Porque o Filho do homem também não veio para ser servido, mas para servir e dar a sua vida em resgate de muitos.",
            sections = listOf(
                BookStructureSection("O Servo Poderoso na Galileia: Autoridade em Palavra e Obra", 1, 8, "Milagres rápidos, expulsão de demônios e parábolas até a confissão de Pedro em Cesareia de Filipe."),
                BookStructureSection("O Caminho do Discipulado Rumo a Jerusalém", 8, 10, "Três anúncios da paixão e o ensino sobre tomar a cruz e servir."),
                BookStructureSection("O Servo Sofredor em Jerusalém: Cruz e Ressurreição", 11, 16, "Purificação do Templo, entrega sacrificial, confissão do centurião e vitória sobre a morte.")
            )
        ),
        BookPanoramaEntry(
            bookId = 42,
            author = "Lucas, o médico amado e historiador",
            dateRange = "c. 59–62 d.C.",
            audienceAndContext = "Teófilo e leitores greco-romanos recebendo um relato histórico investigado com rigor.",
            centralTheme = "O Filho do Homem veio buscar e salvar o que se havia perdido, trazendo salvação universal, oração e alegria no Espírito Santo.",
            keyWordOriginal = "Sōtēria (σωτηρία · G4991 — Salvação) / Chara (χαρά · G5479 — Alegria)",
            keyVerseChapter = 19,
            keyVerseNumber = 10,
            keyVerseTextPt = "Porque o Filho do homem veio buscar e salvar o que se havia perdido.",
            sections = listOf(
                BookStructureSection("Infância, Hinos de Louvor e Ministério na Galileia", 1, 9, "Cânticos do Advento, unção do Espírito em Nazaré e compaixão pelos marginalizados."),
                BookStructureSection("A Grande Jornada para Jerusalém e as Parábolas da Graça", 9, 19, "Bom Samaritano, Filho Pródigo, Fariseu e Publicano, e conversão de Zaqueu."),
                BookStructureSection("Ministério em Jerusalém, Paixão e Aparições do Ressuscitado", 19, 24, "Cruz do perdão, caminho de Emaús e promessa do revestimento de poder.")
            )
        ),
        BookPanoramaEntry(
            bookId = 43,
            author = "João, o discípulo amado",
            dateRange = "c. 85–95 d.C.",
            audienceAndContext = "Igrejas da Ásia Menor e leitores universais para que creiam que Jesus é o Cristo, o Filho de Deus.",
            centralTheme = "O Verbo Eterno (Logos) encarnado que revela o Pai através de sete sinais e sete declarações 'Eu Sou', concedendo vida eterna.",
            keyWordOriginal = "Logos (λόγος · G3056 — Verbo) / Pisteuō (πιστεύω · G4100 — Crer) / Zōē (ζωή · G2222 — Vida)",
            keyVerseChapter = 20,
            keyVerseNumber = 31,
            keyVerseTextPt = "Estes, porém, foram escritos para que creiais que Jesus é o Cristo, o Filho de Deus, e para que, crendo, tenhais vida em seu nome.",
            sections = listOf(
                BookStructureSection("Prólogo e o Livro dos Sinais (Ministério Público)", 1, 12, "O Verbo encarnado, sete sinais miraculosos e discursos reveladores do 'Eu Sou'."),
                BookStructureSection("O Livro da Glória: O Cenáculo e a Oração Sacerdotal", 13, 17, "Lava-pés, promessa do Consolador (Paraklētos), a Videira Verdadeira e intercessão de Jo 17."),
                BookStructureSection("A Hora da Exaltação: Cruz, Ressurreição e Restauração", 18, 21, "'Está consumado', aparição a Tomé e restauração pastoral de Pedro.")
            )
        ),
        BookPanoramaEntry(
            bookId = 44,
            author = "Lucas",
            dateRange = "c. 62–64 d.C.",
            audienceAndContext = "Continuação do Evangelho de Lucas para Teófilo, narrando a expansão da Igreja primitiva.",
            centralTheme = "O Cristo ressuscitado continua Sua obra pelo poder do Espírito Santo, levando o Evangelho de Jerusalém até aos confins da terra.",
            keyWordOriginal = "Dynamis (δύναμις · G1411 — Poder) / Martys (μάρτυς · G3144 — Testemunha)",
            keyVerseChapter = 1,
            keyVerseNumber = 8,
            keyVerseTextPt = "Mas recebereis a virtude do Espírito Santo, que há de vir sobre vós; e ser-me-eis testemunhas.",
            sections = listOf(
                BookStructureSection("Testemunho em Jerusalém: Pentecostes e a Igreja Primitiva", 1, 7, "Descida do Espírito, comunhão apostólica e martírio de Estêvão."),
                BookStructureSection("Transição para a Judeia, Samaria e os Gentios", 8, 12, "Filipe em Samaria, conversão de Saulo e abertura da porta aos gentios na casa de Cornélio."),
                BookStructureSection("Viagens Missionárias de Paulo até Roma", 13, 28, "Três viagens missionárias, Concílio de Jerusalém (At 15) e pregação livre do Reino em Roma.")
            )
        ),
        BookPanoramaEntry(
            bookId = 45,
            author = "Paulo (escrito por Tércio em Corinto)",
            dateRange = "c. 57 d.C.",
            audienceAndContext = "Cristãos judeus e gentios na capital do império romano.",
            centralTheme = "O Evangelho é o poder de Deus que revela a justiça de Deus pela fé somente, da justificação à glorificação.",
            keyWordOriginal = "Dikaiosynē Theou (δικαιοσύνη θεοῦ · G1343 — Justiça de Deus) / Pistis (πίστις · G4102 — Fé)",
            keyVerseChapter = 1,
            keyVerseNumber = 16,
            keyVerseTextPt = "Porque não me envergonho do evangelho de Cristo, pois é o poder de Deus para salvação de todo aquele que crê.",
            sections = listOf(
                BookStructureSection("Universalidade do Pecado e Justificação pela Fé", 1, 5, "Todos pecaram; justificação graciosa mediante a redenção em Cristo e paz com Deus."),
                BookStructureSection("Santificação, Liberdade da Lei e Vida no Espírito", 6, 8, "União com Cristo na sua morte e ressurreição e triunfo inseparável do amor de Deus (Rm 8)."),
                BookStructureSection("Soberania de Deus, Israel e as Nações", 9, 11, "Eleição graciosa, a oliveira e a doxologia da sabedoria divina."),
                BookStructureSection("Transformação Prática e Unidade no Corpo de Cristo", 12, 16, "Sacrifício vivo, amor fraterno, consciência cristã e plano missionário.")
            )
        ),
        BookPanoramaEntry(
            bookId = 46,
            author = "Paulo (de Éfeso)",
            dateRange = "c. 55 d.C.",
            audienceAndContext = "Igreja em Corinto dividida por facções, imoralidade e confusão sobre dons espirituais.",
            centralTheme = "A sabedoria da cruz e a supremacia do amor (Agapē) edificando a santidade e a unidade do Corpo de Cristo.",
            keyWordOriginal = "Agapē (ἀγάπη · G0026 — Amor sacrificial) / Sōma (σῶμα · G4983 — Corpo)",
            keyVerseChapter = 13,
            keyVerseNumber = 13,
            keyVerseTextPt = "Agora, pois, permanecem a fé, a esperança e o amor, estes três, mas o maior destes é o amor.",
            sections = listOf(
                BookStructureSection("Unidade contra Facções e a Sabedoria da Cruz", 1, 4, "Cristo crucificado, poder e sabedoria de Deus."),
                BookStructureSection("Pureza Moral, Matrimônio e Liberdade Cristã", 5, 10, "O corpo como santuário do Espírito e renúncia por amor ao irmão."),
                BookStructureSection("Ordem no Culto, Dons Espirituais, Amor e Ressurreição", 11, 16, "Ceia do Senhor, diversidade de dons, o hino ao amor (cap. 13) e a vitória da ressurreição (cap. 15).")
            )
        ),
        BookPanoramaEntry(
            bookId = 47,
            author = "Paulo (da Macedônia)",
            dateRange = "c. 55–56 d.C.",
            audienceAndContext = "Igreja de Corinto diante de falsos apóstolos que desprezavam o sofrimento de Paulo.",
            centralTheme = "O ministério da Nova Aliança: o poder de Cristo aperfeiçoa-se na fraqueza humana.",
            keyWordOriginal = "Paraklēsis (παράκλησις · G3874 — Consolação) / Katallagē (καταλλαγή · G2643 — Reconciliação)",
            keyVerseChapter = 12,
            keyVerseNumber = 9,
            keyVerseTextPt = "A minha graça te basta, porque o meu poder se aperfeiçoa na fraqueza.",
            sections = listOf(
                BookStructureSection("O Deus de Toda Consolação e o Ministério da Nova Aliança", 1, 7, "Tesouro em vasos de barro e embaixadores da reconciliação."),
                BookStructureSection("A Graça da Generosidade Cristã", 8, 9, "Coleta para os santos e alegria de semear com liberalidade."),
                BookStructureSection("Defesa do Apostolado Genuíno na Fraqueza da Cruz", 10, 13, "Armas espirituais e o espinho na carne iluminado pela graça suficiente.")
            )
        ),
        BookPanoramaEntry(
            bookId = 48,
            author = "Paulo",
            dateRange = "c. 48–50 d.C.",
            audienceAndContext = "Igrejas da Galácia ameaçadas por judaizantes que exigiam obras da lei para a justificação.",
            centralTheme = "A Carta Magna da liberdade cristã: justificados somente pela fé em Cristo e guiados pelo fruto do Espírito.",
            keyWordOriginal = "Eleutheria (ἐλευθερία · G1657 — Liberdade) / Charis (χάρις · G5485 — Graça)",
            keyVerseChapter = 2,
            keyVerseNumber = 20,
            keyVerseTextPt = "Já estou crucificado com Cristo; e vivo, não mais eu, mas Cristo vive em mim.",
            sections = listOf(
                BookStructureSection("Defesa da Origem Divina do Evangelho da Graça", 1, 2, "Nenhum outro evangelho; confronto em Antioquia."),
                BookStructureSection("Argumento Doutrinário: Fé de Abraão, Promessa e Adoção Filial", 3, 4, "A Lei como aio até Cristo e a liberdade de filhos e herdeiros."),
                BookStructureSection("Vida na Liberdade do Espírito vs. Obras da Carne", 5, 6, "O fruto do Espírito e gloriar-se unicamente na cruz de Cristo.")
            )
        ),
        BookPanoramaEntry(
            bookId = 49,
            author = "Paulo (prisão em Roma)",
            dateRange = "c. 60–62 d.C.",
            audienceAndContext = "Circular às igrejas da Ásia Menor centradas em Éfeso.",
            centralTheme = "O plano eterno do Pai de reunir todas as coisas em Cristo, formando um só Corpo e Templo vivo pela graça.",
            keyWordOriginal = "En Christō (Em Cristo) / Plērōma (πλήρωμα · G4138 — Plenitude)",
            keyVerseChapter = 2,
            keyVerseNumber = 8,
            keyVerseTextPt = "Porque pela graça sois salvos, por meio da fé; e isto não vem de vós, é dom de Deus.",
            sections = listOf(
                BookStructureSection("Riquezas da Graça: Eleição, Redenção e Reconciliação em Cristo", 1, 3, "Bênçãos espirituais nos lugares celestiais e união de judeus e gentios em um novo homem."),
                BookStructureSection("Andar Digno da Vocação: Unidade, Santidade e Armadura de Deus", 4, 6, "Dons para edificação do Corpo, lar cheio do Espírito e batalha espiritual.")
            )
        ),
        BookPanoramaEntry(
            bookId = 50,
            author = "Paulo (prisão em Roma)",
            dateRange = "c. 61–62 d.C.",
            audienceAndContext = "Igreja de Filipos (primeira igreja na Europa), parceira fiel de Paulo no Evangelho.",
            centralTheme = "Alegria inabalável no Evangelho mediante a mente humilde de Cristo (Kenōsis) e comunhão na missão.",
            keyWordOriginal = "Chara (χαρά · G5479 — Alegria) / Phroneō (φρονέω · G5426 — Ter o mesmo sentimento)",
            keyVerseChapter = 1,
            keyVerseNumber = 21,
            keyVerseTextPt = "Porque para mim o viver é Cristo, e o morrer é ganho.",
            sections = listOf(
                BookStructureSection("O Progresso do Evangelho nas Cadeias e o Hino Cristológico", 1, 2, "A humilhação e exaltação suprema de Cristo Jesus (Fp 2:5-11)."),
                BookStructureSection("A Excelência do Conhecimento de Cristo e a Paz que Excede Todo Entendimento", 3, 4, "Prosseguir para o alvo e contentamento em todas as circunstâncias.")
            )
        ),
        BookPanoramaEntry(
            bookId = 51,
            author = "Paulo (prisão em Roma)",
            dateRange = "c. 60–62 d.C.",
            audienceAndContext = "Igreja em Colossos confrontada por sincretismo filosófico, misticismo angélico e legalismo.",
            centralTheme = "A supremacia e suficiência absoluta de Cristo, em quem habita corporalmente toda a plenitude da divindade.",
            keyWordOriginal = "Prōteuō (πρωτεύω · G4409 — Ter a primazia) / Plērōma (πλήρωμα · G4138)",
            keyVerseChapter = 1,
            keyVerseNumber = 18,
            keyVerseTextPt = "Ele é a cabeça do corpo, da igreja... para que em tudo tenha a preeminência.",
            sections = listOf(
                BookStructureSection("Supremacia Cósmica e Redentora de Cristo e Alerta contra Filosofias Vazias", 1, 2, "Hino à primazia de Cristo (Cl 1:15-20) e cancelamento da cédula de dívida na cruz."),
                BookStructureSection("Buscar as Coisas do Alto e Revestir-se do Novo Homem", 3, 4, "Vida oculta com Cristo em Deus, relacionamentos restaurados e sabedoria no falar.")
            )
        ),
        BookPanoramaEntry(
            bookId = 52,
            author = "Paulo (de Corinto)",
            dateRange = "c. 50–51 d.C.",
            audienceAndContext = "Recém-convertidos em Tessalônica perseverando sob perseguição e com dúvidas sobre a volta do Senhor.",
            centralTheme = "Santificação prática e consolação viva na esperança bendita da vinda (Parousia) do Senhor Jesus.",
            keyWordOriginal = "Parousia (παρουσία · G3952 — Vinda/Presença) / Elpis (ἐλπίς · G1680 — Esperança)",
            keyVerseChapter = 4,
            keyVerseNumber = 16,
            keyVerseTextPt = "Porque o mesmo Senhor descerá do céu com alarido, e com voz de arcanjo, e com a trombeta de Deus.",
            sections = listOf(
                BookStructureSection("Gratidão pela Fé Exemplar e Cuidado Pastoral de Paulo", 1, 3, "Conversão dos ídolos ao Deus vivo e amor fraternal."),
                BookStructureSection("Andar em Santidade e a Esperança da Ressurreição e Vinda do Senhor", 4, 5, "Consolo acerca dos que dormiram em Cristo e vigilância como filhos da luz.")
            )
        ),
        BookPanoramaEntry(
            bookId = 53,
            author = "Paulo (de Corinto)",
            dateRange = "c. 51–52 d.C.",
            audienceAndContext = "Igreja de Tessalônica perturbada por falsos rumores de que o Dia do Senhor já havia chegado.",
            centralTheme = "Firmeza na verdade escatológica, perseverança sob tribulação e diligência no trabalho diário.",
            keyWordOriginal = "Hypomonē (ὑπομονή · G5281 — Perseverança)",
            keyVerseChapter = 2,
            keyVerseNumber = 15,
            keyVerseTextPt = "Então, irmãos, estai firmes e retende as tradições que vos foram ensinadas.",
            sections = listOf(
                BookStructureSection("Justo Juízo de Deus, Sinais Precedentes ao Dia do Senhor e Vida Ordenada", 1, 3, "Consolo aos perseguidos, derrota do homem da iniquidade e exortação contra a ociosidade.")
            )
        ),
        BookPanoramaEntry(
            bookId = 54,
            author = "Paulo (da Macedônia)",
            dateRange = "c. 62–64 d.C.",
            audienceAndContext = "Timóteo liderando a igreja em Éfeso e combatendo falsos mestres.",
            centralTheme = "Como se deve proceder na Casa de Deus, que é a igreja do Deus vivo, coluna e firmeza da verdade.",
            keyWordOriginal = "Eusebeia (εὐσέβεια · G2150 — Piedade) / Didaskalia (διδασκαλία · G1319 — Sã doutrina)",
            keyVerseChapter = 3,
            keyVerseNumber = 15,
            keyVerseTextPt = "Para que saibas como convém andar na casa de Deus, que é a igreja do Deus vivo, a coluna e firmeza da verdade.",
            sections = listOf(
                BookStructureSection("Zelo pela Sã Doutrina, Ordem no Culto e Qualificações de Bispos e Diáconos", 1, 3, "Um só Mediador (2:5) e o mistério da piedade (3:16)."),
                BookStructureSection("O Bom Ministro de Cristo e o Cuidado Pastoral da Comunidade", 4, 6, "Piedade com contentamento e combater o bom combate da fé.")
            )
        ),
        BookPanoramaEntry(
            bookId = 55,
            author = "Paulo (segunda prisão em Roma)",
            dateRange = "c. 66–67 d.C.",
            audienceAndContext = "Testamento espiritual final de Paulo a Timóteo pouco antes do seu martírio.",
            centralTheme = "Sofre comigo como bom soldado de Cristo: guarda o bom depósito e prega a Palavra inspirada por Deus.",
            keyWordOriginal = "Theopneustos (θεόπνευστος · G2315 — Inspirada por Deus) / Parathēkē (παραθήκη · G3866 — Bom depósito)",
            keyVerseChapter = 3,
            keyVerseNumber = 16,
            keyVerseTextPt = "Toda a Escritura é divinamente inspirada, e proveitosa para ensinar, para redarguir, para corrigir, para instruir em justiça.",
            sections = listOf(
                BookStructureSection("Coragem no Testemunho e Transmissão Fiel a Homens Fiéis", 1, 2, "Espírito de fortaleza, amor e moderação, e obreiro que maneja bem a palavra da verdade."),
                BookStructureSection("Perseverança nos Últimos Dias e a Coroa da Justiça", 3, 4, "Suficiência das Escrituras, 'prega a palavra a tempo e fora de tempo' e 'combati o bom combate'.")
            )
        ),
        BookPanoramaEntry(
            bookId = 56,
            author = "Paulo",
            dateRange = "c. 63–65 d.C.",
            audienceAndContext = "Tito organizando presbíteros e edificando as igrejas na ilha de Creta.",
            centralTheme = "A graça salvadora de Deus que nos educa a viver de modo piedoso e zeloso de boas obras.",
            keyWordOriginal = "Kala Erga (καλὰ ἔργα · G2570/G2041 — Boas obras) / Sōphrosynē (σωφροσύνη — Sobriedade)",
            keyVerseChapter = 2,
            keyVerseNumber = 11,
            keyVerseTextPt = "Porque a graça de Deus se há manifestado, trazendo salvação a todos os homens.",
            sections = listOf(
                BookStructureSection("Constituição de Presbíteros, Vida Saudável nas Gerações e Regeneração pelo Espírito", 1, 3, "União indissociável entre a sã doutrina da graça e uma vida que adorna o Evangelho.")
            )
        ),
        BookPanoramaEntry(
            bookId = 57,
            author = "Paulo (prisão em Roma)",
            dateRange = "c. 60–62 d.C.",
            audienceAndContext = "Filemom, líder cristão em Colossos, a respeito de Onésimo, seu escravo fugitivo agora convertido.",
            centralTheme = "O poder reconciliador do Evangelho que transforma relações sociais em irmandade amada em Cristo.",
            keyWordOriginal = "Adelphos Agapētos (Irmão amado) / Koinōnia (κοινωνία · G2842 — Comunhão)",
            keyVerseChapter = 1,
            keyVerseNumber = 16,
            keyVerseTextPt = "Não já como servo, antes, mais do que servo, como irmão amado.",
            sections = listOf(
                BookStructureSection("Intercessão pelo Perdão e Acolhimento Fraterno de Onésimo", 1, 1, "Paulo oferece-se para pagar a dívida, ilustrando a imputação da graça de Cristo.")
            )
        ),
        BookPanoramaEntry(
            bookId = 58,
            author = "Autor apostólico anônimo (círculo paulino/alexandrino)",
            dateRange = "c. 64–68 d.C.",
            audienceAndContext = "Cristãos judeus tentados a retroceder ao sistema levítico diante da perseguição.",
            centralTheme = "A superioridade absoluta de Cristo: Ele é a revelação final do Pai, nosso Sumo Sacerdote eterno e o sacrifício perfeito da Nova Aliança.",
            keyWordOriginal = "Kreittōn (κρείττων · G2909 — Superior/Melhor) / Archiereus (ἀρχιερεύς · G0749 — Sumo Sacerdote)",
            keyVerseChapter = 12,
            keyVerseNumber = 2,
            keyVerseTextPt = "Olhando para Jesus, autor e consumador da fé.",
            sections = listOf(
                BookStructureSection("Cristo Superior aos Anjos, a Moisés e a Josué", 1, 4, "O Filho que sustenta tudo pela palavra do Seu poder e nos conduz ao verdadeiro descanso."),
                BookStructureSection("O Sumo Sacerdócio segundo Melquisedeque e o Santuário Celestial", 5, 10, "Nova Aliança superior, sangue que purifica a consciência de uma vez por todas (ephapax) e acesso ousado ao Santo dos Santos."),
                BookStructureSection("A Nuvem de Testemunhas da Fé e a Cidade Inabalável", 11, 13, "Galeria dos heróis da fé (Hb 11), disciplina paterna e adoração aceitável no Monte Sião celestial.")
            )
        ),
        BookPanoramaEntry(
            bookId = 59,
            author = "Tiago, irmão do Senhor e líder da igreja em Jerusalém",
            dateRange = "c. 45–49 d.C.",
            audienceAndContext = "Cristãos judeus dispersos pelas doze tribos enfrentando provações e injustiças sociais.",
            centralTheme = "A fé genuína demonstra sua vitalidade em obras de amor, domínio da língua, sabedoria do alto e perseverança.",
            keyWordOriginal = "Teleios (τέλειος · G5046 — Perfeito/Maduro) / Sophia (σοφία · G4678 — Sabedoria)",
            keyVerseChapter = 1,
            keyVerseNumber = 22,
            keyVerseTextPt = "E sede cumpridores da palavra, e não somente ouvintes, enganando-vos a vós mesmos.",
            sections = listOf(
                BookStructureSection("Perseverança nas Provações e Fé sem Acepção de Pessoas", 1, 2, "Sabedoria pedida a Deus e harmonia entre fé viva e obras de misericórdia."),
                BookStructureSection("Domínio da Língua, Sabedoria Celestial, Humildade e Oração Eficaz", 3, 5, "Submissão a Deus, cuidado dos oprimidos e a oração feita por um justo.")
            )
        ),
        BookPanoramaEntry(
            bookId = 60,
            author = "Simão Pedro, apóstolo (com Silvano)",
            dateRange = "c. 62–64 d.C.",
            audienceAndContext = "Peregrinos eleitos dispersos no Ponto, Galácia, Capadócia, Ásia e Bitínia sob hostilidade crescente.",
            centralTheme = "Uma viva esperança na ressurreição de Cristo que sustenta a santidade e a alegria em meio ao sofrimento.",
            keyWordOriginal = "Elpis Zōsa (Viva esperança) / Paschō (πάσχω · G3958 — Sofrer) / Doxa (δόξα · G1391 — Glória)",
            keyVerseChapter = 1,
            keyVerseNumber = 3,
            keyVerseTextPt = "Nos regenerou para uma viva esperança, pela ressurreição de Jesus Cristo dentre os mortos.",
            sections = listOf(
                BookStructureSection("Herança Incorruptível e Povo Sacerdotal de Pedras Vivas", 1, 2, "Chamado à santidade e identidade como geração eleita e sacerdócio real."),
                BookStructureSection("Testemunho Cristão no Sofrimento e Pastoreio Humilde do Rebanho", 3, 5, "Seguir as pisadas de Cristo e humilhar-se debaixo da potente mão de Deus.")
            )
        ),
        BookPanoramaEntry(
            bookId = 61,
            author = "Simão Pedro, apóstolo",
            dateRange = "c. 65–67 d.C.",
            audienceAndContext = "Igrejas ameaçadas por falsos mestres libertinos e escarnecedores que negavam a segunda vinda.",
            centralTheme = "Crescer na graça e no pleno conhecimento de Cristo, firmados na palavra profética até o Dia do Senhor.",
            keyWordOriginal = "Epignōsis (ἐπίγνωσις · G1922 — Pleno conhecimento)",
            keyVerseChapter = 3,
            keyVerseNumber = 18,
            keyVerseTextPt = "Antes crescei na graça e conhecimento de nosso Senhor e Salvador, Jesus Cristo.",
            sections = listOf(
                BookStructureSection("Preciosas Promessas e Certeza da Palavra Profética", 1, 1, "Participantes da natureza divina e testemunhas oculares da Transfiguração."),
                BookStructureSection("Refutação dos Falsos Mestres e Certeza da Vinda do Dia do Senhor", 2, 3, "Paciência salvadora do Senhor e expectativa de novos céus e nova terra.")
            )
        ),
        BookPanoramaEntry(
            bookId = 62,
            author = "João, o apóstolo",
            dateRange = "c. 90–95 d.C.",
            audienceAndContext = "Igrejas da Ásia Menor confrontadas por separatistas pré-gnósticos que negavam a encarnação e o amor fraternal.",
            centralTheme = "Deus é Luz e Deus é Amor: a comunhão e a certeza da vida eterna manifestam-se na confissão do Filho encarnado, na obediência e no amor aos irmãos.",
            keyWordOriginal = "Koinōnia (κοινωνία · G2842 — Comunhão) / Agapē (ἀγάπη · G0026 — Amor) / Phōs (φῶς · G5457 — Luz)",
            keyVerseChapter = 5,
            keyVerseNumber = 13,
            keyVerseTextPt = "Estas coisas vos escrevi, a vós, os que credes no nome do Filho de Deus, para que saibais que tendes a vida eterna.",
            sections = listOf(
                BookStructureSection("Andar na Luz e a Advocacia Propiciatória de Jesus Cristo", 1, 2, "O sangue de Jesus nos purifica de todo pecado; o teste da verdade e da unção."),
                BookStructureSection("Filhos de Deus Praticam a Justiça e Amam em Ação e Verdade", 3, 5, "Discernimento dos espíritos, o amor que lança fora o medo e a vitória da fé.")
            )
        ),
        BookPanoramaEntry(
            bookId = 63,
            author = "João, o presbítero",
            dateRange = "c. 90–95 d.C.",
            audienceAndContext = "A 'senhora eleita e seus filhos' (comunidade local fiel).",
            centralTheme = "Andar no amor e permanecer na doutrina de Cristo que veio em carne, recusando cumplicidade com enganadores.",
            keyWordOriginal = "Alētheia (ἀλήθεια · G0225 — Verdade) / Didachē (διδαχή · G1322 — Doutrina)",
            keyVerseChapter = 1,
            keyVerseNumber = 6,
            keyVerseTextPt = "E o amor é este: que andemos segundo os seus mandamentos.",
            sections = listOf(
                BookStructureSection("Equilíbrio entre Hospitalidade Amorosa e Fidelidade à Verdade da Encarnação", 1, 1, "Quem permanece na doutrina de Cristo tem tanto ao Pai como ao Filho.")
            )
        ),
        BookPanoramaEntry(
            bookId = 64,
            author = "João, o presbítero",
            dateRange = "c. 90–95 d.C.",
            audienceAndContext = "O amado Gaio, líder hospitaleiro na igreja local.",
            centralTheme = "Ser cooperador da verdade acolhendo os obreiros do Evangelho e imitando o bem, não o mal.",
            keyWordOriginal = "Synergoi tē Alētheia (Cooperadores da verdade)",
            keyVerseChapter = 1,
            keyVerseNumber = 11,
            keyVerseTextPt = "Amado, não sigas o mal, mas o bem. Quem faz o bem é de Deus.",
            sections = listOf(
                BookStructureSection("Elogio a Gaio e Demétrio em Contraste com a Arrogância de Diótrefes", 1, 1, "Alegria de ver os filhos andando na verdade.")
            )
        ),
        BookPanoramaEntry(
            bookId = 65,
            author = "Judas, irmão de Tiago e servo de Jesus Cristo",
            dateRange = "c. 65–70 d.C.",
            audienceAndContext = "Cristãos chamados a defender a fé diante de infiltrados que convertiam a graça em dissolução.",
            centralTheme = "Batalhar diligentemente pela fé que uma vez por todas foi entregue aos santos, edificando-se no amor de Deus.",
            keyWordOriginal = "EpAgōnizomai (ἐπαγωνίζομαι · G1864 — Batalhar pela fé)",
            keyVerseChapter = 1,
            keyVerseNumber = 3,
            keyVerseTextPt = "Exortando-vos a batalhar pela fé que uma vez foi dada aos santos.",
            sections = listOf(
                BookStructureSection("Chamado à Defesa da Fé, Exemplos Históricos de Juízo e Doxologia Final", 1, 1, "Aquele que é poderoso para vos guardar de tropeçar e apresentar-vos irrepreensíveis.")
            )
        ),
        BookPanoramaEntry(
            bookId = 66,
            author = "João, o apóstolo (na ilha de Patmos)",
            dateRange = "c. 95 d.C.",
            audienceAndContext = "As sete igrejas da Ásia Menor e toda a Igreja militante sob a pressão do culto imperial.",
            centralTheme = "O Cordeiro que foi morto é digno e vence: Cristo reina soberano sobre a história, julga o mal e inaugura a Nova Jerusalém.",
            keyWordOriginal = "Apokalypsis (ἀποκάλυψις · G0602 — Revelação) / Arnion (ἀρνίον · G0721 — Cordeiro) / Nikaō (νικάω · G3528 — Vencer)",
            keyVerseChapter = 21,
            keyVerseNumber = 5,
            keyVerseTextPt = "E o que estava assentado sobre o trono disse: Eis que faço novas todas as coisas.",
            sections = listOf(
                BookStructureSection("Cristo Glorificado no Meio dos Candeeiros e as Cartas às Sete Igrejas", 1, 3, "Visão do Filho do Homem e diagnósticos espirituais às igrejas da Ásia."),
                BookStructureSection("O Trono Celestial, o Cordeiro e os Ciclos dos Sete Selos, Trombetas e Taças", 4, 16, "Adoração na sala do trono (Ap 4–5), proteção dos selados e juízos redentores de Deus."),
                BookStructureSection("Queda de Babilônia, Bodas do Cordeiro e a Nova Jerusalém", 17, 22, "Retorno do Rei dos Reis (Ap 19), renovação cósmica sem lágrimas nem morte (Ap 21–22) e clamor: 'Ora, vem, Senhor Jesus!'.")
            )
        )
    ).associateBy { it.bookId }

    fun getBookPanorama(bookId: Int): BookPanoramaEntry =
        panoramasByBookId[bookId] ?: panoramasByBookId.getValue(43)

    // Curated Gospel Harmony parallels across Matthew (40), Mark (41), Luke (42), and John (43)
    val gospelHarmonyEvents: List<GospelHarmonyEvent> = listOf(
        GospelHarmonyEvent(
            id = "prologo_encarnacao",
            periodLabel = "I. Pré-existência e Advento do Messias",
            title = "Genealogias, Prólogo do Verbo e Nascimento de Jesus",
            summaryPt = "A eternidade do Logos (João) une-se à linhagem real de Davi (Mateus) e à humanidade redimida desde Adão (Lucas).",
            passages = listOf(
                GospelParallelPassage(40, "Mt", "Mateus", 1, 1, 25),
                GospelParallelPassage(42, "Lc", "Lucas", 2, 1, 20),
                GospelParallelPassage(42, "Lc", "Lucas", 3, 23, 38),
                GospelParallelPassage(43, "Jo", "João", 1, 1, 18)
            )
        ),
        GospelHarmonyEvent(
            id = "batismo_tentacao",
            periodLabel = "II. Inauguração do Ministério",
            title = "Ministério de João Batista, Batismo de Jesus e Tentação no Deserto",
            summaryPt = "Unção pública de Jesus pelo Espírito Santo no Jordão, testemunho do Pai e vitória sobre o tentador no deserto.",
            passages = listOf(
                GospelParallelPassage(40, "Mt", "Mateus", 3, 1, 17),
                GospelParallelPassage(40, "Mt", "Mateus", 4, 1, 11),
                GospelParallelPassage(41, "Mc", "Marcos", 1, 1, 13),
                GospelParallelPassage(42, "Lc", "Lucas", 3, 1, 22),
                GospelParallelPassage(42, "Lc", "Lucas", 4, 1, 13),
                GospelParallelPassage(43, "Jo", "João", 1, 19, 34)
            )
        ),
        GospelHarmonyEvent(
            id = "chamado_discipulos",
            periodLabel = "III. Ministério na Galileia",
            title = "Chamado dos Primeiros Discípulos e Constituição dos Doze",
            summaryPt = "Jesus chama pescadores para serem pescadores de homens e designa os Doze Apóstolos.",
            passages = listOf(
                GospelParallelPassage(40, "Mt", "Mateus", 4, 18, 22),
                GospelParallelPassage(40, "Mt", "Mateus", 10, 1, 4),
                GospelParallelPassage(41, "Mc", "Marcos", 1, 16, 20),
                GospelParallelPassage(41, "Mc", "Marcos", 3, 13, 19),
                GospelParallelPassage(42, "Lc", "Lucas", 5, 1, 11),
                GospelParallelPassage(42, "Lc", "Lucas", 6, 12, 16),
                GospelParallelPassage(43, "Jo", "João", 1, 35, 51)
            )
        ),
        GospelHarmonyEvent(
            id = "sermao_monte_planicie",
            periodLabel = "III. Ministério na Galileia",
            title = "As Bem-Aventuranças e a Ética do Reino (Sermão do Monte / Planície)",
            summaryPt = "A justiça superior do Reino de Deus: bem-aventuranças, amor aos inimigos, oração do Pai Nosso e a rocha da obediência.",
            passages = listOf(
                GospelParallelPassage(40, "Mt", "Mateus", 5, 1, 48),
                GospelParallelPassage(40, "Mt", "Mateus", 6, 1, 34),
                GospelParallelPassage(40, "Mt", "Mateus", 7, 1, 29),
                GospelParallelPassage(42, "Lc", "Lucas", 6, 20, 49)
            )
        ),
        GospelHarmonyEvent(
            id = "acalmando_tempestade_gerasa",
            periodLabel = "III. Ministério na Galileia",
            title = "Jesus Acalma a Tempestade, Libertação em Gerasa e Filha de Jairo",
            summaryPt = "Soberania de Cristo sobre a natureza, sobre as forças espirituais das trevas, sobre a enfermidade crônica e sobre a própria morte.",
            passages = listOf(
                GospelParallelPassage(40, "Mt", "Mateus", 8, 23, 34),
                GospelParallelPassage(40, "Mt", "Mateus", 9, 18, 26),
                GospelParallelPassage(41, "Mc", "Marcos", 4, 35, 41),
                GospelParallelPassage(41, "Mc", "Marcos", 5, 1, 43),
                GospelParallelPassage(42, "Lc", "Lucas", 8, 22, 56)
            )
        ),
        GospelHarmonyEvent(
            id = "parabolas_reino",
            periodLabel = "III. Ministério na Galileia",
            title = "As Parábolas do Semeador, do Grão de Mostarda e dos Mistérios do Reino",
            summaryPt = "Jesus ensina a natureza progressiva e transformadora da Palavra do Reino.",
            passages = listOf(
                GospelParallelPassage(40, "Mt", "Mateus", 13, 1, 52),
                GospelParallelPassage(41, "Mc", "Marcos", 4, 1, 34),
                GospelParallelPassage(42, "Lc", "Lucas", 8, 4, 18)
            )
        ),
        GospelHarmonyEvent(
            id = "multiplicacao_paes_mar",
            periodLabel = "IV. Ápice do Ministério Galileu (Quádrupla Tradição)",
            title = "Multiplicação dos Cinco Pães e Caminhada de Jesus sobre as Águas",
            summaryPt = "O único milagre antes da Paixão registrado nos quatro Evangelhos, seguido pela revelação do Pão da Vida.",
            passages = listOf(
                GospelParallelPassage(40, "Mt", "Mateus", 14, 13, 33),
                GospelParallelPassage(41, "Mc", "Marcos", 6, 30, 52),
                GospelParallelPassage(42, "Lc", "Lucas", 9, 10, 17),
                GospelParallelPassage(43, "Jo", "João", 6, 1, 21)
            )
        ),
        GospelHarmonyEvent(
            id = "confissao_pedro_transfiguracao",
            periodLabel = "V. Virada Cristológica Rumo à Cruz",
            title = "Confissão de Pedro em Cesareia de Filipe e a Transfiguração",
            summaryPt = "Pedro confessa 'Tu és o Cristo', Jesus anuncia Sua cruz e ressurreição e revela Sua glória diante de Moisés e Elias.",
            passages = listOf(
                GospelParallelPassage(40, "Mt", "Mateus", 16, 13, 28),
                GospelParallelPassage(40, "Mt", "Mateus", 17, 1, 13),
                GospelParallelPassage(41, "Mc", "Marcos", 8, 27, 38),
                GospelParallelPassage(41, "Mc", "Marcos", 9, 1, 13),
                GospelParallelPassage(42, "Lc", "Lucas", 9, 18, 36),
                GospelParallelPassage(43, "Jo", "João", 6, 66, 69)
            )
        ),
        GospelHarmonyEvent(
            id = "entrada_triunfal_templo",
            periodLabel = "VI. Semana da Paixão em Jerusalém",
            title = "Entrada Triunfal em Jerusalém e Purificação do Templo",
            summaryPt = "Cumprimento da profecia de Zacarias 9:9 e reivindicação da autoridade messiânica sobre a Casa de oração.",
            passages = listOf(
                GospelParallelPassage(40, "Mt", "Mateus", 21, 1, 17),
                GospelParallelPassage(41, "Mc", "Marcos", 11, 1, 19),
                GospelParallelPassage(42, "Lc", "Lucas", 19, 28, 48),
                GospelParallelPassage(43, "Jo", "João", 12, 12, 19),
                GospelParallelPassage(43, "Jo", "João", 2, 13, 22)
            )
        ),
        GospelHarmonyEvent(
            id = "controversias_sermao_profetico",
            periodLabel = "VI. Semana da Paixão em Jerusalém",
            title = "Controvérsias no Templo e o Discurso Profético do Monte das Oliveiras",
            summaryPt = "Parábola dos lavradores maus, o maior mandamento e as profecias sobre Jerusalém e a vinda do Filho do Homem.",
            passages = listOf(
                GospelParallelPassage(40, "Mt", "Mateus", 22, 15, 46),
                GospelParallelPassage(40, "Mt", "Mateus", 24, 1, 51),
                GospelParallelPassage(40, "Mt", "Mateus", 25, 1, 46),
                GospelParallelPassage(41, "Mc", "Marcos", 12, 1, 44),
                GospelParallelPassage(41, "Mc", "Marcos", 13, 1, 37),
                GospelParallelPassage(42, "Lc", "Lucas", 20, 1, 47),
                GospelParallelPassage(42, "Lc", "Lucas", 21, 5, 36)
            )
        ),
        GospelHarmonyEvent(
            id = "ultima_ceia_getsemani",
            periodLabel = "VII. O Cenáculo e a Paixão",
            title = "A Última Ceia da Nova Aliança, Lava-Pés e Agonia no Getsêmani",
            summaryPt = "Instituição da Ceia do Senhor, discurso de despedida, oração sacerdotal e entrega voluntária no jardim.",
            passages = listOf(
                GospelParallelPassage(40, "Mt", "Mateus", 26, 17, 56),
                GospelParallelPassage(41, "Mc", "Marcos", 14, 12, 52),
                GospelParallelPassage(42, "Lc", "Lucas", 22, 7, 53),
                GospelParallelPassage(43, "Jo", "João", 13, 1, 38),
                GospelParallelPassage(43, "Jo", "João", 17, 1, 26),
                GospelParallelPassage(43, "Jo", "João", 18, 1, 11)
            )
        ),
        GospelHarmonyEvent(
            id = "julgamento_crucificacao",
            periodLabel = "VII. O Cenáculo e a Paixão",
            title = "Julgamento perante o Sinédrio e Pilatos, Crucificação e Sepultamento",
            summaryPt = "O Cordeiro Pascal entrega Sua vida no Gólgota, o véu do santuário se rasga e Seu corpo é depositado no sepulcro novo.",
            passages = listOf(
                GospelParallelPassage(40, "Mt", "Mateus", 26, 57, 75),
                GospelParallelPassage(40, "Mt", "Mateus", 27, 1, 66),
                GospelParallelPassage(41, "Mc", "Marcos", 14, 53, 72),
                GospelParallelPassage(41, "Mc", "Marcos", 15, 1, 47),
                GospelParallelPassage(42, "Lc", "Lucas", 22, 54, 71),
                GospelParallelPassage(42, "Lc", "Lucas", 23, 1, 56),
                GospelParallelPassage(43, "Jo", "João", 18, 12, 40),
                GospelParallelPassage(43, "Jo", "João", 19, 1, 42)
            )
        ),
        GospelHarmonyEvent(
            id = "ressurreicao_comissao",
            periodLabel = "VIII. Triunfo da Ressurreição",
            title = "O Túmulo Vazio, Aparições do Cristo Ressuscitado e Grande Comissão",
            summaryPt = "Vitória sobre a morte ao terceiro dia, encontro no caminho de Emaús, confirmação de Tomé e envio missionário às nações.",
            passages = listOf(
                GospelParallelPassage(40, "Mt", "Mateus", 28, 1, 20),
                GospelParallelPassage(41, "Mc", "Marcos", 16, 1, 20),
                GospelParallelPassage(42, "Lc", "Lucas", 24, 1, 53),
                GospelParallelPassage(43, "Jo", "João", 20, 1, 31),
                GospelParallelPassage(43, "Jo", "João", 21, 1, 25)
            )
        )
    )

    fun isGospelBook(bookId: Int): Boolean = bookId in 40..43

    fun getHarmonyEventsForChapter(bookId: Int, chapter: Int): List<GospelHarmonyEvent> {
        if (!isGospelBook(bookId)) return emptyList()
        return gospelHarmonyEvents.filter { ev ->
            ev.passages.any { it.bookId == bookId && it.chapter == chapter }
        }
    }
}

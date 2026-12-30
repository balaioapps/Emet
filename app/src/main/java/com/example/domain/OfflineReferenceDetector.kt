package com.example.domain

import com.example.data.model.BibleBook
import com.example.ui.viewmodel.BibleReferenceParser

data class DetectedBiblicalRef(
    val book: BibleBook,
    val chapter: Int,
    val startVerse: Int?,
    val endVerse: Int?,
    val rawMatch: String
) {
    val label: String
        get() = when {
            startVerse == null -> "${book.name} $chapter"
            endVerse != null && endVerse > startVerse -> "${book.name} $chapter:$startVerse-$endVerse"
            else -> "${book.name} $chapter:$startVerse"
        }

    val dedupeKey: String
        get() = "${book.id}:$chapter:${startVerse ?: 0}:${endVerse ?: 0}"
}

/**
 * Detector offline de referências bíblicas para todos os 66 livros em português.
 * Reconhece nomes completos (com ou sem acento), abreviações comuns (Gn, Sl, Rm, 1Co, 1 Co, Ap...)
 * e formatos com dois-pontos, ponto, intervalo (3:16-18) ou capítulo inteiro (Salmo 23).
 */
object OfflineReferenceDetector {

    // Extra common PT-BR aliases beyond BibleBook.name and BibleBook.abbreviation
    private val aliasesByBookId: Map<Int, List<String>> = mapOf(
        1 to listOf("gn", "gen", "genesis"),
        2 to listOf("ex", "exodo"),
        3 to listOf("lv", "lev", "levitico"),
        4 to listOf("nm", "num", "numeros"),
        5 to listOf("dt", "deut", "deuteronomio"),
        6 to listOf("js", "jos", "josue"),
        7 to listOf("jz", "juiz", "juizes"),
        8 to listOf("rt", "rute"),
        9 to listOf("1sm", "1 sm", "1sam", "1 sam", "1 samuel", "1samuel"),
        10 to listOf("2sm", "2 sm", "2sam", "2 sam", "2 samuel", "2samuel"),
        11 to listOf("1rs", "1 rs", "1reis", "1 reis"),
        12 to listOf("2rs", "2 rs", "2reis", "2 reis"),
        13 to listOf("1cr", "1 cr", "1cron", "1 cronicas", "1cronicas"),
        14 to listOf("2cr", "2 cr", "2cron", "2 cronicas", "2cronicas"),
        15 to listOf("ed", "esd", "esdras"),
        16 to listOf("ne", "nee", "neemias"),
        17 to listOf("et", "est", "ester"),
        18 to listOf("jo" /* only accented Jó checked separately */, "job"),
        19 to listOf("sl", "sal", "salmo", "salmos", "slm"),
        20 to listOf("pv", "prov", "proverbio", "proverbios"),
        21 to listOf("ec", "ecl", "eclesiastes"),
        22 to listOf("ct", "cnt", "cantares", "cantico", "canticos"),
        23 to listOf("is", "isa", "isaias"),
        24 to listOf("jr", "jer", "jeremias"),
        25 to listOf("lm", "lam", "lamentacoes"),
        26 to listOf("ez", "eze", "ezequiel"),
        27 to listOf("dn", "dan", "daniel"),
        28 to listOf("os", "ose", "oseias"),
        29 to listOf("jl", "joel"),
        30 to listOf("am", "amos"),
        31 to listOf("ob", "obd", "obadias"),
        32 to listOf("jn", "jon", "jonas"),
        33 to listOf("mq", "miq", "miqueias"),
        34 to listOf("na", "nau", "naum"),
        35 to listOf("hc", "hab", "habacuque"),
        36 to listOf("sf", "sof", "sofonias"),
        37 to listOf("ag", "ageu"),
        38 to listOf("zc", "zac", "zacarias"),
        39 to listOf("ml", "mal", "malaquias"),
        40 to listOf("mt", "mat", "mateus"),
        41 to listOf("mc", "mr", "mar", "marcos"),
        42 to listOf("lc", "luc", "lucas"),
        43 to listOf("jo", "joao"),
        44 to listOf("at", "atos", "atos dos apostolos"),
        45 to listOf("rm", "rom", "romanos"),
        46 to listOf("1co", "1 co", "1cor", "1 cor", "1 corintios", "1corintios"),
        47 to listOf("2co", "2 co", "2cor", "2 cor", "2 corintios", "2corintios"),
        48 to listOf("gl", "gal", "galatas"),
        49 to listOf("ef", "efe", "efesios"),
        50 to listOf("fp", "fil", "flp", "filipenses"),
        51 to listOf("cl", "col", "colossenses"),
        52 to listOf("1ts", "1 ts", "1tess", "1 tessalonicenses", "1tessalonicenses"),
        53 to listOf("2ts", "2 ts", "2tess", "2 tessalonicenses", "2tessalonicenses"),
        54 to listOf("1tm", "1 tm", "1tim", "1 tim", "1 timoteo", "1timoteo"),
        55 to listOf("2tm", "2 tm", "2tim", "2 tim", "2 timoteo", "2timoteo"),
        56 to listOf("tt", "tit", "tito"),
        57 to listOf("fm", "flm", "filemom", "filemon"),
        58 to listOf("hb", "heb", "hebreus"),
        59 to listOf("tg", "tia", "tiago"),
        60 to listOf("1pe", "1 pe", "1ped", "1 ped", "1 pedro", "1pedro"),
        61 to listOf("2pe", "2 pe", "2ped", "2 ped", "2 pedro", "2pedro"),
        62 to listOf("1jo", "1 jo", "1joao", "1 joao"),
        63 to listOf("2jo", "2 jo", "2joao", "2 joao"),
        64 to listOf("3jo", "3 jo", "3joao", "3 joao"),
        65 to listOf("jd", "jud", "judas"),
        66 to listOf("ap", "apc", "apoc", "apocalipse")
    )

    // Prepositions / pronouns that accidentally match short abbreviations unless followed by ":" verse
    private val ambiguousChapterOnlyTokens = setOf("os", "am", "na", "at", "ed", "ag", "et", "is")

    fun detectAll(text: String, books: List<BibleBook>): List<DetectedBiblicalRef> {
        if (text.isBlank() || books.isEmpty()) return emptyList()
        val booksById = books.associateBy { it.id }

        // Special accented check for "Jó 1:21" vs "Jo 3:16"
        val results = mutableListOf<DetectedBiblicalRef>()
        val seen = mutableSetOf<String>()

        fun addRef(ref: DetectedBiblicalRef) {
            if (ref.chapter < 1) return
            if (ref.book.chapterCount > 0 && ref.chapter > ref.book.chapterCount) return
            if (seen.add(ref.dedupeKey)) {
                results.add(ref)
            }
        }

        // First match accented Jó specifically
        val jobBook = booksById[18]
        if (jobBook != null) {
            val jobRegex = Regex("""(?<![\p{L}\d])J[óÓ]\s+(\d{1,2})(?:[:.](\d{1,3})(?:\s*[–—-]\s*(\d{1,3}))?)?(?!\d)""")
            jobRegex.findAll(text).forEach { m ->
                val ch = m.groupValues[1].toIntOrNull() ?: return@forEach
                val vStart = m.groupValues[2].toIntOrNull()
                val vEnd = m.groupValues[3].toIntOrNull()?.takeIf { vStart != null && it >= vStart }
                addRef(DetectedBiblicalRef(jobBook, ch, vStart, vEnd, m.value.trim()))
            }
        }

        // Build ordered alias -> book map (longest first so "1 Coríntios" beats "Coríntios" / "1Co")
        val aliasPairs = buildList {
            for (book in books) {
                if (book.id == 18) continue // Handled with accent above (except "Job")
                val tokens = mutableSetOf<String>()
                tokens.add(BibleReferenceParser.normalizeBookToken(book.name))
                tokens.add(BibleReferenceParser.normalizeBookToken(book.abbreviation))
                tokens.add(BibleReferenceParser.normalizeBookToken(book.name.replace(" ", "")))
                aliasesByBookId[book.id]?.forEach { raw ->
                    tokens.add(BibleReferenceParser.normalizeBookToken(raw))
                }
                tokens.filter { it.isNotBlank() }.forEach { add(it to book) }
            }
        }.distinctBy { it.first }
            .sortedByDescending { it.first.length }

        val alternation = aliasPairs.joinToString("|") { (alias, _) ->
            val escaped = if (alias.length >= 2 && (alias[0] == '1' || alias[0] == '2' || alias[0] == '3')) {
                val rest = alias.substring(1).trimStart()
                Regex.escape(alias.substring(0, 1)) + """\s*[ªº°]?\s*""" + Regex.escape(rest).replace("\\ ", "\\s*")
            } else {
                Regex.escape(alias).replace("\\ ", "\\s*")
            }
            escaped
        }
        val aliasToBook = aliasPairs.toMap()

        // Match against accent-stripped copy while skipping NFD combining marks and keeping exact charMap indices
        val normalizedBuilder = StringBuilder(text.length)
        val charMap = IntArray(text.length)
        var nIdx = 0
        for (i in text.indices) {
            val ch = text[i]
            val chType = Character.getType(ch)
            if (chType == Character.NON_SPACING_MARK.toInt() ||
                chType == Character.COMBINING_SPACING_MARK.toInt() ||
                chType == Character.ENCLOSING_MARK.toInt()
            ) {
                continue
            }
            val plain = stripSingleCharAccent(ch)
            normalizedBuilder.append(plain)
            charMap[nIdx++] = i
        }
        val normText = normalizedBuilder.toString()

        val refRegex = Regex(
            """(?<![\p{L}\d])($alternation)\.?\s*(\d{1,3})(?:\s*[:.]\s*(\d{1,3})(?:\s*[–—-]\s*(\d{1,3}))?)?(?![\p{L}\d])""",
            RegexOption.IGNORE_CASE
        )

        refRegex.findAll(normText).forEach { m ->
            val rawAliasClean = m.groupValues[1].replace("ª", "").replace("º", "").replace("°", "")
            val rawAliasNorm = BibleReferenceParser.normalizeBookToken(rawAliasClean)
            val book = aliasToBook[rawAliasNorm] ?: return@forEach
            val chapter = m.groupValues[2].toIntOrNull() ?: return@forEach
            val startVerse = m.groupValues[3].toIntOrNull()
            val endVerse = m.groupValues[4].toIntOrNull()?.takeIf { startVerse != null && it >= startVerse }

            // Guard against Portuguese words like "os 3", "na 2", "is 1" without explicit verse separator
            if (startVerse == null && rawAliasNorm in ambiguousChapterOnlyTokens) {
                return@forEach
            }
            // Guard against "Jó" wrongly caught as "Jo" (João)
            val origStart = charMap.getOrNull(m.range.first) ?: return@forEach
            val origEndExclusive = (charMap.getOrNull(m.range.last) ?: m.range.last) + 1
            val origSlice = text.substring(origStart.coerceIn(0, text.length), origEndExclusive.coerceIn(0, text.length)).trim()
            if (rawAliasNorm == "jo" && Regex("""^j[óÓ]""").containsMatchIn(origSlice)) {
                return@forEach
            }
            // Guard against lowercase "jo 3" inside prose unless it has ":" or capitalized
            if (rawAliasNorm.length <= 2 && startVerse == null && origSlice.firstOrNull()?.isLowerCase() == true) {
                return@forEach
            }

            addRef(DetectedBiblicalRef(book, chapter, startVerse, endVerse, origSlice))
        }

        // Preserve order of appearance in text
        return results.sortedBy { text.indexOf(it.rawMatch).let { idx -> if (idx < 0) Int.MAX_VALUE else idx } }
    }

    private fun stripSingleCharAccent(ch: Char): Char = when (ch.lowercaseChar()) {
        'á', 'à', 'â', 'ã', 'ä' -> 'a'
        'é', 'è', 'ê', 'ë' -> 'e'
        'í', 'ì', 'î', 'ï' -> 'i'
        'ó', 'ò', 'ô', 'õ', 'ö' -> 'o'
        'ú', 'ù', 'û', 'ü' -> 'u'
        'ç' -> 'c'
        else -> ch.lowercaseChar()
    }
}

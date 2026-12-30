package com.example.domain

import com.example.data.model.OutlineWithTopics
import com.example.data.model.VerseNote
import java.text.Normalizer
import java.util.Locale

data class ExtractedVerseLink(
    val bookId: Int,
    val chapter: Int,
    val verseStart: Int,
    val verseEnd: Int = verseStart,
    val label: String
) {
    fun containsVerse(targetBookId: Int, targetChapter: Int, targetVerse: Int): Boolean {
        return bookId == targetBookId && chapter == targetChapter && targetVerse in verseStart..verseEnd
    }
}

data class ExtractedStrongLink(
    val code: String
)

data class ExtractedStudyLinks(
    val verseLinks: List<ExtractedVerseLink> = emptyList(),
    val strongLinks: List<ExtractedStrongLink> = emptyList()
) {
    val isEmpty: Boolean get() = verseLinks.isEmpty() && strongLinks.isEmpty()
}

data class VerseBacklinks(
    val citingNotes: List<VerseNote> = emptyList(),
    val citingOutlines: List<OutlineWithTopics> = emptyList()
) {
    val totalCount: Int get() = citingNotes.size + citingOutlines.size
    val isEmpty: Boolean get() = totalCount == 0
}

/**
 * Pure domain engine for:
 * 1) Detecting clickable biblical references ("Rm 8:28", "1Co 13:4-7", "João 3:16") and
 *    Strong codes ("G3056", "H2617") inside user notes and outlines;
 * 2) Computing bidirectional backlinks ("Onde citei este versículo") across notes & outlines;
 * 3) Parsing multi-Strong co-occurrence queries ("G25 + G4102", "H2617 H571").
 */
object StudyCrossLinkEngine {

    private data class BookAliasSpec(
        val id: Int,
        val canonicalAbbr: String,
        val aliases: List<String>
    )

    private val bookSpecs: List<BookAliasSpec> = listOf(
        BookAliasSpec(1, "Gn", listOf("genesis", "gen", "gn")),
        BookAliasSpec(2, "Êx", listOf("exodo", "exod", "ex")),
        BookAliasSpec(3, "Lv", listOf("levitico", "lev", "lv")),
        BookAliasSpec(4, "Nm", listOf("numeros", "num", "nm")),
        BookAliasSpec(5, "Dt", listOf("deuteronomio", "deut", "dt")),
        BookAliasSpec(6, "Js", listOf("josue", "jos", "js")),
        BookAliasSpec(7, "Jz", listOf("juizes", "juiz", "jz")),
        BookAliasSpec(8, "Rt", listOf("rute", "rut", "rt")),
        BookAliasSpec(9, "1Sm", listOf("1 samuel", "1samuel", "1 sm", "1sm", "i samuel", "i sm")),
        BookAliasSpec(10, "2Sm", listOf("2 samuel", "2samuel", "2 sm", "2sm", "ii samuel", "ii sm")),
        BookAliasSpec(11, "1Rs", listOf("1 reis", "1reis", "1 rs", "1rs", "i reis", "i rs")),
        BookAliasSpec(12, "2Rs", listOf("2 reis", "2reis", "2 rs", "2rs", "ii reis", "ii rs")),
        BookAliasSpec(13, "1Cr", listOf("1 cronicas", "1cronicas", "1 cr", "1cr", "i cronicas", "i cr")),
        BookAliasSpec(14, "2Cr", listOf("2 cronicas", "2cronicas", "2 cr", "2cr", "ii cronicas", "ii cr")),
        BookAliasSpec(15, "Ed", listOf("esdras", "esd", "ed")),
        BookAliasSpec(16, "Ne", listOf("neemias", "nee", "ne")),
        BookAliasSpec(17, "Et", listOf("ester", "est", "et")),
        BookAliasSpec(18, "Jó", listOf("jo")), // handled carefully below vs Joao
        BookAliasSpec(19, "Sl", listOf("salmos", "salmo", "sal", "sl")),
        BookAliasSpec(20, "Pv", listOf("proverbios", "prov", "pv")),
        BookAliasSpec(21, "Ec", listOf("eclesiastes", "ecl", "ec")),
        BookAliasSpec(22, "Ct", listOf("canticos", "cantares", "cantico dos canticos", "cant", "ct")),
        BookAliasSpec(23, "Is", listOf("isaias", "isa", "is")),
        BookAliasSpec(24, "Jr", listOf("jeremias", "jer", "jr")),
        BookAliasSpec(25, "Lm", listOf("lamentacoes", "lam", "lm")),
        BookAliasSpec(26, "Ez", listOf("ezequiel", "ezeq", "ez")),
        BookAliasSpec(27, "Dn", listOf("daniel", "dan", "dn")),
        BookAliasSpec(28, "Os", listOf("oseias", "os")),
        BookAliasSpec(29, "Jl", listOf("joel", "jl")),
        BookAliasSpec(30, "Am", listOf("amos", "am")),
        BookAliasSpec(31, "Ob", listOf("obadias", "ob")),
        BookAliasSpec(32, "Jn", listOf("jonas", "jn")),
        BookAliasSpec(33, "Mq", listOf("miqueias", "miq", "mq")),
        BookAliasSpec(34, "Na", listOf("naum", "na")),
        BookAliasSpec(35, "Hc", listOf("habacuque", "hab", "hc")),
        BookAliasSpec(36, "Sf", listOf("sofonias", "sof", "sf")),
        BookAliasSpec(37, "Ag", listOf("ageu", "ag")),
        BookAliasSpec(38, "Zc", listOf("zacarias", "zac", "zc")),
        BookAliasSpec(39, "Ml", listOf("malaquias", "mal", "ml")),
        BookAliasSpec(40, "Mt", listOf("mateus", "mat", "mt")),
        BookAliasSpec(41, "Mc", listOf("marcos", "marc", "mc")),
        BookAliasSpec(42, "Lc", listOf("lucas", "luc", "lc")),
        BookAliasSpec(43, "Jo", listOf("joao", "evangelho de joao")),
        BookAliasSpec(44, "At", listOf("atos", "atos dos apostolos", "at")),
        BookAliasSpec(45, "Rm", listOf("romanos", "rom", "rm")),
        BookAliasSpec(46, "1Co", listOf("1 corintios", "1corintios", "1 cor", "1cor", "1 co", "1co", "i corintios", "i co")),
        BookAliasSpec(47, "2Co", listOf("2 corintios", "2corintios", "2 cor", "2cor", "2 co", "2co", "ii corintios", "ii co")),
        BookAliasSpec(48, "Gl", listOf("galatas", "gal", "gl")),
        BookAliasSpec(49, "Ef", listOf("efesios", "efes", "ef")),
        BookAliasSpec(50, "Fp", listOf("filipenses", "filip", "fp", "fl")),
        BookAliasSpec(51, "Cl", listOf("colossenses", "col", "cl")),
        BookAliasSpec(52, "1Ts", listOf("1 tessalonicenses", "1tessalonicenses", "1 tes", "1tes", "1 ts", "1ts", "i tessalonicenses", "i ts")),
        BookAliasSpec(53, "2Ts", listOf("2 tessalonicenses", "2tessalonicenses", "2 tes", "2tes", "2 ts", "2ts", "ii tessalonicenses", "ii ts")),
        BookAliasSpec(54, "1Tm", listOf("1 timoteo", "1timoteo", "1 tim", "1tim", "1 tm", "1tm", "i timoteo", "i tm")),
        BookAliasSpec(55, "2Tm", listOf("2 timoteo", "2timoteo", "2 tim", "2tim", "2 tm", "2tm", "ii timoteo", "ii tm")),
        BookAliasSpec(56, "Tt", listOf("tito", "tit", "tt")),
        BookAliasSpec(57, "Fm", listOf("filemom", "filemon", "flm", "fm")),
        BookAliasSpec(58, "Hb", listOf("hebreus", "heb", "hb")),
        BookAliasSpec(59, "Tg", listOf("tiago", "tg")),
        BookAliasSpec(60, "1Pe", listOf("1 pedro", "1pedro", "1 ped", "1ped", "1 pe", "1pe", "i pedro", "i pe")),
        BookAliasSpec(61, "2Pe", listOf("2 pedro", "2pedro", "2 ped", "2ped", "2 pe", "2pe", "ii pedro", "ii pe")),
        BookAliasSpec(62, "1Jo", listOf("1 joao", "1joao", "1 jo", "1jo", "i joao", "i jo")),
        BookAliasSpec(63, "2Jo", listOf("2 joao", "2joao", "2 jo", "2jo", "ii joao", "ii jo")),
        BookAliasSpec(64, "3Jo", listOf("3 joao", "3joao", "3 jo", "3jo", "iii joao", "iii jo")),
        BookAliasSpec(65, "Jd", listOf("judas", "jd")),
        BookAliasSpec(66, "Ap", listOf("apocalipse", "apoc", "ap"))
    )

    private val abbrByBookId: Map<Int, String> = bookSpecs.associate { it.id to it.canonicalAbbr }

    // Map normalized alias -> bookId (note: "jo" defaults to João (43) unless accented "jó" is present in original match)
    private val aliasToBookId: Map<String, Int> = buildMap {
        bookSpecs.forEach { spec ->
            spec.aliases.forEach { alias ->
                put(alias, spec.id)
            }
        }
        put("jo", 43)
    }

    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val multiSpaceRegex = Regex("\\s+")

    // Sorted longest aliases first so "1 corintios" matches before "cor", "1 joao" before "joao", etc.
    private val sortedAliasesPattern: String by lazy {
        val allAliases = aliasToBookId.keys
            .sortedByDescending { it.length }
            .map { alias ->
                alias.split(" ").joinToString("\\s*") { Regex.escape(it) }
            }
        allAliases.joinToString("|")
    }

    // Matches: <bookAlias> <chapter>[:.]<verseStart>(-<verseEnd>)?
    // Requires explicit ':' or '.' between chapter and verse to avoid false positives in prose.
    private val verseRefRegex: Regex by lazy {
        Regex(
            pattern = """(?<![A-Za-z0-9])($sortedAliasesPattern)\.?\s+(\d{1,3})\s*[:.]\s*(\d{1,3})(?:\s*[-–—]\s*(\d{1,3}))?(?!\d)""",
            options = setOf(RegexOption.IGNORE_CASE)
        )
    }

    private val strongCodeRegex = Regex("""(?<![A-Za-z0-9])([HhGg])0*(\d{1,4})(?!\d)""")

    private val multiStrongRegex = Regex(
        """^\s*([HhGg])0*(\d{1,4})\s*(?:\+|,|&|\be\b|\band\b|\s)+\s*([HhGg])0*(\d{1,4})\s*$""",
        RegexOption.IGNORE_CASE
    )

    private fun stripAccentsLower(raw: String): String {
        val decomposed = Normalizer.normalize(raw.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return diacriticsRegex.replace(decomposed, "")
    }

    private fun normalizeAliasKey(raw: String): String {
        return stripAccentsLower(raw)
            .replace(".", "")
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    fun normalizeStrongCodeOrNull(rawPrefix: String, rawNumber: String): String? {
        val prefix = rawPrefix.uppercase(Locale.ROOT)
        val num = rawNumber.toIntOrNull() ?: return null
        val maxValid = if (prefix == "H") 8674 else 5624
        if (num !in 1..maxValid) return null
        return "$prefix$num"
    }

    fun parseMultiStrongQuery(query: String): Pair<String, String>? {
        val m = multiStrongRegex.matchEntire(query.trim()) ?: return null
        val codeA = normalizeStrongCodeOrNull(m.groupValues[1], m.groupValues[2]) ?: return null
        val codeB = normalizeStrongCodeOrNull(m.groupValues[3], m.groupValues[4]) ?: return null
        if (codeA == codeB) return null
        return codeA to codeB
    }

    fun extractStudyLinks(rawText: String): ExtractedStudyLinks {
        if (rawText.isBlank()) return ExtractedStudyLinks()
        val plain = RichTextEngine.stripMarkupForPlainText(rawText)
        val normalizedForRegex = buildAccentStrippedSameLength(plain)

        val seenVerses = LinkedHashMap<String, ExtractedVerseLink>()
        verseRefRegex.findAll(normalizedForRegex).forEach { match ->
            val rawBookToken = plain.substring(match.groups[1]!!.range)
            val normKey = normalizeAliasKey(rawBookToken)
            val bookId = if (rawBookToken.trim().equals("Jó", ignoreCase = true)) {
                18 // Livro de Jó
            } else {
                aliasToBookId[normKey]
            } ?: return@forEach

            val chapter = match.groupValues[2].toIntOrNull() ?: return@forEach
            val verseStart = match.groupValues[3].toIntOrNull() ?: return@forEach
            val verseEnd = match.groupValues[4].toIntOrNull()?.coerceAtLeast(verseStart) ?: verseStart
            if (chapter !in 1..150 || verseStart !in 1..176 || verseEnd !in 1..176) return@forEach

            val abbr = abbrByBookId[bookId] ?: rawBookToken.trim()
            val label = if (verseEnd > verseStart) {
                "$abbr $chapter:$verseStart-$verseEnd"
            } else {
                "$abbr $chapter:$verseStart"
            }
            val key = "$bookId:$chapter:$verseStart-$verseEnd"
            seenVerses.putIfAbsent(
                key,
                ExtractedVerseLink(
                    bookId = bookId,
                    chapter = chapter,
                    verseStart = verseStart,
                    verseEnd = verseEnd,
                    label = label
                )
            )
        }

        val seenStrongs = LinkedHashSet<String>()
        strongCodeRegex.findAll(plain).forEach { match ->
            val normalized = normalizeStrongCodeOrNull(match.groupValues[1], match.groupValues[2])
            if (normalized != null) {
                seenStrongs.add(normalized)
            }
        }

        return ExtractedStudyLinks(
            verseLinks = seenVerses.values.toList(),
            strongLinks = seenStrongs.map { ExtractedStrongLink(it) }
        )
    }

    /**
     * Strips Latin accents while preserving 1:1 character indices with the original string
     * so match ranges can be safely sliced back on the original text (e.g. to distinguish "Jó" vs "Jo").
     */
    private fun buildAccentStrippedSameLength(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val base = when (ch) {
                'á', 'à', 'â', 'ã', 'ä' -> 'a'
                'Á', 'À', 'Â', 'Ã', 'Ä' -> 'A'
                'é', 'è', 'ê', 'ë' -> 'e'
                'É', 'È', 'Ê', 'Ë' -> 'E'
                'í', 'ì', 'î', 'ï' -> 'i'
                'Í', 'Ì', 'Î', 'Ï' -> 'I'
                'ó', 'ò', 'ô', 'õ', 'ö' -> 'o'
                'Ó', 'Ò', 'Ô', 'Õ', 'Ö' -> 'O'
                'ú', 'ù', 'û', 'ü' -> 'u'
                'Ú', 'Ù', 'Û', 'Ü' -> 'U'
                'ç' -> 'c'
                'Ç' -> 'C'
                else -> ch
            }
            sb.append(base)
        }
        return sb.toString()
    }

    fun findBacklinksForVerse(
        bookId: Int,
        chapter: Int,
        verse: Int,
        allNotes: List<VerseNote>,
        allOutlines: List<OutlineWithTopics>
    ): VerseBacklinks {
        val citingNotes = allNotes.filter { note ->
            val isSameAnchor = note.bookId == bookId && note.chapter == chapter && note.verse == verse
            if (isSameAnchor) return@filter false
            val combined = "${note.title}\n${note.contentRich}"
            extractStudyLinks(combined).verseLinks.any { it.containsVerse(bookId, chapter, verse) }
        }

        val citingOutlines = allOutlines.filter { item ->
            val matchesTray = item.trayItems.any { tr ->
                tr.bookId == bookId && tr.chapter == chapter && verse in tr.verseStart..tr.verseEnd
            }
            if (matchesTray) return@filter true

            val matchesLinkedCoords = item.topics.any { topic ->
                topic.linkedReferences
                    .split(";", ",", " ")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .any { coord ->
                        val parts = coord.split(":")
                        if (parts.size >= 3) {
                            val b = parts[0].toIntOrNull()
                            val c = parts[1].toIntOrNull()
                            val vRange = parts[2].split("-")
                            val vStart = vRange.firstOrNull()?.toIntOrNull()
                            val vEnd = vRange.getOrNull(1)?.toIntOrNull() ?: vStart
                            b == bookId && c == chapter && vStart != null && vEnd != null && verse in vStart..vEnd
                        } else {
                            false
                        }
                    }
            }
            if (matchesLinkedCoords) return@filter true

            val combinedOutlineText = buildString {
                appendLine(item.outline.baseReference)
                appendLine(item.outline.title)
                appendLine(item.outline.introductionRich)
                appendLine(item.outline.conclusionRich)
                item.topics.forEach { t ->
                    appendLine(t.title)
                    appendLine(t.bodyRich)
                }
            }
            extractStudyLinks(combinedOutlineText).verseLinks.any { it.containsVerse(bookId, chapter, verse) }
        }

        return VerseBacklinks(
            citingNotes = citingNotes,
            citingOutlines = citingOutlines
        )
    }
}

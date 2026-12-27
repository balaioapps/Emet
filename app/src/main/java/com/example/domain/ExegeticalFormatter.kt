package com.example.domain

import java.util.Locale

data class LexicalSenseItem(
    val marker: String?,
    val body: String,
    val isSubSense: Boolean = false
)

/**
 * Formatador exegético que estrutura definições do Dicionário Strong / BDB / Thayer
 * e Comentários Teológicos em parágrafos claros, tópicos numerados e sub-sentidos indentados,
 * evitando blocos de texto corrido confusos ou quebras artificiais após abreviações.
 */
object ExegeticalFormatter {

    // Matches inline sense markers like "1)", "1a)", "2b)", "I.", "II.", "III.", "(1)", "(2)", "(a)", "(b)", "1.", "2."
    private val inlineSenseSplitRegex = Regex(
        """(?<=\s|^)(?=(?:\d+[a-z]\)|\d+\)|\(\d+\)|\([a-z]\)|[I]{1,3}\.|IV\.|\d+\.\s+[A-ZÁÉÍÓÚÂÊÔÃÕÇ"“]))"""
    )

    private val leadingMarkerRegex = Regex(
        """^(\d+[a-z]\)|\d+\)|\(\d+\)|\([a-z]\)|[I]{1,3}\.|IV\.|\d+\.)\s*(.+)$""",
        RegexOption.DOT_MATCHES_ALL
    )

    private val subSenseMarkerRegex = Regex(
        """^(?:\d+[a-z]\)|\([a-z]\)|[a-z]\))$""",
        RegexOption.IGNORE_CASE
    )

    private val abbrevAtEndRegex = Regex(
        """(?i)(?:^|[\s(\[])(?:cp|cf|comp|v|vv|cap|caps|ex|obs|etc|sr|dr|p|n|s|art)\.$"""
    )

    private val redundantStrongPrefixRegex = Regex(
        """^(?:definição\s+strong|strong|significado|sentido\s+principal|glosa)\s*[:\-–]\s*""",
        RegexOption.IGNORE_CASE
    )

    private val englishPosTagRegex = Regex(
        """\((noun|verb|adjective|adj\.?|adverb|adv\.?|preposition|prep\.?|conjunction|conj\.?|pronoun|pron\.?|interjection|interj\.?|particle)\)\s*""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Converte HTML ou texto plano em texto com quebras de linha preservadas para parágrafos.
     */
    fun normalizeHtmlPreservingParagraphs(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""</p\s*>""", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("""<p(?:\s[^>]*)?>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""<li(?:\s[^>]*)?>""", RegexOption.IGNORE_CASE), "\n• ")
            .replace(Regex("""</li\s*>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""<[^>]+>"""), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&hellip;", "…")
            .replace("`", "")
            .replace(Regex("""[ \t]+"""), " ")
            .replace(Regex(""" *\n *"""), "\n")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    }

    /**
     * Higieniza o sentido curto de um verbete Strong, removendo prefixos redundantes,
     * crases, entidades HTML e etiquetas gramaticais em inglês.
     */
    fun cleanStrongShortDef(raw: String): String {
        val base = cleanLexicalText(raw)
            .replace(redundantStrongPrefixRegex, "")
            .trim()
            .trimEnd(';', ',', ' ')
            .trim()
        if (base.isEmpty()) return ""
        return base.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale("pt", "BR")) else ch.toString()
        }
    }

    /**
     * Limpa textos léxicos preservando parágrafos e traduzindo eventuais tags gramaticais residuais.
     */
    fun cleanLexicalText(raw: String): String {
        val normalized = normalizeHtmlPreservingParagraphs(raw)
        if (normalized.isBlank()) return ""
        return englishPosTagRegex.replace(normalized) { match ->
            when (match.groupValues[1].lowercase(Locale.ROOT).trimEnd('.')) {
                "noun" -> "(substantivo) "
                "verb" -> "(verbo) "
                "adjective", "adj" -> "(adjetivo) "
                "adverb", "adv" -> "(advérbio) "
                "preposition", "prep" -> "(preposição) "
                "conjunction", "conj" -> "(conjunção) "
                "pronoun", "pron" -> "(pronome) "
                "interjection", "interj" -> "(interjeição) "
                "particle" -> "(partícula) "
                else -> ""
            }
        }
            .replace(Regex("""[ \t]{2,}"""), " ")
            .trim()
    }

    /**
     * Divide definições léxicas (Strong, BDB, Thayer, Abbott-Smith) em itens estruturados
     * com marcadores (1, 1a, 2, •) e sub-sentidos indentados.
     */
    fun parseLexicalSenses(raw: String): List<LexicalSenseItem> {
        val normalized = cleanLexicalText(raw)
        if (normalized.isBlank()) return emptyList()

        // First split by explicit newlines
        val rawLines = normalized
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        // Then split each line by inline sense markers ("1)", "1a)", "2)", etc.)
        val segments = mutableListOf<String>()
        for (line in rawLines) {
            val parts = line.split(inlineSenseSplitRegex)
                .map { it.trim().trimEnd(';').trim() }
                .filter { it.isNotBlank() }
            if (parts.size > 1) {
                segments.addAll(parts)
            } else {
                segments.add(line)
            }
        }

        val items = mutableListOf<LexicalSenseItem>()
        for (seg in segments) {
            val match = leadingMarkerRegex.find(seg)
            if (match != null) {
                val rawMarker = match.groupValues[1].trim()
                val cleanMarker = rawMarker.trim('(', ')', '.')
                val body = match.groupValues[2].trim()
                val isSub = subSenseMarkerRegex.matches(rawMarker)
                if (body.isNotBlank()) {
                    // If a single sense body is very long and has semicolons, split after major semicolons
                    val subClauses = splitLongLexicalClause(body)
                    subClauses.forEachIndexed { idx, clause ->
                        items.add(
                            LexicalSenseItem(
                                marker = if (idx == 0) cleanMarker else "•",
                                body = clause,
                                isSubSense = isSub || idx > 0
                            )
                        )
                    }
                }
            } else {
                val subClauses = splitLongLexicalClause(seg)
                if (subClauses.size > 1) {
                    subClauses.forEach { clause ->
                        items.add(
                            LexicalSenseItem(
                                marker = "•",
                                body = clause,
                                isSubSense = false
                            )
                        )
                    }
                } else {
                    items.add(
                        LexicalSenseItem(
                            marker = if (segments.size > 1) "•" else null,
                            body = seg,
                            isSubSense = false
                        )
                    )
                }
            }
        }
        return items
    }

    private fun splitLongLexicalClause(text: String): List<String> {
        val trimmed = text.trim()
        if (trimmed.length <= 180) return listOf(trimmed)

        // Split on "; " when the definition is long
        if (trimmed.contains("; ")) {
            val parts = trimmed.split("; ")
                .map { it.trim() }
                .filter { it.length >= 3 }
            if (parts.size >= 2) {
                return parts.map { part ->
                    part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                }
            }
        }

        // Otherwise split long multi-sentence blocks every 2 sentences safely
        val sentences = splitSentencesSafely(trimmed)
        if (sentences.size <= 2) return listOf(trimmed)

        return sentences.chunked(2).map { it.joinToString(" ") }
    }

    /**
     * Limpa pequenos vícios de tradução/formatação em comentários bíblicos preservando o sentido fiel.
     */
    fun cleanCommentaryText(raw: String): String {
        val normalized = normalizeHtmlPreservingParagraphs(raw)
        if (normalized.isBlank()) return ""
        return normalized
            .replace(Regex("""\bcp\s+(\d)""", RegexOption.IGNORE_CASE), "cap. $1")
            .replace(Regex("""\bde capítulo\s+(\d)""", RegexOption.IGNORE_CASE), "do capítulo $1")
            .replace(Regex("""\bEste expressão\b"""), "Esta expressão")
            .replace(Regex("""\beste expressão\b"""), "esta expressão")
            .replace(Regex("""\s*•\s*"""), "\n• ")
            .replace(Regex("""[ \t]{2,}"""), " ")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    }

    /**
     * Divide sentenças respeitando abreviações comuns ("cp.", "cf.", "v.", "vv.", "cap.", "ex.")
     * e notações bíblicas ("Gn 1.1", "1.5") para evitar cortes artificiais de parágrafos.
     */
    fun splitSentencesSafely(text: String): List<String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        val rawParts = trimmed.split(Regex("""(?<=[.!?])\s+(?=[A-ZÁÉÍÓÚÂÊÔÃÕÇ"“(\[])"""))
        if (rawParts.size <= 1) return listOf(trimmed)

        val merged = mutableListOf<String>()
        for (part in rawParts) {
            val cleaned = part.trim()
            if (cleaned.isEmpty()) continue
            val prev = merged.lastOrNull()
            if (prev != null && abbrevAtEndRegex.containsMatchIn(prev)) {
                merged[merged.lastIndex] = "$prev $cleaned"
            } else {
                merged.add(cleaned)
            }
        }
        return merged
    }

    /**
     * Formata comentários bíblicos (Aquifer / Tyndale, Matthew Henry, JFB, Notas Massoréticas) em
     * parágrafos e marcadores legíveis, separando bullets inline (`•`), tópicos numerados e blocos longos.
     */
    fun formatCommentaryParagraphs(raw: String): List<String> {
        val cleaned = cleanCommentaryText(raw)
        if (cleaned.isBlank()) return emptyList()

        // Split by explicit paragraph breaks and inline bullet markers
        val initialBlocks = cleaned
            .split(Regex("""\n+"""))
            .map { block ->
                val t = block.trim()
                if (t.startsWith("•")) {
                    val bulletBody = t.removePrefix("•").trim()
                        .replaceFirstChar { ch ->
                            if (ch.isLowerCase()) ch.titlecase(Locale("pt", "BR")) else ch.toString()
                        }
                    if (bulletBody.isNotBlank()) "• $bulletBody" else ""
                } else {
                    t
                }
            }
            .filter { it.isNotBlank() }

        // Split inline numbered points like "(1) Texto", "(2) Texto", "1. Texto", "2. Texto", "I. Texto"
        val numberedPointSplit = Regex(
            """(?:(?<=[.!?;:])\s+(?=(?:\(\d+\.?\)\s+|\[\d+\.?\]\s+|\d+\.\s+[A-ZÁÉÍÓÚÂÊÔÃÕÇ]|[I]{1,3}\.\s+[A-ZÁÉÍÓÚÂÊÔÃÕÇ]|(?:Primeiro|Segundo|Terceiro|Quarto|First|Secondly|Thirdly)[,:]))|\s+(?=(?:\(\d+\.?\)\s+[A-ZÁÉÍÓÚÂÊÔÃÕÇ]|\[\d+\.?\]\s+[A-ZÁÉÍÓÚÂÊÔÃÕÇ])))"""
        )

        val expandedBlocks = mutableListOf<String>()
        for (block in initialBlocks) {
            val parts = block.split(numberedPointSplit)
                .map { it.trim() }
                .filter { it.isNotBlank() }
            expandedBlocks.addAll(parts)
        }

        // Break any remaining overly long paragraph (> 320 chars) into comfortable 2-3 sentence paragraphs
        val finalParagraphs = mutableListOf<String>()
        for (block in expandedBlocks) {
            if (block.length <= 320) {
                finalParagraphs.add(block)
            } else {
                val sentences = splitSentencesSafely(block)
                if (sentences.size <= 2) {
                    finalParagraphs.add(block)
                } else {
                    val current = StringBuilder()
                    var countInPara = 0
                    for (sent in sentences) {
                        if (countInPara >= 2 && (current.length + sent.length > 290)) {
                            finalParagraphs.add(current.toString().trim())
                            current.clear()
                            countInPara = 0
                        }
                        if (current.isNotEmpty()) current.append(' ')
                        current.append(sent)
                        countInPara++
                    }
                    if (current.isNotEmpty()) {
                        finalParagraphs.add(current.toString().trim())
                    }
                }
            }
        }

        return finalParagraphs.ifEmpty { listOf(cleaned) }
    }

    /**
     * Limpa e separa etimologia e resumo de uso do Strong, evitando repetir rótulos genéricos
     * ou códigos brutos de morfologia ("Morfologia: G:N-M").
     */
    fun cleanEtymologyAndUsage(
        etymology: String,
        usageSummary: String
    ): Pair<String?, String?> {
        val genericLabels = setOf(
            "Léxico Hebraico Completo (BDB + Strong)",
            "Léxico Grego Completo (Abbott-Smith + Strong)",
            "Léxico Strong JSON",
            "Léxico completo salvo para consulta offline"
        )
        val cleanEtym = cleanLexicalText(etymology)
            .takeIf { it.isNotBlank() && it !in genericLabels && !it.startsWith("Base Léxica") }

        val cleanUsage = cleanLexicalText(usageSummary)
            .replace(Regex("""Morfologia:\s*[A-Za-z0-9:\-/]+\s*·?\s*""", RegexOption.IGNORE_CASE), "")
            .trim()
            .takeIf { it.isNotBlank() && it !in genericLabels && !it.startsWith("Importado de") }

        return cleanEtym to cleanUsage
    }

    /**
     * Consolida definições de Strong, BDB/Thayer e Abbott-Smith em uma única lista de acepções
     * sem duplicatas, separando apenas acréscimos genuínos de fontes clássicas para expansão opcional.
     */
    fun consolidateStrongEntry(
        shortDef: String,
        detailedDef: String,
        bdbThayerDef: String,
        abbottSmithNotes: String,
        etymology: String,
        usageSummary: String,
        isHebrew: Boolean
    ): ConsolidatedLexiconView {
        val cleanShort = cleanStrongShortDef(shortDef)
        val seenNormalized = mutableSetOf<String>()
        if (cleanShort.isNotBlank()) {
            seenNormalized += normalizeComparisonKey(cleanShort)
        }

        fun filterNewSenses(rawSenses: List<LexicalSenseItem>): List<LexicalSenseItem> {
            val result = mutableListOf<LexicalSenseItem>()
            for (sense in rawSenses) {
                val key = normalizeComparisonKey(sense.body)
                if (key.isBlank()) continue
                val isDuplicateOfSeen = seenNormalized.any { seen ->
                    seen == key ||
                        (key.length >= 12 && seen.contains(key)) ||
                        (seen.length >= 12 && key.contains(seen) && key.length <= seen.length + 18)
                }
                if (!isDuplicateOfSeen) {
                    seenNormalized += key
                    result += sense
                }
            }
            return result
        }

        val parsedDetailed = parseLexicalSenses(detailedDef)
        val filteredDetailed = filterNewSenses(parsedDetailed)

        val parsedBdbThayer = parseLexicalSenses(bdbThayerDef)
        val filteredBdbThayer = filterNewSenses(parsedBdbThayer)

        // Se a definição detalhada estiver vazia ou repetida, promove os sentidos do BDB/Thayer para a lista principal
        val unifiedSenses: List<LexicalSenseItem>
        val remainingBdbThayer: List<LexicalSenseItem>
        if (filteredDetailed.isEmpty() && filteredBdbThayer.isNotEmpty()) {
            unifiedSenses = filteredBdbThayer
            remainingBdbThayer = emptyList()
        } else {
            unifiedSenses = filteredDetailed
            remainingBdbThayer = filteredBdbThayer
        }

        val classicalAdditions = mutableListOf<ClassicalSourceAddition>()
        if (remainingBdbThayer.isNotEmpty()) {
            classicalAdditions += ClassicalSourceAddition(
                sourceTitle = if (isHebrew) "Léxico BDB (Brown-Driver-Briggs)" else "Léxico Thayer (Grego do NT)",
                senses = remainingBdbThayer,
                paragraphs = emptyList()
            )
        }

        if (abbottSmithNotes.isNotBlank()) {
            val distinctParagraphs = formatCommentaryParagraphs(abbottSmithNotes).filter { para ->
                val key = normalizeComparisonKey(para)
                key.isNotBlank() && seenNormalized.none { seen ->
                    seen == key || (key.length >= 16 && seen.contains(key))
                }
            }
            distinctParagraphs.forEach { seenNormalized += normalizeComparisonKey(it) }
            if (distinctParagraphs.isNotEmpty()) {
                classicalAdditions += ClassicalSourceAddition(
                    sourceTitle = if (isHebrew) "Notas Léxicas & Etimologia Hebraica" else "Abbott-Smith & Etimologia Grega",
                    senses = emptyList(),
                    paragraphs = distinctParagraphs
                )
            }
        }

        val (cleanEtymology, cleanUsage) = cleanEtymologyAndUsage(etymology, usageSummary)
        val filteredUsage = cleanUsage?.takeIf { usage ->
            val key = normalizeComparisonKey(usage)
            key.isNotBlank() && seenNormalized.none { it == key }
        }

        return ConsolidatedLexiconView(
            primaryShortDef = cleanShort,
            unifiedSenses = unifiedSenses,
            etymology = cleanEtymology,
            usageSummary = filteredUsage,
            classicalAdditions = classicalAdditions
        )
    }

    private fun normalizeComparisonKey(text: String): String {
        val decomposed = java.text.Normalizer.normalize(text.lowercase(), java.text.Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .replace(Regex("""^[\d\.\)\(\-•\s]+"""), "")
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}

data class ClassicalSourceAddition(
    val sourceTitle: String,
    val senses: List<LexicalSenseItem>,
    val paragraphs: List<String>
)

data class ConsolidatedLexiconView(
    val primaryShortDef: String,
    val unifiedSenses: List<LexicalSenseItem>,
    val etymology: String?,
    val usageSummary: String?,
    val classicalAdditions: List<ClassicalSourceAddition>
)

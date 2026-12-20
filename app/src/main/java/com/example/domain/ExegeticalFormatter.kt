package com.example.domain

data class LexicalSenseItem(
    val marker: String?,
    val body: String,
    val isSubSense: Boolean = false
)

/**
 * Formatador exegético que estrutura definições do Dicionário Strong / BDB / Thayer
 * e Comentários Teológicos em parágrafos claros, tópicos numerados e sub-sentidos indentados,
 * evitando blocos de texto corrido confusos.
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
            .replace(Regex("""[ \t]+"""), " ")
            .replace(Regex(""" *\n *"""), "\n")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    }

    /**
     * Divide definições léxicas (Strong, BDB, Thayer, Abbott-Smith) em itens estruturados
     * com marcadores (1, 1a, 2, •) e sub-sentidos indentados.
     */
    fun parseLexicalSenses(raw: String): List<LexicalSenseItem> {
        val normalized = normalizeHtmlPreservingParagraphs(raw)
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

        // Split on "; " or " — " when the definition is long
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

        // Otherwise split long multi-sentence blocks every 2 sentences
        val sentences = trimmed.split(Regex("""(?<=[.!?])\s+(?=[A-ZÁÉÍÓÚÂÊÔÃÕÇ"“(])"""))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (sentences.size <= 2) return listOf(trimmed)

        return sentences.chunked(2).map { it.joinToString(" ") }
    }

    /**
     * Formata comentários bíblicos (Matthew Henry, JFB, Notas Massoréticas) em parágrafos
     * bem espaçados e legíveis, separando tópicos numerados e blocos longos de sentenças.
     */
    fun formatCommentaryParagraphs(raw: String): List<String> {
        val normalized = normalizeHtmlPreservingParagraphs(raw)
        if (normalized.isBlank()) return emptyList()

        // Split by explicit paragraph breaks first
        val initialBlocks = normalized
            .split(Regex("""\n+"""))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        // Split inline numbered points like "(1.)", "(2.)", "1.", "2.", "I.", "II."
        val numberedPointSplit = Regex(
            """(?<=[.!?;:])\s+(?=(?:\(\d+\.?\)|\[\d+\.?\ ]|\d+\.\s+[A-ZÁÉÍÓÚÂÊÔÃÕÇ]|[I]{1,3}\.\s+[A-ZÁÉÍÓÚÂÊÔÃÕÇ]|(?:Primeiro|Segundo|Terceiro| Quarto|First|Secondly|Thirdly)[,:]))"""
        )

        val expandedBlocks = mutableListOf<String>()
        for (block in initialBlocks) {
            val parts = block.split(numberedPointSplit)
                .map { it.trim() }
                .filter { it.isNotBlank() }
            expandedBlocks.addAll(parts)
        }

        // Break any remaining overly long paragraph (> 300 chars) into comfortable 2-3 sentence paragraphs
        val finalParagraphs = mutableListOf<String>()
        val sentenceSplitRegex = Regex("""(?<=[.!?])\s+(?=[A-ZÁÉÍÓÚÂÊÔÃÕÇ"“(\[])""")

        for (block in expandedBlocks) {
            if (block.length <= 300) {
                finalParagraphs.add(block)
            } else {
                val sentences = block.split(sentenceSplitRegex)
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                if (sentences.size <= 2) {
                    finalParagraphs.add(block)
                } else {
                    val current = StringBuilder()
                    var countInPara = 0
                    for (sent in sentences) {
                        if (countInPara >= 2 && (current.length + sent.length > 280)) {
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

        return finalParagraphs.ifEmpty { listOf(normalized) }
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
        val cleanEtym = etymology.trim()
            .takeIf { it.isNotBlank() && it !in genericLabels && !it.startsWith("Base Léxica") }

        val cleanUsage = usageSummary.trim()
            .replace(Regex("""Morfologia:\s*[A-Za-z0-9:\-/]+\s*·?\s*""", RegexOption.IGNORE_CASE), "")
            .trim()
            .takeIf { it.isNotBlank() && it !in genericLabels && !it.startsWith("Importado de") }

        return cleanEtym to cleanUsage
    }
}

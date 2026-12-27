package com.example.domain

import com.example.data.model.VerseCommentary

data class PericopeSpan(
    val startChapter: Int,
    val startVerse: Int,
    val endChapter: Int,
    val endVerse: Int
) {
    val isSingleVerse: Boolean
        get() = startChapter == endChapter && startVerse == endVerse

    fun rangeLabelForChapter(chapter: Int): String {
        return when {
            startChapter == endChapter && startChapter == chapter && startVerse < endVerse ->
                "v. $startVerse–$endVerse"
            startChapter < endChapter ->
                "$startChapter:$startVerse–$endChapter:$endVerse"
            else ->
                "v. $startVerse"
        }
    }

    fun coversVerse(chapter: Int, verse: Int, maxVerseInStartChapter: Int = 200): Boolean {
        if (chapter < startChapter || chapter > endChapter) return false
        return when {
            startChapter == endChapter -> verse in startVerse..endVerse
            chapter == startChapter -> verse in startVerse..maxVerseInStartChapter
            chapter == endChapter -> verse in 1..endVerse
            else -> true
        }
    }

    fun spanSizeEstimate(): Int {
        return if (startChapter == endChapter) {
            (endVerse - startVerse + 1).coerceAtLeast(1)
        } else {
            ((endChapter - startChapter) * 40) + endVerse
        }
    }
}

data class ResolvedVerseCommentary(
    val commentary: VerseCommentary,
    val isPericopeContext: Boolean,
    val rangeLabel: String? = null
)

/**
 * Resolve o intervalo real (inclusive entre capítulos) de comentários de perícope
 * (`AOSN_PERICOPE` e faixas `cap.v1–v2` / `cap1.v1–cap2.v2`) para que apareçam em todos
 * os versículos cobertos pela passagem, mantendo a nota específica do versículo no topo.
 */
object PericopeRangeResolver {

    private val crossChapterRegex = Regex(
        """(?:^|\s)(\d+)\s*[:.]\s*(\d+)\s*[–\-—]\s*(\d+)\s*[:.]\s*(\d+)\s*$"""
    )
    private val sameChapterVerseRangeRegex = Regex(
        """(?:^|\s)(\d+)\s*[:.]\s*(\d+)\s*[–\-—]\s*(\d+)\s*$"""
    )
    private val explicitVerseRangeRegex = Regex(
        """\bvv?\.?\s*(\d+)\s*[–\-—]\s*(\d+)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val chapterSpanOnlyRegex = Regex(
        """(?:^|\s)[A-Za-zÁÉÍÓÚÂÊÔÃÕÇáéíóúâêôãõç]+\s+(\d+)\s*[–\-—]\s*(\d+)\s*$"""
    )

    fun parsePericopeSpan(commentary: VerseCommentary): PericopeSpan? {
        val title = commentary.title.trim()
        val anchorChapter = commentary.chapter.coerceAtLeast(1)
        val anchorVerse = commentary.verse.coerceAtLeast(1)
        val isPericopeType = commentary.type.contains("PERICOPE", ignoreCase = true)

        if (title.isNotBlank()) {
            crossChapterRegex.find(title)?.let { m ->
                val sCh = m.groupValues[1].toIntOrNull()
                val sV = m.groupValues[2].toIntOrNull()
                val eCh = m.groupValues[3].toIntOrNull()
                val eV = m.groupValues[4].toIntOrNull()
                if (sCh != null && sV != null && eCh != null && eV != null &&
                    (eCh > sCh || (eCh == sCh && eV >= sV))
                ) {
                    return PericopeSpan(sCh, sV, eCh, eV)
                }
            }

            sameChapterVerseRangeRegex.find(title)?.let { m ->
                val ch = m.groupValues[1].toIntOrNull()
                val sV = m.groupValues[2].toIntOrNull()
                val eV = m.groupValues[3].toIntOrNull()
                if (ch != null && sV != null && eV != null && eV >= sV) {
                    return PericopeSpan(ch, sV, ch, eV)
                }
            }

            explicitVerseRangeRegex.find(title)?.let { m ->
                val sV = m.groupValues[1].toIntOrNull()
                val eV = m.groupValues[2].toIntOrNull()
                if (sV != null && eV != null && eV >= sV) {
                    return PericopeSpan(anchorChapter, sV, anchorChapter, eV)
                }
            }

            if (isPericopeType) {
                chapterSpanOnlyRegex.find(title)?.let { m ->
                    val sCh = m.groupValues[1].toIntOrNull()
                    val eCh = m.groupValues[2].toIntOrNull()
                    if (sCh != null && eCh != null && eCh > sCh && sCh == anchorChapter && anchorVerse == 1) {
                        return PericopeSpan(sCh, 1, eCh, 176)
                    }
                }
            }
        }

        return if (isPericopeType) {
            PericopeSpan(anchorChapter, anchorVerse, anchorChapter, anchorVerse)
        } else {
            null
        }
    }

    fun resolveChapterCommentaries(
        bookId: Int,
        chapter: Int,
        rawCommentaries: List<VerseCommentary>,
        maxVerseInChapter: Int
    ): Map<Int, List<ResolvedVerseCommentary>> {
        if (rawCommentaries.isEmpty()) return emptyMap()
        val effectiveMaxVerse = maxVerseInChapter.coerceAtLeast(1)

        data class RankedCandidate(
            val resolved: ResolvedVerseCommentary,
            val spanEstimate: Int
        )

        val buckets = HashMap<Int, MutableList<RankedCandidate>>()

        for (commentary in rawCommentaries) {
            if (commentary.bookId != bookId) continue
            val isPericopeType = commentary.type.contains("PERICOPE", ignoreCase = true)
            val span = parsePericopeSpan(commentary)

            if (isPericopeType && span != null) {
                if (chapter < span.startChapter || chapter > span.endChapter) continue

                val startV = when {
                    chapter == span.startChapter -> span.startVerse
                    else -> 1
                }.coerceIn(1, effectiveMaxVerse)

                val endV = when {
                    chapter == span.endChapter -> span.endVerse.coerceAtMost(effectiveMaxVerse)
                    else -> effectiveMaxVerse
                }

                if (startV > endV) continue

                val isActualRange = !span.isSingleVerse
                val label = if (isActualRange) span.rangeLabelForChapter(chapter) else null
                val spanEstimate = span.spanSizeEstimate()

                for (v in startV..endV) {
                    buckets.getOrPut(v) { mutableListOf() }.add(
                        RankedCandidate(
                            resolved = ResolvedVerseCommentary(
                                commentary = commentary,
                                isPericopeContext = isActualRange,
                                rangeLabel = label
                            ),
                            spanEstimate = spanEstimate
                        )
                    )
                }
            } else if (commentary.chapter == chapter && commentary.verse in 1..effectiveMaxVerse) {
                buckets.getOrPut(commentary.verse) { mutableListOf() }.add(
                    RankedCandidate(
                        resolved = ResolvedVerseCommentary(
                            commentary = commentary,
                            isPericopeContext = false,
                            rangeLabel = null
                        ),
                        spanEstimate = 0
                    )
                )
            }
        }

        val result = HashMap<Int, List<ResolvedVerseCommentary>>(buckets.size)
        for ((v, list) in buckets) {
            result[v] = list
                .sortedWith(
                    compareBy<RankedCandidate>(
                        { it.resolved.isPericopeContext },
                        { it.spanEstimate },
                        { it.resolved.commentary.id }
                    )
                )
                .map { it.resolved }
                .distinctBy { it.commentary.id }
        }
        return result
    }

    fun resolveForSingleVerse(
        bookId: Int,
        chapter: Int,
        verse: Int,
        rawCommentaries: List<VerseCommentary>
    ): List<ResolvedVerseCommentary> {
        if (rawCommentaries.isEmpty() || verse <= 0) return emptyList()
        val maxV = maxOf(verse, rawCommentaries.maxOfOrNull { it.verse } ?: verse)
        return resolveChapterCommentaries(bookId, chapter, rawCommentaries, maxV)[verse].orEmpty()
    }
}

package com.example.domain

import com.example.data.model.BibleVerse
import com.example.data.model.InterlinearWord
import com.example.data.model.StrongEntry
import com.example.data.model.StrongGlossStat
import com.example.data.model.VerseCommentary
import java.util.Locale

data class OriginalTermSlideItem(
    val id: String,
    val originalText: String,
    val transliteration: String,
    val strongCode: String,
    val termTitlePt: String,
    val meaningSummary: String,
    val isHebrew: Boolean,
    val included: Boolean = true
)

data class TheologicalSynthesisPayload(
    val title: String,
    val sourceLabel: String = "SÍNTESE TEOLÓGICA",
    val topics: List<String> = emptyList(),
    val originalTerms: List<OriginalTermSlideItem> = emptyList(),
    val applicationText: String = "",
    val includeApplication: Boolean = applicationText.isNotBlank()
) {
    val activeOriginalTerms: List<OriginalTermSlideItem>
        get() = originalTerms.filter { it.included && (it.originalText.isNotBlank() || it.meaningSummary.isNotBlank()) }

    val activeTopics: List<String>
        get() = topics.map { it.trim() }.filter { it.isNotBlank() }

    val hasActiveApplication: Boolean
        get() = includeApplication && applicationText.trim().isNotBlank()

    fun topicsAsMultilineText(): String = activeTopics.joinToString("\n")

    fun buildStaticCardBody(): String {
        val lines = mutableListOf<String>()
        activeTopics.take(3).forEach { topic ->
            lines.add(topic.take(150))
        }
        activeOriginalTerms.firstOrNull()?.let { term ->
            val header = buildString {
                if (term.originalText.isNotBlank()) append(term.originalText)
                if (term.transliteration.isNotBlank()) {
                    if (isNotEmpty()) append(" ")
                    append("(${term.transliteration}")
                    if (term.strongCode.isNotBlank()) append(" · ${term.strongCode}")
                    append(")")
                } else if (term.strongCode.isNotBlank()) {
                    if (isNotEmpty()) append(" ")
                    append("(${term.strongCode})")
                }
            }
            val termLine = buildString {
                if (header.isNotBlank()) append(header).append(": ")
                if (term.termTitlePt.isNotBlank()) append(term.termTitlePt).append(" — ")
                append(term.meaningSummary.take(110))
            }.trim()
            if (termLine.isNotBlank()) lines.add(termLine)
        }
        if (lines.isEmpty() && hasActiveApplication) {
            lines.add(applicationText.trim().take(180))
        }
        return lines.joinToString("\n").take(420)
    }
}

object TheologicalSynthesisVideoBuilder {

    fun buildPayload(
        verse: BibleVerse,
        bookName: String,
        sense: StrongTheologicalSense?,
        interlinearWords: List<InterlinearWord>,
        commentaries: List<VerseCommentary> = emptyList()
    ): TheologicalSynthesisPayload? {
        val resolvedSense = sense ?: TheologicalAndTskCatalog.resolveVerseTheologicalSense(
            bookId = verse.bookId,
            chapter = verse.chapter,
            verse = verse.verse,
            verseText = verse.text,
            interlinearWords = interlinearWords,
            commentaries = commentaries
        )

        val isHebrew = verse.bookId <= 39
        val curatedTerms = extractCuratedOriginalTerms(interlinearWords, isHebrew)
        val terms = if (curatedTerms.isNotEmpty()) {
            curatedTerms
        } else {
            extractFallbackKeyTerms(interlinearWords, isHebrew)
        }

        if (resolvedSense == null && terms.isEmpty()) {
            return null
        }

        val topics = buildTopicsFromSense(resolvedSense)
        val application = resolvedSense?.applicationOrContext?.trim().orEmpty()
        val cleanTitle = resolvedSense?.title
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: terms.firstOrNull()?.termTitlePt?.takeIf { it.isNotBlank() }
            ?: "Síntese · $bookName ${verse.chapter}:${verse.verse}"

        return TheologicalSynthesisPayload(
            title = cleanTitle.take(72),
            sourceLabel = "SÍNTESE TEOLÓGICA",
            topics = topics,
            originalTerms = terms,
            applicationText = application,
            includeApplication = application.isNotBlank()
        )
    }

    private fun buildTopicsFromSense(sense: StrongTheologicalSense?): List<String> {
        if (sense == null) return emptyList()
        val rawSegments = mutableListOf<String>()

        fun appendSplitSegments(raw: String) {
            val cleaned = raw.replace(Regex("\\s+"), " ").trim()
            if (cleaned.isBlank()) return
            if (cleaned.length <= 195) {
                rawSegments.add(cleaned)
                return
            }
            val sentences = cleaned.split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() }
            if (sentences.size <= 1) {
                rawSegments.add(cleaned.take(220).trim())
                return
            }
            var buffer = StringBuilder()
            for (sentence in sentences) {
                if (buffer.isNotEmpty() && buffer.length + sentence.length + 1 > 190) {
                    rawSegments.add(buffer.toString().trim())
                    buffer = StringBuilder(sentence)
                } else {
                    if (buffer.isNotEmpty()) buffer.append(' ')
                    buffer.append(sentence)
                }
            }
            if (buffer.isNotEmpty()) {
                rawSegments.add(buffer.toString().trim())
            }
        }

        appendSplitSegments(sense.meaningSummary)
        if (sense.theologicalInsight.isNotBlank() &&
            !sense.theologicalInsight.equals(sense.meaningSummary, ignoreCase = true)
        ) {
            appendSplitSegments(sense.theologicalInsight)
        }

        return rawSegments
            .distinctBy { it.lowercase(Locale.ROOT) }
            .take(5)
    }

    private fun extractCuratedOriginalTerms(
        interlinearWords: List<InterlinearWord>,
        isHebrew: Boolean
    ): List<OriginalTermSlideItem> {
        val seenKeys = HashSet<String>()
        val result = mutableListOf<OriginalTermSlideItem>()

        for (word in interlinearWords) {
            val dict = TheologicalAndTskCatalog.findDictionaryEntryByStrongCode(word.strongCode)
            val showcase = TheologicalAndTskCatalog.findDailyHighlightByStrongCode(word.strongCode)
            if (dict == null && showcase == null) continue

            val termTitle = dict?.termPt ?: "Sentido em Destaque"
            val dedupKey = "${word.strongCode.uppercase(Locale.ROOT)}_${termTitle.lowercase(Locale.ROOT)}"
            if (!seenKeys.add(dedupKey)) continue

            val summary = (showcase?.originalMeaning ?: dict?.summary.orEmpty())
                .replace(Regex("\\s+"), " ")
                .trim()
            if (summary.isBlank()) continue

            result.add(
                OriginalTermSlideItem(
                    id = "${word.strongCode}_${word.wordOrder}",
                    originalText = word.originalText.trim(),
                    transliteration = word.transliteration.trim(),
                    strongCode = word.strongCode.trim().uppercase(Locale.ROOT),
                    termTitlePt = termTitle.trim(),
                    meaningSummary = summary.take(230),
                    isHebrew = isHebrew,
                    included = result.size < 4
                )
            )
            if (result.size >= 6) break
        }
        return result
    }

    private fun extractFallbackKeyTerms(
        interlinearWords: List<InterlinearWord>,
        isHebrew: Boolean
    ): List<OriginalTermSlideItem> {
        val seenCodes = HashSet<String>()
        val keyWords = interlinearWords.filter { TheologicalAndTskCatalog.isKeyInterlinearWord(it) }
        val result = mutableListOf<OriginalTermSlideItem>()

        for (word in keyWords) {
            val code = word.strongCode.trim().uppercase(Locale.ROOT)
            if (code.isBlank() || !seenCodes.add(code)) continue
            val gloss = word.glossPt.trim()
            if (word.originalText.isBlank() || gloss.isBlank()) continue
            val morphDesc = MorphologyDecoder.shortPosLabel(word.morphCode)?.trim().orEmpty()
            val meaning = if (morphDesc.isNotBlank()) {
                "Traduzido como “$gloss” ($morphDesc)."
            } else {
                "Traduzido no versículo como “$gloss”."
            }
            result.add(
                OriginalTermSlideItem(
                    id = "${code}_${word.wordOrder}",
                    originalText = word.originalText.trim(),
                    transliteration = word.transliteration.trim(),
                    strongCode = code,
                    termTitlePt = gloss.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(Locale("pt", "BR")) else ch.toString()
                    },
                    meaningSummary = meaning,
                    isHebrew = isHebrew,
                    included = result.size < 3
                )
            )
            if (result.size >= 4) break
        }
        return result
    }

    private fun splitIntoReadableTopics(vararg blocks: String): List<String> {
        val rawSegments = mutableListOf<String>()
        for (raw in blocks) {
            val cleaned = raw.replace(Regex("\\s+"), " ").trim()
            if (cleaned.isBlank()) continue
            if (cleaned.length <= 195) {
                rawSegments.add(cleaned)
                continue
            }
            val sentences = cleaned.split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() }
            if (sentences.size <= 1) {
                rawSegments.add(cleaned.take(220).trim())
                continue
            }
            var buffer = StringBuilder()
            for (sentence in sentences) {
                if (buffer.isNotEmpty() && buffer.length + sentence.length + 1 > 190) {
                    rawSegments.add(buffer.toString().trim())
                    buffer = StringBuilder(sentence)
                } else {
                    if (buffer.isNotEmpty()) buffer.append(' ')
                    buffer.append(sentence)
                }
            }
            if (buffer.isNotEmpty()) {
                rawSegments.add(buffer.toString().trim())
            }
        }
        return rawSegments
            .distinctBy { it.lowercase(Locale.ROOT) }
            .take(5)
    }

    fun buildPayloadFromDictionaryEntry(
        entry: TheologicalDictionaryEntry,
        resolvedStrongs: List<StrongEntry> = emptyList()
    ): TheologicalSynthesisPayload {
        val topics = splitIntoReadableTopics(entry.summary, entry.biblicalTheology)
        val strongByUpper = resolvedStrongs.associateBy { it.code.uppercase(Locale.ROOT) }
        val terms = mutableListOf<OriginalTermSlideItem>()
        entry.strongCodes.forEachIndexed { idx, rawCode ->
            val upper = rawCode.trim().uppercase(Locale.ROOT)
            val resolved = strongByUpper[upper]
            val isHebrew = resolved?.language == "HEBREW" || upper.startsWith("H")
            val meaning = resolved?.shortDef?.takeIf { it.isNotBlank() }
                ?: entry.summary.take(180)
            terms.add(
                OriginalTermSlideItem(
                    id = "dict_${entry.id}_${upper}_$idx",
                    originalText = resolved?.lemma?.takeIf { it.isNotBlank() } ?: entry.originalTerms.take(36),
                    transliteration = resolved?.transliteration?.takeIf { it.isNotBlank() } ?: "",
                    strongCode = upper,
                    termTitlePt = entry.termPt,
                    meaningSummary = meaning.take(230),
                    isHebrew = isHebrew,
                    included = idx < 3
                )
            )
        }
        if (terms.isEmpty() && entry.originalTerms.isNotBlank()) {
            terms.add(
                OriginalTermSlideItem(
                    id = "dict_${entry.id}_orig",
                    originalText = entry.originalTerms.take(40),
                    transliteration = "",
                    strongCode = "",
                    termTitlePt = entry.termPt,
                    meaningSummary = entry.summary.take(220),
                    isHebrew = false,
                    included = true
                )
            )
        }
        val appText = entry.homileticalApplication.trim()
        return TheologicalSynthesisPayload(
            title = entry.termPt.trim().take(72),
            sourceLabel = "DICIONÁRIO · ${entry.category.uppercase(Locale.ROOT)}".take(36),
            topics = topics,
            originalTerms = terms,
            applicationText = appText,
            includeApplication = appText.isNotBlank()
        )
    }

    fun buildPayloadFromStrongDetail(
        code: String,
        entry: StrongEntry?,
        topGlosses: List<StrongGlossStat>,
        totalOccurrences: Int,
        sense: StrongTheologicalSense?
    ): TheologicalSynthesisPayload {
        val upperCode = code.trim().uppercase(Locale.ROOT)
        val isHebrew = entry?.language == "HEBREW" || upperCode.startsWith("H")
        val translit = entry?.transliteration?.trim().orEmpty()
        val lemma = entry?.lemma?.trim().orEmpty()
        val shortDef = entry?.shortDef?.trim().orEmpty()
        val glossLine = topGlosses.take(5).joinToString(", ") { "${it.glossPt} (${it.occurrenceCount}x)" }

        val usageSummary = buildString {
            if (totalOccurrences > 0) {
                append("Ocorre ${totalOccurrences}x nas Escrituras")
                if (glossLine.isNotBlank()) append(". Principais traduções: $glossLine.") else append(".")
            } else if (glossLine.isNotBlank()) {
                append("Principais traduções: $glossLine.")
            }
        }

        val topicBlocks = listOfNotNull(
            sense?.meaningSummary?.takeIf { it.isNotBlank() } ?: shortDef.takeIf { it.isNotBlank() },
            sense?.theologicalInsight?.takeIf { it.isNotBlank() }
                ?: entry?.detailedDef?.trim()?.takeIf { it.isNotBlank() && !it.equals(shortDef, ignoreCase = true) },
            usageSummary.takeIf { it.isNotBlank() }
        )
        val topics = splitIntoReadableTopics(*topicBlocks.toTypedArray())

        val termTitle = sense?.title?.takeIf { it.isNotBlank() }
            ?: entry?.semanticDomain?.takeIf { it.isNotBlank() }
            ?: shortDef.take(48).ifBlank { "Termo Original $upperCode" }

        val originalItem = OriginalTermSlideItem(
            id = "strong_$upperCode",
            originalText = lemma.ifBlank { upperCode },
            transliteration = translit,
            strongCode = upperCode,
            termTitlePt = termTitle.take(56),
            meaningSummary = (shortDef.ifBlank { sense?.meaningSummary.orEmpty() }).take(230),
            isHebrew = isHebrew,
            included = true
        )

        val title = when {
            translit.isNotBlank() -> "${translit.replaceFirstChar { it.uppercase() }} ($upperCode)"
            sense?.title?.isNotBlank() == true -> sense.title
            else -> "Estudo Strong · $upperCode"
        }.take(72)

        val appText = sense?.applicationOrContext?.trim().orEmpty()
            .ifBlank { "Examine $upperCode no contexto bíblico original para enriquecer sua leitura e exposição da Palavra." }

        return TheologicalSynthesisPayload(
            title = title,
            sourceLabel = "LÉXICO STRONG · $upperCode",
            topics = topics,
            originalTerms = listOf(originalItem),
            applicationText = appText,
            includeApplication = true
        )
    }
}

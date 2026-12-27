package com.example.domain

import com.example.data.local.EmetSeedCatalog
import com.example.data.model.BibleBook
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineVerseTrayItem
import com.example.data.model.OutlineWithTopics
import com.example.data.model.SermonOutline
import com.example.ui.viewmodel.OutlineEditorDraftState
import com.example.ui.viewmodel.OutlineInsertTarget
import com.example.ui.viewmodel.OutlineTopicDraft
import java.util.Locale

/**
 * Converts a Spurgeon daily devotional entry into a structured homiletic [OutlineWithTopics]
 * strictly in-memory (`id = 0L`) so the user can export/share PDF, preach in Pulpit Mode,
 * or edit as an un-persisted draft without populating the Outlines ("Esboços") tab unless
 * explicitly requested.
 */
object DevotionalOutlineConverter {

    private val defaultTopicHeadings = listOf(
        "I. Contexto e Revelação do Texto",
        "II. Aprofundamento na Graça de Cristo",
        "III. Resposta da Alma e Consolação",
        "IV. Caminho Prático de Fidelidade"
    )

    fun buildEphemeralOutline(
        entry: DailyDevotionalEntry,
        resolvedBibleVerseText: String = "",
        translationId: String = EmetSeedCatalog.DEFAULT_TRANSLATION_ID,
        translationShortName: String = "KJF",
        booksById: Map<Int, BibleBook> = emptyMap(),
        createdAt: Long = System.currentTimeMillis()
    ): OutlineWithTopics {
        val effectiveTransId = translationId.ifBlank { EmetSeedCatalog.DEFAULT_TRANSLATION_ID }
        val effectiveShort = translationShortName.ifBlank { effectiveTransId }
        val resolvedBookName = booksById[entry.bookId]?.name
        val baseRefShort = if (!resolvedBookName.isNullOrBlank()) {
            if (entry.verseEnd > entry.verseStart) {
                "$resolvedBookName ${entry.chapter}:${entry.verseStart}-${entry.verseEnd}"
            } else {
                "$resolvedBookName ${entry.chapter}:${entry.verseStart}"
            }
        } else {
            entry.scriptureRefPt.substringBefore(";").trim()
        }
        val baseReferenceWithTrans = "$baseRefShort ($effectiveShort)"
        val anchorText = resolvedBibleVerseText.trim().ifBlank { entry.keyVerseQuotePt.trim() }
        val encodedAnchorRef = LexicalDiffEngine.encodeOutlineReference(
            bookId = entry.bookId,
            chapter = entry.chapter,
            verse = entry.verseStart,
            translationId = effectiveTransId
        )

        val segments = segmentDevotionalParagraphs(entry.paragraphsPt)
        val firstSentence = extractLeadSentence(entry.paragraphsPt.firstOrNull().orEmpty())

        val periodLabel = entry.period.labelPt
        val introductionRich = buildString {
            append("> **$baseReferenceWithTrans:** \"$anchorText\"")
            append("\n\n")
            if (firstSentence.isNotBlank()) {
                append("**Foco da Meditação ($periodLabel · ${entry.dateLabelPt}):** $firstSentence")
            } else {
                append("**Foco da Meditação ($periodLabel · ${entry.dateLabelPt}):** Reflexão expositiva inspirada em *Manhã e Noite* de Charles H. Spurgeon.")
            }
            if (entry.themeTags.isNotEmpty()) {
                append("\n\n- **Eixos temáticos:** ${entry.themeTags.joinToString(" • ")}")
            }
        }.trim()

        val topicParagraphs = segments.dropLast(1).ifEmpty { segments }
        val topics = topicParagraphs.mapIndexed { idx, chunkText ->
            val heading = deriveTopicHeading(idx, chunkText)
            val formattedBody = formatTopicBody(chunkText, idx == 0, baseReferenceWithTrans)
            OutlineTopic(
                id = 0L,
                outlineId = 0L,
                orderIndex = idx,
                title = heading,
                bodyRich = formattedBody,
                linkedReferences = encodedAnchorRef,
                strongRefs = ""
            )
        }

        val closingThought = if (segments.size > 1) {
            segments.last()
        } else {
            extractClosingSentence(entry.paragraphsPt.lastOrNull().orEmpty())
        }

        val conclusionRich = buildString {
            if (closingThought.isNotBlank()) {
                append(closingThought.trim())
                append("\n\n")
            }
            append("### Aplicação Pastoral para Hoje\n")
            append("- **Medite na Promessa:** Releia **$baseReferenceWithTrans** ao longo do dia.\n")
            append("- **Resposta em Oração:** Transforme a verdade central desta meditação em súplica e gratidão diante de Deus.")
        }.trim()

        val totalWords = (anchorText + " " + entry.paragraphsPt.joinToString(" "))
            .split(Regex("\\s+"))
            .count { it.isNotBlank() }
        val estimatedMinutes = ((totalWords / 70f) + 12f).toInt().coerceIn(15, 45)

        val outline = SermonOutline(
            id = 0L,
            title = entry.titlePt.ifBlank { "Meditação em $baseRefShort" },
            subtitle = "Manhã e Noite · $periodLabel · C. H. Spurgeon (${entry.dateLabelPt})",
            category = "Devocional",
            baseReference = baseReferenceWithTrans,
            defaultTranslationId = effectiveTransId,
            targetDurationMinutes = estimatedMinutes,
            introductionRich = introductionRich,
            conclusionRich = conclusionRich,
            createdAt = createdAt,
            updatedAt = createdAt
        )

        val trayItem = OutlineVerseTrayItem(
            id = -((entry.dayOfYear.toLong().coerceAtLeast(1L) * 2L) + entry.period.ordinal),
            outlineId = 0L,
            bookId = entry.bookId,
            chapter = entry.chapter,
            verseStart = entry.verseStart,
            verseEnd = entry.verseEnd,
            translationId = effectiveTransId,
            translationShortName = effectiveShort,
            referenceLabel = baseRefShort,
            verseText = anchorText,
            strongCode = "",
            isInserted = true,
            createdAt = createdAt
        )

        return OutlineWithTopics(
            outline = outline,
            topics = topics,
            trayItems = listOf(trayItem),
            deliveryLogs = emptyList()
        )
    }

    fun toEphemeralDraftState(ephemeral: OutlineWithTopics): OutlineEditorDraftState {
        val topics = ephemeral.sortedTopics.mapIndexed { idx, topic ->
            OutlineTopicDraft(
                localKey = System.nanoTime() + idx,
                title = topic.title,
                bodyRich = topic.bodyRich,
                linkedReferences = topic.linkedReferences,
                strongRefs = topic.strongRefs
            )
        }
        return OutlineEditorDraftState(
            isOpen = true,
            outlineId = 0L,
            autoSaveEnabled = false,
            createdAt = ephemeral.outline.createdAt,
            title = ephemeral.outline.title,
            subtitle = ephemeral.outline.subtitle,
            category = ephemeral.outline.category.ifBlank { "Devocional" },
            baseReference = ephemeral.outline.baseReference,
            defaultTranslationId = ephemeral.outline.defaultTranslationId,
            targetDurationText = ephemeral.outline.targetDurationMinutes.toString(),
            introductionRich = ephemeral.outline.introductionRich,
            conclusionRich = ephemeral.outline.conclusionRich,
            showIntroSection = ephemeral.outline.introductionRich.isNotBlank(),
            showConclusionSection = ephemeral.outline.conclusionRich.isNotBlank(),
            showVerseTraySection = true,
            topics = topics,
            trayItems = ephemeral.sortedTrayItems,
            deliveryLogs = emptyList(),
            insertTarget = if (topics.isNotEmpty()) OutlineInsertTarget.TOPIC(0) else OutlineInsertTarget.INTRO
        )
    }

    private fun segmentDevotionalParagraphs(paragraphs: List<String>): List<String> {
        val clean = paragraphs.map { it.trim() }.filter { it.isNotBlank() }
        if (clean.isEmpty()) return emptyList()
        if (clean.size >= 3) {
            // Merge into at most 4 balanced blocks so topics stay crisp and scannable
            if (clean.size <= 4) return clean
            val first = clean.first()
            val last = clean.last()
            val middle = clean.subList(1, clean.lastIndex)
            val midSplit = (middle.size + 1) / 2
            val m1 = middle.subList(0, midSplit).joinToString("\n\n")
            val m2 = middle.subList(midSplit, middle.size).joinToString("\n\n")
            return listOfNotNull(
                first,
                m1.takeIf { it.isNotBlank() },
                m2.takeIf { it.isNotBlank() },
                last
            )
        }

        // Single or dual long paragraphs (very common in Spurgeon's Morning & Evening):
        // split cleanly by sentences into 3 balanced homiletic movements + closing.
        val combined = clean.joinToString(" ")
        val sentences = splitIntoSentences(combined)
        if (sentences.size < 4) return clean

        val targetGroups = if (sentences.size >= 6) 4 else 3
        val groups = ArrayList<String>(targetGroups)
        val chunkSize = (sentences.size + targetGroups - 1) / targetGroups
        var idx = 0
        while (idx < sentences.size) {
            val end = (idx + chunkSize).coerceAtMost(sentences.size)
            groups.add(sentences.subList(idx, end).joinToString(" "))
            idx = end
        }
        return groups
    }

    private fun splitIntoSentences(text: String): List<String> {
        val raw = text.trim()
        if (raw.isBlank()) return emptyList()
        val parts = raw.split(Regex("(?<=[.!?])\\s+(?=[\"“‘A-ZÁÀÂÃÉÈÊÍÎÓÔÕÚÇ])"))
        return parts.map { it.trim() }.filter { it.isNotBlank() }
    }

    private fun extractLeadSentence(paragraph: String): String {
        val sentences = splitIntoSentences(paragraph)
        return sentences.firstOrNull()?.take(240).orEmpty()
    }

    private fun extractClosingSentence(paragraph: String): String {
        val sentences = splitIntoSentences(paragraph)
        return if (sentences.size >= 2) {
            sentences.takeLast(2).joinToString(" ")
        } else {
            paragraph.trim()
        }
    }

    private fun deriveTopicHeading(index: Int, chunk: String): String {
        val lower = chunk.lowercase(Locale("pt", "BR"))
        val themeHint = when {
            index == 0 -> "O Alimento e o Princípio Espiritual"
            "cruz" in lower || "sangue" in lower || "calvário" in lower -> "A Obra Suficiente de Cristo"
            "oração" in lower || "orar" in lower || "clamor" in lower -> "Perseverança na Oração e Dependência"
            "promessa" in lower || "fiel" in lower || "aliança" in lower -> "A Fidelidade Inabalável da Promessa"
            "provação" in lower || "aflição" in lower || "dor" in lower -> "Consolo Divino em Meio às Lutas"
            "coração" in lower || "alma" in lower || "espírito" in lower -> "Transformação e Discernimento Interior"
            else -> null
        }
        val roman = when (index) {
            0 -> "I"
            1 -> "II"
            2 -> "III"
            3 -> "IV"
            else -> (index + 1).toString()
        }
        val fallbackTitle = defaultTopicHeadings.getOrNull(index)?.substringAfter(". ") ?: "Desenvolvimento Expositivo"
        return "$roman. ${themeHint ?: fallbackTitle}"
    }

    private fun formatTopicBody(chunk: String, includeBaseNote: Boolean, baseRefLabel: String): String {
        val sentences = splitIntoSentences(chunk)
        if (sentences.size <= 2) {
            return if (includeBaseNote) {
                "**Texto em foco:** $baseRefLabel\n\n$chunk"
            } else {
                chunk
            }
        }
        val lead = sentences.first()
        val rest = sentences.drop(1)
        return buildString {
            if (includeBaseNote) {
                append("**Ponto de partida ($baseRefLabel):** ")
            }
            append(lead)
            append("\n\n")
            rest.chunked(2).forEach { pair ->
                append("- ${pair.joinToString(" ")}\n")
            }
        }.trim()
    }
}

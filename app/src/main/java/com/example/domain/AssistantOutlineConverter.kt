package com.example.domain

import com.example.data.local.EmetSeedCatalog
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineVerseTrayItem
import com.example.data.model.OutlineWithTopics
import com.example.data.model.SermonOutline
import com.example.ui.viewmodel.OutlineEditorDraftState
import com.example.ui.viewmodel.OutlineInsertTarget
import com.example.ui.viewmodel.OutlineTopicDraft
import java.util.Locale

data class AssistantNoteDraft(
    val title: String,
    val folder: String,
    val tags: String,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val referenceLabel: String,
    val contentRich: String
)

/**
 * Converte uma resposta real do Assistente Bíblico Offline em um [OutlineEditorDraftState]
 * pronto para edição e pregação, preservando estritamente as fontes locais citadas.
 */
object AssistantOutlineConverter {

    fun buildOutlineDraft(
        question: String,
        answer: AssistantAnswerPayload,
        primaryTranslationId: String,
        primaryTranslationShortName: String,
        now: Long = System.currentTimeMillis()
    ): OutlineEditorDraftState {
        val effectiveTransId = primaryTranslationId.ifBlank { EmetSeedCatalog.DEFAULT_TRANSLATION_ID }
        val effectiveShort = primaryTranslationShortName.ifBlank { "KJF" }
        val anchorVerse = answer.verses.firstOrNull()
        val hasDirectVerseFocus = anchorVerse != null && answer.updatedContext.activeRefs.isNotEmpty()

        val baseRef = when {
            answer.comparisonReferenceLabel.isNotBlank() && answer.translationComparisons.isNotEmpty() ->
                "${answer.comparisonReferenceLabel} ($effectiveShort)"
            anchorVerse != null ->
                "${anchorVerse.referenceLabel} (${anchorVerse.translationShortName.ifBlank { effectiveShort }})"
            else -> ""
        }

        val cleanQuestion = question
            .trim()
            .removePrefix("?")
            .removeSuffix("?")
            .trim()

        val title = when {
            answer.dictionaryEntries.isNotEmpty() && !hasDirectVerseFocus ->
                "Estudo: ${answer.dictionaryEntries.first().termPt.substringBefore("(").trim()}"
            hasDirectVerseFocus && anchorVerse != null && cleanQuestion.length <= 28 ->
                "Estudo em ${anchorVerse.referenceLabel}"
            cleanQuestion.isNotBlank() && cleanQuestion.length <= 64 ->
                cleanQuestion.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale("pt", "BR")) else it.toString()
                }
            anchorVerse != null -> "Estudo em ${anchorVerse.referenceLabel}"
            answer.strongEntries.isNotEmpty() ->
                "Estudo Léxico: ${answer.strongEntries.first().code} (${answer.strongEntries.first().transliteration})"
            else -> "Estudo Bíblico Offline"
        }.take(96)

        val introductionRich = buildString {
            if (anchorVerse != null) {
                appendLine("> **${anchorVerse.referenceLabel} (${anchorVerse.translationShortName.ifBlank { effectiveShort }}):** \"${anchorVerse.text}\"")
                appendLine()
            }
            val topPanorama = answer.bookPanoramas.firstOrNull()
            if (topPanorama != null) {
                appendLine("**Contexto do Livro (${topPanorama.bookName}):** ${topPanorama.centralTheme}")
                appendLine("- **Autor e Data:** ${topPanorama.author} (${topPanorama.dateRange})")
                if (topPanorama.audienceAndContext.isNotBlank()) {
                    appendLine("- **Destinatários:** ${topPanorama.audienceAndContext}")
                }
                appendLine()
            }
            if (answer.personalNotes.isNotEmpty()) {
                appendLine("**Notas e Destaques do seu Caderno:**")
                answer.personalNotes.take(3).forEach { note ->
                    val label = if (note.highlightThemeLabel.isNotBlank()) "[${note.highlightThemeLabel}] " else ""
                    val titlePrefix = if (note.title.isNotBlank()) "${note.title}: " else ""
                    appendLine("- **${note.referenceLabel}** $label$titlePrefix${note.excerpt}")
                }
            }
        }.trim()

        val topics = mutableListOf<OutlineTopicDraft>()
        val baseKey = now

        // Topic 1: Texto Bíblico & Comparação de Traduções
        if (answer.verses.isNotEmpty() || answer.translationComparisons.size > 1) {
            val body = buildString {
                if (answer.verses.isNotEmpty()) {
                    answer.verses.forEach { v ->
                        val badge = if (v.badge.isNotBlank()) " — *${v.badge}*" else ""
                        appendLine("- **${v.referenceLabel} (${v.translationShortName}):** \"${v.text}\"$badge")
                    }
                }
                if (answer.translationComparisons.size > 1) {
                    if (isNotEmpty()) appendLine()
                    appendLine("**Comparação entre Traduções (${answer.comparisonReferenceLabel}):**")
                    answer.translationComparisons.forEach { tr ->
                        appendLine("- **${tr.shortName}:** ${tr.text}")
                    }
                }
            }.trim()

            val refsEncoded = buildList {
                answer.verses.forEach {
                    add(LexicalDiffEngine.encodeOutlineReference(it.bookId, it.chapter, it.verse, effectiveTransId))
                }
                if (answer.comparisonBookId > 0 && answer.comparisonChapter > 0 && answer.comparisonVerse > 0) {
                    add(
                        LexicalDiffEngine.encodeOutlineReference(
                            answer.comparisonBookId,
                            answer.comparisonChapter,
                            answer.comparisonVerse,
                            effectiveTransId
                        )
                    )
                }
            }.distinct().joinToString(";")

            topics.add(
                OutlineTopicDraft(
                    localKey = baseKey + topics.size,
                    title = if (answer.translationComparisons.size > 1) {
                        "I. Exposição do Texto & Traduções"
                    } else {
                        "I. Base Bíblica do Estudo"
                    },
                    bodyRich = body,
                    linkedReferences = refsEncoded,
                    strongRefs = ""
                )
            )
        }

        // Topic 2: Original (Strong) & Síntese Teológica
        if (answer.strongEntries.isNotEmpty() || answer.dictionaryEntries.isNotEmpty()) {
            val body = buildString {
                if (answer.strongEntries.isNotEmpty()) {
                    appendLine("**Palavras-Chave no Original (Strong):**")
                    answer.strongEntries.forEach { s ->
                        val usage = if (s.usageHint.isNotBlank()) " · No texto: \"${s.usageHint}\"" else ""
                        appendLine("- **${s.code} — ${s.lemma}** (*${s.transliteration}*, ${s.language}): ${s.shortDef}$usage")
                    }
                }
                if (answer.dictionaryEntries.isNotEmpty()) {
                    if (isNotEmpty()) appendLine()
                    appendLine("**Dicionário Teológico do Emet:**")
                    answer.dictionaryEntries.forEach { d ->
                        appendLine("- **${d.termPt}** (${d.originalTerms}): ${d.summary}")
                        if (d.biblicalTheology.isNotBlank()) {
                            appendLine("  *Teologia bíblica:* ${d.biblicalTheology}")
                        }
                    }
                }
            }.trim()

            val strongCodes = (answer.strongEntries.map { it.code } +
                answer.dictionaryEntries.flatMap { it.strongCodes })
                .distinct()
                .take(8)
                .joinToString(",")

            topics.add(
                OutlineTopicDraft(
                    localKey = baseKey + topics.size,
                    title = "${romanNumeral(topics.size)}. Termos no Original & Síntese Teológica",
                    bodyRich = body,
                    linkedReferences = "",
                    strongRefs = strongCodes
                )
            )
        }

        // Topic 3: Comentários Bíblicos & Harmonia Sinótica
        if (answer.commentaries.isNotEmpty() || answer.harmonyEvents.isNotEmpty()) {
            val body = buildString {
                if (answer.commentaries.isNotEmpty()) {
                    appendLine("**Comentários do Acervo Local:**")
                    answer.commentaries.forEach { c ->
                        val heading = if (c.title.isNotBlank()) " (${c.title})" else ""
                        appendLine("- **${c.source} · ${c.referenceLabel}$heading:** ${c.excerpt}")
                    }
                }
                if (answer.harmonyEvents.isNotEmpty()) {
                    if (isNotEmpty()) appendLine()
                    appendLine("**Harmonia dos Evangelhos:**")
                    answer.harmonyEvents.forEach { h ->
                        appendLine("- **${h.title}** (${h.parallelLabels.joinToString(", ")}): ${h.summaryPt}")
                    }
                }
            }.trim()

            val commRefs = (answer.commentaries.map {
                LexicalDiffEngine.encodeOutlineReference(it.bookId, it.chapter, it.verse, effectiveTransId)
            } + answer.harmonyEvents.map {
                LexicalDiffEngine.encodeOutlineReference(it.bookId, it.chapter, it.verseStart, effectiveTransId)
            }).distinct().joinToString(";")

            topics.add(
                OutlineTopicDraft(
                    localKey = baseKey + topics.size,
                    title = "${romanNumeral(topics.size)}. Análise Exegética e Contexto Histórico",
                    bodyRich = body,
                    linkedReferences = commRefs,
                    strongRefs = ""
                )
            )
        }

        // Topic 4: Referências Cruzadas (TSK) & Citações AT ↔ NT
        if (answer.crossReferences.isNotEmpty() || answer.citations.isNotEmpty()) {
            val body = buildString {
                if (answer.citations.isNotEmpty()) {
                    appendLine("**Citações Diretas e Conexões AT ↔ NT:**")
                    answer.citations.forEach { ct ->
                        val quote = if (ct.targetText.isNotBlank()) " — \"${ct.targetText}\"" else ""
                        appendLine("- **[${ct.category}] ${ct.targetReferenceLabel}:** ${ct.note}$quote")
                    }
                }
                if (answer.crossReferences.isNotEmpty()) {
                    if (isNotEmpty()) appendLine()
                    appendLine("**Referências Cruzadas (TSK):**")
                    answer.crossReferences.forEach { xr ->
                        val badge = if (xr.badge.isNotBlank()) " [${xr.badge}]" else ""
                        appendLine("- **${xr.referenceLabel}$badge:** \"${xr.text}\"")
                    }
                }
            }.trim()

            val xrRefs = (answer.citations.map {
                LexicalDiffEngine.encodeOutlineReference(it.bookId, it.chapter, it.verse, effectiveTransId)
            } + answer.crossReferences.map {
                LexicalDiffEngine.encodeOutlineReference(it.bookId, it.chapter, it.verse, effectiveTransId)
            }).distinct().joinToString(";")

            topics.add(
                OutlineTopicDraft(
                    localKey = baseKey + topics.size,
                    title = "${romanNumeral(topics.size)}. Referências Cruzadas e Conexões Bíblicas",
                    bodyRich = body,
                    linkedReferences = xrRefs,
                    strongRefs = ""
                )
            )
        }

        // Topic 5: Aplicação Devocional (Spurgeon)
        if (answer.devotionals.isNotEmpty()) {
            val body = buildString {
                answer.devotionals.forEach { d ->
                    appendLine("**${d.titlePt}** (${d.scriptureRefPt} · ${d.dateLabelPt}):")
                    appendLine(d.excerpt)
                    appendLine()
                }
            }.trim()

            val devRefs = answer.devotionals.map {
                LexicalDiffEngine.encodeOutlineReference(it.bookId, it.chapter, it.verseStart, effectiveTransId)
            }.distinct().joinToString(";")

            topics.add(
                OutlineTopicDraft(
                    localKey = baseKey + topics.size,
                    title = "${romanNumeral(topics.size)}. Aplicação Devocional",
                    bodyRich = body,
                    linkedReferences = devRefs,
                    strongRefs = ""
                )
            )
        }

        if (topics.isEmpty()) {
            topics.add(
                OutlineTopicDraft(
                    localKey = baseKey,
                    title = "I. Resumo da Pesquisa Offline",
                    bodyRich = answer.summary,
                    linkedReferences = "",
                    strongRefs = ""
                )
            )
        }

        val conclusionRich = buildString {
            val primaryPanorama = answer.bookPanoramas.firstOrNull()
            if (primaryPanorama != null) {
                appendLine("**Eixo Central (${primaryPanorama.bookName}):** ${primaryPanorama.centralTheme}")
            }
            if (baseRef.isNotBlank()) {
                append("- Releia e aplique **$baseRef** à luz das referências e termos originais levantados neste estudo.")
            } else if (isNotBlank()) {
                append("- Aplique as passagens e princípios bíblicos reunidos acima à realidade da igreja.")
            }
        }.trim()

        // Populate Verse Tray cleanly from all distinct verses, citations, and cross-references found
        val trayItems = mutableListOf<OutlineVerseTrayItem>()
        val seenTrayKeys = mutableSetOf<String>()

        fun pushTray(
            bookId: Int,
            chapter: Int,
            verse: Int,
            refLabel: String,
            text: String,
            transShort: String
        ) {
            if (bookId <= 0 || chapter <= 0 || verse <= 0 || text.isBlank()) return
            if (trayItems.size >= 16) return
            val key = "$bookId:$chapter:$verse"
            if (!seenTrayKeys.add(key)) return
            trayItems.add(
                OutlineVerseTrayItem(
                    outlineId = 0L,
                    bookId = bookId,
                    chapter = chapter,
                    verseStart = verse,
                    verseEnd = verse,
                    translationId = effectiveTransId,
                    translationShortName = transShort.ifBlank { effectiveShort },
                    referenceLabel = refLabel,
                    verseText = text,
                    createdAt = now + trayItems.size
                )
            )
        }

        answer.verses.forEach {
            pushTray(it.bookId, it.chapter, it.verse, it.referenceLabel, it.text, it.translationShortName)
        }
        answer.citations.forEach {
            pushTray(it.bookId, it.chapter, it.verse, it.targetReferenceLabel, it.targetText, effectiveShort)
        }
        answer.crossReferences.forEach {
            pushTray(it.bookId, it.chapter, it.verse, it.referenceLabel, it.text, it.translationShortName)
        }

        return OutlineEditorDraftState(
            isOpen = true,
            outlineId = 0L,
            autoSaveEnabled = true,
            createdAt = now,
            title = title,
            subtitle = "Estudo gerado offline pelo Assistente do Emet",
            category = if (hasDirectVerseFocus) "Expositivo" else "Temático",
            baseReference = baseRef,
            defaultTranslationId = effectiveTransId,
            targetDurationText = "35",
            introductionRich = introductionRich,
            conclusionRich = conclusionRich,
            showIntroSection = introductionRich.isNotBlank(),
            showConclusionSection = conclusionRich.isNotBlank(),
            showVerseTraySection = true,
            topics = topics,
            trayItems = trayItems,
            insertTarget = OutlineInsertTarget.TOPIC(0)
        )
    }

    fun buildNoteDraftFromAnswer(
        question: String,
        answer: AssistantAnswerPayload,
        fallbackBookId: Int = 1,
        fallbackChapter: Int = 1,
        fallbackVerse: Int = 1
    ): AssistantNoteDraft {
        val anchorVerse = answer.verses.firstOrNull()
        val activeRef = answer.updatedContext.activeRefs.firstOrNull()
        val bookId = when {
            anchorVerse != null && anchorVerse.bookId > 0 -> anchorVerse.bookId
            answer.comparisonBookId > 0 -> answer.comparisonBookId
            activeRef != null && activeRef.bookId > 0 -> activeRef.bookId
            else -> fallbackBookId.coerceAtLeast(1)
        }
        val chapter = when {
            anchorVerse != null && anchorVerse.chapter > 0 -> anchorVerse.chapter
            answer.comparisonChapter > 0 -> answer.comparisonChapter
            activeRef != null && activeRef.chapter > 0 -> activeRef.chapter
            else -> fallbackChapter.coerceAtLeast(1)
        }
        val verse = when {
            anchorVerse != null && anchorVerse.verse > 0 -> anchorVerse.verse
            answer.comparisonVerse > 0 -> answer.comparisonVerse
            activeRef?.startVerse != null && activeRef.startVerse > 0 -> activeRef.startVerse
            else -> fallbackVerse.coerceAtLeast(1)
        }
        val refLabel = when {
            anchorVerse != null -> anchorVerse.referenceLabel
            answer.comparisonReferenceLabel.isNotBlank() -> answer.comparisonReferenceLabel
            activeRef != null -> activeRef.label
            else -> "Livro $bookId $chapter:$verse"
        }

        val cleanQuestion = question.trim().removePrefix("?").removeSuffix("?").trim()
        val title = when {
            answer.dictionaryEntries.isNotEmpty() && anchorVerse == null ->
                "Estudo: ${answer.dictionaryEntries.first().termPt.substringBefore("(").trim()}"
            cleanQuestion.isNotBlank() && cleanQuestion.length <= 64 ->
                cleanQuestion.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale("pt", "BR")) else it.toString()
                }
            anchorVerse != null -> "Estudo em ${anchorVerse.referenceLabel}"
            answer.strongEntries.isNotEmpty() -> "Léxico ${answer.strongEntries.first().code}"
            else -> "Estudo Bíblico Offline"
        }.take(80)

        val modeTag = when (answer.studyMode) {
            AssistantStudyMode.BALANCED -> ""
            AssistantStudyMode.EXEGESIS -> "Exegese"
            AssistantStudyMode.DEVOTIONAL -> "Devocional"
            AssistantStudyMode.SERMON -> "Sermão"
            AssistantStudyMode.DOCTRINE -> "Doutrina"
            AssistantStudyMode.PANORAMA -> "Panorama"
        }
        val tags = listOfNotNull(
            "Assistente",
            modeTag.takeIf { it.isNotBlank() },
            if (answer.isDeepAnalysis) "Aprofundado" else null
        ).distinct().joinToString(", ")

        val contentRich = buildString {
            if (question.isNotBlank()) {
                appendLine("**Pergunta:** ${question.trim()}")
            }
            appendLine("**Foco:** ${answer.studyMode.labelPt}${if (answer.isDeepAnalysis) " (Análise aprofundada)" else ""}")
            appendLine()
            appendLine(answer.summary)

            if (answer.verses.isNotEmpty()) {
                appendLine()
                appendLine("### Versículos")
                answer.verses.take(8).forEach { v ->
                    appendLine("- **${v.referenceLabel} (${v.translationShortName}):** \"${v.text}\"")
                }
            }
            if (answer.strongEntries.isNotEmpty()) {
                appendLine()
                appendLine("### Original (Strong)")
                answer.strongEntries.take(6).forEach { s ->
                    appendLine("- **${s.code} — ${s.lemma}** (*${s.transliteration}*, ${s.language}): ${s.shortDef}")
                }
            }
            if (answer.commentaries.isNotEmpty()) {
                appendLine()
                appendLine("### Comentários")
                answer.commentaries.take(5).forEach { c ->
                    appendLine("- **${c.source} (${c.referenceLabel}):** ${c.excerpt}")
                }
            }
            if (answer.crossReferences.isNotEmpty()) {
                appendLine()
                appendLine("### Referências Cruzadas (TSK)")
                answer.crossReferences.take(5).forEach { xr ->
                    appendLine("- **${xr.referenceLabel}:** \"${xr.text}\"")
                }
            }
        }.trim()

        return AssistantNoteDraft(
            title = title,
            folder = "Estudos do Assistente",
            tags = tags,
            bookId = bookId,
            chapter = chapter,
            verse = verse,
            referenceLabel = refLabel,
            contentRich = contentRich
        )
    }

    fun buildPrintableOutline(
        question: String,
        answer: AssistantAnswerPayload,
        primaryTranslationId: String,
        primaryTranslationShortName: String,
        now: Long = System.currentTimeMillis()
    ): OutlineWithTopics {
        val draft = buildOutlineDraft(
            question = question,
            answer = answer,
            primaryTranslationId = primaryTranslationId,
            primaryTranslationShortName = primaryTranslationShortName,
            now = now
        )
        val depthSuffix = if (answer.isDeepAnalysis) " · Aprofundado" else ""
        val subtitle = "${answer.studyMode.labelPt}$depthSuffix · Assistente Offline Emet"
        val outline = SermonOutline(
            id = 0L,
            title = draft.title,
            subtitle = subtitle,
            category = draft.category,
            baseReference = draft.baseReference,
            targetDurationMinutes = draft.targetDurationText.toIntOrNull() ?: 35,
            introductionRich = draft.introductionRich,
            conclusionRich = draft.conclusionRich,
            defaultTranslationId = draft.defaultTranslationId,
            createdAt = now,
            updatedAt = now
        )
        val topics = draft.topics.mapIndexed { idx, t ->
            OutlineTopic(
                id = 0L,
                outlineId = 0L,
                orderIndex = idx,
                title = t.title,
                bodyRich = t.bodyRich,
                linkedReferences = t.linkedReferences,
                strongRefs = t.strongRefs
            )
        }
        return OutlineWithTopics(
            outline = outline,
            topics = topics,
            trayItems = draft.trayItems,
            deliveryLogs = emptyList()
        )
    }

    private fun romanNumeral(indexZeroBased: Int): String = when (indexZeroBased) {
        0 -> "I"
        1 -> "II"
        2 -> "III"
        3 -> "IV"
        4 -> "V"
        5 -> "VI"
        else -> (indexZeroBased + 1).toString()
    }
}

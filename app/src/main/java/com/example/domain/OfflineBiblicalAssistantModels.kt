package com.example.domain

enum class AssistantFollowUpIntent {
    NONE,
    ORIGINAL,
    DICTIONARY,
    TRANSLATIONS,
    PANORAMA_CONTEXT,
    COMMENTARIES,
    CROSS_REFS,
    DEVOTIONALS,
    PERSONAL_NOTES
}

enum class AssistantStudyMode(
    val labelPt: String,
    val badgeLabel: String
) {
    BALANCED("Estudo Equilibrado", "Modo: Equilibrado"),
    EXEGESIS("Exegese & Original", "Modo: Exegese"),
    DEVOTIONAL("Devocional & Pastoral", "Modo: Devocional"),
    SERMON("Sermão & Homilética", "Modo: Sermão"),
    DOCTRINE("Doutrina & Teologia", "Modo: Doutrina"),
    PANORAMA("Panorama & História", "Modo: Panorama")
}

data class AssistantActiveRef(
    val bookId: Int,
    val chapter: Int,
    val startVerse: Int?,
    val endVerse: Int?,
    val label: String
) {
    fun toDetectedRef(booksById: Map<Int, com.example.data.model.BibleBook>): DetectedBiblicalRef? {
        val book = booksById[bookId] ?: return null
        return DetectedBiblicalRef(
            book = book,
            chapter = chapter,
            startVerse = startVerse,
            endVerse = endVerse,
            rawMatch = label
        )
    }
}

data class AssistantConversationContext(
    val activeRefs: List<AssistantActiveRef> = emptyList(),
    val activeStrongCodes: List<String> = emptyList(),
    val activeTopicKeywords: List<String> = emptyList(),
    val activeTitleHint: String = "",
    val lastIntent: AssistantFollowUpIntent = AssistantFollowUpIntent.NONE,
    val activePersonId: String = "",
    val activePersonName: String = "",
    val lastPersonAspect: String = "",
    val studyMode: AssistantStudyMode = AssistantStudyMode.BALANCED,
    val isDeepAnalysis: Boolean = false
) {
    val isEmpty: Boolean
        get() = activeRefs.isEmpty() && activeStrongCodes.isEmpty() &&
            activeTopicKeywords.isEmpty() && activePersonId.isBlank()

    fun summaryLabel(): String {
        val parts = mutableListOf<String>()
        if (activePersonName.isNotBlank()) {
            parts.add(activePersonName)
        }
        if (activeRefs.isNotEmpty() && activePersonName.isBlank()) {
            parts.add(activeRefs.take(2).joinToString(", ") { it.label })
        } else if (activeRefs.isNotEmpty() && activePersonName.isNotBlank()) {
            parts.add(activeRefs.first().label)
        }
        if (activeStrongCodes.isNotEmpty() && activePersonName.isBlank()) {
            parts.add(activeStrongCodes.take(2).joinToString(", "))
        }
        if (activeRefs.isEmpty() && activePersonName.isBlank() && activeTopicKeywords.isNotEmpty()) {
            parts.add("Tema: ${activeTopicKeywords.take(3).joinToString(", ")}")
        }
        return parts.joinToString(" · ")
    }
}

data class AssistantVerseHit(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val referenceLabel: String,
    val text: String,
    val translationShortName: String,
    val badge: String = ""
)

data class AssistantTranslationComparison(
    val translationId: String,
    val shortName: String,
    val fullName: String,
    val text: String,
    val isOriginal: Boolean,
    val diffTokens: List<LexicalDiffEngine.DiffToken> = emptyList()
)

data class AssistantPersonalNoteHit(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val referenceLabel: String,
    val title: String,
    val excerpt: String,
    val tags: String = "",
    val highlightThemeLabel: String = "",
    val highlightThemeId: String = "",
    val isHighlightOnly: Boolean = false
)

data class AssistantStrongHit(
    val code: String,
    val lemma: String,
    val transliteration: String,
    val language: String,
    val shortDef: String,
    val usageHint: String = ""
)

data class AssistantCommentaryHit(
    val source: String,
    val referenceLabel: String,
    val title: String,
    val excerpt: String,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val traditionLabel: String = ""
)

data class AssistantDevotionalHit(
    val dateLabelPt: String,
    val periodLabelPt: String,
    val titlePt: String,
    val scriptureRefPt: String,
    val excerpt: String,
    val bookId: Int,
    val chapter: Int,
    val verseStart: Int
)

data class AssistantDictHit(
    val termPt: String,
    val category: String,
    val originalTerms: String,
    val strongCodes: List<String>,
    val summary: String,
    val biblicalTheology: String = ""
)

data class AssistantPanoramaHit(
    val bookId: Int,
    val bookName: String,
    val divisionLabel: String,
    val author: String,
    val dateRange: String,
    val audienceAndContext: String,
    val centralTheme: String,
    val keyWordOriginal: String
)

data class AssistantHarmonyHit(
    val periodLabel: String,
    val title: String,
    val summaryPt: String,
    val parallelLabels: List<String>,
    val bookId: Int,
    val chapter: Int,
    val verseStart: Int
)

data class AssistantCitationHit(
    val category: String,
    val targetReferenceLabel: String,
    val targetText: String,
    val note: String,
    val bookId: Int,
    val chapter: Int,
    val verse: Int
)

data class AssistantAnswerPayload(
    val summary: String,
    val sourceBadges: List<String>,
    val verses: List<AssistantVerseHit> = emptyList(),
    val expandedChapterVerses: List<AssistantVerseHit> = emptyList(),
    val chapterExpandLabel: String = "",
    val comparisonReferenceLabel: String = "",
    val comparisonBookId: Int = 0,
    val comparisonChapter: Int = 0,
    val comparisonVerse: Int = 0,
    val translationComparisons: List<AssistantTranslationComparison> = emptyList(),
    val personalNotes: List<AssistantPersonalNoteHit> = emptyList(),
    val strongEntries: List<AssistantStrongHit> = emptyList(),
    val dictionaryEntries: List<AssistantDictHit> = emptyList(),
    val commentaries: List<AssistantCommentaryHit> = emptyList(),
    val bookPanoramas: List<AssistantPanoramaHit> = emptyList(),
    val harmonyEvents: List<AssistantHarmonyHit> = emptyList(),
    val citations: List<AssistantCitationHit> = emptyList(),
    val crossReferences: List<AssistantVerseHit> = emptyList(),
    val devotionals: List<AssistantDevotionalHit> = emptyList(),
    val followUpSuggestions: List<String> = emptyList(),
    val updatedContext: AssistantConversationContext = AssistantConversationContext(),
    val studyMode: AssistantStudyMode = AssistantStudyMode.BALANCED,
    val isDeepAnalysis: Boolean = false
) {
    val totalEvidenceCount: Int
        get() = verses.size + translationComparisons.size + personalNotes.size +
            crossReferences.size + strongEntries.size + dictionaryEntries.size +
            commentaries.size + bookPanoramas.size + harmonyEvents.size +
            citations.size + devotionals.size

    fun toPlainText(question: String): String = buildString {
        appendLine("Pergunta: $question")
        val depthSuffix = if (isDeepAnalysis) " · Análise aprofundada" else ""
        appendLine("Foco detectado: ${studyMode.labelPt}$depthSuffix")
        appendLine()
        appendLine(summary)
        val versesToExport = if (expandedChapterVerses.size > verses.size) expandedChapterVerses else verses
        if (versesToExport.isNotEmpty()) {
            appendLine()
            appendLine("VERSÍCULOS")
            versesToExport.forEach { appendLine("• ${it.referenceLabel} (${it.translationShortName}): ${it.text}") }
        }
        if (translationComparisons.size > 1) {
            appendLine()
            appendLine("COMPARAÇÃO ENTRE TRADUÇÕES — $comparisonReferenceLabel")
            translationComparisons.forEach { appendLine("• ${it.shortName}: ${it.text}") }
        }
        if (personalNotes.isNotEmpty()) {
            appendLine()
            appendLine("DO SEU CADERNO (NOTAS E DESTAQUES)")
            personalNotes.forEach { n ->
                val themePrefix = if (n.highlightThemeLabel.isNotBlank()) "[${n.highlightThemeLabel}] " else ""
                val titlePart = if (n.title.isNotBlank()) "${n.title} — " else ""
                appendLine("• ${n.referenceLabel} $themePrefix$titlePart${n.excerpt}")
            }
        }
        if (strongEntries.isNotEmpty()) {
            appendLine()
            appendLine("PALAVRAS NO ORIGINAL (STRONG)")
            strongEntries.forEach { appendLine("• ${it.code} (${it.lemma} · ${it.transliteration}): ${it.shortDef}") }
        }
        if (dictionaryEntries.isNotEmpty()) {
            appendLine()
            appendLine("DICIONÁRIO TEOLÓGICO")
            dictionaryEntries.forEach { appendLine("• ${it.termPt} (${it.category}): ${it.summary}") }
        }
        if (commentaries.isNotEmpty()) {
            appendLine()
            appendLine("COMENTÁRIOS")
            commentaries.forEach { appendLine("• ${it.source} — ${it.referenceLabel}: ${it.excerpt}") }
        }
        if (bookPanoramas.isNotEmpty()) {
            appendLine()
            appendLine("PANORAMA HISTÓRICO")
            bookPanoramas.forEach { p ->
                appendLine("• ${p.bookName} (${p.author}, ${p.dateRange}): ${p.centralTheme}")
            }
        }
        if (harmonyEvents.isNotEmpty()) {
            appendLine()
            appendLine("HARMONIA DOS EVANGELHOS")
            harmonyEvents.forEach { h ->
                appendLine("• ${h.title} (${h.parallelLabels.joinToString(", ")}): ${h.summaryPt}")
            }
        }
        if (citations.isNotEmpty()) {
            appendLine()
            appendLine("CITAÇÕES DIRETAS AT ↔ NT")
            citations.forEach { c ->
                appendLine("• [${c.category}] ${c.targetReferenceLabel}: ${c.note}")
            }
        }
        if (crossReferences.isNotEmpty()) {
            appendLine()
            appendLine("REFERÊNCIAS CRUZADAS (TSK)")
            crossReferences.forEach { appendLine("• ${it.referenceLabel}: ${it.text}") }
        }
        if (devotionals.isNotEmpty()) {
            appendLine()
            appendLine("DEVOCIONAIS (SPURGEON)")
            devotionals.forEach { appendLine("• ${it.titlePt} (${it.scriptureRefPt}): ${it.excerpt}") }
        }
    }.trim()
}

data class AssistantMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val answer: AssistantAnswerPayload? = null
)

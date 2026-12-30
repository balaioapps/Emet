package com.example.domain

import com.example.data.model.BibleBook
import com.example.data.model.BibleVerse
import java.util.Locale

data class StructuredTopicPreview(
    val title: String,
    val body: String,
    val linkedReferences: String
)

data class ResolvedDetectedRef(
    val ref: DetectedBiblicalRef,
    val resolvedText: String = "",
    val translationShortName: String = ""
)

data class StructuredOutlinePreview(
    val sourceName: String,
    val sourceKind: ExtractedSourceKind,
    val title: String,
    val subtitle: String,
    val category: String,
    val baseReference: String,
    val introduction: String,
    val topics: List<StructuredTopicPreview>,
    val conclusion: String,
    val detectedRefs: List<ResolvedDetectedRef>,
    val originalText: String,
    val processedText: String,
    val proofreadFixesCount: Int,
    val proofreadSummary: List<String>,
    val truncatedPages: Boolean = false
)

/**
 * Estruturador determinístico 100% offline de texto -> esboço pronto.
 * Não inventa uma única frase: apenas organiza o texto original do usuário em
 * Título, Texto-Base, Introdução, Tópicos e Conclusão, identifica referências
 * bíblicas reais e aplica correção básica de português (opcional).
 */
object OfflineOutlineStructurer {

    private val titlePrefixRegex = Regex("""^(?:t[ií]tulo|tema|assunto|mensagem|estudo|serm[aã]o)\s*[:\-–—]\s*(.+)$""", RegexOption.IGNORE_CASE)
    private val baseRefPrefixRegex = Regex("""^(?:texto[\s\-]*base|passagem(?:\s+b[ií]blica)?|leitura(?:\s+b[ií]blica)?|refer[êe]ncia(?:\s+base)?|base\s+b[ií]blica)\s*[:\-–—]\s*(.+)$""", RegexOption.IGNORE_CASE)
    private val introHeaderRegex = Regex("""^(?:#{1,3}\s*)?(?:(?:[0-9]{1,2}|[IVX]{1,4}|[A-H])\s*[\.\)\-–—]\s*)?(?:introdu[çc][ãa]o|abertura|contexto(?:\s+hist[óo]rico)?|apresenta[çc][ãa]o)\s*:?\s*$""", RegexOption.IGNORE_CASE)
    private val conclusionHeaderRegex = Regex("""^(?:#{1,3}\s*)?(?:(?:[0-9]{1,2}|[IVX]{1,4}|[A-H])\s*[\.\)\-–—]\s*)?(?:conclus[ãa]o|encerramento|aplica[çc][ãa]o(?:\s+pr[áa]tica|\s+final)?|apelo|desfecho|ora[çc][ãa]o(?:\s+final)?|considera[çc][õo]es\s+finais)\s*:?\s*$""", RegexOption.IGNORE_CASE)
    private val numberedTopicRegex = Regex("""^(?:#{1,3}\s+)?(?:(?:ponto|t[óo]pico|parte|li[çc][ãa]o)\s+)?([1-9][0-9]?|[IVX]{1,4}|[A-H])\s*[\.\)\-–—]\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val markdownHeadingRegex = Regex("""^#{1,3}\s+(.+)$""")
    private val bulletRegex = Regex("""^(?:[•\-\*▪▸►])\s+(.*)$""")

    private enum class SectionKind { PREAMBLE, INTRO, TOPIC, CONCLUSION }

    fun structure(
        rawText: String,
        sourceName: String,
        sourceKind: ExtractedSourceKind,
        books: List<BibleBook>,
        applyProofreading: Boolean = true,
        truncatedPages: Boolean = false
    ): StructuredOutlinePreview {
        val cleanRaw = rawText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()

        val proofResult = if (applyProofreading) {
            OfflinePortugueseProofreader.proofread(cleanRaw)
        } else {
            ProofreadResult(cleanRaw, 0, emptyList())
        }

        val workingText = proofResult.text
        val lines = workingText.lines().map { it.trim() }

        var detectedTitle = ""
        var detectedBaseRef = ""
        val introLines = mutableListOf<String>()
        val conclusionLines = mutableListOf<String>()
        val topics = mutableListOf<Pair<String, MutableList<String>>>()
        val preambleLines = mutableListOf<String>()

        var currentSection = SectionKind.PREAMBLE

        for (rawLine in lines) {
            if (rawLine.isBlank()) {
                when (currentSection) {
                    SectionKind.PREAMBLE -> if (preambleLines.isNotEmpty() && preambleLines.last().isNotBlank()) preambleLines.add("")
                    SectionKind.INTRO -> if (introLines.isNotEmpty() && introLines.last().isNotBlank()) introLines.add("")
                    SectionKind.TOPIC -> {
                        val lastList = topics.lastOrNull()?.second
                        if (lastList != null && lastList.isNotEmpty() && lastList.last().isNotBlank()) lastList.add("")
                    }
                    SectionKind.CONCLUSION -> if (conclusionLines.isNotEmpty() && conclusionLines.last().isNotBlank()) conclusionLines.add("")
                }
                continue
            }

            // Explicit Title: ...
            val titleMatch = titlePrefixRegex.find(rawLine)
            if (titleMatch != null && detectedTitle.isBlank()) {
                detectedTitle = titleMatch.groupValues[1].trim()
                continue
            }

            // Explicit Base Ref: ...
            val baseMatch = baseRefPrefixRegex.find(rawLine)
            if (baseMatch != null && detectedBaseRef.isBlank()) {
                detectedBaseRef = baseMatch.groupValues[1].trim()
                continue
            }

            // Section headers: Intro / Conclusion
            if (introHeaderRegex.matches(rawLine)) {
                currentSection = SectionKind.INTRO
                continue
            }
            if (conclusionHeaderRegex.matches(rawLine)) {
                currentSection = SectionKind.CONCLUSION
                continue
            }

            // Numbered topic or Markdown heading
            val mdMatch = markdownHeadingRegex.find(rawLine)
            if (mdMatch != null) {
                val headingText = mdMatch.groupValues[1].trim()
                if (rawLine.startsWith("# ") && detectedTitle.isBlank()) {
                    detectedTitle = headingText
                } else {
                    topics.add(headingText to mutableListOf())
                    currentSection = SectionKind.TOPIC
                }
                continue
            }

            val topicMatch = numberedTopicRegex.find(rawLine)
            if (topicMatch != null) {
                val rawCandidateTitle = topicMatch.groupValues[2].trim()
                val candidateTitle = if (isShortAllCapsHeading(rawCandidateTitle)) {
                    toTitleCaseKeepingAcronyms(rawCandidateTitle.removeSuffix(":"))
                } else {
                    rawCandidateTitle
                }
                // Avoid splitting tiny list items inside Intro/Conclusion if they are clearly sub-sentences
                val looksLikeHeading = candidateTitle.length <= 95 && !candidateTitle.endsWith(".")
                val isStrongNumbering = rawLine.startsWith("Tópico", ignoreCase = true) ||
                    rawLine.startsWith("Ponto", ignoreCase = true) ||
                    rawLine.startsWith("Parte", ignoreCase = true) ||
                    rawLine.startsWith("Lição", ignoreCase = true) ||
                    Regex("""^[IVX]{1,4}\s*[\.\)\-–—]\s+""").containsMatchIn(rawLine) ||
                    Regex("""^[1-9][0-9]?\s*[\.\)\-–—]\s+[A-ZÀ-Ý]""").containsMatchIn(rawLine)

                if (isStrongNumbering || (looksLikeHeading && currentSection != SectionKind.INTRO && currentSection != SectionKind.CONCLUSION)) {
                    topics.add(candidateTitle to mutableListOf())
                    currentSection = SectionKind.TOPIC
                    continue
                }
            }

            // Short ALL-CAPS standalone line as heading (e.g., "A FIDELIDADE DE DEUS")
            if (isShortAllCapsHeading(rawLine)) {
                val pretty = toTitleCaseKeepingAcronyms(rawLine.removeSuffix(":"))
                if (detectedTitle.isBlank() && preambleLines.isEmpty() && topics.isEmpty() && introLines.isEmpty()) {
                    detectedTitle = pretty
                } else {
                    topics.add(pretty to mutableListOf())
                    currentSection = SectionKind.TOPIC
                }
                continue
            }

            // Inline prefix "Introdução: text..." or "Conclusão: text..."
            if (rawLine.lowercase(Locale.ROOT).startsWith("introdução:") ||
                rawLine.lowercase(Locale.ROOT).startsWith("introducao:")
            ) {
                currentSection = SectionKind.INTRO
                val rest = rawLine.substringAfter(":").trim()
                if (rest.isNotBlank()) introLines.add(rest)
                continue
            }
            if (rawLine.lowercase(Locale.ROOT).startsWith("conclusão:") ||
                rawLine.lowercase(Locale.ROOT).startsWith("conclusao:")
            ) {
                currentSection = SectionKind.CONCLUSION
                val rest = rawLine.substringAfter(":").trim()
                if (rest.isNotBlank()) conclusionLines.add(rest)
                continue
            }

            // First short standalone line becomes Title if not set yet
            if (detectedTitle.isBlank() &&
                currentSection == SectionKind.PREAMBLE &&
                preambleLines.isEmpty() &&
                topics.isEmpty() &&
                rawLine.length in 3..90 &&
                !rawLine.endsWith(".")
            ) {
                detectedTitle = rawLine
                continue
            }

            val normalizedContentLine = bulletRegex.find(rawLine)?.let { "• ${it.groupValues[1].trim()}" } ?: rawLine
            when (currentSection) {
                SectionKind.PREAMBLE -> preambleLines.add(normalizedContentLine)
                SectionKind.INTRO -> introLines.add(normalizedContentLine)
                SectionKind.TOPIC -> topics.lastOrNull()?.second?.add(normalizedContentLine)
                    ?: preambleLines.add(normalizedContentLine)
                SectionKind.CONCLUSION -> conclusionLines.add(normalizedContentLine)
            }
        }

        // If no explicit topics were found, organize preamble paragraphs cleanly without losing a single word
        if (topics.isEmpty()) {
            val paragraphs = joinParagraphs(preambleLines)
            when {
                paragraphs.isEmpty() && introLines.isEmpty() -> {
                    topics.add("Conteúdo Importado" to mutableListOf(workingText))
                }
                paragraphs.size == 1 -> {
                    topics.add("Mensagem Principal" to mutableListOf(paragraphs.first()))
                }
                paragraphs.size == 2 -> {
                    if (introLines.isEmpty()) introLines.add(paragraphs[0])
                    topics.add("Desenvolvimento" to mutableListOf(paragraphs[1]))
                }
                else -> {
                    if (introLines.isEmpty()) {
                        introLines.add(paragraphs.first())
                        paragraphs.drop(1).dropLast(1).forEachIndexed { idx, para ->
                            val firstSentence = para.substringBefore('.').trim().take(54)
                            val topicTitle = if (firstSentence.length in 8..54) firstSentence else "Tópico ${idx + 1}"
                            topics.add(topicTitle to mutableListOf(para))
                        }
                        if (conclusionLines.isEmpty()) {
                            conclusionLines.add(paragraphs.last())
                        } else {
                            topics.add("Ponto ${topics.size + 1}" to mutableListOf(paragraphs.last()))
                        }
                    } else {
                        paragraphs.forEachIndexed { idx, para ->
                            topics.add("Tópico ${idx + 1}" to mutableListOf(para))
                        }
                    }
                }
            }
        } else if (preambleLines.isNotEmpty()) {
            // Put preamble lines into Intro if Intro is empty, otherwise prepend nicely
            val preambleText = preambleLines.joinToString("\n").trim()
            if (preambleText.isNotBlank()) {
                if (introLines.isEmpty()) {
                    introLines.addAll(preambleLines)
                } else {
                    introLines.add(0, "")
                    introLines.addAll(0, preambleLines)
                }
            }
        }

        // Detect all biblical references across the entire document
        val allRefs = OfflineReferenceDetector.detectAll(workingText, books)
        val finalBaseRef = when {
            detectedBaseRef.isNotBlank() -> {
                val normalized = OfflineReferenceDetector.detectAll(detectedBaseRef, books)
                    .joinToString("; ") { it.label }
                normalized.ifBlank { detectedBaseRef }
            }
            allRefs.isNotEmpty() -> allRefs.first().label
            else -> ""
        }

        val finalTitle = detectedTitle.ifBlank {
            sourceName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim()
                .replaceFirstChar { it.titlecase(Locale.ROOT) }
                .ifBlank { "Esboço Importado" }
        }

        val finalTopics = topics.map { (title, bodyLines) ->
            val cleanBody = bodyLines.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
            val topicRefs = OfflineReferenceDetector.detectAll("$title\n$cleanBody", books)
                .map { it.label }
                .distinct()
                .joinToString("; ")
            StructuredTopicPreview(
                title = title.trim().ifBlank { "Tópico" },
                body = cleanBody,
                linkedReferences = topicRefs
            )
        }

        val inferredCategory = inferCategory(workingText, finalTitle)

        return StructuredOutlinePreview(
            sourceName = sourceName,
            sourceKind = sourceKind,
            title = finalTitle,
            subtitle = "Estruturado offline a partir de $sourceName",
            category = inferredCategory,
            baseReference = finalBaseRef,
            introduction = introLines.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim(),
            topics = finalTopics,
            conclusion = conclusionLines.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim(),
            detectedRefs = allRefs.map { ResolvedDetectedRef(it) },
            originalText = cleanRaw,
            processedText = workingText,
            proofreadFixesCount = proofResult.totalFixes,
            proofreadSummary = proofResult.summary,
            truncatedPages = truncatedPages
        )
    }

    suspend fun resolveDetectedVerses(
        preview: StructuredOutlinePreview,
        translationId: String,
        translationShortName: String,
        loadSingleVerse: suspend (String, Int, Int, Int) -> BibleVerse?
    ): StructuredOutlinePreview {
        val resolved = preview.detectedRefs.map { item ->
            val ref = item.ref
            val isWholeChapter = ref.startVerse == null
            val verseStart = ref.startVerse ?: 1
            val verseEnd = if (isWholeChapter) 3 else (ref.endVerse ?: verseStart).coerceAtMost(verseStart + 3)
            val sb = StringBuilder()
            for (v in verseStart..verseEnd) {
                val found = loadSingleVerse(translationId, ref.book.id, ref.chapter, v) ?: continue
                if (sb.isNotEmpty()) sb.append(' ')
                if (verseEnd > verseStart) sb.append("$v ")
                sb.append(found.text.trim())
            }
            val transLabel = when {
                sb.isEmpty() -> ""
                isWholeChapter -> "$translationShortName · vv. 1–$verseEnd"
                else -> translationShortName
            }
            item.copy(
                resolvedText = sb.toString().trim(),
                translationShortName = transLabel
            )
        }
        return preview.copy(detectedRefs = resolved)
    }

    private fun joinParagraphs(lines: List<String>): List<String> {
        val result = mutableListOf<String>()
        val buf = mutableListOf<String>()
        for (l in lines) {
            if (l.isBlank()) {
                if (buf.isNotEmpty()) {
                    result.add(buf.joinToString("\n"))
                    buf.clear()
                }
            } else {
                buf.add(l)
            }
        }
        if (buf.isNotEmpty()) result.add(buf.joinToString("\n"))
        return result
    }

    private fun isShortAllCapsHeading(line: String): Boolean {
        val letters = line.filter { it.isLetter() }
        if (letters.length < 4 || line.length > 72) return false
        if (line.endsWith(".") && !line.endsWith("...")) return false
        val upperRatio = letters.count { it.isUpperCase() }.toDouble() / letters.length.toDouble()
        return upperRatio >= 0.90
    }

    private fun toTitleCaseKeepingAcronyms(text: String): String {
        val smallWords = setOf("de", "da", "do", "das", "dos", "e", "em", "na", "no", "a", "o", "as", "os", "para", "com", "por")
        return text.lowercase(Locale.ROOT).split(Regex("\\s+")).mapIndexed { idx, w ->
            if (idx > 0 && w in smallWords) w else w.replaceFirstChar { it.titlecase(Locale.ROOT) }
        }.joinToString(" ")
    }

    private fun inferCategory(text: String, title: String): String {
        val sample = "$title ${text.take(400)}".lowercase(Locale.ROOT)
        return when {
            sample.contains("devocional") || sample.contains("reflexão") || sample.contains("meditação") -> "Devocional"
            sample.contains("estudo bíblico") || sample.contains("exegese") || sample.contains("hebraico") || sample.contains("grego") -> "Estudo Bíblico"
            sample.contains("expositivo") || sample.contains("versículo") -> "Expositivo"
            else -> "Temático"
        }
    }
}

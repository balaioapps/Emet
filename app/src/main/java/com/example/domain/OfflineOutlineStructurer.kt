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

    private val titlePrefixRegex = Regex("""^(?:t[ií]tulo|tema|assunto|mensagem|estudo|serm[aã]o|devocional|prega[çc][ãa]o)\s*[:\-–—]\s*(.+)$""", RegexOption.IGNORE_CASE)
    private val baseRefPrefixRegex = Regex("""^(?:texto[\s\-]*base|passagem(?:\s+b[ií]blica)?|leitura(?:\s+b[ií]blica)?|refer[êe]ncia(?:\s+base)?|base\s+b[ií]blica|texto)\s*[:\-–—]\s*(.+)$""", RegexOption.IGNORE_CASE)
    private val introHeaderRegex = Regex("""^(?:#{1,3}\s*)?(?:(?:[0-9]{1,2}|[IVX]{1,4}|[A-H])\s*[\.\)\-–—]\s*)?(?:introdu[çc][ãa]o|abertura|contexto(?:\s+hist[óo]rico|\s+geral)?|contextualiza[çc][ãa]o|cen[áa]rio|apresenta[çc][ãa]o)\s*:?\s*$""", RegexOption.IGNORE_CASE)
    private val conclusionHeaderRegex = Regex("""^(?:#{1,3}\s*)?(?:(?:[0-9]{1,2}|[IVX]{1,4}|[A-H])\s*[\.\)\-–—]\s*)?(?:conclus[ãa]o(?:\s+e\s+aplica[çc][ãa]o)?|encerramento|aplica[çc][ãa]o(?:\s+pr[áa]tica|\s+final)?|apelo|desafio|desfecho|ora[çc][ãa]o(?:\s+final)?|considera[çc][õo]es\s+finais)\s*:?\s*$""", RegexOption.IGNORE_CASE)
    private val numberedTopicRegex = Regex("""^(?:#{1,3}\s+)?(?:(?:ponto|t[óo]pico|parte|li[çc][ãa]o|passo|etapa)\s+)?([1-9][0-9]?|[IVX]{1,4}|[A-H])[ºª]?\s*[\.\)\-–—:]\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val bracketNumberTopicRegex = Regex("""^\[([1-9][0-9]?)\]\s+(.+)$""")
    private val markdownHeadingRegex = Regex("""^#{1,3}\s+(.+)$""")
    private val bulletRegex = Regex("""^(?:[•\-\*▪▫▸►‣⁃✅✔☑👉📌🔹🔸➡]|✔️|➡️)\s*(.+)$""")

    // WhatsApp chat / forward artifacts
    private val zeroWidthCharsRegex = Regex("""[\u200B-\u200F\uFEFF]""")
    private val keycapNumberRegex = Regex("""([1-9])\uFE0F?\u20E3""")
    private val whatsappForwardOnlyRegex = Regex("""^(?:mensagem\s+encaminhada|encaminhada(?:\s+com\s+frequ[êe]ncia)?|forwarded(?:\s+many\s+times)?)\s*:?\s*$""", RegexOption.IGNORE_CASE)
    private val whatsappTimestampOnlyRegex = Regex("""^(?:\[\d{1,2}[:/]\d{2}[^\]]{0,30}\]|\d{1,2}/\d{1,2}(?:/\d{2,4})?(?:[,\s]+\d{1,2}[:h]\d{2})?)\s*$""")
    private val whatsappChatPrefixRegex = Regex("""^(?:\[\d{1,2}[:h]\d{2}(?:\s*,\s*\d{1,2}/\d{1,2}(?:/\d{2,4})?)?\]|\[\d{1,2}/\d{1,2}(?:/\d{2,4})?(?:[,\s]+\d{1,2}[:h]\d{2})?\]|\d{1,2}/\d{1,2}(?:/\d{2,4})?(?:[,\s]+\d{1,2}[:h]\d{2})?\s*[-–—]|\d{1,2}[:h]\d{2}\s*[-–—])\s*[^:\n]{1,48}:\s*(.*)$""")
    private val decorativeDividerRegex = Regex("""^[\s\-_=*~•·▪▫►▸─━═│┃┄┈┆┊✦✧❖✿❀✝📖🙏🔥✨]+$""")

    // Leading / trailing decorative symbols & emojis (keeps letters, digits, punctuation, markdown markers)
    private val leadingDecorRegex = Regex("""^(?:[\p{So}\p{Cn}\uFE0F\u20E3\u200D]+(?:\s+|$))+""")
    private val trailingDecorRegex = Regex("""(?:\s+[\p{So}\p{Cn}\uFE0F\u20E3\u200D]+)+$""")

    // WhatsApp inline styling detection & conversion
    private val whatsappBoldHeadingRegex = Regex("""^\*\*([^*\n]{3,90})\*\*:?\s*$|^\*([^\s*\n][^*\n]{1,88}[^\s*])\*:?\s*$|^_([^\s_\n][^_\n]{1,88}[^\s_])_:?\s*$""")
    private val whatsappBoldInlineRegex = Regex("""(?<!\*)\*([^\s*\n](?:[^*\n]*?[^\s*])?)\*(?!\*)""")
    private val whatsappItalicInlineRegex = Regex("""(?<![\p{L}\d_])_([^\s_\n](?:[^_\n]*?[^\s_])?)_(?![\p{L}\d_])""")
    private val whatsappStrikeInlineRegex = Regex("""(?<!~)~([^\s~\n](?:[^~\n]*?[^\s~])?)~(?!~)""")
    private val standaloneQuoteLineRegex = Regex("""^[“"](.{18,}?)[”"](?:\s*[-–—]\s*[^"\n]{2,40}|\s*\([^)\n]{3,40}\))?$""")

    private enum class SectionKind { PREAMBLE, INTRO, TOPIC, CONCLUSION }

    fun structure(
        rawText: String,
        sourceName: String,
        sourceKind: ExtractedSourceKind,
        books: List<BibleBook>,
        applyProofreading: Boolean = true,
        truncatedPages: Boolean = false
    ): StructuredOutlinePreview {
        val preSanitized = sanitizeRawWhatsAppText(rawText)

        val proofResult = if (applyProofreading) {
            OfflinePortugueseProofreader.proofread(preSanitized)
        } else {
            ProofreadResult(preSanitized, 0, emptyList())
        }

        val workingText = proofResult.text
        val hasExistingMarkdownBold = workingText.contains("**")
        val lines = workingText.lines().map { it.trim() }

        var detectedTitle = ""
        var detectedBaseRef = ""
        val introLines = mutableListOf<String>()
        val conclusionLines = mutableListOf<String>()
        val topics = mutableListOf<Pair<String, MutableList<String>>>()
        val preambleLines = mutableListOf<String>()

        var currentSection = SectionKind.PREAMBLE

        fun pushBlankIfNeeded() {
            when (currentSection) {
                SectionKind.PREAMBLE -> if (preambleLines.isNotEmpty() && preambleLines.last().isNotBlank()) preambleLines.add("")
                SectionKind.INTRO -> if (introLines.isNotEmpty() && introLines.last().isNotBlank()) introLines.add("")
                SectionKind.TOPIC -> {
                    val lastList = topics.lastOrNull()?.second
                    if (lastList != null && lastList.isNotEmpty() && lastList.last().isNotBlank()) lastList.add("")
                }
                SectionKind.CONCLUSION -> if (conclusionLines.isNotEmpty() && conclusionLines.last().isNotBlank()) conclusionLines.add("")
            }
        }

        for (rawLine in lines) {
            if (rawLine.isBlank() || decorativeDividerRegex.matches(rawLine)) {
                pushBlankIfNeeded()
                continue
            }

            // Prepare a cleaned heading candidate (strips decorative emojis, converts keycaps, unwraps *...* / _..._)
            val headingCandidate = prepareHeadingCandidate(rawLine)

            // 1. Explicit Title: ... (e.g. "📖 *TEMA: A Fidelidade de Deus*" or "*Tema:* ...")
            val titleMatch = titlePrefixRegex.find(headingCandidate)
            if (titleMatch != null && detectedTitle.isBlank()) {
                val rawTitleVal = stripPlainFormatting(titleMatch.groupValues[1].trim())
                detectedTitle = if (isShortAllCapsHeading(rawTitleVal)) {
                    toTitleCaseKeepingAcronyms(rawTitleVal)
                } else {
                    rawTitleVal
                }
                continue
            }

            // 2. Explicit Base Ref: ... (e.g. "📖 *Texto-base: Salmos 46:1-3*")
            val baseMatch = baseRefPrefixRegex.find(headingCandidate)
            if (baseMatch != null && detectedBaseRef.isBlank()) {
                val cleanedRef = stripPlainFormatting(baseMatch.groupValues[1].trim())
                if (cleanedRef.isNotBlank()) {
                    detectedBaseRef = cleanedRef
                    continue
                }
            }

            // 3. Explicit Section headers: Intro / Conclusion
            if (introHeaderRegex.matches(headingCandidate)) {
                currentSection = SectionKind.INTRO
                continue
            }
            if (conclusionHeaderRegex.matches(headingCandidate)) {
                currentSection = SectionKind.CONCLUSION
                continue
            }

            // 4. Inline prefix "Introdução: text..." or "Conclusão: text..."
            val lowerHeadingCandidate = headingCandidate.lowercase(Locale.ROOT)
            if (lowerHeadingCandidate.startsWith("introdução:") || lowerHeadingCandidate.startsWith("introducao:")) {
                currentSection = SectionKind.INTRO
                val rest = rawLine.substringAfter(":").trim().trimStart('*', '_', ' ')
                if (rest.isNotBlank()) {
                    introLines.add(formatBodyLine(rest, convertWhatsAppBold = !hasExistingMarkdownBold))
                }
                continue
            }
            if (lowerHeadingCandidate.startsWith("conclusão:") ||
                lowerHeadingCandidate.startsWith("conclusao:") ||
                lowerHeadingCandidate.startsWith("aplicação:") ||
                lowerHeadingCandidate.startsWith("aplicacao:") ||
                lowerHeadingCandidate.startsWith("aplicação prática:") ||
                lowerHeadingCandidate.startsWith("aplicacao pratica:")
            ) {
                currentSection = SectionKind.CONCLUSION
                val rest = rawLine.substringAfter(":").trim().trimStart('*', '_', ' ')
                if (rest.isNotBlank()) {
                    conclusionLines.add(formatBodyLine(rest, convertWhatsAppBold = !hasExistingMarkdownBold))
                }
                continue
            }

            // 5. Markdown heading (# / ## / ###)
            val mdMatch = markdownHeadingRegex.find(headingCandidate)
            if (mdMatch != null) {
                val headingText = cleanTopicHeading(mdMatch.groupValues[1])
                if (rawLine.startsWith("# ") && detectedTitle.isBlank()) {
                    detectedTitle = headingText
                } else if (headingText.isNotBlank()) {
                    topics.add(headingText to mutableListOf())
                    currentSection = SectionKind.TOPIC
                }
                continue
            }

            // 6. Numbered topic ("1. ...", "1️⃣ ...", "I - ...", "Tópico 2: ...", "[1] ...")
            val topicMatch = numberedTopicRegex.find(headingCandidate) ?: bracketNumberTopicRegex.find(headingCandidate)
            if (topicMatch != null) {
                val rawCandidateTitle = topicMatch.groupValues[2].trim()
                val candidateTitle = cleanTopicHeading(rawCandidateTitle)
                val looksLikeHeading = candidateTitle.length in 2..95 && !candidateTitle.endsWith(".")
                val isStrongNumbering = headingCandidate.startsWith("Tópico", ignoreCase = true) ||
                    headingCandidate.startsWith("Ponto", ignoreCase = true) ||
                    headingCandidate.startsWith("Parte", ignoreCase = true) ||
                    headingCandidate.startsWith("Lição", ignoreCase = true) ||
                    Regex("""^[IVX]{1,4}\s*[\.\)\-–—:]\s+""").containsMatchIn(headingCandidate) ||
                    Regex("""^[1-9][0-9]?[ºª]?\s*[\.\)\-–—:]\s+\S""").containsMatchIn(headingCandidate) ||
                    bracketNumberTopicRegex.matches(headingCandidate)

                if (candidateTitle.isNotBlank() &&
                    (isStrongNumbering || (looksLikeHeading && currentSection != SectionKind.INTRO && currentSection != SectionKind.CONCLUSION))
                ) {
                    topics.add(candidateTitle to mutableListOf())
                    currentSection = SectionKind.TOPIC
                    continue
                }
            }

            // 7. Standalone ALL-CAPS heading (after emoji & *...* strip)
            if (isShortAllCapsHeading(headingCandidate)) {
                val pretty = toTitleCaseKeepingAcronyms(stripPlainFormatting(headingCandidate.removeSuffix(":")))
                if (detectedTitle.isBlank() && preambleLines.isEmpty() && topics.isEmpty() && introLines.isEmpty()) {
                    detectedTitle = pretty
                } else {
                    topics.add(pretty to mutableListOf())
                    currentSection = SectionKind.TOPIC
                }
                continue
            }

            // 8. Standalone WhatsApp bold/italic heading line (e.g. "*Deus é nosso refúgio*" or "📌 *Segundo ponto:*")
            val lineNoDecor = stripDecorativeEmojis(rawLine)
            val boldHeadingMatch = whatsappBoldHeadingRegex.find(lineNoDecor)
            if (boldHeadingMatch != null) {
                val innerRaw = listOf(1, 2, 3)
                    .mapNotNull { idx -> boldHeadingMatch.groups[idx]?.value }
                    .firstOrNull()
                    ?.trim()
                    ?.removeSuffix(":")
                    ?.trim()
                    .orEmpty()
                val looksLikeSubheading = innerRaw.length in 3..85 &&
                    !innerRaw.endsWith(".") &&
                    !standaloneQuoteLineRegex.matches(innerRaw) &&
                    innerRaw.count { it == ',' } <= 2
                if (looksLikeSubheading) {
                    val pretty = cleanTopicHeading(innerRaw)
                    if (detectedTitle.isBlank() && preambleLines.isEmpty() && topics.isEmpty() && introLines.isEmpty()) {
                        detectedTitle = pretty
                    } else {
                        topics.add(pretty to mutableListOf())
                        currentSection = SectionKind.TOPIC
                    }
                    continue
                }
            }

            // 9. First short standalone line becomes Title (unless it's purely a Bible reference like "João 3:16")
            if (detectedTitle.isBlank() &&
                currentSection == SectionKind.PREAMBLE &&
                preambleLines.isEmpty() &&
                topics.isEmpty() &&
                headingCandidate.length in 3..90 &&
                !headingCandidate.endsWith(".")
            ) {
                val standaloneRefs = OfflineReferenceDetector.detectAll(headingCandidate, books)
                val isPureBibleRefLine = standaloneRefs.size == 1 &&
                    headingCandidate.length <= standaloneRefs.first().rawMatch.length + 6
                if (isPureBibleRefLine && detectedBaseRef.isBlank()) {
                    detectedBaseRef = standaloneRefs.first().label
                    continue
                }
                detectedTitle = stripPlainFormatting(headingCandidate.removeSuffix(":"))
                continue
            }

            val formattedContentLine = formatBodyLine(rawLine, convertWhatsAppBold = !hasExistingMarkdownBold)
            when (currentSection) {
                SectionKind.PREAMBLE -> preambleLines.add(formattedContentLine)
                SectionKind.INTRO -> introLines.add(formattedContentLine)
                SectionKind.TOPIC -> topics.lastOrNull()?.second?.add(formattedContentLine)
                    ?: preambleLines.add(formattedContentLine)
                SectionKind.CONCLUSION -> conclusionLines.add(formattedContentLine)
            }
        }

        // If no explicit topics were found, organize preamble paragraphs cleanly without chopping mid-word
        if (topics.isEmpty()) {
            val paragraphs = joinParagraphs(preambleLines)
            when {
                paragraphs.isEmpty() && introLines.isEmpty() -> {
                    val fallbackBody = workingText.lines()
                        .filterNot { it.isBlank() || decorativeDividerRegex.matches(it.trim()) }
                        .joinToString("\n") { formatBodyLine(it.trim(), convertWhatsAppBold = !hasExistingMarkdownBold) }
                    topics.add("Conteúdo Importado" to mutableListOf(fallbackBody.ifBlank { workingText }))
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
                            val firstSentence = stripPlainFormatting(para.substringBefore('\n').substringBefore('.')).trim()
                            val topicTitle = cleanWordBoundaryTitle(firstSentence, 58).ifBlank { "Tópico ${idx + 1}" }
                            topics.add(topicTitle to mutableListOf(para))
                        }
                        if (conclusionLines.isEmpty()) {
                            conclusionLines.add(paragraphs.last())
                        } else {
                            topics.add("Ponto ${topics.size + 1}" to mutableListOf(paragraphs.last()))
                        }
                    } else {
                        paragraphs.forEachIndexed { idx, para ->
                            val firstSentence = stripPlainFormatting(para.substringBefore('\n').substringBefore('.')).trim()
                            val topicTitle = cleanWordBoundaryTitle(firstSentence, 58).ifBlank { "Tópico ${idx + 1}" }
                            topics.add(topicTitle to mutableListOf(para))
                        }
                    }
                }
            }
        } else if (preambleLines.isNotEmpty()) {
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
            if (sourceKind == ExtractedSourceKind.PASTED && sourceName == "Texto colado") {
                if (finalBaseRef.isNotBlank()) "Estudo em $finalBaseRef" else "Esboço Estruturado"
            } else {
                sourceName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim()
                    .replaceFirstChar { it.titlecase(Locale.ROOT) }
                    .ifBlank { "Esboço Importado" }
            }
        }

        val finalTopics = topics.map { (title, bodyLines) ->
            val cleanBody = bodyLines.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
            val topicRefs = OfflineReferenceDetector.detectAll("$title\n$cleanBody", books)
                .map { it.label }
                .distinct()
                .joinToString("; ")
            StructuredTopicPreview(
                title = stripPlainFormatting(title).trim().ifBlank { "Tópico" },
                body = cleanBody,
                linkedReferences = topicRefs
            )
        }

        val inferredCategory = inferCategory(workingText, finalTitle)
        val cleanSubtitle = if (sourceKind == ExtractedSourceKind.PASTED) {
            "Estruturado offline a partir de texto colado"
        } else {
            "Estruturado offline a partir de $sourceName"
        }

        return StructuredOutlinePreview(
            sourceName = sourceName,
            sourceKind = sourceKind,
            title = stripPlainFormatting(finalTitle),
            subtitle = cleanSubtitle,
            category = inferredCategory,
            baseReference = finalBaseRef,
            introduction = introLines.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim(),
            topics = finalTopics,
            conclusion = conclusionLines.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim(),
            detectedRefs = allRefs.map { ResolvedDetectedRef(it) },
            originalText = preSanitized,
            processedText = workingText,
            proofreadFixesCount = proofResult.totalFixes,
            proofreadSummary = proofResult.summary,
            truncatedPages = truncatedPages
        )
    }

    internal fun sanitizeRawWhatsAppText(rawText: String): String {
        val base = rawText
            .replace('\u00A0', ' ')
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace(zeroWidthCharsRegex, "")

        val cleanedLines = mutableListOf<String>()
        for (rawLine in base.lines()) {
            var line = rawLine.trim()
            if (line.isBlank()) {
                if (cleanedLines.isNotEmpty() && cleanedLines.last().isNotBlank()) {
                    cleanedLines.add("")
                }
                continue
            }

            if (whatsappForwardOnlyRegex.matches(line) || whatsappTimestampOnlyRegex.matches(line)) {
                continue
            }

            val chatMatch = whatsappChatPrefixRegex.find(line)
            if (chatMatch != null) {
                line = chatMatch.groupValues[1].trim()
                if (line.isBlank()) continue
            }

            // Convert keycap emojis ("1️⃣", "🔟") and circled numbers ("①") before further parsing
            line = normalizeEmojiNumbers(line)

            if (decorativeDividerRegex.matches(line)) {
                if (cleanedLines.isNotEmpty() && cleanedLines.last().isNotBlank()) {
                    cleanedLines.add("")
                }
                continue
            }

            cleanedLines.add(line)
        }

        return cleanedLines
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun normalizeEmojiNumbers(line: String): String {
        var out = keycapNumberRegex.replace(line) { "${it.groupValues[1]}. " }
        out = out.replace("🔟", "10. ")
        val circledMap = mapOf(
            '①' to "1. ", '②' to "2. ", '③' to "3. ", '④' to "4. ", '⑤' to "5. ",
            '⑥' to "6. ", '⑦' to "7. ", '⑧' to "8. ", '⑨' to "9. ", '⑩' to "10. "
        )
        for ((ch, rep) in circledMap) {
            if (out.contains(ch)) out = out.replace(ch.toString(), rep)
        }
        return out.replace(Regex("""[ \t]{2,}"""), " ").trim()
    }

    private fun stripDecorativeEmojis(text: String): String {
        var out = text.trim()
        out = leadingDecorRegex.replace(out, "")
        out = trailingDecorRegex.replace(out, "")
        return out.trim()
    }

    private fun prepareHeadingCandidate(rawLine: String): String {
        var s = normalizeEmojiNumbers(rawLine)
        s = stripDecorativeEmojis(s)
        // Unwrap outer paired WhatsApp / Markdown wrappers around a heading, e.g. "*1. Ponto*" or "*Tema:* Luz"
        var prev: String
        do {
            prev = s
            s = s.trim()
            when {
                s.startsWith("**") && s.endsWith("**") && s.length > 4 ->
                    s = s.substring(2, s.length - 2).trim()
                s.startsWith("*") && s.endsWith("*") && s.length > 2 && !s.startsWith("* ") ->
                    s = s.substring(1, s.length - 1).trim()
                s.startsWith("__") && s.endsWith("__") && s.length > 4 ->
                    s = s.substring(2, s.length - 2).trim()
                s.startsWith("_") && s.endsWith("_") && s.length > 2 ->
                    s = s.substring(1, s.length - 1).trim()
                s.startsWith("~") && s.endsWith("~") && s.length > 2 ->
                    s = s.substring(1, s.length - 1).trim()
            }
            s = stripDecorativeEmojis(s)
        } while (s != prev)

        // Also clean inline prefix bold like "*Tema:* Meu título" or "*Introdução:* texto"
        s = Regex("""^\*([^*\n:]{2,32}:)\*\s*""").replace(s, "$1 ")
        s = Regex("""^_([^_\n:]{2,32}:)_\s*""").replace(s, "$1 ")
        return s.trim()
    }

    private fun stripPlainFormatting(text: String): String {
        var s = stripDecorativeEmojis(text)
        s = s.replace(Regex("""\*\*(.*?)\*\*"""), "$1")
        s = s.replace(Regex("""__(.*?)__"""), "$1")
        s = s.replace(Regex("""~([^~\n]+?)~"""), "$1")
        s = s.replace(Regex("""(?<!\*)\*([^*\n]+?)\*(?!\*)"""), "$1")
        s = s.replace(Regex("""(?<![\p{L}\d_])_([^_\n]+?)_(?![\p{L}\d_])"""), "$1")
        return s.replace(Regex("""^[•\-\*▪▫▸►]\s+"""), "").trim()
    }

    private fun cleanTopicHeading(rawHeading: String): String {
        val cleaned = stripPlainFormatting(rawHeading).removeSuffix(":").trim()
        return if (isShortAllCapsHeading(cleaned)) {
            toTitleCaseKeepingAcronyms(cleaned)
        } else {
            cleaned
        }
    }

    private fun formatBodyLine(rawLine: String, convertWhatsAppBold: Boolean): String {
        var line = normalizeEmojiNumbers(rawLine).trim()

        // Preserve existing blockquotes cleanly
        if (line.startsWith("> ")) {
            val quoteBody = convertWhatsAppInlineToEmetRich(
                stripDecorativeEmojis(line.removePrefix("> ").trim()),
                convertWhatsAppBold = convertWhatsAppBold
            )
            return "> $quoteBody"
        }

        // Convert bullet symbols & leading bullet emojis ("✅ ", "👉 ", "📌 ", "• ", "* ") to "- "
        val bulletMatch = bulletRegex.find(line)
        if (bulletMatch != null) {
            val inner = convertWhatsAppInlineToEmetRich(
                stripDecorativeEmojis(bulletMatch.groupValues[1].trim()),
                convertWhatsAppBold = convertWhatsAppBold
            )
            return "- $inner"
        }

        line = stripDecorativeEmojis(line)

        // Format standalone full-line Scripture/quote as blockquote
        if (standaloneQuoteLineRegex.matches(line)) {
            val rich = convertWhatsAppInlineToEmetRich(line, convertWhatsAppBold = convertWhatsAppBold)
            return "> $rich"
        }

        return convertWhatsAppInlineToEmetRich(line, convertWhatsAppBold = convertWhatsAppBold)
    }

    internal fun convertWhatsAppInlineToEmetRich(text: String, convertWhatsAppBold: Boolean): String {
        var out = text
        // Combined *_bold italic_* or _*bold italic*_ -> ***text***
        out = out.replace(Regex("""\*_([^\n*_]{1,160})_\*"""), "**$1**")
        out = out.replace(Regex("""_\*([^\n*_]{1,160})\*_"""), "**$1**")

        if (convertWhatsAppBold) {
            // WhatsApp *bold* -> Emet **bold**
            out = whatsappBoldInlineRegex.replace(out) { "**${it.groupValues[1]}**" }
        }
        // WhatsApp _italic_ -> Emet *italic*
        out = whatsappItalicInlineRegex.replace(out) { "*${it.groupValues[1]}*" }
        // WhatsApp ~strikethrough~ -> clean text without ugly tildes
        out = whatsappStrikeInlineRegex.replace(out) { it.groupValues[1] }
        return out.trim()
    }

    private fun cleanWordBoundaryTitle(sentence: String, maxLen: Int): String {
        val clean = sentence.trim().trimEnd(':', '-', ',', ';', '.')
        if (clean.length <= maxLen) return if (clean.length >= 4) clean else ""
        val cut = clean.take(maxLen)
        val lastSpace = cut.lastIndexOf(' ')
        val bounded = if (lastSpace >= 12) cut.substring(0, lastSpace) else cut
        return bounded.trim().trimEnd(':', '-', ',', ';', '.')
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
        val smallWords = setOf(
            "de", "da", "do", "das", "dos", "e", "em", "na", "no", "nas", "nos",
            "a", "o", "as", "os", "ao", "aos", "à", "às",
            "para", "com", "por", "pelo", "pela", "pelos", "pelas", "sobre", "sem"
        )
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

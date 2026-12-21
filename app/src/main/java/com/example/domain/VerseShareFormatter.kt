package com.example.domain

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.OutlineWithTopics

object VerseShareFormatter {

    /**
     * Compacta lista ordenada de números de versículos:
     * ex.: [16, 17, 18] -> "16–18"; [1, 3, 4, 14] -> "1, 3–4, 14".
     */
    fun formatVerseRange(verseNumbers: List<Int>): String {
        val sorted = verseNumbers.distinct().sorted()
        if (sorted.isEmpty()) return ""
        val parts = mutableListOf<String>()
        var rangeStart = sorted.first()
        var prev = rangeStart
        for (i in 1 until sorted.size) {
            val current = sorted[i]
            if (current == prev + 1) {
                prev = current
            } else {
                parts.add(if (rangeStart == prev) "$rangeStart" else "$rangeStart–$prev")
                rangeStart = current
                prev = current
            }
        }
        parts.add(if (rangeStart == prev) "$rangeStart" else "$rangeStart–$prev")
        return parts.joinToString(", ")
    }

    fun formatReferenceHeader(
        verses: List<BibleVerse>,
        booksById: Map<Int, BibleBook>,
        translationShortName: String? = null
    ): String {
        if (verses.isEmpty()) return ""
        val sorted = verses.sortedWith(compareBy({ it.bookId }, { it.chapter }, { it.verse }))
        val grouped = sorted.groupBy { it.bookId to it.chapter }
        val refLabel = grouped.entries.joinToString("; ") { (key, list) ->
            val bookName = booksById[key.first]?.name ?: "Livro ${key.first}"
            val range = formatVerseRange(list.map { it.verse })
            "$bookName ${key.second}:$range"
        }
        return if (!translationShortName.isNullOrBlank()) "$refLabel ($translationShortName)" else refLabel
    }

    fun formatForWhatsApp(
        verses: List<BibleVerse>,
        booksById: Map<Int, BibleBook>,
        translationShortName: String
    ): String {
        if (verses.isEmpty()) return ""
        val sorted = verses.sortedWith(compareBy({ it.bookId }, { it.chapter }, { it.verse }))
        val header = formatReferenceHeader(sorted, booksById, translationShortName)
        return buildString {
            append("*").append(header).append("*\n\n")
            val singleChapter = sorted.map { it.bookId to it.chapter }.distinct().size == 1
            sorted.forEach { v ->
                if (singleChapter) {
                    if (sorted.size > 1) {
                        append("*").append(v.verse).append("* ").append(v.text.trim()).append("\n")
                    } else {
                        append("\"").append(v.text.trim()).append("\"\n")
                    }
                } else {
                    val abbr = booksById[v.bookId]?.abbreviation ?: "L${v.bookId}"
                    append("*").append(abbr).append(" ").append(v.chapter).append(":").append(v.verse).append("* ")
                        .append(v.text.trim()).append("\n")
                }
            }
            append("\n_Compartilhado pelo Emet_")
        }.trim()
    }

    fun formatPlainText(
        verses: List<BibleVerse>,
        booksById: Map<Int, BibleBook>,
        translationShortName: String
    ): String {
        if (verses.isEmpty()) return ""
        val sorted = verses.sortedWith(compareBy({ it.bookId }, { it.chapter }, { it.verse }))
        val header = formatReferenceHeader(sorted, booksById, translationShortName)
        return buildString {
            append(header).append("\n\n")
            val singleChapter = sorted.map { it.bookId to it.chapter }.distinct().size == 1
            sorted.forEach { v ->
                if (singleChapter) {
                    if (sorted.size > 1) {
                        append(v.verse).append(" ").append(v.text.trim()).append("\n")
                    } else {
                        append(v.text.trim()).append("\n")
                    }
                } else {
                    val abbr = booksById[v.bookId]?.abbreviation ?: "L${v.bookId}"
                    append(abbr).append(" ").append(v.chapter).append(":").append(v.verse).append(" ")
                        .append(v.text.trim()).append("\n")
                }
            }
        }.trim()
    }

    fun formatForOutlineCitation(
        verses: List<BibleVerse>,
        booksById: Map<Int, BibleBook>,
        translationShortName: String? = null
    ): String {
        if (verses.isEmpty()) return ""
        val sorted = verses.sortedWith(compareBy({ it.bookId }, { it.chapter }, { it.verse }))
        val header = formatReferenceHeader(sorted, booksById, translationShortName)
        if (sorted.size == 1) {
            return "> **$header** — ${sorted.first().text.trim()}"
        }
        val singleChapter = sorted.map { it.bookId to it.chapter }.distinct().size == 1
        return buildString {
            append("> **$header**\n")
            sorted.forEach { v ->
                if (singleChapter) {
                    append("> ${v.verse}. ${v.text.trim()}\n")
                } else {
                    val abbr = booksById[v.bookId]?.abbreviation ?: "L${v.bookId}"
                    append("> $abbr ${v.chapter}:${v.verse} — ${v.text.trim()}\n")
                }
            }
        }.trimEnd()
    }

    fun shareToWhatsApp(context: Context, message: String) {
        val pm = context.packageManager
        val targetPackage = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            if (targetPackage != null) {
                setPackage(targetPackage)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            if (targetPackage != null) {
                context.startActivity(intent)
            } else {
                val chooser = Intent.createChooser(intent, "Compartilhar versículos no WhatsApp")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            }
        }.onFailure {
            runCatching {
                val fallback = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                }
                val chooser = Intent.createChooser(fallback, "Compartilhar versículos")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            }
        }
    }

    fun shareGeneric(context: Context, message: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            val chooser = Intent.createChooser(intent, "Compartilhar versículos")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    private fun romanNumeralForOutline(n: Int): String = when (n) {
        1 -> "I"
        2 -> "II"
        3 -> "III"
        4 -> "IV"
        5 -> "V"
        6 -> "VI"
        7 -> "VII"
        8 -> "VIII"
        9 -> "IX"
        10 -> "X"
        else -> n.toString()
    }

    private fun resolveTopicRefLabels(
        linkedReferences: String,
        booksById: Map<Int, BibleBook>,
        translationsById: Map<String, BibleTranslation>
    ): String {
        val refs = linkedReferences.split(";").map { it.trim() }.filter { it.isNotEmpty() }
        if (refs.isEmpty()) return ""
        return refs.mapNotNull { code ->
            val parsed = LexicalDiffEngine.parseOutlineReference(code) ?: return@mapNotNull null
            val bookLabel = booksById[parsed.bookId]?.abbreviation ?: "L${parsed.bookId}"
            val tr = parsed.translationId?.let { translationsById[it]?.shortName }
            if (!tr.isNullOrBlank()) "$bookLabel ${parsed.chapter}:${parsed.verse} ($tr)"
            else "$bookLabel ${parsed.chapter}:${parsed.verse}"
        }.joinToString(" · ")
    }

    fun formatOutlineForWhatsApp(
        item: OutlineWithTopics,
        booksById: Map<Int, BibleBook>,
        translationsById: Map<String, BibleTranslation> = emptyMap()
    ): String {
        val outline = item.outline
        val topics = item.sortedTopics
        val transShort = translationsById[outline.defaultTranslationId]?.shortName
        return buildString {
            append("*").append(outline.title.ifBlank { "Esboço Bíblico" }).append("*\n")
            if (outline.subtitle.isNotBlank()) {
                append("_").append(outline.subtitle.trim()).append("_\n")
            }
            val metaParts = buildList {
                if (outline.category.isNotBlank()) add(outline.category)
                if (outline.baseReference.isNotBlank()) add("Texto-Base: ${outline.baseReference.trim()}")
                if (!transShort.isNullOrBlank()) add(transShort)
            }
            if (metaParts.isNotEmpty()) {
                append(metaParts.joinToString(" · ")).append("\n")
            }

            val introPlain = RichTextEngine.stripMarkupForPlainText(outline.introductionRich).trim()
            if (introPlain.isNotBlank()) {
                append("\n*Introdução*\n")
                append(introPlain).append("\n")
            }

            val isCampaign = CampaignOutlineHelper.isCampaignOutline(outline, topics)
            if (isCampaign && topics.isNotEmpty()) {
                append("\n*Escala da Campanha*\n")
                topics.forEachIndexed { idx, topic ->
                    val dayTag = topic.dayLabel.trim().ifBlank { "Dia ${idx + 1}" }
                    val datePart = topic.scheduledDateLabel.trim().takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    val ministerPart = topic.ministerName.trim().ifBlank { "A definir" }
                    append("• *").append(dayTag).append(datePart).append(":* ").append(ministerPart)
                    val cleanTitle = topic.title.trim()
                    if (cleanTitle.isNotBlank() && !cleanTitle.equals(dayTag, ignoreCase = true)) {
                        append(" — ").append(cleanTitle)
                    }
                    append("\n")
                }
            }

            if (topics.isNotEmpty()) {
                topics.forEachIndexed { idx, topic ->
                    val topicTitle = topic.title.trim().ifBlank { "Tópico ${idx + 1}" }
                    val topicBody = RichTextEngine.stripMarkupForPlainText(topic.bodyRich).trim()
                    val refs = resolveTopicRefLabels(topic.linkedReferences, booksById, translationsById)
                    val heading = if (topic.dayLabel.isNotBlank()) {
                        if (!topicTitle.equals(topic.dayLabel.trim(), ignoreCase = true)) {
                            "${topic.dayLabel.trim()} — $topicTitle"
                        } else {
                            topic.dayLabel.trim()
                        }
                    } else {
                        "${romanNumeralForOutline(idx + 1)}. $topicTitle"
                    }
                    append("\n*").append(heading).append("*\n")
                    val rosterMeta = listOfNotNull(
                        topic.scheduledDateLabel.trim().takeIf { it.isNotBlank() },
                        topic.ministerName.trim().takeIf { it.isNotBlank() }?.let { "Ministrante: $it" }
                    ).joinToString(" · ")
                    if (rosterMeta.isNotBlank()) {
                        append("_").append(rosterMeta).append("_\n")
                    }
                    if (refs.isNotBlank()) {
                        append("_Referências: ").append(refs).append("_\n")
                    }
                    if (topicBody.isNotBlank()) {
                        append(topicBody).append("\n")
                    }
                }
            }

            val conclusionPlain = RichTextEngine.stripMarkupForPlainText(outline.conclusionRich).trim()
            if (conclusionPlain.isNotBlank()) {
                append("\n*Conclusão & Aplicação*\n")
                append(conclusionPlain).append("\n")
            }

            append("\n_Preparado no Emet · Bíblia & Exegese_")
        }.trim()
    }

    fun formatOutlinePlainText(
        item: OutlineWithTopics,
        booksById: Map<Int, BibleBook>,
        translationsById: Map<String, BibleTranslation> = emptyMap()
    ): String {
        val outline = item.outline
        val topics = item.sortedTopics
        val transShort = translationsById[outline.defaultTranslationId]?.shortName
        return buildString {
            append(outline.title.ifBlank { "Esboço Bíblico" }).append("\n")
            if (outline.subtitle.isNotBlank()) {
                append(outline.subtitle.trim()).append("\n")
            }
            val metaParts = buildList {
                if (outline.category.isNotBlank()) add(outline.category)
                if (outline.baseReference.isNotBlank()) add("Texto-Base: ${outline.baseReference.trim()}")
                if (!transShort.isNullOrBlank()) add(transShort)
            }
            if (metaParts.isNotEmpty()) {
                append(metaParts.joinToString(" · ")).append("\n")
            }

            val introPlain = RichTextEngine.stripMarkupForPlainText(outline.introductionRich).trim()
            if (introPlain.isNotBlank()) {
                append("\nINTRODUÇÃO\n")
                append(introPlain).append("\n")
            }

            val isCampaign = CampaignOutlineHelper.isCampaignOutline(outline, topics)
            if (isCampaign && topics.isNotEmpty()) {
                append("\nESCALA DA CAMPANHA\n")
                topics.forEachIndexed { idx, topic ->
                    val dayTag = topic.dayLabel.trim().ifBlank { "Dia ${idx + 1}" }
                    val datePart = topic.scheduledDateLabel.trim().takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    val ministerPart = topic.ministerName.trim().ifBlank { "A definir" }
                    append("- ").append(dayTag).append(datePart).append(": ").append(ministerPart)
                    val cleanTitle = topic.title.trim()
                    if (cleanTitle.isNotBlank() && !cleanTitle.equals(dayTag, ignoreCase = true)) {
                        append(" — ").append(cleanTitle)
                    }
                    append("\n")
                }
            }

            if (topics.isNotEmpty()) {
                topics.forEachIndexed { idx, topic ->
                    val topicTitle = topic.title.trim().ifBlank { "Tópico ${idx + 1}" }
                    val topicBody = RichTextEngine.stripMarkupForPlainText(topic.bodyRich).trim()
                    val refs = resolveTopicRefLabels(topic.linkedReferences, booksById, translationsById)
                    val heading = if (topic.dayLabel.isNotBlank()) {
                        if (!topicTitle.equals(topic.dayLabel.trim(), ignoreCase = true)) {
                            "${topic.dayLabel.trim()} — $topicTitle"
                        } else {
                            topic.dayLabel.trim()
                        }
                    } else {
                        "${romanNumeralForOutline(idx + 1)}. $topicTitle"
                    }
                    append("\n").append(heading).append("\n")
                    val rosterMeta = listOfNotNull(
                        topic.scheduledDateLabel.trim().takeIf { it.isNotBlank() },
                        topic.ministerName.trim().takeIf { it.isNotBlank() }?.let { "Ministrante: $it" }
                    ).joinToString(" · ")
                    if (rosterMeta.isNotBlank()) {
                        append(rosterMeta).append("\n")
                    }
                    if (refs.isNotBlank()) {
                        append("Referências: ").append(refs).append("\n")
                    }
                    if (topicBody.isNotBlank()) {
                        append(topicBody).append("\n")
                    }
                }
            }

            val conclusionPlain = RichTextEngine.stripMarkupForPlainText(outline.conclusionRich).trim()
            if (conclusionPlain.isNotBlank()) {
                append("\nCONCLUSÃO & APLICAÇÃO\n")
                append(conclusionPlain).append("\n")
            }
        }.trim()
    }
}

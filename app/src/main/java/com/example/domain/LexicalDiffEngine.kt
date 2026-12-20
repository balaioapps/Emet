package com.example.domain

import java.text.Normalizer
import java.util.Locale

/**
 * Lightweight 100% offline lexical comparator for Portuguese Bible translations.
 * Splits a verse into display tokens and flags words that diverge from the base translation
 * (ignoring case, accents, and punctuation during matching while keeping original text intact).
 */
object LexicalDiffEngine {

    data class DiffToken(
        val text: String,
        val isDifferent: Boolean
    )

    private val splitRegex = Regex("(\\s+)")

    fun normalizeWord(raw: String): String {
        val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        for (ch in decomposed) {
            val type = Character.getType(ch)
            if (type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt()
            ) {
                continue
            }
            if (Character.isLetterOrDigit(ch)) {
                sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString()
    }

    fun extractNormalizedWordSet(text: String): Set<String> {
        return text.split(splitRegex)
            .map { normalizeWord(it) }
            .filter { it.length >= 2 }
            .toSet()
    }

    /**
     * Highlights words in [candidateText] that do not appear in [baseWordSet].
     * Skips highlighting for original Hebrew/Greek witnesses so original scripts stay clean.
     */
    fun diffAgainstBase(
        candidateText: String,
        baseWordSet: Set<String>,
        isOriginalScript: Boolean = false
    ): List<DiffToken> {
        if (candidateText.isBlank()) return emptyList()
        if (isOriginalScript || baseWordSet.isEmpty()) {
            return listOf(DiffToken(candidateText, isDifferent = false))
        }
        val pieces = candidateText.split(Regex("(?<=\\s)|(?=\\s)"))
        return pieces.map { piece ->
            val norm = normalizeWord(piece)
            val differs = norm.length >= 2 && norm !in baseWordSet
            DiffToken(text = piece, isDifferent = differs)
        }
    }

    /**
     * Formats an outline linkedReference code with optional translationId.
     * Supports both legacy "bookId:chapter:verse" and new "bookId:chapter:verse:translationId".
     */
    fun encodeOutlineReference(
        bookId: Int,
        chapter: Int,
        verse: Int,
        translationId: String? = null
    ): String {
        val cleanTrans = translationId?.trim().orEmpty()
        return if (cleanTrans.isNotEmpty()) {
            "$bookId:$chapter:$verse:$cleanTrans"
        } else {
            "$bookId:$chapter:$verse"
        }
    }

    data class ParsedOutlineReference(
        val bookId: Int,
        val chapter: Int,
        val verse: Int,
        val translationId: String?
    )

    fun parseOutlineReference(rawCode: String): ParsedOutlineReference? {
        val parts = rawCode.trim().split(":")
        if (parts.size < 3) return null
        val b = parts[0].toIntOrNull() ?: return null
        val c = parts[1].toIntOrNull() ?: return null
        val v = parts[2].toIntOrNull() ?: return null
        val tr = parts.getOrNull(3)?.trim()?.takeIf { it.isNotEmpty() }
        return ParsedOutlineReference(b, c, v, tr)
    }
}

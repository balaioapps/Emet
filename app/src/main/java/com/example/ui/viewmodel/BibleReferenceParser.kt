package com.example.ui.viewmodel

import com.example.data.model.BibleBook
import java.text.Normalizer
import java.util.Locale

internal object BibleReferenceParser {
    private val refQueryRegex = Regex("""^([1-3]?\s*[A-Za-zÀ-ÿ\s.]+?)\s+(\d+)(?:[:.,\s]+(\d+))?$""")
    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val nonAlphaNumSpaceRegex = Regex("[^a-z0-9\\s]")
    private val multiSpaceRegex = Regex("\\s+")
    private val digitsRegex = Regex("\\d+")

    fun normalizeBookToken(raw: String): String {
        val decomposed = Normalizer.normalize(raw.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return diacriticsRegex.replace(decomposed, "")
            .replace(nonAlphaNumSpaceRegex, " ")
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    fun parseSimpleReferenceQuery(raw: String, bookList: List<BibleBook>): Triple<Int, Int, Int?>? {
        val m = refQueryRegex.find(raw.trim()) ?: return null
        val bookQuery = normalizeBookToken(m.groupValues[1].replace(".", ""))
        if (bookQuery.isEmpty()) return null
        val chapter = m.groupValues[2].toIntOrNull() ?: return null
        val verse = m.groupValues[3].toIntOrNull()
        val matchedBook = bookList.firstOrNull { b ->
            val normName = normalizeBookToken(b.name)
            val normAbbr = normalizeBookToken(b.abbreviation)
            normName == bookQuery || normAbbr == bookQuery || normName.startsWith(bookQuery)
        } ?: return null
        return Triple(matchedBook.id, chapter, verse)
    }

    data class BasePassageSpec(
        val book: BibleBook,
        val chapter: Int,
        val startVerse: Int?,
        val endVerse: Int?
    )

    fun parseBasePassageSpec(raw: String, allBooks: List<BibleBook>): BasePassageSpec? {
        val cleanedFirstRef = raw.split(";", "|").firstOrNull()?.trim().orEmpty()
        val normalizedRef = normalizeBookToken(cleanedFirstRef)
        if (normalizedRef.isBlank()) return null

        val candidatePairs = allBooks.flatMap { book ->
            listOfNotNull(
                normalizeBookToken(book.name).takeIf { it.isNotBlank() }?.let { it to book },
                normalizeBookToken(book.abbreviation).takeIf { it.isNotBlank() }?.let { it to book },
                normalizeBookToken(book.name.replace(" ", "")).takeIf { it.isNotBlank() }?.let { it to book }
            )
        }.sortedByDescending { it.first.length }

        var matchedBook: BibleBook? = null
        var remainder = ""
        for ((token, book) in candidatePairs) {
            if (normalizedRef.startsWith(token)) {
                val after = normalizedRef.removePrefix(token)
                if (after.isEmpty() || after.startsWith(" ") || after.first().isDigit()) {
                    matchedBook = book
                    remainder = after.trim()
                    break
                }
            }
        }
        val book = matchedBook ?: return null

        val numbers = digitsRegex.findAll(remainder).mapNotNull { it.value.toIntOrNull() }.toList()
        val chapter = numbers.firstOrNull() ?: return null
        val startVerse = numbers.getOrNull(1)
        val endVerse = numbers.getOrNull(2)?.coerceAtLeast(startVerse ?: 1)
        return BasePassageSpec(book = book, chapter = chapter, startVerse = startVerse, endVerse = endVerse)
    }
}

package com.example.domain

import com.example.data.model.StrongEntry
import com.example.data.repository.EmetRepository
import java.text.Normalizer
import java.util.Locale

enum class StrongPosFilter(val id: String, val label: String) {
    ALL("ALL", "Todas"),
    VERB("VERB", "Verbo"),
    NOUN("NOUN", "Substantivo"),
    ADJECTIVE("ADJECTIVE", "Adjetivo"),
    ADVERB("ADVERB", "Advérbio")
}

object StrongFilterEngine {

    private val verbPattern = Regex(
        """\b(verbo|verbos|ação de|ato de|forma verbal|v\.)\b""",
        RegexOption.IGNORE_CASE
    )
    private val nounPattern = Regex(
        """\b(substantivo|subst\.|nome próprio|nome masculino|nome feminino|nome neutro|pessoa|lugar|objeto|subst)\b""",
        RegexOption.IGNORE_CASE
    )
    private val adjectivePattern = Regex(
        """\b(adjetivo|adjetivos|adj\.|qualidade de|relativo a|semelhante a|pertencente a)\b""",
        RegexOption.IGNORE_CASE
    )
    private val adverbPattern = Regex(
        """\b(advérbio|adverbio|adv\.|de modo|de maneira|de forma)\b""",
        RegexOption.IGNORE_CASE
    )
    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")

    fun normalize(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val nfd = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
        return diacriticsRegex.replace(nfd, "").lowercase(Locale.ROOT)
    }

    fun matchesPosFilter(entry: StrongEntry, posFilterId: String): Boolean {
        if (posFilterId == StrongPosFilter.ALL.id || posFilterId.isBlank()) return true
        val combined = buildString {
            append(entry.shortDef)
            append(' ')
            append(entry.usageSummary)
            append(' ')
            append(entry.detailedDef.take(180))
        }
        return when (posFilterId) {
            StrongPosFilter.VERB.id -> verbPattern.containsMatchIn(combined)
            StrongPosFilter.NOUN.id -> nounPattern.containsMatchIn(combined)
            StrongPosFilter.ADJECTIVE.id -> adjectivePattern.containsMatchIn(combined)
            StrongPosFilter.ADVERB.id -> adverbPattern.containsMatchIn(combined)
            else -> true
        }
    }

    fun hasDetailedDefinition(entry: StrongEntry): Boolean {
        return entry.bdbThayerDef.isNotBlank() || entry.detailedDef.trim().length > 80
    }

    fun hasTheologicalSense(entry: StrongEntry): Boolean {
        return TheologicalAndTskCatalog.resolveTheologicalSense(entry, entry.code) != null
    }

    fun deduplicateByCanonicalCode(entries: List<StrongEntry>): List<StrongEntry> {
        if (entries.size <= 1) return entries
        val chosen = LinkedHashMap<String, StrongEntry>(entries.size)
        for (entry in entries) {
            val canon = EmetRepository.canonicalStrongCode(entry.code)
            val existing = chosen[canon]
            if (existing == null || richnessScore(entry, canon) > richnessScore(existing, canon)) {
                chosen[canon] = entry
            }
        }
        return chosen.values.toList()
    }

    private fun richnessScore(entry: StrongEntry, canonicalCode: String): Int {
        var score = 0
        if (entry.code.equals(canonicalCode, ignoreCase = true)) score += 1000
        if (entry.bdbThayerDef.isNotBlank()) score += 300
        if (entry.detailedDef.isNotBlank()) score += entry.detailedDef.length.coerceAtMost(250)
        score += entry.shortDef.length.coerceAtMost(100)
        return score
    }

    fun sortByRelevance(entries: List<StrongEntry>, query: String): List<StrongEntry> {
        val rawQuery = query.trim()
        if (rawQuery.isEmpty() || entries.size <= 1) return entries
        val normQuery = normalize(rawQuery)
        val upperQuery = rawQuery.uppercase(Locale.ROOT)
        val canonQuery = EmetRepository.canonicalStrongCode(rawQuery)

        return entries.sortedWith(
            compareBy<StrongEntry>(
                { relevanceTier(it, upperQuery, canonQuery, normQuery) },
                { if (it.code.equals(EmetRepository.canonicalStrongCode(it.code), ignoreCase = true)) 0 else 1 },
                { it.code.length },
                { it.code }
            )
        )
    }

    private fun relevanceTier(
        entry: StrongEntry,
        upperQuery: String,
        canonQuery: String,
        normQuery: String
    ): Int {
        val upperCode = entry.code.trim().uppercase(Locale.ROOT)
        val canonCode = EmetRepository.canonicalStrongCode(upperCode)
        if (canonCode == canonQuery && (upperQuery.startsWith("H") || upperQuery.startsWith("G"))) {
            return 0
        }
        if (upperCode.startsWith(upperQuery)) return 1

        val normShort = normalize(entry.shortDef)
        if (normShort == normQuery) return 2
        if (normShort.startsWith(normQuery)) return 3

        val normTranslit = normalize(entry.transliteration)
        if (normTranslit == normQuery || normTranslit.startsWith(normQuery)) return 4

        val normDomain = normalize(entry.semanticDomain)
        if (normDomain == normQuery || normDomain.startsWith(normQuery)) return 5

        if (normShort.contains(normQuery)) return 6
        if (normTranslit.contains(normQuery)) return 7

        val dictEntry = TheologicalAndTskCatalog.findDictionaryEntryByStrongCode(canonCode)
        if (dictEntry != null && normalize(dictEntry.termPt).contains(normQuery)) return 8

        if (normDomain.contains(normQuery)) return 9
        if (entry.lemma.contains(upperQuery, ignoreCase = true)) return 10

        val effectiveRelated = entry.relatedStrongs.ifBlank {
            StrongFamilyCatalog.resolveRelatedCsv(canonCode)
        }
        if (canonQuery.isNotBlank() && effectiveRelated.contains(canonQuery, ignoreCase = true)) return 11

        if (normalize(entry.detailedDef).contains(normQuery) ||
            normalize(entry.bdbThayerDef).contains(normQuery)
        ) {
            return 12
        }
        return 13
    }

    fun applyFilters(
        entries: List<StrongEntry>,
        query: String,
        languageFilter: String,
        onlyFavorites: Boolean,
        favoriteCodes: Set<String>,
        posFilter: String,
        onlyTheological: Boolean,
        onlyDetailed: Boolean,
        deduplicateCodes: Boolean
    ): List<StrongEntry> {
        val byLang = when (languageFilter) {
            "HEBREW" -> entries.filter { it.language == "HEBREW" }
            "GREEK" -> entries.filter { it.language == "GREEK" }
            else -> entries
        }
        val byFav = if (onlyFavorites) {
            byLang.filter { EmetRepository.canonicalStrongCode(it.code) in favoriteCodes }
        } else {
            byLang
        }
        val byPos = if (posFilter != StrongPosFilter.ALL.id) {
            byFav.filter { matchesPosFilter(it, posFilter) }
        } else {
            byFav
        }
        val byTheo = if (onlyTheological) {
            byPos.filter { hasTheologicalSense(it) }
        } else {
            byPos
        }
        val byDetailed = if (onlyDetailed) {
            byTheo.filter { hasDetailedDefinition(it) }
        } else {
            byTheo
        }
        val sorted = sortByRelevance(byDetailed, query)
        return if (deduplicateCodes) deduplicateByCanonicalCode(sorted) else sorted
    }
}

package com.example.data.repository

import java.text.Normalizer
import java.util.Locale

internal object BibleSearchNormalizer {
    private val strongCodeRegex = Regex("^([HG])0*(\\d+)([A-Z]?)$")

    fun canonicalStrongCode(rawCode: String): String {
        val clean = rawCode.trim().uppercase(Locale.ROOT)
        if (clean.isEmpty()) return ""
        val match = strongCodeRegex.find(clean) ?: return clean
        val prefix = match.groupValues[1]
        val num = match.groupValues[2].toIntOrNull() ?: return clean
        val suffix = match.groupValues[3]
        return "$prefix${num.toString().padStart(4, '0')}$suffix"
    }

    fun candidateStrongCodes(rawCode: String): List<String> {
        val trimmed = rawCode.trim()
        if (trimmed.isEmpty()) return emptyList()
        val upper = trimmed.uppercase(Locale.ROOT)
        val match = strongCodeRegex.find(upper)
        val baseList = if (match == null) {
            listOf(upper, trimmed)
        } else {
            val prefix = match.groupValues[1]
            val num = match.groupValues[2].toIntOrNull()
            if (num == null) {
                listOf(upper, trimmed)
            } else {
                val suffix = match.groupValues[3]
                val padded = "$prefix${num.toString().padStart(4, '0')}$suffix"
                val unpadded = "$prefix$num$suffix"
                buildList {
                    add(upper)
                    add(padded)
                    add(unpadded)
                    if (suffix.isNotEmpty()) {
                        add("$prefix${num.toString().padStart(4, '0')}")
                        add("$prefix$num")
                    }
                    add(trimmed)
                }
            }
        }
        return buildList(baseList.size * 2) {
            for (item in baseList) {
                if (item.isNotBlank()) {
                    add(item)
                    add(item.lowercase(Locale.ROOT))
                }
            }
        }.distinct()
    }

    fun normalizeForBibleSearch(raw: String): String {
        if (raw.isEmpty()) return ""
        var hasNonAscii = false
        for (i in 0 until raw.length) {
            if (raw[i].code > 0x7F) {
                hasNonAscii = true
                break
            }
        }
        val source = if (hasNonAscii) Normalizer.normalize(raw, Normalizer.Form.NFD) else raw
        val sb = StringBuilder(source.length)
        var lastWasSpace = true
        for (i in 0 until source.length) {
            val ch = source[i]
            if (hasNonAscii) {
                val type = Character.getType(ch)
                if (type == Character.NON_SPACING_MARK.toInt() ||
                    type == Character.COMBINING_SPACING_MARK.toInt() ||
                    type == Character.ENCLOSING_MARK.toInt()
                ) {
                    continue
                }
            }
            if (Character.isLetterOrDigit(ch)) {
                sb.append(ch.lowercaseChar())
                lastWasSpace = false
            } else if (!lastWasSpace) {
                sb.append(' ')
                lastWasSpace = true
            }
        }
        if (sb.isNotEmpty() && sb[sb.length - 1] == ' ') {
            sb.setLength(sb.length - 1)
        }
        return sb.toString()
    }
}

package com.example.domain

import android.content.Context
import com.example.data.repository.BibleSearchNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.Calendar
import java.util.Locale
import java.util.zip.GZIPInputStream

enum class DevotionalPeriod(
    val code: String,
    val labelPt: String,
    val shortLabelPt: String
) {
    MORNING(code = "M", labelPt = "Manhã", shortLabelPt = "Manhã"),
    EVENING(code = "E", labelPt = "Vigília da Noite", shortLabelPt = "Vigília da Noite");

    companion object {
        fun fromCode(raw: String?): DevotionalPeriod {
            return when (raw?.trim()?.uppercase(Locale.ROOT)) {
                "E", "EVENING", "NOITE", "PM" -> EVENING
                else -> MORNING
            }
        }
    }
}

data class DevotionalParagraphBlock(
    val text: String,
    val isPoetic: Boolean = false
)

data class DailyDevotionalEntry(
    val dayOfYear: Int,
    val month: Int,
    val dayOfMonth: Int,
    val dateKey: String,
    val dateLabelPt: String,
    val titlePt: String,
    val scriptureRefPt: String,
    val bookId: Int,
    val chapter: Int,
    val verseStart: Int,
    val verseEnd: Int,
    val keyVerseQuotePt: String,
    val paragraphsPt: List<String>,
    val themeTags: List<String> = emptyList(),
    val period: DevotionalPeriod = DevotionalPeriod.MORNING,
    val author: String = "Charles H. Spurgeon"
) {
    val uniqueKey: String
        get() = "${dateKey}_${period.code}"

    val estimatedReadingMinutes: Int
        get() {
            val words = (keyVerseQuotePt + " " + paragraphsPt.joinToString(" "))
                .split(Regex("\\s+"))
                .count { it.isNotBlank() }
            return ((words + 150) / 170).coerceIn(2, 8)
        }
}

object DevotionalEditorialFormatter {

    private val sentenceSplitRegex = Regex("(?<=[.!?])\\s+(?=[\"“‘A-ZÁÀÂÃÉÈÊÍÎÓÔÕÚÇ])")

    fun formatBlocks(paragraphs: List<String>): List<DevotionalParagraphBlock> {
        val out = ArrayList<DevotionalParagraphBlock>(paragraphs.size + 2)
        for (raw in paragraphs) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) continue

            if ('\n' in trimmed) {
                val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
                if (lines.size >= 2 && lines.maxOf { it.length } <= 125) {
                    out.add(DevotionalParagraphBlock(text = lines.joinToString("\n"), isPoetic = true))
                    continue
                }
            }

            val normalized = trimmed.replace(Regex("\\s+"), " ")
            if (normalized.length <= 540) {
                out.add(DevotionalParagraphBlock(text = normalized, isPoetic = false))
            } else {
                splitFallbackProse(normalized).forEach { chunk ->
                    out.add(DevotionalParagraphBlock(text = chunk, isPoetic = false))
                }
            }
        }
        return out
    }

    private fun splitFallbackProse(text: String): List<String> {
        val sentences = text.split(sentenceSplitRegex).map { it.trim() }.filter { it.isNotEmpty() }
        if (sentences.size <= 1) return listOf(text)
        val result = ArrayList<String>()
        val buf = StringBuilder()
        var sentenceCount = 0
        for (sentence in sentences) {
            if (buf.isNotEmpty() && ((buf.length + 1 + sentence.length > 440 && buf.length >= 180) || sentenceCount >= 3)) {
                result.add(buf.toString().trim())
                buf.setLength(0)
                sentenceCount = 0
            }
            if (buf.isNotEmpty()) buf.append(' ')
            buf.append(sentence)
            sentenceCount++
        }
        if (buf.isNotEmpty()) {
            val tail = buf.toString().trim()
            if (result.isNotEmpty() && tail.length < 110 && result.last().length + 1 + tail.length <= 540) {
                result[result.lastIndex] = "${result.last()} $tail"
            } else {
                result.add(tail)
            }
        }
        return result
    }
}

object DevotionalCatalog {

    private const val MORNING_ASSET_PATH = "estudos_ptbr/spurgeon_morning_evening_ptbr.json.gz"
    private const val EVENING_ASSET_PATH = "estudos_ptbr/spurgeon_evening_ptbr.json.gz"

    private val monthShortNamesPt = mapOf(
        1 to "Jan",
        2 to "Fev",
        3 to "Mar",
        4 to "Abr",
        5 to "Mai",
        6 to "Jun",
        7 to "Jul",
        8 to "Ago",
        9 to "Set",
        10 to "Out",
        11 to "Nov",
        12 to "Dez"
    )

    private val loadMutex = Mutex()
    @Volatile
    private var cachedEntries: List<DailyDevotionalEntry>? = null

    suspend fun loadAll(context: Context): List<DailyDevotionalEntry> {
        cachedEntries?.let { return it }
        return loadMutex.withLock {
            cachedEntries?.let { return@withLock it }
            val loaded = withContext(Dispatchers.IO) {
                val morning = loadAssetEntries(context, MORNING_ASSET_PATH, DevotionalPeriod.MORNING)
                val evening = runCatching {
                    loadAssetEntries(context, EVENING_ASSET_PATH, DevotionalPeriod.EVENING)
                }.getOrDefault(emptyList())
                morning + evening
            }
            if (loaded.isNotEmpty()) {
                cachedEntries = loaded
            }
            loaded
        }
    }

    private fun loadAssetEntries(
        context: Context,
        assetPath: String,
        defaultPeriod: DevotionalPeriod
    ): List<DailyDevotionalEntry> {
        val strippedPath = assetPath.removeSuffix(".gz")
        val candidates = listOf(strippedPath, assetPath).distinct()
        var lastError: Throwable? = null
        var parsed: List<DailyDevotionalEntry>? = null
        for (candidate in candidates) {
            try {
                parsed = context.assets.open(candidate).use { rawStream ->
                    parseStream(rawStream, defaultPeriod = defaultPeriod)
                }
                if (parsed.isNotEmpty()) break
            } catch (t: Throwable) {
                lastError = t
            }
        }
        return parsed ?: throw (lastError ?: IllegalStateException("Devocional não encontrado nos assets: $assetPath"))
    }

    fun parseStream(
        rawStream: java.io.InputStream,
        defaultPeriod: DevotionalPeriod = DevotionalPeriod.MORNING
    ): List<DailyDevotionalEntry> {
        val bis = java.io.BufferedInputStream(rawStream, 16 * 1024)
        bis.mark(4)
        val b0 = bis.read()
        val b1 = bis.read()
        bis.reset()
        val isGzip = (b0 == 0x1f && b1 == 0x8b)
        val textStream = if (isGzip) GZIPInputStream(bis, 16 * 1024) else bis
        return BufferedReader(InputStreamReader(textStream, StandardCharsets.UTF_8), 32 * 1024).use { reader ->
            parseJsonArray(reader.readText(), defaultPeriod = defaultPeriod)
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun parseJsonArray(
        rawJson: String,
        defaultPeriod: DevotionalPeriod = DevotionalPeriod.MORNING
    ): List<DailyDevotionalEntry> {
        val parsed = MiniJsonReader(rawJson).parseValue() as? List<*> ?: return emptyList()
        val out = ArrayList<DailyDevotionalEntry>(parsed.size)
        for (i in parsed.indices) {
            val obj = parsed[i] as? Map<String, Any?> ?: continue
            val pList = (obj["p"] as? List<*>)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotBlank() } }
                ?: emptyList()
            val tgList = (obj["tg"] as? List<*>)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotBlank() } }
                ?: emptyList()

            val month = ((obj["m"] as? Number)?.toInt() ?: 1).coerceIn(1, 12)
            val md = ((obj["md"] as? Number)?.toInt() ?: 1).coerceIn(1, 31)
            val dateKey = obj["dk"]?.toString()?.trim()?.takeIf { it.isNotBlank() }
                ?: String.format(Locale.ROOT, "%02d-%02d", month, md)
            val verseStart = ((obj["vs"] as? Number)?.toInt() ?: 1).coerceAtLeast(1)
            val verseEnd = ((obj["ve"] as? Number)?.toInt() ?: verseStart).coerceAtLeast(verseStart)
            val periodRaw = obj["pr"]?.toString()?.trim()
            val period = if (periodRaw.isNullOrBlank()) defaultPeriod else DevotionalPeriod.fromCode(periodRaw)

            out.add(
                DailyDevotionalEntry(
                    dayOfYear = (obj["d"] as? Number)?.toInt() ?: (i + 1),
                    month = month,
                    dayOfMonth = md,
                    dateKey = dateKey,
                    dateLabelPt = obj["dl"]?.toString()?.trim().orEmpty(),
                    titlePt = obj["t"]?.toString()?.trim().orEmpty(),
                    scriptureRefPt = obj["r"]?.toString()?.trim().orEmpty(),
                    bookId = ((obj["b"] as? Number)?.toInt() ?: 19).coerceIn(1, 66),
                    chapter = ((obj["c"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                    verseStart = verseStart,
                    verseEnd = verseEnd,
                    keyVerseQuotePt = obj["q"]?.toString()?.trim().orEmpty(),
                    paragraphsPt = pList,
                    themeTags = tgList,
                    period = period
                )
            )
        }
        return out
    }

    fun todayDateKey(calendar: Calendar = Calendar.getInstance()): String {
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.ROOT, "%02d-%02d", month, day)
    }

    fun defaultPeriodForNow(
        nightVigilEnabled: Boolean,
        isTodayMorningRead: Boolean,
        calendar: Calendar = Calendar.getInstance()
    ): DevotionalPeriod {
        if (!nightVigilEnabled) return DevotionalPeriod.MORNING
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        return if (hour >= 18 || isTodayMorningRead) {
            DevotionalPeriod.EVENING
        } else {
            DevotionalPeriod.MORNING
        }
    }

    fun monthShortLabel(month: Int): String = monthShortNamesPt[month] ?: "Mês $month"

    fun findEntryForDate(
        entries: List<DailyDevotionalEntry>,
        dateKey: String,
        period: DevotionalPeriod = DevotionalPeriod.MORNING
    ): DailyDevotionalEntry? {
        if (entries.isEmpty()) return null
        return entries.firstOrNull { it.dateKey == dateKey && it.period == period }
            ?: entries.firstOrNull { it.dateKey == dateKey }
            ?: entries.firstOrNull { it.period == period }
            ?: entries.first()
    }

    fun adjacentDateKey(
        entries: List<DailyDevotionalEntry>,
        currentDateKey: String,
        delta: Int
    ): String {
        if (entries.isEmpty()) return currentDateKey
        val calendarDays = entries.filter { it.period == DevotionalPeriod.MORNING }.ifEmpty { entries }
        val idx = calendarDays.indexOfFirst { it.dateKey == currentDateKey }.let { if (it < 0) 0 else it }
        val target = ((idx + delta) % calendarDays.size + calendarDays.size) % calendarDays.size
        return calendarDays[target].dateKey
    }

    fun filterEntries(
        entries: List<DailyDevotionalEntry>,
        monthFilter: Int? = null,
        query: String = "",
        periodFilter: DevotionalPeriod? = null
    ): List<DailyDevotionalEntry> {
        val byPeriod = if (periodFilter != null) {
            entries.filter { it.period == periodFilter }
        } else {
            entries
        }
        val byMonth = if (monthFilter != null) {
            byPeriod.filter { it.month == monthFilter }
        } else {
            byPeriod
        }
        val cleanQuery = BibleSearchNormalizer.normalizeForBibleSearch(query)
        val matched = if (cleanQuery.isBlank()) {
            byMonth
        } else {
            val tokens = cleanQuery.split(" ").filter { it.isNotBlank() }
            byMonth.filter { entry ->
                val searchable = BibleSearchNormalizer.normalizeForBibleSearch(
                    buildString {
                        append(entry.titlePt).append(' ')
                        append(entry.scriptureRefPt).append(' ')
                        append(entry.dateLabelPt).append(' ')
                        append(entry.period.labelPt).append(' ')
                        append(entry.keyVerseQuotePt).append(' ')
                        append(entry.themeTags.joinToString(" ")).append(' ')
                        append(entry.paragraphsPt.joinToString(" "))
                    }
                )
                tokens.all { token -> token in searchable }
            }
        }
        return matched.sortedWith(compareBy<DailyDevotionalEntry> { it.dayOfYear }.thenBy { it.period.ordinal })
    }

    private class MiniJsonReader(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // skip '{'
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                if (pos < src.length && src[pos] == ':') pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == '}') pos++
                    break
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            pos++ // skip '['
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseValue())
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == ']') pos++
                    break
                }
            }
            return list
        }

        private fun parseString(): String {
            if (pos >= src.length || src[pos] != '"') return ""
            pos++ // skip opening '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) break
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 <= src.length) {
                                    val code = src.substring(pos, pos + 4).toIntOrNull(16)
                                    if (code != null) sb.append(code.toChar())
                                    pos += 4
                                }
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun parseNumber(): Number {
            val start = pos
            while (pos < src.length && (src[pos] in '0'..'9' || src[pos] == '-' || src[pos] == '+' || src[pos] == '.' || src[pos] == 'e' || src[pos] == 'E')) {
                pos++
            }
            val token = src.substring(start, pos)
            return token.toLongOrNull() ?: token.toDoubleOrNull() ?: 0
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) {
                pos++
            }
        }
    }
}

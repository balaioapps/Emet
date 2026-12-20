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
    val author: String = "Charles H. Spurgeon"
)

object DevotionalCatalog {

    private const val ASSET_PATH = "estudos_ptbr/spurgeon_morning_evening_ptbr.json.gz"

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
                val strippedPath = ASSET_PATH.removeSuffix(".gz")
                val candidates = listOf(strippedPath, ASSET_PATH).distinct()
                var lastError: Throwable? = null
                var parsed: List<DailyDevotionalEntry>? = null
                for (candidate in candidates) {
                    try {
                        parsed = context.assets.open(candidate).use { rawStream ->
                            parseStream(rawStream)
                        }
                        if (parsed.isNotEmpty()) break
                    } catch (t: Throwable) {
                        lastError = t
                    }
                }
                parsed ?: throw (lastError ?: IllegalStateException("Devocional não encontrado nos assets."))
            }
            if (loaded.isNotEmpty()) {
                cachedEntries = loaded
            }
            loaded
        }
    }

    fun parseStream(rawStream: java.io.InputStream): List<DailyDevotionalEntry> {
        val bis = java.io.BufferedInputStream(rawStream, 16 * 1024)
        bis.mark(4)
        val b0 = bis.read()
        val b1 = bis.read()
        bis.reset()
        val isGzip = (b0 == 0x1f && b1 == 0x8b)
        val textStream = if (isGzip) GZIPInputStream(bis, 16 * 1024) else bis
        return BufferedReader(InputStreamReader(textStream, StandardCharsets.UTF_8), 32 * 1024).use { reader ->
            parseJsonArray(reader.readText())
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun parseJsonArray(rawJson: String): List<DailyDevotionalEntry> {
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
                    themeTags = tgList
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

    fun monthShortLabel(month: Int): String = monthShortNamesPt[month] ?: "Mês $month"

    fun findEntryForDate(
        entries: List<DailyDevotionalEntry>,
        dateKey: String
    ): DailyDevotionalEntry? {
        if (entries.isEmpty()) return null
        return entries.firstOrNull { it.dateKey == dateKey } ?: entries.first()
    }

    fun adjacentDateKey(
        entries: List<DailyDevotionalEntry>,
        currentDateKey: String,
        delta: Int
    ): String {
        if (entries.isEmpty()) return currentDateKey
        val idx = entries.indexOfFirst { it.dateKey == currentDateKey }.let { if (it < 0) 0 else it }
        val target = ((idx + delta) % entries.size + entries.size) % entries.size
        return entries[target].dateKey
    }

    fun filterEntries(
        entries: List<DailyDevotionalEntry>,
        monthFilter: Int? = null,
        query: String = ""
    ): List<DailyDevotionalEntry> {
        val byMonth = if (monthFilter != null) {
            entries.filter { it.month == monthFilter }
        } else {
            entries
        }
        val cleanQuery = BibleSearchNormalizer.normalizeForBibleSearch(query)
        if (cleanQuery.isBlank()) return byMonth
        val tokens = cleanQuery.split(" ").filter { it.isNotBlank() }
        return byMonth.filter { entry ->
            val searchable = BibleSearchNormalizer.normalizeForBibleSearch(
                buildString {
                    append(entry.titlePt).append(' ')
                    append(entry.scriptureRefPt).append(' ')
                    append(entry.dateLabelPt).append(' ')
                    append(entry.keyVerseQuotePt).append(' ')
                    append(entry.themeTags.joinToString(" ")).append(' ')
                    append(entry.paragraphsPt.joinToString(" "))
                }
            )
            tokens.all { token -> token in searchable }
        }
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

package com.example.domain

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.Reader
import java.io.StringReader

/**
 * Tokenizador BPE compatível com Hugging Face `tokenizer.json` (incluindo IBM Granite
 * Embedding 311M Multilingual R2 / vocabulário Gemma-3 de 262k tokens e byte-fallback).
 *
 * Lê `tokenizer.json` em streaming (~64 KB de buffer) sem carregar árvores DOM gigantes,
 * armazena merges em tabela hash primitiva `(idA, idB) -> (rank, mergedId)` de baixo consumo
 * de heap e suporta cache binário (`tokenizer.bin`) para inicialização instantânea (< 50 ms).
 */
class HuggingFaceBpeTokenizer private constructor(
    private val pieceToId: HashMap<String, Int>,
    private val mergeTable: PairMergeTable,
    private val byteFallbackIds: IntArray,
    private val specialTokensDesc: List<Pair<String, Int>>,
    val bosId: Int,
    val eosId: Int,
    val padId: Int,
    val unkId: Int,
    val prependBos: Boolean,
    val appendEos: Boolean,
    val replaceSpaceWithMetaspace: Boolean,
    val byteFallback: Boolean,
    val vocabSize: Int
) {
    data class EncodedSequence(
        val inputIds: IntArray,
        val attentionMask: IntArray,
        val activeTokenCount: Int
    )

    internal class PairMergeTable(initialCapacity: Int = 16_384) {
        var capacity: Int = nextPowerOfTwo(initialCapacity.coerceAtLeast(64))
            private set
        var mask: Int = capacity - 1
            private set
        var keys: LongArray = LongArray(capacity) { EMPTY_KEY }
            private set
        var ranks: IntArray = IntArray(capacity)
            private set
        var mergedIds: IntArray = IntArray(capacity)
            private set
        var size: Int = 0
            private set

        fun put(idA: Int, idB: Int, rank: Int, mergedId: Int) {
            if ((size + 1) * 10 >= capacity * 6) {
                rehash(capacity * 2)
            }
            val key = packPair(idA, idB)
            var slot = mixHash(key) and mask
            while (true) {
                val existing = keys[slot]
                if (existing == EMPTY_KEY) {
                    keys[slot] = key
                    ranks[slot] = rank
                    mergedIds[slot] = mergedId
                    size++
                    return
                }
                if (existing == key) {
                    if (rank < ranks[slot]) {
                        ranks[slot] = rank
                        mergedIds[slot] = mergedId
                    }
                    return
                }
                slot = (slot + 1) and mask
            }
        }

        /**
         * Retorna `(rank.toLong() shl 32) or (mergedId.toLong() and 0xFFFFFFFFL)` ou `-1L` se ausente.
         */
        fun lookupPacked(idA: Int, idB: Int): Long {
            val key = packPair(idA, idB)
            var slot = mixHash(key) and mask
            while (true) {
                val existing = keys[slot]
                if (existing == EMPTY_KEY) return -1L
                if (existing == key) {
                    return (ranks[slot].toLong() shl 32) or (mergedIds[slot].toLong() and 0xFFFFFFFFL)
                }
                slot = (slot + 1) and mask
            }
        }

        private fun rehash(newCapacity: Int) {
            val nextCap = nextPowerOfTwo(newCapacity)
            val nextMask = nextCap - 1
            val nextKeys = LongArray(nextCap) { EMPTY_KEY }
            val nextRanks = IntArray(nextCap)
            val nextMerged = IntArray(nextCap)
            for (i in 0 until capacity) {
                val k = keys[i]
                if (k != EMPTY_KEY) {
                    var slot = mixHash(k) and nextMask
                    while (nextKeys[slot] != EMPTY_KEY) {
                        slot = (slot + 1) and nextMask
                    }
                    nextKeys[slot] = k
                    nextRanks[slot] = ranks[i]
                    nextMerged[slot] = mergedIds[i]
                }
            }
            capacity = nextCap
            mask = nextMask
            keys = nextKeys
            ranks = nextRanks
            mergedIds = nextMerged
        }

        fun replaceArrays(
            newCap: Int,
            newSize: Int,
            newKeys: LongArray,
            newRanks: IntArray,
            newMerged: IntArray
        ) {
            capacity = newCap
            mask = newCap - 1
            size = newSize
            keys = newKeys
            ranks = newRanks
            mergedIds = newMerged
        }

        companion object {
            const val EMPTY_KEY: Long = -1L

            fun packPair(idA: Int, idB: Int): Long =
                ((idA.toLong() and 0xFFFFFFL) shl 24) or (idB.toLong() and 0xFFFFFFL)

            private fun mixHash(key: Long): Int {
                var h = key * -7046029254386353131L
                h = h xor (h ushr 32)
                return h.toInt()
            }

            private fun nextPowerOfTwo(v: Int): Int {
                var p = 64
                while (p < v && p > 0) p = p shl 1
                return if (p > 0) p else v
            }
        }
    }

    private val chunkCacheLock = Any()
    private val chunkCache = object : LinkedHashMap<String, IntArray>(512, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, IntArray>?): Boolean = size > 4096
    }

    fun encode(text: String, maxLength: Int = 512): EncodedSequence {
        val rawTokens = encodeToIds(text)
        val extraSpecials = (if (prependBos) 1 else 0) + (if (appendEos) 1 else 0)
        val maxContent = (maxLength - extraSpecials).coerceAtLeast(0)
        val contentCount = rawTokens.size.coerceAtMost(maxContent)
        val activeCount = contentCount + extraSpecials

        val inputIds = IntArray(activeCount)
        val attentionMask = IntArray(activeCount) { 1 }
        var pos = 0
        if (prependBos) {
            inputIds[pos++] = bosId
        }
        for (i in 0 until contentCount) {
            inputIds[pos++] = rawTokens[i]
        }
        if (appendEos) {
            inputIds[pos] = eosId
        }
        return EncodedSequence(
            inputIds = inputIds,
            attentionMask = attentionMask,
            activeTokenCount = activeCount
        )
    }

    fun encodePadded(text: String, targetLength: Int): EncodedSequence {
        val base = encode(text, maxLength = targetLength)
        if (base.activeTokenCount == targetLength) return base
        val ids = IntArray(targetLength) { padId }
        val mask = IntArray(targetLength)
        for (i in 0 until base.activeTokenCount) {
            ids[i] = base.inputIds[i]
            mask[i] = 1
        }
        return EncodedSequence(ids, mask, base.activeTokenCount)
    }

    internal fun encodeToIds(rawText: String): IntArray {
        if (rawText.isEmpty()) return IntArray(0)
        val out = ArrayList<Int>(rawText.length / 3 + 4)

        if (specialTokensDesc.isEmpty()) {
            encodeNormalSegment(rawText, out)
            return out.toIntArray()
        }

        var cursor = 0
        val n = rawText.length
        while (cursor < n) {
            var matchedSpecial: Pair<String, Int>? = null
            if (rawText[cursor] == '<' || rawText[cursor] == '[') {
                for (pair in specialTokensDesc) {
                    if (rawText.startsWith(pair.first, cursor)) {
                        matchedSpecial = pair
                        break
                    }
                }
            }
            if (matchedSpecial != null) {
                out.add(matchedSpecial.second)
                cursor += matchedSpecial.first.length
            } else {
                var nextPos = cursor + 1
                while (nextPos < n) {
                    val ch = rawText[nextPos]
                    if ((ch == '<' || ch == '[') && specialTokensDesc.any { rawText.startsWith(it.first, nextPos) }) {
                        break
                    }
                    nextPos++
                }
                encodeNormalSegment(rawText.substring(cursor, nextPos), out)
                cursor = nextPos
            }
        }
        return out.toIntArray()
    }

    private fun encodeNormalSegment(segment: String, out: MutableList<Int>) {
        if (segment.isEmpty()) return
        val normalized = if (replaceSpaceWithMetaspace) {
            segment.replace(' ', METASPACE_CHAR)
        } else {
            segment
        }
        val len = normalized.length
        var start = 0
        for (i in 1 until len) {
            val ch = normalized[i]
            // Split cleanly before a standalone metaspace (spaces never merge backward in Gemma-3 BPE
            // except the single HTML '></' edge case, and consecutive spaces stay grouped together).
            if (ch == METASPACE_CHAR &&
                normalized[i - 1] != METASPACE_CHAR &&
                normalized[i - 1] != '>' &&
                (i + 1 < len && normalized[i + 1] != METASPACE_CHAR)
            ) {
                val chunk = normalized.substring(start, i)
                encodeChunkWithCache(chunk, out)
                start = i
            }
        }
        if (start < len) {
            encodeChunkWithCache(normalized.substring(start, len), out)
        }
    }

    private fun encodeChunkWithCache(chunk: String, out: MutableList<Int>) {
        if (chunk.length <= 48) {
            val cached = synchronized(chunkCacheLock) { chunkCache[chunk] }
            if (cached != null) {
                for (id in cached) out.add(id)
                return
            }
            val ids = runBpeOnChunk(chunk)
            synchronized(chunkCacheLock) { chunkCache[chunk] = ids }
            for (id in ids) out.add(id)
        } else {
            val ids = runBpeOnChunk(chunk)
            for (id in ids) out.add(id)
        }
    }

    private fun runBpeOnChunk(chunk: String): IntArray {
        val len = chunk.length
        val initIds = ArrayList<Int>(len)
        var i = 0
        while (i < len) {
            val cp = chunk.codePointAt(i)
            val charCount = Character.charCount(cp)
            val piece = chunk.substring(i, i + charCount)
            val direct = pieceToId[piece]
            if (direct != null) {
                initIds.add(direct)
            } else if (byteFallback) {
                val bytes = piece.toByteArray(Charsets.UTF_8)
                for (b in bytes) {
                    val mapped = byteFallbackIds[b.toInt() and 0xFF]
                    initIds.add(if (mapped >= 0) mapped else unkId)
                }
            } else {
                initIds.add(unkId)
            }
            i += charCount
        }

        if (initIds.size <= 1) return initIds.toIntArray()

        var curSize = initIds.size
        val ids = IntArray(curSize) { idx -> initIds[idx] }

        while (curSize >= 2) {
            var bestRank = Int.MAX_VALUE
            var bestLeft = -1
            var bestRight = -1
            var bestMerged = -1

            for (pos in 0 until curSize - 1) {
                val a = ids[pos]
                val b = ids[pos + 1]
                val packed = mergeTable.lookupPacked(a, b)
                if (packed != -1L) {
                    val rank = (packed ushr 32).toInt()
                    if (rank < bestRank) {
                        bestRank = rank
                        bestLeft = a
                        bestRight = b
                        bestMerged = packed.toInt()
                    }
                }
            }

            if (bestMerged < 0) break

            var writePos = 0
            var readPos = 0
            while (readPos < curSize) {
                if (readPos + 1 < curSize && ids[readPos] == bestLeft && ids[readPos + 1] == bestRight) {
                    ids[writePos++] = bestMerged
                    readPos += 2
                } else {
                    ids[writePos++] = ids[readPos++]
                }
            }
            curSize = writePos
        }

        return ids.copyOf(curSize)
    }

    fun saveBinaryCache(file: File) {
        runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            DataOutputStream(BufferedOutputStream(FileOutputStream(tmp), 64 * 1024)).use { dos ->
                dos.writeInt(CACHE_MAGIC)
                dos.writeInt(CACHE_VERSION)
                dos.writeInt(bosId)
                dos.writeInt(eosId)
                dos.writeInt(padId)
                dos.writeInt(unkId)
                dos.writeBoolean(prependBos)
                dos.writeBoolean(appendEos)
                dos.writeBoolean(replaceSpaceWithMetaspace)
                dos.writeBoolean(byteFallback)
                dos.writeInt(vocabSize)

                dos.writeInt(specialTokensDesc.size)
                for ((tok, id) in specialTokensDesc) {
                    dos.writeUTF(tok)
                    dos.writeInt(id)
                }

                dos.writeInt(pieceToId.size)
                for ((piece, id) in pieceToId) {
                    dos.writeUTF(piece)
                    dos.writeInt(id)
                }

                dos.writeInt(mergeTable.capacity)
                dos.writeInt(mergeTable.size)
                val keys = mergeTable.keys
                val ranks = mergeTable.ranks
                val merged = mergeTable.mergedIds
                for (i in 0 until mergeTable.capacity) {
                    dos.writeLong(keys[i])
                    dos.writeInt(ranks[i])
                    dos.writeInt(merged[i])
                }
            }
            if (file.exists()) file.delete()
            tmp.renameTo(file)
        }
    }

    companion object {
        private const val METASPACE_CHAR = '\u2581'
        private const val CACHE_MAGIC = 0x48464250 // "HFBP"
        private const val CACHE_VERSION = 1

        fun loadFromBinaryCache(file: File): HuggingFaceBpeTokenizer? {
            if (!file.isFile || file.length() < 64L) return null
            return runCatching {
                DataInputStream(BufferedInputStream(FileInputStream(file), 128 * 1024)).use { dis ->
                    if (dis.readInt() != CACHE_MAGIC || dis.readInt() != CACHE_VERSION) return null
                    val bosId = dis.readInt()
                    val eosId = dis.readInt()
                    val padId = dis.readInt()
                    val unkId = dis.readInt()
                    val prependBos = dis.readBoolean()
                    val appendEos = dis.readBoolean()
                    val replaceSpace = dis.readBoolean()
                    val byteFallback = dis.readBoolean()
                    val vocabSize = dis.readInt()

                    val specialCount = dis.readInt()
                    val specials = ArrayList<Pair<String, Int>>(specialCount)
                    repeat(specialCount) {
                        val tok = dis.readUTF()
                        val id = dis.readInt()
                        specials.add(tok to id)
                    }

                    val pieceCount = dis.readInt()
                    val pieceToId = HashMap<String, Int>((pieceCount / 0.72f).toInt().coerceAtLeast(32))
                    val byteIds = IntArray(256) { -1 }
                    repeat(pieceCount) {
                        val piece = dis.readUTF()
                        val id = dis.readInt()
                        pieceToId[piece] = id
                        parseByteFallbackPiece(piece)?.let { b -> byteIds[b] = id }
                    }

                    val tableCap = dis.readInt()
                    val tableSize = dis.readInt()
                    val keys = LongArray(tableCap)
                    val ranks = IntArray(tableCap)
                    val merged = IntArray(tableCap)
                    for (i in 0 until tableCap) {
                        keys[i] = dis.readLong()
                        ranks[i] = dis.readInt()
                        merged[i] = dis.readInt()
                    }
                    val table = PairMergeTable(64).apply {
                        replaceArrays(tableCap, tableSize, keys, ranks, merged)
                    }

                    HuggingFaceBpeTokenizer(
                        pieceToId = pieceToId,
                        mergeTable = table,
                        byteFallbackIds = byteIds,
                        specialTokensDesc = specials,
                        bosId = bosId,
                        eosId = eosId,
                        padId = padId,
                        unkId = unkId,
                        prependBos = prependBos,
                        appendEos = appendEos,
                        replaceSpaceWithMetaspace = replaceSpace,
                        byteFallback = byteFallback,
                        vocabSize = vocabSize
                    )
                }
            }.getOrNull()
        }

        fun loadFromJsonFile(file: File): HuggingFaceBpeTokenizer {
            BufferedReader(InputStreamReader(FileInputStream(file), Charsets.UTF_8), 64 * 1024).use { reader ->
                return parseJsonStream(reader)
            }
        }

        fun loadFromJsonStream(input: InputStream): HuggingFaceBpeTokenizer {
            BufferedReader(InputStreamReader(input, Charsets.UTF_8), 64 * 1024).use { reader ->
                return parseJsonStream(reader)
            }
        }

        fun loadFromJsonText(jsonText: String): HuggingFaceBpeTokenizer =
            parseJsonStream(StringReader(jsonText))

        private fun parseByteFallbackPiece(piece: String): Int? {
            if (piece.length == 6 && piece.startsWith("<0x") && piece.endsWith('>')) {
                return piece.substring(3, 5).toIntOrNull(16)
            }
            return null
        }

        private class StreamingJsonReader(private val reader: Reader) {
            private val buf = CharArray(32 * 1024)
            private var bufPos = 0
            private var bufLen = 0
            private var pushed: Int = -1
            private val sb = StringBuilder(64)

            private fun readChar(): Int {
                if (pushed >= 0) {
                    val c = pushed
                    pushed = -1
                    return c
                }
                if (bufPos >= bufLen) {
                    bufLen = reader.read(buf)
                    bufPos = 0
                    if (bufLen < 0) return -1
                }
                return buf[bufPos++].code
            }

            fun peekNonWs(): Int {
                while (true) {
                    val c = readChar()
                    if (c < 0) return -1
                    if (!c.toChar().isWhitespace()) {
                        pushed = c
                        return c
                    }
                }
            }

            fun expectChar(expected: Char) {
                val c = peekNonWs()
                check(c == expected.code) { "Expected '$expected', got '${if (c < 0) "EOF" else c.toChar()}'" }
                readChar()
            }

            fun tryConsumeChar(expected: Char): Boolean {
                if (peekNonWs() == expected.code) {
                    readChar()
                    return true
                }
                return false
            }

            fun readString(): String {
                expectChar('"')
                sb.setLength(0)
                while (true) {
                    val c = readChar()
                    check(c >= 0) { "Unterminated JSON string" }
                    if (c == '"'.code) return sb.toString()
                    if (c == '\\'.code) {
                        val esc = readChar()
                        check(esc >= 0) { "Unterminated JSON escape" }
                        when (esc.toChar()) {
                            '"', '\\', '/' -> sb.append(esc.toChar())
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                var hexVal = 0
                                repeat(4) {
                                    val h = readChar()
                                    val d = Character.digit(h, 16)
                                    check(d >= 0) { "Invalid \\u escape" }
                                    hexVal = (hexVal shl 4) or d
                                }
                                sb.append(hexVal.toChar())
                            }
                            else -> sb.append(esc.toChar())
                        }
                    } else {
                        sb.append(c.toChar())
                    }
                }
            }

            fun readInt(): Int {
                val s = readPrimitiveRaw()
                return s.toDouble().toInt()
            }

            fun readBoolean(): Boolean {
                val s = readPrimitiveRaw()
                return s == "true"
            }

            private fun readPrimitiveRaw(): String {
                val c = peekNonWs()
                check(c >= 0) { "Unexpected EOF" }
                sb.setLength(0)
                while (true) {
                    val ch = readChar()
                    if (ch < 0) break
                    val cc = ch.toChar()
                    if (cc.isWhitespace() || cc == ',' || cc == '}' || cc == ']') {
                        pushed = ch
                        break
                    }
                    sb.append(cc)
                }
                return sb.toString()
            }

            fun skipValue() {
                when (val c = peekNonWs()) {
                    '"'.code -> readString()
                    '{'.code -> {
                        readChar()
                        if (tryConsumeChar('}')) return
                        while (true) {
                            readString()
                            expectChar(':')
                            skipValue()
                            if (!tryConsumeChar(',')) break
                        }
                        expectChar('}')
                    }
                    '['.code -> {
                        readChar()
                        if (tryConsumeChar(']')) return
                        while (true) {
                            skipValue()
                            if (!tryConsumeChar(',')) break
                        }
                        expectChar(']')
                    }
                    else -> {
                        check(c >= 0) { "Unexpected EOF" }
                        readPrimitiveRaw()
                    }
                }
            }
        }

        private fun parseJsonStream(reader: Reader): HuggingFaceBpeTokenizer {
            val jr = StreamingJsonReader(reader)
            val pieceToId = HashMap<String, Int>(280_000)
            val byteIds = IntArray(256) { -1 }
            val specialTokens = mutableListOf<Pair<String, Int>>()
            var mergeTable: PairMergeTable? = null
            var deferredMerges: ArrayList<Pair<String, String>>? = null

            var bosToken = "<bos>"
            var eosToken = "<eos>"
            var padToken = "<pad>"
            var unkToken = "<unk>"
            var padIdHint = 0
            var bosIdHint: Int? = null
            var eosIdHint: Int? = null
            var replaceSpace = false
            var byteFallback = true
            var prependBos = false
            var appendEos = false

            jr.expectChar('{')
            if (!jr.tryConsumeChar('}')) {
                while (true) {
                    when (jr.readString()) {
                        "padding" -> {
                            jr.expectChar(':')
                            if (jr.peekNonWs() == '{'.code) {
                                jr.expectChar('{')
                                if (!jr.tryConsumeChar('}')) {
                                    while (true) {
                                        val k = jr.readString()
                                        jr.expectChar(':')
                                        when (k) {
                                            "pad_id" -> padIdHint = jr.readInt()
                                            "pad_token" -> padToken = jr.readString()
                                            else -> jr.skipValue()
                                        }
                                        if (!jr.tryConsumeChar(',')) break
                                    }
                                    jr.expectChar('}')
                                }
                            } else {
                                jr.skipValue()
                            }
                        }
                        "added_tokens" -> {
                            jr.expectChar(':')
                            if (jr.peekNonWs() == '['.code) {
                                jr.expectChar('[')
                                if (!jr.tryConsumeChar(']')) {
                                    while (true) {
                                        jr.expectChar('{')
                                        var id = -1
                                        var content = ""
                                        var special = false
                                        if (!jr.tryConsumeChar('}')) {
                                            while (true) {
                                                val k = jr.readString()
                                                jr.expectChar(':')
                                                when (k) {
                                                    "id" -> id = jr.readInt()
                                                    "content" -> content = jr.readString()
                                                    "special" -> special = jr.readBoolean()
                                                    else -> jr.skipValue()
                                                }
                                                if (!jr.tryConsumeChar(',')) break
                                            }
                                            jr.expectChar('}')
                                        }
                                        if (id >= 0 && content.isNotEmpty()) {
                                            pieceToId.putIfAbsent(content, id)
                                            if (special) {
                                                specialTokens.add(content to id)
                                                when (content) {
                                                    "<bos>", "<s>" -> bosIdHint = id
                                                    "<eos>", "</s>" -> eosIdHint = id
                                                    "<pad>" -> padIdHint = id
                                                }
                                            }
                                        }
                                        if (!jr.tryConsumeChar(',')) break
                                    }
                                    jr.expectChar(']')
                                }
                            } else {
                                jr.skipValue()
                            }
                        }
                        "normalizer" -> {
                            jr.expectChar(':')
                            if (jr.peekNonWs() == '{'.code) {
                                jr.expectChar('{')
                                var nType = ""
                                var patternStr = ""
                                var content = ""
                                if (!jr.tryConsumeChar('}')) {
                                    while (true) {
                                        val k = jr.readString()
                                        jr.expectChar(':')
                                        when (k) {
                                            "type" -> nType = jr.readString()
                                            "content" -> content = jr.readString()
                                            "pattern" -> {
                                                if (jr.peekNonWs() == '{'.code) {
                                                    jr.expectChar('{')
                                                    if (!jr.tryConsumeChar('}')) {
                                                        while (true) {
                                                            val pk = jr.readString()
                                                            jr.expectChar(':')
                                                            if (pk == "String") patternStr = jr.readString() else jr.skipValue()
                                                            if (!jr.tryConsumeChar(',')) break
                                                        }
                                                        jr.expectChar('}')
                                                    }
                                                } else {
                                                    jr.skipValue()
                                                }
                                            }
                                            else -> jr.skipValue()
                                        }
                                        if (!jr.tryConsumeChar(',')) break
                                    }
                                    jr.expectChar('}')
                                }
                                if (nType == "Replace" && patternStr == " " && content == "\u2581") {
                                    replaceSpace = true
                                }
                            } else {
                                jr.skipValue()
                            }
                        }
                        "post_processor" -> {
                            jr.expectChar(':')
                            if (jr.peekNonWs() == '{'.code) {
                                jr.expectChar('{')
                                if (!jr.tryConsumeChar('}')) {
                                    while (true) {
                                        val k = jr.readString()
                                        jr.expectChar(':')
                                        if (k == "single" && jr.peekNonWs() == '['.code) {
                                            val seqOrder = mutableListOf<String>()
                                            jr.expectChar('[')
                                            if (!jr.tryConsumeChar(']')) {
                                                while (true) {
                                                    jr.expectChar('{')
                                                    if (!jr.tryConsumeChar('}')) {
                                                        while (true) {
                                                            val itemK = jr.readString()
                                                            jr.expectChar(':')
                                                            if (itemK == "SpecialToken" && jr.peekNonWs() == '{'.code) {
                                                                jr.expectChar('{')
                                                                var specId = ""
                                                                if (!jr.tryConsumeChar('}')) {
                                                                    while (true) {
                                                                        val sk = jr.readString()
                                                                        jr.expectChar(':')
                                                                        if (sk == "id") specId = jr.readString() else jr.skipValue()
                                                                        if (!jr.tryConsumeChar(',')) break
                                                                    }
                                                                    jr.expectChar('}')
                                                                }
                                                                seqOrder.add("SPEC:$specId")
                                                            } else if (itemK == "Sequence") {
                                                                jr.skipValue()
                                                                seqOrder.add("SEQ")
                                                            } else {
                                                                jr.skipValue()
                                                            }
                                                            if (!jr.tryConsumeChar(',')) break
                                                        }
                                                        jr.expectChar('}')
                                                    }
                                                    if (!jr.tryConsumeChar(',')) break
                                                }
                                                jr.expectChar(']')
                                            }
                                            val seqIdx = seqOrder.indexOf("SEQ")
                                            if (seqIdx > 0 && seqOrder[0].startsWith("SPEC:")) {
                                                prependBos = true
                                                bosToken = seqOrder[0].removePrefix("SPEC:")
                                            }
                                            if (seqIdx >= 0 && seqIdx + 1 < seqOrder.size && seqOrder.last().startsWith("SPEC:")) {
                                                appendEos = true
                                                eosToken = seqOrder.last().removePrefix("SPEC:")
                                            }
                                        } else {
                                            jr.skipValue()
                                        }
                                        if (!jr.tryConsumeChar(',')) break
                                    }
                                    jr.expectChar('}')
                                }
                            } else {
                                jr.skipValue()
                            }
                        }
                        "model" -> {
                            jr.expectChar(':')
                            jr.expectChar('{')
                            if (!jr.tryConsumeChar('}')) {
                                while (true) {
                                    when (jr.readString()) {
                                        "unk_token" -> {
                                            jr.expectChar(':')
                                            if (jr.peekNonWs() == '"'.code) unkToken = jr.readString() else jr.skipValue()
                                        }
                                        "byte_fallback" -> {
                                            jr.expectChar(':')
                                            byteFallback = jr.readBoolean()
                                        }
                                        "vocab" -> {
                                            jr.expectChar(':')
                                            jr.expectChar('{')
                                            if (!jr.tryConsumeChar('}')) {
                                                while (true) {
                                                    val piece = jr.readString()
                                                    jr.expectChar(':')
                                                    val id = jr.readInt()
                                                    pieceToId[piece] = id
                                                    parseByteFallbackPiece(piece)?.let { b -> byteIds[b] = id }
                                                    if (!jr.tryConsumeChar(',')) break
                                                }
                                                jr.expectChar('}')
                                            }
                                        }
                                        "merges" -> {
                                            jr.expectChar(':')
                                            jr.expectChar('[')
                                            val vocabReady = pieceToId.size > 10
                                            val initCap = if (pieceToId.size > 100_000) 1_048_576 else 16_384
                                            val table = PairMergeTable(initCap)
                                            var rank = 0
                                            if (!jr.tryConsumeChar(']')) {
                                                while (true) {
                                                    val left: String
                                                    val right: String
                                                    if (jr.peekNonWs() == '['.code) {
                                                        jr.expectChar('[')
                                                        left = jr.readString()
                                                        jr.expectChar(',')
                                                        right = jr.readString()
                                                        jr.expectChar(']')
                                                    } else {
                                                        val raw = jr.readString()
                                                        val sp = raw.indexOf(' ')
                                                        if (sp > 0) {
                                                            left = raw.substring(0, sp)
                                                            right = raw.substring(sp + 1)
                                                        } else {
                                                            left = ""
                                                            right = ""
                                                        }
                                                    }
                                                    if (left.isNotEmpty() && right.isNotEmpty()) {
                                                        if (vocabReady) {
                                                            val idA = pieceToId[left]
                                                            val idB = pieceToId[right]
                                                            val idM = pieceToId[left + right]
                                                            if (idA != null && idB != null && idM != null) {
                                                                table.put(idA, idB, rank, idM)
                                                            }
                                                        } else {
                                                            if (deferredMerges == null) deferredMerges = ArrayList()
                                                            deferredMerges.add(left to right)
                                                        }
                                                    }
                                                    rank++
                                                    if (!jr.tryConsumeChar(',')) break
                                                }
                                                jr.expectChar(']')
                                            }
                                            mergeTable = table
                                        }
                                        else -> {
                                            jr.expectChar(':')
                                            jr.skipValue()
                                        }
                                    }
                                    if (!jr.tryConsumeChar(',')) break
                                }
                                jr.expectChar('}')
                            }
                        }
                        else -> {
                            jr.expectChar(':')
                            jr.skipValue()
                        }
                    }
                    if (!jr.tryConsumeChar(',')) break
                }
                jr.expectChar('}')
            }

            val finalTable = mergeTable ?: PairMergeTable(64)
            deferredMerges?.let { list ->
                list.forEachIndexed { idx, (left, right) ->
                    val idA = pieceToId[left]
                    val idB = pieceToId[right]
                    val idM = pieceToId[left + right]
                    if (idA != null && idB != null && idM != null) {
                        finalTable.put(idA, idB, idx, idM)
                    }
                }
            }

            val bosId = bosIdHint ?: pieceToId[bosToken] ?: 2
            val eosId = eosIdHint ?: pieceToId[eosToken] ?: 1
            val padId = pieceToId[padToken] ?: padIdHint
            val unkId = pieceToId[unkToken] ?: 3

            val sortedSpecials = specialTokens
                .distinctBy { it.first }
                .sortedByDescending { it.first.length }

            return HuggingFaceBpeTokenizer(
                pieceToId = pieceToId,
                mergeTable = finalTable,
                byteFallbackIds = byteIds,
                specialTokensDesc = sortedSpecials,
                bosId = bosId,
                eosId = eosId,
                padId = padId,
                unkId = unkId,
                prependBos = prependBos,
                appendEos = appendEos,
                replaceSpaceWithMetaspace = replaceSpace,
                byteFallback = byteFallback,
                vocabSize = pieceToId.size
            )
        }
    }
}

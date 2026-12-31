package com.example.domain

import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.PriorityQueue

/**
 * Tokenizer SentencePiece puro em Kotlin (lê `sentencepiece.model` em formato Protobuf `ModelProto`).
 * Suporta BPE (padrão do Gemma / EmbeddingGemma-300M) e Unigram (fallback via Viterbi),
 * incluindo `byte_fallback` (`<0xXX>`), `add_dummy_prefix` e `escape_whitespaces` (`▁`).
 *
 * Sem dependências nativas extras: funciona em ARM64, ARMv7, x86_64 e testes JVM.
 */
internal class SentencePieceTokenizer private constructor(
    private val pieces: Array<String>,
    private val scores: FloatArray,
    private val pieceTypes: ByteArray,
    private val pieceToId: Map<String, Int>,
    private val byteTokenIds: IntArray,
    private val isBpe: Boolean,
    private val byteFallback: Boolean,
    private val addDummyPrefix: Boolean,
    private val removeExtraWhitespaces: Boolean,
    private val escapeWhitespaces: Boolean,
    val unkId: Int,
    val bosId: Int,
    val eosId: Int,
    val padId: Int
) {
    data class TokenSequence(
        val inputIds: LongArray,
        val attentionMask: LongArray,
        val activeTokenCount: Int
    )

    fun encode(
        text: String,
        maxLength: Int = DEFAULT_MAX_LENGTH,
        addBos: Boolean = bosId >= 0,
        addEos: Boolean = eosId >= 0
    ): TokenSequence {
        val ids = LongArray(maxLength)
        val mask = LongArray(maxLength)
        val effectivePad = if (padId >= 0) padId else 0
        if (effectivePad != 0) ids.fill(effectivePad.toLong())

        var pos = 0
        if (addBos && bosId >= 0 && pos < maxLength) {
            ids[pos] = bosId.toLong()
            mask[pos] = 1L
            pos++
        }

        val reservedTail = if (addEos && eosId >= 0) 1 else 0
        val maxContent = (maxLength - pos - reservedTail).coerceAtLeast(0)

        if (maxContent > 0 && text.isNotEmpty()) {
            val normalized = normalizeInput(text)
            if (normalized.isNotEmpty()) {
                val encodedIds = if (isBpe) {
                    encodeBpe(normalized, maxContent)
                } else {
                    encodeUnigram(normalized, maxContent)
                }
                for (id in encodedIds) {
                    if (pos >= maxLength - reservedTail) break
                    ids[pos] = id.toLong()
                    mask[pos] = 1L
                    pos++
                }
            }
        }

        if (addEos && eosId >= 0 && pos < maxLength) {
            ids[pos] = eosId.toLong()
            mask[pos] = 1L
            pos++
        }

        return TokenSequence(
            inputIds = ids,
            attentionMask = mask,
            activeTokenCount = pos.coerceAtLeast(1)
        )
    }

    private fun normalizeInput(raw: String): String {
        val collapsed = if (removeExtraWhitespaces) {
            val sb = StringBuilder(raw.length)
            var inSpace = false
            for (ch in raw) {
                if (ch.isWhitespace()) {
                    if (sb.isNotEmpty() && !inSpace) {
                        sb.append(' ')
                        inSpace = true
                    }
                } else {
                    sb.append(ch)
                    inSpace = false
                }
            }
            if (sb.isNotEmpty() && sb[sb.length - 1] == ' ') sb.setLength(sb.length - 1)
            sb.toString()
        } else {
            raw
        }
        if (collapsed.isEmpty()) return ""
        val withPrefix = if (addDummyPrefix && !collapsed.startsWith(' ')) " $collapsed" else collapsed
        return if (escapeWhitespaces) withPrefix.replace(' ', META_SPACE) else withPrefix
    }

    /**
     * BPE merge exato por pontuação decrescente (SentencePiece `bpe::Model::Encode`).
     * Segmenta o texto em símbolos iniciais (code points ou fallback de byte), depois funde
     * iterativamente o par adjacente presente no vocabulário com maior score.
     */
    private fun encodeBpe(text: String, maxTokens: Int): IntArray {
        val n = text.length
        if (n == 0) return IntArray(0)

        // Split into initial UTF-16 code points (handles surrogates cleanly)
        val symbols = ArrayList<String>(n)
        var i = 0
        while (i < n) {
            val cp = text.codePointAt(i)
            val charCount = Character.charCount(cp)
            symbols.add(text.substring(i, i + charCount))
            i += charCount
        }
        if (symbols.isEmpty()) return IntArray(0)

        // Linked-list arrays for O(L log L) merges
        val count = symbols.size
        val texts = Array(count) { symbols[it] }
        val prev = IntArray(count) { it - 1 }
        val next = IntArray(count) { if (it + 1 < count) it + 1 else -1 }
        val alive = BooleanArray(count) { true }

        class MergeCandidate(
            val left: Int,
            val right: Int,
            val score: Float,
            val expectedLen: Int,
            val mergedPiece: String,
            val mergedId: Int
        ) : Comparable<MergeCandidate> {
            override fun compareTo(other: MergeCandidate): Int {
                val cmp = other.score.compareTo(this.score) // max-heap
                if (cmp != 0) return cmp
                return this.left.compareTo(other.left)
            }
        }

        val pq = PriorityQueue<MergeCandidate>(count.coerceAtLeast(4))

        fun tryEnqueue(l: Int, r: Int) {
            if (l < 0 || r < 0 || !alive[l] || !alive[r]) return
            val merged = texts[l] + texts[r]
            val id = pieceToId[merged] ?: return
            val type = pieceTypes[id].toInt()
            if (type == TYPE_CONTROL || type == TYPE_UNUSED || type == TYPE_UNKNOWN) return
            pq.add(
                MergeCandidate(
                    left = l,
                    right = r,
                    score = scores[id],
                    expectedLen = merged.length,
                    mergedPiece = merged,
                    mergedId = id
                )
            )
        }

        for (idx in 0 until count - 1) {
            tryEnqueue(idx, idx + 1)
        }

        while (pq.isNotEmpty()) {
            val best = pq.poll() ?: break
            val l = best.left
            val r = best.right
            if (!alive[l] || !alive[r] || next[l] != r) continue
            if (texts[l].length + texts[r].length != best.expectedLen) continue

            texts[l] = best.mergedPiece
            alive[r] = false
            val newRight = next[r]
            next[l] = newRight
            if (newRight >= 0) prev[newRight] = l

            val p = prev[l]
            if (p >= 0) tryEnqueue(p, l)
            if (newRight >= 0) tryEnqueue(l, newRight)
        }

        val out = IntArray(maxTokens)
        var outLen = 0
        var cur = 0
        while (cur >= 0 && outLen < maxTokens) {
            if (alive[cur]) {
                val sym = texts[cur]
                val id = pieceToId[sym]
                if (id != null && pieceTypes[id].toInt() != TYPE_UNUSED) {
                    out[outLen++] = id
                } else if (byteFallback) {
                    val bytes = sym.toByteArray(Charsets.UTF_8)
                    for (b in bytes) {
                        if (outLen >= maxTokens) break
                        val byteId = byteTokenIds[b.toInt() and 0xFF]
                        out[outLen++] = if (byteId >= 0) byteId else unkId
                    }
                } else {
                    out[outLen++] = unkId
                }
            }
            cur = next[cur]
        }
        return if (outLen == out.size) out else out.copyOf(outLen)
    }

    /**
     * Fallback Unigram Viterbi caso um arquivo `sentencepiece.model` Unigram seja importado.
     */
    private fun encodeUnigram(text: String, maxTokens: Int): IntArray {
        val len = text.length
        val bestScore = FloatArray(len + 1) { Float.NEGATIVE_INFINITY }
        val bestPrev = IntArray(len + 1) { -1 }
        val bestId = IntArray(len + 1) { unkId }
        bestScore[0] = 0f

        val maxPieceLen = 32
        for (i in 0 until len) {
            if (bestScore[i] == Float.NEGATIVE_INFINITY) continue
            val limit = minOf(len, i + maxPieceLen)
            var matched = false
            for (j in (i + 1)..limit) {
                val sub = text.substring(i, j)
                val id = pieceToId[sub] ?: continue
                val type = pieceTypes[id].toInt()
                if (type == TYPE_CONTROL || type == TYPE_UNUSED) continue
                val cand = bestScore[i] + scores[id]
                if (cand > bestScore[j]) {
                    bestScore[j] = cand
                    bestPrev[j] = i
                    bestId[j] = id
                    matched = true
                }
            }
            if (!matched) {
                val step = Character.charCount(text.codePointAt(i))
                val j = (i + step).coerceAtMost(len)
                val cand = bestScore[i] - 10f
                if (cand > bestScore[j]) {
                    bestScore[j] = cand
                    bestPrev[j] = i
                    bestId[j] = unkId
                }
            }
        }

        val rev = ArrayList<Int>(minOf(len, maxTokens))
        var cur = len
        while (cur > 0 && bestPrev[cur] >= 0) {
            val prevPos = bestPrev[cur]
            val id = bestId[cur]
            if (id == unkId && byteFallback) {
                val bytes = text.substring(prevPos, cur).toByteArray(Charsets.UTF_8)
                for (bIdx in bytes.lastIndex downTo 0) {
                    val bId = byteTokenIds[bytes[bIdx].toInt() and 0xFF]
                    rev.add(if (bId >= 0) bId else unkId)
                }
            } else {
                rev.add(id)
            }
            cur = prevPos
        }

        val count = minOf(rev.size, maxTokens)
        return IntArray(count) { rev[rev.lastIndex - it] }
    }

    val vocabSize: Int get() = pieces.size

    companion object {
        const val DEFAULT_MAX_LENGTH = 256
        private const val META_SPACE = '\u2581'

        private const val MODEL_UNIGRAM = 1
        private const val MODEL_BPE = 2

        private const val TYPE_NORMAL = 1
        private const val TYPE_UNKNOWN = 2
        private const val TYPE_CONTROL = 3
        private const val TYPE_UNUSED = 5
        private const val TYPE_BYTE = 6

        fun loadFromFile(file: File): SentencePieceTokenizer {
            val bytes = FileInputStream(file).use { it.readBytes() }
            return loadFromBytes(bytes)
        }

        fun loadFromBytes(bytes: ByteArray): SentencePieceTokenizer {
            val pieceList = ArrayList<String>(262_144)
            var scoreList = FloatArray(262_144)
            var typeList = ByteArray(262_144)
            var pieceCount = 0

            var modelType = MODEL_BPE
            var byteFallback = true
            var unkId = 3
            var bosId = 2
            var eosId = 1
            var padId = 0

            var addDummyPrefix = true
            var removeExtraWhitespaces = true
            var escapeWhitespaces = true

            val reader = ProtoReader(bytes, 0, bytes.size)
            while (!reader.isEof) {
                val tag = reader.readVarint().toInt()
                val fieldNumber = tag ushr 3
                val wireType = tag and 0x07
                when {
                    fieldNumber == 1 && wireType == 2 -> {
                        val subEnd = reader.enterLengthDelimited()
                        var piece = ""
                        var score = 0f
                        var type = TYPE_NORMAL
                        while (reader.pos < subEnd) {
                            val pt = reader.readVarint().toInt()
                            val pf = pt ushr 3
                            val pw = pt and 0x07
                            when {
                                pf == 1 && pw == 2 -> piece = reader.readString()
                                pf == 2 && pw == 5 -> score = reader.readFloat32()
                                pf == 3 && pw == 0 -> type = reader.readVarint().toInt()
                                else -> reader.skipField(pw)
                            }
                        }
                        if (pieceCount >= scoreList.size) {
                            val newCap = scoreList.size * 2
                            scoreList = scoreList.copyOf(newCap)
                            typeList = typeList.copyOf(newCap)
                        }
                        pieceList.add(piece)
                        scoreList[pieceCount] = score
                        typeList[pieceCount] = type.toByte()
                        pieceCount++
                    }

                    fieldNumber == 2 && wireType == 2 -> {
                        val subEnd = reader.enterLengthDelimited()
                        while (reader.pos < subEnd) {
                            val tt = reader.readVarint().toInt()
                            val tf = tt ushr 3
                            val tw = tt and 0x07
                            when {
                                tf == 3 && tw == 0 -> modelType = reader.readVarint().toInt()
                                tf == 35 && tw == 0 -> byteFallback = reader.readVarint() != 0L
                                tf == 40 && tw == 0 -> unkId = reader.readVarint().toInt()
                                tf == 41 && tw == 0 -> bosId = reader.readVarint().toInt()
                                tf == 42 && tw == 0 -> eosId = reader.readVarint().toInt()
                                tf == 43 && tw == 0 -> padId = reader.readVarint().toInt()
                                else -> reader.skipField(tw)
                            }
                        }
                    }

                    fieldNumber == 3 && wireType == 2 -> {
                        val subEnd = reader.enterLengthDelimited()
                        while (reader.pos < subEnd) {
                            val nt = reader.readVarint().toInt()
                            val nf = nt ushr 3
                            val nw = nt and 0x07
                            when {
                                nf == 3 && nw == 0 -> addDummyPrefix = reader.readVarint() != 0L
                                nf == 4 && nw == 0 -> removeExtraWhitespaces = reader.readVarint() != 0L
                                nf == 5 && nw == 0 -> escapeWhitespaces = reader.readVarint() != 0L
                                else -> reader.skipField(nw)
                            }
                        }
                    }

                    else -> reader.skipField(wireType)
                }
            }

            check(pieceCount > 0) { "Arquivo sentencepiece.model vazio ou inválido." }

            val pieces = pieceList.toTypedArray()
            val finalScores = scoreList.copyOf(pieceCount)
            val finalTypes = typeList.copyOf(pieceCount)
            val map = HashMap<String, Int>(pieceCount * 4 / 3 + 16)
            val byteIds = IntArray(256) { -1 }

            for (idx in 0 until pieceCount) {
                val p = pieces[idx]
                map.putIfAbsent(p, idx)
                if (finalTypes[idx].toInt() == TYPE_BYTE && p.length == 6 && p.startsWith("<0x") && p.endsWith(">")) {
                    val bVal = p.substring(3, 5).toIntOrNull(16)
                    if (bVal != null && bVal in 0..255) {
                        byteIds[bVal] = idx
                    }
                }
            }

            // Sanity-resolve special tokens by name if TrainerSpec left them out
            if (unkId !in 0 until pieceCount) unkId = map["<unk>"] ?: 0
            if (bosId >= pieceCount) bosId = map["<bos>"] ?: map["<s>"] ?: -1
            if (eosId >= pieceCount) eosId = map["<eos>"] ?: map["</s>"] ?: -1
            if (padId >= pieceCount) padId = map["<pad>"] ?: 0

            return SentencePieceTokenizer(
                pieces = pieces,
                scores = finalScores,
                pieceTypes = finalTypes,
                pieceToId = map,
                byteTokenIds = byteIds,
                isBpe = (modelType == MODEL_BPE || modelType != MODEL_UNIGRAM),
                byteFallback = byteFallback,
                addDummyPrefix = addDummyPrefix,
                removeExtraWhitespaces = removeExtraWhitespaces,
                escapeWhitespaces = escapeWhitespaces,
                unkId = unkId,
                bosId = bosId,
                eosId = eosId,
                padId = padId
            )
        }

        private class ProtoReader(
            private val data: ByteArray,
            var pos: Int,
            private val end: Int
        ) {
            val isEof: Boolean get() = pos >= end

            fun readVarint(): Long {
                var result = 0L
                var shift = 0
                while (pos < end) {
                    val b = data[pos++].toInt() and 0xFF
                    result = result or ((b and 0x7F).toLong() shl shift)
                    if ((b and 0x80) == 0) return result
                    shift += 7
                    if (shift >= 64) error("Varint overflow em sentencepiece.model")
                }
                error("EOF inesperado lendo varint em sentencepiece.model")
            }

            fun enterLengthDelimited(): Int {
                val len = readVarint().toInt()
                check(len >= 0 && pos + len <= end) { "Campo length-delimited inválido em sentencepiece.model" }
                return pos + len
            }

            fun readString(): String {
                val len = readVarint().toInt()
                check(len >= 0 && pos + len <= end) { "String inválida em sentencepiece.model" }
                val s = String(data, pos, len, Charsets.UTF_8)
                pos += len
                return s
            }

            fun readFloat32(): Float {
                check(pos + 4 <= end) { "Float32 truncado em sentencepiece.model" }
                val f = ByteBuffer.wrap(data, pos, 4).order(ByteOrder.LITTLE_ENDIAN).float
                pos += 4
                return f
            }

            fun skipField(wireType: Int) {
                when (wireType) {
                    0 -> readVarint()
                    1 -> pos += 8
                    2 -> {
                        val len = readVarint().toInt()
                        pos += len
                    }
                    5 -> pos += 4
                    else -> error("Wire type protobuf não suportado: $wireType")
                }
                check(pos <= end) { "EOF inesperado pulando campo em sentencepiece.model" }
            }
        }
    }
}

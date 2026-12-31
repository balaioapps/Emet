package com.example.domain

import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader

/**
 * Tokenizador SentencePiece Unigram (XLM-RoBERTa / intfloat/multilingual-e5-small) em Kotlin puro,
 * compatível com o arquivo `vocab.tsv` (`<piece>\t<score>`, onde o índice da linha é o token ID).
 * Zero dependências nativas adicionais.
 */
class XlmrUnigramTokenizer internal constructor(
    private val pieceToEntry: Map<String, VocabEntry>,
    private val maxPieceLen: Int,
    val bosId: Int,
    val padId: Int,
    val eosId: Int,
    val unkId: Int,
    val vocabSize: Int
) {
    internal data class VocabEntry(val id: Int, val score: Float)

    data class EncodedSequence(
        val inputIds: LongArray,
        val attentionMask: LongArray,
        val activeTokenCount: Int
    )

    fun encode(text: String, maxLength: Int = DEFAULT_MAX_LENGTH): EncodedSequence {
        require(maxLength >= 3) { "maxLength must be >= 3" }
        val inputIds = LongArray(maxLength) { padId.toLong() }
        val attentionMask = LongArray(maxLength)

        val contentIds = encodeToPieceIds(text)
        val usableCount = contentIds.size.coerceAtMost(maxLength - 2)

        inputIds[0] = bosId.toLong()
        attentionMask[0] = 1L
        for (i in 0 until usableCount) {
            inputIds[i + 1] = contentIds[i].toLong()
            attentionMask[i + 1] = 1L
        }
        inputIds[usableCount + 1] = eosId.toLong()
        attentionMask[usableCount + 1] = 1L

        return EncodedSequence(
            inputIds = inputIds,
            attentionMask = attentionMask,
            activeTokenCount = usableCount + 2
        )
    }

    internal fun encodeToPieceIds(rawText: String): IntArray {
        val normalized = normalizeForSentencePiece(rawText)
        if (normalized.isEmpty()) return IntArray(0)

        // Segment by whitespace runs into Metaspace chunks to keep Viterbi DP fast and exact
        val tokens = ArrayList<Int>(normalized.length / 3 + 4)
        var i = 0
        val n = normalized.length
        while (i < n) {
            var end = i
            while (end < n && normalized[end] != ' ') end++
            if (end > i) {
                val word = METASPACE + normalized.substring(i, end)
                encodeChunkViterbi(word, tokens)
            }
            i = end + 1
        }
        return tokens.toIntArray()
    }

    private fun encodeChunkViterbi(chunk: String, out: MutableList<Int>) {
        val len = chunk.length
        if (len == 0) return

        val bestScore = FloatArray(len + 1) { Float.NEGATIVE_INFINITY }
        val bestPrev = IntArray(len + 1) { -1 }
        val bestId = IntArray(len + 1) { unkId }
        bestScore[0] = 0f

        for (start in 0 until len) {
            val base = bestScore[start]
            if (base == Float.NEGATIVE_INFINITY) continue

            val maxEnd = (start + maxPieceLen).coerceAtMost(len)
            var matchedAny = false
            for (end in (start + 1)..maxEnd) {
                val entry = pieceToEntry[chunk.substring(start, end)]
                if (entry != null) {
                    matchedAny = true
                    val candidate = base + entry.score
                    if (candidate > bestScore[end]) {
                        bestScore[end] = candidate
                        bestPrev[end] = start
                        bestId[end] = entry.id
                    }
                }
            }

            // Always allow single-char fallback as <unk> when no 1-char piece matches
            if (!matchedAny) {
                val step = if (Character.isHighSurrogate(chunk[start]) && start + 1 < len) 2 else 1
                val next = start + step
                val candidate = base + UNK_PENALTY
                if (candidate > bestScore[next]) {
                    bestScore[next] = candidate
                    bestPrev[next] = start
                    bestId[next] = unkId
                }
            }
        }

        // Backtrack tokens and merge consecutive <unk> tokens like SentencePiece does
        val reversed = ArrayList<Int>(len)
        var cursor = len
        while (cursor > 0) {
            val prev = bestPrev[cursor]
            if (prev < 0) {
                reversed.add(unkId)
                cursor--
            } else {
                reversed.add(bestId[cursor])
                cursor = prev
            }
        }
        var lastWasUnk = false
        for (idx in reversed.lastIndex downTo 0) {
            val id = reversed[idx]
            if (id == unkId && lastWasUnk) continue
            out.add(id)
            lastWasUnk = (id == unkId)
        }
    }

    companion object {
        const val DEFAULT_MAX_LENGTH = 512
        const val METASPACE = "\u2581"
        private const val UNK_PENALTY = -100f

        internal fun normalizeForSentencePiece(raw: String): String {
            if (raw.isBlank()) return ""
            val sb = StringBuilder(raw.length)
            var prevWasSpace = true
            for (ch in raw) {
                val isWs = ch.isWhitespace() || ch == '\u00A0' || ch == '\u200B'
                if (isWs) {
                    if (!prevWasSpace) {
                        sb.append(' ')
                        prevWasSpace = true
                    }
                } else {
                    sb.append(ch)
                    prevWasSpace = false
                }
            }
            return sb.toString().trim()
        }

        fun loadFromTsvFile(file: File): XlmrUnigramTokenizer {
            BufferedReader(InputStreamReader(FileInputStream(file), Charsets.UTF_8), 64 * 1024).use { reader ->
                return loadFromLines(reader.lineSequence())
            }
        }

        fun loadFromTsvText(tsvText: String): XlmrUnigramTokenizer =
            loadFromLines(tsvText.lineSequence())

        internal fun loadFromLines(lines: Sequence<String>): XlmrUnigramTokenizer {
            val map = HashMap<String, VocabEntry>(260_000)
            var maxLen = 1
            var tokenId = 0
            var firstLineChecked = false

            for (rawLine in lines) {
                if (rawLine.isEmpty()) continue
                if (!firstLineChecked) {
                    firstLineChecked = true
                    val lower = rawLine.lowercase()
                    if (lower == "piece\tscore" || lower == "token\tscore") {
                        continue
                    }
                }
                val tabIdx = rawLine.lastIndexOf('\t')
                val piece: String
                val score: Float
                if (tabIdx >= 0) {
                    piece = rawLine.substring(0, tabIdx)
                    score = rawLine.substring(tabIdx + 1).trim().toFloatOrNull() ?: 0f
                } else {
                    piece = rawLine
                    score = 0f
                }

                // Keep first occurrence ID if duplicated
                if (piece.isNotEmpty() && !map.containsKey(piece)) {
                    map[piece] = VocabEntry(id = tokenId, score = score)
                    if (piece.length > maxLen && !piece.startsWith('<')) {
                        maxLen = piece.length.coerceAtMost(24)
                    }
                }
                tokenId++
            }

            check(map.isNotEmpty()) { "Vocab TSV vazio ou inválido." }

            val bosId = map["<s>"]?.id ?: 0
            val padId = map["<pad>"]?.id ?: 1
            val eosId = map["</s>"]?.id ?: 2
            val unkId = map["<unk>"]?.id ?: 3

            return XlmrUnigramTokenizer(
                pieceToEntry = map,
                maxPieceLen = maxLen,
                bosId = bosId,
                padId = padId,
                eosId = eosId,
                unkId = unkId,
                vocabSize = tokenId
            )
        }
    }
}

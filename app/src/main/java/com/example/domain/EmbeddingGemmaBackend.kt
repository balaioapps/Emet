package com.example.domain

import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

/**
 * Runtime LiteRT para `litert-community/embeddinggemma-300m` (768-dim, mixed-precision INT4/INT8).
 * Formata automaticamente os prompts assimétricos oficiais do EmbeddingGemma e inspeciona
 * dinamicamente tensores de entrada/saída (1 entrada `input_ids` ou 2 com `attention_mask`).
 */
internal class EmbeddingGemmaBackend private constructor(
    private val interpreter: Interpreter,
    private val tokenizer: SentencePieceTokenizer,
    private val inputIdsIndex: Int,
    private val attentionMaskIndex: Int,
    private val inputIdsType: DataType,
    private val attentionMaskType: DataType?,
    private val maxSeqLength: Int,
    val embeddingDim: Int,
    private val outputIsSequence3D: Boolean,
    private val outputSeqLength: Int
) {
    private val lock = Any()
    private val inputIdsBuffer: ByteBuffer = allocateTokenBuffer(maxSeqLength, inputIdsType)
    private val attentionMaskBuffer: ByteBuffer? = attentionMaskType?.let { allocateTokenBuffer(maxSeqLength, it) }
    private val outputFloatCount: Int = if (outputIsSequence3D) outputSeqLength * embeddingDim else embeddingDim
    private val outputBuffer: ByteBuffer = ByteBuffer.allocateDirect(outputFloatCount * 4).order(ByteOrder.nativeOrder())

    fun encodeQuery(text: String): FloatArray = encodeFormatted(formatQueryPrompt(text))

    fun encodePassage(text: String, title: String? = null): FloatArray = encodeFormatted(formatPassagePrompt(text, title))

    private fun encodeFormatted(prompted: String): FloatArray {
        val seq = tokenizer.encode(prompted, maxLength = maxSeqLength)
        val out = FloatArray(embeddingDim)

        synchronized(lock) {
            fillTokenBuffer(inputIdsBuffer, seq.inputIds, inputIdsType)
            if (attentionMaskBuffer != null && attentionMaskType != null) {
                fillTokenBuffer(attentionMaskBuffer, seq.attentionMask, attentionMaskType)
            }
            outputBuffer.rewind()

            val inputs = arrayOfNulls<Any>(interpreter.inputTensorCount)
            inputs[inputIdsIndex] = inputIdsBuffer
            if (attentionMaskIndex >= 0 && attentionMaskBuffer != null) {
                inputs[attentionMaskIndex] = attentionMaskBuffer
            }
            val outputs = mapOf<Int, Any>(0 to outputBuffer)

            interpreter.runForMultipleInputsOutputs(inputs, outputs)
            outputBuffer.rewind()

            if (outputIsSequence3D) {
                val activeLen = seq.activeTokenCount.coerceAtMost(outputSeqLength).coerceAtLeast(1)
                for (t in 0 until outputSeqLength) {
                    if (t < activeLen) {
                        for (d in 0 until embeddingDim) {
                            out[d] += outputBuffer.float
                        }
                    } else {
                        outputBuffer.position(outputBuffer.position() + embeddingDim * 4)
                    }
                }
                val inv = 1f / activeLen.toFloat()
                for (d in 0 until embeddingDim) out[d] *= inv
            } else {
                for (d in 0 until embeddingDim) {
                    out[d] = outputBuffer.float
                }
            }
        }

        PtBrSubwordVectorizer.l2NormalizeInPlace(out)
        return out
    }

    fun close() {
        synchronized(lock) {
            runCatching { interpreter.close() }
        }
    }

    companion object {
        const val CACHE_MAGIC = 0x4547334D // "EG3M"
        const val QUERY_PROMPT_PREFIX = "task: search result | query: "
        const val DEFAULT_PASSAGE_PREFIX = "title: none | text: "

        fun formatQueryPrompt(text: String): String = "$QUERY_PROMPT_PREFIX${text.trim()}"

        fun formatPassagePrompt(text: String, title: String? = null): String {
            val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() } ?: "none"
            return "title: $cleanTitle | text: ${text.trim()}"
        }

        fun open(files: GemmaModelFiles): EmbeddingGemmaBackend? {
            return runCatching {
                val tokenizer = SentencePieceTokenizer.loadFromFile(files.tokenizerFile)
                val mappedModel = FileInputStream(files.modelFile).use { fis ->
                    fis.channel.map(FileChannel.MapMode.READ_ONLY, 0L, files.modelFile.length())
                }
                val opts = Interpreter.Options().apply {
                    val cores = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
                    setNumThreads(cores)
                    setUseXNNPACK(true)
                }
                val interpreter = Interpreter(mappedModel, opts)
                interpreter.allocateTensors()

                val inputCount = interpreter.inputTensorCount
                check(inputCount >= 1) { "Modelo EmbeddingGemma precisa de ao menos 1 tensor de entrada." }

                var idsIdx = -1
                var maskIdx = -1
                for (i in 0 until inputCount) {
                    val name = interpreter.getInputTensor(i).name().lowercase()
                    when {
                        name.contains("mask") -> maskIdx = i
                        name.contains("input") || name.contains("token") || name.contains("ids") -> idsIdx = i
                    }
                }
                if (idsIdx < 0) idsIdx = 0
                if (inputCount >= 2 && (maskIdx < 0 || maskIdx == idsIdx)) {
                    maskIdx = if (idsIdx == 0) 1 else 0
                }

                val idsTensor = interpreter.getInputTensor(idsIdx)
                val maskTensor = if (maskIdx in 0 until inputCount) interpreter.getInputTensor(maskIdx) else null
                val idsShape = idsTensor.shape()
                val maxSeqLen = if (idsShape.size >= 2 && idsShape[1] > 0) idsShape[1] else SentencePieceTokenizer.DEFAULT_MAX_LENGTH

                val outTensor = interpreter.getOutputTensor(0)
                val outShape = outTensor.shape()
                val is3D = outShape.size == 3
                val outSeqLen = if (is3D) outShape[1] else 1
                val embDim = if (is3D) outShape[2] else outShape.last()
                check(embDim in 128..2048) { "Dimensão de embedding inesperada no EmbeddingGemma: $embDim" }

                EmbeddingGemmaBackend(
                    interpreter = interpreter,
                    tokenizer = tokenizer,
                    inputIdsIndex = idsIdx,
                    attentionMaskIndex = if (maskTensor != null) maskIdx else -1,
                    inputIdsType = idsTensor.dataType(),
                    attentionMaskType = maskTensor?.dataType(),
                    maxSeqLength = maxSeqLen,
                    embeddingDim = embDim,
                    outputIsSequence3D = is3D,
                    outputSeqLength = outSeqLen
                )
            }.getOrNull()
        }

        private fun allocateTokenBuffer(maxSeqLen: Int, type: DataType): ByteBuffer {
            val bytesPerItem = if (type == DataType.INT32) 4 else 8
            return ByteBuffer.allocateDirect(maxSeqLen * bytesPerItem).order(ByteOrder.nativeOrder())
        }

        private fun fillTokenBuffer(buf: ByteBuffer, values: LongArray, type: DataType) {
            buf.clear()
            if (type == DataType.INT32) {
                for (v in values) buf.putInt(v.toInt())
            } else {
                for (v in values) buf.putLong(v)
            }
            buf.rewind()
        }
    }
}

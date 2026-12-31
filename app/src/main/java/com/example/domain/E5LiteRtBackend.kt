package com.example.domain

import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

/**
 * Runtime LiteRT para o modelo neural multilíngue `intfloat/multilingual-e5-small` (INT8).
 * Inspeciona dinamicamente nomes/tipos/dimensões dos tensores de entrada e saída para
 * evitar suposições rígidas de assinatura, e persiste os embeddings em cache binário local.
 */
internal class E5LiteRtBackend private constructor(
    private val interpreter: Interpreter,
    private val tokenizer: XlmrUnigramTokenizer,
    private val inputIdsIndex: Int,
    private val attentionMaskIndex: Int,
    private val inputIdsType: DataType,
    private val attentionMaskType: DataType,
    private val maxSeqLength: Int,
    val embeddingDim: Int,
    private val outputIsSequence3D: Boolean,
    private val outputSeqLength: Int
) {
    private val lock = Any()
    private val inputIdsBuffer: ByteBuffer = allocateTokenBuffer(maxSeqLength, inputIdsType)
    private val attentionMaskBuffer: ByteBuffer = allocateTokenBuffer(maxSeqLength, attentionMaskType)
    private val outputFloatCount: Int = if (outputIsSequence3D) outputSeqLength * embeddingDim else embeddingDim
    private val outputBuffer: ByteBuffer = ByteBuffer.allocateDirect(outputFloatCount * 4).order(ByteOrder.nativeOrder())

    fun encodeQuery(text: String): FloatArray = encodeWithPrefix("query: $text")

    fun encodePassage(text: String): FloatArray = encodeWithPrefix("passage: $text")

    private fun encodeWithPrefix(prefixed: String): FloatArray {
        val seq = tokenizer.encode(prefixed, maxLength = maxSeqLength)
        val out = FloatArray(embeddingDim)

        synchronized(lock) {
            fillTokenBuffer(inputIdsBuffer, seq.inputIds, inputIdsType)
            fillTokenBuffer(attentionMaskBuffer, seq.attentionMask, attentionMaskType)
            outputBuffer.rewind()

            val inputs = arrayOfNulls<Any>(interpreter.inputTensorCount)
            inputs[inputIdsIndex] = inputIdsBuffer
            inputs[attentionMaskIndex] = attentionMaskBuffer
            val outputs = mapOf<Int, Any>(0 to outputBuffer)

            interpreter.runForMultipleInputsOutputs(inputs, outputs)
            outputBuffer.rewind()

            if (outputIsSequence3D) {
                val activeLen = seq.activeTokenCount.coerceAtMost(outputSeqLength).coerceAtLeast(1)
                val row = FloatArray(embeddingDim)
                for (t in 0 until outputSeqLength) {
                    if (t < activeLen) {
                        for (d in 0 until embeddingDim) {
                            row[d] = outputBuffer.float
                            out[d] += row[d]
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

    data class CachedE5Index(
        val dictVectors: Map<String, FloatArray>,
        val panoramaVectors: Map<Int, FloatArray>,
        val harmonyVectors: Map<String, FloatArray>,
        val characterVectors: Map<String, FloatArray>,
        val devotionalVectors: Map<Int, FloatArray>
    )

    companion object {
        private const val CACHE_MAGIC = 0x45354944 // "E5ID"
        private const val CACHE_VERSION = 1

        fun open(files: E5ModelFiles): E5LiteRtBackend? {
            return runCatching {
                val tokenizer = XlmrUnigramTokenizer.loadFromTsvFile(files.vocabFile)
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
                check(inputCount >= 2) { "Modelo E5 precisa de ao menos 2 entradas (input_ids e attention_mask)." }

                var idsIdx = -1
                var maskIdx = -1
                for (i in 0 until inputCount) {
                    val name = interpreter.getInputTensor(i).name().lowercase()
                    when {
                        name.contains("mask") -> maskIdx = i
                        name.contains("input") || name.contains("ids") -> idsIdx = i
                    }
                }
                // Fallback to positional args_0 = input_ids, args_1 = attention_mask
                if (idsIdx < 0 || maskIdx < 0 || idsIdx == maskIdx) {
                    idsIdx = 0
                    maskIdx = 1
                }

                val idsTensor = interpreter.getInputTensor(idsIdx)
                val maskTensor = interpreter.getInputTensor(maskIdx)
                val idsShape = idsTensor.shape()
                val maxSeqLen = if (idsShape.size >= 2 && idsShape[1] > 0) idsShape[1] else XlmrUnigramTokenizer.DEFAULT_MAX_LENGTH

                val outTensor = interpreter.getOutputTensor(0)
                val outShape = outTensor.shape()
                val is3D = outShape.size == 3
                val outSeqLen = if (is3D) outShape[1] else 1
                val embDim = if (is3D) outShape[2] else outShape.last()
                check(embDim in 128..1024) { "Dimensão de embedding inesperada: $embDim" }

                E5LiteRtBackend(
                    interpreter = interpreter,
                    tokenizer = tokenizer,
                    inputIdsIndex = idsIdx,
                    attentionMaskIndex = maskIdx,
                    inputIdsType = idsTensor.dataType(),
                    attentionMaskType = maskTensor.dataType(),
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

        fun loadIndexCache(
            file: File,
            expectedDim: Int,
            expectedDictCount: Int,
            expectedPanoramaCount: Int,
            expectedHarmonyCount: Int,
            expectedCharacterCount: Int,
            expectedDevotionalCount: Int,
            expectedMagic: Int = CACHE_MAGIC
        ): CachedE5Index? {
            if (!file.isFile || file.length() < 32L) return null
            return runCatching {
                DataInputStream(BufferedInputStream(FileInputStream(file), 64 * 1024)).use { dis ->
                    val magic = dis.readInt()
                    val version = dis.readInt()
                    val dim = dis.readInt()
                    if (magic != expectedMagic || version != CACHE_VERSION || dim != expectedDim) {
                        return null
                    }

                    fun readStringMap(expectedCount: Int): Map<String, FloatArray>? {
                        val n = dis.readInt()
                        if (n != expectedCount) return null
                        val map = HashMap<String, FloatArray>(n)
                        repeat(n) {
                            val key = dis.readUTF()
                            val vec = FloatArray(dim) { dis.readFloat() }
                            map[key] = vec
                        }
                        return map
                    }

                    fun readIntMap(expectedCount: Int): Map<Int, FloatArray>? {
                        val n = dis.readInt()
                        if (n != expectedCount) return null
                        val map = HashMap<Int, FloatArray>(n)
                        repeat(n) {
                            val key = dis.readInt()
                            val vec = FloatArray(dim) { dis.readFloat() }
                            map[key] = vec
                        }
                        return map
                    }

                    val dict = readStringMap(expectedDictCount) ?: return null
                    val pan = readIntMap(expectedPanoramaCount) ?: return null
                    val harm = readStringMap(expectedHarmonyCount) ?: return null
                    val chars = readStringMap(expectedCharacterCount) ?: return null
                    val devs = readIntMap(expectedDevotionalCount) ?: return null
                    CachedE5Index(
                        dictVectors = dict,
                        panoramaVectors = pan,
                        harmonyVectors = harm,
                        characterVectors = chars,
                        devotionalVectors = devs
                    )
                }
            }.getOrNull()
        }

        fun saveIndexCache(
            file: File,
            index: CachedE5Index,
            dim: Int,
            magic: Int = CACHE_MAGIC
        ) {
            runCatching {
                file.parentFile?.mkdirs()
                val tmp = File(file.parentFile, "${file.name}.tmp")
                DataOutputStream(BufferedOutputStream(FileOutputStream(tmp), 64 * 1024)).use { dos ->
                    dos.writeInt(magic)
                    dos.writeInt(CACHE_VERSION)
                    dos.writeInt(dim)

                    fun writeStringMap(map: Map<String, FloatArray>) {
                        dos.writeInt(map.size)
                        for ((k, v) in map) {
                            dos.writeUTF(k)
                            for (i in 0 until dim) dos.writeFloat(v.getOrElse(i) { 0f })
                        }
                    }

                    fun writeIntMap(map: Map<Int, FloatArray>) {
                        dos.writeInt(map.size)
                        for ((k, v) in map) {
                            dos.writeInt(k)
                            for (i in 0 until dim) dos.writeFloat(v.getOrElse(i) { 0f })
                        }
                    }

                    writeStringMap(index.dictVectors)
                    writeIntMap(index.panoramaVectors)
                    writeStringMap(index.harmonyVectors)
                    writeStringMap(index.characterVectors)
                    writeIntMap(index.devotionalVectors)
                }
                if (file.exists()) file.delete()
                tmp.renameTo(file)
            }
        }
    }
}

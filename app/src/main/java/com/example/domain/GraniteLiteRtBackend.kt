package com.example.domain

import android.content.Context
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
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/**
 * Runtime LiteRT para IBM Granite Embedding 311M Multilingual R2 (INT8, ModernBERT 768D).
 *
 * Seleciona automaticamente a menor assinatura compatível (`embed_64`, `embed_128`, `embed_256`,
 * `embed_512`) para máxima velocidade em CPU/XNNPACK e persiste o índice vetorial em cache local.
 * Contrato oficial do modelo: texto direto (sem prefixo `query:`/`passage:`), `<bos>` no início,
 * pooling CLS e normalização L2 embutidos no grafo.
 */
internal class GraniteLiteRtBackend private constructor(
    private val interpreter: Interpreter,
    private val tokenizer: HuggingFaceBpeTokenizer,
    private val buckets: List<SignatureBucket>,
    val embeddingDim: Int
) {
    private class SignatureBucket(
        val key: String,
        val seqLen: Int,
        val inputIdsName: String,
        val attentionMaskName: String,
        val outputName: String,
        val inputIdsType: DataType,
        val attentionMaskType: DataType,
        val inputIdsBuffer: ByteBuffer,
        val attentionMaskBuffer: ByteBuffer,
        val outputBuffer: ByteBuffer
    )

    internal class LruEmbeddingCache(private val maxEntries: Int = 128) {
        private val lock = Any()
        private val map = object : LinkedHashMap<String, FloatArray>(maxEntries, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, FloatArray>?): Boolean {
                return size > maxEntries
            }
        }

        fun get(key: String): FloatArray? = synchronized(lock) {
            map[key]?.copyOf()
        }

        fun put(key: String, vector: FloatArray) = synchronized(lock) {
            map[key] = vector.copyOf()
        }

        fun size(): Int = synchronized(lock) { map.size }

        fun clear() = synchronized(lock) { map.clear() }
    }

    private val lock = Any()
    private val embeddingCache = LruEmbeddingCache(maxEntries = 160)
    private val maxSupportedSeqLen: Int = buckets.last().seqLen

    fun encodeQuery(text: String): FloatArray = encodeText(text)

    fun encodePassage(text: String): FloatArray = encodeText(text)

    private fun encodeText(text: String): FloatArray {
        val cacheKey = text.trim()
        if (cacheKey.isNotEmpty()) {
            embeddingCache.get(cacheKey)?.let { return it }
        }

        val rawSeq = tokenizer.encode(text, maxLength = maxSupportedSeqLen)
        val bucket = selectBucket(buckets, rawSeq.activeTokenCount)
        val out = FloatArray(embeddingDim)

        synchronized(lock) {
            fillPaddedTokenBuffer(
                buf = bucket.inputIdsBuffer,
                values = rawSeq.inputIds,
                activeLen = rawSeq.activeTokenCount,
                seqLen = bucket.seqLen,
                padValue = tokenizer.padId,
                type = bucket.inputIdsType
            )
            fillPaddedMaskBuffer(
                buf = bucket.attentionMaskBuffer,
                activeLen = rawSeq.activeTokenCount,
                seqLen = bucket.seqLen,
                type = bucket.attentionMaskType
            )
            bucket.outputBuffer.rewind()

            val inputs = mapOf<String, Any>(
                bucket.inputIdsName to bucket.inputIdsBuffer,
                bucket.attentionMaskName to bucket.attentionMaskBuffer
            )
            val outputs = mapOf<String, Any>(
                bucket.outputName to bucket.outputBuffer
            )
            if (bucket.key.isNotEmpty()) {
                interpreter.runSignature(inputs, outputs, bucket.key)
            } else {
                val arr = arrayOf<Any>(bucket.inputIdsBuffer, bucket.attentionMaskBuffer)
                interpreter.runForMultipleInputsOutputs(arr, mapOf(0 to bucket.outputBuffer))
            }

            bucket.outputBuffer.rewind()
            for (d in 0 until embeddingDim) {
                out[d] = bucket.outputBuffer.float
            }
        }

        PtBrSubwordVectorizer.l2NormalizeInPlace(out)
        if (cacheKey.isNotEmpty()) {
            embeddingCache.put(cacheKey, out)
        }
        return out
    }

    fun close() {
        embeddingCache.clear()
        synchronized(lock) {
            runCatching { interpreter.close() }
        }
    }

    data class CachedGraniteIndex(
        val dictVectors: Map<String, FloatArray>,
        val panoramaVectors: Map<Int, FloatArray>,
        val harmonyVectors: Map<String, FloatArray>,
        val characterVectors: Map<String, FloatArray>,
        val devotionalVectors: Map<Int, FloatArray>
    )

    companion object {
        internal const val CACHE_MAGIC = 0x47523332 // "GR32"
        private const val CACHE_VERSION = 1

        internal fun selectBucketSeqLen(sortedAvailable: List<Int>, tokenCount: Int): Int {
            for (len in sortedAvailable) {
                if (tokenCount <= len) return len
            }
            return sortedAvailable.last()
        }

        private fun selectBucket(buckets: List<SignatureBucket>, tokenCount: Int): SignatureBucket {
            for (b in buckets) {
                if (tokenCount <= b.seqLen) return b
            }
            return buckets.last()
        }

        fun open(context: Context, source: GraniteModelSource): GraniteLiteRtBackend? {
            return runCatching {
                val appContext = context.applicationContext
                val tokenizer: HuggingFaceBpeTokenizer
                val mappedModel: MappedByteBuffer

                when (source) {
                    is GraniteModelSource.LocalFiles -> {
                        tokenizer = HuggingFaceBpeTokenizer.loadFromBinaryCache(source.tokenizerCacheFile)
                            ?: HuggingFaceBpeTokenizer.loadFromJsonFile(source.tokenizerFile).also { parsed ->
                                parsed.saveBinaryCache(source.tokenizerCacheFile)
                            }
                        mappedModel = mapLocalFile(source.modelFile)
                    }
                    is GraniteModelSource.BundledAssetPack -> {
                        source.extractedDir.mkdirs()
                        tokenizer = HuggingFaceBpeTokenizer.loadFromBinaryCache(source.tokenizerCacheFile)
                            ?: appContext.assets.open(source.tokenizerAssetPath).use { stream ->
                                HuggingFaceBpeTokenizer.loadFromJsonStream(stream)
                            }.also { parsed ->
                                parsed.saveBinaryCache(source.tokenizerCacheFile)
                            }
                        mappedModel = mapAssetWithExtractFallback(
                            context = appContext,
                            assetPath = source.modelAssetPath,
                            extractedFile = File(source.extractedDir, GraniteModelManager.MODEL_FILE_NAME)
                        )
                    }
                }

                val opts = Interpreter.Options().apply {
                    val cores = Runtime.getRuntime().availableProcessors().coerceIn(2, 6)
                    setNumThreads(cores)
                    setUseXNNPACK(true)
                }
                val interpreter = Interpreter(mappedModel, opts)
                val sigKeys = runCatching { interpreter.signatureKeys }.getOrNull().orEmpty()
                val buckets = mutableListOf<SignatureBucket>()
                var resolvedDim = 768

                if (sigKeys.isNotEmpty()) {
                    val orderedKeys = sigKeys
                        .map { key ->
                            val inferredLen = key.substringAfterLast('_').toIntOrNull() ?: Int.MAX_VALUE
                            key to inferredLen
                        }
                        .sortedBy { it.second }

                    for ((sigKey, inferredLen) in orderedKeys) {
                        val inNames = interpreter.getSignatureInputs(sigKey)
                        val outNames = interpreter.getSignatureOutputs(sigKey)
                        if (inNames.size < 2 || outNames.isEmpty()) continue

                        val idsName = inNames.firstOrNull { it.contains("ids", ignoreCase = true) || it.contains("input", ignoreCase = true) }
                            ?: inNames[0]
                        val maskName = inNames.firstOrNull { it.contains("mask", ignoreCase = true) }
                            ?: inNames.first { it != idsName }
                        val outName = outNames[0]

                        val idsTensor = interpreter.getInputTensorFromSignature(idsName, sigKey)
                        val maskTensor = interpreter.getInputTensorFromSignature(maskName, sigKey)
                        val outTensor = interpreter.getOutputTensorFromSignature(outName, sigKey)

                        val idsShape = idsTensor.shape()
                        val seqLen = if (idsShape.size >= 2 && idsShape[1] > 0) idsShape[1] else inferredLen
                        val outShape = outTensor.shape()
                        val embDim = outShape.last()
                        check(embDim in 128..2048) { "Dimensão de embedding Granite inesperada: $embDim" }
                        resolvedDim = embDim

                        buckets.add(
                            SignatureBucket(
                                key = sigKey,
                                seqLen = seqLen,
                                inputIdsName = idsName,
                                attentionMaskName = maskName,
                                outputName = outName,
                                inputIdsType = idsTensor.dataType(),
                                attentionMaskType = maskTensor.dataType(),
                                inputIdsBuffer = allocateTokenBuffer(seqLen, idsTensor.dataType()),
                                attentionMaskBuffer = allocateTokenBuffer(seqLen, maskTensor.dataType()),
                                outputBuffer = ByteBuffer.allocateDirect(embDim * 4).order(ByteOrder.nativeOrder())
                            )
                        )
                    }
                }

                if (buckets.isEmpty()) {
                    interpreter.allocateTensors()
                    val idsTensor = interpreter.getInputTensor(0)
                    val maskTensor = interpreter.getInputTensor(1)
                    val outTensor = interpreter.getOutputTensor(0)
                    val idsShape = idsTensor.shape()
                    val seqLen = if (idsShape.size >= 2 && idsShape[1] > 0) idsShape[1] else 512
                    resolvedDim = outTensor.shape().last()
                    check(resolvedDim in 128..2048) { "Dimensão de embedding inesperada: $resolvedDim" }

                    buckets.add(
                        SignatureBucket(
                            key = "",
                            seqLen = seqLen,
                            inputIdsName = idsTensor.name(),
                            attentionMaskName = maskTensor.name(),
                            outputName = outTensor.name(),
                            inputIdsType = idsTensor.dataType(),
                            attentionMaskType = maskTensor.dataType(),
                            inputIdsBuffer = allocateTokenBuffer(seqLen, idsTensor.dataType()),
                            attentionMaskBuffer = allocateTokenBuffer(seqLen, maskTensor.dataType()),
                            outputBuffer = ByteBuffer.allocateDirect(resolvedDim * 4).order(ByteOrder.nativeOrder())
                        )
                    )
                }

                val sortedBuckets = buckets.sortedBy { it.seqLen }
                GraniteLiteRtBackend(
                    interpreter = interpreter,
                    tokenizer = tokenizer,
                    buckets = sortedBuckets,
                    embeddingDim = resolvedDim
                )
            }.getOrNull()
        }

        private fun mapLocalFile(file: File): MappedByteBuffer =
            FileInputStream(file).use { fis ->
                fis.channel.map(FileChannel.MapMode.READ_ONLY, 0L, file.length())
            }

        private fun mapAssetWithExtractFallback(
            context: Context,
            assetPath: String,
            extractedFile: File
        ): MappedByteBuffer {
            if (extractedFile.isFile && extractedFile.length() >= 200_000_000L) {
                return mapLocalFile(extractedFile)
            }
            return runCatching {
                context.assets.openFd(assetPath).use { afd ->
                    FileInputStream(afd.fileDescriptor).channel.map(
                        FileChannel.MapMode.READ_ONLY,
                        afd.startOffset,
                        afd.declaredLength
                    )
                }
            }.getOrElse {
                extractedFile.parentFile?.mkdirs()
                val tmp = File(extractedFile.parentFile, "${extractedFile.name}.tmp")
                context.assets.open(assetPath).use { input ->
                    FileOutputStream(tmp).use { output ->
                        val buffer = ByteArray(128 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                        }
                    }
                }
                if (extractedFile.exists()) extractedFile.delete()
                if (!tmp.renameTo(extractedFile)) tmp.copyTo(extractedFile, overwrite = true)
                tmp.delete()
                mapLocalFile(extractedFile)
            }
        }

        private fun allocateTokenBuffer(seqLen: Int, type: DataType): ByteBuffer {
            val bytesPerItem = if (type == DataType.INT32) 4 else 8
            return ByteBuffer.allocateDirect(seqLen * bytesPerItem).order(ByteOrder.nativeOrder())
        }

        private fun fillPaddedTokenBuffer(
            buf: ByteBuffer,
            values: IntArray,
            activeLen: Int,
            seqLen: Int,
            padValue: Int,
            type: DataType
        ) {
            buf.clear()
            val copyCount = activeLen.coerceAtMost(values.size).coerceAtMost(seqLen)
            if (type == DataType.INT32) {
                for (i in 0 until copyCount) buf.putInt(values[i])
                for (i in copyCount until seqLen) buf.putInt(padValue)
            } else {
                val padLong = padValue.toLong()
                for (i in 0 until copyCount) buf.putLong(values[i].toLong())
                for (i in copyCount until seqLen) buf.putLong(padLong)
            }
            buf.rewind()
        }

        private fun fillPaddedMaskBuffer(
            buf: ByteBuffer,
            activeLen: Int,
            seqLen: Int,
            type: DataType
        ) {
            buf.clear()
            val ones = activeLen.coerceAtMost(seqLen)
            if (type == DataType.INT32) {
                for (i in 0 until ones) buf.putInt(1)
                for (i in ones until seqLen) buf.putInt(0)
            } else {
                for (i in 0 until ones) buf.putLong(1L)
                for (i in ones until seqLen) buf.putLong(0L)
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
            expectedDevotionalCount: Int
        ): CachedGraniteIndex? {
            if (!file.isFile || file.length() < 32L) return null
            return runCatching {
                DataInputStream(BufferedInputStream(FileInputStream(file), 64 * 1024)).use { dis ->
                    val magic = dis.readInt()
                    val version = dis.readInt()
                    val dim = dis.readInt()
                    if (magic != CACHE_MAGIC || version != CACHE_VERSION || dim != expectedDim) {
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
                    CachedGraniteIndex(
                        dictVectors = dict,
                        panoramaVectors = pan,
                        harmonyVectors = harm,
                        characterVectors = chars,
                        devotionalVectors = devs
                    )
                }
            }.getOrNull()
        }

        fun saveIndexCache(file: File, index: CachedGraniteIndex, dim: Int) {
            runCatching {
                file.parentFile?.mkdirs()
                val tmp = File(file.parentFile, "${file.name}.tmp")
                DataOutputStream(BufferedOutputStream(FileOutputStream(tmp), 64 * 1024)).use { dos ->
                    dos.writeInt(CACHE_MAGIC)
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

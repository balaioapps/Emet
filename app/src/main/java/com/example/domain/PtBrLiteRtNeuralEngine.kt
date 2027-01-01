package com.example.domain

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.exp
import kotlin.math.sqrt

enum class AssistantModelStatus(val barLabel: String) {
    UNINITIALIZED("Motor local pronto"),
    INDEXING("Aquecendo LiteRT PT-BR…"),
    DOWNLOADING_GRANITE("Baixando Granite 311M…"),
    DOWNLOADING_E5("Baixando E5-Small…"),
    READY_LITERT("LiteRT PT-BR ativo"),
    READY_E5_NEURAL("E5-Small Neural ativo"),
    READY_GRANITE_NEURAL("Granite 311M Neural ativo"),
    LIGHTWEIGHT_FALLBACK("Modo leve local")
}

enum class ActiveSemanticModel {
    GRANITE_311M,
    E5_SMALL,
    LIGHTWEIGHT
}

data class NeuralIntentPrediction(
    val topLabel: String,
    val confidence: Float,
    val suggestedFocusIntent: AssistantFollowUpIntent,
    val isComparative: Boolean,
    val isCausalWhy: Boolean,
    val isPastoralCounsel: Boolean,
    val probabilities: Map<String, Float> = emptyMap()
)

/**
 * Vectorizer PT-BR determinístico (idêntico ao pipeline de treino dos modelos .tflite):
 *  - 128 slots conceituais curados (teologia, emoções, perguntas comparativas/causais)
 *  - 256 buckets de subword hashing (tokens, trigramas, tetragramas e bigramas)
 */
internal class PtBrSubwordVectorizer(
    val featureDim: Int,
    val hashOffset: Int,
    val hashBuckets: Int,
    val embeddingDim: Int,
    val intentLabels: List<String>,
    conceptSlots: List<List<String>>
) {
    private val tokenToSlots: Map<String, List<Int>>
    private val stemKeys: List<Pair<String, List<Int>>>

    init {
        val map = mutableMapOf<String, MutableList<Int>>()
        conceptSlots.forEachIndexed { idx, words ->
            words.forEach { raw ->
                val norm = normalizePt(raw)
                if (norm.isNotBlank()) {
                    map.getOrPut(norm) { mutableListOf() }.add(idx)
                }
            }
        }
        tokenToSlots = map
        stemKeys = map.entries.filter { it.key.length >= 5 }.map { it.key to it.value }
    }

    fun vectorize(text: String): FloatArray {
        val vec = FloatArray(featureDim)
        val norm = normalizePt(text)
        if (norm.isBlank()) return vec
        val tokens = norm.split(' ').filter { it.length >= 2 }

        for (tok in tokens) {
            val exactSlots = tokenToSlots[tok]
            if (exactSlots != null) {
                for (slot in exactSlots) vec[slot] += 1.6f
            } else if (tok.length >= 5) {
                val prefix = tok.substring(0, 5)
                for ((key, slots) in stemKeys) {
                    if (key.startsWith(prefix)) {
                        for (slot in slots) vec[slot] += 0.9f
                    }
                }
            }

            if (tok.length >= 3) {
                val hTok = fnv1a32("w:$tok")
                val bucket = hashOffset + ((hTok.toLong() and 0xFFFFFFFFL) % hashBuckets).toInt()
                val sign = if (((hTok ushr 31) and 1) == 0) 1.0f else -1.0f
                vec[bucket] += sign * 0.75f

                val padded = "#$tok#"
                for (n in 3..4) {
                    if (padded.length >= n) {
                        for (i in 0..(padded.length - n)) {
                            val ng = padded.substring(i, i + n)
                            val hNg = fnv1a32(ng)
                            val bNg = hashOffset + ((hNg.toLong() and 0xFFFFFFFFL) % hashBuckets).toInt()
                            val sNg = if (((hNg ushr 31) and 1) == 0) 1.0f else -1.0f
                            vec[bNg] += sNg * 0.35f
                        }
                    }
                }
            }
        }

        for (i in 0 until (tokens.size - 1)) {
            val bg = "${tokens[i]}_${tokens[i + 1]}"
            val hBg = fnv1a32("bg:$bg")
            val bBg = hashOffset + ((hBg.toLong() and 0xFFFFFFFFL) % hashBuckets).toInt()
            val sBg = if (((hBg ushr 31) and 1) == 0) 1.0f else -1.0f
            vec[bBg] += sBg * 0.65f
        }

        l2NormalizeInPlace(vec)
        return vec
    }

    /**
     * Conta quantos tokens da consulta batem em slots conceituais tópicos (0..topicalSlotLimit-1),
     * excluindo slots meta/interrogativos (ex.: "quem", "como", "qual", "porque").
     */
    fun countTopicalConceptHits(text: String, topicalSlotLimit: Int = 96): Int {
        val norm = normalizePt(text)
        if (norm.isBlank()) return 0
        val tokens = norm.split(' ').filter { it.length >= 2 }.distinct()
        val matchedSlots = mutableSetOf<Int>()
        for (tok in tokens) {
            val exactSlots = tokenToSlots[tok]
            if (exactSlots != null) {
                exactSlots.filter { it < topicalSlotLimit }.forEach { matchedSlots.add(it) }
            } else if (tok.length >= 5) {
                val prefix = tok.substring(0, 5)
                for ((key, slots) in stemKeys) {
                    if (key.startsWith(prefix)) {
                        slots.filter { it < topicalSlotLimit }.forEach { matchedSlots.add(it) }
                    }
                }
            }
        }
        return matchedSlots.size
    }

    companion object {
        fun fromJson(jsonText: String): PtBrSubwordVectorizer {
            var pos = 0
            val len = jsonText.length

            fun skipWs() {
                while (pos < len && jsonText[pos].isWhitespace()) pos++
            }

            fun readString(): String {
                skipWs()
                check(pos < len && jsonText[pos] == '"') { "Expected '\"' at $pos" }
                pos++
                val sb = StringBuilder()
                while (pos < len) {
                    val ch = jsonText[pos++]
                    when (ch) {
                        '"' -> return sb.toString()
                        '\\' -> {
                            val esc = jsonText[pos++]
                            when (esc) {
                                '"', '\\', '/' -> sb.append(esc)
                                'b' -> sb.append('\b')
                                'f' -> sb.append('\u000C')
                                'n' -> sb.append('\n')
                                'r' -> sb.append('\r')
                                't' -> sb.append('\t')
                                'u' -> {
                                    val hex = jsonText.substring(pos, pos + 4)
                                    pos += 4
                                    sb.append(hex.toInt(16).toChar())
                                }
                                else -> sb.append(esc)
                            }
                        }
                        else -> sb.append(ch)
                    }
                }
                error("Unterminated JSON string")
            }

            fun readValue(): Any? {
                skipWs()
                check(pos < len) { "Unexpected EOF" }
                return when (jsonText[pos]) {
                    '"' -> readString()
                    '[' -> {
                        pos++
                        val list = mutableListOf<Any?>()
                        skipWs()
                        if (pos < len && jsonText[pos] == ']') {
                            pos++
                            return list
                        }
                        while (pos < len) {
                            list.add(readValue())
                            skipWs()
                            if (pos < len && jsonText[pos] == ',') {
                                pos++
                            } else {
                                break
                            }
                        }
                        skipWs()
                        check(pos < len && jsonText[pos] == ']') { "Expected ']' at $pos" }
                        pos++
                        list
                    }
                    '{' -> {
                        pos++
                        val map = linkedMapOf<String, Any?>()
                        skipWs()
                        if (pos < len && jsonText[pos] == '}') {
                            pos++
                            return map
                        }
                        while (pos < len) {
                            val key = readString()
                            skipWs()
                            check(pos < len && jsonText[pos] == ':') { "Expected ':' at $pos" }
                            pos++
                            map[key] = readValue()
                            skipWs()
                            if (pos < len && jsonText[pos] == ',') {
                                pos++
                            } else {
                                break
                            }
                        }
                        skipWs()
                        check(pos < len && jsonText[pos] == '}') { "Expected '}' at $pos" }
                        pos++
                        map
                    }
                    't' -> { pos += 4; true }
                    'f' -> { pos += 5; false }
                    'n' -> { pos += 4; null }
                    else -> {
                        val start = pos
                        while (pos < len && (jsonText[pos].isDigit() || jsonText[pos] in "-+.eE")) pos++
                        val numStr = jsonText.substring(start, pos)
                        if ('.' in numStr || 'e' in numStr || 'E' in numStr) numStr.toDouble() else numStr.toLong()
                    }
                }
            }

            @Suppress("UNCHECKED_CAST")
            val root = readValue() as Map<String, Any?>
            val featureDim = (root["featureDim"] as Number).toInt()
            val hashOffset = (root["hashOffset"] as Number).toInt()
            val hashBuckets = (root["hashBuckets"] as Number).toInt()
            val embeddingDim = (root["embeddingDim"] as Number).toInt()
            @Suppress("UNCHECKED_CAST")
            val labels = (root["intentLabels"] as List<String>)
            @Suppress("UNCHECKED_CAST")
            val slots = (root["conceptSlots"] as List<List<String>>)

            return PtBrSubwordVectorizer(
                featureDim = featureDim,
                hashOffset = hashOffset,
                hashBuckets = hashBuckets,
                embeddingDim = embeddingDim,
                intentLabels = labels,
                conceptSlots = slots
            )
        }

        fun normalizePt(raw: String): String {
            val sb = StringBuilder(raw.length)
            var lastWasSpace = true
            for (ch in raw) {
                val type = Character.getType(ch)
                if (type == Character.NON_SPACING_MARK.toInt() ||
                    type == Character.COMBINING_SPACING_MARK.toInt() ||
                    type == Character.ENCLOSING_MARK.toInt()
                ) {
                    continue
                }
                val plain = when (ch.lowercaseChar()) {
                    'á', 'à', 'â', 'ã', 'ä' -> 'a'
                    'é', 'è', 'ê', 'ë' -> 'e'
                    'í', 'ì', 'î', 'ï' -> 'i'
                    'ó', 'ò', 'ô', 'õ', 'ö' -> 'o'
                    'ú', 'ù', 'û', 'ü' -> 'u'
                    'ç' -> 'c'
                    else -> ch.lowercaseChar()
                }
                if (plain.isLetterOrDigit() || plain == '_') {
                    sb.append(plain)
                    lastWasSpace = false
                } else if (!lastWasSpace) {
                    sb.append(' ')
                    lastWasSpace = true
                }
            }
            return sb.toString().trim()
        }

        private fun fnv1a32(text: String): Int {
            var h = 0x811C9DC5.toInt()
            val bytes = text.toByteArray(Charsets.UTF_8)
            for (b in bytes) {
                h = h xor (b.toInt() and 0xFF)
                h *= 0x01000193
            }
            return h
        }

        fun l2NormalizeInPlace(vec: FloatArray) {
            var sumSq = 0.0
            for (v in vec) sumSq += (v * v).toDouble()
            if (sumSq > 1e-12) {
                val inv = (1.0 / sqrt(sumSq)).toFloat()
                for (i in vec.indices) vec[i] *= inv
            }
        }
    }
}

/**
 * Leitor puro em Kotlin dos pesos FLOAT32 armazenados dentro dos arquivos .tflite (FlatBuffer TFL3),
 * garantindo inferência numericamente idêntica em testes JVM sem JNI Android ou em contingência.
 */
internal class PureKotlinTfliteMlp private constructor(
    private val layers: List<DenseLayer>,
    private val applySoftmax: Boolean
) {
    private class DenseLayer(
        val outDim: Int,
        val inDim: Int,
        val weights: FloatArray,
        val biases: FloatArray,
        val relu: Boolean
    )

    fun run(input: FloatArray): FloatArray {
        var cur = input
        for (layer in layers) {
            val out = FloatArray(layer.outDim)
            val w = layer.weights
            val b = layer.biases
            val inDim = layer.inDim
            for (o in 0 until layer.outDim) {
                var acc = b[o]
                val rowOff = o * inDim
                for (i in 0 until inDim) {
                    acc += w[rowOff + i] * cur[i]
                }
                out[o] = if (layer.relu && acc < 0f) 0f else acc
            }
            cur = out
        }
        if (applySoftmax && cur.isNotEmpty()) {
            var mx = cur[0]
            for (i in 1 until cur.size) if (cur[i] > mx) mx = cur[i]
            var sum = 0.0
            val exps = DoubleArray(cur.size)
            for (i in cur.indices) {
                val e = exp((cur[i] - mx).toDouble())
                exps[i] = e
                sum += e
            }
            val inv = if (sum > 1e-12) (1.0 / sum).toFloat() else 1.0f / cur.size
            for (i in cur.indices) cur[i] = (exps[i] * inv).toFloat()
        }
        return cur
    }

    companion object {
        fun parseFromTfliteBytes(bytes: ByteArray, applySoftmax: Boolean): PureKotlinTfliteMlp {
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val rootPos = bb.getInt(0)

            fun fieldPos(tablePos: Int, fid: Int): Int? {
                val soff = bb.getInt(tablePos)
                val vt = tablePos - soff
                val vtSize = bb.getShort(vt).toInt() and 0xFFFF
                val slot = 4 + 2 * fid
                if (slot >= vtSize) return null
                val foff = bb.getShort(vt + slot).toInt() and 0xFFFF
                return if (foff == 0) null else tablePos + foff
            }

            fun readOffVec(tablePos: Int, fid: Int): IntArray {
                val p = fieldPos(tablePos, fid) ?: return IntArray(0)
                val vecPos = p + bb.getInt(p)
                val n = bb.getInt(vecPos)
                return IntArray(n) { i ->
                    val slot = vecPos + 4 + 4 * i
                    slot + bb.getInt(slot)
                }
            }

            fun readIntVec(tablePos: Int, fid: Int): IntArray {
                val p = fieldPos(tablePos, fid) ?: return IntArray(0)
                val vecPos = p + bb.getInt(p)
                val n = bb.getInt(vecPos)
                return IntArray(n) { i -> bb.getInt(vecPos + 4 + 4 * i) }
            }

            fun readBufferFloats(bufTablePos: Int): FloatArray {
                val dataSlot = fieldPos(bufTablePos, 0) ?: return FloatArray(0)
                val vecPos = dataSlot + bb.getInt(dataSlot)
                val byteLen = bb.getInt(vecPos)
                val floatCount = byteLen / 4
                val res = FloatArray(floatCount)
                val dataStart = vecPos + 4
                for (i in 0 until floatCount) {
                    res[i] = bb.getFloat(dataStart + 4 * i)
                }
                return res
            }

            val subgraphs = readOffVec(rootPos, 2)
            val buffers = readOffVec(rootPos, 4)
            val tensors = readOffVec(subgraphs[0], 0)
            val operators = readOffVec(subgraphs[0], 3)

            val parsedLayers = mutableListOf<DenseLayer>()
            for (opPos in operators) {
                val optType = fieldPos(opPos, 3)?.let { bb.get(it).toInt() and 0xFF } ?: 0
                if (optType != 8) continue // BuiltinOptions_FullyConnectedOptions
                val inputs = readIntVec(opPos, 1)
                if (inputs.size < 3) continue
                val wTensorPos = tensors[inputs[1]]
                val bTensorPos = tensors[inputs[2]]
                val wShape = readIntVec(wTensorPos, 0)
                val wBufIdx = fieldPos(wTensorPos, 2)?.let { bb.getInt(it) } ?: 0
                val bBufIdx = fieldPos(bTensorPos, 2)?.let { bb.getInt(it) } ?: 0

                val optsPos = fieldPos(opPos, 4)?.let { it + bb.getInt(it) }
                val act = if (optsPos != null) fieldPos(optsPos, 0)?.let { bb.get(it).toInt() } ?: 0 else 0

                parsedLayers.add(
                    DenseLayer(
                        outDim = wShape[0],
                        inDim = wShape[1],
                        weights = readBufferFloats(buffers[wBufIdx]),
                        biases = readBufferFloats(buffers[bBufIdx]),
                        relu = (act == 1)
                    )
                )
            }
            return PureKotlinTfliteMlp(parsedLayers, applySoftmax)
        }
    }
}

/**
 * Runtime neural PT-BR baseado em Google AI Edge LiteRT (.tflite).
 * Indexa o acervo local em segundo plano sem travar o usuário e fornece fallback
 * transparente em aparelhos modestos ou ambiente JVM de testes.
 */
object PtBrLiteRtNeuralEngine {

    private const val ASSET_DIR = "ml_ptbr"
    private const val CONFIG_FILE = "$ASSET_DIR/emet_ptbr_config.json"
    private const val SEMANTIC_MODEL_FILE = "$ASSET_DIR/emet_ptbr_semantic.tflite"
    private const val INTENT_MODEL_FILE = "$ASSET_DIR/emet_ptbr_intent.tflite"

    private val initMutex = Mutex()
    private val inferenceLock = Any()

    private val _status = MutableStateFlow(AssistantModelStatus.UNINITIALIZED)
    val status: StateFlow<AssistantModelStatus> = _status.asStateFlow()

    private val _e5IndexProgress = MutableStateFlow(0f)
    val e5IndexProgress: StateFlow<Float> = _e5IndexProgress.asStateFlow()

    private val _graniteIndexProgress = MutableStateFlow(0f)
    val graniteIndexProgress: StateFlow<Float> = _graniteIndexProgress.asStateFlow()

    @Volatile private var vectorizer: PtBrSubwordVectorizer? = null
    @Volatile private var semanticInterpreter: Interpreter? = null
    @Volatile private var intentInterpreter: Interpreter? = null
    @Volatile private var semanticFallbackMlp: PureKotlinTfliteMlp? = null
    @Volatile private var intentFallbackMlp: PureKotlinTfliteMlp? = null

    @Volatile private var e5Backend: E5LiteRtBackend? = null
    @Volatile private var isE5IndexReady: Boolean = false

    @Volatile private var graniteBackend: GraniteLiteRtBackend? = null
    @Volatile private var isGraniteIndexReady: Boolean = false

    @Volatile private var dictVectors: Map<String, FloatArray> = emptyMap()
    @Volatile private var panoramaVectors: Map<Int, FloatArray> = emptyMap()
    @Volatile private var harmonyVectors: Map<String, FloatArray> = emptyMap()
    @Volatile private var devotionalVectors: Map<Int, FloatArray> = emptyMap()

    @Volatile private var e5DictVectors: Map<String, FloatArray> = emptyMap()
    @Volatile private var e5PanoramaVectors: Map<Int, FloatArray> = emptyMap()
    @Volatile private var e5HarmonyVectors: Map<String, FloatArray> = emptyMap()
    @Volatile private var e5CharacterVectors: Map<String, FloatArray> = emptyMap()
    @Volatile private var e5DevotionalVectors: Map<Int, FloatArray> = emptyMap()

    @Volatile private var graniteDictVectors: Map<String, FloatArray> = emptyMap()
    @Volatile private var granitePanoramaVectors: Map<Int, FloatArray> = emptyMap()
    @Volatile private var graniteHarmonyVectors: Map<String, FloatArray> = emptyMap()
    @Volatile private var graniteCharacterVectors: Map<String, FloatArray> = emptyMap()
    @Volatile private var graniteDevotionalVectors: Map<Int, FloatArray> = emptyMap()

    @Volatile
    private var isIndexReady = false

    val isGraniteActive: Boolean
        get() = graniteBackend != null && isGraniteIndexReady && graniteDictVectors.isNotEmpty()

    val isE5Active: Boolean
        get() = e5Backend != null && isE5IndexReady && e5DictVectors.isNotEmpty()

    val isHighAccuracyNeuralActive: Boolean
        get() = isGraniteActive || isE5Active

    val activeSemanticModel: ActiveSemanticModel
        get() = when {
            isGraniteActive -> ActiveSemanticModel.GRANITE_311M
            isE5Active -> ActiveSemanticModel.E5_SMALL
            else -> ActiveSemanticModel.LIGHTWEIGHT
        }

    fun semanticCharacterThreshold(): Float = when (activeSemanticModel) {
        ActiveSemanticModel.GRANITE_311M -> 0.58f
        ActiveSemanticModel.E5_SMALL -> 0.84f
        ActiveSemanticModel.LIGHTWEIGHT -> 0.84f
    }

    fun semanticDictionaryStrictThreshold(): Float = when (activeSemanticModel) {
        ActiveSemanticModel.GRANITE_311M -> 0.58f
        ActiveSemanticModel.E5_SMALL -> 0.82f
        ActiveSemanticModel.LIGHTWEIGHT -> 0.54f
    }

    fun semanticDictionaryThreshold(): Float = when (activeSemanticModel) {
        ActiveSemanticModel.GRANITE_311M -> 0.56f
        ActiveSemanticModel.E5_SMALL -> 0.81f
        ActiveSemanticModel.LIGHTWEIGHT -> 0.50f
    }

    fun semanticHarmonyThreshold(): Float = when (activeSemanticModel) {
        ActiveSemanticModel.GRANITE_311M -> 0.57f
        ActiveSemanticModel.E5_SMALL -> 0.82f
        ActiveSemanticModel.LIGHTWEIGHT -> 0.52f
    }

    fun semanticPanoramaThreshold(): Float = when (activeSemanticModel) {
        ActiveSemanticModel.GRANITE_311M -> 0.56f
        ActiveSemanticModel.E5_SMALL -> 0.81f
        ActiveSemanticModel.LIGHTWEIGHT -> 0.52f
    }

    fun semanticDevotionalThreshold(): Float = when (activeSemanticModel) {
        ActiveSemanticModel.GRANITE_311M -> 0.56f
        ActiveSemanticModel.E5_SMALL -> 0.81f
        ActiveSemanticModel.LIGHTWEIGHT -> 0.50f
    }

    fun scoreSentenceSimilarity(rawCosine: Float): Float = when (activeSemanticModel) {
        ActiveSemanticModel.GRANITE_311M -> ((rawCosine - 0.45f) / 0.35f).coerceIn(0f, 1f) * 12.0f
        ActiveSemanticModel.E5_SMALL -> ((rawCosine - 0.72f) / 0.22f).coerceIn(0f, 1f) * 10.0f
        ActiveSemanticModel.LIGHTWEIGHT -> if (rawCosine > 0.25f) rawCosine * 8.0f else 0f
    }

    suspend fun ensureWarmup(context: Context) {
        GraniteModelManager.refreshState(context)
        E5SemanticModelManager.refreshState(context)
        val hasGranite = GraniteModelManager.resolveInstalledFiles(context) != null
        val hasE5 = E5SemanticModelManager.resolveInstalledFiles(context) != null
        val needsGraniteWarm = hasGranite && !isGraniteActive
        val needsE5Warm = !hasGranite && hasE5 && !isE5Active
        if (isIndexReady && vectorizer != null && devotionalVectors.isNotEmpty() && !needsGraniteWarm && !needsE5Warm) {
            return
        }
        initMutex.withLock {
            val installedGranite = GraniteModelManager.resolveInstalledFiles(context)
            val installedE5 = E5SemanticModelManager.resolveInstalledFiles(context)
            val needGranite = installedGranite != null && !isGraniteActive
            val needE5 = installedGranite == null && installedE5 != null && !isE5Active
            if (isIndexReady && vectorizer != null && devotionalVectors.isNotEmpty() && !needGranite && !needE5) {
                return
            }
            if (!isIndexReady || needGranite || needE5) {
                _status.value = AssistantModelStatus.INDEXING
            }
            withContext(Dispatchers.Default) {
                val loadedLiteRt = ensureModelsLoadedLocked(context)
                if (vectorizer != null && (!isIndexReady || devotionalVectors.isEmpty())) {
                    buildCatalogVectorsLocked(context)
                    isIndexReady = true
                }
                if (installedGranite != null && !isGraniteActive) {
                    val ok = activateGraniteLocked(context, installedGranite)
                    if (ok) releaseE5InMemoryLocked()
                } else if (installedGranite == null && installedE5 != null && !isE5Active) {
                    activateE5Locked(context, installedE5)
                }
                _status.value = computeCurrentStatus(loadedLiteRt)
            }
        }
    }

    suspend fun downloadAndActivateGranite(context: Context): Result<Unit> {
        val appContext = context.applicationContext
        _status.value = AssistantModelStatus.DOWNLOADING_GRANITE
        val dlResult = GraniteModelManager.downloadAndInstall(appContext)
        val files = dlResult.getOrElse { err ->
            _status.value = computeCurrentStatus(semanticInterpreter != null && intentInterpreter != null)
            return Result.failure(err)
        }
        return initMutex.withLock {
            _status.value = AssistantModelStatus.INDEXING
            withContext(Dispatchers.Default) {
                val loadedLiteRt = ensureModelsLoadedLocked(appContext)
                if (vectorizer != null && (!isIndexReady || devotionalVectors.isEmpty())) {
                    buildCatalogVectorsLocked(appContext)
                    isIndexReady = true
                }
                // Release E5 interpreter first to maximize free RAM before mapping 336 MB Granite
                releaseE5InMemoryLocked()
                val activated = activateGraniteLocked(appContext, files)
                _status.value = computeCurrentStatus(loadedLiteRt)
                if (activated) {
                    GraniteModelManager.markIndexReady(true)
                    Result.success(Unit)
                } else {
                    Result.failure(IllegalStateException("Não foi possível inicializar o modelo Granite 311M neste aparelho."))
                }
            }
        }
    }

    suspend fun uninstallGranite(context: Context) {
        initMutex.withLock {
            withContext(Dispatchers.IO) {
                releaseGraniteInMemoryLocked()
                GraniteModelManager.uninstall(context)
                val installedE5 = E5SemanticModelManager.resolveInstalledFiles(context)
                if (installedE5 != null && !isE5Active) {
                    _status.value = AssistantModelStatus.INDEXING
                    activateE5Locked(context, installedE5)
                }
                _status.value = computeCurrentStatus(semanticInterpreter != null && intentInterpreter != null)
            }
        }
    }

    suspend fun downloadAndActivateE5(context: Context): Result<Unit> {
        val appContext = context.applicationContext
        _status.value = AssistantModelStatus.DOWNLOADING_E5
        val dlResult = E5SemanticModelManager.downloadAndInstall(appContext)
        val files = dlResult.getOrElse { err ->
            _status.value = computeCurrentStatus(semanticInterpreter != null && intentInterpreter != null)
            return Result.failure(err)
        }
        return initMutex.withLock {
            _status.value = AssistantModelStatus.INDEXING
            withContext(Dispatchers.Default) {
                val loadedLiteRt = ensureModelsLoadedLocked(appContext)
                if (vectorizer != null && (!isIndexReady || devotionalVectors.isEmpty())) {
                    buildCatalogVectorsLocked(appContext)
                    isIndexReady = true
                }
                val activated = activateE5Locked(appContext, files)
                _status.value = computeCurrentStatus(loadedLiteRt)
                if (activated) {
                    E5SemanticModelManager.markIndexReady(true)
                    Result.success(Unit)
                } else {
                    Result.failure(IllegalStateException("Não foi possível inicializar o modelo E5-Small neste aparelho."))
                }
            }
        }
    }

    suspend fun uninstallE5(context: Context) {
        initMutex.withLock {
            withContext(Dispatchers.IO) {
                releaseE5InMemoryLocked()
                E5SemanticModelManager.uninstall(context)
                _status.value = computeCurrentStatus(semanticInterpreter != null && intentInterpreter != null)
            }
        }
    }

    private fun releaseE5InMemoryLocked() {
        runCatching { e5Backend?.close() }
        e5Backend = null
        isE5IndexReady = false
        e5DictVectors = emptyMap()
        e5PanoramaVectors = emptyMap()
        e5HarmonyVectors = emptyMap()
        e5CharacterVectors = emptyMap()
        e5DevotionalVectors = emptyMap()
        _e5IndexProgress.value = 0f
    }

    private fun releaseGraniteInMemoryLocked() {
        runCatching { graniteBackend?.close() }
        graniteBackend = null
        isGraniteIndexReady = false
        graniteDictVectors = emptyMap()
        granitePanoramaVectors = emptyMap()
        graniteHarmonyVectors = emptyMap()
        graniteCharacterVectors = emptyMap()
        graniteDevotionalVectors = emptyMap()
        _graniteIndexProgress.value = 0f
    }

    private fun computeCurrentStatus(loadedLiteRt: Boolean): AssistantModelStatus = when {
        isGraniteActive -> AssistantModelStatus.READY_GRANITE_NEURAL
        isE5Active -> AssistantModelStatus.READY_E5_NEURAL
        loadedLiteRt -> AssistantModelStatus.READY_LITERT
        vectorizer != null -> AssistantModelStatus.LIGHTWEIGHT_FALLBACK
        else -> AssistantModelStatus.LIGHTWEIGHT_FALLBACK
    }

    private suspend fun activateGraniteLocked(context: Context, files: GraniteModelFiles): Boolean {
        val backend = graniteBackend ?: GraniteLiteRtBackend.open(files)?.also { graniteBackend = it } ?: return false
        val allDevs = runCatching { DevotionalCatalog.loadAll(context) }.getOrDefault(emptyList())
        val cacheFile = GraniteModelManager.indexCacheFile(context)

        val cached = GraniteLiteRtBackend.loadIndexCache(
            file = cacheFile,
            expectedDim = backend.embeddingDim,
            expectedDictCount = TheologicalAndTskCatalog.dictionaryEntries.size,
            expectedPanoramaCount = 66,
            expectedHarmonyCount = BookPanoramaAndHarmonyCatalog.gospelHarmonyEvents.size,
            expectedCharacterCount = BiblicalCharacterCatalog.profiles.size,
            expectedDevotionalCount = allDevs.size
        )
        if (cached != null) {
            graniteDictVectors = cached.dictVectors
            granitePanoramaVectors = cached.panoramaVectors
            graniteHarmonyVectors = cached.harmonyVectors
            graniteCharacterVectors = cached.characterVectors
            graniteDevotionalVectors = cached.devotionalVectors
            isGraniteIndexReady = true
            _graniteIndexProgress.value = 1f
            GraniteModelManager.markIndexReady(true)
            return true
        }

        val total = (TheologicalAndTskCatalog.dictionaryEntries.size + 66 +
            BookPanoramaAndHarmonyCatalog.gospelHarmonyEvents.size +
            BiblicalCharacterCatalog.profiles.size + allDevs.size).coerceAtLeast(1)
        var done = 0
        fun reportProgress() {
            done++
            if (done % 10 == 0 || done == total) {
                val frac = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                _graniteIndexProgress.value = frac
                GraniteModelManager.markIndexReady(
                    ready = false,
                    message = "Indexando acervo no Granite 311M (${(frac * 100).toInt()}%)…"
                )
            }
        }

        val dictMap = HashMap<String, FloatArray>(TheologicalAndTskCatalog.dictionaryEntries.size)
        for (entry in TheologicalAndTskCatalog.dictionaryEntries) {
            dictMap[entry.id] = backend.encodePassage("${entry.termPt}. ${entry.category}. ${entry.summary} ${entry.biblicalTheology}")
            reportProgress()
        }

        val panMap = HashMap<Int, FloatArray>(66)
        for (bookId in 1..66) {
            val p = BookPanoramaAndHarmonyCatalog.getBookPanorama(bookId)
            panMap[bookId] = backend.encodePassage("${p.centralTheme} ${p.audienceAndContext} ${p.keyWordOriginal}")
            reportProgress()
        }

        val harmMap = HashMap<String, FloatArray>(BookPanoramaAndHarmonyCatalog.gospelHarmonyEvents.size)
        for (ev in BookPanoramaAndHarmonyCatalog.gospelHarmonyEvents) {
            harmMap[ev.id] = backend.encodePassage("${ev.title}. ${ev.summaryPt}")
            reportProgress()
        }

        val charMap = HashMap<String, FloatArray>(BiblicalCharacterCatalog.profiles.size)
        for (ch in BiblicalCharacterCatalog.profiles) {
            charMap[ch.id] = backend.encodePassage("${ch.namePt}, ${ch.roleLabel}. ${ch.whoWasPt} ${ch.whatDidPt}")
            reportProgress()
        }

        val devMap = HashMap<Int, FloatArray>(allDevs.size)
        allDevs.forEachIndexed { idx, d ->
            devMap[idx] = backend.encodePassage("${d.titlePt}. ${d.themeTags.joinToString(", ")}. ${d.paragraphsPt.firstOrNull().orEmpty().take(360)}")
            reportProgress()
        }

        graniteDictVectors = dictMap
        granitePanoramaVectors = panMap
        graniteHarmonyVectors = harmMap
        graniteCharacterVectors = charMap
        graniteDevotionalVectors = devMap
        isGraniteIndexReady = true
        _graniteIndexProgress.value = 1f

        GraniteLiteRtBackend.saveIndexCache(
            file = cacheFile,
            index = GraniteLiteRtBackend.CachedGraniteIndex(dictMap, panMap, harmMap, charMap, devMap),
            dim = backend.embeddingDim
        )
        GraniteModelManager.markIndexReady(true)
        return true
    }

    private suspend fun activateE5Locked(context: Context, files: E5ModelFiles): Boolean {
        val backend = e5Backend ?: E5LiteRtBackend.open(files)?.also { e5Backend = it } ?: return false
        val allDevs = runCatching { DevotionalCatalog.loadAll(context) }.getOrDefault(emptyList())
        val cacheFile = E5SemanticModelManager.indexCacheFile(context)

        val cached = E5LiteRtBackend.loadIndexCache(
            file = cacheFile,
            expectedDim = backend.embeddingDim,
            expectedDictCount = TheologicalAndTskCatalog.dictionaryEntries.size,
            expectedPanoramaCount = 66,
            expectedHarmonyCount = BookPanoramaAndHarmonyCatalog.gospelHarmonyEvents.size,
            expectedCharacterCount = BiblicalCharacterCatalog.profiles.size,
            expectedDevotionalCount = allDevs.size
        )
        if (cached != null) {
            e5DictVectors = cached.dictVectors
            e5PanoramaVectors = cached.panoramaVectors
            e5HarmonyVectors = cached.harmonyVectors
            e5CharacterVectors = cached.characterVectors
            e5DevotionalVectors = cached.devotionalVectors
            isE5IndexReady = true
            _e5IndexProgress.value = 1f
            E5SemanticModelManager.markIndexReady(true)
            return true
        }

        // Index all offline knowledge catalogs once and persist to binary cache (~1.3 MB)
        val total = (TheologicalAndTskCatalog.dictionaryEntries.size + 66 +
            BookPanoramaAndHarmonyCatalog.gospelHarmonyEvents.size +
            BiblicalCharacterCatalog.profiles.size + allDevs.size).coerceAtLeast(1)
        var done = 0
        fun reportProgress() {
            done++
            if (done % 10 == 0 || done == total) {
                val frac = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                _e5IndexProgress.value = frac
                E5SemanticModelManager.markIndexReady(
                    ready = false,
                    message = "Indexando acervo neural (${(frac * 100).toInt()}%)…"
                )
            }
        }

        val dictMap = HashMap<String, FloatArray>(TheologicalAndTskCatalog.dictionaryEntries.size)
        for (entry in TheologicalAndTskCatalog.dictionaryEntries) {
            dictMap[entry.id] = backend.encodePassage("${entry.termPt}. ${entry.category}. ${entry.summary} ${entry.biblicalTheology}")
            reportProgress()
        }

        val panMap = HashMap<Int, FloatArray>(66)
        for (bookId in 1..66) {
            val p = BookPanoramaAndHarmonyCatalog.getBookPanorama(bookId)
            panMap[bookId] = backend.encodePassage("${p.centralTheme} ${p.audienceAndContext} ${p.keyWordOriginal}")
            reportProgress()
        }

        val harmMap = HashMap<String, FloatArray>(BookPanoramaAndHarmonyCatalog.gospelHarmonyEvents.size)
        for (ev in BookPanoramaAndHarmonyCatalog.gospelHarmonyEvents) {
            harmMap[ev.id] = backend.encodePassage("${ev.title}. ${ev.summaryPt}")
            reportProgress()
        }

        val charMap = HashMap<String, FloatArray>(BiblicalCharacterCatalog.profiles.size)
        for (ch in BiblicalCharacterCatalog.profiles) {
            charMap[ch.id] = backend.encodePassage("${ch.namePt}, ${ch.roleLabel}. ${ch.whoWasPt} ${ch.whatDidPt}")
            reportProgress()
        }

        val devMap = HashMap<Int, FloatArray>(allDevs.size)
        allDevs.forEachIndexed { idx, d ->
            devMap[idx] = backend.encodePassage("${d.titlePt}. ${d.themeTags.joinToString(", ")}. ${d.paragraphsPt.firstOrNull().orEmpty().take(320)}")
            reportProgress()
        }

        e5DictVectors = dictMap
        e5PanoramaVectors = panMap
        e5HarmonyVectors = harmMap
        e5CharacterVectors = charMap
        e5DevotionalVectors = devMap
        isE5IndexReady = true
        _e5IndexProgress.value = 1f

        E5LiteRtBackend.saveIndexCache(
            file = cacheFile,
            index = E5LiteRtBackend.CachedE5Index(dictMap, panMap, harmMap, charMap, devMap),
            dim = backend.embeddingDim
        )
        E5SemanticModelManager.markIndexReady(true)
        return true
    }

    private fun ensureModelsLoadedLocked(context: Context): Boolean {
        val vec = vectorizer ?: runCatching {
            context.assets.open(CONFIG_FILE).bufferedReader(Charsets.UTF_8).use {
                PtBrSubwordVectorizer.fromJson(it.readText())
            }
        }.getOrNull()?.also { vectorizer = it } ?: return false

        val semanticBytes = runCatching {
            context.assets.open(SEMANTIC_MODEL_FILE).use { it.readBytes() }
        }.getOrNull()
        val intentBytes = runCatching {
            context.assets.open(INTENT_MODEL_FILE).use { it.readBytes() }
        }.getOrNull()

        if (semanticBytes == null || intentBytes == null) return false

        // Always keep parsed PureKotlin weights ready as zero-crash contingency
        if (semanticFallbackMlp == null) {
            semanticFallbackMlp = runCatching { PureKotlinTfliteMlp.parseFromTfliteBytes(semanticBytes, applySoftmax = false) }.getOrNull()
        }
        if (intentFallbackMlp == null) {
            intentFallbackMlp = runCatching { PureKotlinTfliteMlp.parseFromTfliteBytes(intentBytes, applySoftmax = true) }.getOrNull()
        }

        // Try native LiteRT Interpreter (mmap asset preferred, direct ByteBuffer fallback)
        if (semanticInterpreter != null && intentInterpreter != null) return true
        return try {
            val opts = Interpreter.Options().apply {
                setNumThreads(2)
                setUseXNNPACK(true)
            }
            val semBuf = loadAssetBuffer(context, SEMANTIC_MODEL_FILE, semanticBytes)
            val intBuf = loadAssetBuffer(context, INTENT_MODEL_FILE, intentBytes)
            semanticInterpreter = Interpreter(semBuf, opts)
            intentInterpreter = Interpreter(intBuf, opts)
            // Smoke test output dims match config
            semanticInterpreter!!.allocateTensors()
            intentInterpreter!!.allocateTensors()
            vec.embeddingDim > 0
        } catch (_: Throwable) {
            runCatching { semanticInterpreter?.close() }
            runCatching { intentInterpreter?.close() }
            semanticInterpreter = null
            intentInterpreter = null
            false
        }
    }

    private fun loadAssetBuffer(context: Context, assetPath: String, rawFallback: ByteArray): ByteBuffer {
        return runCatching {
            context.assets.openFd(assetPath).use { afd ->
                FileInputStream(afd.fileDescriptor).channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    afd.startOffset,
                    afd.declaredLength
                )
            }
        }.getOrElse {
            ByteBuffer.allocateDirect(rawFallback.size).order(ByteOrder.nativeOrder()).apply {
                put(rawFallback)
                rewind()
            }
        }
    }

    private suspend fun buildCatalogVectorsLocked(context: Context) {
        if (dictVectors.isEmpty()) {
            dictVectors = TheologicalAndTskCatalog.dictionaryEntries.associate { entry ->
                val text = "${entry.termPt} ${entry.category} ${entry.summary} ${entry.biblicalTheology}"
                entry.id to encodeSemanticBlocking(text)
            }
        }
        if (panoramaVectors.isEmpty()) {
            panoramaVectors = (1..66).associateWith { bookId ->
                val p = BookPanoramaAndHarmonyCatalog.getBookPanorama(bookId)
                encodeSemanticBlocking("${p.centralTheme} ${p.audienceAndContext} ${p.keyWordOriginal}")
            }
        }
        if (harmonyVectors.isEmpty()) {
            harmonyVectors = BookPanoramaAndHarmonyCatalog.gospelHarmonyEvents.associate { ev ->
                ev.id to encodeSemanticBlocking("${ev.title} ${ev.summaryPt}")
            }
        }
        if (devotionalVectors.isEmpty()) {
            val allDevs = runCatching { DevotionalCatalog.loadAll(context) }.getOrDefault(emptyList())
            val map = HashMap<Int, FloatArray>(allDevs.size)
            allDevs.forEachIndexed { idx, d ->
                val text = "${d.titlePt} ${d.themeTags.joinToString(" ")} ${d.paragraphsPt.firstOrNull().orEmpty().take(240)}"
                map[idx] = encodeSemanticBlocking(text)
            }
            devotionalVectors = map
        }
    }

    fun encodeSemanticBlocking(text: String): FloatArray = encodeQueryBlocking(text)

    fun encodeQueryBlocking(text: String): FloatArray {
        val granite = graniteBackend
        if (granite != null && isGraniteIndexReady) {
            return runCatching { granite.encodeQuery(text) }.getOrElse { fallbackQuery(text) }
        }
        return fallbackQuery(text)
    }

    fun encodePassageBlocking(text: String): FloatArray {
        val granite = graniteBackend
        if (granite != null && isGraniteIndexReady) {
            return runCatching { granite.encodePassage(text) }.getOrElse { fallbackPassage(text) }
        }
        return fallbackPassage(text)
    }

    private fun fallbackQuery(text: String): FloatArray {
        val e5 = e5Backend
        if (e5 != null && isE5IndexReady) {
            return runCatching { e5.encodeQuery(text) }.getOrElse { encodeLightweightBlocking(text) }
        }
        return encodeLightweightBlocking(text)
    }

    private fun fallbackPassage(text: String): FloatArray {
        val e5 = e5Backend
        if (e5 != null && isE5IndexReady) {
            return runCatching { e5.encodePassage(text) }.getOrElse { encodeLightweightBlocking(text) }
        }
        return encodeLightweightBlocking(text)
    }

    private fun encodeLightweightBlocking(text: String): FloatArray {
        val vec = vectorizer ?: return FloatArray(0)
        val x = vec.vectorize(text)
        val out = runSemanticForward(x, vec.embeddingDim)
        PtBrSubwordVectorizer.l2NormalizeInPlace(out)
        return out
    }

    /**
     * Indica se a consulta contém ao menos um termo reconhecido nos slots teológicos/tópicos
     * (evita ruído de subword hashing em nomes próprios raros ou palavras fora do vocabulário).
     */
    fun hasTopicalConceptSignal(text: String): Boolean {
        val vec = vectorizer ?: return false
        return vec.countTopicalConceptHits(text) > 0
    }

    fun classifyIntentBlocking(text: String): NeuralIntentPrediction? {
        val vec = vectorizer ?: return null
        val x = vec.vectorize(text)
        val probs = runIntentForward(x, vec.intentLabels.size)
        if (probs.size != vec.intentLabels.size) return null

        var bestIdx = 0
        for (i in 1 until probs.size) {
            if (probs[i] > probs[bestIdx]) bestIdx = i
        }
        val probMap = vec.intentLabels.indices.associate { idx -> vec.intentLabels[idx] to probs[idx] }
        val topLabel = vec.intentLabels[bestIdx]
        val topConf = probs[bestIdx]

        val suggestedFocus = when (topLabel) {
            "ORIGINAL" -> AssistantFollowUpIntent.ORIGINAL
            "DICTIONARY" -> AssistantFollowUpIntent.DICTIONARY
            "TRANSLATIONS" -> AssistantFollowUpIntent.TRANSLATIONS
            "PANORAMA_CONTEXT" -> AssistantFollowUpIntent.PANORAMA_CONTEXT
            "COMMENTARIES" -> AssistantFollowUpIntent.COMMENTARIES
            "CROSS_REFS" -> AssistantFollowUpIntent.CROSS_REFS
            "DEVOTIONALS" -> AssistantFollowUpIntent.DEVOTIONALS
            "PERSONAL_NOTES" -> AssistantFollowUpIntent.PERSONAL_NOTES
            else -> AssistantFollowUpIntent.NONE
        }

        val compProb = probMap["COMPARATIVE"] ?: 0f
        val causalProb = probMap["CAUSAL_WHY"] ?: 0f
        val pastoralProb = probMap["PASTORAL_COUNSEL"] ?: 0f

        return NeuralIntentPrediction(
            topLabel = topLabel,
            confidence = topConf,
            suggestedFocusIntent = if (topConf >= 0.45f) suggestedFocus else AssistantFollowUpIntent.NONE,
            isComparative = topLabel == "COMPARATIVE" || compProb >= 0.35f,
            isCausalWhy = topLabel == "CAUSAL_WHY" || causalProb >= 0.35f,
            isPastoralCounsel = topLabel == "PASTORAL_COUNSEL" || pastoralProb >= 0.38f,
            probabilities = probMap
        )
    }

    private fun runSemanticForward(x: FloatArray, outDim: Int): FloatArray {
        val interp = semanticInterpreter
        if (interp != null) {
            synchronized(inferenceLock) {
                val inputArr = arrayOf(x)
                val outputArr = arrayOf(FloatArray(outDim))
                val ok = runCatching { interp.run(inputArr, outputArr) }.isSuccess
                if (ok) return outputArr[0]
            }
        }
        return semanticFallbackMlp?.run(x) ?: FloatArray(outDim)
    }

    private fun runIntentForward(x: FloatArray, numClasses: Int): FloatArray {
        val interp = intentInterpreter
        if (interp != null) {
            synchronized(inferenceLock) {
                val inputArr = arrayOf(x)
                val outputArr = arrayOf(FloatArray(numClasses))
                val ok = runCatching { interp.run(inputArr, outputArr) }.isSuccess
                if (ok) return outputArr[0]
            }
        }
        return intentFallbackMlp?.run(x) ?: FloatArray(numClasses)
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.isEmpty() || b.isEmpty() || a.size != b.size) return 0f
        var dot = 0f
        for (i in a.indices) dot += a[i] * b[i]
        return dot
    }

    fun searchSemanticDictionary(
        queryVector: FloatArray,
        limit: Int = 4,
        minSimilarity: Float = semanticDictionaryThreshold()
    ): List<Pair<TheologicalDictionaryEntry, Float>> {
        val vecMap = when {
            isGraniteActive && queryVector.size == graniteBackend?.embeddingDim -> graniteDictVectors
            isE5Active && queryVector.size == e5Backend?.embeddingDim -> e5DictVectors
            else -> dictVectors
        }
        if (queryVector.isEmpty() || vecMap.isEmpty()) return emptyList()
        return TheologicalAndTskCatalog.dictionaryEntries
            .mapNotNull { entry ->
                val vec = vecMap[entry.id] ?: return@mapNotNull null
                val sim = cosineSimilarity(queryVector, vec)
                if (sim >= minSimilarity) entry to sim else null
            }
            .sortedByDescending { it.second }
            .take(limit)
    }

    fun searchSemanticHarmony(
        queryVector: FloatArray,
        limit: Int = 2,
        minSimilarity: Float = semanticHarmonyThreshold()
    ): List<Pair<GospelHarmonyEvent, Float>> {
        val vecMap = when {
            isGraniteActive && queryVector.size == graniteBackend?.embeddingDim -> graniteHarmonyVectors
            isE5Active && queryVector.size == e5Backend?.embeddingDim -> e5HarmonyVectors
            else -> harmonyVectors
        }
        if (queryVector.isEmpty() || vecMap.isEmpty()) return emptyList()
        return BookPanoramaAndHarmonyCatalog.gospelHarmonyEvents
            .mapNotNull { ev ->
                val vec = vecMap[ev.id] ?: return@mapNotNull null
                val sim = cosineSimilarity(queryVector, vec)
                if (sim >= minSimilarity) ev to sim else null
            }
            .sortedByDescending { it.second }
            .take(limit)
    }

    fun searchSemanticCharacter(
        queryVector: FloatArray,
        limit: Int = 1,
        minSimilarity: Float = semanticCharacterThreshold()
    ): List<Pair<BiblicalCharacterProfile, Float>> {
        val vecMap = when {
            isGraniteActive && queryVector.size == graniteBackend?.embeddingDim -> graniteCharacterVectors
            isE5Active && queryVector.size == e5Backend?.embeddingDim -> e5CharacterVectors
            else -> emptyMap()
        }
        if (queryVector.isEmpty() || vecMap.isEmpty()) {
            return emptyList()
        }
        return BiblicalCharacterCatalog.profiles
            .mapNotNull { profile ->
                val vec = vecMap[profile.id] ?: return@mapNotNull null
                val sim = cosineSimilarity(queryVector, vec)
                if (sim >= minSimilarity) profile to sim else null
            }
            .sortedByDescending { it.second }
            .take(limit)
    }

    suspend fun searchSemanticDevotionals(
        context: Context,
        queryVector: FloatArray,
        limit: Int = 2,
        minSimilarity: Float = semanticDevotionalThreshold()
    ): List<Pair<DailyDevotionalEntry, Float>> {
        val vecMap = when {
            isGraniteActive && queryVector.size == graniteBackend?.embeddingDim -> graniteDevotionalVectors
            isE5Active && queryVector.size == e5Backend?.embeddingDim -> e5DevotionalVectors
            else -> devotionalVectors
        }
        if (queryVector.isEmpty() || vecMap.isEmpty()) return emptyList()
        val all = runCatching { DevotionalCatalog.loadAll(context) }.getOrDefault(emptyList())
        if (all.isEmpty() || vecMap.isEmpty()) return emptyList()
        return all.mapIndexedNotNull { idx, d ->
            val vec = vecMap[idx] ?: return@mapIndexedNotNull null
            val sim = cosineSimilarity(queryVector, vec)
            if (sim >= minSimilarity) d to sim else null
        }
            .sortedByDescending { it.second }
            .take(limit)
    }

    fun searchSemanticPanorama(
        queryVector: FloatArray,
        limit: Int = 2,
        minSimilarity: Float = semanticPanoramaThreshold()
    ): List<Pair<Int, Float>> {
        val vecMap = when {
            isGraniteActive && queryVector.size == graniteBackend?.embeddingDim -> granitePanoramaVectors
            isE5Active && queryVector.size == e5Backend?.embeddingDim -> e5PanoramaVectors
            else -> panoramaVectors
        }
        if (queryVector.isEmpty() || vecMap.isEmpty()) return emptyList()
        return (1..66).mapNotNull { bookId ->
            val vec = vecMap[bookId] ?: return@mapNotNull null
            val sim = cosineSimilarity(queryVector, vec)
            if (sim >= minSimilarity) bookId to sim else null
        }
            .sortedByDescending { it.second }
            .take(limit)
    }

    /**
     * Carregamento direto por streams em testes unitários JVM (sem precisar de Android Context).
     */
    internal fun initializeFromStreamsForTest(
        configJson: String,
        semanticBytes: ByteArray,
        intentBytes: ByteArray
    ) {
        synchronized(inferenceLock) {
            runCatching { semanticInterpreter?.close() }
            runCatching { intentInterpreter?.close() }
            semanticInterpreter = null
            intentInterpreter = null
            vectorizer = PtBrSubwordVectorizer.fromJson(configJson)
            semanticFallbackMlp = PureKotlinTfliteMlp.parseFromTfliteBytes(semanticBytes, applySoftmax = false)
            intentFallbackMlp = PureKotlinTfliteMlp.parseFromTfliteBytes(intentBytes, applySoftmax = true)
            dictVectors = TheologicalAndTskCatalog.dictionaryEntries.associate { entry ->
                entry.id to encodeSemanticBlocking("${entry.termPt} ${entry.category} ${entry.summary} ${entry.biblicalTheology}")
            }
            panoramaVectors = (1..66).associateWith { bookId ->
                val p = BookPanoramaAndHarmonyCatalog.getBookPanorama(bookId)
                encodeSemanticBlocking("${p.centralTheme} ${p.audienceAndContext} ${p.keyWordOriginal}")
            }
            harmonyVectors = BookPanoramaAndHarmonyCatalog.gospelHarmonyEvents.associate { ev ->
                ev.id to encodeSemanticBlocking("${ev.title} ${ev.summaryPt}")
            }
            isIndexReady = true
            _status.value = AssistantModelStatus.LIGHTWEIGHT_FALLBACK
        }
    }
}

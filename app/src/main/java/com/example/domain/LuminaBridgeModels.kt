package com.example.domain

import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.OutlineWithTopics
import com.example.ui.viewmodel.BibleReferenceParser
import org.json.JSONArray
import org.json.JSONObject
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LuminaCue(
    val index: Int,
    val label: String,
    val text: String
)

data class LuminaLiveSnapshot(
    val updatedAt: Long = 0L,
    val modeLabel: String = "",
    val title: String = "",
    val subtitle: String = "",
    val activeIndex: Int = 0,
    val currentText: String = "",
    val nextText: String = "",
    val cues: List<LuminaCue> = emptyList(),
    val blackout: Boolean = false,
    val clearText: Boolean = false,
    val logoMode: Boolean = false,
    val canPrev: Boolean = false,
    val canNext: Boolean = false
)

data class LuminaStatusResponse(
    val ok: Boolean,
    val app: String,
    val protocol: String,
    val port: Int,
    val lanUrls: List<String>,
    val operatorConnected: Boolean,
    val translations: List<String>,
    val liveSnapshot: LuminaLiveSnapshot?
)

data class LuminaActionAck(
    val ok: Boolean = true,
    val message: String = "",
    val liveSnapshot: LuminaLiveSnapshot? = null
)

enum class LuminaCommandAction(val wireName: String) {
    NEXT("NEXT"),
    PREV("PREV"),
    JUMP("JUMP"),
    BLACKOUT("TOGGLE_BLACKOUT"),
    CLEAR("TOGGLE_CLEAR"),
    LOGO("TOGGLE_LOGO")
}

data class LuminaVerseCoordinates(
    val bookId: Int,
    val chapter: Int,
    val startVerse: Int,
    val endVerse: Int
)

sealed class LuminaOutlineBlock {
    abstract val kind: String
    abstract val label: String

    data class Cover(
        override val label: String = "Capa da Pregação",
        val headline: String,
        val body: String = ""
    ) : LuminaOutlineBlock() {
        override val kind: String = "cover"
    }

    data class Point(
        override val label: String,
        val headline: String,
        val body: String = "",
        val stageNotes: String = ""
    ) : LuminaOutlineBlock() {
        override val kind: String = "point"
    }

    data class Quote(
        override val label: String = "Frase de Destaque",
        val headline: String,
        val body: String = "",
        val stageNotes: String = ""
    ) : LuminaOutlineBlock() {
        override val kind: String = "quote"
    }

    data class Scripture(
        override val label: String = "Leitura Bíblica",
        val referenceText: String? = null,
        val coordinates: LuminaVerseCoordinates? = null,
        val stageNotes: String = ""
    ) : LuminaOutlineBlock() {
        override val kind: String = "scripture"
    }
}

data class LuminaOutlinePayload(
    val title: String,
    val preacher: String = "",
    val dateLabel: String = "",
    val baseScripture: String = "",
    val translation: String = "NVI",
    val addToService: Boolean = true,
    val projectNow: Boolean = false,
    val references: List<String> = emptyList(),
    val blocks: List<LuminaOutlineBlock> = emptyList()
)

data class LuminaProjectVersePayload(
    val reference: String? = null,
    val bookId: Int? = null,
    val chapter: Int? = null,
    val startVerse: Int? = null,
    val endVerse: Int? = null,
    val translation: String = "NVI",
    val text: String? = null,
    val nextPreview: String? = null
)

data class LuminaProjectSlidePayload(
    val outlineTitle: String,
    val preacher: String = "",
    val blockKind: String = "point",
    val label: String = "",
    val headline: String,
    val body: String = "",
    val stageNotes: String = "",
    val nextPreview: String = ""
)

data class LuminaDiscoveredHost(
    val serviceName: String,
    val baseUrl: String,
    val source: String = "Wi-Fi",
    val pairingRequired: Boolean = true,
    val authorized: Boolean = false,
    val translations: List<String> = emptyList()
)

data class LuminaDiscoverResponse(
    val ok: Boolean,
    val app: String = "Lumina Worship",
    val pairingRequired: Boolean = true,
    val authorized: Boolean = false,
    val port: Int = LuminaBridgeProtocol.DEFAULT_WINDOWS_PORT,
    val discoveryUdpPort: Int = LuminaBridgeProtocol.DEFAULT_UDP_DISCOVERY_PORT,
    val lanUrls: List<String> = emptyList(),
    val translations: List<String> = emptyList()
)

enum class LuminaPairStatus {
    PENDING,
    APPROVED,
    REJECTED,
    EXPIRED;

    companion object {
        fun fromWire(raw: String?): LuminaPairStatus {
            return when (raw?.trim()?.lowercase(Locale.ROOT)) {
                "approved", "authorized", "accepted" -> APPROVED
                "rejected", "denied", "revoked", "refused" -> REJECTED
                "expired", "timeout" -> EXPIRED
                else -> PENDING
            }
        }
    }
}

data class LuminaPairResponse(
    val ok: Boolean = true,
    val requestId: String = "",
    val status: LuminaPairStatus = LuminaPairStatus.PENDING,
    val token: String = "",
    val message: String = ""
)

object LuminaBridgeProtocol {
    const val EXPECTED_PROTOCOL = "emet-bridge-v1"
    const val DEFAULT_WINDOWS_PORT = 3791
    const val DEFAULT_WEB_DEV_PORT = 3000
    const val DEFAULT_UDP_DISCOVERY_PORT = 37920
    const val UDP_DISCOVERY_MESSAGE = "LUMINA_DISCOVER"
    const val PAIR_POLL_INTERVAL_MS = 1500L

    val SUPPORTED_TRANSLATIONS = listOf(
        "NVI", "ARA", "NTLH", "ACF", "ARC", "NVT", "NAA",
        "KJA", "A21", "NBV", "VFL", "MSG", "TB", "OL", "CNBB"
    )
    private val SUPPORTED_TRANSLATION_SET = SUPPORTED_TRANSLATIONS.toSet()

    private val SAFE_REQUEST_ID_REGEX = Regex("^[A-Za-z0-9._-]{1,128}$")

    fun normalizeAndValidateBaseUrl(rawInput: String): Result<String> = runCatching {
        val trimmed = rawInput.trim().trimEnd('/')
        require(trimmed.isNotBlank()) {
            "Informe o endereço IP e a porta do Lumina Worship (ex.: http://192.168.1.50:3791)."
        }

        val withScheme = if (trimmed.contains("://")) trimmed else "http://$trimmed"
        val uri = URI(withScheme)
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        require(scheme == "http" || scheme == "https") {
            "Use http:// para rede Wi-Fi local ou https://."
        }
        require(uri.rawUserInfo.isNullOrEmpty()) {
            "Credenciais embutidas na URL não são permitidas."
        }
        require(uri.rawQuery.isNullOrEmpty() && uri.rawFragment.isNullOrEmpty()) {
            "Informe apenas o endereço base do Lumina (sem parâmetros de consulta)."
        }

        val host = uri.host?.trim().orEmpty()
        require(host.isNotBlank()) {
            "Endereço IP ou hostname inválido. Confira na aba \"Esboço Emet\" do Lumina."
        }

        if (scheme == "http") {
            require(isPrivateOrLocalHost(host)) {
                "Por segurança, conexões HTTP sem TLS são aceitas apenas na rede Wi-Fi local (192.168.x.x, 10.x.x.x, 172.16-31.x.x ou .local)."
            }
        }

        val explicitPort = uri.port
        val resolvedPort = when {
            explicitPort in 1..65535 -> explicitPort
            explicitPort == -1 && scheme == "http" -> DEFAULT_WINDOWS_PORT
            else -> explicitPort
        }

        val baseAuthority = if (resolvedPort > 0) {
            if (host.contains(":") && !host.startsWith("[")) "[$host]:$resolvedPort" else "$host:$resolvedPort"
        } else {
            if (host.contains(":") && !host.startsWith("[")) "[$host]" else host
        }
        val cleanPath = uri.rawPath?.trimEnd('/').orEmpty()
        "$scheme://$baseAuthority$cleanPath"
    }

    fun isPrivateOrLocalHost(host: String): Boolean {
        val clean = host.trim().lowercase(Locale.ROOT).removeSurrounding("[", "]")
        if (clean.isEmpty()) return false
        if (clean == "localhost" || clean == "127.0.0.1" || clean == "::1") return true
        if (clean.endsWith(".local") || clean.endsWith(".lan")) return true

        val ipv4Parts = clean.split('.')
        if (ipv4Parts.size == 4 && ipv4Parts.all { it.isNotEmpty() && it.all(Char::isDigit) }) {
            val octets = ipv4Parts.mapNotNull { part -> part.toIntOrNull()?.takeIf { it in 0..255 } }
            if (octets.size != 4) return false
            val (a, b, _, _) = octets
            // Block 0.0.0.0/8, link-local/metadata 169.254.0.0/16 (incl. 169.254.169.254), multicast/reserved
            if (a == 0 || (a == 169 && b == 254) || a >= 224) return false
            return a == 10 ||
                (a == 192 && b == 168) ||
                (a == 172 && b in 16..31) ||
                a == 127
        }

        if (clean.contains(':')) {
            return runCatching {
                isSafeLanAddress(InetAddress.getByName(clean))
            }.getOrDefault(false)
        }

        return false
    }

    fun isSafeLanAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress || address.isLinkLocalAddress || address.isMulticastAddress) {
            return false
        }
        if (address.isLoopbackAddress) return true

        val bytes = address.address
        return when (address) {
            is Inet4Address -> {
                val b0 = bytes[0].toInt() and 0xFF
                val b1 = bytes[1].toInt() and 0xFF
                if (b0 == 0 || (b0 == 169 && b1 == 254) || b0 >= 224) return false
                b0 == 10 || (b0 == 192 && b1 == 168) || (b0 == 172 && b1 in 16..31) || b0 == 127
            }
            is java.net.Inet6Address -> {
                val b0 = bytes[0].toInt() and 0xFF
                // Unique Local Addresses fc00::/7
                if ((b0 and 0xFE) == 0xFC) return true
                // IPv4-mapped IPv6 ::ffff:a.b.c.d -> evaluate embedded IPv4
                val isV4Mapped = (0 until 10).all { bytes[it].toInt() == 0 } &&
                    (bytes[10].toInt() and 0xFF) == 0xFF &&
                    (bytes[11].toInt() and 0xFF) == 0xFF
                if (isV4Mapped) {
                    val v4 = InetAddress.getByAddress(bytes.copyOfRange(12, 16))
                    return isSafeLanAddress(v4)
                }
                false
            }
            else -> false
        }
    }

    fun sanitizePairRequestId(raw: String): String? {
        val clean = raw.trim()
        return clean.takeIf { SAFE_REQUEST_ID_REGEX.matches(it) }
    }

    fun switchPort(rawUrl: String, newPort: Int): String {
        val normalized = normalizeAndValidateBaseUrl(rawUrl).getOrElse {
            return "http://192.168.1.50:$newPort"
        }
        val uri = URI(normalized)
        val scheme = uri.scheme ?: "http"
        val host = uri.host ?: return "http://192.168.1.50:$newPort"
        val formattedHost = if (host.contains(":") && !host.startsWith("[")) "[$host]" else host
        return "$scheme://$formattedHost:$newPort"
    }

    fun normalizeTranslationCode(
        rawCodeOrId: String?,
        supportedByServer: Collection<String> = SUPPORTED_TRANSLATIONS
    ): String {
        val raw = rawCodeOrId?.trim()?.uppercase(Locale.ROOT).orEmpty()
        val allowed = if (supportedByServer.isNotEmpty()) {
            supportedByServer.map { it.uppercase(Locale.ROOT) }.toSet()
        } else {
            SUPPORTED_TRANSLATION_SET
        }
        if (raw in allowed) return raw
        val mapped = when (raw) {
            "KJF", "KING JAMES FIEL", "BLIVRE", "JFAA" -> "ACF"
            "KING JAMES ATUALIZADA" -> "KJA"
            "AA", "ALMEIDA ATUALIZADA" -> "ARA"
            "ALMEIDA CORRIGIDA" -> "ARC"
            "NOVA VERSAO INTERNACIONAL" -> "NVI"
            "NOVA VERSAO TRANSFORMADORA" -> "NVT"
            "NOVA ALMEIDA ATUALIZADA" -> "NAA"
            "AS21", "ALMEIDA SECULO 21" -> "A21"
            "NOVA BIBLIA VIVA" -> "NBV"
            "VERSAO FACIL DE LER" -> "VFL"
            "A MENSAGEM" -> "MSG"
            "TRADUCAO BRASILEIRA" -> "TB"
            "O LIVRO" -> "OL"
            else -> "NVI"
        }
        return if (mapped in allowed) mapped else (allowed.firstOrNull() ?: "NVI")
    }

    fun parseDiscoverJson(rawJson: String): LuminaDiscoverResponse {
        val root = JSONObject(rawJson)
        val lanUrls = mutableListOf<String>()
        root.optJSONArray("lanUrls")?.let { arr ->
            for (i in 0 until arr.length()) {
                val u = arr.optString(i).trim()
                if (u.isNotBlank()) lanUrls.add(u)
            }
        }
        val translations = mutableListOf<String>()
        root.optJSONArray("translations")?.let { arr ->
            for (i in 0 until arr.length()) {
                val t = arr.optString(i).trim()
                if (t.isNotBlank()) translations.add(t)
            }
        }
        return LuminaDiscoverResponse(
            ok = root.optBoolean("ok", false),
            app = root.optString("app", "Lumina Worship").ifBlank { "Lumina Worship" },
            pairingRequired = root.optBoolean("pairingRequired", true),
            authorized = root.optBoolean("authorized", false),
            port = root.optInt("port", DEFAULT_WINDOWS_PORT),
            discoveryUdpPort = root.optInt("discoveryUdpPort", DEFAULT_UDP_DISCOVERY_PORT),
            lanUrls = lanUrls,
            translations = translations
        )
    }

    fun parseUdpDiscoveryJson(rawJson: String, senderHost: String? = null): List<LuminaDiscoveredHost> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        if (root.has("ok") && !root.optBoolean("ok", true)) return emptyList()

        val appName = root.optString("app", "Lumina Worship").ifBlank { "Lumina Worship" }
        val port = root.optInt("port", DEFAULT_WINDOWS_PORT).takeIf { it in 1..65535 } ?: DEFAULT_WINDOWS_PORT
        val pairingRequired = root.optBoolean("pairingRequired", true)
        val authorized = root.optBoolean("authorized", false)
        val translations = mutableListOf<String>()
        root.optJSONArray("translations")?.let { arr ->
            for (i in 0 until arr.length()) {
                val t = arr.optString(i).trim()
                if (t.isNotBlank()) translations.add(t)
            }
        }

        val urls = linkedSetOf<String>()
        root.optJSONArray("lanUrls")?.let { arr ->
            for (i in 0 until arr.length()) {
                val raw = arr.optString(i).trim()
                if (raw.isNotBlank()) {
                    normalizeAndValidateBaseUrl(raw).onSuccess { urls.add(it) }
                }
            }
        }
        if (urls.isEmpty() && !senderHost.isNullOrBlank()) {
            normalizeAndValidateBaseUrl("http://$senderHost:$port").onSuccess { urls.add(it) }
        }
        return urls.map { cleanUrl ->
            LuminaDiscoveredHost(
                serviceName = appName,
                baseUrl = cleanUrl,
                source = "UDP",
                pairingRequired = pairingRequired,
                authorized = authorized,
                translations = translations
            )
        }
    }

    fun serializePairRequestPayload(clientId: String, deviceName: String): JSONObject {
        return JSONObject().apply {
            put("clientId", clientId.trim())
            put("deviceName", deviceName.trim().ifBlank { "Emet - Pregador" })
        }
    }

    fun parsePairResponseJson(rawJson: String): LuminaPairResponse {
        val root = JSONObject(rawJson)
        val statusStr = root.optString("status", if (root.optString("token").isNotBlank()) "approved" else "pending")
        return LuminaPairResponse(
            ok = root.optBoolean("ok", true),
            requestId = root.optString("requestId", root.optString("id", "")),
            status = LuminaPairStatus.fromWire(statusStr),
            token = root.optString("token", ""),
            message = root.optString("message", root.optString("error", ""))
        )
    }

    fun buildSubnetCandidateIps(detectedSubnetPrefix: String?): List<String> {
        val ordered = linkedSetOf<String>()
        ordered.add("127.0.0.1")

        val cleanDetected = detectedSubnetPrefix?.trim()?.let { prefix ->
            if (prefix.endsWith('.')) prefix else "$prefix."
        }
        val subnetPrefixes = linkedSetOf<String>().apply {
            if (!cleanDetected.isNullOrBlank() && cleanDetected.count { it == '.' } == 3) {
                add(cleanDetected)
            }
            add("192.168.1.")
            add("192.168.0.")
            add("10.0.0.")
        }
        subnetPrefixes.forEach { prefix ->
            for (host in 1..254) {
                ordered.add("$prefix$host")
            }
        }
        return ordered.toList()
    }

    fun parseStatusJson(rawJson: String): LuminaStatusResponse {
        val root = JSONObject(rawJson)
        val ok = root.optBoolean("ok", false)
        val app = root.optString("app", "Lumina Worship")
        val protocol = root.optString("protocol", "")
        val port = root.optInt("port", DEFAULT_WINDOWS_PORT)
        val lanUrls = mutableListOf<String>()
        root.optJSONArray("lanUrls")?.let { arr ->
            for (i in 0 until arr.length()) {
                val u = arr.optString(i).trim()
                if (u.isNotBlank()) lanUrls.add(u)
            }
        }
        val operatorConnected = root.optBoolean("operatorConnected", false)
        val translations = mutableListOf<String>()
        root.optJSONArray("translations")?.let { arr ->
            for (i in 0 until arr.length()) {
                val t = arr.optString(i).trim()
                if (t.isNotBlank()) translations.add(t)
            }
        }
        val snapshotObj = root.optJSONObject("liveSnapshot")
        val liveSnapshot = snapshotObj?.let(::parseLiveSnapshotJson)
        return LuminaStatusResponse(
            ok = ok,
            app = app,
            protocol = protocol,
            port = port,
            lanUrls = lanUrls,
            operatorConnected = operatorConnected,
            translations = translations,
            liveSnapshot = liveSnapshot
        )
    }

    fun parseLiveSnapshotJson(obj: JSONObject): LuminaLiveSnapshot {
        val cues = mutableListOf<LuminaCue>()
        obj.optJSONArray("cues")?.let { arr ->
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                cues.add(
                    LuminaCue(
                        index = item.optInt("index", i),
                        label = item.optString("label", String.format(Locale.ROOT, "%02d", i + 1)),
                        text = item.optString("text", "")
                    )
                )
            }
        }
        return LuminaLiveSnapshot(
            updatedAt = obj.optLong("updatedAt", 0L),
            modeLabel = obj.optString("modeLabel", ""),
            title = obj.optString("title", ""),
            subtitle = obj.optString("subtitle", ""),
            activeIndex = obj.optInt("activeIndex", 0),
            currentText = obj.optString("currentText", ""),
            nextText = obj.optString("nextText", ""),
            cues = cues,
            blackout = obj.optBoolean("blackout", false),
            clearText = obj.optBoolean("clearText", false),
            logoMode = obj.optBoolean("logoMode", false),
            canPrev = obj.optBoolean("canPrev", false),
            canNext = obj.optBoolean("canNext", false)
        )
    }

    fun parseActionAckJson(rawJson: String): LuminaActionAck {
        if (rawJson.isBlank()) return LuminaActionAck(ok = true)
        val root = JSONObject(rawJson)
        val snapshot = root.optJSONObject("liveSnapshot")?.let(::parseLiveSnapshotJson)
        return LuminaActionAck(
            ok = root.optBoolean("ok", true),
            message = root.optString("message", root.optString("error", "")),
            liveSnapshot = snapshot
        )
    }

    fun serializeOutlinePayload(payload: LuminaOutlinePayload): JSONObject {
        return JSONObject().apply {
            put("title", payload.title)
            if (payload.preacher.isNotBlank()) put("preacher", payload.preacher)
            if (payload.dateLabel.isNotBlank()) put("dateLabel", payload.dateLabel)
            if (payload.baseScripture.isNotBlank()) put("baseScripture", payload.baseScripture)
            put("translation", payload.translation)
            put("addToService", payload.addToService)
            put("projectCoverNow", payload.projectNow)
            put("projectNow", payload.projectNow)
            if (payload.references.isNotEmpty()) {
                put("references", JSONArray(payload.references))
            }
            val blocksArr = JSONArray()
            payload.blocks.forEach { block ->
                blocksArr.put(serializeBlock(block))
            }
            put("blocks", blocksArr)
        }
    }

    private fun serializeBlock(block: LuminaOutlineBlock): JSONObject {
        return JSONObject().apply {
            put("kind", block.kind)
            put("label", block.label)
            when (block) {
                is LuminaOutlineBlock.Cover -> {
                    put("headline", block.headline)
                    if (block.body.isNotBlank()) put("body", block.body)
                }
                is LuminaOutlineBlock.Point -> {
                    put("headline", block.headline)
                    if (block.body.isNotBlank()) put("body", block.body)
                    if (block.stageNotes.isNotBlank()) put("stageNotes", block.stageNotes)
                }
                is LuminaOutlineBlock.Quote -> {
                    put("headline", block.headline)
                    if (block.body.isNotBlank()) put("body", block.body)
                    if (block.stageNotes.isNotBlank()) put("stageNotes", block.stageNotes)
                }
                is LuminaOutlineBlock.Scripture -> {
                    val coords = block.coordinates
                    if (coords != null) {
                        put(
                            "reference",
                            JSONObject().apply {
                                put("bookId", coords.bookId)
                                put("chapter", coords.chapter)
                                put("startVerse", coords.startVerse)
                                put("endVerse", coords.endVerse)
                            }
                        )
                    } else if (!block.referenceText.isNullOrBlank()) {
                        put("reference", block.referenceText)
                    }
                    if (block.stageNotes.isNotBlank()) put("stageNotes", block.stageNotes)
                }
            }
        }
    }

    fun serializeProjectVersePayload(payload: LuminaProjectVersePayload): JSONObject {
        return JSONObject().apply {
            if (!payload.reference.isNullOrBlank() && payload.bookId == null) {
                put("reference", payload.reference)
            } else {
                payload.bookId?.let { put("bookId", it) }
                payload.chapter?.let { put("chapter", it) }
                payload.startVerse?.let { put("startVerse", it) }
                payload.endVerse?.let { put("endVerse", it) }
                if (!payload.reference.isNullOrBlank()) {
                    put("reference", payload.reference)
                }
            }
            put("translation", payload.translation)
            if (!payload.text.isNullOrBlank()) put("text", payload.text)
            if (!payload.nextPreview.isNullOrBlank()) put("nextPreview", payload.nextPreview)
        }
    }

    fun serializeProjectSlidePayload(payload: LuminaProjectSlidePayload): JSONObject {
        return JSONObject().apply {
            put("outlineTitle", payload.outlineTitle)
            if (payload.preacher.isNotBlank()) put("preacher", payload.preacher)
            put("blockKind", payload.blockKind)
            if (payload.label.isNotBlank()) put("label", payload.label)
            put("headline", payload.headline)
            if (payload.body.isNotBlank()) put("body", payload.body)
            if (payload.stageNotes.isNotBlank()) put("stageNotes", payload.stageNotes)
            if (payload.nextPreview.isNotBlank()) put("nextPreview", payload.nextPreview)
        }
    }

    fun serializeCommandPayload(action: LuminaCommandAction, jumpIndex: Int? = null): JSONObject {
        return JSONObject().apply {
            put("action", action.wireName)
            if (action == LuminaCommandAction.JUMP && jumpIndex != null) {
                put("index", jumpIndex)
            }
        }
    }
}

object LuminaOutlineMapper {

    private val STAGE_NOTE_LINE_REGEX = Regex(
        """^(?:\[\s*palco\s*]|palco\s*:|notas?\s+d[eo]\s+palco\s*:|notas?\s+d[eo]\s+pregador\s*:)\s*(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val QUOTE_PREFIX_REGEX = Regex(
        """^(?:>|citação\s*:|citacao\s*:|destaque\s*:|frase\s*:)\s*(.+)$""",
        RegexOption.IGNORE_CASE
    )

    data class ParsedSlideText(
        val publicBody: String,
        val stageNotes: String,
        val quotes: List<String>
    )

    fun extractStageAndQuotes(rawRich: String): ParsedSlideText {
        if (rawRich.isBlank()) return ParsedSlideText("", "", emptyList())
        val publicLines = mutableListOf<String>()
        val stageLines = mutableListOf<String>()
        val quotes = mutableListOf<String>()

        for (rawLine in rawRich.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                if (publicLines.lastOrNull()?.isNotEmpty() == true) {
                    publicLines.add("")
                }
                continue
            }

            val stageMatch = STAGE_NOTE_LINE_REGEX.find(trimmed)
            if (stageMatch != null) {
                val note = RichTextEngine.stripMarkupForPlainText(stageMatch.groupValues[1]).trim()
                if (note.isNotBlank()) stageLines.add(note)
                continue
            }

            val quoteMatch = QUOTE_PREFIX_REGEX.find(trimmed)
            if (quoteMatch != null) {
                val cleanQuote = RichTextEngine.stripMarkupForPlainText(quoteMatch.groupValues[1])
                    .trim()
                    .trim('"', '“', '”')
                if (cleanQuote.isNotBlank()) {
                    quotes.add(cleanQuote)
                    publicLines.add("\"$cleanQuote\"")
                }
                continue
            }

            val stripped = RichTextEngine.stripMarkupForPlainText(trimmed).trim()
            if (stripped.isNotBlank()) {
                publicLines.add(stripped)
            }
        }

        return ParsedSlideText(
            publicBody = publicLines.joinToString("\n").trim(),
            stageNotes = stageLines.joinToString("\n").trim(),
            quotes = quotes.distinct()
        )
    }

    fun formatReadableReference(
        rawCode: String,
        booksById: Map<Int, BibleBook>
    ): Pair<String, LuminaVerseCoordinates?>? {
        val parsed = LexicalDiffEngine.parseOutlineReference(rawCode)
        if (parsed != null) {
            val bookName = booksById[parsed.bookId]?.name ?: return null
            val coords = LuminaVerseCoordinates(
                bookId = parsed.bookId,
                chapter = parsed.chapter,
                startVerse = parsed.verse,
                endVerse = parsed.verse
            )
            return "$bookName ${parsed.chapter}:${parsed.verse}" to coords
        }

        val spec = BibleReferenceParser.parseBasePassageSpec(rawCode, booksById.values.toList())
        if (spec != null) {
            val coords = spec.startVerse?.let { start ->
                LuminaVerseCoordinates(
                    bookId = spec.book.id,
                    chapter = spec.chapter,
                    startVerse = start,
                    endVerse = (spec.endVerse ?: start).coerceAtLeast(start)
                )
            }
            val label = when {
                coords != null && coords.endVerse > coords.startVerse ->
                    "${spec.book.name} ${spec.chapter}:${coords.startVerse}-${coords.endVerse}"
                coords != null ->
                    "${spec.book.name} ${spec.chapter}:${coords.startVerse}"
                else -> "${spec.book.name} ${spec.chapter}"
            }
            return label to coords
        }

        return null
    }

    fun buildOutlinePayload(
        outlineWithTopics: OutlineWithTopics,
        booksById: Map<Int, BibleBook>,
        translationsById: Map<String, BibleTranslation>,
        preacherName: String = "",
        supportedTranslations: Collection<String> = LuminaBridgeProtocol.SUPPORTED_TRANSLATIONS,
        projectNow: Boolean = false
    ): LuminaOutlinePayload {
        val outline = outlineWithTopics.outline
        val title = outline.title.trim().ifBlank { "Esboço Emet" }
        val cleanPreacher = preacherName.trim()
        val transShort = translationsById[outline.defaultTranslationId]?.shortName
            ?: outline.defaultTranslationId
        val luminaTrans = LuminaBridgeProtocol.normalizeTranslationCode(transShort, supportedTranslations)
        val dateFormatted = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
            .format(Date(outline.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()))

        val baseRefTrimmed = outline.baseReference.trim()
        val allRefs = linkedSetOf<String>()
        if (baseRefTrimmed.isNotBlank()) {
            val formattedBase = formatReadableReference(baseRefTrimmed, booksById)?.first ?: baseRefTrimmed
            allRefs.add(formattedBase)
        }

        val blocks = mutableListOf<LuminaOutlineBlock>()

        // 1. Cover block
        val coverMetaParts = listOfNotNull(
            baseRefTrimmed.takeIf { it.isNotBlank() },
            cleanPreacher.takeIf { it.isNotBlank() }
        )
        blocks.add(
            LuminaOutlineBlock.Cover(
                label = "Capa da Pregação",
                headline = title,
                body = coverMetaParts.joinToString(" · ")
                    .ifBlank { outline.subtitle.trim().ifBlank { outline.category } }
            )
        )

        // 2. Base scripture reading (if parseable to coordinates)
        if (baseRefTrimmed.isNotBlank()) {
            val parsedBase = formatReadableReference(baseRefTrimmed, booksById)
            if (parsedBase?.second != null) {
                blocks.add(
                    LuminaOutlineBlock.Scripture(
                        label = "Texto Base",
                        referenceText = parsedBase.first,
                        coordinates = parsedBase.second,
                        stageNotes = if (outline.subtitle.isNotBlank()) outline.subtitle.trim() else ""
                    )
                )
            }
        }

        // 3. Introduction
        val parsedIntro = extractStageAndQuotes(outline.introductionRich)
        if (parsedIntro.publicBody.isNotBlank() || parsedIntro.stageNotes.isNotBlank()) {
            blocks.add(
                LuminaOutlineBlock.Point(
                    label = "Introdução",
                    headline = "Introdução",
                    body = parsedIntro.publicBody,
                    stageNotes = parsedIntro.stageNotes
                )
            )
            parsedIntro.quotes.forEach { quoteText ->
                blocks.add(
                    LuminaOutlineBlock.Quote(
                        label = "Destaque · Introdução",
                        headline = quoteText,
                        body = title
                    )
                )
            }
        }

        // 4. Development Topics / Campaign Days
        val sortedTopics = outlineWithTopics.sortedTopics
        sortedTopics.forEachIndexed { idx, topic ->
            val pointNum = String.format(Locale.ROOT, "%02d", idx + 1)
            val pointLabel = topic.dayLabel.trim().ifBlank { "Ponto $pointNum" }
            val topicHeadline = topic.title.trim().ifBlank { "Tópico ${idx + 1}" }
            val parsedTopic = extractStageAndQuotes(topic.bodyRich)
            val rosterStageLine = listOfNotNull(
                topic.scheduledDateLabel.trim().takeIf { it.isNotBlank() },
                topic.ministerName.trim().takeIf { it.isNotBlank() }?.let { "Ministrante: $it" }
            ).joinToString(" · ")
            val combinedStageNotes = listOf(rosterStageLine, parsedTopic.stageNotes)
                .filter { it.isNotBlank() }
                .joinToString("\n")

            blocks.add(
                LuminaOutlineBlock.Point(
                    label = pointLabel,
                    headline = topicHeadline,
                    body = parsedTopic.publicBody,
                    stageNotes = combinedStageNotes
                )
            )

            parsedTopic.quotes.forEach { quoteText ->
                blocks.add(
                    LuminaOutlineBlock.Quote(
                        label = "Frase de Destaque",
                        headline = quoteText,
                        body = topicHeadline
                    )
                )
            }

            topic.linkedReferences.split(";")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .forEach { rawRef ->
                    val resolved = formatReadableReference(rawRef, booksById)
                    if (resolved != null) {
                        allRefs.add(resolved.first)
                        blocks.add(
                            LuminaOutlineBlock.Scripture(
                                label = "Leitura · $pointLabel",
                                referenceText = resolved.first,
                                coordinates = resolved.second,
                                stageNotes = topicHeadline
                            )
                        )
                    }
                }
        }

        // 5. Conclusion
        val parsedConclusion = extractStageAndQuotes(outline.conclusionRich)
        if (parsedConclusion.publicBody.isNotBlank() || parsedConclusion.stageNotes.isNotBlank()) {
            blocks.add(
                LuminaOutlineBlock.Point(
                    label = "Conclusão",
                    headline = "Conclusão e Aplicação",
                    body = parsedConclusion.publicBody,
                    stageNotes = parsedConclusion.stageNotes
                )
            )
            parsedConclusion.quotes.forEach { quoteText ->
                blocks.add(
                    LuminaOutlineBlock.Quote(
                        label = "Apelo Final",
                        headline = quoteText,
                        body = cleanPreacher.ifBlank { title }
                    )
                )
            }
        }

        // 6. Support tray scriptures & quotes
        outlineWithTopics.sortedTrayItems.forEach { item ->
            if (item.bookId in 1..66 && item.chapter > 0 && item.verseStart > 0 &&
                !item.referenceLabel.startsWith("Comparativo Strong") &&
                !item.referenceLabel.startsWith("Dicionário:")
            ) {
                val endV = item.verseEnd.coerceAtLeast(item.verseStart)
                val bookName = booksById[item.bookId]?.name
                val readableRef = if (bookName != null) {
                    if (endV > item.verseStart) "$bookName ${item.chapter}:${item.verseStart}-$endV"
                    else "$bookName ${item.chapter}:${item.verseStart}"
                } else {
                    item.referenceLabel
                }
                allRefs.add(readableRef)
                blocks.add(
                    LuminaOutlineBlock.Scripture(
                        label = "Versículo de Apoio",
                        referenceText = readableRef,
                        coordinates = LuminaVerseCoordinates(
                            bookId = item.bookId,
                            chapter = item.chapter,
                            startVerse = item.verseStart,
                            endVerse = endV
                        )
                    )
                )
            } else if (item.verseText.isNotBlank()) {
                val cleanBody = RichTextEngine.stripMarkupForPlainText(item.verseText).trim()
                if (cleanBody.isNotBlank()) {
                    blocks.add(
                        LuminaOutlineBlock.Quote(
                            label = item.referenceLabel.ifBlank { "Apoio Teológico" },
                            headline = cleanBody.take(260),
                            body = item.strongCode.orEmpty()
                        )
                    )
                }
            }
        }

        return LuminaOutlinePayload(
            title = title,
            preacher = cleanPreacher,
            dateLabel = dateFormatted,
            baseScripture = allRefs.firstOrNull() ?: baseRefTrimmed,
            translation = luminaTrans,
            addToService = true,
            projectNow = projectNow,
            references = allRefs.toList(),
            blocks = blocks
        )
    }
}

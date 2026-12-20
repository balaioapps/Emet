package com.example.domain

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody
import java.io.IOException
import java.net.ConnectException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Collections
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

class LuminaUnauthorizedException(message: String) : IOException(message)

class LuminaForbiddenRejectedException(message: String) : IOException(message)

class LuminaBridgeClient internal constructor(
    private val httpClientOverride: OkHttpClient? = null,
    private val scanHttpClientOverride: OkHttpClient? = null
) {

    constructor() : this(null, null)

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val maxJsonResponseBytes = 2L * 1024 * 1024 // 2 MB cap on LAN JSON payloads

    private val lanEnforcingInterceptor = Interceptor { chain ->
        val req = chain.request()
        if (!req.isHttps) {
            val host = req.url.host
            val resolved = Dns.SYSTEM.lookup(host)
            if (resolved.isEmpty() || resolved.any { !LuminaBridgeProtocol.isSafeLanAddress(it) }) {
                throw IOException("Endereço resolvido fora da rede local Wi-Fi permitida.")
            }
        }
        val response = chain.proceed(req)
        if (response.isRedirect) {
            response.close()
            throw IOException("Redirecionamentos HTTP não são permitidos na ponte Lumina.")
        }
        response
    }

    private val httpClient: OkHttpClient by lazy {
        httpClientOverride ?: OkHttpClient.Builder()
            .connectTimeout(2500, TimeUnit.MILLISECONDS)
            .readTimeout(4500, TimeUnit.MILLISECONDS)
            .writeTimeout(4500, TimeUnit.MILLISECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .addInterceptor(lanEnforcingInterceptor)
            .build()
    }

    // Fast parallel subnet discovery client (~700ms per batch of 20 IPs)
    private val scanHttpClient: OkHttpClient by lazy {
        scanHttpClientOverride ?: OkHttpClient.Builder()
            .connectTimeout(700, TimeUnit.MILLISECONDS)
            .readTimeout(700, TimeUnit.MILLISECONDS)
            .writeTimeout(700, TimeUnit.MILLISECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .addInterceptor(lanEnforcingInterceptor)
            .build()
    }

    suspend fun discover(
        rawBaseUrl: String,
        authToken: String? = null
    ): Result<LuminaDiscoverResponse> = withContext(Dispatchers.IO) {
        val validatedUrl = LuminaBridgeProtocol.normalizeAndValidateBaseUrl(rawBaseUrl)
            .getOrElse { return@withContext Result.failure(it) }

        val requestBuilder = Request.Builder()
            .url("$validatedUrl/api/emet/discover")
            .get()
            .header("Accept", "application/json")
        authToken?.trim()?.takeIf { it.isNotBlank() }?.let { token ->
            requestBuilder.header("Authorization", "Bearer $token")
        }

        executeRequest(requestBuilder.build(), validatedUrl) { body ->
            val info = LuminaBridgeProtocol.parseDiscoverJson(body)
            if (!info.ok) {
                error("O servidor não confirmou compatibilidade com o protocolo Emet.")
            }
            info
        }
    }

    suspend fun probeDiscoverHost(
        baseUrl: String,
        authToken: String? = null
    ): LuminaDiscoverResponse? = withContext(Dispatchers.IO) {
        runCatching {
            val validatedUrl = LuminaBridgeProtocol.normalizeAndValidateBaseUrl(baseUrl).getOrNull()
                ?: return@withContext null
            val requestBuilder = Request.Builder()
                .url("$validatedUrl/api/emet/discover")
                .get()
                .header("Accept", "application/json")
            authToken?.trim()?.takeIf { it.isNotBlank() }?.let { token ->
                requestBuilder.header("Authorization", "Bearer $token")
            }
            scanHttpClient.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = readBoundedBody(response.body)
                if (body.isBlank()) return@use null
                val parsed = LuminaBridgeProtocol.parseDiscoverJson(body)
                if (parsed.ok) parsed else null
            }
        }.getOrNull()
    }

    suspend fun requestPairing(
        rawBaseUrl: String,
        clientId: String,
        deviceName: String
    ): Result<LuminaPairResponse> = withContext(Dispatchers.IO) {
        val validatedUrl = LuminaBridgeProtocol.normalizeAndValidateBaseUrl(rawBaseUrl)
            .getOrElse { return@withContext Result.failure(it) }

        val json = LuminaBridgeProtocol.serializePairRequestPayload(clientId, deviceName)
        val request = Request.Builder()
            .url("$validatedUrl/api/emet/pair")
            .post(json.toString().toRequestBody(jsonMediaType))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .build()

        executeRequest(request, validatedUrl) { body ->
            LuminaBridgeProtocol.parsePairResponseJson(body)
        }
    }

    suspend fun pollPairingStatus(
        rawBaseUrl: String,
        requestId: String
    ): Result<LuminaPairResponse> = withContext(Dispatchers.IO) {
        val validatedUrl = LuminaBridgeProtocol.normalizeAndValidateBaseUrl(rawBaseUrl)
            .getOrElse { return@withContext Result.failure(it) }

        val cleanRequestId = LuminaBridgeProtocol.sanitizePairRequestId(requestId)
            ?: return@withContext Result.failure(
                IllegalArgumentException("Identificador de pareamento inválido recebido do servidor.")
            )
        val request = Request.Builder()
            .url("$validatedUrl/api/emet/pair/$cleanRequestId")
            .get()
            .header("Accept", "application/json")
            .build()

        executeRequest(request, validatedUrl) { body ->
            LuminaBridgeProtocol.parsePairResponseJson(body)
        }
    }

    suspend fun fetchStatus(
        rawBaseUrl: String,
        authToken: String? = null
    ): Result<LuminaStatusResponse> = withContext(Dispatchers.IO) {
        val validatedUrl = LuminaBridgeProtocol.normalizeAndValidateBaseUrl(rawBaseUrl)
            .getOrElse { return@withContext Result.failure(it) }

        val requestBuilder = Request.Builder()
            .url("$validatedUrl/api/emet/status")
            .get()
            .header("Accept", "application/json")
        authToken?.trim()?.takeIf { it.isNotBlank() }?.let { token ->
            requestBuilder.header("Authorization", "Bearer $token")
        }

        executeRequest(requestBuilder.build(), validatedUrl) { body ->
            val status = LuminaBridgeProtocol.parseStatusJson(body)
            if (!status.ok) {
                error("O servidor respondeu, mas não está pronto para o protocolo Emet.")
            }
            status
        }
    }

    suspend fun sendOutline(
        rawBaseUrl: String,
        payload: LuminaOutlinePayload,
        authToken: String? = null
    ): Result<LuminaActionAck> {
        val json = LuminaBridgeProtocol.serializeOutlinePayload(payload)
        return postJson(rawBaseUrl, "/api/emet/outline", json.toString(), authToken)
    }

    suspend fun projectVerse(
        rawBaseUrl: String,
        payload: LuminaProjectVersePayload,
        authToken: String? = null
    ): Result<LuminaActionAck> {
        val json = LuminaBridgeProtocol.serializeProjectVersePayload(payload)
        return postJson(rawBaseUrl, "/api/emet/project-verse", json.toString(), authToken)
    }

    suspend fun projectSlide(
        rawBaseUrl: String,
        payload: LuminaProjectSlidePayload,
        authToken: String? = null
    ): Result<LuminaActionAck> {
        val json = LuminaBridgeProtocol.serializeProjectSlidePayload(payload)
        return postJson(rawBaseUrl, "/api/emet/project-slide", json.toString(), authToken)
    }

    suspend fun sendCommand(
        rawBaseUrl: String,
        action: LuminaCommandAction,
        jumpIndex: Int? = null,
        authToken: String? = null
    ): Result<LuminaActionAck> {
        val json = LuminaBridgeProtocol.serializeCommandPayload(action, jumpIndex)
        return postJson(rawBaseUrl, "/api/emet/command", json.toString(), authToken)
    }

    private suspend fun postJson(
        rawBaseUrl: String,
        path: String,
        jsonBody: String,
        authToken: String? = null
    ): Result<LuminaActionAck> = withContext(Dispatchers.IO) {
        val validatedUrl = LuminaBridgeProtocol.normalizeAndValidateBaseUrl(rawBaseUrl)
            .getOrElse { return@withContext Result.failure(it) }

        val requestBuilder = Request.Builder()
            .url("$validatedUrl$path")
            .post(jsonBody.toRequestBody(jsonMediaType))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
        authToken?.trim()?.takeIf { it.isNotBlank() }?.let { token ->
            requestBuilder.header("Authorization", "Bearer $token")
        }

        executeRequest(requestBuilder.build(), validatedUrl) { body ->
            val ack = LuminaBridgeProtocol.parseActionAckJson(body)
            if (!ack.ok) {
                error(ack.message.ifBlank { "O Lumina Worship recusou o comando." })
            }
            ack
        }
    }

    private fun readBoundedBody(body: ResponseBody?): String {
        if (body == null) return ""
        val declaredLength = body.contentLength()
        if (declaredLength > maxJsonResponseBytes) {
            throw IOException("Resposta do servidor excede o limite de segurança.")
        }
        val out = java.io.ByteArrayOutputStream()
        body.byteStream().use { input ->
            OfflineDbImporter.copyBounded(input, out, maxJsonResponseBytes, "resposta JSON do Lumina")
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun <T> executeRequest(
        request: Request,
        validatedUrl: String,
        parser: (String) -> T
    ): Result<T> {
        return try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = readBoundedBody(response.body)
                if (!response.isSuccessful) {
                    val serverError = runCatching {
                        org.json.JSONObject(rawBody).let { obj ->
                            obj.optString("error", obj.optString("message", ""))
                        }
                    }.getOrDefault("")
                    return when (response.code) {
                        401 -> Result.failure(
                            LuminaUnauthorizedException(
                                serverError.ifBlank {
                                    "Sessão não autorizada ou token expirado. Confirme a autorização no Lumina Worship."
                                }
                            )
                        )
                        403 -> Result.failure(
                            LuminaForbiddenRejectedException(
                                serverError.ifBlank {
                                    "O operador recusou ou revogou o acesso no Lumina Worship."
                                }
                            )
                        )
                        else -> Result.failure(
                            IOException(
                                serverError.ifBlank {
                                    "Erro HTTP ${response.code} ao falar com o Lumina em $validatedUrl."
                                }
                            )
                        )
                    }
                }
                Result.success(parser(rawBody))
            }
        } catch (err: Exception) {
            Result.failure(IOException(mapFriendlyError(err, validatedUrl), err))
        }
    }

    private fun mapFriendlyError(err: Exception, targetUrl: String): String {
        return when (err) {
            is ConnectException ->
                "Conexão recusada por $targetUrl. Confirme que o Lumina Worship está aberto no computador e na mesma rede Wi-Fi."
            is SocketTimeoutException ->
                "Tempo esgotado ao conectar em $targetUrl. Verifique o IP/porta na aba \"Esboço Emet\" do Lumina ou libere a porta no firewall."
            is UnknownHostException ->
                "Endereço não encontrado ($targetUrl). Confira o IP digitado e se ambos estão no mesmo Wi-Fi."
            is SSLException ->
                "Falha TLS/HTTPS com $targetUrl. Na rede local da igreja, use http:// (ex.: http://192.168.1.50:3791)."
            else -> err.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Não foi possível comunicar com o Lumina Worship na rede local."
        }
    }
}

class LuminaLanDiscovery(context: Context) {

    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private var multicastLock: WifiManager.MulticastLock? = null
    private val activeListeners = Collections.synchronizedList(mutableListOf<NsdManager.DiscoveryListener>())

    fun detectLocalWifiSubnetHint(): String? {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
        val activeNetwork = cm.activeNetwork ?: return null
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return null
        val isLanTransport = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        if (!isLanTransport) return null

        val linkProps = cm.getLinkProperties(activeNetwork) ?: return null
        val ipv4 = linkProps.linkAddresses
            .map { it.address }
            .firstOrNull { addr -> addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress }
            ?.hostAddress ?: return null

        val parts = ipv4.split('.')
        return if (parts.size == 4) "${parts[0]}.${parts[1]}.${parts[2]}." else null
    }

    suspend fun discoverViaUdpBroadcast(
        timeoutMs: Long = 2200L,
        onHostFound: (LuminaDiscoveredHost) -> Unit
    ) = withContext(Dispatchers.IO) {
        val subnetHint = detectLocalWifiSubnetHint()
        val lock = runCatching {
            wifiManager?.createMulticastLock("emet_lumina_udp")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }.getOrNull()

        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply {
                broadcast = true
                soTimeout = 450
            }
            val payloadBytes = LuminaBridgeProtocol.UDP_DISCOVERY_MESSAGE.toByteArray(Charsets.UTF_8)
            val broadcastTargets = linkedSetOf("255.255.255.255")
            if (!subnetHint.isNullOrBlank()) {
                broadcastTargets.add("${subnetHint}255")
            }
            broadcastTargets.forEach { targetIp ->
                ensureActive()
                runCatching {
                    val addr = InetAddress.getByName(targetIp)
                    val packet = DatagramPacket(
                        payloadBytes,
                        payloadBytes.size,
                        addr,
                        LuminaBridgeProtocol.DEFAULT_UDP_DISCOVERY_PORT
                    )
                    socket.send(packet)
                }
            }

            val deadline = System.currentTimeMillis() + timeoutMs
            val buffer = ByteArray(4096)
            while (System.currentTimeMillis() < deadline) {
                ensureActive()
                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(packet)
                    val rawJson = String(packet.data, 0, packet.length, Charsets.UTF_8).trim()
                    val senderIp = packet.address?.hostAddress
                    val hosts = LuminaBridgeProtocol.parseUdpDiscoveryJson(rawJson, senderIp)
                    hosts.forEach(onHostFound)
                } catch (_: SocketTimeoutException) {
                    // Continue waiting until overall UDP discovery deadline expires
                }
            }
        } catch (_: Exception) {
            // UDP broadcast can be blocked on strict APs; HTTP subnet scan & manual entry remain available
        } finally {
            runCatching { socket?.close() }
            runCatching {
                if (lock?.isHeld == true) {
                    lock.release()
                }
            }
        }
    }

    suspend fun scanHttpSubnets(
        client: LuminaBridgeClient,
        detectedSubnetHint: String?,
        authToken: String?,
        stopAfterFirstActiveSubnet: Boolean = true,
        onProgress: (scannedEndpoints: Int, totalEndpoints: Int) -> Unit = { _, _ -> },
        onHostFound: (LuminaDiscoveredHost) -> Unit
    ) = coroutineScope {
        val candidateIps = LuminaBridgeProtocol.buildSubnetCandidateIps(detectedSubnetHint)
        val ports = listOf(
            LuminaBridgeProtocol.DEFAULT_WINDOWS_PORT,
            LuminaBridgeProtocol.DEFAULT_WEB_DEV_PORT
        )
        val urls = buildList {
            for (port in ports) {
                for (ip in candidateIps) {
                    add("http://$ip:$port")
                }
            }
        }
        val total = urls.size
        var scanned = 0
        var foundAny = false

        val batches = urls.chunked(20)
        for (batch in batches) {
            val hits = batch.map { baseUrl ->
                async(Dispatchers.IO) {
                    val info = client.probeDiscoverHost(baseUrl, authToken) ?: return@async emptyList()
                    val discovered = linkedSetOf<LuminaDiscoveredHost>()
                    discovered.add(
                        LuminaDiscoveredHost(
                            serviceName = info.app,
                            baseUrl = baseUrl,
                            source = "Scan Wi-Fi",
                            pairingRequired = info.pairingRequired,
                            authorized = info.authorized,
                            translations = info.translations
                        )
                    )
                    info.lanUrls.forEach { lan ->
                        LuminaBridgeProtocol.normalizeAndValidateBaseUrl(lan).onSuccess { cleanLan ->
                            discovered.add(
                                LuminaDiscoveredHost(
                                    serviceName = info.app,
                                    baseUrl = cleanLan,
                                    source = "LAN",
                                    pairingRequired = info.pairingRequired,
                                    authorized = info.authorized,
                                    translations = info.translations
                                )
                            )
                        }
                    }
                    discovered.toList()
                }
            }.awaitAll().flatten()

            scanned += batch.size
            onProgress(scanned, total)

            if (hits.isNotEmpty()) {
                foundAny = true
                hits.forEach(onHostFound)
                if (stopAfterFirstActiveSubnet && scanned >= 260) {
                    break
                }
            }
        }
        if (foundAny) {
            onProgress(total, total)
        }
    }

    fun startDiscovery(
        onHostFound: (LuminaDiscoveredHost) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        stopDiscovery()
        val manager = nsdManager ?: return

        runCatching {
            val lock = wifiManager?.createMulticastLock("emet_lumina_nsd")?.apply {
                setReferenceCounted(false)
                acquire()
            }
            multicastLock = lock
        }

        listOf("_lumina._tcp.", "_http._tcp.").forEach { serviceType ->
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}

                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    val lowerName = serviceInfo.serviceName.orEmpty().lowercase(Locale.ROOT)
                    if (serviceType == "_http._tcp." &&
                        !lowerName.contains("lumina") &&
                        !lowerName.contains("emet")
                    ) {
                        return
                    }
                    resolveService(manager, serviceInfo, onHostFound)
                }

                override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    runCatching { manager.stopServiceDiscovery(this) }
                }

                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            runCatching {
                manager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                activeListeners.add(listener)
            }.onFailure {
                onError("mDNS indisponível; usando UDP e varredura Wi-Fi.")
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveService(
        manager: NsdManager,
        serviceInfo: NsdServiceInfo,
        onHostFound: (LuminaDiscoveredHost) -> Unit
    ) {
        runCatching {
            manager.resolveService(
                serviceInfo,
                object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceResolved(resolved: NsdServiceInfo) {
                        val hostAddress = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            resolved.hostAddresses.firstOrNull { it is Inet4Address }?.hostAddress
                                ?: resolved.hostAddresses.firstOrNull()?.hostAddress
                        } else {
                            resolved.host?.hostAddress
                        } ?: return
                        val port = resolved.port.takeIf { it > 0 } ?: LuminaBridgeProtocol.DEFAULT_WINDOWS_PORT
                        val rawUrl = "http://$hostAddress:$port"
                        LuminaBridgeProtocol.normalizeAndValidateBaseUrl(rawUrl).onSuccess { cleanUrl ->
                            onHostFound(
                                LuminaDiscoveredHost(
                                    serviceName = resolved.serviceName?.ifBlank { "Lumina Worship" } ?: "Lumina Worship",
                                    baseUrl = cleanUrl,
                                    source = "mDNS"
                                )
                            )
                        }
                    }
                }
            )
        }
    }

    @Synchronized
    fun stopDiscovery() {
        val manager = nsdManager
        val snapshot = synchronized(activeListeners) {
            val copy = activeListeners.toList()
            activeListeners.clear()
            copy
        }
        if (manager != null) {
            snapshot.forEach { listener ->
                runCatching { manager.stopServiceDiscovery(listener) }
            }
        }
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
        multicastLock = null
    }
}

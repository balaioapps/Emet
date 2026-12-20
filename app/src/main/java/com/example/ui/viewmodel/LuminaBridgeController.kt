package com.example.ui.viewmodel

import android.app.Application
import com.example.data.local.EmetSeedCatalog
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.OutlineWithTopics
import com.example.data.repository.EmetRepository
import com.example.domain.LexicalDiffEngine
import com.example.domain.LuminaBridgeClient
import com.example.domain.LuminaBridgeProtocol
import com.example.domain.LuminaCommandAction
import com.example.domain.LuminaDiscoveredHost
import com.example.domain.LuminaForbiddenRejectedException
import com.example.domain.LuminaLanDiscovery
import com.example.domain.LuminaLiveSnapshot
import com.example.domain.LuminaOutlineMapper
import com.example.domain.LuminaPairStatus
import com.example.domain.LuminaProjectSlidePayload
import com.example.domain.LuminaProjectVersePayload
import com.example.domain.LuminaUnauthorizedException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LuminaConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    AWAITING_AUTHORIZATION,
    PAIRING_REJECTED,
    ONLINE,
    OFFLINE
}

data class LuminaUiState(
    val isConnectDialogOpen: Boolean = false,
    val savedBaseUrl: String = "",
    val clientId: String = "",
    val deviceName: String = "Emet - Pregador",
    val hasAuthToken: Boolean = false,
    val connectionStatus: LuminaConnectionStatus = LuminaConnectionStatus.DISCONNECTED,
    val isTestingConnection: Boolean = false,
    val isSendingAction: Boolean = false,
    val pairingRequestId: String = "",
    val pairingStatusMessage: String? = null,
    val appName: String = "Lumina Worship",
    val protocol: String = "",
    val operatorConnected: Boolean = false,
    val serverLanUrls: List<String> = emptyList(),
    val supportedTranslations: List<String> = LuminaBridgeProtocol.SUPPORTED_TRANSLATIONS,
    val liveSnapshot: LuminaLiveSnapshot? = null,
    val isRemoteBarExpanded: Boolean = false,
    val wifiSubnetHint: String? = null,
    val discoveredHosts: List<LuminaDiscoveredHost> = emptyList(),
    val isScanningWifi: Boolean = false,
    val scanProgressText: String? = null,
    val lastError: String? = null,
    val lastSuccessMessage: String? = null
) {
    val isOnline: Boolean get() = connectionStatus == LuminaConnectionStatus.ONLINE
    val isAwaitingAuthorization: Boolean get() = connectionStatus == LuminaConnectionStatus.AWAITING_AUTHORIZATION
    val isPairingRejected: Boolean get() = connectionStatus == LuminaConnectionStatus.PAIRING_REJECTED
    val hasActiveEndpoint: Boolean get() = savedBaseUrl.isNotBlank() && isOnline
}

sealed interface LuminaPendingAction {
    data class ProjectVerses(val verses: List<BibleVerse>, val nextPreview: String? = null) : LuminaPendingAction
    data class ProjectReference(val reference: String, val translationId: String? = null) : LuminaPendingAction
    data class SendOutline(val outline: OutlineWithTopics, val projectNow: Boolean) : LuminaPendingAction
    data class ProjectSlide(val slide: LuminaProjectSlidePayload) : LuminaPendingAction
    data class SendCommand(val action: LuminaCommandAction, val jumpIndex: Int? = null) : LuminaPendingAction
}

class LuminaBridgeController(
    private val application: Application,
    private val scope: CoroutineScope,
    private val repository: EmetRepository,
    private val booksProvider: () -> List<BibleBook>,
    private val translationsProvider: () -> List<BibleTranslation>,
    private val primaryTranslationIdProvider: () -> String,
    private val collaboratorNameProvider: () -> String,
    private val onShowMessage: (String) -> Unit,
    private val client: LuminaBridgeClient = LuminaBridgeClient()
) {
    private val discovery = LuminaLanDiscovery(application)

    private val _state = MutableStateFlow(LuminaUiState())
    val state: StateFlow<LuminaUiState> = _state.asStateFlow()

    private var pollingJob: Job? = null
    private var pairingPollJob: Job? = null
    private var connectJob: Job? = null
    private var scanJob: Job? = null
    private var pendingAction: LuminaPendingAction? = null
    private var initialPreferencesLoaded = false

    @Volatile
    private var currentAuthToken: String = ""

    @Volatile
    private var currentClientId: String = ""

    fun onPreferencesObserved(
        savedUrl: String,
        storedClientId: String,
        storedAuthToken: String,
        storedDeviceName: String,
        collaboratorName: String
    ) {
        val cleanUrl = savedUrl.trim()
        val cleanToken = storedAuthToken.trim()
        val resolvedDeviceName = resolveFriendlyDeviceName(storedDeviceName, collaboratorName)

        if (storedClientId.isNotBlank()) {
            currentClientId = storedClientId.trim()
        }
        if (cleanToken.isNotBlank() || !initialPreferencesLoaded) {
            currentAuthToken = cleanToken
        }

        _state.update {
            it.copy(
                savedBaseUrl = cleanUrl,
                clientId = currentClientId.ifBlank { it.clientId },
                deviceName = resolvedDeviceName,
                hasAuthToken = currentAuthToken.isNotBlank()
            )
        }

        if (!initialPreferencesLoaded) {
            initialPreferencesLoaded = true
            scope.launch {
                val ensuredClientId = repository.ensureLuminaClientId()
                currentClientId = ensuredClientId
                _state.update { it.copy(clientId = ensuredClientId) }
                if (cleanUrl.isNotBlank()) {
                    testAndConnect(cleanUrl, silent = true)
                }
            }
        }
    }

    private fun resolveFriendlyDeviceName(customDeviceName: String, collaboratorName: String): String {
        val custom = customDeviceName.trim()
        if (custom.isNotBlank()) return custom
        val collab = collaboratorName.trim()
        return if (collab.isNotBlank()) "Emet - $collab" else "Emet - Pregador"
    }

    fun updateDeviceName(rawName: String) {
        val trimmed = rawName.trim().take(60)
        val effective = trimmed.ifBlank { resolveFriendlyDeviceName("", collaboratorNameProvider()) }
        _state.update { it.copy(deviceName = effective) }
        scope.launch {
            repository.updateLuminaDeviceName(trimmed)
        }
    }

    fun openConnectDialog(fromPendingAction: Boolean = false) {
        if (!fromPendingAction) {
            pendingAction = null
        }
        val subnetHint = discovery.detectLocalWifiSubnetHint()
        _state.update {
            it.copy(
                isConnectDialogOpen = true,
                wifiSubnetHint = subnetHint,
                lastError = if (fromPendingAction && it.connectionStatus != LuminaConnectionStatus.AWAITING_AUTHORIZATION) {
                    "Conecte e autorize no Lumina Worship na mesma rede Wi-Fi para projetar ao vivo."
                } else {
                    it.lastError
                }
            )
        }
        startWifiScan()
    }

    fun dismissConnectDialog() {
        stopWifiScan()
        if (_state.value.connectionStatus != LuminaConnectionStatus.AWAITING_AUTHORIZATION) {
            pendingAction = null
        }
        _state.update { it.copy(isConnectDialogOpen = false) }
    }

    fun toggleRemoteBarExpanded() {
        _state.update { it.copy(isRemoteBarExpanded = !it.isRemoteBarExpanded) }
    }

    fun startWifiScan() {
        scanJob?.cancel()
        discovery.stopDiscovery()
        val subnetHint = discovery.detectLocalWifiSubnetHint()
        _state.update {
            it.copy(
                isScanningWifi = true,
                wifiSubnetHint = subnetHint,
                scanProgressText = "Buscando na rede via UDP (37920), mDNS e varredura Wi-Fi..."
            )
        }

        val registerHost: (LuminaDiscoveredHost) -> Unit = { host ->
            _state.update { curr ->
                val existing = curr.discoveredHosts.firstOrNull { it.baseUrl == host.baseUrl }
                val mergedHost = if (existing == null) {
                    host
                } else {
                    existing.copy(
                        serviceName = host.serviceName.ifBlank { existing.serviceName },
                        source = if (existing.source == "UDP" || host.source == "UDP") "UDP" else host.source,
                        pairingRequired = host.pairingRequired,
                        authorized = host.authorized || existing.authorized,
                        translations = host.translations.ifEmpty { existing.translations }
                    )
                }
                val mergedList = (curr.discoveredHosts.filterNot { it.baseUrl == host.baseUrl } + mergedHost)
                    .sortedBy { if (it.source == "UDP") 0 else 1 }
                curr.copy(discoveredHosts = mergedList)
            }
        }

        // 1. Native mDNS discovery
        discovery.startDiscovery(
            onHostFound = registerHost,
            onError = { /* UDP + HTTP scan remain active */ }
        )

        scanJob = scope.launch {
            // 2. UDP broadcast LUMINA_DISCOVER to 255.255.255.255:37920 & subnet broadcast
            val udpJob = launch {
                discovery.discoverViaUdpBroadcast(timeoutMs = 2400L, onHostFound = registerHost)
            }
            // 3. Parallel HTTP /api/emet/discover scan (batches of 20 IPs, 700ms timeout)
            val httpScanJob = launch {
                discovery.scanHttpSubnets(
                    client = client,
                    detectedSubnetHint = subnetHint,
                    authToken = currentAuthToken,
                    stopAfterFirstActiveSubnet = true,
                    onProgress = { scanned, total ->
                        _state.update {
                            it.copy(scanProgressText = "Varredura Wi-Fi: $scanned/$total endereços...")
                        }
                    },
                    onHostFound = registerHost
                )
            }

            udpJob.join()
            httpScanJob.join()
            discovery.stopDiscovery()
            _state.update {
                it.copy(
                    isScanningWifi = false,
                    scanProgressText = if (it.discoveredHosts.isEmpty()) {
                        "Nenhum servidor detectado automaticamente. Informe o IP manualmente abaixo."
                    } else {
                        "${it.discoveredHosts.size} servidor(es) encontrado(s) na rede local."
                    }
                )
            }
        }
    }

    fun stopWifiScan() {
        scanJob?.cancel()
        scanJob = null
        discovery.stopDiscovery()
        _state.update { it.copy(isScanningWifi = false, scanProgressText = null) }
    }

    fun testAndConnect(rawUrl: String, silent: Boolean = false) {
        val validated = LuminaBridgeProtocol.normalizeAndValidateBaseUrl(rawUrl)
        if (validated.isFailure) {
            val msg = validated.exceptionOrNull()?.message ?: "Endereço inválido."
            _state.update {
                it.copy(
                    connectionStatus = LuminaConnectionStatus.OFFLINE,
                    isTestingConnection = false,
                    lastError = msg
                )
            }
            if (!silent) onShowMessage(msg)
            return
        }

        val cleanUrl = validated.getOrThrow()
        connectJob?.cancel()
        stopPolling()
        stopPairingPoll()

        connectJob = scope.launch {
            val clientId = currentClientId.ifBlank {
                repository.ensureLuminaClientId().also { currentClientId = it }
            }
            val serverChanged = _state.value.savedBaseUrl.isNotBlank() &&
                _state.value.savedBaseUrl != cleanUrl
            if (serverChanged) {
                clearSavedTokenInternal()
            }

            repository.updateLuminaServerUrl(cleanUrl)
            _state.update {
                it.copy(
                    savedBaseUrl = cleanUrl,
                    clientId = clientId,
                    connectionStatus = LuminaConnectionStatus.CONNECTING,
                    isTestingConnection = true,
                    pairingStatusMessage = null,
                    lastError = null
                )
            }

            // Step 1: Probe /api/emet/discover first (returns pairingRequired & authorized status)
            val discoverRes = client.discover(cleanUrl, currentAuthToken)
            val discoverInfo = discoverRes.getOrNull()
            if (discoverInfo != null) {
                _state.update {
                    it.copy(
                        appName = discoverInfo.app,
                        serverLanUrls = discoverInfo.lanUrls,
                        supportedTranslations = discoverInfo.translations.ifEmpty {
                            LuminaBridgeProtocol.SUPPORTED_TRANSLATIONS
                        }
                    )
                }

                val needsPairing = discoverInfo.pairingRequired &&
                    (!discoverInfo.authorized || currentAuthToken.isBlank())
                if (needsPairing) {
                    if (!discoverInfo.authorized && currentAuthToken.isNotBlank()) {
                        clearSavedTokenInternal()
                    }
                    if (silent) {
                        // On background startup, don't force an operator popup silently unless user acts or taps Connect
                        _state.update {
                            it.copy(
                                isTestingConnection = false,
                                connectionStatus = LuminaConnectionStatus.DISCONNECTED,
                                pairingStatusMessage = "Pareamento necessário no Lumina Worship."
                            )
                        }
                        return@launch
                    }
                    initiatePairing(cleanUrl, silent = false)
                    return@launch
                }

                completeAuthorizedConnection(cleanUrl, silent = silent)
                return@launch
            }

            // Step 2: If /discover failed, distinguish HTTP rejection/missing endpoint vs network failure
            val err = discoverRes.exceptionOrNull()
            if (err is LuminaUnauthorizedException) {
                clearSavedTokenInternal()
                if (!silent) {
                    initiatePairing(cleanUrl, silent = false)
                } else {
                    _state.update {
                        it.copy(
                            isTestingConnection = false,
                            connectionStatus = LuminaConnectionStatus.DISCONNECTED
                        )
                    }
                }
                return@launch
            }

            // Fallback to /api/emet/status (for endpoints that don't expose /discover)
            completeAuthorizedConnection(cleanUrl, silent = silent)
        }
    }

    fun retryPairing() {
        val url = _state.value.savedBaseUrl
        if (url.isBlank()) {
            openConnectDialog(fromPendingAction = false)
            return
        }
        scope.launch {
            clearSavedTokenInternal()
            initiatePairing(url, silent = false)
        }
    }

    fun cancelWaitingAuthorization() {
        stopPairingPoll()
        pendingAction = null
        _state.update {
            it.copy(
                connectionStatus = LuminaConnectionStatus.DISCONNECTED,
                isTestingConnection = false,
                pairingRequestId = "",
                pairingStatusMessage = null
            )
        }
    }

    private suspend fun initiatePairing(baseUrl: String, silent: Boolean = false) {
        stopPolling()
        stopPairingPoll()

        val clientId = currentClientId.ifBlank {
            repository.ensureLuminaClientId().also { currentClientId = it }
        }
        val deviceName = _state.value.deviceName.ifBlank {
            resolveFriendlyDeviceName("", collaboratorNameProvider())
        }

        _state.update {
            it.copy(
                savedBaseUrl = baseUrl,
                clientId = clientId,
                connectionStatus = LuminaConnectionStatus.AWAITING_AUTHORIZATION,
                isTestingConnection = true,
                pairingStatusMessage = "Aguardando autorização no Lumina...",
                lastError = null
            )
        }
        if (!silent) {
            onShowMessage("Solicitação enviada. Confirme \"Autorizar Conexão\" no Lumina Worship.")
        }

        val pairResult = client.requestPairing(baseUrl, clientId, deviceName)
        pairResult.onSuccess { pair ->
            when {
                pair.status == LuminaPairStatus.APPROVED && pair.token.isNotBlank() -> {
                    saveAuthorizedTokenInternal(pair.token)
                    completeAuthorizedConnection(baseUrl, silent = silent)
                }
                pair.status == LuminaPairStatus.REJECTED -> {
                    handlePairingRejected(
                        pair.message.ifBlank { "O operador recusou ou revogou o acesso no Lumina Worship." }
                    )
                }
                pair.requestId.isNotBlank() -> {
                    _state.update {
                        it.copy(
                            pairingRequestId = pair.requestId,
                            connectionStatus = LuminaConnectionStatus.AWAITING_AUTHORIZATION,
                            isTestingConnection = true,
                            pairingStatusMessage = "Aguardando autorização no Lumina..."
                        )
                    }
                    startPairingStatusPolling(baseUrl, pair.requestId, silent)
                }
                else -> {
                    _state.update {
                        it.copy(
                            connectionStatus = LuminaConnectionStatus.OFFLINE,
                            isTestingConnection = false,
                            pairingStatusMessage = null,
                            lastError = pair.message.ifBlank {
                                "O Lumina Worship não retornou requestId para pareamento."
                            }
                        )
                    }
                }
            }
        }.onFailure { err ->
            if (err is LuminaForbiddenRejectedException) {
                handlePairingRejected(err.message ?: "O operador recusou o acesso no Lumina Worship.")
            } else {
                _state.update {
                    it.copy(
                        connectionStatus = LuminaConnectionStatus.OFFLINE,
                        isTestingConnection = false,
                        pairingStatusMessage = null,
                        lastError = err.message ?: "Falha ao solicitar pareamento com o Lumina."
                    )
                }
                if (!silent) onShowMessage(err.message ?: "Falha ao parear com o Lumina Worship")
            }
        }
    }

    private fun startPairingStatusPolling(baseUrl: String, requestId: String, silent: Boolean) {
        pairingPollJob?.cancel()
        pairingPollJob = scope.launch {
            val maxPolls = 60 // ~90 seconds at 1.5s interval
            var attempts = 0
            while (isActive && attempts < maxPolls) {
                delay(LuminaBridgeProtocol.PAIR_POLL_INTERVAL_MS)
                attempts++

                val res = client.pollPairingStatus(baseUrl, requestId)
                var finished = false
                res.onSuccess { pair ->
                    when (pair.status) {
                        LuminaPairStatus.APPROVED -> {
                            finished = true
                            if (pair.token.isNotBlank()) {
                                saveAuthorizedTokenInternal(pair.token)
                                completeAuthorizedConnection(baseUrl, silent = silent)
                            } else {
                                handlePairingRejected("Autorização recebida sem token válido. Tente novamente.")
                            }
                        }
                        LuminaPairStatus.REJECTED -> {
                            finished = true
                            handlePairingRejected(
                                pair.message.ifBlank {
                                    "O operador recusou ou revogou o acesso no Lumina Worship."
                                }
                            )
                        }
                        LuminaPairStatus.EXPIRED -> {
                            finished = true
                            handlePairingRejected("O pedido de autorização expirou no Lumina. Solicite novamente.")
                        }
                        LuminaPairStatus.PENDING -> Unit
                    }
                }.onFailure { err ->
                    if (err is LuminaForbiddenRejectedException) {
                        finished = true
                        handlePairingRejected(
                            err.message ?: "O operador recusou ou revogou o acesso no Lumina Worship."
                        )
                    } else if (err is LuminaUnauthorizedException) {
                        finished = true
                        handlePairingRejected("Sessão invalidada durante o pareamento. Solicite novamente.")
                    }
                }
                if (finished) break
            }

            if (isActive && _state.value.connectionStatus == LuminaConnectionStatus.AWAITING_AUTHORIZATION) {
                handlePairingRejected("Tempo esgotado aguardando resposta do operador no Lumina Worship.")
            }
        }
    }

    private suspend fun handlePairingRejected(message: String) {
        stopPairingPoll()
        stopPolling()
        clearSavedTokenInternal()
        pendingAction = null
        _state.update {
            it.copy(
                connectionStatus = LuminaConnectionStatus.PAIRING_REJECTED,
                isTestingConnection = false,
                pairingRequestId = "",
                pairingStatusMessage = null,
                lastError = message
            )
        }
        onShowMessage(message)
    }

    private suspend fun completeAuthorizedConnection(cleanUrl: String, silent: Boolean) {
        val statusRes = client.fetchStatus(cleanUrl, currentAuthToken)
        statusRes.onSuccess { status ->
            _state.update {
                it.copy(
                    savedBaseUrl = cleanUrl,
                    hasAuthToken = currentAuthToken.isNotBlank(),
                    connectionStatus = LuminaConnectionStatus.ONLINE,
                    isTestingConnection = false,
                    pairingRequestId = "",
                    pairingStatusMessage = null,
                    appName = status.app.ifBlank { "Lumina Worship" },
                    protocol = status.protocol,
                    operatorConnected = status.operatorConnected,
                    serverLanUrls = status.lanUrls.ifEmpty { it.serverLanUrls },
                    supportedTranslations = status.translations.ifEmpty {
                        it.supportedTranslations.ifEmpty { LuminaBridgeProtocol.SUPPORTED_TRANSLATIONS }
                    },
                    liveSnapshot = status.liveSnapshot,
                    lastError = null,
                    lastSuccessMessage = "Conectado ao ${status.app} (${status.protocol.ifBlank { LuminaBridgeProtocol.EXPECTED_PROTOCOL }})"
                )
            }
            startPolling(cleanUrl)
            if (!silent) {
                onShowMessage("Conectado e autorizado no Lumina Worship!")
            }
            val actionToRun = pendingAction
            pendingAction = null
            if (actionToRun != null) {
                _state.update { it.copy(isConnectDialogOpen = false) }
                executePendingAction(actionToRun)
            }
        }.onFailure { err ->
            stopPolling()
            when (err) {
                is LuminaUnauthorizedException -> {
                    clearSavedTokenInternal()
                    if (!silent) {
                        initiatePairing(cleanUrl, silent = false)
                    } else {
                        _state.update {
                            it.copy(
                                connectionStatus = LuminaConnectionStatus.DISCONNECTED,
                                isTestingConnection = false
                            )
                        }
                    }
                }
                is LuminaForbiddenRejectedException -> {
                    handlePairingRejected(
                        err.message ?: "O operador recusou ou revogou o acesso no Lumina Worship."
                    )
                }
                else -> {
                    val errMsg = err.message ?: "Não foi possível conectar ao Lumina Worship."
                    _state.update {
                        it.copy(
                            savedBaseUrl = cleanUrl,
                            connectionStatus = LuminaConnectionStatus.OFFLINE,
                            isTestingConnection = false,
                            pairingStatusMessage = null,
                            lastError = errMsg
                        )
                    }
                    if (!silent) {
                        onShowMessage("Falha ao conectar ao Lumina Worship")
                    }
                }
            }
        }
    }

    fun disconnect() {
        stopPolling()
        stopPairingPoll()
        pendingAction = null
        _state.update {
            it.copy(
                connectionStatus = LuminaConnectionStatus.DISCONNECTED,
                isTestingConnection = false,
                pairingRequestId = "",
                pairingStatusMessage = null,
                liveSnapshot = null,
                operatorConnected = false,
                isRemoteBarExpanded = false,
                lastError = null,
                lastSuccessMessage = null
            )
        }
        onShowMessage("Desconectado do Lumina Worship")
    }

    fun clearSavedServer() {
        stopPolling()
        stopPairingPoll()
        pendingAction = null
        scope.launch {
            clearSavedTokenInternal()
            repository.updateLuminaServerUrl("")
            _state.update {
                LuminaUiState(
                    isConnectDialogOpen = it.isConnectDialogOpen,
                    clientId = currentClientId,
                    deviceName = it.deviceName,
                    wifiSubnetHint = it.wifiSubnetHint
                )
            }
        }
    }

    private fun startPolling(baseUrl: String) {
        pollingJob?.cancel()
        pollingJob = scope.launch {
            var consecutiveFailures = 0
            while (isActive) {
                delay(1800L)
                val curr = _state.value
                if (curr.savedBaseUrl != baseUrl ||
                    (curr.connectionStatus != LuminaConnectionStatus.ONLINE &&
                        curr.connectionStatus != LuminaConnectionStatus.OFFLINE)
                ) {
                    break
                }
                val res = client.fetchStatus(baseUrl, currentAuthToken)
                res.onSuccess { status ->
                    consecutiveFailures = 0
                    _state.update {
                        it.copy(
                            connectionStatus = LuminaConnectionStatus.ONLINE,
                            operatorConnected = status.operatorConnected,
                            serverLanUrls = status.lanUrls.ifEmpty { it.serverLanUrls },
                            supportedTranslations = status.translations.ifEmpty { it.supportedTranslations },
                            liveSnapshot = status.liveSnapshot,
                            lastError = null
                        )
                    }
                }.onFailure { err ->
                    if (err is LuminaUnauthorizedException || err is LuminaForbiddenRejectedException) {
                        handleAuthenticatedFailure(baseUrl, err, retryAction = null)
                        break
                    }
                    consecutiveFailures++
                    if (consecutiveFailures >= 2) {
                        _state.update {
                            it.copy(
                                connectionStatus = LuminaConnectionStatus.OFFLINE,
                                lastError = err.message
                            )
                        }
                    }
                }
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    private fun stopPairingPoll() {
        pairingPollJob?.cancel()
        pairingPollJob = null
    }

    private suspend fun saveAuthorizedTokenInternal(token: String) {
        val clean = token.trim()
        currentAuthToken = clean
        repository.updateLuminaAuthToken(clean)
        _state.update { it.copy(hasAuthToken = clean.isNotBlank()) }
    }

    private suspend fun clearSavedTokenInternal() {
        currentAuthToken = ""
        repository.updateLuminaAuthToken("")
        _state.update { it.copy(hasAuthToken = false) }
    }

    private suspend fun handleAuthenticatedFailure(
        baseUrl: String,
        err: Throwable,
        retryAction: LuminaPendingAction?
    ) {
        when (err) {
            is LuminaUnauthorizedException -> {
                clearSavedTokenInternal()
                stopPolling()
                if (retryAction != null) {
                    pendingAction = retryAction
                }
                _state.update {
                    it.copy(
                        isSendingAction = false,
                        isConnectDialogOpen = true,
                        lastError = null
                    )
                }
                onShowMessage("Token expirado ou revogado (401). Solicitando nova autorização no Lumina...")
                initiatePairing(baseUrl, silent = false)
            }
            is LuminaForbiddenRejectedException -> {
                clearSavedTokenInternal()
                stopPolling()
                pendingAction = null
                _state.update {
                    it.copy(
                        isSendingAction = false,
                        isConnectDialogOpen = true,
                        connectionStatus = LuminaConnectionStatus.PAIRING_REJECTED,
                        pairingStatusMessage = null,
                        lastError = err.message ?: "O operador recusou ou revogou o acesso no Lumina Worship."
                    )
                }
                onShowMessage(err.message ?: "Acesso recusado no Lumina Worship")
            }
            else -> {
                _state.update {
                    it.copy(
                        isSendingAction = false,
                        lastError = err.message
                    )
                }
                onShowMessage(err.message ?: "Erro ao comunicar com o Lumina Worship")
            }
        }
    }

    fun projectVerses(verses: List<BibleVerse>, nextPreview: String? = null) {
        if (verses.isEmpty()) return
        val action = LuminaPendingAction.ProjectVerses(verses, nextPreview)
        val baseUrl = ensureConnectedAndAuthorizedOrQueue(action) ?: return

        val ordered = verses.sortedBy { it.verse }
        val first = ordered.first()
        val last = ordered.last()
        val translationsById = translationsProvider().associateBy { it.id }
        val booksById = booksProvider().associateBy { it.id }
        val bookName = booksById[first.bookId]?.name ?: "Livro ${first.bookId}"
        val transShort = translationsById[first.translationId]?.shortName
            ?: translationsById[primaryTranslationIdProvider()]?.shortName
            ?: first.translationId
        val normalizedTrans = LuminaBridgeProtocol.normalizeTranslationCode(
            transShort,
            _state.value.supportedTranslations
        )
        val refLabel = if (last.verse > first.verse) {
            "$bookName ${first.chapter}:${first.verse}-${last.verse}"
        } else {
            "$bookName ${first.chapter}:${first.verse}"
        }
        val combinedText = if (ordered.size == 1) {
            first.text.trim()
        } else {
            ordered.joinToString(" ") { v -> "${v.verse} ${v.text.trim()}" }
        }

        val payload = LuminaProjectVersePayload(
            reference = refLabel,
            bookId = first.bookId,
            chapter = first.chapter,
            startVerse = first.verse,
            endVerse = last.verse,
            translation = normalizedTrans,
            text = combinedText,
            nextPreview = nextPreview?.takeIf { it.isNotBlank() }
        )

        scope.launch {
            _state.update { it.copy(isSendingAction = true) }
            client.projectVerse(baseUrl, payload, currentAuthToken).onSuccess { ack ->
                _state.update {
                    it.copy(
                        isSendingAction = false,
                        connectionStatus = LuminaConnectionStatus.ONLINE,
                        liveSnapshot = ack.liveSnapshot ?: it.liveSnapshot,
                        lastError = null
                    )
                }
                onShowMessage("Projetado no Lumina: $refLabel ($transShort)")
            }.onFailure { err ->
                handleAuthenticatedFailure(baseUrl, err, action)
            }
        }
    }

    fun projectReference(rawReference: String, preferredTranslationId: String? = null) {
        val cleanRef = rawReference.trim()
        if (cleanRef.isBlank()) return
        val action = LuminaPendingAction.ProjectReference(cleanRef, preferredTranslationId)
        val baseUrl = ensureConnectedAndAuthorizedOrQueue(action) ?: return

        scope.launch {
            _state.update { it.copy(isSendingAction = true) }
            val payload = withContext(Dispatchers.IO) {
                resolveReferencePayload(cleanRef, preferredTranslationId)
            }
            client.projectVerse(baseUrl, payload, currentAuthToken).onSuccess { ack ->
                _state.update {
                    it.copy(
                        isSendingAction = false,
                        connectionStatus = LuminaConnectionStatus.ONLINE,
                        liveSnapshot = ack.liveSnapshot ?: it.liveSnapshot,
                        lastError = null
                    )
                }
                onShowMessage("Projetado no Lumina: ${payload.reference ?: cleanRef}")
            }.onFailure { err ->
                handleAuthenticatedFailure(baseUrl, err, action)
            }
        }
    }

    private suspend fun resolveReferencePayload(
        rawReference: String,
        preferredTranslationId: String?
    ): LuminaProjectVersePayload {
        val books = booksProvider()
        val booksById = books.associateBy { it.id }
        val translationsById = translationsProvider().associateBy { it.id }
        val primaryTransId = primaryTranslationIdProvider()
        val parsedSingle = LexicalDiffEngine.parseOutlineReference(rawReference)

        val transIdCandidate = parsedSingle?.translationId
            ?: preferredTranslationId?.takeIf { it.isNotBlank() }
            ?: primaryTransId
        val transMeta = translationsById[transIdCandidate]
        val effectiveTransId = if (transMeta != null && !transMeta.isOriginal) {
            transIdCandidate
        } else {
            EmetSeedCatalog.DEFAULT_TRANSLATION_ID
        }
        val effectiveShort = translationsById[effectiveTransId]?.shortName ?: effectiveTransId
        val luminaTrans = LuminaBridgeProtocol.normalizeTranslationCode(
            effectiveShort,
            _state.value.supportedTranslations
        )

        val resolved = LuminaOutlineMapper.formatReadableReference(rawReference, booksById)
        val coords = resolved?.second
        if (coords != null) {
            val chapterVerses = repository.getChapterVersesOnce(effectiveTransId, coords.bookId, coords.chapter)
                .ifEmpty { repository.getChapterVersesOnce(EmetSeedCatalog.DEFAULT_TRANSLATION_ID, coords.bookId, coords.chapter) }
            val matching = chapterVerses.filter { it.verse in coords.startVerse..coords.endVerse }
            val nextVerse = chapterVerses.firstOrNull { it.verse == coords.endVerse + 1 }
            val verseText = if (matching.size == 1) {
                matching.first().text.trim()
            } else if (matching.isNotEmpty()) {
                matching.joinToString(" ") { v -> "${v.verse} ${v.text.trim()}" }
            } else {
                null
            }
            return LuminaProjectVersePayload(
                reference = resolved.first,
                bookId = coords.bookId,
                chapter = coords.chapter,
                startVerse = coords.startVerse,
                endVerse = coords.endVerse,
                translation = luminaTrans,
                text = verseText,
                nextPreview = nextVerse?.let { "${coords.endVerse + 1} ${it.text.trim()}" }
            )
        }

        return LuminaProjectVersePayload(
            reference = rawReference,
            translation = luminaTrans
        )
    }

    fun sendOutline(outlineWithTopics: OutlineWithTopics, projectNow: Boolean) {
        val action = LuminaPendingAction.SendOutline(outlineWithTopics, projectNow)
        val baseUrl = ensureConnectedAndAuthorizedOrQueue(action) ?: return

        val booksById = booksProvider().associateBy { it.id }
        val translationsById = translationsProvider().associateBy { it.id }
        val payload = LuminaOutlineMapper.buildOutlinePayload(
            outlineWithTopics = outlineWithTopics,
            booksById = booksById,
            translationsById = translationsById,
            preacherName = collaboratorNameProvider(),
            supportedTranslations = _state.value.supportedTranslations,
            projectNow = projectNow
        )

        scope.launch {
            _state.update { it.copy(isSendingAction = true) }
            client.sendOutline(baseUrl, payload, currentAuthToken).onSuccess { ack ->
                _state.update {
                    it.copy(
                        isSendingAction = false,
                        connectionStatus = LuminaConnectionStatus.ONLINE,
                        liveSnapshot = ack.liveSnapshot ?: it.liveSnapshot,
                        isRemoteBarExpanded = if (projectNow) true else it.isRemoteBarExpanded,
                        lastError = null
                    )
                }
                val msg = if (projectNow) {
                    "Esboço enviado e capa projetada no Lumina Worship!"
                } else {
                    "Esboço enviado para a Ordem do Culto no Lumina!"
                }
                onShowMessage(msg)
            }.onFailure { err ->
                handleAuthenticatedFailure(baseUrl, err, action)
            }
        }
    }

    fun projectSlide(
        outlineTitle: String,
        blockKind: String = "point",
        label: String = "",
        headline: String,
        rawBody: String = "",
        nextPreview: String = ""
    ) {
        val parsed = LuminaOutlineMapper.extractStageAndQuotes(rawBody)
        val cleanHeadline = headline.trim().ifBlank { parsed.publicBody.lineSequence().firstOrNull().orEmpty().take(120) }
        if (cleanHeadline.isBlank() && parsed.publicBody.isBlank()) {
            onShowMessage("Adicione texto ao tópico antes de projetar no Lumina.")
            return
        }
        val payload = LuminaProjectSlidePayload(
            outlineTitle = outlineTitle.trim().ifBlank { "Esboço Emet" },
            preacher = collaboratorNameProvider().trim(),
            blockKind = blockKind,
            label = label.trim(),
            headline = cleanHeadline,
            body = parsed.publicBody,
            stageNotes = parsed.stageNotes,
            nextPreview = nextPreview.trim()
        )
        projectSlidePayload(payload)
    }

    private fun projectSlidePayload(payload: LuminaProjectSlidePayload) {
        val action = LuminaPendingAction.ProjectSlide(payload)
        val baseUrl = ensureConnectedAndAuthorizedOrQueue(action) ?: return
        scope.launch {
            _state.update { it.copy(isSendingAction = true) }
            client.projectSlide(baseUrl, payload, currentAuthToken).onSuccess { ack ->
                _state.update {
                    it.copy(
                        isSendingAction = false,
                        connectionStatus = LuminaConnectionStatus.ONLINE,
                        liveSnapshot = ack.liveSnapshot ?: it.liveSnapshot,
                        lastError = null
                    )
                }
                onShowMessage("Slide projetado no Lumina: ${payload.label.ifBlank { payload.headline }}")
            }.onFailure { err ->
                handleAuthenticatedFailure(baseUrl, err, action)
            }
        }
    }

    fun sendCommand(action: LuminaCommandAction, jumpIndex: Int? = null) {
        val pending = LuminaPendingAction.SendCommand(action, jumpIndex)
        val baseUrl = ensureConnectedAndAuthorizedOrQueue(pending) ?: return
        scope.launch {
            _state.update { it.copy(isSendingAction = true) }
            client.sendCommand(baseUrl, action, jumpIndex, currentAuthToken).onSuccess { ack ->
                _state.update { curr ->
                    val updatedSnapshot = ack.liveSnapshot ?: curr.liveSnapshot?.let { snap ->
                        when (action) {
                            LuminaCommandAction.BLACKOUT -> snap.copy(blackout = !snap.blackout)
                            LuminaCommandAction.CLEAR -> snap.copy(clearText = !snap.clearText)
                            LuminaCommandAction.LOGO -> snap.copy(logoMode = !snap.logoMode)
                            LuminaCommandAction.JUMP -> snap.copy(activeIndex = jumpIndex ?: snap.activeIndex)
                            else -> snap
                        }
                    }
                    curr.copy(
                        isSendingAction = false,
                        connectionStatus = LuminaConnectionStatus.ONLINE,
                        liveSnapshot = updatedSnapshot,
                        lastError = null
                    )
                }
                client.fetchStatus(baseUrl, currentAuthToken).onSuccess { status ->
                    _state.update {
                        it.copy(
                            operatorConnected = status.operatorConnected,
                            liveSnapshot = status.liveSnapshot
                        )
                    }
                }
            }.onFailure { err ->
                handleAuthenticatedFailure(baseUrl, err, pending)
            }
        }
    }

    private fun ensureConnectedAndAuthorizedOrQueue(action: LuminaPendingAction): String? {
        val curr = _state.value
        if (curr.savedBaseUrl.isNotBlank() && curr.isOnline) {
            return curr.savedBaseUrl
        }
        pendingAction = action
        if (curr.savedBaseUrl.isNotBlank() && curr.connectionStatus == LuminaConnectionStatus.DISCONNECTED) {
            openConnectDialog(fromPendingAction = true)
            testAndConnect(curr.savedBaseUrl, silent = false)
        } else {
            openConnectDialog(fromPendingAction = true)
        }
        return null
    }

    private fun executePendingAction(action: LuminaPendingAction) {
        when (action) {
            is LuminaPendingAction.ProjectVerses -> projectVerses(action.verses, action.nextPreview)
            is LuminaPendingAction.ProjectReference -> projectReference(action.reference, action.translationId)
            is LuminaPendingAction.SendOutline -> sendOutline(action.outline, action.projectNow)
            is LuminaPendingAction.ProjectSlide -> projectSlidePayload(action.slide)
            is LuminaPendingAction.SendCommand -> sendCommand(action.action, action.jumpIndex)
        }
    }

    fun shutdown() {
        connectJob?.cancel()
        connectJob = null
        stopPolling()
        stopPairingPoll()
        stopWifiScan()
    }
}

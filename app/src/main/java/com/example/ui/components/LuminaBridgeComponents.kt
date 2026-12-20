package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.LuminaBridgeProtocol
import com.example.domain.LuminaCommandAction
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.viewmodel.LuminaConnectionStatus
import com.example.ui.viewmodel.LuminaUiState

@Composable
fun LuminaStatusPill(
    state: LuminaUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "lumina_status_pill"
) {
    val isOnline = state.connectionStatus == LuminaConnectionStatus.ONLINE
    val isConnecting = state.connectionStatus == LuminaConnectionStatus.CONNECTING
    val isAwaitingAuth = state.connectionStatus == LuminaConnectionStatus.AWAITING_AUTHORIZATION
    val isRejected = state.connectionStatus == LuminaConnectionStatus.PAIRING_REJECTED
    val isOffline = state.connectionStatus == LuminaConnectionStatus.OFFLINE

    val containerColor = when {
        isOnline -> MaterialTheme.colorScheme.primaryContainer
        isAwaitingAuth -> MaterialTheme.colorScheme.tertiaryContainer
        isOffline || isRejected -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = when {
        isOnline -> MaterialTheme.colorScheme.onPrimaryContainer
        isAwaitingAuth -> MaterialTheme.colorScheme.onTertiaryContainer
        isOffline || isRejected -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dotColor = when {
        isOnline -> MaterialTheme.colorScheme.primary
        isConnecting || isAwaitingAuth -> MaterialTheme.colorScheme.tertiary
        isOffline || isRejected -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.outline
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (isOnline) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 38.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Icon(
                imageVector = if (isOnline) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                contentDescription = stringResource(R.string.lumina_connect_title),
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = when {
                    isOnline -> "Lumina Online"
                    isAwaitingAuth -> "Autorizar..."
                    isRejected -> "Recusado"
                    isConnecting -> "Lumina..."
                    isOffline -> "Lumina Offline"
                    else -> "Lumina"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LuminaConnectDialog(
    state: LuminaUiState,
    onTestAndConnect: (String) -> Unit,
    onDisconnect: () -> Unit,
    onClearSaved: () -> Unit,
    onScanWifi: () -> Unit,
    onDismiss: () -> Unit,
    onRetryPairing: () -> Unit = {},
    onCancelPairing: () -> Unit = {},
    onUpdateDeviceName: (String) -> Unit = {}
) {
    val defaultSuggested = remember(state.savedBaseUrl, state.wifiSubnetHint) {
        when {
            state.savedBaseUrl.isNotBlank() -> state.savedBaseUrl
            !state.wifiSubnetHint.isNullOrBlank() -> "http://${state.wifiSubnetHint}50:3791"
            else -> "http://192.168.1.50:3791"
        }
    }
    var urlInput by remember(state.savedBaseUrl) { mutableStateOf(defaultSuggested) }
    var deviceNameInput by remember(state.deviceName) { mutableStateOf(state.deviceName) }

    val statusBadgeText = when (state.connectionStatus) {
        LuminaConnectionStatus.ONLINE -> "Online e autorizado · ${state.appName}"
        LuminaConnectionStatus.CONNECTING -> "Conectando e verificando pareamento..."
        LuminaConnectionStatus.AWAITING_AUTHORIZATION -> stringResource(R.string.lumina_awaiting_auth)
        LuminaConnectionStatus.PAIRING_REJECTED -> "Autorização recusada no Lumina"
        LuminaConnectionStatus.OFFLINE -> "Offline / Sem resposta"
        LuminaConnectionStatus.DISCONNECTED -> "Desconectado"
    }
    val statusContainerColor = when (state.connectionStatus) {
        LuminaConnectionStatus.ONLINE -> MaterialTheme.colorScheme.primaryContainer
        LuminaConnectionStatus.AWAITING_AUTHORIZATION -> MaterialTheme.colorScheme.tertiaryContainer
        LuminaConnectionStatus.OFFLINE,
        LuminaConnectionStatus.PAIRING_REJECTED -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val statusContentColor = when (state.connectionStatus) {
        LuminaConnectionStatus.ONLINE -> MaterialTheme.colorScheme.onPrimaryContainer
        LuminaConnectionStatus.AWAITING_AUTHORIZATION -> MaterialTheme.colorScheme.onTertiaryContainer
        LuminaConnectionStatus.OFFLINE,
        LuminaConnectionStatus.PAIRING_REJECTED -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.testTag("lumina_connect_dialog"),
        icon = {
            Icon(
                imageVector = if (state.isOnline) Icons.Rounded.CastConnected else Icons.Rounded.Tv,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.lumina_connect_title),
                style = MaterialTheme.typography.titleLarge,
                fontFamily = EditorialSerifFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusContainerColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = statusBadgeText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = statusContentColor
                            )
                            when {
                                state.isOnline -> {
                                    Text(
                                        text = buildString {
                                            append(state.protocol.ifBlank { LuminaBridgeProtocol.EXPECTED_PROTOCOL })
                                            append(" · ")
                                            append(if (state.hasAuthToken) "Token ativo" else "Rede local")
                                            append(" · ")
                                            append(if (state.operatorConnected) "Operador ativo" else "Aguardando telão")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusContentColor.copy(alpha = 0.85f)
                                    )
                                }
                                state.isAwaitingAuthorization -> {
                                    Text(
                                        text = "Confirme \"Autorizar Conexão\" no popup do operador no Lumina Worship (verificando a cada 1,5s).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusContentColor.copy(alpha = 0.9f)
                                    )
                                }
                                state.isPairingRejected -> {
                                    Text(
                                        text = "Toque em \"Solicitar novamente\" para pedir nova permissão ao operador.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusContentColor.copy(alpha = 0.9f)
                                    )
                                }
                                !state.wifiSubnetHint.isNullOrBlank() -> {
                                    Text(
                                        text = "Sub-rede Wi-Fi detectada: ${state.wifiSubnetHint}x",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusContentColor.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                        if (state.isTestingConnection || state.isAwaitingAuthorization) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = statusContentColor
                            )
                        }
                    }
                }

                if (state.isAwaitingAuthorization) {
                    OutlinedButton(
                        onClick = onCancelPairing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("lumina_cancel_pairing_button")
                    ) {
                        Text("Cancelar espera de autorização")
                    }
                }

                if (state.isPairingRejected) {
                    Button(
                        onClick = onRetryPairing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("lumina_retry_pair_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.lumina_request_again))
                    }
                }

                Text(
                    text = "Informe o endereço exibido na aba \"Esboço Emet\" do Lumina Worship na mesma rede Wi-Fi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Endereço do Lumina (IP:porta)") },
                    placeholder = { Text("http://192.168.1.50:3791") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onTestAndConnect(urlInput) }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lumina_url_input")
                )

                // Quick port presets (:3791 .exe vs :3000 web/dev)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = urlInput.contains(":3791"),
                        onClick = {
                            urlInput = LuminaBridgeProtocol.switchPort(
                                urlInput,
                                LuminaBridgeProtocol.DEFAULT_WINDOWS_PORT
                            )
                        },
                        label = { Text("Porta :3791 (.exe Windows)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("lumina_port_3791_chip")
                    )
                    FilterChip(
                        selected = urlInput.contains(":3000"),
                        onClick = {
                            urlInput = LuminaBridgeProtocol.switchPort(
                                urlInput,
                                LuminaBridgeProtocol.DEFAULT_WEB_DEV_PORT
                            )
                        },
                        label = { Text("Porta :3000 (Web / Dev)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.testTag("lumina_port_3000_chip")
                    )
                }

                OutlinedTextField(
                    value = deviceNameInput,
                    onValueChange = {
                        deviceNameInput = it
                        onUpdateDeviceName(it)
                    },
                    label = { Text(stringResource(R.string.lumina_device_name_label)) },
                    placeholder = { Text("Emet - Pregador") },
                    singleLine = true,
                    supportingText = if (state.clientId.isNotBlank()) {
                        {
                            Text(
                                text = "ID do aparelho: ${state.clientId.take(18)}...",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    } else null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lumina_device_name_input")
                )

                // Discovered hosts via UDP 37920, HTTP /api/emet/discover scan, or mDNS
                val candidateUrls = remember(state.discoveredHosts, state.serverLanUrls) {
                    (state.discoveredHosts.map {
                        val badge = if (it.authorized) "${it.source} · Autorizado" else it.source
                        "${it.serviceName} ($badge)" to it.baseUrl
                    } + state.serverLanUrls.map { "Lumina LAN" to it })
                        .distinctBy { it.second }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.isScanningWifi) "Detecção automática ativa" else "Detecção UDP (37920) e Wi-Fi",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        state.scanProgressText?.let { progressMsg ->
                            Text(
                                text = progressMsg,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    TextButton(
                        onClick = onScanWifi,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lumina_scan_wifi_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiFind,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (state.isScanningWifi) "Buscando..." else "Procurar")
                    }
                }

                if (candidateUrls.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        candidateUrls.forEach { (label, hostUrl) ->
                            FilterChip(
                                selected = urlInput.trimEnd('/') == hostUrl.trimEnd('/'),
                                onClick = {
                                    urlInput = hostUrl
                                    onTestAndConnect(hostUrl)
                                },
                                label = { Text("$label · ${hostUrl.removePrefix("http://")}") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                if (state.isOnline && state.liveSnapshot != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Telão ao vivo (${state.liveSnapshot.modeLabel.ifBlank { "Lumina" }})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            if (state.liveSnapshot.title.isNotBlank()) {
                                Text(
                                    text = state.liveSnapshot.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (state.liveSnapshot.currentText.isNotBlank()) {
                                Text(
                                    text = state.liveSnapshot.currentText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Traduções: ${state.supportedTranslations.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                state.lastError?.takeIf { it.isNotBlank() }?.let { errText ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = errText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Dica: Se o Wi-Fi da igreja bloquear comunicação entre aparelhos, use Exportar PDF — os PDFs do Emet são 100% compatíveis com importação offline no Lumina.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                if (state.isOnline || state.savedBaseUrl.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.isOnline) {
                            OutlinedButton(
                                onClick = onDisconnect,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("lumina_disconnect_button")
                            ) {
                                Text("Desconectar")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                urlInput = ""
                                onClearSaved()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("lumina_clear_saved_button")
                        ) {
                            Text("Limpar salvo")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onTestAndConnect(urlInput) },
                enabled = !state.isTestingConnection && urlInput.isNotBlank(),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lumina_test_connect_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SettingsEthernet,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.lumina_test_connection))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lumina_connect_close_button")
            ) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
fun LuminaLiveControlBar(
    state: LuminaUiState,
    onCommand: (LuminaCommandAction, Int?) -> Unit,
    onOpenConnectDialog: () -> Unit,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.savedBaseUrl.isBlank() && state.connectionStatus == LuminaConnectionStatus.DISCONNECTED) {
        return
    }
    if (state.connectionStatus == LuminaConnectionStatus.DISCONNECTED) {
        return
    }

    val snapshot = state.liveSnapshot
    val isOnline = state.isOnline

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (isOnline) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        ),
        tonalElevation = 6.dp,
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("lumina_live_control_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact Top Strip (always visible while connected)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onOpenConnectDialog,
                    shape = RoundedCornerShape(10.dp),
                    color = if (isOnline) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 40.dp)
                        .testTag("lumina_bar_status_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isOnline) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.error
                                )
                        )
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = stringResource(R.string.cd_lumina_remote),
                            tint = if (isOnline) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = snapshot?.title?.ifBlank { snapshot.modeLabel.ifBlank { "Lumina Worship" } }
                            ?: if (isOnline) "Lumina conectado" else "Lumina offline",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            state.isAwaitingAuthorization -> "Aguardando autorização no Lumina..."
                            state.isPairingRejected -> "Acesso recusado — toque no ícone para solicitar novamente"
                            !isOnline -> "Sem resposta — toque no ícone para reconectar"
                            snapshot?.blackout == true -> "Tela Preta ativa"
                            snapshot?.logoMode == true -> "Tela de Espera / Logo ativa"
                            snapshot?.clearText == true -> "Texto limpo no telão"
                            !snapshot?.currentText.isNullOrBlank() -> snapshot?.currentText.orEmpty()
                            else -> "Pronto para projetar"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { onCommand(LuminaCommandAction.PREV, null) },
                    enabled = isOnline && (snapshot?.canPrev ?: true),
                    modifier = Modifier.testTag("lumina_cmd_prev")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Slide anterior no Lumina"
                    )
                }

                IconButton(
                    onClick = { onCommand(LuminaCommandAction.NEXT, null) },
                    enabled = isOnline && (snapshot?.canNext ?: true),
                    modifier = Modifier.testTag("lumina_cmd_next")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Próximo slide no Lumina"
                    )
                }

                IconButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier.testTag("lumina_bar_expand_toggle")
                ) {
                    Icon(
                        imageVector = if (state.isRemoteBarExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                        contentDescription = if (state.isRemoteBarExpanded) "Recolher controle do Lumina" else "Expandir controle do Lumina"
                    )
                }
            }

            // Expanded Remote: Cues + BLACKOUT / CLEAR / LOGO + Next preview
            AnimatedVisibility(visible = state.isRemoteBarExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (snapshot != null && snapshot.nextText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Próximo: ${snapshot.nextText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (snapshot != null && snapshot.cues.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(snapshot.cues, key = { "${it.index}_${it.label}" }) { cue ->
                                val isCurrent = cue.index == snapshot.activeIndex
                                FilterChip(
                                    selected = isCurrent,
                                    onClick = { onCommand(LuminaCommandAction.JUMP, cue.index) },
                                    enabled = isOnline,
                                    label = {
                                        Text(
                                            text = if (cue.text.isNotBlank()) {
                                                "${cue.label} · ${cue.text.take(24)}"
                                            } else {
                                                cue.label
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("lumina_cue_${cue.index}")
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val blackoutActive = snapshot?.blackout == true
                        FilledTonalButton(
                            onClick = { onCommand(LuminaCommandAction.BLACKOUT, null) },
                            enabled = isOnline,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("lumina_cmd_blackout")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = if (blackoutActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (blackoutActive) "Fundo ON" else "Preto",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }

                        val clearActive = snapshot?.clearText == true
                        FilledTonalButton(
                            onClick = { onCommand(LuminaCommandAction.CLEAR, null) },
                            enabled = isOnline,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("lumina_cmd_clear")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ClearAll,
                                contentDescription = null,
                                tint = if (clearActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (clearActive) "Limpo" else "Limpar",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }

                        val logoActive = snapshot?.logoMode == true
                        FilledTonalButton(
                            onClick = { onCommand(LuminaCommandAction.LOGO, null) },
                            enabled = isOnline,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("lumina_cmd_logo")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                tint = if (logoActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (logoActive) "Logo ON" else "Logo",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

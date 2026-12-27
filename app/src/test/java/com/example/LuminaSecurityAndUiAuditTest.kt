package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.LuminaBridgeClient
import com.example.domain.LuminaBridgeProtocol
import com.example.domain.LuminaCommandAction
import com.example.domain.LuminaForbiddenRejectedException
import com.example.domain.LuminaLiveSnapshot
import com.example.domain.LuminaTokenCipher
import com.example.domain.LuminaUnauthorizedException
import com.example.ui.components.LuminaConnectDialog
import com.example.ui.components.LuminaLiveControlBar
import com.example.ui.theme.EmetTheme
import com.example.ui.viewmodel.LuminaConnectionStatus
import com.example.ui.viewmodel.LuminaUiState
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LuminaSecurityAndUiAuditTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun tokenCipher_encryptsWithRandomIvMigratesLegacyAndRejectsTampering() {
        val key = SecretKeySpec(ByteArray(32) { idx -> (idx + 7).toByte() }, "AES")
        val rawToken = "lumina_live_secret_token_987654"

        val cipher1 = LuminaTokenCipher.encryptWithKey(rawToken, key)
        val cipher2 = LuminaTokenCipher.encryptWithKey(rawToken, key)

        assertTrue(LuminaTokenCipher.isEncrypted(cipher1))
        assertNotEquals(rawToken, cipher1)
        assertNotEquals(cipher1, cipher2)
        assertEquals(rawToken, LuminaTokenCipher.decryptWithKey(cipher1, key))
        assertEquals(rawToken, LuminaTokenCipher.decryptWithKey(cipher2, key))

        // Legacy plaintext token migrates transparently
        assertEquals("legacy_plain_tok", LuminaTokenCipher.decrypt("legacy_plain_tok"))

        // Corrupted / tampered payload must fail safely to empty string
        val tampered = cipher1.dropLast(4) + "AAAA"
        assertEquals("", LuminaTokenCipher.decryptWithKey(tampered, key))
        assertEquals("", LuminaTokenCipher.decrypt(""))
    }

    @Test
    fun luminaProtocol_blocksMetadataUnspecifiedCredentialsAndInvalidRequestIds() {
        val blockedUrls = listOf(
            "http://169.254.169.254/latest/meta-data/",
            "http://169.254.10.20:3791",
            "http://0.0.0.0:3791",
            "http://224.0.0.1:3791",
            "http://8.8.8.8:3791",
            "http://user:pass@192.168.1.50:3791",
            "http://192.168.1.50:3791?redirect=http://evil.example",
            "http://intranet:3791"
        )
        for (url in blockedUrls) {
            val res = LuminaBridgeProtocol.normalizeAndValidateBaseUrl(url)
            assertTrue("Expected blocked URL: $url", res.isFailure)
        }

        assertFalse(LuminaBridgeProtocol.isSafeLanAddress(InetAddress.getByName("169.254.169.254")))
        assertFalse(LuminaBridgeProtocol.isSafeLanAddress(InetAddress.getByName("0.0.0.0")))
        assertFalse(LuminaBridgeProtocol.isSafeLanAddress(InetAddress.getByName("8.8.8.8")))
        assertTrue(LuminaBridgeProtocol.isSafeLanAddress(InetAddress.getByName("192.168.1.50")))
        assertTrue(LuminaBridgeProtocol.isSafeLanAddress(InetAddress.getByName("10.0.0.5")))
        assertTrue(LuminaBridgeProtocol.isSafeLanAddress(InetAddress.getByName("172.16.4.20")))
        assertTrue(LuminaBridgeProtocol.isSafeLanAddress(InetAddress.getByName("127.0.0.1")))

        assertEquals("req_abc-123.0", LuminaBridgeProtocol.sanitizePairRequestId(" req_abc-123.0 "))
        assertNull(LuminaBridgeProtocol.sanitizePairRequestId("../status"))
        assertNull(LuminaBridgeProtocol.sanitizePairRequestId("abc/def"))
        assertNull(LuminaBridgeProtocol.sanitizePairRequestId("abc?force=1"))
    }

    @Test
    fun bridgeClient_blocksHttpRedirectsAndEnforcesBearerAnd401_403() = runTest {
        val secondaryTargetHit = AtomicBoolean(false)
        val receivedAuthHeader = AtomicReference<String?>("")

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/emet/status") { exchange ->
            val auth = exchange.requestHeaders.getFirst("Authorization")
            receivedAuthHeader.set(auth)
            when (auth) {
                "Bearer valid-token" -> {
                    val body = """{"ok":true,"app":"Lumina Worship","protocol":"emet-bridge-v1","port":${server.address.port},"operatorConnected":true}""".toByteArray()
                    exchange.sendResponseHeaders(200, body.size.toLong())
                    exchange.responseBody.use { it.write(body) }
                }
                "Bearer revoked-token" -> {
                    val body = """{"ok":false,"error":"Token revogado"}""".toByteArray()
                    exchange.sendResponseHeaders(403, body.size.toLong())
                    exchange.responseBody.use { it.write(body) }
                }
                else -> {
                    val body = """{"ok":false,"error":"Unauthorized"}""".toByteArray()
                    exchange.sendResponseHeaders(401, body.size.toLong())
                    exchange.responseBody.use { it.write(body) }
                }
            }
        }
        server.createContext("/redirect-trap/api/emet/status") { exchange ->
            exchange.responseHeaders.add("Location", "http://127.0.0.1:${server.address.port}/secret-target")
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        server.createContext("/secret-target") { exchange ->
            secondaryTargetHit.set(true)
            exchange.sendResponseHeaders(200, -1)
            exchange.close()
        }
        server.start()

        try {
            val port = server.address.port
            val client = LuminaBridgeClient()

            // 1. Valid Bearer succeeds
            val okRes = client.fetchStatus("http://127.0.0.1:$port", authToken = "valid-token")
            assertTrue(okRes.isSuccess)
            assertEquals("Bearer valid-token", receivedAuthHeader.get())

            // 2. 401 maps to LuminaUnauthorizedException
            val unauthRes = client.fetchStatus("http://127.0.0.1:$port", authToken = "expired")
            assertTrue(unauthRes.exceptionOrNull() is LuminaUnauthorizedException)

            // 3. 403 maps to LuminaForbiddenRejectedException
            val forbiddenRes = client.fetchStatus("http://127.0.0.1:$port", authToken = "revoked-token")
            assertTrue(forbiddenRes.exceptionOrNull() is LuminaForbiddenRejectedException)

            // 4. Redirect 302 is strictly rejected without hitting Location
            val redirectRes = client.fetchStatus("http://127.0.0.1:$port/redirect-trap", authToken = "valid-token")
            assertTrue(redirectRes.isFailure)
            assertFalse(secondaryTargetHit.get())

            // 5. Path traversal requestId is rejected locally before HTTP call
            val traversalRes = client.pollPairingStatus("http://127.0.0.1:$port", "../../status")
            assertTrue(traversalRes.isFailure)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun luminaConnectDialogAndRemoteBar_meetTouchTargetsAndTriggerCommands() {
        var lastCommand: LuminaCommandAction? = null
        var showDialog by mutableStateOf(true)
        val uiState = LuminaUiState(
            isConnectDialogOpen = true,
            savedBaseUrl = "http://192.168.1.50:3791",
            clientId = "emet-test-client",
            deviceName = "Emet - Pr. João",
            hasAuthToken = true,
            connectionStatus = LuminaConnectionStatus.ONLINE,
            isRemoteBarExpanded = true,
            liveSnapshot = LuminaLiveSnapshot(
                modeLabel = "Esboço Emet",
                title = "Graça Soberana",
                currentText = "Porque pela graça sois salvos",
                nextText = "Não vem de obras",
                canPrev = true,
                canNext = true
            )
        )

        composeTestRule.setContent {
            EmetTheme {
                LuminaLiveControlBar(
                    state = uiState,
                    onCommand = { action, _ -> lastCommand = action },
                    onOpenConnectDialog = {},
                    onToggleExpanded = {}
                )
                if (showDialog) {
                    LuminaConnectDialog(
                        state = uiState,
                        onTestAndConnect = {},
                        onDisconnect = {},
                        onClearSaved = {},
                        onScanWifi = {},
                        onDismiss = { showDialog = false }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("lumina_connect_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lumina_test_connect_button")
            .assertHeightIsAtLeast(48.dp)
            .assertMinTouchTarget(48.dp)
        composeTestRule.onNodeWithTag("lumina_scan_wifi_button")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .assertMinTouchTarget(48.dp)

        // Dismiss dialog to validate underlying remote control bar cleanly
        showDialog = false
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("lumina_cmd_prev").assertMinTouchTarget(48.dp)
        composeTestRule.onNodeWithTag("lumina_cmd_next").assertMinTouchTarget(48.dp)
        composeTestRule.onNodeWithTag("lumina_bar_status_button").assertMinTouchTarget(48.dp)
        composeTestRule.onNodeWithTag("lumina_cmd_blackout").assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("lumina_cmd_clear").assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("lumina_cmd_logo").assertHeightIsAtLeast(48.dp)

        composeTestRule.onNodeWithTag("lumina_cmd_blackout").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LuminaCommandAction.BLACKOUT, lastCommand)
    }

    @Test
    fun luminaLiveControlBar_hiddenUntilConnectedOnline() {
        var status by mutableStateOf(LuminaConnectionStatus.DISCONNECTED)
        composeTestRule.setContent {
            EmetTheme {
                LuminaLiveControlBar(
                    state = LuminaUiState(
                        savedBaseUrl = "http://192.168.1.50:3791",
                        clientId = "emet-test-client",
                        deviceName = "Emet - Teste",
                        hasAuthToken = true,
                        connectionStatus = status
                    ),
                    onCommand = { _, _ -> },
                    onOpenConnectDialog = {},
                    onToggleExpanded = {}
                )
            }
        }

        val hiddenStatuses = listOf(
            LuminaConnectionStatus.DISCONNECTED,
            LuminaConnectionStatus.CONNECTING,
            LuminaConnectionStatus.OFFLINE,
            LuminaConnectionStatus.AWAITING_AUTHORIZATION,
            LuminaConnectionStatus.PAIRING_REJECTED
        )
        hiddenStatuses.forEach { nonConnectedStatus ->
            status = nonConnectedStatus
            composeTestRule.waitForIdle()
            assertTrue(
                "Expected LuminaLiveControlBar to be hidden for status $nonConnectedStatus",
                composeTestRule.onAllNodesWithTag("lumina_live_control_bar").fetchSemanticsNodes().isEmpty()
            )
        }

        status = LuminaConnectionStatus.ONLINE
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lumina_live_control_bar").assertIsDisplayed()
    }

    private fun SemanticsNodeInteraction.assertMinTouchTarget(minDp: Dp): SemanticsNodeInteraction {
        val touchBounds = fetchSemanticsNode().touchBoundsInRoot
        with(composeTestRule.density) {
            assertTrue(
                "Expected touch width >= $minDp, got ${touchBounds.width.toDp()}",
                touchBounds.width.toDp() >= minDp - 0.1.dp
            )
            assertTrue(
                "Expected touch height >= $minDp, got ${touchBounds.height.toDp()}",
                touchBounds.height.toDp() >= minDp - 0.1.dp
            )
        }
        return this
    }
}

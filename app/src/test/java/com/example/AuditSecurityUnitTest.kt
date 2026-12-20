package com.example

import com.example.domain.NetworkSecurityValidator
import com.example.domain.OfflineDbImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.URL

class AuditSecurityUnitTest {

    @Test
    fun quoteSqlIdentifier_escapesDoubleQuotesAndRejectsInvalidNames() {
        assertEquals("\"verses\"", OfflineDbImporter.quoteSqlIdentifier("verses"))
        assertEquals("\"weird\"\"table; DROP TABLE x--\"", OfflineDbImporter.quoteSqlIdentifier("weird\"table; DROP TABLE x--"))
        assertThrows(IllegalArgumentException::class.java) {
            OfflineDbImporter.quoteSqlIdentifier("")
        }
        assertThrows(IllegalArgumentException::class.java) {
            OfflineDbImporter.quoteSqlIdentifier("bad\u0000name")
        }
    }

    @Test
    fun sanitizeTempFilename_removesTraversalAndSpecialChars() {
        assertEquals("passwd", OfflineDbImporter.sanitizeTempFilename("../../etc/passwd"))
        assertEquals("my_file.sqlite", OfflineDbImporter.sanitizeTempFilename("dir\\sub/my file.sqlite"))
        assertEquals("fallback.bin", OfflineDbImporter.sanitizeTempFilename("///...", "fallback.bin"))
    }

    @Test
    fun copyBounded_enforcesMaximumByteLimit() {
        val payload = ByteArray(1024) { 0x42 }
        val okOut = ByteArrayOutputStream()
        val copied = OfflineDbImporter.copyBounded(ByteArrayInputStream(payload), okOut, 1024L, "teste")
        assertEquals(1024L, copied)

        assertThrows(IllegalStateException::class.java) {
            OfflineDbImporter.copyBounded(ByteArrayInputStream(payload), ByteArrayOutputStream(), 512L, "teste")
        }
    }

    @Test
    fun networkValidator_acceptsHttpsAndBlocksHttpAndLocalTargets() {
        val valid = NetworkSecurityValidator.validateHttpsUrl(
            "https://raw.githubusercontent.com/damarals/biblias/master/sqlite/KJF.sqlite",
            resolveDns = false
        )
        assertEquals("https", valid.protocol)

        val blockedUrls = listOf(
            "http://github.com/file.sqlite",
            "file:///etc/passwd",
            "https://localhost/api",
            "https://127.0.0.1/admin",
            "https://10.0.0.1/internal",
            "https://172.16.5.4/internal",
            "https://192.168.1.1/router",
            "https://169.254.169.254/latest/meta-data/",
            "https://[::1]/loopback",
            "https://user:pass@github.com/repo"
        )
        for (url in blockedUrls) {
            assertThrows("Expected rejection for $url", IllegalArgumentException::class.java) {
                NetworkSecurityValidator.validateHttpsUrl(url, resolveDns = false)
            }
        }
    }

    @Test
    fun networkValidator_blocksDowngradeAndPrivateRedirects() {
        val base = URL("https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/voice.tar.bz2")
        assertThrows(IllegalArgumentException::class.java) {
            NetworkSecurityValidator.resolveSafeRedirectUrl(base, "http://objects.githubusercontent.com/voice.tar.bz2", resolveDns = false)
        }
        assertThrows(IllegalArgumentException::class.java) {
            NetworkSecurityValidator.resolveSafeRedirectUrl(base, "https://169.254.169.254/latest/meta-data/", resolveDns = false)
        }
        val safeRedirect = NetworkSecurityValidator.resolveSafeRedirectUrl(
            base,
            "https://objects.githubusercontent.com/github-production-release-asset/voice.tar.bz2",
            resolveDns = false
        )
        assertEquals("objects.githubusercontent.com", safeRedirect.host)
    }

    @Test
    fun networkValidator_ipClassificationBlocksPrivateAndAllowsPublic() {
        assertFalse(NetworkSecurityValidator.isPublicRoutableAddress(InetAddress.getByName("127.0.0.1")))
        assertFalse(NetworkSecurityValidator.isPublicRoutableAddress(InetAddress.getByName("10.1.2.3")))
        assertFalse(NetworkSecurityValidator.isPublicRoutableAddress(InetAddress.getByName("100.64.0.1")))
        assertFalse(NetworkSecurityValidator.isPublicRoutableAddress(InetAddress.getByName("169.254.169.254")))
        assertTrue(NetworkSecurityValidator.isPublicRoutableAddress(InetAddress.getByName("185.199.108.133")))
    }
}

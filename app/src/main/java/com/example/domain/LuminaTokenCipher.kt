package com.example.domain

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

internal object LuminaTokenCipher {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "emet_lumina_token_aes_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val ENCRYPTED_PREFIX = "enc:v1:"
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128

    @Volatile
    private var jvmFallbackKey: SecretKey? = null

    fun isEncrypted(storedValue: String): Boolean {
        return storedValue.startsWith(ENCRYPTED_PREFIX)
    }

    fun encrypt(plainToken: String): String {
        val clean = plainToken.trim()
        if (clean.isEmpty()) return ""
        val key = getOrCreateKey() ?: return ""
        return encryptWithKey(clean, key)
    }

    fun decrypt(storedValue: String): String {
        val trimmed = storedValue.trim()
        if (trimmed.isEmpty()) return ""
        if (!trimmed.startsWith(ENCRYPTED_PREFIX)) {
            // Legacy plaintext token: return for seamless migration on next write.
            return trimmed
        }
        val key = getExistingKey() ?: return ""
        return decryptWithKey(trimmed, key)
    }

    internal fun encryptWithKey(plainToken: String, key: SecretKey): String {
        val clean = plainToken.trim()
        if (clean.isEmpty()) return ""
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv ?: ByteArray(GCM_IV_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }
        val ciphertext = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
        return "$ENCRYPTED_PREFIX$encoded"
    }

    internal fun decryptWithKey(storedValue: String, key: SecretKey): String {
        val trimmed = storedValue.trim()
        if (trimmed.isEmpty()) return ""
        if (!trimmed.startsWith(ENCRYPTED_PREFIX)) return trimmed
        val payloadB64 = trimmed.removePrefix(ENCRYPTED_PREFIX)
        return runCatching {
            val combined = Base64.decode(payloadB64, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_LENGTH_BYTES) return@runCatching ""
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
            val ciphertext = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            val plainBytes = cipher.doFinal(ciphertext)
            String(plainBytes, Charsets.UTF_8).trim()
        }.getOrDefault("")
    }

    private fun getOrCreateKey(): SecretKey? {
        return runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return@runCatching existing

            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }.getOrElse {
            // In local JVM/Robolectric unit test environments where AndroidKeyStore is absent,
            // fall back to an ephemeral AES-256 in-memory key so AES-GCM roundtrip still executes.
            getOrCreateJvmFallbackKey()
        }
    }

    private fun getExistingKey(): SecretKey? {
        return runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            ks.getKey(KEY_ALIAS, null) as? SecretKey
        }.getOrElse {
            jvmFallbackKey
        }
    }

    @Synchronized
    private fun getOrCreateJvmFallbackKey(): SecretKey {
        jvmFallbackKey?.let { return it }
        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        return SecretKeySpec(bytes, "AES").also { jvmFallbackKey = it }
    }
}

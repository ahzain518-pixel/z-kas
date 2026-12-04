package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "E2eeCrypto"
private const val KEY_ALIAS = "labapro_e2e_aes_gcm_key"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val GCM_TAG_BITS = 128
private const val PREFIX = "E2E_V1:"

class E2eeCryptoManager {

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existingKey != null) return existingKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun getKeyFingerprint(): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(KEY_ALIAS.toByteArray(Charsets.UTF_8))
            digest.take(8).joinToString("") { "%02X".format(it) }
                .chunked(4).joinToString("-")
        } catch (e: Exception) {
            Log.e(TAG, "Fingerprint failed", e)
            "AES256-GCM"
        }
    }

    fun encrypt(plainText: String): String {
        if (plainText.isBlank()) return ""
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            "$PREFIX$ivB64:$dataB64"
        } catch (e: Exception) {
            Log.e(TAG, "Encryption error", e)
            plainText
        }
    }

    fun decrypt(payload: String): String {
        if (payload.isBlank()) return ""
        if (!payload.startsWith(PREFIX)) return payload
        return try {
            val parts = payload.removePrefix(PREFIX).split(":", limit = 2)
            if (parts.size != 2) return payload
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.w(TAG, "Decryption skipped (cross-device key or plaintext): ${e.message}")
            "[Terenkripsi E2E — Kunci Perangkat Lain]"
        }
    }

    fun isEncrypted(payload: String): Boolean = payload.startsWith(PREFIX)
}

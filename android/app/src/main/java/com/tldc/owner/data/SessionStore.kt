package com.tldc.owner.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SessionStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("tldc_session", Context.MODE_PRIVATE)

    private fun keyStore(): KeyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun key(): SecretKey {
        val ks = keyStore()
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    fun save(token: String, expiresAt: Long, username: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        val blob = Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
        prefs.edit().putString(KEY_TOKEN, blob).putLong(KEY_EXPIRES, expiresAt).putString(KEY_USERNAME, username).apply()
    }

    fun token(): String? {
        val blob = prefs.getString(KEY_TOKEN, null) ?: return null
        return try {
            val bytes = Base64.decode(blob, Base64.NO_WRAP)
            if (bytes.size < 13) return null
            val iv = bytes.copyOfRange(0, 12)
            val cipherText = bytes.copyOfRange(12, bytes.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun expiresAt(): Long = prefs.getLong(KEY_EXPIRES, 0)
    fun username(): String = prefs.getString(KEY_USERNAME, "") ?: ""

    fun clear() {
        prefs.edit().clear().apply()
        try {
            keyStore().deleteEntry(ALIAS)
        } catch (_: Exception) {
            // The ciphertext is gone even if the platform key cannot be removed.
        }
    }

    private companion object {
        const val ALIAS = "tldc.owner.session.v1"
        const val KEY_TOKEN = "token_enc"
        const val KEY_EXPIRES = "expires_at"
        const val KEY_USERNAME = "username"
    }
}

package com.rabitar.app.data.local

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
    fun contains(key: String): Boolean
    fun clear()
}

class SecureStorage internal constructor(
    private val store: KeyValueStore,
    private val keyProvider: () -> SecretKey
) {
    constructor(context: Context) : this(
        store = SharedPreferencesKeyValueStore(
            (context.applicationContext ?: context).getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE
            )
        ),
        keyProvider = ::getOrCreateKeystoreKey
    )

    fun putString(key: String, value: String?) {
        if (value == null) {
            store.remove(key)
            return
        }
        val encrypted = AesGcmCrypto.encrypt(value, keyProvider())
        store.putString(key, encrypted)
    }

    fun getString(key: String): String? {
        val envelope = store.getString(key) ?: return null
        val decrypted = AesGcmCrypto.decrypt(envelope, keyProvider())
        if (decrypted == null) {
            store.remove(key)
            return null
        }
        return decrypted
    }

    fun remove(key: String) {
        store.remove(key)
    }

    fun contains(key: String): Boolean = store.contains(key)

    fun clear() {
        store.clear()
    }

    private class SharedPreferencesKeyValueStore(
        private val prefs: SharedPreferences
    ) : KeyValueStore {
        override fun getString(key: String): String? = prefs.getString(key, null)

        override fun putString(key: String, value: String) {
            prefs.edit().putString(key, value).apply()
        }

        override fun remove(key: String) {
            prefs.edit().remove(key).apply()
        }

        override fun contains(key: String): Boolean = prefs.contains(key)

        override fun clear() {
            prefs.edit().clear().apply()
        }
    }

    private object AesGcmCrypto {
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val GCM_TAG_LENGTH_BYTES = GCM_TAG_LENGTH_BITS / 8
        private const val GCM_IV_LENGTH_BYTES = 12
        private const val ENVELOPE_VERSION = "v1"
        private val HEX_CHARS = "0123456789abcdef".toCharArray()

        fun encrypt(plaintext: String, secretKey: SecretKey): String {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            // Do not supply a hardcoded IV so Android Keystore enforces randomized encryption.
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            require(iv != null && iv.size == GCM_IV_LENGTH_BYTES) {
                "Unexpected GCM IV length"
            }
            val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            return "$ENVELOPE_VERSION:${bytesToHex(iv)}:${bytesToHex(ciphertext)}"
        }

        fun decrypt(envelope: String, secretKey: SecretKey): String? {
            val parts = envelope.split(':')
            if (parts.size != 3 || parts[0] != ENVELOPE_VERSION) return null

            val iv = hexToBytes(parts[1]) ?: return null
            if (iv.size != GCM_IV_LENGTH_BYTES) return null

            val ciphertext = hexToBytes(parts[2]) ?: return null
            if (ciphertext.size < GCM_TAG_LENGTH_BYTES) return null

            return try {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    secretKey,
                    GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
                )
                String(cipher.doFinal(ciphertext), Charsets.UTF_8)
            } catch (_: GeneralSecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }

        private fun bytesToHex(bytes: ByteArray): String {
            val chars = CharArray(bytes.size * 2)
            for (i in bytes.indices) {
                val v = bytes[i].toInt() and 0xFF
                chars[i * 2] = HEX_CHARS[v ushr 4]
                chars[i * 2 + 1] = HEX_CHARS[v and 0x0F]
            }
            return String(chars)
        }

        private fun hexToBytes(hex: String): ByteArray? {
            if (hex.length % 2 != 0) return null
            val out = ByteArray(hex.length / 2)
            for (i in out.indices) {
                val hi = hexDigit(hex[i * 2])
                val lo = hexDigit(hex[i * 2 + 1])
                if (hi < 0 || lo < 0) return null
                out[i] = ((hi shl 4) or lo).toByte()
            }
            return out
        }

        private fun hexDigit(c: Char): Int = when (c) {
            in '0'..'9' -> c - '0'
            in 'a'..'f' -> c - 'a' + 10
            in 'A'..'F' -> c - 'A' + 10
            else -> -1
        }
    }

    companion object {
        const val PREFS_NAME = "rabitar_secure_prefs"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "rabitar_secure_key_v1"
        private val keystoreLock = Any()

        private fun getOrCreateKeystoreKey(): SecretKey {
            synchronized(keystoreLock) {
                val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply {
                    load(null)
                }
                val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
                if (existing != null) return existing

                val keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    ANDROID_KEYSTORE
                )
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
                return keyGenerator.generateKey()
            }
        }
    }
}

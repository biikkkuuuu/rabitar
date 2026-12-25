package com.rabitar.app

import com.rabitar.app.data.local.KeyValueStore
import com.rabitar.app.data.local.SecureStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class SecureStorageTest {
    private lateinit var backingStore: InMemoryKeyValueStore
    private lateinit var secretKey: SecretKey
    private lateinit var secureStorage: SecureStorage

    @Before
    fun setUp() {
        backingStore = InMemoryKeyValueStore()
        val keyGenerator = KeyGenerator.getInstance("AES")
        keyGenerator.init(256)
        secretKey = keyGenerator.generateKey()
        secureStorage = SecureStorage(
            store = backingStore,
            keyProvider = { secretKey }
        )
    }

    @Test
    fun roundTripSupportsAsciiUnicodeAndEmptyWithoutPlaintextStorage() {
        val samples = mapOf(
            "ascii" to "AIzaSy-test-key-0123456789",
            "unicode" to "रबितार नौकरी खोज · München · 東京",
            "empty" to ""
        )

        samples.forEach { (key, value) ->
            secureStorage.putString(key, value)
            val raw = backingStore.getString(key)
            assertNotNull("Expected encrypted envelope for $key", raw)
            assertTrue("Expected v1 envelope for $key", raw!!.startsWith("v1:"))
            if (value.isNotEmpty()) {
                assertFalse(
                    "Raw stored value must not contain plaintext for $key",
                    raw.contains(value)
                )
            }
            assertEquals(value, secureStorage.getString(key))
        }
    }

    @Test
    fun encryptingSamePlaintextTwiceGeneratesDistinctIvAndEnvelope() {
        val secret = "same-sensitive-token-value"
        secureStorage.putString("token", secret)
        val firstRaw = backingStore.getString("token")!!
        val firstIv = firstRaw.split(':')[1]

        secureStorage.putString("token", secret)
        val secondRaw = backingStore.getString("token")!!
        val secondIv = secondRaw.split(':')[1]

        assertNotEquals("Each encryption must produce a distinct envelope", firstRaw, secondRaw)
        assertNotEquals("Each encryption must generate a fresh random IV", firstIv, secondIv)
        assertEquals(secret, secureStorage.getString("token"))
    }

    @Test
    fun tamperingCiphertextOrIvReturnsNullAndRemovesCorruptedEntry() {
        val key = "api_key"
        secureStorage.putString(key, "secret-value-1")
        val ciphertextParts = backingStore.getString(key)!!.split(':').toMutableList()
        ciphertextParts[2] = flipFirstHexChar(ciphertextParts[2])
        backingStore.putString(key, ciphertextParts.joinToString(":"))

        assertNull(secureStorage.getString(key))
        assertFalse(secureStorage.contains(key))

        secureStorage.putString(key, "secret-value-2")
        val ivParts = backingStore.getString(key)!!.split(':').toMutableList()
        ivParts[1] = flipFirstHexChar(ivParts[1])
        backingStore.putString(key, ivParts.joinToString(":"))

        assertNull(secureStorage.getString(key))
        assertFalse(secureStorage.contains(key))
    }

    @Test
    fun putNullRemoveAndClearStayConsistentWithContains() {
        secureStorage.putString("a", "alpha")
        assertTrue(secureStorage.contains("a"))

        secureStorage.putString("a", null)
        assertFalse(secureStorage.contains("a"))
        assertNull(secureStorage.getString("a"))

        secureStorage.putString("b", "beta")
        secureStorage.putString("c", "gamma")
        secureStorage.remove("b")
        assertFalse(secureStorage.contains("b"))
        assertNull(secureStorage.getString("b"))
        assertTrue(secureStorage.contains("c"))
        assertEquals("gamma", secureStorage.getString("c"))

        secureStorage.clear()
        assertFalse(secureStorage.contains("c"))
        assertNull(secureStorage.getString("c"))
    }

    @Test
    fun nonV1AndMalformedValuesReturnNullSafelyAndCleanUp() {
        val malformedEntries = listOf(
            "plaintext-legacy-api-key",
            "v0:00112233445566778899aabb:00112233445566778899aabbccddeeff",
            "v1:not-hex:00112233445566778899aabbccddeeff",
            "v1:0011:00112233445566778899aabbccddeeff",
            "v1:00112233445566778899aabb:0011",
            "v1:only-two-parts",
            ""
        )

        malformedEntries.forEachIndexed { index, raw ->
            val key = "bad_$index"
            backingStore.putString(key, raw)
            assertNull("Expected null for malformed input '$raw'", secureStorage.getString(key))
            assertFalse("Expected entry '$key' to be cleaned up", secureStorage.contains(key))
        }
    }

    private fun flipFirstHexChar(hex: String): String {
        val replacement = if (hex[0] == '0') '1' else '0'
        return replacement + hex.substring(1)
    }

    private class InMemoryKeyValueStore : KeyValueStore {
        private val data = mutableMapOf<String, String>()

        override fun getString(key: String): String? = data[key]

        override fun putString(key: String, value: String) {
            data[key] = value
        }

        override fun remove(key: String) {
            data.remove(key)
        }

        override fun contains(key: String): Boolean = data.containsKey(key)

        override fun clear() {
            data.clear()
        }
    }
}

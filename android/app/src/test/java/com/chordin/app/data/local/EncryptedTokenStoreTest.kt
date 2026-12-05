package com.chordin.app.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File
import java.nio.file.Files
import java.security.GeneralSecurityException
import java.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EncryptedTokenStoreTest {

    /** Cipher palsu yang bisa dibalik; `failDecrypt` meniru kunci Keystore yang hilang. */
    private class FakeCipher : TokenCipher {
        var failDecrypt = false
        override fun encrypt(plain: String): String =
            Base64.getEncoder().encodeToString(plain.reversed().toByteArray())

        override fun decrypt(encoded: String): String {
            if (failDecrypt) throw GeneralSecurityException("key invalidated")
            return String(Base64.getDecoder().decode(encoded)).reversed()
        }
    }

    private lateinit var dir: File
    private lateinit var scope: CoroutineScope
    private lateinit var dataStore: DataStore<Preferences>
    private val cipher = FakeCipher()
    private val failures = mutableListOf<Throwable>()

    @Before
    fun setUp() {
        dir = Files.createTempDirectory("token-store").toFile()
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        dataStore = PreferenceDataStoreFactory.create(scope = scope) { File(dir, "session.preferences_pb") }
    }

    @After
    fun tearDown() {
        scope.cancel()
        dir.deleteRecursively()
    }

    private fun store() = EncryptedTokenStore(dataStore, cipher) { failures += it }

    @Test
    fun `get returns null when nothing saved`() = runTest {
        assertNull(store().get())
    }

    @Test
    fun `save then get returns token and file holds no plaintext`() = runTest {
        val store = store()

        store.save("secret-token-42")

        assertEquals("secret-token-42", store.get())
        val bytes = File(dir, "session.preferences_pb").readText(Charsets.ISO_8859_1)
        assertFalse(bytes.contains("secret-token-42"))
    }

    @Test
    fun `persisted token is decrypted by a fresh store instance`() = runTest {
        store().save("persisted")

        assertEquals("persisted", store().get())
    }

    @Test
    fun `clear removes token`() = runTest {
        val store = store()
        store.save("abc")

        store.clear()

        assertNull(store.get())
        assertNull(store().get())
    }

    @Test
    fun `undecryptable token returns null and is removed`() = runTest {
        store().save("abc")
        cipher.failDecrypt = true

        assertNull(store().get())
        assertTrue(failures.single() is GeneralSecurityException)

        cipher.failDecrypt = false
        assertNull(store().get())
    }
}

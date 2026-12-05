package com.chordin.app.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * [TokenStore] di DataStore Preferences; hanya ciphertext dari [TokenCipher] yang ditulis ke disk.
 *
 * Token yang tidak bisa didekripsi (kunci Keystore hilang setelah restore atau di-reset) dianggap tidak ada
 * dan dihapus, sehingga user diarahkan login ulang alih-alih crash. Token di-cache di memori setelah dibaca
 * pertama kali agar interceptor tidak mendekripsi pada setiap request.
 */
class EncryptedTokenStore(
    private val dataStore: DataStore<Preferences>,
    private val cipher: TokenCipher,
    private val onDecryptFailure: (GeneralSecurityException) -> Unit = {},
) : TokenStore {

    private val mutex = Mutex()
    private var cache: Cached? = null

    override suspend fun get(): String? = mutex.withLock {
        cache?.let { return@withLock it.token }
        val stored = dataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .first()[KEY_TOKEN]
        val token = stored?.let(::decryptOrNull)
        if (stored != null && token == null) dataStore.edit { it.remove(KEY_TOKEN) }
        cache = Cached(token)
        token
    }

    override suspend fun save(token: String) = mutex.withLock {
        val encrypted = cipher.encrypt(token)
        dataStore.edit { it[KEY_TOKEN] = encrypted }
        cache = Cached(token)
    }

    override suspend fun clear() = mutex.withLock {
        dataStore.edit { it.remove(KEY_TOKEN) }
        cache = Cached(null)
    }

    private fun decryptOrNull(encoded: String): String? = try {
        cipher.decrypt(encoded)
    } catch (e: GeneralSecurityException) {
        onDecryptFailure(e)
        null
    }

    private class Cached(val token: String?)

    private companion object {
        val KEY_TOKEN = stringPreferencesKey("auth_token")
    }
}

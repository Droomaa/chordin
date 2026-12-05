package com.chordin.app.data.local

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256/GCM dengan kunci di Android Keystore (kunci tidak pernah keluar dari Keystore).
 * Format keluaran: Base64(iv 12 byte + ciphertext dengan tag).
 *
 * Dipakai sebagai pengganti `androidx.security:security-crypto`, yang seluruh API-nya deprecated sejak 1.1.0.
 */
class KeystoreTokenCipher(private val alias: String = DEFAULT_ALIAS) : TokenCipher {

    override fun encrypt(plain: String): String = guard {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        Base64.getEncoder().encodeToString(cipher.iv + encrypted)
    }

    override fun decrypt(encoded: String): String = guard {
        val bytes = Base64.getDecoder().decode(encoded)
        if (bytes.size <= IV_BYTES) throw GeneralSecurityException("ciphertext too short")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
        String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES), Charsets.UTF_8)
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_BITS)
                .build(),
        )
        return generator.generateKey()
    }

    /** Menyeragamkan kegagalan Keystore dan Base64 menjadi [GeneralSecurityException]. */
    private inline fun <T> guard(block: () -> T): T = try {
        block()
    } catch (e: GeneralSecurityException) {
        throw e
    } catch (e: ProviderException) {
        throw GeneralSecurityException("keystore failure", e)
    } catch (e: IllegalArgumentException) {
        throw GeneralSecurityException("malformed ciphertext", e)
    }

    private companion object {
        const val DEFAULT_ALIAS = "chordin_token_key"
        const val KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
        const val KEY_BITS = 256
    }
}

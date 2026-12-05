package com.chordin.app.data.local

import java.security.GeneralSecurityException

/** Enkripsi teks token. Kedua fungsi melempar [GeneralSecurityException] bila gagal. */
interface TokenCipher {
    fun encrypt(plain: String): String
    fun decrypt(encoded: String): String
}

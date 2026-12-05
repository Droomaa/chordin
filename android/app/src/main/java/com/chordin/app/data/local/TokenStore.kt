package com.chordin.app.data.local

/** Penyimpanan token Sanctum. Implementasi produksi wajib mengenkripsi token di disk. */
interface TokenStore {
    suspend fun get(): String?
    suspend fun save(token: String)
    suspend fun clear()
}

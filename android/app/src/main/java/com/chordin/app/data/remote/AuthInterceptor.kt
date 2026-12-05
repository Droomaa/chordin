package com.chordin.app.data.remote

import com.chordin.app.data.local.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Menambah `Accept: application/json` dan `Authorization: Bearer <token>` bila token ada dan request belum
 * membawa header Authorization sendiri (misalnya [ChordInApi.revokeToken]).
 * Berjalan di thread OkHttp, sehingga `runBlocking` tidak memblokir main thread; token di-cache oleh
 * [com.chordin.app.data.local.EncryptedTokenStore].
 */
class AuthInterceptor(private val tokenStore: TokenStore) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = if (original.header("Authorization") == null) runBlocking { tokenStore.get() } else null
        val request = original.newBuilder()
            .header("Accept", "application/json")
            .apply { if (token != null) header("Authorization", "Bearer $token") }
            .build()
        return chain.proceed(request)
    }
}

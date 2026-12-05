package com.chordin.app.data

import com.chordin.app.data.local.TokenStore

/** TokenStore di memori untuk tes JVM. */
class FakeTokenStore(var token: String? = null) : TokenStore {
    var clearCount = 0
        private set

    override suspend fun get(): String? = token

    override suspend fun save(token: String) {
        this.token = token
    }

    override suspend fun clear() {
        token = null
        clearCount++
    }
}

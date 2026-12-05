package com.chordin.app.data.repo

import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.ChordInApi
import com.chordin.app.data.remote.safeApiCall
import com.chordin.app.domain.User
import javax.inject.Inject

/** Langganan mock (PRD F5): `POST /subscription/mock-upgrade`, lalu `GET /me`. */
class SubscriptionRepository @Inject constructor(
    private val api: ChordInApi,
    private val sessionManager: SessionManager,
    private val userRepository: UserRepository,
) {
    /**
     * Gagal di mock-upgrade dikembalikan apa adanya. Bila upgrade sukses tetapi `GET /me` gagal,
     * user dari respons upgrade dipakai: server sudah mencatat premium.
     */
    suspend fun upgrade(): ApiResult<User> {
        val upgraded = safeApiCall(sessionManager) { api.mockUpgrade().data.toDomain() }
        if (upgraded !is ApiResult.Success) return upgraded
        userRepository.set(upgraded.value)
        return when (val refreshed = userRepository.me()) {
            is ApiResult.Success -> refreshed
            is ApiResult.Failure -> upgraded
        }
    }
}

package com.chordin.app.data.repo

import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.ChordInApi
import com.chordin.app.data.remote.dto.UserDto
import com.chordin.app.data.remote.safeApiCall
import com.chordin.app.domain.User
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * User yang sedang masuk. [current] di-cache di memori agar navbar (tab Plus) dan Profile memakai status
 * premium yang sama; status premium tetap ditegakkan server.
 */
@Singleton
class UserRepository @Inject constructor(
    private val api: ChordInApi,
    private val sessionManager: SessionManager,
) {
    private val _current = MutableStateFlow<User?>(null)
    val current: StateFlow<User?> = _current.asStateFlow()

    /** `GET /me`; sukses memperbarui [current], gagal membiarkan cache. */
    suspend fun me(): ApiResult<User> {
        val result = safeApiCall(sessionManager) { api.me().data.toDomain() }
        if (result is ApiResult.Success) _current.value = result.value
        return result
    }

    fun set(user: User) {
        _current.value = user
    }

    /**
     * Server menolak dengan 403 PREMIUM_REQUIRED: cache yang masih premium sudah basi (mis. langganan
     * berakhir saat aplikasi terbuka), jadi diturunkan ke Free agar navbar dan Subscribe memakai status server.
     */
    fun onPremiumRequired() {
        _current.value = _current.value?.copy(isPremium = false)
    }

    fun clear() {
        _current.value = null
    }
}

internal fun UserDto.toDomain(): User = User(id = id, name = name, email = email, isPremium = isPremium)

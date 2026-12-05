package com.chordin.app.data.repo

import com.chordin.app.data.local.TokenStore
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.AppError
import javax.inject.Inject

enum class StartDestination { Home, Login, Retry }

/** Menentukan layar pertama saat aplikasi dibuka (PRD F1, auto-login). */
class SessionRepository @Inject constructor(
    private val tokenStore: TokenStore,
    private val userRepository: UserRepository,
) {
    /**
     * Tanpa token → Login. Token ada: `GET /me` sukses → Home; 401 → Login (token sudah dihapus oleh
     * [com.chordin.app.data.SessionManager]); kegagalan lain → Retry dengan token tetap tersimpan.
     */
    suspend fun resolveStart(): StartDestination {
        if (tokenStore.get() == null) return StartDestination.Login
        return when (val result = userRepository.me()) {
            is ApiResult.Success -> StartDestination.Home
            is ApiResult.Failure ->
                if (result.error == AppError.Unauthenticated) StartDestination.Login else StartDestination.Retry
        }
    }
}

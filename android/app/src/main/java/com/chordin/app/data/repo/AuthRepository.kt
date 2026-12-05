package com.chordin.app.data.repo

import com.chordin.app.data.SessionManager
import com.chordin.app.data.local.TokenStore
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.remote.ChordInApi
import com.chordin.app.data.remote.dto.AuthTokenDto
import com.chordin.app.data.remote.dto.LoginRequestDto
import com.chordin.app.data.remote.dto.RegisterRequestDto
import com.chordin.app.data.remote.safeApiCall
import com.chordin.app.domain.User
import java.io.IOException
import java.security.GeneralSecurityException
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class AuthRepository @Inject constructor(
    private val api: ChordInApi,
    private val tokenStore: TokenStore,
    private val sessionManager: SessionManager,
    private val userRepository: UserRepository,
) {
    suspend fun login(email: String, password: String): ApiResult<User> =
        authenticate { api.login(LoginRequestDto(email, password)).data }

    suspend fun register(name: String, email: String, password: String, confirmation: String): ApiResult<User> =
        authenticate { api.register(RegisterRequestDto(name, email, password, confirmation)).data }

    /** Mencabut token di server bila bisa; token lokal dan cache user selalu dihapus, juga bila panggilan gagal. */
    suspend fun logout() {
        try {
            safeApiCall(sessionManager) { api.logout() }
        } finally {
            withContext(NonCancellable) { tokenStore.clear() }
            userRepository.clear()
        }
    }

    private suspend fun authenticate(call: suspend () -> AuthTokenDto): ApiResult<User> =
        when (val result = safeApiCall(sessionManager, call)) {
            is ApiResult.Failure -> result
            is ApiResult.Success -> try {
                tokenStore.save(result.value.token)
                val user = result.value.user.toDomain()
                userRepository.set(user)
                ApiResult.Success(user)
            } catch (_: GeneralSecurityException) {
                revokeQuietly(result.value.token)
                ApiResult.Failure(AppError.Storage)
            }
        }

    /**
     * Token yang tidak bisa disimpan tidak akan pernah dipakai lagi; cabut di server agar tidak aktif 30 hari.
     * Best effort: kegagalan jaringan atau HTTP diabaikan, pembatalan tetap diteruskan.
     */
    private suspend fun revokeQuietly(token: String) {
        try {
            api.revokeToken("Bearer $token")
        } catch (_: IOException) {
        } catch (_: HttpException) {
        }
    }
}

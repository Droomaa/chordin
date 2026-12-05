package com.chordin.app.data.repo

import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.ChordInApi
import com.chordin.app.data.remote.dto.UserDto
import com.chordin.app.data.remote.safeApiCall
import com.chordin.app.domain.User
import javax.inject.Inject

class UserRepository @Inject constructor(
    private val api: ChordInApi,
    private val sessionManager: SessionManager,
) {
    suspend fun me(): ApiResult<User> = safeApiCall(sessionManager) { api.me().data.toDomain() }
}

internal fun UserDto.toDomain(): User = User(id = id, name = name, email = email, isPremium = isPremium)

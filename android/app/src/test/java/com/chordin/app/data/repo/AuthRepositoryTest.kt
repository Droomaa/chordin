package com.chordin.app.data.repo

import com.chordin.app.data.FakeChordInApi
import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.remote.dto.AuthTokenDto
import com.chordin.app.data.remote.dto.RegisterRequestDto
import com.chordin.app.domain.User
import java.security.GeneralSecurityException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthRepositoryTest {

    private val api = FakeChordInApi()
    private val store = FakeTokenStore()
    private val session = SessionManager(store)
    private val users = UserRepository(api, session)
    private val repo = AuthRepository(api, store, session, users)
    private val user = User(1, "Sandi", "sandi@chordin.test", isPremium = false)

    @Test
    fun `login saves token and returns user`() = runTest {
        api.onLogin = { AuthTokenDto(FakeChordInApi.USER, "tok-login") }

        val result = repo.login("sandi@chordin.test", "password1")

        assertEquals(ApiResult.Success(user), result)
        assertEquals("tok-login", store.token)
        assertEquals(user, users.current.value)
    }

    @Test
    fun `failed login does not save token`() = runTest {
        api.onLogin = {
            throw FakeChordInApi.httpError(401, """{"message":"x","code":"INVALID_CREDENTIALS"}""")
        }

        val result = repo.login("sandi@chordin.test", "wrongpass")

        assertEquals(ApiResult.Failure(AppError.InvalidCredentials), result)
        assertNull(store.token)
    }

    @Test
    fun `register sends confirmation and saves token`() = runTest {
        api.onRegister = { AuthTokenDto(FakeChordInApi.USER, "tok-register") }

        val result = repo.register("Sandi", "sandi@chordin.test", "password1", "password1")

        assertEquals(ApiResult.Success(user), result)
        assertEquals("tok-register", store.token)
        assertEquals(
            RegisterRequestDto("Sandi", "sandi@chordin.test", "password1", "password1"),
            api.registrations.single(),
        )
    }

    @Test
    fun `token that cannot be stored maps to Storage`() = runTest {
        api.onLogin = { AuthTokenDto(FakeChordInApi.USER, "tok") }
        val failingStore = object : com.chordin.app.data.local.TokenStore {
            override suspend fun get(): String? = null
            override suspend fun save(token: String) = throw GeneralSecurityException("keystore")
            override suspend fun clear() = Unit
        }
        val repo = AuthRepository(api, failingStore, SessionManager(failingStore), UserRepository(api, SessionManager(failingStore)))

        assertEquals(ApiResult.Failure(AppError.Storage), repo.login("sandi@chordin.test", "password1"))
        assertEquals(listOf("Bearer tok"), api.revokedAuthorizations)
    }

    @Test
    fun `failed revoke after storage failure still maps to Storage`() = runTest {
        api.onLogin = { AuthTokenDto(FakeChordInApi.USER, "tok") }
        api.onRevoke = { throw FakeChordInApi.offline() }
        val failingStore = object : com.chordin.app.data.local.TokenStore {
            override suspend fun get(): String? = null
            override suspend fun save(token: String) = throw GeneralSecurityException("keystore")
            override suspend fun clear() = Unit
        }
        val repo = AuthRepository(api, failingStore, SessionManager(failingStore), UserRepository(api, SessionManager(failingStore)))

        assertEquals(ApiResult.Failure(AppError.Storage), repo.login("sandi@chordin.test", "password1"))
    }

    @Test
    fun `logout clears token even when api call fails`() = runTest {
        users.set(user)
        store.token = "tok"
        api.onLogout = { throw FakeChordInApi.offline() }

        repo.logout()

        assertEquals(1, api.logoutCalls)
        assertNull(store.token)
        assertNull(users.current.value)
    }
}

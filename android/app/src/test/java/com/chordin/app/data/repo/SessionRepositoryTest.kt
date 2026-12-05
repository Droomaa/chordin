package com.chordin.app.data.repo

import com.chordin.app.data.FakeChordInApi
import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionRepositoryTest {

    private val api = FakeChordInApi()

    private fun repo(store: FakeTokenStore): SessionRepository {
        val session = SessionManager(store)
        return SessionRepository(store, UserRepository(api, session))
    }

    @Test
    fun `no token resolves to Login without calling api`() = runTest {
        api.onMe = { error("must not be called") }

        assertEquals(StartDestination.Login, repo(FakeTokenStore(null)).resolveStart())
    }

    @Test
    fun `token with successful me resolves to Home`() = runTest {
        api.onMe = { FakeChordInApi.USER }
        val store = FakeTokenStore("tok")

        assertEquals(StartDestination.Home, repo(store).resolveStart())
        assertEquals("tok", store.token)
    }

    @Test
    fun `401 resolves to Login and clears token`() = runTest {
        api.onMe = { throw FakeChordInApi.unauthenticated() }
        val store = FakeTokenStore("tok")

        assertEquals(StartDestination.Login, repo(store).resolveStart())
        assertNull(store.token)
    }

    @Test
    fun `network failure resolves to Retry and keeps token`() = runTest {
        api.onMe = { throw FakeChordInApi.offline() }
        val store = FakeTokenStore("tok")

        assertEquals(StartDestination.Retry, repo(store).resolveStart())
        assertEquals("tok", store.token)
    }

    @Test
    fun `server error resolves to Retry and keeps token`() = runTest {
        api.onMe = { throw FakeChordInApi.httpError(500, "<html>") }
        val store = FakeTokenStore("tok")

        assertEquals(StartDestination.Retry, repo(store).resolveStart())
        assertEquals("tok", store.token)
    }
}

package com.chordin.app.data.repo

import com.chordin.app.data.FakeChordInApi
import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import com.chordin.app.domain.User
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UserRepositoryTest {

    private val api = FakeChordInApi()
    private val repo = UserRepository(api, SessionManager(FakeTokenStore("tok")))

    @Test
    fun `me success caches current user`() = runTest {
        api.onMe = { FakeChordInApi.PREMIUM_USER }

        repo.me()

        assertEquals(User(1, "Sandi", "sandi@chordin.test", isPremium = true), repo.current.value)
    }

    @Test
    fun `me failure keeps cached user`() = runTest {
        repo.set(User(1, "Sandi", "sandi@chordin.test", isPremium = false))
        api.onMe = { throw FakeChordInApi.offline() }

        repo.me()

        assertEquals(false, repo.current.value?.isPremium)
    }

    @Test
    fun `premium required downgrades cached user to free`() = runTest {
        repo.set(User(1, "Sandi", "sandi@chordin.test", isPremium = true))

        repo.onPremiumRequired()

        assertEquals(User(1, "Sandi", "sandi@chordin.test", isPremium = false), repo.current.value)
    }

    @Test
    fun `premium required without cached user stays empty`() = runTest {
        repo.onPremiumRequired()

        assertNull(repo.current.value)
    }

    @Test
    fun `clear removes current user`() = runTest {
        repo.set(User(1, "Sandi", "sandi@chordin.test", isPremium = false))

        repo.clear()

        assertNull(repo.current.value)
    }
}

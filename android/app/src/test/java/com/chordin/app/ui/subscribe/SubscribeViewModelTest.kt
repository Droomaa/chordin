package com.chordin.app.ui.subscribe

import com.chordin.app.MainDispatcherRule
import com.chordin.app.data.FakeChordInApi
import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import com.chordin.app.data.repo.SubscriptionRepository
import com.chordin.app.data.repo.UserRepository
import com.chordin.app.domain.User
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SubscribeViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val api = FakeChordInApi()
    private val session = SessionManager(FakeTokenStore("tok"))
    private val users = UserRepository(api, session)
    private val free = User(1, "Sandi", "sandi@chordin.test", isPremium = false)

    private fun vm() = SubscribeViewModel(SubscriptionRepository(api, session, users), users)

    @Test
    fun `upgrade success refreshes user and signals return`() = runTest {
        users.set(free)
        api.onMockUpgrade = { FakeChordInApi.PREMIUM_USER }
        api.onMe = { FakeChordInApi.PREMIUM_USER }
        val vm = vm()

        vm.subscribe()

        assertTrue(vm.state.value.upgraded)
        assertFalse(vm.state.value.processing)
        assertNull(vm.state.value.message)
        assertEquals(true, users.current.value?.isPremium)
        assertEquals(1, api.mockUpgradeCalls)
    }

    @Test
    fun `upgrade still succeeds when refreshing me fails`() = runTest {
        users.set(free)
        api.onMockUpgrade = { FakeChordInApi.PREMIUM_USER }
        api.onMe = { throw FakeChordInApi.offline() }
        val vm = vm()

        vm.subscribe()

        assertTrue(vm.state.value.upgraded)
        assertEquals(true, users.current.value?.isPremium)
    }

    @Test
    fun `upgrade failure exposes error`() = runTest {
        users.set(free)
        api.onMockUpgrade = { throw FakeChordInApi.offline() }
        val vm = vm()

        vm.subscribe()

        assertFalse(vm.state.value.upgraded)
        assertFalse(vm.state.value.processing)
        assertEquals(SubscribeMessage.NETWORK, vm.state.value.message)
        assertEquals(false, users.current.value?.isPremium)
    }

    @Test
    fun `disabled mock subscription shows unavailable message`() = runTest {
        users.set(free)
        api.onMockUpgrade = { throw FakeChordInApi.httpError(404, """{"message":"x","code":"NOT_FOUND"}""") }
        val vm = vm()

        vm.subscribe()

        assertEquals(SubscribeMessage.UNAVAILABLE, vm.state.value.message)
    }

    @Test
    fun `premium user opening subscribe is redirected home`() = runTest {
        users.set(free.copy(isPremium = true))
        val vm = vm()

        assertEquals(SubscribeEvent.RedirectHome, async { vm.events.first() }.await())
        assertEquals(0, api.mockUpgradeCalls)
    }
}

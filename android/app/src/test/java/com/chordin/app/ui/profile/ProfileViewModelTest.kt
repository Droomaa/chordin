package com.chordin.app.ui.profile

import com.chordin.app.MainDispatcherRule
import com.chordin.app.ViewModelsRule
import com.chordin.app.data.FakeChordInApi
import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import com.chordin.app.data.local.TempPreferences
import com.chordin.app.data.local.ThemeRepository
import com.chordin.app.data.repo.AuthRepository
import com.chordin.app.data.repo.UserRepository
import com.chordin.app.domain.User
import com.chordin.app.ui.theme.ThemeMode
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain

class ProfileViewModelTest {

    private val main = MainDispatcherRule()
    val prefs = TempPreferences()
    private val viewModels = ViewModelsRule()

    /** Urutan bongkar: ViewModel dibersihkan, DataStore ditutup, lalu Dispatchers.Main di-reset. */
    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(main).around(prefs).around(viewModels)

    private val api = FakeChordInApi()
    private val store = FakeTokenStore("tok")
    private val session = SessionManager(store)
    private val users = UserRepository(api, session)
    private val free = User(1, "Sandi", "sandi@chordin.test", isPremium = false)

    private fun vm() = viewModels.create { ProfileViewModel(users, AuthRepository(api, store, session, users), ThemeRepository(prefs.dataStore)) }

    @Test
    fun `shows cached user and refreshes it from api`() = runTest {
        users.set(free)
        api.onMe = { FakeChordInApi.PREMIUM_USER }

        val state = vm().state.value

        assertEquals(free.copy(isPremium = true), state.user)
        assertFalse(state.loading)
    }

    @Test
    fun `shows error when user cannot be loaded and retry recovers`() = runTest {
        api.onMe = { throw FakeChordInApi.offline() }
        val vm = vm()
        assertTrue(vm.state.value.error)
        assertNull(vm.state.value.user)

        api.onMe = { FakeChordInApi.USER }
        vm.retry()

        assertFalse(vm.state.value.error)
        assertEquals(free, vm.state.value.user)
    }

    @Test
    fun `logout clears token and signals navigation to login`() = runTest {
        users.set(free)
        api.onMe = { FakeChordInApi.USER }
        val vm = vm()
        val event = async { vm.events.first() }

        vm.logout()

        assertEquals(ProfileEvent.LoggedOut, event.await())
        assertNull(store.token)
        assertNull(users.current.value)
    }

    @Test
    fun `theme selection is persisted`() = runTest {
        users.set(free)
        api.onMe = { FakeChordInApi.USER }
        val vm = vm()

        vm.setTheme(ThemeMode.DARK)

        assertEquals(ThemeMode.DARK, vm.state.first { it.themeMode == ThemeMode.DARK }.themeMode)
        assertEquals(ThemeMode.DARK, ThemeRepository(prefs.dataStore).mode.first())
    }
}

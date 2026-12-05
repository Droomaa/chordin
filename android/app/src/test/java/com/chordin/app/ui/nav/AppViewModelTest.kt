package com.chordin.app.ui.nav

import com.chordin.app.MainDispatcherRule
import com.chordin.app.ViewModelsRule
import com.chordin.app.data.FakeChordInApi
import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import com.chordin.app.data.local.TempPreferences
import com.chordin.app.data.local.ThemeRepository
import com.chordin.app.data.repo.UserRepository
import com.chordin.app.domain.User
import com.chordin.app.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain

class AppViewModelTest {

    private val main = MainDispatcherRule()
    val prefs = TempPreferences()
    private val viewModels = ViewModelsRule()

    /** Urutan bongkar: ViewModel dibersihkan, DataStore ditutup, lalu Dispatchers.Main di-reset. */
    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(main).around(prefs).around(viewModels)

    private val store = FakeTokenStore("tok")
    private val session = SessionManager(store)
    private val users = UserRepository(FakeChordInApi(), session)

    private fun vm() = viewModels.create { AppViewModel(session, users, ThemeRepository(prefs.dataStore)) }

    @Test
    fun `session expiry clears current user and emits logged out`() = runTest {
        users.set(User(1, "Sandi", "sandi@chordin.test", isPremium = true))
        val vm = vm()
        val event = async(start = CoroutineStart.UNDISPATCHED) { vm.loggedOut.first() }

        session.onUnauthenticated()

        assertEquals(Unit, event.await())
        assertNull(users.current.value)
        assertEquals(false, vm.isPremium.value)
    }

    @Test
    fun `theme mode follows repository`() = runTest {
        val vm = vm()

        ThemeRepository(prefs.dataStore).set(ThemeMode.LIGHT)

        assertEquals(ThemeMode.LIGHT, vm.themeMode.first { it == ThemeMode.LIGHT })
    }
}

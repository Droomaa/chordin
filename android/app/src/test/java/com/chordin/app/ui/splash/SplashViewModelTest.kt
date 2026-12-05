package com.chordin.app.ui.splash

import com.chordin.app.MainDispatcherRule
import com.chordin.app.data.FakeChordInApi
import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import com.chordin.app.data.repo.SessionRepository
import com.chordin.app.data.repo.StartDestination
import com.chordin.app.data.repo.UserRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SplashViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val api = FakeChordInApi()
    private val store = FakeTokenStore("tok")

    private fun vm() = SplashViewModel(SessionRepository(store, UserRepository(api, SessionManager(store))))

    @Test
    fun `resolves start destination on creation`() = runTest {
        api.onMe = { FakeChordInApi.USER }

        assertEquals(SplashUiState.Ready(StartDestination.Home), vm().state.value)
    }

    @Test
    fun `retry resolves again after network failure`() = runTest {
        api.onMe = { throw FakeChordInApi.offline() }
        val vm = vm()
        assertEquals(SplashUiState.Ready(StartDestination.Retry), vm.state.value)

        api.onMe = { FakeChordInApi.USER }
        vm.retry()

        assertEquals(SplashUiState.Ready(StartDestination.Home), vm.state.value)
    }
}

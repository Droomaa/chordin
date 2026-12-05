package com.chordin.app.ui.auth

import com.chordin.app.MainDispatcherRule
import com.chordin.app.data.FakeChordInApi
import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.dto.AuthTokenDto
import com.chordin.app.data.repo.AuthRepository
import com.chordin.app.data.repo.UserRepository
import com.chordin.app.domain.User
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AuthViewModelsTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val api = FakeChordInApi()
    private val store = FakeTokenStore()
    private val vm by lazy { AuthViewModel(SessionManager(store).let { AuthRepository(api, store, it, UserRepository(api, it)) }) }

    private fun fillLogin() {
        vm.onEmailChange(" sandi@chordin.test ")
        vm.onPasswordChange("password1")
    }

    @Test
    fun `login failure with validation errors exposes field errors`() = runTest {
        api.onLogin = {
            throw FakeChordInApi.httpError(
                422,
                """{"message":"x","code":"VALIDATION_ERROR","errors":{
                   "email":["The email field must be a valid email address."],
                   "password":["The password field is required."]}}""",
            )
        }
        fillLogin()

        vm.submit()

        val state = vm.state.value
        assertEquals("The email field must be a valid email address.", state.fieldErrors[AuthField.EMAIL])
        assertEquals("The password field is required.", state.fieldErrors[AuthField.PASSWORD])
        assertNull(state.message)
        assertFalse(state.loading)
    }

    @Test
    fun `register with mismatched confirmation shows field error from api`() = runTest {
        api.onRegister = {
            throw FakeChordInApi.httpError(
                422,
                """{"message":"x","code":"VALIDATION_ERROR",
                   "errors":{"password":["The password field confirmation does not match."]}}""",
            )
        }
        vm.onModeChange(AuthMode.REGISTER)
        vm.onNameChange(" Sandi ")
        vm.onEmailChange("sandi@chordin.test")
        vm.onPasswordChange("password1")
        vm.onPasswordConfirmationChange("different1")

        vm.submit()

        assertEquals("different1", api.registrations.single().passwordConfirmation)
        assertEquals("Sandi", api.registrations.single().name)
        assertEquals(
            "The password field confirmation does not match.",
            vm.state.value.fieldErrors[AuthField.PASSWORD],
        )
    }

    @Test
    fun `successful login emits navigation to Home`() = runTest {
        api.onLogin = { AuthTokenDto(FakeChordInApi.USER, "tok") }
        fillLogin()
        val event = async { vm.events.first() }

        vm.submit()

        assertEquals(AuthEvent.LoggedIn(User(1, "Sandi", "sandi@chordin.test", false)), event.await())
        assertEquals("sandi@chordin.test", api.logins.single().email)
        assertEquals("tok", store.token)
    }

    @Test
    fun `invalid credentials show general message`() = runTest {
        api.onLogin = { throw FakeChordInApi.httpError(401, """{"message":"x","code":"INVALID_CREDENTIALS"}""") }
        fillLogin()

        vm.submit()

        assertEquals(AuthMessage.INVALID_CREDENTIALS, vm.state.value.message)
        assertTrue(vm.state.value.fieldErrors.isEmpty())
    }

    @Test
    fun `network failure shows network message`() = runTest {
        api.onLogin = { throw FakeChordInApi.offline() }
        fillLogin()

        vm.submit()

        assertEquals(AuthMessage.NETWORK, vm.state.value.message)
    }

    @Test
    fun `too many attempts show throttle message`() = runTest {
        api.onLogin = { throw FakeChordInApi.httpError(429, """{"message":"x","code":"TOO_MANY_REQUESTS"}""") }
        fillLogin()

        vm.submit()

        assertEquals(AuthMessage.TOO_MANY_REQUESTS, vm.state.value.message)
    }

    @Test
    fun `editing a field clears only its error`() = runTest {
        api.onLogin = {
            throw FakeChordInApi.httpError(
                422,
                """{"message":"x","code":"VALIDATION_ERROR","errors":{"email":["e"],"password":["p"]}}""",
            )
        }
        fillLogin()
        vm.submit()

        vm.onEmailChange("baru@chordin.test")

        assertNull(vm.state.value.fieldErrors[AuthField.EMAIL])
        assertEquals("p", vm.state.value.fieldErrors[AuthField.PASSWORD])
    }

    @Test
    fun `switching mode clears errors and message`() = runTest {
        api.onLogin = { throw FakeChordInApi.offline() }
        fillLogin()
        vm.submit()

        vm.onModeChange(AuthMode.REGISTER)

        assertEquals(AuthMode.REGISTER, vm.state.value.mode)
        assertNull(vm.state.value.message)
        assertTrue(vm.state.value.fieldErrors.isEmpty())
    }

    @Test
    fun `submit while loading is ignored`() = runTest {
        val pending = CompletableDeferred<AuthTokenDto>()
        api.onLogin = { pending.await() }
        fillLogin()

        vm.submit()
        assertTrue(vm.state.value.loading)
        vm.submit()
        pending.complete(AuthTokenDto(FakeChordInApi.USER, "tok"))

        assertEquals(1, api.logins.size)
        assertFalse(vm.state.value.loading)
    }
}

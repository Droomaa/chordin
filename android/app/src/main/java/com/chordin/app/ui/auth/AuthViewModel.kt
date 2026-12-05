package com.chordin.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.repo.AuthRepository
import com.chordin.app.domain.User
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode { LOGIN, REGISTER }

enum class AuthField(val apiKey: String) {
    NAME("name"),
    EMAIL("email"),
    PASSWORD("password"),
    PASSWORD_CONFIRMATION("password_confirmation"),
}

/** Pesan umum di kotak error atas form; teksnya di [authMessageText]. */
enum class AuthMessage { INVALID_CREDENTIALS, NETWORK, TOO_MANY_REQUESTS, SERVER, STORAGE, VALIDATION }

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val passwordConfirmation: String = "",
    /** Pesan validasi dari API, satu per field (pesan pertama). */
    val fieldErrors: Map<AuthField, String> = emptyMap(),
    val message: AuthMessage? = null,
    val loading: Boolean = false,
)

sealed interface AuthEvent {
    data class LoggedIn(val user: User) : AuthEvent
}

/**
 * State layar Masuk/Daftar (satu layar dengan toggle, mengikuti desain tim frontend).
 * Validasi diputuskan server; error 422 ditampilkan di bawah field yang bersangkutan (PRD F1).
 */
@HiltViewModel
class AuthViewModel @Inject constructor(private val authRepository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    private val _events = Channel<AuthEvent>(Channel.BUFFERED)
    val events: Flow<AuthEvent> = _events.receiveAsFlow()

    fun onModeChange(mode: AuthMode) = _state.update {
        if (it.loading || it.mode == mode) it else it.copy(mode = mode, fieldErrors = emptyMap(), message = null)
    }

    fun onNameChange(value: String) = edit(AuthField.NAME) { copy(name = value) }
    fun onEmailChange(value: String) = edit(AuthField.EMAIL) { copy(email = value) }
    fun onPasswordChange(value: String) = edit(AuthField.PASSWORD) { copy(password = value) }
    fun onPasswordConfirmationChange(value: String) =
        edit(AuthField.PASSWORD_CONFIRMATION) { copy(passwordConfirmation = value) }

    fun submit() {
        val current = _state.value
        if (current.loading) return
        _state.update { it.copy(loading = true, fieldErrors = emptyMap(), message = null) }
        viewModelScope.launch {
            val email = current.email.trim()
            val result = when (current.mode) {
                AuthMode.LOGIN -> authRepository.login(email, current.password)
                AuthMode.REGISTER -> authRepository.register(
                    current.name.trim(), email, current.password, current.passwordConfirmation,
                )
            }
            when (result) {
                is ApiResult.Success -> {
                    _state.update { it.copy(loading = false, password = "", passwordConfirmation = "") }
                    _events.send(AuthEvent.LoggedIn(result.value))
                }
                is ApiResult.Failure -> _state.update { failed(it, result.error) }
            }
        }
    }

    private fun edit(field: AuthField, change: AuthUiState.() -> AuthUiState) =
        _state.update { it.change().copy(fieldErrors = it.fieldErrors - field) }

    private fun failed(state: AuthUiState, error: AppError): AuthUiState {
        if (error is AppError.Validation) {
            val fields = AuthField.entries
                .mapNotNull { field -> error.fields[field.apiKey]?.firstOrNull()?.let { field to it } }
                .toMap()
            return state.copy(
                loading = false,
                fieldErrors = fields,
                message = if (fields.isEmpty()) AuthMessage.VALIDATION else null,
            )
        }
        val message = when (error) {
            AppError.InvalidCredentials -> AuthMessage.INVALID_CREDENTIALS
            AppError.Network -> AuthMessage.NETWORK
            AppError.TooManyRequests -> AuthMessage.TOO_MANY_REQUESTS
            AppError.Storage -> AuthMessage.STORAGE
            else -> AuthMessage.SERVER
        }
        return state.copy(loading = false, message = message)
    }
}

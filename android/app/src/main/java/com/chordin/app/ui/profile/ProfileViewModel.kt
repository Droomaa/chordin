package com.chordin.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chordin.app.data.local.ThemeRepository
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.repo.AuthRepository
import com.chordin.app.data.repo.UserRepository
import com.chordin.app.domain.User
import com.chordin.app.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: User? = null,
    /** Memuat `GET /me` tanpa data cache. */
    val loading: Boolean = false,
    /** `GET /me` gagal dan belum ada data user untuk ditampilkan. */
    val error: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val loggingOut: Boolean = false,
)

sealed interface ProfileEvent {
    data object LoggedOut : ProfileEvent
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val themeRepository: ThemeRepository,
) : ViewModel() {

    private data class Loading(val loading: Boolean = false, val failed: Boolean = false, val loggingOut: Boolean = false)

    private val load = MutableStateFlow(Loading())

    val state: StateFlow<ProfileUiState> =
        combine(userRepository.current, themeRepository.mode.onStart { emit(ThemeMode.SYSTEM) }, load) { user, theme, load ->
            ProfileUiState(
                user = user,
                loading = load.loading && user == null,
                error = load.failed && user == null,
                themeMode = theme,
                loggingOut = load.loggingOut,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, ProfileUiState(user = userRepository.current.value))

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events: Flow<ProfileEvent> = _events.receiveAsFlow()

    init {
        refresh()
    }

    fun retry() = refresh()

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { themeRepository.set(mode) }
    }

    fun logout() {
        if (load.value.loggingOut) return
        load.value = load.value.copy(loggingOut = true)
        viewModelScope.launch {
            authRepository.logout()
            _events.send(ProfileEvent.LoggedOut)
        }
    }

    /** Memuat ulang user agar status premium terbaru tampil; data cache tetap tampil selama memuat. */
    private fun refresh() {
        load.value = load.value.copy(loading = true, failed = false)
        viewModelScope.launch {
            val failed = userRepository.me() is ApiResult.Failure
            load.value = load.value.copy(loading = false, failed = failed)
        }
    }
}

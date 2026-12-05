package com.chordin.app.ui.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chordin.app.data.repo.SessionRepository
import com.chordin.app.data.repo.StartDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SplashUiState {
    data object Loading : SplashUiState

    /** [StartDestination.Retry] ditampilkan sebagai layar "Gagal terhubung" dengan tombol coba lagi. */
    data class Ready(val destination: StartDestination) : SplashUiState
}

@HiltViewModel
class SplashViewModel @Inject constructor(private val sessionRepository: SessionRepository) : ViewModel() {

    private val _state = MutableStateFlow<SplashUiState>(SplashUiState.Loading)
    val state: StateFlow<SplashUiState> = _state.asStateFlow()

    init {
        resolve()
    }

    fun retry() {
        if (_state.value != SplashUiState.Loading) resolve()
    }

    private fun resolve() {
        _state.value = SplashUiState.Loading
        viewModelScope.launch { _state.value = SplashUiState.Ready(sessionRepository.resolveStart()) }
    }
}

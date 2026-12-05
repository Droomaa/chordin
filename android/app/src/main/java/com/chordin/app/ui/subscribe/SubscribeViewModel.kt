package com.chordin.app.ui.subscribe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.repo.SubscriptionRepository
import com.chordin.app.data.repo.UserRepository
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

enum class SubscribeMessage { NETWORK, UNAVAILABLE, SERVER }

data class SubscribeUiState(
    val processing: Boolean = false,
    /** True setelah upgrade sukses: layar Berhasil tampil, tombol Lanjut kembali ke layar asal. */
    val upgraded: Boolean = false,
    val message: SubscribeMessage? = null,
)

sealed interface SubscribeEvent {
    data object RedirectHome : SubscribeEvent
}

@HiltViewModel
class SubscribeViewModel @Inject constructor(
    private val subscriptionRepository: SubscriptionRepository,
    userRepository: UserRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SubscribeUiState())
    val state: StateFlow<SubscribeUiState> = _state.asStateFlow()

    private val _events = Channel<SubscribeEvent>(Channel.BUFFERED)
    val events: Flow<SubscribeEvent> = _events.receiveAsFlow()

    init {
        // PRD F5: rute Subscribe untuk user premium diarahkan ke Home.
        if (userRepository.current.value?.isPremium == true) _events.trySend(SubscribeEvent.RedirectHome)
    }

    fun subscribe() {
        if (_state.value.processing || _state.value.upgraded) return
        _state.update { it.copy(processing = true, message = null) }
        viewModelScope.launch {
            when (val result = subscriptionRepository.upgrade()) {
                is ApiResult.Success -> _state.update { it.copy(processing = false, upgraded = true) }
                is ApiResult.Failure -> _state.update { it.copy(processing = false, message = messageFor(result.error)) }
            }
        }
    }

    private fun messageFor(error: AppError): SubscribeMessage = when (error) {
        AppError.Network -> SubscribeMessage.NETWORK
        AppError.NotFound -> SubscribeMessage.UNAVAILABLE
        else -> SubscribeMessage.SERVER
    }
}

package com.chordin.app.ui.song

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.repo.SongRepository
import com.chordin.app.data.repo.UserRepository
import com.chordin.app.domain.SongSheet
import com.chordin.app.ui.nav.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface SheetState {
    data object Loading : SheetState

    /** [isPremium] menentukan apakah ketukan chord membuka ngulik atau Subscribe. */
    data class Content(val sheet: SongSheet, val isPremium: Boolean) : SheetState

    data object NoLyrics : SheetState

    data class Error(val error: AppError) : SheetState
}

sealed interface SheetEvent {
    data object OpenSubscribe : SheetEvent

    data class OpenLearn(val songId: Long) : SheetEvent
}

/** Lembar lirik lagu (PRD F8). Status premium tetap ditegakkan server; 403 membuka Subscribe. */
@HiltViewModel
class SongSheetViewModel @Inject constructor(
    private val songRepository: SongRepository,
    private val userRepository: UserRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val songId: Long = checkNotNull(savedStateHandle[Routes.ARG_ID])

    private val _state = MutableStateFlow<SheetState>(SheetState.Loading)
    val state: StateFlow<SheetState> = _state.asStateFlow()

    private val _events = Channel<SheetEvent>(Channel.BUFFERED)
    val events: Flow<SheetEvent> = _events.receiveAsFlow()

    init {
        load()
    }

    fun retry() {
        if (_state.value != SheetState.Loading) load()
    }

    /** User Free diarahkan ke Subscribe karena ngulik hanya untuk Premium. */
    fun onChordTap(originalSlug: String) {
        val content = _state.value as? SheetState.Content ?: return
        if (!content.isPremium) _events.trySend(SheetEvent.OpenSubscribe)
    }

    fun onPractice() {
        _events.trySend(SheetEvent.OpenLearn(songId))
    }

    private fun load() {
        _state.value = SheetState.Loading
        viewModelScope.launch {
            _state.value = when (val result = songRepository.sheet(songId)) {
                is ApiResult.Success -> contentOf(result.value)
                is ApiResult.Failure -> failed(result.error)
            }
        }
    }

    private fun contentOf(sheet: SongSheet): SheetState =
        if (sheet.lines == null) SheetState.NoLyrics
        else SheetState.Content(sheet, isPremium = userRepository.current.value?.isPremium == true)

    private fun failed(error: AppError): SheetState {
        if (error == AppError.PremiumRequired) {
            userRepository.onPremiumRequired()
            _events.trySend(SheetEvent.OpenSubscribe)
        }
        return SheetState.Error(error)
    }
}

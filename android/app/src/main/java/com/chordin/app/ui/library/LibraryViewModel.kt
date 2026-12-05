package com.chordin.app.ui.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.repo.ChordRepository
import com.chordin.app.domain.ChordSummary
import com.chordin.app.domain.Difficulty
import com.chordin.app.ui.nav.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface LibraryState {
    data object Loading : LibraryState

    data class Content(val all: List<ChordSummary>, val filter: Difficulty?) : LibraryState {
        val visible: List<ChordSummary> = if (filter == null) all else all.filter { it.difficulty == filter }
    }

    data class Error(val error: AppError) : LibraryState
}

@HiltViewModel
class LibraryViewModel @Inject constructor(private val chordRepository: ChordRepository) : ViewModel() {

    private val _state = MutableStateFlow<LibraryState>(LibraryState.Loading)
    val state: StateFlow<LibraryState> = _state.asStateFlow()

    /** Filter dipertahankan saat memuat ulang. */
    private var filter: Difficulty? = null

    init {
        load()
    }

    fun filter(d: Difficulty?) {
        filter = d
        _state.update { if (it is LibraryState.Content) it.copy(filter = d) else it }
    }

    fun retry() {
        if (_state.value != LibraryState.Loading) load()
    }

    private fun load() {
        _state.value = LibraryState.Loading
        viewModelScope.launch {
            _state.value = when (val result = chordRepository.all()) {
                is ApiResult.Success -> LibraryState.Content(result.value, filter)
                is ApiResult.Failure -> LibraryState.Error(result.error)
            }
        }
    }
}

sealed interface ChordDetailState {
    data object Loading : ChordDetailState

    data class Content(val chord: ChordSummary) : ChordDetailState

    data class Error(val error: AppError) : ChordDetailState
}

@HiltViewModel
class ChordDetailViewModel @Inject constructor(
    private val chordRepository: ChordRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val slug: String = checkNotNull(savedStateHandle[Routes.ARG_SLUG])

    private val _state = MutableStateFlow<ChordDetailState>(ChordDetailState.Loading)
    val state: StateFlow<ChordDetailState> = _state.asStateFlow()

    init {
        load()
    }

    fun retry() {
        if (_state.value != ChordDetailState.Loading) load()
    }

    private fun load() {
        _state.value = ChordDetailState.Loading
        viewModelScope.launch {
            _state.value = when (val result = chordRepository.bySlug(slug)) {
                is ApiResult.Success -> ChordDetailState.Content(result.value)
                is ApiResult.Failure -> ChordDetailState.Error(result.error)
            }
        }
    }
}

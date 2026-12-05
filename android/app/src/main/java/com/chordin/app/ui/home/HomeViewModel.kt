package com.chordin.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.repo.SongRepository
import com.chordin.app.data.repo.UserRepository
import com.chordin.app.domain.SongSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HomeState {
    data object Loading : HomeState

    /** [songs] kosong berarti katalog kosong (state empty). */
    data class Content(val songs: List<SongSummary>) : HomeState

    data class Error(val error: AppError) : HomeState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val songRepository: SongRepository,
    userRepository: UserRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<HomeState>(HomeState.Loading)
    val state: StateFlow<HomeState> = _state.asStateFlow()

    val firstName: StateFlow<String?> = userRepository.current
        .map { it?.firstName() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, userRepository.current.value?.firstName())

    val isPremium: StateFlow<Boolean> = userRepository.current
        .map { it?.isPremium == true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, userRepository.current.value?.isPremium == true)

    init {
        load()
        // Status premium berubah (mis. berlangganan dari lagu terkunci): muat ulang agar is_locked dari server terbaru.
        viewModelScope.launch {
            userRepository.current.map { it?.isPremium }.filterNotNull().distinctUntilChanged().drop(1).collect { load() }
        }
    }

    fun retry() {
        if (_state.value != HomeState.Loading) load()
    }

    private var loadJob: Job? = null

    /** Memuat ulang membatalkan muatan sebelumnya agar hasil lama tidak menimpa yang baru. */
    private fun load() {
        loadJob?.cancel()
        _state.value = HomeState.Loading
        loadJob = viewModelScope.launch {
            _state.value = when (val result = songRepository.page()) {
                is ApiResult.Success -> HomeState.Content(result.value)
                is ApiResult.Failure -> HomeState.Error(result.error)
            }
        }
    }
}

private fun com.chordin.app.domain.User.firstName(): String? =
    name.trim().split(Regex("""\s+""")).firstOrNull()?.takeIf { it.isNotEmpty() }

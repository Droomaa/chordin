package com.chordin.app.ui.nav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chordin.app.data.SessionEvent
import com.chordin.app.data.SessionManager
import com.chordin.app.data.local.ThemeRepository
import com.chordin.app.data.repo.UserRepository
import com.chordin.app.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn

/** State tingkat aplikasi: tema, status premium untuk navbar, dan sesi yang berakhir (401 di layar mana pun). */
@HiltViewModel
class AppViewModel @Inject constructor(
    sessionManager: SessionManager,
    private val userRepository: UserRepository,
    themeRepository: ThemeRepository,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> =
        themeRepository.mode.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val isPremium: StateFlow<Boolean> = userRepository.current
        .map { it?.isPremium == true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, userRepository.current.value?.isPremium == true)

    /** Satu emisi per sesi berakhir; cache user dihapus sebelum UI membuka Login. */
    val loggedOut: Flow<Unit> = sessionManager.events
        .filterIsInstance<SessionEvent.LoggedOut>()
        .onEach { userRepository.clear() }
        .map { }
}

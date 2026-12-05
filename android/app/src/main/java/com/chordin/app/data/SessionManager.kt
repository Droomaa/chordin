package com.chordin.app.data

import com.chordin.app.data.local.TokenStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface SessionEvent {
    /** Sesi berakhir di server (401); UI harus membuka Login dan membersihkan back stack. */
    data object LoggedOut : SessionEvent
}

/** Titik tunggal untuk mengakhiri sesi saat server menolak token. */
@Singleton
class SessionManager @Inject constructor(private val tokenStore: TokenStore) {

    private val _events = MutableSharedFlow<SessionEvent>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<SessionEvent> = _events.asSharedFlow()

    suspend fun onUnauthenticated() {
        tokenStore.clear()
        _events.emit(SessionEvent.LoggedOut)
    }
}

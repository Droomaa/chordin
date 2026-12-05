package com.chordin.app.ui.home

import com.chordin.app.domain.SongSummary
import com.chordin.app.ui.nav.NavGate
import com.chordin.app.ui.nav.Routes

/** Tujuan saat lagu di Home diketuk (PRD F2): lagu terkunci membuka Subscribe, lainnya Belajar Chord. */
object SongTap {
    fun destination(song: SongSummary): String =
        if (song.isLocked) NavGate.subscribeRoute(isPremium = false, origin = Routes.HOME)
        else Routes.learnSong(song.id)
}

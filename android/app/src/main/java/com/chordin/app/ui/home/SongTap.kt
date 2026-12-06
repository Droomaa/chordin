package com.chordin.app.ui.home

import com.chordin.app.domain.SongSummary
import com.chordin.app.ui.nav.NavGate
import com.chordin.app.ui.nav.Routes

/**
 * Tujuan saat lagu di Home diketuk (PRD F2, F8): lagu terkunci membuka Subscribe, lagu berlirik membuka
 * lembar lirik, lainnya langsung Belajar Chord.
 */
object SongTap {
    fun destination(song: SongSummary): String = when {
        song.isLocked -> NavGate.subscribeRoute(isPremium = false, origin = Routes.HOME)
        song.hasLyrics -> Routes.songSheet(song.id)
        else -> Routes.learnSong(song.id)
    }
}

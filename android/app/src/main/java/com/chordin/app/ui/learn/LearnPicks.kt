package com.chordin.app.ui.learn

import com.chordin.app.domain.ChordSummary
import com.chordin.app.domain.SongSummary

/** Pilihan di sheet Pilih chord / Pilih lagu: chord barre dan lagu terkunci tidak bisa jadi pilihan aktif. */
object LearnPicks {
    fun defaultChord(chords: List<ChordSummary>): ChordSummary? = chords.firstOrNull { it.isTrackable }

    fun chord(chords: List<ChordSummary>, selected: String?): ChordSummary? =
        chords.firstOrNull { it.slug == selected && it.isTrackable } ?: defaultChord(chords)

    fun song(songs: List<SongSummary>, selected: Long?): SongSummary? =
        songs.firstOrNull { it.id == selected && !it.isLocked } ?: songs.firstOrNull { !it.isLocked }
}

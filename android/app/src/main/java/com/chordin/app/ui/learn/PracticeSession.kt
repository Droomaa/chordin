package com.chordin.app.ui.learn

import com.chordin.app.data.remote.dto.ChordDataDto
import com.chordin.app.data.remote.dto.toTarget
import com.chordin.app.domain.ChordTarget

/** Chord yang akan dilatih; `data` null bila server tidak mengirim diagram untuk chord di lagu. */
data class PracticeChord(
    val slug: String,
    val name: String,
    val isTrackable: Boolean,
    val data: ChordDataDto?,
)

/**
 * Urutan chord latihan. Hanya chord trackable dengan data valid yang dimainkan (chord barre dilewati,
 * PRD F3); urutan asli lagu dipertahankan, termasuk chord yang berulang.
 */
class PracticeSession(
    val title: String,
    chords: List<PracticeChord>,
    val isSingleChord: Boolean = false,
) {
    val playable: List<ChordTarget> = chords.mapNotNull { it.toTargetOrNull() }

    var index: Int = 0
        private set

    val current: ChordTarget? get() = playable.getOrNull(index)
    val isEmpty: Boolean get() = playable.isEmpty()
    val isFinished: Boolean get() = !isEmpty && index >= playable.size

    fun advance() {
        if (index < playable.size) index++
    }

    /** Lewati chord yang sedang aktif; perilakunya sama dengan [advance] tetapi tidak dihitung sebagai berhasil. */
    fun skip() = advance()
}

private fun PracticeChord.toTargetOrNull(): ChordTarget? {
    if (!isTrackable) return null
    val chordData = data ?: return null
    return try {
        chordData.toTarget(slug, name)
    } catch (_: IllegalArgumentException) {
        null
    }
}

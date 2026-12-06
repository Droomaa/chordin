package com.chordin.app.ui.learn

import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.ChordInApi
import com.chordin.app.data.remote.safeApiCall
import javax.inject.Inject

/** Memuat lagu atau satu chord dari server dan menyusunnya jadi [PracticeSession]. Premium ditegakkan server (403). */
class LearnLoader @Inject constructor(
    private val api: ChordInApi,
    private val sessionManager: SessionManager,
) {
    suspend fun forSong(id: Long): ApiResult<PracticeSession> = safeApiCall(sessionManager) {
        val song = api.song(id).data
        PracticeSession(
            title = song.title,
            // Chord hasil ngulik tanpa data katalog (mis. Fmaj7) tidak bisa dilatih kamera, jadi dibuang di sini;
            // pengganti yang cocok katalog sudah membawa slug dan data chord katalog dari server.
            chords = song.chords.sortedBy { it.position }
                .filter { it.chord.chordData != null }
                .map {
                    PracticeChord(it.chord.slug ?: it.original?.slug.orEmpty(), it.chord.name, it.chord.isTrackable, it.chord.chordData)
                },
        )
    }

    suspend fun forChord(slug: String): ApiResult<PracticeSession> = safeApiCall(sessionManager) {
        val chord = api.chord(slug).data
        PracticeSession(
            title = chord.name,
            chords = listOf(PracticeChord(chord.slug, chord.name, chord.isTrackable, chord.chordData)),
            isSingleChord = true,
        )
    }
}

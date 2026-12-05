package com.chordin.app.ui.learn

import com.chordin.app.data.ChordFixtures
import com.chordin.app.data.FakeChordInApi
import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.remote.dto.ChordDto
import com.chordin.app.data.remote.dto.SongChordDto
import com.chordin.app.data.remote.dto.SongChordRefDto
import com.chordin.app.data.remote.dto.SongDetailDto
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnLoaderTest {

    private val api = FakeChordInApi()
    private val loader = LearnLoader(api, SessionManager(FakeTokenStore("tok")))

    private fun ref(dto: ChordDto) = SongChordRefDto(dto.slug, dto.name, dto.isTrackable, dto.chordData)

    @Test
    fun `forSong maps api chords to session`() = runTest {
        api.onSong = { id ->
            SongDetailDto(
                id = id, title = "Stand By Me", artist = "Ben E. King", isPremium = false, variant = "simplified",
                chords = listOf(SongChordDto(1, chord = ref(ChordFixtures.G)), SongChordDto(2, chord = ref(ChordFixtures.F)), SongChordDto(3, chord = ref(ChordFixtures.C))),
            )
        }

        val session = (loader.forSong(31) as ApiResult.Success).value

        assertEquals("Stand By Me", session.title)
        assertEquals(listOf("g", "c"), session.playable.map { it.slug })
        assertFalse(session.isSingleChord)
    }

    @Test
    fun `forSong premium required surfaces PremiumRequired`() = runTest {
        api.onSong = { throw FakeChordInApi.httpError(403, """{"message":"x","code":"PREMIUM_REQUIRED"}""") }

        assertEquals(ApiResult.Failure(AppError.PremiumRequired), loader.forSong(3))
    }

    @Test
    fun `forChord builds single chord session`() = runTest {
        api.onChord = { ChordFixtures.C }

        val session = (loader.forChord("c") as ApiResult.Success).value

        assertEquals(listOf("c"), session.playable.map { it.slug })
        assertEquals("C", session.title)
        assertTrue(session.isSingleChord)
    }
}

package com.chordin.app.ui.learn

import com.chordin.app.data.ChordFixtures
import com.chordin.app.data.repo.toDomain
import com.chordin.app.domain.SongSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LearnPicksTest {

    private fun song(id: Long, locked: Boolean) = SongSummary(id, "Lagu $id", "Artis", id.toInt(), isPremium = locked, isLocked = locked)

    @Test
    fun `default chord is first trackable one`() {
        val chords = listOf(ChordFixtures.F, ChordFixtures.G, ChordFixtures.C).map { it.toDomain() }

        assertEquals("g", LearnPicks.defaultChord(chords)?.slug)
    }

    @Test
    fun `no trackable chord means no default`() {
        assertNull(LearnPicks.defaultChord(listOf(ChordFixtures.F.toDomain())))
    }

    @Test
    fun `selected chord is kept when still trackable`() {
        val chords = listOf(ChordFixtures.G, ChordFixtures.C).map { it.toDomain() }

        assertEquals("c", LearnPicks.chord(chords, selected = "c")?.slug)
        assertEquals("g", LearnPicks.chord(chords, selected = "f")?.slug)
    }

    @Test
    fun `default song skips locked songs`() {
        val songs = listOf(song(1, locked = true), song(2, locked = false))

        assertEquals(2L, LearnPicks.song(songs, selected = null)?.id)
        assertEquals(2L, LearnPicks.song(songs, selected = 1L)?.id)
        assertNull(LearnPicks.song(listOf(song(1, locked = true)), selected = null))
    }

    @Test
    fun `permission copy offers settings only when permanently denied`() {
        assertEquals("Buka pengaturan", permissionCopy(CameraPermissionState.PermanentlyDenied).action)
        assertEquals("Coba lagi", permissionCopy(CameraPermissionState.Denied).action)
        assertEquals("Izinkan kamera", permissionCopy(CameraPermissionState.NotRequested).action)
    }
}

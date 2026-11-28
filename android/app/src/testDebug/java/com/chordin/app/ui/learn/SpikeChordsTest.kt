package com.chordin.app.ui.learn

import com.chordin.app.domain.FingerId
import com.chordin.app.domain.FingerTarget
import org.junit.Assert.assertEquals
import org.junit.Test

class SpikeChordsTest {

    private fun fingersOf(slug: String) = SpikeChords.all.single { it.slug == slug }.fingers

    @Test
    fun `eight basic open chords in prd order`() {
        assertEquals(listOf("c", "g", "d", "a", "e", "am", "em", "dm"), SpikeChords.all.map { it.slug })
        assertEquals(listOf("C", "G", "D", "A", "E", "Am", "Em", "Dm"), SpikeChords.all.map { it.name })
    }

    @Test
    fun `c major matches backend catalog x32010`() {
        assertEquals(
            listOf(
                FingerTarget(FingerId.INDEX, 2, 1),
                FingerTarget(FingerId.MIDDLE, 4, 2),
                FingerTarget(FingerId.RING, 5, 3),
            ),
            fingersOf("c"),
        )
    }

    @Test
    fun `g major matches backend catalog 320003`() {
        assertEquals(
            listOf(
                FingerTarget(FingerId.INDEX, 5, 2),
                FingerTarget(FingerId.MIDDLE, 6, 3),
                FingerTarget(FingerId.RING, 1, 3),
            ),
            fingersOf("g"),
        )
    }

    @Test
    fun `dm matches backend catalog xx0231`() {
        assertEquals(
            listOf(
                FingerTarget(FingerId.INDEX, 1, 1),
                FingerTarget(FingerId.MIDDLE, 3, 2),
                FingerTarget(FingerId.RING, 2, 3),
            ),
            fingersOf("dm"),
        )
    }

    @Test
    fun `em uses two fingers and every chord has unique finger ids`() {
        assertEquals(2, fingersOf("em").size)
        SpikeChords.all.forEach { chord ->
            assertEquals(chord.slug, chord.fingers.size, chord.fingers.map { it.finger }.toSet().size)
        }
    }
}

package com.chordin.app.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class RecordingFileTest {

    private val calibration = Calibration(
        nutString6 = Point2(10f, 20f),
        nutString1 = Point2(15f, 220f),
        fret5String6 = Point2(300f, 25f),
        fret5String1 = Point2(310f, 230f),
    )

    private val hand = HandFrame(List(HandFrame.LANDMARK_COUNT) { i -> Point2(i * 1.5f, i * 2.25f) })

    private fun sample() = RecordingFile.of(
        chordSlug = "c",
        label = RecordingFile.LABEL_CORRECT,
        calibration = calibration,
        frames = listOf(hand, null),
    )

    @Test
    fun `serialize then parse round trips`() {
        val original = sample()
        val parsed = RecordingFile.decode(original.encode())

        assertEquals(original, parsed)
        assertEquals(HandFrame.LANDMARK_COUNT, parsed.frames[0]!!.size)
        assertNull(parsed.frames[1])
    }

    @Test
    fun `toCalibration maps four named points`() {
        assertEquals(calibration, sample().toCalibration())
    }

    @Test
    fun `toFrames rebuilds hand frames and keeps missing hands as null`() {
        assertEquals(listOf(hand, null), sample().toFrames())
    }

    @Test
    fun `label must be correct or wrong`() {
        assertThrows(IllegalArgumentException::class.java) {
            RecordingFile.of("c", "maybe", calibration, emptyList())
        }
    }
}

package com.chordin.app.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LandmarkRecorderTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val calibration = Calibration(Point2(0f, 0f), Point2(0f, 1f), Point2(1f, 0f), Point2(1f, 1f))
    private val hand = HandFrame(List(HandFrame.LANDMARK_COUNT) { Point2(it.toFloat(), 0f) })

    @Test
    fun `stop writes a recording file with every added frame`() {
        val dir = tmp.newFolder("recordings")
        val recorder = LandmarkRecorder(dir, clock = { 1_700_000_000_000L })

        recorder.start("c", RecordingFile.LABEL_WRONG, calibration)
        recorder.add(hand)
        recorder.add(null)
        val file = recorder.stop()

        assertEquals(dir, file.parentFile)
        assertEquals("c-wrong-1700000000000.json", file.name)
        val parsed = RecordingFile.decode(file.readText())
        assertEquals("c", parsed.chordSlug)
        assertEquals(RecordingFile.LABEL_WRONG, parsed.label)
        assertEquals(calibration, parsed.toCalibration())
        assertEquals(listOf(hand, null), parsed.toFrames())
    }

    @Test
    fun `frames added while not recording are ignored`() {
        val recorder = LandmarkRecorder(tmp.newFolder())
        recorder.add(hand)
        recorder.start("c", RecordingFile.LABEL_CORRECT, calibration)
        recorder.add(null)

        assertEquals(listOf(null), RecordingFile.decode(recorder.stop().readText()).toFrames())
    }

    @Test
    fun `isRecording tracks start and stop`() {
        val recorder = LandmarkRecorder(tmp.newFolder())
        assertFalse(recorder.isRecording)
        recorder.start("c", RecordingFile.LABEL_CORRECT, calibration)
        assertTrue(recorder.isRecording)
        recorder.stop()
        assertFalse(recorder.isRecording)
    }

    @Test
    fun `missing directory is created`() {
        val dir = tmp.root.resolve("nested/recordings")
        val recorder = LandmarkRecorder(dir)
        recorder.start("g", RecordingFile.LABEL_CORRECT, calibration)
        assertTrue(recorder.stop().exists())
    }

    @Test
    fun `stop without start and double start are rejected`() {
        val recorder = LandmarkRecorder(tmp.newFolder())
        assertThrows(IllegalStateException::class.java) { recorder.stop() }

        recorder.start("c", RecordingFile.LABEL_CORRECT, calibration)
        assertThrows(IllegalStateException::class.java) {
            recorder.start("c", RecordingFile.LABEL_CORRECT, calibration)
        }
    }

    @Test
    fun `invalid label is rejected at start`() {
        val recorder = LandmarkRecorder(tmp.newFolder())
        assertThrows(IllegalArgumentException::class.java) { recorder.start("c", "maybe", calibration) }
        assertFalse(recorder.isRecording)
    }
}

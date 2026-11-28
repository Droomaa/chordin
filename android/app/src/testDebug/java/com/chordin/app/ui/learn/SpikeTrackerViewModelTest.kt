package com.chordin.app.ui.learn

import com.chordin.app.domain.FingerId
import com.chordin.app.vision.Calibration
import com.chordin.app.vision.FingerStatus
import com.chordin.app.vision.HandFrame
import com.chordin.app.vision.Point2
import com.chordin.app.vision.RecordingFile
import com.chordin.app.vision.toFrames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SpikeTrackerViewModelTest {

    @get:Rule
    val tmp = TemporaryFolder()

    // Kalibrasi identitas: koordinat overlay = koordinat fretboard.
    private val identity = Calibration(Point2(0f, 0f), Point2(0f, 1f), Point2(1f, 0f), Point2(1f, 1f))

    private val correctC = frame(
        FingerId.INDEX to Point2(0.112f, 0.8f),
        FingerId.MIDDLE to Point2(0.329f, 0.4f),
        FingerId.RING to Point2(0.535f, 0.2f),
    )

    private fun frame(vararg tips: Pair<FingerId, Point2>): HandFrame {
        val landmarks = MutableList(HandFrame.LANDMARK_COUNT) { Point2(0f, 0f) }
        tips.forEach { (finger, p) -> landmarks[finger.landmark] = p }
        return HandFrame(landmarks)
    }

    private fun viewModel() = SpikeTrackerViewModel(tmp.newFolder("recordings"))

    @Test
    fun `first box size sets a valid default calibration once`() {
        val vm = viewModel()
        assertNull(vm.state.value.calibration)
        assertFalse(vm.state.value.canStart)

        vm.onBoxSize(300f, 400f)
        val first = vm.state.value.calibration
        assertNotNull(first)
        assertTrue(vm.state.value.canStart)

        vm.onBoxSize(600f, 800f)
        assertEquals(first, vm.state.value.calibration)
    }

    @Test
    fun `degenerate calibration disables start`() {
        val vm = viewModel()
        val p = Point2(5f, 5f)
        vm.onCalibrationChange(Calibration(p, p, p, p))

        assertFalse(vm.state.value.calibrationValid)
        assertFalse(vm.state.value.canStart)
        vm.start()
        assertFalse(vm.state.value.running)
    }

    @Test
    fun `selected chord defaults to c and can be changed before start`() {
        val vm = viewModel()
        assertEquals("c", vm.state.value.selected.slug)
        vm.selectChord("am")
        assertEquals("am", vm.state.value.selected.slug)
    }

    @Test
    fun `perfect after ten correct frames once started`() {
        val vm = viewModel()
        vm.onCalibrationChange(identity)
        vm.start()

        repeat(9) { vm.onFrame(correctC) }
        assertFalse(vm.state.value.output!!.perfect)
        vm.onFrame(correctC)
        assertTrue(vm.state.value.output!!.perfect)
        assertEquals(FingerStatus.CORRECT, vm.state.value.output!!.evaluation.perFinger.getValue(FingerId.RING))
    }

    @Test
    fun `frames before start update landmarks but not evaluation`() {
        val vm = viewModel()
        vm.onCalibrationChange(identity)
        vm.onFrame(correctC)

        assertEquals(correctC, vm.state.value.frame)
        assertNull(vm.state.value.output)
    }

    @Test
    fun `calibration and chord are locked while running`() {
        val vm = viewModel()
        vm.onCalibrationChange(identity)
        vm.start()

        vm.selectChord("g")
        vm.onCalibrationChange(Calibration(Point2(9f, 9f), Point2(9f, 19f), Point2(19f, 9f), Point2(19f, 19f)))

        assertEquals("c", vm.state.value.selected.slug)
        assertEquals(identity, vm.state.value.calibration)
    }

    @Test
    fun `stop clears evaluation`() {
        val vm = viewModel()
        vm.onCalibrationChange(identity)
        vm.start()
        vm.onFrame(correctC)
        vm.stop()

        assertFalse(vm.state.value.running)
        assertNull(vm.state.value.output)
    }

    @Test
    fun `recording captures frames and reports the file name`() {
        val vm = viewModel()
        vm.onCalibrationChange(identity)
        vm.start()

        vm.startRecording(RecordingFile.LABEL_CORRECT)
        assertEquals(RecordingFile.LABEL_CORRECT, vm.state.value.recordingLabel)
        vm.onFrame(correctC)
        vm.onFrame(null)
        vm.stopRecording()

        assertNull(vm.state.value.recordingLabel)
        val name = vm.state.value.lastRecording!!
        val file = tmp.root.resolve("recordings").resolve(name)
        val recording = RecordingFile.decode(file.readText())
        assertEquals("c", recording.chordSlug)
        assertEquals(listOf(correctC, null), recording.toFrames())
    }

    @Test
    fun `stopping the session also stops an active recording`() {
        val vm = viewModel()
        vm.onCalibrationChange(identity)
        vm.start()
        vm.startRecording(RecordingFile.LABEL_WRONG)
        vm.stop()

        assertNull(vm.state.value.recordingLabel)
        assertNotNull(vm.state.value.lastRecording)
    }

    @Test
    fun `analysis rate is reported from frame arrivals`() {
        val vm = viewModel()
        var now = 0L
        vm.clock = { now }
        assertNull(vm.state.value.analysisFps)

        repeat(16) {
            vm.onFrame(null)
            now += 1_000L / 15
        }
        assertEquals(15f, vm.state.value.analysisFps!!, 0.5f)
    }

    @Test
    fun `recording requires a running session`() {
        val vm = viewModel()
        vm.onCalibrationChange(identity)
        vm.startRecording(RecordingFile.LABEL_CORRECT)
        assertNull(vm.state.value.recordingLabel)
    }
}

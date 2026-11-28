package com.chordin.app.ui.learn

import android.util.Log
import androidx.lifecycle.ViewModel
import com.chordin.app.domain.ChordTarget
import com.chordin.app.vision.Calibration
import com.chordin.app.vision.FretboardMapper
import com.chordin.app.vision.HandFrame
import com.chordin.app.vision.LandmarkRecorder
import com.chordin.app.vision.Point2
import com.chordin.app.vision.RateCounter
import com.chordin.app.vision.TrackerEngine
import com.chordin.app.vision.TrackerOutput
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SpikeTrackerUiState(
    val chords: List<ChordTarget> = SpikeChords.all,
    val selected: ChordTarget = SpikeChords.all.first(),
    /** Titik kalibrasi mentah (piksel overlay), juga saat degenerat. */
    val calibration: Calibration? = null,
    val calibrationValid: Boolean = false,
    val running: Boolean = false,
    val frame: HandFrame? = null,
    val output: TrackerOutput? = null,
    val recordingLabel: String? = null,
    val lastRecording: String? = null,
    val error: String? = null,
    /** Hasil HandLandmarker per detik (PRD: analisis minimal 15 FPS di HP fisik). */
    val analysisFps: Float? = null,
) {
    val canStart: Boolean get() = calibrationValid && !running
}

/** Layar spike M1 (debug saja): kalibrasi, evaluasi chord langsung, dan perekaman landmark. */
@HiltViewModel
class SpikeTrackerViewModel @Inject constructor(
    @Named(RECORDINGS_DIR) recordingsDir: File,
) : ViewModel() {

    private val _state = MutableStateFlow(SpikeTrackerUiState())
    val state: StateFlow<SpikeTrackerUiState> = _state.asStateFlow()

    private val recorder = LandmarkRecorder(recordingsDir)

    // Diakses dari main thread (start/stop) dan thread hasil MediaPipe (onFrame).
    @Volatile private var engine: TrackerEngine? = null

    /** Jam milidetik; bisa diganti di tes. */
    internal var clock: () -> Long = { System.nanoTime() / 1_000_000 }

    // Hanya disentuh di onFrame (thread hasil MediaPipe).
    private val analysisRate = RateCounter(windowMs = 2_000)

    fun onBoxSize(width: Float, height: Float) {
        if (width <= 0f || height <= 0f || _state.value.calibration != null) return
        onCalibrationChange(defaultCalibration(width, height))
    }

    fun onCalibrationChange(calibration: Calibration) {
        _state.update {
            if (it.running) it
            else it.copy(calibration = calibration, calibrationValid = FretboardMapper.create(calibration) != null)
        }
    }

    fun selectChord(slug: String) {
        _state.update { s ->
            if (s.running) s else s.chords.firstOrNull { it.slug == slug }?.let { s.copy(selected = it) } ?: s
        }
    }

    fun start() {
        val s = _state.value
        if (!s.canStart) return
        val mapper = FretboardMapper.create(s.calibration ?: return) ?: return
        engine = TrackerEngine(mapper, s.selected)
        _state.update { it.copy(running = true, output = null) }
    }

    fun stop() {
        engine = null
        if (recorder.isRecording) stopRecording()
        _state.update { it.copy(running = false, output = null) }
    }

    /** Dipanggil dari thread hasil MediaPipe. */
    fun onFrame(frame: HandFrame?) {
        val output = engine?.process(frame)
        recorder.add(frame)
        analysisRate.onEvent(clock())
        val fps = analysisRate.rate
        _state.update { it.copy(frame = frame, output = if (it.running) output else null, analysisFps = fps) }
    }

    fun startRecording(label: String) {
        val s = _state.value
        val calibration = s.calibration
        if (!s.running || calibration == null || recorder.isRecording) return
        recorder.start(s.selected.slug, label, calibration)
        _state.update { it.copy(recordingLabel = label) }
    }

    fun stopRecording() {
        if (!recorder.isRecording) return
        try {
            val file = recorder.stop()
            _state.update { it.copy(recordingLabel = null, lastRecording = file.name) }
        } catch (e: IOException) {
            Log.e(TAG, "Failed to write recording: ${e.message}")
            _state.update { it.copy(recordingLabel = null, error = "Gagal menyimpan rekaman.") }
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    private fun defaultCalibration(w: Float, h: Float) = Calibration(
        nutString6 = Point2(0.2f * w, 0.35f * h),
        nutString1 = Point2(0.2f * w, 0.65f * h),
        fret5String6 = Point2(0.8f * w, 0.35f * h),
        fret5String1 = Point2(0.8f * w, 0.65f * h),
    )

    companion object {
        const val RECORDINGS_DIR = "spike_recordings_dir"
        private const val TAG = "SpikeTracker"
    }
}

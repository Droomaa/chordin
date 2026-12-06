package com.chordin.app.ui.learn

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.repo.UserRepository
import com.chordin.app.domain.ChordTarget
import com.chordin.app.ui.nav.Routes
import com.chordin.app.vision.Calibration
import com.chordin.app.vision.FretboardMapper
import com.chordin.app.vision.HandFrame
import com.chordin.app.vision.Point2
import com.chordin.app.vision.TrackerEngine
import com.chordin.app.vision.TrackerOutput
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LearnPhase { LoadingContent, ContentError, EmptyPlayable, NeedPermission, Calibrating, Running, Finished }

data class LearnUiState(
    val phase: LearnPhase = LearnPhase.LoadingContent,
    /** Titik kalibrasi mentah (piksel overlay), juga saat degenerat agar handle tetap bisa digeser. */
    val calibration: Calibration? = null,
    val canStart: Boolean = false,
    val output: TrackerOutput? = null,
    val index: Int = 0,
    val total: Int = 0,
    val title: String = "",
    val current: ChordTarget? = null,
    val next: ChordTarget? = null,
    val isSingleChord: Boolean = false,
    val permission: CameraPermissionState = CameraPermissionState.NotRequested,
    val error: AppError? = null,
    /** Landmark terakhir untuk overlay; hanya koordinat, bukan gambar. */
    val frame: HandFrame? = null,
    /** "Perfect!" sedang ditampilkan; di mode lagu berakhir otomatis, di chord tunggal sampai Ulangi. */
    val perfect: Boolean = false,
    val frontCamera: Boolean = true,
    /** HandLandmarker gagal dibuat (model tidak ada atau native lib tidak cocok). */
    val trackerUnavailable: Boolean = false,
    /** Server menolak dengan PREMIUM_REQUIRED; layar membuka Subscribe sekali lalu memanggil onSubscribeOpened. */
    val openSubscribe: Boolean = false,
)

/**
 * Layar Belajar Chord (PRD F4): muat lagu atau satu chord, izin kamera, kalibrasi 4 titik, lalu evaluasi
 * per frame. [onFrame] dipanggil dari thread hasil MediaPipe; mutasi sesi dan engine dijaga [lock].
 */
@HiltViewModel
class LearnViewModel @Inject constructor(
    private val loader: LearnLoader,
    private val userRepository: UserRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val songId: Long? = savedStateHandle.get<Long>(Routes.ARG_ID)
    private val chordSlug: String? = savedStateHandle.get<String>(Routes.ARG_SLUG)

    private val _state = MutableStateFlow(LearnUiState())
    val state: StateFlow<LearnUiState> = _state.asStateFlow()

    private val lock = Any()
    private var session: PracticeSession? = null
    private var engine: TrackerEngine? = null
    private var loadJob: Job? = null
    private var advanceJob: Job? = null

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        loadJob?.cancel()
        _state.update { it.copy(phase = LearnPhase.LoadingContent, error = null) }
        loadJob = viewModelScope.launch {
            val result = when {
                songId != null -> loader.forSong(songId)
                chordSlug != null -> loader.forChord(chordSlug)
                else -> ApiResult.Failure(AppError.NotFound)
            }
            when (result) {
                is ApiResult.Failure -> {
                    if (result.error == AppError.PremiumRequired) userRepository.onPremiumRequired()
                    _state.update {
                        it.copy(
                            phase = LearnPhase.ContentError,
                            error = result.error,
                            openSubscribe = result.error == AppError.PremiumRequired,
                        )
                    }
                }
                is ApiResult.Success -> synchronized(lock) {
                    session = result.value
                    engine = null
                    _state.update { s ->
                        s.copy(
                            title = result.value.title,
                            isSingleChord = result.value.isSingleChord,
                            total = result.value.playable.size,
                            output = null,
                            perfect = false,
                        ).withSession(result.value).withPhase()
                    }
                }
            }
        }
    }

    fun onPermission(permission: CameraPermissionState) {
        _state.update { it.copy(permission = permission).withPhase() }
    }

    /** Kalibrasi awal di tengah box: nut di kiri, fret 5 di kanan. Diabaikan bila sudah ada kalibrasi. */
    fun onBoxSize(width: Float, height: Float) {
        if (width <= 0f || height <= 0f || _state.value.calibration != null) return
        onCalibrationChanged(
            Calibration(
                nutString6 = Point2(0.2f * width, 0.35f * height),
                nutString1 = Point2(0.2f * width, 0.65f * height),
                fret5String6 = Point2(0.8f * width, 0.35f * height),
                fret5String1 = Point2(0.8f * width, 0.65f * height),
            ),
        )
    }

    fun onCalibrationChanged(calibration: Calibration?) {
        _state.update {
            if (it.phase == LearnPhase.Running) it
            else it.copy(calibration = calibration, canStart = calibration != null && FretboardMapper.create(calibration) != null)
        }
    }

    fun start() {
        synchronized(lock) {
            val s = _state.value
            if (s.phase != LearnPhase.Calibrating || !s.canStart) return
            val mapper = FretboardMapper.create(s.calibration ?: return) ?: return
            val target = session?.current ?: return
            engine = TrackerEngine(mapper, target)
            _state.update { it.copy(phase = LearnPhase.Running, output = null, perfect = false) }
        }
    }

    /** Kembali ke kalibrasi tanpa kehilangan posisi chord; kalibrasi lama tetap jadi titik awal. */
    fun recalibrate() {
        synchronized(lock) {
            advanceJob?.cancel()
            engine = null
            _state.update {
                if (it.phase != LearnPhase.Running) it
                else it.copy(phase = LearnPhase.Calibrating, output = null, perfect = false)
            }
        }
    }

    fun onFrame(frame: HandFrame?) {
        val celebrate = synchronized(lock) {
            val running = engine
            if (running == null || _state.value.perfect) {
                _state.update { it.copy(frame = frame) }
                return
            }
            val output = running.process(frame)
            _state.update { it.copy(frame = frame, output = output, perfect = output.perfect) }
            output.perfect
        }
        if (celebrate && session?.isSingleChord == false) {
            advanceJob = viewModelScope.launch {
                delay(PERFECT_DISPLAY_MS)
                moveNext()
            }
        }
    }

    fun skip() {
        advanceJob?.cancel()
        moveNext()
    }

    /** Chord tunggal: ulangi latihan dengan hitungan hold dari nol. */
    fun repeat() {
        synchronized(lock) {
            if (_state.value.phase != LearnPhase.Running) return
            engine?.reset()
            _state.update { it.copy(output = null, perfect = false) }
        }
    }

    fun switchCamera() = _state.update { it.copy(frontCamera = !it.frontCamera) }

    fun onTrackerUnavailable() = _state.update { it.copy(trackerUnavailable = true) }

    fun onSubscribeOpened() = _state.update { it.copy(openSubscribe = false) }

    private fun moveNext() {
        synchronized(lock) {
            val current = session ?: return
            if (_state.value.phase != LearnPhase.Running || current.isSingleChord) return
            current.skip()
            val target = current.current
            val mapper = _state.value.calibration?.let(FretboardMapper::create)
            engine = if (target != null && mapper != null) TrackerEngine(mapper, target) else null
            _state.update {
                it.copy(
                    phase = if (current.isFinished) LearnPhase.Finished else LearnPhase.Running,
                    output = null,
                    perfect = false,
                ).withSession(current)
            }
        }
    }

    private fun LearnUiState.withSession(s: PracticeSession) = copy(
        index = s.index,
        current = s.current,
        next = s.playable.getOrNull(s.index + 1),
    )

    /** Fase sebelum latihan berjalan; fase Running dan Finished hanya diubah oleh aksi latihan. */
    private fun LearnUiState.withPhase(): LearnUiState {
        val loaded = session ?: return this
        if (phase == LearnPhase.Running || phase == LearnPhase.Finished) return this
        return copy(
            phase = when {
                loaded.isEmpty -> LearnPhase.EmptyPlayable
                permission != CameraPermissionState.Granted -> LearnPhase.NeedPermission
                else -> LearnPhase.Calibrating
            },
        )
    }

    companion object {
        /** Lama "Perfect!" tampil di mode lagu sebelum pindah ke chord berikutnya (PRD F4: sekitar satu detik). */
        const val PERFECT_DISPLAY_MS: Long = 1_000L
    }
}

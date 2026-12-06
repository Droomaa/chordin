package com.chordin.app.ui.learn

import androidx.lifecycle.SavedStateHandle
import com.chordin.app.MainDispatcherRule
import com.chordin.app.data.ChordFixtures
import com.chordin.app.data.FakeChordInApi
import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.remote.dto.ChordDto
import com.chordin.app.data.remote.dto.SongChordDto
import com.chordin.app.data.remote.dto.SongChordRefDto
import com.chordin.app.data.remote.dto.SongDetailDto
import com.chordin.app.data.repo.UserRepository
import com.chordin.app.domain.User
import com.chordin.app.domain.FingerId
import com.chordin.app.ui.nav.Routes
import com.chordin.app.vision.Calibration
import com.chordin.app.vision.HandFrame
import com.chordin.app.vision.Point2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LearnViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val api = FakeChordInApi()
    private val users = UserRepository(api, SessionManager(FakeTokenStore("tok")))

    /** Kalibrasi identitas: piksel overlay = koordinat fretboard. */
    private val identity = Calibration(Point2(0f, 0f), Point2(0f, 1f), Point2(1f, 0f), Point2(1f, 1f))

    /** Ujung jari C (x32010) tepat di tengah sel targetnya pada kalibrasi identitas. */
    private val cFrame = frame(
        mapOf(
            FingerId.INDEX to Point2(0.112f, 0.8f),
            FingerId.MIDDLE to Point2(0.329f, 0.4f),
            FingerId.RING to Point2(0.535f, 0.2f),
        ),
    )

    private fun frame(tips: Map<FingerId, Point2>): HandFrame {
        val landmarks = MutableList(HandFrame.LANDMARK_COUNT) { Point2(0f, 0f) }
        tips.forEach { (finger, p) -> landmarks[finger.landmark] = p }
        return HandFrame(landmarks)
    }

    private fun ref(dto: ChordDto) = SongChordRefDto(dto.slug, dto.name, dto.isTrackable, dto.chordData)

    private fun songViewModel(vararg chords: ChordDto): LearnViewModel {
        api.onSong = { id ->
            SongDetailDto(
                id = id, title = "Lagu Uji", artist = "Artis", isPremium = false, variant = "simplified",
                chords = chords.mapIndexed { i, c -> SongChordDto(i + 1, chord = ref(c)) },
            )
        }
        return LearnViewModel(LearnLoader(api, SessionManager(FakeTokenStore("tok"))), users, SavedStateHandle(mapOf(Routes.ARG_ID to 7L)))
    }

    private fun chordViewModel(chord: ChordDto): LearnViewModel {
        api.onChord = { chord }
        return LearnViewModel(LearnLoader(api, SessionManager(FakeTokenStore("tok"))), users, SavedStateHandle(mapOf(Routes.ARG_SLUG to chord.slug)))
    }

    private fun LearnViewModel.running(): LearnViewModel = apply {
        onPermission(CameraPermissionState.Granted)
        onCalibrationChanged(identity)
        start()
    }

    private fun LearnViewModel.feed(frame: HandFrame?, times: Int) = repeat(times) { onFrame(frame) }

    @Test
    fun `content loads then asks for camera permission`() {
        val vm = chordViewModel(ChordFixtures.C)

        assertEquals(LearnPhase.NeedPermission, vm.state.value.phase)
        assertEquals("C", vm.state.value.title)
        vm.onPermission(CameraPermissionState.Denied)
        assertEquals(LearnPhase.NeedPermission, vm.state.value.phase)
        assertEquals(CameraPermissionState.Denied, vm.state.value.permission)
        vm.onPermission(CameraPermissionState.Granted)
        assertEquals(LearnPhase.Calibrating, vm.state.value.phase)
    }

    @Test
    fun `start is disabled until calibration is valid`() {
        val vm = chordViewModel(ChordFixtures.C)
        vm.onPermission(CameraPermissionState.Granted)

        assertFalse(vm.state.value.canStart)
        vm.start()
        assertEquals(LearnPhase.Calibrating, vm.state.value.phase)

        vm.onCalibrationChanged(identity)
        assertTrue(vm.state.value.canStart)
        vm.start()
        assertEquals(LearnPhase.Running, vm.state.value.phase)
    }

    @Test
    fun `degenerate calibration keeps start disabled`() {
        val vm = chordViewModel(ChordFixtures.C)
        vm.onPermission(CameraPermissionState.Granted)

        val p = Point2(5f, 5f)
        vm.onCalibrationChanged(Calibration(p, p, p, p))
        assertFalse(vm.state.value.canStart)
        assertEquals(Calibration(p, p, p, p), vm.state.value.calibration)

        vm.onCalibrationChanged(null)
        assertFalse(vm.state.value.canStart)
        vm.start()
        assertEquals(LearnPhase.Calibrating, vm.state.value.phase)
    }

    @Test
    fun `perfect on tenth correct frame advances to next chord after advance`() {
        val vm = songViewModel(ChordFixtures.C, ChordFixtures.G).running()

        vm.feed(cFrame, 9)
        assertFalse(vm.state.value.perfect)
        vm.onFrame(cFrame)

        assertTrue(vm.state.value.perfect)
        assertEquals(0, vm.state.value.index)
        main.dispatcher.scheduler.advanceUntilIdle()

        assertFalse(vm.state.value.perfect)
        assertEquals(1, vm.state.value.index)
        assertEquals(2, vm.state.value.total)
        assertEquals("g", vm.state.value.current?.slug)
        assertNull(vm.state.value.output)
        assertEquals(LearnPhase.Running, vm.state.value.phase)
    }

    @Test
    fun `frames during perfect display are ignored`() {
        val vm = songViewModel(ChordFixtures.C, ChordFixtures.C).running()

        vm.feed(cFrame, 10)
        vm.feed(cFrame, 10)
        main.dispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, vm.state.value.index)
        assertFalse(vm.state.value.perfect)
    }

    @Test
    fun `skip moves to next chord and resets hold`() {
        val vm = songViewModel(ChordFixtures.C, ChordFixtures.C).running()

        vm.feed(cFrame, 5)
        vm.skip()
        assertEquals(1, vm.state.value.index)
        vm.feed(cFrame, 9)

        assertFalse(vm.state.value.perfect)
        vm.onFrame(cFrame)
        assertTrue(vm.state.value.perfect)
    }

    @Test
    fun `finishing last chord moves to Finished`() {
        val vm = songViewModel(ChordFixtures.C, ChordFixtures.F).running()

        vm.feed(cFrame, 10)
        main.dispatcher.scheduler.advanceUntilIdle()

        assertEquals(LearnPhase.Finished, vm.state.value.phase)
        assertEquals(1, vm.state.value.total)
    }

    @Test
    fun `skipping last chord also finishes`() {
        val vm = songViewModel(ChordFixtures.C).running()

        vm.skip()

        assertEquals(LearnPhase.Finished, vm.state.value.phase)
    }

    @Test
    fun `single chord stays on perfect until repeat`() {
        val vm = chordViewModel(ChordFixtures.C).running()

        vm.feed(cFrame, 10)
        main.dispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.state.value.perfect)
        assertEquals(LearnPhase.Running, vm.state.value.phase)

        vm.repeat()
        assertFalse(vm.state.value.perfect)
        vm.feed(cFrame, 9)
        assertFalse(vm.state.value.perfect)
        vm.onFrame(cFrame)
        assertTrue(vm.state.value.perfect)
    }

    @Test
    fun `empty playable session shows EmptyPlayable`() {
        val vm = songViewModel(ChordFixtures.F)

        assertEquals(LearnPhase.EmptyPlayable, vm.state.value.phase)
    }

    @Test
    fun `no hand frame exposes handVisible false`() {
        val vm = chordViewModel(ChordFixtures.C).running()

        vm.onFrame(null)

        assertEquals(false, vm.state.value.output?.handVisible)
    }

    @Test
    fun `frames before start are not evaluated`() {
        val vm = chordViewModel(ChordFixtures.C)
        vm.onPermission(CameraPermissionState.Granted)
        vm.onCalibrationChanged(identity)

        vm.onFrame(cFrame)

        assertNull(vm.state.value.output)
        assertEquals(cFrame, vm.state.value.frame)
    }

    @Test
    fun `premium required song shows content error`() {
        api.onSong = { throw FakeChordInApi.httpError(403, """{"message":"x","code":"PREMIUM_REQUIRED"}""") }
        val vm = LearnViewModel(LearnLoader(api, SessionManager(FakeTokenStore("tok"))), users, SavedStateHandle(mapOf(Routes.ARG_ID to 3L)))

        assertEquals(LearnPhase.ContentError, vm.state.value.phase)
        assertEquals(AppError.PremiumRequired, vm.state.value.error)
    }

    @Test
    fun `premium required requests subscribe exactly once`() {
        api.onSong = { throw FakeChordInApi.httpError(403, """{"message":"x","code":"PREMIUM_REQUIRED"}""") }
        val vm = LearnViewModel(LearnLoader(api, SessionManager(FakeTokenStore("tok"))), users, SavedStateHandle(mapOf(Routes.ARG_ID to 3L)))
        assertTrue(vm.state.value.openSubscribe)

        vm.onSubscribeOpened()

        assertFalse(vm.state.value.openSubscribe)
        assertEquals(LearnPhase.ContentError, vm.state.value.phase)
    }

    @Test
    fun `premium required marks stale premium user as free before subscribe`() {
        users.set(User(1, "Sandi", "sandi@chordin.test", isPremium = true))
        api.onSong = { throw FakeChordInApi.httpError(403, """{"message":"x","code":"PREMIUM_REQUIRED"}""") }
        val vm = LearnViewModel(LearnLoader(api, SessionManager(FakeTokenStore("tok"))), users, SavedStateHandle(mapOf(Routes.ARG_ID to 3L)))

        assertTrue(vm.state.value.openSubscribe)
        assertEquals(false, users.current.value?.isPremium)
    }

    @Test
    fun `network error does not request subscribe`() {
        api.onChord = { throw FakeChordInApi.offline() }
        val vm = LearnViewModel(LearnLoader(api, SessionManager(FakeTokenStore("tok"))), users, SavedStateHandle(mapOf(Routes.ARG_SLUG to "c")))

        assertFalse(vm.state.value.openSubscribe)
    }

    @Test
    fun `retry after network error loads content`() {
        var fail = true
        api.onChord = { if (fail) throw FakeChordInApi.offline() else ChordFixtures.C }
        val vm = LearnViewModel(LearnLoader(api, SessionManager(FakeTokenStore("tok"))), users, SavedStateHandle(mapOf(Routes.ARG_SLUG to "c")))
        assertEquals(AppError.Network, vm.state.value.error)

        fail = false
        vm.retry()

        assertEquals(LearnPhase.NeedPermission, vm.state.value.phase)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `recalibrate stops running and keeps calibration`() {
        val vm = chordViewModel(ChordFixtures.C).running()
        vm.feed(cFrame, 3)

        vm.recalibrate()

        assertEquals(LearnPhase.Calibrating, vm.state.value.phase)
        assertEquals(identity, vm.state.value.calibration)
        assertNull(vm.state.value.output)
    }
}

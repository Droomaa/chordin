package com.chordin.app.ui.song

import androidx.lifecycle.SavedStateHandle
import com.chordin.app.MainDispatcherRule
import com.chordin.app.data.ChordFixtures
import com.chordin.app.data.FakeChordInApi
import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.remote.dto.LyricChordDto
import com.chordin.app.data.remote.dto.LyricLineDto
import com.chordin.app.data.remote.dto.SongChordDto
import com.chordin.app.data.remote.dto.SongChordOriginalDto
import com.chordin.app.data.remote.dto.SongChordRefDto
import com.chordin.app.data.remote.dto.SongDetailDto
import com.chordin.app.data.repo.SongRepository
import com.chordin.app.data.repo.UserRepository
import com.chordin.app.domain.User
import com.chordin.app.ui.nav.Routes
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SongSheetViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val api = FakeChordInApi()
    private val session = SessionManager(FakeTokenStore("tok"))
    private val users = UserRepository(api, session)

    private val c = ChordFixtures.C
    private val f = ChordFixtures.F

    private fun ref(slug: String, name: String, data: Boolean = true) =
        SongChordRefDto(slug, name, isTrackable = data, chordData = if (data) c.chordData else null)

    private fun lyricSong(id: Long = 34) = SongDetailDto(
        id = id, title = "Auld Lang Syne", artist = "Robert Burns", isPremium = true, variant = "original",
        chords = listOf(SongChordDto(1, chord = ref("c", "C"), original = SongChordOriginalDto("c", "C"))),
        lyrics = listOf(
            LyricLineDto(
                lineNo = 1, section = "Verse", text = "And never brought to mind?",
                chords = listOf(
                    LyricChordDto(4, ref(f.slug, f.name, data = false), SongChordOriginalDto("f", "F")),
                    LyricChordDto(21, ref("c", "C"), SongChordOriginalDto("c", "C")),
                ),
            ),
        ),
    )

    private fun viewModel(id: Long = 34) =
        SongSheetViewModel(SongRepository(api, session), users, SavedStateHandle(mapOf(Routes.ARG_ID to id)))

    @Test
    fun `loads sheet into Content`() {
        users.set(User(1, "Sandi", "sandi@chordin.test", isPremium = true))
        api.onSong = { lyricSong(it) }

        val state = viewModel().state.value

        assertTrue(state is SheetState.Content)
        state as SheetState.Content
        assertEquals("Auld Lang Syne", state.sheet.title)
        assertEquals(listOf(4, 21), state.sheet.lines!!.single().chords.map { it.charOffset })
        assertTrue(state.isPremium)
    }

    @Test
    fun `song without lyrics is NoLyrics`() {
        api.onSong = { lyricSong(it).copy(lyrics = null) }

        assertEquals(SheetState.NoLyrics, viewModel().state.value)
    }

    @Test
    fun `premium required emits OpenSubscribe`() = runTest {
        users.set(User(1, "Sandi", "sandi@chordin.test", isPremium = true))
        api.onSong = { throw FakeChordInApi.httpError(403, """{"message":"x","code":"PREMIUM_REQUIRED"}""") }

        val vm = viewModel()

        assertEquals(SheetEvent.OpenSubscribe, vm.events.first())
        assertEquals(SheetState.Error(AppError.PremiumRequired), vm.state.value)
        assertEquals(false, users.current.value?.isPremium)
    }

    @Test
    fun `network error exposes Error and retry reloads`() {
        var fail = true
        api.onSong = { if (fail) throw FakeChordInApi.offline() else lyricSong(it) }
        val vm = viewModel()
        assertEquals(SheetState.Error(AppError.Network), vm.state.value)

        fail = false
        vm.retry()

        assertTrue(vm.state.value is SheetState.Content)
    }

    @Test
    fun `free user tapping chord emits OpenSubscribe`() = runTest {
        users.set(User(1, "Sandi", "sandi@chordin.test", isPremium = false))
        api.onSong = { lyricSong(it).copy(isPremium = false) }
        val vm = viewModel()
        val event = async { vm.events.first() }

        vm.onChordTap("f")

        assertEquals(SheetEvent.OpenSubscribe, event.await())
    }

    @Test
    fun `practice emits OpenLearn`() = runTest {
        api.onSong = { lyricSong(it) }
        val vm = viewModel(34)
        val event = async { vm.events.first() }

        vm.onPractice()

        assertEquals(SheetEvent.OpenLearn(34), event.await())
    }

    // --- Ngulik (Task 29) ---

    /** Lagu 34 yang server-nya menerapkan override F -> [fName] bila ada. */
    private var fName: String? = null

    private fun ngulikSong(id: Long): SongDetailDto {
        val replaced = fName
        val fChord = if (replaced == null) ref("f", "F", data = false) else SongChordRefDto(null, replaced, false, null)
        return lyricSong(id).copy(
            lyrics = listOf(
                LyricLineDto(
                    1, "Verse", "And never brought to mind?",
                    listOf(LyricChordDto(4, fChord, SongChordOriginalDto("f", "F"), isOverridden = replaced != null)),
                ),
            ),
        )
    }

    private fun premiumNgulik(): SongSheetViewModel {
        users.set(User(1, "Sandi", "sandi@chordin.test", isPremium = true))
        api.onSong = { ngulikSong(it) }
        return viewModel()
    }

    private val SongSheetViewModel.content get() = state.value as SheetState.Content

    private fun SheetState.Content.firstChord() = sheet.lines!!.first().chords.first().chord

    @Test
    fun `premium tap opens editor with current chord name`() {
        val vm = premiumNgulik()

        vm.onChordTap("f")

        val editor = vm.content.editor!!
        assertEquals("f", editor.chord.originalSlug)
        assertEquals("F", editor.draft)
        assertFalse(editor.canSave)
        assertNull(editor.error)
    }

    @Test
    fun `invalid draft disables save`() {
        val vm = premiumNgulik()
        vm.onChordTap("f")

        vm.onDraftChange("H7")
        assertFalse(vm.content.editor!!.canSave)
        vm.save()
        assertTrue(api.overrideCalls.isEmpty())

        vm.onDraftChange("Fmaj7")
        assertTrue(vm.content.editor!!.canSave)
    }

    @Test
    fun `save success replaces sheet and closes editor`() {
        val vm = premiumNgulik()
        api.onSaveOverride = { _, _, name ->
            fName = name
            com.chordin.app.data.remote.dto.ResolvedChordDto(SongChordRefDto(null, name, false, null), SongChordOriginalDto("f", "F"), true)
        }
        vm.onChordTap("f")
        vm.onDraftChange(" Fmaj7 ")

        vm.save()

        assertEquals(listOf("save:f=Fmaj7"), api.overrideCalls)
        assertNull(vm.content.editor)
        assertEquals("Fmaj7", vm.content.firstChord().name)
        assertTrue(vm.content.firstChord().isOverridden)
    }

    @Test
    fun `save validation error stays in editor with server message`() {
        val vm = premiumNgulik()
        api.onSaveOverride = { _, _, _ ->
            throw FakeChordInApi.httpError(
                422,
                """{"message":"x","code":"VALIDATION_ERROR","errors":{"replacement":["Nama chord tidak dikenali."]}}""",
            )
        }
        vm.onChordTap("f")
        vm.onDraftChange("Fmaj7")

        vm.save()

        val editor = vm.content.editor!!
        assertEquals("Nama chord tidak dikenali.", editor.error)
        assertFalse(editor.saving)
        assertEquals("Fmaj7", editor.draft)
    }

    @Test
    fun `save premium required emits OpenSubscribe`() = runTest {
        val vm = premiumNgulik()
        api.onSaveOverride = { _, _, _ -> throw FakeChordInApi.httpError(403, """{"message":"x","code":"PREMIUM_REQUIRED"}""") }
        vm.onChordTap("f")
        vm.onDraftChange("Fmaj7")
        val event = async { vm.events.first() }

        vm.save()

        assertEquals(SheetEvent.OpenSubscribe, event.await())
        assertNull(vm.content.editor)
        assertFalse(vm.content.isPremium)
        assertEquals(false, users.current.value?.isPremium)
    }

    @Test
    fun `reset chord restores original and closes editor`() {
        fName = "Fmaj7"
        val vm = premiumNgulik()
        api.onResetOverride = { _, _ -> fName = null }
        vm.onChordTap("f")
        assertEquals("Fmaj7", vm.content.editor!!.draft)

        vm.resetChord()

        assertEquals(listOf("reset:f"), api.overrideCalls)
        assertNull(vm.content.editor)
        assertEquals("F", vm.content.firstChord().name)
        assertFalse(vm.content.firstChord().isOverridden)
    }

    @Test
    fun `reset all needs confirmation then reloads sheet`() {
        fName = "Fmaj7"
        val vm = premiumNgulik()
        api.onResetOverrides = { fName = null }

        vm.requestResetAll()
        assertTrue(vm.content.confirmResetAll)
        assertTrue(api.overrideCalls.isEmpty())

        vm.confirmResetAll()

        assertEquals(listOf("resetAll"), api.overrideCalls)
        assertFalse(vm.content.confirmResetAll)
        assertEquals("F", vm.content.firstChord().name)
    }

    @Test
    fun `dismiss reset all keeps overrides`() {
        fName = "Fmaj7"
        val vm = premiumNgulik()

        vm.requestResetAll()
        vm.dismissResetAll()

        assertFalse(vm.content.confirmResetAll)
        assertTrue(api.overrideCalls.isEmpty())
        assertEquals("Fmaj7", vm.content.firstChord().name)
    }
}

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
}

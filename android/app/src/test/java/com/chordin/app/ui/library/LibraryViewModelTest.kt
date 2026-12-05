package com.chordin.app.ui.library

import androidx.lifecycle.SavedStateHandle
import com.chordin.app.MainDispatcherRule
import com.chordin.app.data.ChordFixtures
import com.chordin.app.data.FakeChordInApi
import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.repo.ChordRepository
import com.chordin.app.domain.Difficulty
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LibraryViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val api = FakeChordInApi().apply {
        onChords = { listOf(ChordFixtures.C, ChordFixtures.G, ChordFixtures.G7, ChordFixtures.F) }
    }
    private val repo = ChordRepository(api, SessionManager(FakeTokenStore("tok")))

    private fun content(vm: LibraryViewModel) = vm.state.value as LibraryState.Content

    @Test
    fun `basic filter returns only basic chords`() = runTest {
        val vm = LibraryViewModel(repo)

        vm.filter(Difficulty.BASIC)

        assertEquals(listOf("c", "g"), content(vm).visible.map { it.slug })
        assertEquals(Difficulty.BASIC, content(vm).filter)
    }

    @Test
    fun `no filter returns all`() = runTest {
        val vm = LibraryViewModel(repo)
        vm.filter(Difficulty.INTERMEDIATE)

        vm.filter(null)

        assertEquals(listOf("c", "g", "g7", "f"), content(vm).visible.map { it.slug })
    }

    @Test
    fun `failure exposes Error and retry reloads`() = runTest {
        api.onChords = { throw FakeChordInApi.offline() }
        val vm = LibraryViewModel(repo)
        assertEquals(LibraryState.Error(AppError.Network), vm.state.value)

        api.onChords = { listOf(ChordFixtures.C) }
        vm.retry()

        assertEquals(1, content(vm).visible.size)
    }

    @Test
    fun `detail loads chord by slug with trackable flag`() = runTest {
        api.onChord = { slug -> listOf(ChordFixtures.C, ChordFixtures.F).first { it.slug == slug } }

        val vm = ChordDetailViewModel(repo, SavedStateHandle(mapOf("slug" to "f")))

        val chord = (vm.state.value as ChordDetailState.Content).chord
        assertEquals("F", chord.name)
        assertEquals(false, chord.isTrackable)
        assertEquals(Difficulty.INTERMEDIATE, chord.difficulty)
    }

    @Test
    fun `detail for unknown slug exposes NotFound`() = runTest {
        api.onChord = { throw FakeChordInApi.httpError(404, """{"message":"x","code":"NOT_FOUND"}""") }

        val vm = ChordDetailViewModel(repo, SavedStateHandle(mapOf("slug" to "zz")))

        assertEquals(ChordDetailState.Error(AppError.NotFound), vm.state.value)
    }
}

package com.chordin.app.ui.home

import com.chordin.app.MainDispatcherRule
import com.chordin.app.data.FakeChordInApi
import com.chordin.app.data.FakeTokenStore
import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.remote.dto.SongDto
import com.chordin.app.data.repo.SongRepository
import com.chordin.app.data.repo.UserRepository
import com.chordin.app.domain.SongSummary
import com.chordin.app.domain.User
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val api = FakeChordInApi()
    private val session = SessionManager(FakeTokenStore("tok"))
    private val users = UserRepository(api, session)

    private fun vm() = HomeViewModel(SongRepository(api, session), users)

    private fun song(id: Long, rank: Int, premium: Boolean = false, locked: Boolean = false) =
        SongDto(id, "Lagu $id", "Artis", rank, premium, locked)

    @Test
    fun `loads songs into Content ordered by rank`() = runTest {
        api.onSongs = { _, _ -> listOf(song(3, rank = 3), song(1, rank = 1, premium = true, locked = true), song(2, rank = 2)) }

        val state = vm().state.value

        // 50 = batas server; lagu berlirik rank 31-35 (P1 F8) harus ikut termuat.
        assertEquals(listOf(1 to 50), api.songRequests)
        val content = state as HomeState.Content
        assertEquals(listOf(1L, 2L, 3L), content.songs.map { it.id })
        assertEquals(SongSummary(1, "Lagu 1", "Artis", rank = 1, isPremium = true, isLocked = true), content.songs.first())
    }

    @Test
    fun `network failure exposes Error and retry reloads`() = runTest {
        api.onSongs = { _, _ -> throw FakeChordInApi.offline() }
        val vm = vm()
        assertEquals(HomeState.Error(AppError.Network), vm.state.value)

        api.onSongs = { _, _ -> listOf(song(1, rank = 1)) }
        vm.retry()

        assertEquals(1, (vm.state.value as HomeState.Content).songs.size)
        assertEquals(2, api.songRequests.size)
    }

    @Test
    fun `empty catalog is Content with no songs`() = runTest {
        api.onSongs = { _, _ -> emptyList() }

        assertEquals(HomeState.Content(emptyList()), vm().state.value)
    }

    @Test
    fun `greeting uses first name of current user`() = runTest {
        api.onSongs = { _, _ -> emptyList() }
        users.set(User(1, "Sandro Mahesa", "s@chordin.test", isPremium = false))

        assertEquals("Sandro", vm().firstName.value)
    }

    @Test
    fun `becoming premium reloads songs so locks disappear`() = runTest {
        users.set(User(1, "Sandi", "s@chordin.test", isPremium = false))
        api.onSongs = { _, _ -> listOf(song(1, rank = 1, premium = true, locked = true)) }
        val vm = vm()

        api.onSongs = { _, _ -> listOf(song(1, rank = 1, premium = true, locked = false)) }
        users.set(User(1, "Sandi", "s@chordin.test", isPremium = true))

        assertEquals(false, (vm.state.value as HomeState.Content).songs.single().isLocked)
        assertEquals(2, api.songRequests.size)
    }
}

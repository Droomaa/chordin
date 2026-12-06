package com.chordin.app.data

import com.chordin.app.data.remote.ChordInApi
import com.chordin.app.data.remote.dto.AuthTokenDto
import com.chordin.app.data.remote.dto.ChordOverrideRequestDto
import com.chordin.app.data.remote.dto.ChordDto
import com.chordin.app.data.remote.dto.DataEnvelope
import com.chordin.app.data.remote.dto.LoginRequestDto
import com.chordin.app.data.remote.dto.PageMetaDto
import com.chordin.app.data.remote.dto.PagedEnvelope
import com.chordin.app.data.remote.dto.RegisterRequestDto
import com.chordin.app.data.remote.dto.ResolvedChordDto
import com.chordin.app.data.remote.dto.SongDetailDto
import com.chordin.app.data.remote.dto.SongDto
import com.chordin.app.data.remote.dto.UserDto
import java.io.IOException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

/** ChordInApi palsu: setiap endpoint auth bisa diatur lewat lambda; endpoint lain tidak dipakai di tes ini. */
class FakeChordInApi : ChordInApi {
    var onLogin: suspend (LoginRequestDto) -> AuthTokenDto = { error("login not stubbed") }
    var onRegister: suspend (RegisterRequestDto) -> AuthTokenDto = { error("register not stubbed") }
    var onLogout: suspend () -> Unit = {}
    var onMe: suspend () -> UserDto = { error("me not stubbed") }

    val logins = mutableListOf<LoginRequestDto>()
    val registrations = mutableListOf<RegisterRequestDto>()
    var logoutCalls = 0
        private set

    override suspend fun login(body: LoginRequestDto): DataEnvelope<AuthTokenDto> {
        logins += body
        return DataEnvelope(onLogin(body))
    }

    override suspend fun register(body: RegisterRequestDto): DataEnvelope<AuthTokenDto> {
        registrations += body
        return DataEnvelope(onRegister(body))
    }

    override suspend fun logout() {
        logoutCalls++
        onLogout()
    }

    var onRevoke: suspend (String) -> Unit = {}
    val revokedAuthorizations = mutableListOf<String>()

    override suspend fun revokeToken(authorization: String) {
        revokedAuthorizations += authorization
        onRevoke(authorization)
    }

    override suspend fun me(): DataEnvelope<UserDto> = DataEnvelope(onMe())

    var onSongs: suspend (page: Int, perPage: Int) -> List<SongDto> = { _, _ -> error("songs not stubbed") }
    val songRequests = mutableListOf<Pair<Int, Int>>()

    override suspend fun songs(page: Int, perPage: Int): PagedEnvelope<SongDto> {
        songRequests += page to perPage
        val items = onSongs(page, perPage)
        return PagedEnvelope(items, PageMetaDto(currentPage = page, lastPage = 1, perPage = perPage, total = items.size))
    }
    var onSong: suspend (id: Long) -> SongDetailDto = { error("song not stubbed") }

    override suspend fun song(id: Long): DataEnvelope<SongDetailDto> = DataEnvelope(onSong(id))
    var onChords: suspend (difficulty: String?) -> List<ChordDto> = { error("chords not stubbed") }
    var onChord: suspend (slug: String) -> ChordDto = { error("chord not stubbed") }
    var chordsCalls = 0
        private set

    override suspend fun chords(difficulty: String?): DataEnvelope<List<ChordDto>> {
        chordsCalls++
        return DataEnvelope(onChords(difficulty))
    }

    override suspend fun chord(slug: String): DataEnvelope<ChordDto> = DataEnvelope(onChord(slug))
    var onMockUpgrade: suspend () -> UserDto = { error("mockUpgrade not stubbed") }
    var mockUpgradeCalls = 0
        private set

    override suspend fun mockUpgrade(): DataEnvelope<UserDto> {
        mockUpgradeCalls++
        return DataEnvelope(onMockUpgrade())
    }

    /** Ngulik: tiap panggilan dicatat sebagai "save:<slug>=<nama>", "reset:<slug>", atau "resetAll". */
    val overrideCalls = mutableListOf<String>()
    var onSaveOverride: suspend (songId: Long, slug: String, replacement: String) -> ResolvedChordDto =
        { _, _, _ -> error("saveChordOverride not stubbed") }
    var onResetOverride: suspend (songId: Long, slug: String) -> Unit = { _, _ -> }
    var onResetOverrides: suspend (songId: Long) -> Unit = {}

    override suspend fun saveChordOverride(songId: Long, originalSlug: String, body: ChordOverrideRequestDto): DataEnvelope<ResolvedChordDto> {
        overrideCalls += "save:$originalSlug=${body.replacement}"
        return DataEnvelope(onSaveOverride(songId, originalSlug, body.replacement))
    }

    override suspend fun resetChordOverride(songId: Long, originalSlug: String) {
        overrideCalls += "reset:$originalSlug"
        onResetOverride(songId, originalSlug)
    }

    override suspend fun resetChordOverrides(songId: Long) {
        overrideCalls += "resetAll"
        onResetOverrides(songId)
    }

    companion object {
        val USER = UserDto(id = 1, name = "Sandi", email = "sandi@chordin.test", isPremium = false)
        val PREMIUM_USER = USER.copy(isPremium = true)

        fun httpError(status: Int, body: String): HttpException =
            HttpException(Response.error<Any>(status, body.toResponseBody("application/json".toMediaType())))

        fun unauthenticated() = httpError(401, """{"message":"Unauthenticated.","code":"UNAUTHENTICATED"}""")

        fun offline() = IOException("offline")
    }
}

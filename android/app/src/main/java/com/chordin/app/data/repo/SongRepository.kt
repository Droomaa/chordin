package com.chordin.app.data.repo

import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.ChordInApi
import com.chordin.app.data.remote.dto.ChordOverrideRequestDto
import com.chordin.app.data.remote.dto.SongDto
import com.chordin.app.data.remote.safeApiCall
import com.chordin.app.domain.SongSheet
import com.chordin.app.domain.SongSummary
import javax.inject.Inject

class SongRepository @Inject constructor(
    private val api: ChordInApi,
    private val sessionManager: SessionManager,
) {
    /** Satu halaman pertama (P0 tanpa pemuatan lanjutan), terurut peringkat popularitas. */
    suspend fun page(perPage: Int = HOME_PAGE_SIZE): ApiResult<List<SongSummary>> =
        safeApiCall(sessionManager) {
            api.songs(page = 1, perPage = perPage).data.map { it.toDomain() }.sortedBy { it.rank }
        }

    /** Lembar lirik dengan override ngulik yang sudah diterapkan server. */
    suspend fun sheet(id: Long): ApiResult<SongSheet> = safeApiCall(sessionManager) { api.song(id).data.toSheet() }

    /** Ngulik: ganti semua kemunculan chord asli di lagu, lalu muat ulang lembar lirik dari server. */
    suspend fun saveOverride(songId: Long, originalSlug: String, replacement: String): ApiResult<SongSheet> =
        thenReload(songId) { api.saveChordOverride(songId, originalSlug, ChordOverrideRequestDto(replacement)) }

    suspend fun resetOverride(songId: Long, originalSlug: String): ApiResult<SongSheet> =
        thenReload(songId) { api.resetChordOverride(songId, originalSlug) }

    suspend fun resetAllOverrides(songId: Long): ApiResult<SongSheet> =
        thenReload(songId) { api.resetChordOverrides(songId) }

    /** Lembar dimuat ulang agar urutan latihan dan lirik selalu memakai aturan override server. */
    private suspend fun thenReload(songId: Long, change: suspend () -> Unit): ApiResult<SongSheet> =
        when (val result = safeApiCall(sessionManager) { change() }) {
            is ApiResult.Failure -> result
            is ApiResult.Success -> sheet(songId)
        }

    companion object {
        /** Satu halaman (P0 tanpa pemuatan lanjutan); 50 = batas server agar lagu berlirik rank 31-35 (F8) ikut tampil. */
        const val HOME_PAGE_SIZE = 50
    }
}

private fun SongDto.toDomain() = SongSummary(id, title, artist, popularityRank, isPremium, isLocked, hasLyrics)

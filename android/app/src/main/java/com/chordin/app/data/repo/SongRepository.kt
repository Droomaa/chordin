package com.chordin.app.data.repo

import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.ChordInApi
import com.chordin.app.data.remote.dto.SongDto
import com.chordin.app.data.remote.safeApiCall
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

    companion object {
        const val HOME_PAGE_SIZE = 30
    }
}

private fun SongDto.toDomain() = SongSummary(id, title, artist, popularityRank, isPremium, isLocked)

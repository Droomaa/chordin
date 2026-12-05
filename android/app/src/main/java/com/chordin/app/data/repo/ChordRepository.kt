package com.chordin.app.data.repo

import com.chordin.app.data.SessionManager
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.ChordInApi
import com.chordin.app.data.remote.dto.ChordDto
import com.chordin.app.data.remote.safeApiCall
import com.chordin.app.domain.ChordSummary
import com.chordin.app.domain.Difficulty
import javax.inject.Inject

class ChordRepository @Inject constructor(
    private val api: ChordInApi,
    private val sessionManager: SessionManager,
) {
    suspend fun all(): ApiResult<List<ChordSummary>> =
        safeApiCall(sessionManager) { api.chords().data.map { it.toDomain() } }

    suspend fun bySlug(slug: String): ApiResult<ChordSummary> =
        safeApiCall(sessionManager) { api.chord(slug).data.toDomain() }
}

internal fun ChordDto.toDomain() = ChordSummary(slug, name, Difficulty.fromApi(difficulty), isTrackable, chordData)

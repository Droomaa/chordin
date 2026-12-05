package com.chordin.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Item `GET /songs`. */
@Serializable
data class SongDto(
    @SerialName("id") val id: Long,
    @SerialName("title") val title: String,
    @SerialName("artist") val artist: String,
    @SerialName("popularity_rank") val popularityRank: Int,
    @SerialName("is_premium") val isPremium: Boolean,
    @SerialName("is_locked") val isLocked: Boolean,
)

/** `GET /songs/{id}`: urutan chord sudah terfilter varian dan terurut `position` oleh server. */
@Serializable
data class SongDetailDto(
    @SerialName("id") val id: Long,
    @SerialName("title") val title: String,
    @SerialName("artist") val artist: String,
    @SerialName("is_premium") val isPremium: Boolean,
    @SerialName("capo") val capo: Int = 0,
    @SerialName("tablature") val tablature: String? = null,
    @SerialName("variant") val variant: String,
    @SerialName("chords") val chords: List<SongChordDto> = emptyList(),
)

@Serializable
data class SongChordDto(
    @SerialName("position") val position: Int,
    @SerialName("label") val label: String? = null,
    @SerialName("chord") val chord: SongChordRefDto,
)

/** Chord di dalam lagu. `chord_data` nullable agar chord tanpa diagram tidak menggagalkan seluruh respons. */
@Serializable
data class SongChordRefDto(
    @SerialName("slug") val slug: String,
    @SerialName("name") val name: String,
    @SerialName("is_trackable") val isTrackable: Boolean,
    @SerialName("chord_data") val chordData: ChordDataDto? = null,
)

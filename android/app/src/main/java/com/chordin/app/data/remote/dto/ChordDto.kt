package com.chordin.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Item `GET /chords` dan `GET /chords/{slug}`. */
@Serializable
data class ChordDto(
    @SerialName("slug") val slug: String,
    @SerialName("name") val name: String,
    @SerialName("difficulty") val difficulty: String,
    @SerialName("is_trackable") val isTrackable: Boolean,
    @SerialName("chord_data") val chordData: ChordDataDto,
)

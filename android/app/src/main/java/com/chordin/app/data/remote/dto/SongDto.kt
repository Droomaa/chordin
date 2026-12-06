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
    /** P1 F8: lagu punya lembar lirik. Default false untuk server lama. */
    @SerialName("has_lyrics") val hasLyrics: Boolean = false,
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
    /** P1 F8: null bila lagu tidak punya lirik. */
    @SerialName("lyrics") val lyrics: List<LyricLineDto>? = null,
)

/**
 * Satu chord progresi setelah override ngulik diterapkan server. [chord] adalah chord yang tampil,
 * [original] chord asli lagu (null pada server lama, berarti sama dengan [chord]).
 */
@Serializable
data class SongChordDto(
    @SerialName("position") val position: Int,
    @SerialName("label") val label: String? = null,
    @SerialName("chord") val chord: SongChordRefDto,
    @SerialName("original") val original: SongChordOriginalDto? = null,
    @SerialName("is_overridden") val isOverridden: Boolean = false,
)

/**
 * Chord di dalam lagu. `slug` null untuk chord hasil ngulik yang tidak ada di katalog; `chord_data` nullable
 * agar chord tanpa diagram tidak menggagalkan seluruh respons.
 */
@Serializable
data class SongChordRefDto(
    @SerialName("slug") val slug: String? = null,
    @SerialName("name") val name: String,
    @SerialName("is_trackable") val isTrackable: Boolean,
    @SerialName("chord_data") val chordData: ChordDataDto? = null,
)

@Serializable
data class SongChordOriginalDto(
    @SerialName("slug") val slug: String,
    @SerialName("name") val name: String,
)

/** Baris lirik; `section` hanya diisi pada baris pertama sebuah bagian. */
@Serializable
data class LyricLineDto(
    @SerialName("line_no") val lineNo: Int,
    @SerialName("section") val section: String? = null,
    @SerialName("text") val text: String,
    @SerialName("chords") val chords: List<LyricChordDto> = emptyList(),
)

/** Chord di atas karakter ke-[charOffset] (indeks code point Unicode) dari teks baris. */
@Serializable
data class LyricChordDto(
    @SerialName("char_offset") val charOffset: Int,
    @SerialName("chord") val chord: SongChordRefDto,
    @SerialName("original") val original: SongChordOriginalDto,
    @SerialName("is_overridden") val isOverridden: Boolean = false,
)

/** Respons `PUT songs/{id}/chord-overrides/{slug}`. */
@Serializable
data class ResolvedChordDto(
    @SerialName("chord") val chord: SongChordRefDto,
    @SerialName("original") val original: SongChordOriginalDto,
    @SerialName("is_overridden") val isOverridden: Boolean,
)

@Serializable
data class ChordOverrideRequestDto(@SerialName("replacement") val replacement: String)

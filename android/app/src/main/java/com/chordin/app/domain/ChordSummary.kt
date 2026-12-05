package com.chordin.app.domain

import com.chordin.app.data.remote.dto.ChordDataDto

enum class Difficulty(val apiValue: String, val label: String) {
    BASIC("basic", "Basic"),
    INTERMEDIATE("intermediate", "Intermediate"),
    ;

    companion object {
        /** Nilai tak dikenal dianggap Intermediate agar chord baru dari server tetap tampil. */
        fun fromApi(value: String): Difficulty = entries.firstOrNull { it.apiValue == value } ?: INTERMEDIATE
    }
}

/** Chord di Library. [isTrackable] false (mis. barre) berarti latihan kamera belum tersedia. */
data class ChordSummary(
    val slug: String,
    val name: String,
    val difficulty: Difficulty,
    val isTrackable: Boolean,
    val data: ChordDataDto,
)

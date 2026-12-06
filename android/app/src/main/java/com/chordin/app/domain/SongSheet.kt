package com.chordin.app.domain

import com.chordin.app.data.remote.dto.ChordDataDto

/**
 * Chord lagu setelah override ngulik diterapkan server. [slug] dan [data] null bila pengganti tidak ada di
 * katalog; chord seperti itu tidak bisa dilatih kamera.
 */
data class ResolvedChord(
    val originalSlug: String,
    val originalName: String,
    val name: String,
    val slug: String?,
    val isTrackable: Boolean,
    val isOverridden: Boolean,
    val data: ChordDataDto?,
)

/** Chord di atas karakter ke-[charOffset] (indeks code point Unicode) dari teks baris. */
data class SheetChord(val charOffset: Int, val chord: ResolvedChord)

data class SheetLine(val lineNo: Int, val section: String?, val text: String, val chords: List<SheetChord>)

/** Lembar lirik lagu (PRD F8). [lines] null berarti lagu tidak punya lirik. */
data class SongSheet(
    val id: Long,
    val title: String,
    val artist: String,
    val capo: Int,
    val isPremium: Boolean,
    val lines: List<SheetLine>?,
)

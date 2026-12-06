package com.chordin.app.domain

/** Lagu di daftar Home. [isLocked] dihitung server: lagu premium untuk user non-premium. */
data class SongSummary(
    val id: Long,
    val title: String,
    val artist: String,
    val rank: Int,
    val isPremium: Boolean,
    val isLocked: Boolean,
    /** P1 F8: lagu punya lembar lirik. */
    val hasLyrics: Boolean = false,
)

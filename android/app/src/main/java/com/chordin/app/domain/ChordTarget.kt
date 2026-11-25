package com.chordin.app.domain

/** Jari yang dievaluasi beserta indeks landmark ujung jari MediaPipe. Ibu jari tidak dievaluasi. */
enum class FingerId(val id: Int, val landmark: Int) {
    INDEX(1, 8),
    MIDDLE(2, 12),
    RING(3, 16),
    PINKY(4, 20);

    companion object {
        fun fromId(id: Int): FingerId =
            entries.firstOrNull { it.id == id }
                ?: throw IllegalArgumentException("Unknown finger_id: $id (expected 1-4)")
    }
}

/** Posisi target satu jari: senar 1-6 dan fret 1-5. */
data class FingerTarget(val finger: FingerId, val string: Int, val fret: Int)

/** Chord yang siap dievaluasi tracker; `fingers` urut menurut `finger.id`. */
data class ChordTarget(val slug: String, val name: String, val fingers: List<FingerTarget>)

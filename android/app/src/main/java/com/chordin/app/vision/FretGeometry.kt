package com.chordin.app.vision

import kotlin.math.pow

/** Geometri ruang fretboard ternormalisasi (fret 0-5, senar 1-6). */
object FretGeometry {
    const val MAX_FRET: Int = 5
    const val STRING_COUNT: Int = 6

    /** Setengah lebar band senar pada sumbu v (senar s menempati stringV(s) ± nilai ini). */
    const val STRING_HALF_BAND: Float = 0.1f

    private val scale: Double = 1.0 - 2.0.pow(-MAX_FRET / 12.0)

    /** Posisi u fret wire ke-[n]: `(1 - 2^(-n/12)) / (1 - 2^(-5/12))`; 0 = nut, 1 = fret ke-5. */
    fun boundary(n: Int): Float {
        require(n in 0..MAX_FRET) { "Fret must be in 0..$MAX_FRET, was $n" }
        return ((1.0 - 2.0.pow(-n / 12.0)) / scale).toFloat()
    }

    /** Pusat v senar [string]: `(6 - s) / 5`; senar 6 di v = 0, senar 1 di v = 1. */
    fun stringV(string: Int): Float {
        require(string in 1..STRING_COUNT) { "String must be in 1..$STRING_COUNT, was $string" }
        return (STRING_COUNT - string) / (STRING_COUNT - 1).toFloat()
    }
}

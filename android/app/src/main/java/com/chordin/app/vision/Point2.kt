package com.chordin.app.vision

/** Titik di ruang gambar (piksel atau ternormalisasi, asal konsisten dengan [Calibration]). */
data class Point2(val x: Float, val y: Float)

/** Titik di ruang fretboard: u = 0 di nut, u = 1 di fret wire ke-5; v = 0 di senar 6, v = 1 di senar 1. */
data class FretPoint(val u: Float, val v: Float) {
    /** True bila u dan v berhingga dan berada di [0, 1]; NaN/tak hingga dari homografi selalu false. */
    val isOnFretboard: Boolean
        get() = u.isFinite() && v.isFinite() && u in 0f..1f && v in 0f..1f

    val isFinite: Boolean
        get() = u.isFinite() && v.isFinite()
}

/** Empat titik kalibrasi di ruang gambar, diketuk pengguna pada sudut area fret 0-5. */
data class Calibration(
    val nutString6: Point2,
    val nutString1: Point2,
    val fret5String6: Point2,
    val fret5String1: Point2,
)

package com.chordin.app.vision

/** Titik di ruang gambar (piksel atau ternormalisasi, asal konsisten dengan [Calibration]). */
data class Point2(val x: Float, val y: Float)

/** Titik di ruang fretboard: u = 0 di nut, u = 1 di fret wire ke-5; v = 0 di senar 6, v = 1 di senar 1. */
data class FretPoint(val u: Float, val v: Float)

/** Empat titik kalibrasi di ruang gambar, diketuk pengguna pada sudut area fret 0-5. */
data class Calibration(
    val nutString6: Point2,
    val nutString1: Point2,
    val fret5String6: Point2,
    val fret5String1: Point2,
)

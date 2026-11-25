package com.chordin.app.vision

/**
 * Memetakan titik gambar ke ruang fretboard lewat homografi dari [Calibration]:
 * nutString6 -> (0,0), nutString1 -> (0,1), fret5String6 -> (1,0), fret5String1 -> (1,1).
 */
class FretboardMapper private constructor(private val h: DoubleArray) {

    /**
     * Koordinat fretboard untuk [p]. Titik di garis hilang perspektif menghasilkan nilai tak hingga/NaN,
     * yang jatuh di luar [0, 1] sehingga diperlakukan di luar area fretboard.
     */
    fun toFretboard(p: Point2): FretPoint {
        val mapped = Homography.apply(h, p)
        return FretPoint(u = mapped.x, v = mapped.y)
    }

    companion object {
        private val UNIT_SQUARE = listOf(
            Point2(0f, 0f),
            Point2(0f, 1f),
            Point2(1f, 0f),
            Point2(1f, 1f),
        )

        /** Null bila kalibrasi degenerat (titik berimpit atau segaris). */
        fun create(c: Calibration): FretboardMapper? {
            val src = listOf(c.nutString6, c.nutString1, c.fret5String6, c.fret5String1)
            return Homography.fromQuad(src, UNIT_SQUARE)?.let(::FretboardMapper)
        }
    }
}

package com.chordin.app.vision

data class GridLine(val start: Point2, val end: Point2)

/**
 * Garis fret 0-5 (dari senar 6 ke senar 1) dan senar 6-1 (dari nut ke fret 5) di koordinat overlay,
 * lewat homografi balik dari ruang fretboard. Dipakai overlay kalibrasi untuk mencocokkan fret asli.
 */
data class FretboardGrid(val frets: List<GridLine>, val strings: List<GridLine>) {

    companion object {
        private val UNIT_SQUARE = listOf(Point2(0f, 0f), Point2(0f, 1f), Point2(1f, 0f), Point2(1f, 1f))

        /** Null bila kalibrasi degenerat. */
        fun of(c: Calibration): FretboardGrid? {
            val screen = listOf(c.nutString6, c.nutString1, c.fret5String6, c.fret5String1)
            val h = Homography.fromQuad(UNIT_SQUARE, screen) ?: return null
            fun at(u: Float, v: Float) = Homography.apply(h, Point2(u, v))

            val frets = (0..FretGeometry.MAX_FRET).map { n ->
                val u = FretGeometry.boundary(n)
                GridLine(at(u, 0f), at(u, 1f))
            }
            val strings = (FretGeometry.STRING_COUNT downTo 1).map { s ->
                val v = FretGeometry.stringV(s)
                GridLine(at(0f, v), at(1f, v))
            }
            return FretboardGrid(frets, strings)
        }
    }
}

package com.chordin.app.ui.learn

import com.chordin.app.vision.Calibration
import com.chordin.app.vision.Point2
import kotlin.math.hypot

/** Empat handle kalibrasi yang bisa diseret, urut sesuai [Calibration]. */
enum class CalibrationHandle(val label: String) {
    NUT_STRING6("Nut senar 6"),
    NUT_STRING1("Nut senar 1"),
    FRET5_STRING6("Fret 5 senar 6"),
    FRET5_STRING1("Fret 5 senar 1");

    fun pointOf(c: Calibration): Point2 = when (this) {
        NUT_STRING6 -> c.nutString6
        NUT_STRING1 -> c.nutString1
        FRET5_STRING6 -> c.fret5String6
        FRET5_STRING1 -> c.fret5String1
    }

    /** Memindahkan handle ini ke [to], dijepit ke [0, width] x [0, height]. */
    fun move(
        c: Calibration,
        to: Point2,
        width: Float = Float.POSITIVE_INFINITY,
        height: Float = Float.POSITIVE_INFINITY,
    ): Calibration {
        val p = Point2(to.x.coerceIn(0f, width), to.y.coerceIn(0f, height))
        return when (this) {
            NUT_STRING6 -> c.copy(nutString6 = p)
            NUT_STRING1 -> c.copy(nutString1 = p)
            FRET5_STRING6 -> c.copy(fret5String6 = p)
            FRET5_STRING1 -> c.copy(fret5String1 = p)
        }
    }

    companion object {
        /** Handle terdekat dari [touch] dalam jarak [maxDistance], atau null. */
        fun nearest(c: Calibration, touch: Point2, maxDistance: Float): CalibrationHandle? =
            entries
                .map { it to it.pointOf(c).distanceTo(touch) }
                .filter { it.second <= maxDistance }
                .minByOrNull { it.second }
                ?.first

        private fun Point2.distanceTo(o: Point2): Float = hypot(x - o.x, y - o.y)
    }
}

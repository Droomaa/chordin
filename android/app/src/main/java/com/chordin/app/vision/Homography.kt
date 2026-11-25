package com.chordin.app.vision

import kotlin.math.abs
import kotlin.math.hypot

/** Homografi 4 titik dalam Kotlin murni (pengganti `Matrix.setPolyToPoly` agar teruji di JVM). */
object Homography {
    private const val PIVOT_EPSILON = 1e-9

    /** Batas |sin sudut| di bawahnya tiga titik dianggap segaris; relatif, sehingga berlaku untuk piksel maupun koordinat ternormalisasi. */
    private const val COLLINEAR_SIN_EPSILON = 1e-4

    /**
     * Menghitung `h0..h7` (h8 = 1) yang memetakan tiap `src[i]` ke `dst[i]`.
     * Mengembalikan null bila salah satu quad degenerat (titik berimpit atau tiga titik segaris)
     * atau sistem 8x8 singular (pivot < 1e-9).
     */
    fun fromQuad(src: List<Point2>, dst: List<Point2>): DoubleArray? {
        require(src.size == 4 && dst.size == 4) { "Homography needs exactly 4 point pairs" }
        if (isDegenerate(src) || isDegenerate(dst)) return null

        val a = Array(8) { DoubleArray(9) }
        for (i in 0 until 4) {
            val x = src[i].x.toDouble()
            val y = src[i].y.toDouble()
            val u = dst[i].x.toDouble()
            val v = dst[i].y.toDouble()
            a[2 * i] = doubleArrayOf(x, y, 1.0, 0.0, 0.0, 0.0, -u * x, -u * y, u)
            a[2 * i + 1] = doubleArrayOf(0.0, 0.0, 0.0, x, y, 1.0, -v * x, -v * y, v)
        }
        return solve(a)
    }

    /** Menerapkan `(x, y) -> ((h0x+h1y+h2)/w, (h3x+h4y+h5)/w)`, `w = h6x+h7y+1`. */
    fun apply(h: DoubleArray, p: Point2): Point2 {
        val x = p.x.toDouble()
        val y = p.y.toDouble()
        val w = h[6] * x + h[7] * y + 1.0
        return Point2(
            ((h[0] * x + h[1] * y + h[2]) / w).toFloat(),
            ((h[3] * x + h[4] * y + h[5]) / w).toFloat(),
        )
    }

    /** Eliminasi Gauss dengan pivot parsial pada matriks augmented 8x9. */
    private fun solve(a: Array<DoubleArray>): DoubleArray? {
        val n = a.size
        for (col in 0 until n) {
            val pivotRow = (col until n).maxBy { abs(a[it][col]) }
            if (abs(a[pivotRow][col]) < PIVOT_EPSILON) return null
            if (pivotRow != col) a[col] = a[pivotRow].also { a[pivotRow] = a[col] }

            for (row in col + 1 until n) {
                val factor = a[row][col] / a[col][col]
                if (factor == 0.0) continue
                for (k in col..n) a[row][k] -= factor * a[col][k]
            }
        }
        val h = DoubleArray(n)
        for (row in n - 1 downTo 0) {
            var sum = a[row][n]
            for (k in row + 1 until n) sum -= a[row][k] * h[k]
            h[row] = sum / a[row][row]
        }
        return h
    }

    private fun isDegenerate(q: List<Point2>): Boolean {
        for (i in 0 until 4) for (j in i + 1 until 4) for (k in j + 1 until 4) {
            if (isCollinear(q[i], q[j], q[k])) return true
        }
        return false
    }

    private fun isCollinear(a: Point2, b: Point2, c: Point2): Boolean {
        val abx = (b.x - a.x).toDouble()
        val aby = (b.y - a.y).toDouble()
        val acx = (c.x - a.x).toDouble()
        val acy = (c.y - a.y).toDouble()
        val cross = abs(abx * acy - aby * acx)
        // cross = |ab| * |ac| * |sin θ|; titik berimpit membuat kedua sisi nol.
        return cross <= COLLINEAR_SIN_EPSILON * hypot(abx, aby) * hypot(acx, acy)
    }
}

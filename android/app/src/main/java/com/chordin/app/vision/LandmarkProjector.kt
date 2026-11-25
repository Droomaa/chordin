package com.chordin.app.vision

/** Mengubah landmark ternormalisasi MediaPipe (0-1, sudah tegak) ke piksel overlay. */
object LandmarkProjector {
    /** [mirror] true untuk kamera depan, karena preview di-mirror sedangkan frame analisis tidak. */
    fun project(nx: Float, ny: Float, width: Float, height: Float, mirror: Boolean): Point2 =
        Point2(
            x = (if (mirror) 1f - nx else nx) * width,
            y = ny * height,
        )
}

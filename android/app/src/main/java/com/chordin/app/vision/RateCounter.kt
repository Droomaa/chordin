package com.chordin.app.vision

/**
 * Laju kejadian per detik dalam jendela geser (mis. hasil analisis MediaPipe per detik, metrik PRD
 * "analisis minimal 15 FPS"). Tidak thread-safe; panggil dari satu thread.
 */
class RateCounter(private val windowMs: Long) {

    init {
        require(windowMs > 0) { "windowMs must be > 0, was $windowMs" }
    }

    private val times = ArrayDeque<Long>()

    /** Kejadian per detik di jendela terakhir, atau null bila belum ada dua kejadian. */
    val rate: Float?
        get() {
            if (times.size < 2) return null
            val spanMs = times.last() - times.first()
            return if (spanMs <= 0) null else (times.size - 1) * 1_000f / spanMs
        }

    fun onEvent(nowMs: Long) {
        times.addLast(nowMs)
        while (times.isNotEmpty() && times.first() < nowMs - windowMs) times.removeFirst()
    }
}

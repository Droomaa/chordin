package com.chordin.app.vision

/** Menghitung frame berturut-turut yang semua jarinya CORRECT; frame lain mengulang hitungan. */
class HoldDetector(private val holdFrames: Int = TrackerConfig.HOLD_FRAMES) {

    init {
        require(holdFrames >= 1) { "holdFrames must be >= 1, was $holdFrames" }
    }

    private var count = 0

    /** True setelah [holdFrames] frame benar berturut-turut, dan tetap true selama berikutnya benar. */
    fun update(allCorrect: Boolean): Boolean {
        count = if (allCorrect) minOf(count + 1, holdFrames) else 0
        return count >= holdFrames
    }

    fun reset() {
        count = 0
    }
}

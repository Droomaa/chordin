package com.chordin.app.vision

import com.chordin.app.domain.FingerId

/** EMA per jari pada ruang fretboard. Null atau nilai tak berhingga mengosongkan state jari itu. */
class TipSmoother(private val alpha: Float = TrackerConfig.EMA_ALPHA) {

    init {
        require(alpha > 0f && alpha <= 1f) { "alpha must be in (0, 1], was $alpha" }
    }

    private val state = mutableMapOf<FingerId, FretPoint>()

    fun smooth(finger: FingerId, p: FretPoint?): FretPoint? {
        if (p == null || !p.isFinite) {
            state.remove(finger)
            return null
        }
        val prev = state[finger]
        val next = if (prev == null) {
            p
        } else {
            FretPoint(
                u = alpha * p.u + (1 - alpha) * prev.u,
                v = alpha * p.v + (1 - alpha) * prev.v,
            )
        }
        state[finger] = next
        return next
    }

    fun reset() = state.clear()
}

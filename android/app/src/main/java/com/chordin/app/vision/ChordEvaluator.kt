package com.chordin.app.vision

import com.chordin.app.domain.ChordTarget
import com.chordin.app.domain.FingerId
import com.chordin.app.domain.FingerTarget

enum class FingerStatus { CORRECT, WRONG, MISSING }

data class ChordEvaluation(val perFinger: Map<FingerId, FingerStatus>) {
    /** True bila ada jari yang dievaluasi dan semuanya CORRECT. */
    val allCorrect: Boolean
        get() = perFinger.isNotEmpty() && perFinger.values.all { it == FingerStatus.CORRECT }
}

object ChordEvaluator {
    /**
     * CORRECT: di dalam sel target yang diperlebar [TrackerConfig.CELL_MARGIN] x ukuran sel di tiap sisi.
     * WRONG: di area fretboard (u, v di [0, 1]) tetapi di luar sel. MISSING: null, tak berhingga, atau di luar area.
     */
    fun evaluate(target: ChordTarget, tips: Map<FingerId, FretPoint?>): ChordEvaluation =
        ChordEvaluation(target.fingers.associate { it.finger to statusOf(it, tips[it.finger]) })

    private fun statusOf(target: FingerTarget, tip: FretPoint?): FingerStatus {
        if (tip == null || !tip.isOnFretboard) return FingerStatus.MISSING

        val uStart = FretGeometry.boundary(target.fret - 1)
        val uEnd = FretGeometry.boundary(target.fret)
        val vCenter = FretGeometry.stringV(target.string)
        val uMargin = (uEnd - uStart) * TrackerConfig.CELL_MARGIN
        val halfBand = FretGeometry.STRING_HALF_BAND
        val vMargin = 2 * halfBand * TrackerConfig.CELL_MARGIN

        val inU = tip.u >= uStart - uMargin && tip.u <= uEnd + uMargin
        val inV = tip.v >= vCenter - halfBand - vMargin && tip.v <= vCenter + halfBand + vMargin
        return if (inU && inV) FingerStatus.CORRECT else FingerStatus.WRONG
    }
}

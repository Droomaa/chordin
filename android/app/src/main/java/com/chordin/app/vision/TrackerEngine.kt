package com.chordin.app.vision

import com.chordin.app.domain.ChordTarget
import com.chordin.app.domain.FingerId

data class TrackerOutput(
    val evaluation: ChordEvaluation,
    val handVisible: Boolean,
    val perfect: Boolean,
    /** Posisi ujung jari target di ruang fretboard setelah smoothing; null bila MISSING. */
    val tips: Map<FingerId, FretPoint?>,
)

/** Pipeline per frame: tip -> homografi -> saring area fretboard -> EMA -> evaluasi -> hold. */
class TrackerEngine(
    private val mapper: FretboardMapper,
    private val target: ChordTarget,
) {
    private val smoother = TipSmoother()
    private val hold = HoldDetector()

    fun process(frame: HandFrame?): TrackerOutput {
        if (frame == null) {
            reset()
            val tips = target.fingers.associate { it.finger to null as FretPoint? }
            return TrackerOutput(ChordEvaluator.evaluate(target, tips), handVisible = false, perfect = false, tips = tips)
        }

        val tips = target.fingers.associate { ft ->
            // Titik di luar [0, 1] atau tak berhingga disaring sebelum EMA, agar menjadi MISSING
            // dan tidak ditarik masuk ke fretboard oleh nilai sebelumnya.
            val mapped = mapper.toFretboard(frame.tip(ft.finger)).takeIf { it.isOnFretboard }
            ft.finger to smoother.smooth(ft.finger, mapped)
        }
        val evaluation = ChordEvaluator.evaluate(target, tips)
        val perfect = hold.update(evaluation.allCorrect)
        return TrackerOutput(evaluation, handVisible = true, perfect = perfect, tips = tips)
    }

    fun reset() {
        smoother.reset()
        hold.reset()
    }
}

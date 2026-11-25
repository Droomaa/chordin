package com.chordin.app.vision

import com.chordin.app.domain.ChordTarget
import com.chordin.app.domain.FingerId
import com.chordin.app.domain.FingerTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordEvaluatorTest {

    // Fret 3 senar 5: sel u [0.435, 0.634], v [0.1, 0.3]; diperlebar menjadi u [0.395, 0.674], v [0.06, 0.34].
    private val ringOnFret3String5 = ChordTarget("t", "T", listOf(FingerTarget(FingerId.RING, 5, 3)))

    private fun statusOf(tip: FretPoint?): FingerStatus =
        ChordEvaluator.evaluate(ringOnFret3String5, mapOf(FingerId.RING to tip)).perFinger.getValue(FingerId.RING)

    @Test
    fun `tip at cell center is CORRECT`() {
        assertEquals(FingerStatus.CORRECT, statusOf(FretPoint(0.535f, 0.2f)))
    }

    @Test
    fun `tip inside margin is CORRECT`() {
        assertEquals(FingerStatus.CORRECT, statusOf(FretPoint(0.66f, 0.2f)))
    }

    @Test
    fun `tip outside margin but on fretboard is WRONG`() {
        assertEquals(FingerStatus.WRONG, statusOf(FretPoint(0.70f, 0.2f)))
    }

    @Test
    fun `tip beyond fretboard is MISSING`() {
        assertEquals(FingerStatus.MISSING, statusOf(FretPoint(1.2f, 0.2f)))
    }

    @Test
    fun `tip below zero is MISSING`() {
        assertEquals(FingerStatus.MISSING, statusOf(FretPoint(0.535f, -0.01f)))
    }

    @Test
    fun `null tip is MISSING`() {
        assertEquals(FingerStatus.MISSING, statusOf(null))
    }

    @Test
    fun `absent tip entry is MISSING`() {
        val evaluation = ChordEvaluator.evaluate(ringOnFret3String5, emptyMap())
        assertEquals(FingerStatus.MISSING, evaluation.perFinger.getValue(FingerId.RING))
    }

    @Test
    fun `non finite tip is MISSING`() {
        listOf(
            FretPoint(Float.NaN, 0.2f),
            FretPoint(0.535f, Float.NaN),
            FretPoint(Float.POSITIVE_INFINITY, 0.2f),
            FretPoint(0.535f, Float.NEGATIVE_INFINITY),
        ).forEach { tip -> assertEquals("tip $tip", FingerStatus.MISSING, statusOf(tip)) }
    }

    @Test
    fun `allCorrect false when one finger wrong`() {
        val target = ChordTarget(
            "t", "T",
            listOf(FingerTarget(FingerId.INDEX, 2, 1), FingerTarget(FingerId.RING, 5, 3)),
        )
        val evaluation = ChordEvaluator.evaluate(
            target,
            mapOf(FingerId.INDEX to FretPoint(0.112f, 0.8f), FingerId.RING to FretPoint(0.70f, 0.2f)),
        )
        assertEquals(FingerStatus.CORRECT, evaluation.perFinger.getValue(FingerId.INDEX))
        assertFalse(evaluation.allCorrect)
    }

    @Test
    fun `allCorrect true when every finger correct`() {
        assertTrue(ChordEvaluator.evaluate(ringOnFret3String5, mapOf(FingerId.RING to FretPoint(0.535f, 0.2f))).allCorrect)
    }

    @Test
    fun `allCorrect false for chord without fingers`() {
        assertFalse(ChordEvaluator.evaluate(ChordTarget("open", "Open", emptyList()), emptyMap()).allCorrect)
    }
}

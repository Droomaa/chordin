package com.chordin.app.vision

import com.chordin.app.domain.FingerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TipSmootherTest {

    private fun assertPoint(expected: FretPoint, actual: FretPoint?) {
        requireNotNull(actual) { "expected $expected, was null" }
        assertEquals(expected.u, actual.u, 1e-4f)
        assertEquals(expected.v, actual.v, 1e-4f)
    }

    @Test
    fun `first value passes through then ema applies`() {
        val smoother = TipSmoother()
        assertPoint(FretPoint(1f, 1f), smoother.smooth(FingerId.INDEX, FretPoint(1f, 1f)))
        assertPoint(FretPoint(0.6f, 0.6f), smoother.smooth(FingerId.INDEX, FretPoint(0f, 0f)))
    }

    @Test
    fun `null resets so next value passes through`() {
        val smoother = TipSmoother()
        smoother.smooth(FingerId.INDEX, FretPoint(1f, 1f))
        assertNull(smoother.smooth(FingerId.INDEX, null))
        assertPoint(FretPoint(0f, 0f), smoother.smooth(FingerId.INDEX, FretPoint(0f, 0f)))
    }

    @Test
    fun `non finite value resets like null and does not poison state`() {
        val smoother = TipSmoother()
        smoother.smooth(FingerId.INDEX, FretPoint(1f, 1f))
        assertNull(smoother.smooth(FingerId.INDEX, FretPoint(Float.NaN, 0.5f)))
        assertNull(smoother.smooth(FingerId.INDEX, FretPoint(0.5f, Float.POSITIVE_INFINITY)))
        assertPoint(FretPoint(0.2f, 0.3f), smoother.smooth(FingerId.INDEX, FretPoint(0.2f, 0.3f)))
    }

    @Test
    fun `fingers are smoothed independently`() {
        val smoother = TipSmoother()
        smoother.smooth(FingerId.INDEX, FretPoint(1f, 1f))
        assertPoint(FretPoint(0f, 0f), smoother.smooth(FingerId.MIDDLE, FretPoint(0f, 0f)))
    }

    @Test
    fun `reset clears every finger`() {
        val smoother = TipSmoother()
        smoother.smooth(FingerId.INDEX, FretPoint(1f, 1f))
        smoother.reset()
        assertPoint(FretPoint(0f, 0f), smoother.smooth(FingerId.INDEX, FretPoint(0f, 0f)))
    }
}

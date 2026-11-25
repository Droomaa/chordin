package com.chordin.app.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoldDetectorTest {

    @Test
    fun `tenth consecutive correct frame triggers`() {
        val hold = HoldDetector()
        val results = List(10) { hold.update(true) }
        assertEquals(List(9) { false } + true, results)
    }

    @Test
    fun `stays triggered while still correct`() {
        val hold = HoldDetector()
        repeat(10) { hold.update(true) }
        assertTrue(hold.update(true))
    }

    @Test
    fun `incorrect frame mid hold restarts count`() {
        val hold = HoldDetector()
        repeat(5) { hold.update(true) }
        assertFalse(hold.update(false))
        repeat(9) { assertFalse("frame ${it + 1} after reset", hold.update(true)) }
        assertTrue(hold.update(true))
    }

    @Test
    fun `reset requires ten more frames`() {
        val hold = HoldDetector()
        repeat(10) { hold.update(true) }
        hold.reset()
        repeat(9) { assertFalse(hold.update(true)) }
        assertTrue(hold.update(true))
    }
}

package com.chordin.app.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultStallDetectorTest {

    @Test
    fun `stalls only after more than max pending submissions without a result`() {
        val detector = ResultStallDetector(maxPending = 3)
        val stalled = List(4) { detector.onSubmitted() }
        assertEquals(listOf(false, false, false, true), stalled)
    }

    @Test
    fun `result clears pending count`() {
        val detector = ResultStallDetector(maxPending = 3)
        repeat(3) { detector.onSubmitted() }
        detector.onResult()
        repeat(3) { assertFalse(detector.onSubmitted()) }
        assertTrue(detector.onSubmitted())
    }

    @Test
    fun `reset clears pending count`() {
        val detector = ResultStallDetector(maxPending = 2)
        repeat(2) { detector.onSubmitted() }
        detector.reset()
        repeat(2) { assertFalse(detector.onSubmitted()) }
    }

    @Test
    fun `max pending must be positive`() {
        assertThrows(IllegalArgumentException::class.java) { ResultStallDetector(maxPending = 0) }
    }
}

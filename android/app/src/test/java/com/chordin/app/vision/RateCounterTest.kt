package com.chordin.app.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class RateCounterTest {

    @Test
    fun `no rate until the window has two events`() {
        val counter = RateCounter(windowMs = 1_000)
        assertNull(counter.rate)
        counter.onEvent(0)
        assertNull(counter.rate)
    }

    @Test
    fun `steady 15 events per second gives 15 per second`() {
        val counter = RateCounter(windowMs = 1_000)
        // Satu kejadian tiap 66,67 ms selama 2 detik.
        (0..30).forEach { counter.onEvent(it * 2_000L / 30) }
        assertEquals(15f, counter.rate!!, 0.01f)
    }

    @Test
    fun `old events fall out of the window`() {
        val counter = RateCounter(windowMs = 1_000)
        (0..30).forEach { counter.onEvent(it * 1_000L / 30) } // 30/detik selama 1 detik
        (1..2).forEach { counter.onEvent(1_000L + it * 500L) } // lalu 2/detik
        assertEquals(2f, counter.rate!!, 0.01f)
    }

    @Test
    fun `window must be positive`() {
        assertThrows(IllegalArgumentException::class.java) { RateCounter(windowMs = 0) }
    }
}

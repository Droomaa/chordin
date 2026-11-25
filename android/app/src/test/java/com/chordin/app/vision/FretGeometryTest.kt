package com.chordin.app.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FretGeometryTest {

    @Test
    fun `boundary at nut is zero`() {
        assertEquals(0f, FretGeometry.boundary(0), 1e-6f)
    }

    @Test
    fun `boundaries follow equal temperament scaled to fifth fret`() {
        val expected = listOf(0.224f, 0.435f, 0.634f, 0.822f, 1.0f)
        expected.forEachIndexed { i, value ->
            assertEquals("boundary(${i + 1})", value, FretGeometry.boundary(i + 1), 1e-3f)
        }
    }

    @Test
    fun `string v runs from sixth string at zero to first string at one`() {
        assertEquals(0f, FretGeometry.stringV(6), 1e-6f)
        assertEquals(1f, FretGeometry.stringV(1), 1e-6f)
        assertEquals(0.2f, FretGeometry.stringV(5), 1e-6f)
    }

    @Test
    fun `out of range fret or string is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { FretGeometry.boundary(6) }
        assertThrows(IllegalArgumentException::class.java) { FretGeometry.boundary(-1) }
        assertThrows(IllegalArgumentException::class.java) { FretGeometry.stringV(0) }
        assertThrows(IllegalArgumentException::class.java) { FretGeometry.stringV(7) }
    }
}

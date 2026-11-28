package com.chordin.app.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FretboardGridTest {

    // Nut di x = 100, fret 5 di x = 500; senar 6 di y = 100, senar 1 di y = 350.
    private val square = Calibration(
        nutString6 = Point2(100f, 100f),
        nutString1 = Point2(100f, 350f),
        fret5String6 = Point2(500f, 100f),
        fret5String1 = Point2(500f, 350f),
    )

    private fun assertPoint(expected: Point2, actual: Point2) {
        assertEquals("x", expected.x, actual.x, 1e-2f)
        assertEquals("y", expected.y, actual.y, 1e-2f)
    }

    @Test
    fun `fret lines run from string 6 to string 1 at each fret boundary`() {
        val grid = FretboardGrid.of(square)!!

        assertEquals(FretGeometry.MAX_FRET + 1, grid.frets.size)
        grid.frets.forEachIndexed { n, line ->
            val x = 100f + 400f * FretGeometry.boundary(n)
            assertPoint(Point2(x, 100f), line.start)
            assertPoint(Point2(x, 350f), line.end)
        }
    }

    @Test
    fun `string lines run from nut to fret 5 for strings 6 to 1`() {
        val grid = FretboardGrid.of(square)!!

        assertEquals(FretGeometry.STRING_COUNT, grid.strings.size)
        grid.strings.forEachIndexed { i, line ->
            val y = 100f + 250f * FretGeometry.stringV(FretGeometry.STRING_COUNT - i)
            assertPoint(Point2(100f, y), line.start)
            assertPoint(Point2(500f, y), line.end)
        }
    }

    @Test
    fun `outer lines pass through the calibration corners`() {
        val trap = Calibration(Point2(150f, 120f), Point2(150f, 300f), Point2(500f, 60f), Point2(500f, 360f))
        val grid = FretboardGrid.of(trap)!!

        assertPoint(trap.nutString6, grid.frets.first().start)
        assertPoint(trap.nutString1, grid.frets.first().end)
        assertPoint(trap.fret5String6, grid.frets.last().start)
        assertPoint(trap.fret5String1, grid.frets.last().end)
    }

    @Test
    fun `degenerate calibration has no grid`() {
        val p = Point2(200f, 200f)
        assertNull(FretboardGrid.of(Calibration(p, p, p, p)))
    }
}

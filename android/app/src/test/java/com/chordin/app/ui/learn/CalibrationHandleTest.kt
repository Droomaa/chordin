package com.chordin.app.ui.learn

import com.chordin.app.vision.Calibration
import com.chordin.app.vision.Point2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalibrationHandleTest {

    private val c = Calibration(
        nutString6 = Point2(100f, 100f),
        nutString1 = Point2(100f, 300f),
        fret5String6 = Point2(400f, 100f),
        fret5String1 = Point2(400f, 300f),
    )

    @Test
    fun `labels follow plan wording`() {
        assertEquals(
            listOf("Nut senar 6", "Nut senar 1", "Fret 5 senar 6", "Fret 5 senar 1"),
            CalibrationHandle.entries.map { it.label },
        )
    }

    @Test
    fun `nearest handle within radius is picked`() {
        assertEquals(CalibrationHandle.FRET5_STRING1, CalibrationHandle.nearest(c, Point2(390f, 310f), maxDistance = 40f))
        assertEquals(CalibrationHandle.NUT_STRING6, CalibrationHandle.nearest(c, Point2(110f, 95f), maxDistance = 40f))
    }

    @Test
    fun `touch far from every handle picks nothing`() {
        assertNull(CalibrationHandle.nearest(c, Point2(250f, 200f), maxDistance = 40f))
    }

    @Test
    fun `moving a handle changes only that corner`() {
        val moved = CalibrationHandle.NUT_STRING1.move(c, Point2(120f, 320f))
        assertEquals(c.copy(nutString1 = Point2(120f, 320f)), moved)
        assertEquals(Point2(120f, 320f), CalibrationHandle.NUT_STRING1.pointOf(moved))
    }

    @Test
    fun `moved handle is clamped inside the overlay`() {
        val moved = CalibrationHandle.FRET5_STRING6.move(c, Point2(-20f, 999f), width = 300f, height = 400f)
        assertEquals(Point2(0f, 400f), moved.fret5String6)
    }
}

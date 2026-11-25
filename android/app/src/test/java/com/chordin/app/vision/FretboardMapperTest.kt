package com.chordin.app.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FretboardMapperTest {

    private val square = Calibration(
        nutString6 = Point2(100f, 100f),
        nutString1 = Point2(100f, 350f),
        fret5String6 = Point2(500f, 100f),
        fret5String1 = Point2(500f, 350f),
    )

    private val trap = Calibration(
        nutString6 = Point2(150f, 120f),
        nutString1 = Point2(150f, 300f),
        fret5String6 = Point2(500f, 60f),
        fret5String1 = Point2(500f, 360f),
    )

    private fun assertMaps(mapper: FretboardMapper, screen: Point2, u: Float, v: Float) {
        val p = mapper.toFretboard(screen)
        assertEquals("u for $screen", u, p.u, 1e-3f)
        assertEquals("v for $screen", v, p.v, 1e-3f)
    }

    @Test
    fun `axis aligned quad maps linearly`() {
        assertMaps(FretboardMapper.create(square)!!, Point2(300f, 225f), 0.5f, 0.5f)
    }

    @Test
    fun `perspective quad maps diagonal intersection to center`() {
        assertMaps(FretboardMapper.create(trap)!!, Point2(281.25f, 210f), 0.5f, 0.5f)
    }

    @Test
    fun `corners map to unit square corners`() {
        val mapper = FretboardMapper.create(trap)!!
        assertMaps(mapper, trap.nutString6, 0f, 0f)
        assertMaps(mapper, trap.nutString1, 0f, 1f)
        assertMaps(mapper, trap.fret5String6, 1f, 0f)
        assertMaps(mapper, trap.fret5String1, 1f, 1f)
    }

    @Test
    fun `normalized image coordinates are supported`() {
        val normalized = Calibration(
            nutString6 = Point2(0.2f, 0.3f),
            nutString1 = Point2(0.25f, 0.7f),
            fret5String6 = Point2(0.8f, 0.25f),
            fret5String1 = Point2(0.85f, 0.75f),
        )
        val mapper = FretboardMapper.create(normalized)
        assertNotNull(mapper)
        assertMaps(mapper!!, normalized.fret5String1, 1f, 1f)
    }

    @Test
    fun `identical points return null`() {
        val p = Point2(200f, 200f)
        assertNull(FretboardMapper.create(Calibration(p, p, p, p)))
    }

    @Test
    fun `collinear points return null`() {
        val line = Calibration(Point2(100f, 100f), Point2(200f, 100f), Point2(300f, 100f), Point2(400f, 100f))
        assertNull(FretboardMapper.create(line))
    }

    @Test
    fun `three collinear points return null`() {
        val bent = Calibration(
            nutString6 = Point2(100f, 100f),
            nutString1 = Point2(100f, 350f),
            fret5String6 = Point2(100f, 500f),
            fret5String1 = Point2(500f, 350f),
        )
        assertNull(FretboardMapper.create(bent))
    }
}

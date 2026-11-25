package com.chordin.app.vision

import org.junit.Assert.assertEquals
import org.junit.Test

class LandmarkProjectorTest {

    @Test
    fun `projects normalized landmark into overlay box`() {
        assertEquals(Point2(75f, 200f), LandmarkProjector.project(0.25f, 0.5f, 300f, 400f, mirror = false))
    }

    @Test
    fun `mirror flips x to match mirrored front preview`() {
        assertEquals(Point2(225f, 200f), LandmarkProjector.project(0.25f, 0.5f, 300f, 400f, mirror = true))
    }

    @Test
    fun `box corners map to box corners`() {
        assertEquals(Point2(0f, 0f), LandmarkProjector.project(0f, 0f, 300f, 400f, mirror = false))
        assertEquals(Point2(300f, 400f), LandmarkProjector.project(1f, 1f, 300f, 400f, mirror = false))
        assertEquals(Point2(0f, 400f), LandmarkProjector.project(1f, 1f, 300f, 400f, mirror = true))
    }
}

package com.chordin.app.vision

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackerConfigTest {

    @Test
    fun `tracker constants match global constraints`() {
        assertEquals(0.2f, TrackerConfig.CELL_MARGIN, 0f)
        assertEquals(10, TrackerConfig.HOLD_FRAMES)
        assertEquals(0.4f, TrackerConfig.EMA_ALPHA, 0f)
        assertEquals(0.5f, TrackerConfig.MIN_HAND_CONFIDENCE, 0f)
    }
}

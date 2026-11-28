package com.chordin.app.ui.learn

import androidx.compose.ui.graphics.Color
import com.chordin.app.domain.FingerId
import com.chordin.app.vision.FingerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackerColorsTest {

    @Test
    fun `finger colors follow ruling 2026-11-27 instead of prd f4`() {
        assertEquals(
            listOf(Color(0xFF6A47F0), Color(0xFF4CB8FF), Color(0xFFFFD84D), Color(0xFFFF6FB5)),
            FingerId.entries.map(TrackerColors::finger),
        )
    }

    @Test
    fun `status badge colors are mint for correct and red for wrong`() {
        assertEquals(Color(0xFF3DDC97), TrackerColors.badge(FingerStatus.CORRECT))
        assertEquals(Color(0xFFEF4444), TrackerColors.badge(FingerStatus.WRONG))
    }

    @Test
    fun `no finger color doubles as a status color`() {
        val statusColors = setOf(TrackerColors.badge(FingerStatus.CORRECT), TrackerColors.badge(FingerStatus.WRONG))
        assertTrue(FingerId.entries.none { TrackerColors.finger(it) in statusColors })
    }
}

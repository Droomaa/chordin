package com.chordin.app.ui.learn

import com.chordin.app.domain.FingerId
import com.chordin.app.vision.FingerStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class TrackerLabelsTest {

    @Test
    fun `finger names follow finger ids`() {
        assertEquals(
            listOf("Telunjuk", "Tengah", "Manis", "Kelingking"),
            FingerId.entries.map(TrackerLabels::fingerName),
        )
    }

    @Test
    fun `each status has distinct text and symbol so color is not the only cue`() {
        val texts = FingerStatus.entries.map(TrackerLabels::statusText)
        val symbols = FingerStatus.entries.map(TrackerLabels::statusSymbol)

        // DESIGN.md FingerStatusRow: Missing memakai teks "belum terdeteksi".
        assertEquals(listOf("Benar", "Salah posisi", "Belum terdeteksi"), texts)
        assertEquals(FingerStatus.entries.size, symbols.toSet().size)
    }

    @Test
    fun `global ui copy matches plan`() {
        assertEquals("Perfect!", TrackerLabels.PERFECT)
        assertEquals("Tangan tidak terlihat. Pastikan tangan dan cahaya cukup.", TrackerLabels.HAND_NOT_VISIBLE)
    }
}

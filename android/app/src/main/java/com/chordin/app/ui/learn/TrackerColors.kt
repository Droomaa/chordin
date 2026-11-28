package com.chordin.app.ui.learn

import androidx.compose.ui.graphics.Color
import com.chordin.app.domain.FingerId
import com.chordin.app.ui.theme.ChordInColors
import com.chordin.app.vision.FingerStatus

/**
 * Warna overlay tracker. Warna jari mengikuti Ruling 2026-11-27 (docs/PROGRESS.md), bukan PRD F4,
 * agar tidak tertukar dengan warna status (mint benar, merah salah).
 */
object TrackerColors {

    fun finger(finger: FingerId): Color = when (finger) {
        FingerId.INDEX -> ChordInColors.Violet
        FingerId.MIDDLE -> ChordInColors.Sky
        FingerId.RING -> ChordInColors.Lemon
        FingerId.PINKY -> ChordInColors.Pink
    }

    /** Warna badge status; MISSING tidak punya badge (digambar sebagai lingkaran putus-putus). */
    fun badge(status: FingerStatus): Color = when (status) {
        FingerStatus.CORRECT -> ChordInColors.Mint
        FingerStatus.WRONG -> ChordInColors.Red
        FingerStatus.MISSING -> ChordInColors.Muted
    }
}

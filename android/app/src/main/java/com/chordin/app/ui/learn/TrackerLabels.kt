package com.chordin.app.ui.learn

import com.chordin.app.domain.FingerId
import com.chordin.app.vision.FingerStatus

/** Teks UI tracker. Status selalu punya simbol dan teks, sehingga warna bukan satu-satunya penanda. */
object TrackerLabels {
    const val PERFECT = "Perfect!"
    const val HAND_NOT_VISIBLE = "Tangan tidak terlihat. Pastikan tangan dan cahaya cukup."

    fun fingerName(finger: FingerId): String = when (finger) {
        FingerId.INDEX -> "Telunjuk"
        FingerId.MIDDLE -> "Tengah"
        FingerId.RING -> "Manis"
        FingerId.PINKY -> "Kelingking"
    }

    fun statusText(status: FingerStatus): String = when (status) {
        FingerStatus.CORRECT -> "Benar"
        FingerStatus.WRONG -> "Salah posisi"
        FingerStatus.MISSING -> "Belum terdeteksi"
    }

    fun statusSymbol(status: FingerStatus): String = when (status) {
        FingerStatus.CORRECT -> "✓"
        FingerStatus.WRONG -> "✗"
        FingerStatus.MISSING -> "?"
    }
}

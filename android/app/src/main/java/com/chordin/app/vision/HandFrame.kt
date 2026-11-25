package com.chordin.app.vision

import com.chordin.app.domain.FingerId

/** Satu deteksi tangan: 21 landmark MediaPipe di koordinat overlay. Tidak memuat data frame kamera. */
data class HandFrame(val landmarks: List<Point2>) {

    init {
        require(landmarks.size == LANDMARK_COUNT) { "HandFrame needs $LANDMARK_COUNT landmarks, got ${landmarks.size}" }
    }

    fun tip(f: FingerId): Point2 = landmarks[f.landmark]

    companion object {
        const val LANDMARK_COUNT: Int = 21
    }
}

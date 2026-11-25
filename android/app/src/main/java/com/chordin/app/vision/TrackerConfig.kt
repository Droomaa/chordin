package com.chordin.app.vision

/** Satu-satunya tempat konstanta tracker didefinisikan. */
object TrackerConfig {
    /** Pelebaran sel target di tiap sisi, sebagai fraksi ukuran sel. */
    const val CELL_MARGIN: Float = 0.2f

    /** Jumlah frame berturut-turut semua jari CORRECT sebelum "Perfect!". */
    const val HOLD_FRAMES: Int = 10

    /** Faktor EMA untuk penghalusan posisi ujung jari. */
    const val EMA_ALPHA: Float = 0.4f

    /** Ambang `minHandDetectionConfidence` MediaPipe HandLandmarker. */
    const val MIN_HAND_CONFIDENCE: Float = 0.5f
}

package com.chordin.app.vision

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class PointDto(val x: Float, val y: Float)

@Serializable
data class CalibrationDto(
    val nutString6: PointDto,
    val nutString1: PointDto,
    val fret5String6: PointDto,
    val fret5String1: PointDto,
)

/**
 * Rekaman landmark untuk validasi akurasi (Task 8). Hanya koordinat landmark dan kalibrasi di piksel
 * overlay; tidak ada data frame kamera. Frame null = tangan tidak terdeteksi.
 */
@Serializable
data class RecordingFile(
    val chordSlug: String,
    val label: String,
    val calibration: CalibrationDto,
    val frames: List<List<PointDto>?>,
) {
    init {
        require(label in LABELS) { "label must be one of $LABELS, was '$label'" }
    }

    fun encode(): String = json.encodeToString(serializer(), this)

    companion object {
        const val LABEL_CORRECT = "correct"
        const val LABEL_WRONG = "wrong"
        private val LABELS = setOf(LABEL_CORRECT, LABEL_WRONG)

        private val json = Json { ignoreUnknownKeys = true }

        fun decode(text: String): RecordingFile = json.decodeFromString(serializer(), text)

        fun of(chordSlug: String, label: String, calibration: Calibration, frames: List<HandFrame?>): RecordingFile =
            RecordingFile(
                chordSlug = chordSlug,
                label = label,
                calibration = CalibrationDto(
                    nutString6 = calibration.nutString6.toDto(),
                    nutString1 = calibration.nutString1.toDto(),
                    fret5String6 = calibration.fret5String6.toDto(),
                    fret5String1 = calibration.fret5String1.toDto(),
                ),
                frames = frames.map { frame -> frame?.landmarks?.map { it.toDto() } },
            )
    }
}

fun RecordingFile.toCalibration(): Calibration = Calibration(
    nutString6 = calibration.nutString6.toPoint(),
    nutString1 = calibration.nutString1.toPoint(),
    fret5String6 = calibration.fret5String6.toPoint(),
    fret5String1 = calibration.fret5String1.toPoint(),
)

/** Melempar [IllegalArgumentException] bila ada frame tanpa tepat 21 landmark. */
fun RecordingFile.toFrames(): List<HandFrame?> =
    frames.map { points -> points?.let { list -> HandFrame(list.map { it.toPoint() }) } }

private fun Point2.toDto() = PointDto(x, y)

private fun PointDto.toPoint() = Point2(x, y)

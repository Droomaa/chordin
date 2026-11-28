package com.chordin.app.vision

import java.io.File

/**
 * Perekam landmark khusus build debug untuk validasi akurasi. Hanya menyimpan koordinat landmark
 * dan kalibrasi (lihat [RecordingFile]); frame kamera tidak pernah disentuh. [add] boleh dipanggil
 * dari thread hasil MediaPipe, [start]/[stop] dari main thread.
 */
class LandmarkRecorder(
    private val dir: File,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private var session: Session? = null

    val isRecording: Boolean
        @Synchronized get() = session != null

    @Synchronized
    fun start(chordSlug: String, label: String, calibration: Calibration) {
        check(session == null) { "Recording already in progress" }
        // Validasi label sekarang, bukan saat stop, agar rekaman tidak terbuang di akhir.
        RecordingFile.of(chordSlug, label, calibration, emptyList())
        session = Session(chordSlug, label, calibration, startedAt = clock())
    }

    @Synchronized
    fun add(frame: HandFrame?) {
        session?.frames?.add(frame)
    }

    /** Menulis rekaman ke `<slug>-<label>-<startedAt>.json` di [dir] dan mengakhiri sesi. */
    @Synchronized
    fun stop(): File {
        val s = checkNotNull(session) { "No recording in progress" }
        session = null
        dir.mkdirs()
        val file = File(dir, "${s.chordSlug}-${s.label}-${s.startedAt}.json")
        file.writeText(RecordingFile.of(s.chordSlug, s.label, s.calibration, s.frames).encode())
        return file
    }

    private class Session(
        val chordSlug: String,
        val label: String,
        val calibration: Calibration,
        val startedAt: Long,
        val frames: MutableList<HandFrame?> = mutableListOf(),
    )
}

package com.chordin.app.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult

/**
 * Membungkus MediaPipe HandLandmarker (LIVE_STREAM, satu tangan). [analyze] dipanggil dari executor
 * analisis CameraX; [onFrame] dipanggil dari thread hasil MediaPipe dengan landmark di piksel overlay,
 * atau null bila tidak ada tangan. Frame kamera tidak disimpan maupun dicatat.
 */
class HandTracker(
    context: Context,
    private val onFrame: (HandFrame?) -> Unit,
) {
    @Volatile private var mirror: Boolean = false
    @Volatile private var boxWidth: Float = 0f
    @Volatile private var boxHeight: Float = 0f
    @Volatile private var closed: Boolean = false
    private var lastTimestampMs: Long = -1L

    private val appContext: Context = context.applicationContext

    // Delegate GPU bisa gagal saat inferensi tanpa memanggil errorListener (mis. GL_INVALID_ENUM di
    // emulator); hasil berhenti datang. Detektor ini memicu fallback ke CPU dalam kasus itu.
    private val gpuStall = ResultStallDetector(GPU_STALL_FRAMES)
    private var delegate: Delegate = Delegate.GPU
    private var landmarker: HandLandmarker = createInitialLandmarker()

    /** Selalu menutup [image]. Rotasi diterapkan ke bitmap agar landmark berada di ruang gambar tegak. */
    fun analyze(image: ImageProxy, mirror: Boolean, boxWidth: Float, boxHeight: Float) {
        image.use { proxy ->
            if (closed) return
            this.mirror = mirror
            this.boxWidth = boxWidth
            this.boxHeight = boxHeight

            val upright = proxy.toUprightBitmap()
            // detectAsync menolak timestamp yang tidak naik tegas.
            val now = SystemClock.uptimeMillis()
            val timestamp = if (now > lastTimestampMs) now else lastTimestampMs + 1
            lastTimestampMs = timestamp
            landmarker.detectAsync(BitmapImageBuilder(upright).build(), timestamp)

            if (delegate == Delegate.GPU && gpuStall.onSubmitted()) fallBackToCpu()
        }
    }

    /** Panggil dari thread yang sama dengan [analyze] agar tidak menutup di tengah deteksi. */
    fun close() {
        if (closed) return
        closed = true
        landmarker.closeQuietly()
    }

    /** Graph yang sudah gagal melempar ulang error-nya saat ditutup; itu tidak boleh mematikan aplikasi. */
    private fun HandLandmarker.closeQuietly() {
        try {
            close()
        } catch (e: RuntimeException) {
            Log.w(TAG, "Ignoring error while closing HandLandmarker: ${e.message}")
        }
    }

    private fun onResult(result: HandLandmarkerResult, @Suppress("UNUSED_PARAMETER") input: MPImage) {
        gpuStall.onResult()
        if (closed) return
        val hand = result.landmarks().firstOrNull()
        if (hand == null) {
            onFrame(null)
            return
        }
        if (hand.size != HandFrame.LANDMARK_COUNT) {
            Log.w(TAG, "Unexpected landmark count ${hand.size}; treating as no hand")
            onFrame(null)
            return
        }
        val w = boxWidth
        val h = boxHeight
        val m = mirror
        onFrame(HandFrame(hand.map { LandmarkProjector.project(it.x(), it.y(), w, h, m) }))
    }

    private fun createInitialLandmarker(): HandLandmarker =
        try {
            HandLandmarker.createFromOptions(appContext, options(Delegate.GPU))
        } catch (e: Exception) {
            Log.w(TAG, "GPU delegate unavailable, falling back to CPU: ${e.message}")
            delegate = Delegate.CPU
            HandLandmarker.createFromOptions(appContext, options(Delegate.CPU))
        }

    /** Dipanggil di thread analisis, sehingga tidak berbarengan dengan detectAsync. */
    private fun fallBackToCpu() {
        Log.w(TAG, "No results after $GPU_STALL_FRAMES GPU frames, falling back to CPU")
        landmarker.closeQuietly()
        delegate = Delegate.CPU
        landmarker = HandLandmarker.createFromOptions(appContext, options(Delegate.CPU))
        gpuStall.reset()
    }

    private fun options(delegate: Delegate): HandLandmarker.HandLandmarkerOptions =
        HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(
                BaseOptions.builder()
                    .setModelAssetPath(MODEL_ASSET)
                    .setDelegate(delegate)
                    .build(),
            )
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumHands(1)
            .setMinHandDetectionConfidence(TrackerConfig.MIN_HAND_CONFIDENCE)
            .setResultListener(::onResult)
            .setErrorListener { e ->
                Log.e(TAG, "HandLandmarker error: ${e.message}")
                if (!closed) onFrame(null)
            }
            .build()

    private fun ImageProxy.toUprightBitmap(): Bitmap {
        val bitmap = toBitmap()
        val rotation = imageInfo.rotationDegrees
        if (rotation == 0) return bitmap
        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, false)
    }

    private companion object {
        const val TAG = "HandTracker"
        const val MODEL_ASSET = "hand_landmarker.task"

        /** Sekitar 1-2 detik frame tanpa hasil; cukup longgar untuk pemanasan GPU. */
        const val GPU_STALL_FRAMES = 30
    }
}

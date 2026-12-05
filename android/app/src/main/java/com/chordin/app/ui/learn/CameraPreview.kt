package com.chordin.app.ui.learn

import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.chordin.app.vision.HandFrame
import com.chordin.app.vision.HandTracker
import java.util.concurrent.Executors

private const val TAG = "CameraPreview"

/** Rasio box portrait (lebar : tinggi) yang sama dengan frame analisis 480x640 setelah diputar tegak. */
private const val BOX_ASPECT = 3f / 4f

private val ANALYSIS_TARGET = Size(640, 480)

/**
 * Preview CameraX dan analisis HandLandmarker dalam satu box 3:4 tanpa crop, sehingga koordinat
 * landmark ternormalisasi sama dengan koordinat overlay di box ini. [onFrame] dipanggil dari thread
 * hasil MediaPipe, bukan main thread. [onTrackerError] dipanggil dari thread analisis bila HandLandmarker
 * tidak bisa dibuat (model tidak ada atau native lib tidak cocok).
 */
@Composable
fun CameraPreview(
    front: Boolean,
    onFrame: (HandFrame?) -> Unit,
    modifier: Modifier = Modifier,
    onTrackerError: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnFrame by rememberUpdatedState(onFrame)
    val currentOnTrackerError by rememberUpdatedState(onTrackerError)
    val boxSize = remember { BoxSize() }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FIT_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(BOX_ASPECT)
            .onSizeChanged { boxSize.width = it.width.toFloat(); boxSize.height = it.height.toFloat() },
    ) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
    }

    DisposableEffect(lifecycleOwner, front) {
        // Satu thread: pembuatan tracker (memuat model), analyze, dan close berjalan berurutan di sini.
        val executor = Executors.newSingleThreadExecutor()
        var tracker: HandTracker? = null
        executor.execute {
            // LinkageError ikut ditangkap: native lib MediaPipe yang tidak ada (ABI tidak cocok) melempar
            // UnsatisfiedLinkError, yang tanpa ini mematikan seluruh aplikasi.
            tracker = try {
                HandTracker(context) { currentOnFrame(it) }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create HandTracker: ${e.message}")
                currentOnTrackerError()
                null
            } catch (e: LinkageError) {
                Log.e(TAG, "MediaPipe native library unavailable: ${e.message}")
                currentOnTrackerError()
                null
            }
        }
        val selector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .setResolutionStrategy(
                ResolutionStrategy(ANALYSIS_TARGET, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
            )
            .build()
        val preview = Preview.Builder()
            .setResolutionSelector(selector)
            .build()
            .also { it.setSurfaceProvider(previewView.surfaceProvider) }
        val analysis = ImageAnalysis.Builder()
            .setResolutionSelector(selector)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also {
                it.setAnalyzer(executor) { image ->
                    val t = tracker
                    val w = boxSize.width
                    val h = boxSize.height
                    if (t == null || w <= 0f || h <= 0f) image.close() else t.analyze(image, mirror = front, boxWidth = w, boxHeight = h)
                }
            }

        val providerFuture = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var disposed = false
        providerFuture.addListener({
            if (disposed) return@addListener
            try {
                val p = providerFuture.get()
                val camera = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                p.bindToLifecycle(lifecycleOwner, camera, preview, analysis)
                provider = p
            } catch (e: Exception) {
                Log.e(TAG, "Failed to bind camera use cases: ${e.message}")
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            disposed = true
            provider?.unbind(preview, analysis)
            analysis.clearAnalyzer()
            // Tutup tracker di thread analisis agar tidak berbarengan dengan analyze yang sedang berjalan.
            executor.execute { tracker?.close() }
            executor.shutdown()
        }
    }
}

private class BoxSize {
    @Volatile var width: Float = 0f
    @Volatile var height: Float = 0f
}

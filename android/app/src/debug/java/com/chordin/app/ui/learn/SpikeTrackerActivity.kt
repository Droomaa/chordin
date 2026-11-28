package com.chordin.app.ui.learn

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chordin.app.ui.theme.ChordInTheme
import dagger.hilt.android.AndroidEntryPoint

/** Entry point layar spike tracker; hanya ada di build debug (ikon launcher "ChordIn Spike"). */
@AndroidEntryPoint
class SpikeTrackerActivity : ComponentActivity() {

    private val viewModel: SpikeTrackerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val vm = viewModel
        val actions = SpikeTrackerActions(
            onBoxSize = vm::onBoxSize,
            onCalibrationChange = vm::onCalibrationChange,
            onSelectChord = vm::selectChord,
            onStart = vm::start,
            onStop = vm::stop,
            onFrame = vm::onFrame,
            onStartRecording = vm::startRecording,
            onStopRecording = vm::stopRecording,
            onDismissError = vm::dismissError,
            onRequestPermission = {},
        )
        setContent {
            ChordInTheme(dynamicColor = false) {
                val state by vm.state.collectAsStateWithLifecycle()
                var permission by remember { mutableStateOf(currentPermission()) }
                val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                    permission = if (granted) CameraPermission.GRANTED else CameraPermission.DENIED
                }
                LaunchedEffect(Unit) {
                    if (permission == CameraPermission.REQUESTING) launcher.launch(Manifest.permission.CAMERA)
                }
                SpikeTrackerScreen(
                    state = state,
                    permission = permission,
                    actions = actions.copy(onRequestPermission = { launcher.launch(Manifest.permission.CAMERA) }),
                    modifier = Modifier.fillMaxSize().safeDrawingPadding(),
                )
            }
        }
    }

    private fun currentPermission(): CameraPermission =
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            CameraPermission.GRANTED
        } else {
            CameraPermission.REQUESTING
        }
}

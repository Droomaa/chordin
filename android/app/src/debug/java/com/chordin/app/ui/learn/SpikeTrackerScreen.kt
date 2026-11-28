package com.chordin.app.ui.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chordin.app.ui.theme.ChordInColors
import com.chordin.app.vision.Calibration
import com.chordin.app.vision.FingerStatus
import com.chordin.app.vision.HandFrame
import com.chordin.app.vision.RecordingFile

enum class CameraPermission { REQUESTING, DENIED, GRANTED }

/** Callback layar spike; semuanya diteruskan ke [SpikeTrackerViewModel]. */
data class SpikeTrackerActions(
    val onBoxSize: (Float, Float) -> Unit,
    val onCalibrationChange: (Calibration) -> Unit,
    val onSelectChord: (String) -> Unit,
    val onStart: () -> Unit,
    val onStop: () -> Unit,
    val onFrame: (HandFrame?) -> Unit,
    val onStartRecording: (String) -> Unit,
    val onStopRecording: () -> Unit,
    val onDismissError: () -> Unit,
    val onRequestPermission: () -> Unit,
)

/** Layar spike M1 (debug saja). Stateless: state dari ViewModel, event naik lewat [actions]. */
@Composable
fun SpikeTrackerScreen(
    state: SpikeTrackerUiState,
    permission: CameraPermission,
    actions: SpikeTrackerActions,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(ChordInColors.CameraBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text("Spike tracker (debug)", color = ChordInColors.Surface, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            text = "Analisis: " + (state.analysisFps?.let { String.format(java.util.Locale.ROOT, "%.1f FPS", it) } ?: "-"),
            color = ChordInColors.Surface,
            fontSize = 14.sp,
        )

        state.error?.let { message ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ChordInColors.RedContainer, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp),
            ) {
                Text(message, color = ChordInColors.Red, modifier = Modifier.weight(1f))
                TextButton(onClick = actions.onDismissError) { Text("Tutup") }
            }
        }

        ChordPicker(state, actions.onSelectChord)

        when (permission) {
            CameraPermission.REQUESTING -> Text("Meminta izin kamera…", color = ChordInColors.Surface)
            CameraPermission.DENIED -> {
                Text(
                    "Izin kamera ditolak. Layar ini butuh kamera depan untuk membaca posisi jari.",
                    color = ChordInColors.Surface,
                )
                Button(onClick = actions.onRequestPermission) { Text("Izinkan kamera") }
            }
            CameraPermission.GRANTED -> CameraArea(state, actions)
        }

        Controls(state, actions)
    }
}

@Composable
private fun ChordPicker(state: SpikeTrackerUiState, onSelect: (String) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
    ) {
        state.chords.forEach { chord ->
            FilterChip(
                selected = chord.slug == state.selected.slug,
                onClick = { onSelect(chord.slug) },
                enabled = !state.running,
                label = { Text(chord.name) },
            )
        }
    }
}

@Composable
private fun CameraArea(state: SpikeTrackerUiState, actions: SpikeTrackerActions) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(3f / 4f)
            .onSizeChanged { actions.onBoxSize(it.width.toFloat(), it.height.toFloat()) },
    ) {
        CameraPreview(front = true, onFrame = actions.onFrame, modifier = Modifier.fillMaxSize())
        HandOverlay(
            frame = state.frame,
            target = state.selected,
            evaluation = state.output?.evaluation,
            modifier = Modifier.fillMaxSize(),
        )
        state.calibration?.let { calibration ->
            CalibrationOverlay(
                calibration = calibration,
                onChange = actions.onCalibrationChange,
                editable = !state.running,
                modifier = Modifier.fillMaxSize(),
            )
        }
        val output = state.output
        if (output?.perfect == true) {
            PerfectBadge(Modifier.align(Alignment.Center))
        } else if (state.running && output != null && !output.handVisible) {
            Text(
                TrackerLabels.HAND_NOT_VISIBLE,
                color = ChordInColors.Surface,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
                    .background(ChordInColors.Scrim, RoundedCornerShape(14.dp))
                    .padding(12.dp),
            )
        }
    }

    if (state.running) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            state.selected.fingers.forEach { ft ->
                val status = state.output?.evaluation?.perFinger?.get(ft.finger) ?: FingerStatus.MISSING
                FingerStatusRow(ft.finger, status)
            }
        }
    }
}

@Composable
private fun Controls(state: SpikeTrackerUiState, actions: SpikeTrackerActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.running) {
            OutlinedButton(onClick = actions.onStop) { Text("Berhenti", color = ChordInColors.Surface) }
        } else {
            Button(onClick = actions.onStart, enabled = state.canStart) { Text("Mulai") }
        }
    }
    if (!state.running && !state.calibrationValid && state.calibration != null) {
        Text("Kalibrasi tidak valid: titik berimpit atau segaris.", color = ChordInColors.Red)
    }
    if (state.running) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val label = state.recordingLabel
            if (label == null) {
                OutlinedButton(onClick = { actions.onStartRecording(RecordingFile.LABEL_CORRECT) }) {
                    Text("Rekam benar", color = ChordInColors.Surface)
                }
                OutlinedButton(onClick = { actions.onStartRecording(RecordingFile.LABEL_WRONG) }) {
                    Text("Rekam salah", color = ChordInColors.Surface)
                }
            } else {
                Button(onClick = actions.onStopRecording) { Text("Stop rekam ($label)") }
            }
        }
    }
    state.lastRecording?.let { Text("Rekaman tersimpan: $it", color = ChordInColors.Mint) }
}

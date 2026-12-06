package com.chordin.app.ui.learn

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chordin.app.data.remote.AppError
import com.chordin.app.ui.common.ErrorView
import com.chordin.app.ui.common.appErrorText
import com.chordin.app.ui.components.AppButton
import com.chordin.app.ui.components.AppIcons
import com.chordin.app.ui.components.ButtonKind
import com.chordin.app.ui.components.EmptyCard
import com.chordin.app.ui.components.SquareButton
import com.chordin.app.ui.components.SquareTile
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle
import com.chordin.app.vision.Calibration
import com.chordin.app.vision.FingerStatus
import com.chordin.app.vision.HandFrame

/** Event layar Belajar; semuanya diteruskan ke [LearnViewModel] atau navigasi. */
data class LearnActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onSubscribe: () -> Unit,
    val onRequestPermission: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onBoxSize: (Float, Float) -> Unit,
    val onCalibrationChange: (Calibration) -> Unit,
    val onStart: () -> Unit,
    val onFrame: (HandFrame?) -> Unit,
    val onSkip: () -> Unit,
    val onRepeat: () -> Unit,
    val onRecalibrate: () -> Unit,
    val onSwitchCamera: () -> Unit,
    val onTrackerError: () -> Unit,
)

/** Rute `learn/song/{id}` dan `learn/chord/{slug}`: izin kamera dibaca ulang tiap layar kembali aktif. */
@Composable
fun LearnRoute(onBack: () -> Unit, onSubscribe: () -> Unit, viewModel: LearnViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var requestedBefore by rememberSaveable { mutableStateOf(false) }

    val evaluate = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val rationale = activity?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA) } ?: false
        viewModel.onPermission(CameraPermissionState.from(granted, requestedBefore, rationale))
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        requestedBefore = true
        evaluate()
    }
    LifecycleResumeEffect(Unit) {
        evaluate()
        onPauseOrDispose { }
    }
    KeepScreenOn()
    // PRD: 403 PREMIUM_REQUIRED membuka Subscribe. Flag di ViewModel menjaga agar hanya sekali,
    // sehingga kembali dari Subscribe menampilkan kartu premium, bukan membuka Subscribe lagi.
    LaunchedEffect(state.openSubscribe) {
        if (state.openSubscribe) {
            viewModel.onSubscribeOpened()
            onSubscribe()
        }
    }

    LearnScreen(
        state = state,
        actions = LearnActions(
            onBack = onBack,
            onRetry = viewModel::retry,
            onSubscribe = onSubscribe,
            onRequestPermission = { launcher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            },
            onBoxSize = viewModel::onBoxSize,
            onCalibrationChange = viewModel::onCalibrationChanged,
            onStart = viewModel::start,
            onFrame = viewModel::onFrame,
            onSkip = viewModel::skip,
            onRepeat = viewModel::repeat,
            onRecalibrate = viewModel::recalibrate,
            onSwitchCamera = viewModel::switchCamera,
            onTrackerError = viewModel::onTrackerUnavailable,
        ),
    )
}

/** Layar kamera Belajar Chord (tanpa navbar, DESIGN.md #6). Stateless. */
@Composable
fun LearnScreen(state: LearnUiState, actions: LearnActions) {
    val cameraPhase = state.phase == LearnPhase.Calibrating || state.phase == LearnPhase.Running
    Column(
        Modifier.fillMaxSize()
            .background(AppColors.Night)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        CameraTopBar(
            title = when {
                state.title.isEmpty() -> "Belajar"
                state.isSingleChord -> "Chord ${state.title}"
                else -> state.title
            },
            icon = if (state.isSingleChord) AppIcons.Grid else AppIcons.Note,
            onClose = actions.onBack,
            onSwitchCamera = if (cameraPhase && !state.trackerUnavailable) actions.onSwitchCamera else null,
        )
        when (state.phase) {
            LearnPhase.LoadingContent -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppColors.Yellow)
            }
            LearnPhase.ContentError -> Message {
                val error = state.error
                if (error == AppError.PremiumRequired) {
                    PremiumCard(actions.onSubscribe, actions.onBack)
                } else {
                    ErrorView(
                        error = error ?: AppError.Server,
                        onRetry = actions.onRetry,
                        title = "Gagal memuat latihan",
                        message = learnErrorText(error),
                    )
                    Spacer(Modifier.height(12.dp))
                    AppButton("Kembali", actions.onBack, kind = ButtonKind.Secondary)
                }
            }
            LearnPhase.EmptyPlayable -> Message {
                EmptyCard(EMPTY_PLAYABLE, icon = AppIcons.Camera)
                Spacer(Modifier.height(16.dp))
                AppButton("Kembali", actions.onBack, kind = ButtonKind.Secondary)
            }
            LearnPhase.NeedPermission -> Message {
                PermissionPrompt(state.permission, actions.onRequestPermission, actions.onOpenSettings, actions.onBack)
            }
            LearnPhase.Calibrating, LearnPhase.Running ->
                if (state.trackerUnavailable) Message { TrackerUnavailableCard(actions.onBack) }
                else Practice(state, actions)
            LearnPhase.Finished -> Message { FinishedCard(state.title, onAgain = actions.onRetry, onBack = actions.onBack) }
        }
    }
}

const val EMPTY_PLAYABLE = "Lagu ini belum bisa dilatih dengan kamera."

fun learnErrorText(error: AppError?): String = when (error) {
    AppError.NotFound -> "Lagu atau chord ini tidak ditemukan."
    else -> appErrorText(error ?: AppError.Server)
}

@Composable
private fun Message(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        content = content,
    )
}

@Composable
private fun ColumnScope.Practice(state: LearnUiState, actions: LearnActions) {
    val running = state.phase == LearnPhase.Running
    TargetRow(state)
    Spacer(Modifier.height(12.dp))
    Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
        val shape = RoundedCornerShape(24.dp)
        Box(
            Modifier.aspectRatio(3f / 4f, matchHeightConstraintsFirst = true)
                .clip(shape)
                .border(if (state.perfect) 6.dp else 2.dp, if (state.perfect) AppColors.Green else AppColors.Ink, shape)
                .onSizeChanged { actions.onBoxSize(it.width.toFloat(), it.height.toFloat()) },
        ) {
            CameraPreview(
                front = state.frontCamera,
                onFrame = actions.onFrame,
                onTrackerError = actions.onTrackerError,
                modifier = Modifier.fillMaxSize(),
            )
            state.calibration?.let {
                CalibrationOverlay(it, actions.onCalibrationChange, editable = !running, modifier = Modifier.fillMaxSize())
            }
            HandOverlay(
                frame = state.frame,
                target = if (running) state.current else null,
                evaluation = state.output?.evaluation,
                modifier = Modifier.fillMaxSize(),
            )
            if (running && state.output?.handVisible == false) {
                Text(
                    TrackerLabels.HAND_NOT_VISIBLE,
                    style = textStyle(13, FontWeight.Bold, lineHeight = 18),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .padding(14.dp)
                        .sticker(RoundedCornerShape(18.dp), AppColors.Surface, shadow = 3.dp, shadowColor = AppColors.Purple)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 14.dp)) {
        if (running) RunningControls(state, actions) else CalibrationControls(state, actions)
    }
}

@Composable
private fun ColumnScope.TargetRow(state: LearnUiState) {
    Box(Modifier.align(Alignment.CenterHorizontally).height(112.dp), contentAlignment = Alignment.Center) {
        if (state.perfect) {
            PerfectBadge(Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val name = state.current?.name.orEmpty()
                Box(
                    Modifier.size(112.dp).sticker(RoundedCornerShape(30.dp), AppColors.Yellow, shadow = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        name,
                        style = textStyle(if (name.length >= 4) 34 else 52, FontWeight.ExtraBold, AppColors.OnAccent, 60),
                        maxLines = 1,
                    )
                }
                if (!state.isSingleChord && state.total > 0) {
                    Spacer(Modifier.width(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CameraChip("Chord ${state.index + 1}/${state.total}")
                        state.next?.let { CameraChip("Berikutnya ${it.name}") }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraChip(text: String) {
    Text(
        text,
        style = textStyle(13, FontWeight.Bold, AppColors.White),
        modifier = Modifier.clip(RoundedCornerShape(14.dp))
            .background(AppColors.White.copy(alpha = 0.18f))
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

@Composable
private fun CalibrationControls(state: LearnUiState, actions: LearnActions) {
    val invalid = state.calibration != null && !state.canStart
    Text(
        if (invalid) "Titik kalibrasi berimpit atau segaris. Geser lagi sampai garis fret terlihat rapi."
        else "Geser 4 titik ke nut dan fret 5 di senar 6 dan senar 1, lalu tekan Mulai.",
        style = textStyle(14, FontWeight.Medium, if (invalid) AppColors.Red else AppColors.White, 20),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(12.dp))
    AppButton("Mulai", actions.onStart, enabled = state.canStart, icon = AppIcons.Play)
}

@Composable
private fun RunningControls(state: LearnUiState, actions: LearnActions) {
    val fingers = state.current?.fingers.orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        fingers.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { ft ->
                    val status = state.output?.evaluation?.perFinger?.get(ft.finger) ?: FingerStatus.MISSING
                    FingerStatusRow(ft.finger, status, Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AppButton("Kalibrasi", actions.onRecalibrate, Modifier.weight(1f), kind = ButtonKind.Secondary, textSize = 16)
        if (state.isSingleChord) {
            AppButton("Ulangi", actions.onRepeat, Modifier.weight(1f), icon = AppIcons.Replay, textSize = 16)
        } else {
            AppButton("Lewati", actions.onSkip, Modifier.weight(1f), icon = AppIcons.SkipNext, textSize = 16)
        }
    }
}

@Composable
private fun CameraTopBar(title: String, icon: ImageVector, onClose: () -> Unit, onSwitchCamera: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SquareButton(AppIcons.Close, "Tutup", onClose)
        Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            Row(
                Modifier.sticker(CircleShape, AppColors.White).padding(horizontal = 15.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, Modifier.size(16.dp), tint = AppColors.OnAccent)
                Spacer(Modifier.width(6.dp))
                Text(title, style = textStyle(13, FontWeight.Bold, AppColors.OnAccent), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (onSwitchCamera != null) SquareButton(AppIcons.CameraSwitch, "Ganti kamera depan/belakang", onSwitchCamera)
        else Spacer(Modifier.size(44.dp))
    }
}

@Composable
private fun StatusCard(
    tile: ImageVector,
    tileColor: androidx.compose.ui.graphics.Color,
    title: String,
    message: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().sticker(RoundedCornerShape(28.dp), AppColors.Surface, shadow = 4.dp).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SquareTile(size = 72.dp, color = tileColor) { Icon(tile, null, Modifier.size(34.dp), tint = AppColors.OnAccent) }
        Spacer(Modifier.height(18.dp))
        Text(title, style = textStyle(24, FontWeight.ExtraBold, lineHeight = 30), textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(message, style = textStyle(15, color = AppColors.Muted, lineHeight = 22), textAlign = TextAlign.Center)
        Spacer(Modifier.height(22.dp))
        content()
    }
}

@Composable
private fun FinishedCard(title: String, onAgain: () -> Unit, onBack: () -> Unit) {
    StatusCard(AppIcons.Check, AppColors.Mint, "Lagu selesai!", "Kamu sudah sampai di chord terakhir $title. Mantap!") {
        AppButton("Latihan lagi", onAgain, icon = AppIcons.Replay)
        Spacer(Modifier.height(10.dp))
        AppButton("Selesai", onBack, kind = ButtonKind.Secondary)
    }
}

@Composable
private fun PremiumCard(onSubscribe: () -> Unit, onBack: () -> Unit) {
    StatusCard(AppIcons.Crown, AppColors.Yellow, "Khusus ChordIn Plus", "Lagu ini hanya bisa dilatih dengan akun Premium.") {
        AppButton("Lihat ChordIn Plus", onSubscribe, icon = AppIcons.Crown)
        Spacer(Modifier.height(10.dp))
        AppButton("Kembali", onBack, kind = ButtonKind.Secondary)
    }
}

@Composable
private fun TrackerUnavailableCard(onBack: () -> Unit) {
    StatusCard(
        AppIcons.Info, AppColors.RedSoft, "Pelacak tangan tidak tersedia",
        "Model pengenal tangan tidak bisa dimuat di perangkat ini. Pasang ulang aplikasi, lalu coba lagi.",
    ) {
        AppButton("Kembali", onBack, kind = ButtonKind.Secondary)
    }
}

/** Layar tetap menyala selama latihan; tangan pemain ada di gitar, bukan di layar. */
@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

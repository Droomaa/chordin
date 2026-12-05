package com.chordin.app.ui.learn

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.chordin.app.ui.components.AppButton
import com.chordin.app.ui.components.AppIcons
import com.chordin.app.ui.components.ButtonKind
import com.chordin.app.ui.components.SquareTile
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

/** Teks layar izin kamera per status (PRD F4). */
data class PermissionCopy(val title: String, val message: String, val action: String)

fun permissionCopy(state: CameraPermissionState): PermissionCopy = when (state) {
    CameraPermissionState.Granted, CameraPermissionState.NotRequested -> PermissionCopy(
        title = "Izinkan kamera",
        message = "ChordIn melihat posisi jarimu lewat kamera. Gambar tidak disimpan dan tidak dikirim ke mana pun.",
        action = "Izinkan kamera",
    )
    CameraPermissionState.Denied -> PermissionCopy(
        title = "Izin kamera ditolak",
        message = "Tanpa kamera, ChordIn tidak bisa menilai posisi jarimu. Izinkan kamera untuk mulai latihan.",
        action = "Coba lagi",
    )
    CameraPermissionState.PermanentlyDenied -> PermissionCopy(
        title = "Kamera masih diblokir",
        message = "Izin kamera ditolak permanen. Buka pengaturan aplikasi, pilih Izin, lalu aktifkan Kamera.",
        action = "Buka pengaturan",
    )
}

/**
 * Kartu izin kamera untuk tiga keadaan: belum diminta, ditolak (coba lagi), dan ditolak permanen
 * (tombol ke pengaturan aplikasi).
 */
@Composable
fun PermissionPrompt(
    state: CameraPermissionState,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy = permissionCopy(state)
    Column(
        modifier.fillMaxWidth()
            .sticker(RoundedCornerShape(28.dp), AppColors.Surface, shadow = 4.dp)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SquareTile(size = 72.dp, color = if (state == CameraPermissionState.NotRequested) AppColors.Yellow else AppColors.RedSoft) {
            Icon(AppIcons.Camera, null, Modifier.size(34.dp), tint = AppColors.OnAccent)
        }
        Spacer(Modifier.height(18.dp))
        Text(copy.title, style = textStyle(22, FontWeight.ExtraBold, lineHeight = 28), textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(copy.message, style = textStyle(15, color = AppColors.Muted, lineHeight = 22), textAlign = TextAlign.Center)
        Spacer(Modifier.height(22.dp))
        AppButton(
            copy.action,
            if (state == CameraPermissionState.PermanentlyDenied) onOpenSettings else onRequest,
            icon = AppIcons.Camera,
        )
        Spacer(Modifier.height(10.dp))
        AppButton("Kembali", onBack, kind = ButtonKind.Secondary)
    }
}

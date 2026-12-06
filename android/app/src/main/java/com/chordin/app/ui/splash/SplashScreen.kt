package com.chordin.app.ui.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import com.chordin.app.ui.components.PickShape
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

/**
 * Splash (desain tim frontend). Saat [showRetry], menampilkan "Gagal terhubung" dengan tombol coba lagi;
 * token tetap tersimpan (PRD F1). [debugBaseUrl] diisi hanya di build debug agar alamat server terlihat.
 */
@Composable
fun SplashScreen(showRetry: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier, debugBaseUrl: String? = null) {
    Column(
        modifier.fillMaxSize().background(AppColors.Purple).statusBarsPadding().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(110.dp))
            Box(Modifier.size(218.dp).sticker(CircleShape, AppColors.Pink), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(width = 102.dp, height = 110.dp)
                        .sticker(PickShape, AppColors.Yellow, shadow = 5.dp, borderWidth = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.Note, null, Modifier.size(44.dp), tint = AppColors.OnAccent)
                }
            }
            Spacer(Modifier.height(32.dp))
            Text("ChordIn", style = textStyle(40, FontWeight.ExtraBold, AppColors.White, 46))
            Spacer(Modifier.height(24.dp))
            if (showRetry) {
                Text(
                    "Gagal terhubung ke server.\nCek koneksimu, lalu coba lagi.",
                    style = textStyle(16, FontWeight.Medium, AppColors.White, 22),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp),
                )
                if (debugBaseUrl != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Server: $debugBaseUrl",
                        style = textStyle(13, color = AppColors.White, lineHeight = 18),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp),
                    )
                }
            } else {
                CircularProgressIndicator(Modifier.size(28.dp), color = AppColors.White, strokeWidth = 3.dp)
            }
        }
        if (showRetry) {
            AppButton(
                "Coba lagi",
                onClick = onRetry,
                kind = ButtonKind.Secondary,
                icon = AppIcons.Replay,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            )
        }
    }
}

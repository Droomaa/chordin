package com.chordin.app.ui.components

import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

/** Blok skeleton lilac untuk state loading (DESIGN.md Do & Don't). */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, height: Dp = 64.dp, radius: Dp = 20.dp) {
    Box(
        modifier.fillMaxWidth().height(height)
            .sticker(RoundedCornerShape(radius), AppColors.PurpleSoft, borderColor = AppColors.PurpleSoft),
    )
}

/** Kartu gagal memuat dengan tombol Coba lagi. */
@Composable
fun ErrorCard(title: String, message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth()
            .sticker(RoundedCornerShape(24.dp), AppColors.RedSoft, borderColor = AppColors.Red, borderWidth = 2.dp)
            .padding(18.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(title, style = textStyle(16, FontWeight.Bold, AppColors.Red))
        Spacer(Modifier.height(4.dp))
        Text(message, style = textStyle(14, color = AppColors.Ink, lineHeight = 20))
        Spacer(Modifier.height(14.dp))
        AppButton("Coba lagi", onRetry, kind = ButtonKind.Secondary, textSize = 16)
    }
}

/** Kartu state kosong. */
@Composable
fun EmptyCard(message: String, modifier: Modifier = Modifier, icon: ImageVector = AppIcons.Note) {
    Column(
        modifier.fillMaxWidth()
            .sticker(RoundedCornerShape(24.dp), AppColors.Surface, borderColor = AppColors.Line, borderWidth = 2.dp)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SquareTile(size = 64.dp, color = AppColors.PurpleSoft) {
            Icon(icon, null, Modifier.size(30.dp), tint = AppColors.Purple)
        }
        Spacer(Modifier.height(14.dp))
        Text(message, style = textStyle(16, color = AppColors.Muted, lineHeight = 24), textAlign = TextAlign.Center)
    }
}

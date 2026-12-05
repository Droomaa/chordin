package com.chordin.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

/** Chip stiker kecil (DESIGN.md `Chip`): tinggi 26, pill, label 12/700. */
@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = AppColors.Surface,
    icon: ImageVector? = null,
    // Bawaan mengikuti palette (warna isi seperti Mint/Surface ikut berubah di mode gelap);
    // untuk aksen tetap (lemon, pink) kirim AppColors.OnAccent.
    contentColor: Color = AppColors.Ink,
) {
    Row(
        modifier
            .heightIn(min = 26.dp)
            .sticker(CircleShape, color)
            .padding(horizontal = 11.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(13.dp), tint = contentColor)
        Text(text, style = textStyle(12, FontWeight.Bold, contentColor, 16), maxLines = 1)
    }
}

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = textStyle(34, FontWeight.ExtraBold, lineHeight = 38),
        modifier = modifier.semantics { heading() },
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = textStyle(20, FontWeight.Bold, lineHeight = 26),
        modifier = modifier.semantics { heading() },
    )
}

@Composable
fun BodyText(text: String, modifier: Modifier = Modifier, color: Color = AppColors.Muted) {
    Text(text, style = textStyle(16, color = color, lineHeight = 24), modifier = modifier)
}

/** Tombol ikon stiker (DESIGN.md `IconButton`): 44×44, radius 14. */
@Composable
fun SquareButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(44.dp).sticker(RoundedCornerShape(14.dp), AppColors.Surface, borderWidth = 2.dp, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, Modifier.size(22.dp), tint = AppColors.Ink)
    }
}

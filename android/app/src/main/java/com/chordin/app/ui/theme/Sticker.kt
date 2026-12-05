package com.chordin.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Gaya stiker DESIGN.md: hard shadow tanpa blur ke kanan bawah, isi warna, dan outline. */
@Composable
fun Modifier.sticker(
    shape: Shape,
    color: Color,
    shadow: Dp = 0.dp,
    shadowColor: Color = AppColors.Shadow,
    borderColor: Color = AppColors.Ink,
    borderWidth: Dp = 1.5.dp,
    onClick: (() -> Unit)? = null,
): Modifier = this
    .drawBehind {
        if (shadow > 0.dp) {
            val outline = shape.createOutline(size, layoutDirection, this)
            translate(shadow.toPx(), shadow.toPx()) { drawOutline(outline, shadowColor) }
        }
    }
    .clip(shape)
    .background(color)
    .border(borderWidth, borderColor, shape)
    .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)

package com.chordin.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker

/** Bentuk pick gitar (logo dan tombol Belajar). */
val PickShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.5f, h * 0.01f)
    cubicTo(w * 0.82f, h * 0.01f, w * 0.99f, h * 0.14f, w * 0.99f, h * 0.34f)
    cubicTo(w * 0.99f, h * 0.58f, w * 0.72f, h * 0.85f, w * 0.5f, h * 0.99f)
    cubicTo(w * 0.28f, h * 0.85f, w * 0.01f, h * 0.58f, w * 0.01f, h * 0.34f)
    cubicTo(w * 0.01f, h * 0.14f, w * 0.18f, h * 0.01f, w * 0.5f, h * 0.01f)
    close()
}

@Composable
fun PickLogo(modifier: Modifier = Modifier, color: Color = AppColors.White) {
    Box(modifier.size(width = 30.dp, height = 32.dp).sticker(PickShape, color))
}

@Composable
fun SquareTile(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    color: Color = AppColors.Surface,
    shadow: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier.size(size).sticker(RoundedCornerShape(size * 0.28f), color, shadow = shadow),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

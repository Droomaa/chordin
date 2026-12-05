package com.chordin.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

enum class ButtonKind { Primary, Secondary, Dark, Danger }

/** Tombol stiker (DESIGN.md `Button`). Loading: spinner + opacity 0.85, klik diabaikan. */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    textSize: Int = 18,
) {
    val fill = when {
        !enabled -> AppColors.PurpleSoft
        kind == ButtonKind.Primary -> AppColors.Purple
        kind == ButtonKind.Dark -> AppColors.Night
        kind == ButtonKind.Danger -> AppColors.Red
        else -> AppColors.Surface
    }
    val content = when {
        !enabled -> AppColors.Muted
        kind == ButtonKind.Secondary -> AppColors.Ink
        else -> AppColors.White
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .alpha(if (loading) 0.85f else 1f)
            .sticker(
                RoundedCornerShape(20.dp),
                fill,
                shadow = if (enabled) 4.dp else 0.dp,
                shadowColor = if (kind == ButtonKind.Dark) AppColors.Purple else AppColors.Shadow,
                borderColor = if (enabled) AppColors.Ink else AppColors.Line,
                onClick = if (enabled && !loading) onClick else null,
            )
            .semantics { role = Role.Button }
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(18.dp), color = content, strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
        }
        if (icon != null) {
            Icon(icon, null, Modifier.size(20.dp), tint = content)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = textStyle(textSize, FontWeight.Bold, content), maxLines = 1)
        if (trailingIcon != null) {
            Spacer(Modifier.width(8.dp))
            Icon(trailingIcon, null, Modifier.size(20.dp), tint = content)
        }
    }
}

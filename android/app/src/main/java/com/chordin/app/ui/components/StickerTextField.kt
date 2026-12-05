package com.chordin.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

/**
 * Field stiker (DESIGN.md `TextField`): Default stroke line; Focus stroke ink + shadow violet;
 * Error stroke merah + shadow merah + pesan merah 12 di bawah.
 */
@Composable
fun StickerTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
    isPassword: Boolean = false,
    enabled: Boolean = true,
) {
    var focused by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    val border = when {
        error != null -> AppColors.Red
        focused -> AppColors.Ink
        else -> AppColors.Line
    }
    val shadow = if (error != null || focused) 3.dp else 0.dp
    val shadowColor = if (error != null) AppColors.Red else AppColors.Purple

    Column(modifier.fillMaxWidth()) {
        Text(label, style = textStyle(12, FontWeight.SemiBold))
        Spacer(Modifier.height(5.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = textStyle(16),
            cursorBrush = SolidColor(AppColors.Purple),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            // onAny menggantikan aksi bawaan; Next tetap harus memindahkan fokus ke field berikutnya.
            keyboardActions = KeyboardActions(
                onAny = {
                    if (imeAction == ImeAction.Next) defaultKeyboardAction(ImeAction.Next)
                    onImeAction()
                },
            ),
            visualTransformation = if (isPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier.fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .semantics { if (error != null) error(error) },
            decorationBox = { inner ->
                Row(
                    Modifier.fillMaxWidth().height(52.dp)
                        .sticker(
                            RoundedCornerShape(16.dp),
                            AppColors.Surface,
                            shadow = shadow,
                            shadowColor = shadowColor,
                            borderColor = border,
                        )
                        .padding(start = 17.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) Text(placeholder, style = textStyle(16, color = AppColors.Muted))
                        inner()
                    }
                    if (isPassword) {
                        Box(
                            Modifier.size(48.dp).clip(CircleShape)
                                // Tidak ikut traversal fokus keyboard agar IME Next lompat ke field berikutnya;
                                // tetap bisa diketuk dan dijangkau TalkBack.
                                .focusProperties { canFocus = false }
                                .clickable(role = Role.Button) { visible = !visible },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                AppIcons.Eye,
                                if (visible) "Sembunyikan password" else "Lihat password",
                                Modifier.size(22.dp),
                                tint = if (visible) AppColors.Purple else AppColors.Muted,
                            )
                        }
                    }
                }
            },
        )
        if (error != null) {
            Spacer(Modifier.height(6.dp))
            Text(error, style = textStyle(12, FontWeight.Medium, AppColors.Red, 16))
        }
    }
}

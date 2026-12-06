package com.chordin.app.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chordin.app.BuildConfig
import com.chordin.app.domain.User
import com.chordin.app.ui.components.AppButton
import com.chordin.app.ui.components.AppIcons
import com.chordin.app.ui.components.PickLogo
import com.chordin.app.ui.components.SquareTile
import com.chordin.app.ui.components.StickerTextField
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

data class AuthActions(
    val onModeChange: (AuthMode) -> Unit,
    val onNameChange: (String) -> Unit,
    val onEmailChange: (String) -> Unit,
    val onPasswordChange: (String) -> Unit,
    val onPasswordConfirmationChange: (String) -> Unit,
    val onSubmit: () -> Unit,
)

/** Menyambungkan [AuthViewModel] ke [AuthScreen]; [onLoggedIn] dipanggil sekali setelah login/daftar sukses. */
@Composable
fun AuthRoute(onLoggedIn: (User) -> Unit, viewModel: AuthViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AuthEvent.LoggedIn -> onLoggedIn(event.user)
            }
        }
    }
    AuthScreen(
        state = state,
        actions = AuthActions(
            onModeChange = viewModel::onModeChange,
            onNameChange = viewModel::onNameChange,
            onEmailChange = viewModel::onEmailChange,
            onPasswordChange = viewModel::onPasswordChange,
            onPasswordConfirmationChange = viewModel::onPasswordConfirmationChange,
            onSubmit = viewModel::submit,
        ),
    )
}

/** Layar Masuk/Daftar dengan toggle (desain tim frontend), ditambah kolom konfirmasi password di mode Daftar. */
@Composable
fun AuthScreen(state: AuthUiState, actions: AuthActions, modifier: Modifier = Modifier) {
    val register = state.mode == AuthMode.REGISTER
    val focus = LocalFocusManager.current
    val submit = {
        focus.clearFocus()
        actions.onSubmit()
    }

    Column(
        modifier.fillMaxSize().background(AppColors.Background)
            .statusBarsPadding().navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState())
            .padding(top = 8.dp, bottom = 24.dp),
    ) {
        Hero(register = register, compact = register || state.message != null || state.fieldErrors.isNotEmpty())
        Column(Modifier.padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(28.dp))
            ModeSwitch(state.mode, enabled = !state.loading, onChange = actions.onModeChange)
            Spacer(Modifier.height(20.dp))
            state.message?.let {
                ErrorBox(authMessageText(it, BuildConfig.DEBUG, BuildConfig.API_BASE_URL))
                Spacer(Modifier.height(20.dp))
            }
            if (register) {
                StickerTextField(
                    "Nama", state.name, actions.onNameChange, "Nama lengkap",
                    error = state.fieldErrors[AuthField.NAME], enabled = !state.loading,
                )
                Spacer(Modifier.height(12.dp))
            }
            StickerTextField(
                "Email", state.email, actions.onEmailChange, "nama@contoh.id",
                error = state.fieldErrors[AuthField.EMAIL], keyboardType = KeyboardType.Email,
                enabled = !state.loading,
            )
            Spacer(Modifier.height(12.dp))
            StickerTextField(
                "Password", state.password, actions.onPasswordChange, "Minimal 8 karakter",
                error = state.fieldErrors[AuthField.PASSWORD], keyboardType = KeyboardType.Password,
                imeAction = if (register) ImeAction.Next else ImeAction.Done,
                onImeAction = { if (!register) submit() },
                isPassword = true, enabled = !state.loading,
            )
            if (register) {
                if (state.fieldErrors[AuthField.PASSWORD] == null) {
                    Spacer(Modifier.height(6.dp))
                    Text("Minimal 8 karakter.", style = textStyle(12, color = AppColors.Muted))
                }
                Spacer(Modifier.height(12.dp))
                StickerTextField(
                    "Konfirmasi password", state.passwordConfirmation, actions.onPasswordConfirmationChange,
                    "Ulangi password", error = state.fieldErrors[AuthField.PASSWORD_CONFIRMATION],
                    keyboardType = KeyboardType.Password, imeAction = ImeAction.Done, onImeAction = submit,
                    isPassword = true, enabled = !state.loading,
                )
            }
            Spacer(Modifier.height(20.dp))
            AppButton(
                when {
                    state.loading -> "Memproses"
                    register -> "Buat akun"
                    else -> "Masuk"
                },
                onClick = submit,
                loading = state.loading,
            )
            Spacer(Modifier.height(22.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (register) "Sudah punya akun? " else "Belum punya akun? ",
                    style = textStyle(14, color = AppColors.Muted),
                )
                Text(
                    if (register) "Masuk" else "Daftar dulu",
                    style = textStyle(14, FontWeight.Bold, AppColors.Purple),
                    modifier = Modifier
                        .clickable(role = Role.Button, enabled = !state.loading) {
                            actions.onModeChange(if (register) AuthMode.LOGIN else AuthMode.REGISTER)
                        }
                        .minimumInteractiveComponentSize(),
                )
            }
        }
    }
}

@Composable
private fun Hero(register: Boolean, compact: Boolean) {
    val textColor = if (register) AppColors.OnAccent else AppColors.White
    Box(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth()
            .height(if (compact) 187.dp else 298.dp)
            .sticker(RoundedCornerShape(32.dp), if (register) AppColors.Pink else AppColors.Purple, shadow = 5.dp),
    ) {
        if (!compact) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 21.dp, end = 21.dp)
                    .size(127.dp).sticker(CircleShape, AppColors.Pink),
            )
        }
        SquareTile(
            Modifier.align(Alignment.TopEnd)
                .padding(top = if (compact) 23.dp else 105.dp, end = if (compact) 22.dp else 44.dp),
            size = if (compact) 71.dp else 85.dp,
            color = AppColors.Yellow,
            shadow = 4.dp,
        ) {
            Text(
                if (register) "G" else "Am",
                style = textStyle(if (compact) 30 else 40, FontWeight.ExtraBold, AppColors.OnAccent, 46),
            )
        }
        Row(Modifier.padding(start = 26.dp, top = 26.dp), verticalAlignment = Alignment.CenterVertically) {
            PickLogo()
            Spacer(Modifier.width(12.dp))
            Text("ChordIn", style = textStyle(24, FontWeight.ExtraBold, textColor, 30))
        }
        Text(
            if (register) "Bikin akun,\nlangsung genjreng." else "Kamera HP-mu,\nguru gitarmu.",
            style = textStyle(if (compact) 30 else 38, FontWeight.ExtraBold, textColor, if (compact) 33 else 41),
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = 28.dp, end = 12.dp),
        )
    }
}

@Composable
private fun ModeSwitch(mode: AuthMode, enabled: Boolean, onChange: (AuthMode) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(58.dp)
            .sticker(RoundedCornerShape(16.dp), AppColors.Surface)
            .padding(5.dp),
    ) {
        listOf(AuthMode.LOGIN to "Masuk", AuthMode.REGISTER to "Daftar").forEach { (value, label) ->
            val selected = mode == value
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) AppColors.Night else AppColors.Surface)
                    .selectable(selected = selected, enabled = enabled, role = Role.Tab) { onChange(value) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = textStyle(
                        14,
                        if (selected) FontWeight.Bold else FontWeight.Medium,
                        if (selected) AppColors.White else AppColors.Muted,
                    ),
                )
            }
        }
    }
}

@Composable
private fun ErrorBox(message: String) {
    Row(
        Modifier.fillMaxWidth()
            .sticker(RoundedCornerShape(16.dp), AppColors.RedSoft, borderColor = AppColors.Red)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcons.Close, null, Modifier.size(20.dp), tint = AppColors.Red)
        Spacer(Modifier.width(12.dp))
        Text(message, style = textStyle(14, FontWeight.Medium, lineHeight = 18))
    }
}

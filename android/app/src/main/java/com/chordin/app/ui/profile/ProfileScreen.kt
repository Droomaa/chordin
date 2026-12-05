package com.chordin.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chordin.app.domain.User
import com.chordin.app.ui.components.AppButton
import com.chordin.app.ui.components.AppIcons
import com.chordin.app.ui.components.BodyText
import com.chordin.app.ui.components.ButtonKind
import com.chordin.app.ui.components.Pill
import com.chordin.app.ui.components.ScreenTitle
import com.chordin.app.ui.components.SectionTitle
import com.chordin.app.ui.components.SquareTile
import com.chordin.app.ui.nav.BottomBarSpace
import com.chordin.app.ui.nav.NavGate
import com.chordin.app.ui.nav.Tab
import com.chordin.app.ui.nav.TabScaffold
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.ThemeMode
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

data class ProfileActions(
    val onTab: (Tab) -> Unit,
    val onUpgrade: () -> Unit,
    val onThemeChange: (ThemeMode) -> Unit,
    val onLogout: () -> Unit,
    val onRetry: () -> Unit,
)

@Composable
fun ProfileRoute(
    onTab: (Tab) -> Unit,
    onUpgrade: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { if (it == ProfileEvent.LoggedOut) onLoggedOut() }
    }
    ProfileScreen(
        state,
        ProfileActions(onTab, onUpgrade, viewModel::setTheme, viewModel::logout, viewModel::retry),
    )
}

/** Profile (PRD F6): identitas, status akun, tema, dan keluar. Ubah password adalah P1. */
@Composable
fun ProfileScreen(state: ProfileUiState, actions: ProfileActions) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    val isPremium = state.user?.isPremium == true

    TabScaffold(Tab.PROFILE, isPremium, actions.onTab) {
        val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = BottomBarSpace + navBar),
        ) {
            ScreenTitle("Profile")
            Spacer(Modifier.height(26.dp))
            val user = state.user
            when {
                user != null -> IdentityCard(user)
                state.error -> LoadError(actions.onRetry)
                else -> IdentitySkeleton()
            }
            if (user != null && NavGate.showSubscribeEntry(user.isPremium)) {
                Spacer(Modifier.height(18.dp))
                UpgradeBanner(actions.onUpgrade)
            }
            Spacer(Modifier.height(24.dp))
            SectionTitle("Tampilan")
            Spacer(Modifier.height(16.dp))
            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ThemeMode.entries.forEach { mode ->
                    ThemeCard(mode, state.themeMode == mode, Modifier.weight(1f)) { actions.onThemeChange(mode) }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Pilihan tersimpan otomatis.", style = textStyle(13, color = AppColors.Muted))
            Spacer(Modifier.height(24.dp))
            SectionTitle("Akun")
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().height(55.dp)
                    .sticker(
                        RoundedCornerShape(18.dp),
                        AppColors.Surface,
                        borderWidth = 2.dp,
                        onClick = if (state.loggingOut) null else ({ confirm = true }),
                    )
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(AppIcons.Logout, null, Modifier.size(22.dp), tint = AppColors.Red)
                Spacer(Modifier.width(12.dp))
                Text(
                    if (state.loggingOut) "Keluar…" else "Keluar",
                    style = textStyle(16, FontWeight.Bold, AppColors.Red),
                )
            }
        }
    }

    if (confirm) {
        LogoutDialog(
            onCancel = { confirm = false },
            onConfirm = {
                confirm = false
                actions.onLogout()
            },
        )
    }
}

@Composable
private fun IdentityCard(user: User) {
    Row(
        Modifier.fillMaxWidth()
            .sticker(RoundedCornerShape(28.dp), AppColors.Surface, shadow = 4.dp, borderWidth = 2.dp)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SquareTile(size = 71.dp, color = AppColors.Pink) {
            Text(initials(user.name), style = textStyle(26, FontWeight.ExtraBold, AppColors.OnAccent, 32))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(user.name, style = textStyle(22, FontWeight.ExtraBold, lineHeight = 28))
            Spacer(Modifier.height(4.dp))
            Text(user.email, style = textStyle(14, color = AppColors.Muted))
            Spacer(Modifier.height(6.dp))
            if (user.isPremium) Pill("Akun Premium", color = AppColors.Yellow, icon = AppIcons.Crown, contentColor = AppColors.OnAccent)
            else Pill("Akun Free", color = AppColors.Mint)
        }
    }
}

/** Skeleton lilac selama `GET /me` pertama (DESIGN.md Do & Don't). */
@Composable
private fun IdentitySkeleton() {
    Row(
        Modifier.fillMaxWidth()
            .sticker(RoundedCornerShape(28.dp), AppColors.Surface, borderColor = AppColors.Line, borderWidth = 2.dp)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(71.dp).sticker(RoundedCornerShape(20.dp), AppColors.PurpleSoft, borderColor = AppColors.PurpleSoft))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth(0.7f).height(20.dp).sticker(RoundedCornerShape(8.dp), AppColors.PurpleSoft, borderColor = AppColors.PurpleSoft))
            Box(Modifier.fillMaxWidth(0.9f).height(14.dp).sticker(RoundedCornerShape(8.dp), AppColors.PurpleSoft, borderColor = AppColors.PurpleSoft))
        }
    }
}

@Composable
private fun LoadError(onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .sticker(RoundedCornerShape(24.dp), AppColors.RedSoft, borderColor = AppColors.Red, borderWidth = 2.dp)
            .padding(18.dp),
    ) {
        Text("Profil gagal dimuat", style = textStyle(16, FontWeight.Bold, AppColors.Red))
        Spacer(Modifier.height(4.dp))
        Text("Cek koneksimu, lalu coba lagi.", style = textStyle(14, color = AppColors.Ink))
        Spacer(Modifier.height(14.dp))
        AppButton("Coba lagi", onRetry, kind = ButtonKind.Secondary, textSize = 16)
    }
}

@Composable
private fun UpgradeBanner(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .sticker(RoundedCornerShape(24.dp), AppColors.Purple, shadow = 4.dp, borderWidth = 2.dp, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcons.Crown, null, Modifier.size(26.dp), tint = AppColors.Yellow)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("Buka chord original", style = textStyle(15, FontWeight.Bold, AppColors.White, 18))
            Text(
                "Upgrade ke ChordIn Plus",
                style = textStyle(13, color = AppColors.White.copy(alpha = 0.8f), lineHeight = 17),
            )
        }
        Icon(AppIcons.Chevron, null, Modifier.size(24.dp), tint = AppColors.White)
    }
}

@Composable
private fun ThemeCard(mode: ThemeMode, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    // Kartu adalah pratinjau tema, jadi warnanya sengaja tidak ikut tema aktif.
    val background = when (mode) {
        ThemeMode.LIGHT -> Color.White
        ThemeMode.DARK -> AppColors.Night
        ThemeMode.SYSTEM -> Color(0xFFD9D5E8)
    }
    val content = if (mode == ThemeMode.DARK) Color.White else AppColors.OnAccent
    val icon = when (mode) {
        ThemeMode.LIGHT -> AppIcons.Sun
        ThemeMode.DARK -> AppIcons.Moon
        ThemeMode.SYSTEM -> AppIcons.Contrast
    }
    val iconTint = when (mode) {
        ThemeMode.LIGHT -> AppColors.Orange
        ThemeMode.DARK -> Color(0xFF9B84FF)
        ThemeMode.SYSTEM -> AppColors.Purple
    }
    Column(
        modifier.height(91.dp)
            .sticker(
                RoundedCornerShape(22.dp),
                background,
                shadow = if (selected) 4.dp else 0.dp,
                shadowColor = AppColors.Purple,
                borderColor = if (selected) AppColors.Purple else AppColors.Shadow,
                borderWidth = 2.dp,
            )
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(15.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, null, Modifier.size(24.dp), tint = iconTint)
            if (selected) Icon(AppIcons.Check, null, Modifier.size(20.dp), tint = content)
        }
        Text(
            themeLabel(mode),
            style = textStyle(15, if (selected) FontWeight.Bold else FontWeight.Medium, content),
            maxLines = 1,
        )
    }
}

@Composable
private fun LogoutDialog(onCancel: () -> Unit, onConfirm: () -> Unit) {
    Dialog(onDismissRequest = onCancel) {
        Column(
            Modifier.padding(end = 5.dp, bottom = 5.dp).fillMaxWidth()
                .sticker(RoundedCornerShape(28.dp), AppColors.Surface, shadow = 5.dp, borderWidth = 2.dp)
                .padding(22.dp),
        ) {
            Box(
                Modifier.size(55.dp).sticker(RoundedCornerShape(18.dp), AppColors.RedSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(AppIcons.Logout, null, Modifier.size(26.dp), tint = AppColors.Red)
            }
            Spacer(Modifier.height(18.dp))
            Text("Keluar dari ChordIn?", style = textStyle(24, FontWeight.ExtraBold, lineHeight = 30))
            Spacer(Modifier.height(8.dp))
            BodyText("Kamu perlu masuk lagi untuk lanjut latihan.")
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AppButton("Batal", onCancel, Modifier.weight(1f), ButtonKind.Secondary, textSize = 16)
                AppButton("Keluar", onConfirm, Modifier.weight(1f), ButtonKind.Danger, textSize = 16)
            }
        }
    }
}

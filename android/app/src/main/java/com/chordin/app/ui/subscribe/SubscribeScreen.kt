package com.chordin.app.ui.subscribe

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chordin.app.BuildConfig
import com.chordin.app.ui.components.AppButton
import com.chordin.app.ui.components.AppIcons
import com.chordin.app.ui.components.BodyText
import com.chordin.app.ui.components.ButtonKind
import com.chordin.app.ui.components.Pill
import com.chordin.app.ui.components.SquareButton
import com.chordin.app.ui.components.SquareTile
import com.chordin.app.ui.nav.BottomBarSpace
import com.chordin.app.ui.nav.Tab
import com.chordin.app.ui.nav.TabScaffold
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

/**
 * Rute Subscribe (PRD F5). [onDone] membuka layar asal setelah berlangganan; [onRedirectHome] dipanggil bila
 * user sudah premium saat rute dibuka.
 */
@Composable
fun SubscribeRoute(
    onTab: (Tab) -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onRedirectHome: () -> Unit,
    viewModel: SubscribeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { if (it == SubscribeEvent.RedirectHome) onRedirectHome() }
    }
    if (state.upgraded) {
        SubscribeSuccessScreen(onContinue = onDone)
    } else {
        SubscribeScreen(state, onTab, onBack, viewModel::subscribe)
    }
}

@Composable
fun SubscribeScreen(state: SubscribeUiState, onTab: (Tab) -> Unit, onBack: () -> Unit, onSubscribe: () -> Unit) {
    TabScaffold(Tab.PLUS, isPremium = false, onSelect = onTab) {
        val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Column(Modifier.fillMaxSize().padding(bottom = BottomBarSpace + navBar)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Hero(onBack)
                Column(
                    Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SubscribeBenefits.forEach { Benefit(it) }
                }
            }
            Column(
                Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                state.message?.let { message ->
                    Text(
                        subscribeMessageText(message, BuildConfig.DEBUG, BuildConfig.API_BASE_URL),
                        style = textStyle(14, FontWeight.Bold, AppColors.Red, 20),
                        modifier = Modifier.fillMaxWidth()
                            .sticker(RoundedCornerShape(16.dp), AppColors.RedSoft, borderColor = AppColors.Red)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    Spacer(Modifier.height(12.dp))
                }
                AppButton(
                    if (state.processing) "Memproses…" else "Berlangganan",
                    onClick = onSubscribe,
                    loading = state.processing,
                    trailingIcon = if (state.processing) null else AppIcons.Chevron,
                )
                Spacer(Modifier.height(10.dp))
                Text("Mode demo: tidak ada pembayaran sungguhan.", style = textStyle(12, color = AppColors.Muted))
            }
        }
    }
}

@Composable
private fun Hero(onBack: () -> Unit) {
    Box(Modifier.fillMaxWidth().background(AppColors.Yellow).statusBarsPadding()) {
        Box(
            Modifier.align(Alignment.TopEnd).padding(top = 52.dp, end = 28.dp).size(104.dp)
                .sticker(RoundedCornerShape(32.dp), AppColors.Purple, borderColor = AppColors.Shadow),
        )
        Box(
            Modifier.align(Alignment.BottomEnd).padding(bottom = 36.dp, end = 28.dp).size(56.dp)
                .sticker(CircleShape, AppColors.Pink, borderColor = AppColors.Shadow),
        )
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 40.dp)) {
            SquareButton(AppIcons.Back, "Kembali", onBack)
            Spacer(Modifier.height(16.dp))
            SquareTile(size = 84.dp, shadow = 4.dp, color = Color.White) {
                Icon(AppIcons.Crown, null, Modifier.size(48.dp), tint = AppColors.Orange)
            }
            Spacer(Modifier.height(14.dp))
            Text("ChordIn Plus", style = textStyle(40, FontWeight.ExtraBold, AppColors.OnAccent, 46))
            Spacer(Modifier.height(12.dp))
            BodyText("Mainkan lagu dengan chord aslinya.", Modifier.padding(end = 70.dp), AppColors.OnAccent)
        }
    }
}

private val SubscribeBenefit.icon: ImageVector
    get() = when (kind) {
        BenefitKind.ORIGINAL_CHORDS -> AppIcons.Star
        BenefitKind.NGULIK -> AppIcons.Frets
        BenefitKind.TABLATURE -> AppIcons.Grid
        BenefitKind.SONG_REQUEST -> AppIcons.Note
    }

@Composable
private fun Benefit(benefit: SubscribeBenefit) {
    Row {
        Box(
            Modifier.size(43.dp).sticker(RoundedCornerShape(14.dp), AppColors.PurpleSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(benefit.icon, null, Modifier.size(22.dp), tint = AppColors.Purple)
        }
        Spacer(Modifier.width(15.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(benefit.title, style = textStyle(16, FontWeight.Bold))
                if (benefit.comingSoon) {
                    Spacer(Modifier.width(8.dp))
                    Pill("Segera", color = AppColors.Mint)
                }
            }
            Text(benefit.text, style = textStyle(14, color = AppColors.Muted, lineHeight = 20))
        }
    }
}

/** Layar Berhasil: tombol kembali sistem berperilaku sama dengan Lanjut. */
@Composable
fun SubscribeSuccessScreen(onContinue: () -> Unit) {
    BackHandler(onBack = onContinue)
    Column(
        Modifier.fillMaxSize().background(AppColors.Yellow).statusBarsPadding().navigationBarsPadding(),
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        ) {
            Spacer(Modifier.height(56.dp))
            Box(Modifier.padding(start = 4.dp).size(88.dp).sticker(CircleShape, AppColors.Pink, borderColor = AppColors.Shadow))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                SquareTile(size = 140.dp, shadow = 6.dp, color = Color.White) {
                    Icon(AppIcons.Crown, null, Modifier.size(84.dp), tint = AppColors.Orange)
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    "Kamu sekarang anggota Plus",
                    style = textStyle(40, FontWeight.ExtraBold, AppColors.OnAccent, 42),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                Text(
                    "Lagu premium sudah terbuka. Pilih lagu berlabel Premium untuk latihan dengan chord aslinya.",
                    style = textStyle(16, color = AppColors.OnAccent, lineHeight = 24),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        }
        Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 20.dp)) {
            AppButton("Lanjut", onContinue, kind = ButtonKind.Dark)
        }
    }
}

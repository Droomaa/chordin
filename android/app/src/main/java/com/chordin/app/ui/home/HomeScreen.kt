package com.chordin.app.ui.home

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chordin.app.data.remote.AppError
import com.chordin.app.domain.SongSummary
import com.chordin.app.ui.components.AppIcons
import com.chordin.app.ui.components.EmptyCard
import com.chordin.app.ui.components.ErrorCard
import com.chordin.app.ui.components.Pill
import com.chordin.app.ui.components.SectionTitle
import com.chordin.app.ui.components.SkeletonBlock
import com.chordin.app.ui.components.SquareTile
import com.chordin.app.ui.nav.BottomBarSpace
import com.chordin.app.ui.nav.Tab
import com.chordin.app.ui.nav.TabScaffold
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

@Composable
fun HomeRoute(onTab: (Tab) -> Unit, onOpen: (String) -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val firstName by viewModel.firstName.collectAsStateWithLifecycle()
    val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()
    HomeScreen(state, firstName, isPremium, onTab, onSong = { onOpen(SongTap.destination(it)) }, onRetry = viewModel::retry)
}

/** Home (PRD F2): satu halaman 30 lagu, label Free/Premium, lagu terkunci membuka Subscribe. */
@Composable
fun HomeScreen(
    state: HomeState,
    firstName: String?,
    isPremium: Boolean,
    onTab: (Tab) -> Unit,
    onSong: (SongSummary) -> Unit,
    onRetry: () -> Unit,
) {
    TabScaffold(Tab.HOME, isPremium, onTab) {
        val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 24.dp, end = 24.dp, top = 8.dp, bottom = BottomBarSpace + navBar,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { Header(firstName, isPremium) { onTab(Tab.PROFILE) } }
            item { Spacer(Modifier.height(14.dp)); StartCard { onTab(Tab.LEARN) } }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp)) {
                    SectionTitle("Top lagu", Modifier.weight(1f).alignByBaseline())
                    Text("Paling sering dimainkan", style = textStyle(13, color = AppColors.Muted), modifier = Modifier.alignByBaseline())
                }
            }
            when (state) {
                HomeState.Loading -> items(6) { SkeletonBlock(height = 64.dp) }
                is HomeState.Error -> item {
                    ErrorCard("Daftar lagu gagal dimuat", homeErrorText(state.error), onRetry)
                }
                is HomeState.Content ->
                    if (state.songs.isEmpty()) item { EmptyCard("Belum ada lagu. Coba lagi nanti.") }
                    else items(state.songs, key = { it.id }) { SongItem(it) { onSong(it) } }
            }
        }
    }
}

fun homeErrorText(error: AppError): String = when (error) {
    AppError.Network -> "Tidak bisa terhubung ke server. Cek koneksimu, lalu coba lagi."
    else -> "Server sedang bermasalah. Coba lagi sebentar."
}

@Composable
private fun Header(firstName: String?, isPremium: Boolean, onAvatar: () -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (firstName != null) "Halo, $firstName" else "Halo!", style = textStyle(14, color = AppColors.Muted, lineHeight = 17))
                if (isPremium) {
                    Spacer(Modifier.width(10.dp))
                    Pill("Plus", color = AppColors.Yellow, icon = AppIcons.Crown, contentColor = AppColors.OnAccent)
                }
            }
            Text("Mau genjreng lagu apa hari ini?", style = textStyle(30, FontWeight.ExtraBold, lineHeight = 34))
        }
        Box(
            Modifier.padding(top = 18.dp).size(52.dp)
                .sticker(RoundedCornerShape(18.dp), AppColors.Pink, shadow = 3.dp, borderWidth = 2.dp, borderColor = AppColors.Shadow, onClick = onAvatar)
                .semantics { contentDescription = "Buka profil" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(AppIcons.Person, null, Modifier.size(26.dp), tint = AppColors.OnAccent)
        }
    }
}

@Composable
private fun StartCard(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 96.dp)
            .sticker(RoundedCornerShape(24.dp), AppColors.Yellow, shadow = 4.dp, borderWidth = 2.dp, borderColor = AppColors.Shadow, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SquareTile(color = androidx.compose.ui.graphics.Color.White) {
            Icon(AppIcons.Note, null, Modifier.size(28.dp), tint = AppColors.OnAccent)
        }
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
            Text("Latihan pakai kamera", style = textStyle(13, color = AppColors.OnAccent))
            Text("Mulai sekarang", style = textStyle(18, FontWeight.Bold, AppColors.OnAccent, 22))
            Text("Pilih satu chord atau lagu.", style = textStyle(13, color = AppColors.OnAccent))
        }
        Box(Modifier.size(48.dp).clip(CircleShape).background(AppColors.Night), contentAlignment = Alignment.Center) {
            Icon(AppIcons.Play, null, Modifier.size(28.dp), tint = AppColors.Yellow)
        }
    }
}

/** DESIGN.md `SongItem`: rank 1-3 violet, label Free/Premium, gembok bila terkunci. Item list tanpa shadow. */
@Composable
private fun SongItem(song: SongSummary, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .sticker(RoundedCornerShape(20.dp), AppColors.Surface, borderWidth = 2.dp, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${song.rank}",
            style = textStyle(26, FontWeight.ExtraBold, if (song.rank <= 3) AppColors.Purple else AppColors.Muted, 32),
            modifier = Modifier.width(44.dp),
        )
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(song.title, style = textStyle(16, FontWeight.Bold, lineHeight = 20), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, style = textStyle(13, color = AppColors.Muted, lineHeight = 18), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (song.isPremium) Pill("Premium", color = AppColors.Yellow, icon = AppIcons.Crown, contentColor = AppColors.OnAccent)
        else Pill("Free", color = AppColors.Mint)
        Spacer(Modifier.width(12.dp))
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            if (song.isLocked) Icon(AppIcons.Lock, "Terkunci", Modifier.size(20.dp), tint = AppColors.Muted)
            else Icon(AppIcons.Chevron, null, Modifier.size(24.dp), tint = AppColors.Ink)
        }
    }
}

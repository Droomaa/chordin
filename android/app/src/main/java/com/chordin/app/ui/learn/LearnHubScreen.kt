package com.chordin.app.ui.learn

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chordin.app.domain.ChordSummary
import com.chordin.app.domain.SongSummary
import com.chordin.app.ui.components.AppButton
import com.chordin.app.ui.components.AppIcons
import com.chordin.app.ui.components.BottomSheet
import com.chordin.app.ui.components.EmptyCard
import com.chordin.app.ui.components.ErrorCard
import com.chordin.app.ui.components.ScreenTitle
import com.chordin.app.ui.components.SkeletonBlock
import com.chordin.app.ui.components.SquareTile
import com.chordin.app.ui.home.HomeState
import com.chordin.app.ui.home.HomeViewModel
import com.chordin.app.ui.home.homeErrorText
import com.chordin.app.ui.library.LibraryState
import com.chordin.app.ui.library.LibraryViewModel
import com.chordin.app.ui.nav.BottomBarSpace
import com.chordin.app.ui.nav.Tab
import com.chordin.app.ui.nav.TabScaffold
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

private enum class PickSheet { Chord, Song }

/**
 * Tab Belajar "Latihan apa sekarang?" (DESIGN.md #6): dua kartu mode yang membuka sheet Pilih chord atau
 * Pilih lagu. Data chord dan lagu memakai ViewModel Library dan Home.
 */
@Composable
fun LearnHubRoute(
    isPremium: Boolean,
    onTab: (Tab) -> Unit,
    onChord: (String) -> Unit,
    onSong: (Long) -> Unit,
    onLocked: () -> Unit,
) {
    val library: LibraryViewModel = hiltViewModel()
    val home: HomeViewModel = hiltViewModel()
    val chords by library.state.collectAsStateWithLifecycle()
    val songs by home.state.collectAsStateWithLifecycle()
    var sheet by rememberSaveable { mutableStateOf<PickSheet?>(null) }

    Box(Modifier.fillMaxSize()) {
        TabScaffold(Tab.LEARN, isPremium, onTab) {
            LearnHubContent(onChordMode = { sheet = PickSheet.Chord }, onSongMode = { sheet = PickSheet.Song })
        }
        when (sheet) {
            PickSheet.Chord -> ChordPickerSheet(chords, library::retry, onDismiss = { sheet = null }) {
                sheet = null
                onChord(it)
            }
            PickSheet.Song -> SongPickerSheet(
                songs, home::retry,
                onDismiss = { sheet = null },
                onLocked = { sheet = null; onLocked() },
            ) {
                sheet = null
                onSong(it)
            }
            null -> Unit
        }
    }
}

@Composable
private fun LearnHubContent(onChordMode: () -> Unit, onSongMode: () -> Unit) {
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = BottomBarSpace + navBar),
    ) {
        ScreenTitle("Latihan apa\nsekarang?")
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(15.dp)) {
            ModeCard("Satu chord", "Ulang sampai jarimu hafal.", AppColors.Yellow, Modifier.weight(1f), onChordMode) {
                Text("Am", style = textStyle(26, FontWeight.ExtraBold, lineHeight = 32))
            }
            ModeCard("Satu lagu", "Chord berurutan, satu per satu.", AppColors.Pink, Modifier.weight(1f), onSongMode) {
                Icon(AppIcons.Note, null, Modifier.size(30.dp), tint = AppColors.Ink)
            }
        }
        Spacer(Modifier.height(24.dp))
        Column(
            Modifier.fillMaxWidth()
                .sticker(RoundedCornerShape(22.dp), AppColors.PurpleSoft, borderColor = AppColors.Purple)
                .padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Sebelum kamera nyala", style = textStyle(14, FontWeight.Bold))
            NumberedStep(1, "Taruh HP di stand, 40-60 cm darimu.")
            NumberedStep(2, "Pakai kamera depan, posisi portrait.")
            NumberedStep(3, "Geser 4 titik ke nut dan fret 5 untuk kalibrasi.")
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit,
    icon: @Composable BoxScope.() -> Unit,
) {
    Column(
        modifier.heightIn(min = 195.dp)
            .sticker(RoundedCornerShape(28.dp), color, shadow = 4.dp, onClick = onClick)
            .padding(17.dp),
    ) {
        SquareTile(size = 60.dp, content = icon)
        Spacer(Modifier.height(38.dp))
        Text(title, style = textStyle(20, FontWeight.ExtraBold, AppColors.OnAccent, 26))
        Spacer(Modifier.height(8.dp))
        Text(subtitle, style = textStyle(13, color = AppColors.OnAccent, lineHeight = 16))
    }
}

@Composable
private fun NumberedStep(number: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(24.dp).sticker(CircleShape, AppColors.Purple, borderWidth = 1.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", style = textStyle(12, FontWeight.Bold, AppColors.White))
        }
        Text(text, style = textStyle(14, lineHeight = 20), modifier = Modifier.padding(start = 10.dp))
    }
}

@Composable
private fun ColumnScope.SheetHeader(title: String, subtitle: String) {
    Text(title, style = textStyle(24, FontWeight.ExtraBold, lineHeight = 30))
    Spacer(Modifier.height(8.dp))
    Text(subtitle, style = textStyle(14, color = AppColors.Muted))
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun ChordPickerSheet(state: LibraryState, onRetry: () -> Unit, onDismiss: () -> Unit, onStart: (String) -> Unit) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    BottomSheet(onDismiss) {
        SheetHeader("Pilih chord", "Chord barre belum bisa dinilai kamera.")
        when (state) {
            LibraryState.Loading -> repeat(2) { SkeletonBlock(height = 56.dp, radius = 16.dp); Spacer(Modifier.height(11.dp)) }
            is LibraryState.Error -> ErrorCard("Gagal memuat chord", homeErrorText(state.error), onRetry)
            is LibraryState.Content -> {
                val chosen = LearnPicks.chord(state.all, selected)
                if (chosen == null) {
                    EmptyCard("Belum ada chord yang bisa dilatih dengan kamera.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        state.all.chunked(4).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                row.forEach { chord ->
                                    ChordPickCell(chord, chord.slug == chosen.slug, Modifier.weight(1f)) { selected = chord.slug }
                                }
                                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                    Spacer(Modifier.height(23.dp))
                    AppButton("Latihan ${chosen.name}", { onStart(chosen.slug) }, icon = AppIcons.Camera)
                }
            }
        }
    }
}

/** DESIGN.md `ChordPick`: 56 tinggi, radius 16; Selected violet + shadow sm; Barre nonaktif dan teks muted. */
@Composable
private fun ChordPickCell(chord: ChordSummary, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val enabled = chord.isTrackable
    Box(
        modifier.height(56.dp)
            .sticker(
                RoundedCornerShape(16.dp),
                color = when {
                    isSelected -> AppColors.Purple
                    enabled -> AppColors.Surface
                    else -> AppColors.Background
                },
                shadow = if (isSelected) 3.dp else 0.dp,
                borderColor = if (enabled) AppColors.Ink else AppColors.Line,
                onClick = if (enabled) onClick else null,
            )
            .semantics {
                selected = isSelected
                role = Role.RadioButton
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            chord.name,
            style = textStyle(
                if (chord.name.length >= 4) 15 else 19, FontWeight.ExtraBold,
                when {
                    isSelected -> AppColors.White
                    enabled -> AppColors.Ink
                    else -> AppColors.Muted
                },
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun SongPickerSheet(
    state: HomeState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onLocked: () -> Unit,
    onStart: (Long) -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    BottomSheet(onDismiss) {
        SheetHeader("Pilih lagu", "Chord-nya muncul berurutan, satu per satu.")
        when (state) {
            HomeState.Loading -> repeat(3) { SkeletonBlock(height = 62.dp, radius = 18.dp); Spacer(Modifier.height(9.dp)) }
            is HomeState.Error -> ErrorCard("Gagal memuat lagu", homeErrorText(state.error), onRetry)
            is HomeState.Content -> {
                val chosen = LearnPicks.song(state.songs, selected)
                if (state.songs.isEmpty()) {
                    EmptyCard("Belum ada lagu. Coba lagi nanti.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        state.songs.forEach { song ->
                            SongOption(song, selected = song.id == chosen?.id) {
                                if (song.isLocked) onLocked() else selected = song.id
                            }
                        }
                    }
                    if (state.songs.any { it.isLocked }) {
                        Spacer(Modifier.height(10.dp))
                        Text("Lagu dengan gembok membuka halaman ChordIn Plus.", style = textStyle(12, color = AppColors.Muted))
                    }
                    if (chosen != null) {
                        Spacer(Modifier.height(16.dp))
                        AppButton("Latihan ${chosen.title}", { onStart(chosen.id) }, icon = AppIcons.Camera)
                    }
                }
            }
        }
    }
}

/** DESIGN.md `SongOption`: Selected bg lilac, stroke violet, shadow sm violet, radio terisi; Locked gembok. */
@Composable
private fun SongOption(song: SongSummary, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .sticker(
                RoundedCornerShape(18.dp),
                if (selected) AppColors.PurpleSoft else AppColors.Surface,
                shadow = if (selected) 3.dp else 0.dp,
                shadowColor = AppColors.Purple,
                borderColor = if (selected) AppColors.Purple else AppColors.Ink,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SquareTile(size = 40.dp, color = if (song.isPremium) AppColors.Yellow else AppColors.Surface) {
            Icon(
                if (song.isPremium) AppIcons.Crown else AppIcons.Note, null, Modifier.size(20.dp),
                tint = if (song.isPremium) AppColors.OnAccent else AppColors.Ink,
            )
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(song.title, style = textStyle(15, FontWeight.Bold, lineHeight = 19), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, style = textStyle(12, color = AppColors.Muted, lineHeight = 16), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
            when {
                song.isLocked -> Icon(AppIcons.Lock, "Terkunci", Modifier.size(20.dp), tint = AppColors.Muted)
                selected -> Box(
                    Modifier.fillMaxSize().sticker(CircleShape, AppColors.Purple, borderWidth = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.Check, "Dipilih", Modifier.size(16.dp), tint = AppColors.White)
                }
                else -> Box(Modifier.fillMaxSize().border(1.5.dp, AppColors.Line, CircleShape))
            }
        }
    }
}

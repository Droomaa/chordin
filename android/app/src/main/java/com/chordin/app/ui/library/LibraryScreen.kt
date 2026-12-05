package com.chordin.app.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chordin.app.domain.ChordSummary
import com.chordin.app.domain.Difficulty
import com.chordin.app.ui.components.EmptyCard
import com.chordin.app.ui.components.ErrorCard
import com.chordin.app.ui.components.ScreenTitle
import com.chordin.app.ui.components.SkeletonBlock
import com.chordin.app.ui.home.homeErrorText
import com.chordin.app.ui.nav.BottomBarSpace
import com.chordin.app.ui.nav.Tab
import com.chordin.app.ui.nav.TabScaffold
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

@Composable
fun LibraryRoute(isPremium: Boolean, onTab: (Tab) -> Unit, onChord: (String) -> Unit, viewModel: LibraryViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LibraryScreen(state, isPremium, onTab, onChord, viewModel::filter, viewModel::retry)
}

/** Chord Library (PRD F3): grid chord dengan filter Basic/Intermediate. */
@Composable
fun LibraryScreen(
    state: LibraryState,
    isPremium: Boolean,
    onTab: (Tab) -> Unit,
    onChord: (String) -> Unit,
    onFilter: (Difficulty?) -> Unit,
    onRetry: () -> Unit,
) {
    TabScaffold(Tab.LIBRARY, isPremium, onTab) {
        val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = BottomBarSpace + navBar),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(span = { GridItemSpan(2) }) {
                Column {
                    ScreenTitle("Chord Library")
                    Spacer(Modifier.height(6.dp))
                    Text("Ketuk chord untuk lihat diagram dan latihan.", style = textStyle(14, color = AppColors.Muted))
                    Spacer(Modifier.height(16.dp))
                    FilterRow((state as? LibraryState.Content)?.filter, onFilter)
                }
            }
            when (state) {
                LibraryState.Loading -> items(6) { SkeletonBlock(height = 132.dp, radius = 24.dp) }
                is LibraryState.Error -> item(span = { GridItemSpan(2) }) {
                    ErrorCard("Chord gagal dimuat", homeErrorText(state.error), onRetry)
                }
                is LibraryState.Content ->
                    if (state.visible.isEmpty()) item(span = { GridItemSpan(2) }) { EmptyCard("Belum ada chord di kategori ini.") }
                    else items(state.visible, key = { it.slug }) { ChordCard(it) { onChord(it.slug) } }
            }
        }
    }
}

@Composable
private fun FilterRow(selected: Difficulty?, onFilter: (Difficulty?) -> Unit) {
    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip("Semua", selected == null) { onFilter(null) }
        Difficulty.entries.forEach { d -> FilterChip(d.label, selected == d) { onFilter(d) } }
    }
}

/** DESIGN.md `Chip` Filter Active/Inactive: tinggi 36, pill. */
@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 36.dp)
            .sticker(CircleShape, if (selected) AppColors.Purple else AppColors.Surface, borderWidth = 1.5.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.Tab)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = textStyle(13, FontWeight.Bold, if (selected) AppColors.White else AppColors.Ink, 18))
    }
}

@Composable
fun LevelPill(difficulty: Difficulty, modifier: Modifier = Modifier) {
    com.chordin.app.ui.components.Pill(
        difficulty.label,
        modifier,
        color = if (difficulty == Difficulty.BASIC) AppColors.Mint else AppColors.PurpleSoft,
    )
}

/** DESIGN.md `ChordCard`: radius 24, shadow md, nama 40/800 + diagram mini. */
@Composable
private fun ChordCard(chord: ChordSummary, onClick: () -> Unit) {
    val model = remember(chord) { FretboardDiagramModel.from(chord.data) }
    Column(
        Modifier.fillMaxWidth().height(132.dp)
            .sticker(RoundedCornerShape(24.dp), AppColors.Surface, shadow = 4.dp, borderWidth = 2.dp, onClick = onClick)
            .padding(14.dp),
    ) {
        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.Top) {
            Text(
                chord.name,
                style = textStyle(if (chord.name.length <= 2) 40 else 30, FontWeight.ExtraBold, lineHeight = 44),
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            MiniFretboardDiagram(model, chord.name)
        }
        LevelPill(chord.difficulty)
    }
}

package com.chordin.app.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chordin.app.data.remote.AppError
import com.chordin.app.domain.ChordSummary
import com.chordin.app.ui.components.AppButton
import com.chordin.app.ui.components.AppIcons
import com.chordin.app.ui.components.SkeletonBlock
import com.chordin.app.ui.components.SquareButton
import com.chordin.app.ui.common.ErrorView
import com.chordin.app.ui.common.appErrorText
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

@Composable
fun ChordDetailRoute(onBack: () -> Unit, onPractice: (String) -> Unit, viewModel: ChordDetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChordDetailScreen(state, onBack, onPractice, viewModel::retry)
}

@Composable
fun ChordDetailScreen(state: ChordDetailState, onBack: () -> Unit, onPractice: (String) -> Unit, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(AppColors.Background).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        SquareButton(AppIcons.Back, "Kembali", onBack)
        Spacer(Modifier.height(16.dp))
        when (state) {
            ChordDetailState.Loading -> {
                SkeletonBlock(height = 48.dp, radius = 12.dp)
                Spacer(Modifier.height(16.dp))
                SkeletonBlock(height = 350.dp, radius = 24.dp)
            }
            is ChordDetailState.Error -> ErrorView(
                error = state.error,
                onRetry = onRetry,
                title = if (state.error == AppError.NotFound) "Chord tidak ditemukan" else "Chord gagal dimuat",
                message = if (state.error == AppError.NotFound) "Chord ini tidak ada di Library." else appErrorText(state.error),
            )
            is ChordDetailState.Content -> Detail(state.chord, onPractice)
        }
    }
}

@Composable
private fun Detail(chord: ChordSummary, onPractice: (String) -> Unit) {
    val model = remember(chord) { FretboardDiagramModel.from(chord.data) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(chord.name, style = textStyle(48, FontWeight.ExtraBold, lineHeight = 52), modifier = Modifier.weight(1f))
        LevelPill(chord.difficulty)
    }
    Spacer(Modifier.height(16.dp))
    Column(
        Modifier.fillMaxWidth()
            .sticker(RoundedCornerShape(28.dp), AppColors.Surface, borderWidth = 2.dp)
            .padding(vertical = 16.dp),
    ) {
        FretboardDiagram(model, chord.name)
    }
    Spacer(Modifier.height(24.dp))
    if (chord.isTrackable) {
        AppButton("Latihan dengan Kamera", { onPractice(chord.slug) }, icon = AppIcons.Camera)
    } else {
        Row(
            Modifier.fillMaxWidth()
                .sticker(RoundedCornerShape(20.dp), AppColors.PurpleSoft, borderColor = AppColors.Line)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(AppIcons.Info, null, Modifier.size(22.dp), tint = AppColors.Purple)
            Spacer(Modifier.width(12.dp))
            Text(
                "Latihan kamera belum tersedia untuk chord barre. Pelajari dulu dari diagram di atas.",
                style = textStyle(14, color = AppColors.Ink, lineHeight = 20),
            )
        }
    }
    Spacer(Modifier.height(24.dp))
}

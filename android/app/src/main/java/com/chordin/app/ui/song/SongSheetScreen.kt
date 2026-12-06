package com.chordin.app.ui.song

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chordin.app.data.remote.AppError
import com.chordin.app.domain.SheetChord
import com.chordin.app.domain.SheetLine
import com.chordin.app.ui.common.ErrorView
import com.chordin.app.ui.common.appErrorText
import com.chordin.app.ui.components.AppButton
import com.chordin.app.ui.components.AppIcons
import com.chordin.app.ui.components.ButtonKind
import com.chordin.app.ui.components.EmptyCard
import com.chordin.app.ui.components.Pill
import com.chordin.app.ui.components.SkeletonBlock
import com.chordin.app.ui.components.SquareButton
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle
import kotlin.math.roundToInt

@Composable
fun SongSheetRoute(
    onBack: () -> Unit,
    onSubscribe: () -> Unit,
    onPractice: (Long) -> Unit,
    viewModel: SongSheetViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val subscribe by rememberUpdatedState(onSubscribe)
    val practice by rememberUpdatedState(onPractice)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                SheetEvent.OpenSubscribe -> subscribe()
                is SheetEvent.OpenLearn -> practice(event.songId)
            }
        }
    }
    val actions = remember(viewModel) {
        SheetActions(
            onRetry = viewModel::retry,
            onPractice = viewModel::onPractice,
            onChordTap = viewModel::onChordTap,
            onDraftChange = viewModel::onDraftChange,
            onSave = viewModel::save,
            onResetChord = viewModel::resetChord,
            onDismissEditor = viewModel::dismissEditor,
            onRequestResetAll = viewModel::requestResetAll,
            onConfirmResetAll = viewModel::confirmResetAll,
            onDismissResetAll = viewModel::dismissResetAll,
        )
    }
    SongSheetScreen(state, onBack, actions)
}

/** Event layar lembar lirik yang naik ke [SongSheetViewModel]. */
data class SheetActions(
    val onRetry: () -> Unit,
    val onPractice: () -> Unit,
    val onChordTap: (String) -> Unit,
    val onDraftChange: (String) -> Unit,
    val onSave: () -> Unit,
    val onResetChord: () -> Unit,
    val onDismissEditor: () -> Unit,
    val onRequestResetAll: () -> Unit,
    val onConfirmResetAll: () -> Unit,
    val onDismissResetAll: () -> Unit,
)

@Composable
fun SongSheetScreen(state: SheetState, onBack: () -> Unit, actions: SheetActions) {
    Box(Modifier.fillMaxSize()) {
        SheetList(state, onBack, actions)
        if (state is SheetState.Content) {
            state.editor?.let { editor ->
                ChordEditSheet(editor, actions.onDraftChange, actions.onSave, actions.onResetChord, actions.onDismissEditor)
            }
            if (state.confirmResetAll) {
                ResetAllDialog(state.resettingAll, state.resetAllError, actions.onDismissResetAll, actions.onConfirmResetAll)
            }
        }
    }
}

@Composable
private fun SheetList(state: SheetState, onBack: () -> Unit, actions: SheetActions) {
    LazyColumn(
        Modifier.fillMaxSize().background(AppColors.Background).statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
    ) {
        item { SquareButton(AppIcons.Back, "Kembali", onBack) }
        item { Spacer(Modifier.height(16.dp)) }
        when (state) {
            SheetState.Loading -> item { SheetSkeleton() }
            is SheetState.Error -> item {
                ErrorView(
                    error = state.error,
                    onRetry = actions.onRetry,
                    title = if (state.error == AppError.NotFound) "Lagu tidak ditemukan" else "Lirik gagal dimuat",
                    message = if (state.error == AppError.NotFound) "Lagu ini tidak ada di daftar." else appErrorText(state.error),
                )
            }
            SheetState.NoLyrics -> item {
                EmptyCard("Lagu ini belum punya lirik. Kamu tetap bisa latihan chord-nya dengan kamera.")
                Spacer(Modifier.height(20.dp))
                AppButton("Latih chord lagu ini", actions.onPractice, icon = AppIcons.Camera)
            }
            is SheetState.Content -> {
                item { SheetHeader(state, actions) }
                items(state.sheet.lines.orEmpty(), key = { it.lineNo }) { line -> LyricLine(line, actions.onChordTap) }
                item { Spacer(Modifier.height(32.dp)) }
            }
        }
    }
}

@Composable
private fun SheetSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SkeletonBlock(height = 40.dp, radius = 12.dp)
        SkeletonBlock(height = 20.dp, radius = 8.dp, modifier = Modifier.fillMaxWidth(0.5f))
        SkeletonBlock(height = 54.dp, radius = 20.dp)
        repeat(6) { SkeletonBlock(height = 44.dp, radius = 12.dp) }
    }
}

@Composable
private fun SheetHeader(state: SheetState.Content, actions: SheetActions) {
    val sheet = state.sheet
    Text(
        sheet.title,
        style = textStyle(30, FontWeight.ExtraBold, lineHeight = 36),
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(4.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(sheet.artist, style = textStyle(16, color = AppColors.Muted, lineHeight = 22), modifier = Modifier.weight(1f, fill = false))
        if (sheet.capo > 0) Pill("Capo ${sheet.capo}", color = AppColors.PurpleSoft)
    }
    Spacer(Modifier.height(16.dp))
    AppButton("Latih chord lagu ini", actions.onPractice, icon = AppIcons.Camera)
    if (state.isPremium && state.hasOverrides) {
        Spacer(Modifier.height(10.dp))
        AppButton(NgulikLabels.RESET_ALL, actions.onRequestResetAll, kind = ButtonKind.Secondary, icon = AppIcons.Replay, textSize = 16)
    }
    Spacer(Modifier.height(12.dp))
    Text(
        if (state.isPremium) "Ketuk chord untuk menggantinya dengan versimu." else "Ngulik chord khusus anggota Plus. Ketuk chord untuk lihat caranya.",
        style = textStyle(13, color = AppColors.Muted, lineHeight = 18),
    )
    Spacer(Modifier.height(12.dp))
}

/** Satu baris lirik; baris panjang dibungkus dan chord ikut pindah ke baris visual tempat karakternya. */
@Composable
private fun LyricLine(line: SheetLine, onChordTap: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = if (line.section != null) 16.dp else 4.dp)) {
        if (line.section != null) {
            Pill(line.section, color = AppColors.PurpleSoft, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(8.dp))
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val lyricStyle = textStyle(17, color = AppColors.Ink, lineHeight = 24)
            val chordStyle = textStyle(16, FontWeight.Bold, AppColors.Purple, lineHeight = 20)
            val rows = rememberChordRows(line, lyricStyle, chordStyle, constraints.maxWidth)
            Column {
                rows.forEach { row ->
                    if (row.chords.isNotEmpty()) ChordRow(row.chords, chordStyle, onChordTap)
                    if (row.text.isNotEmpty()) Text(row.text, style = lyricStyle, softWrap = false)
                }
            }
        }
    }
}

private data class PlacedChord(val chord: SheetChord, val x: Int)

private data class VisualRow(val text: String, val chords: List<PlacedChord>)

private val ChordPadH = 6.dp
private val ChordGap = 6.dp

/**
 * Membagi baris lirik ke baris visual sesuai lebar layar, lalu menghitung x tiap chord dari posisi karakternya
 * (offset code point → indeks UTF-16) dan menggeser label yang bertumpuk lewat [ChordLineLayout.place].
 */
@Composable
private fun rememberChordRows(line: SheetLine, lyricStyle: TextStyle, chordStyle: TextStyle, maxWidth: Int): List<VisualRow> {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(line, maxWidth, lyricStyle, chordStyle, density) {
        val padPx = with(density) { ChordPadH.toPx() }
        val gapPx = with(density) { ChordGap.toPx() }
        val layout = measurer.measure(line.text, lyricStyle, constraints = Constraints(maxWidth = maxWidth))
        val anchored = line.chords.map { chord ->
            val index = ChordLineLayout.utf16Index(line.text, chord.charOffset)
            // Chord di akhir teks menempel pada karakter terakhir, bukan baris visual berikutnya.
            val visualLine = if (line.text.isEmpty()) 0 else layout.getLineForOffset(minOf(index, line.text.length - 1))
            val x = if (line.text.isEmpty()) 0f else layout.getHorizontalPosition(index, usePrimaryDirection = true) - layout.getLineLeft(visualLine)
            Triple(visualLine, x, chord)
        }
        (0 until layout.lineCount).map { lineIndex ->
            val text = if (line.text.isEmpty()) "" else line.text.substring(layout.getLineStart(lineIndex), layout.getLineEnd(lineIndex, visibleEnd = true))
            val inRow = anchored.filter { it.first == lineIndex }
            val widths = inRow.map { measurer.measure(it.third.chord.name, chordStyle).size.width + 2 * padPx }
            val xs = ChordLineLayout.place(inRow.map { (it.second - padPx).coerceAtLeast(0f) }, widths, gapPx)
            VisualRow(text, inRow.mapIndexed { i, (_, _, chord) -> PlacedChord(chord, xs[i].roundToInt()) })
        }
    }
}

@Composable
private fun ChordRow(chords: List<PlacedChord>, chordStyle: TextStyle, onChordTap: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = 30.dp)) {
        chords.forEach { placed ->
            val chord = placed.chord.chord
            val label = if (chord.isOverridden) "Chord ${chord.name}, ganti dari ${chord.originalName}" else "Chord ${chord.name}"
            Box(
                Modifier.offset { IntOffset(placed.x, 0) }
                    .sticker(
                        RoundedCornerShape(10.dp),
                        if (chord.isOverridden) AppColors.Yellow else Color.Transparent,
                        borderColor = if (chord.isOverridden) AppColors.Shadow else Color.Transparent,
                        borderWidth = 1.5.dp,
                        onClick = { onChordTap(chord.originalSlug) },
                    )
                    .semantics { contentDescription = label; role = Role.Button }
                    .padding(horizontal = ChordPadH, vertical = 3.dp),
            ) {
                Text(chord.name, style = if (chord.isOverridden) chordStyle.copy(color = AppColors.OnAccent) else chordStyle, maxLines = 1, softWrap = false)
            }
        }
    }
}

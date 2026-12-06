package com.chordin.app.ui.song

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.chordin.app.domain.ChordNameRule
import com.chordin.app.ui.components.AppButton
import com.chordin.app.ui.components.AppIcons
import com.chordin.app.ui.components.BodyText
import com.chordin.app.ui.components.BottomSheet
import com.chordin.app.ui.components.ButtonKind
import com.chordin.app.ui.components.StickerTextField
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.sticker
import com.chordin.app.ui.theme.textStyle

/** Copy layar ngulik (PRD F8). */
object NgulikLabels {
    fun resetTo(originalName: String): String = "Kembalikan ke $originalName"
    const val RESET_ALL = "Kembalikan semua chord asli"
    const val NOT_TRACKABLE = "Tidak bisa latihan kamera"
}

/** Bottom sheet ngulik satu chord: semua kemunculan chord asli di lagu ikut berubah. */
@Composable
fun ChordEditSheet(
    editor: ChordEditor,
    onDraftChange: (String) -> Unit,
    onSave: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val chord = editor.chord
    BottomSheet(onDismiss = { if (!editor.saving) onDismiss() }) {
        Text("Ganti chord ${chord.originalName}", style = textStyle(24, FontWeight.ExtraBold, lineHeight = 30))
        Spacer(Modifier.height(6.dp))
        BodyText("Semua chord ${chord.originalName} di lagu ini ikut berubah dan tersimpan di akunmu.")
        Spacer(Modifier.height(18.dp))
        StickerTextField(
            label = "Nama chord",
            value = editor.draft,
            onValueChange = { onDraftChange(it.take(ChordNameRule.MAX_LENGTH)) },
            placeholder = "Misalnya Fmaj7",
            error = editor.error,
            imeAction = ImeAction.Done,
            onImeAction = onSave,
            enabled = !editor.saving,
        )
        if (!chord.isTrackable) {
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth()
                    .sticker(RoundedCornerShape(16.dp), AppColors.PurpleSoft, borderColor = AppColors.Line)
                    .padding(12.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(AppIcons.Info, null, Modifier.size(20.dp), tint = AppColors.Purple)
                Spacer(Modifier.width(10.dp))
                Text(
                    "${NgulikLabels.NOT_TRACKABLE}: ${chord.name} dilewati saat latihan dengan kamera.",
                    style = textStyle(13, color = AppColors.Ink, lineHeight = 18),
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        AppButton("Simpan", onSave, enabled = editor.canSave, loading = editor.saving)
        if (chord.isOverridden) {
            Spacer(Modifier.height(12.dp))
            AppButton(NgulikLabels.resetTo(chord.originalName), onReset, kind = ButtonKind.Secondary, enabled = !editor.saving, textSize = 16)
        }
    }
}

/** Konfirmasi sebelum semua chord hasil ngulik di lagu ini dikembalikan. */
@Composable
fun ResetAllDialog(resetting: Boolean, error: String?, onCancel: () -> Unit, onConfirm: () -> Unit) {
    Dialog(onDismissRequest = { if (!resetting) onCancel() }) {
        Column(
            Modifier.padding(end = 5.dp, bottom = 5.dp).fillMaxWidth()
                .sticker(RoundedCornerShape(28.dp), AppColors.Surface, shadow = 5.dp, borderWidth = 2.dp)
                .padding(22.dp),
        ) {
            Box(
                Modifier.size(55.dp).sticker(RoundedCornerShape(18.dp), AppColors.Yellow),
                contentAlignment = Alignment.Center,
            ) {
                Icon(AppIcons.Replay, null, Modifier.size(26.dp), tint = AppColors.OnAccent)
            }
            Spacer(Modifier.height(18.dp))
            Text("${NgulikLabels.RESET_ALL}?", style = textStyle(24, FontWeight.ExtraBold, lineHeight = 30))
            Spacer(Modifier.height(8.dp))
            BodyText("Semua chord yang kamu ganti di lagu ini kembali ke chord aslinya.")
            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(error, style = textStyle(13, color = AppColors.Red, lineHeight = 18), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AppButton("Batal", onCancel, Modifier.weight(1f), ButtonKind.Secondary, enabled = !resetting, textSize = 16)
                AppButton("Kembalikan", onConfirm, Modifier.weight(1f), loading = resetting, textSize = 16)
            }
        }
    }
}

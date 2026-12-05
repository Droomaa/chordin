package com.chordin.app.ui.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.chordin.app.domain.FingerId
import com.chordin.app.ui.learn.TrackerColors
import com.chordin.app.ui.theme.AppColors
import com.chordin.app.ui.theme.textStyle

private const val FRETS = 5

/** Posisi x senar: senar 6 (E rendah) paling kiri. */
private fun stringIndex(string: Int): Int = 6 - string

/** Diagram mini untuk kartu chord (DESIGN.md `ChordCard`: 57×64). */
@Composable
fun MiniFretboardDiagram(model: FretboardDiagramModel, name: String, modifier: Modifier = Modifier) {
    val ink = AppColors.Ink
    val line = AppColors.Line
    Canvas(modifier.size(width = 57.dp, height = 64.dp).semantics { contentDescription = "Diagram chord $name" }) {
        val unit = 1.dp.toPx()
        val gap = 9 * unit
        val left = (size.width - gap * 5) / 2
        val markerY = 5 * unit
        val nutY = 11 * unit
        val fretGap = (size.height - nutY - 2 * unit) / FRETS
        fun x(string: Int) = left + gap * stringIndex(string)
        fun y(fret: Int) = nutY + fretGap * (fret - 0.5f)
        for (fret in 1..FRETS) drawLine(line, Offset(left, nutY + fretGap * fret), Offset(left + gap * 5, nutY + fretGap * fret), 0.8f * unit)
        for (s in 1..6) drawLine(ink, Offset(x(s), nutY), Offset(x(s), nutY + fretGap * FRETS), 1.2f * unit)
        drawLine(ink, Offset(left, nutY), Offset(left + gap * 5, nutY), 2.5f * unit)
        val r = 2.3f * unit
        model.muted.forEach {
            drawLine(ink, Offset(x(it) - r, markerY - r), Offset(x(it) + r, markerY + r), 1.2f * unit)
            drawLine(ink, Offset(x(it) - r, markerY + r), Offset(x(it) + r, markerY - r), 1.2f * unit)
        }
        model.open.forEach { drawCircle(ink, 2.6f * unit, Offset(x(it), markerY), style = Stroke(1.2f * unit)) }
        model.barre?.let {
            drawLine(
                TrackerColors.finger(FingerId.fromId(it.fingerId)),
                Offset(x(it.fromString), y(it.fret)), Offset(x(it.toString), y(it.fret)),
                strokeWidth = 7 * unit, cap = StrokeCap.Round,
            )
        }
        model.dots.forEach {
            val c = Offset(x(it.string), y(it.fret))
            drawCircle(TrackerColors.finger(FingerId.fromId(it.finger)), 4 * unit, c)
            drawCircle(ink, 4 * unit, c, style = Stroke(unit))
        }
    }
}

/** Diagram besar di detail chord: fret 1-5 bernomor, nama senar, nomor jari di titik, X mute, O open, barre. */
@Composable
fun FretboardDiagram(model: FretboardDiagramModel, name: String, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val ink = AppColors.Ink
    val line = AppColors.Line
    val small = textStyle(12, color = AppColors.Muted)
    val mutedLabel = textStyle(24, FontWeight.Bold, AppColors.Muted)
    val dark = textStyle(17, FontWeight.ExtraBold, AppColors.OnAccent)
    val light = textStyle(17, FontWeight.ExtraBold, AppColors.White)
    Canvas(modifier.fillMaxWidth().height(350.dp).semantics { contentDescription = "Diagram chord $name" }) {
        val unit = 1.dp.toPx()
        val gap = minOf(46 * unit, (size.width - 100 * unit) / 5)
        val left = (size.width - gap * 5) / 2
        val right = left + gap * 5
        val markerY = 22 * unit
        val nutY = 47 * unit
        val fretGap = 56 * unit
        val bottom = nutY + fretGap * FRETS
        val radius = minOf(19 * unit, gap * 0.42f)
        fun x(string: Int) = left + gap * stringIndex(string)
        fun y(fret: Int) = nutY + fretGap * (fret - 0.5f)
        fun DrawScope.label(text: String, center: Offset, style: TextStyle) {
            val r = measurer.measure(text, style)
            drawText(r, topLeft = Offset(center.x - r.size.width / 2f, center.y - r.size.height / 2f))
        }
        for (fret in 1..FRETS) {
            drawLine(line, Offset(left, nutY + fretGap * fret), Offset(right, nutY + fretGap * fret), 2 * unit)
            label("$fret", Offset(left - 27 * unit, y(fret)), small)
        }
        "EADGBe".forEachIndexed { i, n ->
            val string = 6 - i
            drawLine(ink, Offset(x(string), nutY), Offset(x(string), bottom), (3f - i * 0.25f) * unit)
            label(n.toString(), Offset(x(string), bottom + 14 * unit), small)
        }
        drawLine(ink, Offset(left, nutY - 4 * unit), Offset(right, nutY - 4 * unit), 8 * unit, cap = StrokeCap.Round)
        model.muted.forEach { label("×", Offset(x(it), markerY), mutedLabel) }
        model.open.forEach { drawCircle(ink, 8 * unit, Offset(x(it), markerY), style = Stroke(2.5f * unit)) }
        model.barre?.let {
            val from = minOf(x(it.fromString), x(it.toString))
            val to = maxOf(x(it.fromString), x(it.toString))
            val start = Offset(from - radius, y(it.fret) - radius)
            val barSize = Size(to - from + radius * 2, radius * 2)
            val corner = CornerRadius(radius, radius)
            val finger = FingerId.fromId(it.fingerId)
            drawRoundRect(TrackerColors.finger(finger), start, barSize, corner)
            drawRoundRect(ink, start, barSize, corner, style = Stroke(2.5f * unit))
            label("${it.fingerId}", Offset(from, y(it.fret)), if (finger == FingerId.INDEX) light else dark)
        }
        model.dots.forEach {
            val c = Offset(x(it.string), y(it.fret))
            val finger = FingerId.fromId(it.finger)
            drawCircle(TrackerColors.finger(finger), radius, c)
            drawCircle(ink, radius, c, style = Stroke(2.5f * unit))
            label("${it.finger}", c, if (finger == FingerId.INDEX) light else dark)
        }
    }
}

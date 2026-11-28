package com.chordin.app.ui.learn

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chordin.app.ui.theme.ChordInColors
import com.chordin.app.vision.Calibration
import com.chordin.app.vision.FretboardGrid
import com.chordin.app.vision.GridLine
import com.chordin.app.vision.Point2

/** Jarak sentuh ke handle; diameter 56dp memenuhi target sentuh minimum 44dp. */
private val HandleTouchRadius = 28.dp
private val HandleRadius = 11.dp

/**
 * Empat handle kalibrasi yang bisa diseret, plus garis fret 0-5 dan senar 6-1 hasil homografi balik.
 * Stateless: posisi datang dari [calibration] (piksel overlay), perubahan naik lewat [onChange].
 * Garis tepi merah bila kalibrasi degenerat. Handle tidak bisa diseret saat [editable] false.
 * TODO(Task 20): selaraskan gaya dengan frame Figma "Belajar / Kalibrasi" (DESIGN.md belum merincinya).
 */
@Composable
fun CalibrationOverlay(
    calibration: Calibration,
    onChange: (Calibration) -> Unit,
    editable: Boolean,
    modifier: Modifier = Modifier,
) {
    val currentCalibration by rememberUpdatedState(calibration)
    val currentOnChange by rememberUpdatedState(onChange)
    var dragging by remember { mutableStateOf<CalibrationHandle?>(null) }
    val textMeasurer = rememberTextMeasurer()
    val grid = remember(calibration) { FretboardGrid.of(calibration) }
    val labelStyle = TextStyle(
        color = ChordInColors.Surface,
        background = ChordInColors.Ink.copy(alpha = 0.75f),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
    )

    val gestures = if (!editable) Modifier else Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { start ->
                dragging = CalibrationHandle.nearest(
                    currentCalibration,
                    Point2(start.x, start.y),
                    maxDistance = HandleTouchRadius.toPx(),
                )
            },
            onDragEnd = { dragging = null },
            onDragCancel = { dragging = null },
            onDrag = { change, _ ->
                val handle = dragging ?: return@detectDragGestures
                change.consume()
                currentOnChange(
                    handle.move(
                        currentCalibration,
                        Point2(change.position.x, change.position.y),
                        width = size.width.toFloat(),
                        height = size.height.toFloat(),
                    ),
                )
            },
        )
    }

    Canvas(
        modifier
            .then(gestures)
            .semantics { contentDescription = if (grid == null) "Kalibrasi tidak valid" else "Kalibrasi fretboard" },
    ) {
        val lineWidth = 1.5.dp.toPx()
        if (grid != null) {
            grid.frets.drop(1).dropLast(1).forEach { drawGridLine(it, ChordInColors.Surface.copy(alpha = 0.7f), lineWidth) }
            grid.strings.forEach { drawGridLine(it, ChordInColors.Surface.copy(alpha = 0.45f), lineWidth) }
        }
        drawQuad(calibration, if (grid == null) ChordInColors.Red else ChordInColors.Lemon, 2.5.dp.toPx())

        CalibrationHandle.entries.forEach { handle ->
            val p = handle.pointOf(calibration)
            val center = Offset(p.x, p.y)
            val active = handle == dragging
            drawCircle(if (active) ChordInColors.Lemon else ChordInColors.Violet, HandleRadius.toPx(), center)
            drawCircle(ChordInColors.Ink, HandleRadius.toPx(), center, style = Stroke(2.dp.toPx()))
            if (editable) {
                drawText(
                    textMeasurer,
                    text = " ${handle.label} ",
                    topLeft = Offset(p.x + HandleRadius.toPx() + 4.dp.toPx(), p.y - 8.dp.toPx()),
                    style = labelStyle,
                )
            }
        }
    }
}

private fun DrawScope.drawGridLine(line: GridLine, color: androidx.compose.ui.graphics.Color, width: Float) {
    drawLine(color, Offset(line.start.x, line.start.y), Offset(line.end.x, line.end.y), strokeWidth = width)
}

private fun DrawScope.drawQuad(c: Calibration, color: androidx.compose.ui.graphics.Color, width: Float) {
    // Urutan keliling: nut6 -> nut1 -> fret5 senar 1 -> fret5 senar 6.
    val path = Path().apply {
        moveTo(c.nutString6.x, c.nutString6.y)
        lineTo(c.nutString1.x, c.nutString1.y)
        lineTo(c.fret5String1.x, c.fret5String1.y)
        lineTo(c.fret5String6.x, c.fret5String6.y)
        close()
    }
    drawPath(path, color, style = Stroke(width))
}

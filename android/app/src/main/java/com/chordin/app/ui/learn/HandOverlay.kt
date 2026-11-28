package com.chordin.app.ui.learn

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chordin.app.domain.ChordTarget
import com.chordin.app.domain.FingerId
import com.chordin.app.ui.theme.ChordInColors
import com.chordin.app.vision.ChordEvaluation
import com.chordin.app.vision.FingerStatus
import com.chordin.app.vision.HandFrame
import kotlin.math.roundToInt

private val FingerDotSize = 32.dp
private val BadgeSize = 18.dp
private val StickerStroke = 2.dp

/**
 * Overlay di atas preview kamera (box yang sama, koordinat piksel yang sama dengan [HandFrame]):
 * 21 landmark sebagai titik kecil dan [FingerDot] di ujung jari target. Tanpa tangan, tidak ada yang digambar.
 */
@Composable
fun HandOverlay(
    frame: HandFrame?,
    target: ChordTarget?,
    evaluation: ChordEvaluation?,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        if (frame == null) return@Box
        Canvas(Modifier.fillMaxSize()) {
            frame.landmarks.forEach { p ->
                drawCircle(ChordInColors.Surface.copy(alpha = 0.85f), radius = 3.dp.toPx(), center = Offset(p.x, p.y))
            }
        }
        target?.fingers?.forEach { ft ->
            val tip = frame.tip(ft.finger)
            val status = evaluation?.perFinger?.get(ft.finger) ?: FingerStatus.MISSING
            FingerDot(
                finger = ft.finger,
                status = status,
                modifier = Modifier.offset {
                    val half = FingerDotSize.roundToPx() / 2
                    IntOffset(tip.x.roundToInt() - half, tip.y.roundToInt() - half)
                },
            )
        }
    }
}

/** DESIGN.md `FingerDot/{finger}/{status}`. Status ditunjukkan badge, bukan warna jari. */
@Composable
fun FingerDot(finger: FingerId, status: FingerStatus, modifier: Modifier = Modifier) {
    val color = TrackerColors.finger(finger)
    val description = "${TrackerLabels.fingerName(finger)}: ${TrackerLabels.statusText(status)}"
    Box(modifier.size(FingerDotSize).semantics { contentDescription = description }) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = StickerStroke.toPx()
            val radius = size.minDimension / 2 - stroke / 2
            if (status == FingerStatus.MISSING) {
                drawCircle(color.copy(alpha = 0.5f), radius = radius * 0.55f)
                drawCircle(
                    ChordInColors.Muted,
                    radius = radius,
                    style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))),
                )
            } else {
                drawCircle(color, radius = radius)
                drawCircle(ChordInColors.Ink, radius = radius, style = Stroke(width = stroke))
            }
        }
        if (status != FingerStatus.MISSING) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 6.dp, y = 6.dp)
                    .size(BadgeSize)
                    .background(TrackerColors.badge(status), CircleShape)
                    .border(StickerStroke, ChordInColors.Ink, CircleShape),
            ) {
                Text(
                    text = TrackerLabels.statusSymbol(status),
                    color = ChordInColors.Surface,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

/** DESIGN.md `FingerStatusRow/{Correct,Wrong,Missing}`. */
@Composable
fun FingerStatusRow(finger: FingerId, status: FingerStatus, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    val (background, textColor) = when (status) {
        FingerStatus.CORRECT -> ChordInColors.Surface to ChordInColors.Ink
        FingerStatus.WRONG -> ChordInColors.RedContainer to ChordInColors.Red
        FingerStatus.MISSING -> ChordInColors.Surface to ChordInColors.Muted
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .background(background, shape)
            .border(StickerStroke, ChordInColors.Ink, shape)
            .padding(horizontal = 12.dp),
    ) {
        Box(
            Modifier
                .size(14.dp)
                .background(TrackerColors.finger(finger), CircleShape)
                .border(1.5.dp, ChordInColors.Ink, CircleShape),
        )
        Text(
            text = TrackerLabels.fingerName(finger),
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "${TrackerLabels.statusSymbol(status)} ${TrackerLabels.statusText(status)}",
            color = textColor,
            fontSize = 14.sp,
        )
    }
}

/** DESIGN.md `PerfectBadge/Default`: bg mint, radius 30, shadow lg, "Perfect!" 46/800. */
@Composable
fun PerfectBadge(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(30.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .hardShadow(5.dp, shape)
            .background(ChordInColors.Mint, shape)
            .border(StickerStroke, ChordInColors.Ink, shape)
            .padding(horizontal = 28.dp, vertical = 12.dp),
    ) {
        Text(
            text = TrackerLabels.PERFECT,
            color = ChordInColors.Ink,
            fontSize = 46.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

/** Hard shadow "sticker-pack": bayangan ink tanpa blur, bergeser ke kanan bawah. */
private fun Modifier.hardShadow(offset: Dp, shape: Shape): Modifier = drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    translate(offset.toPx(), offset.toPx()) { drawOutline(outline, ChordInColors.Ink) }
}

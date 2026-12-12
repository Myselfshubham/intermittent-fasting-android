package com.arcfuel.fasting.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arcfuel.fasting.domain.FastingStage
import com.arcfuel.fasting.ui.theme.ArcCyan
import com.arcfuel.fasting.ui.theme.HulkGreen
import com.arcfuel.fasting.ui.theme.IronRed
import com.arcfuel.fasting.ui.theme.SpaceOutline
import com.arcfuel.fasting.ui.theme.TextMuted
import com.arcfuel.fasting.ui.theme.ThorSilver
import com.arcfuel.fasting.ui.theme.VibraniumGold
import kotlin.math.cos
import kotlin.math.sin

private const val CLOCK_HOURS = 24.0

fun FastingStage.accent(): Color = when (this) {
    FastingStage.FED -> ThorSilver
    FastingStage.POST_ABSORPTIVE -> ArcCyan
    FastingStage.FAT_BURNING -> VibraniumGold
    FastingStage.KETOSIS -> IronRed
    FastingStage.AUTOPHAGY -> HulkGreen
}

/**
 * A 24-hour clock ring. Each fasting phase is painted as its own coloured band, the lit
 * arc shows how far into the day the fast has got, and a white tick marks the goal.
 * Past 24 hours the whole ring lights up and pulses green for autophagy.
 */
@Composable
fun PhaseRing(
    elapsedHours: Double,
    goalHours: Int,
    modifier: Modifier = Modifier,
    ringSize: Dp = 280.dp,
    content: @Composable () -> Unit,
) {
    val lit by animateFloatAsState(
        targetValue = (elapsedHours / CLOCK_HOURS).coerceIn(0.0, 1.0).toFloat(),
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "phaseLit",
    )
    val transition = rememberInfiniteTransition(label = "phasePulse")
    val pulse by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "phasePulseValue",
    )
    val currentStage = FastingStage.forElapsedHours(elapsedHours)
    val phaseStops: Array<Pair<Float, Color>> = FastingStage.entries
        .map { (it.startHour / CLOCK_HOURS).toFloat() to it.accent() }
        .toTypedArray()

    Box(modifier = modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val stroke = 12.dp.toPx()
            val inset = stroke + 16.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val radius = arcSize.width / 2f
            val center = this.center

            for (hour in 0 until CLOCK_HOURS.toInt()) {
                val major = hour % 6 == 0
                val outer = radius + stroke / 2f + 4.dp.toPx()
                val length = if (major) 10.dp.toPx() else 5.dp.toPx()
                val angle = clockAngle(hour / CLOCK_HOURS.toFloat())
                drawLine(
                    color = TextMuted.copy(alpha = if (major) 0.8f else 0.35f),
                    start = pointOnRing(center, outer, angle),
                    end = pointOnRing(center, outer + length, angle),
                    strokeWidth = 1.5.dp.toPx(),
                )
            }

            // Hour labels sit inside the band so they never collide with the outer hourly ticks.
            val labelPaint = Paint().apply {
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
                textSize = 10.dp.toPx()
                color = TextMuted.copy(alpha = 0.9f).toArgb()
            }
            val labelRadius = radius - stroke - 10.dp.toPx()
            for (hour in 0 until CLOCK_HOURS.toInt() step 3) {
                val point = pointOnRing(center, labelRadius, clockAngle(hour / CLOCK_HOURS.toFloat()))
                drawContext.canvas.nativeCanvas.drawText(
                    hour.toString(),
                    point.x,
                    point.y + labelPaint.textSize / 3f,
                    labelPaint,
                )
            }

            // Angle 0 must sit at 12 o'clock, so the phase brushes and arcs are drawn in a frame rotated -90 degrees.
            rotate(degrees = -90f, pivot = center) {
                drawArc(
                    color = SpaceOutline.copy(alpha = 0.4f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke),
                )
                FastingStage.entries.forEachIndexed { index, stage ->
                    val start = stage.startHour / CLOCK_HOURS
                    val end = FastingStage.entries.getOrNull(index + 1)?.let { it.startHour / CLOCK_HOURS } ?: 1.0
                    if (end > start) {
                        drawArc(
                            color = stage.accent().copy(alpha = 0.3f),
                            startAngle = (360.0 * start).toFloat(),
                            sweepAngle = (360.0 * (end - start)).toFloat(),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke),
                        )
                    }
                }

                val sweep = 360f * lit
                if (sweep > 0f) {
                    val phaseBrush = Brush.sweepGradient(colorStops = phaseStops)
                    drawArc(
                        brush = phaseBrush,
                        startAngle = 0f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        alpha = 0.25f + 0.2f * pulse,
                        style = Stroke(width = stroke * 2.2f, cap = StrokeCap.Round),
                    )
                    drawArc(
                        brush = phaseBrush,
                        startAngle = 0f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            }

            val goalAngle = clockAngle((goalHours % CLOCK_HOURS.toInt()) / CLOCK_HOURS.toFloat())
            drawLine(
                color = Color.White,
                start = pointOnRing(center, radius - stroke, goalAngle),
                end = pointOnRing(center, radius + stroke, goalAngle),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )

            if (elapsedHours >= CLOCK_HOURS) {
                drawCircle(
                    color = HulkGreen.copy(alpha = 0.15f + 0.35f * pulse),
                    radius = radius,
                    center = center,
                    style = Stroke(width = stroke * 0.6f),
                )
            } else if (lit > 0f) {
                drawCircle(
                    color = currentStage.accent().copy(alpha = 0.3f + 0.4f * pulse),
                    radius = stroke * 1.2f,
                    center = pointOnRing(center, radius, clockAngle(lit)),
                )
                drawCircle(
                    color = Color.White,
                    radius = stroke * 0.5f,
                    center = pointOnRing(center, radius, clockAngle(lit)),
                )
            }
        }
        content()
    }
}

/** Angle in screen degrees for a fraction of the clock, with 0 at 12 o'clock. */
private fun clockAngle(fraction: Float): Float = -90f + 360f * fraction

private fun pointOnRing(center: Offset, radius: Float, angleDegrees: Float): Offset {
    val radians = Math.toRadians(angleDegrees.toDouble())
    return Offset(
        x = center.x + radius * cos(radians).toFloat(),
        y = center.y + radius * sin(radians).toFloat(),
    )
}

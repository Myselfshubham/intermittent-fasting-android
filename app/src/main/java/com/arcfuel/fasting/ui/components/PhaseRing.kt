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
import com.arcfuel.fasting.ui.theme.TextPrimary
import com.arcfuel.fasting.ui.theme.ThorSilver
import com.arcfuel.fasting.ui.theme.VibraniumGold
import kotlin.math.cos
import kotlin.math.sin

private const val CLOCK_HOURS = 24.0

// Layout is authored for a 280 dp ring and scaled to the requested size.
private const val DESIGN_UNITS = 280f

fun FastingStage.accent(): Color = when (this) {
    FastingStage.FED -> ThorSilver
    FastingStage.POST_ABSORPTIVE -> ArcCyan
    FastingStage.FAT_BURNING -> VibraniumGold
    FastingStage.KETOSIS -> IronRed
    FastingStage.AUTOPHAGY -> HulkGreen
}

/**
 * A 24-hour clock. The outer band shows each fasting stage as its own segment (dimmed until
 * reached), hourly ticks cross the band, and the inner track fills with the elapsed time.
 * Past 24 hours the ring lights up and pulses green for autophagy.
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
            val unit = size.minDimension / DESIGN_UNITS
            fun u(value: Float): Float = value * unit
            val center = this.center
            fun topLeftFor(radius: Float) = Offset(center.x - radius, center.y - radius)
            fun sizeFor(radius: Float) = Size(radius * 2f, radius * 2f)

            val trackRadius = u(92f)
            val trackStroke = u(12f)
            val bandRadius = u(124f)
            val bandStroke = u(9f)

            // Angle 0 must sit at 12 o'clock, so arcs are drawn in a frame rotated -90 degrees.
            rotate(degrees = -90f, pivot = center) {
                drawArc(
                    color = SpaceOutline.copy(alpha = 0.45f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeftFor(trackRadius),
                    size = sizeFor(trackRadius),
                    style = Stroke(width = trackStroke),
                )

                val bandGap = 2.5f
                FastingStage.entries.forEachIndexed { index, stage ->
                    val start = stage.startHour
                    if (start < CLOCK_HOURS) {
                        val end = FastingStage.entries.getOrNull(index + 1)?.startHour ?: CLOCK_HOURS
                        drawArc(
                            color = stage.accent().copy(alpha = if (elapsedHours >= start) 1f else 0.25f),
                            startAngle = (360.0 * start / CLOCK_HOURS).toFloat() + bandGap / 2f,
                            sweepAngle = (360.0 * (end - start) / CLOCK_HOURS).toFloat() - bandGap,
                            useCenter = false,
                            topLeft = topLeftFor(bandRadius),
                            size = sizeFor(bandRadius),
                            style = Stroke(width = bandStroke),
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
                        topLeft = topLeftFor(trackRadius),
                        size = sizeFor(trackRadius),
                        alpha = 0.25f + 0.2f * pulse,
                        style = Stroke(width = trackStroke * 2.2f, cap = StrokeCap.Round),
                    )
                    drawArc(
                        brush = phaseBrush,
                        startAngle = 0f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeftFor(trackRadius),
                        size = sizeFor(trackRadius),
                        style = Stroke(width = trackStroke, cap = StrokeCap.Round),
                    )
                }
            }

            for (hour in 0 until CLOCK_HOURS.toInt()) {
                val major = hour % 3 == 0
                val reach = if (major) u(4f) else u(2f)
                val angle = clockAngle(hour / CLOCK_HOURS.toFloat())
                drawLine(
                    color = TextPrimary.copy(alpha = if (major) 0.85f else 0.4f),
                    start = pointOnRing(center, bandRadius - bandStroke / 2f - reach, angle),
                    end = pointOnRing(center, bandRadius + bandStroke / 2f + reach, angle),
                    strokeWidth = if (major) u(1.6f) else u(1f),
                )
            }

            val labelPaint = Paint().apply {
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
                textSize = u(10f)
                color = TextMuted.copy(alpha = 0.95f).toArgb()
            }
            for (hour in 0 until CLOCK_HOURS.toInt() step 3) {
                val point = pointOnRing(center, u(74f), clockAngle(hour / CLOCK_HOURS.toFloat()))
                drawContext.canvas.nativeCanvas.drawText(
                    hour.toString(),
                    point.x,
                    point.y + labelPaint.textSize / 3f,
                    labelPaint,
                )
            }

            val goalAngle = clockAngle((goalHours % CLOCK_HOURS.toInt()) / CLOCK_HOURS.toFloat())
            drawLine(
                color = Color.White,
                start = pointOnRing(center, u(82f), goalAngle),
                end = pointOnRing(center, u(102f), goalAngle),
                strokeWidth = u(3f),
                cap = StrokeCap.Round,
            )

            if (elapsedHours >= CLOCK_HOURS) {
                drawCircle(
                    color = HulkGreen.copy(alpha = 0.15f + 0.35f * pulse),
                    radius = trackRadius,
                    center = center,
                    style = Stroke(width = trackStroke * 1.4f),
                )
            } else if (lit > 0f) {
                val knob = pointOnRing(center, trackRadius, clockAngle(lit))
                drawCircle(
                    color = FastingStage.forElapsedHours(elapsedHours).accent().copy(alpha = 0.3f + 0.4f * pulse),
                    radius = trackStroke * 1.2f,
                    center = knob,
                )
                drawCircle(
                    color = Color.White,
                    radius = trackStroke * 0.5f,
                    center = knob,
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

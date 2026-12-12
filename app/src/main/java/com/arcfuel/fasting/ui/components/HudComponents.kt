package com.arcfuel.fasting.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arcfuel.fasting.domain.FastingStage
import com.arcfuel.fasting.ui.theme.ArcCyan
import com.arcfuel.fasting.ui.theme.CaptainBlue
import com.arcfuel.fasting.ui.theme.SpaceNavy
import com.arcfuel.fasting.ui.theme.SpaceOutline
import com.arcfuel.fasting.ui.theme.TextMuted
import com.arcfuel.fasting.ui.theme.VibraniumGold
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt
import kotlin.random.Random

/** Frosted-glass panel with a soft accent-tinted border. */
@Composable
fun HudCard(
    modifier: Modifier = Modifier,
    accent: Color = ArcCyan,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SpaceNavy.copy(alpha = 0.55f))
            .background(
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.03f))),
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.6f), Color.White.copy(alpha = 0.10f), accent.copy(alpha = 0.22f)),
                ),
                shape = shape,
            )
            .padding(18.dp),
        content = content,
    )
}

/** Springy press-in effect for tappable elements. Place before `clickable` in the chain. */
fun Modifier.pressScale(): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 700f),
        label = "pressScale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                pressed = true
                waitForUpOrCancellation()
                pressed = false
            }
        }
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(ArcCyan, CaptainBlue),
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(18.dp)
    val alpha by animateFloatAsState(if (enabled) 1f else 0.4f, tween(250), label = "buttonAlpha")
    Box(
        modifier = modifier
            .alpha(alpha)
            .pressScale()
            .clip(shape)
            .background(Brush.horizontalGradient(colors))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = Color.Black,
        )
    }
}

/**
 * Arc reactor style dial: a sweeping progress arc with a glow, a slowly rotating
 * dashed outer ring and a breathing core. Center content is supplied by the caller.
 */
@Composable
fun ArcReactorDial(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 260.dp,
    accent: Color = ArcCyan,
    content: @Composable () -> Unit,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "dialProgress",
    )
    val transition = rememberInfiniteTransition(label = "reactor")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart),
        label = "spin",
    )
    val breathe by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe",
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = 16.dp.toPx()
            val inset = stroke
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            drawCircle(
                color = accent.copy(alpha = 0.06f + 0.06f * breathe),
                radius = this.size.minDimension / 2,
            )

            rotate(spin, pivot = center) {
                drawCircle(
                    color = accent.copy(alpha = 0.25f),
                    radius = this@Canvas.size.minDimension / 2 - 4.dp.toPx(),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 14f)),
                    ),
                )
            }

            drawArc(
                color = SpaceOutline,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            val sweep = 360f * animatedProgress
            if (sweep > 0f) {
                drawArc(
                    color = accent.copy(alpha = 0.25f + 0.2f * breathe),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke * 2.2f, cap = StrokeCap.Round),
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(accent, VibraniumGold, accent)),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

/** Animated horizontal bar with a live fraction. Values are displayed by the caller. */
@Composable
fun MacroBar(
    label: String,
    valueText: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "macroBar",
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = color)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = TextMuted)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(SpaceOutline.copy(alpha = 0.5f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.55f), color))),
            )
        }
    }
}

/** Number that counts up/down smoothly whenever [value] changes. */
@Composable
fun CountUpText(
    value: Double,
    modifier: Modifier = Modifier,
    suffix: String = "",
    color: Color = Color.Unspecified,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.displayLarge,
) {
    val animated by animateFloatAsState(
        targetValue = value.toFloat(),
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "countUp",
    )
    Text(
        text = "${animated.roundToInt()}$suffix",
        modifier = modifier,
        style = style,
        color = color,
        textAlign = TextAlign.Center,
    )
}

/** Five-segment timeline of fasting stages; the current stage pulses. */
@Composable
fun StageTimeline(
    current: FastingStage,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "stagePulse")
    val pulse by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "stagePulseValue",
    )
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FastingStage.entries.forEach { stage ->
            val reached = stage.ordinal <= current.ordinal
            val isCurrent = stage == current
            val segmentColor = when {
                isCurrent -> VibraniumGold
                reached -> ArcCyan
                else -> SpaceOutline
            }
            val segmentAlpha by animateFloatAsState(
                targetValue = if (isCurrent) pulse else if (reached) 0.85f else 0.4f,
                animationSpec = tween(400),
                label = "segmentAlpha",
            )
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(segmentColor.copy(alpha = segmentAlpha)),
                )
                Text(
                    text = stage.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reached) segmentColor else TextMuted,
                    modifier = Modifier.padding(top = 6.dp),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                )
                Text(
                    text = stage.rangeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

/** One-shot particle burst. Each time [trigger] changes to a new value, particles fly out. */
@Composable
fun GoalBurst(
    trigger: Int,
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(ArcCyan, VibraniumGold, Color.White),
) {
    val particles = remember {
        val random = Random(7)
        List(36) {
            Triple(
                random.nextDouble(0.0, 2 * Math.PI).toFloat(),
                random.nextFloat() * 0.6f + 0.6f,
                random.nextInt(colors.size),
            )
        }
    }
    val burst = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(1400, easing = FastOutSlowInEasing))
        }
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        val t = burst.value
        if (t in 0f..0.999f && trigger > 0) {
            val maxRadius = size.minDimension * 0.5f
            val origin = center
            particles.forEach { (angle, speed, colorIndex) ->
                val radius = maxRadius * speed * t
                val point = Offset(
                    origin.x + cos(angle) * radius,
                    origin.y + sin(angle) * radius,
                )
                drawCircle(
                    color = colors[colorIndex].copy(alpha = 1f - t),
                    radius = 5.dp.toPx() * (1f - t * 0.5f),
                    center = point,
                )
            }
        }
    }
}

/** Small section heading in the HUD style, e.g. "// FAST PROTOCOL". */
@Composable
fun HudSectionTitle(text: String, modifier: Modifier = Modifier, color: Color = ArcCyan) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(width = 14.dp, height = 2.dp).background(color))
        Text(
            text = "  ${text.uppercase()}",
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}

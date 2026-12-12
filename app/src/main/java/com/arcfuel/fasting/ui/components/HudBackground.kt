package com.arcfuel.fasting.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.arcfuel.fasting.ui.theme.ArcCyan
import com.arcfuel.fasting.ui.theme.SpaceBlack
import com.arcfuel.fasting.ui.theme.SpaceNavy
import kotlin.random.Random

/** Full-screen starfield with twinkling stars and a faint cyan glow behind the content. */
@Composable
fun HudBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "starfield")
    val twinkle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Reverse),
        label = "twinkle",
    )
    val stars = remember {
        val random = Random(42)
        List(70) { Triple(random.nextFloat(), random.nextFloat(), random.nextFloat()) }
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(SpaceBlack, SpaceNavy, SpaceBlack)))
        drawRect(
            Brush.radialGradient(
                colors = listOf(ArcCyan.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.12f),
                radius = size.minDimension * 0.7f,
            ),
        )
        stars.forEachIndexed { index, (x, y, brightness) ->
            val phase = if (index % 2 == 0) twinkle else 1f - twinkle
            drawCircle(
                color = ArcCyan.copy(alpha = 0.15f + 0.6f * phase * brightness),
                radius = (0.8f + brightness * 1.6f).dp.toPx(),
                center = Offset(x * size.width, y * size.height),
            )
        }
    }
}

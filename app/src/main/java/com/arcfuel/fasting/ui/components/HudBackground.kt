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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.arcfuel.fasting.ui.theme.ArcCyan
import com.arcfuel.fasting.ui.theme.FatColor
import com.arcfuel.fasting.ui.theme.HulkGreen
import com.arcfuel.fasting.ui.theme.SpaceBlack
import com.arcfuel.fasting.ui.theme.SpaceNavy
import kotlin.math.cos
import kotlin.math.sin

/** Full-screen glass backdrop: a deep gradient with three slowly drifting colour glows. */
@Composable
fun HudBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "glassDrift")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse),
        label = "glassDriftValue",
    )
    val angle = drift * 2f * Math.PI.toFloat()

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(SpaceBlack, SpaceNavy, SpaceBlack)))

        val blobs = listOf(
            Triple(ArcCyan, 0.22f, Offset(0.25f + 0.08f * cos(angle), 0.18f + 0.05f * sin(angle))),
            Triple(FatColor, 0.16f, Offset(0.85f + 0.06f * sin(angle), 0.55f + 0.07f * cos(angle))),
            Triple(HulkGreen, 0.12f, Offset(0.35f + 0.07f * cos(angle + 2f), 0.90f + 0.04f * sin(angle))),
        )
        blobs.forEach { (color, alpha, anchor) ->
            drawRect(
                Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                    center = Offset(size.width * anchor.x, size.height * anchor.y),
                    radius = size.minDimension * 0.6f,
                ),
            )
        }
    }
}

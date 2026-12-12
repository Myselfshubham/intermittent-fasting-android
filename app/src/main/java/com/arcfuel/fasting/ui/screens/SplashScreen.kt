package com.arcfuel.fasting.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.arcfuel.fasting.R
import com.arcfuel.fasting.ui.theme.ArcCyan
import com.arcfuel.fasting.ui.theme.SpaceBlack
import com.arcfuel.fasting.ui.theme.TextMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val HOLD_AFTER_REVEAL_MILLIS = 300L

/** A short intro: the mark fades and grows in, the name follows, then the app takes over. */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val markAlpha = remember { Animatable(0f) }
    val markScale = remember { Animatable(0.88f) }
    val nameAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { markAlpha.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        markScale.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
        nameAlpha.animateTo(1f, tween(400))
        delay(HOLD_AFTER_REVEAL_MILLIS)
        onFinished()
    }

    Box(
        modifier = Modifier.fillMaxSize().background(SpaceBlack),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = "Fasting logo",
                modifier = Modifier
                    .size(156.dp)
                    .graphicsLayer {
                        alpha = markAlpha.value
                        scaleX = markScale.value
                        scaleY = markScale.value
                    },
            )
            Text(
                "Fasting",
                style = MaterialTheme.typography.displaySmall,
                color = ArcCyan,
                modifier = Modifier.graphicsLayer { alpha = nameAlpha.value },
            )
            Text(
                "INTERMITTENT FASTING TRACKER",
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
                modifier = Modifier.graphicsLayer { alpha = nameAlpha.value },
            )
        }
    }
}

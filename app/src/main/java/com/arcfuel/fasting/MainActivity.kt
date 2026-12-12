package com.arcfuel.fasting

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.arcfuel.fasting.ui.components.HudBackground
import com.arcfuel.fasting.ui.screens.DiaryScreen
import com.arcfuel.fasting.ui.screens.FastingScreen
import com.arcfuel.fasting.ui.screens.FoodsScreen
import com.arcfuel.fasting.ui.screens.SplashScreen
import com.arcfuel.fasting.ui.theme.ArcCyan
import com.arcfuel.fasting.ui.theme.ArcFuelTheme
import com.arcfuel.fasting.ui.theme.SpaceNavy
import com.arcfuel.fasting.ui.theme.SpaceSurfaceHigh
import com.arcfuel.fasting.ui.theme.TextMuted

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ArcFuelTheme {
                ArcFuelRoot()
            }
        }
    }
}

private enum class Destination(val label: String, val icon: ImageVector) {
    FAST("Fast", Icons.Filled.Bolt),
    DIARY("Diary", Icons.AutoMirrored.Filled.MenuBook),
    FOODS("Foods", Icons.Filled.Restaurant),
}

private const val TAB_ANIMATION_MILLIS = 350

@Composable
private fun ArcFuelRoot() {
    var splashDone by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        HudBackground(modifier = Modifier.fillMaxSize())

        AnimatedVisibility(
            visible = !splashDone,
            modifier = Modifier.fillMaxSize(),
            exit = fadeOut(tween(450)) + scaleOut(targetScale = 1.2f, animationSpec = tween(450)),
        ) {
            SplashScreen(onFinished = { splashDone = true })
        }

        AnimatedVisibility(
            visible = splashDone,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(600)) + slideInVertically(tween(600)) { it / 8 },
        ) {
            ArcFuelScaffold()
        }
    }
}

@Composable
private fun ArcFuelScaffold() {
    var current by rememberSaveable { mutableStateOf(Destination.FAST) }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            NavigationBar(containerColor = SpaceNavy) {
                Destination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = destination == current,
                        onClick = { current = destination },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ArcCyan,
                            selectedTextColor = ArcCyan,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted,
                            indicatorColor = SpaceSurfaceHigh,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        AnimatedContent(
            targetState = current,
            modifier = Modifier.padding(innerPadding),
            transitionSpec = {
                val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (slideInHorizontally(tween(TAB_ANIMATION_MILLIS)) { fullWidth -> direction * fullWidth / 4 } +
                    fadeIn(tween(TAB_ANIMATION_MILLIS))) togetherWith
                    (slideOutHorizontally(tween(TAB_ANIMATION_MILLIS)) { fullWidth -> -direction * fullWidth / 4 } +
                        fadeOut(tween(TAB_ANIMATION_MILLIS / 2)))
            },
            label = "tabs",
        ) { destination ->
            when (destination) {
                Destination.FAST -> FastingScreen()
                Destination.DIARY -> DiaryScreen(onOpenFoods = { current = Destination.FOODS })
                Destination.FOODS -> FoodsScreen()
            }
        }
    }
}

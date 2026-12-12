package com.arcfuel.fasting.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Typography
import com.arcfuel.fasting.R

/** Orbitron (SIL OFL) - sci-fi HUD face used for numbers and labels. Variable weight, API 26+. */
@OptIn(ExperimentalTextApi::class)
private val OrbitronFamily = FontFamily(
    Font(
        resId = R.font.orbitron_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.orbitron_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
    Font(
        resId = R.font.orbitron_variable,
        weight = FontWeight.Black,
        variationSettings = FontVariation.Settings(FontVariation.weight(900)),
    ),
)

/** Bebas Neue (SIL OFL) - condensed, bold poster lettering for titles. */
private val PosterFamily = FontFamily(Font(R.font.bebas_neue, FontWeight.Normal))

private val ColorScheme = darkColorScheme(
    primary = ArcCyan,
    onPrimary = SpaceBlack,
    secondary = IronRed,
    onSecondary = TextPrimary,
    tertiary = VibraniumGold,
    onTertiary = SpaceBlack,
    background = SpaceBlack,
    onBackground = TextPrimary,
    surface = SpaceNavy,
    onSurface = TextPrimary,
    surfaceVariant = SpaceSurfaceHigh,
    onSurfaceVariant = TextMuted,
    outline = SpaceOutline,
    error = IronRed,
)

val HudTypography = Typography(
    displayLarge = TextStyle(fontFamily = OrbitronFamily, fontWeight = FontWeight.Bold, fontSize = 52.sp, letterSpacing = 1.sp),
    displaySmall = TextStyle(fontFamily = OrbitronFamily, fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = 1.sp),
    headlineMedium = TextStyle(fontFamily = PosterFamily, fontWeight = FontWeight.Normal, fontSize = 40.sp, letterSpacing = 3.sp),
    titleLarge = TextStyle(fontFamily = PosterFamily, fontWeight = FontWeight.Normal, fontSize = 26.sp, letterSpacing = 2.sp),
    titleMedium = TextStyle(fontFamily = OrbitronFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 1.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = OrbitronFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 1.5.sp),
    labelMedium = TextStyle(fontFamily = OrbitronFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp, letterSpacing = 1.5.sp),
    labelSmall = TextStyle(fontFamily = OrbitronFamily, fontWeight = FontWeight.Normal, fontSize = 9.sp, letterSpacing = 1.sp),
)

@Composable
fun ArcFuelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ColorScheme,
        typography = HudTypography,
        content = content,
    )
}

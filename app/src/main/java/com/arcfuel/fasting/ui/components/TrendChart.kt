package com.arcfuel.fasting.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.arcfuel.fasting.domain.DayTrend
import com.arcfuel.fasting.domain.TrendMode
import com.arcfuel.fasting.domain.TrendRange
import com.arcfuel.fasting.domain.TrendSummary
import com.arcfuel.fasting.ui.theme.ArcCyan
import com.arcfuel.fasting.ui.theme.HulkGreen
import com.arcfuel.fasting.ui.theme.IronRed
import com.arcfuel.fasting.ui.theme.SpaceNavy
import com.arcfuel.fasting.ui.theme.SpaceOutline
import com.arcfuel.fasting.ui.theme.TextMuted
import com.arcfuel.fasting.ui.theme.TextPrimary
import com.arcfuel.fasting.ui.theme.VibraniumGold
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private val BarAreaHeight = 140.dp
private val BarGap = 2.dp
private val DetailDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())

/** Bars of fasting length or calories per day, with a dashed goal line and a check on goal days. */
@Composable
fun TrendChart(
    days: List<DayTrend>,
    fastGoalHours: Int,
    calorieGoal: Double,
    modifier: Modifier = Modifier,
) {
    var mode by rememberSaveable { mutableStateOf(TrendMode.FASTING) }
    var range by rememberSaveable { mutableStateOf(TrendRange.WEEK) }
    val accent = if (mode == TrendMode.FASTING) ArcCyan else VibraniumGold
    val summary = TrendSummary.of(days.takeLast(range.days), mode, fastGoalHours, calorieGoal)

    HudCard(modifier = modifier, accent = accent) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SegmentedControl(
                options = listOf(TrendMode.FASTING to "Fasting", TrendMode.NUTRITION to "Calories"),
                selected = mode,
                accent = accent,
                onSelect = { mode = it },
            )
            SegmentedControl(
                options = listOf(TrendRange.WEEK to "7D", TrendRange.MONTH to "30D"),
                selected = range,
                accent = accent,
                onSelect = { range = it },
            )
        }
        Spacer(Modifier.height(16.dp))
        AnimatedContent(
            targetState = mode to range,
            transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(150)) },
            label = "trendChart",
        ) { (chartMode, chartRange) ->
            TrendBars(
                days = days.takeLast(chartRange.days),
                mode = chartMode,
                range = chartRange,
                fastGoalHours = fastGoalHours,
                calorieGoal = calorieGoal,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = summaryText(summary, mode, fastGoalHours),
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted,
        )
    }
}

@Composable
private fun <T> SegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    accent: Color,
    onSelect: (T) -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(SpaceNavy.copy(alpha = 0.6f))
            .border(1.dp, SpaceOutline.copy(alpha = 0.6f), shape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val fill by animateColorAsState(
                targetValue = if (isSelected) accent.copy(alpha = 0.22f) else Color.Transparent,
                animationSpec = tween(250),
                label = "segmentFill",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) accent else TextMuted,
                animationSpec = tween(250),
                label = "segmentText",
            )
            Box(
                modifier = Modifier
                    .pressScale()
                    .clip(shape)
                    .background(fill)
                    .clickable { onSelect(value) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(text = label, style = MaterialTheme.typography.labelMedium, color = textColor)
            }
        }
    }
}

@Composable
private fun TrendBars(
    days: List<DayTrend>,
    mode: TrendMode,
    range: TrendRange,
    fastGoalHours: Int,
    calorieGoal: Double,
) {
    val goal = if (mode == TrendMode.FASTING) fastGoalHours.toDouble() else calorieGoal
    val peak = days.mapNotNull { it.valueFor(mode) }.maxOrNull() ?: 0.0
    val scale = maxOf(goal, peak, 1.0) * 1.15
    val goalFraction by animateFloatAsState(
        targetValue = (goal / scale).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "goalLine",
    )
    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().height(BarAreaHeight)) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(BarGap)) {
                days.forEachIndexed { index, day ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { selectedIndex = if (selectedIndex == index) null else index },
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        TrendBar(
                            index = index,
                            fraction = ((day.valueFor(mode) ?: 0.0) / scale).toFloat().coerceIn(0f, 1f),
                            color = barColor(day, mode, fastGoalHours, calorieGoal),
                            highlighted = selectedIndex == index,
                        )
                    }
                }
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val y = size.height * (1f - goalFraction)
                drawLine(
                    color = VibraniumGold.copy(alpha = 0.85f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BarGap)) {
            days.forEachIndexed { index, day ->
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(12.dp), contentAlignment = Alignment.Center) {
                        if (day.metGoal(mode, fastGoalHours, calorieGoal)) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Goal met",
                                tint = HulkGreen,
                                modifier = Modifier.size(10.dp),
                            )
                        }
                    }
                    Text(
                        text = dayLabel(day, index, range),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (index == selectedIndex) TextPrimary else TextMuted,
                        textAlign = TextAlign.Center,
                        softWrap = false,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        val selectedDay = selectedIndex?.let { days.getOrNull(it) }
        Text(
            text = selectedDay?.let { detailText(it, mode) } ?: "Tap a day for details",
            style = MaterialTheme.typography.labelMedium,
            color = if (selectedDay != null) TextPrimary else TextMuted,
        )
    }
}

@Composable
private fun TrendBar(index: Int, fraction: Float, color: Color, highlighted: Boolean) {
    var grown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { grown = true }
    val height by animateFloatAsState(
        targetValue = if (grown) fraction else 0f,
        animationSpec = tween(durationMillis = 600, delayMillis = index * 25, easing = FastOutSlowInEasing),
        label = "trendBarHeight",
    )
    val alpha by animateFloatAsState(
        targetValue = if (highlighted) 1f else 0.8f,
        animationSpec = tween(200),
        label = "trendBarAlpha",
    )
    Box(
        modifier = Modifier
            .fillMaxWidth(0.7f)
            .fillMaxHeight(height.coerceIn(0f, 1f))
            .clip(RoundedCornerShape(50))
            .background(Brush.verticalGradient(listOf(color.copy(alpha = alpha), color.copy(alpha = 0.3f * alpha)))),
    )
}

private fun barColor(day: DayTrend, mode: TrendMode, fastGoalHours: Int, calorieGoal: Double): Color = when {
    day.valueFor(mode) == null -> Color.Transparent
    day.metGoal(mode, fastGoalHours, calorieGoal) -> HulkGreen
    mode == TrendMode.FASTING -> ArcCyan
    else -> IronRed
}

private fun dayLabel(day: DayTrend, index: Int, range: TrendRange): String = when {
    range == TrendRange.WEEK -> day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
    index % 5 == 4 -> day.date.dayOfMonth.toString()
    else -> ""
}

private fun detailText(day: DayTrend, mode: TrendMode): String {
    val date = DetailDate.format(day.date)
    return when (mode) {
        TrendMode.FASTING -> day.fastHours
            ?.let { "$date · longest fast ${oneDecimal(it)} h" }
            ?: "$date · no completed fast"
        TrendMode.NUTRITION -> day.macros
            ?.let {
                "$date · ${it.calories.roundToInt()} kcal · P ${oneDecimal(it.protein)} g · " +
                    "C ${oneDecimal(it.carbs)} g · F ${oneDecimal(it.fat)} g"
            }
            ?: "$date · nothing logged"
    }
}

private fun summaryText(summary: TrendSummary, mode: TrendMode, fastGoalHours: Int): String {
    val average = summary.average
    if (summary.recordedDays == 0 || average == null) {
        return if (mode == TrendMode.FASTING) "No completed fasts in this window yet" else "Log food to see calories here"
    }
    return when (mode) {
        TrendMode.FASTING ->
            "${summary.goalMetDays} of ${summary.recordedDays} days reached $fastGoalHours h · avg ${oneDecimal(average)} h"
        TrendMode.NUTRITION ->
            "${summary.goalMetDays} of ${summary.recordedDays} logged days under goal · avg ${average.roundToInt()} kcal"
    }
}

private fun oneDecimal(value: Double): String = String.format(Locale.US, "%.1f", value)

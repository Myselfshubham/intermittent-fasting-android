package com.arcfuel.fasting.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arcfuel.fasting.domain.FastSession
import com.arcfuel.fasting.domain.FastingCalculator
import com.arcfuel.fasting.domain.FastingPreset
import com.arcfuel.fasting.domain.FastingStage
import com.arcfuel.fasting.domain.FastingStats
import com.arcfuel.fasting.domain.STREAK_MIN_HOURS
import com.arcfuel.fasting.ui.components.FastTimesDialog
import com.arcfuel.fasting.ui.components.FastTimesMode
import com.arcfuel.fasting.ui.components.GoalBurst
import com.arcfuel.fasting.ui.components.GradientButton
import com.arcfuel.fasting.ui.components.HudCard
import com.arcfuel.fasting.ui.components.HudSectionTitle
import com.arcfuel.fasting.ui.components.PhaseRing
import com.arcfuel.fasting.ui.components.StageTimeline
import com.arcfuel.fasting.ui.components.StreakCalendar
import com.arcfuel.fasting.ui.components.TrendChart
import com.arcfuel.fasting.ui.components.accent
import com.arcfuel.fasting.ui.components.pressScale
import com.arcfuel.fasting.ui.formatDateTime
import com.arcfuel.fasting.ui.formatHms
import com.arcfuel.fasting.ui.formatHoursMinutes
import com.arcfuel.fasting.ui.theme.ArcCyan
import com.arcfuel.fasting.ui.theme.HulkGreen
import com.arcfuel.fasting.ui.theme.IronRed
import com.arcfuel.fasting.ui.theme.SpaceNavy
import com.arcfuel.fasting.ui.theme.SpaceOutline
import com.arcfuel.fasting.ui.theme.TextMuted
import com.arcfuel.fasting.ui.theme.TextPrimary
import com.arcfuel.fasting.ui.theme.VibraniumGold

private const val CUSTOM_CHIP = -1

@Composable
fun FastingScreen(viewModel: FastingViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val trendsViewModel: TrendsViewModel = viewModel()
    val trends by trendsViewModel.state.collectAsStateWithLifecycle()
    var showEndConfirm by remember { mutableStateOf(false) }
    var pendingStartMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var showStartPicker by remember { mutableStateOf(false) }
    var correctingStart by remember { mutableStateOf(false) }
    var editingFast by remember { mutableStateOf<FastSession?>(null) }
    val active = state.activeFast
    val isCustom = FastingPreset.fromHours(state.selectedHours) == null
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (active == null) {
            ProtocolPicker(
                selectedHours = state.selectedHours,
                isCustom = isCustom,
                onSelect = { viewModel.selectHours(it) },
            )
            IdleDial(
                hours = state.selectedHours,
                startMillis = pendingStartMillis,
                onEditStart = { showStartPicker = true },
                onResetStart = { pendingStartMillis = null },
                onStart = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    viewModel.startFast(state.selectedHours, pendingStartMillis ?: System.currentTimeMillis())
                    pendingStartMillis = null
                },
            )
        } else {
            ActiveFast(
                session = active,
                nowMillis = state.nowMillis,
                onEditStart = { correctingStart = true },
                onEndRequested = { showEndConfirm = true },
            )
        }

        StatsRow(state.stats, state.currentStreak)
        HudSectionTitle("Streak")
        StreakCalendar(completedDays = state.completedDays, today = state.today, accent = HulkGreen)
        Text(
            "A tick marks a day with a finished fast longer than ${STREAK_MIN_HOURS.toInt()}h. Best streak: ${state.bestStreak} days.",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
        )
        HudSectionTitle("Progress")
        TrendChart(
            days = trends.days,
            fastGoalHours = trends.fastGoalHours,
            calorieGoal = trends.goals.calories,
        )
        FastHistory(state.history, state.nowMillis, onEdit = { editingFast = it })
        Spacer(Modifier.height(24.dp))
    }

    if (showStartPicker) {
        FastTimesDialog(
            title = "START TIME",
            confirmLabel = "SET",
            mode = FastTimesMode.SET_START,
            initialStartMillis = pendingStartMillis ?: System.currentTimeMillis(),
            initialEndMillis = null,
            onConfirm = { startedAt, _ ->
                pendingStartMillis = startedAt
                showStartPicker = false
            },
            onDismiss = { showStartPicker = false },
        )
    }

    if (correctingStart && active != null) {
        FastTimesDialog(
            title = "CORRECT START",
            confirmLabel = "SAVE",
            mode = FastTimesMode.SET_START,
            initialStartMillis = active.startedAtMillis,
            initialEndMillis = null,
            onConfirm = { startedAt, _ ->
                viewModel.updateFastTimes(active, startedAt, null)
                correctingStart = false
            },
            onDismiss = { correctingStart = false },
        )
    }

    if (showEndConfirm && active != null) {
        FastTimesDialog(
            title = "END FAST?",
            confirmLabel = "END",
            confirmColor = IronRed,
            dismissLabel = "KEEP GOING",
            mode = FastTimesMode.END_RUNNING,
            initialStartMillis = active.startedAtMillis,
            initialEndMillis = null,
            onConfirm = { _, endedAt ->
                viewModel.endFast(active, endedAt ?: System.currentTimeMillis())
                showEndConfirm = false
            },
            onDismiss = { showEndConfirm = false },
        )
    }

    editingFast?.let { session ->
        FastTimesDialog(
            title = "EDIT FAST",
            confirmLabel = "SAVE",
            mode = FastTimesMode.EDIT_COMPLETED,
            initialStartMillis = session.startedAtMillis,
            initialEndMillis = session.endedAtMillis,
            onConfirm = { startedAt, endedAt ->
                viewModel.updateFastTimes(session, startedAt, endedAt)
                editingFast = null
            },
            onDismiss = { editingFast = null },
        )
    }
}

@Composable
private fun ProtocolPicker(
    selectedHours: Int,
    isCustom: Boolean,
    onSelect: (Int) -> Unit,
) {
    HudSectionTitle("Fasting protocol")
    val presets = FastingPreset.entries
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(presets) { preset ->
            ProtocolChip(
                label = preset.label,
                sublabel = "${preset.hours}h",
                selected = !isCustom && selectedHours == preset.hours,
                onClick = { onSelect(preset.hours) },
            )
        }
        item {
            ProtocolChip(
                label = "CUSTOM",
                sublabel = "1–72h",
                selected = isCustom,
                onClick = { onSelect(if (isCustom) selectedHours else DEFAULT_CUSTOM_HOURS) },
            )
        }
    }

    AnimatedVisibility(
        visible = isCustom,
        enter = fadeIn(tween(300)) + expandVertically(tween(300)),
        exit = fadeOut(tween(200)) + shrinkVertically(tween(200)),
    ) {
        HudCard(accent = VibraniumGold) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("CUSTOM FAST", style = MaterialTheme.typography.labelMedium, color = VibraniumGold)
                Spacer(Modifier.weight(1f))
                Text("$selectedHours h", style = MaterialTheme.typography.titleLarge, color = VibraniumGold)
            }
            Slider(
                value = selectedHours.toFloat(),
                onValueChange = { onSelect(it.toInt()) },
                valueRange = FastingCalculator.MIN_CUSTOM_HOURS.toFloat()..FastingCalculator.MAX_CUSTOM_HOURS.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = VibraniumGold,
                    activeTrackColor = VibraniumGold,
                    inactiveTrackColor = SpaceOutline,
                ),
            )
        }
    }
}

private const val DEFAULT_CUSTOM_HOURS = 24

@Composable
private fun ProtocolChip(
    label: String,
    sublabel: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val background by animateColorAsState(
        targetValue = if (selected) ArcCyan else SpaceNavy,
        animationSpec = tween(350),
        label = "chipBg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.Black else TextPrimary,
        animationSpec = tween(350),
        label = "chipText",
    )
    Column(
        modifier = Modifier
            .pressScale()
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .border(1.dp, ArcCyan.copy(alpha = if (selected) 0f else 0.5f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = textColor)
        Text(sublabel, style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.8f))
    }
}

@Composable
private fun IdleDial(
    hours: Int,
    startMillis: Long?,
    onEditStart: () -> Unit,
    onResetStart: () -> Unit,
    onStart: () -> Unit,
) {
    val eatingWindow = FastingCalculator.eatingWindowHours(hours)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PhaseRing(elapsedHours = 0.0, goalHours = hours) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("READY", style = MaterialTheme.typography.labelMedium, color = ArcCyan)
                Text("${hours}h", style = MaterialTheme.typography.displayLarge, color = TextPrimary)
                Text("FAST", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }
        StartTimeRow(startMillis = startMillis, onEdit = onEditStart, onReset = onResetStart)
        Text(
            "Eating window: ${eatingWindow}h",
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted,
        )
        GradientButton(
            text = "START FAST",
            onClick = onStart,
            colors = listOf(ArcCyan, VibraniumGold),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StartTimeRow(startMillis: Long?, onEdit: () -> Unit, onReset: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = if (startMillis == null) "Starts now" else "Starts ${formatDateTime(startMillis)}",
            style = MaterialTheme.typography.labelMedium,
            color = if (startMillis == null) TextMuted else VibraniumGold,
        )
        TextButton(onClick = onEdit) {
            Text(if (startMillis == null) "SET TIME" else "CHANGE", style = MaterialTheme.typography.labelSmall, color = ArcCyan)
        }
        if (startMillis != null) {
            TextButton(onClick = onReset) {
                Text("NOW", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }
    }
}

@Composable
private fun ActiveFast(
    session: FastSession,
    nowMillis: Long,
    onEditStart: () -> Unit,
    onEndRequested: () -> Unit,
) {
    val elapsedMillis = session.elapsedMillis(nowMillis)
    val elapsedHours = FastingCalculator.elapsedHours(session, nowMillis)
    val stage = FastingStage.forElapsedHours(elapsedHours)
    val reached = session.reachedGoal(nowMillis)
    val remaining = FastingCalculator.remainingMillis(session, nowMillis)

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(contentAlignment = Alignment.Center) {
            PhaseRing(
                elapsedHours = elapsedHours,
                goalHours = session.targetHours,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (reached) "GOAL MET" else "FASTING",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (reached) HulkGreen else ArcCyan,
                    )
                    Text(
                        formatHms(elapsedMillis),
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        "of ${session.targetHours}h goal",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
            }
            GoalBurst(trigger = if (reached) 1 else 0)
        }

        HudCard(accent = stage.accent()) {
            Text(stage.title.uppercase(), style = MaterialTheme.typography.titleLarge, color = stage.accent())
            Spacer(Modifier.height(4.dp))
            Text(stage.description, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            Spacer(Modifier.height(16.dp))
            StageTimeline(current = stage)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoTile(
                label = if (reached) "STATUS" else "GOAL IN",
                value = if (reached) "COMPLETE" else formatHoursMinutes(remaining),
                accent = if (reached) HulkGreen else ArcCyan,
                modifier = Modifier.weight(1f),
            )
            InfoTile(
                label = "STARTED",
                value = formatDateTime(session.startedAtMillis).substringAfter(" · "),
                accent = VibraniumGold,
                modifier = Modifier.weight(1f),
                onClick = onEditStart,
            )
        }

        GradientButton(
            text = "END FAST",
            onClick = onEndRequested,
            colors = listOf(IronRed, VibraniumGold),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun InfoTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    HudCard(modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier, accent = accent) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
        Spacer(Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
    }
}

@Composable
private fun StatsRow(stats: FastingStats, streak: Int) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile("STREAK", "${streak}d", HulkGreen, Modifier.weight(1f))
        StatTile("FASTS", stats.totalFasts.toString(), ArcCyan, Modifier.weight(1f))
        StatTile("GOALS HIT", stats.goalsReached.toString(), VibraniumGold, Modifier.weight(1f))
        StatTile(
            "LONGEST",
            String.format(java.util.Locale.US, "%.0fh", stats.longestFastHours),
            IronRed,
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    HudCard(modifier = modifier, accent = accent) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}

@Composable
private fun FastHistory(history: List<FastSession>, nowMillis: Long, onEdit: (FastSession) -> Unit) {
    HudSectionTitle("Fast log")
    if (history.isEmpty()) {
        HudCard(accent = SpaceOutline) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.History, contentDescription = null, tint = TextMuted)
                Spacer(Modifier.width(10.dp))
                Text(
                    "No fasts logged yet. Start your first one above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
            }
        }
        return
    }
    history.forEachIndexed { index, session ->
        var visible by remember(session.id) { mutableStateOf(false) }
        LaunchedEffect(session.id) { visible = true }
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(400, delayMillis = (index * 60).coerceAtMost(600))),
        ) {
            FastHistoryRow(session, nowMillis, onEdit)
        }
    }
}

@Composable
private fun FastHistoryRow(session: FastSession, nowMillis: Long, onEdit: (FastSession) -> Unit) {
    val goalMet = session.reachedGoal(nowMillis)
    val accent = if (goalMet) HulkGreen else IronRed
    HudCard(modifier = Modifier.clickable { onEdit(session) }, accent = accent) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(
                imageVector = if (goalMet) Icons.Filled.EmojiEvents else Icons.Filled.Stop,
                contentDescription = null,
                tint = accent,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    formatDateTime(session.startedAtMillis),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                )
                Text(
                    "${formatHoursMinutes(session.elapsedMillis(nowMillis))} of ${session.targetHours}h",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
            Text(
                if (goalMet) "GOAL MET" else "ENDED EARLY",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
            )
        }
    }
}

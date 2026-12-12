package com.arcfuel.fasting.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arcfuel.fasting.data.DailyGoals
import com.arcfuel.fasting.data.DiaryEntry
import com.arcfuel.fasting.data.Food
import com.arcfuel.fasting.domain.Macros
import com.arcfuel.fasting.domain.NutritionCalculator
import com.arcfuel.fasting.domain.NutritionInputParser
import com.arcfuel.fasting.ui.components.ArcReactorDial
import com.arcfuel.fasting.ui.components.CountUpText
import com.arcfuel.fasting.ui.components.DayPickerDialog
import com.arcfuel.fasting.ui.components.DayStepper
import com.arcfuel.fasting.ui.components.GradientButton
import com.arcfuel.fasting.ui.components.HudCard
import com.arcfuel.fasting.ui.components.HudSectionTitle
import com.arcfuel.fasting.ui.components.MacroBar
import com.arcfuel.fasting.ui.components.pressScale
import com.arcfuel.fasting.ui.formatGrams
import com.arcfuel.fasting.ui.theme.ArcCyan
import com.arcfuel.fasting.ui.theme.CaloriesColor
import com.arcfuel.fasting.ui.theme.CaptainBlue
import com.arcfuel.fasting.ui.theme.CarbsColor
import com.arcfuel.fasting.ui.theme.FatColor
import com.arcfuel.fasting.ui.theme.IronRed
import com.arcfuel.fasting.ui.theme.ProteinColor
import com.arcfuel.fasting.ui.theme.SpaceNavy
import com.arcfuel.fasting.ui.theme.SpaceOutline
import com.arcfuel.fasting.ui.theme.TextMuted
import com.arcfuel.fasting.ui.theme.TextPrimary
import com.arcfuel.fasting.ui.theme.VibraniumGold
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val QUICK_GRAMS = listOf(50, 100, 150, 200)

@Composable
fun DiaryScreen(
    onOpenFoods: () -> Unit,
    viewModel: DiaryViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    var showGoals by remember { mutableStateOf(false) }
    var showDayPicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("FUEL LOG", style = MaterialTheme.typography.headlineMedium, color = ArcCyan)
                    Text("MACRO TRACKING", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
                IconButton(onClick = { showGoals = true }) {
                    Icon(Icons.Filled.Tune, contentDescription = "Edit goals", tint = VibraniumGold)
                }
            }
        }

        item(key = "day") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                DayStepper(
                    label = dayTitle(state.day),
                    canGoForward = state.day.isBefore(LocalDate.now()),
                    onBack = { viewModel.shiftDay(-1) },
                    onForward = { viewModel.shiftDay(1) },
                    onPick = { showDayPicker = true },
                )
            }
        }

        item(key = "summary") { DailySummary(totals = state.totals, goals = state.goals) }

        item(key = "logButton") {
            GradientButton(
                text = "+  LOG FOOD",
                onClick = { showPicker = true },
                colors = listOf(ArcCyan, CaptainBlue),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item(key = "logTitle") {
            HudSectionTitle(if (state.day == LocalDate.now()) "Today's log" else "Log · ${dayTitle(state.day)}")
        }

        if (state.entries.isEmpty()) {
            item(key = "empty") {
                EmptyLog(
                    hasFoods = state.foods.isNotEmpty(),
                    onLogFood = { showPicker = true },
                    onOpenFoods = onOpenFoods,
                )
            }
        }

        items(state.entries, key = { it.id }) { entry ->
            EntryRow(
                entry = entry,
                onDelete = { viewModel.deleteEntry(entry.id) },
                modifier = Modifier.animateItem(),
            )
        }
    }

    if (showPicker) {
        FoodPickerSheet(
            foods = state.foods,
            onDismiss = { showPicker = false },
            onLog = { food, gramsText -> viewModel.logFood(food, gramsText) },
            onOpenFoods = {
                showPicker = false
                onOpenFoods()
            },
        )
    }

    if (showDayPicker) {
        DayPickerDialog(
            initialDay = state.day,
            onConfirm = {
                viewModel.selectDay(it)
                showDayPicker = false
            },
            onDismiss = { showDayPicker = false },
        )
    }

    if (showGoals) {
        GoalsDialog(
            current = state.goals,
            onDismiss = { showGoals = false },
            onSave = {
                viewModel.saveGoals(it)
                showGoals = false
            },
        )
    }
}

@Composable
private fun DailySummary(totals: Macros, goals: DailyGoals) {
    HudCard(accent = CaloriesColor) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            ArcReactorDial(
                progress = fraction(totals.calories, goals.calories),
                size = 170.dp,
                accent = CaloriesColor,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CountUpText(
                        value = totals.calories,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary,
                    )
                    Text("of ${goals.calories.toInt()} kcal", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MacroBar(
                    label = "PROTEIN",
                    valueText = "${formatGrams(totals.protein)} / ${goals.protein.toInt()} g",
                    fraction = fraction(totals.protein, goals.protein),
                    color = ProteinColor,
                )
                MacroBar(
                    label = "CARBS",
                    valueText = "${formatGrams(totals.carbs)} / ${goals.carbs.toInt()} g",
                    fraction = fraction(totals.carbs, goals.carbs),
                    color = CarbsColor,
                )
                MacroBar(
                    label = "FAT",
                    valueText = "${formatGrams(totals.fat)} / ${goals.fat.toInt()} g",
                    fraction = fraction(totals.fat, goals.fat),
                    color = FatColor,
                )
            }
        }
    }
}

@Composable
private fun EmptyLog(hasFoods: Boolean, onLogFood: () -> Unit, onOpenFoods: () -> Unit) {
    HudCard(accent = SpaceOutline) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Restaurant, contentDescription = null, tint = TextMuted)
            Spacer(Modifier.width(10.dp))
            Text(
                if (hasFoods) "Nothing logged for this day yet. Pick a food and enter the grams."
                else "Your food library is empty. Save a food once, then log it any time.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
            )
        }
        Spacer(Modifier.height(14.dp))
        if (hasFoods) {
            GradientButton(text = "LOG YOUR FIRST FOOD", onClick = onLogFood, modifier = Modifier.fillMaxWidth())
        } else {
            GradientButton(
                text = "ADD FOODS",
                onClick = onOpenFoods,
                colors = listOf(VibraniumGold, IronRed),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun EntryRow(entry: DiaryEntry, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val macros = entry.macros
    HudCard(modifier = modifier, accent = ArcCyan) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.foodName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    "${formatGrams(entry.grams)} g  ·  ${macros.calories.toInt()} kcal",
                    style = MaterialTheme.typography.labelMedium,
                    color = CaloriesColor,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "P ${formatGrams(macros.protein)}g   C ${formatGrams(macros.carbs)}g   F ${formatGrams(macros.fat)}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete entry", tint = IronRed)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoodPickerSheet(
    foods: List<Food>,
    onDismiss: () -> Unit,
    onLog: (Food, String) -> Boolean,
    onOpenFoods: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Food?>(null) }
    var gramsText by remember { mutableStateOf("100") }
    var showError by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SpaceNavy,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HudSectionTitle("Log a food")

            if (foods.isEmpty()) {
                Text(
                    "No saved foods yet. Add one once in the Foods tab.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
                GradientButton(
                    text = "OPEN FOODS",
                    onClick = onOpenFoods,
                    colors = listOf(VibraniumGold, IronRed),
                    modifier = Modifier.fillMaxWidth(),
                )
                return@Column
            }

            val current = selected
            if (current == null) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Search your foods", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = ArcCyan) },
                    colors = hudFieldColors(),
                    shape = RoundedCornerShape(16.dp),
                )
                val filtered = foods.filter { it.name.contains(query.trim(), ignoreCase = true) }
                if (filtered.isEmpty()) {
                    Text("No match. Try another name.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { food ->
                        FoodOption(food = food, onClick = {
                            selected = food
                            showError = false
                        })
                    }
                }
            } else {
                SelectedFoodPanel(
                    food = current,
                    gramsText = gramsText,
                    showError = showError,
                    onGramsChange = {
                        gramsText = it
                        showError = false
                    },
                    onChangeFood = { selected = null },
                    onLog = {
                        if (onLog(current, gramsText)) {
                            onDismiss()
                        } else {
                            showError = true
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun FoodOption(food: Food, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale()
            .clip(shape)
            .background(SpaceOutline.copy(alpha = 0.35f))
            .border(1.dp, ArcCyan.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(food.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(
            "per 100g: ${food.per100g.calories.toInt()} kcal  ·  P ${formatGrams(food.per100g.protein)}  " +
                "C ${formatGrams(food.per100g.carbs)}  F ${formatGrams(food.per100g.fat)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
        )
    }
}

@Composable
private fun SelectedFoodPanel(
    food: Food,
    gramsText: String,
    showError: Boolean,
    onGramsChange: (String) -> Unit,
    onChangeFood: () -> Unit,
    onLog: () -> Unit,
) {
    val grams = NutritionInputParser.parseGrams(gramsText)
    val preview = grams?.let { NutritionCalculator.forGrams(food.per100g, it) }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(food.name, style = MaterialTheme.typography.titleLarge, color = ArcCyan, modifier = Modifier.weight(1f))
        TextButton(onClick = onChangeFood) { Text("CHANGE", color = VibraniumGold) }
    }

    OutlinedTextField(
        value = gramsText,
        onValueChange = onGramsChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text("Amount (grams)") },
        suffix = { Text("g", color = TextMuted) },
        isError = showError || grams == null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        colors = hudFieldColors(),
        shape = RoundedCornerShape(16.dp),
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        QUICK_GRAMS.forEach { amount ->
            QuickGramChip(
                label = "${amount}g",
                selected = grams == amount.toDouble(),
                onClick = { onGramsChange(amount.toString()) },
                modifier = Modifier.weight(1f),
            )
        }
    }

    HudCard(accent = CaloriesColor) {
        AnimatedContent(
            targetState = preview,
            transitionSpec = {
                (fadeIn(tween(250)) + slideInVertically(tween(250)) { it / 4 }) togetherWith
                    (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 4 })
            },
            label = "previewMacros",
        ) { macros ->
            if (macros == null) {
                Text("Enter a valid amount to see the breakdown.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    PreviewValue("KCAL", macros.calories.toInt().toString(), CaloriesColor)
                    PreviewValue("PROTEIN", "${formatGrams(macros.protein)}g", ProteinColor)
                    PreviewValue("CARBS", "${formatGrams(macros.carbs)}g", CarbsColor)
                    PreviewValue("FAT", "${formatGrams(macros.fat)}g", FatColor)
                }
            }
        }
    }

    if (showError) {
        Text("Enter a grams amount greater than zero.", style = MaterialTheme.typography.labelMedium, color = IronRed)
    }

    GradientButton(
        text = "LOG ${food.name.uppercase()}",
        onClick = onLog,
        enabled = grams != null,
        colors = listOf(ArcCyan, CaptainBlue),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun QuickGramChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .pressScale()
            .clip(shape)
            .background(if (selected) ArcCyan else SpaceOutline.copy(alpha = 0.4f))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.Black else TextPrimary,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun PreviewValue(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}

@Composable
private fun GoalsDialog(current: DailyGoals, onDismiss: () -> Unit, onSave: (DailyGoals) -> Unit) {
    var calories by remember { mutableStateOf(current.calories.toInt().toString()) }
    var protein by remember { mutableStateOf(current.protein.toInt().toString()) }
    var carbs by remember { mutableStateOf(current.carbs.toInt().toString()) }
    var fat by remember { mutableStateOf(current.fat.toInt().toString()) }

    val parsed = listOf(calories, protein, carbs, fat).map { NutritionInputParser.parseNonNegative(it) }
    val valid = parsed.all { it != null && it > 0.0 }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpaceNavy,
        title = { Text("DAILY TARGETS", style = MaterialTheme.typography.titleLarge, color = VibraniumGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GoalField("Calories (kcal)", calories, { calories = it }, parsed[0] != null)
                GoalField("Protein (g)", protein, { protein = it }, parsed[1] != null)
                GoalField("Carbs (g)", carbs, { carbs = it }, parsed[2] != null)
                GoalField("Fat (g)", fat, { fat = it }, parsed[3] != null)
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    onSave(
                        DailyGoals(
                            calories = parsed[0]!!,
                            protein = parsed[1]!!,
                            carbs = parsed[2]!!,
                            fat = parsed[3]!!,
                        ),
                    )
                },
            ) { Text("SAVE", color = ArcCyan, fontWeight = FontWeight.Black) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = TextMuted) }
        },
    )
}

@Composable
private fun GoalField(label: String, value: String, onChange: (String) -> Unit, isValid: Boolean) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(label) },
        isError = !isValid,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        colors = hudFieldColors(),
        shape = RoundedCornerShape(14.dp),
    )
}

@Composable
private fun hudFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ArcCyan,
    unfocusedBorderColor = SpaceOutline,
    focusedLabelColor = ArcCyan,
    unfocusedLabelColor = TextMuted,
    cursorColor = ArcCyan,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    errorBorderColor = IronRed,
    errorLabelColor = IronRed,
)

private val DayTitleFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault())

private fun dayTitle(day: LocalDate): String {
    val today = LocalDate.now()
    return when (day) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> day.format(DayTitleFormat)
    }
}

private fun fraction(value: Double, goal: Double): Float =
    if (goal <= 0.0) 0f else (value / goal).toFloat().coerceIn(0f, 1f)

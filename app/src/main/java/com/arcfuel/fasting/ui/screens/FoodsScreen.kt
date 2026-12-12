package com.arcfuel.fasting.ui.screens

import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arcfuel.fasting.data.Food
import com.arcfuel.fasting.domain.Macros
import com.arcfuel.fasting.domain.NutritionCalculator
import com.arcfuel.fasting.domain.NutritionInputParser
import com.arcfuel.fasting.ui.components.GradientButton
import com.arcfuel.fasting.ui.components.HudCard
import com.arcfuel.fasting.ui.components.HudSectionTitle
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

@Composable
fun FoodsScreen(viewModel: FoodsViewModel = viewModel()) {
    val foods by viewModel.foods.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Food?>(null) }

    val closeEditor = {
        showEditor = false
        editing = null
    }
    val filtered = foods.filter { it.name.contains(query.trim(), ignoreCase = true) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("FOOD LIBRARY", style = MaterialTheme.typography.headlineMedium, color = ArcCyan)
            Text(
                "SAVE ONCE // LOG ANYTIME",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )

            if (foods.isNotEmpty()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Search foods", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = ArcCyan) },
                    colors = hudFieldColors(),
                    shape = RoundedCornerShape(16.dp),
                )
            }

            when {
                foods.isEmpty() -> EmptyFoods()
                filtered.isEmpty() -> Text(
                    "No foods match \"${query.trim()}\".",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 96.dp),
                ) {
                    items(filtered, key = { it.id }) { food ->
                        FoodCard(
                            food = food,
                            onClick = {
                                editing = food
                                showEditor = true
                            },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }

        PulsingAddButton(
            onClick = {
                editing = null
                showEditor = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
        )
    }

    if (showEditor) {
        FoodEditorSheet(
            initial = editing,
            onDismiss = closeEditor,
            onSave = { id, name, macros ->
                viewModel.saveFood(id, name, macros)
                closeEditor()
            },
            onDelete = { food ->
                viewModel.deleteFood(food)
                closeEditor()
            },
        )
    }
}

@Composable
private fun EmptyFoods() {
    HudCard(accent = VibraniumGold) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Fastfood, contentDescription = null, tint = VibraniumGold)
            Spacer(Modifier.width(10.dp))
            Text(
                "No foods saved yet. Tap + to add one with its values per 100 g. " +
                    "You will only enter it once.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
            )
        }
    }
}

@Composable
private fun FoodCard(food: Food, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale()
            .clip(shape)
            .background(SpaceNavy.copy(alpha = 0.92f))
            .border(1.dp, ArcCyan.copy(alpha = 0.3f), shape)
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                food.name,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = TextMuted, modifier = Modifier.size(18.dp))
        }
        Text("PER 100 G", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MacroPill("KCAL", food.per100g.calories.toInt().toString(), CaloriesColor)
            MacroPill("PROTEIN", "${formatGrams(food.per100g.protein)}g", ProteinColor)
            MacroPill("CARBS", "${formatGrams(food.per100g.carbs)}g", CarbsColor)
            MacroPill("FAT", "${formatGrams(food.per100g.fat)}g", FatColor)
        }
    }
}

@Composable
private fun MacroPill(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}

@Composable
private fun PulsingAddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "fabPulse")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "fabPulseValue",
    )
    FloatingActionButton(
        onClick = onClick,
        containerColor = ArcCyan,
        contentColor = androidx.compose.ui.graphics.Color.Black,
        modifier = modifier.graphicsLayer {
            scaleX = pulse
            scaleY = pulse
        },
    ) {
        Icon(Icons.Filled.Add, contentDescription = "Add food")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoodEditorSheet(
    initial: Food?,
    onDismiss: () -> Unit,
    onSave: (Long?, String, Macros) -> Unit,
    onDelete: (Food) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var calories by remember { mutableStateOf(initial?.per100g?.calories?.toInputText().orEmpty()) }
    var protein by remember { mutableStateOf(initial?.per100g?.protein?.toInputText().orEmpty()) }
    var carbs by remember { mutableStateOf(initial?.per100g?.carbs?.toInputText().orEmpty()) }
    var fat by remember { mutableStateOf(initial?.per100g?.fat?.toInputText().orEmpty()) }
    var showError by remember { mutableStateOf(false) }

    val estimatedCalories = NutritionInputParser.parseNonNegative(protein)?.let { p ->
        NutritionInputParser.parseNonNegative(carbs)?.let { c ->
            NutritionInputParser.parseNonNegative(fat)?.let { f -> NutritionCalculator.atwaterCalories(p, c, f) }
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HudSectionTitle(if (initial == null) "New food" else "Edit food")
            Text(
                "Enter values per 100 g. Logging a food later only needs the grams.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    showError = false
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Food name") },
                colors = hudFieldColors(),
                shape = RoundedCornerShape(16.dp),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                NumberField("Protein (g)", protein, { protein = it; showError = false }, Modifier.weight(1f))
                NumberField("Carbs (g)", carbs, { carbs = it; showError = false }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                NumberField("Fat (g)", fat, { fat = it; showError = false }, Modifier.weight(1f))
                NumberField("Calories (kcal)", calories, { calories = it; showError = false }, Modifier.weight(1f))
            }

            Text(
                if (calories.isBlank() && estimatedCalories != null) {
                    "Calories left blank: estimated ${estimatedCalories.toInt()} kcal (4 / 4 / 9 per gram)."
                } else {
                    "Leave calories blank to estimate them from the macros."
                },
                style = MaterialTheme.typography.labelSmall,
                color = CaloriesColor,
            )

            if (showError) {
                Text(
                    "Add a name, and make sure protein + carbs + fat is no more than 100 g.",
                    style = MaterialTheme.typography.labelMedium,
                    color = IronRed,
                )
            }

            GradientButton(
                text = if (initial == null) "SAVE FOOD" else "UPDATE FOOD",
                onClick = {
                    val parsed = NutritionInputParser.parseFood(name, calories, protein, carbs, fat)
                    if (parsed == null) {
                        showError = true
                    } else {
                        onSave(initial?.id, parsed.name, parsed.per100g)
                    }
                },
                colors = listOf(ArcCyan, CaptainBlue),
                modifier = Modifier.fillMaxWidth(),
            )

            if (initial != null) {
                TextButton(onClick = { onDelete(initial) }, modifier = Modifier.fillMaxWidth()) {
                    Text("DELETE FOOD", color = IronRed)
                }
            }
        }
    }
}

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        singleLine = true,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        colors = hudFieldColors(),
        shape = RoundedCornerShape(14.dp),
    )
}

private fun Double.toInputText(): String = if (this % 1.0 == 0.0) toInt().toString() else formatGrams(this)

@Composable
private fun hudFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ArcCyan,
    unfocusedBorderColor = SpaceOutline,
    focusedLabelColor = ArcCyan,
    unfocusedLabelColor = TextMuted,
    cursorColor = ArcCyan,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
)

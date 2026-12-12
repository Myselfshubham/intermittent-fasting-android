package com.arcfuel.fasting.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arcfuel.fasting.ArcFuelApplication
import com.arcfuel.fasting.data.DailyGoals
import com.arcfuel.fasting.data.DiaryEntry
import com.arcfuel.fasting.data.Food
import com.arcfuel.fasting.domain.Macros
import com.arcfuel.fasting.domain.NutritionCalculator
import com.arcfuel.fasting.domain.NutritionInputParser
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DiaryUiState(
    val entries: List<DiaryEntry> = emptyList(),
    val totals: Macros = Macros.ZERO,
    val goals: DailyGoals = DailyGoals(),
    val foods: List<Food> = emptyList(),
)

class DiaryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as ArcFuelApplication).repository
    private val today: Long = LocalDate.now().toEpochDay()

    val state: StateFlow<DiaryUiState> = combine(
        repository.observeDiary(today),
        repository.goalsStore.goals,
        repository.observeFoods(),
    ) { entries, goals, foods ->
        DiaryUiState(
            entries = entries,
            totals = NutritionCalculator.total(entries.map { it.macros }),
            goals = goals,
            foods = foods,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DiaryUiState())

    /** Returns false when the grams input is not a positive number. */
    fun logFood(food: Food, gramsText: String): Boolean {
        val grams = NutritionInputParser.parseGrams(gramsText) ?: return false
        viewModelScope.launch {
            repository.logFood(today, food, grams, System.currentTimeMillis())
        }
        return true
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch { repository.deleteDiaryEntry(id) }
    }

    fun saveGoals(goals: DailyGoals) {
        viewModelScope.launch { repository.goalsStore.saveGoals(goals) }
    }
}

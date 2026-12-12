package com.arcfuel.fasting.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.arcfuel.fasting.domain.Macros
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.arcSettings: DataStore<Preferences> by preferencesDataStore(name = "arc_settings")

data class DailyGoals(
    val calories: Double = 2000.0,
    val protein: Double = 150.0,
    val carbs: Double = 200.0,
    val fat: Double = 65.0,
) {
    fun asMacros(): Macros = Macros(calories, protein, carbs, fat)
}

class GoalsStore(private val context: Context) {

    private val goalsKey = doublePreferencesKey("goal_calories")
    private val proteinKey = doublePreferencesKey("goal_protein")
    private val carbsKey = doublePreferencesKey("goal_carbs")
    private val fatKey = doublePreferencesKey("goal_fat")
    private val selectedFastKey = intPreferencesKey("selected_fast_hours")

    val goals: Flow<DailyGoals> = context.arcSettings.data.map { prefs ->
        val defaults = DailyGoals()
        DailyGoals(
            calories = prefs[goalsKey] ?: defaults.calories,
            protein = prefs[proteinKey] ?: defaults.protein,
            carbs = prefs[carbsKey] ?: defaults.carbs,
            fat = prefs[fatKey] ?: defaults.fat,
        )
    }

    val selectedFastHours: Flow<Int> = context.arcSettings.data.map { prefs ->
        prefs[selectedFastKey] ?: DEFAULT_FAST_HOURS
    }

    suspend fun saveGoals(goals: DailyGoals) {
        context.arcSettings.edit { prefs ->
            prefs[goalsKey] = goals.calories
            prefs[proteinKey] = goals.protein
            prefs[carbsKey] = goals.carbs
            prefs[fatKey] = goals.fat
        }
    }

    suspend fun saveSelectedFastHours(hours: Int) {
        context.arcSettings.edit { prefs -> prefs[selectedFastKey] = hours }
    }

    private companion object {
        const val DEFAULT_FAST_HOURS = 16
    }
}

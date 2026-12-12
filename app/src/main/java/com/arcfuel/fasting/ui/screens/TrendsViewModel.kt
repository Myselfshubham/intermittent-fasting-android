package com.arcfuel.fasting.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arcfuel.fasting.ArcFuelApplication
import com.arcfuel.fasting.data.DailyGoals
import com.arcfuel.fasting.domain.DayTrend
import com.arcfuel.fasting.domain.TrendCalculator
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TrendsUiState(
    /** The most recent [TREND_WINDOW_DAYS] days, oldest first. */
    val days: List<DayTrend> = emptyList(),
    val fastGoalHours: Int = 16,
    val goals: DailyGoals = DailyGoals(),
)

const val TREND_WINDOW_DAYS = 30

class TrendsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as ArcFuelApplication).repository

    val state: StateFlow<TrendsUiState> = combine(
        repository.observeFasts(),
        repository.observeAllDiary(),
        repository.goalsStore.goals,
        repository.goalsStore.selectedFastHours,
    ) { fasts, diary, goals, hours ->
        TrendsUiState(
            days = TrendCalculator.build(
                fasts = fasts,
                diary = diary,
                today = LocalDate.now(),
                days = TREND_WINDOW_DAYS,
                zone = ZoneId.systemDefault(),
            ),
            fastGoalHours = hours,
            goals = goals,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrendsUiState())
}

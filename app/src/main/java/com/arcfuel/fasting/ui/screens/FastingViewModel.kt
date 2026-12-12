package com.arcfuel.fasting.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arcfuel.fasting.ArcFuelApplication
import com.arcfuel.fasting.domain.FastSession
import com.arcfuel.fasting.domain.FastingStats
import com.arcfuel.fasting.domain.FastTimeRules
import com.arcfuel.fasting.domain.StreakCalculator
import com.arcfuel.fasting.notifications.FastNotifier
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FastingUiState(
    val nowMillis: Long = 0L,
    val today: LocalDate = LocalDate.now(),
    val activeFast: FastSession? = null,
    val selectedHours: Int = 16,
    val history: List<FastSession> = emptyList(),
    val stats: FastingStats = FastingStats(totalFasts = 0, goalsReached = 0, longestFastHours = 0.0),
    val completedDays: Set<LocalDate> = emptySet(),
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
)

class FastingViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as ArcFuelApplication).repository

    private val clock = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(TICK_MILLIS)
        }
    }

    val state: StateFlow<FastingUiState> = combine(
        clock,
        repository.observeActiveFast(),
        repository.observeFasts(),
        repository.goalsStore.selectedFastHours,
    ) { now, active, all, hours ->
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val days = StreakCalculator.completedDays(all, zone)
        FastingUiState(
            nowMillis = now,
            today = today,
            activeFast = active,
            selectedHours = hours,
            history = all.filterNot { it.isActive }.take(HISTORY_LIMIT),
            stats = FastingStats.from(all, now),
            completedDays = days,
            currentStreak = StreakCalculator.currentStreak(days, today),
            bestStreak = StreakCalculator.longestStreak(days),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FastingUiState())

    fun selectHours(hours: Int) {
        viewModelScope.launch { repository.goalsStore.saveSelectedFastHours(hours) }
    }

    fun startFast(hours: Int, startedAtMillis: Long) {
        val now = System.currentTimeMillis()
        if (FastTimeRules.validate(startedAtMillis, null, now) != null) return
        viewModelScope.launch {
            val sessionId = repository.startFast(hours, startedAtMillis)
            FastNotifier.schedule(getApplication(), sessionId, hours, elapsedMillis = now - startedAtMillis)
        }
    }

    fun endFast(session: FastSession, endedAtMillis: Long) {
        if (FastTimeRules.validate(session.startedAtMillis, endedAtMillis, System.currentTimeMillis()) != null) return
        viewModelScope.launch {
            repository.endFast(session.id, endedAtMillis)
            FastNotifier.cancel(getApplication(), session.id)
        }
    }

    /** Corrects the times of a fast. Changing a running fast's start also moves its remaining alerts. */
    fun updateFastTimes(session: FastSession, startedAtMillis: Long, endedAtMillis: Long?) {
        val now = System.currentTimeMillis()
        if (FastTimeRules.validate(startedAtMillis, endedAtMillis, now) != null) return
        viewModelScope.launch {
            repository.updateFastTimes(session.id, startedAtMillis, endedAtMillis)
            if (endedAtMillis == null) {
                FastNotifier.schedule(
                    getApplication(),
                    session.id,
                    session.targetHours,
                    elapsedMillis = now - startedAtMillis,
                )
            }
        }
    }

    private companion object {
        const val TICK_MILLIS = 1_000L
        const val HISTORY_LIMIT = 30
    }
}

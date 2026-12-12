package com.arcfuel.fasting.domain

import com.arcfuel.fasting.data.DiaryEntry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class TrendMode { FASTING, NUTRITION }

enum class TrendRange(val days: Int) {
    WEEK(7),
    MONTH(30),
}

/** One calendar day. Null means nothing was recorded for that measure that day. */
data class DayTrend(
    val date: LocalDate,
    val fastHours: Double?,
    val macros: Macros?,
) {
    fun valueFor(mode: TrendMode): Double? = when (mode) {
        TrendMode.FASTING -> fastHours
        TrendMode.NUTRITION -> macros?.calories
    }

    /** Fasting goal is met when the longest fast that day reached the protocol. Nutrition goal is met when calories stay at or under the target. */
    fun metGoal(mode: TrendMode, fastGoalHours: Int, calorieGoal: Double): Boolean = when (mode) {
        TrendMode.FASTING -> fastHours != null && fastHours >= fastGoalHours
        TrendMode.NUTRITION -> macros != null && macros.calories <= calorieGoal
    }
}

data class TrendSummary(
    val goalMetDays: Int,
    val recordedDays: Int,
    val average: Double?,
) {
    companion object {
        fun of(days: List<DayTrend>, mode: TrendMode, fastGoalHours: Int, calorieGoal: Double): TrendSummary {
            val values = days.mapNotNull { it.valueFor(mode) }
            return TrendSummary(
                goalMetDays = days.count { it.metGoal(mode, fastGoalHours, calorieGoal) },
                recordedDays = values.size,
                average = values.takeIf { it.isNotEmpty() }?.average(),
            )
        }
    }
}

object TrendCalculator {

    /** Returns [days] entries ending at [today], oldest first. Active fasts are left out until they end. */
    fun build(
        fasts: List<FastSession>,
        diary: List<DiaryEntry>,
        today: LocalDate,
        days: Int,
        zone: ZoneId,
    ): List<DayTrend> {
        val longestFastByDay: Map<LocalDate, Double> = fasts
            .filterNot { it.isActive }
            .mapNotNull { session ->
                val endedAt = session.endedAtMillis ?: return@mapNotNull null
                val endDay = Instant.ofEpochMilli(endedAt).atZone(zone).toLocalDate()
                endDay to millisToHours(session.elapsedMillis(endedAt))
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, hours) -> hours.max() }

        val macrosByDay: Map<LocalDate, Macros> = diary
            .groupBy { LocalDate.ofEpochDay(it.epochDay) }
            .mapValues { (_, entries) -> NutritionCalculator.total(entries.map { it.macros }) }

        return (days - 1 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            DayTrend(date, longestFastByDay[date], macrosByDay[date])
        }
    }
}

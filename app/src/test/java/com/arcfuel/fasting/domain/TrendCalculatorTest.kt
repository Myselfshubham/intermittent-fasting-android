package com.arcfuel.fasting.domain

import com.arcfuel.fasting.data.DiaryEntry
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrendCalculatorTest {

    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2024, 5, 10)

    private fun millisAt(date: LocalDate, hour: Int): Long =
        date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun fast(startedAt: Long, endedAt: Long?) =
        FastSession(id = startedAt, startedAtMillis = startedAt, endedAtMillis = endedAt, targetHours = 16)

    private fun diary(day: LocalDate, grams: Double, calories: Double) = DiaryEntry(
        id = 1,
        epochDay = day.toEpochDay(),
        foodName = "Food",
        grams = grams,
        per100g = Macros(calories = calories, protein = 10.0, carbs = 20.0, fat = 5.0),
        loggedAtMillis = 0,
    )

    @Test
    fun `window ends today and is ordered oldest first`() {
        val days = TrendCalculator.build(emptyList(), emptyList(), today, days = 7, zone = zone)

        assertEquals(7, days.size)
        assertEquals(today.minusDays(6), days.first().date)
        assertEquals(today, days.last().date)
    }

    @Test
    fun `day uses its longest completed fast and ignores active fasts`() {
        val fasts = listOf(
            fast(millisAt(LocalDate.of(2024, 5, 9), 20), millisAt(LocalDate.of(2024, 5, 10), 12)),
            fast(millisAt(LocalDate.of(2024, 5, 10), 6), millisAt(LocalDate.of(2024, 5, 10), 10)),
            fast(millisAt(today, 8), endedAt = null),
        )

        val days = TrendCalculator.build(fasts, emptyList(), today, days = 3, zone = zone)

        assertEquals(16.0, days.last().fastHours!!, 0.0001)
        assertNull(days.last().macros)
    }

    @Test
    fun `day sums its diary entries and leaves empty days null`() {
        val entries = listOf(
            diary(today, grams = 50.0, calories = 200.0),
            diary(today, grams = 150.0, calories = 200.0),
        )

        val days = TrendCalculator.build(emptyList(), entries, today, days = 2, zone = zone)

        assertEquals(400.0, days.last().macros!!.calories, 0.0001)
        assertNull(days.first().macros)
        assertNull(days.first().fastHours)
    }

    @Test
    fun `goal rules and summary count met days`() {
        val fasts = listOf(
            fast(millisAt(LocalDate.of(2024, 5, 9), 20), millisAt(LocalDate.of(2024, 5, 10), 12)),
        )
        val entries = listOf(diary(today, grams = 100.0, calories = 1500.0))

        val days = TrendCalculator.build(fasts, entries, today, days = 2, zone = zone)
        val fastingSummary = TrendSummary.of(days, TrendMode.FASTING, fastGoalHours = 16, calorieGoal = 2000.0)
        val nutritionSummary = TrendSummary.of(days, TrendMode.NUTRITION, fastGoalHours = 16, calorieGoal = 2000.0)

        assertEquals(1, fastingSummary.goalMetDays)
        assertEquals(1, fastingSummary.recordedDays)
        assertTrue(days.last().metGoal(TrendMode.NUTRITION, fastGoalHours = 16, calorieGoal = 2000.0))
        assertEquals(1, nutritionSummary.goalMetDays)
        assertEquals(1500.0, nutritionSummary.average!!, 0.0001)
    }

    @Test
    fun `fast below the protocol does not meet the goal`() {
        val fasts = listOf(fast(millisAt(today, 8), millisAt(today, 20)))

        val days = TrendCalculator.build(fasts, emptyList(), today, days = 1, zone = zone)

        assertFalse(days.single().metGoal(TrendMode.FASTING, fastGoalHours = 16, calorieGoal = 2000.0))
        assertEquals(0, TrendSummary.of(days, TrendMode.NUTRITION, 16, 2000.0).recordedDays)
    }
}

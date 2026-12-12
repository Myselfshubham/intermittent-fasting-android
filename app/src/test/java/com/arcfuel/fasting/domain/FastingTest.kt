package com.arcfuel.fasting.domain

import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FastingTest {

    private fun hours(value: Long): Long = TimeUnit.HOURS.toMillis(value)

    private fun activeFast(targetHours: Int) =
        FastSession(id = 1, startedAtMillis = 0, endedAtMillis = null, targetHours = targetHours)

    @Test
    fun `stage changes exactly at each band boundary`() {
        assertEquals(FastingStage.FED, FastingStage.forElapsedHours(0.0))
        assertEquals(FastingStage.FED, FastingStage.forElapsedHours(3.99))
        assertEquals(FastingStage.POST_ABSORPTIVE, FastingStage.forElapsedHours(4.0))
        assertEquals(FastingStage.FAT_BURNING, FastingStage.forElapsedHours(12.0))
        assertEquals(FastingStage.FAT_BURNING, FastingStage.forElapsedHours(15.99))
        assertEquals(FastingStage.KETOSIS, FastingStage.forElapsedHours(16.0))
        assertEquals(FastingStage.KETOSIS, FastingStage.forElapsedHours(23.99))
        assertEquals(FastingStage.AUTOPHAGY, FastingStage.forElapsedHours(24.0))
    }

    @Test
    fun `custom hours are limited to the supported range`() {
        assertFalse(FastingCalculator.isValidCustomHours(0))
        assertTrue(FastingCalculator.isValidCustomHours(FastingCalculator.MIN_CUSTOM_HOURS))
        assertTrue(FastingCalculator.isValidCustomHours(FastingCalculator.MAX_CUSTOM_HOURS))
        assertFalse(FastingCalculator.isValidCustomHours(FastingCalculator.MAX_CUSTOM_HOURS + 1))
    }

    @Test
    fun `eating window never goes below zero`() {
        assertEquals(8, FastingCalculator.eatingWindowHours(16))
        assertEquals(0, FastingCalculator.eatingWindowHours(30))
    }

    @Test
    fun `progress is clamped between zero and one`() {
        val session = activeFast(targetHours = 16)

        assertEquals(0.5f, FastingCalculator.progress(session, nowMillis = hours(8)), 0.0001f)
        assertEquals(1f, FastingCalculator.progress(session, nowMillis = hours(40)), 0.0001f)
        assertEquals(0f, FastingCalculator.progress(session, nowMillis = -hours(1)), 0.0001f)
    }

    @Test
    fun `remaining time is zero once the goal is reached`() {
        val session = activeFast(targetHours = 16)

        assertEquals(hours(8), FastingCalculator.remainingMillis(session, nowMillis = hours(8)))
        assertEquals(0L, FastingCalculator.remainingMillis(session, nowMillis = hours(20)))
    }

    @Test
    fun `stats count only completed fasts and their goals`() {
        val sessions = listOf(
            FastSession(id = 1, startedAtMillis = 0, endedAtMillis = hours(10), targetHours = 12),
            FastSession(id = 2, startedAtMillis = 0, endedAtMillis = hours(18), targetHours = 16),
            FastSession(id = 3, startedAtMillis = 0, endedAtMillis = null, targetHours = 20),
        )

        val stats = FastingStats.from(sessions, nowMillis = hours(30))

        assertEquals(2, stats.totalFasts)
        assertEquals(1, stats.goalsReached)
        assertEquals(18.0, stats.longestFastHours, 0.0001)
    }

    @Test
    fun `only finished fasts longer than ten hours mark their end day`() {
        val sessions = listOf(
            FastSession(id = 1, startedAtMillis = 0, endedAtMillis = hours(10), targetHours = 10),
            FastSession(id = 2, startedAtMillis = 0, endedAtMillis = hours(11), targetHours = 16),
            FastSession(id = 3, startedAtMillis = hours(20), endedAtMillis = hours(32), targetHours = 12),
            FastSession(id = 4, startedAtMillis = 0, endedAtMillis = null, targetHours = 16),
        )

        val days = StreakCalculator.completedDays(sessions, ZoneId.of("UTC"))

        assertEquals(setOf(LocalDate.of(1970, 1, 1), LocalDate.of(1970, 1, 2)), days)
    }

    @Test
    fun `current streak lets today stay pending and stops at the first gap`() {
        val days = setOf(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 2), LocalDate.of(2024, 1, 3))

        assertEquals(3, StreakCalculator.currentStreak(days, today = LocalDate.of(2024, 1, 3)))
        assertEquals(3, StreakCalculator.currentStreak(days, today = LocalDate.of(2024, 1, 4)))
        assertEquals(0, StreakCalculator.currentStreak(days, today = LocalDate.of(2024, 1, 5)))
    }

    @Test
    fun `longest streak finds the longest run of consecutive days`() {
        val days = listOf(1, 2, 3, 5, 6).map { LocalDate.of(2024, 1, it) }.toSet()

        assertEquals(3, StreakCalculator.longestStreak(days))
        assertEquals(0, StreakCalculator.longestStreak(emptySet()))
    }
}

package com.arcfuel.fasting.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

const val STREAK_MIN_HOURS = 10.0

object StreakCalculator {

    /**
     * Days on which a finished fast lasted more than [STREAK_MIN_HOURS]. A fast counts toward
     * the calendar day it ended on, in the device's time zone.
     */
    fun completedDays(sessions: List<FastSession>, zone: ZoneId): Set<LocalDate> =
        sessions.mapNotNullTo(mutableSetOf()) { session ->
            val endedAt = session.endedAtMillis ?: return@mapNotNullTo null
            val hours = millisToHours(session.elapsedMillis(endedAt))
            if (hours > STREAK_MIN_HOURS) Instant.ofEpochMilli(endedAt).atZone(zone).toLocalDate() else null
        }

    /** Consecutive completed days up to today, or up to yesterday while today is not yet done. */
    fun currentStreak(completedDays: Set<LocalDate>, today: LocalDate): Int {
        var cursor = when {
            today in completedDays -> today
            today.minusDays(1) in completedDays -> today.minusDays(1)
            else -> return 0
        }
        var streak = 0
        while (cursor in completedDays) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun longestStreak(completedDays: Set<LocalDate>): Int {
        var best = 0
        var run = 0
        var previous: LocalDate? = null
        for (day in completedDays.sorted()) {
            run = if (previous != null && previous.plusDays(1) == day) run + 1 else 1
            best = maxOf(best, run)
            previous = day
        }
        return best
    }
}

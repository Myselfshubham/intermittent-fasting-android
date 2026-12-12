package com.arcfuel.fasting.domain

import java.util.concurrent.TimeUnit

enum class FastingPreset(val hours: Int, val label: String) {
    H10(10, "10:14"),
    H12(12, "12:12"),
    H16(16, "16:8"),
    H18(18, "18:6"),
    H20(20, "20:4");

    companion object {
        fun fromHours(hours: Int): FastingPreset? = entries.firstOrNull { it.hours == hours }
    }
}

/** Stage bands follow the commonly cited fasting timeline: 0-4h, 4-12h, 12-16h, 16-24h, then 24h+. */
enum class FastingStage(val title: String, val startHour: Double, val rangeLabel: String, val description: String) {
    FED("Fed", 0.0, "0–4h", "Digesting. Insulin is high and blood sugar is rising."),
    POST_ABSORPTIVE("Post-absorptive", 4.0, "4–12h", "Insulin falls. The liver releases stored glycogen."),
    FAT_BURNING("Fat burning", 12.0, "12–16h", "Glycogen runs low. Fat burning rises."),
    KETOSIS("Ketosis", 16.0, "16–24h", "The liver makes ketones, which become a main fuel."),
    AUTOPHAGY("Autophagy", 24.0, "24h+", "Cell recycling is thought to rise. Timing is an estimate.");

    companion object {
        fun forElapsedHours(elapsedHours: Double): FastingStage =
            entries.last { elapsedHours >= it.startHour }
    }
}

data class FastSession(
    val id: Long,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val targetHours: Int,
) {
    val isActive: Boolean get() = endedAtMillis == null

    fun elapsedMillis(nowMillis: Long): Long {
        val end = endedAtMillis ?: nowMillis
        return (end - startedAtMillis).coerceAtLeast(0L)
    }

    fun reachedGoal(nowMillis: Long): Boolean = elapsedMillis(nowMillis) >= targetMillis

    private val targetMillis: Long get() = TimeUnit.HOURS.toMillis(targetHours.toLong())
}

data class FastingStats(
    val totalFasts: Int,
    val goalsReached: Int,
    val longestFastHours: Double,
) {
    companion object {
        fun from(sessions: List<FastSession>, nowMillis: Long): FastingStats {
            val completed = sessions.filterNot { it.isActive }
            return FastingStats(
                totalFasts = completed.size,
                goalsReached = completed.count { it.reachedGoal(nowMillis) },
                longestFastHours = completed.maxOfOrNull { millisToHours(it.elapsedMillis(nowMillis)) } ?: 0.0,
            )
        }
    }
}

object FastingCalculator {

    const val MIN_CUSTOM_HOURS = 1
    const val MAX_CUSTOM_HOURS = 72
    const val DAY_HOURS = 24

    fun isValidCustomHours(hours: Int): Boolean = hours in MIN_CUSTOM_HOURS..MAX_CUSTOM_HOURS

    fun eatingWindowHours(fastHours: Int): Int = (DAY_HOURS - fastHours).coerceAtLeast(0)

    /** Fraction of the goal completed, clamped to 0..1 for drawing. */
    fun progress(session: FastSession, nowMillis: Long): Float {
        val goalMillis = TimeUnit.HOURS.toMillis(session.targetHours.toLong()).toFloat()
        return (session.elapsedMillis(nowMillis) / goalMillis).coerceIn(0f, 1f)
    }

    fun remainingMillis(session: FastSession, nowMillis: Long): Long {
        val goalMillis = TimeUnit.HOURS.toMillis(session.targetHours.toLong())
        return (goalMillis - session.elapsedMillis(nowMillis)).coerceAtLeast(0L)
    }

    fun elapsedHours(session: FastSession, nowMillis: Long): Double =
        millisToHours(session.elapsedMillis(nowMillis))
}

fun millisToHours(millis: Long): Double = millis / TimeUnit.HOURS.toMillis(1).toDouble()

package com.arcfuel.fasting.domain

import java.util.concurrent.TimeUnit

/** One notification in a fast's schedule. [delayMillis] is measured from the moment the fast starts. */
data class FastAlert(
    val delayMillis: Long,
    val title: String,
    val body: String,
    val isCompletion: Boolean,
)

object FastAlertPlanner {

    const val INTERVAL_HOURS = 2

    /** A reminder every [INTERVAL_HOURS] with the time left, then one completion alert at the goal. */
    fun plan(targetHours: Int): List<FastAlert> {
        val goalMillis = TimeUnit.HOURS.toMillis(targetHours.toLong())
        val intervalMillis = TimeUnit.HOURS.toMillis(INTERVAL_HOURS.toLong())
        val reminders = (intervalMillis until goalMillis step intervalMillis).map { elapsedMillis ->
            FastAlert(
                delayMillis = elapsedMillis,
                title = "Still fasting",
                body = "${formatRemaining(goalMillis - elapsedMillis)} left on your ${targetHours}h fast.",
                isCompletion = false,
            )
        }
        val completion = FastAlert(
            delayMillis = goalMillis,
            title = "Fast complete",
            body = "Goal reached. Stop fasting and eat a balanced meal.",
            isCompletion = true,
        )
        return reminders + completion
    }

    /** The alerts still to come after [elapsedMillis] of the fast have passed, with delays measured from now. */
    fun upcoming(targetHours: Int, elapsedMillis: Long): List<FastAlert> =
        plan(targetHours)
            .filter { it.delayMillis > elapsedMillis }
            .map { it.copy(delayMillis = it.delayMillis - elapsedMillis) }

    private fun formatRemaining(millis: Long): String {
        val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(millis)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    }
}

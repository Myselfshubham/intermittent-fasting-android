package com.arcfuel.fasting.ui

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

fun formatHms(millis: Long): String {
    val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(millis.coerceAtLeast(0L))
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

fun formatHoursMinutes(millis: Long): String {
    val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(millis.coerceAtLeast(0L))
    return String.format(Locale.US, "%dh %02dm", totalMinutes / 60, totalMinutes % 60)
}

fun formatGrams(value: Double): String = String.format(Locale.US, "%.1f", value)

private val dateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.getDefault())

fun formatDateTime(millis: Long): String =
    dateTimeFormatter.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

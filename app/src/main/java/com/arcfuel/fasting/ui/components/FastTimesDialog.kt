package com.arcfuel.fasting.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.arcfuel.fasting.domain.FastTimeError
import com.arcfuel.fasting.domain.FastTimeRules
import com.arcfuel.fasting.ui.formatHoursMinutes
import com.arcfuel.fasting.ui.theme.ArcCyan
import com.arcfuel.fasting.ui.theme.IronRed
import com.arcfuel.fasting.ui.theme.SpaceNavy
import com.arcfuel.fasting.ui.theme.SpaceOutline
import com.arcfuel.fasting.ui.theme.TextMuted
import com.arcfuel.fasting.ui.theme.TextPrimary
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.drop

enum class FastTimesMode {
    /** Choosing when a new fast starts, or correcting the start of a running one. */
    SET_START,

    /** Ending a running fast. The end defaults to now, and can be set back to now. */
    END_RUNNING,

    /** Editing a finished fast. Both times are fixed. */
    EDIT_COMPLETED,
}

private enum class TimeField { START, END }

private val ChipDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())
private val ChipTime: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())

/**
 * Picks the start and end of a fast with a date and a clock. The end is optional: when it is null in
 * [FastTimesMode.END_RUNNING] the caller uses the current time. Confirm is disabled while the times are invalid.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FastTimesDialog(
    title: String,
    confirmLabel: String,
    mode: FastTimesMode,
    initialStartMillis: Long,
    initialEndMillis: Long?,
    onConfirm: (startedAtMillis: Long, endedAtMillis: Long?) -> Unit,
    onDismiss: () -> Unit,
    confirmColor: Color = ArcCyan,
    dismissLabel: String = "CANCEL",
) {
    var startMillis by remember { mutableStateOf(initialStartMillis) }
    var endMillis by remember { mutableStateOf(initialEndMillis) }
    var field by remember { mutableStateOf(TimeField.START) }
    var pickingDate by remember { mutableStateOf(false) }
    var clockResets by remember { mutableIntStateOf(0) }

    val showEnd = mode != FastTimesMode.SET_START
    val now = System.currentTimeMillis()
    val error = FastTimeRules.validate(startMillis, endMillis, now)

    fun updateActive(transform: (LocalDateTime) -> LocalDateTime) {
        val current = if (field == TimeField.START) startMillis else endMillis ?: System.currentTimeMillis()
        val updated = transform(current.toLocalDateTime()).toEpochMillis()
        if (field == TimeField.START) startMillis = updated else endMillis = updated
    }

    val activeLocal = (if (field == TimeField.START) startMillis else endMillis ?: now).toLocalDateTime()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpaceNavy,
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = ArcCyan) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (showEnd) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TimeChip(
                            label = "START",
                            dateText = startMillis.toLocalDateTime().format(ChipDate),
                            timeText = startMillis.toLocalDateTime().format(ChipTime),
                            selected = field == TimeField.START,
                            onClick = { field = TimeField.START },
                            modifier = Modifier.weight(1f),
                        )
                        val end = endMillis
                        TimeChip(
                            label = "END",
                            dateText = if (end == null) "Now" else end.toLocalDateTime().format(ChipDate),
                            timeText = if (end == null) "" else end.toLocalDateTime().format(ChipTime),
                            selected = field == TimeField.END,
                            onClick = { field = TimeField.END },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { pickingDate = true }) {
                        Text("CHANGE DATE", style = MaterialTheme.typography.labelMedium, color = ArcCyan)
                    }
                    Spacer(Modifier.width(4.dp))
                    if (mode == FastTimesMode.END_RUNNING && field == TimeField.END && endMillis != null) {
                        TextButton(onClick = {
                            endMillis = null
                            clockResets++
                        }) {
                            Text("USE NOW", style = MaterialTheme.typography.labelMedium, color = ArcCyan)
                        }
                    }
                }

                key(field, clockResets) {
                    val clock = rememberTimePickerState(
                        initialHour = activeLocal.hour,
                        initialMinute = activeLocal.minute,
                        is24Hour = false,
                    )
                    LaunchedEffect(clock) {
                        snapshotFlow { clock.hour to clock.minute }
                            .drop(1)
                            .collect { (hour, minute) ->
                                updateActive { it.withHour(hour).withMinute(minute).withSecond(0).withNano(0) }
                            }
                    }
                    TimePicker(state = clock)
                }

                val message = when {
                    error != null -> errorMessage(error)
                    showEnd -> "Fasted for ${formatHoursMinutes((endMillis ?: now) - startMillis)}"
                    else -> null
                }
                if (message != null) {
                    Text(
                        message,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (error != null) IronRed else TextMuted,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = error == null, onClick = { onConfirm(startMillis, endMillis) }) {
                Text(confirmLabel, color = confirmColor, fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismissLabel, color = ArcCyan) }
        },
    )

    if (pickingDate) {
        val selectable = remember {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate() <= LocalDate.now()
            }
        }
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = activeLocal.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = selectable,
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { utcMillis ->
                        val date = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
                        updateActive { LocalDateTime.of(date, it.toLocalTime()) }
                    }
                    pickingDate = false
                }) { Text("SET DATE", color = ArcCyan) }
            },
            dismissButton = {
                TextButton(onClick = { pickingDate = false }) { Text("CANCEL", color = TextMuted) }
            },
        ) {
            DatePicker(state = dateState)
        }
    }
}

@Composable
private fun TimeChip(
    label: String,
    dateText: String,
    timeText: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) ArcCyan.copy(alpha = 0.18f) else SpaceOutline.copy(alpha = 0.35f))
            .border(1.dp, if (selected) ArcCyan else SpaceOutline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) ArcCyan else TextMuted)
        Text(dateText, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        if (timeText.isNotEmpty()) {
            Text(timeText, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        }
    }
}

private fun errorMessage(error: FastTimeError): String = when (error) {
    FastTimeError.START_IN_FUTURE -> "The start can't be in the future."
    FastTimeError.END_IN_FUTURE -> "The end can't be in the future."
    FastTimeError.END_BEFORE_START -> "The end must be after the start."
}

private fun Long.toLocalDateTime(): LocalDateTime =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()

private fun LocalDateTime.toEpochMillis(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

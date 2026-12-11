package com.minimallabs.vsync.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerColors
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerColors
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.ui.dot.DotAlert
import com.minimallabs.vsync.ui.dot.DotPillButton
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

val DayFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
val TimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

/** The Material date picker in the Dot's monochrome: white-on-black selection, a hairline ring on today. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun dotDatePickerColors(): DatePickerColors {
    val c = LocalDot.current
    return DatePickerDefaults.colors(
        containerColor = c.surface,
        titleContentColor = c.textSecondary,
        headlineContentColor = c.text,
        weekdayContentColor = c.textTertiary,
        subheadContentColor = c.textSecondary,
        navigationContentColor = c.text,
        yearContentColor = c.text,
        currentYearContentColor = c.text,
        selectedYearContentColor = c.onInvert,
        selectedYearContainerColor = c.invert,
        dayContentColor = c.text,
        disabledDayContentColor = c.textTertiary.copy(alpha = 0.5f),
        selectedDayContentColor = c.onInvert,
        selectedDayContainerColor = c.invert,
        todayContentColor = c.text,
        todayDateBorderColor = c.outlineStrong,
        dividerColor = c.outline,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun dotTimePickerColors(): TimePickerColors {
    val c = LocalDot.current
    return TimePickerDefaults.colors(
        clockDialColor = c.surfaceHigh,
        clockDialSelectedContentColor = c.onInvert,
        selectorColor = c.invert,
        containerColor = c.surface,
        periodSelectorBorderColor = c.outlineStrong,
        periodSelectorSelectedContainerColor = c.invert,
        periodSelectorSelectedContentColor = c.onInvert,
        timeSelectorSelectedContainerColor = c.invert,
        timeSelectorSelectedContentColor = c.onInvert,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerPopup(
    initial: LocalDate?,
    onDismiss: () -> Unit,
    allowed: (LocalDate) -> Boolean = { true },
    onPick: (LocalDate) -> Unit,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = (initial ?: LocalDate.now()).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) =
                allowed(Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate())
        },
    )
    if (App.prefs.uiStyle == "dot") {
        val colors = dotDatePickerColors()
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                DotPillButton("OK", Modifier.width(96.dp), filled = true) {
                    state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    onDismiss()
                }
            },
            dismissButton = { DotPillButton("Cancel", Modifier.width(112.dp), onClick = onDismiss) },
            shape = RoundedCornerShape(28.dp),
            colors = colors,
        ) { DatePicker(state, colors = colors) }
        return
    }
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) { DatePicker(state) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerPopup(initial: LocalTime?, title: String, onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(initial?.hour ?: 9, initial?.minute ?: 0, is24Hour = false)
    if (App.prefs.uiStyle == "dot") {
        DotAlert(
            title = title, onDismiss = onDismiss, confirmLabel = "OK",
            onConfirm = { onPick(LocalTime.of(state.hour, state.minute)); onDismiss() },
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state, colors = dotTimePickerColors()) }
        }
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Box(contentAlignment = Alignment.Center) { TimePicker(state) } },
        confirmButton = { TextButton(onClick = { onPick(LocalTime.of(state.hour, state.minute)); onDismiss() }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** "Leaving  [Fri, 14 Nov] [9:00 AM]": the date and the time are separate pills. */
@Composable
fun MomentField(
    label: String,
    value: LocalDateTime?,
    timeTitle: String = label,
    allowedDate: (LocalDate) -> Boolean = { true },
    onChange: (LocalDateTime) -> Unit,
) {
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    val dot = App.prefs.uiStyle == "dot"
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (dot) MonoLabel(label, Modifier.padding(start = 4.dp), style = DotType.labelSmall) else Muted(label)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(value?.format(DayFormat) ?: "Select a date", Modifier.weight(1f)) { pickDate = true }
            PillButton(value?.format(TimeFormat) ?: "Time") { if (value == null) pickDate = true else pickTime = true }
        }
    }
    if (pickDate) DatePickerPopup(value?.toLocalDate(), { pickDate = false }, allowedDate) { d ->
        onChange(LocalDateTime.of(d, value?.toLocalTime() ?: LocalTime.MIDNIGHT))
        if (value == null) pickTime = true
    }
    if (pickTime && value != null) TimePickerPopup(value.toLocalTime(), timeTitle, { pickTime = false }) { t ->
        onChange(LocalDateTime.of(value.toLocalDate(), t))
    }
}

@Composable
fun PillButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    if (App.prefs.uiStyle == "dot") {
        // Dot: an outlined pill, the value in the body face.
        val c = LocalDot.current
        Text(
            text,
            style = DotType.body,
            color = c.text,
            modifier = modifier.heightIn(min = 48.dp).clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape)
                .clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
            maxLines = 1,
        )
        return
    }
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(LocalTones.current.fill)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        maxLines = 1,
    )
}

package com.minimallabs.vsync.feature.academics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.data.AttendanceDetail
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.LocalStatus
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.swipeBetween
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** Why there is nothing to draw in the month grid. */
enum class EmptyReason { Loading, Failed, NotPosted }

/**
 * A month of day-wise attendance for one course, as in the Flutter app: a green ring on days you attended,
 * a red ring on days you missed, nothing on days without a class. Only months that contain a marked class
 * are offered, opened on this month (or the latest one).
 */
@Composable
fun AttendanceMonthCard(details: List<AttendanceDetail>, emptyReason: EmptyReason, modifier: Modifier = Modifier) {
    if (com.minimallabs.vsync.core.App.prefs.uiStyle == "dot") { DotAttendanceMonthCard(details, emptyReason, modifier); return }
    val byDay = remember(details) {
        // A day can hold several classes; attending any of them counts, so a partly attended day is not a miss.
        val m = HashMap<LocalDate, Boolean>()
        for (d in details) {
            val date = parseVtopDate(d.date) ?: continue
            m[date] = (m[date] ?: false) || d.status.trim().equals("present", ignoreCase = true)
        }
        m
    }
    val months = remember(byDay) { byDay.keys.map { YearMonth.from(it) }.distinct().sorted() }

    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp)) {
        if (months.isEmpty()) {
            EmptyNote(if (details.isNotEmpty() && emptyReason == EmptyReason.NotPosted) null else emptyReason)
            return@Column
        }
        val ticks = com.minimallabs.vsync.ui.rememberTicks()
        val start = remember(months) {
            val i = months.indexOf(YearMonth.now())
            if (i >= 0) i else months.lastIndex
        }
        var index by rememberSaveable(months.size) { mutableIntStateOf(start) }
        index = index.coerceIn(months.indices)
        val month = months[index]
        val inMonth = byDay.filterKeys { YearMonth.from(it) == month }
        val go = { to: Int -> if (to in months.indices && to != index) { ticks.select(); index = to } }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton({ go(index - 1) }, enabled = index > 0) { Icon(Icons.Rounded.ChevronLeft, "Previous month") }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "${month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${month.year}",
                    style = MaterialTheme.typography.titleMedium,
                )
                Detail("${inMonth.values.count { it }} of ${inMonth.size} classes attended")
            }
            IconButton({ go(index + 1) }, enabled = index < months.lastIndex) { Icon(Icons.Rounded.ChevronRight, "Next month") }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            for (l in listOf("M", "T", "W", "T", "F", "S", "S")) {
                Text(l, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = LocalTones.current.secondaryLabel, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(6.dp))
        // Swiping the grid changes the month; nothing follows the finger, the grid just cross-fades.
        Box(Modifier.fillMaxWidth().swipeBetween(onPrev = { go(index - 1) }, onNext = { go(index + 1) })) {
            AnimatedContent(
                month,
                transitionSpec = { fadeIn(tween(160, delayMillis = 40)) togetherWith fadeOut(tween(90)) },
                label = "month",
            ) { m -> MonthGrid(m, byDay) }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Legend(LocalStatus.current.success, "Attended")
            Spacer(Modifier.width(18.dp))
            Legend(LocalStatus.current.danger, "Missed")
            if (months.size > 1) {
                Spacer(Modifier.width(18.dp))
                Detail("${index + 1}/${months.size}")
            }
        }
    }
}

@Composable
private fun EmptyNote(reason: EmptyReason?) {
    val text = when (reason) {
        EmptyReason.Loading -> "Loading your attendance history..."
        EmptyReason.Failed -> "Couldn't reach VTOP for this course."
        EmptyReason.NotPosted -> "No day-wise attendance posted yet."
        null -> "VTOP sent records, but their dates couldn't be read."
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (reason == EmptyReason.Failed) {
            Icon(Icons.Rounded.CloudOff, null, Modifier.size(18.dp), tint = LocalStatus.current.danger)
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = LocalTones.current.secondaryLabel)
    }
}

@Composable
private fun MonthGrid(month: YearMonth, byDay: Map<LocalDate, Boolean>) {
    val leading = month.atDay(1).dayOfWeek.value - 1 // Monday first
    val rows = (leading + month.lengthOfMonth() + 6) / 7
    val ok = LocalStatus.current.success
    val bad = LocalStatus.current.danger
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(rows) { r ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { c ->
                    val day = r * 7 + c - leading + 1
                    Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) {
                        if (day in 1..month.lengthOfMonth()) {
                            val state = byDay[month.atDay(day)]
                            val ring = when (state) { null -> Color.Transparent; true -> ok; false -> bad }
                            Box(
                                Modifier.size(36.dp).then(if (state != null) Modifier.border(2.dp, ring, CircleShape).background(ring.copy(alpha = 0.12f), CircleShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) { Text("$day", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Detail(label)
    }
}

private val MONTH_NAMES = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")

/**
 * Reads a date out of whatever VTOP put in the cell: `02-Oct-2026`, `02/10/2026`, `02-10-2026`, `2026-10-02`.
 * VTOP is day-first, so an ambiguous `02-03-2026` is 2 March; a first number above 12 or a second above 12
 * settles the order. Impossible dates (31 Feb) are rejected rather than rolled over.
 */
fun parseVtopDate(raw: String): LocalDate? {
    val numbers = Regex("\\d+").findAll(raw).mapNotNull { it.value.toIntOrNull() }.toList()
    val lower = raw.lowercase()
    val named = MONTH_NAMES.indexOfFirst { lower.contains(it) }
    var year: Int; val month: Int; val day: Int
    if (named >= 0) {
        if (numbers.size < 2) return null
        month = named + 1; day = numbers[0]; year = numbers[1]
    } else {
        if (numbers.size < 3) return null
        when {
            numbers[0] > 31 -> { year = numbers[0]; month = numbers[1]; day = numbers[2] }
            numbers[0] > 12 -> { day = numbers[0]; month = numbers[1]; year = numbers[2] }
            numbers[1] > 12 -> { month = numbers[0]; day = numbers[1]; year = numbers[2] }
            else -> { day = numbers[0]; month = numbers[1]; year = numbers[2] }
        }
    }
    if (year < 100) year += 2000
    if (year < 1900) return null
    return runCatching { LocalDate.of(year, month, day) }.getOrNull()
}

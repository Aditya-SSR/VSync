package com.minimallabs.vsync.feature.timetable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.data.Day
import com.minimallabs.vsync.data.Timetable
import com.minimallabs.vsync.feature.academics.AttendanceStanding
import com.minimallabs.vsync.feature.academics.vtopPercent
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.dotLit
import com.minimallabs.vsync.ui.dot.onLit
import com.minimallabs.vsync.ui.dot.MonoLabel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY_NAMES = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

/**
 * The timetable in the Dot style, with the layout of the original: the week strip, a one-line summary,
 * then the day split into Morning and Afternoon, each class a row that opens to its details, free time
 * named between classes. Cards are outlined, labels are mono, and the class on now has a red dot.
 */
@Composable
internal fun DotTimetableBody(
    timetable: Timetable,
    days: List<Int>,
    selected: Int,
    todayIso: Int,
    dateOf: (Int) -> LocalDate,
    onPick: (Int) -> Unit,
) {
    val c = LocalDot.current

    Text("TIMETABLE", style = DotType.title, color = c.text, maxLines = 1)

    WeekStrip(days, selected, todayIso, dateOf, onPick)

    val classes = remember(timetable, selected) { sortedClasses(timetable, selected) }
    val labs = classes.count { isLabClass(it) }
    val theory = classes.size - labs
    val parts = buildList {
        if (labs > 0) add("$labs lab${if (labs == 1) "" else "s"}")
        if (theory > 0) add("$theory theory class${if (theory == 1) "" else "es"}")
    }
    MonoLabel(
        if (parts.isEmpty()) "No classes" else "You have ${parts.joinToString(", ")} ${if (selected == todayIso) "today" else "on ${DAY_NAMES[selected - 1]}"}",
        Modifier.fillMaxWidth(), color = c.textSecondary, style = DotType.labelSmall,
    )

    Crossfade(selected, animationSpec = tween(140), label = "day") { day ->
        Column(Modifier.fillMaxWidth()) {
            Schedule(remember(timetable, day) { sortedClasses(timetable, day) }, isToday = day == todayIso)
        }
    }
}

/** Day cells with the weekday over the date; today has a dot, and one white pill slides to the chosen day. */
@Composable
private fun WeekStrip(days: List<Int>, selected: Int, todayIso: Int, dateOf: (Int) -> LocalDate, onPick: (Int) -> Unit) {
    val c = LocalDot.current
    val shape = RoundedCornerShape(24.dp)
    BoxWithConstraints(Modifier.fillMaxWidth().height(62.dp).clip(shape).background(c.surface).border(1.dp, c.outline, shape).padding(4.dp)) {
        val slot = maxWidth / days.size
        val index = days.indexOf(selected).coerceAtLeast(0)
        val x by animateDpAsState(slot * index, spring(dampingRatio = 0.8f, stiffness = 520f), label = "pill")
        Box(Modifier.offset(x = x).width(slot).fillMaxHeight().clip(RoundedCornerShape(20.dp)).dotLit(RoundedCornerShape(20.dp)))
        Row(Modifier.fillMaxSize()) {
            for (d in days) {
                val on = d == selected
                val ink by animateColorAsState(if (on) c.onLit else c.text, tween(120), label = "ink")
                val soft by animateColorAsState(if (on) c.onLit.copy(alpha = 0.6f) else c.textSecondary, tween(120), label = "soft")
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null) { onPick(d) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    MonoLabel(DAY_NAMES[d - 1].take(3), color = soft, style = DotType.labelSmall)
                    Text(dateOf(d).dayOfMonth.toString(), style = DotType.body.copy(fontSize = 15.sp, lineHeight = 18.sp), color = ink)
                    Box(Modifier.padding(top = 2.dp).size(3.dp).clip(CircleShape).background(if (d == todayIso) ink else Color.Transparent))
                }
            }
        }
    }
}

@Composable
private fun Schedule(classes: List<Day>, isToday: Boolean) {
    val c = LocalDot.current
    if (classes.isEmpty()) return
    // Anything starting before 1:00 PM is morning; lunch sits between the two halves.
    val morning = classes.filter { (minutesOf(it.startTime) ?: 0) < 780 }
    val afternoon = classes.filter { (minutesOf(it.startTime) ?: 0) >= 780 }
    var open by remember(classes) { mutableStateOf<Day?>(null) }
    val now = LocalTime.now().let { it.hour * 60 + it.minute }
    for ((title, part) in listOf("Morning" to morning, "Afternoon" to afternoon)) {
        if (part.isEmpty()) continue
        if (title == "Afternoon" && morning.isNotEmpty()) {
            Spacer(Modifier.height(10.dp)); DotDivider(); Spacer(Modifier.height(2.dp))
        }
        SectionHeader(title)
        // Free time is measured inside a stretch; lunch is not repeated as free time.
        val gaps = FreeTime.before(part)
        part.forEachIndexed { i, d ->
            if (i > 0) GapLine(gaps[i]?.label)
            val s = minutesOf(d.startTime) ?: 0
            val e = minutesOf(d.endTime) ?: 0
            ClassRow(d, open == d, isToday && now in s until e) { open = if (open == d) null else d }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val c = LocalDot.current
    Row(Modifier.padding(start = 6.dp, top = 18.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (title == "Morning") DotIcons.Morning else DotIcons.Afternoon, null, Modifier.size(17.dp), tint = c.text)
        Spacer(Modifier.width(8.dp))
        MonoLabel(title, color = c.text)
    }
}

/** The line between two classes: a dotted rule, naming the gap when there is a real one. */
@Composable
private fun GapLine(label: String?) {
    val c = LocalDot.current
    if (label == null) {
        Spacer(Modifier.height(8.dp))
        return
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { DotDivider() }
        Spacer(Modifier.width(10.dp))
        Icon(DotIcons.Free, null, Modifier.size(14.dp), tint = c.textTertiary)
        Spacer(Modifier.width(6.dp))
        MonoLabel(label, color = c.textTertiary, style = DotType.labelSmall)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) { DotDivider() }
    }
}

@Composable
private fun ClassRow(d: Day, expanded: Boolean, live: Boolean, onTap: () -> Unit) {
    val c = LocalDot.current
    val lab = isLabClass(d)
    // This course's attendance from VTOP: the same code, preferring the lab/theory row that matches the class.
    val attendance = remember(d, App.user?.attendance) {
        val rows = App.user?.attendance.orEmpty().filter { it.courseCode.trim().equals(d.courseCode.trim(), ignoreCase = true) && d.courseCode.isNotBlank() }
        rows.firstOrNull { AttendanceStanding.isLabRow(it) == lab } ?: rows.firstOrNull()
    }
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(if (expanded || live) c.surfaceHigh else c.surface)
            .border(1.dp, if (live) c.outlineStrong else c.outline, shape)
            .clickable(onClick = onTap).padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (live) { Box(Modifier.size(8.dp).clip(CircleShape).background(c.accent)); Spacer(Modifier.width(10.dp)) }
            Text(d.courseName.ifBlank { "N/A" }, style = DotType.body, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape).padding(horizontal = 9.dp, vertical = 3.dp)) {
                MonoLabel(if (lab) "Lab" else "Theory", color = c.textSecondary, style = DotType.labelSmall)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(DotIcons.Clock, null, Modifier.size(15.dp), tint = c.textSecondary)
            Spacer(Modifier.width(8.dp))
            MonoLabel(
                listOf(formatTimeRange(d.startTime, d.endTime), d.venue).filter { it.isNotBlank() }.joinToString("  ·  "),
                color = c.textSecondary, style = DotType.labelSmall,
            )
        }
        AnimatedVisibility(expanded) {
            Column(Modifier.padding(top = 14.dp)) {
                DotDivider()
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Line("Faculty", d.faculty)
                    Line("Course code", d.courseCode)
                    Line("Timing", formatTimeRange(d.startTime, d.endTime))
                    Line("Slot", d.slot)
                    Line("Venue", d.venue)
                    attendance?.let { a ->
                        val st = AttendanceStanding.of(a)
                        val pct = a.attendancePercentage.trim().removeSuffix("%").toIntOrNull() ?: vtopPercent(st.attended, st.total)
                        Line("Attendance", if (st.total == 0) "No classes yet" else "$pct%", if (st.total > 0 && pct < 75) c.accent else c.text)
                    }
                }
            }
        }
    }
}

@Composable
private fun Line(label: String, value: String, color: Color = LocalDot.current.text) {
    if (value.isBlank()) return
    Row(verticalAlignment = Alignment.Top) {
        MonoLabel(label, Modifier.width(104.dp), style = DotType.labelSmall)
        Text(value, style = DotType.bodySmall, color = color, modifier = Modifier.weight(1f))
    }
}

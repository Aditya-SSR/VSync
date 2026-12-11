package com.minimallabs.vsync.feature.timetable

import com.minimallabs.vsync.ui.Lucide
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.heightIn
import com.minimallabs.vsync.ui.swipeBetween
import com.minimallabs.vsync.ui.rememberTicks
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.ui.graphics.graphicsLayer
import com.minimallabs.vsync.ui.rememberSwipeState
import com.minimallabs.vsync.ui.swipePage
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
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
import com.minimallabs.vsync.ui.BarButton
import com.minimallabs.vsync.ui.BarSpinner
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.EmptyState
import com.minimallabs.vsync.ui.ErrorLine
import com.minimallabs.vsync.ui.Hairline
import com.minimallabs.vsync.ui.KeyValue
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.Pill
import com.minimallabs.vsync.ui.rememberLoader
import java.time.LocalDate
import java.time.LocalTime

private val DAY_NAMES = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

@Composable
fun TimetableTab() {
    val timetable = App.user?.timetable
    val loader = rememberLoader<Timetable>()
    val todayIso = LocalDate.now().dayOfWeek.value
    // Sunday-first like the Flutter strip; only days that have classes.
    val order = listOf(7, 1, 2, 3, 4, 5, 6)
    val active = timetable?.let { t -> order.filter { t.forWeekday(it).isNotEmpty() } } ?: emptyList()
    val todayPos = order.indexOf(todayIso)
    var selected by rememberSaveable(active.size) {
        // Today if it has classes, otherwise the next day that does.
        mutableIntStateOf(if (todayIso in active) todayIso else active.firstOrNull { order.indexOf(it) > todayPos } ?: active.firstOrNull() ?: todayIso)
    }
    // The date of each weekday in this Sunday-to-Saturday week.
    val weekStart = LocalDate.now().minusDays((todayIso % 7).toLong())
    fun dateOf(iso: Int): LocalDate = weekStart.plusDays((iso % 7).toLong())
    Page("", back = false, onRefresh = { loader.run { TimetableRepo.refresh() } }, refreshing = loader.loading) {
        loader.error?.let { ErrorLine(it) }
        if (timetable == null || active.isEmpty()) {
            EmptyState("No classes this week", "Pull a fresh timetable from VTOP.", "Refresh") { loader.run { TimetableRepo.refresh() } }
            return@Page
        }
        // Nothing follows the finger: a swipe left/right just switches the day, and only the class list changes.
        val idx = active.indexOf(selected)
        val ticks = rememberTicks()
        if (App.prefs.uiStyle == "dot") {
            Column(
                Modifier.fillMaxWidth().heightIn(min = 720.dp).swipeBetween(
                    onPrev = { if (idx > 0) { ticks.select(); selected = active[idx - 1] } },
                    onNext = { if (idx in 0 until active.lastIndex) { ticks.select(); selected = active[idx + 1] } },
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) { DotTimetableBody(timetable, active, selected, todayIso, { dateOf(it) }) { ticks.select(); selected = it } }
            return@Page
        }
        Column(
            Modifier.fillMaxWidth().heightIn(min = 720.dp).swipeBetween(
                onPrev = { if (idx > 0) { ticks.select(); selected = active[idx - 1] } },
                onNext = { if (idx in 0 until active.lastIndex) { ticks.select(); selected = active[idx + 1] } },
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", java.util.Locale.ENGLISH)),
                style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp))
            DayStrip(active, selected, todayIso, { dateOf(it) }) { ticks.select(); selected = it }
            DaySummary(timetable, selected, todayIso)
            AnimatedContent(
                selected,
                transitionSpec = {
                    // A short fade with a hint of slide; the size never animates, so nothing below it shifts.
                    val s = if (order.indexOf(targetState) > order.indexOf(initialState)) 1 else -1
                    (fadeIn(tween(160, delayMillis = 40)) + slideInHorizontally(tween(200)) { s * it / 16 }) togetherWith
                        fadeOut(tween(90)) using SizeTransform(clip = false) { _, _ -> snap() }
                },
                label = "day",
            ) { day ->
                val classes = remember(timetable, day) { sortedClasses(timetable, day) }
                Column(Modifier.fillMaxWidth()) { Schedule(classes, isToday = day == todayIso) }
            }
        }
    }
}

/** "You have 2 labs, 1 theory class today". */
@Composable
private fun DaySummary(timetable: Timetable, day: Int, todayIso: Int) {
    val classes = remember(timetable, day) { sortedClasses(timetable, day) }
    val labs = classes.count { isLabClass(it) }
    val theory = classes.size - labs
    val parts = buildList {
        if (labs > 0) add("$labs lab${if (labs == 1) "" else "s"}")
        if (theory > 0) add("$theory theory class${if (theory == 1) "" else "es"}")
    }
    val summary = if (parts.isEmpty()) "No classes" else "You have ${parts.joinToString(", ")} ${if (day == todayIso) "today" else "on ${DAY_NAMES[day - 1]}"}"
    Text(summary, style = MaterialTheme.typography.bodyMedium, color = LocalTones.current.secondaryLabel, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun Schedule(classes: List<Day>, isToday: Boolean) {
    // Anything starting before 1:00 PM is morning; lunch sits between the two halves.
    val morning = classes.filter { (minutesOf(it.startTime) ?: 0) < 780 }
    val afternoon = classes.filter { (minutesOf(it.startTime) ?: 0) >= 780 }
    var open by remember(classes) { mutableStateOf<Day?>(null) }
    val now = LocalTime.now().let { it.hour * 60 + it.minute }
    for ((title, part) in listOf("Morning" to morning, "Afternoon" to afternoon)) {
        if (part.isEmpty()) continue
        if (title == "Afternoon" && morning.isNotEmpty()) SectionDivider()
        SectionHeader(title)
        // Free time is measured inside a stretch; lunch is not repeated as free time.
        val gaps = FreeTime.before(part)
        part.forEachIndexed { i, c ->
            if (i > 0) {
                val gap = gaps[i]
                GapLine(gap?.label)
            }
            val s = minutesOf(c.startTime) ?: 0
            val e = minutesOf(c.endTime) ?: 0
            ClassRow(c, open == c, isToday && now in s until e) { open = if (open == c) null else c }
        }
    }
}

@Composable
private fun ClassRow(c: Day, expanded: Boolean, live: Boolean, onTap: () -> Unit) {
    val lab = isLabClass(c)
    // This course's attendance from VTOP: the same code, preferring the lab/theory row that matches the class.
    val attendance = remember(c, App.user?.attendance) {
        val rows = App.user?.attendance.orEmpty().filter { it.courseCode.trim().equals(c.courseCode.trim(), ignoreCase = true) && c.courseCode.isNotBlank() }
        rows.firstOrNull { com.minimallabs.vsync.feature.academics.AttendanceStanding.isLabRow(it) == lab } ?: rows.firstOrNull()
    }
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
            .background(if (expanded || live) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent)
            .clickable(onClick = onTap).padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (live) { LiveDot(); Spacer(Modifier.width(8.dp)) }
            Text(c.courseName.ifBlank { "N/A" }, style = MaterialTheme.typography.titleMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Pill(if (lab) "LAB" else "THEORY")
        }
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Clock, null, Modifier.size(16.dp), tint = LocalTones.current.secondaryLabel)
            Spacer(Modifier.width(8.dp))
            Text(listOf(formatTimeRange(c.startTime, c.endTime), c.venue).filter { it.isNotBlank() }.joinToString("  ·  "),
                style = MaterialTheme.typography.bodyMedium, color = LocalTones.current.secondaryLabel)
        }
        AnimatedVisibility(expanded) {
            Column(Modifier.padding(top = 12.dp)) {
                Hairline(Modifier.padding(bottom = 8.dp))
                KeyValue("Faculty", c.faculty)
                KeyValue("Course code", c.courseCode)
                KeyValue("Timing", formatTimeRange(c.startTime, c.endTime))
                KeyValue("Slot", c.slot)
                KeyValue("Venue", c.venue)
                attendance?.let { a ->
                    val st = com.minimallabs.vsync.feature.academics.AttendanceStanding.of(a)
                    val pct = a.attendancePercentage.trim().removeSuffix("%").toIntOrNull()
                        ?: com.minimallabs.vsync.feature.academics.vtopPercent(st.attended, st.total)
                    KeyValue("Attendance", if (st.total == 0) "No classes yet" else "$pct%", valueColor = com.minimallabs.vsync.feature.academics.statusColorFor(st))
                }
            }
        }
    }
}

/** Day cells with the weekday over the date; today has a dot, and one pill slides to the chosen day. */
@Composable
private fun DayStrip(days: List<Int>, selected: Int, todayIso: Int, dateOf: (Int) -> LocalDate, onPick: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().height(86.dp)) {
        val slot = maxWidth / days.size
        val index = days.indexOf(selected).coerceAtLeast(0)
        val x by androidx.compose.animation.core.animateDpAsState(slot * index, androidx.compose.animation.core.spring(0.72f, 520f), label = "pill")
        Box(
            Modifier.offset(x = x).width(slot).fillMaxHeight().padding(horizontal = 3.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp)).background(scheme.primary),
        )
        Row(Modifier.fillMaxSize()) {
            for (d in days) {
                val on = d == selected
                val label by androidx.compose.animation.animateColorAsState(if (on) scheme.onPrimary else scheme.onSurface, label = "label")
                val sub by androidx.compose.animation.animateColorAsState(if (on) scheme.onPrimary.copy(alpha = 0.8f) else LocalTones.current.secondaryLabel, label = "sub")
                Column(
                    Modifier.weight(1f).fillMaxHeight()
                        .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onPick(d) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Text(DAY_NAMES[d - 1].take(3).uppercase(), style = MaterialTheme.typography.labelSmall, color = sub)
                    Spacer(Modifier.height(2.dp))
                    Text(dateOf(d).dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge, color = label)
                    Box(Modifier.padding(top = 3.dp).size(5.dp).clip(CircleShape).background(if (d == todayIso) label else Color.Transparent))
                }
            }
        }
    }
}

/**
 * The line between two classes, spaced like the Flutter list: a plain changeover is a fading hairline
 * with 7 dp above and below; a real gap carries "Free for 1 hr 10 min" in the middle of the same line.
 */
@Composable
private fun GapLine(label: String?) {
    val c = MaterialTheme.colorScheme.outlineVariant
    val left = androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(c.copy(alpha = 0f), c.copy(alpha = 0.7f)))
    val right = androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(c.copy(alpha = 0.7f), c.copy(alpha = 0f)))
    if (label == null) {
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp).height(1.dp)
                .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(c.copy(alpha = 0f), c.copy(alpha = 0.7f), c.copy(alpha = 0f)))),
        )
        return
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(left))
        Spacer(Modifier.width(10.dp))
        Icon(Lucide.Coffee, null, Modifier.size(14.dp), tint = LocalTones.current.secondaryLabel)
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp), color = LocalTones.current.secondaryLabel, maxLines = 1)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(1.dp).background(right))
    }
}

/** "MORNING" / "AFTERNOON": the accent colour with a small sun, as the section headings of the Flutter list. */
@Composable
private fun SectionHeader(title: String) {
    val c = MaterialTheme.colorScheme.primary
    Row(Modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (title == "Morning") Icons.Rounded.WbSunny else Icons.Rounded.WbTwilight, null, Modifier.size(17.dp), tint = c)
        Spacer(Modifier.width(8.dp))
        Text(title.uppercase(), style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp), color = c)
    }
}

/** A slightly stronger fading line between the morning and the afternoon. */
@Composable
private fun SectionDivider() {
    val c = MaterialTheme.colorScheme.outlineVariant
    Box(
        Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp).height(2.dp).clip(CircleShape)
            .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(c.copy(alpha = 0f), c, c, c.copy(alpha = 0f)))),
    )
}

/** A soft pulsing circle: this class is going on right now. */
@Composable
private fun LiveDot() {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "live")
    val pulse by t.animateFloat(
        0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(tween(1400), androidx.compose.animation.core.RepeatMode.Restart), label = "pulse",
    )
    val c = com.minimallabs.vsync.ui.LocalStatus.current.success
    Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(20.dp).graphicsLayer { val s = 0.45f + 0.55f * pulse; scaleX = s; scaleY = s; alpha = 0.6f * (1f - pulse) }.clip(CircleShape).background(c))
        Box(Modifier.size(10.dp).clip(CircleShape).background(c))
    }
}

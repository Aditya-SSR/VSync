package com.minimallabs.vsync.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.Tabs
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.data.Day
import com.minimallabs.vsync.feature.academics.AdviceKind
import com.minimallabs.vsync.feature.academics.AttendancePage
import com.minimallabs.vsync.feature.academics.AttendanceStanding
import com.minimallabs.vsync.feature.academics.vtopPercent
import com.minimallabs.vsync.feature.account.greetingFor
import com.minimallabs.vsync.feature.mess.MessSection
import com.minimallabs.vsync.feature.timetable.formatFreeDuration
import com.minimallabs.vsync.feature.timetable.formatTo12Hour
import com.minimallabs.vsync.feature.timetable.isLabClass
import com.minimallabs.vsync.feature.timetable.minutesOf
import com.minimallabs.vsync.feature.timetable.sortedClasses
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.dot.DotBar
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotTime
import com.minimallabs.vsync.ui.dot.DotTileShape
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * For You in the Dot style, built like an instrument panel rather than a feed: the clock in dot-matrix
 * type, the whole day as one row of dots (lit where a class runs, a red dot for "now"), the next class
 * as a white card with a big dot-face start time, then two small gauges and the countdowns.
 */
@Composable
internal fun DotHomeBody(nowMs: Long) {
    val c = LocalDot.current
    val nav = LocalNav.current
    val today = LocalDate.now()
    val clock = LocalTime.now()
    val minute = clock.hour * 60 + clock.minute
    val classes = App.user?.timetable?.let { sortedClasses(it, today.dayOfWeek.value) }.orEmpty()

    // The next class.
    NextClass(classes, minute)

    // Two gauges.
    Gauges(classes, minute)

    // Countdowns.
    if (App.prefs.showCountdowns) Countdowns(nowMs)

    // Mess menu (it follows the colours and type of the style).
    Spacer(Modifier.height(4.dp))
    Column { MessSection() }
}

@Composable
private fun NextClass(classes: List<Day>, minute: Int) {
    val c = LocalDot.current
    if (classes.isEmpty()) {
        DotCard(Modifier.fillMaxWidth()) {
            MonoLabel("Today")
            Spacer(Modifier.height(10.dp))
            Text("NO CLASSES", style = DotType.title, color = c.text)
            Spacer(Modifier.height(6.dp))
            Text("Enjoy the free day.", style = DotType.body, color = c.textSecondary)
        }
        return
    }
    val start = classes.indexOfFirst { (minutesOf(it.endTime) ?: 0) > minute }.let { if (it < 0) classes.lastIndex else it }
    val pager = rememberPagerState(initialPage = start) { classes.size }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalPager(pager, Modifier.fillMaxWidth(), pageSpacing = 12.dp) { i -> ClassCard(classes[i], minute) }
        if (classes.size > 1) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                repeat(classes.size) { i ->
                    val on = i == pager.currentPage
                    Box(Modifier.padding(horizontal = 4.dp).size(if (on) 8.dp else 5.dp).clip(CircleShape).background(if (on) c.text else c.outlineStrong))
                }
            }
        }
    }
}

@Composable
private fun ClassCard(d: Day, minute: Int) {
    val c = LocalDot.current
    val s = minutesOf(d.startTime) ?: 0
    val e = minutesOf(d.endTime) ?: s
    val live = minute in s until e
    val past = minute >= e
    // "Now" stays a black card: a bright outline and the red dot mark it, never a white fill.
    val ink = c.text
    val soft = c.textSecondary
    val time = formatTo12Hour(d.startTime).split(' ')
    val hm = time.firstOrNull().orEmpty().split(':')
    val away = (s - minute).coerceAtLeast(1)
    val fraction = when {
        live -> (minute - s).toFloat() / (e - s).coerceAtLeast(1)
        past -> 1f
        else -> (1f - away / 180f).coerceIn(0f, 1f)
    }
    val (big, small) = when {
        live -> "${e - minute}" to "min left"
        past -> "✓" to "done"
        away < 60 -> "$away" to "min"
        else -> "${away / 60}h" to "${away % 60} min"
    }
    // Every class card is as tall as one with a two-line title, so swiping between them never moves what is below.
    DotCard(Modifier.heightIn(min = 244.dp), highlight = live, padding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (live) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(c.accent))
                Spacer(Modifier.width(8.dp))
            }
            MonoLabel(if (live) "On now" else if (past) "Done" else "Up next", Modifier.weight(1f), color = ink, style = DotType.labelSmall)
            Box(Modifier.clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape).padding(horizontal = 10.dp, vertical = 3.dp)) {
                MonoLabel(if (isLabClass(d)) "Lab" else "Theory", color = soft, style = DotType.labelSmall)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    DotTime(hm.getOrElse(0) { "" }, hm.getOrElse(1) { "" }, style = DotType.stat, color = ink)
                    Spacer(Modifier.width(8.dp))
                    MonoLabel(time.getOrNull(1).orEmpty(), Modifier.padding(bottom = 7.dp), color = soft, style = DotType.labelSmall)
                }
                Spacer(Modifier.height(10.dp))
                Text(d.courseName.ifBlank { "N/A" }, style = DotType.cardTitle, color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                MonoLabel(
                    listOf(d.venue, d.courseCode).filter { it.isNotBlank() }.joinToString("  ·  "),
                    color = soft, style = DotType.labelSmall,
                )
                Spacer(Modifier.height(2.dp))
                MonoLabel("Until ${formatTo12Hour(d.endTime)}", color = soft, style = DotType.labelSmall)
            }
            Spacer(Modifier.width(12.dp))
            DotRing(fraction, size = 104.dp, dots = 32, threshold = null, litColor = ink, offColor = c.outline) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(big, style = DotType.cardTitle, color = ink, maxLines = 1)
                    MonoLabel(small, color = soft, style = DotType.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun Gauges(classes: List<Day>, minute: Int) {
    val c = LocalDot.current
    val nav = LocalNav.current
    val standings = App.user?.attendance.orEmpty().map { AttendanceStanding.of(it) }.filter { it.total > 0 }
    if (standings.isEmpty() && classes.isEmpty()) return
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (standings.isNotEmpty()) {
            val pct = vtopPercent(standings.sumOf { it.attended }, standings.sumOf { it.total })
            val low = standings.count { it.kind == AdviceKind.MustAttend }
            DotCard(Modifier.weight(1f).fillMaxHeight(), onClick = { nav.push { AttendancePage() } }, shape = DotTileShape, padding = androidx.compose.foundation.layout.PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(DotIcons.Attendance, null, Modifier.size(18.dp), tint = c.textSecondary)
                    Spacer(Modifier.width(8.dp))
                    MonoLabel("Attendance", style = DotType.labelSmall)
                }
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$pct", style = DotType.stat, color = if (pct < 75) c.accent else c.text, maxLines = 1)
                    MonoLabel("%", Modifier.padding(start = 4.dp, bottom = 8.dp), color = c.textSecondary)
                }
                Spacer(Modifier.height(10.dp))
                DotBar(pct / 100f, segments = 14, height = 6.dp, danger = pct < 75)
                Spacer(Modifier.height(10.dp))
                MonoLabel(if (low == 0) "All safe" else "$low below 75", color = if (low == 0) c.textSecondary else c.accent, style = DotType.labelSmall)
            }
        }
        if (classes.isNotEmpty()) {
            val done = classes.count { (minutesOf(it.endTime) ?: 0) <= minute }
            val next = classes.firstOrNull { (minutesOf(it.startTime) ?: 0) > minute }
            DotCard(Modifier.weight(1f).fillMaxHeight(), onClick = { Tabs.index = 1 }, shape = DotTileShape, padding = androidx.compose.foundation.layout.PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(DotIcons.Timetable, null, Modifier.size(18.dp), tint = c.textSecondary)
                    Spacer(Modifier.width(8.dp))
                    MonoLabel("Today", style = DotType.labelSmall)
                }
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$done", style = DotType.stat, color = c.text, maxLines = 1)
                    MonoLabel("/ ${classes.size}", Modifier.padding(start = 6.dp, bottom = 8.dp), color = c.textSecondary)
                }
                Spacer(Modifier.height(10.dp))
                // One dot per class: lit once it is over.
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(6.dp)) {
                    classes.forEachIndexed { i, _ ->
                        val over = i < done
                        Box(
                            Modifier.size(6.dp).clip(CircleShape)
                                .let { if (over) it.background(c.text) else it.border(1.dp, c.outlineStrong, CircleShape) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                MonoLabel(
                    when { next != null -> "Next ${formatTo12Hour(next.startTime)}"; done >= classes.size -> "All done"; else -> "In class" },
                    style = DotType.labelSmall, color = c.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun Countdowns(nowMs: Long) {
    val c = LocalDot.current
    val nav = LocalNav.current
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        MonoLabel("Countdowns", Modifier.weight(1f))
        MonoLabel("Manage ›", Modifier.clickable { nav.push { ManageMilestonesPage() } }.padding(horizontal = 8.dp, vertical = 4.dp), color = c.textSecondary, style = DotType.labelSmall)
    }
    val list = Milestones.list
    if (list.isEmpty()) {
        DotCard(onClick = { nav.push { AddMilestonePage() } }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).border(1.dp, c.outlineStrong, CircleShape), contentAlignment = Alignment.Center) {
                    Text("+", style = DotType.body, color = c.text)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Track your first countdown", style = DotType.body, color = c.text)
                    Text("An exam, a trip, a deadline", style = DotType.bodySmall, color = c.textSecondary)
                }
            }
        }
        return
    }
    val pager = rememberPagerState { list.size }
    HorizontalPager(pager, Modifier.fillMaxWidth(), pageSpacing = 12.dp) { i ->
        val m = list[i]
        val left = m.targetMs - nowMs
        val days = m.daysLeft()
        val done = left <= 0
        val (count, unit) = when {
            done -> "--" to "done"
            days >= 1 -> "$days" to if (days == 1) "day to go" else "days to go"
            left >= 3_600_000L -> "${left / 3_600_000L}" to "hr to go"
            else -> "${(left / 60_000L).coerceAtLeast(1)}" to "min to go"
        }
        DotCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel(m.title, Modifier.weight(1f), color = c.text)
                if (!done && days <= 1) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(c.accent))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(count, style = DotType.statLarge, color = c.text, maxLines = 1)
                Spacer(Modifier.width(10.dp))
                MonoLabel(unit, Modifier.padding(bottom = 12.dp), color = c.textSecondary)
            }
            Spacer(Modifier.height(6.dp))
            MonoLabel(
                m.dateTime.format(DateTimeFormatter.ofPattern("EEE d MMM · h:mm a", Locale.ENGLISH)) + (m.info?.let { " · $it" } ?: ""),
                color = c.textSecondary, style = DotType.labelSmall,
            )
        }
    }
    if (list.size > 1) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            repeat(list.size) { i ->
                val on = i == pager.currentPage
                Box(Modifier.padding(horizontal = 4.dp).size(if (on) 8.dp else 5.dp).clip(CircleShape).background(if (on) c.text else c.outlineStrong))
            }
        }
    }
}

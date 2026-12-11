package com.minimallabs.vsync.feature.academics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CloudOff
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Plus
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.data.Attendance
import com.minimallabs.vsync.data.AttendanceDetail
import com.minimallabs.vsync.feature.calendar.AttendanceProjection
import com.minimallabs.vsync.feature.calendar.CalendarRepo
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.below
import com.minimallabs.vsync.ui.dot.edge
import com.minimallabs.vsync.ui.dot.restroked
import com.minimallabs.vsync.ui.dot.safe
import com.minimallabs.vsync.ui.rememberLoader
import com.minimallabs.vsync.ui.rememberTicks
import com.minimallabs.vsync.ui.swipeBetween
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

// ------------------------------------------------------------------ the calculator

/**
 * One course in the Dot style: a big dotted ring with the 75 % marker, what to do about it, a what-if
 * (attend / skip N more) with two steppers, the classes left before the exams, the month calendar and the
 * day-wise history in a drop-down. Same numbers as the Pixel page.
 */
@Composable
internal fun DotAttendanceCalculatorPage(a: Attendance) {
    val c = LocalDot.current
    val base = AttendanceStanding.of(a)
    var extraAttended by rememberSaveable { mutableIntStateOf(0) }
    var extraSkipped by rememberSaveable { mutableIntStateOf(0) }
    val s = AttendanceStanding(base.attended + extraAttended, base.total + extraAttended + extraSkipped, base.isLab)
    val tone = when (s.kind) {
        AdviceKind.MustAttend -> c.below
        AdviceKind.AtEdge -> c.edge
        AdviceKind.None -> c.textTertiary
        AdviceKind.CanSkip -> c.safe
    }
    val pct = vtopPercent(s.attended, s.total)

    val type = a.courseTypeCode.ifBlank { a.courseType }
    val detail = rememberLoader(AttendanceRepo.cachedDetail(a.courseId, type))
    LaunchedEffect(a.courseId) { detail.run { AttendanceRepo.detail(a.courseId, type) } }

    Page(a.courseName, subtitle = "${a.courseCode}  ·  ${a.courseType}  ·  ${a.faculty}") {
        DotCard(Modifier.fillMaxWidth(), padding = PaddingValues(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 20.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                DotRing(pct / 100f, size = 192.dp, dots = 64, litColor = tone) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("$pct", style = DotType.stat.copy(fontSize = 54.sp, lineHeight = 58.sp), color = tone, maxLines = 1)
                        MonoLabel("%", Modifier.padding(start = 3.dp, bottom = 9.dp), color = tone, style = DotType.body)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text(s.advice, style = DotType.cardTitle, color = tone, maxLines = 2, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                MonoLabel("${s.attended} of ${s.total} attended", style = DotType.labelSmall)
                if (extraAttended + extraSkipped > 0) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "If you attend $extraAttended and skip $extraSkipped more",
                        style = DotType.bodySmall, color = c.textSecondary, textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
            DotDivider()
            Spacer(Modifier.height(18.dp))
            MonoLabel("What if", Modifier.padding(start = 4.dp, bottom = 10.dp), style = DotType.labelSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DotCalcCounter("Attend", extraAttended, Modifier.weight(1f)) { extraAttended = it }
                DotCalcCounter("Skip", extraSkipped, Modifier.weight(1f)) { extraSkipped = it }
            }
        }

        // Classes left until the next exam VTOP lists (FAT first, else any exam).
        val months = CalendarRepo.months
        val timetable = App.user?.timetable
        val today = LocalDate.now()
        val nextExam = if (months.isEmpty()) null else AttendanceProjection.fatStart(months, today) ?: AttendanceProjection.examStart(months, today)
        val left = if (nextExam == null || timetable == null || a.courseCode.isBlank()) null
        else AttendanceProjection.classesLeftUntil(a.courseCode, timetable, months, today, nextExam)
        DotCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    MonoLabel("Classes before CAT/FAT", maxLines = 2)
                    if (left == null) {
                        Spacer(Modifier.height(6.dp))
                        Text("Open the Calendar once to work this out", style = DotType.bodySmall, color = c.textSecondary)
                    }
                }
                if (left != null) {
                    Spacer(Modifier.width(12.dp))
                    Text(left.toString(), style = DotType.stat, color = c.text, maxLines = 1)
                }
            }
        }

        val rows = detail.value
        // The month calendar: a solid dot = attended, a red ring = missed.
        MonoLabel("Calendar", Modifier.padding(start = 14.dp, top = 6.dp))
        DotAttendanceMonthCard(
            rows.orEmpty(),
            when {
                rows == null && detail.loading -> EmptyReason.Loading
                rows.isNullOrEmpty() && detail.error != null -> EmptyReason.Failed
                else -> EmptyReason.NotPosted
            },
        )
        if (rows.isNullOrEmpty() && detail.error != null) {
            Text(detail.error ?: "", Modifier.padding(horizontal = 4.dp), style = DotType.bodySmall, color = c.textSecondary)
        }
        // The full list sits at the very bottom in a drop-down that starts closed.
        if (!rows.isNullOrEmpty()) DotCalcHistory(rows)
    }
}

/** A what-if stepper: minus, the number in the dot face, plus; a tick on every change. */
@Composable
private fun DotCalcCounter(label: String, value: Int, modifier: Modifier, onChange: (Int) -> Unit) {
    val c = LocalDot.current
    val ticks = rememberTicks()
    val shape = RoundedCornerShape(24.dp)
    val minus = remember { Lucide.Minus.restroked(1.6f) }
    val plus = remember { Lucide.Plus.restroked(1.6f) }
    Row(
        modifier.clip(shape).background(c.bg).border(1.dp, c.outline, shape).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DotCalcStep(minus, "Less", value > 0) { if (value > 0) { ticks.select(); onChange(value - 1) } }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$value", style = DotType.stat.copy(fontSize = 30.sp, lineHeight = 34.sp), color = c.text, maxLines = 1)
            MonoLabel(label, style = DotType.labelSmall, color = c.textSecondary)
        }
        DotCalcStep(plus, "More", true) { ticks.select(); onChange(value + 1) }
    }
}

@Composable
private fun DotCalcStep(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val c = LocalDot.current
    Box(
        Modifier.size(38.dp).clip(CircleShape).border(1.dp, if (enabled) c.outlineStrong else c.outline, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, Modifier.size(18.dp), tint = if (enabled) c.text else c.textTertiary) }
}

/** Day-wise history in a drop-down: date and time on the left, an outlined status pill on the right. */
@Composable
private fun DotCalcHistory(rows: List<AttendanceDetail>) {
    val c = LocalDot.current
    var open by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f, spring(0.85f, 400f), label = "dotHistoryChevron")
    val chevron = remember { Lucide.ChevronDown.restroked(1.4f) }
    DotCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("History", style = DotType.cardTitle, color = c.text, modifier = Modifier.weight(1f))
            MonoLabel("${rows.size} ${if (rows.size == 1) "class" else "classes"}", style = DotType.labelSmall, color = c.textSecondary)
            Spacer(Modifier.width(8.dp))
            Icon(chevron, if (open) "Collapse" else "Expand", Modifier.size(20.dp).graphicsLayer { rotationZ = turn }, tint = c.textSecondary)
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp)) {
                rows.forEachIndexed { i, d ->
                    if (i > 0) DotDivider()
                    val st = d.status.trim().lowercase()
                    val tone = when (st) {
                        "present" -> c.text
                        "absent" -> c.accent
                        else -> c.textSecondary
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(d.date, style = DotType.body, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (d.dayTime.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                MonoLabel(d.dayTime, style = DotType.labelSmall, color = c.textTertiary)
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            Modifier.clip(CircleShape).border(1.dp, if (st == "absent") c.accent else c.outlineStrong, CircleShape)
                                .padding(horizontal = 11.dp, vertical = 4.dp),
                        ) { MonoLabel(d.status.ifBlank { "-" }, color = tone, style = DotType.labelSmall) }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ the month calendar

/**
 * A month of day-wise attendance in the Dot style: a solid white dot on days you attended, a red ring on days
 * you missed, a plain number on days without a class, and a thin ring around today. Only months that contain a
 * marked class are offered, opened on this month (or the latest one); arrows or a swipe change the month.
 */
@Composable
internal fun DotAttendanceMonthCard(details: List<AttendanceDetail>, emptyReason: EmptyReason, modifier: Modifier = Modifier) {
    val c = LocalDot.current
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

    DotCard(modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
        if (months.isEmpty()) {
            DotCalEmptyNote(if (details.isNotEmpty() && emptyReason == EmptyReason.NotPosted) null else emptyReason)
            return@DotCard
        }
        val ticks = rememberTicks()
        val start = remember(months) {
            val i = months.indexOf(YearMonth.now())
            if (i >= 0) i else months.lastIndex
        }
        var index by rememberSaveable(months.size) { mutableIntStateOf(start) }
        index = index.coerceIn(months.indices)
        val month = months[index]
        val inMonth = byDay.filterKeys { YearMonth.from(it) == month }
        val go = { to: Int -> if (to in months.indices && to != index) { ticks.select(); index = to } }
        val left = remember { Lucide.ChevronLeft.restroked(1.4f) }
        val right = remember { Lucide.ChevronRight.restroked(1.4f) }

        Row(verticalAlignment = Alignment.CenterVertically) {
            DotCalArrow(left, "Previous month", index > 0) { go(index - 1) }
            Column(Modifier.weight(1f).padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "${month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${month.year}",
                    style = DotType.cardTitle, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                MonoLabel("${inMonth.values.count { it }} of ${inMonth.size} classes attended", style = DotType.labelSmall, color = c.textSecondary)
            }
            DotCalArrow(right, "Next month", index < months.lastIndex) { go(index + 1) }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth()) {
            for (l in listOf("M", "T", "W", "T", "F", "S", "S")) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { MonoLabel(l, style = DotType.labelSmall, color = c.textTertiary) }
            }
        }
        Spacer(Modifier.height(6.dp))
        // Swiping the grid changes the month; nothing follows the finger, the grid just cross-fades.
        Box(Modifier.fillMaxWidth().swipeBetween(onPrev = { go(index - 1) }, onNext = { go(index + 1) })) {
            AnimatedContent(
                month,
                transitionSpec = { fadeIn(tween(160, delayMillis = 40)) togetherWith fadeOut(tween(90)) },
                label = "dotMonth",
            ) { m -> DotCalMonthGrid(m, byDay) }
        }
        Spacer(Modifier.height(12.dp))
        DotDivider()
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(c.invert))
            Spacer(Modifier.width(7.dp))
            MonoLabel("Attended", style = DotType.labelSmall)
            Spacer(Modifier.width(18.dp))
            Box(Modifier.size(10.dp).clip(CircleShape).border(1.5.dp, c.accent, CircleShape))
            Spacer(Modifier.width(7.dp))
            MonoLabel("Missed", style = DotType.labelSmall)
            if (months.size > 1) {
                Spacer(Modifier.width(18.dp))
                MonoLabel("${index + 1}/${months.size}", style = DotType.labelSmall, color = c.textTertiary)
            }
        }
    }
}

@Composable
private fun DotCalArrow(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val c = LocalDot.current
    Box(
        Modifier.size(40.dp).clip(CircleShape).border(1.dp, if (enabled) c.outlineStrong else c.outline, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, Modifier.size(20.dp), tint = if (enabled) c.text else c.textTertiary) }
}

@Composable
private fun DotCalEmptyNote(reason: EmptyReason?) {
    val c = LocalDot.current
    val text = when (reason) {
        EmptyReason.Loading -> "Loading your attendance history..."
        EmptyReason.Failed -> "Couldn't reach VTOP for this course."
        EmptyReason.NotPosted -> "No day-wise attendance posted yet."
        null -> "VTOP sent records, but their dates couldn't be read."
    }
    val off = remember { Lucide.CloudOff.restroked(1.4f) }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (reason == EmptyReason.Failed) {
            Icon(off, null, Modifier.size(18.dp), tint = c.accent)
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = DotType.bodySmall, color = c.textSecondary)
    }
}

@Composable
private fun DotCalMonthGrid(month: YearMonth, byDay: Map<LocalDate, Boolean>) {
    val c = LocalDot.current
    val leading = month.atDay(1).dayOfWeek.value - 1 // Monday first
    val rows = (leading + month.lengthOfMonth() + 6) / 7
    val today = remember { LocalDate.now() }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(rows) { r ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val day = r * 7 + col - leading + 1
                    Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) {
                        if (day in 1..month.lengthOfMonth()) {
                            val date = month.atDay(day)
                            val state = byDay[date]
                            val isToday = date == today
                            val fill: Color = if (state == true) c.invert else Color.Transparent
                            val ring: Color? = when {
                                state == false -> c.accent
                                state == null && isToday -> c.outlineStrong
                                else -> null
                            }
                            val ink: Color = when {
                                state == true -> c.onInvert
                                state == false -> c.accent
                                isToday -> c.text
                                else -> c.textTertiary
                            }
                            Box(
                                Modifier.size(36.dp).clip(CircleShape).background(fill)
                                    .let { if (ring != null) it.border(1.5.dp, ring, CircleShape) else it },
                                contentAlignment = Alignment.Center,
                            ) { Text("$day", style = DotType.data.copy(fontSize = 13.sp), color = ink, maxLines = 1) }
                        }
                    }
                }
            }
        }
    }
}

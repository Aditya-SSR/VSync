package com.minimallabs.vsync.feature.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Rocket
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.ui.CenterLoader
import com.minimallabs.vsync.ui.DayFormat
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.rememberTicks
import com.minimallabs.vsync.ui.swipeBetween
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotColors
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotGroup
import com.minimallabs.vsync.ui.dot.DotPillButton
import com.minimallabs.vsync.ui.dot.DotRow
import com.minimallabs.vsync.ui.dot.DotTileShape
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

// The academic calendar in the Dot style: the month is a dot-matrix grid. Today is lit (a white disc), the day
// you picked wears a ring, and what a day holds is a small mark under its number (a dot, a ring, a bar; red only
// for an exam). The events of the day (or of the month) are a quiet list below.

private val CalChevronLeft: ImageVector by lazy { Lucide.ChevronLeft.restroked(1.4f) }
private val CalChevronRight: ImageVector by lazy { Lucide.ChevronRight.restroked(1.4f) }
private val CalRocket: ImageVector by lazy { Lucide.Rocket.restroked(1.4f) }

private val CAL_CELL = 52.dp

private fun calKindName(kind: CalendarDayKind) = when (kind) {
    CalendarDayKind.Instructional -> "Instructional"
    CalendarDayKind.Holiday -> "Holiday"
    CalendarDayKind.NoClasses -> "No classes"
    CalendarDayKind.Exam -> "Exam"
    CalendarDayKind.Countdown -> "Countdown"
    CalendarDayKind.Event -> "Event"
    CalendarDayKind.Outing -> "Outing"
}

private fun calMarked(chips: List<CalendarChip>) =
    chips.filter { !CalendarEventClassifier.isOrdinarySunday(it) && CalendarEventClassifier.isMarked(it.kind) }

/** The mark of a kind, drawn around [center]: dot = holiday, dim dot = no classes, red dot = exam, ring = event, bar = yours. */
private fun DrawScope.calDrawMark(kind: CalendarDayKind, center: Offset, c: DotColors) {
    val r = 2.2.dp.toPx()
    val barW = 9.dp.toPx()
    val barH = 3.dp.toPx()
    val barTop = Offset(center.x - barW / 2f, center.y - barH / 2f)
    when (kind) {
        CalendarDayKind.Holiday -> drawCircle(c.text, r, center)
        CalendarDayKind.NoClasses -> drawCircle(c.textTertiary, r, center)
        CalendarDayKind.Exam -> drawCircle(c.accent, r, center)
        CalendarDayKind.Event -> drawCircle(c.textSecondary, r, center, style = Stroke(1.dp.toPx()))
        CalendarDayKind.Countdown -> drawRoundRect(c.text, barTop, Size(barW, barH), CornerRadius(barH / 2f))
        CalendarDayKind.Outing -> drawRoundRect(c.textSecondary, barTop, Size(barW, barH), CornerRadius(barH / 2f), style = Stroke(1.dp.toPx()))
        CalendarDayKind.Instructional -> drawCircle(c.outlineStrong, r, center)
    }
}

@Composable
private fun CalMark(kind: CalendarDayKind) {
    val c = LocalDot.current
    Canvas(Modifier.size(12.dp)) { calDrawMark(kind, Offset(size.width / 2f, size.height / 2f), c) }
}

@Composable
internal fun DotCalendarPage() {
    val c = LocalDot.current
    val scope = rememberCoroutineScope()
    val ticks = rememberTicks()
    LaunchedEffect(Unit) { runCatching { CalendarRepo.ensureLoaded() } }
    val months = CalendarRepo.decoratedNow()
    val today = remember { LocalDate.now() }
    var index by remember(months.size) {
        mutableIntStateOf(months.indexOfFirst { it.year == today.year && it.month == today.monthValue }.coerceAtLeast(0))
    }
    var selected by remember { mutableStateOf<LocalDate?>(null) }

    Page(
        "Calendar",
        subtitle = if (months.isEmpty()) null else "${months.first().label}  –  ${months.last().label}",
        onRefresh = { scope.launch { runCatching { CalendarRepo.refresh() } } },
        refreshing = CalendarRepo.loading,
    ) {
        if (months.isEmpty()) {
            when {
                CalendarRepo.loading -> CenterLoader()
                CalendarRepo.error != null -> CalEmpty("Couldn't load the calendar", CalendarRepo.error, "Retry") { scope.launch { runCatching { CalendarRepo.refresh() } } }
                else -> CalEmpty("No calendar yet", "Fetch the academic calendar from VTOP.", "Load") { scope.launch { runCatching { CalendarRepo.refresh() } } }
            }
            return@Page
        }
        val last = months.lastIndex
        fun go(to: Int) {
            if (to in 0..last && to != index) { ticks.select(); index = to; selected = null }
        }
        val month = months[index.coerceIn(0, last)]

        CalGlance(months, today)

        // The month: chevrons around its name, then the dot-matrix grid. Swipe it sideways too.
        DotCard(
            Modifier.swipeBetween(onPrev = { go(index - 1) }, onNext = { go(index + 1) }),
            padding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CalStep(CalChevronLeft, "Previous month", index > 0) { go(index - 1) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedContent(month.label, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) }, label = "dotMonthTitle") { label ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            MonoLabel(label.substringAfterLast(' '), style = DotType.labelSmall)
                            Spacer(Modifier.height(2.dp))
                            Text(label.substringBeforeLast(' '), style = DotType.cardTitle, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    val markedDays = calMarked(month.chips).map { it.date }.distinct().size
                    Spacer(Modifier.height(2.dp))
                    MonoLabel(
                        if (markedDays == 0) "Nothing marked" else "$markedDays marked ${if (markedDays == 1) "day" else "days"}",
                        color = c.textTertiary, style = DotType.labelSmall,
                    )
                }
                CalStep(CalChevronRight, "Next month", index < last) { go(index + 1) }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth()) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { i, l ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        MonoLabel(l, color = if (i == 6) c.textTertiary else c.textSecondary, style = DotType.labelSmall)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            DotDivider()
            Spacer(Modifier.height(6.dp))
            AnimatedContent(
                targetState = index,
                transitionSpec = {
                    val s = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(280)) { s * it / 4 } + fadeIn(tween(240))) togetherWith
                        (slideOutHorizontally(tween(220)) { -s * it / 4 } + fadeOut(tween(160)))
                },
                label = "dotMonthGrid",
            ) { i ->
                CalMonthGrid(months[i.coerceIn(0, last)], today, selected) { d ->
                    ticks.select()
                    selected = if (selected == d) null else d
                }
            }
            // The legend names only the marks used this month.
            val kinds = calMarked(month.chips).map { it.kind }.distinct()
            if (kinds.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                DotDivider()
                Spacer(Modifier.height(12.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    for (k in kinds) Row(verticalAlignment = Alignment.CenterVertically) {
                        CalMark(k)
                        Spacer(Modifier.width(6.dp))
                        MonoLabel(calKindName(k), style = DotType.labelSmall, color = if (k == CalendarDayKind.Exam) c.accent else c.textSecondary)
                    }
                }
            }
        }

        // The day's events (or the month's marked ones).
        val list = (selected?.let { month.chipsOn(it) } ?: month.chips)
            .filter { !CalendarEventClassifier.isOrdinarySunday(it) && (selected != null || CalendarEventClassifier.isMarked(it.kind)) }
        MonoLabel(selected?.format(DayFormat) ?: month.label.substringBefore(' '), Modifier.padding(start = 14.dp, top = 6.dp))
        AnimatedContent(
            targetState = selected to index,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
            label = "dotEvents",
        ) { _ ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (list.isEmpty()) {
                    DotCard {
                        Text(
                            if (selected != null) "Nothing marked on ${selected!!.format(DayFormat)}." else "Nothing marked this month.",
                            style = DotType.body, color = c.textSecondary,
                        )
                    }
                } else {
                    DotGroup { for (chip in list) row { CalEventRow(chip) } }
                }
            }
        }

        // Your own countdowns and outings can sit on the calendar too.
        DotGroup {
            row {
                DotRow(
                    "Show countdowns", "Countdowns and outings on the calendar", CalRocket,
                    checked = !App.prefs.hideCalendarCountdowns,
                    onCheckedChange = { on -> App.updatePrefs { it.copy(hideCalendarCountdowns = !on) } },
                )
            }
        }
        Text(
            "Your countdowns and outings appear on the days they fall on.",
            Modifier.padding(horizontal = 14.dp), style = DotType.bodySmall, color = c.textTertiary,
        )
    }
}

@Composable
private fun CalEmpty(title: String, message: String?, action: String, onAction: () -> Unit) {
    val c = LocalDot.current
    DotCard {
        MonoLabel("Calendar", style = DotType.labelSmall)
        Spacer(Modifier.height(10.dp))
        Text(title, style = DotType.cardTitle, color = c.text)
        if (message != null) {
            Spacer(Modifier.height(4.dp))
            Text(message, style = DotType.bodySmall, color = c.textSecondary)
        }
        Spacer(Modifier.height(16.dp))
        DotPillButton(action, Modifier.fillMaxWidth(), filled = true, onClick = onAction)
    }
}

@Composable
private fun CalStep(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val c = LocalDot.current
    Box(
        Modifier.size(44.dp).clip(CircleShape).border(1.dp, if (enabled) c.outlineStrong else c.outline, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, Modifier.size(20.dp), tint = if (enabled) c.text else c.textTertiary) }
}

/** Two tiles on top: teaching days left in the term, and what is coming next (exam, else a break). */
@Composable
private fun CalGlance(months: List<CalendarMonth>, today: LocalDate) {
    val c = LocalDot.current
    val glance: Pair<Int?, String> = remember(months, today) {
        val end = TermEnd.of(months, today)
        if (end == null) Pair<Int?, String>(null, "") else {
            val closed = AttendanceProjection.closedDays(months)
            var n = 0
            var d = today
            while (d.isBefore(end.date)) {
                if (d.dayOfWeek != DayOfWeek.SUNDAY && d !in closed) n++
                d = d.plusDays(1)
            }
            Pair<Int?, String>(n, (if (end.isFat) "until FAT, " else "until term end, ") + end.date.format(DayFormat))
        }
    }
    val left = glance.first
    val endLabel = glance.second
    val next = remember(months, today) {
        val all = months.flatMap { it.chips }.filter { !it.date.isBefore(today) && !CalendarEventClassifier.isOrdinarySunday(it) }
        all.filter { it.kind == CalendarDayKind.Exam }.minByOrNull { it.date }
            ?: all.filter { it.kind == CalendarDayKind.Holiday || it.kind == CalendarDayKind.NoClasses }.minByOrNull { it.date }
    }
    if (left == null && next == null) return
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (left != null) DotCard(Modifier.weight(1f).fillMaxHeight(), shape = DotTileShape, padding = PaddingValues(18.dp)) {
            MonoLabel("Teaching days left", style = DotType.labelSmall, maxLines = 2)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(14.dp))
            Text("$left", style = DotType.stat, color = c.text, maxLines = 1)
            Spacer(Modifier.height(8.dp))
            MonoLabel(endLabel, color = c.textSecondary, style = DotType.labelSmall, maxLines = 3)
        }
        if (next != null) {
            val isExam = next.kind == CalendarDayKind.Exam
            val days = ChronoUnit.DAYS.between(today, next.date).toInt()
            DotCard(Modifier.weight(1f).fillMaxHeight(), shape = DotTileShape, padding = PaddingValues(18.dp)) {
                MonoLabel(if (isExam) "Next exam" else "Next break", color = if (isExam) c.accent else c.textSecondary, style = DotType.labelSmall)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$days", style = DotType.stat, color = if (isExam) c.accent else c.text, maxLines = 1)
                    MonoLabel(
                        if (days == 0) "today" else if (days == 1) "day" else "days",
                        Modifier.padding(start = 6.dp, bottom = 8.dp), color = c.textSecondary, style = DotType.labelSmall,
                    )
                }
                Spacer(Modifier.height(8.dp))
                MonoLabel(next.title, color = c.textSecondary, style = DotType.labelSmall, maxLines = 2)
            }
        }
    }
}

/** One month as a dot-matrix grid of day cells. */
@Composable
private fun CalMonthGrid(month: CalendarMonth, today: LocalDate, selected: LocalDate?, onPick: (LocalDate) -> Unit) {
    val first = month.firstDay
    val lead = first.dayOfWeek.value - 1
    val length = first.lengthOfMonth()
    val cells = lead + length
    Column {
        for (row in 0 until (cells + 6) / 7) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val dayNum = row * 7 + col - lead + 1
                    Box(Modifier.weight(1f).height(CAL_CELL), contentAlignment = Alignment.Center) {
                        if (dayNum in 1..length) {
                            val date = first.withDayOfMonth(dayNum)
                            CalDayCell(date, month, today, date == selected) { onPick(date) }
                        }
                    }
                }
            }
        }
    }
}

/** The number in a disc (lit white when it is today, ringed when picked) and the marks of the day beneath it. */
@Composable
private fun CalDayCell(date: LocalDate, month: CalendarMonth, today: LocalDate, isSel: Boolean, onClick: () -> Unit) {
    val c = LocalDot.current
    val chips = month.chipsOn(date)
    val marks = calMarked(chips).sortedByDescending { it.precedence }.map { it.kind }.distinct().take(3)
    val isToday = date == today
    val sunday = date.dayOfWeek == DayOfWeek.SUNDAY
    val ink = when {
        isToday -> c.onInvert
        marks.isNotEmpty() -> c.text
        sunday -> c.textTertiary
        else -> c.textSecondary
    }
    Column(
        Modifier.fillMaxWidth().height(CAL_CELL).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape)
                .let { if (isToday) it.background(c.invert) else it }
                .let { if (isSel) it.border(1.5.dp, if (isToday) c.bg else c.text, CircleShape) else it },
            contentAlignment = Alignment.Center,
        ) {
            Text("${date.dayOfMonth}", style = DotType.data, color = ink, maxLines = 1)
        }
        Spacer(Modifier.height(3.dp))
        if (marks.isEmpty()) Spacer(Modifier.height(6.dp))
        else Canvas(Modifier.size(width = (11 * marks.size).dp, height = 6.dp)) {
            marks.forEachIndexed { i, k -> calDrawMark(k, Offset(11.dp.toPx() * (i + 0.5f), size.height / 2f), c) }
        }
    }
}

/** An event: the date on the left, the title and detail, and its kind with its mark. */
@Composable
private fun CalEventRow(chip: CalendarChip) {
    val c = LocalDot.current
    val kind = chip.kind
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.Top) {
        Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${chip.date.dayOfMonth}", style = DotType.cardTitle, color = c.text, maxLines = 1)
            MonoLabel(chip.date.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, Locale.ENGLISH), color = c.textTertiary, style = DotType.labelSmall)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(chip.title, style = DotType.body, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val sub = listOfNotNull(chip.subtitle, chip.detail?.takeIf { it.isNotBlank() && !it.equals(chip.title, true) }).joinToString(" · ")
            if (sub.isNotBlank()) Text(sub, style = DotType.bodySmall, color = c.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CalMark(kind)
                Spacer(Modifier.width(6.dp))
                MonoLabel(calKindName(kind), color = if (kind == CalendarDayKind.Exam) c.accent else c.textSecondary, style = DotType.labelSmall)
            }
        }
    }
}

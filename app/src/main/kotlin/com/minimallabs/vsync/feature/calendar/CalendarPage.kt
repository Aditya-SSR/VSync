package com.minimallabs.vsync.feature.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.ui.AppCard
import com.minimallabs.vsync.ui.Blob
import com.minimallabs.vsync.ui.CenterLoader
import com.minimallabs.vsync.ui.CountText
import com.minimallabs.vsync.ui.DayFormat
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.EmptyState
import com.minimallabs.vsync.ui.Group
import com.minimallabs.vsync.ui.ListRow
import com.minimallabs.vsync.ui.LocalStatus
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.Lucide
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.Pill
import com.minimallabs.vsync.ui.SectionTitle
import com.minimallabs.vsync.ui.ShapeTile
import com.minimallabs.vsync.ui.rememberTicks
import com.minimallabs.vsync.ui.staggerIn
import com.minimallabs.vsync.ui.swipeBetween
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

// ------------------------------------------------------------------ colours by kind

/** The solid colour of a kind: legend pills and dots. */
@Composable
fun kindColor(kind: CalendarDayKind): Color {
    val s = LocalStatus.current
    val scheme = MaterialTheme.colorScheme
    return when (kind) {
        CalendarDayKind.Instructional -> scheme.primary
        CalendarDayKind.Holiday -> scheme.tertiary
        CalendarDayKind.NoClasses -> scheme.outline
        CalendarDayKind.Exam -> s.danger
        CalendarDayKind.Countdown -> scheme.primary
        CalendarDayKind.Event -> scheme.secondary
        CalendarDayKind.Outing -> s.warning
    }
}

/** The soft fill behind a day (or event tile) of this kind; transparent for ordinary teaching days. */
@Composable
private fun kindFill(kind: CalendarDayKind?): Color {
    val s = LocalStatus.current
    val scheme = MaterialTheme.colorScheme
    return when (kind) {
        null, CalendarDayKind.Instructional -> Color.Transparent
        CalendarDayKind.Holiday -> scheme.tertiaryContainer
        CalendarDayKind.NoClasses -> scheme.surfaceContainerHighest
        CalendarDayKind.Exam -> s.dangerContainer
        CalendarDayKind.Countdown -> scheme.primaryContainer
        CalendarDayKind.Event -> scheme.secondaryContainer
        CalendarDayKind.Outing -> s.warningContainer
    }
}

/** Text on [kindFill]. */
@Composable
private fun kindOn(kind: CalendarDayKind?): Color {
    val s = LocalStatus.current
    val scheme = MaterialTheme.colorScheme
    return when (kind) {
        null, CalendarDayKind.Instructional -> scheme.onSurface
        CalendarDayKind.Holiday -> scheme.onTertiaryContainer
        CalendarDayKind.NoClasses -> scheme.onSurfaceVariant
        CalendarDayKind.Exam -> s.danger
        CalendarDayKind.Countdown -> scheme.onPrimaryContainer
        CalendarDayKind.Event -> scheme.onSecondaryContainer
        CalendarDayKind.Outing -> s.warning
    }
}

private fun kindName(kind: CalendarDayKind) = when (kind) {
    CalendarDayKind.Instructional -> "Instructional"
    CalendarDayKind.Holiday -> "Holiday"
    CalendarDayKind.NoClasses -> "No classes"
    CalendarDayKind.Exam -> "Exam"
    CalendarDayKind.Countdown -> "Countdown"
    CalendarDayKind.Event -> "Event"
    CalendarDayKind.Outing -> "Outing"
}

// ------------------------------------------------------------------ the page

@Composable
fun CalendarPage() {
    if (App.prefs.uiStyle == "dot") { DotCalendarPage(); return }
    val scope = rememberCoroutineScope()
    val ticks = rememberTicks()
    LaunchedEffect(Unit) { runCatching { CalendarRepo.ensureLoaded() } }
    val months = CalendarRepo.decoratedNow()
    val today = remember { LocalDate.now() }
    var index by remember(months.size) {
        // Open on this month when the calendar has it.
        mutableIntStateOf(months.indexOfFirst { it.year == today.year && it.month == today.monthValue }.coerceAtLeast(0))
    }
    var selected by remember { mutableStateOf<LocalDate?>(null) }

    // Pull down to refresh: no button.
    Page(
        "Calendar",
        onRefresh = { scope.launch { runCatching { CalendarRepo.refresh() } } },
        refreshing = CalendarRepo.loading,
    ) {
        if (months.isEmpty()) {
            when {
                CalendarRepo.loading -> CenterLoader()
                CalendarRepo.error != null -> EmptyState("Couldn't load the calendar", CalendarRepo.error, "Retry") { scope.launch { runCatching { CalendarRepo.refresh() } } }
                else -> EmptyState("No calendar yet", "Fetch the academic calendar from VTOP.", "Load") { scope.launch { runCatching { CalendarRepo.refresh() } } }
            }
            return@Page
        }
        val last = months.lastIndex
        fun go(to: Int) {
            if (to in 0..last && to != index) { ticks.select(); index = to; selected = null }
        }
        val month = months[index.coerceIn(0, last)]

        Box(Modifier.staggerIn(0, "cal")) { Glance(months, today) }

        // Month header: tonal round buttons around a title that fades between months.
        Row(Modifier.fillMaxWidth().staggerIn(1, "cal"), verticalAlignment = Alignment.CenterVertically) {
            NavButton(Lucide.ChevronLeft, "Previous month", enabled = index > 0) { go(index - 1) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedContent(month.label, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) }, label = "monthTitle") { label ->
                    Text(label, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                }
                val marked = month.chips.filter { !CalendarEventClassifier.isOrdinarySunday(it) && CalendarEventClassifier.isMarked(it.kind) }.map { it.date }.distinct().size
                Detail(if (marked == 0) "Nothing marked" else "$marked marked ${if (marked == 1) "day" else "days"}")
            }
            NavButton(Lucide.ChevronRight, "Next month", enabled = index < last) { go(index + 1) }
        }

        // The grid slides sideways between months; swipe it too.
        AppCard(
            Modifier.staggerIn(2, "cal").swipeBetween(onPrev = { go(index - 1) }, onNext = { go(index + 1) }),
            padding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
        ) {
            Row(Modifier.fillMaxWidth()) {
                for (l in listOf("M", "T", "W", "T", "F", "S", "S")) {
                    Box(Modifier.weight(1f).padding(bottom = 6.dp), contentAlignment = Alignment.Center) {
                        Text(l, style = MaterialTheme.typography.labelMedium, color = LocalTones.current.secondaryLabel)
                    }
                }
            }
            AnimatedContent(
                targetState = index,
                transitionSpec = {
                    val s = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(280)) { s * it / 4 } + fadeIn(tween(240))) togetherWith
                        (slideOutHorizontally(tween(220)) { -s * it / 4 } + fadeOut(tween(160)))
                },
                label = "monthGrid",
            ) { i ->
                MonthGrid(months[i.coerceIn(0, last)], today, selected) { d ->
                    ticks.select()
                    selected = if (selected == d) null else d
                }
            }
            // The legend names only the colours used this month.
            val kinds = month.chips.filter { !CalendarEventClassifier.isOrdinarySunday(it) && CalendarEventClassifier.isMarked(it.kind) }.map { it.kind }.distinct()
            if (kinds.isNotEmpty()) {
                Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (k in kinds) Pill(kindName(k).uppercase(), color = kindColor(k))
                }
            }
        }

        // The day's events (or the month's marked ones).
        val list = (selected?.let { month.chipsOn(it) } ?: month.chips)
            .filter { !CalendarEventClassifier.isOrdinarySunday(it) && (selected != null || CalendarEventClassifier.isMarked(it.kind)) }
        SectionTitle(selected?.format(DayFormat) ?: month.label.substringBefore(' '), Modifier.padding(top = 2.dp))
        AnimatedContent(
            targetState = selected to index,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
            label = "events",
        ) { _ ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (list.isEmpty()) {
                    AppCard(padding = PaddingValues(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ShapeTile(Blob.Cookie6, size = 44.dp, container = MaterialTheme.colorScheme.secondaryContainer) {
                                Icon(Lucide.CalendarDays, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(
                                if (selected != null) "Nothing marked on ${selected!!.format(DayFormat)}." else "Nothing marked this month.",
                                style = MaterialTheme.typography.bodyLarge, color = LocalTones.current.secondaryLabel,
                            )
                        }
                    }
                }
                for (chip in list) EventCard(chip)
            }
        }

        // Your own countdowns and outings can sit on the calendar too.
        Group(footer = "Your countdowns and outings appear on the days they fall on.") {
            row {
                ListRow(
                    "Show countdowns", "Countdowns and outings on the calendar", Lucide.Rocket,
                    checked = !App.prefs.hideCalendarCountdowns,
                    onCheckedChange = { on -> App.updatePrefs { it.copy(hideCalendarCountdowns = !on) } },
                )
            }
        }
    }
}

// ------------------------------------------------------------------ pieces

@Composable
private fun NavButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(scheme.surfaceContainerHigh.copy(alpha = if (enabled) 1f else 0.45f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, Modifier.size(24.dp), tint = if (enabled) scheme.onSurface else LocalTones.current.tertiaryLabel) }
}

/** Two tiles on top: teaching days left in the term, and what is coming next (exam, else a break). */
@Composable
private fun Glance(months: List<CalendarMonth>, today: LocalDate) {
    val scheme = MaterialTheme.colorScheme
    val (left, endLabel) = remember(months, today) {
        val end = TermEnd.of(months, today)
        if (end == null) null to "" else {
            val closed = AttendanceProjection.closedDays(months)
            var n = 0
            var d = today
            while (d.isBefore(end.date)) {
                if (d.dayOfWeek != DayOfWeek.SUNDAY && d !in closed) n++
                d = d.plusDays(1)
            }
            n to ((if (end.isFat) "until FAT, " else "until term end, ") + end.date.format(DayFormat))
        }
    }
    val next = remember(months, today) {
        val all = months.flatMap { it.chips }.filter { !it.date.isBefore(today) && !CalendarEventClassifier.isOrdinarySunday(it) }
        all.filter { it.kind == CalendarDayKind.Exam }.minByOrNull { it.date }
            ?: all.filter { it.kind == CalendarDayKind.Holiday || it.kind == CalendarDayKind.NoClasses }.minByOrNull { it.date }
    }
    if (left == null && next == null) return
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (left != null) Column(
            Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(24.dp)).background(scheme.secondaryContainer).padding(16.dp),
        ) {
            Text("Teaching days left", style = MaterialTheme.typography.labelLarge, color = scheme.onSecondaryContainer.copy(alpha = 0.8f))
            Spacer(Modifier.weight(1f))
            CountText(left, MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp, lineHeight = 40.sp), color = scheme.onSecondaryContainer)
            Text(endLabel, style = MaterialTheme.typography.bodyMedium, color = scheme.onSecondaryContainer.copy(alpha = 0.75f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (next != null) {
            val isExam = next.kind == CalendarDayKind.Exam
            val container = if (isExam) LocalStatus.current.dangerContainer else scheme.tertiaryContainer
            val on = if (isExam) LocalStatus.current.danger else scheme.onTertiaryContainer
            val days = ChronoUnit.DAYS.between(today, next.date).toInt()
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(24.dp)).background(container).padding(16.dp),
            ) {
                Text(if (isExam) "Next exam" else "Next break", style = MaterialTheme.typography.labelLarge, color = on.copy(alpha = 0.85f))
                Spacer(Modifier.weight(1f))
                if (days == 0) Text("Today", style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp, lineHeight = 40.sp), color = on)
                else Row(verticalAlignment = Alignment.Bottom) {
                    CountText(days, MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp, lineHeight = 40.sp), color = on)
                    Text(if (days == 1) " day" else " days", style = MaterialTheme.typography.titleMedium, color = on.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 5.dp))
                }
                Text(next.title, style = MaterialTheme.typography.bodyMedium, color = on.copy(alpha = 0.85f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** One month as rounded-square day cells. */
@Composable
private fun MonthGrid(month: CalendarMonth, today: LocalDate, selected: LocalDate?, onPick: (LocalDate) -> Unit) {
    val first = month.firstDay
    val lead = first.dayOfWeek.value - 1
    val length = first.lengthOfMonth()
    val cells = lead + length
    Column {
        for (row in 0 until (cells + 6) / 7) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val dayNum = row * 7 + col - lead + 1
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp)) {
                        if (dayNum in 1..length) {
                            val date = first.withDayOfMonth(dayNum)
                            DayCell(date, month, today, date == selected) { onPick(date) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, month: CalendarMonth, today: LocalDate, isSel: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val chips = month.chipsOn(date)
    val ring = CalendarEventClassifier.ringKindFor(chips)
    val isToday = date == today
    val shape = RoundedCornerShape(16.dp)
    val fill by animateColorAsState(if (isToday) scheme.primary else kindFill(ring), label = "dayFill")
    val text = when {
        isToday -> scheme.onPrimary
        ring != null -> kindOn(ring)
        date.dayOfWeek == DayOfWeek.SUNDAY -> LocalTones.current.tertiaryLabel
        else -> scheme.onSurface
    }
    val sel by animateFloatAsState(if (isSel) 1f else 0f, tween(160), label = "daySel")
    val multi = chips.count { !CalendarEventClassifier.isOrdinarySunday(it) && CalendarEventClassifier.isMarked(it.kind) } > 1
    Box(
        Modifier.fillMaxSize().clip(shape).clickable(onClick = onClick)
            // today wears a ring around its filled tile
            .let { if (isToday) it.border(2.dp, scheme.primary, shape).padding(3.dp) else it }
            .clip(if (isToday) RoundedCornerShape(13.dp) else shape)
            .background(fill)
            .border((2f * sel).dp, scheme.onSurface.copy(alpha = 0.85f * sel), if (isToday) RoundedCornerShape(13.dp) else shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "${date.dayOfMonth}",
            style = if (isToday || ring != null) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = text,
        )
        if (multi) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(4.dp).clip(CircleShape).background(text.copy(alpha = 0.7f)))
    }
}

/** An event: its date on a tinted tile, the title and detail, and its kind as a tag. */
@Composable
private fun EventCard(chip: CalendarChip) {
    val scheme = MaterialTheme.colorScheme
    val kind = chip.kind
    val tile = if (kind == CalendarDayKind.Instructional) scheme.secondaryContainer else kindFill(kind)
    val on = if (kind == CalendarDayKind.Instructional) scheme.onSecondaryContainer else kindOn(kind)
    AppCard(padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(tile),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text("${chip.date.dayOfMonth}", style = MaterialTheme.typography.titleMedium, color = on)
                Text(chip.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase(), style = MaterialTheme.typography.labelSmall, color = on.copy(alpha = 0.8f))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(chip.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val sub = listOfNotNull(chip.subtitle, chip.detail?.takeIf { it.isNotBlank() && !it.equals(chip.title, true) }).joinToString(" · ")
                if (sub.isNotBlank()) Detail(sub, maxLines = 3)
            }
            Spacer(Modifier.width(10.dp))
            Pill(kindName(kind).uppercase(), color = kindColor(kind))
        }
    }
}

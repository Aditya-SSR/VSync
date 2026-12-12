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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.data.ExamSchedule
import com.minimallabs.vsync.data.ExamSubject
import com.minimallabs.vsync.ui.ErrorLine
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.dot.DotBar
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotCardShape
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotSegmented
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.onLit
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.rememberLoader
import com.minimallabs.vsync.ui.rememberTicks
import com.minimallabs.vsync.ui.swipeBetween
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val DOT_EXAM_KEYS = listOf("CAT1", "CAT2", "FAT")
private val DOT_EXAM_LABELS = listOf("CAT - 1", "CAT - 2", "FAT")

private fun dotExamMonth(d: LocalDate): String =
    d.month.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH).uppercase()

/** "R6C3(27)": the seat's place and number together; "-" when VTOP gave neither. */
private fun dotExamSeat(s: ExamSubject): String {
    val loc = s.seatLocation.trim()
    val no = s.seatNumber.trim()
    return when {
        loc.isEmpty() && no.isEmpty() -> "-"
        no.isEmpty() -> loc
        loc.isEmpty() -> no
        else -> "$loc($no)"
    }
}

/**
 * The Exam Schedule in the Dot style: the next exam as one white hero card with a dotted countdown ring, a
 * CAT 1 / CAT 2 / FAT pill (tap or swipe), a segmented "n of m done" bar, then one outlined card per exam: the
 * date in the dot face, the course, and time / venue / seat as mono readouts. Past exams go quiet; today and a
 * debarred exam are the only red.
 */
@Composable
internal fun DotExamSchedulePage() {
    val loader = rememberLoader<List<ExamSchedule>>()
    val ticks = rememberTicks()
    val schedule = App.user?.examSchedule ?: emptyList()
    val today = LocalDate.now()

    val all = remember(schedule) { schedule.flatMap { b -> b.subjects.map { b.examType.uppercase().trim() to it } } }
    val next = remember(all) {
        all.mapNotNull { (type, s) -> parseExamDate(s.examDate)?.takeIf { !it.isBefore(today) }?.let { Triple(it, type, s) } }
            .minByOrNull { it.first }
    }
    val initial = remember(next) { DOT_EXAM_KEYS.indexOf(next?.second).coerceAtLeast(0) }
    var tab by rememberSaveable(initial) { mutableIntStateOf(initial) }

    Page(
        "Exam Schedule",
        subtitle = "Synced ${timeAgo(App.prefs.examScheduleLastSync ?: App.prefs.lastSync)}",
        onRefresh = { loader.run { ExamRepo.refresh() } },
        refreshing = loader.loading,
    ) {
        loader.error?.let { ErrorLine(it) }
        if (all.isEmpty()) {
            DotExamEmpty("No exams found", "Seems like exams are not scheduled yet!")
            return@Page
        }
        next?.let { (date, type, subject) ->
            DotExamHero(date, type, subject, today) { idx -> if (idx >= 0) { ticks.select(); tab = idx } }
        }
        DotSegmented(DOT_EXAM_LABELS, tab) { ticks.select(); tab = it }
        Box(
            Modifier.fillMaxWidth().swipeBetween(
                onPrev = { if (tab > 0) { ticks.select(); tab-- } },
                onNext = { if (tab < DOT_EXAM_KEYS.lastIndex) { ticks.select(); tab++ } },
            ),
        ) {
            AnimatedContent(tab, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "dotExamTab") { t ->
                val key = DOT_EXAM_KEYS[t]
                val subjects = (schedule.firstOrNull { it.examType.uppercase().trim() == key }?.subjects ?: emptyList())
                    .sortedBy { parseExamDate(it.examDate) ?: LocalDate.MAX }
                DotExamTab(t, subjects, today)
            }
        }
    }
}

@Composable
private fun DotExamEmpty(title: String, message: String) {
    val c = LocalDot.current
    Column(Modifier.fillMaxWidth().padding(vertical = 44.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(DotIcons.Exams, null, Modifier.size(34.dp), tint = c.textTertiary)
        Spacer(Modifier.height(16.dp))
        Text(title, style = DotType.cardTitle, color = c.text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, style = DotType.bodySmall, color = c.textSecondary, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DotExamTab(index: Int, subjects: List<ExamSubject>, today: LocalDate) {
    if (subjects.isEmpty()) {
        DotExamEmpty("No ${DOT_EXAM_LABELS[index]} exams listed", "VTOP has not published this schedule yet.")
        return
    }
    val done = subjects.count { parseExamDate(it.examDate)?.isBefore(today) == true }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DotExamProgress(done, subjects.size)
        subjects.forEach { DotExamCard(it, today) }
    }
}

/** "2 OF 5 DONE" over one pill per exam, lit for the ones already written. */
@Composable
private fun DotExamProgress(done: Int, total: Int) {
    val c = LocalDot.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonoLabel("$done of $total done", color = c.text)
            Spacer(Modifier.weight(1f))
            MonoLabel("${total - done} to go", style = DotType.labelSmall, color = c.textTertiary)
        }
        Spacer(Modifier.height(10.dp))
        DotBar(if (total > 0) done.toFloat() / total else 0f, segments = total.coerceIn(1, 30), height = 6.dp)
    }
}

/** The next exam: a white card, a dotted ring that fills as the day gets close, and the essentials. */
@Composable
private fun DotExamHero(date: LocalDate, type: String, s: ExamSubject, today: LocalDate, onOpenTab: (Int) -> Unit) {
    val c = LocalDot.current
    val ink = c.onLit
    val days = ChronoUnit.DAYS.between(today, date).toInt()
    val typeIndex = DOT_EXAM_KEYS.indexOf(type)
    // Fuller as the exam nears: nearly empty at 30 days or more, full on the day.
    val fraction = (1f - days / 30f).coerceIn(0.06f, 1f)
    DotCard(Modifier.fillMaxWidth(), onClick = { onOpenTab(typeIndex) }, inverted = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DotRing(
                fraction, size = 116.dp, dots = 36, threshold = null,
                litColor = ink, offColor = ink.copy(alpha = 0.2f),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (days == 0) {
                        Text("TODAY", style = DotType.title.copy(fontSize = 20.sp, lineHeight = 24.sp), color = c.accent, maxLines = 1)
                    } else {
                        Text("$days", style = DotType.stat, color = ink, maxLines = 1)
                        MonoLabel(if (days == 1) "day" else "days", style = DotType.labelSmall, color = ink.copy(alpha = 0.6f))
                    }
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                MonoLabel(
                    "Next exam" + if (typeIndex >= 0) "  ·  ${DOT_EXAM_LABELS[typeIndex]}" else "",
                    style = DotType.labelSmall, color = ink.copy(alpha = 0.6f),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    s.courseName.ifBlank { s.courseCode }, style = DotType.cardTitle.copy(fontSize = 18.sp, lineHeight = 23.sp),
                    color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    listOf(date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)), s.examSession.trim()).filter { it.isNotBlank() }.joinToString("  ·  "),
                    style = DotType.bodySmall, color = ink.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val where = listOf(s.examTime.trim(), s.venue.trim()).filter { it.isNotBlank() && it != "-" }.joinToString("  ·  ")
                if (where.isNotEmpty()) {
                    Text(where, style = DotType.bodySmall, color = ink.copy(alpha = 0.65f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** One exam. Past ones are quiet; a debarred one gets a red outline. */
@Composable
private fun DotExamCard(s: ExamSubject, today: LocalDate) {
    val c = LocalDot.current
    val date = parseExamDate(s.examDate)
    val days = date?.let { ChronoUnit.DAYS.between(today, it).toInt() }
    val debarred = "debar" in "${s.venue} ${s.seatLocation} ${s.seatNumber}".lowercase()
    val finished = days != null && days < 0
    val ink = if (finished) c.textSecondary else c.text
    val dim = if (finished) c.textTertiary else c.textSecondary
    val dateInk = when {
        debarred || days == 0 -> c.accent
        finished -> c.textTertiary
        else -> c.text
    }
    val whenLine = if (date != null) {
        listOf(date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)), s.examSession.trim()).filter { it.isNotBlank() }.joinToString("  ·  ")
    } else {
        listOf(s.examDate.replace('-', ' '), s.examSession.trim()).filter { it.isNotBlank() }.joinToString("  ·  ")
    }
    Column(
        Modifier.fillMaxWidth().clip(DotCardShape).background(c.surface)
            .border(1.dp, if (debarred) c.accent else c.outline, DotCardShape).padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            // The date, day over month, in the dot face.
            Column(Modifier.width(58.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    date?.dayOfMonth?.toString() ?: "-",
                    style = DotType.stat.copy(fontSize = 38.sp, lineHeight = 42.sp), color = dateInk, maxLines = 1,
                )
                Spacer(Modifier.height(4.dp))
                MonoLabel(if (date != null) dotExamMonth(date) else "", style = DotType.labelSmall, color = dim)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                DotExamStatus(days, debarred)
                Spacer(Modifier.height(10.dp))
                Text(
                    s.courseName.ifBlank { "-" }, style = DotType.cardTitle.copy(fontSize = 17.sp, lineHeight = 22.sp),
                    color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(whenLine, style = DotType.bodySmall, color = dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val meta = listOf(s.courseCode, s.courseType, s.slot).map { it.trim() }.filter { it.isNotBlank() }.joinToString("  ·  ")
                if (meta.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    MonoLabel(meta, style = DotType.labelSmall, color = c.textTertiary, maxLines = 2)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        DotDivider()
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DotExamReadout("Time", s.examTime.trim().ifEmpty { "-" }, ink, Modifier.weight(1.8f))
            DotExamReadout("Venue", s.venue.trim().ifEmpty { "-" }, ink, Modifier.weight(1.2f))
            DotExamReadout("Seat", dotExamSeat(s), ink, Modifier.weight(1.4f))
        }
        if (s.reportingTime.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(DotIcons.Clock, null, Modifier.size(14.dp), tint = dim)
                Spacer(Modifier.width(8.dp))
                MonoLabel("Report by ${s.reportingTime.trim()}", style = DotType.labelSmall, color = dim)
            }
        }
    }
}

/** Debarred, scheduled, done, today, or "IN 12 DAYS": an outlined pill with a small dot. */
@Composable
private fun DotExamStatus(days: Int?, debarred: Boolean) {
    val c = LocalDot.current
    val text: String
    val tone: androidx.compose.ui.graphics.Color
    when {
        debarred -> { text = "Debarred"; tone = c.accent }
        days == null -> { text = "Scheduled"; tone = c.textSecondary }
        days < 0 -> { text = "Done"; tone = c.textTertiary }
        days == 0 -> { text = "Today"; tone = c.accent }
        else -> { text = "In $days ${if (days == 1) "day" else "days"}"; tone = c.text }
    }
    val lit = days == 0 || debarred
    Row(
        Modifier.clip(CircleShape).border(1.dp, if (lit) c.accent else c.outlineStrong, CircleShape).padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(tone))
        Spacer(Modifier.width(7.dp))
        MonoLabel(text, color = tone, style = DotType.labelSmall)
    }
}

/** A small mono caption over its value: one of the three readouts under the dotted line. */
@Composable
private fun DotExamReadout(label: String, value: String, ink: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    val c = LocalDot.current
    Column(modifier) {
        MonoLabel(label, style = DotType.labelSmall, color = c.textTertiary)
        Spacer(Modifier.height(4.dp))
        Text(value, style = DotType.bodySmall.copy(fontSize = 14.sp, lineHeight = 19.sp), color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

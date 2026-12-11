package com.minimallabs.vsync.feature.academics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.data.ExamSchedule
import com.minimallabs.vsync.data.ExamSubject
import com.minimallabs.vsync.ui.Blob
import com.minimallabs.vsync.ui.BreathingBlob
import com.minimallabs.vsync.ui.CardShape
import com.minimallabs.vsync.ui.CountText
import com.minimallabs.vsync.ui.EmptyState
import com.minimallabs.vsync.ui.ErrorLine
import com.minimallabs.vsync.ui.LocalStatus
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.Segmented
import com.minimallabs.vsync.ui.ShapeTile
import com.minimallabs.vsync.ui.WavyRing
import com.minimallabs.vsync.ui.rememberLoader
import com.minimallabs.vsync.ui.rememberTicks
import com.minimallabs.vsync.ui.softClickable
import com.minimallabs.vsync.ui.staggerIn
import com.minimallabs.vsync.ui.swipeBetween
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val EXAM_KEYS = listOf("CAT1", "CAT2", "FAT")
private val EXAM_LABELS = listOf("CAT - 1", "CAT - 2", "FAT")
private val EXAM_BLOBS = listOf(Blob.Cookie12, Blob.Clover, Blob.Sunny)

/** "Mon" for a date, in English whatever the phone's language. */
private fun LocalDate.weekdayShort(): String = dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH)

private fun LocalDate.monthShort(): String = month.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH).uppercase()

/** "R6C3(27)": the seat's place and number together; "-" when VTOP gave neither. */
private fun seatOf(s: ExamSubject): String {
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
 * The Exam Schedule in the Pixel look: the next exam featured on top as a countdown, then CAT 1 /
 * CAT 2 / FAT (swipe or tap) with one tonal card per exam: a date blob, the course, a countdown
 * chip, and time, venue and seat. Past exams are quiet; a debarred one turns red. Pull down to
 * refresh.
 */
@Composable
fun ExamSchedulePage() {
    if (App.prefs.uiStyle == "dot") { DotExamSchedulePage(); return }
    val loader = rememberLoader<List<ExamSchedule>>()
    val ticks = rememberTicks()
    val schedule = App.user?.examSchedule ?: emptyList()
    val today = LocalDate.now()

    // Every exam with the block (CAT1 / CAT2 / FAT) it belongs to.
    val all = remember(schedule) { schedule.flatMap { b -> b.subjects.map { b.examType.uppercase().trim() to it } } }
    // The earliest exam that has not happened yet, across all blocks.
    val next = remember(all) {
        all.mapNotNull { (type, s) -> parseExamDate(s.examDate)?.takeIf { !it.isBefore(today) }?.let { Triple(it, type, s) } }
            .minByOrNull { it.first }
    }
    // Open on the block that holds it.
    val initial = remember(next) { EXAM_KEYS.indexOf(next?.second).coerceAtLeast(0) }
    var tab by rememberSaveable(initial) { mutableIntStateOf(initial) }
    // The entrance stagger runs once; switching tabs afterwards only fades.
    var intro by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(700); intro = false }

    Page(
        "Exam Schedule",
        subtitle = "Synced ${timeAgo(App.prefs.examScheduleLastSync ?: App.prefs.lastSync)}",
        onRefresh = { loader.run { ExamRepo.refresh() } },
        refreshing = loader.loading,
    ) {
        loader.error?.let { ErrorLine(it) }
        if (all.isEmpty()) {
            EmptyState("No exams found", "Seems like exams are not scheduled yet!")
            return@Page
        }
        next?.let { (date, type, subject) ->
            Box(if (intro) Modifier.staggerIn(0, "exam-hero") else Modifier) {
                NextExamHero(date, type, subject, today) { idx -> if (idx >= 0) { ticks.select(); tab = idx } }
            }
        }
        Segmented(EXAM_LABELS, tab) { ticks.select(); tab = it }
        // Swipe along the list to move between CAT 1, CAT 2 and FAT; the list only fades.
        Box(
            Modifier.fillMaxWidth().swipeBetween(
                onPrev = { if (tab > 0) { ticks.select(); tab-- } },
                onNext = { if (tab < EXAM_KEYS.lastIndex) { ticks.select(); tab++ } },
            ),
        ) {
            AnimatedContent(tab, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "examTab") { t ->
                val key = EXAM_KEYS[t]
                val subjects = (schedule.firstOrNull { it.examType.uppercase().trim() == key }?.subjects ?: emptyList())
                    .sortedBy { parseExamDate(it.examDate) ?: LocalDate.MAX }
                ExamTab(key, t, subjects, today, intro)
            }
        }
    }
}

@Composable
private fun ExamTab(key: String, index: Int, subjects: List<ExamSubject>, today: LocalDate, intro: Boolean) {
    if (subjects.isEmpty()) {
        EmptyState("No ${EXAM_LABELS[index]} exams listed", "VTOP has not published this schedule yet.")
        return
    }
    val done = subjects.count { parseExamDate(it.examDate)?.isBefore(today) == true }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DoneLine(done, subjects.size)
        subjects.forEachIndexed { i, s ->
            Box(if (intro) Modifier.staggerIn(i + 1, "exam-$key-${s.courseCode}-${s.examDate}") else Modifier) { ExamCard(s, index, today) }
        }
    }
}

/** "2 of 5 done" with a slim bar that fills in from empty once. */
@Composable
private fun DoneLine(done: Int, total: Int) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val f by animateFloatAsState(if (go && total > 0) done.toFloat() / total else 0f, spring(0.9f, 70f), label = "examDone")
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Text("$done of $total done", style = MaterialTheme.typography.labelLarge, color = LocalTones.current.secondaryLabel)
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(scheme.surfaceContainerHighest)) {
            Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(CircleShape).background(scheme.primary))
        }
    }
}

/** The next exam, big: a ring that fills as the day gets close, the days left counting up, and the essentials. */
@Composable
private fun NextExamHero(date: LocalDate, type: String, s: ExamSubject, today: LocalDate, onOpenTab: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val on = scheme.onPrimaryContainer
    val days = ChronoUnit.DAYS.between(today, date).toInt()
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    // Fuller as the exam nears: empty at 30 days or more, full on the day.
    val target = (1f - days / 30f).coerceIn(0.06f, 1f)
    val progress by animateFloatAsState(if (go) target else 0f, spring(0.9f, 60f), label = "heroRing")
    val typeIndex = EXAM_KEYS.indexOf(type)
    Box(Modifier.fillMaxWidth().softClickable { onOpenTab(typeIndex) }.clip(CardShape).background(scheme.primaryContainer)) {
        BreathingBlob(
            Blob.Cookie12, Blob.Sunny, Modifier.align(Alignment.TopEnd).offset(x = 64.dp, y = (-56).dp),
            size = 176.dp, container = on.copy(alpha = 0.07f), millis = 6500,
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            WavyRing(progress, size = 104.dp, color = scheme.primary, track = on.copy(alpha = 0.14f)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (days == 0) {
                        Text("Today", style = MaterialTheme.typography.titleLarge, color = on)
                    } else {
                        CountText(days, MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp, lineHeight = 38.sp), color = on)
                        Text(if (days == 1) "day" else "days", style = MaterialTheme.typography.labelMedium, color = on.copy(alpha = 0.75f))
                    }
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "NEXT EXAM" + if (typeIndex >= 0) "  ·  ${EXAM_LABELS[typeIndex]}" else "",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp), color = on.copy(alpha = 0.75f),
                )
                Spacer(Modifier.height(4.dp))
                Text(s.courseName.ifBlank { s.courseCode }, style = MaterialTheme.typography.titleMedium, color = on, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(
                    listOf(date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)), s.examSession.trim()).filter { it.isNotBlank() }.joinToString("  ·  "),
                    style = MaterialTheme.typography.bodyMedium, color = on.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val where = listOf(s.examTime.trim(), s.venue.trim()).filter { it.isNotBlank() && it != "-" }.joinToString("  ·  ")
                if (where.isNotEmpty()) Text(where, style = MaterialTheme.typography.bodyMedium, color = on.copy(alpha = 0.7f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * One exam. The tone follows the block (CAT 1 secondary, CAT 2 tertiary, FAT primary); a finished
 * exam is a quiet surface and a debarred one is red. Info as in the old card: date, session, title,
 * code, type, slot, time, venue, seat, and the reporting time.
 */
@Composable
private fun ExamCard(s: ExamSubject, typeIndex: Int, today: LocalDate) {
    val scheme = MaterialTheme.colorScheme
    val st = LocalStatus.current
    val date = parseExamDate(s.examDate)
    val days = date?.let { ChronoUnit.DAYS.between(today, it).toInt() }
    val debarred = "debar" in "${s.venue} ${s.seatLocation} ${s.seatNumber}".lowercase()
    val finished = days != null && days < 0
    val (container, on) = when {
        debarred -> st.dangerContainer to st.danger
        finished -> scheme.surfaceContainer to scheme.onSurface.copy(alpha = 0.72f)
        typeIndex == 0 -> scheme.secondaryContainer to scheme.onSecondaryContainer
        typeIndex == 1 -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        else -> scheme.primaryContainer to scheme.onPrimaryContainer
    }
    val whenLine = if (date != null) {
        listOf(date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)), s.examSession.trim()).filter { it.isNotBlank() }.joinToString("  ·  ")
    } else {
        listOf(s.examDate.replace('-', ' '), s.examSession.trim()).filter { it.isNotBlank() }.joinToString("  ·  ")
    }
    Column(Modifier.fillMaxWidth().clip(CardShape).background(container).padding(18.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            // The date as a shape: day over month.
            ShapeTile(EXAM_BLOBS[typeIndex.coerceIn(0, 2)], size = 78.dp, container = on.copy(alpha = 0.12f)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(date?.dayOfMonth?.toString() ?: "-", style = MaterialTheme.typography.headlineMedium, color = on)
                    if (date != null) Text(date.monthShort(), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp), color = on.copy(alpha = 0.8f))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                StatusChip(days, debarred, on)
                Spacer(Modifier.height(8.dp))
                Text(s.courseName.ifBlank { "-" }, style = MaterialTheme.typography.titleMedium, color = on, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(whenLine, style = MaterialTheme.typography.bodyMedium, color = on.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                val meta = listOf(s.courseCode, s.courseType, s.slot).map { it.trim() }.filter { it.isNotBlank() }.joinToString("  ·  ")
                if (meta.isNotEmpty()) Text(meta, style = MaterialTheme.typography.bodySmall, color = on.copy(alpha = 0.7f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(on.copy(alpha = 0.14f)))
        Spacer(Modifier.height(12.dp))
        // Time gets the most room, as in the old card.
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            StatCell("TIME", s.examTime.trim().ifEmpty { "-" }, on, Modifier.weight(1.8f), maxLines = 2)
            StatDivider(on)
            StatCell("VENUE", s.venue.trim().ifEmpty { "-" }, on, Modifier.weight(1.2f), maxLines = 2)
            StatDivider(on)
            StatCell("SEAT", seatOf(s), on, Modifier.weight(1.4f), maxLines = 2)
        }
        if (s.reportingTime.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text("Report by ${s.reportingTime.trim()}", style = MaterialTheme.typography.labelMedium, color = on.copy(alpha = 0.75f))
        }
    }
}

/** Debarred, scheduled, done, today, or "IN 12 DAYS" with the number counting up. */
@Composable
private fun StatusChip(days: Int?, debarred: Boolean, on: Color) {
    val st = LocalStatus.current
    val fg = when {
        debarred -> st.danger
        days == null -> on.copy(alpha = 0.8f)
        days < 0 -> st.success
        days == 0 -> st.warning
        else -> on
    }
    val style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp)
    Box(Modifier.clip(CircleShape).background(fg.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
        when {
            debarred -> Text("DEBARRED", style = style, color = fg, maxLines = 1)
            days == null -> Text("SCHEDULED", style = style, color = fg, maxLines = 1)
            days < 0 -> Text("DONE", style = style, color = fg, maxLines = 1)
            days == 0 -> Text("TODAY", style = style, color = fg, maxLines = 1)
            else -> CountText(days, style, color = fg, prefix = "IN ", suffix = if (days == 1) " DAY" else " DAYS")
        }
    }
}

/** A small caption over its value, as one of the three cells under the card's divider. */
@Composable
private fun StatCell(label: String, value: String, on: Color, modifier: Modifier, maxLines: Int = 1) {
    Column(modifier.padding(horizontal = 6.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp), color = on.copy(alpha = 0.6f))
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, color = on, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatDivider(on: Color) {
    Box(Modifier.padding(horizontal = 3.dp).width(1.dp).fillMaxHeight().background(on.copy(alpha = 0.14f)))
}

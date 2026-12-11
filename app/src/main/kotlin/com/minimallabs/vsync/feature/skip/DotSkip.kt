package com.minimallabs.vsync.feature.skip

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.feature.academics.DotKitButton
import com.minimallabs.vsync.feature.academics.DotKitEmpty
import com.minimallabs.vsync.feature.academics.DotKitSection
import com.minimallabs.vsync.feature.academics.DotKitTag
import com.minimallabs.vsync.ui.DatePickerPopup
import com.minimallabs.vsync.ui.DayFormat
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.TimeFormat
import com.minimallabs.vsync.ui.TimePickerPopup
import com.minimallabs.vsync.ui.dot.DotBar
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.below
import com.minimallabs.vsync.ui.dot.edge
import com.minimallabs.vsync.ui.dot.safe
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The Skip planner in the Dot style: a "trip" card with two moments (leaving, back on) on a dotted line, a hero with
 * the number of classes that would be missed, the days with no classes, then one card per course with its standing
 * after the trip (a segmented bar that is green / amber / red).
 */
@Composable
internal fun DotSkipPage(
    leaveAt: LocalDateTime?,
    returnAt: LocalDateTime?,
    note: String?,
    onLeave: (LocalDateTime) -> Unit,
    onBack: (LocalDateTime) -> Unit,
    onReset: () -> Unit,
    calendarMissing: Boolean,
    calendarLoading: Boolean,
    onRetryCalendar: () -> Unit,
    plan: SkipPlan?,
    isFat: Boolean,
) {
    val c = LocalDot.current
    Page("Skip planner", actions = { if (leaveAt != null) DotKitButton("Reset", onReset) }) {
        Text(
            "Pick when you leave and when you are back. A class counts as missed if it starts between the two times, and the academic calendar takes out holidays.",
            style = DotType.bodySmall, color = c.textSecondary,
        )
        DotCard(Modifier.fillMaxWidth()) {
            DotSkipMoment("Leaving", "Leaving at", leaveAt, lit = true, onChange = onLeave)
            Spacer(Modifier.height(16.dp))
            DotDivider()
            Spacer(Modifier.height(16.dp))
            DotSkipMoment("Back on", "Back at", returnAt, lit = false, onChange = onBack)
            if (note != null) {
                Spacer(Modifier.height(12.dp))
                Text(note, style = DotType.bodySmall, color = c.accent)
            }
        }
        if (calendarMissing) {
            DotCard(Modifier.fillMaxWidth(), padding = PaddingValues(20.dp)) {
                Text(
                    if (calendarLoading) "Loading the academic calendar"
                    else "The academic calendar is not loaded, so holidays are not taken out yet and the plan may count too many classes.",
                    style = DotType.bodySmall, color = c.textSecondary,
                )
                if (!calendarLoading) {
                    Spacer(Modifier.height(14.dp))
                    DotKitButton("Retry", onRetryCalendar)
                }
            }
        }
        when {
            plan == null -> DotKitEmpty(
                "Pick when you are away", "The planner shows which classes you would miss and whether that leaves you above 75%.",
                DotIcons.Calendar,
            )
            plan.isEmpty && plan.closures.isEmpty() -> DotKitEmpty("Nothing on your timetable is held in that window.", icon = DotIcons.Calendar)
            else -> {
                val total = plan.totalMissed
                val anyBelow = plan.rows.any { it.status == SkipStatus.Below }
                DotCard(Modifier.fillMaxWidth()) {
                    MonoLabel(if (total == 1) "Class missed" else "Classes missed", style = DotType.labelSmall)
                    Spacer(Modifier.height(8.dp))
                    Text("%02d".format(total), style = DotType.statLarge, color = if (anyBelow) c.accent else c.text, maxLines = 1)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DotKitTag("${plan.missedTheory} theory", tone = c.text)
                        DotKitTag("${plan.missedLab} lab periods", tone = c.text)
                    }
                    (App.prefs.attendanceLastSync ?: App.prefs.lastSync)?.let {
                        val at = LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault())
                        Spacer(Modifier.height(14.dp))
                        DotDivider()
                        Spacer(Modifier.height(12.dp))
                        MonoLabel(
                            "Attendance synced ${at.format(DateTimeFormatter.ofPattern("d MMM, h:mm a", Locale.ENGLISH))}",
                            style = DotType.labelSmall, color = c.textTertiary, maxLines = 2,
                        )
                    }
                }
                if (plan.closures.isNotEmpty()) {
                    DotCard(Modifier.fillMaxWidth()) {
                        MonoLabel("Not counted, no classes", style = DotType.labelSmall)
                        Spacer(Modifier.height(8.dp))
                        for (cl in plan.closures) {
                            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(cl.date.format(DayFormat), style = DotType.body, color = c.text)
                                    Text("No classes: ${cl.reason}", style = DotType.bodySmall, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.width(10.dp))
                                MonoLabel("saves ${cl.classesSaved}", style = DotType.labelSmall, color = c.textSecondary)
                            }
                        }
                    }
                }
                if (plan.rows.isNotEmpty()) DotKitSection("If you skip these classes")
                for (row in plan.byRisk) DotSkipRow(row, isFat)
                if (plan.rows.isNotEmpty()) {
                    Text(
                        "Assumes you attend every other class. Based on your timetable and the academic calendar.",
                        style = DotType.bodySmall, color = c.textTertiary, modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }
            }
        }
    }
}

/** "Leaving  [Fri, 14 Nov] [9:00 AM]" as two outlined cells; same flow as the Pixel field (time follows the first date). */
@Composable
private fun DotSkipMoment(label: String, timeTitle: String, value: LocalDateTime?, lit: Boolean, onChange: (LocalDateTime) -> Unit) {
    val c = LocalDot.current
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(if (lit) c.text else c.bg).border(1.5.dp, c.text, CircleShape))
        Spacer(Modifier.width(12.dp))
        MonoLabel(label, color = c.textSecondary)
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DotSkipCell(value?.format(DayFormat) ?: "Select a date", DotIcons.Calendar, Modifier.weight(1.35f)) { pickDate = true }
        DotSkipCell(value?.format(TimeFormat) ?: "Time", DotIcons.Clock, Modifier.weight(1f)) { if (value == null) pickDate = true else pickTime = true }
    }
    if (pickDate) DatePickerPopup(value?.toLocalDate(), { pickDate = false }) { d ->
        onChange(LocalDateTime.of(d, value?.toLocalTime() ?: LocalTime.MIDNIGHT))
        if (value == null) pickTime = true
    }
    if (pickTime && value != null) TimePickerPopup(value.toLocalTime(), timeTitle, { pickTime = false }) { t ->
        onChange(LocalDateTime.of(value.toLocalDate(), t))
    }
}

@Composable
private fun DotSkipCell(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalDot.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier.clip(shape).border(1.dp, c.outlineStrong, shape).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = c.textSecondary)
        Spacer(Modifier.width(10.dp))
        Text(text, style = DotType.body, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DotSkipRow(row: SkipPlanRow, isFat: Boolean) {
    val c = LocalDot.current
    val (tone, label) = when (row.status) {
        SkipStatus.Safe -> c.safe to "Safe"
        SkipStatus.AtEdge -> c.edge to "On the edge"
        SkipStatus.Below -> c.below to "Drops below 75%"
    }
    val hint = when (row.status) {
        SkipStatus.Safe -> if (row.canStillSkip > 0) "You could still skip ${row.canStillSkip} more" else null
        SkipStatus.AtEdge -> "No room for another miss"
        SkipStatus.Below -> null
    }
    DotCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), padding = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(row.courseName, style = DotType.cardTitle, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                MonoLabel("${row.courseCode} · ${row.kindLabel}", style = DotType.labelSmall, maxLines = 2)
            }
            Spacer(Modifier.width(10.dp))
            if (row.hasNoHistory) DotKitTag("No records yet") else DotKitTag(label, tone = tone, line = tone)
        }
        Spacer(Modifier.height(14.dp))
        Text("Misses ${row.missed} ${if (row.missed == 1) "class" else "classes"}", style = DotType.body, color = c.text)
        val days = row.days.joinToString("   ") { "${it.date.format(DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH))}: ${it.periods}" }
        if (days.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            MonoLabel(days, style = DotType.labelSmall, color = c.textSecondary, maxLines = 3)
        }
        if (!row.hasNoHistory) {
            Spacer(Modifier.height(16.dp))
            DotBar(row.atEndOfTermPercent / 100f, segments = 30, height = 6.dp, litColor = tone)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DotSkipStat("Now", "${row.currentPercent}%", c.text, Modifier.weight(1f))
                DotSkipStat("After trip", "${row.afterLeavePercent}%", c.text, Modifier.weight(1f))
                DotSkipStat(if (isFat) "By FAT" else "End of term", "${row.atEndOfTermPercent}%", tone, Modifier.weight(1f))
            }
            if (hint != null) {
                Spacer(Modifier.height(12.dp))
                Text(hint, style = DotType.bodySmall, color = c.textSecondary)
            }
        }
    }
}

@Composable
private fun DotSkipStat(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier) {
        MonoLabel(label, style = DotType.labelSmall, maxLines = 2)
        Spacer(Modifier.height(4.dp))
        Text(value, style = DotType.cardTitle, color = color, maxLines = 1)
    }
}

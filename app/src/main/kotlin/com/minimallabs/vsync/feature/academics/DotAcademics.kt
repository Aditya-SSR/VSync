package com.minimallabs.vsync.feature.academics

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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotRed
import com.minimallabs.vsync.ui.dot.safe
import com.minimallabs.vsync.ui.dot.edge
import com.minimallabs.vsync.ui.dot.below
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotTileShape
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Where the whole semester stands against 75 %, from the saved attendance. */
internal class AttendanceSummary(
    val percent: Int?,
    val safe: Int,
    val edge: Int,
    val below: Int,
    val lowestCode: String?,
    val lowestPercent: Int?,
) {
    val atRisk: Boolean get() = below > 0

    companion object {
        fun now(): AttendanceSummary {
            val rows = App.user?.attendance.orEmpty()
            val standings = rows.map { it to AttendanceStanding.of(it) }.filter { it.second.total > 0 }
            if (standings.isEmpty()) return AttendanceSummary(null, 0, 0, 0, null, null)
            val attended = standings.sumOf { it.second.attended }
            val total = standings.sumOf { it.second.total }
            val lowest = standings.minBy { vtopPercent(it.second.attended, it.second.total) }
            return AttendanceSummary(
                percent = vtopPercent(attended, total),
                safe = standings.count { it.second.kind == AdviceKind.CanSkip },
                edge = standings.count { it.second.kind == AdviceKind.AtEdge },
                below = standings.count { it.second.kind == AdviceKind.MustAttend },
                lowestCode = lowest.first.courseCode.ifBlank { lowest.first.courseName },
                lowestPercent = vtopPercent(lowest.second.attended, lowest.second.total),
            )
        }
    }
}

private fun outlinedFor(title: String, fallback: ImageVector): ImageVector = DotIcons.let {
    when (title) {
        "Attendance" -> it.Attendance
        "Marks" -> it.Marks
        "Exam Schedule" -> it.Exams
        "Course Page" -> it.Course
        "Calendar" -> it.Calendar
        "Grades" -> it.Grades
        "Biometric Log" -> it.Biometric
        "DA Upload" -> it.Upload
        "Outing" -> it.Outing
        "Faculty Info" -> it.Faculty
        "Open VTOP" -> it.Web
        "More" -> it.More
        else -> fallback
    }
}

/** The next exam date from the saved schedule, as "14 DEC", or null. */
private fun nextExam(): String? {
    val today = LocalDate.now()
    val next = App.user?.examSchedule.orEmpty().flatMap { it.subjects }
        .mapNotNull { parseExamDate(it.examDate) }.filter { !it.isBefore(today) }.minOrNull() ?: return null
    return next.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))
}

/**
 * The Academics tab in the Dot style: a mono overline and a dot-face title, one hero card with the
 * dotted attendance ring, then a two-column grid of outlined tiles. Red appears only when a course is
 * below 75 %.
 */
@Composable
internal fun DotAcademics(tiles: List<Tile>) {
    val c = LocalDot.current
    val nav = LocalNav.current
    val summary = AttendanceSummary.now()
    val synced = App.prefs.attendanceLastSync ?: App.prefs.lastSync

    Column(Modifier.padding(top = 6.dp)) {
        MonoLabel(if (synced != null) "Synced ${timeAgo(synced)}" else "Not synced yet")
        Spacer(Modifier.height(6.dp))
        Text("ACADEMICS", style = DotType.title, color = c.text, maxLines = 1)
    }

    // Hero: the attendance tile, with the live ring.
    val attendance = tiles.firstOrNull { it.title == "Attendance" }
    DotCard(onClick = attendance?.let { t -> { nav.push(t.open) } }) {
        Row {
            MonoLabel("Attendance", Modifier.weight(1f), color = c.textSecondary)
            MonoLabel("↗", color = c.textTertiary)
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val low = (summary.percent ?: 100) < 75
            DotRing((summary.percent ?: 0) / 100f, size = 148.dp, danger = low) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(summary.percent?.toString() ?: "--", style = DotType.stat, color = if (low) DotRed else c.text, maxLines = 1)
                    MonoLabel("Overall", style = DotType.labelSmall, color = c.textSecondary)
                }
            }
            Spacer(Modifier.width(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat("${summary.safe}", "Safe", if (summary.safe > 0) c.safe else c.textSecondary)
                Stat("${summary.edge}", "Edge", if (summary.edge > 0) c.edge else c.textSecondary)
                Stat("${summary.below}", "Below 75", if (summary.below > 0) c.below else c.textSecondary)
            }
        }
        if (summary.lowestCode != null) {
            Spacer(Modifier.height(16.dp))
            DotDivider()
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel("Lowest", Modifier.weight(1f), style = DotType.labelSmall)
                MonoLabel(
                    "${summary.lowestCode}  ${summary.lowestPercent}%",
                    color = if ((summary.lowestPercent ?: 100) < 75) DotRed else c.text, style = DotType.labelSmall,
                )
            }
        }
    }

    // The grid: Marks, Exams, then the rest, two per row.
    val rest = tiles.filter { it.title != "Attendance" }
    val exam = nextExam()
    val courses = App.user?.marks.orEmpty().map { it.courseTitle }.distinct().size
    rest.chunked(2).forEachIndexed { r, pair ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEachIndexed { k, t ->
                val index = r * 2 + k + 1
                val stat = when (t.title) {
                    "Marks" -> if (courses > 0) "$courses ${if (courses == 1) "course" else "courses"}" else null
                    "Exam Schedule" -> exam?.let { "Next $it" } ?: "None upcoming"
                    else -> null
                }
                DotCard(
                    Modifier.weight(1f).fillMaxHeight().heightIn(min = 132.dp),
                    onClick = { nav.push(t.open) }, shape = DotTileShape, padding = androidx.compose.foundation.layout.PaddingValues(18.dp),
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(outlinedFor(t.title, t.icon), null, Modifier.size(24.dp), tint = c.text)
                        Spacer(Modifier.weight(1f))
                        MonoLabel("%02d".format(index), color = c.textTertiary, style = DotType.labelSmall)
                    }
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.height(18.dp))
                    Text(t.title, style = DotType.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.W500), color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (stat != null) {
                        Spacer(Modifier.height(4.dp))
                        MonoLabel(stat, style = DotType.labelSmall, color = c.textSecondary)
                    }
                }
            }
            if (pair.size == 1) Box(Modifier.weight(1f))
        }
    }
}

@Composable
private fun Stat(value: String, label: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(value, style = DotType.data.copy(fontSize = 22.sp, lineHeight = 24.sp), color = color)
        Spacer(Modifier.width(8.dp))
        MonoLabel(label, style = DotType.labelSmall, color = color)
    }
}

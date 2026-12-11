package com.minimallabs.vsync.feature.academics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.data.Attendance
import com.minimallabs.vsync.feature.skip.SkipPlannerPage
import com.minimallabs.vsync.ui.EmptyState
import com.minimallabs.vsync.ui.ErrorLine
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.rememberLoader
import com.minimallabs.vsync.ui.rememberTicks
import com.minimallabs.vsync.ui.swipeBetween
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotGroup
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotRow
import com.minimallabs.vsync.ui.dot.DotSegmented
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.below
import com.minimallabs.vsync.ui.dot.edge
import com.minimallabs.vsync.ui.dot.safe

/**
 * Attendance in the Dot style: three counts (safe, edge, below 75), the Theory / Lab pill, then one outlined
 * card per course with a dotted ring. Red marks only the courses that are below 75 %.
 */
@Composable
internal fun DotAttendancePage() {
    val nav = LocalNav.current
    val ticks = rememberTicks()
    val loader = rememberLoader<List<Attendance>>()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val all = App.user?.attendance ?: emptyList()
    Page(
        "Attendance", subtitle = "Synced ${timeAgo(App.prefs.attendanceLastSync ?: App.prefs.lastSync)}",
        onRefresh = { loader.run { AttendanceRepo.refresh() } }, refreshing = loader.loading,
    ) {
        loader.error?.let { ErrorLine(it) }
        if (all.isNotEmpty()) Counts(all)
        DotSegmented(listOf("Theory", "Lab"), tab) { ticks.select(); tab = it }
        DotGroup {
            row { DotRow("Want to skip days?", "See what each day costs you", DotIcons.Calendar, onClick = { nav.push { SkipPlannerPage() } }) }
        }
        Box(
            Modifier.fillMaxWidth().heightIn(min = 520.dp).swipeBetween(
                onPrev = { if (tab > 0) { ticks.select(); tab = 0 } },
                onNext = { if (tab < 1) { ticks.select(); tab = 1 } },
            ),
        ) {
            androidx.compose.runtime.key(tab) {
                val filter = if (tab == 0) "Theory" else "Lab"
                // The ones that need attention first.
                val rows = all.filter { it.courseType.contains(filter) }.sortedBy {
                    val s = AttendanceStanding.of(it)
                    if (s.total == 0) 101 else vtopPercent(s.attended, s.total)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (rows.isEmpty()) EmptyState("No $filter courses", "Nothing to show here.")
                    rows.forEach { a -> CourseCard(a) { nav.push { AttendanceCalculatorPage(a) } } }
                }
            }
        }
    }
}

@Composable
private fun Counts(all: List<Attendance>) {
    val c = LocalDot.current
    val standings = all.map { AttendanceStanding.of(it) }
    val safe = standings.count { it.kind == AdviceKind.CanSkip }
    val edge = standings.count { it.kind == AdviceKind.AtEdge }
    val below = standings.count { it.kind == AdviceKind.MustAttend }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for ((n, label, tone) in listOf(Triple(safe, "Safe", c.safe), Triple(edge, "Edge", c.edge), Triple(below, "Below 75", c.below))) {
            DotCard(Modifier.weight(1f), padding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)) {
                Text("$n", style = DotType.stat, color = if (n > 0) tone else c.textTertiary, maxLines = 1)
                Spacer(Modifier.height(8.dp))
                MonoLabel(label, style = DotType.labelSmall, color = c.textSecondary)
            }
        }
    }
}

@Composable
private fun CourseCard(a: Attendance, onClick: () -> Unit) {
    val c = LocalDot.current
    val s = AttendanceStanding.of(a)
    val pct = vtopPercent(s.attended, s.total)
    val low = s.kind == AdviceKind.MustAttend
    val tone = when (s.kind) { AdviceKind.MustAttend -> c.below; AdviceKind.AtEdge -> c.edge; AdviceKind.None -> c.textTertiary; else -> c.safe }
    val delta = pct - 75
    DotCard(onClick = onClick, shape = androidx.compose.foundation.shape.RoundedCornerShape(26.dp), padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DotRing(pct / 100f, size = 68.dp, dots = 28, threshold = null, litColor = tone) {
                Text("$pct", style = DotType.body.copy(fontSize = 16.sp, fontWeight = FontWeight.W500), color = tone, maxLines = 1)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(a.courseName, style = DotType.cardTitle.copy(fontSize = 17.sp, lineHeight = 22.sp), color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                MonoLabel("${a.courseCode}  ·  ${s.attended}/${s.total}", style = DotType.labelSmall)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.clip(CircleShape).border(1.dp, tone, CircleShape).padding(horizontal = 9.dp, vertical = 3.dp)) {
                        MonoLabel(s.advice, color = tone, style = DotType.labelSmall)
                    }
                    Spacer(Modifier.weight(1f))
                    if (s.total > 0) MonoLabel((if (delta >= 0) "+" else "") + "$delta%", color = c.textTertiary, style = DotType.labelSmall)
                }
            }
        }
    }
}

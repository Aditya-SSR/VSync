package com.minimallabs.vsync.feature.academics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.data.Attendance
import com.minimallabs.vsync.feature.calendar.AttendanceProjection
import com.minimallabs.vsync.feature.calendar.CalendarRepo
import com.minimallabs.vsync.feature.skip.SkipPlannerPage
import com.minimallabs.vsync.ui.AppCard
import com.minimallabs.vsync.ui.BarButton
import com.minimallabs.vsync.ui.BarSpinner
import com.minimallabs.vsync.ui.CenterLoader
import com.minimallabs.vsync.ui.CountText
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.EmptyState
import com.minimallabs.vsync.ui.ErrorLine
import com.minimallabs.vsync.ui.Group
import com.minimallabs.vsync.ui.ListRow
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.LocalStatus
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.Pill
import com.minimallabs.vsync.ui.SectionTitle
import com.minimallabs.vsync.ui.Segmented
import com.minimallabs.vsync.ui.StatusPill
import com.minimallabs.vsync.ui.WavyRing
import com.minimallabs.vsync.ui.rememberLoader
import com.minimallabs.vsync.ui.rememberTicks
import com.minimallabs.vsync.ui.softClickable
import com.minimallabs.vsync.ui.staggerIn
import com.minimallabs.vsync.ui.swipeBetween
import androidx.compose.foundation.layout.heightIn
import java.time.LocalDate

@Composable
fun statusColorFor(s: AttendanceStanding): Color = when (s.kind) {
    AdviceKind.MustAttend -> LocalStatus.current.danger
    AdviceKind.AtEdge -> LocalStatus.current.warning
    AdviceKind.CanSkip -> LocalStatus.current.success
    AdviceKind.None -> LocalStatus.current.neutral
}

@Composable
private fun statusContainerFor(s: AttendanceStanding): Color = when (s.kind) {
    AdviceKind.MustAttend -> LocalStatus.current.dangerContainer
    AdviceKind.AtEdge -> LocalStatus.current.warningContainer
    AdviceKind.CanSkip -> LocalStatus.current.successContainer
    AdviceKind.None -> LocalStatus.current.neutralContainer
}

/** A ring showing a percentage: it fills in from zero and the number counts up, with its % sign. */
@Composable
fun PercentRing(percent: Int, color: Color, size: Dp = 54.dp, stroke: Dp = 4.dp, big: Boolean = false, animate: Boolean = true) {
    val track = LocalTones.current.fill
    var go by remember { mutableStateOf(!animate) }
    LaunchedEffect(Unit) { go = true }
    val sweep by animateFloatAsState(if (go) percent.coerceIn(0, 100) * 3.6f else 0f, spring(0.85f, 80f), label = "ring")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = Stroke(stroke.toPx(), cap = StrokeCap.Round)
            val inset = stroke.toPx() / 2
            val arc = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = s)
            if (sweep > 0.5f) drawArc(color, -90f, sweep, false, Offset(inset, inset), arc, style = s)
        }
        CountText(percent, if (big) MaterialTheme.typography.titleLarge else MaterialTheme.typography.labelLarge, suffix = "%")
    }
}

@Composable
fun AttendancePage() {
    if (App.prefs.uiStyle == "dot") { DotAttendancePage(); return }
    val nav = LocalNav.current
    val ticks = rememberTicks()
    val loader = rememberLoader<List<Attendance>>()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val all = App.user?.attendance ?: emptyList()
    Page(
        "Attendance",
        subtitle = "Synced ${timeAgo(App.prefs.attendanceLastSync ?: App.prefs.lastSync)}",
        onRefresh = { loader.run { AttendanceRepo.refresh() } },
        refreshing = loader.loading,
    ) {
        loader.error?.let { ErrorLine(it) }
        if (all.isNotEmpty()) Summary(all)
        Segmented(listOf("Theory", "Lab"), tab) { ticks.select(); tab = it }
        Group {
            row { ListRow("Want to skip days?", "See what each day costs you", Icons.Rounded.EventBusy, onClick = { nav.push { SkipPlannerPage() } }) }
        }
        // A plain crossfade between the two lists: nothing slides or scales, so the text stays crisp.
        // Swipe the list sideways to move between Theory and Lab; the area stays tall so an empty list is still swipeable.
        Box(
            Modifier.fillMaxWidth().heightIn(min = 560.dp).swipeBetween(
                onPrev = { if (tab > 0) { ticks.select(); tab = 0 } },
                onNext = { if (tab < 1) { ticks.select(); tab = 1 } },
            ),
        ) {
        androidx.compose.runtime.key(tab) { val t = tab
            val filter = if (t == 0) "Theory" else "Lab"
            // The ones that need attention first.
            val rows = all.filter { it.courseType.contains(filter) }.sortedBy {
                val s = AttendanceStanding.of(it)
                if (s.total == 0) 101 else vtopPercent(s.attended, s.total)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (rows.isEmpty()) EmptyState("No $filter courses", "Nothing to show here.")
                // Only the first screenful animates its rings; the rest are drawn finished.
                rows.forEachIndexed { i, a -> AttendanceCard(a, animate = i < 6) { nav.push { AttendanceCalculatorPage(a) } } }
            }
        }
        }
    }
}

/** How many courses are safe, on the edge or below: one compact row (no big card). */
@Composable
private fun Summary(all: List<Attendance>) {
    val standings = all.map { AttendanceStanding.of(it) }
    val st = LocalStatus.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        StatPill(standings.count { it.kind == AdviceKind.CanSkip }, "Safe", st.success, st.successContainer, Modifier.weight(1f))
        StatPill(standings.count { it.kind == AdviceKind.AtEdge }, "Edge", st.warning, st.warningContainer, Modifier.weight(1f))
        StatPill(standings.count { it.kind == AdviceKind.MustAttend }, "Below", st.danger, st.dangerContainer, Modifier.weight(1f))
    }
}

@Composable
private fun StatPill(count: Int, label: String, color: Color, container: Color, modifier: Modifier) {
    Row(
        modifier.clip(CircleShape).background(container).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        CountText(count, MaterialTheme.typography.titleLarge, color = color)
        Spacer(Modifier.width(7.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = color.copy(alpha = 0.9f))
    }
}

/** A course at a glance: its percentage as a ring, the name, the count and what to do about it. */
@Composable
private fun AttendanceCard(a: Attendance, animate: Boolean = true, onClick: () -> Unit) {
    val s = AttendanceStanding.of(a)
    val color = statusColorFor(s)
    val pct = vtopPercent(s.attended, s.total)
    val delta = pct - 75
    Row(
        Modifier.fillMaxWidth().softClickable(onClick).clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PercentRing(pct, color, size = 68.dp, stroke = 7.dp, animate = animate)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(a.courseName, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Detail("${a.courseCode}  ·  ${s.attended}/${s.total}")
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(s.advice, color = color, container = statusContainerFor(s))
                Spacer(Modifier.weight(1f))
                if (s.total > 0) Detail((if (delta >= 0) "+" else "") + "$delta%")
            }
        }
    }
}

/** One course: where it stands, a what-if (attend / skip N more), classes left, and day-wise history. */
@Composable
fun AttendanceCalculatorPage(a: Attendance) {
    if (App.prefs.uiStyle == "dot") { DotAttendanceCalculatorPage(a); return }
    val base = AttendanceStanding.of(a)
    var extraAttended by rememberSaveable { mutableIntStateOf(0) }
    var extraSkipped by rememberSaveable { mutableIntStateOf(0) }
    val s = AttendanceStanding(base.attended + extraAttended, base.total + extraAttended + extraSkipped, base.isLab)
    val color = statusColorFor(s)
    val pct = vtopPercent(s.attended, s.total)

    val type = a.courseTypeCode.ifBlank { a.courseType }
    val detail = rememberLoader(AttendanceRepo.cachedDetail(a.courseId, type))
    LaunchedEffect(a.courseId) { detail.run { AttendanceRepo.detail(a.courseId, type) } }

    Page(a.courseName, subtitle = "${a.courseCode}  ·  ${a.courseType}  ·  ${a.faculty}") {
        AppCard(container = statusContainerFor(s)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WavyRing(pct / 100f, size = 124.dp, color = color, track = color.copy(alpha = 0.18f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        CountText(pct, MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp), color = color)
                        Text("%", style = MaterialTheme.typography.titleMedium, color = color, modifier = Modifier.padding(bottom = 5.dp))
                    }
                }
                Spacer(Modifier.width(20.dp))
                Column {
                    Text(s.advice, style = MaterialTheme.typography.titleLarge, color = color)
                    Detail("${s.attended} of ${s.total} attended")
                    if (extraAttended + extraSkipped > 0) Detail("If you attend $extraAttended and skip $extraSkipped more")
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Counter("Attend", extraAttended, Modifier.weight(1f)) { extraAttended = it }
                Counter("Skip", extraSkipped, Modifier.weight(1f)) { extraSkipped = it }
            }
        }
        // Classes left until the next exam VTOP lists (FAT first, else any exam).
        val months = CalendarRepo.months
        val timetable = App.user?.timetable
        val today = LocalDate.now()
        val nextExam = if (months.isEmpty()) null else AttendanceProjection.fatStart(months, today) ?: AttendanceProjection.examStart(months, today)
        val left = if (nextExam == null || timetable == null || a.courseCode.isBlank()) null
        else AttendanceProjection.classesLeftUntil(a.courseCode, timetable, months, today, nextExam)
        Group {
            row {
                ListRow("Classes before CAT/FAT", if (left == null) "Open the Calendar once to work this out" else null,
                    Icons.Rounded.CalendarMonth, value = left?.toString(), chevron = false)
            }
        }
        val rows = detail.value
        // The month calendar, as in the Flutter app: green ring = attended, red ring = missed.
        SectionTitle("Calendar")
        AttendanceMonthCard(
            rows.orEmpty(),
            when {
                rows == null && detail.loading -> EmptyReason.Loading
                rows.isNullOrEmpty() && detail.error != null -> EmptyReason.Failed
                else -> EmptyReason.NotPosted
            },
        )
        if (rows.isNullOrEmpty() && detail.error != null) Detail(detail.error ?: "", Modifier.padding(horizontal = 4.dp))
        // The full list sits at the very bottom in a dropdown that starts closed.
        if (!rows.isNullOrEmpty()) HistoryDropdown(rows)
    }
}

@Composable
private fun HistoryDropdown(rows: List<com.minimallabs.vsync.data.AttendanceDetail>) {
    var open by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f, spring(0.85f, 400f), label = "chevron")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainer)) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("History", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Detail("${rows.size} ${if (rows.size == 1) "class" else "classes"}")
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Rounded.ExpandMore, if (open) "Collapse" else "Expand", Modifier.graphicsLayer { rotationZ = turn })
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(bottom = 8.dp)) {
                for (d in rows) {
                    val st = d.status.lowercase()
                    val c = when {
                        st == "present" -> LocalStatus.current.success
                        st == "absent" -> LocalStatus.current.danger
                        else -> LocalTones.current.secondaryLabel
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(d.date, style = MaterialTheme.typography.bodyLarge)
                            Detail(d.dayTime)
                        }
                        StatusPill(d.status.ifBlank { "-" }, c)
                    }
                }
            }
        }
    }
}

/** A what-if stepper: minus, the number, plus; a tick on every change. */
@Composable
private fun Counter(label: String, value: Int, modifier: Modifier, onChange: (Int) -> Unit) {
    val ticks = rememberTicks()
    Row(
        modifier.clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton(Icons.Rounded.Remove, "Less") { if (value > 0) { ticks.select(); onChange(value - 1) } }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$value", style = MaterialTheme.typography.titleLarge)
            Detail(label)
        }
        StepButton(Icons.Rounded.Add, "More") { ticks.select(); onChange(value + 1) }
    }
}

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, Modifier.size(22.dp)) }
}

package com.minimallabs.vsync.feature.academics

import com.minimallabs.vsync.ui.Lucide
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.DemoMode
import com.minimallabs.vsync.core.Failures
import com.minimallabs.vsync.core.UserMessage
import com.minimallabs.vsync.core.shouldKeepSaved
import com.minimallabs.vsync.data.AppJson
import com.minimallabs.vsync.data.AttendanceWithCapstone
import com.minimallabs.vsync.data.Biometric
import com.minimallabs.vsync.data.CapstoneAttendance
import com.minimallabs.vsync.data.ExamSchedule
import com.minimallabs.vsync.data.ExamSubject
import com.minimallabs.vsync.data.FacultyBrief
import com.minimallabs.vsync.data.FacultyDetails
import com.minimallabs.vsync.data.Mark
import com.minimallabs.vsync.data.PaymentReceipt
import com.minimallabs.vsync.data.PendingPayment
import com.minimallabs.vsync.feature.calendar.CalendarPage
import com.minimallabs.vsync.feature.course.CoursePage
import com.minimallabs.vsync.feature.da.DigitalAssignmentPage
import com.minimallabs.vsync.feature.gpa.GpaPlannerPage
import com.minimallabs.vsync.feature.outing.OutingPage
import com.minimallabs.vsync.feature.skip.SkipPlannerPage
import com.minimallabs.vsync.feature.webview.VtopWebViewPage
import com.minimallabs.vsync.ui.AppCard
import com.minimallabs.vsync.ui.CenterLoader
import com.minimallabs.vsync.ui.DatePickerPopup
import com.minimallabs.vsync.ui.EmptyState
import com.minimallabs.vsync.ui.ErrorLine
import com.minimallabs.vsync.ui.KeyValue
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.LocalStatus
import com.minimallabs.vsync.ui.Muted
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.Pill
import com.minimallabs.vsync.ui.SectionTitle
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import com.minimallabs.vsync.ui.Segmented
import com.minimallabs.vsync.ui.StatusPill
import com.minimallabs.vsync.ui.TabScreen
import com.minimallabs.vsync.ui.BarButton
import com.minimallabs.vsync.ui.BarSpinner
import com.minimallabs.vsync.ui.Group
import com.minimallabs.vsync.ui.ListRow
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.CardShape
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.BlobCycle
import androidx.compose.animation.togetherWith
import com.minimallabs.vsync.ui.swipeBetween
import com.minimallabs.vsync.ui.ShapeTile
import com.minimallabs.vsync.ui.softClickable
import com.minimallabs.vsync.ui.staggerIn
import com.minimallabs.vsync.ui.ChipRow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.ui.graphics.graphicsLayer
import com.minimallabs.vsync.ui.rememberLoader
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// ------------------------------------------------------------------ hub

internal class Tile(val icon: ImageVector, val title: String, val hint: String? = null, val open: @Composable () -> Unit)

/**
 * The hub as a bento grid: the first [featured] tiles are wide cards (with a live hint), the rest
 * are square tiles with a different Pixel blob each. The grid is the only layout.
 */
@Composable
private fun TileGrid(tiles: List<Tile>, featured: Int = 0) {
    val nav = LocalNav.current
    val scheme = MaterialTheme.colorScheme
    val wideTones = listOf(scheme.primaryContainer to scheme.onPrimaryContainer, scheme.tertiaryContainer to scheme.onTertiaryContainer)
    var n = 0
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.take(featured).forEachIndexed { i, t ->
            val (bg, fg) = wideTones[i % wideTones.size]
            Row(
                Modifier.fillMaxWidth().staggerIn(n++, "ac").softClickable { nav.push(t.open) }
                    .clip(CardShape).background(bg).padding(horizontal = 22.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(t.title, style = MaterialTheme.typography.headlineSmall, color = fg)
                    if (t.hint != null) Text(t.hint, style = MaterialTheme.typography.bodyMedium, color = fg.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(12.dp))
                ShapeTile(BlobCycle[i % BlobCycle.size], size = 64.dp, container = fg.copy(alpha = 0.14f)) {
                    Icon(t.icon, null, Modifier.size(28.dp), tint = fg)
                }
            }
        }
        // Two per row, like small home-screen widgets.
        val squares = tiles.drop(featured)
        val smallTones = listOf(
            scheme.secondaryContainer to scheme.onSecondaryContainer,
            scheme.tertiaryContainer to scheme.onTertiaryContainer,
            scheme.primaryContainer to scheme.onPrimaryContainer,
        )
        for ((r, pair) in squares.chunked(2).withIndex()) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for ((c, t) in pair.withIndex()) {
                    val k = r * 2 + c
                    val (bubble, onBubble) = smallTones[k % smallTones.size]
                    Column(
                        Modifier.weight(1f).fillMaxHeight().heightIn(min = 138.dp).staggerIn(n++, "ac").softClickable { nav.push(t.open) }
                            .clip(CardShape).background(scheme.surfaceContainer).padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        ShapeTile(BlobCycle[(k + featured) % BlobCycle.size], size = 52.dp, container = bubble) {
                            Icon(t.icon, null, Modifier.size(25.dp), tint = onBubble)
                        }
                        Text(t.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun AcademicsTab() {
    val p = App.prefs
    // Live hints for the two wide cards.
    val lowest = App.user?.attendance.orEmpty().map { AttendanceStanding.of(it) }.filter { it.total > 0 }
        .minOfOrNull { vtopPercent(it.attended, it.total) }
    val courses = App.user?.marks.orEmpty().map { it.courseTitle }.distinct().size
    val tiles = buildList {
        add(Tile(Lucide.ClipboardCheck, "Attendance", lowest?.let { "Lowest $it%" + if (it < 75) " · needs attention" else " · all safe" }) { AttendancePage() })
        add(Tile(Lucide.ListChecks, "Marks", if (courses > 0) "$courses ${if (courses == 1) "course" else "courses"}" else null) { MarksPage() })
        add(Tile(Lucide.CalendarClock, "Exam Schedule") { ExamSchedulePage() })
        add(Tile(Lucide.BookText, "Course Page") { CoursePage() })
        if (!p.hideAcademicCalendar) add(Tile(Lucide.CalendarRange, "Calendar") { CalendarPage() })
        if (!p.hideGrades) add(Tile(Lucide.GraduationCap, "Grades") { GradesPage() })
        if (!p.hideBiometric) add(Tile(Lucide.Fingerprint, "Biometric Log") { BiometricPage() })
        if (!p.hideDigitalAssignments) add(Tile(Lucide.FileUp, "DA Upload") { DigitalAssignmentPage() })
        if (!p.hideOuting) add(Tile(Lucide.PlaneTakeoff, "Outing") { OutingPage() })
        if (!p.hideFacultyInfo) add(Tile(Lucide.Users, "Faculty Info") { FacultyPage() })
        if (!p.hideOpenVtop) add(Tile(Lucide.Globe, "Open VTOP") { VtopWebViewPage() })
        add(Tile(Lucide.Ellipsis, "More") { MorePage() })
    }
    if (p.uiStyle == "dot") {
        Page("", back = false) { DotAcademics(tiles) }
    } else TabScreen("Academics") {
        TileGrid(tiles, featured = 2)
    }
}

@Composable
fun MorePage() {
    if (App.prefs.uiStyle == "dot") { DotMorePage(); return }
    Page("More") {
        TileGrid(
            listOf(
                Tile(Lucide.CalendarX, "Skip Planner") { SkipPlannerPage() },
                Tile(Lucide.Calculator, "GPA Planner") { GpaPlannerPage() },
                Tile(Lucide.Wallet, "Payments") { PaymentsPage() },
                Tile(Lucide.Rocket, "Capstone") { CapstonePage() },
            ),
        )
    }
}

@Composable
private fun RefreshAction(loading: Boolean, onRefresh: () -> Unit) {
    if (loading) BarSpinner() else BarButton(Icons.Rounded.Refresh, "Refresh") { com.minimallabs.vsync.core.Connectivity.nudge(); onRefresh() }
}

// ------------------------------------------------------------------ marks

object MarksRepo {
    suspend fun refresh(): List<Mark> {
        val saved = App.user?.marks ?: emptyList()
        if (DemoMode.isOn) return saved
        val sem = App.semesterId
        val fresh = AppJson.decodeFromString<List<Mark>>(App.vtop { it.text("marks", sem) })
        // VTOP answers a mishandled request with an empty page: never let that wipe saved marks.
        if (shouldKeepSaved(fresh, saved)) {
            throw UserMessage("VTOP sent no marks this time, so your saved marks are being shown. Try again in a little while.")
        }
        App.user?.let { App.updateUser(it.copy(marks = fresh)) }
        App.updatePrefs { it.copy(marksLastSync = System.currentTimeMillis()) }
        return fresh
    }
}

/** What a course has earned so far, in weightage points. */
internal class MarkStats(val got: Double, val max: Double, val posted: Int, val total: Int) {
    val fraction: Float get() = if (max > 0) (got / max).toFloat().coerceIn(0f, 1f) else 0f
    val percent: Int get() = Math.round(fraction * 100)
}

internal fun statsOf(m: Mark): MarkStats = MarkStats(
    got = m.details.sumOf { it.weightageMark.trim().toDoubleOrNull() ?: 0.0 },
    max = m.details.sumOf { it.weightage.trim().toDoubleOrNull() ?: 0.0 },
    posted = m.details.count { it.scoredMark.trim().toDoubleOrNull() != null },
    total = m.details.size,
)

/** A thin rounded bar that fills in from zero the first time it is shown. */
@Composable
private fun FillBar(fraction: Float, color: androidx.compose.ui.graphics.Color, track: androidx.compose.ui.graphics.Color) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val f by androidx.compose.animation.core.animateFloatAsState(
        if (go) fraction.coerceIn(0f, 1f) else 0f, androidx.compose.animation.core.spring(0.85f, 90f), label = "markBar",
    )
    Box(Modifier.fillMaxWidth().height(6.dp).clip(androidx.compose.foundation.shape.CircleShape).background(track)) {
        Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(androidx.compose.foundation.shape.CircleShape).background(color))
    }
}

/** The points earned over the points possible, rounded to whole numbers ("42/60"), in a ring that fills in once. */
@Composable
private fun ScoreRing(got: Double, max: Double, color: androidx.compose.ui.graphics.Color, size: androidx.compose.ui.unit.Dp = 92.dp, animate: Boolean = true) {
    var go by remember { mutableStateOf(!animate) }
    LaunchedEffect(Unit) { go = true }
    val frac = if (max > 0) (got / max).toFloat().coerceIn(0f, 1f) else 0f
    val p by androidx.compose.animation.core.animateFloatAsState(if (go) 1f else 0f, androidx.compose.animation.core.spring(0.9f, 60f), label = "score")
    val track = com.minimallabs.vsync.ui.LocalTones.current.fill
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val w = 7.dp.toPx()
            val s = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            val inset = w / 2
            val arc = androidx.compose.ui.geometry.Size(this.size.width - w, this.size.height - w)
            drawArc(track, 0f, 360f, false, androidx.compose.ui.geometry.Offset(inset, inset), arc, style = s)
            if (frac * p > 0.004f) drawArc(color, -90f, 360f * frac * p, false, androidx.compose.ui.geometry.Offset(inset, inset), arc, style = s)
        }
        Row(verticalAlignment = Alignment.Bottom) {
            com.minimallabs.vsync.ui.CountText(Math.round(got).toInt(), MaterialTheme.typography.titleMedium, animate = animate)
            Text("/${Math.round(max)}", style = MaterialTheme.typography.labelSmall, color = com.minimallabs.vsync.ui.LocalTones.current.secondaryLabel, modifier = Modifier.padding(bottom = 1.dp))
        }
    }
}

/** A small tonal number tile (Courses / Average) for the top of the page. */
@Composable
private fun MarkTile(label: String, value: Int, suffix: String, container: androidx.compose.ui.graphics.Color, on: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(modifier.clip(CardShape).background(container).padding(horizontal = 18.dp, vertical = 16.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = on.copy(alpha = 0.75f))
        com.minimallabs.vsync.ui.CountText(value, MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 38.sp), color = on, suffix = suffix)
    }
}

/** One mark component with its exact numbers: scored, what it counts for, and what it cost. */
@Composable
private fun MarkRow(d: com.minimallabs.vsync.data.MarkDetail, on: androidx.compose.ui.graphics.Color, accent: androidx.compose.ui.graphics.Color) {
    val score = d.scoredMark.trim().toDoubleOrNull()
    val max = d.maxMark.trim().toDoubleOrNull()
    val w = d.weightage.trim().toDoubleOrNull()
    val wm = d.weightageMark.trim().toDoubleOrNull()
    val lost = if (score != null && max != null && max > 0 && w != null) (max - score) * w / max else null
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(d.markTitle.ifBlank { "Component" }, style = MaterialTheme.typography.titleSmall, color = on, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            if (score != null && max != null) Text("${trimNumber(score)} / ${trimNumber(max)}", style = MaterialTheme.typography.titleSmall, color = on)
        }
        Spacer(Modifier.height(8.dp))
        if (score != null && max != null && max > 0) {
            FillBar((score / max).toFloat(), accent, on.copy(alpha = 0.14f))
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Counts ${trimNumber(wm ?: 0.0)} of ${trimNumber(w ?: 0.0)}",
                    style = MaterialTheme.typography.labelMedium, color = on.copy(alpha = 0.8f), modifier = Modifier.weight(1f),
                )
                if (lost != null && lost > 0.004) Text(
                    "−${trimNumber(Math.round(lost * 100) / 100.0)} lost", style = MaterialTheme.typography.labelMedium,
                    color = com.minimallabs.vsync.ui.LocalStatus.current.danger,
                )
            }
            if (d.remark.isNotBlank() && d.remark != "-") Text(d.remark, style = MaterialTheme.typography.labelMedium, color = on.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else {
            Text("Not posted yet", style = MaterialTheme.typography.labelMedium, color = on.copy(alpha = 0.55f))
        }
    }
}

/** A gained or lost figure with one decimal, as a tonal tile. */
@Composable
private fun WeightTile(label: String, value: Double, color: androidx.compose.ui.graphics.Color, container: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp)).background(container).padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = color.copy(alpha = 0.85f))
        Text("%.1f".format(value), style = MaterialTheme.typography.headlineSmall, color = color)
    }
}

@Composable
private fun MarkCard(m: Mark, index: Int, @Suppress("UNUSED_PARAMETER") firstOverall: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val tones = listOf(
        Triple(scheme.primaryContainer, scheme.onPrimaryContainer, scheme.primary),
        Triple(scheme.surfaceContainerHigh, scheme.onSurface, scheme.primary),
        Triple(scheme.tertiaryContainer, scheme.onTertiaryContainer, scheme.tertiary),
    )
    val (container, on, accent) = tones[index % tones.size]
    val st = remember(m) { statsOf(m) }
    val lostTotal = remember(m) {
        m.details.sumOf { d ->
            val s = d.scoredMark.trim().toDoubleOrNull(); val mx = d.maxMark.trim().toDoubleOrNull(); val w = d.weightage.trim().toDoubleOrNull()
            if (s != null && mx != null && mx > 0 && w != null) (mx - s) * w / mx else 0.0
        }
    }
    var open by rememberSaveable(m.courseCode, m.courseType) { mutableStateOf(false) } // nothing is open until asked
    Column(
        Modifier.fillMaxWidth().softClickable { open = !open }.clip(CardShape)
            .background(container).padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(m.courseTitle.ifBlank { m.courseCode }, style = MaterialTheme.typography.titleMedium, color = on, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    listOf(m.courseCode, m.faculty).filter { it.isNotBlank() }.joinToString("  ·  "),
                    style = MaterialTheme.typography.bodyMedium, color = on.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(kindOf(m).label.uppercase(), color = on)
                    if (m.slot.isNotBlank()) Pill(m.slot.trim(), color = on)
                    val turn by androidx.compose.animation.core.animateFloatAsState(if (open) 180f else 0f, androidx.compose.animation.core.spring(0.8f, 500f), label = "chev")
                    Icon(
                        androidx.compose.material.icons.Icons.Rounded.KeyboardArrowDown, if (open) "Collapse" else "Expand",
                        Modifier.size(22.dp).graphicsLayer { rotationZ = turn }, tint = on.copy(alpha = 0.7f),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            if (st.max > 0) ScoreRing(st.got, st.max, accent, animate = index < 4)
        }
        androidx.compose.animation.AnimatedVisibility(open && m.details.isNotEmpty()) {
            Column(Modifier.padding(top = 14.dp)) {
                // What was gained and what was lost, to one decimal (as the Flutter detail sheet does).
                val status = com.minimallabs.vsync.ui.LocalStatus.current
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WeightTile("Gained", st.got, status.success, status.successContainer, Modifier.weight(1f))
                    WeightTile("Lost", lostTotal, status.danger, status.dangerContainer, Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                for (d in m.details) MarkRow(d, on, accent)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Exact total", style = MaterialTheme.typography.titleSmall, color = on, modifier = Modifier.weight(1f))
                    Text("${"%.2f".format(st.got)} / ${trimNumber(st.max)}", style = MaterialTheme.typography.titleMedium, color = on)
                }
            }
        }
    }
}

@Composable
fun MarksPage() {
    if (App.prefs.uiStyle == "dot") { DotMarksPage(); return }
    val loader = rememberLoader<List<Mark>>()
    val ticks = com.minimallabs.vsync.ui.rememberTicks()
    val marks = App.user?.marks ?: emptyList()
    // Only three kinds, whatever VTOP calls them: Theory (incl. embedded / theory only), Lab, Project.
    val kinds = remember(marks) { MarkKind.entries.filter { k -> marks.any { kindOf(it) == k } } }
    var picked by rememberSaveable { mutableStateOf(MarkKind.Theory.name) }
    val kind = kinds.firstOrNull { it.name == picked } ?: kinds.firstOrNull()
    val at = kinds.indexOf(kind).coerceAtLeast(0)
    // The entrance stagger runs once. Changing the kind later just swaps cards, so text never animates mid-switch.
    var intro by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(700); intro = false }
    Page(
        "Marks", subtitle = "Synced ${timeAgo(App.prefs.marksLastSync ?: App.prefs.lastSync)}",
        onRefresh = { loader.run { MarksRepo.refresh() } }, refreshing = loader.loading,
    ) {
        loader.error?.let { ErrorLine(it) }
        // Theory | Lab | Project spread across the full width; swipe the list to move between them too.
        if (kinds.size > 1) Segmented(kinds.map { it.label }, at) { i -> ticks.select(); picked = kinds[i].name }
        Box(
            Modifier.fillMaxWidth().heightIn(min = 600.dp).swipeBetween(
                onPrev = { if (at > 0) { ticks.select(); picked = kinds[at - 1].name } },
                onNext = { if (at in 0 until kinds.lastIndex) { ticks.select(); picked = kinds[at + 1].name } },
            ),
        ) {
            androidx.compose.runtime.key(kind) {
                val k = kind
                val shown = marks.filter { k == null || kindOf(it) == k }
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (shown.isEmpty()) EmptyState("No marks found", "Marks appear here once your faculty post them.")
                    shown.forEachIndexed { i, m ->
                        Box(if (intro) Modifier.staggerIn(i, "marks-${m.courseCode}-${m.courseType}") else Modifier) {
                            MarkCard(m, marks.indexOf(m).coerceAtLeast(0), firstOverall = false)
                        }
                    }
                }
            }
        }
    }
}

/** The three kinds of course the Marks page groups by. */
enum class MarkKind(val label: String) { Theory("Theory"), Lab("Lab"), Project("Project") }

fun kindOf(m: Mark): MarkKind {
    val t = m.courseType.lowercase()
    return when {
        "project" in t || "capstone" in t -> MarkKind.Project
        "lab" in t -> MarkKind.Lab
        else -> MarkKind.Theory
    }
}

fun trimNumber(v: Double): String = if (v == Math.floor(v)) v.toLong().toString() else "%.2f".format(v).trimEnd('0').trimEnd('.')

// ------------------------------------------------------------------ exams

private val EXAM_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** VTOP writes exam dates as 05-Dec-2026. */
fun parseExamDate(s: String): LocalDate? {
    val p = s.trim().split('-')
    if (p.size != 3) return null
    val month = EXAM_MONTHS.indexOf(p[1]) + 1
    val day = p[0].toIntOrNull()
    val year = p[2].toIntOrNull()
    if (month == 0 || day == null || year == null) return null
    return runCatching { LocalDate.of(year, month, day) }.getOrNull()
}

object ExamRepo {
    suspend fun refresh(): List<ExamSchedule> {
        if (DemoMode.isOn) return App.user?.examSchedule ?: emptyList()
        val sem = App.semesterId
        val fresh = AppJson.decodeFromString<List<ExamSchedule>>(App.vtop { it.text("exam_schedule", sem) })
        App.user?.let { App.updateUser(it.copy(examSchedule = fresh)) }
        App.updatePrefs { it.copy(examScheduleLastSync = System.currentTimeMillis()) }
        return fresh
    }
}

// ------------------------------------------------------------------ biometric

private val VTOP_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun BiometricPage() {
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    var selected by remember { mutableStateOf(today) }
    // Loaded days are kept in memory; a reply for a day the student moved off is filed under ITS day.
    val loaded = remember { mutableStateMapOf<String, List<Biometric>>() }
    val errors = remember { mutableStateMapOf<String, String>() }
    val loading = remember { mutableStateMapOf<String, Boolean>() }
    var pick by remember { mutableStateOf(false) }

    fun load(day: LocalDate, force: Boolean = false) {
        selected = day
        val key = day.format(VTOP_DATE)
        if (!force && loaded.containsKey(key)) return
        if (loading[key] == true) return
        loading[key] = true
        errors.remove(key)
        scope.launch {
            try {
                val rows: List<Biometric> = if (DemoMode.isOn) DemoMode.section("biometric")
                else AppJson.decodeFromString(App.vtop { it.text("biometric", key) })
                loaded[key] = rows
            } catch (e: Throwable) {
                errors[key] = Failures.messageFor(e)
            } finally {
                loading.remove(key)
            }
        }
    }
    LaunchedEffect(Unit) { load(today) }

    val key = selected.format(VTOP_DATE)
    if (App.prefs.uiStyle == "dot") {
        DotBiometricPage(
            today, selected, loaded[key], errors[key], loading[key] == true,
            onDay = { load(it) }, onRefresh = { load(selected, force = true) }, onPickDate = { pick = true },
        )
        if (pick) DatePickerPopup(selected, { pick = false }, allowed = { !it.isAfter(today) && it.year >= 2024 }) { load(it) }
        return
    }
    Page("Biometric Log", actions = { RefreshAction(loading[key] == true) { load(selected, force = true) } }) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 0..6) {
                val d = today.minusDays(i.toLong())
                val on = d == selected
                Pill(
                    when (i) { 0 -> "Today"; 1 -> "Yesterday"; else -> d.format(DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH)) },
                    color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    container = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.clickable { load(d) },
                )
            }
            Pill("Pick date", modifier = Modifier.clickable { pick = true })
        }
        Muted(selected.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)))
        val rows = loaded[key]
        when {
            rows == null && errors[key] != null -> ErrorLine(errors[key]!!)
            rows == null -> CenterLoader()
            rows.isEmpty() -> EmptyState("No biometric entries", "Nothing was recorded on this day.")
            else -> for (b in rows) AppCard {
                Text(b.location.ifBlank { "Entry ${b.serial}" }, style = MaterialTheme.typography.titleSmall)
                KeyValue("In", b.inTime)
                KeyValue("Out", b.outTime)
                KeyValue("Duration", b.duration)
            }
        }
    }
    if (pick) DatePickerPopup(selected, { pick = false }, allowed = { !it.isAfter(today) && it.year >= 2024 }) { load(it) }
}

// ------------------------------------------------------------------ faculty

private val TITLES = setOf("dr", "prof", "mr", "mrs", "ms", "miss", "er", "smt", "engr", "eng")

/** "Dr. Prof. A B" -> "A B", so search and sorting ignore titles. */
fun stripFacultyTitle(raw: String): String {
    var name = raw.trim()
    var matched = true
    while (matched) {
        matched = false
        val lower = name.lowercase()
        for (title in TITLES) {
            if (lower.length <= title.length) {
                if (lower.replace(".", "") == title) return ""
                continue
            }
            val prefix = lower.substring(0, title.length)
            val rest = lower.substring(title.length)
            if (prefix.replace(".", "") == title && (rest.startsWith(" ") || rest.startsWith("."))) {
                name = name.substring(title.length).trim()
                matched = true
                break
            }
        }
    }
    return name.replaceFirst(Regex("^[\\s.,)\\-–—:]+"), "").trim()
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun FacultyPage() {
    val all = remember {
        runCatching {
            AppJson.decodeFromString<List<FacultyBrief>>(App.context.assets.open("faculty_list.json").bufferedReader().use { it.readText() })
        }.getOrDefault(emptyList()).sortedBy { stripFacultyTitle(it.facultyName).lowercase() }
    }
    var query by rememberSaveable { mutableStateOf("") }
    var open by remember { mutableStateOf<FacultyBrief?>(null) }
    val shown = remember(query, all) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) all else all.filter { it.facultyName.lowercase().contains(q) || it.schoolOrCentre.lowercase().contains(q) || it.empId.contains(q) }
    }
    val dot = App.prefs.uiStyle == "dot"
    if (dot) DotFacultyPage(all, shown, query, { query = it }, { open = it })
    else Page("Faculty Info", scroll = false) {
        OutlinedTextField(query, { query = it }, label = { Text("Search faculty") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (all.isEmpty()) ErrorLine("Could not load faculty list. Please try again.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(shown, key = { it.empId + it.facultyName }) { f ->
                AppCard(onClick = { open = f }) {
                    Text(f.facultyName, style = MaterialTheme.typography.titleSmall)
                    Muted("${f.designation} · ${f.schoolOrCentre}")
                }
            }
            item { Spacer(Modifier.height(120.dp)) }
        }
    }
    open?.let { f ->
        val loader = rememberLoader<FacultyDetails>()
        LaunchedEffect(f.empId) {
            loader.run {
                if (DemoMode.isOn) DemoMode.section("faculty_details")
                else AppJson.decodeFromString(App.vtop { it.text("faculty_data", f.empId) })
            }
        }
        if (dot) com.minimallabs.vsync.ui.dot.DotSheet({ open = null }) { DotFacultySheetBody(f, loader.value, loader.error) }
        else ModalBottomSheet(onDismissRequest = { open = null }) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(f.facultyName, style = MaterialTheme.typography.titleLarge)
                Muted(f.designation)
                val d = loader.value
                when {
                    d != null -> {
                        KeyValue("Department", d.department)
                        KeyValue("School", d.schoolCentre)
                        KeyValue("Email", d.email)
                        KeyValue("Cabin", d.cabinNumber)
                        if (d.officeHours.isNotEmpty()) SectionTitle("Open hours")
                        for (h in d.officeHours) KeyValue(h.day, h.timings)
                    }
                    loader.error != null -> ErrorLine(loader.error!!)
                    else -> CenterLoader()
                }
            }
        }
    }
}

// ------------------------------------------------------------------ payments

@Composable
fun PaymentsPage() {
    val pending = rememberLoader<List<PendingPayment>>()
    val receipts = rememberLoader<List<PaymentReceipt>>()
    fun load() {
        pending.run {
            if (DemoMode.isOn) DemoMode.section("pending_payments") else AppJson.decodeFromString(App.vtop { it.text("pending_payments") })
        }
        receipts.run {
            if (DemoMode.isOn) DemoMode.section("payment_receipts") else AppJson.decodeFromString(App.vtop { it.text("payment_receipts") })
        }
    }
    LaunchedEffect(Unit) { load() }
    if (App.prefs.uiStyle == "dot") {
        DotPaymentsPage(pending.value, pending.error, receipts.value, receipts.error, pending.loading || receipts.loading) { load() }
        return
    }
    Page("Payments", actions = { RefreshAction(pending.loading || receipts.loading) { load() } }) {
        SectionTitle("Pending")
        val p = pending.value
        when {
            p == null && pending.error != null -> ErrorLine(pending.error!!)
            p == null -> CenterLoader()
            p.isEmpty() -> Muted("Nothing is due.")
            else -> for (x in p) AppCard {
                Text(x.feesHeads, style = MaterialTheme.typography.titleSmall)
                KeyValue("Amount", x.amount)
                KeyValue("Fine", x.fine)
                KeyValue("Total", x.totalAmount)
                KeyValue("Due by", x.endDate)
                Pill(x.paymentStatus.ifBlank { "Unpaid" }, color = LocalStatus.current.warning)
            }
        }
        SectionTitle("Receipts")
        val r = receipts.value
        when {
            r == null && receipts.error != null -> ErrorLine(receipts.error!!)
            r == null -> CenterLoader()
            r.isEmpty() -> Muted("No receipts yet.")
            else -> for (x in r) AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Receipt ${x.receiptNumber}", style = MaterialTheme.typography.titleSmall)
                        Muted("${x.date} · ${x.campusCode}")
                    }
                    Text("₹${x.amount}", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ capstone

object CapstoneRepo {
    private fun key() = "capstone:${App.semesterId}"

    fun saved(): CapstoneAttendance? = App.store.cacheGet(key())?.first?.let {
        runCatching { AppJson.decodeFromString<CapstoneAttendance>(it) }.getOrNull()
    }

    /** A refresh that finds none never wipes a saved capstone (the scraper turns a failed capstone request into none). */
    suspend fun refresh(): CapstoneAttendance? {
        if (DemoMode.isOn) return saved()
        val sem = App.semesterId
        val body = AppJson.decodeFromString<AttendanceWithCapstone>(App.vtop { it.text("attendance_with_capstone", sem) })
        val fresh = body.capstone ?: return saved()
        App.store.cachePut(key(), AppJson.encodeToString(fresh))
        return fresh
    }
}

@Composable
fun CapstonePage() {
    var capstone by remember { mutableStateOf(CapstoneRepo.saved()) }
    val loader = rememberLoader<Boolean>()
    fun load() = loader.run { capstone = CapstoneRepo.refresh(); true }
    LaunchedEffect(Unit) { load() }
    if (App.prefs.uiStyle == "dot") { DotCapstonePage(capstone, loader.loading, loader.error) { load() }; return }
    Page("Capstone", actions = { RefreshAction(loader.loading) { load() } }) {
        loader.error?.let { ErrorLine(it) }
        val c = capstone
        if (c == null) {
            if (loader.loading) CenterLoader()
            else EmptyState("No capstone attendance", "VTOP shows capstone / SDP attendance only for students registered for one.")
            return@Page
        }
        AppCard {
            Text(c.title.ifBlank { "Capstone project" }, style = MaterialTheme.typography.titleMedium)
            KeyValue("Guide evaluation", c.guideEvaluationStatus)
            KeyValue("Registered on", c.dateOfRegistration)
        }
        AppCard {
            Muted("Attendance")
            Text(c.percentage.ifBlank { "-" }.let { if (it.endsWith("%") || it == "-") it else "$it%" }, style = MaterialTheme.typography.displaySmall)
            KeyValue("Present", c.present)
            KeyValue("On duty", c.onDuty)
            KeyValue("Absent", c.absent)
        }
        if (c.punches.isNotEmpty()) SectionTitle("Day-wise")
        for (p in c.punches) AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${p.date} · ${p.day}", style = MaterialTheme.typography.bodyMedium)
                    Muted(listOf(p.dayType, p.punchTime).filter { it.isNotBlank() }.joinToString(" · "))
                }
                val st = p.status.lowercase()
                Pill(p.status.ifBlank { "-" }, color = if (st.contains("present")) LocalStatus.current.success else if (st.contains("absent")) LocalStatus.current.danger else LocalStatus.current.neutral)
            }
        }
    }
}

package com.minimallabs.vsync.feature.gpa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.X
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.feature.academics.trimNumber
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotChip
import com.minimallabs.vsync.ui.dot.DotGroup
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotRow
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.dotLit
import com.minimallabs.vsync.ui.dot.onLit
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked
import kotlin.math.roundToInt

// The GPA pages in the Dot style. The hero is the CGPA as a big dot-matrix number on the one white card, over a
// scale of 51 dots (5.0 to 10.0): lit up to the figure, a ring where VTOP has you now, a bar at the target.

private val GpaMinus: ImageVector by lazy { Lucide.Minus.restroked(1.4f) }
private val GpaPlus: ImageVector by lazy { Lucide.Plus.restroked(1.4f) }
private val GpaX: ImageVector by lazy { Lucide.X.restroked(1.4f) }

private fun dotF2(v: Double) = "%.2f".format(v)

private class DotAdded(val id: Int, name: String, credits: Double) {
    var name by mutableStateOf(name)
    var credits by mutableDoubleStateOf(credits)
}

// ------------------------------------------------------------------ pieces

/** One even row of grade pills: the picked one is white with black type, the rest are outlined. */
@Composable
internal fun DotGradeStrip(selected: PlannerGrade?, onPick: (PlannerGrade) -> Unit) {
    val c = LocalDot.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (g in PlannerGrade.entries) {
            val on = g == selected
            Box(
                Modifier.weight(1f).height(38.dp).clip(CircleShape)
                    .let { if (on) it.dotLit(CircleShape) else it.border(1.dp, c.outline, CircleShape) }
                    .clickable { onPick(g) },
                contentAlignment = Alignment.Center,
            ) { MonoLabel(g.letter, color = if (on) c.onLit else c.textSecondary, style = DotType.label) }
        }
    }
}

@Composable
private fun GpaRound(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = LocalDot.current
    Box(
        Modifier.size(36.dp).clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, Modifier.size(16.dp), tint = c.text) }
}

@Composable
private fun GpaStepper(value: Double?, onChange: (Double) -> Unit) {
    val c = LocalDot.current
    // Unknown credits read "? cr" and the first tap sets 3.
    Row(verticalAlignment = Alignment.CenterVertically) {
        GpaRound(GpaMinus, "Fewer credits") { if (value == null) onChange(3.0) else if (value > 1) onChange(value - 1) }
        Box(Modifier.width(64.dp), contentAlignment = Alignment.Center) {
            MonoLabel(if (value == null) "? cr" else "${trimNumber(value)} cr", color = c.text, style = DotType.label)
        }
        GpaRound(GpaPlus, "More credits") { if (value == null) onChange(3.0) else if (value < 12) onChange(value + 1) }
    }
}

@Composable
private fun GpaField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    val c = LocalDot.current
    BasicTextField(
        value = value, onValueChange = onChange, modifier = modifier, singleLine = true,
        textStyle = DotType.body.copy(color = c.text), cursorBrush = SolidColor(c.text),
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape).padding(horizontal = 18.dp, vertical = 12.dp)) {
                if (value.isEmpty()) MonoLabel(hint, color = c.textTertiary, style = DotType.labelSmall)
                inner()
            }
        },
    )
}

@Composable
private fun GpaKv(label: String, value: String) {
    val c = LocalDot.current
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        MonoLabel(label, Modifier.weight(1f), style = DotType.labelSmall)
        Spacer(Modifier.width(12.dp))
        Text(value.ifBlank { "-" }, style = DotType.data, color = c.text, maxLines = 1)
    }
}

/** 51 dots for 5.0 to 10.0: lit up to [value], a ring at [now] and a bar at [target]. */
@Composable
private fun GpaScale(value: Double, now: Double, target: Double?, lit: Color, off: Color) {
    Canvas(Modifier.fillMaxWidth().height(20.dp)) {
        val n = 51
        val pitch = size.width / n
        val r = 1.8.dp.toPx()
        val midY = size.height / 2f
        val vi = ((value.coerceIn(5.0, 10.0) - 5.0) * 10).roundToInt()
        val ni = ((now.coerceIn(5.0, 10.0) - 5.0) * 10).roundToInt()
        for (i in 0 until n) drawCircle(if (i <= vi) lit else off, r, Offset(pitch * (i + 0.5f), midY))
        drawCircle(lit, 4.dp.toPx(), Offset(pitch * (ni + 0.5f), midY), style = Stroke(1.2.dp.toPx()))
        if (target != null) {
            val ti = ((target.coerceIn(5.0, 10.0) - 5.0) * 10).roundToInt()
            val x = pitch * (ti + 0.5f)
            drawLine(lit, Offset(x, 1.dp.toPx()), Offset(x, size.height - 1.dp.toPx()), strokeWidth = 1.5.dp.toPx())
        }
    }
}

/** A slider made of dots (5.0 to 10.0 in tenths): tap or slide. The thumb is a white pill. */
@Composable
private fun GpaDotSlider(value: Double, onChange: (Double) -> Unit) {
    val c = LocalDot.current
    val change by rememberUpdatedState(onChange)
    fun at(x: Float, w: Int): Double = Math.round((5.0 + (x / w).coerceIn(0f, 1f) * 5.0) * 10) / 10.0
    Canvas(
        Modifier.fillMaxWidth().height(36.dp)
            .pointerInput(Unit) { detectTapGestures { p -> change(at(p.x, size.width)) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { ch, _ -> change(at(ch.position.x, size.width)) } },
    ) {
        val n = 51
        val pitch = size.width / n
        val midY = size.height / 2f
        val vi = ((value.coerceIn(5.0, 10.0) - 5.0) * 10).roundToInt()
        for (i in 0 until n) drawCircle(if (i <= vi) c.text else c.outlineStrong, 1.8.dp.toPx(), Offset(pitch * (i + 0.5f), midY))
        val w = 6.dp.toPx()
        val h = 24.dp.toPx()
        drawRoundRect(c.text, Offset(pitch * (vi + 0.5f) - w / 2f, midY - h / 2f), Size(w, h), CornerRadius(w / 2f))
    }
}

/** The white hero card: [label], a big dot-face figure, the change and the dot scale, then optional small figures. */
@Composable
private fun GpaHero(label: String, right: String, value: Double, now: Double, target: Double?, delta: Double?, figures: List<Pair<String, String>>) {
    val c = LocalDot.current
    val ink = c.onLit
    val soft = c.onLit.copy(alpha = 0.6f)
    DotCard(inverted = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonoLabel(label, Modifier.weight(1f), color = ink, style = DotType.labelSmall)
            MonoLabel(right, color = soft, style = DotType.labelSmall)
        }
        Spacer(Modifier.height(10.dp))
        Text(dotF2(value), style = DotType.figureLarge, color = ink, maxLines = 1)
        if (delta != null) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel(
                    (if (delta >= 0) "+" else "") + dotF2(delta),
                    color = if (delta < 0) c.accent else ink, style = DotType.label,
                )
                Spacer(Modifier.width(8.dp))
                MonoLabel("vs VTOP", color = soft, style = DotType.labelSmall)
            }
        }
        Spacer(Modifier.height(18.dp))
        GpaScale(value, now, target, lit = ink, off = ink.copy(alpha = 0.2f))
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            MonoLabel("5", Modifier.weight(1f), color = soft, style = DotType.labelSmall)
            MonoLabel("10", color = soft, style = DotType.labelSmall)
        }
        if (figures.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                for ((l, v) in figures) Column {
                    MonoLabel(l, color = soft, style = DotType.labelSmall)
                    Spacer(Modifier.height(2.dp))
                    Text(v, style = DotType.cardTitle, color = ink, maxLines = 1)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ planner

@Composable
internal fun DotGpaPlannerPage() {
    val c = LocalDot.current
    val nav = LocalNav.current
    val gh = App.user?.profile?.gradeHistory
    val cgpa = gh?.cgpa?.toDoubleOrNull() ?: 0.0
    val done = SemesterCourses.creditsOf(gh?.creditsEarned) ?: 0.0
    val timetable = App.user?.timetable
    val fromTable = remember(timetable) { SemesterCourses.from(timetable) }
    val complete = SemesterCourses.isComplete(timetable)

    var target by remember { mutableDoubleStateOf(((cgpa + 0.2).coerceAtMost(10.0) * 10).toInt() / 10.0) }
    val credits = remember { mutableStateMapOf<String, Double>() }      // the student's value wins
    val grades = remember { mutableStateMapOf<String, PlannerGrade>() }
    val removed = remember { mutableStateListOf<String>() }
    val added = remember { mutableStateListOf<DotAdded>() }
    var nextId by remember { mutableStateOf(1) }

    val active = fromTable.filter { it.code !in removed }
    val creditOf = { sc: SemesterCourse -> credits[sc.code] ?: sc.credits }
    val semCredits = active.sumOf { creditOf(it) ?: 0.0 } + added.sumOf { it.credits }
    val goal = GpaPlanner.goal(cgpa, done, semCredits, target)
    val suggested = goal?.suggested ?: PlannerGrade.A
    val planned = active.mapNotNull { sc -> creditOf(sc)?.let { it to (grades[sc.code] ?: suggested) } } +
        added.map { it.credits to (grades["+${it.id}"] ?: suggested) }
    val projection = GpaPlanner.project(cgpa, done, planned)

    Page("GPA Planner", subtitle = "VTOP ${gh?.cgpa ?: "-"}  ·  ${trimNumber(done)} credits earned") {
        // The hero: where the plan takes your CGPA.
        if (planned.isNotEmpty()) {
            GpaHero(
                "New CGPA", "VTOP ${gh?.cgpa ?: "-"}", projection.newCgpa, cgpa, target, projection.change,
                listOf("Sem credits" to trimNumber(projection.semesterCredits), "Sem GPA" to dotF2(projection.semesterGpa)),
            )
        } else {
            GpaHero("Current CGPA", "Target ${"%.1f".format(target)}", cgpa, cgpa, target, null, emptyList())
        }

        // The target.
        DotCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel("Target CGPA", Modifier.weight(1f), style = DotType.labelSmall)
                GpaRound(GpaMinus, "Lower the target") { target = (Math.round((target - 0.1) * 10) / 10.0).coerceAtLeast(5.0) }
                Spacer(Modifier.width(8.dp))
                GpaRound(GpaPlus, "Raise the target") { target = (Math.round((target + 0.1) * 10) / 10.0).coerceAtMost(10.0) }
            }
            Spacer(Modifier.height(6.dp))
            Text("%.1f".format(target), style = DotType.figure, color = c.text, maxLines = 1)
            Spacer(Modifier.height(10.dp))
            GpaDotSlider(target) { target = it }
            if (goal != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    when {
                        goal.alreadyThere -> "You are already above this target."
                        !goal.reachable -> "Not reachable this semester (best possible ${dotF2(goal.best)})."
                        else -> "You need a ${dotF2(goal.required)} GPA this semester."
                    },
                    style = DotType.bodySmall, color = if (!goal.reachable) c.accent else c.text,
                )
            }
            Spacer(Modifier.height(12.dp))
            GpaKv("Current CGPA (VTOP)", gh?.cgpa ?: "-")
            GpaKv("Credits earned", trimNumber(done))
        }

        DotGroup {
            row {
                DotRow(
                    "Improve CGPA", "Try different grades for past courses and see your CGPA change", DotIcons.Grades,
                    onClick = { nav.push { ImproveCgpaPage() } },
                )
            }
        }

        if (!complete && fromTable.isNotEmpty()) {
            Text(
                "This timetable was saved before course credits were kept. Refresh the timetable for exact credits.",
                Modifier.padding(horizontal = 6.dp), style = DotType.bodySmall, color = c.textTertiary,
            )
        }
        if (removed.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            MonoLabel("${removed.size} course${if (removed.size == 1) "" else "s"} removed", Modifier.weight(1f), style = DotType.labelSmall)
            DotChip("Restore", onClick = { removed.clear() })
        }
        if (active.isEmpty() && added.isEmpty()) {
            DotCard {
                MonoLabel("Nothing to plan", style = DotType.labelSmall)
                Spacer(Modifier.height(8.dp))
                Text("Add a course, or refresh your timetable.", style = DotType.body, color = c.textSecondary)
            }
        } else {
            MonoLabel("Courses", Modifier.padding(start = 14.dp, top = 6.dp))
        }

        for (sc in active) DotCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(sc.name, style = DotType.cardTitle, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    MonoLabel(sc.code, style = DotType.labelSmall)
                }
                Spacer(Modifier.width(10.dp))
                GpaRound(GpaX, "Remove") { removed.add(sc.code) }
            }
            Spacer(Modifier.height(14.dp))
            val cr = creditOf(sc)
            if (cr == null) {
                MonoLabel("Credits unknown: set them to include this course", color = c.accent, style = DotType.labelSmall, maxLines = 2)
                Spacer(Modifier.height(10.dp))
            }
            GpaStepper(cr) { credits[sc.code] = it }
            Spacer(Modifier.height(14.dp))
            DotGradeStrip(grades[sc.code] ?: suggested) { grades[sc.code] = it }
        }
        for (a in added) DotCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GpaField(a.name, { a.name = it }, "Course name", Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                GpaRound(GpaX, "Remove") { added.remove(a) }
            }
            Spacer(Modifier.height(14.dp))
            GpaStepper(a.credits) { a.credits = it }
            Spacer(Modifier.height(14.dp))
            DotGradeStrip(grades["+${a.id}"] ?: suggested) { grades["+${a.id}"] = it }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            DotChip("Add a course", icon = GpaPlus, onClick = { added.add(DotAdded(nextId++, "", 3.0)) })
        }
    }
}

// ------------------------------------------------------------------ improve CGPA

@Composable
internal fun DotImproveCgpaPage() {
    val c = LocalDot.current
    val gh = App.user?.profile?.gradeHistory
    val sessions = remember(gh) { gh?.let { CgpaImprover.sessions(it) } ?: emptyList() }
    val picks = remember { mutableStateMapOf<String, PlannerGrade>() }
    val vtop = gh?.cgpa?.toDoubleOrNull() ?: 0.0
    val outcome = CgpaImprover.cgpa(vtop, sessions, picks)
    Page("Improve CGPA", subtitle = "Tap a grade to try it") {
        if (sessions.isEmpty()) {
            DotCard { Text("No graded courses yet", style = DotType.body, color = c.textSecondary) }
            return@Page
        }
        GpaHero("CGPA after", "VTOP ${dotF2(outcome.now)}", outcome.after, outcome.now, null, outcome.change, emptyList())
        if (!outcome.matchesVtop) {
            Text(
                "Worked out from your grade list; VTOP's own rules may differ slightly.",
                Modifier.padding(horizontal = 6.dp), style = DotType.bodySmall, color = c.textTertiary,
            )
        }
        if (picks.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            MonoLabel("${picks.size} tried", Modifier.weight(1f), style = DotType.labelSmall)
            DotChip("Reset", onClick = { picks.clear() })
        }
        for (s in sessions) {
            val so = CgpaImprover.session(s, picks)
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                MonoLabel(s.label, Modifier.weight(1f))
                if (so.now != null) {
                    Spacer(Modifier.width(8.dp))
                    MonoLabel(
                        "SGPA ${dotF2(so.now)}" + if (so.after != null && Math.abs(so.after - so.now) > 0.0001) " → ${dotF2(so.after)}" else "",
                        color = c.textSecondary, style = DotType.labelSmall,
                    )
                }
            }
            DotGroup {
                for (pc in s.courses) row {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(pc.title, style = DotType.body, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(4.dp))
                                MonoLabel(
                                    "${pc.code} · ${trimNumber(pc.credits)} credits" + if (pc.superseded) " · re-taken later" else "",
                                    style = DotType.labelSmall, maxLines = 2,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(pc.grade, style = DotType.cardTitle, color = if (pc.superseded) c.textTertiary else c.text, maxLines = 1)
                        }
                        if (pc.canChange) {
                            Spacer(Modifier.height(14.dp))
                            DotGradeStrip(picks[pc.key] ?: pc.gradeValue) { g -> if (g == pc.gradeValue) picks.remove(pc.key) else picks[pc.key] = g }
                        }
                    }
                }
            }
        }
    }
}

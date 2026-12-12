package com.minimallabs.vsync.feature.academics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Calculator
import com.composables.icons.lucide.Lucide
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.data.GradeCourse
import com.minimallabs.vsync.data.GradeHistory
import com.minimallabs.vsync.feature.gpa.GpaPlannerPage
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.dot.DotBar
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotGroup
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotRow
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.lit
import com.minimallabs.vsync.ui.dot.litEdge
import com.minimallabs.vsync.ui.dot.onLit
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked
import com.minimallabs.vsync.ui.rememberTicks
import java.util.Locale

private fun dotGradeFail(g: String) = g.trim().uppercase() in setOf("E", "F", "N")
private fun dotGradeTop(g: String) = g.trim().uppercase() in setOf("S", "O", "A+")

/**
 * Grades in the Dot style: the CGPA in a big dotted ring that fills in and counts up, credits earned as a
 * segmented bar beside it, the GPA planner entry, a dot-bar grade mix, month chips, then one row per course
 * with its grade in a round badge (top grades are solid white, a failing one is red).
 */
@Composable
internal fun DotGradesPage() {
    val nav = LocalNav.current
    val ticks = rememberTicks()
    val gh = App.user?.profile?.gradeHistory
    var picked by rememberSaveable { mutableStateOf("All") }
    val calc = remember { Lucide.Calculator.restroked(1.4f) }
    Page("Grades") {
        if (gh == null) { DotGradeEmpty("No grade history"); return@Page }
        DotGradeHero(gh)
        DotGroup {
            row {
                DotRow(
                    title = "GPA Planner", subtitle = "Set a target CGPA and see the grades you need",
                    icon = calc, onClick = { nav.push { GpaPlannerPage() } },
                )
            }
        }
        if (gh.courses.isEmpty()) {
            Text("No graded courses yet.", Modifier.padding(horizontal = 4.dp), style = DotType.bodySmall, color = LocalDot.current.textSecondary)
            return@Page
        }
        val months = remember(gh) { gh.courses.map { it.examMonth.ifBlank { "Other" } }.distinct() }
        val selected = if (picked == "All" || picked in months) picked else "All"
        if (months.size > 1) DotGradeFilter(listOf("All") + months, selected) { ticks.select(); picked = it }
        // Grades of what is showing: a mix, then the rows. Switching month is a plain fade.
        AnimatedContent(selected, transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) }, label = "dotGradesMonth") { sel ->
            val shown = gh.courses.filter { sel == "All" || it.examMonth.ifBlank { "Other" } == sel }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                DotGradeMix(shown)
                if (sel == "All") {
                    for ((month, list) in shown.groupBy { it.examMonth.ifBlank { "Other" } }) {
                        DotGroup(month) { list.forEach { course -> row { DotGradeRow(course, showMonth = false) } } }
                    }
                } else {
                    DotGroup { shown.forEach { course -> row { DotGradeRow(course, showMonth = false) } } }
                }
            }
        }
    }
}

@Composable
private fun DotGradeEmpty(title: String) {
    val c = LocalDot.current
    Column(Modifier.fillMaxWidth().padding(vertical = 44.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(DotIcons.Grades, null, Modifier.size(34.dp), tint = c.textTertiary)
        Spacer(Modifier.height(16.dp))
        Text(title, style = DotType.cardTitle, color = c.text, textAlign = TextAlign.Center)
    }
}

/** The CGPA as one clear figure over a slim dotted bar, with the credits underneath. Plain numerals: this is a number to read. */
@Composable
private fun DotGradeHero(gh: GradeHistory) {
    val c = LocalDot.current
    val cgpa = gh.cgpa.trim().toDoubleOrNull()
    val fill = remember { Animatable(0f) }
    LaunchedEffect(cgpa) { fill.animateTo(((cgpa ?: 0.0) / 10.0).toFloat().coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing)) }
    val earned = gh.creditsEarned.trim().toDoubleOrNull()
    val registered = gh.creditsRegistered.trim().toDoubleOrNull()
    val share = if (earned != null && registered != null && registered > 0) (earned / registered).toFloat().coerceIn(0f, 1f) else null

    DotCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 22.dp, vertical = 22.dp)) {
        MonoLabel("CGPA", style = DotType.labelSmall)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                if (cgpa == null) "-" else String.format(Locale.ENGLISH, "%.2f", cgpa),
                style = DotType.figureLarge.copy(fontSize = 72.sp, lineHeight = 76.sp), color = c.text, maxLines = 1,
            )
            Spacer(Modifier.width(8.dp))
            Text("/ 10", style = DotType.cardTitle, color = c.textTertiary, modifier = Modifier.padding(bottom = 12.dp), maxLines = 1)
        }
        Spacer(Modifier.height(14.dp))
        DotBar(fill.value, segments = 30, height = 6.dp)
        Spacer(Modifier.height(18.dp))
        DotDivider()
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                MonoLabel("Earned", style = DotType.labelSmall)
                Spacer(Modifier.height(4.dp))
                Text(gh.creditsEarned.ifBlank { "-" }, style = DotType.figure.copy(fontSize = 30.sp, lineHeight = 34.sp), color = c.text, maxLines = 1)
            }
            Column(Modifier.weight(1f)) {
                MonoLabel("Registered", style = DotType.labelSmall)
                Spacer(Modifier.height(4.dp))
                Text(gh.creditsRegistered.ifBlank { "-" }, style = DotType.figure.copy(fontSize = 30.sp, lineHeight = 34.sp), color = c.text, maxLines = 1)
            }
            if (share != null) Column(Modifier.weight(1f)) {
                MonoLabel("Ratio", style = DotType.labelSmall)
                Spacer(Modifier.height(4.dp))
                Text("${Math.round(share * 100)}%", style = DotType.figure.copy(fontSize = 30.sp, lineHeight = 34.sp), color = c.text, maxLines = 1)
            }
        }
    }
}

/** The grade mix: one dotted bar per grade, as long as its share of the most common grade. */
@Composable
private fun DotGradeMix(courses: List<GradeCourse>) {
    if (courses.isEmpty()) return
    val c = LocalDot.current
    val counts = remember(courses) { courses.groupingBy { it.grade.trim().ifBlank { "-" } }.eachCount().entries.sortedByDescending { it.value } }
    val most = counts.maxOf { it.value }
    DotCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonoLabel("Grade mix", color = c.text)
            Spacer(Modifier.weight(1f))
            MonoLabel("${courses.size} ${if (courses.size == 1) "course" else "courses"}", style = DotType.labelSmall, color = c.textTertiary)
        }
        Spacer(Modifier.height(10.dp))
        for ((g, n) in counts) {
            val fail = dotGradeFail(g)
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(g, Modifier.width(44.dp), style = DotType.cardTitle, color = if (fail) c.accent else c.text, maxLines = 1)
                DotBar(n.toFloat() / most, Modifier.weight(1f), segments = 24, danger = fail, height = 8.dp)
                MonoLabel("×$n", Modifier.width(40.dp), color = if (fail) c.accent else c.textSecondary, style = DotType.labelSmall)
            }
        }
    }
}

/** A horizontally scrolling row of month chips; the picked one is solid. */
@Composable
private fun DotGradeFilter(options: List<String>, selected: String, onPick: (String) -> Unit) {
    val c = LocalDot.current
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (o in options) {
            val on = o == selected
            Box(
                Modifier.clip(CircleShape)
                    .background(if (on) c.lit else Color.Transparent)
                    .border(1.dp, if (on) c.litEdge else c.outlineStrong, CircleShape)
                    .clickable { onPick(o) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                MonoLabel(o, color = if (on) c.onLit else c.text, style = DotType.labelSmall)
            }
        }
    }
}

/** One course: the grade in a round badge, the title and codes, the credits on the right. */
@Composable
private fun DotGradeRow(course: GradeCourse, showMonth: Boolean) {
    val c = LocalDot.current
    val g = course.grade.trim().ifBlank { "-" }
    val fail = dotGradeFail(g)
    val top = dotGradeTop(g)
    val edge = when { top -> c.litEdge; fail -> c.accent; else -> c.outlineStrong }
    val ink = when { top -> c.onLit; fail -> c.accent; else -> c.text }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(56.dp).clip(CircleShape).background(if (top) c.lit else Color.Transparent).border(1.dp, edge, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            val size = if (g.length > 2) 13.sp else 22.sp
            Text(g, style = DotType.title.copy(fontSize = size, lineHeight = size * 1.2f), color = ink, maxLines = 1)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(course.courseTitle, style = DotType.body, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val meta = listOf(course.courseCode, course.courseType, if (showMonth) course.examMonth else "").filter { it.isNotBlank() }.joinToString("  ·  ")
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                MonoLabel(meta, style = DotType.labelSmall, color = c.textTertiary, maxLines = 2)
            }
        }
        if (course.credits.isNotBlank()) {
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(course.credits.trim(), style = DotType.cardTitle, color = c.text, maxLines = 1)
                MonoLabel("credits", style = DotType.labelSmall, color = c.textTertiary)
            }
        }
    }
}

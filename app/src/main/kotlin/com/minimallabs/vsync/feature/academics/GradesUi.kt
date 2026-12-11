package com.minimallabs.vsync.feature.academics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.data.GradeCourse
import com.minimallabs.vsync.data.GradeHistory
import com.minimallabs.vsync.feature.gpa.GpaPlannerPage
import com.minimallabs.vsync.ui.AppCard
import com.minimallabs.vsync.ui.Blob
import com.minimallabs.vsync.ui.ChipRow
import com.minimallabs.vsync.ui.CountText
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.EmptyState
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.LocalStatus
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.Lucide
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.Pill
import com.minimallabs.vsync.ui.ShapeTile
import com.minimallabs.vsync.ui.WavyRing
import com.minimallabs.vsync.ui.shape
import com.minimallabs.vsync.ui.staggerIn

/** How a grade looks: container, content colour and the blob it sits in. */
private class GradeTone(val container: Color, val content: Color, val blob: Blob)

@Composable
private fun toneFor(grade: String): GradeTone {
    val st = LocalStatus.current
    val s = MaterialTheme.colorScheme
    return when (grade.trim().uppercase()) {
        "S", "O", "A+" -> GradeTone(st.successContainer, st.success, Blob.Sunny)
        "A", "A-" -> GradeTone(s.primaryContainer, s.onPrimaryContainer, Blob.Cookie)
        "B+", "B" -> GradeTone(s.tertiaryContainer, s.onTertiaryContainer, Blob.Clover)
        "C", "D" -> GradeTone(st.warningContainer, st.warning, Blob.Gem)
        "E", "F", "N" -> GradeTone(st.dangerContainer, st.danger, Blob.Pentagon)
        else -> GradeTone(st.neutralContainer, st.neutral, Blob.Pill)
    }
}

/**
 * Grades, Pixel Minimal: the CGPA in a ring that fills in and counts up, credits beside it, the
 * GPA planner entry, a grade-mix bar, month chips, and one tonal row per course with its grade in
 * a blob. (The first replacement for the old [GradesPage]; the parent swaps it in.)
 */
@Composable
fun GradesPage() {
    if (App.prefs.uiStyle == "dot") { DotGradesPage(); return }
    val nav = LocalNav.current
    val gh = App.user?.profile?.gradeHistory
    var picked by rememberSaveable { mutableStateOf("All") }
    Page("Grades") {
        if (gh == null) { EmptyState("No grade history"); return@Page }
        Box(Modifier.staggerIn(0, "grades")) { Hero(gh) }
        AppCard(onClick = { nav.push { GpaPlannerPage() } }, padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShapeTile(Blob.Flower, size = 48.dp, container = MaterialTheme.colorScheme.secondaryContainer) {
                    Icon(Lucide.Calculator, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("GPA Planner", style = MaterialTheme.typography.titleMedium)
                    Detail("Set a target CGPA and see the grades you need")
                }
                Icon(Lucide.ChevronRight, null, Modifier.size(22.dp), tint = LocalTones.current.tertiaryLabel)
            }
        }
        if (gh.courses.isEmpty()) {
            Detail("No graded courses yet.", Modifier.padding(horizontal = 4.dp))
            return@Page
        }
        val months = remember(gh) { gh.courses.map { it.examMonth.ifBlank { "Other" } }.distinct() }
        val selected = if (picked == "All" || picked in months) picked else "All"
        if (months.size > 1) ChipRow(listOf("All") + months, selected) { picked = it }
        // Grades of what is showing: a mix bar, then the rows. Switching month is a plain fade.
        AnimatedContent(selected, transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) }, label = "gradesMonth") { sel ->
            val shown = gh.courses.filter { sel == "All" || it.examMonth.ifBlank { "Other" } == sel }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Distribution(shown)
                if (sel == "All") {
                    for ((month, courses) in shown.groupBy { it.examMonth.ifBlank { "Other" } }) {
                        Text(month, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 6.dp, top = 6.dp))
                        courses.forEach { CourseRow(it) }
                    }
                } else shown.forEach { CourseRow(it) }
            }
        }
    }
}

/** CGPA ring (fills in from empty, the number counts up with it) and the credits. */
@Composable
private fun Hero(gh: GradeHistory) {
    val scheme = MaterialTheme.colorScheme
    val cgpa = gh.cgpa.trim().toDoubleOrNull()
    val fill = remember { Animatable(0f) }
    LaunchedEffect(cgpa) { fill.animateTo(((cgpa ?: 0.0) / 10.0).toFloat().coerceIn(0f, 1f), spring(dampingRatio = 0.9f, stiffness = 55f)) }
    val earned = gh.creditsEarned.trim().toDoubleOrNull()
    val registered = gh.creditsRegistered.trim().toDoubleOrNull()
    AppCard(container = scheme.primaryContainer, padding = PaddingValues(horizontal = 22.dp, vertical = 22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WavyRing(fill.value, size = 132.dp, color = scheme.primary, track = scheme.onPrimaryContainer.copy(alpha = 0.14f)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (cgpa == null) "-" else "%.2f".format(fill.value * 10f),
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 36.sp), color = scheme.onPrimaryContainer,
                    )
                    Text("CGPA", style = MaterialTheme.typography.labelMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.75f))
                }
            }
            Spacer(Modifier.width(20.dp))
            Column {
                Text("Credits earned", style = MaterialTheme.typography.labelLarge, color = scheme.onPrimaryContainer.copy(alpha = 0.8f))
                Row(verticalAlignment = Alignment.Bottom) {
                    val e = gh.creditsEarned.trim().toIntOrNull()
                    if (e != null && earned != null) CountText(e, MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp, lineHeight = 40.sp), color = scheme.onPrimaryContainer)
                    else Text(gh.creditsEarned.ifBlank { "-" }, style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp, lineHeight = 40.sp), color = scheme.onPrimaryContainer)
                    Text("  / ${gh.creditsRegistered.ifBlank { "-" }}", style = MaterialTheme.typography.titleMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.75f), modifier = Modifier.padding(bottom = 6.dp))
                }
                Spacer(Modifier.height(4.dp))
                Detail("registered", color = scheme.onPrimaryContainer.copy(alpha = 0.7f))
                if (earned != null && registered != null && registered > 0) {
                    Spacer(Modifier.height(10.dp))
                    Pill("${Math.round(earned / registered * 100)}% EARNED", color = scheme.onPrimaryContainer)
                }
            }
        }
    }
}

/** The grade mix as one stacked, rounded bar (it opens up once) with a chip per grade. */
@Composable
private fun Distribution(courses: List<GradeCourse>) {
    if (courses.isEmpty()) return
    val counts = remember(courses) { courses.groupingBy { it.grade.trim().ifBlank { "-" } }.eachCount().entries.sortedByDescending { it.value } }
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(650)) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth(reveal.value.coerceAtLeast(0.001f)).height(14.dp).clip(RoundedCornerShape(7.dp)),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            for ((g, n) in counts) Box(Modifier.weight(n.toFloat()).fillMaxHeight().background(toneFor(g).content))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((g, n) in counts) {
                val t = toneFor(g)
                Pill("$g  ×  $n", color = t.content, container = t.container)
            }
        }
    }
}

@Composable
private fun CourseRow(c: GradeCourse) {
    val t = toneFor(c.grade)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(62.dp).clip(t.blob.shape()).background(t.container), contentAlignment = Alignment.Center) {
            Text(c.grade.trim().ifBlank { "-" }, style = MaterialTheme.typography.titleLarge, color = t.content, maxLines = 1)
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(c.courseTitle, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Detail(listOf(c.courseCode, c.courseType).filter { it.isNotBlank() }.joinToString("  ·  "), maxLines = 1)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.credits.isNotBlank()) Pill("${c.credits} CREDITS", color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (c.examMonth.isNotBlank()) Pill(c.examMonth.uppercase(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

package com.minimallabs.vsync.feature.academics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.data.Mark
import com.minimallabs.vsync.data.MarkDetail
import com.minimallabs.vsync.ui.EmptyState
import com.minimallabs.vsync.ui.ErrorLine
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.rememberLoader
import com.minimallabs.vsync.ui.rememberTicks
import com.minimallabs.vsync.ui.swipeBetween
import com.minimallabs.vsync.ui.dot.DotBar
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotSegmented
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.safe

/**
 * Marks in the Dot style: Theory / Lab / Project in a pill, two figures for the whole set, then each course
 * as an outlined card with a dotted score ring. A card opens to every component, its bar and what it cost.
 */
@Composable
internal fun DotMarksPage() {
    val loader = rememberLoader<List<Mark>>()
    val ticks = rememberTicks()
    val marks = App.user?.marks ?: emptyList()
    val kinds = remember(marks) { MarkKind.entries.filter { k -> marks.any { kindOf(it) == k } } }
    var picked by rememberSaveable { mutableStateOf(MarkKind.Theory.name) }
    val kind = kinds.firstOrNull { it.name == picked } ?: kinds.firstOrNull()
    val at = kinds.indexOf(kind).coerceAtLeast(0)
    Page(
        "Marks", subtitle = "Synced ${timeAgo(App.prefs.marksLastSync ?: App.prefs.lastSync)}",
        onRefresh = { loader.run { MarksRepo.refresh() } }, refreshing = loader.loading,
    ) {
        loader.error?.let { ErrorLine(it) }
        if (kinds.size > 1) DotSegmented(kinds.map { it.label }, at) { i -> ticks.select(); picked = kinds[i].name }
        val shown = marks.filter { kind == null || kindOf(it) == kind }
        if (shown.isNotEmpty()) Overview(shown)
        Box(
            Modifier.fillMaxWidth().heightIn(min = 560.dp).swipeBetween(
                onPrev = { if (at > 0) { ticks.select(); picked = kinds[at - 1].name } },
                onNext = { if (at in 0 until kinds.lastIndex) { ticks.select(); picked = kinds[at + 1].name } },
            ),
        ) {
            androidx.compose.runtime.key(kind) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (shown.isEmpty()) EmptyState("No marks found", "Marks appear here once your faculty post them.")
                    shown.forEach { DotMarkCard(it) }
                }
            }
        }
    }
}

/** Course count and the average of what has been earned so far. */
@Composable
private fun Overview(shown: List<Mark>) {
    val c = LocalDot.current
    val stats = shown.map { statsOf(it) }.filter { it.max > 0 }
    val avg = if (stats.isEmpty()) null else Math.round(stats.sumOf { it.fraction.toDouble() } / stats.size * 100).toInt()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DotCard(Modifier.weight(1f), padding = androidx.compose.foundation.layout.PaddingValues(18.dp)) {
            MonoLabel("Courses", style = DotType.labelSmall)
            Spacer(Modifier.height(10.dp))
            Text("${shown.size}", style = DotType.stat, color = c.text, maxLines = 1)
        }
        DotCard(Modifier.weight(1f), padding = androidx.compose.foundation.layout.PaddingValues(18.dp)) {
            MonoLabel("Average", style = DotType.labelSmall)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(avg?.toString() ?: "--", style = DotType.stat, color = c.text, maxLines = 1)
                MonoLabel("%", Modifier.padding(start = 4.dp, bottom = 8.dp), color = c.textSecondary)
            }
        }
    }
}

@Composable
private fun Tag(text: String) {
    val c = LocalDot.current
    Box(Modifier.clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape).padding(horizontal = 9.dp, vertical = 3.dp)) {
        MonoLabel(text, color = c.textSecondary, style = DotType.labelSmall)
    }
}

@Composable
private fun DotMarkCard(m: Mark) {
    val c = LocalDot.current
    val st = remember(m) { statsOf(m) }
    var open by rememberSaveable(m.courseCode, m.courseType) { mutableStateOf(false) }
    val lost = remember(m) {
        m.details.sumOf { d ->
            val s = d.scoredMark.trim().toDoubleOrNull(); val mx = d.maxMark.trim().toDoubleOrNull(); val w = d.weightage.trim().toDoubleOrNull()
            if (s != null && mx != null && mx > 0 && w != null) (mx - s) * w / mx else 0.0
        }
    }
    DotCard(onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(m.courseTitle.ifBlank { m.courseCode }, style = DotType.cardTitle, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                MonoLabel(listOf(m.courseCode, m.faculty).filter { it.isNotBlank() }.joinToString("  ·  "), style = DotType.labelSmall)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag(kindOf(m).label)
                    if (m.slot.isNotBlank()) Tag(m.slot.trim())
                }
            }
            Spacer(Modifier.width(12.dp))
            if (st.max > 0) DotRing(st.fraction, size = 84.dp, dots = 30, threshold = null, danger = st.percent < 50) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${Math.round(st.got)}", style = DotType.cardTitle, color = if (st.percent < 50) c.accent else c.text, maxLines = 1)
                    MonoLabel("/${Math.round(st.max)}", style = DotType.labelSmall, color = c.textSecondary)
                }
            }
        }
        AnimatedVisibility(open && m.details.isNotEmpty()) {
            Column(Modifier.padding(top = 16.dp)) {
                DotDivider()
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Figure("Gained", "%.1f".format(st.got), Modifier.weight(1f), c.safe)
                    Figure("Lost", "%.1f".format(lost), Modifier.weight(1f), if (lost > 0.004) c.accent else c.textSecondary)
                }
                Spacer(Modifier.height(6.dp))
                for (d in m.details) Component(d)
                Spacer(Modifier.height(8.dp))
                DotDivider()
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MonoLabel("Exact total", Modifier.weight(1f))
                    Text("${"%.2f".format(st.got)} / ${trimNumber(st.max)}", style = DotType.data, color = c.text)
                }
            }
        }
    }
}

@Composable
private fun Figure(label: String, value: String, modifier: Modifier, tint: Color) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(tint))
            Spacer(Modifier.width(6.dp))
            MonoLabel(label, style = DotType.labelSmall)
        }
        Spacer(Modifier.height(4.dp))
        Text(value, style = DotType.cardTitle, color = tint)
    }
}

/** One mark component: scored over max, a segmented bar, what it counts for and what it cost. */
@Composable
private fun Component(d: MarkDetail) {
    val c = LocalDot.current
    val score = d.scoredMark.trim().toDoubleOrNull()
    val max = d.maxMark.trim().toDoubleOrNull()
    val w = d.weightage.trim().toDoubleOrNull()
    val wm = d.weightageMark.trim().toDoubleOrNull()
    val lost = if (score != null && max != null && max > 0 && w != null) (max - score) * w / max else null
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(d.markTitle.ifBlank { "Component" }, style = DotType.bodySmall, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            if (score != null && max != null) Text("${trimNumber(score)} / ${trimNumber(max)}", style = DotType.data, color = c.text)
        }
        Spacer(Modifier.height(8.dp))
        if (score != null && max != null && max > 0) {
            // Green is what was earned; the rest of the bar is a faint red, so what was lost is visible at a glance.
            DotBar((score / max).toFloat(), segments = 28, height = 5.dp, litColor = c.safe, offColor = c.accent.copy(alpha = 0.32f))
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel("Counts ${trimNumber(wm ?: 0.0)} of ${trimNumber(w ?: 0.0)}", Modifier.weight(1f), style = DotType.labelSmall)
                if (lost != null && lost > 0.004) MonoLabel("−${trimNumber(Math.round(lost * 100) / 100.0)} lost", style = DotType.labelSmall, color = c.accent)
            }
            if (d.remark.isNotBlank() && d.remark != "-") MonoLabel(d.remark, style = DotType.labelSmall, color = c.textTertiary)
        } else {
            MonoLabel("Not posted yet", style = DotType.labelSmall, color = c.textTertiary)
        }
    }
}

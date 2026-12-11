package com.minimallabs.vsync.feature.academics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Rocket
import com.minimallabs.vsync.data.CapstoneAttendance
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotGroup
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.below
import com.minimallabs.vsync.ui.dot.restroked
import com.minimallabs.vsync.ui.dot.safe

/**
 * Capstone attendance in the Dot style: one hero card with the project, a dotted ring for the percentage and the
 * present / on duty / absent counts beside it, the registration facts, then the day-wise punches as a list.
 */
@Composable
internal fun DotCapstonePage(capstone: CapstoneAttendance?, loading: Boolean, error: String?, onRefresh: () -> Unit) {
    val c = LocalDot.current
    Page("Capstone", actions = { DotKitRefresh(loading, onRefresh) }) {
        error?.let { DotKitError(it) }
        val cap = capstone
        if (cap == null) {
            if (loading) DotKitLoading()
            else DotKitEmpty(
                "No capstone attendance", "VTOP shows capstone / SDP attendance only for students registered for one.",
                Lucide.Rocket.restroked(1.4f),
            )
            return@Page
        }
        val pctText = cap.percentage.ifBlank { "-" }.let { if (it.endsWith("%") || it == "-") it else "$it%" }
        val pct = cap.percentage.trim().removeSuffix("%").trim().toDoubleOrNull()
        val low = pct != null && pct < 75.0
        DotCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel("Attendance", Modifier.weight(1f))
                MonoLabel(pctText, color = if (low) c.accent else c.text, style = DotType.labelSmall)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                cap.title.ifBlank { "Capstone project" }, style = DotType.cardTitle, color = c.text,
                maxLines = 3, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                DotRing(((pct ?: 0.0) / 100.0).toFloat(), size = 140.dp, dots = 48, danger = low) {
                    Text(
                        if (pct != null) "${Math.round(pct)}" else "--", style = DotType.stat,
                        color = if (low) c.accent else c.text, maxLines = 1,
                    )
                }
                Spacer(Modifier.width(22.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DotCapCount(cap.present, "Present", c.safe)
                    DotCapCount(cap.onDuty, "On duty", c.textSecondary)
                    DotCapCount(cap.absent, "Absent", if ((cap.absent.trim().toIntOrNull() ?: 0) > 0) c.below else c.textSecondary)
                }
            }
            Spacer(Modifier.height(18.dp))
            DotDivider()
            Spacer(Modifier.height(8.dp))
            DotKitRow("Guide evaluation", cap.guideEvaluationStatus)
            DotKitRow("Registered on", cap.dateOfRegistration)
        }
        if (cap.punches.isNotEmpty()) {
            DotGroup("Day-wise") {
                for (p in cap.punches) row {
                    val st = p.status.lowercase()
                    val tone = if (st.contains("present")) c.safe else if (st.contains("absent")) c.below else c.textSecondary
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${p.date} · ${p.day}", style = DotType.body.copy(fontWeight = FontWeight.W500), color = c.text,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            val meta = listOf(p.dayType, p.punchTime).filter { it.isNotBlank() }.joinToString(" · ")
                            if (meta.isNotEmpty()) {
                                Spacer(Modifier.height(3.dp))
                                MonoLabel(meta, style = DotType.labelSmall, color = c.textSecondary)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        DotKitTag(p.status.ifBlank { "-" }, tone = tone, line = tone)
                    }
                }
            }
        }
    }
}

@Composable
private fun DotCapCount(value: String, label: String, color: Color) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(value.ifBlank { "-" }, style = DotType.data.copy(fontSize = 22.sp, lineHeight = 24.sp), color = color)
        Spacer(Modifier.width(8.dp))
        MonoLabel(label, style = DotType.labelSmall, color = color)
    }
}

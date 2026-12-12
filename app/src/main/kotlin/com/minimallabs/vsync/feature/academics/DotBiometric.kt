package com.minimallabs.vsync.feature.academics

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.data.Biometric
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.lit
import com.minimallabs.vsync.ui.dot.litEdge
import com.minimallabs.vsync.ui.dot.onLit
import com.minimallabs.vsync.ui.dot.MonoLabel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The Biometric log in the Dot style: a strip of the last seven days (the selected one lit white), a pick-date cell,
 * one hero card with the day's entry count, then each entry as an in / out line joined by a dotted rule.
 */
@Composable
internal fun DotBiometricPage(
    today: LocalDate,
    selected: LocalDate,
    rows: List<Biometric>?,
    error: String?,
    loading: Boolean,
    onDay: (LocalDate) -> Unit,
    onRefresh: () -> Unit,
    onPickDate: () -> Unit,
) {
    val c = LocalDot.current
    Page(
        "Biometric Log",
        actions = { DotKitRefresh(loading, onRefresh) },
        subtitle = selected.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)),
    ) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 0..6) {
                val d = today.minusDays(i.toLong())
                DotBioDay(d, on = d == selected, isToday = i == 0) { onDay(d) }
            }
            DotBioPick(onPickDate)
        }
        when {
            rows == null && error != null -> DotKitError(error)
            rows == null -> DotKitLoading()
            rows.isEmpty() -> DotKitEmpty("No biometric entries", "Nothing was recorded on this day.", DotIcons.Biometric)
            else -> {
                // Hero: how many times the day was recorded, with the first in and last out beside it.
                DotCard(inverted = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            MonoLabel("Entries", color = c.onLit.copy(alpha = 0.6f), style = DotType.labelSmall)
                            Spacer(Modifier.height(6.dp))
                            Text("%02d".format(rows.size), style = DotType.statLarge, color = c.onLit, maxLines = 1)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val first = rows.firstOrNull { it.inTime.isNotBlank() }?.inTime
                            val last = rows.lastOrNull { it.outTime.isNotBlank() }?.outTime
                            MonoLabel("First in", color = c.onLit.copy(alpha = 0.6f), style = DotType.labelSmall)
                            Text(first ?: "-", style = DotType.data, color = c.onLit, maxLines = 1)
                            Spacer(Modifier.height(10.dp))
                            MonoLabel("Last out", color = c.onLit.copy(alpha = 0.6f), style = DotType.labelSmall)
                            Text(last ?: "-", style = DotType.data, color = c.onLit, maxLines = 1)
                        }
                    }
                }
                rows.forEachIndexed { i, b -> DotBioEntry(i + 1, b) }
            }
        }
    }
}

@Composable
private fun DotBioDay(d: LocalDate, on: Boolean, isToday: Boolean, onClick: () -> Unit) {
    val c = LocalDot.current
    val shape = RoundedCornerShape(22.dp)
    val ink = if (on) c.onLit else c.text
    Column(
        Modifier.width(62.dp).clip(shape).background(if (on) c.lit else c.surface)
            .border(1.dp, if (on) c.litEdge else c.outline, shape)
            .clickable(onClick = onClick).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MonoLabel(d.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)), color = if (on) c.onLit.copy(alpha = 0.6f) else c.textSecondary, style = DotType.labelSmall)
        Spacer(Modifier.height(6.dp))
        Text("${d.dayOfMonth}", style = DotType.cardTitle, color = ink, maxLines = 1)
        Spacer(Modifier.height(8.dp))
        Box(Modifier.size(5.dp).clip(CircleShape).background(if (isToday) c.accent else Color.Transparent))
    }
}

@Composable
private fun DotBioPick(onClick: () -> Unit) {
    val c = LocalDot.current
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.width(62.dp).clip(shape).border(1.dp, c.outlineStrong, shape).clickable(onClick = onClick).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MonoLabel("Pick", color = c.textSecondary, style = DotType.labelSmall)
        Spacer(Modifier.height(6.dp))
        Icon(DotIcons.Calendar, "Pick date", Modifier.size(22.dp), tint = c.text)
        Spacer(Modifier.height(8.dp))
        Box(Modifier.size(5.dp))
    }
}

@Composable
private fun DotBioEntry(n: Int, b: Biometric) {
    val c = LocalDot.current
    DotCard(shape = RoundedCornerShape(26.dp), padding = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonoLabel("%02d".format(n), color = c.textTertiary, style = DotType.labelSmall)
            Spacer(Modifier.width(12.dp))
            Text(
                b.location.ifBlank { "Entry ${b.serial}" }, style = DotType.cardTitle, color = c.text,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column {
                MonoLabel("In", style = DotType.labelSmall)
                Spacer(Modifier.height(4.dp))
                Text(b.inTime.ifBlank { "-" }, style = DotType.data, color = c.text, maxLines = 1)
            }
            Box(Modifier.weight(1f).padding(horizontal = 12.dp)) { DotDivider() }
            Column(horizontalAlignment = Alignment.End) {
                MonoLabel("Out", style = DotType.labelSmall)
                Spacer(Modifier.height(4.dp))
                Text(b.outTime.ifBlank { "-" }, style = DotType.data, color = c.text, maxLines = 1)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonoLabel("Duration", Modifier.weight(1f), style = DotType.labelSmall)
            DotKitTag(b.duration.ifBlank { "-" }, tone = c.text)
        }
    }
}

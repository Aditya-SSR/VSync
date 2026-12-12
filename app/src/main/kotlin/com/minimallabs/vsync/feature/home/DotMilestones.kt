package com.minimallabs.vsync.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.Notifications
import com.minimallabs.vsync.ui.DatePickerPopup
import com.minimallabs.vsync.ui.DayFormat
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.TimeFormat
import com.minimallabs.vsync.ui.TimePickerPopup
import com.minimallabs.vsync.ui.dot.DotAlert
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotChip
import com.minimallabs.vsync.ui.dot.DotGroup
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotPillButton
import com.minimallabs.vsync.ui.dot.DotRow
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.dotLit
import com.minimallabs.vsync.ui.dot.onLit
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Countdowns in the Dot style: a card is a big dot-face number of days (a red dot when it is today or tomorrow),
// the manage page is a quiet list, and adding one is mono labels over outlined pill fields.

private val MsTrash: ImageVector by lazy { Lucide.Trash2.restroked(1.4f) }

/** One countdown as an outlined card: title, a big dot-face count, what the unit is, and the moment. */
@Composable
internal fun DotMilestoneCard(m: Milestone, now: Long) {
    val c = LocalDot.current
    val left = m.targetMs - now
    val days = m.daysLeft()
    val done = left <= 0
    val (count, unit) = when {
        done -> "--" to "done"
        days >= 1 -> "$days" to if (days == 1) "day to go" else "days to go"
        left >= 3_600_000L -> "${left / 3_600_000L}" to "hr to go"
        else -> "${(left / 60_000L).coerceAtLeast(1)}" to "min to go"
    }
    DotCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonoLabel(m.title, Modifier.weight(1f), color = c.text)
            if (!done && days <= 1) Box(Modifier.size(7.dp).clip(CircleShape).background(c.accent))
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(count, style = DotType.statLarge, color = c.text, maxLines = 1)
            Spacer(Modifier.width(10.dp))
            MonoLabel(unit, Modifier.padding(bottom = 12.dp), color = c.textSecondary)
        }
        Spacer(Modifier.height(6.dp))
        MonoLabel(
            m.dateTime.format(DateTimeFormatter.ofPattern("EEE d MMM · h:mm a", Locale.ENGLISH)) + (m.info?.let { " · $it" } ?: ""),
            color = c.textSecondary, style = DotType.labelSmall, maxLines = 2,
        )
    }
}

// ------------------------------------------------------------------ manage

@Composable
internal fun DotManageMilestonesPage() {
    val c = LocalDot.current
    val nav = LocalNav.current
    var confirm by remember { mutableStateOf<Milestone?>(null) }
    val list = Milestones.list
    Page("Countdowns", subtitle = if (list.isEmpty()) null else "${list.size} counting down") {
        DotPillButton("Add countdown", Modifier.fillMaxWidth(), filled = true) { nav.push { AddMilestonePage() } }
        if (list.isEmpty()) {
            DotCard { Text("Nothing counting down yet.", style = DotType.body, color = c.textSecondary) }
        } else {
            DotGroup {
                for (m in list) row {
                    Row(
                        Modifier.fillMaxWidth().clickable { confirm = m }.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(m.title, style = DotType.body, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            MonoLabel(
                                m.dateTime.format(DateTimeFormatter.ofPattern("EEE, d MMM · h:mm a", Locale.ENGLISH)) +
                                    if (m.reminderEnabled) "  ·  reminder" else "",
                                style = DotType.labelSmall, maxLines = 2,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        val days = m.daysLeft()
                        MonoLabel(
                            if (m.isPassed()) "Done" else if (days >= 1) "$days d" else "Today",
                            color = if (!m.isPassed() && days <= 1) c.accent else c.textSecondary, style = DotType.labelSmall,
                        )
                        Spacer(Modifier.width(12.dp))
                        Icon(MsTrash, "Remove", Modifier.size(20.dp), tint = c.textSecondary)
                    }
                }
            }
        }
    }
    confirm?.let { m ->
        DotAlert(
            "Remove \"${m.title}\"?", onDismiss = { confirm = null }, confirmLabel = "Remove",
            onConfirm = { confirm = null; Milestones.remove(m.id) }, destructive = true,
        )
    }
}

// ------------------------------------------------------------------ add

@Composable
private fun MsField(value: String, onChange: (String) -> Unit, hint: String, singleLine: Boolean, capitalize: Boolean) {
    val c = LocalDot.current
    val shape = RoundedCornerShape(if (singleLine) 28.dp else 24.dp)
    BasicTextField(
        value = value, onValueChange = onChange, modifier = Modifier.fillMaxWidth(), singleLine = singleLine,
        textStyle = DotType.body.copy(color = c.text), cursorBrush = SolidColor(c.text),
        keyboardOptions = if (capitalize) KeyboardOptions(capitalization = KeyboardCapitalization.Sentences) else KeyboardOptions.Default,
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().clip(shape).border(1.dp, c.outlineStrong, shape).padding(horizontal = 20.dp, vertical = 15.dp)) {
                if (value.isEmpty()) Text(hint, style = DotType.body, color = c.textTertiary)
                inner()
            }
        },
    )
}

/** "When  [Fri, 14 Nov] [9:00 AM]": the date and the time are two outlined chips. */
@Composable
private fun MsMoment(label: String, value: LocalDateTime?, allowedDate: (LocalDate) -> Boolean, onChange: (LocalDateTime) -> Unit) {
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MonoLabel(label, Modifier.padding(start = 14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DotChip(value?.format(DayFormat) ?: "Select a date", icon = DotIcons.Calendar, onClick = { pickDate = true })
            DotChip(value?.format(TimeFormat) ?: "Time", icon = DotIcons.Clock, onClick = { if (value == null) pickDate = true else pickTime = true })
        }
    }
    if (pickDate) DatePickerPopup(value?.toLocalDate(), { pickDate = false }, allowedDate) { d ->
        onChange(LocalDateTime.of(d, value?.toLocalTime() ?: LocalTime.MIDNIGHT))
        if (value == null) pickTime = true
    }
    if (pickTime && value != null) TimePickerPopup(value.toLocalTime(), label, { pickTime = false }) { t ->
        onChange(LocalDateTime.of(value.toLocalDate(), t))
    }
}

@Composable
internal fun DotAddMilestonePage() {
    val c = LocalDot.current
    val nav = LocalNav.current
    var title by remember { mutableStateOf("") }
    var info by remember { mutableStateOf("") }
    var at by remember { mutableStateOf<LocalDateTime?>(null) }
    var remind by remember { mutableStateOf(false) }
    var before by remember { mutableIntStateOf(30) }
    var error by remember { mutableStateOf<String?>(null) }
    val permission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted -> if (!granted) { remind = false; App.toast("Notifications are off, so no reminder can be shown.") } }
    val leads = listOf(10 to "10 min", 30 to "30 min", 60 to "1 hour", 1440 to "1 day")
    Page("New countdown") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MonoLabel("Title", Modifier.padding(start = 14.dp))
            MsField(title, { title = it }, "An exam, a trip, a deadline", singleLine = true, capitalize = true)
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MonoLabel("Details (optional)", Modifier.padding(start = 14.dp))
            MsField(info, { info = it }, "Where, which paper, anything to remember", singleLine = false, capitalize = false)
        }
        MsMoment("When", at, { !it.isBefore(LocalDate.now()) }) { at = it }
        // The only notification prompt in the app is here, at the point of use.
        DotGroup {
            row {
                DotRow("Remind me before", checked = remind, onCheckedChange = { on ->
                    remind = on
                    if (on && android.os.Build.VERSION.SDK_INT >= 33 && !Notifications.allowed(App.context)) {
                        permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                })
            }
            if (remind) row {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for ((minutes, name) in leads) {
                        val on = minutes == before
                        Box(
                            Modifier.clip(CircleShape)
                                .let { if (on) it.dotLit(CircleShape) else it.border(1.dp, c.outlineStrong, CircleShape) }
                                .clickable { before = minutes }.padding(horizontal = 14.dp, vertical = 9.dp),
                        ) { MonoLabel(name, color = if (on) c.onLit else c.text, style = DotType.labelSmall) }
                    }
                }
            }
        }
        error?.let {
            Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(c.accent))
                Spacer(Modifier.width(10.dp))
                Text(it, style = DotType.bodySmall, color = c.accent)
            }
        }
        DotPillButton("Save", Modifier.fillMaxWidth(), filled = true) {
            val tm = at
            error = when {
                title.isBlank() -> "Give it a title."
                tm == null -> "Pick a date and time."
                !tm.isAfter(LocalDateTime.now()) -> "Pick a moment in the future."
                else -> null
            }
            if (error == null && tm != null) {
                Milestones.add(title, info, tm.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), remind, before)
                nav.pop()
            }
        }
    }
}

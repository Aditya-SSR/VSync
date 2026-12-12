package com.minimallabs.vsync.feature.outing

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Lucide
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.Failures
import com.minimallabs.vsync.core.Files
import com.minimallabs.vsync.data.GeneralOuting
import com.minimallabs.vsync.ui.DatePickerPopup
import com.minimallabs.vsync.ui.DayFormat
import com.minimallabs.vsync.ui.ErrorLine
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.TimeFormat
import com.minimallabs.vsync.ui.TimePickerPopup
import com.minimallabs.vsync.ui.rememberLoader
import com.minimallabs.vsync.ui.dot.DotAlert
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotPillButton
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotSegmented
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.dotLit
import com.minimallabs.vsync.ui.dot.onLit
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// The Outing pages in the Dot style. Same fields, same checks, same requests as the Pixel pages in Outing.kt;
// only the presentation differs: outlined cards, mono labels, a dotted stage track for every request.

private val DOT_VTOP_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH)
private const val DOT_FIELD_MAX = 20
private val OutingDownloadIcon by lazy { Lucide.Download.restroked(1.4f) }

@Composable
internal fun DotOutingPage() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Page("Outing", subtitle = "Mentor first, then warden") {
        DotSegmented(listOf("General", "Vacation", "Weekend"), tab) { tab = it }
        when (tab) {
            0 -> DotLeaveTab(LeaveKind.General)
            1 -> DotLeaveTab(LeaveKind.Vacation)
            else -> DotWeekendTab()
        }
    }
}

// ------------------------------------------------------------------ shared pieces

/** A ring of dots with one lit arc, turning: the Dot style's loader. */
@Composable
internal fun DotRingSpinner(modifier: Modifier = Modifier, size: Dp = 56.dp) {
    val t = rememberInfiniteTransition(label = "dotSpin")
    val angle by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "a")
    Box(modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
        DotRing(0.28f, Modifier.graphicsLayer { rotationZ = angle }, size = size, dots = 24, threshold = null)
    }
}

/**
 * An outlined text field with a mono label above it and an optional counter. Used by the outing form and
 * the Automatic OTP page.
 */
@Composable
internal fun DotInputField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    counter: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    secret: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = LocalDot.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonoLabel(label, Modifier.weight(1f), style = DotType.labelSmall)
            if (counter != null) MonoLabel(counter, color = c.textTertiary, style = DotType.labelSmall)
        }
        val shape = RoundedCornerShape(20.dp)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            singleLine = singleLine,
            textStyle = DotType.body.copy(color = c.text),
            cursorBrush = SolidColor(c.text),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            decorationBox = { inner ->
                Row(
                    Modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.outline, shape)
                        .padding(start = 16.dp, end = if (trailing != null) 6.dp else 16.dp, top = 6.dp, bottom = 6.dp)
                        .height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(placeholder, style = DotType.body, color = c.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        inner()
                    }
                    if (trailing != null) trailing()
                }
            },
        )
    }
}

/** A tappable outlined slot (a date, a time): an icon and the value, or a dim prompt while empty. */
@Composable
private fun DotPickSlot(text: String, filled: Boolean, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalDot.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier.height(48.dp).clip(shape).background(c.surface).border(1.dp, c.outline, shape)
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = if (filled) c.text else c.textTertiary)
        Spacer(Modifier.width(10.dp))
        Text(text, style = DotType.body, color = if (filled) c.text else c.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** "Leaving  [Fri, 14 Nov] [9:00 AM]": the date and the time are separate slots (same behaviour as MomentField). */
@Composable
private fun DotMomentField(
    label: String,
    value: LocalDateTime?,
    allowedDate: (LocalDate) -> Boolean,
    onChange: (LocalDateTime) -> Unit,
) {
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MonoLabel(label, style = DotType.labelSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DotPickSlot(value?.format(DayFormat) ?: "Select a date", value != null, DotIcons.Calendar, Modifier.weight(1f)) { pickDate = true }
            DotPickSlot(value?.format(TimeFormat) ?: "Time", value != null, DotIcons.Clock) { if (value == null) pickDate = true else pickTime = true }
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

/** A scrolling row of options; the chosen one is a white pill. */
@Composable
private fun DotChoiceChips(options: List<String>, selected: String?, onPick: (String) -> Unit) {
    val c = LocalDot.current
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (o in options) {
            val on = o == selected
            Box(
                Modifier.height(40.dp).clip(CircleShape)
                    .let { if (on) it.dotLit(CircleShape) else it.border(1.dp, c.outlineStrong, CircleShape) }
                    .clickable(remember { MutableInteractionSource() }, null) { onPick(o) }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) { MonoLabel(o, color = if (on) c.onLit else c.text, style = DotType.labelSmall) }
        }
    }
}

@Composable
private fun DotFormButtons(busy: Boolean, onClear: () -> Unit, onSubmit: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DotPillButton("Clear", Modifier.weight(1f), enabled = !busy, onClick = onClear)
        DotPillButton(if (busy) "Applying..." else "Apply", Modifier.weight(1f), filled = true, enabled = !busy, onClick = onSubmit)
    }
}

/** A small mono caption over a hairline: starts a group inside a card. */
@Composable
private fun DotFormSection(label: String) {
    Spacer(Modifier.height(4.dp))
    DotDivider()
    MonoLabel(label)
}

// ------------------------------------------------------------------ request cards

@Composable
private fun DotStatusChip(status: String) {
    val c = LocalDot.current
    val label = OutingRules.statusLabel(status)
    val approved = label == "Approved"
    val ink = when (label) {
        "Approved" -> c.onLit
        "Rejected" -> c.accent
        "Pending" -> c.text
        else -> c.textSecondary
    }
    val edge = when (label) {
        "Rejected" -> c.accent
        "Pending" -> c.outlineStrong
        else -> c.outline
    }
    Box(
        Modifier.clip(CircleShape).let { if (approved) it.dotLit(CircleShape) else it.border(1.dp, edge, CircleShape) }
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) { MonoLabel(label, color = ink, style = DotType.labelSmall) }
}

/** A line of dots between two stages. */
@Composable
private fun DotStageLine(modifier: Modifier, shown: Boolean, lit: Boolean) {
    val c = LocalDot.current
    val color = if (lit) c.text else c.outlineStrong
    Canvas(modifier.height(6.dp)) {
        if (!shown) return@Canvas
        val pitch = 6.dp.toPx()
        val r = 1.1.dp.toPx()
        val inset = 8.dp.toPx()
        var x = inset
        while (x <= size.width - inset) {
            drawCircle(color, r, Offset(x, size.height / 2))
            x += pitch
        }
    }
}

/**
 * Mentor, then warden, then approved: three nodes joined by dots, lit as far as the request has got.
 * The stage it is waiting at is the one lit red ("now"). Nothing is drawn for a rejected request.
 */
@Composable
private fun DotStages(status: String) {
    val stage = OutingRules.stage(status)
    if (stage < 0) return
    val c = LocalDot.current
    val labels = listOf("Mentor", "Warden", "Approved")
    Row(Modifier.fillMaxWidth()) {
        labels.forEachIndexed { i, label ->
            val done = i < stage || (stage == 2 && i == 2)
            val active = i == stage && stage < 2
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DotStageLine(Modifier.weight(1f), shown = i != 0, lit = i <= stage)
                    Box(
                        Modifier.size(12.dp).clip(CircleShape).let {
                            when {
                                done -> it.background(c.text)
                                active -> it.background(c.accent)
                                else -> it.border(1.5.dp, c.outlineStrong, CircleShape)
                            }
                        },
                    )
                    DotStageLine(Modifier.weight(1f), shown = i != 2, lit = i < stage)
                }
                Spacer(Modifier.height(8.dp))
                MonoLabel(label, color = if (done || active) c.text else c.textTertiary, style = DotType.labelSmall)
            }
        }
    }
}

/** "Leaving" on the left, "Back" on the right, a few dots between. */
@Composable
private fun DotMomentPair(o: GeneralOuting) {
    val c = LocalDot.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            MonoLabel("Leaving", color = c.textTertiary, style = DotType.labelSmall)
            Spacer(Modifier.height(4.dp))
            Text(o.fromDate.substringBefore(' ').ifBlank { "-" }, style = DotType.body, color = c.text, maxLines = 1)
            MonoLabel(o.fromTime.ifBlank { "-" }, color = c.textSecondary, style = DotType.data)
        }
        DotStageLine(Modifier.width(40.dp), shown = true, lit = false)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            MonoLabel("Back", color = c.textTertiary, style = DotType.labelSmall)
            Spacer(Modifier.height(4.dp))
            Text(o.toDate.substringBefore(' ').ifBlank { "-" }, style = DotType.body, color = c.text, maxLines = 1, textAlign = TextAlign.End)
            MonoLabel(o.toTime.ifBlank { "-" }, color = c.textSecondary, style = DotType.data)
        }
    }
}

@Composable
private fun DotKeyValue(label: String, value: String) {
    val c = LocalDot.current
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        MonoLabel(label, color = c.textTertiary, style = DotType.labelSmall)
        Spacer(Modifier.width(12.dp))
        Text(
            value.ifBlank { "-" }, style = DotType.body, color = c.text, textAlign = TextAlign.End,
            modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DotActionChip(text: String, danger: Boolean, icon: ImageVector? = null, onClick: () -> Unit) {
    val c = LocalDot.current
    val ink = if (danger) c.accent else c.text
    Row(
        Modifier.clip(CircleShape).border(1.dp, if (danger) c.accent else c.outlineStrong, CircleShape)
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(16.dp), tint = ink)
            Spacer(Modifier.width(8.dp))
        }
        MonoLabel(text, color = ink, style = DotType.labelSmall)
    }
}

/** One request: place and status, why, the details, the stage track, then the actions it allows. */
@Composable
private fun DotRequestCard(
    place: String,
    purpose: String,
    status: String,
    canDownload: Boolean,
    onDownload: () -> Unit,
    canCancel: Boolean,
    confirmTitle: String,
    onCancel: () -> Unit,
    details: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalDot.current
    var confirm by remember { mutableStateOf(false) }
    DotCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(place.ifBlank { "-" }, style = DotType.cardTitle, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (purpose.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(purpose, style = DotType.bodySmall, color = c.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(10.dp))
            DotStatusChip(status)
        }
        Spacer(Modifier.height(16.dp))
        details()
        if (OutingRules.stage(status) >= 0) {
            Spacer(Modifier.height(18.dp))
            DotStages(status)
        }
        if (canDownload || canCancel) {
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canDownload) DotActionChip("Download pass", false, OutingDownloadIcon, onDownload)
                if (canCancel) DotActionChip("Cancel request", true) { confirm = true }
            }
        }
    }
    if (confirm) DotConfirmDialog(confirmTitle, { confirm = false }, "Yes", null) { onCancel() }
}

@Composable
private fun DotHistoryHeader(label: String, count: Int?) {
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        MonoLabel(label, Modifier.weight(1f))
        if (count != null) MonoLabel("$count", color = LocalDot.current.textTertiary)
    }
}

@Composable
private fun DotEmptyCard(text: String) {
    DotCard {
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            MonoLabel(text, color = LocalDot.current.textSecondary, style = DotType.labelSmall)
        }
    }
}

/** The shared confirm dialog of the Dot style (see [ConfirmDialog]). */
@Composable
internal fun DotConfirmDialog(title: String, onDismiss: () -> Unit, confirmLabel: String, text: String?, onConfirm: () -> Unit) {
    DotAlert(
        title = title, onDismiss = onDismiss, confirmLabel = confirmLabel,
        onConfirm = { onDismiss(); onConfirm() },
        text = text, dismissLabel = "No", destructive = true,
    )
}

// ------------------------------------------------------------------ general and vacation

@Composable
private fun DotLeaveTab(kind: LeaveKind) {
    val scope = rememberCoroutineScope()
    var place by rememberSaveable(kind) { mutableStateOf("") }
    var purpose by rememberSaveable(kind) { mutableStateOf("") }
    var from by remember(kind) { mutableStateOf<LocalDateTime?>(null) }
    var to by remember(kind) { mutableStateOf<LocalDateTime?>(null) }
    var error by remember(kind) { mutableStateOf<String?>(null) }
    var busy by remember(kind) { mutableStateOf(false) }
    val history = rememberLoader(OutingRepo.cached(kind))
    LaunchedEffect(kind) { history.run { OutingRepo.leave(kind) } }
    val general = kind == LeaveKind.General
    val c = LocalDot.current

    fun submit() {
        val f = from; val t = to
        error = when {
            place.isBlank() -> "Please enter the place of visit"
            purpose.isBlank() -> "Please enter the purpose of visit"
            f == null -> "Please pick the day and time you leave"
            t == null -> "Please pick the day and time you are back"
            !OutingRules.timeAllowed(f) || !OutingRules.timeAllowed(t) -> "Please select a time between 06:00 AM and 10:00 PM"
            !t.isAfter(f) -> "You must be back after the time you leave"
            general && f.isBefore(LocalDateTime.now().plusHours(24)) -> "The leaving time must be at least 24 hours from now"
            general && f.toLocalDate().isAfter(LocalDate.now().plusDays(30)) -> "You can apply up to 30 days ahead"
            java.time.temporal.ChronoUnit.DAYS.between(f.toLocalDate(), t.toLocalDate()) + 1 > kind.maxDays ->
                "${kind.title} leave can be at most ${kind.maxDays} days"
            else -> null
        }
        if (error != null || f == null || t == null) return
        busy = true
        scope.launch {
            try {
                val hhmm = DateTimeFormatter.ofPattern("HH:mm")
                val reply = App.vtop { it.text(kind.submitMethod, place.trim(), purpose.trim(), f.format(DOT_VTOP_DAY), f.format(hhmm), t.format(DOT_VTOP_DAY), t.format(hhmm)) }
                App.toast(reply.ifBlank { "Request submitted." })
                place = ""; purpose = ""; from = null; to = null
                history.run { OutingRepo.leave(kind) }
            } catch (e: Throwable) {
                error = Failures.messageFor(e)
            } finally {
                busy = false
            }
        }
    }

    DotCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                MonoLabel(if (general) "General outing" else "Vacation")
                Spacer(Modifier.height(6.dp))
                Text(
                    if (general) "1 to 15 days. Your mentor approves first, then your warden."
                    else "Up to 21 days. Your mentor approves first, then your warden.",
                    style = DotType.bodySmall, color = c.textSecondary,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text("${kind.maxDays}", style = DotType.stat, color = c.text, maxLines = 1)
                MonoLabel("days max", color = c.textTertiary, style = DotType.labelSmall)
            }
        }
        Spacer(Modifier.height(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            DotInputField("Place of visit", place, { place = it.take(DOT_FIELD_MAX) }, counter = "${place.length}/$DOT_FIELD_MAX", enabled = !busy)
            DotInputField("Purpose of visit", purpose, { purpose = it.take(DOT_FIELD_MAX) }, counter = "${purpose.length}/$DOT_FIELD_MAX", enabled = !busy)
            DotFormSection("When")
            val today = LocalDate.now()
            DotMomentField("Leaving", from, allowedDate = { !it.isBefore(today) && (!general || !it.isAfter(today.plusDays(30))) }) {
                from = it; if (to != null && !to!!.isAfter(it)) to = null
            }
            DotMomentField("Back", to, allowedDate = {
                val start = from?.toLocalDate() ?: today
                !it.isBefore(start) && !it.isAfter(start.plusDays((kind.maxDays - 1).toLong()))
            }) { to = it }
            Text(
                "Leaving and returning must be between 6:00 AM and 10:00 PM." + if (general) " Leave at least 24 hours ahead." else "",
                style = DotType.bodySmall, color = c.textTertiary,
            )
            error?.let { ErrorLine(it) }
            DotFormButtons(busy, { place = ""; purpose = ""; from = null; to = null; error = null }) { submit() }
        }
    }

    val rows = history.value
    DotHistoryHeader("Your requests", rows?.size)
    when {
        rows == null && history.error != null -> ErrorLine(history.error!!)
        rows == null -> DotRingSpinner()
        rows.isEmpty() -> DotEmptyCard("No ${kind.title.lowercase()} requests yet")
        else -> for (o in rows) {
            DotRequestCard(
                place = o.placeOfVisit, purpose = o.purposeOfVisit, status = o.status,
                canDownload = o.canDownload,
                onDownload = {
                    scope.launch { Files.fetchSaveOpen("${kind.title.lowercase()}_outing_${o.leaveId}", "${kind.title} Outing Pass", "pdf") { App.vtop { c2 -> c2.bytes("general_outing_pdf", o.leaveId) } } }
                },
                canCancel = o.leaveId.isNotBlank() && OutingRules.statusLabel(o.status) == "Pending",
                confirmTitle = "Cancel this request?",
                onCancel = {
                    scope.launch {
                        try { App.toast(App.vtop { it.text(kind.deleteMethod, o.leaveId) }.ifBlank { "Request cancelled." }) }
                        catch (e: Throwable) { App.toast(Failures.messageFor(e)) }
                        history.run { OutingRepo.leave(kind) }
                    }
                },
            ) { DotMomentPair(o) }
        }
    }
}

// ------------------------------------------------------------------ weekend

@Composable
private fun DotWeekendTab() {
    val scope = rememberCoroutineScope()
    var place by rememberSaveable { mutableStateOf<String?>(null) }
    var purpose by rememberSaveable { mutableStateOf("") }
    var date by remember { mutableStateOf<LocalDate?>(null) }
    var slot by rememberSaveable { mutableStateOf<String?>(null) }
    var contact by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var pick by remember { mutableStateOf(false) }
    val history = rememberLoader(OutingRepo.cachedWeekend())
    LaunchedEffect(Unit) { history.run { OutingRepo.weekend() } }
    val bypass = App.prefs.bypassWeekendOutingRestriction
    val c = LocalDot.current

    fun submit() {
        val d = date
        error = when {
            place == null -> "Please select a place"
            purpose.isBlank() -> "Please enter purpose"
            d == null -> "Please select a date"
            slot == null -> "Please select a time slot"
            contact.isBlank() -> "Please enter contact number"
            !Regex("^\\d{10}$").matches(contact.trim()) -> "Contact number must be 10 digits"
            OutingRules.isDeadlinePassed(d, LocalDateTime.now(), bypass) -> "Application deadline has passed for this date"
            else -> null
        }
        if (error != null || d == null) return
        busy = true
        scope.launch {
            try {
                val reply = App.vtop { it.text("submit_weekend_outing", place!!, purpose.trim(), d.format(DOT_VTOP_DAY), slot!!, contact.trim()) }
                App.toast(reply.ifBlank { "Outing request submitted." })
                place = null; purpose = ""; date = null; slot = null; contact = ""
                history.run { OutingRepo.weekend() }
            } catch (e: Throwable) {
                error = Failures.messageFor(e)
            } finally {
                busy = false
            }
        }
    }

    DotCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                MonoLabel("Weekend outing")
                Spacer(Modifier.height(6.dp))
                Text("Sunday or Monday. Apply before the deadline for that day.", style = DotType.bodySmall, color = c.textSecondary)
            }
        }
        Spacer(Modifier.height(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            MonoLabel("Place of visit", style = DotType.labelSmall)
            DotChoiceChips(OUTING_PLACES, place) { place = it }
            DotInputField("Purpose of visit", purpose, { purpose = it }, placeholder = "Why are you going?", enabled = !busy)
            DotFormSection("When")
            MonoLabel("Outing date (Sunday or Monday)", style = DotType.labelSmall)
            DotPickSlot(date?.format(DayFormat) ?: "Select a date", date != null, DotIcons.Calendar, Modifier.fillMaxWidth()) { pick = true }
            MonoLabel("Time slot", style = DotType.labelSmall)
            DotChoiceChips(OUTING_TIME_SLOTS, slot) { slot = it }
            DotFormSection("Contact")
            DotInputField(
                "Contact number", contact, { v -> contact = v.filter { it.isDigit() }.take(10) },
                placeholder = "10 digit mobile number", keyboardType = KeyboardType.Phone, enabled = !busy,
            )
            error?.let { ErrorLine(it) }
            DotFormButtons(busy, { place = null; purpose = ""; date = null; slot = null; contact = ""; error = null }) { submit() }
        }
    }
    if (pick) {
        val today = LocalDate.now()
        DatePickerPopup(date, { pick = false }, allowed = {
            !it.isBefore(today) && (it.dayOfWeek == DayOfWeek.SUNDAY || it.dayOfWeek == DayOfWeek.MONDAY) &&
                (bypass || !OutingRules.isDeadlinePassed(it, LocalDateTime.now(), false))
        }) { date = it }
    }

    val rows = history.value
    DotHistoryHeader("History", rows?.size)
    when {
        rows == null && history.error != null -> ErrorLine(history.error!!)
        rows == null -> DotRingSpinner()
        rows.isEmpty() -> DotEmptyCard("No weekend outing requests yet")
        else -> for (o in rows) {
            DotRequestCard(
                place = o.placeOfVisit, purpose = o.purposeOfVisit, status = o.status,
                canDownload = o.canDownload,
                onDownload = {
                    scope.launch { Files.fetchSaveOpen("weekend_outing_${o.bookingId}", "Weekend Outing Pass", "pdf") { App.vtop { c2 -> c2.bytes("weekend_outing_pdf", o.bookingId) } } }
                },
                canCancel = o.bookingId.isNotBlank() && OutingRules.statusLabel(o.status) == "Pending",
                confirmTitle = "Cancel this outing request?",
                onCancel = {
                    scope.launch {
                        try { App.toast(App.vtop { it.text("delete_weekend_outing", o.bookingId) }.ifBlank { "Request cancelled." }) }
                        catch (e: Throwable) { App.toast(Failures.messageFor(e)) }
                        history.run { OutingRepo.weekend() }
                    }
                },
            ) {
                DotKeyValue("Date", o.date)
                DotKeyValue("Time", o.time)
                DotKeyValue("Contact", o.contactNumber)
            }
        }
    }
}

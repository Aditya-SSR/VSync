package com.minimallabs.vsync.feature.dock

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.Tabs
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.feature.academics.AttendancePage
import com.minimallabs.vsync.feature.academics.BiometricPage
import com.minimallabs.vsync.feature.academics.ExamSchedulePage
import com.minimallabs.vsync.feature.academics.FacultyPage
import com.minimallabs.vsync.feature.academics.GradesPage
import com.minimallabs.vsync.feature.academics.MarksPage
import com.minimallabs.vsync.feature.auth.OtpChallenge
import com.minimallabs.vsync.feature.auth.OtpPrompt
import com.minimallabs.vsync.feature.calendar.CalendarPage
import com.minimallabs.vsync.feature.da.DigitalAssignmentPage
import com.minimallabs.vsync.feature.outing.OutingPage
import com.minimallabs.vsync.ui.Blob
import com.minimallabs.vsync.ui.BlobCycle
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.shape
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

// ------------------------------------------------------------------ settings

class DockShortcut(val id: String, val label: String, val icon: ImageVector, val page: @Composable () -> Unit)

object DockShortcuts {
    val all = listOf(
        DockShortcut("attendance", "Attendance", Icons.AutoMirrored.Rounded.FactCheck) { AttendancePage() },
        DockShortcut("marks", "Marks", Icons.Rounded.Checklist) { MarksPage() },
        DockShortcut("exams", "Exam Schedule", Icons.AutoMirrored.Rounded.EventNote) { ExamSchedulePage() },
        DockShortcut("calendar", "Academic Calendar", Icons.Rounded.CalendarMonth) { CalendarPage() },
        DockShortcut("grades", "Grades", Icons.Rounded.School) { GradesPage() },
        DockShortcut("biometric", "Biometric Log", Icons.Rounded.Fingerprint) { BiometricPage() },
        DockShortcut("assignments", "Digital Assignments", Icons.Rounded.UploadFile) { DigitalAssignmentPage() },
        DockShortcut("outing", "Outing", Icons.Rounded.FlightTakeoff) { OutingPage() },
        DockShortcut("faculty", "Faculty Info", Icons.Rounded.Groups) { FacultyPage() },
    )
    fun byId(id: String) = all.firstOrNull { it.id == id } // never rename an id: they are saved
}

/** A place a quick tap can take you: one of the four tabs or any page in [DockShortcuts]. */
class QuickDest(val id: String, val label: String, val icon: ImageVector)

object QuickTaps {
    val none = QuickDest("none", "Just open the menu", Icons.Rounded.AutoAwesome)
    val tabs = listOf(
        QuickDest("tab:0", "For You", Icons.Rounded.Home),
        QuickDest("tab:1", "Timetable", Icons.Rounded.CalendarMonth),
        QuickDest("tab:2", "Academics", Icons.Rounded.School),
        QuickDest("tab:3", "Account", Icons.Rounded.Person),
    )
    val all: List<QuickDest> get() = listOf(none) + tabs + DockShortcuts.all.map { QuickDest(it.id, it.label, it.icon) }
    fun valid(id: String) = all.any { it.id == id }
    fun label(id: String) = all.firstOrNull { it.id == id }?.label ?: none.label

    /** Takes the app to [id] from anywhere. False when there is nothing to open. */
    fun open(nav: com.minimallabs.vsync.ui.Nav, id: String): Boolean {
        if (id.startsWith("tab:")) {
            val tab = id.removePrefix("tab:").toIntOrNull() ?: return false
            nav.popToRoot(); Tabs.index = tab
            return true
        }
        val s = DockShortcuts.byId(id) ?: return false
        nav.popToRoot(); Tabs.index = 2; nav.push(s.page)
        return true
    }
}

/** Thumb Dock settings (SharedPreferences, same keys as the Flutter app). */
object DockSettings {
    val locked = listOf("attendance", "marks")
    private val defaults = listOf("attendance", "marks", "exams")
    const val MAX = 5

    var enabled by mutableStateOf(false); private set
    var rightSide by mutableStateOf(true); private set
    var y by mutableStateOf(0.55f); private set
    var shortcuts by mutableStateOf(defaults); private set

    /** Where a double tap and a triple tap on the handle go (a [QuickTaps] id; "none" = open the menu as usual). */
    var doubleTap by mutableStateOf("tab:1"); private set
    var tripleTap by mutableStateOf("attendance"); private set

    fun chooseDoubleTap(id: String) { doubleTap = id; save() }
    fun chooseTripleTap(id: String) { tripleTap = id; save() }

    fun load() {
        val sp = App.store.sp
        enabled = sp.getBoolean("thumb_dock_enabled_v1", false)
        rightSide = sp.getBoolean("thumb_dock_right_v1", true)
        y = sp.getFloat("thumb_dock_y_v1", 0.55f).coerceIn(0f, 1f)
        shortcuts = normalise(sp.getString("thumb_dock_shortcuts_v1", null)?.split(',')?.filter { it.isNotBlank() } ?: defaults)
        doubleTap = sp.getString("thumb_dock_double_v1", null)?.takeIf { QuickTaps.valid(it) } ?: "tab:1"
        tripleTap = sp.getString("thumb_dock_triple_v1", null)?.takeIf { QuickTaps.valid(it) } ?: "attendance"
    }

    private fun save() = App.store.sp.edit()
        .putBoolean("thumb_dock_enabled_v1", enabled).putBoolean("thumb_dock_right_v1", rightSide)
        .putFloat("thumb_dock_y_v1", y).putString("thumb_dock_shortcuts_v1", shortcuts.joinToString(","))
        .putString("thumb_dock_double_v1", doubleTap).putString("thumb_dock_triple_v1", tripleTap).apply()

    fun normalise(ids: List<String>): List<String> {
        val out = ArrayList(locked)
        for (id in ids) if (id !in out && out.size < MAX && DockShortcuts.byId(id) != null) out.add(id)
        return out
    }

    fun turn(v: Boolean) { enabled = v; save() }
    fun setPosition(right: Boolean, fraction: Float) { rightSide = right; y = fraction.coerceIn(0f, 1f); save() }
    fun toggle(id: String) {
        if (id in locked) return
        shortcuts = if (id in shortcuts) normalise(shortcuts - id) else if (shortcuts.size < MAX) normalise(shortcuts + id) else shortcuts
        save()
    }
}

// ------------------------------------------------------------------ geometry

private sealed interface Hit { data class Main(val i: Int) : Hit; data class Sub(val i: Int) : Hit }

/** Pure layout of the open dock (draw AND hit-test from it). Pixel units. */
private class DockLayout(
    val width: Float, val height: Float, val topInset: Float, val bottomInset: Float,
    val right: Boolean, val handleY: Float, val mainCount: Int, val academicsIndex: Int, val subCount: Int, val px: Float,
) {
    val item = 50 * px; val gap = 12 * px; val sub = 46 * px; val subGap = 9 * px; val subLead = 14 * px
    val columnX = if (right) width - 50 * px else 50 * px
    private val inward = if (right) -1f else 1f
    val columnHeight = mainCount * item + (mainCount - 1).coerceAtLeast(0) * gap
    val columnTop: Float
        get() {
            val lo = topInset + 56 * px
            val hi = height - bottomInset - columnHeight - 24 * px
            return (handleY - columnHeight / 2).coerceIn(lo, maxOf(lo, hi))
        }
    fun main(i: Int) = Offset(columnX, columnTop + item / 2 + i * (item + gap))
    fun sub(j: Int) = Offset(columnX + inward * (item / 2 + subLead + sub / 2 + j * (sub + subGap)), main(academicsIndex).y)

    fun hit(p: Offset, subsOpen: Boolean): Hit? {
        if (subsOpen && subCount > 0) {
            val row = main(academicsIndex).y
            if (abs(p.y - row) <= 30 * px && inward * (p.x - columnX) > item / 2 + 4 * px) {
                val best = (0 until subCount).minBy { abs(p.x - sub(it).x) }
                return if (abs(p.x - sub(best).x) <= sub / 2 + subGap / 2 + 4 * px) Hit.Sub(best) else null
            }
        }
        if (abs(p.x - columnX) > 48 * px) return null
        if (p.y < columnTop - 12 * px || p.y > columnTop + columnHeight + 12 * px) return null
        return Hit.Main((0 until mainCount).minBy { abs(p.y - main(it).y) })
    }
}

private class MainItem(val id: String, val label: String, val icon: ImageVector, val tab: Int?)

// ------------------------------------------------------------------ the dock

/**
 * The Thumb Dock: a handle on a screen edge.
 *  - Hold and slide onto a page, let go to open it. Sliding onto Academics unfolds its shortcuts.
 *  - Tap: the menu stays open for a tap. Double tap and triple tap jump straight to a page chosen in settings.
 *  - Drag the handle to move it; it settles on the nearer edge.
 * A pending OTP adds a key item, and the handle shows its countdown.
 */
@Composable
fun ThumbDock() {
    val nav = LocalNav.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val px = density.density
    val otp = OtpPrompt.state
    val otpPending = otp.isActive && !otp.isSucceeded

    val mains = buildList {
        if (otpPending) add(MainItem("otp", "Enter OTP", Icons.Rounded.VpnKey, null))
        add(MainItem("home", "For You", Icons.Rounded.Home, 0))
        add(MainItem("timetable", "Timetable", Icons.Rounded.CalendarMonth, 1))
        add(MainItem("academics", "Academics", Icons.Rounded.School, 2))
        add(MainItem("account", "Account", Icons.Rounded.Person, 3))
    }
    val academicsIndex = mains.indexOfFirst { it.id == "academics" }
    val shortcuts = DockSettings.shortcuts.mapNotNull { DockShortcuts.byId(it) }

    var open by remember { mutableStateOf(false) }
    var holdMode by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var hover by remember { mutableStateOf<Hit?>(null) }
    var dragPos by remember { mutableStateOf<Offset?>(null) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(open) { progress.animateTo(if (open) 1f else 0f, spring(dampingRatio = 0.78f, stiffness = 520f)) }
    // The Academics shortcuts fan out of the Academics bubble on their own spring.
    val subT = remember { Animatable(0f) }
    LaunchedEffect(expanded) { subT.animateTo(if (expanded) 1f else 0f, spring(dampingRatio = 0.75f, stiffness = 480f)) }

    fun close() { open = false; holdMode = false; expanded = false; hover = null }

    fun choose(hit: Hit, sticky: Boolean) {
        when (hit) {
            is Hit.Sub -> { close(); nav.popToRoot(); Tabs.index = 2; nav.push(shortcuts[hit.i].page) }
            is Hit.Main -> {
                val item = mains[hit.i]
                when {
                    item.id == "otp" -> { close(); OtpPrompt.reopen() }
                    item.id == "academics" && sticky && shortcuts.isNotEmpty() -> {
                        nav.popToRoot(); Tabs.index = 2; expanded = true; hover = null; holdMode = false
                    }
                    else -> { close(); nav.popToRoot(); Tabs.index = item.tab ?: 0 }
                }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val topInset = 48 * px
        val bottomInset = 100 * px
        val usable = h - topInset - bottomInset
        val handleY = topInset + DockSettings.y * usable
        val right = DockSettings.rightSide
        val layout = DockLayout(w, h, topInset, bottomInset, right, handleY, mains.size, academicsIndex, shortcuts.size, px)

        fun updateHover(p: Offset) {
            val hit = layout.hit(p, expanded)
            val nextExpanded = if (hit is Hit.Main) hit.i == academicsIndex && shortcuts.isNotEmpty() else expanded
            if (hit != hover && hit != null) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            hover = hit; expanded = nextExpanded
        }

        // Scrim + menu
        if (progress.value > 0.01f) {
            Box(
                Modifier.fillMaxSize().graphicsLayer { alpha = progress.value }.background(Color.Black.copy(alpha = 0.35f))
                    .pointerInput(open, expanded) {
                        detectTapGestures { p -> val hit = layout.hit(p, expanded); if (hit != null) choose(hit, sticky = true) else close() }
                    },
            )
            val t = progress.value
            val handleOrigin = Offset(if (right) w else 0f, handleY)
            val railColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f)
            // A tonal rail behind the column of bubbles; it grows out of the handle.
            run {
                val railW = layout.item + 16 * px
                val railTop = layout.columnTop - 10 * px
                val railH = layout.columnHeight + 20 * px
                val railShape = RoundedCornerShape(34.dp)
                Box(
                    Modifier.offset { IntOffset((layout.columnX - railW / 2).roundToInt(), railTop.roundToInt()) }
                        .size(with(density) { railW.toDp() }, with(density) { railH.toDp() })
                        .graphicsLayer {
                            alpha = t; scaleX = 0.5f + 0.5f * t; scaleY = 0.5f + 0.5f * t
                            transformOrigin = TransformOrigin(if (right) 1f else 0f, ((handleY - railTop) / railH).coerceIn(0f, 1f))
                        }
                        .shadow(8.dp, railShape).background(railColor, railShape),
                )
            }
            mains.forEachIndexed { i, item ->
                val c = layout.main(i)
                val ti = stag(t, i)
                val pos = Offset(handleOrigin.x + (c.x - handleOrigin.x) * ti, handleOrigin.y + (c.y - handleOrigin.y) * ti)
                DockBubble(item.icon, item.label, hover == Hit.Main(i), pos, layout.item, ti, labelOnLeft = right, showLabel = hover == Hit.Main(i), index = i, emphasis = item.id == "otp")
            }
            if (subT.value > 0.01f && academicsIndex >= 0 && shortcuts.isNotEmpty()) {
                val from = layout.main(academicsIndex)
                val inwardSign = if (right) -1f else 1f
                // A second rail along the row of Academics shortcuts.
                run {
                    val st = subT.value
                    val reach = layout.item / 2 + layout.subLead + layout.sub / 2 + (shortcuts.size - 1) * (layout.sub + layout.subGap) + layout.sub / 2 + 7 * px
                    val railH = layout.sub + 14 * px
                    val startX = layout.columnX
                    val endX = layout.columnX + inwardSign * reach
                    val left = minOf(startX, endX)
                    val railShape = RoundedCornerShape(30.dp)
                    Box(
                        Modifier.offset { IntOffset(left.roundToInt(), (from.y - railH / 2).roundToInt()) }
                            .size(with(density) { abs(endX - startX).toDp() }, with(density) { railH.toDp() })
                            .graphicsLayer {
                                alpha = st; scaleX = 0.4f + 0.6f * st
                                transformOrigin = TransformOrigin(if (right) 1f else 0f, 0.5f)
                            }
                            .shadow(6.dp, railShape).background(railColor, railShape),
                    )
                }
                shortcuts.forEachIndexed { j, s ->
                    val to = layout.sub(j)
                    val tj = stag(subT.value, j)
                    val pos = Offset(from.x + (to.x - from.x) * tj, from.y + (to.y - from.y) * tj)
                    DockBubble(s.icon, s.label, hover == Hit.Sub(j), pos, layout.sub, tj, labelOnLeft = false, showLabel = hover == Hit.Sub(j), above = true, index = j + 2)
                }
            }
        }

        // The handle (stays mounted while the menu is open: the held finger's events route to it).
        val tabW = if (otpPending) 46.dp else 30.dp
        val tabH = 58.dp
        val tabWpx = with(density) { tabW.toPx() }
        val tabHpx = with(density) { tabH.toPx() }
        val shown = dragPos ?: Offset(if (right) w - tabWpx / 2 else tabWpx / 2, handleY)
        var handleOrigin by remember { mutableStateOf(Offset.Zero) }
        var pressed by remember { mutableStateOf(false) }
        // Quick taps: each tap on the handle lights a dot; after a short pause the count picks the action.
        var taps by remember { mutableIntStateOf(0) }
        val tapJob = remember { arrayOfNulls<Job>(1) }
        Box(
            Modifier
                .offset { IntOffset((shown.x - tabWpx / 2).roundToInt(), (shown.y - tabHpx / 2).roundToInt()) }
                .size(tabW, tabH)
                .onGloballyPositioned { handleOrigin = it.boundsInRoot().topLeft }
                .pointerInput(right, otpPending, mains.size) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        val start = down.position
                        var moved = false
                        var held = false
                        var holdJob: Job? = scope.launch {
                            delay(280)
                            held = true
                            tapJob[0]?.cancel(); taps = 0
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            open = true; holdMode = true; expanded = false; hover = null
                        }
                        var last = start
                        while (true) {
                            val ev = awaitPointerEvent()
                            val change = ev.changes.firstOrNull { it.id == down.id } ?: break
                            last = change.position
                            val root = handleOrigin + change.position
                            if (!change.pressed) break
                            if (held) {
                                updateHover(root)
                            } else if (!moved && (change.position - start).getDistance() > viewConfiguration.touchSlop) {
                                moved = true; holdJob?.cancel(); holdJob = null
                                tapJob[0]?.cancel(); taps = 0
                            }
                            if (moved && !held) dragPos = Offset(root.x, root.y)
                            if (change.positionChange() != Offset.Zero) change.consume()
                        }
                        holdJob?.cancel()
                        pressed = false
                        val upRoot = handleOrigin + last
                        when {
                            held -> {
                                val hit = hover ?: layout.hit(upRoot, expanded)
                                if (hit != null) choose(hit, sticky = false)
                                else if ((last - start).getDistance() > 14 * px) close()
                                else holdMode = false // held still: leave it open for a tap
                            }
                            moved -> {
                                val p = dragPos ?: upRoot
                                dragPos = null
                                DockSettings.setPosition(p.x > w / 2, ((p.y - topInset) / usable))
                            }
                            otpPending -> { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); OtpPrompt.reopen() }
                            else -> {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                taps = (taps + 1).coerceAtMost(3)
                                tapJob[0]?.cancel()
                                tapJob[0] = scope.launch {
                                    if (taps < 3) delay(260) // a third tap needs no more waiting
                                    val n = taps; taps = 0
                                    val dest = when (n) { 2 -> DockSettings.doubleTap; 3 -> DockSettings.tripleTap; else -> "none" }
                                    if (n >= 2 && QuickTaps.open(nav, dest)) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                    else { open = true; holdMode = false }
                                }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            // The visual lives in an inner box, so growing it never moves the touch area above.
            val scheme = MaterialTheme.colorScheme
            val active = pressed || open
            val grow by animateFloatAsState(if (active) 1.22f else 1f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "grow")
            val breathe = rememberInfiniteTransition(label = "breathe")
            val glow by breathe.animateFloat(0.3f, 0.9f, infiniteRepeatable(tween(2400), RepeatMode.Reverse), label = "glow")
            // Flush with the screen edge when docked; a full pill while it is being dragged.
            val shape = when {
                dragPos != null -> RoundedCornerShape(18.dp)
                right -> RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomEnd = 6.dp, bottomStart = 18.dp)
                else -> RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 6.dp)
            }
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer {
                        scaleX = grow; scaleY = 1f + (grow - 1f) * 0.4f
                        transformOrigin = TransformOrigin(if (right) 1f else 0f, 0.5f)
                    }
                    .shadow(if (active) 10.dp else 4.dp, shape)
                    .background(if (otpPending) scheme.primaryContainer else scheme.surfaceContainerHighest, shape),
                contentAlignment = Alignment.Center,
            ) {
                if (otpPending) {
                    // A tonal key chip with the countdown.
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.VpnKey, "OTP", Modifier.size(15.dp), tint = scheme.onPrimaryContainer)
                        Text(
                            if (otp.remainingSeconds > 0) OtpChallenge.formatSeconds(otp.remainingSeconds) else "OTP",
                            style = MaterialTheme.typography.labelSmall, color = scheme.onPrimaryContainer,
                        )
                    }
                } else {
                    // A breathing line on the screen edge, and a small grip of three dots.
                    Box(
                        Modifier.align(if (right) Alignment.CenterEnd else Alignment.CenterStart).size(3.dp, 26.dp)
                            .background(scheme.primary.copy(alpha = glow), CircleShape),
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(3) { i ->
                            val lit = active || i < taps
                            val dot by animateColorAsState(if (lit) scheme.primary else scheme.onSurface.copy(alpha = 0.55f), label = "dot")
                            val size by animateDpAsState(if (i < taps) 6.dp else 4.dp, spring(0.5f, 600f), label = "dotSize")
                            Box(Modifier.size(size).background(dot, CircleShape))
                        }
                    }
                }
            }
        }
    }
}

/** Each bubble starts a little after the one before it, so the menu fans out instead of popping. */
private fun stag(t: Float, i: Int) = (t * 1.5f - i * 0.09f).coerceIn(0f, 1f)

/**
 * One bubble of the open menu: a Pixel blob (a different one per [index]) in a tonal colour. The one
 * under the finger turns primary, grows on a bouncy spring and tilts a little; its name appears in
 * a tonal chip beside it.
 */
@Composable
private fun DockBubble(
    icon: ImageVector, label: String, active: Boolean, center: Offset, sizePx: Float, t: Float,
    labelOnLeft: Boolean, showLabel: Boolean, above: Boolean = false, index: Int = 0, emphasis: Boolean = false,
) {
    val density = LocalDensity.current
    val scheme = MaterialTheme.colorScheme
    val sizeDp = with(density) { sizePx.toDp() }
    val pop by animateFloatAsState(if (active) 1.22f else 1f, spring(dampingRatio = 0.5f, stiffness = 520f), label = "pop")
    val tilt by animateFloatAsState(if (active) 10f else 0f, spring(dampingRatio = 0.6f, stiffness = 400f), label = "tilt")
    val scale = pop * (0.4f + 0.6f * t)
    val shape = BlobCycle[index % BlobCycle.size].shape()
    val (bg, fg) = when {
        active -> scheme.primary to scheme.onPrimary
        emphasis -> scheme.primaryContainer to scheme.onPrimaryContainer
        index % 2 == 0 -> scheme.secondaryContainer to scheme.onSecondaryContainer
        else -> scheme.tertiaryContainer to scheme.onTertiaryContainer
    }
    val bgNow by animateColorAsState(bg, label = "bubbleBg")
    val fgNow by animateColorAsState(fg, label = "bubbleFg")
    Box(
        Modifier.offset { IntOffset((center.x - sizePx / 2).roundToInt(), (center.y - sizePx / 2).roundToInt()) }
            .size(sizeDp).graphicsLayer { scaleX = scale; scaleY = scale; rotationZ = tilt; alpha = t }
            .shadow(if (active) 10.dp else 4.dp, shape).background(bgNow, shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, Modifier.size(22.dp).graphicsLayer { rotationZ = -tilt }, tint = fgNow)
    }
    if (t > 0.9f) {
        val chipW = 220.dp
        val chipH = 38.dp
        val chipWpx = with(density) { chipW.toPx() }
        val chipHpx = with(density) { chipH.toPx() }
        val gap = with(density) { 12.dp.toPx() }
        val edge = with(density) { 8.dp.toPx() }
        // The chip sits in a fixed slot and hugs the bubble from inside it.
        Box(
            Modifier.offset {
                when {
                    above -> IntOffset(maxOf(center.x - chipWpx / 2, edge).roundToInt(), (center.y - sizePx / 2 - gap - chipHpx).roundToInt())
                    labelOnLeft -> IntOffset((center.x - sizePx / 2 - gap - chipWpx).roundToInt(), (center.y - chipHpx / 2).roundToInt())
                    else -> IntOffset((center.x + sizePx / 2 + gap).roundToInt(), (center.y - chipHpx / 2).roundToInt())
                }
            }.width(chipW).height(chipH),
            contentAlignment = if (above) Alignment.Center else if (labelOnLeft) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            AnimatedVisibility(
                visible = showLabel,
                enter = fadeIn(tween(120)) + scaleIn(spring(dampingRatio = 0.7f, stiffness = 600f), initialScale = 0.8f),
                exit = fadeOut(tween(80)),
            ) {
                Text(
                    label, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface,
                    modifier = Modifier.shadow(6.dp, CircleShape).background(scheme.surfaceContainerHighest, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

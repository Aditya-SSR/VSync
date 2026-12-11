package com.minimallabs.vsync.feature.mess

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.Table
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Utensils
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.rememberTicks
import com.minimallabs.vsync.ui.swipeBetween
import com.minimallabs.vsync.ui.dot.DotAlert
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotChip
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotPillButton
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotRow
import com.minimallabs.vsync.ui.dot.DotSegmented
import com.minimallabs.vsync.ui.dot.DotSheet
import com.minimallabs.vsync.ui.dot.DotTileShape
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

// The Dot style's Mess menu: a mono label, one outlined card with the day (a big dot-face date and a row of
// dots for the month), the meal switcher, the serving hours and the dishes as a clean numbered list.

private val MessChevronLeft: ImageVector by lazy { Lucide.ChevronLeft.restroked(1.4f) }
private val MessChevronRight: ImageVector by lazy { Lucide.ChevronRight.restroked(1.4f) }
private val MessUtensils: ImageVector by lazy { Lucide.Utensils.restroked(1.4f) }
private val MessSparkles: ImageVector by lazy { Lucide.Sparkles.restroked(1.4f) }
private val MessTable: ImageVector by lazy { Lucide.Table.restroked(1.4f) }
private val MessTrash: ImageVector by lazy { Lucide.Trash2.restroked(1.4f) }

private fun dotMessIcon(kind: String): ImageVector = if (kind == "special") MessSparkles else MessUtensils

/** The Home section in the Dot style. Same data and actions as [MessSection]. */
@Composable
internal fun DotMessSection() {
    val c = LocalDot.current
    val nav = LocalNav.current
    var note by remember { mutableStateOf<String?>(null) }
    var manage by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val pick = rememberXlsxPicker { note = it; if (it != null) App.toast(it) }
    val menu = Mess.menu
    val source = Mess.source
    val today = LocalDate.now()
    val sheet = Mess.activeSheet

    Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        MonoLabel("Mess menu", Modifier.weight(1f))
        if (menu != null) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape).clickable { manage = true },
                contentAlignment = Alignment.Center,
            ) { Icon(DotIcons.More, "Manage mess menu", Modifier.size(18.dp), tint = c.text) }
        } else {
            MonoLabel(
                if (source != null) "Manage ›" else "Upload ›",
                Modifier.clip(CircleShape).clickable { if (source == null) pick() else manage = true }.padding(horizontal = 8.dp, vertical = 4.dp),
                color = c.textSecondary, style = DotType.labelSmall,
            )
        }
    }

    when {
        menu == null && source != null -> DotCard(onClick = { nav.push { MessSheetPage() } }) {
            MonoLabel("Your menu file", style = DotType.labelSmall)
            Spacer(Modifier.height(8.dp))
            Text("VSync could not lay ${source.name} out as a menu. Tap to see the original sheet.", style = DotType.bodySmall, color = c.textSecondary)
        }
        menu == null -> DotCard(onClick = pick) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DotRing(1f, size = 64.dp, dots = 24, threshold = null, litColor = c.textTertiary) {
                    Icon(DotIcons.Upload, null, Modifier.size(24.dp), tint = c.text)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("Upload your mess menu", style = DotType.cardTitle, color = c.text)
                    Spacer(Modifier.height(2.dp))
                    Text("The month's .xlsx from your college email.", style = DotType.bodySmall, color = c.textSecondary)
                }
            }
            Spacer(Modifier.height(16.dp))
            DotPillButton("Choose .xlsx file", Modifier.fillMaxWidth(), filled = true, onClick = pick)
        }
        Mess.needsChoice -> DotCard {
            Text("Which mess are you in?", style = DotType.cardTitle, color = c.text)
            Spacer(Modifier.height(2.dp))
            Text("Pick yours and the menu shows up here.", style = DotType.bodySmall, color = c.textSecondary)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (k in Mess.options(menu)) Column(
                    Modifier.weight(1f).clip(DotTileShape).border(1.dp, c.outlineStrong, DotTileShape)
                        .clickable { Mess.chooseKind(k) }.padding(horizontal = 10.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(dotMessIcon(k), null, Modifier.size(26.dp), tint = c.text)
                    Spacer(Modifier.height(10.dp))
                    Text(messLabel(k), style = DotType.bodySmall, color = c.text, maxLines = 2, textAlign = TextAlign.Center)
                }
            }
        }
        menu.hasEnded(today) -> DotMessNotice(
            "${menu.monthName}'s menu is over", "Upload this month's .xlsx from your email when it arrives.", "Upload new menu", pick,
        )
        else -> DotMessDay(menu, sheet, pick)
    }
    note?.let { Text(it, Modifier.padding(horizontal = 4.dp, vertical = 6.dp), style = DotType.bodySmall, color = c.textSecondary) }

    if (manage) DotSheet(onDismiss = { manage = false }) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Mess menu", style = DotType.cardTitle, color = c.text, modifier = Modifier.padding(start = 4.dp))
            MonoLabel(source?.let { "From ${it.name}" } ?: "No menu uploaded yet", Modifier.padding(start = 4.dp, bottom = 6.dp), style = DotType.labelSmall)
            if (menu != null) {
                MonoLabel("Your mess", Modifier.padding(start = 4.dp, top = 6.dp))
                for (k in Mess.options(menu)) DotSheetTile {
                    DotRow(
                        messLabel(k), null, dotMessIcon(k), value = if (k == Mess.kind) "✓" else null, chevron = false,
                        onClick = { Mess.chooseKind(k); manage = false },
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
            DotSheetTile { DotRow("Insert Excel file", "Upload your mess menu (.xlsx)", DotIcons.Upload, onClick = { manage = false; pick() }) }
            if (source != null) DotSheetTile {
                DotRow("View original sheet", null, MessTable, onClick = { manage = false; nav.push { MessSheetPage() } })
            }
            if (source != null || menu != null) DotSheetTile {
                DotRow("Delete menu", "Remove the uploaded menu from this device", MessTrash, danger = true, chevron = false, onClick = { confirm = true })
            }
        }
    }
    if (confirm) DotAlert(
        "Delete the mess menu?", onDismiss = { confirm = false }, confirmLabel = "Delete",
        onConfirm = { confirm = false; Mess.clear(); manage = false },
        text = "This removes the uploaded menu from this device.", destructive = true,
    )
}

/** An outlined tile that holds one [DotRow] inside a sheet. */
@Composable
private fun DotSheetTile(content: @Composable () -> Unit) {
    val c = LocalDot.current
    val shape = RoundedCornerShape(22.dp)
    Box(Modifier.fillMaxWidth().clip(shape).border(1.dp, c.outline, shape)) { content() }
}

@Composable
private fun DotMessNotice(title: String, message: String, action: String, onAction: () -> Unit) {
    val c = LocalDot.current
    DotCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(c.accent))
            Spacer(Modifier.width(8.dp))
            MonoLabel("Heads up", color = c.accent, style = DotType.labelSmall)
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = DotType.cardTitle, color = c.text)
        Spacer(Modifier.height(4.dp))
        Text(message, style = DotType.bodySmall, color = c.textSecondary)
        Spacer(Modifier.height(16.dp))
        DotPillButton(action, Modifier.fillMaxWidth(), filled = true, onClick = onAction)
    }
}

@Composable
private fun DotMessDay(menu: MessMenu, sheet: String?, onUpload: () -> Unit) {
    val c = LocalDot.current
    val today = LocalDate.now()
    val inMonth = today.year == menu.year && today.monthValue == menu.month
    val month = YearMonth.of(menu.year, menu.month)
    var day by remember(menu) { mutableIntStateOf(if (inMonth) today.dayOfMonth else (menu.daysFor(sheet).keys.minOrNull() ?: 1)) }
    var meal by remember { mutableIntStateOf(if (inMonth) currentMeal() else 0) }
    val lastDay = month.lengthOfMonth()
    val date = month.atDay(day.coerceIn(1, lastDay))
    val isToday = inMonth && day == today.dayOfMonth
    val ticks = rememberTicks()
    // Serving hours: the sheet's own when it lists them (older imports are re-read from the saved file), else the usual hours.
    var timings by remember(menu) { mutableStateOf(menu.timings) }
    LaunchedEffect(menu) {
        if (timings.isEmpty()) {
            timings = withContext(Dispatchers.IO) { Mess.fileBytes()?.let { runCatching { MessReader.timingsFrom(it) }.getOrNull() } ?: emptyMap() }
        }
    }
    var showTimings by remember { mutableStateOf(false) }

    Column {
        // The day: chevrons around a big dot-face date, then the month as a row of dots.
        DotCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DotMessStep(MessChevronLeft, "Previous day", day > 1) { ticks.select(); day-- }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${date.dayOfMonth}", style = DotType.stat, color = c.text, maxLines = 1)
                    Spacer(Modifier.height(4.dp))
                    MonoLabel(date.format(DateTimeFormatter.ofPattern("EEEE · MMM", Locale.ENGLISH)), style = DotType.labelSmall)
                }
                DotMessStep(MessChevronRight, "Next day", day < lastDay) { ticks.select(); day++ }
            }
            Spacer(Modifier.height(14.dp))
            DotMessMonth(lastDay, day, if (inMonth) today.dayOfMonth else -1, { d -> menu.menuFor(d, sheet) != null }) { d ->
                if (d != day) { ticks.select(); day = d }
            }
            AnimatedVisibility(inMonth && !isToday, enter = fadeIn(tween(160)) + expandVertically(), exit = fadeOut(tween(120)) + shrinkVertically()) {
                Box(Modifier.fillMaxWidth().padding(top = 14.dp), contentAlignment = Alignment.Center) {
                    DotChip("Back to today", onClick = { day = today.dayOfMonth; meal = currentMeal() })
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        DotSegmented(MEALS, meal) { if (it != meal) meal = it }
        Spacer(Modifier.height(12.dp))
        // When the chosen meal is served, and a chip for all four.
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(DotIcons.Clock, null, Modifier.size(16.dp), tint = c.textSecondary)
            Spacer(Modifier.width(8.dp))
            AnimatedContent(meal, Modifier.weight(1f), transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(100)) }, label = "dotTiming") { m ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isToday && m == currentMeal()) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(c.accent))
                        Spacer(Modifier.width(8.dp))
                    }
                    MonoLabel(timings[m] ?: (DEFAULT_TIMINGS[m] + "  ·  usual"), color = c.text, style = DotType.labelSmall)
                }
            }
            Spacer(Modifier.width(8.dp))
            DotChip("Timings", onClick = { showTimings = true })
        }
        Spacer(Modifier.height(10.dp))
        // Swipe the dishes sideways to move through the day: Breakfast, Lunch, Snacks, Dinner, then on to the next day.
        val step = { dir: Int ->
            var m = meal + dir
            var d = day
            if (m > 3) { if (d < lastDay) { d++; m = 0 } else m = 3 }
            else if (m < 0) { if (d > 1) { d--; m = 3 } else m = 0 }
            if (d != day || m != meal) { ticks.select(); day = d; meal = m }
        }
        Box(Modifier.fillMaxWidth().swipeBetween(onPrev = { step(-1) }, onNext = { step(1) })) {
            AnimatedContent(
                day * 10 + meal,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                label = "dotMeal",
            ) { key ->
                val d = key / 10
                val m = key % 10
                val dayMenu = menu.menuFor(d, sheet)
                val items = dayMenu?.forMeal(m)
                if (items.isNullOrEmpty()) {
                    DotCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DotRing(0f, size = 48.dp, dots = 16, threshold = null) {
                                Icon(MessUtensils, null, Modifier.size(20.dp), tint = c.textTertiary)
                            }
                            Spacer(Modifier.width(16.dp))
                            Text(
                                if (dayMenu == null) "No menu for this day" else "No ${MEALS[m].lowercase()} listed",
                                style = DotType.body, color = c.textSecondary, modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    DotCard(padding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)) {
                        items.forEachIndexed { i, item ->
                            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))
                            DotDish(i, item)
                        }
                    }
                }
            }
        }
        val left = today.lengthOfMonth() - today.dayOfMonth
        if (inMonth && left <= 2) {
            Spacer(Modifier.height(14.dp))
            DotMessNotice(
                if (left == 0) "Last day of this menu" else "This menu ends in $left ${if (left == 1) "day" else "days"}",
                "Upload next month's menu from your email when it arrives.", "Upload next month's menu", onUpload,
            )
        }
        if (showTimings) DotTimingsSheet(timings, if (isToday) currentMeal() else -1) { showTimings = false }
    }
}

/** One dish: its number in mono, the name, and small outlined tags for a treat or a non-veg dish. */
@Composable
private fun DotDish(index: Int, item: String) {
    val c = LocalDot.current
    val special = isSpecial(item)
    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.width(32.dp).padding(top = 3.dp)) {
            MonoLabel("%02d".format(index + 1), color = if (special) c.text else c.textTertiary, style = DotType.labelSmall)
        }
        Column(Modifier.weight(1f)) {
            Text(item, style = DotType.body, color = c.text)
            if (special) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DotMessTag("Special", c.text)
                    if (isNonVeg(item)) DotMessTag("Non-veg", c.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun DotMessTag(text: String, color: androidx.compose.ui.graphics.Color) {
    val c = LocalDot.current
    Box(Modifier.clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape).padding(horizontal = 9.dp, vertical = 3.dp)) {
        MonoLabel(text, color = color, style = DotType.labelSmall)
    }
}

/** A round outlined chevron button; it dims at the ends of the month. */
@Composable
private fun DotMessStep(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val c = LocalDot.current
    Box(
        Modifier.size(44.dp).clip(CircleShape).border(1.dp, if (enabled) c.outlineStrong else c.outline, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, Modifier.size(20.dp), tint = if (enabled) c.text else c.textTertiary) }
}

/**
 * The month as a row of dots, one per day: a ring-less dot where the menu has the day, a dim one where it does not,
 * a big white dot for the day shown and a red one for today. Tap or slide along it to pick a day.
 */
@Composable
private fun DotMessMonth(days: Int, selected: Int, todayDay: Int, hasMenu: (Int) -> Boolean, onPick: (Int) -> Unit) {
    val c = LocalDot.current
    val pick by rememberUpdatedState(onPick)
    Canvas(
        Modifier.fillMaxWidth().height(30.dp)
            .pointerInput(days) {
                detectTapGestures { p -> pick(((p.x / size.width) * days).toInt().plus(1).coerceIn(1, days)) }
            }
            .pointerInput(days) {
                detectHorizontalDragGestures { change, _ -> pick(((change.position.x / size.width) * days).toInt().plus(1).coerceIn(1, days)) }
            },
    ) {
        val pitch = size.width / days
        for (d in 1..days) {
            val center = Offset(pitch * (d - 0.5f), size.height / 2f)
            when {
                d == selected -> drawCircle(c.text, 4.6.dp.toPx(), center)
                d == todayDay -> drawCircle(c.accent, 3.2.dp.toPx(), center)
                else -> drawCircle(if (hasMenu(d)) c.outlineStrong else c.outline, 2.dp.toPx(), center)
            }
        }
    }
}

/** All four meals' serving hours; the one on now is marked. */
@Composable
private fun DotTimingsSheet(timings: Map<Int, String>, now: Int, onDismiss: () -> Unit) {
    val c = LocalDot.current
    DotSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
            Text("Mess timings", style = DotType.cardTitle, color = c.text)
            Spacer(Modifier.height(6.dp))
            Text(
                if (timings.isEmpty()) "Your menu file does not list serving hours, so these are the usual VIT-AP hours."
                else "Read from your menu file. A meal it does not list shows the usual hours.",
                style = DotType.bodySmall, color = c.textSecondary,
            )
            Spacer(Modifier.height(18.dp))
            MEALS.forEachIndexed { i, name ->
                val on = i == now
                if (i > 0) DotDivider()
                Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (on) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(c.accent))
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(name, style = DotType.body, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (on) {
                        MonoLabel("Now", color = c.accent, style = DotType.labelSmall)
                        Spacer(Modifier.width(10.dp))
                    }
                    MonoLabel(timings[i] ?: DEFAULT_TIMINGS[i], color = if (on) c.text else c.textSecondary, style = DotType.labelSmall)
                }
            }
        }
    }
}

/** A workbook that does not read as a menu, shown as its first sheet: an outlined table in mono. */
@Composable
internal fun DotMessSheetPage() {
    val c = LocalDot.current
    val grid = remember { Mess.rawGrid() }
    Page("Mess sheet", subtitle = Mess.source?.name) {
        if (grid.isEmpty()) {
            DotCard { Text("The file is empty or could not be opened.", style = DotType.body, color = c.textSecondary) }
        } else {
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                for ((r, row) in grid.withIndex()) Row(Modifier.height(IntrinsicSize.Min)) {
                    for (cell in row) Box(
                        Modifier.widthIn(min = 90.dp, max = 180.dp).fillMaxHeight().border(0.5.dp, c.outline).padding(8.dp),
                    ) {
                        if (r == 0) MonoLabel(cell, color = c.text, style = DotType.labelSmall, maxLines = 4)
                        else Text(cell, style = DotType.bodySmall, color = c.textSecondary)
                    }
                }
            }
        }
    }
}

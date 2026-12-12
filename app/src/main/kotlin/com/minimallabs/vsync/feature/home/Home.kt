package com.minimallabs.vsync.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.Notifications
import com.minimallabs.vsync.data.Day
import com.minimallabs.vsync.feature.mess.MessSection
import com.minimallabs.vsync.feature.outing.ConfirmDialog
import com.minimallabs.vsync.feature.timetable.formatFreeDuration
import com.minimallabs.vsync.feature.timetable.formatTimeRange
import com.minimallabs.vsync.feature.timetable.formatTo12Hour
import com.minimallabs.vsync.feature.timetable.isLabClass
import com.minimallabs.vsync.feature.timetable.minutesOf
import com.minimallabs.vsync.feature.timetable.sortedClasses
import com.minimallabs.vsync.ui.AppCard
import com.minimallabs.vsync.ui.Blob
import com.minimallabs.vsync.ui.BreathingBlob
import com.minimallabs.vsync.ui.ChipRow
import com.minimallabs.vsync.ui.CountText
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.ErrorLine
import com.minimallabs.vsync.ui.Group
import com.minimallabs.vsync.ui.ListRow
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.Lucide
import com.minimallabs.vsync.ui.MomentField
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.Pill
import com.minimallabs.vsync.ui.PrimaryButton
import com.minimallabs.vsync.ui.SectionTitle
import com.minimallabs.vsync.ui.TextAction
import com.minimallabs.vsync.ui.WavyBar
import com.minimallabs.vsync.ui.softClickable
import com.minimallabs.vsync.ui.staggerIn
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Tag
import com.minimallabs.vsync.Tabs
import com.minimallabs.vsync.data.Timetable
import com.minimallabs.vsync.feature.academics.AdviceKind
import com.minimallabs.vsync.feature.academics.AttendancePage
import com.minimallabs.vsync.feature.academics.AttendanceStanding
import com.minimallabs.vsync.feature.academics.vtopPercent
import com.minimallabs.vsync.feature.timetable.TimetableRepo
import com.minimallabs.vsync.ui.BlobCycle
import com.minimallabs.vsync.ui.CardShape
import com.minimallabs.vsync.ui.LocalStatus
import com.minimallabs.vsync.ui.ShapeTile
import com.minimallabs.vsync.ui.rememberLoader
import kotlin.math.absoluteValue

/**
 * For You: a slider of today's classes, two quick tiles (attendance and how the day is going),
 * countdowns (when switched on) and the mess menu (when switched on). Pull down to refresh the
 * timetable. The greeting is on the Account page.
 */
@Composable
fun HomeTab() {
    val nav = LocalNav.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val loader = rememberLoader<Timetable>()
    LaunchedEffect(Unit) {
        Milestones.removeExpired()
        while (true) { delay(30_000); now = System.currentTimeMillis() }
    }
    val p = App.prefs
    Page("", back = false, onRefresh = { loader.run { TimetableRepo.refresh() } }, refreshing = loader.loading) {
        // Dot has no header band on Home, so its cards start right under the status bar.
        if (p.uiStyle != "dot") Spacer(Modifier.height(8.dp))
        loader.error?.let { ErrorLine(it) }
        if (p.uiStyle == "dot") { DotHomeBody(now); return@Page }
        Box(Modifier.staggerIn(0, "home")) { ClassSlider(now) }
        Box(Modifier.staggerIn(1, "home")) { QuickTiles(now) }

        if (p.showCountdowns) {
            SectionTitle("Countdowns", Modifier.padding(top = 4.dp), action = { TextAction("Manage") { nav.push { ManageMilestonesPage() } } })
            val list = Milestones.list
            if (list.isEmpty()) {
                AppCard(onClick = { nav.push { AddMilestonePage() } }, container = MaterialTheme.colorScheme.tertiaryContainer) {
                    val on = MaterialTheme.colorScheme.onTertiaryContainer
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        com.minimallabs.vsync.ui.BreathingBlob(
                            com.minimallabs.vsync.ui.Blob.Flower, com.minimallabs.vsync.ui.Blob.Cookie, size = 56.dp, container = on.copy(alpha = 0.14f), millis = 5200,
                        ) { Icon(Lucide.CirclePlus, null, Modifier.size(26.dp), tint = on) }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Track your first countdown", style = MaterialTheme.typography.titleMedium, color = on)
                            Text("An exam, a trip, a deadline", style = MaterialTheme.typography.bodyMedium, color = on.copy(alpha = 0.78f))
                        }
                    }
                }
            } else {
                val pager = rememberPagerState { list.size }
                HorizontalPager(pager, Modifier.fillMaxWidth().height(200.dp), pageSpacing = 12.dp) { i -> MilestoneCard(list[i], now, i) }
                if (list.size > 1) Dots(list.size, pager.currentPage)
            }
        }

        run {
            Spacer(Modifier.height(4.dp))
            Box(Modifier.staggerIn(2, "home")) { Column { MessSection() } }
        }
    }
}

// ---------------------------------------------------------------- quick tiles

/** Two tiles under the slider: how attendance stands, and how today is going. Both open their page. */
@Composable
private fun QuickTiles(@Suppress("UNUSED_PARAMETER") nowMs: Long) {
    val nav = LocalNav.current
    val scheme = MaterialTheme.colorScheme
    val standings = App.user?.attendance.orEmpty().map { AttendanceStanding.of(it) }.filter { it.total > 0 }
    val minute = LocalTime.now().let { it.hour * 60 + it.minute }
    val classes = App.user?.timetable?.let { sortedClasses(it, LocalDate.now().dayOfWeek.value) }.orEmpty()
    if (standings.isEmpty() && classes.isEmpty()) return
    val st = LocalStatus.current
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (standings.isNotEmpty()) {
            val pct = vtopPercent(standings.sumOf { it.attended }, standings.sumOf { it.total })
            val low = standings.count { it.kind == AdviceKind.MustAttend }
            Column(
                Modifier.weight(1f).fillMaxHeight().softClickable { nav.push { AttendancePage() } }
                    .clip(CardShape).background(scheme.primaryContainer).padding(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Lucide.ClipboardCheck, null, Modifier.size(18.dp), tint = scheme.onPrimaryContainer.copy(alpha = 0.8f))
                    Spacer(Modifier.width(8.dp))
                    Text("Attendance", style = MaterialTheme.typography.labelLarge, color = scheme.onPrimaryContainer.copy(alpha = 0.8f))
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.Bottom) {
                    CountText(pct, MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, lineHeight = 44.sp), color = scheme.onPrimaryContainer)
                    Text("%", style = MaterialTheme.typography.titleMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.7f), modifier = Modifier.padding(bottom = 6.dp, start = 1.dp))
                }
                Spacer(Modifier.height(6.dp))
                Pill(if (low == 0) "ALL SAFE" else "$low BELOW 75", color = if (low == 0) st.success else st.danger, container = if (low == 0) st.successContainer else st.dangerContainer)
            }
        }
        if (classes.isNotEmpty()) {
            val done = classes.count { (minutesOf(it.endTime) ?: 0) <= minute }
            val next = classes.firstOrNull { (minutesOf(it.startTime) ?: 0) > minute }
            Column(
                Modifier.weight(1f).fillMaxHeight().softClickable { Tabs.index = 1 }
                    .clip(CardShape).background(scheme.surfaceContainerHigh).padding(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Lucide.CalendarDays, null, Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text("Today", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.Bottom) {
                    CountText(done, MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, lineHeight = 44.sp), color = scheme.onSurface)
                    Text(" / ${classes.size}", style = MaterialTheme.typography.titleLarge, color = scheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    when { next != null -> "Next ${formatTo12Hour(next.startTime)}"; done >= classes.size -> "All done"; else -> "In class" },
                    style = MaterialTheme.typography.labelLarge, color = scheme.onSurface, maxLines = 1,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- class slider

/** One stretching pill per page: dim for finished ones, solid for the one showing. */
@Composable
private fun Dots(count: Int, current: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        repeat(count) { i ->
            val on = i == current
            val w by animateDpAsState(if (on) 26.dp else 8.dp, spring(0.7f, 500f), label = "dot")
            val c by animateColorAsState(
                when { on -> MaterialTheme.colorScheme.primary; i < current -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f); else -> MaterialTheme.colorScheme.outlineVariant },
                label = "dotC",
            )
            Box(Modifier.padding(horizontal = 3.dp).height(8.dp).width(w).clip(CircleShape).background(c))
        }
    }
}

/** A swipeable card for each of today's classes, opening on the one on now (or the next). */
@Composable
private fun ClassSlider(nowMs: Long) {
    val t = App.user?.timetable
    val today = LocalDate.now()
    val minute = LocalTime.now().let { it.hour * 60 + it.minute }
    val classes = t?.let { sortedClasses(it, today.dayOfWeek.value) }.orEmpty()
    if (classes.isEmpty()) {
        AppCard(padding = PaddingValues(22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BreathingBlob(Blob.Cookie6, Blob.Pill, size = 64.dp, container = MaterialTheme.colorScheme.secondaryContainer) {
                    Icon(Lucide.Coffee, null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("No classes today", style = MaterialTheme.typography.titleLarge)
                    Detail("Enjoy the free day.")
                }
            }
        }
        return
    }
    // Open on the one on now, else the next, else the last.
    val start = classes.indexOfFirst { (minutesOf(it.endTime) ?: 0) > minute }.let { if (it < 0) classes.lastIndex else it }
    val pager = rememberPagerState(initialPage = start) { classes.size }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalPager(pager, Modifier.fillMaxWidth(), pageSpacing = 12.dp) { i ->
            val off = ((pager.currentPage - i) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
            Box(Modifier.graphicsLayer {
                val s = 1f - 0.06f * off
                scaleX = s; scaleY = s; alpha = 1f - 0.4f * off
            }) { ClassSlide(classes[i], i, minute, nowMs) }
        }
        if (classes.size > 1) Dots(classes.size, pager.currentPage)
    }
}

@Composable
private fun ClassSlide(c: Day, index: Int, minute: Int, @Suppress("UNUSED_PARAMETER") nowMs: Long) {
    val s = minutesOf(c.startTime) ?: 0
    val e = minutesOf(c.endTime) ?: s
    val live = minute in s until e
    val past = minute >= e
    val lab = isLabClass(c)
    val scheme = MaterialTheme.colorScheme
    // Vivid primary for the class on now, the primary container for the rest (never the dull secondary tone).
    val container = if (live) scheme.primary else scheme.primaryContainer
    val on = if (live) scheme.onPrimary else scheme.onPrimaryContainer
    val time = formatTo12Hour(c.startTime).split(' ')
    Box(Modifier.fillMaxWidth().heightIn(min = 232.dp).clip(CardShape).background(container)) {
        // A big soft shape behind the text; it breathes on the class that is on now.
        val deco = Modifier.align(Alignment.TopEnd).offset(x = 78.dp, y = (-62).dp)
        if (live) BreathingBlob(Blob.Cookie12, Blob.Sunny, deco, size = 190.dp, container = on.copy(alpha = 0.09f), millis = 6500)
        else ShapeTile(BlobCycle[(index * 3 + 1) % BlobCycle.size], deco, size = 170.dp, container = on.copy(alpha = 0.07f)) {}
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(
                    when { live -> "ON NOW"; past -> "DONE"; else -> "UP NEXT" },
                    color = on,
                    container = if (live) scheme.onPrimary.copy(alpha = 0.2f) else Color.Transparent,
                )
                Spacer(Modifier.weight(1f))
                Pill(if (lab) "LAB" else "THEORY", color = on)
            }
            Spacer(Modifier.height(10.dp))
            // The start time is the headline.
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    time.firstOrNull().orEmpty(), color = on.copy(alpha = if (past) 0.7f else 1f),
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 50.sp, lineHeight = 54.sp),
                )
                Text(" ${time.getOrNull(1).orEmpty()}", style = MaterialTheme.typography.titleMedium, color = on.copy(alpha = 0.7f), modifier = Modifier.padding(bottom = 9.dp))
                Spacer(Modifier.weight(1f))
                Text("to ${formatTo12Hour(c.endTime)}", style = MaterialTheme.typography.labelLarge, color = on.copy(alpha = 0.7f), modifier = Modifier.padding(bottom = 9.dp))
            }
            Spacer(Modifier.height(2.dp))
            Text(
                c.courseName.ifBlank { "N/A" }, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp, lineHeight = 26.sp),
                color = on, maxLines = 2,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                if (c.venue.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Place, null, Modifier.size(16.dp), tint = on.copy(alpha = 0.75f))
                    Spacer(Modifier.width(5.dp))
                    Text(c.venue, style = MaterialTheme.typography.bodyMedium, color = on.copy(alpha = 0.8f), maxLines = 1)
                }
                if (c.courseCode.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Tag, null, Modifier.size(16.dp), tint = on.copy(alpha = 0.75f))
                    Spacer(Modifier.width(5.dp))
                    Text(c.courseCode, style = MaterialTheme.typography.bodyMedium, color = on.copy(alpha = 0.8f), maxLines = 1)
                }
            }
            Spacer(Modifier.height(14.dp))
            when {
                live -> {
                    // A straight line with a dot riding at "now": how far into the class it is.
                    val done = ((minute - s).toFloat() / (e - s).coerceAtLeast(1)).coerceIn(0f, 1f)
                    Box(Modifier.fillMaxWidth().height(14.dp), contentAlignment = Alignment.CenterStart) {
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(on.copy(alpha = 0.28f)))
                        Box(Modifier.fillMaxWidth(done.coerceAtLeast(0.05f)).height(14.dp), contentAlignment = Alignment.CenterEnd) {
                            Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(on))
                            Box(Modifier.size(14.dp).clip(CircleShape).background(on))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(on))
                        Spacer(Modifier.width(8.dp))
                        Text("Live now  ·  ${e - minute} min left", style = MaterialTheme.typography.labelLarge, color = on)
                    }
                }
                past -> Text("Finished at ${formatTo12Hour(c.endTime)}", style = MaterialTheme.typography.labelLarge, color = on.copy(alpha = 0.7f))
                else -> Text("Starts in ${formatFreeDuration((s - minute).coerceAtLeast(1))}", style = MaterialTheme.typography.labelLarge, color = on)
            }
        }
    }
}

// ---------------------------------------------------------------- countdowns

/**
 * One countdown as a Pixel card: a tonal colour that changes from card to card, a big number, the title and
 * the moment, and a small blob tile in the corner. "Today" and "Tomorrow" get a pill; a passed one says "Done".
 */
@Composable
internal fun MilestoneCard(m: Milestone, now: Long, index: Int = 0) {
    if (App.prefs.uiStyle == "dot") { DotMilestoneCard(m, now); return }
    val scheme = MaterialTheme.colorScheme
    val tones = listOf(
        scheme.primaryContainer to scheme.onPrimaryContainer,
        scheme.tertiaryContainer to scheme.onTertiaryContainer,
        scheme.secondaryContainer to scheme.onSecondaryContainer,
    )
    val (bg, fg) = tones[index % tones.size]
    val blobs = listOf(com.minimallabs.vsync.ui.Blob.Flower, com.minimallabs.vsync.ui.Blob.Cookie, com.minimallabs.vsync.ui.Blob.Sunny)
    val left = m.targetMs - now
    val days = m.daysLeft()
    val done = left <= 0
    val (count, unit) = when {
        done -> "Done" to ""
        days >= 1 -> "$days" to if (days == 1) "day to go" else "days to go"
        left >= 3_600_000L * 2 -> "${left / 3_600_000L}" to "hours to go"
        left >= 3_600_000L -> "1" to "hour to go"
        else -> "${(left / 60_000L).coerceAtLeast(1)}" to "min to go"
    }
    val chip = when {
        done -> null
        days == 0 -> "TODAY"
        days == 1 -> "TOMORROW"
        else -> null
    }
    Box(Modifier.fillMaxSize().clip(CardShape).background(bg)) {
        // A big soft blob bleeding off the corner, like the class slider.
        com.minimallabs.vsync.ui.ShapeTile(
            blobs[index % blobs.size], Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 14.dp), size = 56.dp,
            container = fg.copy(alpha = 0.14f),
        ) { Icon(if (done) Icons.Rounded.Check else Icons.Rounded.Timer, null, Modifier.size(26.dp), tint = fg) }
        Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (chip != null) Pill(chip, color = fg, container = fg.copy(alpha = 0.14f))
            }
            Spacer(Modifier.weight(1f))
            Text(m.title, style = MaterialTheme.typography.titleLarge, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 70.dp))
            Text(
                m.dateTime.format(DateTimeFormatter.ofPattern("EEE, d MMM · h:mm a", Locale.ENGLISH)) + (m.info?.let { "  ·  $it" } ?: ""),
                style = MaterialTheme.typography.bodyMedium, color = fg.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                val n = count.toIntOrNull()
                if (n != null) CountText(n, MaterialTheme.typography.displayMedium.copy(fontSize = 54.sp), color = fg)
                else Text(count, style = MaterialTheme.typography.displayMedium.copy(fontSize = 54.sp), color = fg)
                if (unit.isNotEmpty()) {
                    Spacer(Modifier.width(10.dp))
                    Text(unit, style = MaterialTheme.typography.titleMedium, color = fg.copy(alpha = 0.78f), modifier = Modifier.padding(bottom = 10.dp))
                }
            }
        }
    }
}

@Composable
internal fun ManageMilestonesPage() {
    if (App.prefs.uiStyle == "dot") { DotManageMilestonesPage(); return }
    val nav = LocalNav.current
    var confirm by remember { mutableStateOf<Milestone?>(null) }
    Page("Countdowns") {
        PrimaryButton("Add countdown", Modifier.fillMaxWidth()) { nav.push { AddMilestonePage() } }
        if (Milestones.list.isEmpty()) Detail("Nothing counting down yet.", Modifier.padding(4.dp))
        else Group {
            for (m in Milestones.list) row {
                ListRow(m.title, m.dateTime.format(DateTimeFormatter.ofPattern("EEE, d MMM · h:mm a", Locale.ENGLISH)) +
                    if (m.reminderEnabled) "  ·  reminder" else "", Icons.Rounded.Delete, chevron = false, onClick = { confirm = m })
            }
        }
    }
    confirm?.let { m -> ConfirmDialog("Remove \"${m.title}\"?", { confirm = null }, "Remove") { Milestones.remove(m.id) } }
}

@Composable
internal fun AddMilestonePage() {
    if (App.prefs.uiStyle == "dot") { DotAddMilestonePage(); return }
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
        OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(info, { info = it }, label = { Text("Details (optional)") }, modifier = Modifier.fillMaxWidth())
        MomentField("When", at, allowedDate = { !it.isBefore(LocalDate.now()) }) { at = it }
        // The only notification prompt in the app is here, at the point of use.
        Group {
            row {
                ListRow("Remind me before", checked = remind, onCheckedChange = { on ->
                    remind = on
                    if (on && android.os.Build.VERSION.SDK_INT >= 33 && !Notifications.allowed(App.context)) {
                        permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                })
            }
            if (remind) row {
                Box(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                    ChipRow(leads.map { it.first.toString() }, before.toString(), label = { k -> leads.first { it.first.toString() == k }.second }) { before = it.toInt() }
                }
            }
        }
        error?.let { ErrorLine(it) }
        PrimaryButton("Save", Modifier.fillMaxWidth()) {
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

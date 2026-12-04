package com.minimallabs.vsync.feature.mess

import com.minimallabs.vsync.ui.Lucide
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.ui.graphics.vector.ImageVector
import com.minimallabs.vsync.ui.BlobCycle
import com.minimallabs.vsync.ui.BreathingBlob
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.data.AppJson
import com.minimallabs.vsync.feature.outing.ConfirmDialog
import com.minimallabs.vsync.ui.AppCard
import com.minimallabs.vsync.ui.Blob
import com.minimallabs.vsync.ui.ShapeTile
import com.minimallabs.vsync.ui.segmentShape
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.Group
import com.minimallabs.vsync.ui.ListRow
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.LocalStatus
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.Pill
import com.minimallabs.vsync.ui.swipeBetween
import com.minimallabs.vsync.ui.Notice
import com.minimallabs.vsync.ui.NoticeKind
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.SecondaryButton
import com.minimallabs.vsync.ui.SectionTitle
import com.minimallabs.vsync.ui.Segmented
import com.minimallabs.vsync.ui.TextAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Serializable
data class MessSource(val name: String, val importedAt: Long, val readable: Boolean)

/** The saved menu, its original file, and the chosen sheet. */
object Mess {
    var menu by mutableStateOf<MessMenu?>(null); private set
    var source by mutableStateOf<MessSource?>(null); private set
    var sheet by mutableStateOf<String?>(null); private set
    /** Which mess the student is in: "regular" (Veg / Non-veg) or "special". Null until they have said. */
    var kind by mutableStateOf<String?>(null); private set

    private const val FILE = "mess_menu_source.xlsx"

    fun load() {
        val sp = App.store.sp
        menu = sp.getString("mess_menu_v2", null)?.let { runCatching { AppJson.decodeFromString<MessMenu>(it) }.getOrNull() }
        source = sp.getString("mess_source_v2", null)?.let { runCatching { AppJson.decodeFromString<MessSource>(it) }.getOrNull() }
            ?.takeIf { App.store.file(FILE).exists() }
        sheet = sp.getString("mess_sheet_v1", null)
        kind = sp.getString("mess_kind_v1", null)?.takeIf { it in KINDS }
    }

    fun chooseSheet(name: String) { sheet = name; App.store.sp.edit().putString("mess_sheet_v1", name).apply() }

    /** "regular" = the Veg / Non-veg menu, "special" = the special mess menu. */
    val KINDS = listOf("regular", "special")

    fun chooseKind(k: String) { kind = k; App.store.sp.edit().putString("mess_kind_v1", k).apply() }

    private fun special(m: MessMenu) = m.sheetNames.firstOrNull { "special" in it.lowercase() }

    /** What can be picked for this file. Special only appears when the workbook has a special menu. */
    fun options(m: MessMenu): List<String> = if (special(m) != null) KINDS else listOf("regular")

    /** The sheet that holds the chosen mess's menu. */
    fun sheetFor(m: MessMenu, k: String?): String =
        (if (k == "special") special(m) else m.sheetNames.firstOrNull { "special" !in it.lowercase() }) ?: m.sheetNames.first()

    /** Asked once after an upload, and only when there is something to choose between. */
    val needsChoice: Boolean get() = menu?.let { kind == null && options(it).size > 1 } == true

    val activeSheet: String? get() = menu?.let { m -> sheetFor(m, kind) }

    /** Reads the file; keeps it either way (a sheet that does not read is shown as a table). */
    suspend fun import(bytes: ByteArray, name: String): String? = withContext(Dispatchers.IO) {
        val parsed = runCatching { MessReader.parseXlsx(bytes) }
        val readable = parsed.getOrNull()?.isReadable == true
        if (parsed.isFailure && runCatching { MessReader.rawGrid(bytes) }.getOrDefault(emptyList()).isEmpty()) {
            return@withContext "That file is not a mess menu (.xlsx) VSync can read."
        }
        App.store.file(FILE).writeBytes(bytes)
        val src = MessSource(name, System.currentTimeMillis(), readable)
        withContext(Dispatchers.Main) {
            menu = if (readable) parsed.getOrNull() else null
            source = src
            sheet = null
            kind = null
        }
        App.store.sp.edit()
            .putString("mess_source_v2", AppJson.encodeToString(src))
            .putString("mess_menu_v2", if (readable) AppJson.encodeToString(parsed.getOrNull()!!) else null)
            .remove("mess_sheet_v1").remove("mess_kind_v1").apply()
        if (readable) null else "VSync could not lay this one out as a menu, so the original sheet is shown instead."
    }

    fun rawGrid(): List<List<String>> = runCatching { MessReader.rawGrid(App.store.file(FILE).readBytes()) }.getOrDefault(emptyList())

    /** The saved .xlsx, for reading what an older import did not keep (the serving hours). */
    fun fileBytes(): ByteArray? = runCatching { App.store.file(FILE).readBytes() }.getOrNull()

    fun clear() {
        menu = null; source = null; sheet = null; kind = null
        App.store.file(FILE).delete()
        App.store.sp.edit().remove("mess_menu_v2").remove("mess_source_v2").remove("mess_sheet_v1").remove("mess_kind_v1").apply()
    }
}

val MEALS = listOf("Breakfast", "Lunch", "Snacks", "Dinner")

fun messLabel(kind: String?): String = when (kind) {
    "special" -> "Special mess"
    else -> "Veg / Non-veg mess"
}

private fun messIcon(kind: String): ImageVector = if (kind == "special") Icons.Rounded.AutoAwesome else Icons.Rounded.Restaurant

/** Shown right after an upload that holds a special menu: pick your mess, then the menu appears. Two equal tiles. */
@Composable
private fun MessChoice(menu: MessMenu) {
    val on = MaterialTheme.colorScheme.onSecondaryContainer
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(16.dp)) {
        Text("Which mess are you in?", style = MaterialTheme.typography.titleMedium, color = on)
        Text("Pick yours and the menu shows up here.", style = MaterialTheme.typography.bodyMedium, color = on.copy(alpha = 0.78f))
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (k in Mess.options(menu)) Column(
                Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.75f))
                    .clickable { Mess.chooseKind(k) }.padding(horizontal = 12.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(messIcon(k), null, Modifier.size(26.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Text(messLabel(k), style = MaterialTheme.typography.titleMedium, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

/** The meal that is next or on now. */
fun currentMeal(now: LocalTime = LocalTime.now()): Int {
    val m = now.hour * 60 + now.minute
    return when { m < 10 * 60 + 30 -> 0; m < 15 * 60 -> 1; m < 18 * 60 + 30 -> 2; else -> 3 }
}

@Composable
private fun rememberXlsxPicker(onResult: (String?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = runCatching {
                val (name, bytes) = withContext(Dispatchers.IO) {
                    var n = "mess-menu.xlsx"
                    context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                        val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (i >= 0 && c.moveToFirst()) n = c.getString(i) ?: n
                    }
                    n to (context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0))
                }
                if (!name.lowercase().endsWith(".xlsx")) "Pick the .xlsx file (Excel) of the mess menu."
                else Mess.import(bytes, name)
            }.getOrElse { "Could not save that file" }
            onResult(result)
        }
    }
    return {
        // Only Excel (.xlsx) files are offered in the picker.
        launcher.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
    }
}

/** The Home section: today's menu, by meal, with day navigation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessSection() {
    val nav = LocalNav.current
    var note by remember { mutableStateOf<String?>(null) }
    var manage by remember { mutableStateOf(false) }
    val pick = rememberXlsxPicker { note = it; if (it != null) App.toast(it) }
    val menu = Mess.menu
    val source = Mess.source
    val today = LocalDate.now()

    val sheet = Mess.activeSheet
    SectionTitle(
        "Mess Menu",
        action = {
            // Nothing to read here once a menu is showing: a small "more" button opens the manage sheet.
            if (menu != null) com.minimallabs.vsync.ui.BarButton(Icons.Rounded.MoreHoriz, "Manage mess menu") { manage = true }
            else TextAction(if (source != null) "Manage" else "Upload", color = MaterialTheme.colorScheme.primary) { if (source == null) pick() else manage = true }
        },
    )
    when {
        menu == null && source != null -> AppCard(onClick = { nav.push { MessSheetPage() } }) {
            Text("Your menu file", style = MaterialTheme.typography.titleMedium)
            Detail("VSync could not lay ${source.name} out as a menu. Tap to see the original sheet.")
        }
        menu == null -> AppCard(onClick = pick, container = MaterialTheme.colorScheme.secondaryContainer) {
            val on = MaterialTheme.colorScheme.onSecondaryContainer
            Row(verticalAlignment = Alignment.CenterVertically) {
                BreathingBlob(Blob.Flower, Blob.Cookie, size = 64.dp, container = on.copy(alpha = 0.14f), millis = 5200) {
                    Icon(Lucide.Upload, null, Modifier.size(28.dp), tint = on)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("Upload your mess menu", style = MaterialTheme.typography.titleMedium, color = on)
                    Spacer(Modifier.height(2.dp))
                    Text("The month's .xlsx from your college email.", style = MaterialTheme.typography.bodyMedium, color = on.copy(alpha = 0.78f))
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Choose .xlsx file", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.clip(CircleShape).background(on).padding(horizontal = 16.dp, vertical = 9.dp),
            )
        }
        Mess.needsChoice -> MessChoice(menu)
        menu.hasEnded(today) -> Notice(
            "${menu.monthName}'s menu is over", "Upload this month's .xlsx from your email when it arrives.",
            NoticeKind.Heads, action = "Upload new menu", onAction = pick,
        )
        else -> MessDay(menu, sheet, pick)
    }
    note?.let { Detail(it, Modifier.padding(horizontal = 4.dp)) }

    if (manage) ModalBottomSheet(onDismissRequest = { manage = false }) {
        var confirm by remember { mutableStateOf(false) }
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Mess menu", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 4.dp))
            Detail(source?.let { "From ${it.name}" } ?: "No menu uploaded yet", Modifier.padding(start = 4.dp))
            if (menu != null) Group("Your mess") {
                for (k in Mess.options(menu)) row { ListRow(messLabel(k), null, messIcon(k), checked = null, value = if (k == Mess.kind) "✓" else null, chevron = false, onClick = { Mess.chooseKind(k); manage = false }) }
            }
            Group {
                row { ListRow("Insert Excel file", "Upload your mess menu (.xlsx)", Icons.Rounded.UploadFile, onClick = { manage = false; pick() }) }
                if (source != null) row { ListRow("View original sheet", null, Icons.Rounded.TableChart, onClick = { manage = false; nav.push { MessSheetPage() } }) }
                if (source != null || menu != null) row {
                    ListRow("Delete menu", "Remove the uploaded menu from this device", Icons.Rounded.Delete, titleColor = LocalStatus.current.danger, chevron = false, onClick = { confirm = true })
                }
            }
        }
        if (confirm) ConfirmDialog("Delete the mess menu?", { confirm = false }, "Delete") { Mess.clear(); manage = false }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessDay(menu: MessMenu, sheet: String?, onUpload: () -> Unit) {
    val today = LocalDate.now()
    val inMonth = today.year == menu.year && today.monthValue == menu.month
    val month = YearMonth.of(menu.year, menu.month)
    var day by remember(menu) { mutableIntStateOf(if (inMonth) today.dayOfMonth else (menu.daysFor(sheet).keys.minOrNull() ?: 1)) }
    var meal by remember { mutableIntStateOf(if (inMonth) currentMeal() else 0) }
    val lastDay = month.lengthOfMonth()
    val date = month.atDay(day.coerceIn(1, lastDay))
    val isToday = inMonth && day == today.dayOfMonth
    val scheme = MaterialTheme.colorScheme
    // Serving hours: the sheet's own when it lists them (older imports are re-read from the saved file), else the usual VIT-AP hours.
    var timings by remember(menu) { mutableStateOf(menu.timings) }
    LaunchedEffect(menu) {
        if (timings.isEmpty()) {
            timings = withContext(Dispatchers.IO) { Mess.fileBytes()?.let { runCatching { MessReader.timingsFrom(it) }.getOrNull() } ?: emptyMap() }
        }
    }
    var showTimings by remember { mutableStateOf(false) }
    Column {
        // "‹   16 Nov / Monday   ›" with a Today chip when you have wandered off.
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            DayButton(Lucide.ChevronLeft, "Previous day", day > 1) { day-- }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(date.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)), style = MaterialTheme.typography.titleLarge)
                Text(date.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)), style = MaterialTheme.typography.bodyMedium, color = LocalTones.current.secondaryLabel)
            }
            DayButton(Lucide.ChevronRight, "Next day", day < lastDay) { day++ }
        }
        AnimatedVisibility(inMonth && !isToday, enter = fadeIn(tween(160)) + expandVertically(), exit = fadeOut(tween(120)) + shrinkVertically()) {
            Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Back to today", style = MaterialTheme.typography.labelLarge, color = scheme.onSecondaryContainer,
                    modifier = Modifier.clip(CircleShape).background(scheme.secondaryContainer)
                        .clickable { day = today.dayOfMonth; meal = currentMeal() }.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        // Four tonal meal chips; the meal on now carries a small dot.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MEALS.forEachIndexed { i, name ->
                MealChip(name, MEAL_ICONS[i], selected = i == meal, now = isToday && i == currentMeal(), modifier = Modifier.weight(1f)) { meal = i }
            }
        }
        Spacer(Modifier.height(12.dp))
        // When the chosen meal is served, with a chip for all four.
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Clock, null, Modifier.size(16.dp), tint = LocalTones.current.secondaryLabel)
            Spacer(Modifier.width(8.dp))
            AnimatedContent(meal, Modifier.weight(1f), transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(100)) }, label = "timing") { m ->
                Text(
                    timings[m] ?: (DEFAULT_TIMINGS[m] + "  ·  usual hours"),
                    style = MaterialTheme.typography.bodyMedium, color = LocalTones.current.secondaryLabel, maxLines = 1,
                )
            }
            Text(
                "All timings", style = MaterialTheme.typography.labelLarge, color = scheme.onSecondaryContainer, maxLines = 1,
                modifier = Modifier.clip(CircleShape).background(scheme.secondaryContainer).clickable { showTimings = true }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        // Swipe the dishes sideways to move through the day: Breakfast, Lunch, Snacks, Dinner, then on to the next day.
        val ticks = com.minimallabs.vsync.ui.rememberTicks()
        val step = { dir: Int ->
            var m = meal + dir
            var d = day
            if (m > 3) { if (d < lastDay) { d++; m = 0 } else m = 3 }
            else if (m < 0) { if (d > 1) { d--; m = 3 } else m = 0 }
            if (d != day || m != meal) { ticks.select(); day = d; meal = m }
        }
        // One key (day and meal) drives the fade, so the old dishes fade out with the old day's text.
        Box(Modifier.fillMaxWidth().swipeBetween(onPrev = { step(-1) }, onNext = { step(1) })) {
        AnimatedContent(
            day * 10 + meal,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
            label = "meal",
        ) { key ->
            val d = key / 10
            val m = key % 10
            val dayMenu = menu.menuFor(d, sheet)
            val items = dayMenu?.forMeal(m)
            if (items.isNullOrEmpty()) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(scheme.surfaceContainer).padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BreathingBlob(Blob.Cookie6, Blob.Pill, size = 56.dp, container = scheme.secondaryContainer) {
                        Icon(MEAL_ICONS[m], null, Modifier.size(24.dp), tint = scheme.onSecondaryContainer)
                    }
                    Spacer(Modifier.width(16.dp))
                    Text(
                        if (dayMenu == null) "No menu for this day" else "No ${MEALS[m].lowercase()} listed",
                        style = MaterialTheme.typography.bodyLarge, color = LocalTones.current.secondaryLabel,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items.forEachIndexed { i, item ->
                        val special = isSpecial(item)
                        Row(
                            Modifier.fillMaxWidth().clip(segmentShape(i, items.size))
                                .background(if (special) scheme.tertiaryContainer.copy(alpha = 0.6f) else scheme.surfaceContainer)
                                .padding(horizontal = 20.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                item, modifier = Modifier.weight(1f),
                                color = if (special) scheme.onTertiaryContainer else scheme.onSurface,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = androidx.compose.ui.unit.TextUnit(17f, androidx.compose.ui.unit.TextUnitType.Sp)),
                            )
                            if (special) {
                                // A small red dot marks non-veg; the pill marks a treat.
                                if (isNonVeg(item)) Box(Modifier.padding(start = 8.dp).size(8.dp).clip(CircleShape).background(LocalStatus.current.danger))
                                Pill("SPECIAL", color = scheme.onTertiaryContainer, modifier = Modifier.padding(start = 10.dp))
                            }
                        }
                    }
                }
            }
        }
        }
        val left = today.lengthOfMonth() - today.dayOfMonth
        if (inMonth && left <= 2) {
            Spacer(Modifier.height(14.dp))
            Notice(
                if (left == 0) "Last day of this menu" else "This menu ends in $left ${if (left == 1) "day" else "days"}",
                "Upload next month's menu from your email when it arrives.",
                NoticeKind.Heads, action = "Upload next month's menu", onAction = onUpload,
            )
        }
        if (showTimings) TimingsSheet(timings, if (isToday) currentMeal() else -1) { showTimings = false }
    }
}

/** The usual VIT-AP serving hours, shown only when the menu file does not list its own. */
private val DEFAULT_TIMINGS = listOf("7:15 – 9:00 AM", "12:30 – 2:00 PM", "4:30 – 6:15 PM", "7:15 – 9:00 PM")

private val SPECIAL_WORDS = Regex(
    """\b(paneer|chicken|mutton|fish|prawns?|eggs?|omelette|omelet|keema|biryani|biriyani|pulao|pulav|tikka|manchurian|noodles|fried rice|""" +
        """gulab jamun|jamun|ice cream|kulfi|kheer|payasam|rasmalai|rasgulla|jalebi|halwa|laddu|ladoo|cake|brownie|falooda|pastry|chocolate|dessert|special)\b|sweet(?! corn| potato)""",
    RegexOption.IGNORE_CASE,
)
private val NON_VEG_WORDS = Regex("""\b(chicken|mutton|fish|prawns?|eggs?|omelette|omelet|keema|seafood)\b""", RegexOption.IGNORE_CASE)

/** A dish worth a mention: paneer, chicken, biryani, sweets and the like. */
private fun isSpecial(dish: String) = SPECIAL_WORDS.containsMatchIn(dish)

private fun isNonVeg(dish: String) = NON_VEG_WORDS.containsMatchIn(dish)

/** All four meals' serving hours; the one on now is highlighted. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimingsSheet(timings: Map<Int, String>, now: Int, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Mess timings", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 4.dp))
            Detail(
                if (timings.isEmpty()) "Your menu file does not list serving hours, so these are the usual VIT-AP hours."
                else "Read from your menu file. A meal it does not list shows the usual hours.",
                Modifier.padding(start = 4.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MEALS.forEachIndexed { i, name ->
                    val on = i == now
                    Row(
                        Modifier.fillMaxWidth().clip(segmentShape(i, MEALS.size))
                            .background(if (on) scheme.secondaryContainer else scheme.surfaceContainer).padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(name, style = MaterialTheme.typography.bodyLarge, color = if (on) scheme.onSecondaryContainer else scheme.onSurface, modifier = Modifier.weight(1f))
                        if (on) Pill("NOW", color = scheme.onSecondaryContainer, modifier = Modifier.padding(end = 10.dp))
                        Text(timings[i] ?: DEFAULT_TIMINGS[i], style = MaterialTheme.typography.titleMedium, color = if (on) scheme.onSecondaryContainer else scheme.onSurface, maxLines = 1)
                    }
                }
            }
        }
    }
}

private val MEAL_ICONS: List<ImageVector> = listOf(
    Icons.Rounded.Coffee, Icons.Rounded.LunchDining, Icons.Rounded.BakeryDining, Icons.Rounded.DinnerDining,
)

/** A round tonal chevron button for the day navigator; it dims at the ends of the month. */
@Composable
private fun DayButton(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.size(46.dp).clip(CircleShape).background(scheme.surfaceContainerHigh.copy(alpha = if (enabled) 1f else 0.5f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, Modifier.size(24.dp), tint = if (enabled) scheme.onSurface else LocalTones.current.tertiaryLabel) }
}

/** One meal: an icon and its name on a tonal chip; filled when chosen, with a dot when it is on now. */
@Composable
private fun MealChip(name: String, icon: ImageVector, selected: Boolean, now: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh, label = "mealBg")
    val fg by animateColorAsState(if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant, label = "mealFg")
    // Icon over name, four equal columns: they always fit, whatever the text size.
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(bg).clickable(onClick = onClick).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Icon(icon, null, Modifier.size(24.dp), tint = fg)
            if (now) Box(Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-2).dp).size(8.dp).clip(CircleShape).background(scheme.primary))
        }
        Spacer(Modifier.height(5.dp))
        Text(name, style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1, softWrap = false)
    }
}

/** A workbook that does not read as a menu, shown as its first sheet. */
@Composable
fun MessSheetPage() {
    val grid = remember { Mess.rawGrid() }
    Page("Mess sheet", padding = 0.dp) {
        if (grid.isEmpty()) { Detail("The file is empty or could not be opened.", Modifier.padding(16.dp)); return@Page }
        Column(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            for ((r, row) in grid.withIndex()) Row {
                for (cell in row) Text(
                    cell, style = if (r == 0) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
                    modifier = Modifier.widthIn(min = 90.dp, max = 180.dp).border(0.5.dp, LocalTones.current.separator, RoundedCornerShape(0.dp)).padding(8.dp),
                )
            }
        }
    }
}

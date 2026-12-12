package com.minimallabs.vsync.feature.account

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.BuildConfig
import com.minimallabs.vsync.R
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.AppIcons
import com.minimallabs.vsync.core.PRIVACY_POLICY_URL
import com.minimallabs.vsync.ui.AcademicSwitches
import com.minimallabs.vsync.ui.FeatureGroup
import com.minimallabs.vsync.ui.HomeSwitches
import com.minimallabs.vsync.ui.Logo
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.Segmented
import com.minimallabs.vsync.ui.ThemeModeControl
import com.minimallabs.vsync.ui.dot.DotBar
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotChip
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotGroup
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotRow
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.Geist
import com.minimallabs.vsync.ui.dot.JetBrainsMono
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.onLit
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.RobotoMono
import com.minimallabs.vsync.ui.rememberTicks
import kotlin.math.roundToInt

// ------------------------------------------------------------------ shared bits of the account pages

/** A mono section label, then its content. */
@Composable
internal fun DotAccSection(label: String, note: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalDot.current
    Column {
        MonoLabel(label, Modifier.padding(start = 14.dp, bottom = 10.dp, top = 6.dp))
        content()
        if (note != null) Text(note, style = DotType.bodySmall, color = c.textTertiary, modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp))
    }
}

/** A quiet caption under a group or card. */
@Composable
internal fun DotAccNote(text: String, modifier: Modifier = Modifier) {
    Text(text, style = DotType.bodySmall, color = LocalDot.current.textTertiary, modifier = modifier.padding(horizontal = 14.dp))
}

/** An outlined message card with a red dot: something needs attention. */
@Composable
internal fun DotAccError(message: String, modifier: Modifier = Modifier) {
    val c = LocalDot.current
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).border(1.dp, c.accent.copy(alpha = 0.55f), shape).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(Modifier.padding(top = 7.dp).size(7.dp).clip(CircleShape).background(c.accent))
        Spacer(Modifier.width(12.dp))
        Text(message, style = DotType.bodySmall, color = c.text, modifier = Modifier.weight(1f))
    }
}

/**
 * A dotted stepper: [count] dots in a line, the chosen one is large and every dot up to it is lit.
 * Tap a dot or slide along the line.
 */
@Composable
internal fun DotAccSteps(count: Int, index: Int, onIndex: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = LocalDot.current
    val ticks = rememberTicks()
    val current by rememberUpdatedState(index)
    val change by rememberUpdatedState(onIndex)
    fun pick(x: Float, width: Float, pad: Float) {
        if (count <= 1) return
        val i = (((x - pad) / (width - 2 * pad)) * (count - 1) + 0.5f).toInt().coerceIn(0, count - 1)
        if (i != current) { ticks.select(); change(i) }
    }
    Canvas(
        modifier.fillMaxWidth().height(40.dp)
            .pointerInput(count) { detectTapGestures { o -> pick(o.x, size.width.toFloat(), 12.dp.toPx()) } }
            .pointerInput(count) { detectHorizontalDragGestures { ch, _ -> pick(ch.position.x, size.width.toFloat(), 12.dp.toPx()) } },
    ) {
        val pad = 12.dp.toPx()
        val span = size.width - 2 * pad
        val cy = size.height / 2f
        for (i in 0 until count) {
            val x = if (count <= 1) size.width / 2f else pad + span * i / (count - 1)
            when {
                i == index -> drawCircle(c.text, 8.dp.toPx(), Offset(x, cy))
                i < index -> drawCircle(c.text, 3.dp.toPx(), Offset(x, cy))
                else -> drawCircle(c.outlineStrong, 2.5.dp.toPx(), Offset(x, cy))
            }
        }
    }
}

// ------------------------------------------------------------------ Appearance

/** Appearance in the Dot style: a live text-size card, then Style, Mode, Font and the app icon as outlined option tiles. */
@Composable
internal fun DotAppearancePage() {
    val p = App.prefs
    val c = LocalDot.current
    val context = LocalContext.current
    var icon by remember { mutableStateOf(runCatching { AppIcons.current(context) }.getOrDefault("default")) }

    Page("Appearance", subtitle = "Style · mode · type · icon") {
        // Hero: the text size, as a big dot-matrix percentage over a live preview.
        val pct = (p.fontScale * 100).roundToInt()
        val stepIndex = Math.round((p.fontScale - 0.9) / 0.05).toInt().coerceIn(0, 12)
        DotCard {
            MonoLabel("Text size")
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$pct", style = DotType.statLarge, color = c.text, maxLines = 1)
                Spacer(Modifier.width(6.dp))
                Text("%", style = DotType.cardTitle, color = c.textSecondary, modifier = Modifier.padding(bottom = 10.dp))
            }
            Spacer(Modifier.height(14.dp))
            DotDivider()
            Spacer(Modifier.height(14.dp))
            Text("Data Structures and Algorithms", style = DotType.cardTitle, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text("Mon, 09:00 · Attendance 82%", style = DotType.bodySmall, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel("A", style = DotType.labelSmall, color = c.textTertiary)
                Spacer(Modifier.width(6.dp))
                DotAccSteps(13, stepIndex, { i -> App.updatePrefs { it.copy(fontScale = Math.round((0.9 + 0.05 * i) * 20) / 20.0) } }, Modifier.weight(1f))
                Spacer(Modifier.width(6.dp))
                MonoLabel("A", style = DotType.label, color = c.text)
            }
        }

        val dot = p.uiStyle == "dot"
        DotAccSection(
            "Style",
            if (dot) "Dot is in beta and experimental, so expect rough edges. Monochrome and true black, with dot-matrix type. Pixel brings back Material colours and soft shapes."
            else "Pixel: Material colours and soft shapes. Dot is a monochrome, dot-matrix look, in beta and experimental.",
        ) {
            Segmented(listOf("Pixel", "Dot"), if (dot) 1 else 0) { i -> App.updatePrefs { it.copy(uiStyle = if (i == 1) "dot" else "pixel") } }
        }

        DotAccSection("Mode") { ThemeModeControl() }

        if (dot) {
            DotAccSection("Font", "The face for text in the Dot style. The two mono faces set everything in one width; Geist keeps a proportional body.") {
                val fonts = listOf("roboto", "jetbrains", "geist")
                val names = listOf("Roboto Mono", "JetBrains Mono", "Geist")
                val families = listOf<FontFamily>(RobotoMono, JetBrainsMono, Geist)
                val selected = fonts.indexOf(p.dotFont).coerceAtLeast(0)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    fonts.forEachIndexed { i, key ->
                        val on = i == selected
                        val ink = if (on) c.onLit else c.text
                        val quiet = if (on) c.onLit.copy(alpha = 0.65f) else c.textSecondary
                        DotCard(
                            Modifier.fillMaxWidth(), onClick = { App.updatePrefs { it.copy(dotFont = key) } }, inverted = on,
                            padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(names[i], style = DotType.cardTitle.copy(fontFamily = families[i]), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(2.dp))
                                    Text("Aa 0123 Attendance", style = DotType.bodySmall.copy(fontFamily = families[i]), color = quiet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.width(12.dp))
                                Box(
                                    Modifier.size(18.dp).clip(CircleShape).border(1.5.dp, if (on) c.onLit else c.outlineStrong, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) { if (on) Box(Modifier.size(8.dp).clip(CircleShape).background(c.onLit)) }
                            }
                        }
                    }
                }
            }
        }

        DotAccSection("App icon") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppIcons.all.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (v in pair) DotAccIconTile(v, v.key == icon, Modifier.weight(1f)) {
                            runCatching { AppIcons.set(context, v.key); icon = v.key; App.toast("App icon updated. It may take a few seconds to show up.") }
                                .onFailure { App.toast("Could not change the app icon") }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** One launcher icon: the real icon artwork, its name and a one-line note; a lit dot and a heavier outline mark the chosen one. */
@Composable
private fun DotAccIconTile(v: AppIcons.Variant, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalDot.current
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier.clip(shape).background(c.surface)
            .border(if (on) 2.dp else 1.dp, if (on) c.text else c.outline, shape)
            .clickable(onClick = onClick).padding(vertical = 18.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(84.dp).clip(RoundedCornerShape(26.dp))
                .background(Brush.linearGradient(listOf(v.from, v.to), Offset.Zero, Offset.Infinite)),
            contentAlignment = Alignment.Center,
        ) {
            val mark = v.mark
            if (mark == null) Image(
                painterResource(R.drawable.vsync_logo), v.label, Modifier.size(42.dp),
                colorFilter = ColorFilter.tint(Color.White),
            ) else Image(painterResource(mark), v.label, Modifier.size(84.dp))
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (on) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(c.text))
                Spacer(Modifier.width(8.dp))
            }
            Text(v.label, style = DotType.cardTitle, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(3.dp))
        MonoLabel(v.note, color = c.textTertiary, style = DotType.labelSmall)
    }
}

// ------------------------------------------------------------------ Customization

/** Customization in the Dot style: a count of the pages shown, then dot-switch lists. */
@Composable
internal fun DotCustomizationPage() {
    val p = App.prefs
    val c = LocalDot.current
    Page("Customization", subtitle = "Choose what each page shows") {
        val all = HomeSwitches + AcademicSwitches
        val shown = all.count { it.on(p) }
        DotCard {
            MonoLabel("Shown")
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$shown", style = DotType.statLarge, color = c.text, maxLines = 1)
                Spacer(Modifier.width(8.dp))
                Text("/ ${all.size}", style = DotType.cardTitle, color = c.textSecondary, modifier = Modifier.padding(bottom = 10.dp))
            }
            Spacer(Modifier.height(14.dp))
            DotBar(if (all.isEmpty()) 0f else shown.toFloat() / all.size, segments = 24)
        }
        FeatureGroup("For You", HomeSwitches)
        FeatureGroup("Pages shown", AcademicSwitches)
        Column {
            DotGroup("Outing") {
                row {
                    DotRow(
                        "Ignore weekend deadline", null, DotIcons.Outing, checked = p.bypassWeekendOutingRestriction,
                        onCheckedChange = { on -> App.updatePrefs { it.copy(bypassWeekendOutingRestriction = on) } },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            DotAccNote("Lets the app submit a weekend outing after the usual Friday/Saturday deadline. VTOP may still refuse it.")
        }
    }
}

// ------------------------------------------------------------------ About

/** About in the Dot style: the mark in a dotted ring, what the app is, how the OTP is read, the builders, the links. */
@Composable
internal fun DotAboutPage() {
    val c = LocalDot.current
    val context = LocalContext.current
    Page("About", subtitle = "Version ${BuildConfig.VERSION_NAME}") {
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            DotRing(1f, size = 136.dp, dots = 44, threshold = null) { Logo(52.dp, color = c.text) }
            Spacer(Modifier.height(14.dp))
            Text("V-Sync", style = DotType.cardTitle, color = c.text)
        }
        DotCard {
            Text("Native to Android", style = DotType.cardTitle, color = c.text)
            Spacer(Modifier.height(8.dp))
            Text(
                "V-Sync is built in Kotlin, native to Android. A Rust scraper collects your data from VTOP, " +
                    "and everything is processed and stored locally, on your device only.",
                style = DotType.bodySmall, color = c.textSecondary,
            )
        }
        DotCard {
            MonoLabel("Automatic OTP", style = DotType.labelSmall)
            Spacer(Modifier.height(6.dp))
            Text("How your code is fetched", style = DotType.cardTitle, color = c.text)
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                DotAboutStep(1, "An on-device Kotlin mail reader signs in to your own Gmail over secure IMAP, with an app password you create.")
                DotAboutStep(2, "It reads only the newest email from noreply.sdc@vitap.ac.in, read-only, and only while a login is waiting.")
                DotAboutStep(3, "It picks out the code and fills it in for you. No server of ours sits in between.")
            }
        }
        DotAccSection("Built by") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DotAccBuilder("Lynx", R.drawable.avatar_lynx) { openUrl(context, "https://github.com/Aditya-SSR") }
                DotAccBuilder("dgk", R.drawable.avatar_dgk) { openUrl(context, "https://github.com/dgk1503") }
            }
        }
        Column {
            DotGroup {
                row { DotRow("Source code", null, DotIcons.Github, value = "↗", chevron = false, onClick = { openUrl(context, REPO_URL) }) }
                row { DotRow("Website", null, DotIcons.Web, value = "↗", chevron = false, onClick = { openUrl(context, WEBSITE_URL) }) }
                row { DotRow("Privacy policy", null, DotIcons.Privacy, value = "↗", chevron = false, onClick = { openUrl(context, PRIVACY_POLICY_URL) }) }
            }
            Spacer(Modifier.height(10.dp))
            DotAccNote("V-Sync is not affiliated with VIT-AP University.")
        }
    }
}

/** One numbered line of an explanation: a small outlined mono number, then the sentence. */
@Composable
private fun DotAboutStep(n: Int, text: String) {
    val c = LocalDot.current
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.size(26.dp).clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape), contentAlignment = Alignment.Center) {
            MonoLabel("$n", color = c.text, style = DotType.labelSmall)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = DotType.bodySmall, color = c.textSecondary, modifier = Modifier.weight(1f).padding(top = 3.dp))
    }
}

/** One of the people behind the app: their GitHub photo, name and handle. */
@Composable
private fun DotAccBuilder(name: String, photo: Int, onClick: () -> Unit) {
    val c = LocalDot.current
    DotCard(Modifier.fillMaxWidth(), onClick = onClick, padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painterResource(photo), name,
                Modifier.size(60.dp).clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = DotType.cardTitle, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            MonoLabel("↗", color = c.textTertiary, style = DotType.body)
        }
    }
}

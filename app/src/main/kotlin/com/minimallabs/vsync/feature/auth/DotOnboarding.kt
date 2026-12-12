package com.minimallabs.vsync.feature.auth

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.ui.AcademicSwitches
import com.minimallabs.vsync.ui.FeatureSwitch
import com.minimallabs.vsync.ui.HomeSwitches
import com.minimallabs.vsync.ui.Logo
import com.minimallabs.vsync.ui.dot.DotBar
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotChip
import com.minimallabs.vsync.ui.dot.DotGroup
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotRow
import com.minimallabs.vsync.ui.dot.DotSegmented
import com.minimallabs.vsync.ui.dot.DotTileShape
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.onLit
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.rememberTicks
import com.minimallabs.vsync.ui.staggerIn
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private const val DOT_ONB_SLIDES = 5

/**
 * The first-run intro in the Dot style: five quiet slides with a dot-matrix wordmark, a ring of dots, outlined
 * tiles and mono hints. Same slides, switches and "Skip" / "Get started" behaviour as the Pixel [OnboardingScreen];
 * the palette picker is replaced by the Dot mode and font choices.
 */
@Composable
internal fun DotOnboardingScreen(onDone: (() -> Unit)? = null) {
    val d = LocalDot.current
    val pager = rememberPagerState(initialPage = OnboardingProgress.page) { DOT_ONB_SLIDES }
    val scope = rememberCoroutineScope()
    val ticks = rememberTicks()
    androidx.compose.runtime.LaunchedEffect(pager.currentPage) { OnboardingProgress.page = pager.currentPage }
    fun finish() { OnboardingProgress.page = 0; App.updatePrefs { it.copy(setupSeen = true, onboardingSeen = true) }; onDone?.invoke() }
    DotAuthRoot {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                MonoLabel("%02d / %02d".format(pager.currentPage + 1, DOT_ONB_SLIDES), Modifier.weight(1f), color = d.textSecondary, style = DotType.label)
                if (pager.currentPage < DOT_ONB_SLIDES - 1) DotAuthLink("Skip") { finish() }
            }
            HorizontalPager(pager, Modifier.weight(1f), beyondViewportPageCount = 1) { page ->
                val offset = ((pager.currentPage - page) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - offset * 0.8f; translationY = offset * 40f }) {
                    when (page) {
                        0 -> DotOnbWelcome()
                        1 -> DotOnbGlance()
                        2 -> DotOnbLook()
                        3 -> DotOnbYours()
                        else -> DotOnbPrivate()
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 22.dp), horizontalArrangement = Arrangement.Center) {
                DotAuthSteps(DOT_ONB_SLIDES, pager.currentPage)
            }
            val last = pager.currentPage == DOT_ONB_SLIDES - 1
            DotAuthButton(if (last) "Get started" else "Continue", Modifier.fillMaxWidth()) {
                ticks.select()
                if (last) finish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            }
            Spacer(Modifier.height(12.dp))
            MonoLabel(
                "Not affiliated with VIT-AP University.", Modifier.align(Alignment.CenterHorizontally),
                color = d.textTertiary, style = DotType.labelSmall, maxLines = 2,
            )
        }
    }
}

/** A page that centres its content when there is room and scrolls when there is not (small phones, big text). */
@Composable
private fun DotOnbPage(content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = maxHeight).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center, content = content,
        )
    }
}

@Composable
private fun DotOnbHeading(title: String, body: String) {
    val d = LocalDot.current
    Text(title, style = DotType.title, color = d.text)
    Spacer(Modifier.height(12.dp))
    Text(body, style = DotType.body, color = d.textSecondary)
}

// ------------------------------------------------------------------ slides

@Composable
private fun DotOnbWelcome() = DotOnbPage {
    val d = LocalDot.current
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        DotRing(1f, size = 212.dp, dots = 56, threshold = null) { Logo(76.dp, color = d.text) }
    }
    Spacer(Modifier.height(44.dp))
    DotAuthWordmark(Modifier.fillMaxWidth())
    Spacer(Modifier.height(18.dp))
    MonoLabel("Your VTOP, made calm.", color = d.textSecondary, style = DotType.label)
}

private class DotOnbTile(val label: String, val icon: ImageVector)

@Composable
private fun DotOnbGlance() = DotOnbPage {
    val tiles = listOf(
        DotOnbTile("Attendance", DotIcons.Attendance),
        DotOnbTile("Timetable", DotIcons.Timetable),
        DotOnbTile("Marks", DotIcons.Marks),
        DotOnbTile("Mess", DotAuthIcons.Utensils),
    )
    DotOnbHeading("AT A GLANCE", "Attendance, timetable, marks, exams and the mess menu. One quiet place.")
    Spacer(Modifier.height(28.dp))
    // A 2 x 2 of outlined tiles; the first is the one white hero.
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEachIndexed { col, t ->
                    val i = row * 2 + col
                    val hero = i == 0
                    val c = LocalDot.current
                    DotCard(
                        Modifier.weight(1f).height(124.dp).staggerIn(i, "dotglance"),
                        inverted = hero, shape = DotTileShape, padding = PaddingValues(18.dp),
                    ) {
                        Icon(t.icon, null, Modifier.size(28.dp), tint = if (hero) c.onLit else c.text)
                        Spacer(Modifier.weight(1f))
                        MonoLabel(t.label, color = if (hero) c.onLit else c.text, style = DotType.label)
                    }
                }
            }
        }
    }
}

@Composable
private fun DotOnbLook() = DotOnbPage {
    val d = LocalDot.current
    val p = App.prefs
    DotOnbHeading("YOUR LOOK", "Pick a style, light or dark, and the face for text. It changes as you tap.")
    Spacer(Modifier.height(28.dp))
    MonoLabel("Style", Modifier.padding(start = 6.dp, bottom = 10.dp), color = d.textSecondary, style = DotType.labelSmall)
    DotSegmented(listOf("Pixel", "Dot"), 1) { i -> if (i == 0) App.updatePrefs { it.withStyle("pixel") } }
    Spacer(Modifier.height(8.dp))
    MonoLabel(
        "Dot is in beta and experimental, so expect some rough edges.", Modifier.padding(horizontal = 6.dp),
        color = d.textTertiary, style = DotType.labelSmall, maxLines = 3,
    )
    Spacer(Modifier.height(22.dp))
    MonoLabel("Mode", Modifier.padding(start = 6.dp, bottom = 10.dp), color = d.textSecondary, style = DotType.labelSmall)
    val mode = if (!p.hasUserChosenTheme || p.isDarkModeEnabled) 0 else 1
    DotSegmented(listOf("Dark", "Light"), mode) { i ->
        App.updatePrefs {
            when (i) {
                0 -> it.copy(followSystemTheme = false, hasUserChosenTheme = true, isDarkModeEnabled = true)
                else -> it.copy(followSystemTheme = false, hasUserChosenTheme = true, isDarkModeEnabled = false)
            }
        }
    }
    Spacer(Modifier.height(22.dp))
    MonoLabel("Font", Modifier.padding(start = 6.dp, bottom = 10.dp), color = d.textSecondary, style = DotType.labelSmall)
    val fonts = listOf("roboto", "jetbrains", "geist")
    DotSegmented(listOf("Roboto", "JetBrains", "Geist"), fonts.indexOf(p.dotFont).coerceAtLeast(0)) { i ->
        App.updatePrefs { it.copy(dotFont = fonts[i]) }
    }
    Spacer(Modifier.height(22.dp))
    DotCard {
        MonoLabel("Preview", color = d.textSecondary, style = DotType.labelSmall)
        Spacer(Modifier.height(12.dp))
        Text("92%", style = DotType.stat, color = d.text, maxLines = 1)
        Spacer(Modifier.height(12.dp))
        DotBar(0.92f, Modifier.fillMaxWidth(), segments = 24)
        Spacer(Modifier.height(12.dp))
        Text("This is how the text will look.", style = DotType.bodySmall, color = d.textSecondary)
    }
}

/** The Dot icon for a feature switch; the Pixel table carries Material icons. */
private fun dotOnbIcon(f: FeatureSwitch): ImageVector? = when (f.label) {
    "Countdowns" -> DotIcons.Clock
    "Academic calendar" -> DotIcons.Calendar
    "Grades" -> DotIcons.Grades
    "Biometric log" -> DotIcons.Biometric
    "Digital assignments" -> DotIcons.Upload
    "Outing" -> DotIcons.Outing
    "Faculty info" -> DotIcons.Faculty
    "Open VTOP" -> DotIcons.Web
    else -> null
}

@Composable
private fun DotOnbYours() {
    val d = LocalDot.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column {
            DotOnbHeading("MAKE IT YOURS", "Switch off what you don't need. You can change all of this later in Account.")
        }
        DotGroup("For You") {
            for (f in HomeSwitches) row {
                DotRow(f.label, f.detail, dotOnbIcon(f), checked = f.on(App.prefs), onCheckedChange = { on -> App.updatePrefs { f.set(it, on) } })
            }
        }
        DotGroup("Academics") {
            for (f in AcademicSwitches) row {
                DotRow(f.label, f.detail, dotOnbIcon(f), checked = f.on(App.prefs), onCheckedChange = { on -> App.updatePrefs { f.set(it, on) } })
            }
        }
        MonoLabel(
            "Attendance, Marks, Exams and Course page always stay.", Modifier.padding(horizontal = 14.dp),
            color = d.textTertiary, style = DotType.labelSmall, maxLines = 3,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun DotOnbPrivate() = DotOnbPage {
    val d = LocalDot.current
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        DotRing(1f, size = 184.dp, dots = 48, threshold = null) { Icon(DotAuthIcons.Lock, null, Modifier.size(54.dp), tint = d.text) }
    }
    Spacer(Modifier.height(40.dp))
    DotOnbHeading("YOURS ALONE", "Your login stays encrypted on this phone and is only ever sent to VTOP.")
    Spacer(Modifier.height(24.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Encrypted", "On-device", "Private").forEachIndexed { i, t ->
            DotChip(t, Modifier.staggerIn(i, "dotprivate"))
        }
    }
}

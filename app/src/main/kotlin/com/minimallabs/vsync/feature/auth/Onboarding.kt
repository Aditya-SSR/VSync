package com.minimallabs.vsync.feature.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.ui.AcademicSwitches
import com.minimallabs.vsync.ui.Blob
import com.minimallabs.vsync.ui.BreathingBlob
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.FeatureGroup
import com.minimallabs.vsync.ui.GlassRoot
import com.minimallabs.vsync.ui.HomeSwitches
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.Logo
import com.minimallabs.vsync.ui.PalettePicker
import com.minimallabs.vsync.ui.PrimaryButton
import com.minimallabs.vsync.ui.ShapeTile
import com.minimallabs.vsync.ui.TextAction
import com.minimallabs.vsync.ui.ThemeModeControl
import com.minimallabs.vsync.ui.rememberTicks
import com.minimallabs.vsync.ui.staggerIn
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private const val SLIDES = 5

/** Which intro slide is showing, kept outside the screen so a style switch (Pixel <-> Dot) does not send it back to page 1. */
internal object OnboardingProgress {
    var page: Int = 0
}

private class Glance(val label: String, val icon: ImageVector, val blob: Blob)

private val GLANCE = listOf(
    Glance("Attendance", Icons.AutoMirrored.Rounded.FactCheck, Blob.Cookie),
    Glance("Timetable", Icons.Rounded.CalendarMonth, Blob.Clover),
    Glance("Marks", Icons.Rounded.School, Blob.Sunny),
    Glance("Mess", Icons.Rounded.Restaurant, Blob.Flower),
)

/**
 * Five calm slides before the first sign-in: a welcome, what the app does, the look (palette and
 * mode, live), what to show (switches, like vitap-mate), and the privacy promise.
 */
@Composable
fun OnboardingScreen(onDone: (() -> Unit)? = null) {
    if (App.prefs.uiStyle == "dot") { DotOnboardingScreen(onDone); return }
    val pager = rememberPagerState(initialPage = OnboardingProgress.page) { SLIDES }
    val scope = rememberCoroutineScope()
    val ticks = rememberTicks()
    // Picking a style on the look slide swaps this whole screen for the other style's; the page carries over.
    androidx.compose.runtime.LaunchedEffect(pager.currentPage) { OnboardingProgress.page = pager.currentPage }
    fun finish() { OnboardingProgress.page = 0; App.updatePrefs { it.copy(setupSeen = true, onboardingSeen = true) }; onDone?.invoke() }
    GlassRoot {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                if (pager.currentPage < SLIDES - 1) TextAction("Skip", color = LocalTones.current.secondaryLabel) { finish() }
            }
            HorizontalPager(pager, Modifier.weight(1f), beyondViewportPageCount = 1) { page ->
                val offset = ((pager.currentPage - page) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - offset * 0.8f; translationY = offset * 40f }) {
                    when (page) {
                        0 -> Welcome()
                        1 -> AtAGlance()
                        2 -> PickLook()
                        3 -> MakeItYours()
                        else -> Private()
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 22.dp), horizontalArrangement = Arrangement.Center) {
                repeat(SLIDES) { i ->
                    val on = i == pager.currentPage
                    val w by animateDpAsState(if (on) 26.dp else 8.dp, spring(0.7f, 500f), label = "dot")
                    val c by animateColorAsState(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "dotC")
                    Box(Modifier.padding(horizontal = 3.dp).height(8.dp).width(w).clip(CircleShape).background(c))
                }
            }
            val last = pager.currentPage == SLIDES - 1
            PrimaryButton(if (last) "Get started" else "Continue", Modifier.fillMaxWidth()) {
                ticks.select()
                if (last) finish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            }
            Spacer(Modifier.height(8.dp))
            Detail("Not affiliated with VIT-AP University.", Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { content() }
}

@Composable
private fun Heading(title: String, body: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, color = LocalTones.current.secondaryLabel, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 12.dp))
    }
}

@Composable
private fun Welcome() = Centered {
    BreathingBlob(Blob.Cookie, Blob.Sunny, size = 190.dp, container = MaterialTheme.colorScheme.primaryContainer) {
        Logo(84.dp, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
    Spacer(Modifier.height(40.dp))
    Text("V-Sync", style = MaterialTheme.typography.displayMedium)
    Spacer(Modifier.height(10.dp))
    Text("Your VTOP, made calm.", style = MaterialTheme.typography.bodyLarge, color = LocalTones.current.secondaryLabel)
}

@Composable
private fun AtAGlance() = Centered {
    val scheme = MaterialTheme.colorScheme
    // A 2 x 2 of big tiles, all in the palette's own blues, arriving one after another.
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        GLANCE.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                pair.forEachIndexed { col, g ->
                    val i = row * 2 + col
                    val strong = (row + col) % 2 == 0
                    Column(
                        Modifier.staggerIn(i, "glance").size(width = 148.dp, height = 132.dp).clip(RoundedCornerShape(32.dp))
                            .background(if (strong) scheme.primary else scheme.primaryContainer).padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Icon(g.icon, null, Modifier.size(34.dp), tint = if (strong) scheme.onPrimary else scheme.onPrimaryContainer)
                        Text(g.label, style = MaterialTheme.typography.titleMedium, color = if (strong) scheme.onPrimary else scheme.onPrimaryContainer)
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(36.dp))
    Heading("Everything, at a glance", "Attendance, timetable, marks, exams and the mess menu. One quiet place.")
}

@Composable
private fun PickLook() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        val dot = App.prefs.uiStyle == "dot"
        Heading("Pick your look", "Choose a style, then colours and mode. It changes as you tap.")
        com.minimallabs.vsync.ui.Segmented(listOf("Pixel", "Dot"), if (dot) 1 else 0) { i -> App.updatePrefs { it.withStyle(if (i == 1) "dot" else "pixel") } }
        Detail(
            if (dot) "Dot is in beta and experimental, so expect some rough edges. It starts in dark mode and uses no palette."
            else "Pixel: Material colours and soft shapes. Auto picks Rose in light and Cobalt in dark.",
            Modifier.padding(horizontal = 4.dp), center = true,
        )
        if (!dot) PalettePicker(Modifier.padding(horizontal = 4.dp))
        ThemeModeControl()
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun MakeItYours() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Heading("Make it yours", "Switch off what you don't need. You can change all of this later in Account.")
        FeatureGroup("For You", HomeSwitches)
        FeatureGroup("Academics", AcademicSwitches, footer = "Attendance, Marks, Exams and Course page always stay.")
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Private() = Centered {
    val scheme = MaterialTheme.colorScheme
    BreathingBlob(Blob.Gem, Blob.Cookie6, size = 170.dp, container = scheme.primaryContainer, millis = 3800) {
        Icon(Icons.Rounded.Lock, null, Modifier.size(62.dp), tint = scheme.onPrimaryContainer)
    }
    Spacer(Modifier.height(36.dp))
    Heading("Yours alone", "Your login stays encrypted on this phone and is only ever sent to VTOP.")
    Spacer(Modifier.height(24.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Encrypted", "On-device", "Private").forEachIndexed { i, t ->
            Text(
                t, style = MaterialTheme.typography.labelLarge, color = scheme.onSecondaryContainer, maxLines = 1, softWrap = false,
                modifier = Modifier.staggerIn(i, "private").clip(CircleShape).background(scheme.secondaryContainer).padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

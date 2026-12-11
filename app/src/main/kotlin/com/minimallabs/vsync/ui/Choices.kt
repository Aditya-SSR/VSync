package com.minimallabs.vsync.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.data.Prefs
import com.minimallabs.vsync.ui.dot.DotGroup
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotRow
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot

// ---------------------------------------------------------------- palette
/**
 * A palette as a tiny preview of the app itself: its own page colour, a title bar, a hero card with
 * a blob, two tonal tiles, a list row and a floating nav pill. You see what you are choosing.
 */
@Composable
private fun PaletteCard(key: String, name: String, selected: Boolean, onClick: () -> Unit) {
    val s = previewScheme(key)
    val mine = MaterialTheme.colorScheme
    val ring by animateColorAsState(if (selected) mine.primary else mine.outlineVariant, label = "ring")
    val width by animateDpAsState(if (selected) 3.dp else 1.dp, spring(0.7f, 500f), label = "ringW")
    val badge by animateFloatAsState(if (selected) 1f else 0f, spring(0.5f, 520f), label = "badge")
    val frame = RoundedCornerShape(26.dp)
    Column(Modifier.width(116.dp).softClickable(onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(116.dp, 176.dp).clip(frame).background(s.surface).border(width, ring, frame).padding(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.padding(top = 2.dp).fillMaxWidth(0.55f).height(9.dp).clip(CircleShape).background(s.onSurface.copy(alpha = 0.6f)))
                Box(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(16.dp)).background(s.primaryContainer)) {
                    Box(Modifier.padding(8.dp).fillMaxWidth(0.4f).height(7.dp).clip(CircleShape).background(s.onPrimaryContainer.copy(alpha = 0.55f)))
                    Box(Modifier.align(Alignment.BottomEnd).padding(7.dp).size(28.dp).clip(Blob.Cookie.shape()).background(s.primary))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(14.dp)).background(s.secondaryContainer))
                    Box(Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(14.dp)).background(s.tertiaryContainer))
                }
                Box(Modifier.fillMaxWidth().height(13.dp).clip(RoundedCornerShape(7.dp)).background(s.surfaceContainerHigh))
            }
            // The floating nav pill with its selected indicator.
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(22.dp).clip(CircleShape).background(s.surfaceContainerHigh)) {
                Box(Modifier.align(Alignment.CenterStart).padding(start = 5.dp).size(28.dp, 14.dp).clip(CircleShape).background(s.secondaryContainer))
            }
            if (badge > 0.01f) Box(
                Modifier.align(Alignment.TopEnd).scale(badge).size(22.dp).clip(CircleShape).background(mine.primary),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Check, null, Modifier.size(14.dp), tint = mine.onPrimary) }
        }
        Spacer(Modifier.height(10.dp))
        Text(name, style = MaterialTheme.typography.labelLarge, maxLines = 1,
            color = if (selected) mine.onSurface else LocalTones.current.secondaryLabel)
    }
}

/** The palettes as a row of previews (swipe sideways); the app re-colours the moment one is picked. */
@Composable
fun PalettePicker(modifier: Modifier = Modifier) {
    val ticks = rememberTicks()
    val current = normalizeTheme(App.prefs.appTheme)
    Row(modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        for ((key, name) in AccentThemes) PaletteCard(key, name, key == current) {
            if (key != current) ticks.select()
            App.updatePrefs { it.copy(appTheme = key) }
        }
    }
}

/** Dark / Light, saved in the same prefs the theme reads. */
@Composable
fun ThemeModeControl() {
    val p = App.prefs
    val mode = if (!p.hasUserChosenTheme || p.isDarkModeEnabled) 0 else 1
    Segmented(listOf("Dark", "Light"), mode) { i ->
        App.updatePrefs {
            when (i) {
                0 -> it.copy(followSystemTheme = false, hasUserChosenTheme = true, isDarkModeEnabled = true)
                else -> it.copy(followSystemTheme = false, hasUserChosenTheme = true, isDarkModeEnabled = false)
            }
        }
    }
}

// ---------------------------------------------------------------- feature switches

/** One thing the student can show or hide. The same table drives Onboarding and Customization. */
class FeatureSwitch(
    val label: String,
    val detail: String?,
    val icon: ImageVector,
    val on: (Prefs) -> Boolean,
    val set: (Prefs, Boolean) -> Prefs,
)

/** For You: only the countdowns are optional. The class slider and the mess menu are always shown. */
val HomeSwitches = listOf(
    FeatureSwitch("Countdowns", "Days to an exam, a trip, anything", Icons.Rounded.Timer, { it.showCountdowns }, { p, v -> p.copy(showCountdowns = v) }),
)

/** Academics pages. Attendance, Marks, Exams and Course page always stay. */
val AcademicSwitches = listOf(
    FeatureSwitch("Academic calendar", null, Lucide.CalendarRange, { !it.hideAcademicCalendar }, { p, v -> p.copy(hideAcademicCalendar = !v) }),
    FeatureSwitch("Grades", null, Lucide.GraduationCap, { !it.hideGrades }, { p, v -> p.copy(hideGrades = !v) }),
    FeatureSwitch("Biometric log", null, Icons.Rounded.Fingerprint, { !it.hideBiometric }, { p, v -> p.copy(hideBiometric = !v) }),
    FeatureSwitch("Digital assignments", null, Lucide.FileUp, { !it.hideDigitalAssignments }, { p, v -> p.copy(hideDigitalAssignments = !v) }),
    FeatureSwitch("Outing", null, Lucide.PlaneTakeoff, { !it.hideOuting }, { p, v -> p.copy(hideOuting = !v) }),
    FeatureSwitch("Faculty info", null, Lucide.Users, { !it.hideFacultyInfo }, { p, v -> p.copy(hideFacultyInfo = !v) }),
    FeatureSwitch("Open VTOP", null, Lucide.Globe, { !it.hideOpenVtop }, { p, v -> p.copy(hideOpenVtop = !v) }),
)

/** The thin Dot icon for a feature switch (the Pixel icon is the fallback). */
private fun dotIconFor(f: FeatureSwitch): ImageVector = when (f.label) {
    "Countdowns" -> DotIcons.Clock
    "Academic calendar" -> DotIcons.Calendar
    "Grades" -> DotIcons.Grades
    "Biometric log" -> DotIcons.Biometric
    "Digital assignments" -> DotIcons.Upload
    "Outing" -> DotIcons.Outing
    "Faculty info" -> DotIcons.Faculty
    "Open VTOP" -> DotIcons.Web
    else -> f.icon
}

/** Rows for [items] in a Pixel-style list (Dot: a labelled dot-switch list); a tick on every flip. */
@Composable
fun FeatureGroup(header: String?, items: List<FeatureSwitch>, footer: String? = null) {
    val ticks = rememberTicks()
    if (App.prefs.uiStyle == "dot") {
        val c = LocalDot.current
        Column {
            DotGroup(header) {
                for (f in items) row {
                    DotRow(f.label, f.detail, dotIconFor(f), checked = f.on(App.prefs), onCheckedChange = { on ->
                        App.updatePrefs { f.set(it, on) }
                    })
                }
            }
            if (footer != null) Text(footer, style = DotType.bodySmall, color = c.textTertiary, modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp))
        }
        return
    }
    Group(header, footer) {
        for (f in items) row {
            ListRow(f.label, f.detail, f.icon, checked = f.on(App.prefs), onCheckedChange = { on ->
                ticks.toggle(on)
                App.updatePrefs { f.set(it, on) }
            })
        }
    }
}

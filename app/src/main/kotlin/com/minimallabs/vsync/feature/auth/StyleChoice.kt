package com.minimallabs.vsync.feature.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.PrimaryButton
import com.minimallabs.vsync.ui.dot.DotoBold
import com.minimallabs.vsync.ui.rememberTicks

/**
 * The very first screen of the app, shown once to everyone who has not picked a look yet (new installs
 * and people updating from a version without Dot). Two small mock-ups, Pixel and Dot, drawn in fixed
 * colours so they look the same whichever style is on right now. Nothing is applied until Continue.
 * The choice can be changed later in Account > Appearance.
 */
@Composable
fun StyleChoiceScreen() {
    val ticks = rememberTicks()
    var picked by remember { mutableStateOf(if (App.prefs.uiStyle == "dot") "dot" else "pixel") }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Choose your style", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Same app, two looks. Tap one to pick it.", style = MaterialTheme.typography.bodyLarge,
                    color = LocalTones.current.secondaryLabel, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(28.dp))
                Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    StyleCard("Pixel", "Soft shapes and colour.", picked == "pixel", Modifier.weight(1f).fillMaxHeight()) { ticks.select(); picked = "pixel" }
                    StyleCard("Dot", "Monochrome, dot-matrix.", picked == "dot", Modifier.weight(1f).fillMaxHeight()) { ticks.select(); picked = "dot" }
                }
                Spacer(Modifier.height(20.dp))
                Detail(
                    if (picked == "dot") "Dot is in beta and experimental, so expect some rough edges."
                    else "The default look, with your choice of colours.",
                    center = true,
                )
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton("Continue", Modifier.fillMaxWidth()) {
                ticks.select()
                App.updatePrefs { it.withStyle(picked) }
            }
            Spacer(Modifier.height(8.dp))
            Detail("You can change this any time in Account > Appearance.", Modifier.align(Alignment.CenterHorizontally), center = true)
        }
    }
}

/**
 * These prefs with [style] ("pixel" or "dot") chosen. Dot starts in dark mode, even for someone who was in light
 * mode (or on a light device), until they pick Light themselves; picking the style already in use changes no mode.
 */
fun com.minimallabs.vsync.data.Prefs.withStyle(style: String): com.minimallabs.vsync.data.Prefs =
    if (style == "dot" && uiStyle != "dot") copy(uiStyle = "dot", styleAsked = true, hasUserChosenTheme = true, isDarkModeEnabled = true, followSystemTheme = false)
    else copy(uiStyle = style, styleAsked = true)

@Composable
private fun StyleCard(name: String, line: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    val edge by animateColorAsState(if (selected) ink else ink.copy(alpha = 0.16f), label = "styleEdge")
    val width by animateDpAsState(if (selected) 2.5.dp else 1.dp, spring(0.8f, 500f), label = "styleEdgeW")
    Column(
        modifier.clip(RoundedCornerShape(26.dp)).border(BorderStroke(width, edge), RoundedCornerShape(26.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.62f).clip(RoundedCornerShape(18.dp))) {
            if (name == "Dot") DotMock() else PixelMock()
        }
        Spacer(Modifier.height(12.dp))
        Text(name, style = MaterialTheme.typography.titleMedium)
        Text(line, style = MaterialTheme.typography.bodySmall, color = LocalTones.current.secondaryLabel, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
    }
}

/** A tiny Pixel home: a big blue class card, two tonal tiles, a pill bar. */
@Composable
private fun PixelMock() {
    val bg = Color(0xFF10151F)
    val strong = Color(0xFF3B5BDB)
    val tonal = Color(0xFF222C45)
    Column(Modifier.fillMaxSize().background(bg).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().weight(1.5f).clip(RoundedCornerShape(20.dp)).background(strong).padding(10.dp)) {
            Column(Modifier.align(Alignment.BottomStart)) {
                Text("09:00", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Physics", color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp)
            }
            Box(Modifier.align(Alignment.TopEnd).size(26.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.25f)))
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(16.dp)).background(tonal).padding(8.dp)) {
                Text("92%", color = Color(0xFFB9C6FF), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.BottomStart))
            }
            Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(16.dp)).background(tonal))
        }
        Box(Modifier.align(Alignment.CenterHorizontally).width(70.dp).height(18.dp).clip(CircleShape).background(tonal))
    }
}

/** A tiny Dot home: black, outlined cards, dot-matrix numerals, a row of dots. */
@Composable
private fun DotMock() {
    val line = Color(0xFF3A3A3A)
    Column(Modifier.fillMaxSize().background(Color.Black).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().weight(1.5f).clip(RoundedCornerShape(14.dp)).border(1.dp, line, RoundedCornerShape(14.dp)).padding(10.dp)) {
            Column(Modifier.align(Alignment.BottomStart)) {
                Text("09:00", color = Color.White, fontSize = 22.sp, fontFamily = DotoBold)
                Text("PHYSICS", color = Color(0xFF8A8A8A), fontSize = 9.sp, letterSpacing = 1.sp)
            }
            Row(Modifier.align(Alignment.TopEnd), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(3) { Box(Modifier.size(4.dp).clip(CircleShape).background(if (it == 0) Color.White else line)) }
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(8.dp)) {
                Text("92%", color = Color.Black, fontSize = 14.sp, fontFamily = DotoBold, modifier = Modifier.align(Alignment.BottomStart))
            }
            Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(14.dp)).border(1.dp, line, RoundedCornerShape(14.dp)))
        }
        Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(9) { Box(Modifier.size(4.dp).clip(CircleShape).background(if (it < 6) Color.White else line)) }
        }
    }
}

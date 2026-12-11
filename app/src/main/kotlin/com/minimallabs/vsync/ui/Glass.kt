package com.minimallabs.vsync.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.ui.dot.LocalDot

/**
 * The one place that decides what a "surface" looks like. The app used liquid glass before; Pixel
 * uses flat tonal surfaces, so every kind now draws a Material tone. The names stay so call sites
 * (cards, docks, sheets) keep working.
 */
@Immutable
class GlassEnv(val enabled: Boolean)

val LocalGlass = staticCompositionLocalOf { GlassEnv(false) }

/** Kept for the Appearance page's old copy; tonal surfaces work everywhere. */
val glassSupported: Boolean get() = false

enum class GlassKind { Card, Bar, Control }

/** The page background and the root of every page's content. */
@Composable
fun GlassRoot(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() }
}

/** The plain page background. */
@Composable
fun AmbientBackground(modifier: Modifier = Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.background))
}

/** A tonal surface of [shape]. [tint] overrides the tone. */
@Composable
fun Modifier.glass(
    shape: Shape,
    kind: GlassKind = GlassKind.Card,
    tint: Color? = null,
    @Suppress("UNUSED_PARAMETER") bordered: Boolean = false,
): Modifier {
    if (com.minimallabs.vsync.core.App.prefs.uiStyle == "dot") {
        // Dot: a flat surface with a hairline outline, no tone changes between kinds.
        val c = LocalDot.current
        return this.clip(shape).background(tint ?: c.surface, shape).border(1.dp, c.outline, shape)
    }
    val scheme = MaterialTheme.colorScheme
    val tone = when (kind) {
        GlassKind.Card -> scheme.surfaceContainer
        GlassKind.Bar -> scheme.surfaceContainerHigh
        GlassKind.Control -> scheme.surfaceContainerHigh
    }
    return this.clip(shape).background(tint ?: tone, shape)
}

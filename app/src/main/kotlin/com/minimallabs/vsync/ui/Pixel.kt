package com.minimallabs.vsync.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import com.minimallabs.vsync.ui.dot.DotBar
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.LocalDot
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath

/**
 * Pixel's signature: soft, odd, friendly shapes (Material's own set) behind icons and numbers.
 * One name per shape so screens read like "Blob.Cookie".
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
enum class Blob(internal val polygon: () -> RoundedPolygon) {
    Cookie({ MaterialShapes.Cookie9Sided }),
    Cookie12({ MaterialShapes.Cookie12Sided }),
    Cookie6({ MaterialShapes.Cookie6Sided }),
    Clover({ MaterialShapes.Clover4Leaf }),
    Clover8({ MaterialShapes.Clover8Leaf }),
    Sunny({ MaterialShapes.Sunny }),
    VerySunny({ MaterialShapes.VerySunny }),
    Flower({ MaterialShapes.Flower }),
    Burst({ MaterialShapes.SoftBurst }),
    Gem({ MaterialShapes.Gem }),
    Puffy({ MaterialShapes.Puffy }),
    Pill({ MaterialShapes.Pill }),
    Oval({ MaterialShapes.Oval }),
    Pentagon({ MaterialShapes.Pentagon }),
}

/** The rotating set the hub and lists draw from, so neighbours differ. */
val BlobCycle = listOf(Blob.Cookie, Blob.Clover, Blob.Sunny, Blob.Flower, Blob.Cookie12, Blob.Burst, Blob.Gem, Blob.Puffy, Blob.Cookie6, Blob.Clover8)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Blob.shape(): Shape = polygon().toShape()

/** An icon (or any content) on a [Blob]-shaped tonal tile. */
@Composable
fun ShapeTile(
    blob: Blob,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: @Composable BoxScope.() -> Unit,
) {
    if (dotStyle()) {
        // Dot: a round, hairline-outlined tile instead of a blob.
        Box(
            modifier.size(size).clip(CircleShape).background(container).border(1.dp, LocalDot.current.outline, CircleShape),
            Alignment.Center, content = content,
        )
        return
    }
    Box(modifier.size(size).clip(blob.shape()).background(container), Alignment.Center, content = content)
}

/** A [Morph] drawn at [progress] as a Compose shape, scaled to whatever it clips. */
private class MorphShape(private val morph: Morph, private val progress: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = morph.toPath(progress, android.graphics.Path()).asComposePath()
        path.transform(Matrix().apply { scale(size.width, size.height) })
        return Outline.Generic(path)
    }
}

/**
 * A shape that slowly breathes between two blobs. Used where a screen wants a bit of life
 * (the home hero, the login mark) without being busy: one slow loop, no sound.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BreathingBlob(
    from: Blob,
    to: Blob,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    millis: Int = 4200,
    content: @Composable BoxScope.() -> Unit = {},
) {
    if (dotStyle()) {
        DotBreathingRing(modifier, size, millis, content)
        return
    }
    val morph = remember(from, to) { Morph(from.polygon().normalized(), to.polygon().normalized()) }
    // (normalized() is a member of RoundedPolygon: unit-size, centred, so the path scales cleanly.)
    val t = rememberInfiniteTransition(label = "breath")
    val progress = t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(millis, easing = LinearEasing), RepeatMode.Reverse), label = "p",
    )
    val androidPath = remember { android.graphics.Path() }
    val matrix = remember { Matrix() }
    // The morph is redrawn from the animation state in the DRAW phase: nothing recomposes per frame.
    Box(
        modifier.size(size).drawBehind {
            val p = progress.value
            val eased = p * p * (3f - 2f * p) // dwell at the two ends
            androidPath.rewind()
            val path = morph.toPath(eased, androidPath).asComposePath()
            matrix.reset(); matrix.scale(this.size.width, this.size.height)
            path.transform(matrix)
            drawPath(path, container)
        },
        Alignment.Center, content = content,
    )
}

/** Linear progress as a wave; [live] animates the wave, otherwise it holds still. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WavyBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    live: Boolean = true,
) {
    if (dotStyle()) {
        DotBar(progress, modifier, litColor = color, offColor = track)
        return
    }
    LinearWavyProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier,
        color = color,
        trackColor = track,
        waveSpeed = if (live) 12.dp else 0.dp,
    )
}

/** Circular wave progress with content (usually the number) in the middle. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WavyRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    content: @Composable BoxScope.() -> Unit = {},
) {
    if (dotStyle()) {
        DotRing(progress, modifier, size = size, dots = 48, threshold = null, litColor = color, offColor = track, content = content)
        return
    }
    Box(modifier.size(size), Alignment.Center) {
        CircularWavyProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.size(size),
            color = color,
            trackColor = track,
        )
        content()
    }
}

// ---------------------------------------------------------------- Dot style

@Composable
private fun dotStyle(): Boolean = com.minimallabs.vsync.core.App.prefs.uiStyle == "dot"

/** Dot's stand-in for the breathing blob: a ring of dots with a slow light travelling round it. */
@Composable
private fun DotBreathingRing(modifier: Modifier, size: Dp, millis: Int, content: @Composable BoxScope.() -> Unit) {
    val c = LocalDot.current
    val t = rememberInfiniteTransition(label = "dotBreath")
    val phase = t.animateFloat(0f, 1f, infiniteRepeatable(tween(millis, easing = LinearEasing), RepeatMode.Restart), label = "p")
    Box(modifier.size(size), Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val n = 28
            val dotR = this.size.minDimension * 0.026f
            val ringR = this.size.minDimension / 2f - dotR * 1.8f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val p = phase.value
            for (i in 0 until n) {
                val a = -Math.PI / 2 + 2 * Math.PI * i / n
                val wave = 0.5f + 0.5f * kotlin.math.sin(2 * Math.PI * (p - i.toDouble() / n)).toFloat()
                drawCircle(
                    c.outlineStrong.copy(alpha = 0.3f + 0.7f * wave), dotR,
                    Offset(cx + (ringR * kotlin.math.cos(a)).toFloat(), cy + (ringR * kotlin.math.sin(a)).toFloat()),
                )
            }
        }
        content()
    }
}

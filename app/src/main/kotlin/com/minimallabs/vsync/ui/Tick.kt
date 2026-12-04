package com.minimallabs.vsync.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The success tick, the Pixel way: a cookie-shaped blob springs in (with a small overshoot and a
 * quarter turn that settles), a soft ripple leaves it, and the check is drawn stroke by stroke.
 * Plays once when it enters the composition.
 */
@Composable
fun AnimatedTick(
    modifier: Modifier = Modifier,
    size: Dp = 88.dp,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    tint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    val pop = remember { Animatable(0f) }
    val turn = remember { Animatable(-70f) }
    val draw = remember { Animatable(0f) }
    val ripple = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { pop.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 320f)) }
        launch { turn.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 200f)) }
        delay(170)
        launch { ripple.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
        draw.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    }
    Box(modifier.size(size), Alignment.Center) {
        // The ripple.
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2
            val p = ripple.value
            if (p > 0f && p < 1f) drawCircle(container.copy(alpha = (1f - p) * 0.55f), radius = r * (0.7f + 0.55f * p))
        }
        Box(
            Modifier.fillMaxSize().graphicsLayer { scaleX = pop.value; scaleY = pop.value; rotationZ = turn.value }
                .clip(Blob.Cookie12.shape()).background(container),
        )
        // The check, drawn along its own path.
        Canvas(Modifier.fillMaxSize()) {
            val s = this.size.minDimension
            val path = Path().apply {
                moveTo(s * 0.29f, s * 0.53f)
                lineTo(s * 0.44f, s * 0.67f)
                lineTo(s * 0.72f, s * 0.36f)
            }
            val measure = PathMeasure().apply { setPath(path, false) }
            val out = Path()
            measure.getSegment(0f, measure.length * draw.value, out, true)
            drawPath(out, tint, style = Stroke(width = s * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

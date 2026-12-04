package com.minimallabs.vsync.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** The small, quiet motion the app uses everywhere. See docs/PIXEL_UI_PLAN.md. */

/**
 * Presses a surface in a little (0.97) while a finger is on it and springs back. Does not consume
 * the touch, so clicks and scrolling still work.
 */
fun Modifier.pressScale(to: Float = 0.97f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) to else 1f, spring(dampingRatio = 0.6f, stiffness = 700f), label = "press")
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressed = true
                waitForUpOrCancellation(PointerEventPass.Initial)
                pressed = false
            }
        }
}

/** A click with the press-scale and no grey ripple: for big tonal cards and tiles. */
fun Modifier.softClickable(onClick: () -> Unit): Modifier = composed {
    pressScale().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
}

/**
 * Fade + rise on first show, [index] steps behind its neighbours (40 ms each, the first eight
 * only, so a long list never makes anyone wait). Runs once per `rememberSaveable` key.
 */
fun Modifier.staggerIn(index: Int, key: Any = Unit): Modifier = composed {
    var seen by rememberSaveable(key) { mutableStateOf(false) }
    val a = remember { Animatable(if (seen) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!seen) {
            delay((index.coerceIn(0, 8) * 40).toLong())
            a.animateTo(1f, tween(380))
            seen = true
        }
    }
    graphicsLayer {
        alpha = a.value
        translationY = (1f - a.value) * 12.dp.toPx()
    }
}

/**
 * A whole number that counts up from 0 the first time it is shown, then follows [value].
 * The digits are drawn in the draw phase from a TextMeasurer, so counting costs no recomposition
 * and no layout: one frame of it is a few string measurements, whatever the list length.
 * With [animate] false it just shows the final number (use that for rows far down a long list).
 */
@Composable
fun CountText(
    value: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    suffix: String = "",
    prefix: String = "",
    animate: Boolean = true,
) {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val resolved = style.copy(
        color = color.takeIf { it != Color.Unspecified } ?: style.color.takeIf { it != Color.Unspecified } ?: androidx.compose.material3.LocalContentColor.current,
    )
    val finalText = prefix + value + suffix
    val finalLayout = remember(finalText, resolved, density) { measurer.measure(finalText, resolved) }
    var go by remember { mutableStateOf(!animate) }
    LaunchedEffect(Unit) { go = true }
    val progress = animateFloatAsState(if (go) 1f else 0f, spring(dampingRatio = 0.9f, stiffness = 90f), label = "count")
    Box(
        modifier
            .size(with(density) { finalLayout.size.width.toDp() }, with(density) { finalLayout.size.height.toDp() })
            .androidx_clear(finalText)
            .drawBehind {
                val p = progress.value
                if (p >= 0.999f) drawText(finalLayout)
                else drawText(measurer.measure(prefix + (value * p).roundToInt() + suffix, resolved))
            },
    )
}

private fun Modifier.androidx_clear(text: String): Modifier =
    this.then(androidx.compose.ui.Modifier.semantics { contentDescription = text })

/** Haptics by meaning, so call sites say what happened. */
@Composable
fun rememberTicks(): Ticks {
    val h = LocalHapticFeedback.current
    return remember(h) { Ticks(h) }
}

class Ticks(private val h: androidx.compose.ui.hapticfeedback.HapticFeedback) {
    fun select() = h.performHapticFeedback(HapticFeedbackType.SegmentTick)
    fun toggle(on: Boolean) = h.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
    fun confirm() = h.performHapticFeedback(HapticFeedbackType.Confirm)
    fun reject() = h.performHapticFeedback(HapticFeedbackType.Reject)
}

/** The default text colour for numerals that should read as the page's voice. */
@Composable
fun numeralColor(): Color = MaterialTheme.colorScheme.onSurface

/**
 * Swipe sideways to move between sibling pages (days, tabs): a drag of more than 70 dp calls
 * [onPrev] (to the right) or [onNext] (to the left) when the finger lifts. Vertical scrolling is
 * untouched.
 */
fun Modifier.swipeBetween(onPrev: () -> Unit, onNext: () -> Unit): Modifier = composed {
    val prev by androidx.compose.runtime.rememberUpdatedState(onPrev)
    val next by androidx.compose.runtime.rememberUpdatedState(onNext)
    pointerInput(Unit) {
        var total = 0f
        val threshold = 48.dp.toPx()
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragCancel = { total = 0f },
            onDragEnd = {
                if (total > threshold) prev() else if (total < -threshold) next()
                total = 0f
            },
        ) { _, delta -> total += delta }
    }
}

/** How far the page is dragged sideways right now (px). The page follows the finger and settles back. */
@androidx.compose.runtime.Stable
class SwipeState {
    var dx by androidx.compose.runtime.mutableFloatStateOf(0f)
}

@Composable
fun rememberSwipeState(): SwipeState = remember { SwipeState() }

/**
 * Swipe sideways to move between sibling pages (days): the content follows the finger (pass
 * [state].dx to a graphicsLayer), and a drag past 56 dp calls [onPrev] (to the right) or [onNext]
 * (to the left) when the finger lifts. Vertical scrolling is untouched.
 */
fun Modifier.swipePage(state: SwipeState, onPrev: () -> Unit, onNext: () -> Unit): Modifier = composed {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val prev by androidx.compose.runtime.rememberUpdatedState(onPrev)
    val next by androidx.compose.runtime.rememberUpdatedState(onNext)
    fun settle() { scope.launch { androidx.compose.animation.core.animate(state.dx, 0f, animationSpec = spring(0.85f, 500f)) { v, _ -> state.dx = v } } }
    pointerInput(Unit) {
        val threshold = 56.dp.toPx()
        detectHorizontalDragGestures(
            onDragCancel = { settle() },
            onDragEnd = {
                val d = state.dx
                if (d > threshold) prev() else if (d < -threshold) next()
                settle()
            },
        ) { _, delta -> state.dx += delta * 0.7f }
    }
}

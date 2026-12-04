package com.minimallabs.vsync.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** [label] is only the accessibility description: the bar shows icons, no text. */
class TabItem(val label: String, val icon: ImageVector, val selectedIcon: ImageVector = icon)

/**
 * Hides the tab bar the moment a page starts scrolling down, and brings it back as soon as the
 * page scrolls up or has been still for a moment. Give [connection] to the pages as a
 * nested-scroll connection; the bar reads [offset].
 */
@Stable
class NavBarScrollState(private val scope: CoroutineScope) {
    private val anim = Animatable(0f)

    /** Downward translation in px: 0 = shown, [limit] = gone below the screen. */
    val offset: Float get() = anim.value

    /** How far down the bar must travel to be off screen (px). */
    var limit by mutableFloatStateOf(0f)

    private var hidden = false
    private var move: Job? = null
    private var idle: Job? = null

    private fun go(target: Float) {
        move?.cancel()
        move = scope.launch { anim.animateTo(target, spring(dampingRatio = 0.85f, stiffness = 600f)) }
    }

    fun show() {
        idle?.cancel()
        hidden = false
        go(0f)
    }

    private fun hide() {
        if (!hidden && limit > 0f) { hidden = true; go(limit) }
        // Still for a moment: it returns on its own.
        idle?.cancel()
        idle = scope.launch { delay(700); if (hidden) show() }
    }

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            when {
                available.y < -3f -> hide()   // finger moving up: the page scrolls down
                available.y > 3f -> if (hidden) show()
            }
            return Offset.Zero
        }
    }
}

@Composable
fun rememberNavBarScrollState(): NavBarScrollState {
    val scope = rememberCoroutineScope()
    return remember(scope) { NavBarScrollState(scope) }
}

/**
 * The floating tab bar: icons only. A tonal pill slides behind the selected icon and stretches
 * while it travels; the icon pops and swaps from outline to filled. Tap a tab, or press and slide
 * along the bar to scrub between them. A haptic tick marks every change.
 */
@Composable
fun FloatingTabBar(
    items: List<TabItem>,
    selected: Int,
    modifier: Modifier = Modifier,
    scroll: NavBarScrollState? = null,
    onSelect: (Int) -> Unit,
) {
    val ticks = rememberTicks()
    val scheme = MaterialTheme.colorScheme
    val pos by animateFloatAsState(selected.toFloat(), spring(dampingRatio = 0.68f, stiffness = 360f), label = "pos")
    val current by rememberUpdatedState(selected)
    val select by rememberUpdatedState(onSelect)
    Box(
        modifier.fillMaxWidth().padding(horizontal = 20.dp).graphicsLayer { translationY = scroll?.offset ?: 0f },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            Modifier.widthIn(max = 320.dp).fillMaxWidth().height(68.dp),
            shape = CircleShape, color = scheme.surfaceContainerHigh, shadowElevation = 8.dp,
            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.45f)),
        ) {
            BoxWithConstraints(
                Modifier.fillMaxSize().padding(6.dp).pointerInput(items.size) {
                    detectHorizontalDragGestures { change, _ ->
                        val slotPx = size.width / items.size.toFloat()
                        val i = (change.position.x / slotPx).toInt().coerceIn(0, items.lastIndex)
                        if (i != current) { ticks.select(); select(i) }
                    }
                },
            ) {
                val slot = maxWidth / items.size
                // The pill: it stretches in the middle of a move and settles back to one slot.
                val travelling = abs(pos - pos.roundToInt()) * 2f
                val stretch = slot * (0.34f * travelling)
                Box(
                    Modifier.offset(x = slot * pos - stretch / 2).width(slot + stretch).fillMaxHeight()
                        .clip(CircleShape).background(scheme.secondaryContainer),
                )
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    items.forEachIndexed { i, item ->
                        val near = (1f - abs(pos - i)).coerceIn(0f, 1f)
                        val tint = lerp(scheme.onSurfaceVariant, scheme.onSecondaryContainer, near)
                        Box(
                            Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                    if (i != selected) ticks.select()
                                    onSelect(i)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (i == selected) item.selectedIcon else item.icon, item.label,
                                Modifier.size(27.dp).graphicsLayer { val s = 1f + 0.14f * near; scaleX = s; scaleY = s },
                                tint = tint,
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.minimallabs.vsync.ui.dot

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.ui.NavBarScrollState
import com.minimallabs.vsync.ui.TabItem
import com.minimallabs.vsync.ui.rememberTicks
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// ------------------------------------------------------------------ text

/** A mono, upper-case label: section headers, chips, meta lines. */
@Composable
fun MonoLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalDot.current.textSecondary,
    style: TextStyle = DotType.label,
    maxLines: Int = 1,
) {
    Text(text.uppercase(Locale.ROOT), modifier, color = color, style = style, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

// ------------------------------------------------------------------ dots

/** A line of round dots, the Dot style's divider. */
@Composable
fun DotDivider(modifier: Modifier = Modifier, color: Color = LocalDot.current.outline) {
    Canvas(modifier.fillMaxWidth().height(4.dp)) {
        val pitch = 7.dp.toPx()
        val r = 1.1.dp.toPx()
        var x = r
        while (x <= size.width - r) {
            drawCircle(color, r, Offset(x, size.height / 2))
            x += pitch
        }
    }
}

/**
 * A ring made of [dots] dots. The lit share is [fraction]; the dots light in sequence when the ring
 * first appears. [threshold] gets a larger marker dot (the 75 % line). [danger] lights the ring red.
 */
@Composable
fun DotRing(
    fraction: Float,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    dots: Int = 60,
    threshold: Float? = 0.75f,
    danger: Boolean = false,
    litColor: Color? = null,
    offColor: Color? = null,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val c = LocalDot.current
    val shown = remember { Animatable(0f) }
    LaunchedEffect(fraction) { shown.animateTo(fraction.coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing)) }
    val lit = if (danger) c.accent else litColor ?: c.text
    val off = offColor ?: c.outline
    val mark = threshold?.let { (it * dots).roundToInt() }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val dotR = this.size.minDimension * 0.026f
            val ringR = this.size.minDimension / 2f - dotR * 1.8f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val count = shown.value * dots
            for (i in 0 until dots) {
                val a = -PI / 2 + 2 * PI * i / dots
                val p = Offset(cx + (ringR * cos(a)).toFloat(), cy + (ringR * sin(a)).toFloat())
                val amount = (count - i).coerceIn(0f, 1f)
                val big = i == mark
                drawCircle(lerp(off, lit, amount), if (big) dotR * 1.7f else dotR, p)
            }
        }
        content()
    }
}

/** A bar of [segments] pills, lit from the left up to [fraction]; red when [danger]. */
@Composable
fun DotBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    segments: Int = 20,
    danger: Boolean = false,
    height: Dp = 8.dp,
    litColor: Color? = null,
    offColor: Color? = null,
) {
    val c = LocalDot.current
    val shown = remember { Animatable(0f) }
    LaunchedEffect(fraction) { shown.animateTo(fraction.coerceIn(0f, 1f), tween(700, easing = FastOutSlowInEasing)) }
    val lit = if (danger) c.accent else litColor ?: c.text
    val off = offColor ?: c.outline
    Canvas(modifier.fillMaxWidth().height(height)) {
        val gap = 3.dp.toPx()
        val w = (size.width - gap * (segments - 1)) / segments
        val count = shown.value * segments
        for (i in 0 until segments) {
            val amount = (count - i).coerceIn(0f, 1f)
            drawRoundRect(
                lerp(off, lit, amount), Offset(i * (w + gap), 0f), Size(w, size.height),
                CornerRadius(size.height / 2f),
            )
        }
    }
}

// ------------------------------------------------------------------ surfaces

val DotCardShape = RoundedCornerShape(28.dp)
val DotTileShape = RoundedCornerShape(24.dp)

/** The lit look on any shape: a raised fill and a bright hairline (see [lit]). Use it instead of a big white fill. */
@Composable
fun Modifier.dotLit(shape: Shape, alpha: Float = 1f): Modifier {
    val c = LocalDot.current
    return this.background(c.lit.copy(alpha = alpha), shape).border(1.dp, c.litEdge.copy(alpha = alpha), shape)
}

/** A card: filled, hairline border, no shadow. [inverted] is the lit hero variant (graphite + bright edge in dark mode). */
@Composable
fun DotCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    inverted: Boolean = false,
    shape: Shape = DotCardShape,
    padding: PaddingValues = PaddingValues(20.dp),
    /** A brighter, thicker hairline for the one card that is "live", instead of filling it white. */
    highlight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalDot.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val fill by animateColorAsState(
        when {
            inverted -> if (pressed) lerp(c.lit, c.text, 0.12f) else c.lit
            pressed -> c.surfaceHigh
            else -> c.surface
        },
        tween(90), label = "card",
    )
    val scale by animateFloatAsState(if (pressed && onClick != null) 0.98f else 1f, spring(stiffness = 700f), label = "cardScale")
    Column(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape).background(fill)
            .let {
                when {
                    inverted -> if (c.dark) it.border(1.5.dp, c.litEdge, shape) else it
                    highlight -> it.border(1.5.dp, c.text.copy(alpha = 0.7f), shape)
                    else -> it.border(1.dp, c.outline, shape)
                }
            }
            .let { if (onClick != null) it.clickable(source, null, onClick = onClick) else it }
            .padding(padding),
        content = content,
    )
}

// ------------------------------------------------------------------ lists

class DotGroupScope {
    internal val rows = ArrayList<@Composable () -> Unit>()
    fun row(content: @Composable () -> Unit) { rows.add(content) }
}

private fun groupShape(i: Int, count: Int): Shape {
    val big = 28.dp
    val small = 6.dp
    return when {
        count <= 1 -> RoundedCornerShape(big)
        i == 0 -> RoundedCornerShape(big, big, small, small)
        i == count - 1 -> RoundedCornerShape(small, small, big, big)
        else -> RoundedCornerShape(small)
    }
}

/** A labelled, segmented list: big corners at the ends, small between, 3 dp gaps. */
@Composable
fun DotGroup(label: String? = null, build: DotGroupScope.() -> Unit) {
    val scope = DotGroupScope().apply(build)
    if (scope.rows.isEmpty()) return
    val c = LocalDot.current
    Column {
        if (label != null) MonoLabel(label, Modifier.padding(start = 14.dp, bottom = 10.dp, top = 6.dp))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val count = scope.rows.size
            scope.rows.forEachIndexed { i, r ->
                Box(Modifier.fillMaxWidth().clip(groupShape(i, count)).background(c.surface)) { r() }
            }
        }
    }
}

/** A settings row: a bare icon, a title, an optional line under it, then a mono value, a switch or a chevron. */
@Composable
fun DotRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    value: String? = null,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    danger: Boolean = false,
    chevron: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val c = LocalDot.current
    val click: (() -> Unit)? = onClick ?: if (checked != null && onCheckedChange != null) ({ onCheckedChange(!checked) }) else null
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val ink = if (danger) c.accent else c.text
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp)
            .background(if (pressed) c.surfaceHigh else Color.Transparent)
            .let { if (click != null) it.clickable(source, null, onClick = click) else it }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(22.dp), tint = if (danger) c.accent else c.text)
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = DotType.body, color = ink)
            if (!subtitle.isNullOrBlank()) Text(subtitle, style = DotType.bodySmall, color = c.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        if (value != null) {
            Spacer(Modifier.width(10.dp))
            MonoLabel(value, color = c.textSecondary, style = DotType.labelSmall)
        }
        if (checked != null) {
            Spacer(Modifier.width(12.dp))
            DotSwitch(checked) { onCheckedChange?.invoke(it) }
        } else if (click != null && chevron) {
            Spacer(Modifier.width(8.dp))
            MonoLabel("›", color = c.textTertiary, style = DotType.body)
        }
    }
}

// ------------------------------------------------------------------ controls

/** Off: an outlined pill with a small grey dot. On: a white pill with a black dot. */
@Composable
fun DotSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalDot.current
    val ticks = rememberTicks()
    val track by animateColorAsState(if (checked) c.text else Color.Transparent, tween(120), label = "track")
    val thumb by animateColorAsState(if (checked) c.bg else c.textSecondary, tween(120), label = "thumb")
    val x by animateDpAsState(if (checked) 25.dp else 7.dp, spring(dampingRatio = 0.8f, stiffness = 500f), label = "x")
    val d by animateDpAsState(if (checked) 22.dp else 14.dp, spring(dampingRatio = 0.8f, stiffness = 500f), label = "d")
    Box(
        Modifier.size(width = 52.dp, height = 30.dp).clip(CircleShape).background(track)
            .border(1.5.dp, if (checked) c.text else c.outlineStrong, CircleShape)
            .clickable(remember { MutableInteractionSource() }, null) { ticks.toggle(!checked); onChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.offset(x = x - (22.dp - d) / 2).size(d).clip(CircleShape).background(thumb))
    }
}

/** Two to four options in a pill; the selected one is a white pill with black mono text. */
@Composable
fun DotSegmented(labels: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val c = LocalDot.current
    val ticks = rememberTicks()
    val pos by animateFloatAsState(selected.toFloat(), spring(dampingRatio = 0.8f, stiffness = 500f), label = "seg")
    BoxWithConstraints(
        modifier.fillMaxWidth().height(46.dp).clip(CircleShape).background(c.surface).border(1.dp, c.outline, CircleShape).padding(4.dp),
    ) {
        val slot = maxWidth / labels.size
        Box(Modifier.offset(x = slot * pos).width(slot).fillMaxHeight().clip(CircleShape).dotLit(CircleShape))
        Row(Modifier.fillMaxSize()) {
            labels.forEachIndexed { i, label ->
                val near = (1f - abs(pos - i)).coerceIn(0f, 1f)
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                        .clickable(remember { MutableInteractionSource() }, null) { if (i != selected) { ticks.select(); onSelect(i) } },
                    contentAlignment = Alignment.Center,
                ) {
                    MonoLabel(label, color = lerp(c.textSecondary, c.onLit, near), style = DotType.labelSmall)
                }
            }
        }
    }
}

/** A pill outline with an optional icon: the semester chip, filters. */
@Composable
fun DotChip(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: (() -> Unit)? = null) {
    val c = LocalDot.current
    Row(
        modifier.clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(16.dp), tint = c.text)
            Spacer(Modifier.width(8.dp))
        }
        MonoLabel(text, color = c.text, style = DotType.labelSmall)
    }
}

// ------------------------------------------------------------------ navigation

/**
 * The tab bar: a floating outlined pill with bare icons. One lit dot hops under the selected icon.
 * [badges] are tab indexes that show a small red dot. Tap, or press and slide along the bar.
 */
@Composable
fun DotTabBar(
    items: List<TabItem>,
    selected: Int,
    modifier: Modifier = Modifier,
    badges: Set<Int> = emptySet(),
    scroll: NavBarScrollState? = null,
    onSelect: (Int) -> Unit,
) {
    val c = LocalDot.current
    val ticks = rememberTicks()
    val pos by animateFloatAsState(selected.toFloat(), spring(dampingRatio = 0.7f, stiffness = 420f), label = "dotpos")
    val current by rememberUpdatedState(selected)
    val select by rememberUpdatedState(onSelect)
    Box(
        modifier.fillMaxWidth().padding(horizontal = 20.dp).graphicsLayer { translationY = scroll?.offset ?: 0f },
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            Modifier.widthIn(max = 340.dp).fillMaxWidth().height(64.dp)
                .clip(CircleShape).background(c.surface).border(1.dp, c.outline, CircleShape)
                .pointerInput(items.size) {
                    detectHorizontalDragGestures { change, _ ->
                        val slotPx = size.width / items.size.toFloat()
                        val i = (change.position.x / slotPx).toInt().coerceIn(0, items.lastIndex)
                        if (i != current) { ticks.select(); select(i) }
                    }
                },
        ) {
            val slot = maxWidth / items.size
            // The lit dot, with a short stretch while it travels.
            val travelling = abs(pos - pos.roundToInt()) * 2f
            Box(
                Modifier.align(Alignment.BottomStart)
                    .offset(x = slot * pos + slot / 2 - (3.dp + 4.dp * travelling) / 2 - 1.dp, y = (-9).dp)
                    .size(width = 5.dp + 8.dp * travelling, height = 5.dp).clip(CircleShape).background(c.text),
            )
            Row(Modifier.fillMaxSize().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                items.forEachIndexed { i, item ->
                    val near = (1f - abs(pos - i)).coerceIn(0f, 1f)
                    Box(
                        Modifier.weight(1f).fillMaxHeight()
                            .clickable(remember { MutableInteractionSource() }, null) {
                                if (i != selected) ticks.select()
                                onSelect(i)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box {
                            Icon(
                                item.icon, item.label,
                                Modifier.size(24.dp).graphicsLayer { val s = 1f + 0.08f * near; scaleX = s; scaleY = s },
                                tint = lerp(c.textSecondary, c.text, near),
                            )
                            if (i in badges) Box(Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-2).dp).size(7.dp).clip(CircleShape).background(c.accent))
                        }
                    }
                }
            }
        }
    }
}

/**
 * A clock time in the dot face with a colon of just two round dots (the face's own colon is a busy cross).
 * [hours] and [minutes] are the digits; [style] is a dot-face style such as [DotType.stat].
 */
@Composable
fun DotTime(hours: String, minutes: String, modifier: Modifier = Modifier, style: TextStyle = DotType.statLarge, color: Color = LocalDot.current.text) {
    val size = with(androidx.compose.ui.platform.LocalDensity.current) { style.fontSize.toDp() }
    val d = size * 0.105f
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(hours, style = style, color = color, maxLines = 1)
        Column(Modifier.padding(start = size * 0.0f, end = size * 0.06f), verticalArrangement = Arrangement.spacedBy(size * 0.2f)) {
            Box(Modifier.size(d).clip(CircleShape).background(color))
            Box(Modifier.size(d).clip(CircleShape).background(color))
        }
        Text(minutes, style = style, color = color, maxLines = 1)
    }
}

/**
 * The pull-to-refresh indicator: a small outlined circle with a ring of dots. The dots light up one by one as you pull
 * ([pull] is 0..1+), and while [refreshing] a bright head chases round the ring with a fading tail.
 */
@Composable
fun DotPullIndicator(pull: Float, refreshing: Boolean, modifier: Modifier = Modifier) {
    val c = LocalDot.current
    val spin = androidx.compose.animation.core.rememberInfiniteTransition(label = "dotpull")
    val turn by spin.animateFloat(
        0f, 12f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1100, easing = androidx.compose.animation.core.LinearEasing)),
        label = "head",
    )
    val shown = if (refreshing) 1f else pull.coerceIn(0f, 1f)
    Box(
        modifier.padding(top = 8.dp).size(46.dp).graphicsLayer { alpha = shown; val s = 0.6f + 0.4f * shown; scaleX = s; scaleY = s }
            .clip(CircleShape).background(c.surface).border(1.dp, c.outlineStrong, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(Modifier.size(30.dp)) {
            val n = 12
            val r = size.minDimension / 2f - 3.dp.toPx()
            val dotR = 2.2.dp.toPx()
            val lit = (pull.coerceIn(0f, 1f) * n)
            for (i in 0 until n) {
                val a = (-Math.PI / 2 + i * 2 * Math.PI / n).toFloat()
                val centre = androidx.compose.ui.geometry.Offset(size.width / 2 + r * kotlin.math.cos(a), size.height / 2 + r * kotlin.math.sin(a))
                val tone = if (refreshing) {
                    val behind = ((turn - i) % n + n) % n // 0 at the head, growing along the tail
                    c.text.copy(alpha = (1f - behind / 7f).coerceIn(0.18f, 1f))
                } else {
                    if (i + 1 <= lit) c.text else c.outlineStrong
                }
                drawCircle(tone, dotR, centre)
            }
        }
    }
}

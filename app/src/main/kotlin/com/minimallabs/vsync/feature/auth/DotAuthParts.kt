package com.minimallabs.vsync.feature.auth

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Utensils
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.dotLit
import com.minimallabs.vsync.ui.dot.onLit
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared pieces of the Dot-style sign-in flow (login, onboarding, OTP, legacy import). Everything here is
 * internal to the auth package and prefixed `DotAuth` so it cannot clash with other pages.
 */

/** Thin Lucide icons for the flow, redrawn at the Dot stroke. */
internal object DotAuthIcons {
    val Check by lazy { Lucide.Check.restroked(1.6f) }
    val ChevronDown by lazy { Lucide.ChevronDown.restroked(1.5f) }
    val ChevronUp by lazy { Lucide.ChevronUp.restroked(1.5f) }
    val Eye by lazy { Lucide.Eye.restroked(1.4f) }
    val EyeOff by lazy { Lucide.EyeOff.restroked(1.4f) }
    val Lock by lazy { Lucide.Lock.restroked(1.3f) }
    val Utensils by lazy { Lucide.Utensils.restroked(1.4f) }
}

/** The page: true black (or the light page colour), edge to edge. */
@Composable
internal fun DotAuthRoot(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(LocalDot.current.bg), content = content)
}

// ------------------------------------------------------------------ wordmark

private val DOT_AUTH_GLYPHS: Map<Char, List<String>> = mapOf(
    'V' to listOf("10001", "10001", "10001", "10001", "10001", "01010", "00100"),
    '-' to listOf("00000", "00000", "00000", "11111", "00000", "00000", "00000"),
    'S' to listOf("01111", "10000", "10000", "01110", "00001", "00001", "11110"),
    'Y' to listOf("10001", "10001", "01010", "00100", "00100", "00100", "00100"),
    'N' to listOf("10001", "11001", "10101", "10011", "10001", "10001", "10001"),
    'C' to listOf("01110", "10001", "10000", "10000", "10000", "10001", "01110"),
)

/**
 * The V-SYNC wordmark drawn as a 5 x 7 dot matrix that fits whatever width it is given. The dots light from left
 * to right when it first appears; the unlit grid stays faintly visible behind it.
 */
@Composable
internal fun DotAuthWordmark(modifier: Modifier = Modifier, text: String = "V-SYNC", animate: Boolean = true) {
    val c = LocalDot.current
    val cols = text.length * 6 - 1
    val sweep = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) { if (animate) sweep.animateTo(1f, tween(1200, easing = FastOutSlowInEasing)) }
    Canvas(modifier.fillMaxWidth().aspectRatio(cols / 7f)) {
        val pitch = this.size.width / cols
        val r = pitch * 0.34f
        val lit = sweep.value * (cols + 4)
        text.forEachIndexed { li, ch ->
            val glyph = DOT_AUTH_GLYPHS[ch]
            if (glyph != null) {
                for (row in 0 until 7) {
                    for (col in 0 until 5) {
                        val gx = li * 6 + col
                        val center = Offset((gx + 0.5f) * pitch, (row + 0.5f) * pitch)
                        if (glyph[row][col] == '1') {
                            val amount = (lit - gx).coerceIn(0f, 1f)
                            drawCircle(lerp(c.outline, c.text, amount), r, center)
                        } else {
                            drawCircle(c.outline.copy(alpha = 0.55f), r * 0.4f, center)
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ motion

/** An indeterminate ring of dots: a lit head chases a fading tail. [content] sits in the middle. */
@Composable
internal fun DotAuthSpinner(
    diameter: Dp,
    modifier: Modifier = Modifier,
    dots: Int = 20,
    color: Color = LocalDot.current.text,
    offColor: Color = LocalDot.current.outline,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val t = rememberInfiniteTransition(label = "dotAuthSpin")
    val head by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "head")
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val dotR = this.size.minDimension * 0.04f
            val ringR = this.size.minDimension / 2f - dotR * 2f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            for (i in 0 until dots) {
                val a = -PI / 2 + 2 * PI * i / dots
                val pos = i.toFloat() / dots
                val behind = ((head - pos) % 1f + 1f) % 1f
                val amount = (1f - behind * 2.2f).coerceIn(0f, 1f)
                val p = Offset(cx + (ringR * cos(a)).toFloat(), cy + (ringR * sin(a)).toFloat())
                drawCircle(lerp(offColor, color, amount), dotR * (1f + 0.45f * amount), p)
            }
        }
        content()
    }
}

/** One lit dot that breathes: "something is happening". */
@Composable
internal fun DotAuthPulse(modifier: Modifier = Modifier, color: Color = LocalDot.current.text, diameter: Dp = 9.dp) {
    val t = rememberInfiniteTransition(label = "dotAuthPulse")
    val a by t.animateFloat(0.25f, 1f, infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "a")
    Box(modifier.size(diameter).clip(CircleShape).background(color.copy(alpha = a)))
}

/** Three dots that light in turn: the busy state of a button. */
@Composable
internal fun DotAuthBusyDots(color: Color) {
    val t = rememberInfiniteTransition(label = "dotAuthBusy")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1050, easing = LinearEasing)), label = "p")
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { i ->
            val phase = ((p - i / 3f) % 1f + 1f) % 1f
            val amount = (1f - phase * 2.4f).coerceIn(0f, 1f)
            Box(Modifier.size(8.dp).clip(CircleShape).background(color.copy(alpha = 0.25f + 0.75f * amount)))
        }
    }
}

/** Step indicator: one longer lit pill, the rest small dots. */
@Composable
internal fun DotAuthSteps(count: Int, index: Int, modifier: Modifier = Modifier) {
    val c = LocalDot.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val on = i == index
            val w by animateDpAsState(if (on) 22.dp else 6.dp, spring(0.8f, 500f), label = "stepW")
            Box(Modifier.height(6.dp).width(w).clip(CircleShape).background(if (on) c.text else c.outlineStrong))
        }
    }
}

// ------------------------------------------------------------------ controls

/** The primary action: a white pill with black text. [busy] swaps the text for three travelling dots. */
@Composable
internal fun DotAuthButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, busy: Boolean = false, onClick: () -> Unit) {
    val c = LocalDot.current
    val active = enabled && !busy
    Box(
        modifier.height(56.dp).clip(CircleShape)
            .let { if (enabled || busy) it.dotLit(CircleShape) else it.background(c.outline) }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = active, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) DotAuthBusyDots(c.onLit)
        else Text(
            text, style = DotType.cardTitle.copy(fontSize = 16.sp, lineHeight = 22.sp),
            color = if (enabled) c.onLit else c.textTertiary, maxLines = 1,
        )
    }
}

/** The quiet action: an outlined pill. */
@Composable
internal fun DotAuthOutlineButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, height: Dp = 56.dp, onClick: () -> Unit) {
    val c = LocalDot.current
    Box(
        modifier.height(height).clip(CircleShape).border(1.dp, if (enabled) c.outlineStrong else c.outline, CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, style = DotType.cardTitle.copy(fontSize = 16.sp, lineHeight = 22.sp),
            color = if (enabled) c.text else c.textTertiary, maxLines = 1,
        )
    }
}

/** A small mono text action ("Skip", "Cancel sign-in", links). */
@Composable
internal fun DotAuthLink(text: String, modifier: Modifier = Modifier, color: Color = LocalDot.current.textSecondary, enabled: Boolean = true, onClick: () -> Unit) {
    MonoLabel(
        text, color = color, style = DotType.label,
        modifier = modifier.clip(CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

/** A round outlined icon button (minimise, show password). */
@Composable
internal fun DotAuthIconButton(icon: ImageVector, description: String, modifier: Modifier = Modifier, tint: Color = LocalDot.current.text, onClick: () -> Unit) {
    val c = LocalDot.current
    Box(
        modifier.size(40.dp).clip(CircleShape).border(1.dp, c.outline, CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, Modifier.size(20.dp), tint = tint) }
}

/** An outlined pill field with a mono ALL-CAPS label above it. [fieldModifier] goes on the text field itself (autofill semantics). */
@Composable
internal fun DotAuthField(
    label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, fieldModifier: Modifier = Modifier,
    keyboard: KeyboardOptions = KeyboardOptions.Default, actions: KeyboardActions = KeyboardActions.Default,
    secret: Boolean = false, enabled: Boolean = true, placeholder: String = "", trailing: (@Composable () -> Unit)? = null,
) {
    val c = LocalDot.current
    var focused by remember { mutableStateOf(false) }
    Column(modifier) {
        MonoLabel(label, Modifier.padding(start = 20.dp, bottom = 8.dp), color = if (focused) c.text else c.textSecondary, style = DotType.labelSmall)
        Row(
            Modifier.fillMaxWidth().height(58.dp).clip(CircleShape).background(c.surface)
                .border(if (focused) 1.5.dp else 1.dp, if (focused) c.text else c.outline, CircleShape)
                .padding(start = 22.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty() && placeholder.isNotEmpty()) Text(placeholder, style = DotType.body, color = c.textTertiary, maxLines = 1)
                BasicTextField(
                    value, onChange, enabled = enabled, singleLine = true,
                    textStyle = DotType.body.copy(color = c.text),
                    cursorBrush = SolidColor(c.text),
                    visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = keyboard, keyboardActions = actions,
                    modifier = fieldModifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                )
            }
            trailing?.invoke()
        }
    }
}

// ------------------------------------------------------------------ errors

/** An error: a red-outlined card with a red dot and a mono title; the message stays white for reading. */
@Composable
internal fun DotAuthError(message: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    val c = LocalDot.current
    val m = message.lowercase()
    val title = when {
        "no internet" in m || "too slow or unstable" in m -> "You're offline"
        "vtop" in m && ("down" in m || "busy" in m || "slow" in m || "isn't reachable" in m || "maintenance" in m || "problems" in m || "not serving" in m) ->
            "VTOP isn't answering"
        "session" in m -> "Signing in again"
        "password" in m || "credentials" in m -> "Sign-in failed"
        else -> "Couldn't load this"
    }
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.fillMaxWidth().clip(shape).border(1.dp, c.accent.copy(alpha = 0.7f), shape).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(c.accent))
            Spacer(Modifier.width(10.dp))
            MonoLabel(title, color = c.accent, style = DotType.labelSmall)
        }
        Spacer(Modifier.height(8.dp))
        Text(message, style = DotType.bodySmall, color = c.text)
        if (onRetry != null) {
            Spacer(Modifier.height(14.dp))
            DotAuthOutlineButton("Try again", Modifier.fillMaxWidth(), height = 48.dp, onClick = onRetry)
        }
    }
}

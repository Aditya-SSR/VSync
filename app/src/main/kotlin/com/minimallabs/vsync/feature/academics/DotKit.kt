package com.minimallabs.vsync.feature.academics

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.core.Connectivity
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.dotLit
import com.minimallabs.vsync.ui.dot.onLit
import com.minimallabs.vsync.ui.dot.MonoLabel

/*
 * Small Dot-style pieces shared by the pages of this redesign (More, Biometric, Faculty, Payments, Capstone,
 * Course, DA Upload, Skip planner). They stand in for the Pixel RefreshAction / CenterLoader / EmptyState /
 * ErrorLine / Pill / KeyValue, which are tonal Material blobs. All names start with DotKit.
 */

/** The title-row refresh button: an outlined circle with a thin arrow; the arrow spins while [loading]. */
@Composable
internal fun DotKitRefresh(loading: Boolean, onClick: () -> Unit) {
    val c = LocalDot.current
    val spin = rememberInfiniteTransition(label = "dotKitSpin")
    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart), label = "dotKitAngle")
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(c.surface).border(1.dp, c.outline, CircleShape)
            .clickable(remember { MutableInteractionSource() }, null, enabled = !loading) { Connectivity.nudge(); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            DotIcons.Sync, "Refresh", Modifier.size(20.dp).graphicsLayer { rotationZ = if (loading) angle else 0f },
            tint = if (loading) c.textSecondary else c.text,
        )
    }
}

/** Five dots with a light running along them: the Dot loading state. */
@Composable
internal fun DotKitLoading(modifier: Modifier = Modifier, vertical: Dp = 44.dp) {
    val c = LocalDot.current
    val t = rememberInfiniteTransition(label = "dotKitLoad")
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart), label = "dotKitPhase")
    Row(
        modifier.fillMaxWidth().padding(vertical = vertical),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until 5) {
            val d = ((phase * 5f - i) % 5f + 5f) % 5f
            val alpha = (1f - d / 2.5f).coerceIn(0.18f, 1f)
            if (i > 0) Spacer(Modifier.width(9.dp))
            Box(Modifier.size(8.dp).clip(CircleShape).background(c.text.copy(alpha = alpha)))
        }
    }
}

/** An empty list: a ring of unlit dots with a thin icon, a mono title, one sentence and an optional action. */
@Composable
internal fun DotKitEmpty(
    title: String,
    message: String? = null,
    icon: ImageVector = DotIcons.More,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val c = LocalDot.current
    DotCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 24.dp, vertical = 30.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            DotRing(0f, size = 76.dp, dots = 28, threshold = null) {
                Icon(icon, null, Modifier.size(26.dp), tint = c.textSecondary)
            }
            Spacer(Modifier.height(18.dp))
            MonoLabel(title, color = c.text, maxLines = 2)
            if (message != null) {
                Spacer(Modifier.height(8.dp))
                Text(message, style = DotType.bodySmall, color = c.textSecondary, textAlign = TextAlign.Center)
            }
            if (action != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                DotKitButton(action, onAction, filled = true)
            }
        }
    }
}

/** A failure: a red dot, a mono headline, the message VTOP or the network gave, and an optional retry. */
@Composable
internal fun DotKitError(message: String, onRetry: (() -> Unit)? = null) {
    val c = LocalDot.current
    val m = message.lowercase()
    val title = when {
        "no internet" in m || "too slow or unstable" in m -> "You're offline"
        "session" in m -> "Signing in again"
        else -> "Couldn't load this"
    }
    DotCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(c.accent))
            Spacer(Modifier.width(10.dp))
            MonoLabel(title, color = c.accent, style = DotType.labelSmall)
        }
        Spacer(Modifier.height(10.dp))
        Text(message, style = DotType.bodySmall, color = c.textSecondary)
        if (onRetry != null) {
            Spacer(Modifier.height(14.dp))
            DotKitButton("Try again", onRetry)
        }
    }
}

/** A pill button in mono caps with room around the text: outlined, or [filled] white for the main action. */
@Composable
internal fun DotKitButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val c = LocalDot.current
    val alpha = if (enabled) 1f else 0.4f
    val ink = (if (filled) c.onLit else c.text).copy(alpha = alpha)
    Row(
        modifier.height(44.dp).clip(CircleShape)
            .let { if (filled) it.dotLit(CircleShape, alpha) else it.border(1.dp, c.outlineStrong, CircleShape) }
            .clickable(remember { MutableInteractionSource() }, null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(17.dp), tint = ink)
            Spacer(Modifier.width(8.dp))
        }
        MonoLabel(label, color = ink, style = DotType.labelSmall)
    }
}

/** A small outlined tag; [tone] colours both the border and the text. */
@Composable
internal fun DotKitTag(text: String, tone: Color = LocalDot.current.textSecondary, line: Color = LocalDot.current.outlineStrong) {
    Box(Modifier.clip(CircleShape).border(1.dp, line, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)) {
        MonoLabel(text, color = tone, style = DotType.labelSmall)
    }
}

/** A label on the left in mono, the value on the right, wrapping if it is long (e-mail, titles). */
@Composable
internal fun DotKitRow(label: String, value: String, valueColor: Color = LocalDot.current.text) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        MonoLabel(label, Modifier.padding(top = 2.dp, end = 14.dp), style = DotType.labelSmall)
        Text(
            value.ifBlank { "-" }, style = DotType.data, color = valueColor, textAlign = TextAlign.End,
            modifier = Modifier.weight(1f), maxLines = 3, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A mono section label with a little breathing room above it. */
@Composable
internal fun DotKitSection(text: String, modifier: Modifier = Modifier) {
    MonoLabel(text, modifier.padding(start = 6.dp, top = 8.dp))
}

package com.minimallabs.vsync.ui.dot

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * The Dot alert: a black outlined card on a dimmed screen. A mono ALL-CAPS label, the message, then one white pill
 * (the answer) and an outlined pill (the way out). [destructive] makes the answer red. [content] goes between the
 * message and the buttons (a picker, a field...). Pass `dismissLabel = null` for a single-button notice.
 */
@Composable
fun DotAlert(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    dismissLabel: String? = "Cancel",
    destructive: Boolean = false,
    confirmEnabled: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val c = LocalDot.current
    val shape = RoundedCornerShape(28.dp)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = true)) {
        Column(
            modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.outlineStrong, shape).padding(24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(if (destructive) c.accent else c.text))
                Spacer(Modifier.size(10.dp))
                MonoLabel(if (destructive) "Careful" else "Notice", color = if (destructive) c.accent else c.textSecondary, style = DotType.labelSmall)
            }
            Spacer(Modifier.height(14.dp))
            Text(title, style = DotType.cardTitle, color = c.text)
            if (text != null) {
                Spacer(Modifier.height(8.dp))
                Text(text, style = DotType.bodySmall, color = c.textSecondary)
            }
            if (content != null) {
                Spacer(Modifier.height(16.dp))
                content()
            }
            Spacer(Modifier.height(22.dp))
            DotDivider()
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (dismissLabel != null) DotPillButton(dismissLabel, Modifier.weight(1f), onClick = onDismiss)
                DotPillButton(
                    confirmLabel, Modifier.weight(1f), filled = true, enabled = confirmEnabled,
                    fill = if (destructive) c.accent else c.lit, ink = if (destructive) Color.White else c.onLit, onClick = onConfirm,
                )
            }
        }
    }
}

/** A pill button in mono caps: outlined by default, [filled] for the answer. */
@Composable
fun DotPillButton(
    label: String,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
    fill: Color = LocalDot.current.lit,
    ink: Color = LocalDot.current.onLit,
    onClick: () -> Unit,
) {
    val c = LocalDot.current
    val alpha = if (enabled) 1f else 0.35f
    Box(
        modifier.height(48.dp).clip(CircleShape)
            .then(if (filled && fill == c.lit) Modifier.dotLit(CircleShape, alpha) else if (filled) Modifier.background(fill.copy(alpha = alpha)) else Modifier.border(1.dp, c.outlineStrong, CircleShape))
            .clickable(remember { MutableInteractionSource() }, null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        MonoLabel(label, color = if (filled) ink.copy(alpha = alpha) else c.text.copy(alpha = alpha), style = DotType.label, maxLines = 1)
    }
}

/** A bottom sheet in the Dot look: black, outlined top edge, big radius and a short row of dots as the handle. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DotSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalDot.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        contentColor = c.text,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = {
            Row(Modifier.padding(top = 14.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(3) { Box(Modifier.size(4.dp).clip(CircleShape).background(c.outlineStrong)) }
            }
        },
        content = content,
    )
}

/** The toast: a small black pill with a lit dot and the message in mono. Used as the content of the app's SnackbarHost. */
@Composable
fun DotToast(data: SnackbarData, modifier: Modifier = Modifier) {
    val c = LocalDot.current
    Row(
        modifier.clip(CircleShape).dotLit(CircleShape).padding(start = 18.dp, end = 22.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(c.accent))
        Spacer(Modifier.size(12.dp))
        Text(data.visuals.message, style = DotType.bodySmall, color = c.onLit, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Start)
    }
}

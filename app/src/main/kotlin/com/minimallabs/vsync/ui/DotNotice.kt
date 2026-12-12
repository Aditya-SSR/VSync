package com.minimallabs.vsync.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import com.composables.icons.lucide.CloudOff
import com.composables.icons.lucide.WifiOff
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.dotLit
import com.minimallabs.vsync.ui.dot.onLit
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked
import com.composables.icons.lucide.Lucide as LucideSet

private val NoticeWifiOff by lazy { LucideSet.WifiOff.restroked(1.4f) }
private val NoticeCloudOff by lazy { LucideSet.CloudOff.restroked(1.4f) }

/**
 * The Dot alert card: an outlined card, a round outlined icon, a mono tag, a short title, one plain
 * sentence and (optionally) one outlined action. Red only when something is actually wrong ([NoticeKind.Problem]).
 */
@Composable
internal fun DotNotice(
    title: String,
    message: String?,
    kind: NoticeKind,
    modifier: Modifier,
    action: String?,
    onAction: (() -> Unit)?,
) {
    val c = LocalDot.current
    val problem = kind == NoticeKind.Problem
    val glyph = when (kind) {
        NoticeKind.Offline -> NoticeWifiOff
        NoticeKind.Problem -> NoticeCloudOff
        NoticeKind.Heads -> DotIcons.Clock
        NoticeKind.Info -> DotIcons.About
    }
    val tag = when (kind) {
        NoticeKind.Offline -> "Offline"
        NoticeKind.Problem -> "Error"
        NoticeKind.Heads -> "Heads up"
        NoticeKind.Info -> "Info"
    }
    DotCard(modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).border(1.dp, if (problem) c.accent else c.outlineStrong, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(glyph, null, Modifier.size(22.dp), tint = if (problem) c.accent else c.text) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                MonoLabel(tag, color = if (problem) c.accent else c.textSecondary, style = DotType.labelSmall)
                Spacer(Modifier.height(4.dp))
                Text(title, style = DotType.cardTitle, color = c.text)
                if (message != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(message, style = DotType.bodySmall, color = c.textSecondary)
                }
            }
        }
        if (action != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.clip(CircleShape).dotLit(CircleShape).clickable(onClick = onAction)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (problem) {
                    Icon(DotIcons.Sync, null, Modifier.size(16.dp), tint = c.onLit)
                    Spacer(Modifier.width(8.dp))
                }
                MonoLabel(action, color = c.onLit, style = DotType.label)
            }
        }
    }
}

/** The "You're offline" pill: a small outlined pill with a red dot and one mono line. */
@Composable
internal fun DotOfflinePill() {
    val c = LocalDot.current
    Row(
        Modifier.clip(CircleShape).background(c.surface).border(1.dp, c.outlineStrong, CircleShape)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(NoticeWifiOff, null, Modifier.size(16.dp), tint = c.accent)
        Spacer(Modifier.width(10.dp))
        MonoLabel("You're offline · saved data", color = c.text, style = DotType.labelSmall)
    }
}

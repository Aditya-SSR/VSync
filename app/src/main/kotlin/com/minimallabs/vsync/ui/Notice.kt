package com.minimallabs.vsync.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.core.Connectivity
import kotlinx.coroutines.delay

/** What a [Notice] is about; it picks the colours, the shape of the icon tile and the icon. */
enum class NoticeKind { Offline, Problem, Heads, Info }

/**
 * A Pixel-style alert card: a tonal rounded card, an icon on a soft blob, a short title, one plain
 * sentence and (optionally) one action. Used for "no internet", "VTOP is down" and "upload next month's menu".
 */
@Composable
fun Notice(
    title: String,
    message: String? = null,
    kind: NoticeKind = NoticeKind.Info,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    if (com.minimallabs.vsync.core.App.prefs.uiStyle == "dot") {
        DotNotice(title, message, kind, modifier, action, onAction)
        return
    }
    val st = LocalStatus.current
    val scheme = MaterialTheme.colorScheme
    val (container, tint, blob) = when (kind) {
        NoticeKind.Offline -> Triple(scheme.secondaryContainer, scheme.onSecondaryContainer, Blob.Cookie)
        NoticeKind.Problem -> Triple(st.dangerContainer, st.danger, Blob.Sunny)
        NoticeKind.Heads -> Triple(st.warningContainer, st.warning, Blob.Flower)
        NoticeKind.Info -> Triple(scheme.tertiaryContainer, scheme.onTertiaryContainer, Blob.Cookie6)
    }
    val glyph = icon ?: when (kind) {
        NoticeKind.Offline -> Icons.Rounded.WifiOff
        NoticeKind.Problem -> Icons.Rounded.CloudOff
        NoticeKind.Heads -> Icons.Rounded.EventRepeat
        NoticeKind.Info -> Icons.Rounded.ErrorOutline
    }
    Column(modifier.fillMaxWidth().clip(CardShape).background(container).padding(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShapeTile(blob, size = 48.dp, container = tint.copy(alpha = 0.14f)) { Icon(glyph, null, Modifier.size(24.dp), tint = tint) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = tint)
                if (message != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(message, style = MaterialTheme.typography.bodyMedium, color = tint.copy(alpha = 0.82f))
                }
            }
        }
        if (action != null && onAction != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                action, style = MaterialTheme.typography.labelLarge, color = container,
                modifier = Modifier.clip(CircleShape).background(tint).softClickable(onAction).padding(horizontal = 18.dp, vertical = 9.dp),
            )
        }
    }
}

/**
 * The message VTOP or the network gave us, as a [Notice]. Works from the text because that is what
 * every screen already holds; "No internet" gets its own look, VTOP trouble another.
 */
@Composable
fun ErrorNotice(message: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    val m = message.lowercase()
    val (kind, title) = when {
        "no internet" in m || "too slow or unstable" in m -> NoticeKind.Offline to "You're offline"
        "vtop" in m && ("down" in m || "busy" in m || "slow" in m || "isn't reachable" in m || "maintenance" in m || "problems" in m || "not serving" in m) ->
            NoticeKind.Problem to "VTOP isn't answering"
        "session" in m -> NoticeKind.Heads to "Signing in again"
        "password" in m || "credentials" in m -> NoticeKind.Problem to "Sign-in failed"
        else -> NoticeKind.Problem to "Couldn't load this"
    }
    // The long explanations start with the same words as the title; show the part the student can act on.
    Notice(title, message, kind, modifier, action = if (onRetry != null) "Try again" else null, onAction = onRetry,
        icon = if (onRetry != null && kind == NoticeKind.Problem) Icons.Rounded.Refresh else null)
}

/**
 * A pill that drops from the top and says "You're offline" for a few seconds, only when the student opens the app
 * without a connection or asks for a refresh (pull down, or a refresh button). It never stays on screen.
 */
@Composable
fun ConnectionBanner(modifier: Modifier = Modifier) {
    var show by remember { mutableStateOf(false) }
    val nudges = Connectivity.nudges
    LaunchedEffect(nudges) {
        // The first pass is "entering": speak once if the phone starts offline.
        if (nudges == 0 && Connectivity.online) return@LaunchedEffect
        show = true; delay(3200); show = false
    }
    Box(modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp), Alignment.TopCenter) {
        AnimatedVisibility(show, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            val scheme = MaterialTheme.colorScheme
            if (com.minimallabs.vsync.core.App.prefs.uiStyle == "dot") DotOfflinePill() else Row(
                Modifier.clip(CircleShape).background(scheme.inverseSurface).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.WifiOff, null, Modifier.size(18.dp), tint = scheme.inverseOnSurface)
                Spacer(Modifier.width(8.dp))
                Text("You're offline. Showing saved data", style = MaterialTheme.typography.labelLarge, color = scheme.inverseOnSurface)
            }
        }
    }
}

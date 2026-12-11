package com.minimallabs.vsync.feature.webview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.minimallabs.vsync.feature.outing.DotRingSpinner
import com.minimallabs.vsync.ui.dot.DotBar
import com.minimallabs.vsync.ui.dot.DotChip
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked

// The chrome around the VTOP web view in the Dot style. The web content itself is untouched.

private val WebCloseIcon by lazy { Lucide.X.restroked(1.4f) }

@Composable
private fun DotWebRoundButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    val c = LocalDot.current
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(c.surface).border(1.dp, c.outline, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Close on the left, the address in mono in the middle, reload on the right. */
@Composable
internal fun DotWebHeader(url: String, onClose: () -> Unit, onRefresh: () -> Unit) {
    val c = LocalDot.current
    Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        DotWebRoundButton(onClose) { Icon(WebCloseIcon, "Close", Modifier.size(22.dp), tint = c.text) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            MonoLabel("VTOP", color = c.textTertiary, style = DotType.labelSmall)
            Text(
                url.removePrefix("https://").ifBlank { "vtop.vitap.ac.in" },
                style = DotType.data, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(14.dp))
        DotWebRoundButton(onRefresh) { Icon(DotIcons.Sync, "Refresh", Modifier.size(22.dp), tint = c.text) }
    }
}

/** A thin bar of dots under the header while a page loads. */
@Composable
internal fun DotWebProgress(progress: Int) {
    DotBar(progress / 100f, Modifier.padding(horizontal = 20.dp), segments = 40, height = 3.dp)
}

/** Shown while the scraper's session is handed to the web view. */
@Composable
internal fun DotWebLoading() {
    val c = LocalDot.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DotRingSpinner(Modifier.width(120.dp), 72.dp)
            MonoLabel("Signing in to VTOP...", color = c.textSecondary, style = DotType.labelSmall)
        }
    }
}

/** The page could not be opened: what happened, and a way to try again. */
@Composable
internal fun DotWebError(message: String?, onRetry: () -> Unit) {
    val c = LocalDot.current
    Box(Modifier.fillMaxSize().padding(horizontal = 32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MonoLabel("Error", color = c.accent, style = DotType.labelSmall)
            Text("Couldn't open VTOP", style = DotType.cardTitle, color = c.text, textAlign = TextAlign.Center)
            if (message != null) Text(message, style = DotType.bodySmall, color = c.textSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            DotChip("Try again", icon = DotIcons.Sync, onClick = onRetry)
        }
    }
}

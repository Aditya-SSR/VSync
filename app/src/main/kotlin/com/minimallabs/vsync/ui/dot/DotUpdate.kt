package com.minimallabs.vsync.ui.dot

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.BuildConfig
import com.minimallabs.vsync.core.AppUpdates
import com.minimallabs.vsync.ui.rememberActivity
import kotlinx.coroutines.delay

/**
 * "Update to continue" in the Dot style: black, one red status line, a dotted ring that fills and empties around an arrow,
 * the version change in mono caps, and a single white pill. Covers every page and swallows touches and Back.
 */
@Composable
fun DotUpdateScreen() {
    val c = LocalDot.current
    val activity = rememberActivity()
    BackHandler(true) {}
    var fill by remember { mutableFloatStateOf(0.15f) }
    LaunchedEffect(Unit) { while (true) { fill = 1f; delay(2600); fill = 0.15f; delay(1600) } }
    Box(Modifier.fillMaxSize().background(c.bg).pointerInput(Unit) {}) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 24.dp)) {
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(c.accent))
                MonoLabel("Update required", color = c.accent, style = DotType.labelSmall)
            }
            Spacer(Modifier.height(14.dp))
            Text("UPDATE", style = DotType.title.copy(fontSize = 56.sp, lineHeight = 60.sp), color = c.text, maxLines = 1)
            Spacer(Modifier.height(8.dp))
            MonoLabel("To continue using V-Sync", color = c.textSecondary)
            Spacer(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                DotRing(fill, size = 220.dp, dots = 64, threshold = null) {
                    Icon(DotIcons.Update, null, Modifier.size(64.dp), tint = c.text)
                }
            }
            Spacer(Modifier.height(28.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                MonoLabel(BuildConfig.VERSION_NAME, color = c.textTertiary)
                AppUpdates.latest?.let { latest ->
                    MonoLabel("   →   ", color = c.textTertiary)
                    MonoLabel(latest, color = c.text)
                }
            }
            Spacer(Modifier.weight(1f))
            DotPillButton("Update now", Modifier.fillMaxWidth(), filled = true) { activity?.let { AppUpdates.start(it) } }
        }
    }
}

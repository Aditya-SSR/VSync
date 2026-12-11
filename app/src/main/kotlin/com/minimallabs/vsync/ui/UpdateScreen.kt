package com.minimallabs.vsync.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.BuildConfig
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.AppUpdates
import com.minimallabs.vsync.ui.dot.DotUpdateScreen

/** The activity behind a Compose context, for the Play update flow. */
@Composable
fun rememberActivity(): Activity? {
    var ctx: Context = LocalContext.current
    while (ctx is ContextWrapper) { if (ctx is Activity) return ctx; ctx = ctx.baseContext }
    return null
}

/**
 * "Update to continue using V-Sync": a full-screen stop shown while a newer version is out. It covers every page, swallows
 * touches and the back button, and has one button. Pixel look here; the Dot look is [DotUpdateScreen].
 */
@Composable
fun UpdateScreen() {
    if (App.prefs.uiStyle == "dot") { DotUpdateScreen(); return }
    val scheme = MaterialTheme.colorScheme
    val activity = rememberActivity()
    BackHandler(true) {}
    Box(Modifier.fillMaxSize().background(scheme.background).pointerInput(Unit) {}) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            BreathingBlob(Blob.Cookie, Blob.Sunny, size = 168.dp, container = scheme.primaryContainer) {
                Icon(Icons.Rounded.SystemUpdate, null, Modifier.size(68.dp), tint = scheme.onPrimaryContainer)
            }
            Spacer(Modifier.height(32.dp))
            Text("Update to continue", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text(
                "A new version of V-Sync is out. Update it to keep your attendance, timetable and marks in sync.",
                style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(26.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = CircleShape, color = scheme.surfaceContainerHigh) {
                    Text(BuildConfig.VERSION_NAME, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                }
                AppUpdates.latest?.let { latest ->
                    Icon(Icons.Rounded.ArrowForward, null, Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
                    Surface(shape = CircleShape, color = scheme.primaryContainer) {
                        Text(latest, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge, color = scheme.onPrimaryContainer)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { activity?.let { AppUpdates.start(it) } },
                Modifier.fillMaxWidth().height(64.dp),
            ) {
                Icon(Icons.Rounded.SystemUpdate, null, Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text("Update now", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

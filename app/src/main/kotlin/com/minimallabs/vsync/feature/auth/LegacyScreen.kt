package com.minimallabs.vsync.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.ui.Blob
import com.minimallabs.vsync.ui.BreathingBlob
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.ErrorNotice
import com.minimallabs.vsync.ui.GlassRoot
import com.minimallabs.vsync.ui.Logo
import com.minimallabs.vsync.ui.TextAction

/** Shown once, on the first launch after updating from the Flutter app: the saved login is used to bring the data over. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LegacyScreen() {
    if (com.minimallabs.vsync.core.App.prefs.uiStyle == "dot") { DotLegacyScreen(); return }
    val context = LocalContext.current
    LaunchedEffect(Unit) { LegacyImport.start(context) }
    GlassRoot {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BreathingBlob(Blob.Cookie, Blob.Sunny, size = 104.dp, container = MaterialTheme.colorScheme.primaryContainer) {
                Logo(50.dp, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.height(22.dp))
            Text("Welcome to the new VSync", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Detail("Bringing your account, mess menu and Gmail OTP setup across from the old app.", center = true)
            Spacer(Modifier.height(24.dp))
            if (LegacyImport.stage == LegacyImport.Stage.Failed) {
                LegacyImport.error?.let { ErrorNotice(it, Modifier.fillMaxWidth(), onRetry = { LegacyImport.start(context) }) }
                Spacer(Modifier.height(8.dp))
                TextAction("Sign in myself instead") { LegacyImport.skip(context) }
            } else {
                Box(contentAlignment = Alignment.Center) { LoadingIndicator(Modifier.size(56.dp)) }
                Spacer(Modifier.height(10.dp))
                Detail("Signing in and getting your data from VTOP...", center = true)
            }
        }
    }
}

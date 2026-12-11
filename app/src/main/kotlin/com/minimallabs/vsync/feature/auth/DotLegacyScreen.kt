package com.minimallabs.vsync.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.ui.Logo
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel

/**
 * The "bringing your account over from the old app" screen in the Dot style: a ring of dots circling the mark while
 * it works, the dot-matrix wordmark, and a red-outlined notice with retry if it fails. Same actions as [LegacyScreen].
 */
@Composable
internal fun DotLegacyScreen() {
    val d = LocalDot.current
    val context = LocalContext.current
    LaunchedEffect(Unit) { LegacyImport.start(context) }
    DotAuthRoot {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val failed = LegacyImport.stage == LegacyImport.Stage.Failed
            if (failed) {
                DotRing(1f, size = 150.dp, dots = 40, threshold = null, danger = true) { Logo(56.dp, color = d.text) }
            } else {
                DotAuthSpinner(150.dp, dots = 28) { Logo(56.dp, color = d.text) }
            }
            Spacer(Modifier.height(36.dp))
            MonoLabel("Welcome to the new", color = d.textSecondary, style = DotType.labelSmall)
            Spacer(Modifier.height(14.dp))
            DotAuthWordmark(Modifier.fillMaxWidth(0.74f))
            Spacer(Modifier.height(24.dp))
            Text(
                "Bringing your account, mess menu and Gmail OTP setup across from the old app.",
                style = DotType.bodySmall, color = d.textSecondary, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            if (failed) {
                LegacyImport.error?.let { DotAuthError(it, Modifier.fillMaxWidth(), onRetry = { LegacyImport.start(context) }) }
                Spacer(Modifier.height(8.dp))
                DotAuthLink("Sign in myself instead") { LegacyImport.skip(context) }
            } else {
                Text("Signing in and getting your data from VTOP...", style = DotType.bodySmall, color = d.textTertiary, textAlign = TextAlign.Center)
            }
        }
    }
}

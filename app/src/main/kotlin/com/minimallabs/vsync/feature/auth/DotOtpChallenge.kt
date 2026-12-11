package com.minimallabs.vsync.feature.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.ui.dot.DotAlert
import com.minimallabs.vsync.ui.dot.DotBar
import com.minimallabs.vsync.ui.dot.DotFont
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotTime
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel

// The Dot look of the OTP prompt, the island, and the sign-in failure alert. State comes from OtpPrompt exactly as
// in the Pixel versions in AuthUi.kt; only the presentation differs.

private fun dotOtpMinutes(total: Int) = "%02d".format(total / 60)
private fun dotOtpSeconds(total: Int) = "%02d".format(total % 60)

/** The time left in dot-matrix digits, or a red "expired". */
@Composable
private fun DotOtpTimeLeft(seconds: Int, style: TextStyle = DotType.stat, color: Color = LocalDot.current.text) {
    if (seconds > 0) DotTime(dotOtpMinutes(seconds), dotOtpSeconds(seconds), style = style, color = color)
    else MonoLabel("Expired", color = LocalDot.current.accent, style = DotType.label)
}

/** One roomy field for the code: letters (both cases), digits and symbols, in a mono face so l, I and 1 differ. */
@Composable
private fun DotOtpCodeField(code: String, enabled: Boolean, onChange: (String) -> Unit, onDone: () -> Unit) {
    val d = LocalDot.current
    BasicTextField(
        code, { v -> onChange(v.filter { !it.isWhitespace() }.take(OTP_MAX_LENGTH)) }, enabled = enabled, singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password, capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        textStyle = TextStyle(
            color = d.text, fontFamily = DotFont.label, fontSize = 24.sp, letterSpacing = 3.sp, textAlign = TextAlign.Center,
        ),
        cursorBrush = SolidColor(d.text),
        modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.SmsOtpCode },
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().height(68.dp).clip(CircleShape).background(d.bg)
                    .border(if (code.isEmpty()) 1.dp else 1.5.dp, if (code.isEmpty()) d.outlineStrong else d.text, CircleShape)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (code.isEmpty()) MonoLabel("Type or paste the code", color = d.textTertiary, style = DotType.label)
                inner()
            }
        },
    )
}

// ------------------------------------------------------------------ the sheet

@Composable
internal fun DotOtpOverlay() {
    val c = OtpPrompt.state
    if (!c.isActive) return
    // Collapsed: nothing floats here. The island at the top shows the time left, and tapping it brings this sheet back.
    if (c.minimized) return
    val d = LocalDot.current
    var code by remember { mutableStateOf("") }
    val shape = RoundedCornerShape(32.dp)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { OtpPrompt.minimize() }
            .imePadding().navigationBarsPadding().padding(12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth().clip(shape).background(d.surface).border(1.dp, d.outlineStrong, shape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // A short row of dots as the handle.
            Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(3) { Box(Modifier.size(4.dp).clip(CircleShape).background(d.outlineStrong)) }
            }
            if (c.isSucceeded) {
                Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    DotRing(1f, size = 96.dp, dots = 36, threshold = null) {
                        Icon(DotAuthIcons.Check, null, Modifier.size(36.dp), tint = d.text)
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("OTP fetched successfully", style = DotType.cardTitle, color = d.text)
                    Spacer(Modifier.height(4.dp))
                    MonoLabel("Signing you in", color = d.textSecondary, style = DotType.labelSmall)
                }
            } else {
                // Auto-fetch on: the student only watches. The field appears only if it fails (or is off).
                val autoOn = remember { GmailOtpStore.isReady() }
                val fetching = autoOn && c.remainingSeconds > 0 &&
                    (c.autoPhase == null || c.autoPhase == OtpAutoPhase.Fetching || c.autoPhase == OtpAutoPhase.Verifying)
                AnimatedContent(fetching, label = "dot-otp-mode", transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(140)) }) { auto ->
                    if (auto) DotOtpFetchingPanel(c) else DotOtpEntryPanel(c, code) { code = it }
                }
                DotAuthLink("Cancel sign-in", Modifier.align(Alignment.CenterHorizontally)) { OtpPrompt.cancel() }
            }
        }
    }
}

@Composable
private fun DotOtpEntryPanel(c: OtpChallenge, code: String, onCode: (String) -> Unit) {
    val d = LocalDot.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                MonoLabel(
                    if (c.autoPhase == OtpAutoPhase.Failed) "Auto-read failed" else "One-time code",
                    color = if (c.autoPhase == OtpAutoPhase.Failed) d.accent else d.textSecondary, style = DotType.labelSmall,
                )
                Spacer(Modifier.height(6.dp))
                Text("Enter the code", style = DotType.cardTitle, color = d.text)
                Spacer(Modifier.height(4.dp))
                Text(
                    when {
                        c.autoPhase == OtpAutoPhase.Failed -> (c.autoStatus ?: "Could not fetch the code automatically.") + " Type the code from your email."
                        else -> c.message.ifBlank { "Enter the OTP sent to your registered email." }
                    },
                    style = DotType.bodySmall, color = d.textSecondary,
                )
            }
            Spacer(Modifier.width(12.dp))
            DotAuthIconButton(DotAuthIcons.ChevronDown, "Minimise") { OtpPrompt.minimize() }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            DotOtpTimeLeft(c.remainingSeconds)
            if (c.remainingSeconds > 0) {
                Spacer(Modifier.width(12.dp))
                MonoLabel("left", color = d.textTertiary, style = DotType.labelSmall)
            }
        }
        DotOtpCodeField(code, !c.isBusy, onCode) { OtpPrompt.submit(code) }
        c.errorMessage?.let { DotAuthError(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DotAuthOutlineButton(
                if (c.remainingSeconds > 0) "Resend ${OtpChallenge.formatSeconds(c.remainingSeconds)}" else "Resend",
                Modifier.weight(1f), enabled = c.canResend,
            ) { OtpPrompt.resend() }
            DotAuthButton(
                "Verify", Modifier.weight(1f), enabled = code.length >= OTP_MIN_LENGTH, busy = c.activity == OtpActivity.Submitting,
            ) { OtpPrompt.submit(code) }
        }
    }
}

/** "We are reading your OTP": a spinning ring of dots, the time left in dot-matrix digits and a dotted bar. No typing. */
@Composable
private fun DotOtpFetchingPanel(c: OtpChallenge) {
    val d = LocalDot.current
    val verifying = c.autoPhase == OtpAutoPhase.Verifying || c.activity == OtpActivity.Submitting
    Column(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth()) {
            DotAuthIconButton(DotAuthIcons.ChevronDown, "Minimise", Modifier.align(Alignment.TopEnd)) { OtpPrompt.minimize() }
            DotAuthSpinner(112.dp, Modifier.align(Alignment.Center)) {
                Icon(DotIcons.Mail, null, Modifier.size(34.dp), tint = d.text)
            }
        }
        Spacer(Modifier.height(18.dp))
        MonoLabel(if (verifying) "Verifying" else "Fetching OTP", color = d.textSecondary, style = DotType.labelSmall)
        Spacer(Modifier.height(6.dp))
        Text(
            if (verifying) "Got it. Signing you in" else "Fetching your OTP",
            style = DotType.cardTitle, color = d.text, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (verifying) "Entering the code for you." else "Reading the code VTOP just emailed you, from your Gmail. You do not need to type anything.",
            style = DotType.bodySmall, color = d.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 12.dp),
        )
        Spacer(Modifier.height(20.dp))
        DotOtpTimeLeft(c.remainingSeconds)
        Spacer(Modifier.height(14.dp))
        DotBar(c.remainingSeconds.toFloat() / OTP_WINDOW_SECONDS, Modifier.fillMaxWidth(0.7f), segments = 24)
        Spacer(Modifier.height(10.dp))
        MonoLabel("Waiting up to ${OtpChallenge.formatSeconds(c.remainingSeconds)}", color = d.textTertiary, style = DotType.labelSmall)
        c.errorMessage?.let { Spacer(Modifier.height(12.dp)); DotAuthError(it) }
    }
}

// ------------------------------------------------------------------ the island

/**
 * The island in the Dot look: a pure black pill with a hairline outline. Same states and animation as the Pixel
 * island (pill -> expanded card, "Enter OTP" waiting pill, tick on success). Red only for expired.
 */
@Composable
internal fun DotOtpIsland(modifier: Modifier = Modifier) {
    val c = OtpPrompt.state
    val d = LocalDot.current
    val working = c.isActive && c.minimized && (c.autoPhase == null || c.autoPhase == OtpAutoPhase.Fetching || c.autoPhase == OtpAutoPhase.Verifying)
    // Collapsed but not being read from Gmail (failed, off, expired): the island just says "Enter OTP" and the time left.
    val waiting = c.isActive && c.minimized && !working
    var done by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(OtpPrompt.autoDoneAt) {
        if (OtpPrompt.autoDoneAt > 0L) { open = false; done = true; kotlinx.coroutines.delay(2600); done = false }
    }
    LaunchedEffect(working) { if (!working) open = false }
    val verifying = c.autoPhase == OtpAutoPhase.Verifying || c.activity == OtpActivity.Submitting
    val shape = RoundedCornerShape(28.dp)
    val mode = when { waiting -> 3; !working -> 2; open -> 1; else -> 0 }
    val ink = Color.White
    val soft = Color.White.copy(alpha = 0.6f)
    androidx.compose.animation.AnimatedVisibility(
        working || waiting || done, modifier,
        enter = androidx.compose.animation.slideInVertically(tween(320)) { -it } + androidx.compose.animation.scaleIn(tween(320), initialScale = 0.6f) + fadeIn(tween(200)),
        exit = androidx.compose.animation.slideOutVertically(tween(240)) { -it } + androidx.compose.animation.scaleOut(tween(240), targetScale = 0.6f) + fadeOut(tween(160)),
    ) {
        Box(
            Modifier
                .animateContentSize(spring(dampingRatio = 0.75f, stiffness = 380f))
                .then(if (mode == 1) Modifier.fillMaxWidth() else Modifier)
                .clip(shape).background(Color.Black).border(1.dp, Color.White.copy(alpha = 0.22f), shape)
                .then(if (working) Modifier.clickable { open = !open } else if (waiting) Modifier.clickable { OtpPrompt.reopen() } else Modifier),
        ) {
            when (mode) {
                3 -> Row(Modifier.padding(start = 16.dp, end = 18.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(DotIcons.Key, null, Modifier.size(18.dp), tint = ink)
                    Spacer(Modifier.width(10.dp))
                    MonoLabel("Enter OTP", color = ink, style = DotType.label)
                    Spacer(Modifier.width(10.dp))
                    if (c.remainingSeconds > 0) MonoLabel(OtpChallenge.formatSeconds(c.remainingSeconds), color = soft, style = DotType.labelSmall)
                    else MonoLabel("Expired", color = d.accent, style = DotType.labelSmall)
                }
                2 -> Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(DotAuthIcons.Check, null, Modifier.size(18.dp), tint = ink)
                    Spacer(Modifier.width(10.dp))
                    MonoLabel("OTP filled in", color = ink, style = DotType.label)
                }
                0 -> Row(Modifier.padding(start = 18.dp, end = 18.dp, top = 13.dp, bottom = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    DotAuthPulse(color = ink, diameter = 9.dp)
                    Spacer(Modifier.width(12.dp))
                    MonoLabel(if (verifying) "Verifying" else "Fetching OTP", color = ink, style = DotType.label)
                    if (!verifying && c.remainingSeconds > 0) {
                        Spacer(Modifier.width(10.dp))
                        MonoLabel(OtpChallenge.formatSeconds(c.remainingSeconds), color = soft, style = DotType.labelSmall)
                    }
                }
                else -> Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DotAuthSpinner(44.dp, color = ink, offColor = Color.White.copy(alpha = 0.18f), dots = 16)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            MonoLabel(if (verifying) "Verifying" else "Fetching OTP", color = ink, style = DotType.label)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                if (verifying) "Entering the code for you." else "Reading the code VTOP emailed you. Nothing to type.",
                                style = DotType.bodySmall, color = soft,
                            )
                        }
                        Icon(DotAuthIcons.ChevronUp, "Shrink", Modifier.size(22.dp), tint = soft)
                    }
                    Spacer(Modifier.height(14.dp))
                    DotOtpTimeLeft(c.remainingSeconds, DotType.title, ink)
                    Spacer(Modifier.height(12.dp))
                    DotBar(
                        c.remainingSeconds.toFloat() / OTP_WINDOW_SECONDS, Modifier.fillMaxWidth(), segments = 28,
                        litColor = ink, offColor = Color.White.copy(alpha = 0.16f),
                    )
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        MonoLabel("Waiting up to ${OtpChallenge.formatSeconds(c.remainingSeconds)}", Modifier.weight(1f), color = soft, style = DotType.labelSmall)
                        DotAuthLink("Cancel", color = ink) { OtpPrompt.cancel() }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ the failure alert

/** Shown when VTOP rejects the saved credentials (wrong password, account locked). */
@Composable
internal fun DotAuthFailureDialog() {
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { App.session.onAuthFailure.collect { message = it.ifBlank { "Invalid username or password." } } }
    val m = message ?: return
    DotAlert(
        title = "Sign-in failed", onDismiss = { message = null }, confirmLabel = "OK", onConfirm = { message = null },
        text = m, dismissLabel = null,
    )
}

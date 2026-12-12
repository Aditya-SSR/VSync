package com.minimallabs.vsync.feature.account

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.minimallabs.vsync.feature.auth.GmailOtpAccount
import com.minimallabs.vsync.feature.auth.GmailOtpReader
import com.minimallabs.vsync.feature.auth.GmailOtpStore
import com.minimallabs.vsync.feature.auth.ImapOtpMailbox
import com.minimallabs.vsync.feature.auth.OtpReaderException
import com.minimallabs.vsync.feature.outing.ConfirmDialog
import com.minimallabs.vsync.feature.outing.DotInputField
import com.minimallabs.vsync.ui.ErrorLine
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.dot.DotAlert
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotChip
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotGroup
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotPillButton
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotRow
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.onLit
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked
import com.minimallabs.vsync.ui.rememberTicks
import kotlinx.coroutines.launch

private val OtpLockIcon by lazy { Lucide.Lock.restroked(1.4f) }
private val OtpEyeIcon by lazy { Lucide.Eye.restroked(1.4f) }
private val OtpEyeOffIcon by lazy { Lucide.EyeOff.restroked(1.4f) }
private val OtpOpenIcon by lazy { Lucide.ExternalLink.restroked(1.4f) }
private val OtpCheckIcon by lazy { Lucide.Check.restroked(1.6f) }

private const val OTP_BLURB = "VSync reads the code VTOP emails you and enters it for you, on this phone, through your own Gmail."

/**
 * Automatic OTP in the Dot style. The same behaviour as [OtpAutofetchPage] (consent first, setup steps, Connect
 * tests the mailbox then saves, the switch, Check Gmail, Remove), drawn as: a state hero with a dot ring,
 * a "how it works" list, a dotted stepper with the fields in step 3, and a privacy card.
 */
@Composable
internal fun DotOtpPage() {
    val c = LocalDot.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ticks = rememberTicks()
    var account by remember { mutableStateOf(GmailOtpStore.read()) }
    var enabled by remember { mutableStateOf(GmailOtpStore.isEnabled()) }
    var agreed by remember { mutableStateOf(false) }
    fun go(url: String) = openUrl(context, url)
    var showConsent by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var appPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // message, isError
    var seq by remember { mutableIntStateOf(0) } // replays the tick on every new result
    var confirmRemove by remember { mutableStateOf(false) }

    fun check(acc: GmailOtpAccount, onOk: () -> Unit) {
        busy = true; status = null
        scope.launch {
            try {
                val seen = GmailOtpReader({ ImapOtpMailbox(acc.email, acc.appPassword) }).check()
                val wasNew = account == null
                onOk()
                status = (if (wasNew) "Connected. " else "Gmail works. ") + seenLine(seen) to false
                ticks.confirm()
            } catch (e: OtpReaderException) {
                status = "Could not connect to Gmail. ${e.userMessage}" to true
                ticks.reject()
            } catch (_: Throwable) {
                status = "Could not connect to Gmail." to true
                ticks.reject()
            } finally {
                seq++
                busy = false
            }
        }
    }

    Page("Automatic OTP", subtitle = "VTOP codes, from your Gmail") {
        val acc = account
        DotOtpHero(acc, enabled, busy)

        if (acc != null) {
            DotGroup {
                row {
                    DotRow(
                        "Read codes automatically", "Fills the OTP in when VTOP asks for it", DotIcons.Mail,
                        checked = enabled, onCheckedChange = { on -> ticks.toggle(on); GmailOtpStore.setEnabled(on); enabled = on },
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DotPillButton(if (busy) "Testing..." else "Check Gmail", Modifier.weight(1f), enabled = !busy) { check(acc) {} }
                DotPillButton("Remove Gmail", Modifier.weight(1f), filled = true, fill = c.accent, ink = Color.White) { confirmRemove = true }
            }
        } else if (!agreed) {
            DotPillButton("Review and set up", Modifier.fillMaxWidth(), filled = true) { showConsent = true }
            DotOtpHowItWorks()
        } else {
            // Set up, once: a dotted stepper; the fields are step 3.
            DotCard {
                DotOtpStep(1, "Turn on 2-Step Verification", "For the Google account that gets your VTOP emails", false,
                    action = "Open Google security", onAction = { go("https://myaccount.google.com/security") })
                DotOtpStep(2, "Create an app password", "Name it VSync. Google shows 16 letters in four groups of four.", false,
                    action = "Open app passwords", onAction = { go("https://myaccount.google.com/apppasswords") })
                DotOtpStep(3, "Paste both here", null, true) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        DotInputField(
                            "Gmail address", email, { email = it.trim() },
                            placeholder = "you@vitapstudent.ac.in", keyboardType = KeyboardType.Email, enabled = !busy,
                        )
                        DotInputField(
                            "App password", appPassword, { appPassword = it },
                            placeholder = "xxxx xxxx xxxx xxxx", keyboardType = KeyboardType.Password,
                            secret = !showPassword, enabled = !busy,
                            trailing = {
                                Box(
                                    Modifier.size(36.dp).clip(CircleShape).clickable { showPassword = !showPassword },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        if (showPassword) OtpEyeOffIcon else OtpEyeIcon, "Show or hide the app password",
                                        Modifier.size(20.dp), tint = c.textSecondary,
                                    )
                                }
                            },
                        )
                        Text("An app password is 16 letters, shown by Google in four groups of four.", style = DotType.bodySmall, color = c.textTertiary)
                        DotPillButton(if (busy) "Connecting..." else "Connect", Modifier.fillMaxWidth(), filled = true, enabled = !busy) {
                            val pw = GmailOtpStore.normalisePassword(appPassword)
                            when {
                                !GmailOtpStore.isValidEmail(email) -> { status = "Enter the Gmail address your VTOP codes are sent to." to true; seq++ }
                                pw == null -> { status = "An app password is 16 letters, shown by Google in four groups of four." to true; seq++ }
                                else -> {
                                    val a = GmailOtpAccount(email, pw)
                                    check(a) { GmailOtpStore.save(a); account = a; enabled = true; appPassword = "" }
                                }
                            }
                        }
                    }
                }
            }
            Text(
                "If Google says app passwords are not available for your account, your college has turned them off and this cannot be used.",
                style = DotType.bodySmall, color = c.textTertiary, modifier = Modifier.padding(horizontal = 6.dp),
            )
        }

        // The result of the last check: a lit ring with a tick (replayed each time) for success, a red notice for a failure.
        status?.let { (msg, isError) ->
            when {
                isError -> ErrorLine(msg)
                account != null -> DotCard(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        key(seq) {
                            DotRing(1f, size = 52.dp, dots = 18, threshold = null) {
                                Icon(OtpCheckIcon, null, Modifier.size(20.dp), tint = c.text)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(msg, style = DotType.bodySmall, color = c.text, modifier = Modifier.weight(1f))
                    }
                }
                else -> Text(msg, style = DotType.bodySmall, color = c.textSecondary, modifier = Modifier.padding(horizontal = 6.dp))
            }
        }

        DotOtpPrivacyCard()
    }

    if (showConsent) DotAlert(
        title = "Read your VTOP code from Gmail?",
        onDismiss = { showConsent = false },
        confirmLabel = "I agree",
        onConfirm = { showConsent = false; agreed = true },
        dismissLabel = "Not now",
        text = "To do this, VSync signs in to your Gmail account on this phone with an app password that you create, and reads the login code that VTOP emails you.",
    ) {
        // The prominent disclosure Google Play asks for, word for word as in the Pixel page.
        Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (point in listOf(
                "It only looks at email from noreply.sdc@vitap.ac.in, and only while VSync is waiting for a login code.",
                "It only reads. It never changes, marks, moves, deletes or sends any email.",
                "Your Gmail address and app password are stored encrypted on this phone (Android Keystore). They are used only to sign in to Gmail, and are never sent to VSync or to anyone else.",
                "Nothing from your mailbox leaves this phone, except the code VSync enters into VTOP for you.",
                "You can remove it here at any time, and revoke the app password in your Google account.",
            )) Row(verticalAlignment = Alignment.Top) {
                Box(Modifier.padding(top = 8.dp).size(5.dp).clip(CircleShape).border(1.dp, c.textSecondary, CircleShape))
                Spacer(Modifier.width(12.dp))
                Text(point, style = DotType.bodySmall, color = c.text, modifier = Modifier.weight(1f))
            }
        }
    }

    if (confirmRemove) ConfirmDialog("Remove Gmail?", { confirmRemove = false }, "Remove",
        "VSync forgets the app password and stops reading your mail. You can set it up again later.") {
        GmailOtpStore.clear(); account = null; enabled = false; agreed = false
        status = "Removed. VSync no longer reads your Gmail." to false
        seq++
    }
}

// ---------------------------------------------------------------- pieces

/** The state at a glance: a ring of dots (full while codes are being read), the state in mono, the address. */
@Composable
private fun DotOtpHero(account: GmailOtpAccount?, enabled: Boolean, busy: Boolean) {
    val c = LocalDot.current
    val connected = account != null
    val live = connected && enabled && !busy
    val ink = if (live) c.onLit else c.text
    val sub = if (live) c.onLit.copy(alpha = 0.65f) else c.textSecondary
    val spin = rememberInfiniteTransition(label = "otpSpin")
    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "a")
    DotCard(inverted = live) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DotRing(
                fraction = when { busy -> 0.28f; live -> 1f; else -> 0f },
                modifier = if (busy) Modifier.graphicsLayer { rotationZ = angle } else Modifier,
                size = 92.dp, dots = 32, threshold = null,
                litColor = ink, offColor = ink.copy(alpha = 0.2f),
            ) {
                if (!busy) Icon(DotIcons.Mail, null, Modifier.size(30.dp), tint = ink)
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                MonoLabel(
                    when { busy -> "Reading your mailbox..."; connected && enabled -> "Reading codes"; connected -> "Paused"; else -> "Not set up" },
                    color = sub, style = DotType.labelSmall,
                )
                Spacer(Modifier.height(6.dp))
                if (account != null) DotOtpFitLine(account.email, ink)
                else Text("Gmail not connected", style = DotType.cardTitle, color = ink)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            if (connected) OTP_BLURB
            else "Optional. It needs a Google app password, and VSync will ask you to review exactly what it can see before you enter anything.",
            style = DotType.bodySmall, color = sub,
        )
    }
}

/** One line that shrinks until it fits: an address never wraps mid-word. */
@Composable
private fun DotOtpFitLine(text: String, color: Color) {
    var size by remember(text) { mutableStateOf(18.sp) }
    Text(
        text, fontSize = size, color = color, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
        style = DotType.cardTitle,
        onTextLayout = { if (it.hasVisualOverflow && size.value > 8f) size = (size.value * 0.92f).sp },
    )
}

/** Three numbered lines that say what the feature does, before anything is set up. */
@Composable
private fun DotOtpHowItWorks() {
    val c = LocalDot.current
    val steps = listOf("Make an app password", "Paste it here", "Codes fill in by themselves")
    DotCard {
        MonoLabel("How it works", style = DotType.labelSmall)
        Spacer(Modifier.height(14.dp))
        steps.forEachIndexed { i, label ->
            if (i > 0) {
                Spacer(Modifier.height(12.dp))
                DotDivider()
                Spacer(Modifier.height(12.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}", style = DotType.title, color = c.text, modifier = Modifier.width(44.dp), maxLines = 1)
                Text(label, style = DotType.body, color = c.text, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** A step of the stepper: a numbered circle, a dotted rail down to the next step, then its text and content. */
@Composable
private fun DotOtpStep(
    number: Int,
    title: String,
    detail: String?,
    last: Boolean,
    action: String? = null,
    onAction: () -> Unit = {},
    content: (@Composable () -> Unit)? = null,
) {
    val c = LocalDot.current
    val rail = c.outlineStrong
    Row(
        Modifier.fillMaxWidth().drawBehind {
            if (!last) {
                val x = 18.dp.toPx()
                val r = 1.2.dp.toPx()
                var y = 46.dp.toPx()
                while (y < size.height - 8.dp.toPx()) {
                    drawCircle(rail, r, Offset(x, y))
                    y += 7.dp.toPx()
                }
            }
        },
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape), contentAlignment = Alignment.Center) {
            MonoLabel("$number", color = c.text, style = DotType.label)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).padding(bottom = if (last) 0.dp else 26.dp)) {
            Text(
                title, style = DotType.cardTitle.copy(fontSize = 17.sp, lineHeight = 22.sp), color = c.text,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (detail != null) {
                Spacer(Modifier.height(2.dp))
                Text(detail, style = DotType.bodySmall, color = c.textSecondary)
            }
            if (action != null) {
                Spacer(Modifier.height(12.dp))
                DotChip(action, icon = OtpOpenIcon, onClick = onAction)
            }
            if (content != null) {
                Spacer(Modifier.height(14.dp))
                content()
            }
        }
    }
}

/** Where the mail goes: nowhere. Shown in every state. */
@Composable
private fun DotOtpPrivacyCard() {
    val c = LocalDot.current
    DotCard {
        Row(verticalAlignment = Alignment.Top) {
            Box(Modifier.size(44.dp).clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape), contentAlignment = Alignment.Center) {
                Icon(OtpLockIcon, null, Modifier.size(22.dp), tint = c.text)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                MonoLabel("Privacy", style = DotType.labelSmall)
                Spacer(Modifier.height(4.dp))
                Text("Stays on this phone", style = DotType.cardTitle, color = c.text)
                Spacer(Modifier.height(6.dp))
                Text(
                    "It only reads email from noreply.sdc@vitap.ac.in, and only while VSync is waiting for a login code. " +
                        "It never changes, sends or deletes mail. Your address and app password are encrypted here and never sent anywhere.",
                    style = DotType.bodySmall, color = c.textSecondary,
                )
            }
        }
    }
}

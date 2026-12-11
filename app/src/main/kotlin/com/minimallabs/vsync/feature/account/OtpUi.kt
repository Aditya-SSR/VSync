package com.minimallabs.vsync.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.feature.auth.GmailOtpAccount
import com.minimallabs.vsync.feature.auth.GmailOtpReader
import com.minimallabs.vsync.feature.auth.GmailOtpStore
import com.minimallabs.vsync.feature.auth.ImapOtpMailbox
import com.minimallabs.vsync.feature.auth.MailboxSummary
import com.minimallabs.vsync.feature.auth.OtpReaderException
import com.minimallabs.vsync.feature.outing.ConfirmDialog
import com.minimallabs.vsync.ui.AnimatedTick
import com.minimallabs.vsync.ui.AppCard
import com.minimallabs.vsync.ui.Blob
import com.minimallabs.vsync.ui.BreathingBlob
import com.minimallabs.vsync.ui.CardShape
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.ErrorLine
import com.minimallabs.vsync.ui.IosSwitch
import com.minimallabs.vsync.ui.LocalStatus
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.Pill
import com.minimallabs.vsync.ui.PrimaryButton
import com.minimallabs.vsync.ui.SecondaryButton
import com.minimallabs.vsync.ui.ShapeTile
import com.minimallabs.vsync.ui.rememberTicks
import com.minimallabs.vsync.ui.softClickable
import com.minimallabs.vsync.ui.staggerIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What the last mailbox check found, in plain words. */
internal fun seenLine(s: MailboxSummary): String {
    if (s.count == 0) return "No email from VTOP in your Inbox in the last 30 days. The next code will be picked up when it arrives."
    val count = "${s.count} VTOP email${if (s.count == 1) "" else "s"} in your Inbox in the last 30 days"
    val latest = s.latest ?: return "Found $count."
    val at = Instant.ofEpochMilli(latest).atZone(ZoneId.systemDefault())
    return "Found $count. The newest arrived ${at.format(DateTimeFormatter.ofPattern("d MMM, h:mm a", Locale.ENGLISH))}."
}

/**
 * Automatic OTP, redesigned. Same behaviour as the old page (consent first, setup steps, Connect
 * tests the mailbox then saves, switch, Test, Remove), in the Pixel look: a state hero, a
 * "how it works" strip, a stepper with the fields in step 3, and a privacy card.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OtpAutofetchPage() {
    if (com.minimallabs.vsync.core.App.prefs.uiStyle == "dot") { DotOtpPage(); return }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ticks = rememberTicks()
    var account by remember { mutableStateOf(GmailOtpStore.read()) }
    var enabled by remember { mutableStateOf(GmailOtpStore.isEnabled()) }
    var agreed by remember { mutableStateOf(false) }
    // Setup links open only from a deliberate tap on their own button, never from the tap that said "I agree".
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

    Page("Automatic OTP", subtitle = "VSync reads the code VTOP emails you and enters it for you, on this phone, through your own Gmail.") {
        val acc = account
        Hero(acc, enabled, busy)

        if (acc != null) {
            // Connected: the switch, then Test and Remove.
            AppCard(Modifier.staggerIn(1, "otp"), padding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Read codes automatically", style = MaterialTheme.typography.bodyLarge)
                        Detail("Fills the OTP in when VTOP asks for it")
                    }
                    Spacer(Modifier.width(12.dp))
                    IosSwitch(enabled) { on -> ticks.toggle(on); GmailOtpStore.setEnabled(on); enabled = on }
                }
            }
            Row(Modifier.fillMaxWidth().staggerIn(2, "otp"), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(if (busy) "Testing..." else "Check Gmail", Modifier.weight(1f), enabled = !busy) { check(acc) {} }
                DangerButton("Remove Gmail", Modifier.weight(1f)) { confirmRemove = true }
            }
        } else if (!agreed) {
            PrimaryButton("Review and set up", Modifier.fillMaxWidth().staggerIn(1, "otp")) { showConsent = true }
            HowItWorks()
        } else {
            // Set up, once: a vertical stepper; the fields are step 3.
            AppCard(Modifier.staggerIn(1, "otp"), padding = PaddingValues(horizontal = 20.dp, vertical = 20.dp)) {
                Step(1, "Turn on 2-Step Verification", "For the Google account that gets your VTOP emails", false,
                    action = "Open Google security", onAction = { go("https://myaccount.google.com/security") })
                Step(2, "Create an app password", "Name it VSync. Google shows 16 letters in four groups of four.", false,
                    action = "Open app passwords", onAction = { go("https://myaccount.google.com/apppasswords") })
                Step(3, "Paste both here", null, true) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Gmail address", style = MaterialTheme.typography.labelLarge, color = LocalTones.current.secondaryLabel)
                        FilledField(email, { email = it.trim() }, "you@vitapstudent.ac.in", KeyboardType.Email, enabled = !busy)
                        Spacer(Modifier.height(6.dp))
                        Text("App password", style = MaterialTheme.typography.labelLarge, color = LocalTones.current.secondaryLabel)
                        FilledField(
                            appPassword, { appPassword = it }, "xxxx xxxx xxxx xxxx", KeyboardType.Password,
                            secret = !showPassword, enabled = !busy,
                            trailing = {
                                Icon(
                                    if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Show or hide the app password",
                                    Modifier.size(40.dp).clip(CircleShape).clickable { showPassword = !showPassword }.padding(9.dp),
                                    tint = LocalTones.current.secondaryLabel,
                                )
                            },
                        )
                        Detail("An app password is 16 letters, shown by Google in four groups of four.")
                        Spacer(Modifier.height(8.dp))
                        PrimaryButton("Connect", Modifier.fillMaxWidth(), busy = busy) {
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
            Detail(
                "If Google says app passwords are not available for your account, your college has turned them off and this cannot be used.",
                Modifier.padding(horizontal = 6.dp),
            )
        }

        // The result of the last check: a tick (replayed each time) for success, a red line for a failure.
        status?.let { (msg, isError) ->
            when {
                isError -> ErrorLine(msg)
                account != null -> AppCard(padding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        key(seq) {
                            AnimatedTick(
                                size = 56.dp,
                                container = LocalStatus.current.successContainer,
                                tint = LocalStatus.current.success,
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(msg, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                }
                else -> Detail(msg, Modifier.padding(horizontal = 6.dp))
            }
        }

        PrivacyCard()
    }

    if (showConsent) AlertDialog(
        onDismissRequest = {}, // must answer
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Read your VTOP code from Gmail?", style = MaterialTheme.typography.titleMedium) },
        text = {
            // The prominent disclosure Google Play asks for, word for word as in the Flutter app.
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("To do this, VSync signs in to your Gmail account on this phone with an app password that you create, and reads the login code that VTOP emails you.", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                for (point in listOf(
                    "It only looks at email from noreply.sdc@vitap.ac.in, and only while VSync is waiting for a login code.",
                    "It only reads. It never changes, marks, moves, deletes or sends any email.",
                    "Your Gmail address and app password are stored encrypted on this phone (Android Keystore). They are used only to sign in to Gmail, and are never sent to VSync or to anyone else.",
                    "Nothing from your mailbox leaves this phone, except the code VSync enters into VTOP for you.",
                    "You can remove it here at any time, and revoke the app password in your Google account.",
                )) Row(Modifier.padding(bottom = 8.dp)) {
                    Text("•  ", style = MaterialTheme.typography.bodyMedium)
                    Text(point, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = { TextButton(onClick = { showConsent = false; agreed = true }) { Text("I agree") } },
        dismissButton = { TextButton(onClick = { showConsent = false }) { Text("Not now") } },
    )

    if (confirmRemove) ConfirmDialog("Remove Gmail?", { confirmRemove = false }, "Remove",
        "VSync forgets the app password and stops reading your mail. You can set it up again later.") {
        GmailOtpStore.clear(); account = null; enabled = false; agreed = false
        status = "Removed. VSync no longer reads your Gmail." to false
        seq++
    }
}

// ---------------------------------------------------------------- pieces

/** The state at a glance: a breathing mail blob, the state, and the address on one line. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Hero(account: GmailOtpAccount?, enabled: Boolean, busy: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val connected = account != null
    val container = if (connected) scheme.primaryContainer else scheme.secondaryContainer
    val on = if (connected) scheme.onPrimaryContainer else scheme.onSecondaryContainer
    Row(
        Modifier.fillMaxWidth().staggerIn(0, "otp").clip(CardShape).background(container).padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BreathingBlob(Blob.Cookie, Blob.Sunny, size = 76.dp, container = on.copy(alpha = 0.14f)) {
            if (busy) LoadingIndicator(Modifier.size(36.dp), color = on)
            else Icon(Icons.Rounded.MarkEmailRead, null, Modifier.size(32.dp), tint = on)
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                when { busy -> "Reading your mailbox..."; connected -> "Connected"; else -> "Not set up" },
                style = MaterialTheme.typography.titleLarge, color = on,
            )
            Spacer(Modifier.height(2.dp))
            if (account != null) FitLine(account.email, on.copy(alpha = 0.8f))
            else Text("Optional. It needs a Google app password, and VSync will ask you to review exactly what it can see before you enter anything.", style = MaterialTheme.typography.bodyMedium, color = on.copy(alpha = 0.8f))
            if (connected) {
                Spacer(Modifier.height(8.dp))
                Pill(if (enabled) "READING CODES" else "PAUSED", color = on)
            }
        }
    }
}

/** One line that shrinks until it fits: an address never wraps mid-word. */
@Composable
private fun FitLine(text: String, color: Color) {
    var size by remember(text) { mutableStateOf(15.sp) }
    Text(
        text, fontSize = size, color = color, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
        style = MaterialTheme.typography.bodyMedium,
        onTextLayout = { if (it.hasVisualOverflow && size.value > 8f) size = (size.value * 0.92f).sp },
    )
}

/** Three numbered tiles that say what the feature does, before anything is set up. */
@Composable
private fun HowItWorks() {
    val scheme = MaterialTheme.colorScheme
    val steps = listOf("Make an app password" to Blob.Cookie, "Paste it here" to Blob.Clover, "Codes fill in by themselves" to Blob.Sunny)
    val tones = listOf(
        scheme.primaryContainer to scheme.onPrimaryContainer,
        scheme.tertiaryContainer to scheme.onTertiaryContainer,
        scheme.secondaryContainer to scheme.onSecondaryContainer,
    )
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        steps.forEachIndexed { i, (label, blob) ->
            val (bg, fg) = tones[i]
            Column(
                Modifier.weight(1f).fillMaxHeight().staggerIn(i + 2, "otp").clip(RoundedCornerShape(24.dp))
                    .background(scheme.surfaceContainer).padding(horizontal = 10.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ShapeTile(blob, size = 48.dp, container = bg) { Text("${i + 1}", style = MaterialTheme.typography.titleMedium, color = fg) }
                Spacer(Modifier.height(10.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = LocalTones.current.secondaryLabel, textAlign = TextAlign.Center)
            }
        }
    }
}

/** A step of the stepper: a numbered blob, a rail down to the next step, then its text and content. */
@Composable
private fun Step(
    number: Int,
    title: String,
    detail: String?,
    last: Boolean,
    action: String? = null,
    onAction: () -> Unit = {},
    content: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Column(Modifier.width(40.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            ShapeTile(Blob.Cookie6, size = 40.dp, container = scheme.primaryContainer) {
                Text("$number", style = MaterialTheme.typography.titleMedium, color = scheme.onPrimaryContainer)
            }
            if (!last) Box(Modifier.weight(1f).width(2.dp).padding(vertical = 4.dp).clip(CircleShape).background(scheme.outlineVariant))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).padding(bottom = if (last) 0.dp else 22.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            if (detail != null) Detail(detail)
            if (action != null) {
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.softClickable(onAction).clip(CircleShape).background(scheme.secondaryContainer)
                        .padding(start = 16.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(action, style = MaterialTheme.typography.labelLarge, color = scheme.onSecondaryContainer)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.OpenInNew, null, Modifier.size(16.dp), tint = scheme.onSecondaryContainer)
                }
            }
            if (content != null) {
                Spacer(Modifier.height(12.dp))
                content()
            }
        }
    }
}

/** A filled, rounded text field with no underline. */
@Composable
private fun FilledField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    keyboard: KeyboardType,
    secret: Boolean = false,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    TextField(
        value, onChange, Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
        placeholder = { Text(placeholder, color = LocalTones.current.tertiaryLabel) },
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        trailingIcon = trailing,
        shape = RoundedCornerShape(20.dp),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent, errorIndicatorColor = Color.Transparent,
            focusedContainerColor = scheme.surfaceContainerHigh, unfocusedContainerColor = scheme.surfaceContainerHigh,
            disabledContainerColor = scheme.surfaceContainerHigh,
        ),
    )
}

/** A tonal button in the danger colours (Remove Gmail). */
@Composable
private fun DangerButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val st = LocalStatus.current
    Box(
        modifier.height(56.dp).clip(RoundedCornerShape(28.dp)).background(st.dangerContainer)
            .clickable(onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.titleMedium, color = st.danger, maxLines = 1, softWrap = false) }
}

/** Where the mail goes: nowhere. Shown in every state. */
@Composable
private fun PrivacyCard() {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().staggerIn(5, "otp").clip(CardShape).background(scheme.tertiaryContainer.copy(alpha = 0.55f)).padding(18.dp),
        verticalAlignment = Alignment.Top,
    ) {
        ShapeTile(Blob.Gem, size = 48.dp, container = scheme.tertiaryContainer) {
            Icon(Icons.Rounded.Lock, null, Modifier.size(22.dp), tint = scheme.onTertiaryContainer)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("Stays on this phone", style = MaterialTheme.typography.titleMedium, color = scheme.onTertiaryContainer)
            Spacer(Modifier.height(4.dp))
            Text(
                "It only reads email from noreply.sdc@vitap.ac.in, and only while VSync is waiting for a login code. " +
                    "It never changes, sends or deletes mail. Your address and app password are encrypted here and never sent anywhere.",
                style = MaterialTheme.typography.bodyMedium, color = scheme.onTertiaryContainer.copy(alpha = 0.85f),
            )
        }
    }
}

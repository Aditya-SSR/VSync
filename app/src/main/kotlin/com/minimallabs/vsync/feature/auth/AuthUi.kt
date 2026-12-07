package com.minimallabs.vsync.feature.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.DemoMode
import com.minimallabs.vsync.core.Failures
import com.minimallabs.vsync.core.PRIVACY_POLICY_URL
import com.minimallabs.vsync.core.Semesters
import com.minimallabs.vsync.core.UserMessage
import com.minimallabs.vsync.data.AppJson
import com.minimallabs.vsync.data.Credentials
import com.minimallabs.vsync.data.SemesterData
import com.minimallabs.vsync.data.SemesterInfo
import com.minimallabs.vsync.data.UserData
import com.minimallabs.vsync.feature.account.openUrl
import com.minimallabs.vsync.feature.calendar.CalendarRepo
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.ErrorLine
import com.minimallabs.vsync.ui.GlassKind
import com.minimallabs.vsync.ui.Blob
import com.minimallabs.vsync.ui.BreathingBlob
import com.minimallabs.vsync.ui.segmentShape
import com.minimallabs.vsync.ui.GlassRoot
import com.minimallabs.vsync.ui.GroupShape
import com.minimallabs.vsync.ui.Hairline
import com.minimallabs.vsync.ui.Inter
import com.minimallabs.vsync.ui.LocalStatus
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.Logo
import com.minimallabs.vsync.ui.PrimaryButton
import com.minimallabs.vsync.ui.SecondaryButton
import com.minimallabs.vsync.ui.TextAction
import com.minimallabs.vsync.ui.glass
import kotlinx.coroutines.launch

// ------------------------------------------------------------------ data calls

object AuthRepo {
    suspend fun fetchSemesters(username: String, password: String): List<SemesterInfo> {
        val text = App.session.execute(username, password) { it.text("semesters") }
        return AppJson.decodeFromString<SemesterData>(text).semesters
    }

    /** [skipGrades]: leave out the grade-history page (a data-saving refresh); the caller keeps the copy it has. */
    suspend fun fetchAll(username: String, password: String, semSubId: String, maxRetries: Int = 2, skipGrades: Boolean = false): UserData {
        if (semSubId.isEmpty()) throw UserMessage("Semester ID is missing. Please logout and login again.")
        val text = App.session.execute(username, password, maxRetries) { it.text("all_data", semSubId, if (skipGrades) "1" else "0") }
        return try {
            AppJson.decodeFromString<UserData>(text)
        } catch (_: Exception) {
            throw UserMessage("Invalid response format from server")
        }
    }
}

// ------------------------------------------------------------------ semester grouping

class SemesterEntry(val info: SemesterInfo, val shortName: String)
class SemesterYear(val label: String, val entries: List<SemesterEntry>) {
    fun contains(id: String?) = id != null && entries.any { it.info.id == id }
}

/** Groups "Fall Semester 2025-26" under "2025-26", newest year first. */
object SemesterGrouping {
    const val OTHER = "Other"
    private val span = Regex("(\\d{4})\\s*[-–/]\\s*(\\d{2,4})")
    private val single = Regex("\\b(20\\d{2})\\b")

    private class Year(val label: String, val start: Int, val token: String)

    fun group(semesters: List<SemesterInfo>): List<SemesterYear> {
        val byLabel = LinkedHashMap<String, MutableList<SemesterEntry>>()
        val startOf = HashMap<String, Int>()
        for (s in semesters) {
            val parsed = yearOf(s.name)
            val label = parsed?.label ?: OTHER
            startOf[label] = parsed?.start ?: -1
            byLabel.getOrPut(label) { ArrayList() }.add(SemesterEntry(s, withoutYear(s.name, parsed?.token)))
        }
        val labels = byLabel.keys.sortedWith { a, b ->
            when {
                a == b -> 0
                a == OTHER -> 1
                b == OTHER -> -1
                else -> startOf[b]!!.compareTo(startOf[a]!!)
            }
        }
        return labels.map { SemesterYear(it, byLabel[it]!!) }
    }

    private fun yearOf(name: String): Year? {
        span.find(name)?.let { m ->
            val start = m.groupValues[1].toInt()
            val end = m.groupValues[2]
            return Year("$start-${if (end.length == 4) end.substring(2) else end}", start, m.value)
        }
        single.find(name)?.let { m -> return Year(m.groupValues[1], m.groupValues[1].toInt(), m.value) }
        return null
    }

    private fun withoutYear(name: String, token: String?): String {
        if (token == null) return name.trim()
        val tidy = name.replaceFirst(token, " ")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("^[\\s\\-–,]+|[\\s\\-–,]+$"), "")
            .replace(Regex("\\s+[-–]\\s+[-–]\\s+"), " - ")
            .trim()
        return tidy.ifEmpty { name.trim() }
    }
}

/** Collapsible year groups; the year holding [selectedId] (or the newest) starts open. */
@Composable
fun SemesterYearList(semesters: List<SemesterInfo>, selectedId: String?, onPick: (SemesterInfo) -> Unit) {
    val years = remember(semesters) { SemesterGrouping.group(semesters) }
    var open by remember(years) { mutableStateOf(years.firstOrNull { it.contains(selectedId) }?.label ?: years.firstOrNull()?.label) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (year in years) {
            Column(Modifier.fillMaxWidth().glass(GroupShape).clip(GroupShape)) {
                Row(
                    Modifier.fillMaxWidth().clickable { open = if (open == year.label) null else year.label }.padding(horizontal = 18.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(year.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Icon(if (open == year.label) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null, tint = LocalTones.current.secondaryLabel)
                }
                AnimatedVisibility(open == year.label) {
                    Column {
                        for (e in year.entries) {
                            Hairline(Modifier.padding(start = 18.dp))
                            Row(
                                Modifier.fillMaxWidth().clickable { onPick(e.info) }.padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(e.shortName, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                if (e.info.id == selectedId) Icon(Icons.Rounded.Check, "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ fields

/** An iOS-style inset field: a label on the left, the input on the right. */
@Composable
private fun InsetField(
    label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier,
    keyboard: KeyboardOptions = KeyboardOptions.Default, actions: KeyboardActions = KeyboardActions.Default,
    secret: Boolean = false, enabled: Boolean = true, placeholder: String = "", trailing: (@Composable () -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp).height(54.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.width(104.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = LocalTones.current.tertiaryLabel)
            BasicTextField(
                value, onChange, enabled = enabled, singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = keyboard, keyboardActions = actions, modifier = Modifier.fillMaxWidth(),
            )
        }
        trailing?.invoke()
    }
}

// ------------------------------------------------------------------ login flow

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LoginScreen() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var show by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var semesters by remember { mutableStateOf<List<SemesterInfo>?>(null) }
    var status by remember { mutableStateOf("") }

    fun finishLogin(sem: SemesterInfo) {
        busy = true; error = null; status = "Getting your data from VTOP..."
        scope.launch {
            try {
                val reg = username.trim().uppercase()
                val user = AuthRepo.fetchAll(reg, password, sem.id)
                Semesters.select(sem.id)
                App.updatePrefs { it.copy(lastSync = System.currentTimeMillis()) }
                App.login(user, Credentials(reg, password, sem.id))
                App.scope.launch { runCatching { CalendarRepo.ensureLoaded() } }
            } catch (e: Throwable) {
                error = Failures.messageFor(e)
            } finally {
                busy = false
            }
        }
    }

    fun submit() {
        if (busy) return
        val reg = username.trim().uppercase()
        if (reg.isEmpty() || password.isEmpty()) { error = "Enter your username and password."; return }
        error = null
        if (DemoMode.isDemoCredentials(reg, password)) {
            runCatching {
                val user = DemoMode.user()
                DemoMode.set(true)
                App.login(user, DemoMode.credentials)
            }.onFailure { DemoMode.set(false); error = "Failed to start the demo. Please try again." }
            return
        }
        busy = true; status = "Signing in to VTOP..."
        scope.launch {
            try {
                val list = AuthRepo.fetchSemesters(reg, password)
                Semesters.save(list)
                semesters = list
            } catch (e: Throwable) {
                error = Failures.messageFor(e)
            } finally {
                busy = false
            }
        }
    }

    GlassRoot {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val list = semesters
            Crossfade(list == null, label = "login") { credentialsStep ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (credentialsStep) {
                        Spacer(Modifier.height(48.dp))
                        BreathingBlob(Blob.Cookie, Blob.Sunny, size = 92.dp, container = MaterialTheme.colorScheme.primaryContainer) {
                            Logo(44.dp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Welcome back", style = MaterialTheme.typography.displaySmall)
                        Detail("Use your VTOP username and password.")
                        Spacer(Modifier.height(6.dp))
                        // One autofill context: password managers fill both together.
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(Modifier.fillMaxWidth().clip(segmentShape(0, 2)).background(MaterialTheme.colorScheme.surfaceContainer)) {
                                InsetField(
                                    "Username", username, { username = it }, enabled = !busy,
                                    modifier = Modifier.semantics { contentType = ContentType.Username },
                                    keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
                                )
                            }
                            Box(Modifier.fillMaxWidth().clip(segmentShape(1, 2)).background(MaterialTheme.colorScheme.surfaceContainer)) {
                                InsetField(
                                    "Password", password, { password = it }, enabled = !busy, secret = !show,
                                    modifier = Modifier.semantics { contentType = ContentType.Password },
                                    keyboard = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                                    actions = KeyboardActions(onDone = { submit() }),
                                    trailing = {
                                        Icon(if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Show password",
                                            Modifier.size(40.dp).clip(CircleShape).clickable { show = !show }.padding(9.dp), tint = LocalTones.current.secondaryLabel)
                                    },
                                )
                            }
                        }
                        error?.let { ErrorLine(it) }
                        Spacer(Modifier.height(4.dp))
                        PrimaryButton("Continue", Modifier.fillMaxWidth(), busy = busy) { submit() }
                        if (busy) Detail(status, Modifier.align(Alignment.CenterHorizontally))
                        Spacer(Modifier.height(8.dp))
                        TextAction("Terms & privacy policy", Modifier.align(Alignment.CenterHorizontally), color = LocalTones.current.secondaryLabel) {
                            openUrl(context, PRIVACY_POLICY_URL)
                        }
                    } else {
                        Spacer(Modifier.height(44.dp))
                        Text("Your semester", style = MaterialTheme.typography.displaySmall)
                        Detail("You can change this later in Account.")
                        error?.let { ErrorLine(it) }
                        if (busy) {
                            Spacer(Modifier.height(12.dp))
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { androidx.compose.material3.LoadingIndicator(Modifier.size(56.dp)) }
                            Detail(status, Modifier.align(Alignment.CenterHorizontally))
                        } else {
                            SemesterYearList(list ?: emptyList(), null) { finishLogin(it) }
                            TextAction("Use a different account", Modifier.align(Alignment.CenterHorizontally)) { semesters = null; App.session.resetClient() }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ------------------------------------------------------------------ OTP prompt (mounted above everything)

/**
 * One roomy field for the code. VTOP's codes are no longer six digits: they can be any mix of letters (both
 * cases), digits and symbols, so it is a plain text field in a monospace face (a lowercase l, a capital I and a
 * one all look different) and it accepts whatever length arrives. Hidden autofill still fills it.
 */
@Composable
private fun CodeField(code: String, enabled: Boolean, onChange: (String) -> Unit, onDone: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    BasicTextField(
        code, { v -> onChange(v.filter { !it.isWhitespace() }.take(OTP_MAX_LENGTH)) }, enabled = enabled, singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password, capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        textStyle = TextStyle(
            color = scheme.onSurface, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 26.sp,
            letterSpacing = 3.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        ),
        cursorBrush = SolidColor(scheme.primary),
        modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.SmsOtpCode },
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().height(68.dp).clip(RoundedCornerShape(20.dp)).background(scheme.surfaceContainerHighest)
                    .border(2.dp, if (code.isEmpty()) Color.Transparent else scheme.primary, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (code.isEmpty()) Text("Type or paste the code", style = MaterialTheme.typography.titleMedium, color = LocalTones.current.tertiaryLabel)
                inner()
            }
        },
    )
}

@Composable
fun OtpOverlay(dockActive: Boolean = false, bottomInset: androidx.compose.ui.unit.Dp = 96.dp) {
    val c = OtpPrompt.state
    if (!c.isActive) return
    // Collapsed: nothing floats here. The island at the top shows the OTP and the time left, and tapping it brings this sheet back.
    if (c.minimized) return
    var code by remember { mutableStateOf("") }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { OtpPrompt.minimize() }
            .imePadding().navigationBarsPadding().padding(12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth().glass(RoundedCornerShape(32.dp), GlassKind.Bar).clip(RoundedCornerShape(32.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(36.dp, 5.dp).clip(CircleShape).background(LocalTones.current.tertiaryLabel))
            if (c.isSucceeded) {
                Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    com.minimallabs.vsync.ui.AnimatedTick(size = 96.dp, container = LocalStatus.current.successContainer, tint = LocalStatus.current.success)
                    Spacer(Modifier.height(12.dp))
                    Text("OTP fetched successfully", style = MaterialTheme.typography.titleMedium)
                    Detail("Signing you in")
                }
                return@Column
            }
            // Auto-fetch on: the student only watches. The boxes appear only if it fails (or is off).
            val autoOn = remember { GmailOtpStore.isReady() }
            val fetching = autoOn && c.remainingSeconds > 0 &&
                (c.autoPhase == null || c.autoPhase == OtpAutoPhase.Fetching || c.autoPhase == OtpAutoPhase.Verifying)
            AnimatedContent(fetching, label = "otp-mode", transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(140)) }) { auto ->
                if (auto) FetchingPanel(c) else Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Enter the code", style = MaterialTheme.typography.headlineSmall)
                            Detail(
                                when {
                                    c.autoPhase == OtpAutoPhase.Failed -> (c.autoStatus ?: "Could not fetch the code automatically.") + " Type the code from your email."
                                    else -> c.message.ifBlank { "Enter the OTP sent to your registered email." }
                                },
                            )
                        }
                        Icon(Icons.Rounded.KeyboardArrowDown, "Minimise", Modifier.size(36.dp).clip(CircleShape).clickable { OtpPrompt.minimize() }.padding(6.dp))
                    }
                    CodeField(code, !c.isBusy, { code = it }) { OtpPrompt.submit(code) }
                    c.errorMessage?.let { ErrorLine(it) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton(if (c.remainingSeconds > 0) "Resend ${OtpChallenge.formatSeconds(c.remainingSeconds)}" else "Resend", Modifier.weight(1f), enabled = c.canResend) { OtpPrompt.resend() }
                        PrimaryButton("Verify", Modifier.weight(1f), enabled = code.length >= OTP_MIN_LENGTH, busy = c.activity == OtpActivity.Submitting) { OtpPrompt.submit(code) }
                    }
                }
            }
            TextAction("Cancel sign-in", Modifier.align(Alignment.CenterHorizontally), color = LocalTones.current.secondaryLabel) { OtpPrompt.cancel() }
        }
    }
}

/**
 * The dynamic island: a small black pill at the top of the app while VSync reads the login code from Gmail by itself.
 * Tap it and it grows into a card (status, time left, Cancel); tap again to shrink it. When the code is in it shows a
 * tick for a moment and leaves. If reading fails or the code expires the normal prompt opens so the code can be typed.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OtpIsland(modifier: Modifier = Modifier) {
    val c = OtpPrompt.state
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
    // One shape for every state: 28dp is a full pill at pill height and a soft rectangle when it has grown, so it only ever stretches.
    val shape = RoundedCornerShape(28.dp)
    val mode = when { waiting -> 3; !working -> 2; open -> 1; else -> 0 }
    val ink = Color.White
    androidx.compose.animation.AnimatedVisibility(
        working || waiting || done, modifier,
        enter = androidx.compose.animation.slideInVertically(tween(320)) { -it } + androidx.compose.animation.scaleIn(tween(320), initialScale = 0.6f) + fadeIn(tween(200)),
        exit = androidx.compose.animation.slideOutVertically(tween(240)) { -it } + androidx.compose.animation.scaleOut(tween(240), targetScale = 0.6f) + fadeOut(tween(160)),
    ) {
        Box(
            Modifier
                // A timed fast-out-slow-in (not a spring): it moves the instant you tap, then eases to a soft stop, the same both ways.
                .animateContentSize(tween(600, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                .clip(shape).background(Color.Black).border(1.dp, Color.White.copy(alpha = 0.14f), shape)
                .then(if (working) Modifier.clickable { open = !open } else if (waiting) Modifier.clickable { OtpPrompt.reopen() } else Modifier),
        ) {
            // The pill stretches into the card (and back) as one surface: the size springs, the content fades through inside it.
            AnimatedContent(
                mode, label = "otp-island",
                transitionSpec = {
                    (fadeIn(tween(240, delayMillis = 220)) togetherWith fadeOut(tween(150))) using
                        // The surface itself stretches (see animateContentSize on the Box); the content only crossfades.
                        androidx.compose.animation.SizeTransform(clip = false) { _, _ -> androidx.compose.animation.core.snap() }
                },
            ) { m ->
            if (m == 3) {
                Row(Modifier.padding(start = 14.dp, end = 16.dp, top = 11.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VpnKey, null, Modifier.size(20.dp), tint = ink)
                    Spacer(Modifier.width(10.dp))
                    Text("Enter OTP", style = MaterialTheme.typography.labelLarge, color = ink)
                    Spacer(Modifier.width(10.dp))
                    Text(if (c.remainingSeconds > 0) OtpChallenge.formatSeconds(c.remainingSeconds) else "expired", style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.6f))
                }
            } else if (m == 2) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MarkEmailRead, null, Modifier.size(20.dp), tint = Color(0xFF7BE0A0))
                    Spacer(Modifier.width(10.dp))
                    Text("OTP filled in", style = MaterialTheme.typography.labelLarge, color = ink)
                }
            } else if (m == 0) {
                Row(Modifier.padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.LoadingIndicator(Modifier.size(26.dp), color = ink)
                    Spacer(Modifier.width(10.dp))
                    Text(if (verifying) "Signing in" else "Fetching OTP", style = MaterialTheme.typography.labelLarge, color = ink)
                    if (!verifying && c.remainingSeconds > 0) {
                        Spacer(Modifier.width(10.dp))
                        Text(OtpChallenge.formatSeconds(c.remainingSeconds), style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.6f))
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.LoadingIndicator(Modifier.size(30.dp), color = ink)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (verifying) "Got it. Signing you in" else "Fetching your OTP", style = MaterialTheme.typography.titleSmall, color = ink)
                            Text(
                                if (verifying) "Entering the code for you." else "Reading the code VTOP emailed you. Nothing to type.",
                                style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.7f),
                            )
                        }
                        Icon(Icons.Rounded.KeyboardArrowDown, "Shrink", Modifier.size(26.dp).androidx_rotate(180f), tint = ink.copy(alpha = 0.7f))
                    }
                    Spacer(Modifier.height(12.dp))
                    androidx.compose.material3.LinearWavyProgressIndicator(Modifier.fillMaxWidth(), color = ink, trackColor = ink.copy(alpha = 0.16f))
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Waiting up to ${OtpChallenge.formatSeconds(c.remainingSeconds)}", style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.6f), modifier = Modifier.weight(1f))
                        TextAction("Cancel", color = Color(0xFFFF8A80)) { OtpPrompt.cancel() }
                    }
                }
            }
            }
        }
    }
}

private fun Modifier.androidx_rotate(degrees: Float) = this.then(Modifier.rotate(degrees))

/** The "we are reading your OTP" state: a breathing blob, a wavy bar and the time left. No typing. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FetchingPanel(c: OtpChallenge) {
    val scheme = MaterialTheme.colorScheme
    val verifying = c.autoPhase == OtpAutoPhase.Verifying || c.activity == OtpActivity.Submitting
    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth()) {
            Icon(
                Icons.Rounded.KeyboardArrowDown, "Minimise",
                Modifier.align(Alignment.TopEnd).size(36.dp).clip(CircleShape).clickable { OtpPrompt.minimize() }.padding(6.dp),
            )
            com.minimallabs.vsync.ui.BreathingBlob(
                com.minimallabs.vsync.ui.Blob.Cookie12, com.minimallabs.vsync.ui.Blob.Clover,
                Modifier.align(Alignment.Center), size = 116.dp, container = scheme.primaryContainer, millis = 2600,
            ) {
                Icon(Icons.Rounded.MarkEmailRead, null, Modifier.size(44.dp), tint = scheme.onPrimaryContainer)
            }
        }
        Spacer(Modifier.height(18.dp))
        AnimatedContent(verifying, label = "otp-title", transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }) { v ->
            Text(if (v) "Got it. Signing you in" else "Fetching your OTP", style = MaterialTheme.typography.headlineSmall)
        }
        Spacer(Modifier.height(4.dp))
        Detail(
            if (verifying) "Entering the code for you." else "Reading the code VTOP just emailed you, from your Gmail. You do not need to type anything.",
            Modifier.padding(horizontal = 12.dp), center = true,
        )
        Spacer(Modifier.height(18.dp))
        androidx.compose.material3.LinearWavyProgressIndicator(Modifier.fillMaxWidth(0.62f))
        Spacer(Modifier.height(12.dp))
        Detail("Waiting up to ${OtpChallenge.formatSeconds(c.remainingSeconds)}")
        c.errorMessage?.let { Spacer(Modifier.height(8.dp)); ErrorLine(it) }
    }
}

@Composable
private fun AutoRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(10.dp))
        Detail(text)
    }
}

/** Shown when VTOP rejects the saved credentials (wrong password, account locked). */
@Composable
fun AuthFailureDialog() {
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { App.session.onAuthFailure.collect { message = it.ifBlank { "Invalid username or password." } } }
    val m = message ?: return
    AlertDialog(
        onDismissRequest = { message = null },
        title = { Text("Sign-in failed", style = MaterialTheme.typography.titleMedium) },
        text = { Text(m, textAlign = TextAlign.Start, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = { TextButton(onClick = { message = null }) { Text("OK") } },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
}


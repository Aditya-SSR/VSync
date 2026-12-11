package com.minimallabs.vsync.feature.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.DemoMode
import com.minimallabs.vsync.core.Failures
import com.minimallabs.vsync.core.PRIVACY_POLICY_URL
import com.minimallabs.vsync.core.Semesters
import com.minimallabs.vsync.data.Credentials
import com.minimallabs.vsync.data.SemesterInfo
import com.minimallabs.vsync.feature.account.openUrl
import com.minimallabs.vsync.feature.calendar.CalendarRepo
import com.minimallabs.vsync.ui.dot.DotCardShape
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import kotlinx.coroutines.launch

/**
 * The sign-in screen in the Dot style: a dot-matrix V-SYNC wordmark that lights up from the left, two outlined pill
 * fields with mono labels, a white pill button. A second step (the semester) shares the screen. The state and every
 * action are the same as the Pixel [LoginScreen]; only the presentation differs.
 */
@Composable
internal fun DotLoginScreen() {
    val d = LocalDot.current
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

    DotAuthRoot {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        ) {
            val list = semesters
            Crossfade(list == null, label = "dotLogin") { credentialsStep ->
                Column(Modifier.fillMaxWidth()) {
                    if (credentialsStep) {
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            MonoLabel("Sign in", Modifier.weight(1f), color = d.textSecondary, style = com.minimallabs.vsync.ui.dot.DotType.labelSmall)
                            DotAuthSteps(2, 0)
                        }
                        Spacer(Modifier.height(48.dp))
                        DotAuthWordmark(Modifier.fillMaxWidth(0.84f))
                        Spacer(Modifier.height(16.dp))
                        MonoLabel("Your VTOP, made calm.", color = d.textTertiary, style = DotType.labelSmall)
                        Spacer(Modifier.height(48.dp))
                        Text("Welcome back", style = DotType.cardTitle, color = d.text)
                        Spacer(Modifier.height(4.dp))
                        Text("Use your VTOP username and password.", style = DotType.bodySmall, color = d.textSecondary)
                        Spacer(Modifier.height(24.dp))
                        // Two fields, each with its own autofill hint, so password managers fill both together.
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            DotAuthField(
                                "Username", username, { username = it }, enabled = !busy,
                                fieldModifier = Modifier.semantics { contentType = ContentType.Username },
                                keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
                            )
                            DotAuthField(
                                "Password", password, { password = it }, enabled = !busy, secret = !show,
                                fieldModifier = Modifier.semantics { contentType = ContentType.Password },
                                keyboard = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                                actions = KeyboardActions(onDone = { submit() }),
                                trailing = {
                                    DotAuthIconButton(
                                        if (show) DotAuthIcons.EyeOff else DotAuthIcons.Eye, "Show password",
                                        Modifier.size(42.dp), tint = d.textSecondary,
                                    ) { show = !show }
                                },
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        MonoLabel("Encrypted on this phone. Sent only to VTOP.", Modifier.padding(start = 20.dp), color = d.textTertiary, style = DotType.labelSmall, maxLines = 2)
                        error?.let { Spacer(Modifier.height(16.dp)); DotAuthError(it) }
                        Spacer(Modifier.height(24.dp))
                        DotAuthButton("Continue", Modifier.fillMaxWidth(), busy = busy) { submit() }
                        if (busy) {
                            Spacer(Modifier.height(16.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                DotAuthPulse(diameter = 7.dp)
                                Spacer(Modifier.width(10.dp))
                                MonoLabel(status, color = d.textSecondary, style = DotType.labelSmall, maxLines = 2)
                            }
                        }
                        Spacer(Modifier.height(32.dp))
                        DotDivider()
                        Spacer(Modifier.height(6.dp))
                        DotAuthLink("Terms & privacy policy", Modifier.align(Alignment.CenterHorizontally)) { openUrl(context, PRIVACY_POLICY_URL) }
                    } else {
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            MonoLabel("Almost there", Modifier.weight(1f), color = d.textSecondary, style = DotType.labelSmall)
                            DotAuthSteps(2, 1)
                        }
                        Spacer(Modifier.height(40.dp))
                        Text("SEMESTER", style = DotType.title, color = d.text)
                        Spacer(Modifier.height(10.dp))
                        Text("You can change this later in Account.", style = DotType.body, color = d.textSecondary)
                        error?.let { Spacer(Modifier.height(16.dp)); DotAuthError(it) }
                        if (busy) {
                            Spacer(Modifier.height(48.dp))
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { DotAuthSpinner(120.dp) }
                            Spacer(Modifier.height(20.dp))
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                MonoLabel(status, color = d.textSecondary, style = DotType.labelSmall, maxLines = 2)
                            }
                        } else {
                            Spacer(Modifier.height(28.dp))
                            DotSemesterYearList(list ?: emptyList(), null) { finishLogin(it) }
                            Spacer(Modifier.height(8.dp))
                            DotAuthLink("Use a different account", Modifier.align(Alignment.CenterHorizontally)) { semesters = null; App.session.resetClient() }
                        }
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

/** Collapsible year groups in outlined cards; the year holding [selectedId] (or the newest) starts open. A lit dot marks the pick. */
@Composable
internal fun DotSemesterYearList(semesters: List<SemesterInfo>, selectedId: String?, onPick: (SemesterInfo) -> Unit) {
    val d = LocalDot.current
    val years = remember(semesters) { SemesterGrouping.group(semesters) }
    var open by remember(years) { mutableStateOf(years.firstOrNull { it.contains(selectedId) }?.label ?: years.firstOrNull()?.label) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (year in years) {
            val isOpen = open == year.label
            Column(Modifier.fillMaxWidth().clip(DotCardShape).background(d.surface).border(1.dp, d.outline, DotCardShape)) {
                Row(
                    Modifier.fillMaxWidth().clickable { open = if (isOpen) null else year.label }.padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(year.label, style = DotType.cardTitle, color = d.text, modifier = Modifier.weight(1f))
                    MonoLabel("${year.entries.size}", color = d.textTertiary, style = DotType.labelSmall)
                    Spacer(Modifier.width(12.dp))
                    Icon(if (isOpen) DotAuthIcons.ChevronUp else DotAuthIcons.ChevronDown, null, Modifier.size(20.dp), tint = d.textSecondary)
                }
                AnimatedVisibility(isOpen) {
                    Column {
                        for (e in year.entries) {
                            DotDivider(Modifier.padding(horizontal = 22.dp))
                            val picked = e.info.id == selectedId
                            Row(
                                Modifier.fillMaxWidth().clickable { onPick(e.info) }.padding(horizontal = 22.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(e.shortName, style = DotType.body, color = d.text, modifier = Modifier.weight(1f), maxLines = 2)
                                Spacer(Modifier.width(12.dp))
                                Box(
                                    Modifier.size(12.dp).clip(CircleShape)
                                        .then(if (picked) Modifier.background(d.text) else Modifier.border(1.5.dp, d.outlineStrong, CircleShape)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

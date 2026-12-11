package com.minimallabs.vsync.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.DemoMode
import com.minimallabs.vsync.core.Failures
import com.minimallabs.vsync.core.ProfileSummary
import com.minimallabs.vsync.core.Semesters
import com.minimallabs.vsync.data.Credentials
import com.minimallabs.vsync.data.SemesterInfo
import com.minimallabs.vsync.feature.auth.AuthRepo
import com.minimallabs.vsync.feature.calendar.CalendarRepo
import com.minimallabs.vsync.feature.outing.ConfirmDialog
import com.minimallabs.vsync.ui.AppCard
import com.minimallabs.vsync.ui.Blob
import com.minimallabs.vsync.ui.BreathingBlob
import com.minimallabs.vsync.ui.CardShape
import com.minimallabs.vsync.ui.CenterLoader
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.ErrorLine
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.LocalStatus
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.Lucide
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.PrimaryButton
import com.minimallabs.vsync.ui.ShapeTile
import com.minimallabs.vsync.ui.TextAction
import com.minimallabs.vsync.ui.rememberTicks
import com.minimallabs.vsync.ui.softClickable
import com.minimallabs.vsync.ui.staggerIn
import kotlinx.coroutines.launch

// ------------------------------------------------------------------ fields

/** A filled, rounded text field; a password field gets an eye that shows or hides what is typed. */
@Composable
internal fun CredentialField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    secret: Boolean = false,
    show: Boolean = false,
    onToggleShow: () -> Unit = {},
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onDone: (() -> Unit)? = null,
) {
    if (com.minimallabs.vsync.core.App.prefs.uiStyle == "dot") {
        DotCredentialField(value, onChange, label, modifier, secret, show, onToggleShow, enabled, keyboardOptions, onDone)
        return
    }
    val scheme = MaterialTheme.colorScheme
    TextField(
        value = value, onValueChange = onChange, modifier = modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
        label = { Text(label) },
        shape = RoundedCornerShape(20.dp),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
            focusedContainerColor = scheme.surfaceContainerHigh, unfocusedContainerColor = scheme.surfaceContainer,
            disabledContainerColor = scheme.surfaceContainer,
        ),
        visualTransformation = if (secret && !show) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = keyboardOptions,
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onDone?.invoke() }),
        trailingIcon = if (secret) ({
            IconButton(onClick = onToggleShow, enabled = enabled) {
                Icon(if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (show) "Hide password" else "Show password")
            }
        }) else null,
    )
}

// ------------------------------------------------------------------ the switcher

/** The profiles on this phone: tap one to show it, add another, or remove one. Switching never calls VTOP. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSwitcherSheet(onDismiss: () -> Unit) {
    if (com.minimallabs.vsync.core.App.prefs.uiStyle == "dot") { DotProfileSwitcherSheet(onDismiss); return }
    val nav = LocalNav.current
    val ticks = rememberTicks()
    var removing by remember { mutableStateOf<ProfileSummary?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.padding(horizontal = 16.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Profiles", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 4.dp))
            Detail("Each profile keeps its own data on this phone. Switching never signs in by itself.", Modifier.padding(start = 4.dp, bottom = 4.dp))
            App.profiles.forEachIndexed { i, p ->
                ProfileRow(
                    p, active = p.id == App.activeProfileId, modifier = Modifier.staggerIn(i, "profile-${p.id}"),
                    onSwitch = {
                        if (p.id != App.activeProfileId) {
                            if (App.switchProfile(p.id)) {
                                ticks.confirm()
                                nav.popToRoot()
                                App.toast("Showing ${p.display}")
                            } else ticks.reject()
                        }
                        onDismiss()
                    },
                    onRemove = { removing = p },
                )
            }
            AddRow { onDismiss(); nav.push { AddProfilePage() } }
        }
    }
    removing?.let { p ->
        val only = App.profiles.size <= 1
        ConfirmDialog(
            "Remove ${p.display}?", { removing = null }, "Remove",
            when {
                p.id == App.activeProfileId && only -> "This is your only profile, so you will be signed out. Its saved data on this phone is deleted."
                p.id == App.activeProfileId -> "Its saved data and login are deleted from this phone, and another profile is shown instead."
                else -> "Its saved data and login are deleted from this phone. Your other profiles are not affected."
            },
        ) {
            App.removeProfile(p.id)
            nav.popToRoot()
            App.toast("Removed ${p.display}")
            onDismiss()
        }
    }
}

@Composable
private fun ProfileRow(p: ProfileSummary, active: Boolean, modifier: Modifier, onSwitch: () -> Unit, onRemove: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().softClickable(onSwitch).clip(RoundedCornerShape(26.dp))
            .background(if (active) scheme.primaryContainer else scheme.surfaceContainer).padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShapeTile(Blob.Cookie12, size = 54.dp, container = if (active) scheme.primary else scheme.secondaryContainer) {
            Text(p.initials, style = MaterialTheme.typography.titleMedium, color = if (active) scheme.onPrimary else scheme.onSecondaryContainer)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(p.display, style = MaterialTheme.typography.titleMedium, color = if (active) scheme.onPrimaryContainer else scheme.onSurface, maxLines = 1)
            Text(
                p.id, style = MaterialTheme.typography.bodyMedium,
                color = (if (active) scheme.onPrimaryContainer else LocalTones.current.secondaryLabel).copy(alpha = 0.8f), maxLines = 1,
            )
        }
        if (active) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(scheme.primary), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, "Showing", Modifier.size(18.dp), tint = scheme.onPrimary)
            }
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Rounded.Delete, "Remove ${p.display}", Modifier.size(22.dp), tint = (if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant).copy(alpha = 0.75f))
        }
    }
}

@Composable
private fun AddRow(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().softClickable(onClick).clip(RoundedCornerShape(26.dp)).background(scheme.surfaceContainerHigh).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShapeTile(Blob.Clover, size = 54.dp, container = scheme.tertiaryContainer) {
            Icon(Icons.Rounded.Add, null, Modifier.size(26.dp), tint = scheme.onTertiaryContainer)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text("Add profile", style = MaterialTheme.typography.titleMedium)
            Detail("Sign in with another username")
        }
    }
}

// ------------------------------------------------------------------ add a profile

/** Username + password, then the semester: the same steps as the first sign-in, for another account. */
@Composable
fun AddProfilePage() {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val ticks = rememberTicks()
    var reg by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var show by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var semesters by remember { mutableStateOf<List<SemesterInfo>?>(null) }
    var status by remember { mutableStateOf("") }

    fun check() {
        if (busy) return
        val id = reg.trim().uppercase()
        when {
            id.isEmpty() || password.isEmpty() -> { error = "Enter the username and password."; return }
            DemoMode.isDemoCredentials(id, password) || id == DemoMode.REG_NO -> { error = "The demo account can't be added as a profile."; return }
            App.profiles.any { it.id == id } -> { error = "$id is already a profile. Switch to it from the list."; return }
        }
        error = null; busy = true; status = "Signing in to VTOP..."
        scope.launch {
            try {
                semesters = AuthRepo.fetchSemesters(id, password)
            } catch (e: Throwable) {
                error = Failures.messageFor(e)
            } finally {
                busy = false
            }
        }
    }

    fun finish(sem: SemesterInfo) {
        if (busy) return
        val id = reg.trim().uppercase()
        val list = semesters ?: return
        error = null; busy = true; status = "Getting the data from VTOP..."
        scope.launch {
            try {
                val user = AuthRepo.fetchAll(id, password, sem.id)
                App.addProfile(user, Credentials(id, password, sem.id))
                Semesters.save(list)
                Semesters.select(sem.id)
                App.updatePrefs { it.copy(lastSync = System.currentTimeMillis()) }
                App.scope.launch { runCatching { CalendarRepo.ensureLoaded() } }
                ticks.confirm()
                App.toast("Added ${App.profiles.firstOrNull { it.id == id }?.display ?: id}")
                nav.popToRoot()
            } catch (e: Throwable) {
                error = Failures.messageFor(e)
            } finally {
                busy = false
            }
        }
    }

    Page("Add profile", subtitle = "Another VTOP account, kept apart from the ones you already have.") {
        val list = semesters
        if (App.prefs.uiStyle == "dot") {
            DotAddProfileBody(
                reg, { reg = it }, password, { password = it }, show, { show = !show }, busy, error, status, semesters,
                KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
                KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                onContinue = { check() }, onPick = { finish(it) }, onReset = { semesters = null; App.session.resetClient() },
            )
        } else if (list == null) {
            AppCard(container = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BreathingBlob(Blob.Clover, Blob.Cookie, size = 56.dp, container = MaterialTheme.colorScheme.tertiaryContainer) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(26.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    Spacer(Modifier.width(14.dp))
                    Detail("Your login is checked with VTOP, then saved encrypted on this phone, only for this profile.")
                }
            }
            CredentialField(
                reg, { reg = it }, "Username", enabled = !busy,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
            )
            CredentialField(
                password, { password = it }, "Password", enabled = !busy, secret = true, show = show, onToggleShow = { show = !show },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done), onDone = { check() },
            )
            error?.let { ErrorLine(it) }
            PrimaryButton("Continue", Modifier.fillMaxWidth(), enabled = reg.isNotBlank() && password.isNotEmpty(), busy = busy) { check() }
            if (busy) Detail(status, Modifier.align(Alignment.CenterHorizontally))
        } else {
            Text("Choose a semester", style = MaterialTheme.typography.titleLarge)
            Detail("You can change it later in Account.")
            error?.let { ErrorLine(it) }
            if (busy) {
                CenterLoader()
                Detail(status, Modifier.align(Alignment.CenterHorizontally))
            } else {
                SemesterPicker(list, null) { finish(it) }
                TextAction("Use a different account", Modifier.align(Alignment.CenterHorizontally)) { semesters = null; App.session.resetClient() }
            }
        }
    }
}

// ------------------------------------------------------------------ manage credentials

/** The active profile's sign-in details: username and password, both editable, checked with VTOP before saving. */
@Composable
fun ManageCredentialsPage() {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val ticks = rememberTicks()
    val c = App.credentials
    if (c == null) { Page("Credentials") { ErrorLine("Credentials not found") }; return }
    var reg by remember(c.registrationNumber) { mutableStateOf(c.registrationNumber) }
    var password by remember(c.registrationNumber) { mutableStateOf(c.password) }
    var show by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmReplace by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val demo = DemoMode.isOn
    val newReg = reg.trim().uppercase()
    val regChanged = newReg != c.registrationNumber
    val changed = regChanged || password != c.password
    val valid = newReg.isNotEmpty() && password.isNotEmpty()

    fun savePassword() {
        busy = true; error = null
        scope.launch {
            try {
                App.session.resetClient()
                AuthRepo.fetchSemesters(c.registrationNumber, password) // proves the password works
                App.updateCredentials(c.copy(password = password))
                ticks.confirm()
                App.toast("Credentials updated successfully")
                nav.pop()
            } catch (e: Throwable) {
                error = Failures.messageFor(e)
            } finally {
                busy = false
            }
        }
    }

    fun replaceProfile() {
        busy = true; error = null
        scope.launch {
            try {
                App.session.resetClient()
                val list = AuthRepo.fetchSemesters(newReg, password) // proves the new login works
                val sem = list.firstOrNull { it.id == c.semSubId } ?: list.firstOrNull()
                    ?: throw com.minimallabs.vsync.core.UserMessage("VTOP listed no semesters for $newReg.")
                val user = AuthRepo.fetchAll(newReg, password, sem.id)
                App.replaceActiveProfile(user, Credentials(newReg, password, sem.id))
                Semesters.save(list)
                Semesters.select(sem.id)
                App.updatePrefs { it.copy(lastSync = System.currentTimeMillis()) }
                App.scope.launch { runCatching { CalendarRepo.ensureLoaded() } }
                ticks.confirm()
                App.toast("This profile now uses $newReg")
                nav.popToRoot()
            } catch (e: Throwable) {
                error = Failures.messageFor(e)
            } finally {
                busy = false
            }
        }
    }

    fun save() {
        when {
            demo || !valid || busy -> return
            regChanged && App.profiles.any { it.id == newReg } -> { error = "$newReg is already a profile. Switch to it from the profile list instead."; return }
            regChanged -> confirmReplace = true
            else -> savePassword()
        }
    }

    Page("Credentials", subtitle = "The login this profile uses to reach VTOP.") {
        if (App.prefs.uiStyle == "dot") {
            DotManageCredentialsBody(
                c, reg, { reg = it }, password, { password = it }, show, { show = !show },
                busy, error, demo, regChanged, valid && changed && !demo,
                KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
                KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                onSave = { save() },
            )
            return@Page
        }
        AppCard(container = scheme.primaryContainer) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShapeTile(Blob.Gem, size = 58.dp, container = scheme.primary) {
                    Icon(Lucide.KeyRound, null, Modifier.size(26.dp), tint = scheme.onPrimary)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(c.registrationNumber, style = MaterialTheme.typography.titleLarge, color = scheme.onPrimaryContainer)
                    Text(
                        "Checked with VTOP before it is saved, then stored encrypted on this phone.",
                        style = MaterialTheme.typography.bodyMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
            }
        }
        if (demo) Detail("The demo account has no real login to change.")
        CredentialField(
            reg, { reg = it }, "Username", enabled = !busy && !demo,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
        )
        CredentialField(
            password, { password = it }, "Password", enabled = !busy && !demo, secret = true, show = show, onToggleShow = { show = !show },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done), onDone = { save() },
        )
        if (regChanged && !demo) Detail("A different username replaces this profile's saved data with that account's.", color = LocalStatus.current.warning)
        error?.let { ErrorLine(it) }
        PrimaryButton("Save", Modifier.fillMaxWidth(), enabled = valid && changed && !demo, busy = busy) { save() }
    }

    if (confirmReplace) {
        val message = "The saved data for ${c.registrationNumber} on this phone is replaced by $newReg's. Your other profiles are not affected."
        if (App.prefs.uiStyle == "dot") com.minimallabs.vsync.ui.dot.DotAlert(
            "Use $newReg for this profile?", onDismiss = { confirmReplace = false }, confirmLabel = "Replace", text = message, destructive = true,
            onConfirm = { confirmReplace = false; replaceProfile() },
        ) else ConfirmDialog("Use $newReg for this profile?", { confirmReplace = false }, "Replace", message) { replaceProfile() }
    }
}

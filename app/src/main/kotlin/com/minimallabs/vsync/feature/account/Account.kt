package com.minimallabs.vsync.feature.account

import com.minimallabs.vsync.ui.Lucide
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.foundation.layout.fillMaxSize
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.produceState
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.BuildConfig
import com.minimallabs.vsync.ui.CardShape
import com.minimallabs.vsync.ui.Pill
import com.minimallabs.vsync.R
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.AppIcons
import com.minimallabs.vsync.core.DemoMode
import com.minimallabs.vsync.core.Failures
import com.minimallabs.vsync.core.PRIVACY_POLICY_URL
import com.minimallabs.vsync.core.Semesters
import com.minimallabs.vsync.data.SemesterInfo
import com.minimallabs.vsync.feature.academics.timeAgo
import com.minimallabs.vsync.feature.auth.AuthRepo
import com.minimallabs.vsync.feature.auth.GmailOtpAccount
import com.minimallabs.vsync.feature.auth.GmailOtpReader
import com.minimallabs.vsync.feature.auth.GmailOtpStore
import com.minimallabs.vsync.feature.auth.ImapOtpMailbox
import com.minimallabs.vsync.feature.auth.MailboxSummary
import com.minimallabs.vsync.feature.auth.OtpPrompt
import com.minimallabs.vsync.feature.auth.OtpReaderException
import com.minimallabs.vsync.feature.calendar.CalendarRepo
import com.minimallabs.vsync.feature.outing.ConfirmDialog
import com.minimallabs.vsync.feature.widget.ClassWidget
import com.minimallabs.vsync.ui.AccentThemes
import com.minimallabs.vsync.ui.AppCard
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.ErrorLine
import com.minimallabs.vsync.ui.Group
import com.minimallabs.vsync.ui.KeyValue
import com.minimallabs.vsync.ui.ListRow
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.LocalStatus
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.Logo
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.PrimaryButton
import com.minimallabs.vsync.ui.AcademicSwitches
import com.minimallabs.vsync.ui.Blob
import com.minimallabs.vsync.ui.BreathingBlob
import com.minimallabs.vsync.ui.FeatureGroup
import com.minimallabs.vsync.ui.HomeSwitches
import com.minimallabs.vsync.ui.PalettePicker
import com.minimallabs.vsync.ui.ShapeTile
import com.minimallabs.vsync.ui.ThemeModeControl
import com.minimallabs.vsync.ui.softClickable
import com.minimallabs.vsync.ui.staggerIn
import com.minimallabs.vsync.ui.TabScreen
import com.minimallabs.vsync.ui.glassSupported
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val WEBSITE_URL = "https://v-sync-minimallabs.vercel.app"
const val REPO_URL = "https://github.com/Aditya-SSR/VSync"

internal fun greetingFor(hour: Int) = when {
    hour < 5 -> "Up late"
    hour < 12 -> "Good morning"
    hour < 17 -> "Good afternoon"
    hour < 21 -> "Good evening"
    else -> "Good night"
}

/** The time of day as a shape: sunny by day, a cookie at dusk, a clover at night. */
private fun blobsFor(hour: Int) = when {
    hour in 6..16 -> Blob.Sunny to Blob.VerySunny
    hour in 17..20 -> Blob.Cookie to Blob.Flower
    else -> Blob.Clover to Blob.Cookie6
}

/**
 * Opens a link the way the Flutter app does (url_launcher's default): http(s) pages in a Chrome Custom Tab over the app,
 * anything else with a plain VIEW intent. A Custom Tab goes to exactly the page asked for (Google's app-password page
 * included), and Back returns to VSync.
 */
fun openUrl(context: android.content.Context, url: String) {
    val uri = Uri.parse(url)
    if (uri.scheme == "http" || uri.scheme == "https") {
        val tab = runCatching {
            androidx.browser.customtabs.CustomTabsIntent.Builder().setShowTitle(true).build()
                .also { if (context !is android.app.Activity) it.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                .launchUrl(context, uri)
        }
        if (tab.isSuccess) return
    }
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** Full sync: all student data, then the calendar. Records `lastSync`. */
object SyncAll {
    var running by mutableStateOf(false)
        private set

    suspend fun run(): String? {
        if (running || DemoMode.isOn) return null
        val c = App.credentials ?: return "Your saved login could not be read. Please log out and log in again."
        running = true
        return try {
            val saver = App.prefs.lowData
            var fresh = AuthRepo.fetchAll(c.registrationNumber, c.password, c.semSubId, maxRetries = 3, skipGrades = saver)
            // A data-saving refresh did not load grade history: keep the copy already saved.
            val kept = App.user?.profile?.gradeHistory
            if (saver && kept != null) fresh = fresh.copy(profile = fresh.profile.copy(gradeHistory = kept))
            App.updateUser(fresh)
            App.updatePrefs { it.copy(lastSync = System.currentTimeMillis()) }
            // The calendar is one request per month: low-data mode leaves it until it is opened.
            if (!saver) runCatching { CalendarRepo.refresh() }
            ClassWidget.refresh(App.context)
            null
        } catch (e: Throwable) {
            Failures.messageFor(e)
        } finally {
            running = false
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AccountTab() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile = App.user?.profile
    var confirmLogout by remember { mutableStateOf(false) }
    var pickSemester by remember { mutableStateOf(false) }
    // Kept out of the sheet: the sheet steps aside while a verification code is asked for, then comes back with the result.
    var switching by remember { mutableStateOf(false) }
    var switchError by remember { mutableStateOf<String?>(null) }
    var switchJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var showProfiles by remember { mutableStateOf(false) }

    Page("", back = false) {
      if (App.prefs.uiStyle == "dot") {
        DotSettingsBody(onPickSemester = { pickSemester = true }, onShowProfiles = { showProfiles = true }, onLogout = { confirmLogout = true })
      } else {
        // Pixel Settings style: a big cookie avatar with initials, the name, then segmented lists.
        val raw = profile?.studentName?.ifBlank { null } ?: App.credentials?.registrationNumber ?: "Student"
        val name = raw.trim().split(' ').filter { it.isNotBlank() }.joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }
        val initials = raw.trim().split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
        // The greeting lives here, and only here.
        val hour = LocalTime.now().hour
        val (from, to) = blobsFor(hour)
        Row(Modifier.fillMaxWidth().staggerIn(0, "acct"), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Detail(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)))
                Spacer(Modifier.height(2.dp))
                // Just the greeting: VTOP lists the surname first, so the name is not guessed at; it is right below.
                Text(greetingFor(hour), style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, lineHeight = 36.sp))
            }
            Spacer(Modifier.width(12.dp))
            BreathingBlob(from, to, size = 64.dp, container = MaterialTheme.colorScheme.tertiaryContainer, millis = 5200) {
                Icon(
                    when (hour) { in 6..16 -> Icons.Rounded.WbSunny; in 17..20 -> Icons.Rounded.WbTwilight; else -> Icons.Rounded.NightsStay },
                    null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        // The profile as one card: avatar, name, username and the semester.
        val scheme = MaterialTheme.colorScheme
        Box(
            Modifier.fillMaxWidth().staggerIn(1, "acct")
                .clip(CardShape).background(scheme.primaryContainer),
        ) {
            BreathingBlob(
                Blob.Cookie12, Blob.Sunny, Modifier.align(Alignment.TopEnd).offset(x = 60.dp, y = (-56).dp),
                size = 200.dp, container = scheme.onPrimaryContainer.copy(alpha = 0.07f), millis = 7000,
            )
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val photo = rememberProfilePhoto(profile?.photo.orEmpty())
                    ShapeTile(Blob.Cookie12, size = 76.dp, container = scheme.primary) {
                        if (photo != null) Image(photo, "Your photo", Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        else Text(initials, style = MaterialTheme.typography.headlineMedium, color = scheme.onPrimary)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.headlineSmall, color = scheme.onPrimaryContainer, maxLines = 2)
                        App.credentials?.registrationNumber?.let {
                            Text(it, style = MaterialTheme.typography.bodyLarge, color = scheme.onPrimaryContainer.copy(alpha = 0.75f))
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                // The semester: tap to change it.
                Row(
                    Modifier.clip(CircleShape).background(scheme.onPrimaryContainer.copy(alpha = 0.12f))
                        .clickable { pickSemester = true }.padding(start = 16.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.CalendarDays, null, Modifier.size(18.dp), tint = scheme.onPrimaryContainer)
                    Spacer(Modifier.width(8.dp))
                    Text(Semesters.selected()?.name ?: App.credentials?.semSubId ?: "Select semester", style = MaterialTheme.typography.labelLarge, color = scheme.onPrimaryContainer)
                    Spacer(Modifier.width(8.dp))
                    Icon(Lucide.Pencil, "Change semester", Modifier.size(15.dp), tint = scheme.onPrimaryContainer.copy(alpha = 0.8f))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Group("Account") {
            row {
                ListRow(
                    "Profiles", if (App.profiles.size > 1) "${App.profiles.size} accounts on this phone" else "Switch or add another account",
                    androidx.compose.material.icons.Icons.Rounded.Groups, onClick = { showProfiles = true },
                )
            }
            row { ListRow("Manage credentials", null, Lucide.KeyRound, onClick = { nav.push { ManageCredentialsPage() } }) }
            row {
                ListRow("Refresh all data", if (SyncAll.running) "Syncing with VTOP..." else null, Lucide.RefreshCw, chevron = false, onClick = {
                    scope.launch {
                        App.toast("Syncing with VTOP in the background...")
                        App.toast(SyncAll.run() ?: "Successfully synced with VTOP")
                    }
                })
            }
            row {
                val gmail = GmailOtpStore.read()
                ListRow("Automatic OTP Fetching", if (gmail != null && GmailOtpStore.isEnabled()) "On" else "Read your VTOP code from Gmail",
                    Lucide.MailCheck, onClick = { nav.push { OtpAutofetchPage() } })
            }
        }
        Group("Look and feel") {
            row { ListRow("Appearance", "Colours, dark mode, text size", Lucide.Moon, onClick = { nav.push { AppearancePage() } }) }
            row { ListRow("Customization", "Choose what each page shows", Lucide.Palette, onClick = { nav.push { CustomizationPage() } }) }
        }
        Group("Advanced") {
            row { ListRow("Technical", if (App.prefs.lowData) "Low-data mode is on" else "Data saver and diagnostics", Icons.Rounded.Tune, onClick = { nav.push { TechnicalPage() } }) }
        }
        Group("About") {
            row { ListRow("Website", null, Lucide.Globe, onClick = { openUrl(context, WEBSITE_URL) }) }
            row { ListRow("About", null, Lucide.Info, onClick = { nav.push { AboutPage() } }) }
        }
        Group {
            row { ListRow("Logout", null, Lucide.LogOut, titleColor = LocalStatus.current.danger, chevron = false, onClick = { confirmLogout = true }) }
        }
      }
    }

    if (showProfiles) ProfileSwitcherSheet { showProfiles = false }

    if (confirmLogout) {
        val logoutNote = if (App.profiles.size > 1) "This account's saved data is removed from this phone, and another profile is shown. Your other profiles are not affected."
        else "Your saved data on this phone is removed."
        if (App.prefs.uiStyle == "dot") com.minimallabs.vsync.ui.dot.DotAlert(
            "Log out?", onDismiss = { confirmLogout = false }, confirmLabel = "Log out", text = logoutNote, destructive = true,
            onConfirm = { confirmLogout = false; App.logout() },
        ) else ConfirmDialog("Log out?", { confirmLogout = false }, "Log out", logoutNote) { App.logout() }
    }

    // Switching semester can need a fresh login, and so a verification code. The code prompt lives in the activity window,
    // which a ModalBottomSheet (its own window, with a scrim) covers: so while a code is asked for, the sheet steps aside.
    val askingForCode = switching && OtpPrompt.state.isActive
    if (pickSemester && !askingForCode) {
        val semesters = remember { Semesters.all() }
        val dot = App.prefs.uiStyle == "dot"
        // Always closable: leaving while it works abandons the switch (and a pending code) instead of trapping the student.
        val dismissSheet: () -> Unit = {
            if (switching) {
                switchJob?.cancel(); switchJob = null
                OtpPrompt.cancel()
                switching = false
            }
            pickSemester = false
        }
        val sheetBody: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (dot) Text(
                    "SEMESTER", style = com.minimallabs.vsync.ui.dot.DotType.title.copy(fontSize = 28.sp, lineHeight = 32.sp),
                    modifier = Modifier.padding(start = 4.dp),
                ) else Text("Semester", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 4.dp))
                switchError?.let { if (dot) DotAccError(it) else ErrorLine(it) }
                if (switching) { if (dot) DotAccBusy() else CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally)) }
                if (semesters.isEmpty()) Detail("No semesters saved. Try again after the next sync.")
                else SemesterPicker(semesters, Semesters.selected()?.id) { s: SemesterInfo ->
                    if (switching) return@SemesterPicker
                    val c = App.credentials ?: return@SemesterPicker
                    switching = true; switchError = null
                    switchJob = scope.launch {
                        try {
                            val fresh = if (DemoMode.isOn) App.user!! else AuthRepo.fetchAll(c.registrationNumber, c.password, s.id)
                            Semesters.select(s.id)
                            App.updateCredentials(c.copy(semSubId = s.id))
                            App.updateUser(fresh)
                            App.updatePrefs { it.copy(lastSync = System.currentTimeMillis()) }
                            CalendarRepo.reset()
                            runCatching { CalendarRepo.ensureLoaded() }
                            pickSemester = false
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Throwable) {
                            switchError = Failures.messageFor(e)
                        } finally {
                            switching = false
                            switchJob = null
                        }
                    }
                }
            }
        }
        if (dot) com.minimallabs.vsync.ui.dot.DotSheet(dismissSheet, sheetBody)
        else ModalBottomSheet(onDismissRequest = dismissSheet, containerColor = MaterialTheme.colorScheme.background, content = sheetBody)
    }
}

/** The VTOP photo, decoded off the main thread once per photo; null while decoding or when there is none. */
@Composable
internal fun rememberProfilePhoto(base64: String): androidx.compose.ui.graphics.ImageBitmap? {
    val photo by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, base64) {
        value = if (base64.isBlank()) null else withContext(kotlinx.coroutines.Dispatchers.Default) {
            runCatching {
                val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
    }
    return photo
}

@Composable
fun AppearancePage() {
    if (App.prefs.uiStyle == "dot") { DotAppearancePage(); return }
    val p = App.prefs
    val context = LocalContext.current
    var icon by remember { mutableStateOf(runCatching { AppIcons.current(context) }.getOrDefault("default")) }
    val dot = p.uiStyle == "dot"
    Page("Appearance") {
        Text("Style", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 16.dp, top = 6.dp))
        com.minimallabs.vsync.ui.Segmented(listOf("Pixel", "Dot"), if (dot) 1 else 0) { i -> App.updatePrefs { it.copy(uiStyle = if (i == 1) "dot" else "pixel") } }
        Detail(
            if (dot) "Dot is in beta and experimental, so expect rough edges. Monochrome and true black, with dot-matrix type. Pixel brings back Material colours and soft shapes."
            else "Pixel: Material colours and soft shapes. Dot is a monochrome, dot-matrix look, in beta and experimental.",
            Modifier.padding(horizontal = 16.dp),
        )
        ThemeModeControl()
        if (dot) {
            Text("Font", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 16.dp, top = 6.dp))
            val fonts = listOf("roboto", "jetbrains", "geist")
            com.minimallabs.vsync.ui.Segmented(listOf("Roboto Mono", "JetBrains Mono", "Geist"), fonts.indexOf(p.dotFont).coerceAtLeast(0)) { i -> App.updatePrefs { it.copy(dotFont = fonts[i]) } }
            Detail("The face for text in the Dot style. The two mono faces set everything in one width; Geist keeps a proportional body.", Modifier.padding(horizontal = 16.dp))
        }
        if (!dot) {
            Text("Palette", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 16.dp, top = 6.dp))
            PalettePicker(Modifier.padding(vertical = 4.dp))
            Detail("Auto follows your phone: Rose in light mode, Cobalt in dark mode. The rest are fixed colours.", Modifier.padding(horizontal = 16.dp))
            Group {
                row { ListRow("Pure black", "In dark mode, for OLED screens", Icons.Rounded.DarkMode, checked = p.pureBlack, onCheckedChange = { on -> App.updatePrefs { it.copy(pureBlack = on) } }) }
            }
        }
        Group("Text size") {
            row {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("A", style = MaterialTheme.typography.bodySmall)
                    Slider(value = p.fontScale.toFloat(), onValueChange = { v -> App.updatePrefs { it.copy(fontScale = Math.round(v * 20) / 20.0) } },
                        valueRange = 0.9f..1.5f, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                    Text("A", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        Text("App icon", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 16.dp, top = 6.dp))
        AppIconPicker(icon) { v ->
            runCatching { AppIcons.set(context, v.key); icon = v.key; App.toast("App icon updated. It may take a few seconds to show up.") }
                .onFailure { App.toast("Could not change the app icon") }
        }
    }
}

/** The four launcher icons as a 2 x 2 of equal cards: the real icon, its name and a one-line note. */
@Composable
private fun AppIconPicker(selected: String, onPick: (AppIcons.Variant) -> Unit) {
    Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppIcons.all.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (v in pair) AppIconCard(v, v.key == selected, Modifier.weight(1f)) { onPick(v) }
            }
        }
    }
}

@Composable
private fun AppIconCard(v: AppIcons.Variant, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val container by androidx.compose.animation.animateColorAsState(if (on) scheme.primaryContainer else scheme.surfaceContainer, label = "iconCard")
    val ring by androidx.compose.animation.animateColorAsState(if (on) scheme.primary else Color.Transparent, label = "iconRing")
    val shape = RoundedCornerShape(30.dp)
    Column(
        modifier.softClickable(onClick).clip(shape).background(container).border(2.dp, ring, shape).padding(vertical = 18.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Every tile is the same size and the same shape, so only the ring and the tick tell which is chosen.
        Box(
            Modifier.size(92.dp).clip(RoundedCornerShape(28.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(v.from, v.to), androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Offset.Infinite)),
            contentAlignment = Alignment.Center,
        ) {
            if (v.mark == null) Image(
                painterResource(com.minimallabs.vsync.R.drawable.vsync_logo), v.label, Modifier.size(46.dp),
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White),
            ) else Image(painterResource(v.mark), v.label, Modifier.size(92.dp))
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (on) {
                Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = scheme.primary)
                Spacer(Modifier.width(4.dp))
            }
            Text(v.label, style = MaterialTheme.typography.titleMedium, color = if (on) scheme.onPrimaryContainer else scheme.onSurface, maxLines = 1)
        }
        Detail(v.note, maxLines = 1, color = (if (on) scheme.onPrimaryContainer else LocalTones.current.secondaryLabel).copy(alpha = 0.8f))
    }
}

@Composable
fun CustomizationPage() {
    if (App.prefs.uiStyle == "dot") { DotCustomizationPage(); return }
    val p = App.prefs
    Page("Customization") {
        FeatureGroup("For You", HomeSwitches)
        FeatureGroup("Pages shown", AcademicSwitches)
        Group("Outing", footer = "Lets the app submit a weekend outing after the usual Friday/Saturday deadline. VTOP may still refuse it.") {
            row { ListRow("Ignore weekend deadline", null, Icons.Rounded.FlightTakeoff, checked = p.bypassWeekendOutingRestriction, onCheckedChange = { on -> App.updatePrefs { it.copy(bypassWeekendOutingRestriction = on) } }) }
        }
    }
}

/** The builders, the stack, and nothing else. */
@Composable
internal fun AboutPage() {
    if (App.prefs.uiStyle == "dot") { DotAboutPage(); return }
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    Page("About") {
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BreathingBlob(Blob.Cookie, Blob.Sunny, size = 104.dp, container = scheme.primaryContainer) {
                Logo(50.dp, color = scheme.onPrimaryContainer)
            }
            Spacer(Modifier.height(14.dp))
            Text("V-Sync", style = MaterialTheme.typography.headlineMedium)
            Detail("Version ${BuildConfig.VERSION_NAME}")
        }
        AppCard(container = scheme.surfaceContainer) {
            Text("Native to Android", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Detail(
                "V-Sync is built in Kotlin, native to Android. A Rust scraper collects your data from VTOP, " +
                    "and everything is processed and stored locally, on your device only.",
            )
        }
        AppCard(container = scheme.surfaceContainer) {
            Text("How your OTP is fetched", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Detail(
                "A small Kotlin mail reader inside the app signs in to your own Gmail over a secure IMAP connection, " +
                    "using an app password you create. It looks only for the newest email from noreply.sdc@vitap.ac.in, " +
                    "read-only, and only while a login is waiting, then types the code into VTOP for you. " +
                    "No server of ours sits in between.",
            )
        }
        Text("Built by", style = MaterialTheme.typography.titleSmall, color = scheme.primary, modifier = Modifier.padding(start = 16.dp, top = 6.dp))
        Builder("Lynx", R.drawable.avatar_lynx) { openUrl(context, "https://github.com/Aditya-SSR") }
        Builder("dgk", R.drawable.avatar_dgk) { openUrl(context, "https://github.com/dgk1503") }
        Group(footer = "V-Sync is not affiliated with VIT-AP University.") {
            row { ListRow("Source code", null, Lucide.Code, onClick = { openUrl(context, REPO_URL) }) }
            row { ListRow("Website", null, Lucide.Globe, onClick = { openUrl(context, WEBSITE_URL) }) }
            row { ListRow("Privacy Policy", null, Lucide.ShieldCheck, onClick = { openUrl(context, PRIVACY_POLICY_URL) }) }
        }
    }
}

/** One of the people behind the app: their GitHub photo, name and handle. */
@Composable
private fun Builder(name: String, photo: Int, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().softClickable(onClick).clip(CardShape).background(scheme.surfaceContainer).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(photo), name, Modifier.size(64.dp).clip(CircleShape), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleLarge)
        }
        Icon(Lucide.ChevronRight, null, Modifier.size(22.dp), tint = scheme.onSurfaceVariant)
    }
}



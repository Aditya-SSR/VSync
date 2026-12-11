package com.minimallabs.vsync.feature.account

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.PRIVACY_POLICY_URL
import com.minimallabs.vsync.core.Semesters
import com.minimallabs.vsync.feature.auth.GmailOtpStore
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotChip
import com.minimallabs.vsync.ui.dot.DotGroup
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotRow
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The Settings tab in the Dot style: a dot-face title, one outlined profile card, then labelled,
 * segmented groups of rows. The sheets and dialogs stay in [AccountTab]; this only draws the page.
 */
@Composable
internal fun DotSettingsBody(onPickSemester: () -> Unit, onShowProfiles: () -> Unit, onLogout: () -> Unit) {
    val c = LocalDot.current
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile = App.user?.profile
    val hour = LocalTime.now().hour

    // Header: greeting and date as a mono line, then the title.
    Column(Modifier.padding(top = 6.dp)) {
        MonoLabel("${greetingFor(hour)} · ${LocalDate.now().format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH))}")
        Spacer(Modifier.height(6.dp))
        Text("SETTINGS", style = DotType.title, color = c.text, maxLines = 1)
    }

    // Profile: dotted-ring avatar, name, username, semester chip.
    val raw = profile?.studentName?.ifBlank { null } ?: App.credentials?.registrationNumber ?: "Student"
    val name = raw.trim().split(' ').filter { it.isNotBlank() }
        .joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }
    val initials = raw.trim().split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    DotCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DotRing(1f, size = 88.dp, dots = 36, threshold = null) {
                val photo = rememberProfilePhoto(profile?.photo.orEmpty())
                if (photo != null) Image(photo, "Your photo", Modifier.size(62.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                else Text(initials, style = DotType.cardTitle.copy(fontSize = 24.sp, lineHeight = 28.sp), color = c.text)
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = DotType.cardTitle, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                App.credentials?.registrationNumber?.let {
                    Spacer(Modifier.height(4.dp))
                    MonoLabel(it, color = c.textSecondary, style = DotType.data)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        DotChip(
            (Semesters.selected()?.name ?: App.credentials?.semSubId ?: "Select semester") + "  ▾",
            icon = DotIcons.Timetable, onClick = onPickSemester,
        )
    }

    DotGroup("Account") {
        row {
            DotRow(
                "Profiles", if (App.profiles.size > 1) null else "Switch or add another account", DotIcons.Profiles,
                value = if (App.profiles.size > 1) "${App.profiles.size} accounts" else null, onClick = onShowProfiles,
            )
        }
        row { DotRow("Manage credentials", null, DotIcons.Key, onClick = { nav.push { ManageCredentialsPage() } }) }
        row {
            DotRow(
                "Refresh all data", null, DotIcons.Sync, value = if (SyncAll.running) "Syncing…" else null, chevron = false,
                onClick = {
                    scope.launch {
                        App.toast("Syncing with VTOP in the background...")
                        App.toast(SyncAll.run() ?: "Successfully synced with VTOP")
                    }
                },
            )
        }
        row {
            val on = GmailOtpStore.read() != null && GmailOtpStore.isEnabled()
            DotRow(
                "Automatic OTP fetching", if (on) null else "Read your VTOP code from Gmail", DotIcons.Mail,
                value = if (on) "On" else null, onClick = { nav.push { OtpAutofetchPage() } },
            )
        }
    }

    DotGroup("Look and feel") {
        row { DotRow("Appearance", "Style, mode, text size", DotIcons.Appearance, value = "Dot", onClick = { nav.push { AppearancePage() } }) }
        row { DotRow("Customization", "Choose what each page shows", DotIcons.Customize, onClick = { nav.push { CustomizationPage() } }) }
    }

    DotGroup("Advanced") {
        row {
            DotRow(
                "Technical", if (App.prefs.lowData) "Low-data mode is on" else "Data saver and diagnostics",
                DotIcons.Technical, onClick = { nav.push { TechnicalPage() } },
            )
        }
    }

    DotGroup("About") {
        row { DotRow("Website", null, DotIcons.Web, value = "↗", chevron = false, onClick = { openUrl(context, WEBSITE_URL) }) }
        row { DotRow("Privacy policy", null, DotIcons.Privacy, value = "↗", chevron = false, onClick = { openUrl(context, PRIVACY_POLICY_URL) }) }
        row { DotRow("About", null, DotIcons.About, onClick = { nav.push { AboutPage() } }) }
    }

    DotGroup {
        row { DotRow("Log out", null, DotIcons.Logout, danger = true, chevron = false, onClick = onLogout) }
    }
}

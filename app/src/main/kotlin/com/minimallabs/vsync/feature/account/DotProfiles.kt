package com.minimallabs.vsync.feature.account

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Trash
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.ProfileSummary
import com.minimallabs.vsync.data.Credentials
import com.minimallabs.vsync.data.SemesterInfo
import com.minimallabs.vsync.feature.auth.SemesterGrouping
import com.minimallabs.vsync.feature.auth.SemesterYearList
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.dot.DotAlert
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotPillButton
import com.minimallabs.vsync.ui.dot.DotRing
import com.minimallabs.vsync.ui.dot.DotSheet
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.onLit
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked
import com.minimallabs.vsync.ui.rememberTicks

// ------------------------------------------------------------------ a field and a loader

/** An outlined text field: a mono label above, the value in the body face, "show / hide" for a password. */
@Composable
internal fun DotCredentialField(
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
    val c = LocalDot.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(22.dp)
    Column(modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.5f)) {
        MonoLabel(label, Modifier.padding(start = 8.dp, bottom = 8.dp), style = DotType.labelSmall)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(shape).background(c.surface)
                .border(if (focused) 1.5.dp else 1.dp, if (focused) c.text else c.outline, shape)
                .padding(start = 18.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = value, onValueChange = onChange, enabled = enabled, singleLine = true,
                textStyle = DotType.body.copy(color = c.text),
                cursorBrush = SolidColor(c.text),
                visualTransformation = if (secret && !show) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = keyboardOptions,
                keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
                modifier = Modifier.weight(1f).padding(vertical = 14.dp).onFocusChanged { focused = it.isFocused },
            )
            if (secret) {
                Spacer(Modifier.width(10.dp))
                MonoLabel(
                    if (show) "Hide" else "Show", color = c.textSecondary, style = DotType.labelSmall,
                    modifier = Modifier.clip(CircleShape).clickable(enabled = enabled, onClick = onToggleShow).padding(horizontal = 8.dp, vertical = 10.dp),
                )
            }
        }
    }
}

/** A row of five dots that light one after the other: something is loading. */
@Composable
internal fun DotAccBusy(label: String? = null, modifier: Modifier = Modifier) {
    val c = LocalDot.current
    val t by rememberInfiniteTransition(label = "busy").animateFloat(
        0f, 6f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart), label = "busyT",
    )
    Column(modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (i in 0 until 5) {
                val d = kotlin.math.abs(t - i - 0.5f)
                val on = (1f - d / 2f).coerceIn(0.15f, 1f)
                Box(Modifier.size(10.dp).clip(CircleShape).background(c.text.copy(alpha = on)))
            }
        }
        if (!label.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            MonoLabel(label, color = c.textSecondary, style = DotType.labelSmall)
        }
    }
}

// ------------------------------------------------------------------ the semester list

/** The semester list in the Dot style: one outlined card per year, tap a year to open it. */
@Composable
internal fun DotSemesterList(semesters: List<SemesterInfo>, selectedId: String?, onPick: (SemesterInfo) -> Unit) {
    val c = LocalDot.current
    val years = remember(semesters) { SemesterGrouping.group(semesters) }
    var open by remember(years) { mutableStateOf(years.firstOrNull { it.contains(selectedId) }?.label ?: years.firstOrNull()?.label) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (year in years) {
            val isOpen = open == year.label
            DotCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable { open = if (isOpen) null else year.label }.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(year.label, style = DotType.cardTitle, color = c.text, modifier = Modifier.weight(1f), maxLines = 1)
                    MonoLabel("${year.entries.size}", color = c.textTertiary, style = DotType.labelSmall)
                    Spacer(Modifier.width(12.dp))
                    MonoLabel(if (isOpen) "–" else "+", color = c.textSecondary, style = DotType.cardTitle)
                }
                AnimatedVisibility(isOpen) {
                    Column {
                        for (e in year.entries) {
                            DotDivider(Modifier.padding(horizontal = 20.dp))
                            val on = e.info.id == selectedId
                            Row(
                                Modifier.fillMaxWidth().clickable { onPick(e.info) }.padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(e.shortName, style = DotType.body, color = if (on) c.text else c.textSecondary, modifier = Modifier.weight(1f))
                                if (on) Box(Modifier.size(9.dp).clip(CircleShape).background(c.text))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The semester picker: the Dot list in the Dot style, the Pixel one otherwise. */
@Composable
internal fun SemesterPicker(semesters: List<SemesterInfo>, selectedId: String?, onPick: (SemesterInfo) -> Unit) {
    if (App.prefs.uiStyle == "dot") DotSemesterList(semesters, selectedId, onPick) else SemesterYearList(semesters, selectedId, onPick)
}

// ------------------------------------------------------------------ the profile switcher

private fun removeMessage(p: ProfileSummary): String {
    val only = App.profiles.size <= 1
    return when {
        p.id == App.activeProfileId && only -> "This is your only profile, so you will be signed out. Its saved data on this phone is deleted."
        p.id == App.activeProfileId -> "Its saved data and login are deleted from this phone, and another profile is shown instead."
        else -> "Its saved data and login are deleted from this phone. Your other profiles are not affected."
    }
}

/** The profiles on this phone as a Dot sheet: tap one to show it, add another, or remove one. Switching never calls VTOP. */
@Composable
internal fun DotProfileSwitcherSheet(onDismiss: () -> Unit) {
    val c = LocalDot.current
    val nav = LocalNav.current
    val ticks = rememberTicks()
    var removing by remember { mutableStateOf<ProfileSummary?>(null) }
    DotSheet(onDismiss) {
        Column(
            Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("PROFILES", style = DotType.title.copy(fontSize = 28.sp, lineHeight = 32.sp), color = c.text, modifier = Modifier.padding(start = 4.dp))
            Text(
                "Each profile keeps its own data on this phone. Switching never signs in by itself.",
                style = DotType.bodySmall, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            )
            App.profiles.forEach { p ->
                DotProfileRow(
                    p, active = p.id == App.activeProfileId,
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
            DotCard(Modifier.fillMaxWidth(), onClick = { onDismiss(); nav.push { AddProfilePage() } }, padding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val plus = remember { Lucide.Plus.restroked(1.4f) }
                    Box(Modifier.size(56.dp).clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(plus, null, Modifier.size(24.dp), tint = c.text)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Add profile", style = DotType.cardTitle, color = c.text, maxLines = 1)
                        Text("Sign in with another username", style = DotType.bodySmall, color = c.textSecondary, maxLines = 2)
                    }
                }
            }
        }
    }
    removing?.let { p ->
        DotAlert(
            "Remove ${p.display}?", onDismiss = { removing = null }, confirmLabel = "Remove", text = removeMessage(p), destructive = true,
            onConfirm = {
                removing = null
                App.removeProfile(p.id)
                nav.popToRoot()
                App.toast("Removed ${p.display}")
                onDismiss()
            },
        )
    }
}

@Composable
private fun DotProfileRow(p: ProfileSummary, active: Boolean, onSwitch: () -> Unit, onRemove: () -> Unit) {
    val c = LocalDot.current
    val ink = if (active) c.onLit else c.text
    val quiet = if (active) c.onLit.copy(alpha = 0.65f) else c.textSecondary
    val trash = remember { Lucide.Trash.restroked(1.4f) }
    DotCard(Modifier.fillMaxWidth(), onClick = onSwitch, inverted = active, padding = PaddingValues(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DotRing(
                1f, size = 56.dp, dots = 28, threshold = null,
                litColor = if (active) c.onLit else c.text, offColor = if (active) c.onLit.copy(alpha = 0.25f) else c.outline,
            ) {
                Text(p.initials, style = DotType.cardTitle.copy(fontSize = 15.sp, lineHeight = 18.sp), color = ink, maxLines = 1)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(p.display, style = DotType.cardTitle, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                MonoLabel(p.id, color = quiet, style = DotType.labelSmall)
            }
            if (active) {
                Spacer(Modifier.width(8.dp))
                MonoLabel("Showing", color = ink, style = DotType.labelSmall)
            }
            Box(
                Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) { Icon(trash, "Remove ${p.display}", Modifier.size(22.dp), tint = quiet) }
        }
    }
}

// ------------------------------------------------------------------ add a profile, manage credentials (content only)

/** The body of the Add-profile page in the Dot style. All state and logic stay in [AddProfilePage]. */
@Composable
internal fun DotAddProfileBody(
    reg: String, onReg: (String) -> Unit,
    password: String, onPassword: (String) -> Unit,
    show: Boolean, onToggleShow: () -> Unit,
    busy: Boolean, error: String?, status: String,
    semesters: List<SemesterInfo>?,
    keyboardId: KeyboardOptions, keyboardSecret: KeyboardOptions,
    onContinue: () -> Unit, onPick: (SemesterInfo) -> Unit, onReset: () -> Unit,
) {
    val c = LocalDot.current
    if (semesters == null) {
        DotCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val plus = remember { Lucide.Plus.restroked(1.4f) }
                Box(Modifier.size(48.dp).clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(plus, null, Modifier.size(22.dp), tint = c.text)
                }
                Spacer(Modifier.width(16.dp))
                Text(
                    "Your login is checked with VTOP, then saved encrypted on this phone, only for this profile.",
                    style = DotType.bodySmall, color = c.textSecondary, modifier = Modifier.weight(1f),
                )
            }
        }
        DotCredentialField(reg, onReg, "Username", enabled = !busy, keyboardOptions = keyboardId)
        DotCredentialField(
            password, onPassword, "Password", enabled = !busy, secret = true, show = show, onToggleShow = onToggleShow,
            keyboardOptions = keyboardSecret, onDone = onContinue,
        )
        if (error != null) DotAccError(error)
        DotPillButton(
            if (busy) "Checking" else "Continue", Modifier.fillMaxWidth(), filled = true,
            enabled = reg.isNotBlank() && password.isNotEmpty() && !busy, onClick = onContinue,
        )
        if (busy) DotAccBusy(status)
    } else {
        Text("Choose a semester", style = DotType.cardTitle, color = c.text)
        DotAccNote("You can change it later in Account.", Modifier.padding(horizontal = 0.dp))
        if (error != null) DotAccError(error)
        if (busy) DotAccBusy(status)
        else {
            DotSemesterList(semesters, null, onPick)
            DotPillButton("Use a different account", Modifier.fillMaxWidth(), onClick = onReset)
        }
    }
}

/** The body of the Credentials page in the Dot style. All state and logic stay in [ManageCredentialsPage]. */
@Composable
internal fun DotManageCredentialsBody(
    current: Credentials,
    reg: String, onReg: (String) -> Unit,
    password: String, onPassword: (String) -> Unit,
    show: Boolean, onToggleShow: () -> Unit,
    busy: Boolean, error: String?, demo: Boolean, regChanged: Boolean, canSave: Boolean,
    keyboardId: KeyboardOptions, keyboardSecret: KeyboardOptions,
    onSave: () -> Unit,
) {
    val c = LocalDot.current
    DotCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape), contentAlignment = Alignment.Center) {
                Icon(DotIcons.Key, null, Modifier.size(24.dp), tint = c.text)
            }
            Spacer(Modifier.width(16.dp))
            Text(
                current.registrationNumber, style = DotType.title.copy(fontSize = 26.sp, lineHeight = 30.sp), color = c.text,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(14.dp))
        DotDivider()
        Spacer(Modifier.height(12.dp))
        Text("Checked with VTOP before it is saved, then stored encrypted on this phone.", style = DotType.bodySmall, color = c.textSecondary)
    }
    if (demo) DotAccNote("The demo account has no real login to change.")
    DotCredentialField(reg, onReg, "Username", enabled = !busy && !demo, keyboardOptions = keyboardId)
    DotCredentialField(
        password, onPassword, "Password", enabled = !busy && !demo, secret = true, show = show, onToggleShow = onToggleShow,
        keyboardOptions = keyboardSecret, onDone = onSave,
    )
    if (regChanged && !demo) {
        Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.padding(top = 7.dp).size(7.dp).clip(CircleShape).background(c.accent))
            Spacer(Modifier.width(10.dp))
            Text("A different username replaces this profile's saved data with that account's.", style = DotType.bodySmall, color = c.textSecondary)
        }
    }
    if (error != null) DotAccError(error)
    DotPillButton(if (busy) "Checking" else "Save", Modifier.fillMaxWidth(), filled = true, enabled = canSave && !busy, onClick = onSave)
}

package com.minimallabs.vsync

import kotlinx.coroutines.launch
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.AppUpdates
import com.minimallabs.vsync.feature.academics.AcademicsTab
import com.minimallabs.vsync.feature.account.AccountTab
import com.minimallabs.vsync.feature.auth.AuthFailureDialog
import com.minimallabs.vsync.feature.auth.LoginScreen
import com.minimallabs.vsync.feature.auth.OnboardingScreen
import com.minimallabs.vsync.feature.auth.OtpOverlay
import com.minimallabs.vsync.feature.auth.OtpPrompt
import com.minimallabs.vsync.feature.calendar.CalendarRepo
import com.minimallabs.vsync.feature.dock.DockSettings
import com.minimallabs.vsync.feature.dock.ThumbDock
import com.minimallabs.vsync.feature.home.HomeTab
import com.minimallabs.vsync.feature.home.Milestones
import com.minimallabs.vsync.feature.mess.Mess
import com.minimallabs.vsync.feature.timetable.TimetableTab
import com.minimallabs.vsync.feature.widget.ClassWidget
import com.minimallabs.vsync.ui.FloatingTabBar
import com.minimallabs.vsync.ui.rememberNavBarScrollState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.minimallabs.vsync.ui.GlassRoot
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.Nav
import com.minimallabs.vsync.ui.NavHostLayer
import com.minimallabs.vsync.ui.TabItem
import com.minimallabs.vsync.ui.VSyncTheme
import com.minimallabs.vsync.ui.isDark

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!attached) {
            attached = true
            OtpPrompt.attach()
            runCatching { com.minimallabs.vsync.core.AppIcons.settle(applicationContext) }
            Milestones.load()
            DockSettings.load()
            com.minimallabs.vsync.core.Connectivity.start(applicationContext)
            Mess.load()
            com.minimallabs.vsync.feature.auth.LegacyImport.init(applicationContext)
            App.logoutHooks.add { CalendarRepo.reset(); Milestones.clear(); ClassWidget.refresh(App.context) }
            // Another account is now showing: its calendar loads fresh; countdowns stay (they are shared).
            App.switchHooks.add { CalendarRepo.reset(); ClassWidget.refresh(App.context) }
        }
        AppUpdates.check(this)
        if (BuildConfig.DEBUG && intent?.getBooleanExtra("preview_onboarding", false) == true) DevPreview.onboarding = true
        if (BuildConfig.DEBUG && intent?.getBooleanExtra("preview_notices", false) == true) DevPreview.notices = true
        if (BuildConfig.DEBUG) intent?.getStringExtra("preview_otp")?.let { OtpPrompt.debugPreview(it) }
        setContent {
            val dark = isDark(App.prefs, isSystemInDarkTheme())
            LaunchedEffect(dark) {
                // Edge to edge, transparent bars; only the icon brightness follows the theme.
                val clear = Color.Transparent.toArgb()
                enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear),
                    navigationBarStyle = if (dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear),
                )
            }
            VSyncTheme(App.prefs) { Root() }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (BuildConfig.DEBUG && intent.getBooleanExtra("preview_onboarding", false)) DevPreview.onboarding = true
        if (BuildConfig.DEBUG) intent.getStringExtra("preview_otp")?.let { OtpPrompt.debugPreview(it) }
        if (BuildConfig.DEBUG) debugCapture(intent)
    }

    /** Debug builds only: `--es capture_name x --es capture_path /vtop/... --es capture_mode get|post` saves that read-only page. */
    private fun debugCapture(i: Intent) {
        val name = i.getStringExtra("capture_name") ?: return
        val path = i.getStringExtra("capture_path") ?: return
        val mode = i.getStringExtra("capture_mode") ?: "get"
        val c = App.credentials ?: return
        App.scope.launch {
            val r = runCatching { App.session.execute(c.registrationNumber, c.password) { it.text("debug_capture", name, path, mode) } }
            android.util.Log.i("VSyncCapture", "$name $path -> ${r.getOrElse { "failed: " + it.message }}")
        }
    }

    override fun onStop() {
        super.onStop()
        ClassWidget.refresh(this)
    }

    private companion object { var attached = false }
}

/** Debug builds only: `adb shell am start ... --ez preview_onboarding true` shows the intro on top of the app. */
object DevPreview {
    var onboarding by androidx.compose.runtime.mutableStateOf(false)
    var notices by androidx.compose.runtime.mutableStateOf(false)
}

/** Which tab is showing; the dock and shortcuts set it too. */
object Tabs {
    var index by androidx.compose.runtime.mutableIntStateOf(0)
}

@Composable
private fun tabItems() = listOf(
    // Outline when idle, filled when selected.
    TabItem("For You", Icons.Outlined.Home, Icons.Rounded.Home),
    TabItem("Timetable", Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth),
    TabItem("Academics", Icons.Outlined.School, Icons.Rounded.School),
    TabItem("Account", Icons.Outlined.Person, Icons.Rounded.Person),
)

@Composable
private fun Root() {
    val nav = remember { Nav() }
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { App.toasts.collect { snack.showSnackbar(it) } }
    val signedIn = App.user != null
    LaunchedEffect(signedIn) { if (!signedIn) { nav.popToRoot(); Tabs.index = 0 } }
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val dockOn = signedIn && DockSettings.enabled

    CompositionLocalProvider(LocalNav provides nav) {
        Box(Modifier.fillMaxSize()) {
            Crossfade(
                when { signedIn -> 2; com.minimallabs.vsync.feature.auth.LegacyImport.active -> 3; App.prefs.setupSeen -> 1; else -> 0 }, label = "root",
            ) { screen ->
                when (screen) {
                    0 -> OnboardingScreen()
                    1 -> LoginScreen()
                    3 -> com.minimallabs.vsync.feature.auth.LegacyScreen()
                    // A new key per account: every page below starts clean for whoever is showing.
                    else -> androidx.compose.runtime.key(App.activeProfileId) { MainShell(keyboardOpen) }
                }
            }
            if (signedIn) NavHostLayer(nav)
            if (signedIn) com.minimallabs.vsync.ui.ConnectionBanner()
            if (dockOn && (!keyboardOpen || OtpPrompt.state.isActive)) ThumbDock()
            SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 92.dp))
            if (DevPreview.notices) androidx.compose.foundation.layout.Column(
                Modifier.fillMaxSize().background(androidx.compose.material3.MaterialTheme.colorScheme.background).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 56.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
            ) {
                com.minimallabs.vsync.ui.ErrorNotice("No internet connection. Check your Wi-Fi or mobile data and try again.", onRetry = {})
                com.minimallabs.vsync.ui.ErrorNotice("VTOP isn't reachable right now. Your internet is working, so VIT-AP's servers are most likely down or busy. Try again in a few minutes.", onRetry = {})
                com.minimallabs.vsync.ui.ErrorNotice("Your session has expired. The app will automatically retry with a fresh session.")
                com.minimallabs.vsync.ui.Notice("December's menu is over", "Upload this month's .xlsx from your email when it arrives.", com.minimallabs.vsync.ui.NoticeKind.Heads, action = "Upload new menu", onAction = {})
                androidx.compose.foundation.layout.Box(Modifier.height(200.dp)) {
                    com.minimallabs.vsync.feature.home.MilestoneCard(com.minimallabs.vsync.feature.home.Milestone("p1", "Project review", "Lab 3", System.currentTimeMillis() + 12L * 86_400_000L), System.currentTimeMillis(), 0)
                }
                androidx.compose.foundation.layout.Box(Modifier.height(200.dp)) {
                    com.minimallabs.vsync.feature.home.MilestoneCard(com.minimallabs.vsync.feature.home.Milestone("p2", "Goa trip", null, System.currentTimeMillis() + 5L * 3_600_000L), System.currentTimeMillis(), 1)
                }
                com.minimallabs.vsync.ui.Notice("Saved on this phone", "Nothing leaves your device.", com.minimallabs.vsync.ui.NoticeKind.Info)
            }
            if (DevPreview.onboarding) Box(Modifier.fillMaxSize()) { OnboardingScreen(onDone = { DevPreview.onboarding = false }) }
            com.minimallabs.vsync.feature.auth.OtpIsland(Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.statusBars).padding(start = 16.dp, end = 16.dp, top = 6.dp))
            // Above every page, like the Flutter overlay mounted over the Navigator.
            OtpOverlay(dockActive = dockOn)
            AuthFailureDialog()
        }
    }
}

@Composable
private fun MainShell(keyboardOpen: Boolean) {
    val holder = rememberSaveableStateHolder()
    val nav = LocalNav.current
    BackHandler(enabled = Tabs.index != 0 && nav.stack.isEmpty()) { Tabs.index = 0 }
    LaunchedEffect(Unit) { runCatching { CalendarRepo.ensureLoaded() } }
    // The tab bar slides away while a page scrolls down and returns the moment it scrolls up.
    val scroll = rememberNavBarScrollState()
    val density = LocalDensity.current
    val navInset = WindowInsets.navigationBars.getBottom(density)
    LaunchedEffect(navInset) { scroll.limit = with(density) { 104.dp.toPx() } + navInset }
    LaunchedEffect(Tabs.index) { scroll.show() }
    GlassRoot {
        // A quiet fade-through between tabs: the old one leaves fast, the new one settles in.
        AnimatedContent(
            Tabs.index,
            Modifier.fillMaxSize().nestedScroll(scroll.connection),
            transitionSpec = {
                (fadeIn(tween(240, delayMillis = 70)) + scaleIn(tween(240, delayMillis = 70), initialScale = 0.98f)) togetherWith
                    fadeOut(tween(90))
            },
            label = "tabs",
        ) { index ->
            holder.SaveableStateProvider(index) {
                when (index) {
                    0 -> HomeTab()
                    1 -> TimetableTab()
                    2 -> AcademicsTab()
                    else -> AccountTab()
                }
            }
        }
        AnimatedVisibility(
            !keyboardOpen, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
        ) {
            FloatingTabBar(tabItems(), Tabs.index, Modifier.navigationBarsPadding().padding(bottom = 10.dp), scroll) { Tabs.index = it }
        }
    }
}


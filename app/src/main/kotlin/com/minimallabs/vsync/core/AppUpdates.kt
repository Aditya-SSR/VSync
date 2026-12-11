package com.minimallabs.vsync.core

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import com.minimallabs.vsync.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * "Update to continue": when a newer version exists the app shows a full-screen [com.minimallabs.vsync.ui.UpdateScreen] and
 * nothing else until the student updates. Two sources, either one raises it:
 *  1. Play, for builds installed from the store (the Play update API says an update is waiting).
 *  2. `update.json` on the repo's main branch (`{"latest":"2.2.0"}`), for sideloaded builds and testers.
 * Both fail open: offline, an unreachable file or a build not from Play never blocks anyone.
 */
object AppUpdates {
    private const val PACKAGE = "com.minimallabs.vsync"
    private const val FEED = "https://raw.githubusercontent.com/Aditya-SSR/VSync-Kotlin/main/update.json"

    private var playAvailable by mutableStateOf(false)
    private var remoteLatest by mutableStateOf<String?>(null)
    private var preview by mutableStateOf<String?>(null)

    /** The version the update screen says is coming, when known. */
    val latest: String? get() = preview?.takeIf { it.isNotBlank() && it != "1" } ?: remoteLatest
    val required: Boolean get() = preview != null || playAvailable || remoteLatest != null

    private var manager: AppUpdateManager? = null
    private var playInfo: AppUpdateInfo? = null
    private var feedAt = 0L

    /** Called at launch and every time the app returns to the front. */
    fun check(activity: Activity) {
        runCatching {
            val m = manager ?: AppUpdateManagerFactory.create(activity).also { manager = it }
            m.appUpdateInfo.addOnSuccessListener { info ->
                playInfo = info
                when (info.updateAvailability()) {
                    UpdateAvailability.UPDATE_AVAILABLE -> playAvailable = true
                    // Left half way through Play's own update: carry on with it.
                    UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> runCatching {
                        m.startUpdateFlow(info, activity, AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build())
                    }
                    else -> playAvailable = false
                }
            }
        }
        val now = System.currentTimeMillis()
        if (now - feedAt < 10 * 60_000L) return
        feedAt = now
        App.scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    val c = URL(FEED).openConnection() as HttpURLConnection
                    c.connectTimeout = 6000; c.readTimeout = 6000; c.setRequestProperty("User-Agent", "VSync")
                    try { if (c.responseCode == 200) c.inputStream.bufferedReader().readText() else null } finally { c.disconnect() }
                }.getOrNull()
            } ?: return@launch
            val json = runCatching { JSONObject(text) }.getOrNull() ?: return@launch
            val latest = json.optString("latest").trim()
            if (latest.isNotEmpty() && isNewer(latest, BuildConfig.VERSION_NAME)) {
                remoteLatest = latest
            } else remoteLatest = null
        }
    }

    /** The Update button: Play's full-screen update when Play offers it, else the store page. */
    fun start(activity: Activity) {
        val info = playInfo
        val m = manager
        if (m != null && info != null && info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
            if (runCatching { m.startUpdateFlow(info, activity, AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()) }.isSuccess) return
        }
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$PACKAGE")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { activity.startActivity(market) }.isFailure) {
            runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$PACKAGE")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    /** Debug builds only: `--es preview_update 9.9.9` (or `1`) shows the screen without a real update. */
    fun debugPreview(version: String) { preview = version }

    /** 2.10.0 is newer than 2.9.1; a missing part counts as 0. */
    fun isNewer(candidate: String, current: String): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").split('.', '-').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val a = parts(candidate); val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}

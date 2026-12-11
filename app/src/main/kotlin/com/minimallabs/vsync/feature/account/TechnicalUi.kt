package com.minimallabs.vsync.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.bridge.Engine
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.Tuning
import com.minimallabs.vsync.core.deviceUserAgent
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.Group
import com.minimallabs.vsync.ui.ListRow
import com.minimallabs.vsync.ui.LocalStatus
import com.minimallabs.vsync.ui.Page
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Technical: what the scraper does on the network, and tools to see it. Everything here is about the
 * path between this phone and VTOP; nothing leaves the phone.
 */
@Composable
fun TechnicalPage() {
    if (App.prefs.uiStyle == "dot") { DotTechnicalPage(); return }
    val p = App.prefs
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var check by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<JsonObject?>(null) }
    var raw by remember { mutableStateOf("") }

    suspend fun reload() {
        raw = Engine.diagnostics()
        report = runCatching { Json.parseToJsonElement(raw).jsonObject }.getOrNull()
    }
    LaunchedEffect(Unit) { reload() }

    Page("Technical") {
        Group("Data", footer = "For slow or metered connections. A refresh skips grade history (your saved copy is kept) and the calendar, loads pages one at a time, and waits longer before giving up.") {
            row {
                ListRow(
                    "Low-data mode", if (p.lowData) "On" else "Off", Icons.Rounded.DataSaverOn,
                    checked = p.lowData, onCheckedChange = { on -> App.updatePrefs { it.copy(lowData = on) } },
                )
            }
        }

        Group("Network", footer = if (p.lowData) "Low-data mode is on, so pages load one at a time and the retry and timeout values are at least 2 tries and 60 s." else null) {
            row {
                ListRow(
                    "Load pages together", "Four pages at once", Icons.Rounded.Speed,
                    checked = p.parallelFetch && !p.lowData,
                    onCheckedChange = if (p.lowData) null else ({ on -> App.updatePrefs { it.copy(parallelFetch = on) } }),
                )
            }
            row {
                SliderRow(
                    "Retries", if (p.readRetries == 0) "Off" else "${p.readRetries} extra ${if (p.readRetries == 1) "try" else "tries"}",
                    p.readRetries.toFloat(), 0f..3f, 2,
                ) { v -> App.updatePrefs { it.copy(readRetries = v.toInt()) } }
            }
            row {
                SliderRow(
                    "Give up after", "${p.requestTimeoutSecs} s", p.requestTimeoutSecs.toFloat(), 15f..90f, 4,
                ) { v -> App.updatePrefs { it.copy(requestTimeoutSecs = Math.round(v / 15f) * 15) } }
            }
        }

        Group("Tools", footer = check) {
            row {
                ListRow(
                    "Test connection", if (checking) "Checking..." else "Time a request to VTOP", Icons.Rounded.NetworkCheck, chevron = false,
                    onClick = {
                        if (checking) return@ListRow
                        checking = true; check = null
                        scope.launch {
                            check = describeCheck(Engine.checkConnection(deviceUserAgent()))
                            checking = false
                            reload()
                        }
                    },
                )
            }
            row {
                ListRow(
                    "Copy diagnostics", "Method names and timings only", Icons.Rounded.ContentCopy, chevron = false,
                    onClick = { clipboard.setText(AnnotatedString(raw)); App.toast("Diagnostics copied") },
                )
            }
            row {
                ListRow(
                    "Reset to defaults", null, Icons.Rounded.RestartAlt, chevron = false,
                    onClick = {
                        App.updatePrefs { it.copy(lowData = false, parallelFetch = true, readRetries = Tuning.DEFAULT_RETRIES, requestTimeoutSecs = Tuning.DEFAULT_TIMEOUT) }
                        App.toast("Technical settings reset")
                    },
                )
            }
        }

        Diagnostics(report)
    }
}

@Composable
private fun SliderRow(title: String, value: String, current: Float, range: ClosedFloatingPointRange<Float>, steps: Int, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1)
            Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary, maxLines = 1, softWrap = false)
        }
        Slider(value = current, onValueChange = onChange, valueRange = range, steps = steps)
    }
}

/** The totals and the last few calls: a name, how long it took, how much came back. */
@Composable
private fun Diagnostics(report: JsonObject?) {
    val totals = report?.get("totals") as? JsonObject
    val recent = (report?.get("recent") as? JsonArray)?.mapNotNull { it as? JsonObject }?.takeLast(10)?.reversed().orEmpty()
    if (totals == null) return
    fun n(k: String) = totals[k]?.jsonPrimitive?.longOrNull ?: 0L
    Group("Since the app started", footer = "${n("calls")} calls, ${n("failures")} failed. ${n("httpRequests")} requests to VTOP, ${n("httpRetries")} retried. ${bytes(n("bytesIn"))} received.") {
        if (recent.isEmpty()) row { Detail("Nothing yet. Refresh or open a page.", Modifier.padding(16.dp)) }
        for (e in recent) row {
            val err = e["error"]?.jsonPrimitive?.contentOrNull
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(e["method"]?.jsonPrimitive?.contentOrNull.orEmpty().replace('_', ' '), style = MaterialTheme.typography.bodyMedium)
                val ms = e["ms"]?.jsonPrimitive?.longOrNull ?: 0L
                Text(
                    if (err != null) "$err · $ms ms" else "$ms ms · ${bytes(e["bytes"]?.jsonPrimitive?.longOrNull ?: 0L)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (err != null) LocalStatus.current.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

internal fun bytes(n: Long): String = when {
    n < 1024 -> "$n B"
    n < 1024 * 1024 -> "${n / 1024} KB"
    else -> String.format(java.util.Locale.ENGLISH, "%.1f MB", n / 1048576.0)
}

internal fun describeCheck(json: String): String {
    val o = runCatching { Json.parseToJsonElement(json).jsonObject }.getOrNull() ?: return "The check returned something unreadable."
    val ok = o["ok"]?.jsonPrimitive?.contentOrNull == "true"
    val total = o["totalMs"]?.jsonPrimitive?.intOrNull
    val headers = o["headersMs"]?.jsonPrimitive?.intOrNull
    return if (ok && total != null) "Reached VTOP: first reply in ${headers ?: total} ms, page in $total ms (${bytes(o["bytes"]?.jsonPrimitive?.longOrNull ?: 0L)})."
    else o["error"]?.jsonPrimitive?.contentOrNull ?: "VTOP answered with status ${o["status"]?.jsonPrimitive?.contentOrNull}."
}

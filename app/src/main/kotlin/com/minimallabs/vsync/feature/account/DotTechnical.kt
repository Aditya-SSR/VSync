package com.minimallabs.vsync.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Database
import com.composables.icons.lucide.Gauge
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Undo
import com.composables.icons.lucide.Wifi
import com.minimallabs.vsync.bridge.Engine
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.Tuning
import com.minimallabs.vsync.core.deviceUserAgent
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.dot.DotBar
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotGroup
import com.minimallabs.vsync.ui.dot.DotRow
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Technical in the Dot style: the network totals as one hero card, then dot-switch and dotted-stepper settings,
 * the tools, and the last calls. Same data and actions as [TechnicalPage].
 */
@Composable
internal fun DotTechnicalPage() {
    val p = App.prefs
    val c = LocalDot.current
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

    val iData = remember { Lucide.Database.restroked(1.4f) }
    val iGauge = remember { Lucide.Gauge.restroked(1.4f) }
    val iWifi = remember { Lucide.Wifi.restroked(1.4f) }
    val iCopy = remember { Lucide.Copy.restroked(1.4f) }
    val iUndo = remember { Lucide.Undo.restroked(1.4f) }

    Page("Technical", subtitle = "Network · data · diagnostics") {
        // Hero: what the scraper has done since the app started.
        val totals = report?.get("totals") as? JsonObject
        if (totals != null) {
            fun n(k: String) = totals[k]?.jsonPrimitive?.longOrNull ?: 0L
            val calls = n("calls")
            val failed = n("failures")
            DotCard {
                MonoLabel("Since the app started")
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$calls", style = DotType.statLarge, color = c.text, maxLines = 1)
                    Spacer(Modifier.width(8.dp))
                    Text("calls", style = DotType.cardTitle, color = c.textSecondary, modifier = Modifier.padding(bottom = 10.dp))
                }
                Spacer(Modifier.height(12.dp))
                DotBar(if (calls <= 0L) 1f else (calls - failed).toFloat() / calls, segments = 24, danger = failed > 0L)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth()) {
                    DotAccStat("Failed", "$failed", Modifier.weight(1f), danger = failed > 0L)
                    DotAccStat("Requests", "${n("httpRequests")}", Modifier.weight(1f))
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth()) {
                    DotAccStat("Retried", "${n("httpRetries")}", Modifier.weight(1f))
                    DotAccStat("Received", bytes(n("bytesIn")), Modifier.weight(1f))
                }
            }
        }

        Column {
            DotGroup("Data") {
                row {
                    DotRow(
                        "Low-data mode", if (p.lowData) "On" else "Off", iData,
                        checked = p.lowData, onCheckedChange = { on -> App.updatePrefs { it.copy(lowData = on) } },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            DotAccNote("For slow or metered connections. A refresh skips grade history (your saved copy is kept) and the calendar, loads pages one at a time, and waits longer before giving up.")
        }

        Column {
            DotGroup("Network") {
                row {
                    DotRow(
                        "Load pages together", "Four pages at once", iGauge,
                        checked = p.parallelFetch && !p.lowData,
                        onCheckedChange = if (p.lowData) null else ({ on -> App.updatePrefs { it.copy(parallelFetch = on) } }),
                    )
                }
                row {
                    DotStepRow(
                        "Retries", if (p.readRetries == 0) "Off" else "${p.readRetries} extra ${if (p.readRetries == 1) "try" else "tries"}",
                        4, p.readRetries.coerceIn(0, 3),
                    ) { i -> App.updatePrefs { it.copy(readRetries = i) } }
                }
                row {
                    DotStepRow(
                        "Give up after", "${p.requestTimeoutSecs} s",
                        6, Math.round((p.requestTimeoutSecs.coerceIn(15, 90) - 15) / 15f),
                    ) { i -> App.updatePrefs { it.copy(requestTimeoutSecs = 15 + 15 * i) } }
                }
            }
            if (p.lowData) {
                Spacer(Modifier.height(10.dp))
                DotAccNote("Low-data mode is on, so pages load one at a time and the retry and timeout values are at least 2 tries and 60 s.")
            }
        }

        Column {
            DotGroup("Tools") {
                row {
                    DotRow(
                        "Test connection", if (checking) "Checking..." else "Time a request to VTOP", iWifi, chevron = false,
                        onClick = {
                            if (checking) return@DotRow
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
                    DotRow(
                        "Copy diagnostics", "Method names and timings only", iCopy, chevron = false,
                        onClick = { clipboard.setText(AnnotatedString(raw)); App.toast("Diagnostics copied") },
                    )
                }
                row {
                    DotRow(
                        "Reset to defaults", null, iUndo, chevron = false,
                        onClick = {
                            App.updatePrefs { it.copy(lowData = false, parallelFetch = true, readRetries = Tuning.DEFAULT_RETRIES, requestTimeoutSecs = Tuning.DEFAULT_TIMEOUT) }
                            App.toast("Technical settings reset")
                        },
                    )
                }
            }
            check?.let {
                Spacer(Modifier.height(10.dp))
                DotAccNote(it)
            }
        }

        // The last calls: a name, how long it took, how much came back.
        if (totals != null) {
            val recent = (report?.get("recent") as? JsonArray)?.mapNotNull { it as? JsonObject }?.takeLast(10)?.reversed().orEmpty()
            DotCard {
                MonoLabel("Last calls")
                Spacer(Modifier.height(10.dp))
                if (recent.isEmpty()) Text("Nothing yet. Refresh or open a page.", style = DotType.bodySmall, color = c.textSecondary)
                recent.forEachIndexed { i, e ->
                    if (i > 0) DotDivider()
                    val err = e["error"]?.jsonPrimitive?.contentOrNull
                    val ms = e["ms"]?.jsonPrimitive?.longOrNull ?: 0L
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            e["method"]?.jsonPrimitive?.contentOrNull.orEmpty().replace('_', ' '),
                            style = DotType.bodySmall, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(10.dp))
                        MonoLabel(
                            if (err != null) "$err · $ms ms" else "$ms ms · ${bytes(e["bytes"]?.jsonPrimitive?.longOrNull ?: 0L)}",
                            modifier = Modifier.weight(1f, fill = false),
                            color = if (err != null) c.accent else c.textSecondary, style = DotType.labelSmall,
                        )
                    }
                }
            }
        }
    }
}

/** A small stat: a mono label over a value in the data face. */
@Composable
private fun DotAccStat(label: String, value: String, modifier: Modifier = Modifier, danger: Boolean = false) {
    val c = LocalDot.current
    Column(modifier) {
        MonoLabel(label, color = c.textTertiary, style = DotType.labelSmall)
        Spacer(Modifier.height(3.dp))
        Text(value, style = DotType.data, color = if (danger) c.accent else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A setting with a few steps: the title and the chosen value, then a dotted stepper. */
@Composable
private fun DotStepRow(title: String, value: String, count: Int, index: Int, onIndex: (Int) -> Unit) {
    val c = LocalDot.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = DotType.body, color = c.text, modifier = Modifier.weight(1f), maxLines = 1)
            Spacer(Modifier.width(10.dp))
            MonoLabel(value, color = c.textSecondary, style = DotType.labelSmall)
        }
        Spacer(Modifier.height(4.dp))
        DotAccSteps(count, index, onIndex)
    }
}

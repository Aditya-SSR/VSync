package com.minimallabs.vsync.feature.academics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Calculator
import com.composables.icons.lucide.CalendarX
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Rocket
import com.composables.icons.lucide.Wallet
import com.minimallabs.vsync.feature.gpa.GpaPlannerPage
import com.minimallabs.vsync.feature.skip.SkipPlannerPage
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotTileShape
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked

private class DotMoreItem(val icon: ImageVector, val title: String, val hint: String, val open: @Composable () -> Unit)

private val DotMoreSkipIcon: ImageVector by lazy { Lucide.CalendarX.restroked(1.4f) }
private val DotMoreGpaIcon: ImageVector by lazy { Lucide.Calculator.restroked(1.4f) }
private val DotMorePayIcon: ImageVector by lazy { Lucide.Wallet.restroked(1.4f) }
private val DotMoreCapIcon: ImageVector by lazy { Lucide.Rocket.restroked(1.4f) }

/**
 * More in the Dot style: the same four tools as a two-by-two grid of outlined tiles, each with a thin icon,
 * a running number and a one-line hint of what it does.
 */
@Composable
internal fun DotMorePage() {
    val c = LocalDot.current
    val nav = LocalNav.current
    val items = listOf(
        DotMoreItem(DotMoreSkipIcon, "Skip Planner", "What a day off costs") { SkipPlannerPage() },
        DotMoreItem(DotMoreGpaIcon, "GPA Planner", "Plan your next grades") { GpaPlannerPage() },
        DotMoreItem(DotMorePayIcon, "Payments", "Fees due and receipts") { PaymentsPage() },
        DotMoreItem(DotMoreCapIcon, "Capstone", "Project attendance") { CapstonePage() },
    )
    Page("More", subtitle = "${items.size} tools") {
        items.chunked(2).forEachIndexed { r, pair ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEachIndexed { k, t ->
                    DotCard(
                        Modifier.weight(1f).fillMaxHeight().heightIn(min = 164.dp),
                        onClick = { nav.push(t.open) }, shape = DotTileShape, padding = PaddingValues(18.dp),
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(t.icon, null, Modifier.size(26.dp), tint = c.text)
                            Spacer(Modifier.weight(1f))
                            MonoLabel("%02d".format(r * 2 + k + 1), color = c.textTertiary, style = DotType.labelSmall)
                        }
                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.height(20.dp))
                        Text(
                            t.title, style = DotType.body.copy(fontWeight = FontWeight.W500), color = c.text,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        MonoLabel(t.hint, style = DotType.labelSmall, color = c.textSecondary, maxLines = 2)
                    }
                }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

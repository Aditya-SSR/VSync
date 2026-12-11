package com.minimallabs.vsync.feature.academics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Receipt
import com.minimallabs.vsync.data.PaymentReceipt
import com.minimallabs.vsync.data.PendingPayment
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotGroup
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked
import java.util.Locale

private val DotPayReceiptIcon: ImageVector by lazy { Lucide.Receipt.restroked(1.4f) }

/** "95000" -> "₹95000"; text that already carries a symbol (or is blank) is left alone. */
private fun dotPayMoney(s: String): String {
    val t = s.trim()
    return if (t.isEmpty()) "-" else if (t.first().isDigit()) "₹$t" else t
}

private fun dotPayNumber(s: String): Long? = s.filter { it.isDigit() || it == '.' }.toDoubleOrNull()?.toLong()

/**
 * Payments in the Dot style: a hero with the total still due in the dot face (red while anything is due), one
 * outlined card per pending fee with its amount / fine / total, then the receipts as a segmented list.
 */
@Composable
internal fun DotPaymentsPage(
    pending: List<PendingPayment>?,
    pendingError: String?,
    receipts: List<PaymentReceipt>?,
    receiptsError: String?,
    loading: Boolean,
    onRefresh: () -> Unit,
) {
    val c = LocalDot.current
    Page("Payments", actions = { DotKitRefresh(loading, onRefresh) }) {
        DotKitSection("Pending")
        when {
            pending == null && pendingError != null -> DotKitError(pendingError)
            pending == null -> DotKitLoading(vertical = 24.dp)
            pending.isEmpty() -> DotCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(c.text))
                    Spacer(Modifier.width(12.dp))
                    MonoLabel("All clear", color = c.text)
                }
                Spacer(Modifier.height(10.dp))
                Text("Nothing is due.", style = DotType.body, color = c.textSecondary)
            }
            else -> {
                val amounts = pending.map { dotPayNumber(it.totalAmount) }
                val total = if (amounts.all { it != null }) amounts.sumOf { it ?: 0L } else null
                DotCard(Modifier.fillMaxWidth()) {
                    MonoLabel("Total due", style = DotType.labelSmall)
                    Spacer(Modifier.height(10.dp))
                    if (total != null) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            MonoLabel("₹", Modifier.padding(bottom = 10.dp, end = 6.dp), color = c.textSecondary, style = DotType.cardTitle)
                            val shown = String.format(Locale.US, "%,d", total)
                            Text(shown, style = if (shown.length > 8) DotType.stat else DotType.statLarge, color = if (total > 0) c.accent else c.text, maxLines = 1)
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    MonoLabel("${pending.size} pending ${if (pending.size == 1) "fee" else "fees"}", style = DotType.labelSmall, color = c.textSecondary)
                }
                for (x in pending) DotPayPendingCard(x)
            }
        }
        val r = receipts
        when {
            r == null && receiptsError != null -> { DotKitSection("Receipts"); DotKitError(receiptsError) }
            r == null -> { DotKitSection("Receipts"); DotKitLoading(vertical = 24.dp) }
            r.isEmpty() -> { DotKitSection("Receipts"); DotKitEmpty("No receipts yet", icon = DotPayReceiptIcon) }
            else -> DotGroup("Receipts") {
                for (x in r) row { DotPayReceiptRow(x) }
            }
        }
    }
}

@Composable
private fun DotPayPendingCard(x: PendingPayment) {
    val c = LocalDot.current
    DotCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), padding = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Text(x.feesHeads, style = DotType.cardTitle, color = c.text, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            DotKitTag(x.paymentStatus.ifBlank { "Unpaid" }, tone = c.accent, line = c.accent)
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DotPayFigure("Amount", dotPayMoney(x.amount), Modifier.weight(1f), c.text)
            DotPayFigure("Fine", dotPayMoney(x.fine), Modifier.weight(1f), c.text)
            DotPayFigure("Total", dotPayMoney(x.totalAmount), Modifier.weight(1f), c.text)
        }
        Spacer(Modifier.height(14.dp))
        DotDivider()
        Spacer(Modifier.height(8.dp))
        DotKitRow("Due by", x.endDate)
    }
}

@Composable
private fun DotPayFigure(label: String, value: String, modifier: Modifier, color: androidx.compose.ui.graphics.Color) {
    Column(modifier) {
        MonoLabel(label, style = DotType.labelSmall)
        Spacer(Modifier.height(4.dp))
        Text(value, style = DotType.data, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DotPayReceiptRow(x: PaymentReceipt) {
    val c = LocalDot.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Receipt ${x.receiptNumber}", style = DotType.body.copy(fontWeight = FontWeight.W500), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            MonoLabel("${x.date} · ${x.campusCode}", style = DotType.labelSmall, color = c.textSecondary)
            if (x.receiptNo.isNotBlank()) MonoLabel(x.receiptNo, style = DotType.labelSmall, color = c.textTertiary)
        }
        Spacer(Modifier.width(12.dp))
        Text("₹${x.amount}", style = DotType.data, color = c.text, maxLines = 1)
    }
}

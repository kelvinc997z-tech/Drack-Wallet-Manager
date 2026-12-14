package com.example.moneymanager

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.sp

/**
 * Kartu saldo Beranda gaya bersih (tema bawaan): kartu datar, angka besar, empat aksi di satu baris.
 * Semua nilai dan aksi sama dengan kartu 3D untuk tema khusus; hanya tampilannya yang beda.
 */
@Composable
fun CleanBalanceCard(
    total: Long,
    breakdown: String,
    cashflow: Long,
    isSurplus: Boolean,
    hidden: Boolean,
    streak: Streak = Streak(0, 0, false),
    onToggleHide: () -> Unit,
    onExpense: () -> Unit,
    onIncome: () -> Unit,
    onTransfer: () -> Unit,
    onAnalytics: () -> Unit
) {
    GlassCard(Modifier.fillMaxWidth().testTag("okx_balance_hero")) {
        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
        FlowRow(Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Total Nilai Aset"), color = appTextDim(), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                AppIcon(
                    emoji = if (hidden) "🙈" else "👁",
                    tint = appTextDim(),
                    size = 16.dp,
                    contentDescription = if (hidden) tr("Tampilkan saldo") else tr("Sembunyikan saldo"),
                    modifier = Modifier.clip(CircleShape).clickable { onToggleHide() }
                )
                StreakBadge(streak, tint = appTextDim())
            }
            Box(
                Modifier.clip(RoundedCornerShape(50))
                    .background((if (isSurplus) appIncomeColor() else appExpenseColor()).copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                AnimatedRp(value = cashflow, hide = false, color = if (isSurplus) appIncomeColor() else appExpenseColor(), fontSize = 11.sp, fontWeight = FontWeight.Bold, prefix = if (isSurplus) "+ " else "- ", suffix = tr(" bulan ini"), once = "home_cashflow")
            }
        }
        Spacer(Modifier.height(6.dp))
        AnimatedRp(value = total, hide = hidden, color = appTextPrimary(), fontSize = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp, once = "home_total")
        Spacer(Modifier.height(2.dp))
        Text(breakdown, color = appTextDim(), fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))
        // Gaya aplikasi bank digital: satu baris pintasan bulat dengan label di bawahnya
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BankQuickAction(Modifier.weight(1f), tr("Pengeluaran"), "okx_btn_send", filled = true, onClick = onExpense) { TxGlyph(TxKind.EXPENSE, it, 22.dp) }
            BankQuickAction(Modifier.weight(1f), tr("Pemasukan"), "okx_btn_receive", onClick = onIncome) { TxGlyph(TxKind.INCOME, it, 22.dp) }
            BankQuickAction(Modifier.weight(1f), tr("Transfer"), "okx_btn_transfer", onClick = onTransfer) { TxGlyph(TxKind.TRANSFER, it, 22.dp) }
            BankQuickAction(Modifier.weight(1f), tr("Analisis"), "okx_btn_analytics", onClick = onAnalytics) { AppIcon("📊", tint = it, size = 22.dp) }
        }
    }
}

/** Pintasan bulat ala aplikasi bank digital: lingkaran 52dp berisi ikon, label satu baris di bawahnya. */
@Composable
private fun BankQuickAction(modifier: Modifier, label: String, tag: String, filled: Boolean = false, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val ink = appTextPrimary()
    val onInk = if (ink.luminance() > 0.5f) Color(0xFF14111F) else Color.White
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 4.dp).testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(if (filled) ink else Hairline.copy(alpha = 0.09f)), contentAlignment = Alignment.Center) { icon(if (filled) onInk else ink) }
        Text(label, color = ink, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
    }
}

@Composable
internal fun CleanActionTile(
    modifier: Modifier,
    label: String,
    tag: String,
    filled: Boolean = false,
    onClick: () -> Unit,
    ink: Color = appTextPrimary(),
    icon: @Composable (Color) -> Unit
) {
    val onInk = if (ink.luminance() > 0.5f) Color(0xFF14111F) else Color.White
    Row(
        modifier.height(48.dp).clip(RoundedCornerShape(50))
            .background(if (filled) ink else if (ThemeState.theme == null) Hairline.copy(alpha = 0.07f) else ink.copy(alpha = 0.2f))
            .then(if (ThemeState.theme != null && !filled) Modifier.border(1.dp, ink.copy(alpha = 0.4f), RoundedCornerShape(50)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) { icon(if (filled) onInk else ink) }
        Text(label, color = if (filled) onInk else ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

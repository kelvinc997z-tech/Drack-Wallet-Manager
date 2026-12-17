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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

/**
 * Permukaan kartu "onyx" (tema bawaan Ivory & Onyx): hitam hangat bergradasi tipis seperti kartu logam,
 * kilau sampanye samar di kanan atas, dan garis tepi sampanye yang memudar. Sama di mode terang dan gelap,
 * jadi satu-satunya gradasi di layar ada di kartu saldo (DESIGN.md).
 * [sheen] 0..1 = posisi kilau cahaya yang menyapu kartu sekali saat tampil.
 */
fun Modifier.onyxSurface(shape: androidx.compose.ui.graphics.Shape, sheen: Float = 1f): Modifier = this
    .shadow(18.dp, shape, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.45f))
    .clip(shape)
    .background(Brush.verticalGradient(listOf(Lux.HeroTop, Lux.HeroBottom)))
    .drawBehind {
        // Cahaya sampanye lembut di sudut kanan atas
        val c = Offset(size.width * 0.92f, -size.height * 0.1f)
        drawCircle(Brush.radialGradient(listOf(Lux.HeroRim.copy(alpha = 0.16f), Color.Transparent), c, size.width * 0.7f), size.width * 0.7f, c)
        // Kilau diagonal yang menyapu sekali (berhenti di luar kartu)
        if (sheen < 1f) {
            val x = -size.width * 0.5f + sheen * size.width * 2f
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.07f), Color.Transparent),
                    start = Offset(x - size.width * 0.25f, 0f), end = Offset(x + size.width * 0.25f, size.height)
                )
            )
        }
    }
    .border(
        1.dp,
        Brush.linearGradient(listOf(Lux.HeroRim.copy(alpha = 0.55f), Color.White.copy(alpha = 0.04f), Lux.HeroRim.copy(alpha = 0.22f))),
        shape
    )

/**
 * Kartu saldo Beranda (tema bawaan): kartu onyx, saldo besar dengan angka tabular, empat aksi bulat di satu baris.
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
    val shape = RoundedCornerShape(30.dp)
    // Kilau menyapu kartu sekali saat Beranda dibuka (langsung selesai bila "kurangi gerakan")
    val sheen = rememberOneShot(millis = 1600, delayMs = 250)
    Column(
        Modifier.fillMaxWidth().onyxSurface(shape, sheen).padding(20.dp).testTag("okx_balance_hero")
    ) {
        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
        FlowRow(Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Total Nilai Aset"), color = Lux.HeroDim, fontSize = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp)
                AppIcon(
                    emoji = if (hidden) "🙈" else "👁",
                    tint = Lux.HeroDim,
                    size = 16.dp,
                    contentDescription = if (hidden) tr("Tampilkan saldo") else tr("Sembunyikan saldo"),
                    modifier = Modifier.minimumInteractiveComponentSize().clip(CircleShape).clickable(role = androidx.compose.ui.semantics.Role.Button) { onToggleHide() }
                )
                StreakBadge(streak, tint = Lux.HeroRim)
            }
            // Arus kas bulan ini: hijau/merah hanya untuk arti uang
            val flow = if (isSurplus) Mint else Coral
            Box(
                Modifier.clip(RoundedCornerShape(50))
                    .background(flow.copy(alpha = 0.14f))
                    .border(1.dp, flow.copy(alpha = 0.22f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                AnimatedRp(value = cashflow, hide = false, color = flow, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, prefix = if (isSurplus) "+ " else "- ", suffix = tr(" bulan ini"), once = "home_cashflow")
            }
        }
        Spacer(Modifier.height(10.dp))
        AnimatedRp(value = total, hide = hidden, color = Lux.HeroInk, fontSize = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.2).sp, once = "home_total")
        Spacer(Modifier.height(4.dp))
        Text(breakdown, color = Lux.HeroDim, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        // Garis rambut pemisah, lalu empat aksi bulat sejajar
        Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, Lux.HeroRim.copy(alpha = 0.28f), Color.Transparent))))
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth()) {
            OnyxAction(Modifier.weight(1f), tr("Pengeluaran"), "okx_btn_send", filled = true, onClick = onExpense) { TxGlyph(TxKind.EXPENSE, it, 20.dp) }
            OnyxAction(Modifier.weight(1f), tr("Pemasukan"), "okx_btn_receive", onClick = onIncome) { TxGlyph(TxKind.INCOME, it, 20.dp) }
            OnyxAction(Modifier.weight(1f), tr("Transfer"), "okx_btn_transfer", onClick = onTransfer) { TxGlyph(TxKind.TRANSFER, it, 20.dp) }
            OnyxAction(Modifier.weight(1f), tr("Analisis"), "okx_btn_analytics", onClick = onAnalytics) { AppIcon("📊", tint = it, size = 20.dp) }
        }
    }
}

/** Aksi bulat di kartu onyx: lingkaran 54dp (pertama berisi gading, lainnya kaca gelap) dengan label di bawahnya. */
@Composable
private fun OnyxAction(modifier: Modifier, label: String, tag: String, filled: Boolean = false, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val fg = if (filled) Lux.IvoryInk else Lux.HeroInk
    Column(
        modifier.pressScale(targetScale = 0.94f, onClick = onClick).semantics(mergeDescendants = true) { role = androidx.compose.ui.semantics.Role.Button }.testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier.size(54.dp).clip(CircleShape)
                .background(if (filled) Lux.HeroInk else Color.White.copy(alpha = 0.07f))
                .border(1.dp, if (filled) Color.Transparent else Color.White.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center
        ) { icon(fg) }
        Text(label, color = Lux.HeroDim, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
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

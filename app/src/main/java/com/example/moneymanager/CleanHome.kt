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
import androidx.compose.material3.Icon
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
 * Permukaan kartu "Volt" (tema bawaan): bidang limau terang bergradasi tipis, cahaya lila lembut di pojok
 * kanan bawah, kilau putih di tepi atas, dan tepi putih tipis. Sama di mode terang dan gelap, jadi kartu saldo
 * selalu jadi titik paling cerah di Beranda (DESIGN.md). Teks dan ikon di atasnya selalu tinta.
 * [sheen] 0..1 = posisi kilau cahaya yang menyapu kartu sekali saat tampil.
 */
fun Modifier.voltSurface(shape: androidx.compose.ui.graphics.Shape, sheen: Float = 1f): Modifier = this
    .shadow(20.dp, shape, ambientColor = Fresh.Volt.copy(alpha = 0.45f), spotColor = Color.Black.copy(alpha = 0.22f))
    .clip(shape)
    .background(Brush.verticalGradient(listOf(Fresh.HeroTop, Fresh.HeroBottom)))
    .drawBehind {
        // Cahaya lila lembut di pojok kanan bawah dan kilau putih di kiri atas
        val c = Offset(size.width * 1.02f, size.height * 1.05f)
        drawCircle(Brush.radialGradient(listOf(Fresh.HeroRim.copy(alpha = 0.55f), Color.Transparent), c, size.width * 0.62f), size.width * 0.62f, c)
        val w = Offset(size.width * 0.08f, -size.height * 0.15f)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.40f), Color.Transparent), w, size.width * 0.55f), size.width * 0.55f, w)
        // Kilau diagonal yang menyapu sekali (berhenti di luar kartu)
        if (sheen < 1f) {
            val x = -size.width * 0.5f + sheen * size.width * 2f
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.38f), Color.Transparent),
                    start = Offset(x - size.width * 0.25f, 0f), end = Offset(x + size.width * 0.25f, size.height)
                )
            )
        }
    }
    .border(
        1.dp,
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.35f))),
        shape
    )

/**
 * Kartu saldo Beranda (tema bawaan): kartu Volt, saldo besar dengan angka tabular, empat aksi bulat di satu baris.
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
        Modifier.fillMaxWidth().voltSurface(shape, sheen).padding(20.dp).testTag("okx_balance_hero")
    ) {
        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
        FlowRow(Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Total Nilai Aset"), color = Fresh.HeroDim, fontSize = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp)
                AppIcon(
                    emoji = if (hidden) "🙈" else "👁",
                    tint = Fresh.HeroDim,
                    size = 16.dp,
                    contentDescription = if (hidden) tr("Tampilkan saldo") else tr("Sembunyikan saldo"),
                    modifier = Modifier.minimumInteractiveComponentSize().clip(CircleShape).clickable(role = androidx.compose.ui.semantics.Role.Button) { onToggleHide() }
                )
                StreakBadge(streak, tint = Fresh.HeroInk)
            }
            // Arus kas bulan ini. Di atas limau, hijau/merah tidak terbaca, jadi artinya dibawa tanda dan panah.
            Row(
                Modifier.clip(RoundedCornerShape(50))
                    .background(Fresh.HeroInk.copy(alpha = 0.08f))
                    .padding(start = 6.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppIcon(if (isSurplus) "↗" else "↘", tint = Fresh.HeroInk, size = 14.dp)
                AnimatedRp(value = cashflow, hide = false, color = Fresh.HeroInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, prefix = if (isSurplus) "+ " else "- ", suffix = tr(" bulan ini"), once = "home_cashflow")
            }
        }
        Spacer(Modifier.height(10.dp))
        AnimatedRp(value = total, hide = hidden, color = Fresh.HeroInk, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.4).sp, once = "home_total", fontFamily = displayFont())
        Spacer(Modifier.height(4.dp))
        Text(breakdown, color = Fresh.HeroDim, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        // Garis rambut pemisah, lalu empat aksi bulat sejajar
        Box(Modifier.fillMaxWidth().height(1.dp).background(Fresh.HeroInk.copy(alpha = 0.10f)))
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth()) {
            VoltAction(Modifier.weight(1f), tr("Pengeluaran"), "okx_btn_send", filled = true, onClick = onExpense) { Icon(Ph.ArrowUpRightBold, null, tint = it, modifier = Modifier.size(22.dp)) }
            VoltAction(Modifier.weight(1f), tr("Pemasukan"), "okx_btn_receive", onClick = onIncome) { Icon(Ph.ArrowDownLeftBold, null, tint = it, modifier = Modifier.size(22.dp)) }
            VoltAction(Modifier.weight(1f), tr("Transfer"), "okx_btn_transfer", onClick = onTransfer) { Icon(Ph.ArrowsLeftRightBold, null, tint = it, modifier = Modifier.size(22.dp)) }
            VoltAction(Modifier.weight(1f), tr("Analisis"), "okx_btn_analytics", onClick = onAnalytics) { Icon(Ph.ChartPieSliceBold, null, tint = it, modifier = Modifier.size(22.dp)) }
        }
    }
}

/** Aksi bulat di kartu Volt: lingkaran 54dp (pertama tinta dengan ikon limau, lainnya kaca putih) dengan label di bawahnya. */
@Composable
private fun VoltAction(modifier: Modifier, label: String, tag: String, filled: Boolean = false, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val fg = if (filled) Fresh.Volt else Fresh.HeroInk
    Column(
        modifier.pressScale(targetScale = 0.94f, onClick = onClick).semantics(mergeDescendants = true) { role = androidx.compose.ui.semantics.Role.Button }.testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier.size(54.dp).clip(CircleShape)
                .background(if (filled) Fresh.HeroInk else Color.White.copy(alpha = 0.45f))
                .border(1.dp, if (filled) Color.Transparent else Color.White.copy(alpha = 0.70f), CircleShape),
            contentAlignment = Alignment.Center
        ) { icon(fg) }
        Text(label, color = Fresh.HeroDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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

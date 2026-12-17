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
 * Permukaan kartu "Embun" (tema bawaan): lembaran kaca besar. Terang = putih berembun dengan sedikit mint
 * di atas dan pasir di bawah; gelap = grafit dengan kilau sage tipis. Tepi putih tipis, bayangan lembut.
 * Tidak ada warna mencolok; kartu terasa mahal karena lapisan, bukan karena warna.
 * [sheen] 0..1 = posisi kilau cahaya yang menyapu kartu sekali saat tampil.
 */
fun Modifier.embunSurface(shape: androidx.compose.ui.graphics.Shape, sheen: Float = 1f): Modifier {
    val dark = ThemeState.isDark
    return this
        .shadow(if (dark) 18.dp else 24.dp, shape, ambientColor = if (dark) Color.Black.copy(alpha = 0.5f) else Fresh.LightShadow.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = if (dark) 0.4f else 0.14f))
        .clip(shape)
        .background(
            if (dark) Brush.verticalGradient(listOf(Color(0xFF232A26), Color(0xFF1A1F1C)))
            else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.86f), Fresh.Mist.copy(alpha = 0.78f), Fresh.Sand.copy(alpha = 0.70f)))
        )
        .drawBehind {
            // Embun: satu cahaya lembut di kiri atas
            val o = Offset(size.width * 0.15f, -size.height * 0.1f)
            val r = size.width * 0.7f
            drawCircle(Brush.radialGradient(listOf((if (dark) Fresh.DarkAccent.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.55f)), Color.Transparent), o, r), r, o)
            // Kilau diagonal yang menyapu sekali (berhenti di luar kartu)
            if (sheen < 1f) {
                val x = -size.width * 0.5f + sheen * size.width * 2f
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = if (dark) 0.08f else 0.45f), Color.Transparent),
                        start = Offset(x - size.width * 0.25f, 0f), end = Offset(x + size.width * 0.25f, size.height)
                    )
                )
            }
        }
        .border(
            1.dp,
            Brush.verticalGradient(
                if (dark) listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.03f))
                else listOf(Color.White, Color.White.copy(alpha = 0.35f))
            ),
            shape
        )
}

/**
 * Kartu saldo Beranda (tema bawaan): lembaran kaca Embun, judul dengan kata terakhir tebal, saldo besar tipis dengan angka tabular, empat aksi bulat kecil.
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
    val shape = RoundedCornerShape(34.dp)
    val dark = ThemeState.isDark
    val heroInk = Fresh.heroInk(dark)
    val heroDim = Fresh.heroDim(dark)
    // Kilau menyapu kartu sekali saat Beranda dibuka (langsung selesai bila "kurangi gerakan")
    val sheen = rememberOneShot(millis = 1600, delayMs = 250)
    Column(
        Modifier.fillMaxWidth().embunSurface(shape, sheen).padding(20.dp).testTag("okx_balance_hero")
    ) {
        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
        FlowRow(Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(emphasis(tr("Total Nilai Aset")), color = heroInk, fontSize = 17.sp, letterSpacing = (-0.2).sp)
                AppIcon(
                    emoji = if (hidden) "🙈" else "👁",
                    tint = heroDim,
                    size = 16.dp,
                    contentDescription = if (hidden) tr("Tampilkan saldo") else tr("Sembunyikan saldo"),
                    modifier = Modifier.minimumInteractiveComponentSize().clip(CircleShape).clickable(role = androidx.compose.ui.semantics.Role.Button) { onToggleHide() }
                )
                StreakBadge(streak, tint = heroInk)
            }
            // Arus kas bulan ini. Di atas kaca, hijau/merah tidak terbaca, jadi artinya dibawa tanda dan panah.
            Row(
                Modifier.clip(RoundedCornerShape(50))
                    .background(heroInk.copy(alpha = 0.06f))
                    .padding(start = 6.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppIcon(if (isSurplus) "↗" else "↘", tint = heroInk, size = 14.dp)
                AnimatedRp(value = cashflow, hide = false, color = heroInk, fontSize = 11.sp, fontWeight = FontWeight.Medium, prefix = if (isSurplus) "+ " else "- ", suffix = tr(" bulan ini"), once = "home_cashflow")
            }
        }
        Spacer(Modifier.height(10.dp))
        AnimatedRp(value = total, hide = hidden, color = heroInk, fontSize = 44.sp, fontWeight = FontWeight.Light, letterSpacing = (-1.6).sp, once = "home_total", fontFamily = displayFont())
        Spacer(Modifier.height(4.dp))
        Text(breakdown, color = heroDim, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        // Garis rambut pemisah, lalu empat aksi bulat kecil sejajar
        Box(Modifier.fillMaxWidth().height(1.dp).background(heroInk.copy(alpha = 0.08f)))
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth()) {
            DrackAction(Modifier.weight(1f), tr("Pengeluaran"), "okx_btn_send", filled = true, onClick = onExpense) { Icon(Ph.ArrowUpRight, null, tint = it, modifier = Modifier.size(22.dp)) }
            DrackAction(Modifier.weight(1f), tr("Pemasukan"), "okx_btn_receive", onClick = onIncome) { Icon(Ph.ArrowDownLeft, null, tint = it, modifier = Modifier.size(22.dp)) }
            DrackAction(Modifier.weight(1f), tr("Transfer"), "okx_btn_transfer", onClick = onTransfer) { Icon(Ph.ArrowsLeftRight, null, tint = it, modifier = Modifier.size(22.dp)) }
            DrackAction(Modifier.weight(1f), tr("Analisis"), "okx_btn_analytics", onClick = onAnalytics) { Icon(Ph.ChartPieSlice, null, tint = it, modifier = Modifier.size(22.dp)) }
        }
    }
}

/** Aksi di kartu Embun: lingkaran 52dp (pertama tinta/gading, lainnya kaca) dengan label tipis di bawahnya. */
@Composable
private fun DrackAction(modifier: Modifier, label: String, tag: String, filled: Boolean = false, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val dark = ThemeState.isDark
    val fg = if (filled) (if (dark) Fresh.LightInk else Color.White) else Fresh.heroInk(dark)
    val tile = CircleShape
    Column(
        modifier.pressScale(targetScale = 0.94f, onClick = onClick).semantics(mergeDescendants = true) { role = androidx.compose.ui.semantics.Role.Button }.testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier.size(52.dp).clip(tile)
                .background(if (filled) (if (dark) Fresh.Ivory else Fresh.LightInk) else if (dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.70f))
                .border(1.dp, if (filled) Color.Transparent else if (dark) Color.White.copy(alpha = 0.10f) else Color.White, tile),
            contentAlignment = Alignment.Center
        ) { icon(fg) }
        Text(label, color = Fresh.heroDim(dark), fontSize = 12.sp, fontWeight = FontWeight.Normal, maxLines = 1)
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

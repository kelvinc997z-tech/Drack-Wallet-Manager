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
 * Bentuk khas Drack: sudut asimetris, besar di kiri atas dan kanan bawah, kecil di dua sudut lainnya.
 * Dipakai di kartu saldo dan kantong aset supaya langsung terlihat beda dari kartu biasa.
 */
fun drackCardShape(big: androidx.compose.ui.unit.Dp = 34.dp, small: androidx.compose.ui.unit.Dp = 12.dp) =
    RoundedCornerShape(topStart = big, topEnd = small, bottomEnd = big, bottomStart = small)

/**
 * Permukaan kartu "Prisma" (tema bawaan): dasar putih dengan kilau pastel seperti kartu hologram
 * (air laut kiri atas, biru es kanan atas, persik kiri bawah, merah muda kanan bawah), kilau putih
 * di tengah, dan tepi putih tipis. Sama di mode terang dan gelap. Teks dan ikon di atasnya selalu tinta.
 * [sheen] 0..1 = posisi kilau cahaya yang menyapu kartu sekali saat tampil.
 */
fun Modifier.prismSurface(shape: androidx.compose.ui.graphics.Shape, sheen: Float = 1f): Modifier = this
    .shadow(20.dp, shape, ambientColor = Fresh.Ice.copy(alpha = 0.55f), spotColor = Color.Black.copy(alpha = 0.20f))
    .clip(shape)
    .background(Fresh.HeroBase)
    .drawBehind {
        val r = size.maxDimension * 0.75f
        fun blob(c: Color, x: Float, y: Float, a: Float) {
            val o = Offset(size.width * x, size.height * y)
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha = a), Color.Transparent), o, r), r, o)
        }
        blob(Fresh.Aqua, 0.0f, 0.0f, 0.95f)
        blob(Fresh.Ice, 1.0f, 0.05f, 0.95f)
        blob(Fresh.Peach, 0.1f, 1.05f, 0.90f)
        blob(Fresh.Pink, 0.95f, 1.0f, 0.85f)
        val w = Offset(size.width * 0.5f, size.height * 0.35f)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent), w, size.width * 0.45f), size.width * 0.45f, w)
        // Kilau diagonal yang menyapu sekali (berhenti di luar kartu)
        if (sheen < 1f) {
            val x = -size.width * 0.5f + sheen * size.width * 2f
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                    start = Offset(x - size.width * 0.25f, 0f), end = Offset(x + size.width * 0.25f, size.height)
                )
            )
        }
    }
    .border(
        1.dp,
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.90f), Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.60f))),
        shape
    )

/**
 * Kartu saldo Beranda (tema bawaan): kartu prisma bersudut asimetris, saldo besar dengan angka tabular, empat aksi kotak membulat.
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
    val shape = drackCardShape()
    // Kilau menyapu kartu sekali saat Beranda dibuka (langsung selesai bila "kurangi gerakan")
    val sheen = rememberOneShot(millis = 1600, delayMs = 250)
    Column(
        Modifier.fillMaxWidth().prismSurface(shape, sheen).padding(20.dp).testTag("okx_balance_hero")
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
            // Arus kas bulan ini. Di atas pastel, hijau/merah tidak terbaca, jadi artinya dibawa tanda dan panah.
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
        // Garis rambut pemisah, lalu empat aksi kotak membulat sejajar
        Box(Modifier.fillMaxWidth().height(1.dp).background(Fresh.HeroInk.copy(alpha = 0.10f)))
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth()) {
            DrackAction(Modifier.weight(1f), tr("Pengeluaran"), "okx_btn_send", filled = true, onClick = onExpense) { Icon(Ph.ArrowUpRightBold, null, tint = it, modifier = Modifier.size(22.dp)) }
            DrackAction(Modifier.weight(1f), tr("Pemasukan"), "okx_btn_receive", onClick = onIncome) { Icon(Ph.ArrowDownLeftBold, null, tint = it, modifier = Modifier.size(22.dp)) }
            DrackAction(Modifier.weight(1f), tr("Transfer"), "okx_btn_transfer", onClick = onTransfer) { Icon(Ph.ArrowsLeftRightBold, null, tint = it, modifier = Modifier.size(22.dp)) }
            DrackAction(Modifier.weight(1f), tr("Analisis"), "okx_btn_analytics", onClick = onAnalytics) { Icon(Ph.ChartPieSliceBold, null, tint = it, modifier = Modifier.size(22.dp)) }
        }
    }
}

/** Aksi di kartu prisma: kotak membulat 54dp (pertama kobalt dengan ikon putih, lainnya kaca putih) dengan label di bawahnya. */
@Composable
private fun DrackAction(modifier: Modifier, label: String, tag: String, filled: Boolean = false, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val fg = if (filled) Color.White else Fresh.HeroInk
    val tile = RoundedCornerShape(18.dp)
    Column(
        modifier.pressScale(targetScale = 0.94f, onClick = onClick).semantics(mergeDescendants = true) { role = androidx.compose.ui.semantics.Role.Button }.testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier.size(54.dp).clip(tile)
                .background(if (filled) Fresh.Cobalt else Color.White.copy(alpha = 0.55f))
                .border(1.dp, if (filled) Color.Transparent else Color.White.copy(alpha = 0.85f), tile),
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

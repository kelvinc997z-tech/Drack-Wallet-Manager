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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.withStyle

/**
 * Permukaan kartu putih "Embun Segar" (tema bawaan): lembaran kaca putih yang bersih. Terang = putih dengan
 * sedikit krem di bawah; gelap = grafit dengan kilau tipis. Tepi putih tipis, bayangan lembut.
 * [sheen] 0..1 = posisi kilau cahaya yang menyapu kartu sekali saat tampil.
 */
fun Modifier.embunSurface(shape: androidx.compose.ui.graphics.Shape, sheen: Float = 1f): Modifier {
    val dark = ThemeState.isDark
    return this
        .shadow(if (dark) 18.dp else 20.dp, shape, ambientColor = if (dark) Color.Black.copy(alpha = 0.5f) else Fresh.LightShadow.copy(alpha = 0.22f), spotColor = Color.Black.copy(alpha = if (dark) 0.4f else 0.10f))
        .clip(shape)
        .background(
            if (dark) Brush.verticalGradient(listOf(Color(0xFF232A26), Color(0xFF1A1F1C)))
            else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.94f), Fresh.LightSurface.copy(alpha = 0.90f)))
        )
        .drawBehind { drawSheen(sheen, if (dark) 0.08f else 0.45f) }
        .border(
            1.dp,
            Brush.verticalGradient(
                if (dark) listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.03f))
                else listOf(Color.White, Color.White.copy(alpha = 0.35f))
            ),
            shape
        )
}

/** Kilau diagonal yang menyapu sekali (berhenti di luar kartu). */
private fun DrawScope.drawSheen(sheen: Float, alpha: Float) {
    if (sheen >= 1f) return
    val x = -size.width * 0.5f + sheen * size.width * 2f
    drawRect(
        Brush.linearGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = alpha), Color.Transparent),
            start = Offset(x - size.width * 0.25f, 0f), end = Offset(x + size.width * 0.25f, size.height)
        )
    )
}

/**
 * Blok warna pastel "Embun Segar": bidang warna penuh dengan hiasan yang digambar sendiri
 * (bulatan organik warna lebih tua, garis lengkung putih tipis, titik putih, bintang kecil, dan untuk kartu saldo setangkai daun).
 * Teks di atasnya selalu tinta gelap. [seed] mengubah letak hiasan supaya tiap ubin tidak kembar.
 */
fun Modifier.freshBlock(shape: androidx.compose.ui.graphics.Shape, fill: Color, deep: Color, seed: Int = 0, sheen: Float = 1f, sprig: Boolean = false): Modifier {
    val dark = ThemeState.isDark
    return this
        .shadow(if (dark) 14.dp else 16.dp, shape, ambientColor = deep.copy(alpha = if (dark) 0.25f else 0.45f), spotColor = Color.Black.copy(alpha = if (dark) 0.35f else 0.10f))
        .clip(shape)
        .background(fill)
        .drawBehind {
            drawFreshDecor(deep, seed, sprig)
            drawSheen(sheen, 0.40f)
        }
}

/** Hiasan blok pastel. Semua bentuk dihitung dari ukuran kartu, jadi tetap pas di layar sempit maupun lebar. */
internal fun DrawScope.drawFreshDecor(deep: Color, seed: Int, sprig: Boolean) {
    if (Fresh.Decor == FreshDecor.PEACH) { drawPeachDecor(deep, seed, sprig); return }
    val w = size.width
    val h = size.height
    val flip = seed % 2 == 1
    fun x(f: Float) = if (flip) w * (1f - f) else w * f
    // 1. Bulatan organik besar, sebagian keluar dari kartu
    val c = Offset(x(0.90f), h * (if (seed % 3 == 2) 0.85f else 0.10f))
    val r = maxOf(w, h) * (if (sprig) 0.36f else 0.42f)
    val wobble = floatArrayOf(1.00f, 0.82f, 1.08f, 0.90f, 1.04f, 0.86f)
    val pts = (0 until 6).map { i ->
        val a = Math.toRadians((i * 60.0) + seed * 23.0)
        val k = r * wobble[(i + seed) % 6]
        Offset(c.x + (kotlin.math.cos(a) * k).toFloat(), c.y + (kotlin.math.sin(a) * k).toFloat())
    }
    val blob = Path().apply {
        moveTo((pts[5].x + pts[0].x) / 2f, (pts[5].y + pts[0].y) / 2f)
        for (i in 0 until 6) {
            val p = pts[i]; val n = pts[(i + 1) % 6]
            quadraticTo(p.x, p.y, (p.x + n.x) / 2f, (p.y + n.y) / 2f)
        }
        close()
    }
    drawPath(blob, deep.copy(alpha = 0.75f))
    // 2. Garis lengkung putih tipis yang melintas kartu
    val line = 1.3.dp.toPx()
    val wave = Path().apply {
        moveTo(x(-0.05f), h * 0.78f)
        cubicTo(x(0.30f), h * 0.42f, x(0.62f), h * 1.08f, x(1.08f), h * 0.50f)
    }
    drawPath(wave, Color.White.copy(alpha = 0.75f), style = Stroke(line, cap = StrokeCap.Round))
    // 3. Lingkaran garis besar yang terpotong tepi kartu
    drawCircle(Color.White.copy(alpha = 0.55f), radius = w * 0.34f, center = Offset(x(0.08f), h * 1.05f), style = Stroke(line))
    // 4. Titik putih kecil di atas garis lengkung + bintang kecil
    drawCircle(Color.White, radius = 4.5.dp.toPx(), center = Offset(x(0.47f), h * 0.745f))
    drawSparkle(Offset(x(0.70f), h * 0.20f), 6.dp.toPx(), Fresh.HeroInk.copy(alpha = 0.55f))
    // 5. Setangkai daun garis (khusus kartu saldo): tumbuh dari bawah kanan
    if (sprig) {
        val base = Offset(x(0.93f), h * 1.02f)
        val tip = Offset(x(0.80f), h * 0.42f)
        val stem = Path().apply { moveTo(base.x, base.y); quadraticTo(x(0.95f), h * 0.66f, tip.x, tip.y) }
        val ink = Fresh.HeroInk.copy(alpha = 0.70f)
        drawPath(stem, ink, style = Stroke(line, cap = StrokeCap.Round))
        val leaves = listOf(0.30f to 1, 0.52f to -1, 0.74f to 1, 0.95f to -1)
        for ((t, side) in leaves) {
            // titik di batang (kurva kuadrat) lalu daun lonjong ke samping
            val u = 1f - t
            val px = u * u * base.x + 2 * u * t * x(0.95f) + t * t * tip.x
            val py = u * u * base.y + 2 * u * t * (h * 0.66f) + t * t * tip.y
            val len = w * 0.075f * (1.1f - t * 0.35f)
            val dir = (if (flip) -side else side).toFloat()
            val end = Offset(px + dir * len, py - len * 0.55f)
            val leaf = Path().apply {
                moveTo(px, py)
                quadraticTo(px + dir * len * 0.2f, py - len * 0.75f, end.x, end.y)
                quadraticTo(px + dir * len * 0.85f, py + len * 0.05f, px, py)
                close()
            }
            drawPath(leaf, deep)
            drawPath(leaf, ink, style = Stroke(line * 0.85f, join = StrokeJoin.Round))
        }
    }
}

/**
 * Hiasan "Peach Daun": bulatan besar warna tua yang terpotong tepi, pelepah daun palem, garis lengkung putih tipis
 * dan satu titik putih di atas garis. Kartu saldo ([big]) mendapat dua pelepah yang lebih besar.
 */
internal fun DrawScope.drawPeachDecor(deep: Color, seed: Int, big: Boolean) {
    val w = size.width
    val h = size.height
    val flip = seed % 2 == 1
    fun x(f: Float) = if (flip) w * (1f - f) else w * f
    val line = 1.2.dp.toPx()
    // 1. Bulatan besar warna tua, sebagian keluar kartu
    drawCircle(deep, radius = maxOf(w, h) * (if (big) 0.40f else 0.55f), center = Offset(x(if (big) 0.98f else 1.02f), h * (if (big) -0.02f else 0.02f)))
    // 2. Pelepah daun: sage tua di ubin terang, sage muda di kartu saldo sage
    val leaf = if (big) Fresh.TileA.copy(alpha = 0.92f) else Fresh.Leaf.copy(alpha = 0.88f)
    if (big) {
        drawFrond(Offset(x(1.04f), h * 1.04f), Offset(x(0.86f), h * 0.70f), Offset(x(0.70f), h * 0.20f), w * 0.11f, leaf, pairs = 9, flip = flip)
        drawFrond(Offset(x(1.06f), h * 0.80f), Offset(x(0.96f), h * 0.55f), Offset(x(0.93f), h * 0.12f), w * 0.07f, leaf.copy(alpha = 0.55f), pairs = 7, flip = flip)
    } else {
        drawFrond(Offset(x(1.05f), h * 1.06f), Offset(x(0.86f), h * 0.86f), Offset(x(0.66f), h * 0.42f), w * 0.15f, leaf, pairs = 6, flip = flip)
    }
    // 3. Garis lengkung putih tipis dan satu titik putih
    val arc = Path().apply {
        moveTo(x(-0.05f), h * 0.92f)
        cubicTo(x(0.25f), h * 0.55f, x(0.55f), h * 0.62f, x(1.05f), h * 0.30f)
    }
    drawPath(arc, Color.White.copy(alpha = 0.8f), style = Stroke(line, cap = StrokeCap.Round))
    drawCircle(Color.White, radius = 4.dp.toPx(), center = Offset(x(0.62f), h * 0.545f))
}

/** Satu pelepah daun palem: batang kurva kuadrat dengan anak daun runcing berpasangan yang makin pendek ke ujung. */
internal fun DrawScope.drawFrond(base: Offset, ctrl: Offset, tip: Offset, leafLen: Float, color: Color, pairs: Int, flip: Boolean = false) {
    val stem = Path().apply { moveTo(base.x, base.y); quadraticTo(ctrl.x, ctrl.y, tip.x, tip.y) }
    drawPath(stem, color, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
    for (i in 1..pairs) {
        val t = i / (pairs + 1f)
        val u = 1f - t
        val px = u * u * base.x + 2 * u * t * ctrl.x + t * t * tip.x
        val py = u * u * base.y + 2 * u * t * ctrl.y + t * t * tip.y
        var tx = 2 * u * (ctrl.x - base.x) + 2 * t * (tip.x - ctrl.x)
        var ty = 2 * u * (ctrl.y - base.y) + 2 * t * (tip.y - ctrl.y)
        val tl = kotlin.math.sqrt(tx * tx + ty * ty).coerceAtLeast(0.001f)
        tx /= tl; ty /= tl
        val len = leafLen * (1.05f - 0.55f * t)
        for (side in intArrayOf(-1, 1)) {
            val sd = if (flip) -side else side
            var dx = tx * 0.6f + (-ty) * sd
            var dy = ty * 0.6f + tx * sd
            val dl = kotlin.math.sqrt(dx * dx + dy * dy)
            dx /= dl; dy /= dl
            val ex = px + dx * len
            val ey = py + dy * len
            val wv = len * 0.17f
            val nx = -dy * wv
            val ny = dx * wv
            val mx = px + dx * len * 0.45f
            val my = py + dy * len * 0.45f
            val leaflet = Path().apply {
                moveTo(px, py)
                quadraticTo(mx + nx, my + ny, ex, ey)
                quadraticTo(mx - nx, my - ny, px, py)
                close()
            }
            drawPath(leaflet, color)
        }
    }
}

/** Latar "Peach Daun": dua bulatan salem besar yang terpotong tepi layar dan garis lengkung putih tipis. Statis. */
internal fun DrawScope.drawPeachBackdrop(dark: Boolean) {
    val g = Fresh.glows(dark)
    val w = size.width
    val h = size.height
    drawCircle(g[0], radius = w * 0.62f, center = Offset(w * 1.02f, h * 0.02f))
    drawCircle(g[1], radius = w * 0.48f, center = Offset(-w * 0.12f, h * 0.70f))
    val line = Stroke(1.2.dp.toPx())
    val white = Color.White.copy(alpha = if (dark) 0.06f else 0.85f)
    drawCircle(white, radius = w * 0.78f, center = Offset(w * 0.10f, h * 0.30f), style = line)
    drawCircle(white, radius = w * 0.55f, center = Offset(w * 1.05f, h * 0.86f), style = line)
}

/** Bintang empat sudut kecil (hiasan). */
private fun DrawScope.drawSparkle(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticTo(c.x, c.y, c.x + r, c.y)
        quadraticTo(c.x, c.y, c.x, c.y + r)
        quadraticTo(c.x, c.y, c.x - r, c.y)
        quadraticTo(c.x, c.y, c.x, c.y - r)
        close()
    }
    drawPath(p, color)
}

/**
 * Sapaan di atas Beranda (tema bawaan): "Halo," tipis lalu nama tebal, dengan satu baris kecil di bawahnya.
 * Nama diambil dari akun; tanpa akun cukup "Halo!".
 */
@Composable
fun FreshGreeting(name: String?) {
    val dark = ThemeState.isDark
    val ink = if (dark) Fresh.DarkInk else Fresh.LightInk
    val dim = if (dark) Fresh.DarkDim else Fresh.LightDim
    val first = name?.trim()?.split(" ")?.firstOrNull()?.takeIf { it.isNotBlank() }?.take(18)
    Column(Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp, bottom = 2.dp).testTag("home_greeting")) {
        Text(
            androidx.compose.ui.text.buildAnnotatedString {
                if (first != null) {
                    withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Light)) { append(tr("Halo,") + " ") }
                    withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.SemiBold)) { append("$first!") }
                } else withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.SemiBold)) { append(tr("Halo!")) }
            },
            color = ink, fontSize = 30.sp, letterSpacing = (-0.6).sp, lineHeight = 34.sp, fontFamily = displayFont()
        )
        Spacer(Modifier.height(2.dp))
        Text(freshLabel(tr("Mau catat apa hari ini?")), color = dim, fontSize = if (Fresh.CapsLabels) 11.sp else 14.sp, letterSpacing = freshLabelTracking(0f).sp)
    }
}

/**
 * Kartu saldo Beranda (tema bawaan): blok hijau pucuk dengan hiasan daun dan garis lengkung,
 * saldo besar tipis dengan angka tabular, lalu tombol pil hitam "Catat pengeluaran".
 * Pemasukan, Transfer dan Analisis ada di ubin warna tepat di bawah kartu ([FreshActionTiles]).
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
    val shape = RoundedCornerShape(32.dp)
    val heroInk = Fresh.HeroInk
    val heroDim = Fresh.HeroDim
    // Kilau menyapu kartu sekali saat Beranda dibuka (langsung selesai bila "kurangi gerakan")
    val sheen = rememberOneShot(millis = 1600, delayMs = 250)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            Modifier.fillMaxWidth().freshBlock(shape, Fresh.Hero, Fresh.HeroDeep, seed = 0, sheen = sheen, sprig = true).padding(22.dp).testTag("okx_balance_hero")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (Fresh.CapsLabels) Text(freshLabel(tr("Total Nilai Aset")), color = heroInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = freshLabelTracking().sp)
                else Text(emphasis(tr("Total Nilai Aset")), color = heroInk, fontSize = 15.sp, letterSpacing = (-0.1).sp)
                AppIcon(
                    emoji = if (hidden) "🙈" else "👁",
                    tint = heroDim,
                    size = 16.dp,
                    contentDescription = if (hidden) tr("Tampilkan saldo") else tr("Sembunyikan saldo"),
                    modifier = Modifier.minimumInteractiveComponentSize().clip(CircleShape).clickable(role = androidx.compose.ui.semantics.Role.Button) { onToggleHide() }
                )
                StreakBadge(streak, tint = heroInk)
            }
            AnimatedRp(value = total, hide = hidden, color = heroInk, fontSize = 40.sp, fontWeight = FontWeight.Light, letterSpacing = (-1.4).sp, once = "home_total", fontFamily = displayFont())
            Spacer(Modifier.height(4.dp))
            // Lebar dibatasi supaya teks tidak menabrak hiasan daun di kanan
            Text(breakdown, color = heroDim, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(0.78f))
            Spacer(Modifier.height(10.dp))
            // Arus kas bulan ini: pil putih. Artinya dibawa tanda dan panah, bukan warna.
            Row(
                Modifier.clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.62f))
                    .padding(start = 8.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppIcon(if (isSurplus) "↗" else "↘", tint = heroInk, size = 14.dp)
                AnimatedRp(value = cashflow, hide = false, color = heroInk, fontSize = 11.sp, fontWeight = FontWeight.Medium, prefix = if (isSurplus) "+ " else "- ", suffix = tr(" bulan ini"), once = "home_cashflow")
            }
            Spacer(Modifier.height(18.dp))
            // Tombol utama: pil hitam
            Row(
                Modifier.height(50.dp)
                    .pressScale(targetScale = 0.96f, onClick = onExpense)
                    .shadow(10.dp, RoundedCornerShape(50), spotColor = Color.Black.copy(alpha = 0.25f))
                    .clip(RoundedCornerShape(50))
                    .background(Fresh.LightInk)
                    .semantics(mergeDescendants = true) { role = androidx.compose.ui.semantics.Role.Button }
                    .padding(start = 8.dp, end = 22.dp)
                    .testTag("okx_btn_send"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Peach Daun: lingkaran salem kontras di atas kartu sage; Embun: hijau pucuk
                Box(Modifier.size(34.dp).clip(CircleShape).background(if (Fresh.Decor == FreshDecor.PEACH) Fresh.TileB else Fresh.Hero), contentAlignment = Alignment.Center) {
                    Icon(Ph.Plus, null, tint = Fresh.LightInk, modifier = Modifier.size(18.dp))
                }
                Text(freshLabel(tr("Catat pengeluaran")), color = Color.White, fontSize = if (Fresh.CapsLabels) 12.sp else 14.sp, fontWeight = if (Fresh.CapsLabels) FontWeight.SemiBold else FontWeight.Medium, letterSpacing = (freshLabelTracking() * 0.75f).sp, maxLines = 1)
            }
        }
        FreshActionTiles(onIncome = onIncome, onTransfer = onTransfer, onAnalytics = onAnalytics)
    }
}

/**
 * Tiga ubin aksi berwarna di bawah kartu saldo (pola ubin pastel dengan tombol bulat hitam):
 * Pemasukan, Transfer dan Analisis, masing-masing memakai ubin A, B dan C dari palet aktif.
 */
@Composable
private fun FreshActionTiles(onIncome: () -> Unit, onTransfer: () -> Unit, onAnalytics: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FreshTile(Modifier.weight(1f), tr("Pemasukan"), "okx_btn_receive", Fresh.TileA, Fresh.TileADeep, 1, onIncome) { Icon(Ph.ArrowDownLeft, null, tint = it, modifier = Modifier.size(18.dp)) }
        FreshTile(Modifier.weight(1f), tr("Transfer"), "okx_btn_transfer", Fresh.TileB, Fresh.TileBDeep, 2, onTransfer) { Icon(Ph.ArrowsLeftRight, null, tint = it, modifier = Modifier.size(18.dp)) }
        FreshTile(Modifier.weight(1f), tr("Analisis"), "okx_btn_analytics", Fresh.TileC, Fresh.TileCDeep, 3, onAnalytics) { Icon(Ph.ChartPieSlice, null, tint = it, modifier = Modifier.size(18.dp)) }
    }
}

/** Satu ubin pastel: label di kiri atas, tombol bulat hitam di kiri bawah, hiasan kecil di belakang. */
@Composable
private fun FreshTile(modifier: Modifier, label: String, tag: String, fill: Color, deep: Color, seed: Int, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier.height(112.dp)
            .pressScale(targetScale = 0.95f, onClick = onClick)
            .freshBlock(shape, fill, deep, seed = seed)
            .semantics(mergeDescendants = true) { role = androidx.compose.ui.semantics.Role.Button }
            .padding(12.dp)
            .testTag(tag),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(freshLabel(label), color = Fresh.HeroInk, fontSize = if (Fresh.CapsLabels) 10.5.sp else 13.sp, fontWeight = if (Fresh.CapsLabels) FontWeight.SemiBold else FontWeight.Medium, letterSpacing = (freshLabelTracking() * 0.6f).sp, maxLines = 1)
        Box(Modifier.size(38.dp).clip(CircleShape).background(Fresh.LightInk), contentAlignment = Alignment.Center) { icon(Color.White) }
    }
}

/**
 * Ubin statistik bulan ini (tema bawaan): blok pastel kecil berisi angka besar dan label kecil dengan ikon.
 * Dipakai berpasangan di ringkasan bulan (Pemasukan pucuk, Pengeluaran senja).
 */
@Composable
fun FreshStatTile(modifier: Modifier, label: String, fill: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, content: @Composable () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(fill).padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        content()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, null, tint = Fresh.HeroDim, modifier = Modifier.size(13.dp))
            Text(freshLabel(label), color = Fresh.HeroDim, fontSize = if (Fresh.CapsLabels) 10.sp else 12.sp, fontWeight = if (Fresh.CapsLabels) FontWeight.SemiBold else null, letterSpacing = (freshLabelTracking() * 0.6f).sp, maxLines = 1)
        }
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

package com.example.moneymanager

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.TextStyle as DateTextStyle

/*
 * Beranda (dasbor Android).
 *
 * Satu sistem: kartu polos (HomeCard) dengan radius 22dp, jarak 12dp antarkartu, dan tepi sama rata.
 * Aksen merek hanya lavender; hijau hanya untuk uang masuk, merah hanya untuk uang keluar.
 *
 * Pengecualian terdokumentasi (lihat DESIGN.md, "Beranda Android"): kartu saldo (hero) satu-satunya
 * permukaan beratmosfer, gradasi biru pucat ke pasir hangat pada mode terang dan ungu tua ke cokelat gelap
 * pada mode gelap. Alasannya: itu angka terpenting layar, dan nuansa hangat itu hiasan (bukan penanda
 * peringatan). Kartu lain sengaja polos supaya mata punya satu titik fokus.
 * Tema kustom tetap memakai permukaan kaca/foto mereka sendiri (GlassCard) dan hero bertema.
 */

// ---------------------------------------------------------------------------------------------
// Token lokal
// ---------------------------------------------------------------------------------------------

/** Pemasukan di atas permukaan terang memakai #047857 (5,48:1 di putih), sesuai DESIGN.md. */
private fun incomeTone(onDark: Boolean): Color = if (onDark) Mint else Color(0xFF047857)

/** Pengeluaran di atas permukaan terang memakai #B91C1C (6,5:1 di putih), sesuai DESIGN.md. */
private fun expenseTone(onDark: Boolean): Color = if (onDark) Coral else Color(0xFFB91C1C)

private fun homeMoney(hide: Boolean, v: Long): String = if (hide) "Rp ••••••" else v.rp()

/** Permukaan kartu Beranda: tema kustom memakai kaca tema, selain itu kartu polos. */
@Composable
fun HomeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (ThemeState.theme != null) {
        GlassCard(modifier, onClick, content)
        return
    }
    val isDark = LocalIsDark.current
    val shape = RoundedCornerShape(AppRadius.card)
    val base = if (onClick != null) modifier.pressScale(onClick = onClick) else modifier
    Column(
        base
            .then(
                if (isDark) Modifier
                else Modifier.shadow(4.dp, shape, ambientColor = Color(0xFF94A3B8).copy(alpha = 0.25f), spotColor = Color(0xFF94A3B8).copy(alpha = 0.35f))
            )
            .clip(shape)
            .background(appSurfaceColor())
            .border(1.dp, appCardBorder(), shape)
            .padding(16.dp),
        content = content
    )
}

/** Isi kecil untuk tile aksi: kartu polos, atau kaca tema bila tema kustom aktif. */
@Composable
private fun homeTileFill(): Color = ThemeState.theme?.card?.copy(alpha = 0.78f) ?: appSurfaceColor()

// ---------------------------------------------------------------------------------------------
// Tampilan hero
// ---------------------------------------------------------------------------------------------

private class HeroLook(val brush: Brush, val ink: Color, val onDark: Boolean, val edge: Color, val themed: Boolean)

@Composable
private fun rememberHeroLook(): HeroLook {
    val t = ThemeState.theme
    if (t != null) {
        val ink = if (t.hero.luminance() > 0.5f) t.ink else Color.White
        val colors = when (t.fx) {
            "rainbow" -> RAINBOW.map { androidx.compose.ui.graphics.lerp(it, Color.Black, 0.12f) }
            "glass" -> listOf(t.hero.copy(alpha = 0.8f), t.hero.copy(alpha = 0.66f))
            "flowers" -> listOf(t.hero.copy(alpha = 0.72f), t.hero.copy(alpha = 0.88f))
            "liquid" -> listOf(Color.White.copy(alpha = 0.12f), Color(0xFF0C0D10).copy(alpha = 0.55f))
            "frost" -> listOf(t.hero.copy(alpha = 0.46f), t.hero.copy(alpha = 0.32f))
            "gradient" -> t.grad ?: listOf(t.hero, t.hero)
            else -> listOf(t.hero, androidx.compose.ui.graphics.lerp(t.hero, Color.Black, 0.22f))
        }
        return HeroLook(Brush.linearGradient(colors), ink, ink.luminance() > 0.5f, ink.copy(alpha = 0.18f), true)
    }
    return if (LocalIsDark.current || ThemeState.twoTone) {
        val colors = if (ThemeState.twoTone) listOf(Color(0xFF0B0B0C), Color(0xFF17171C), Color(0xFF221D3A))
        else listOf(Color(0xFF1E1A3C), Color(0xFF17152B), Color(0xFF2B2319))
        HeroLook(Brush.linearGradient(colors), Color.White, true, Color.White.copy(alpha = 0.14f), false)
    } else {
        HeroLook(
            Brush.linearGradient(listOf(Color(0xFFDCE7FA), Color(0xFFEFEAF8), Color(0xFFF8EBD2))),
            Color(0xFF0F172A), false, Color.White.copy(alpha = 0.85f), false
        )
    }
}

private var heroPlayed = false

/** Satu-satunya gerak masuk layar: hero naik 14dp sambil muncul, sekali per proses. Mati bila animasi dimatikan. */
@Composable
private fun Modifier.heroEntrance(): Modifier {
    val reduce = rememberReduceMotion()
    val p = remember { Animatable(if (reduce || heroPlayed) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (p.value < 1f) p.animateTo(1f, tween(380, easing = EaseOutEntrance))
        heroPlayed = true
    }
    return this.graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * 14.dp.toPx()
    }
}

/** Angka besar yang mengecil sendiri sampai muat satu baris (aman untuk font besar dan nominal panjang). */
@Composable
private fun FitAmount(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    maxSize: Float = 40f,
    minSize: Float = 18f,
    weight: FontWeight = FontWeight.SemiBold
) {
    var size by remember(text) { mutableFloatStateOf(maxSize) }
    Text(
        text = text,
        color = color,
        fontSize = size.sp,
        fontWeight = weight,
        letterSpacing = (-0.5).sp,
        maxLines = 1,
        softWrap = false,
        style = TextStyle(fontFeatureSettings = "tnum"),
        modifier = modifier.fillMaxWidth(),
        onTextLayout = { r -> if (r.didOverflowWidth && size > minSize) size = (size - 2f).coerceAtLeast(minSize) }
    )
}

/** Tombol ikon dengan area sentuh 48dp dan visual lebih kecil. */
@Composable
private fun HomeIconButton(
    emoji: String,
    description: String,
    tag: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ring: Color? = null,
    glyph: String? = null
) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(appControlFill())
                .border(1.dp, ring ?: appOutline(), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (glyph != null) Text(glyph, color = tint, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            else AppIcon(emoji, tint = tint, size = 18.dp)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Bilah atas
// ---------------------------------------------------------------------------------------------

@Composable
fun HomeTopBar(
    walletName: String,
    userInitial: String?,
    isDarkMode: Boolean,
    onOpenWallets: () -> Unit,
    onRenameWallet: () -> Unit,
    onReminders: () -> Unit,
    onProfile: () -> Unit,
    onToggleTheme: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f, fill = false)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(CircleShape)
                    .background(homeTileFill())
                    .border(1.dp, appCardBorder(), CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenWallets)
                    .padding(start = 16.dp, end = 12.dp)
                    .testTag("okx_wallet_selector"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    walletName,
                    color = appTextPrimary(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text("▾", color = appTextDim(), fontSize = 12.sp)
            }
            HomeIconButton("✎", tr("Ubah nama dompet"), "btn_edit_wallet_name", appTextDim(), onRenameWallet)
        }
        Row(
            Modifier.themeScrim(4.dp, 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                FlipKnopDayNight(isDark = isDarkMode, onToggle = onToggleTheme)
            }
            Spacer(Modifier.width(4.dp))
            HomeIconButton("⏰", tr("Pengingat"), "btn_top_reminders", appTextPrimary(), onReminders)
            HomeIconButton(
                emoji = "👤",
                description = tr("Akun"),
                tag = "btn_top_profile",
                tint = if (userInitial != null) Sky else appTextPrimary(),
                onClick = onProfile,
                ring = if (userInitial != null) Sky else null,
                glyph = userInitial
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Hero saldo
// ---------------------------------------------------------------------------------------------

@Composable
fun HomeHero(
    total: Long,
    income: Long,
    expense: Long,
    hide: Boolean,
    onToggleHide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val look = rememberHeroLook()
    val ink = look.ink
    val net = income - expense
    val surplus = net >= 0
    val shape = RoundedCornerShape(AppRadius.card)
    val chipTone = if (look.themed) ink else if (surplus) incomeTone(look.onDark) else expenseTone(look.onDark)
    Box(
        modifier
            .heroEntrance()
            .then(
                if (look.onDark) Modifier
                else Modifier.shadow(6.dp, shape, ambientColor = Color(0xFF94A3B8).copy(alpha = 0.3f), spotColor = Color(0xFF94A3B8).copy(alpha = 0.4f))
            )
            .clip(shape)
            .background(look.brush)
            .border(1.dp, look.edge, shape)
            .testTag("okx_balance_hero")
    ) {
        val mascot = ThemeState.theme?.mascot
        if (mascot != null) androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(mascot), null,
            Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp).size(64.dp)
        )
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Total Nilai Aset"), color = ink.copy(alpha = 0.72f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onToggleHide)
                        .testTag("btn_toggle_hide_balance"),
                    contentAlignment = Alignment.Center
                ) {
                    AppIcon(
                        emoji = if (hide) "🙈" else "👁",
                        tint = ink.copy(alpha = 0.72f),
                        size = 20.dp,
                        contentDescription = if (hide) tr("Tampilkan saldo") else tr("Sembunyikan saldo")
                    )
                }
            }
            FitAmount(homeMoney(hide, total), ink, maxSize = 40f)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(AppRadius.chip))
                    .background(chipTone.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppIcon(if (surplus) "📈" else "📉", tint = chipTone, size = 14.dp)
                Text(
                    text = (if (surplus) "+ " else "- ") + homeMoney(hide, kotlin.math.abs(net)) + " " + tr(" bulan ini").trim(),
                    color = chipTone,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Aksi cepat: satu baris, tiga aksi
// ---------------------------------------------------------------------------------------------

@Composable
private fun QuickAction(kind: TxKind, label: String, primary: Boolean, tag: String, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(AppRadius.panel)
    val fg = if (primary) BankOnPrimary else appTextPrimary()
    Column(
        modifier
            .defaultMinSize(minHeight = 72.dp)
            .clip(shape)
            .background(if (primary) BankBlue else homeTileFill())
            .then(if (primary) Modifier else Modifier.border(1.dp, appCardBorder(), shape))
            .pressScale(targetScale = 0.96f, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TxGlyph(kind, tint = if (primary) BankOnPrimary else Sky, size = 24.dp)
        Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
fun HomeQuickActions(onExpense: () -> Unit, onIncome: () -> Unit, onTransfer: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        QuickAction(TxKind.EXPENSE, tr("Pengeluaran"), true, "okx_btn_send", onExpense, Modifier.weight(1f).fillMaxHeight())
        QuickAction(TxKind.INCOME, tr("Pemasukan"), false, "okx_btn_receive", onIncome, Modifier.weight(1f).fillMaxHeight())
        QuickAction(TxKind.TRANSFER, tr("Transfer"), false, "okx_btn_transfer", onTransfer, Modifier.weight(1f).fillMaxHeight())
    }
}

// ---------------------------------------------------------------------------------------------
// Ubin aset: Rekening (dengan tren 30 hari), Kantong, Investasi
// ---------------------------------------------------------------------------------------------

/** Saldo total semua rekening aktif per hari (30 hari terakhir), dari data kartu rekening. Kosong bila belum ada. */
fun homeAccountTrend(accounts: List<Pair<AccountEntity, Long>>, stats: Map<Long, CardStats>): List<Long> {
    val series = accounts.mapNotNull { stats[it.first.id]?.spark }.filter { it.size >= 2 }
    val n = series.minOfOrNull { it.size } ?: return emptyList()
    return List(n) { i -> series.sumOf { it[it.size - n + i] } }
}

@Composable
private fun HomeTrendLine(points: List<Long>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.clearAndSetSemantics { }) {
        if (points.size < 2) return@Canvas
        val lo = points.min()
        val hi = points.max()
        val span = (hi - lo).toFloat()
        val pad = 3.dp.toPx()
        val w = size.width
        val h = size.height
        fun yOf(v: Long): Float = if (span == 0f) h / 2f else pad + (h - 2f * pad) * (1f - (v - lo).toFloat() / span)
        val path = Path()
        points.forEachIndexed { i, v ->
            val x = pad + (w - 2f * pad) * i / (points.size - 1)
            if (i == 0) path.moveTo(x, yOf(v)) else path.lineTo(x, yOf(v))
        }
        drawPath(path, color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, 3.dp.toPx(), Offset(w - pad, yOf(points.last())))
    }
}

@Composable
private fun AssetLabel(text: String) =
    Text(text, color = appTextDim(), fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)

@Composable
private fun AssetCaption(text: String) =
    Text(text, color = appTextDim(), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)

@Composable
fun HomeAssetTiles(
    accountTotal: Long,
    accountCount: Int,
    trend: List<Long>,
    pocketTotal: Long,
    pocketCount: Int,
    investTotal: Long,
    hide: Boolean,
    onOpenAssets: () -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeCard(Modifier.fillMaxWidth().testTag("btn_home_to_assets"), onClick = onOpenAssets) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AssetLabel(tr("Rekening"))
                    FitAmount(homeMoney(hide, accountTotal), appTextPrimary(), maxSize = 24f, minSize = 15f)
                    AssetCaption(tr("{0} rekening", accountCount))
                }
                if (!hide && trend.size >= 2) {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HomeTrendLine(trend, Sky, Modifier.width(96.dp).height(40.dp))
                        Text(tr("30 hari terakhir"), color = appTextDim(), fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeCard(Modifier.weight(1f).fillMaxHeight(), onClick = onOpenAssets) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AssetLabel(tr("Kantong"))
                    FitAmount(homeMoney(hide, pocketTotal), appTextPrimary(), maxSize = 18f, minSize = 12f)
                    AssetCaption(tr("{0} kantong", pocketCount))
                }
            }
            if (investTotal > 0) HomeCard(Modifier.weight(1f).fillMaxHeight()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AssetLabel(tr("Investasi"))
                    FitAmount(homeMoney(hide, investTotal), appTextPrimary(), maxSize = 18f, minSize = 12f)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Ringkasan bulan
// ---------------------------------------------------------------------------------------------

@Composable
private fun MonthStep(glyph: String, description: String, tag: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) { Text(glyph, color = appTextPrimary(), fontSize = 24.sp) }
}

@Composable
fun HomeMonthCard(
    month: java.time.YearMonth,
    offset: Int,
    income: Long,
    expense: Long,
    hide: Boolean,
    onShift: (Int) -> Unit,
    onResetMonth: () -> Unit,
    onAnalytics: () -> Unit
) {
    val onDark = LocalIsDark.current
    val label = month.month.getDisplayName(DateTextStyle.FULL, I18n.locale).replaceFirstChar { it.uppercase() } + " " + month.year
    HomeCard(Modifier.fillMaxWidth().testTag("home_month_summary")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MonthStep("‹", tr("Bulan sebelumnya"), "btn_month_prev") { onShift(-1) }
            Column(
                Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(AppRadius.tile))
                    .clickable(enabled = offset != 0, role = Role.Button, onClick = onResetMonth),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(label, color = appTextPrimary(), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                    if (offset > 0) StatusBadge(tr("Mendatang"), Sky)
                    else if (offset < 0) StatusBadge(tr("Riwayat"), appTextDim())
                }
                if (offset != 0) Text(tr("Ketuk untuk kembali ke bulan ini"), color = Sky, fontSize = 11.sp, textAlign = TextAlign.Center)
            }
            MonthStep("›", tr("Bulan berikutnya"), "btn_month_next") { onShift(1) }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppIcon("↙", tint = incomeTone(onDark), size = 14.dp)
                    Text(tr("Pemasukan"), color = appTextDim(), fontSize = 12.sp)
                }
                Text("+ " + homeMoney(hide, income), color = incomeTone(onDark), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, style = TextStyle(fontFeatureSettings = "tnum"))
            }
            Box(Modifier.padding(horizontal = 12.dp).width(1.dp).height(40.dp).background(appDivider()))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppIcon("↗", tint = expenseTone(onDark), size = 14.dp)
                    Text(tr("Pengeluaran"), color = appTextDim(), fontSize = 12.sp)
                }
                Text("- " + homeMoney(hide, expense), color = expenseTone(onDark), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, style = TextStyle(fontFeatureSettings = "tnum"))
            }
        }
        if (!hide && income + expense > 0) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(appTrackColor()), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (income > 0) Box(Modifier.weight(income.toFloat()).fillMaxHeight().background(incomeTone(onDark)))
                if (expense > 0) Box(Modifier.weight(expense.toFloat()).fillMaxHeight().background(expenseTone(onDark)))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            HomeLink(tr("Analisis") + " ›", "okx_btn_analytics", onAnalytics)
        }
    }
}

/** Tautan teks aksen dengan area sentuh minimal 48dp. */
@Composable
private fun HomeLink(text: String, tag: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(AppRadius.tile))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) { Text(text, color = Sky, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
}

// ---------------------------------------------------------------------------------------------
// Transaksi terbaru
// ---------------------------------------------------------------------------------------------

/** Avatar kategori: lingkaran bertint warna kategori + ikonnya. */
@Composable
private fun CategoryAvatar(c: Category, size: Dp) {
    val isDark = LocalIsDark.current
    Box(Modifier.size(size).clip(CircleShape).background(c.color.copy(alpha = if (isDark) 0.22f else 0.16f)), contentAlignment = Alignment.Center) {
        if (c.icon.isNotBlank()) AppIcon(c.icon, tint = c.color, size = size * 0.5f)
        else Text(c.name.take(1), color = c.color, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun HomeTxRow(t: TxEntity, accountName: String?, onEdit: () -> Unit, onDelete: () -> Unit) {
    // key(t.id): state animasi hapus melekat pada transaksi, bukan pada posisi baris (sama dengan TxRow).
    key(t.id) {
        var isDeleting by remember { mutableStateOf(false) }
        val c = categoryOf(t.categoryId)
        val out = t.type == TxType.OUT
        val onDark = LocalIsDark.current
        val rowBg = if (ThemeState.theme != null) Color.Transparent else appSurfaceColor()
        LiquidDeleteContainer(isDeleting = isDeleting, onDeleted = onDelete) {
            SwipeToDeleteRow(
                onDeleteRequest = { isDeleting = true },
                enabled = !isDeleting,
                label = tr("Hapus"),
                onEditRequest = onEdit,
                modifier = Modifier.testTag("tx_row_${t.id}")
            ) {
                Row(
                    Modifier.fillMaxWidth().background(rowBg).defaultMinSize(minHeight = 56.dp).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryAvatar(c, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.note.ifBlank { c.name }, color = appTextPrimary(), fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val sub = buildList {
                            add(t.date.fmtDate())
                            if (!accountName.isNullOrBlank()) add(accountName)
                            if (t.isRecurring) add(tr("Rutin"))
                        }.joinToString(" · ")
                        Text(sub, color = appTextDim(), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        (if (out) "- " else "+ ") + t.amount.rp(),
                        color = if (out) expenseTone(onDark) else incomeTone(onDark),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }
}

@Composable
fun HomeRecentCard(
    recent: List<TxEntity>,
    accountName: (Long) -> String?,
    onEdit: (TxEntity) -> Unit,
    onDelete: (TxEntity) -> Unit,
    onSeeAll: () -> Unit
) {
    HomeCard(Modifier.fillMaxWidth().testTag("home_recent_card")) {
        if (recent.isEmpty()) {
            EmptyState(icon = "🧾", title = tr("Belum ada transaksi di bulan ini"))
        } else {
            SwipeDeleteHint()
            recent.forEachIndexed { i, t ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(appDivider()))
                HomeTxRow(t, accountName(t.accountId), onEdit = { onEdit(t) }, onDelete = { onDelete(t) })
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            HomeLink(tr("Lihat semua di Mutasi ›"), "btn_see_all_tx", onSeeAll)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tagihan rutin
// ---------------------------------------------------------------------------------------------

@Composable
fun HomeRecurringCard(items: List<TxEntity>, onProcessNow: () -> Unit, onStop: (TxEntity) -> Unit) {
    val onDark = LocalIsDark.current
    HomeCard(Modifier.fillMaxWidth().testTag("recurring_transactions_card")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Tagihan Rutin Otomatis"), color = appTextPrimary(), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(tr("{0} aktif", items.size), color = appTextDim(), fontSize = 12.sp)
            }
            HomeLink(tr("Proses"), "btn_process_recurring_now", onProcessNow)
        }
        if (items.isEmpty()) {
            Text(
                tr("Belum ada tagihan rutin. Anda dapat mengaktifkan pengulangan saat menambahkan transaksi."),
                color = appTextDim(),
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        } else {
            items.forEachIndexed { i, item ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(appDivider()))
                val c = categoryOf(item.categoryId)
                val freq = when (item.recurringFrequency?.uppercase()) {
                    "DAILY" -> tr("Harian")
                    "WEEKLY" -> tr("Mingguan")
                    "MONTHLY" -> tr("Bulanan")
                    else -> tr("Rutin")
                }
                Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                    CategoryAvatar(c, 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.note.ifBlank { c.name }, color = appTextPrimary(), fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            freq + " · " + tr("Jatuh tempo berikutnya: {0}", item.nextRecurringDate?.fmtDate() ?: "-"),
                            color = appTextDim(), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text("- " + item.amount.rp(), color = expenseTone(onDark), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, style = TextStyle(fontFeatureSettings = "tnum"))
                    HomeLink(tr("Berhenti"), "btn_stop_recurring_${item.id}", { onStop(item) }, Modifier.widthIn(min = 48.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Susunan layar
// ---------------------------------------------------------------------------------------------

/**
 * Urutan Beranda: bilah atas, hero saldo, tiga aksi, ubin aset, ringkasan bulan, transaksi terbaru, tagihan rutin.
 * [beforeAssets] dan [beforeRecurring] menyisipkan blok yang masih memakai state lain (pita harga, batas anggaran).
 */
fun LazyListScope.homeDashboardItems(
    walletName: String,
    userInitial: String?,
    isDarkMode: Boolean,
    s: UiState,
    investTotal: Long,
    hide: Boolean,
    recurring: List<TxEntity>,
    onToggleHide: () -> Unit,
    onOpenWallets: () -> Unit,
    onRenameWallet: () -> Unit,
    onReminders: () -> Unit,
    onProfile: () -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onAddTx: (Int) -> Unit,
    onAnalytics: () -> Unit,
    onOpenAssets: () -> Unit,
    onShiftMonth: (Int) -> Unit,
    onResetMonth: () -> Unit,
    onSeeAllTx: () -> Unit,
    onEditTx: (TxEntity) -> Unit,
    onDeleteTx: (TxEntity) -> Unit,
    onProcessRecurring: () -> Unit,
    onStopRecurring: (TxEntity) -> Unit,
    beforeAssets: LazyListScope.() -> Unit = {},
    beforeRecurring: LazyListScope.() -> Unit = {}
) {
    item(key = "home_top") {
        HomeTopBar(walletName, userInitial, isDarkMode, onOpenWallets, onRenameWallet, onReminders, onProfile, onToggleTheme)
    }
    item(key = "home_hero") {
        HomeHero(total = s.wealth + investTotal, income = s.income, expense = s.expense, hide = hide, onToggleHide = onToggleHide, modifier = Modifier.fillMaxWidth())
    }
    item(key = "home_actions") {
        HomeQuickActions(onExpense = { onAddTx(0) }, onIncome = { onAddTx(1) }, onTransfer = { onAddTx(2) })
    }
    beforeAssets()
    item(key = "home_assets") {
        HomeAssetTiles(
            accountTotal = s.accountTotal,
            accountCount = s.accounts.size,
            trend = homeAccountTrend(s.accounts, s.cardStats),
            pocketTotal = s.pocketAllTime,
            pocketCount = s.pockets.size,
            investTotal = investTotal,
            hide = hide,
            onOpenAssets = onOpenAssets
        )
    }
    item(key = "home_month") {
        HomeMonthCard(s.month, s.offset, s.income, s.expense, hide, onShiftMonth, onResetMonth, onAnalytics)
    }
    item(key = "home_recent_title") {
        Row(Modifier.fillMaxWidth().themeScrim(10.dp, 2.dp).padding(start = 4.dp, top = 4.dp)) {
            SectionTitle(tr("Transaksi Terbaru"), scrim = false)
        }
    }
    item(key = "home_recent") {
        HomeRecentCard(
            recent = s.recent,
            accountName = { id -> s.accounts.firstOrNull { it.first.id == id }?.first?.name },
            onEdit = onEditTx,
            onDelete = onDeleteTx,
            onSeeAll = onSeeAllTx
        )
    }
    beforeRecurring()
    item(key = "home_recurring") {
        HomeRecurringCard(recurring, onProcessRecurring, onStopRecurring)
    }
}

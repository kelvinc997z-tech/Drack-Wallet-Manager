package com.example.moneymanager

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Beranda tema bawaan: bersih dan lapang.
 * - Judul besar tebal (sapaan).
 * - Satu kartu saldo datar satu warna: label kecil di atas, angka besar di bawah, banyak ruang kosong di tengah.
 * - Satu baris tombol bulat (Catat, Pemasukan, Transfer, Analisis); hanya Catat yang terisi.
 * Tanpa hiasan, garis, atau gradasi. Warna dari skema aktif ([Fresh]).
 */

/** Blok datar tema bawaan: satu warna, sudut membulat, tepi tipis bila skema memakainya. */
@Composable
fun Modifier.freshBlock(shape: Shape, fill: Color, glassAlpha: Float = 0.62f, hero: Boolean = false): Modifier {
    // Efek kaca: blok warna jadi kaca berwarna (isi tembus pandang di atas latar yang dikaburkan).
    // Kartu saldo: kaca berwarna lebih tembus, blur lebih kuat, dengan kilau tipis (bukan blok pekat)
    if (Fresh.GlassOn && fill.alpha > 0f) return if (hero)
        luxGlass(shape, Fresh.heroGlass(fill), blur = 34.dp, sheen = true)
    // Blok warna terang di mode gelap (mis. ubin kuning Mint Mentega) dibuat lebih pekat supaya tidak jadi khaki kusam
    else luxGlass(shape, fill.copy(alpha = fill.alpha * if (ThemeState.isDark && fill.luminance() > 0.5f) 0.9f else glassAlpha))
    val edge = Fresh.BlockBorder
    return this
        .clip(shape)
        .background(fill)
        .then(if (edge.alpha > 0f) Modifier.border(1.dp, edge, shape) else Modifier)
}

/**
 * Blok tema bawaan dengan isi di dalamnya. Dengan efek kaca, kacanya digambar sebagai lapisan terpisah DI BELAKANG isi
 * (bukan membungkus isi): isi di dalam pembungkus kaca tidak ikut terekam untuk blur bilah navigasi bawah, sehingga
 * teks kartu terlihat tajam di balik bilah. Tanpa efek kaca sama dengan [freshBlock] biasa.
 */
@Composable
fun FreshBlockBox(modifier: Modifier, shape: Shape, fill: Color, glassAlpha: Float = 0.62f, hero: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    if (Fresh.GlassOn && fill.alpha > 0f) {
        Box(modifier, propagateMinConstraints = true) {
            Box(Modifier.matchParentSize().freshBlock(shape, fill, glassAlpha, hero))
            content()
        }
    } else Box(modifier.freshBlock(shape, fill, glassAlpha, hero), propagateMinConstraints = true, content = content)
}

/** Sapaan di atas Beranda: satu baris besar tebal. Nama diambil dari akun; tanpa akun "Dompet kamu". */
@Composable
fun FreshGreeting(name: String?) {
    val ink = if (ThemeState.isDark) Fresh.DarkInk else Fresh.LightInk
    val first = name?.trim()?.split(" ")?.firstOrNull()?.takeIf { it.isNotBlank() }?.take(18)
    Text(
        if (first != null) tr("Halo, {0}", first) else tr("Dompet kamu"),
        color = ink, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp, lineHeight = 38.sp,
        fontFamily = displayFont(), maxLines = 1,
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 6.dp, bottom = 2.dp).testTag("home_greeting")
    )
}

/**
 * Nama dompet di Beranda: ikon dompet, nama, panah kecil. Ketuk membuka dompet & rekening,
 * tekan lama mengubah nama. Di tema kustom diberi alas supaya terbaca di atas wallpaper.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun WalletLabel(onOpen: () -> Unit, onRename: () -> Unit) {
    val dim = appTextDim()
    Row(
        Modifier.padding(top = 2.dp).clip(RoundedCornerShape(50))
            .then(ThemeState.theme?.let { Modifier.background(it.card.copy(alpha = 0.85f)) } ?: Modifier)
            .combinedClickable(onClick = onOpen, onLongClick = onRename)
            .semantics { contentDescription = tr("Dompet {0}. Ketuk untuk dompet & rekening, tekan lama untuk ubah nama", WalletProfile.name) }
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("okx_wallet_selector"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon("👛", tint = dim, size = 16.dp)
        Spacer(Modifier.width(6.dp))
        Text(
            WalletProfile.name, color = dim, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 220.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text("▾", color = dim, fontSize = 12.sp)
    }
}

/**
 * Kartu saldo Beranda (tema bawaan) dan baris tombol bulat di bawahnya.
 * [breakdown] tidak ditampilkan di kartu supaya kartu tetap lapang; dibacakan pembaca layar.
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
    val fg = Fresh.HeroText
    val dim = Fresh.HeroTextDim
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        FreshBlockBox(Modifier.fillMaxWidth().heightIn(min = 196.dp).semantics { contentDescription = breakdown }.testTag("okx_balance_hero"), RoundedCornerShape(30.dp), Fresh.Hero, hero = true) {
        Column(Modifier.padding(start = 24.dp, end = 14.dp, top = 14.dp, bottom = 22.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Total nilai aset"), color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                StreakBadge(streak, tint = fg)
                Box(
                    Modifier.minimumInteractiveComponentSize().clip(CircleShape)
                        .clickable(role = Role.Button, onClickLabel = if (hidden) tr("Tampilkan saldo") else tr("Sembunyikan saldo")) { onToggleHide() }
                        .semantics { contentDescription = if (hidden) tr("Tampilkan saldo") else tr("Sembunyikan saldo") },
                    contentAlignment = Alignment.Center
                ) { Icon(if (hidden) Ph.EyeSlash else Ph.Eye, null, tint = dim, modifier = Modifier.size(20.dp)) }
            }
            Spacer(Modifier.height(44.dp))
            Column(Modifier.padding(end = 10.dp)) {
                AnimatedRp(value = total, hide = hidden, color = fg, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.2).sp, once = "home_total", fontFamily = displayFont())
                Spacer(Modifier.height(4.dp))
                AnimatedRp(value = cashflow, hide = false, color = dim, fontSize = 13.sp, fontWeight = FontWeight.Medium, prefix = if (isSurplus) "+ " else "- ", suffix = tr(" bulan ini"), once = "home_cashflow", fontFamily = displayFont())
            }
        }
    }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            RoundAction(tr("Catat"), Ph.Plus, "okx_btn_send", filled = true, onClick = onExpense)
            RoundAction(tr("Pemasukan"), Ph.ArrowDownLeft, "okx_btn_receive", onClick = onIncome)
            RoundAction(tr("Transfer"), Ph.ArrowsLeftRight, "okx_btn_transfer", onClick = onTransfer)
            RoundAction(tr("Analisis"), Ph.ChartPieSlice, "okx_btn_analytics", onClick = onAnalytics)
        }
    }
}

/** Tombol bulat 56dp dengan label di bawahnya. [filled] = aksi utama (tinta penuh). */
@Composable
private fun RoundAction(label: String, icon: ImageVector, tag: String, filled: Boolean = false, onClick: () -> Unit) {
    val dark = ThemeState.isDark
    val ink = if (dark) Fresh.DarkInk else Fresh.LightInk
    val surface = if (dark) Fresh.DarkCard else Fresh.LightSurface
    val bg = if (filled) ink else surface
    val fg = if (filled) (if (dark) Fresh.LightInk else Color.White) else ink
    Column(
        Modifier.pressScale(targetScale = 0.94f, onClick = onClick)
            .semantics(mergeDescendants = true) { role = Role.Button }
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier.size(58.dp).clip(CircleShape).background(bg)
                .then(if (filled) Modifier else Modifier.border(1.dp, if (dark) Color.White.copy(alpha = 0.08f) else Fresh.LightOutline, CircleShape)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = fg, modifier = Modifier.size(22.dp)) }
        Text(label, color = if (dark) Fresh.DarkDim else Fresh.LightDim, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/**
 * Ubin statistik bulan ini (tema bawaan): blok datar berisi angka dan label kecil dengan ikon.
 * Dipakai berpasangan di ringkasan bulan (Pemasukan, Pengeluaran).
 */
@Composable
fun FreshStatTile(modifier: Modifier, label: String, fill: Color, icon: ImageVector, content: @Composable () -> Unit) {
        FreshBlockBox(modifier, RoundedCornerShape(22.dp), fill) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        content()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, null, tint = Fresh.HeroDim, modifier = Modifier.size(14.dp))
            Text(label, color = Fresh.HeroDim, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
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

/** Tombol ikon bulat (tema bawaan): lingkaran 44dp di area sentuh 48dp, terisi tinta bila [filled]. */
@Composable
fun FreshRoundButton(icon: ImageVector, desc: String, tag: String, filled: Boolean = false, onClick: () -> Unit) {
    val dark = ThemeState.isDark
    val ink = if (dark) Fresh.DarkInk else Fresh.LightInk
    val bg = if (filled) ink else if (dark) Color.White.copy(alpha = 0.08f) else Fresh.LightSurface
    val fg = if (filled) (if (dark) Fresh.LightInk else Color.White) else ink
    Box(
        Modifier.minimumInteractiveComponentSize().size(44.dp).clip(CircleShape).background(bg)
            .then(if (filled) Modifier else Modifier.border(1.dp, if (dark) Color.White.copy(alpha = 0.10f) else Fresh.LightOutline, CircleShape))
            .clickable(onClick = onClick)
            .semantics { contentDescription = desc; role = Role.Button }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp)) }
}

/** Judul bagian tebal dengan tombol bulat di kanan (tema bawaan). */
@Composable
fun FreshSectionHeader(
    title: String, modifier: Modifier = Modifier,
    /** Bila diisi, judul jadi tombol lipat dengan panah yang berputar; null = judul biasa. */
    expanded: Boolean? = null, onToggle: () -> Unit = {}, toggleTag: String? = null,
    actions: @Composable () -> Unit = {}
) {
    val ink = if (ThemeState.isDark) Fresh.DarkInk else Fresh.LightInk
    Row(modifier.fillMaxWidth().padding(start = 4.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (expanded == null) Text(
            title, color = ink, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold,
            fontFamily = displayFont(), letterSpacing = (-0.5).sp, modifier = Modifier.weight(1f)
        ) else {
            val turn by androidx.compose.animation.core.animateFloatAsState(if (expanded) 0f else -90f, label = "chevron")
            val state = if (expanded) tr("Terbuka") else tr("Tertutup")
            Row(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
                    .clickable(onClickLabel = if (expanded) tr("Sembunyikan") else tr("Tampilkan"), onClick = onToggle)
                    .semantics { stateDescription = state }
                    .then(if (toggleTag != null) Modifier.testTag(toggleTag) else Modifier),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = ink, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, fontFamily = displayFont(), letterSpacing = (-0.5).sp)
                Spacer(Modifier.width(6.dp))
                Icon(
                    Ph.CaretDown, contentDescription = null, tint = ink,
                    modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = turn }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { actions() }
    }
}

/** Kartu saldo datar untuk layar Aset (tema bawaan): label, angka besar, satu baris rincian redup. */
@Composable
fun FreshHeroCard(label: String, amount: String, detail: String?, modifier: Modifier = Modifier, amountTag: String? = null) {
        FreshBlockBox(modifier.fillMaxWidth().heightIn(min = 168.dp), RoundedCornerShape(30.dp), Fresh.Hero, hero = true) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 22.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Fresh.HeroText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Column {
            Spacer(Modifier.height(32.dp))
            Text(
                amount, color = Fresh.HeroText, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, fontFamily = displayFont(),
                letterSpacing = (-1).sp, maxLines = 1, modifier = if (amountTag != null) Modifier.testTag(amountTag) else Modifier
            )
            if (detail != null) Text(detail, color = Fresh.HeroTextDim, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 2)
        }
    }
    }
}

/**
 * Daftar rekening dalam satu wadah membulat (tema bawaan): logo kiri, nama + jenis redup, saldo kanan.
 * Tanpa garis pemisah; ketuk baris untuk membuka detail rekening (catat & transfer ada di sana).
 */
@Composable
fun FreshAccountList(accounts: List<Pair<AccountEntity, Long>>, onOpen: (AccountEntity, Long) -> Unit, modifier: Modifier = Modifier) {
    if (accounts.isEmpty()) return
    val dark = ThemeState.isDark
    val ink = if (dark) Fresh.DarkInk else Fresh.LightInk
    val dim = if (dark) Fresh.DarkDim else Fresh.LightDim
    val shape = RoundedCornerShape(28.dp)
    FreshBlockBox(
        modifier.fillMaxWidth()
            .then(if (Fresh.BlockBorder.alpha > 0f || Fresh.GlassOn) Modifier else Modifier.border(1.dp, if (dark) Color.White.copy(alpha = 0.06f) else Fresh.LightOutline, shape))
            .testTag("account_stack"),
        shape, if (dark) Fresh.DarkSurface else Fresh.LightSurface, glassAlpha = if (dark) 0.55f else 0.58f
    ) {
      Column(Modifier.padding(vertical = 8.dp)) {
        accounts.forEach { (acc, bal) ->
            Row(
                Modifier.fillMaxWidth().clickable(onClickLabel = tr("Detail rekening")) { onOpen(acc, bal) }
                    .padding(horizontal = 18.dp, vertical = 12.dp).testTag("account_card_${acc.id}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val brand = BrandLogos.find(acc.icon) != null
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(if (dark) Color.White.copy(alpha = 0.08f) else Fresh.LightControl),
                    contentAlignment = Alignment.Center
                ) { AccountLogo(acc, size = if (brand) 44.dp else 20.dp, tint = ink) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(acc.name, color = ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(tr(AccountType.from(acc.type).title), color = dim, fontSize = 13.sp, maxLines = 1)
                }
                Spacer(Modifier.width(8.dp))
                Text(bal.rp(), color = if (bal < 0) appExpenseColor() else ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
    }
}

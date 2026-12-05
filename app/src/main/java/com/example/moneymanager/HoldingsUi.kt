package com.example.moneymanager

import androidx.compose.animation.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Harga live yang sedang tampil. sample = harga contoh (tes / pratinjau), bukan harga sungguhan. */
@Stable
class LivePrices(quotes: Map<String, Quote>, updatedAt: Long, val sample: Boolean = false) {
    var quotes by mutableStateOf(quotes)
    var updatedAt by mutableStateOf(updatedAt)
    var error by mutableStateOf(false)
    var loading by mutableStateOf(false)
}

/** Harga contoh untuk tes/pratinjau; null = ambil dari Worker. */
val LocalSamplePrices = staticCompositionLocalOf<Map<String, Quote>?> { null }

/**
 * Harga live untuk [keys]: dimuat segera (setelah jeda 300 ms agar mengetik simbol tidak membanjiri), lalu tiap
 * 45 detik selama layar terlihat (RESUMED). Offline → harga terakhir dari cache dengan error = true.
 */
@Composable
fun rememberLivePrices(keys: List<String>): LivePrices {
    val ctx = LocalContext.current
    val sample = LocalSamplePrices.current
    val state = remember { if (sample != null) LivePrices(sample, System.currentTimeMillis(), sample = true) else Holdings.cached(ctx).let { LivePrices(it.first, it.second) } }
    val sig = keys.distinct().sorted().joinToString(",")
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    if (sample == null) LaunchedEffect(sig) {
        if (sig.isEmpty()) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(300)
            while (true) {
                state.loading = true
                runCatching { Holdings.fetch(ctx, sig.split(',')) }
                    .onSuccess { (q, at) -> state.quotes = q; state.updatedAt = at; state.error = false; DrackWidget.updateAll(ctx, DrackWidget.MARKET_KINDS) }
                    .onFailure { state.error = true }
                state.loading = false
                delay(Holdings.POLL_MS)
            }
        }
    }
    return state
}

private val GainColor @Composable get() = if (LocalIsDark.current) Color(0xFF4ADE80) else Color(0xFF15803D)
private val LossColor @Composable get() = if (LocalIsDark.current) Color(0xFFF87171) else Color(0xFFDC2626)
/** Baris untung/rugi berjalan: "label  +Rp X (+Y%)", hijau untung, merah rugi. */
@Composable
fun PnlLine(label: String, pnl: Pnl, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = appTextDim(), fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(
            (if (pnl.rp >= 0) "+" else "−") + kotlin.math.abs(pnl.rp).rp() + " (" + Holdings.fmtChange(pnl.pct) + ")",
            color = if (pnl.rp == 0L) appTextDim() else if (pnl.rp > 0) GainColor else LossColor,
            fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.testTag("pnl_line")
        )
    }
}

@Composable private fun changeColor(c: Double?) = when { c == null || c == 0.0 -> appTextDim(); c > 0 -> GainColor; else -> LossColor }

private fun kindColor(kind: String) = when (kind) { "CRYPTO" -> Color(0xFFB45309); "ETF" -> Color(0xFF1D4ED8); "GOLD" -> Color(0xFFC9A227); else -> Color(0xFF047857) }
private fun kindLabel(kind: String) = when (kind) { "CRYPTO" -> tr("Kripto"); "ETF" -> tr("ETF"); "GOLD" -> tr("Emas"); else -> tr("Saham") }

/** Angka yang berkedip hijau/merah sekilas saat nilainya naik/turun (tanpa kedip bila "kurangi gerakan"). */
@Composable
fun LiveText(text: String, value: Double, color: Color, size: Int, bold: Boolean = false, modifier: Modifier = Modifier) {
    val reduce = rememberReduceMotion()
    var prev by remember { mutableStateOf(value) }
    val bg = remember { Animatable(Color.Transparent) }
    val gain = GainColor; val loss = LossColor
    LaunchedEffect(value) {
        if (value != prev && !reduce) {
            bg.snapTo((if (value > prev) gain else loss).copy(alpha = 0.25f))
            bg.animateTo(Color.Transparent, tween((900 * AppPrefs.animScale).toInt()))
        }
        prev = value
    }
    Text(text, color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(4.dp)).background(bg.value))
}

/** Logo kripto WebP 128 px (res/drawable-nodpi): CC0 cryptocurrency-icons + @web3icons/core (MIT), lihat third_party/. Aplikasi memakai vektor CryptoIconData bila ada; widget (RemoteViews) selalu memakai WebP ini. */
val CRYPTO_RASTER: Map<String, Int> = mapOf(
    "AAVE" to R.drawable.crypto_aave, "ADA" to R.drawable.crypto_ada, "ALGO" to R.drawable.crypto_algo, "APT" to R.drawable.crypto_apt, "ARB" to R.drawable.crypto_arb, "ATOM" to R.drawable.crypto_atom, "AVAX" to R.drawable.crypto_avax, "BCH" to R.drawable.crypto_bch, "BNB" to R.drawable.crypto_bnb, "BTC" to R.drawable.crypto_btc, "DOGE" to R.drawable.crypto_doge, "DOT" to R.drawable.crypto_dot, "ETC" to R.drawable.crypto_etc, "ETH" to R.drawable.crypto_eth, "FET" to R.drawable.crypto_fet, "FIL" to R.drawable.crypto_fil, "HBAR" to R.drawable.crypto_hbar, "HYPE" to R.drawable.crypto_hype, "ICP" to R.drawable.crypto_icp, "INJ" to R.drawable.crypto_inj, "JUP" to R.drawable.crypto_jup, "KAS" to R.drawable.crypto_kas, "LINK" to R.drawable.crypto_link, "LTC" to R.drawable.crypto_ltc, "MATIC" to R.drawable.crypto_matic, "NEAR" to R.drawable.crypto_near, "OP" to R.drawable.crypto_op, "PEPE" to R.drawable.crypto_pepe, "POL" to R.drawable.crypto_pol, "RENDER" to R.drawable.crypto_render, "SEI" to R.drawable.crypto_sei, "SHIB" to R.drawable.crypto_shib, "SOL" to R.drawable.crypto_sol, "SUI" to R.drawable.crypto_sui, "TIA" to R.drawable.crypto_tia, "TON" to R.drawable.crypto_ton, "TRX" to R.drawable.crypto_trx, "UNI" to R.drawable.crypto_uni, "USDC" to R.drawable.crypto_usdc, "USDT" to R.drawable.crypto_usdt, "XLM" to R.drawable.crypto_xlm, "XMR" to R.drawable.crypto_xmr, "XRP" to R.drawable.crypto_xrp, "STRK" to R.drawable.crypto_strk, "QRL" to R.drawable.crypto_qrl, "QANX" to R.drawable.crypto_qanx, "QNT" to R.drawable.crypto_qnt, "ABEL" to R.drawable.crypto_abel, "MCM" to R.drawable.crypto_mcm, "CELL" to R.drawable.crypto_cell, "TAO" to R.drawable.crypto_tao, "ENA" to R.drawable.crypto_ena, "ONDO" to R.drawable.crypto_ondo, "WIF" to R.drawable.crypto_wif, "BONK" to R.drawable.crypto_bonk, "WLD" to R.drawable.crypto_wld
)
/** Logo ETF/saham WebP 128 px (res/drawable-nodpi/logo_*): ETF memakai logo penerbit. */
val STOCK_RASTER: Map<String, Int> = mapOf(
    "AAPL" to R.drawable.logo_aapl, "AMD" to R.drawable.logo_amd, "AMZN" to R.drawable.logo_amzn, "ANTM.JK" to R.drawable.logo_antm_jk, "ARKK" to R.drawable.logo_arkk, "ASII.JK" to R.drawable.logo_asii_jk, "AVGO" to R.drawable.logo_avgo, "BABA" to R.drawable.logo_baba, "BBCA.JK" to R.drawable.logo_bbca_jk, "BBNI.JK" to R.drawable.logo_bbni_jk, "BBRI.JK" to R.drawable.logo_bbri_jk, "BMRI.JK" to R.drawable.logo_bmri_jk, "BRK-B" to R.drawable.logo_brk_b, "COIN" to R.drawable.logo_coin, "COST" to R.drawable.logo_cost, "DIA" to R.drawable.logo_dia, "DIS" to R.drawable.logo_dis, "ETHA" to R.drawable.logo_etha, "GLD" to R.drawable.logo_gld, "GOOGL" to R.drawable.logo_googl, "GOTO.JK" to R.drawable.logo_goto_jk, "HOOD" to R.drawable.logo_hood, "IBIT" to R.drawable.logo_ibit, "INTC" to R.drawable.logo_intc, "IVV" to R.drawable.logo_ivv, "IWM" to R.drawable.logo_iwm, "JEPI" to R.drawable.logo_jepi, "JPM" to R.drawable.logo_jpm, "KO" to R.drawable.logo_ko, "MA" to R.drawable.logo_ma, "META" to R.drawable.logo_meta, "MSFT" to R.drawable.logo_msft, "MSTR" to R.drawable.logo_mstr, "NFLX" to R.drawable.logo_nflx, "NVDA" to R.drawable.logo_nvda, "ORCL" to R.drawable.logo_orcl, "PLTR" to R.drawable.logo_pltr, "QQQ" to R.drawable.logo_qqq, "SCHD" to R.drawable.logo_schd, "SLV" to R.drawable.logo_slv, "SMH" to R.drawable.logo_smh, "SOXX" to R.drawable.logo_soxx, "SPY" to R.drawable.logo_spy, "TLKM.JK" to R.drawable.logo_tlkm_jk, "TLT" to R.drawable.logo_tlt, "TSLA" to R.drawable.logo_tsla, "TSM" to R.drawable.logo_tsm, "UBER" to R.drawable.logo_uber, "V" to R.drawable.logo_v, "VGT" to R.drawable.logo_vgt, "VNQ" to R.drawable.logo_vnq, "VOO" to R.drawable.logo_voo, "VT" to R.drawable.logo_vt, "VTI" to R.drawable.logo_vti, "VUG" to R.drawable.logo_vug, "WMT" to R.drawable.logo_wmt, "XLK" to R.drawable.logo_xlk
)

fun rasterFor(kind: String, symbol: String): Int? = when (kind) { "CRYPTO" -> CRYPTO_RASTER[symbol]; "ETF", "STOCK" -> STOCK_RASTER[symbol]; else -> null }


@Composable
private fun Mono(kind: String, symbol: String, size: Int = 38) {
    val raster = rasterFor(kind, symbol)
    val layers = if (kind == "CRYPTO" && raster == null) CryptoIconData.icons[symbol] else null
    val badge = if (kind == "CRYPTO") Holdings.CRYPTO_BADGE[symbol] else null
    val desc = Modifier.semantics { contentDescription = symbol }
    when {
        // Logo kripto CC0 (cryptocurrency-icons): lapisan path SVG 32×32 digambar langsung, bulat penuh
        layers != null -> {
            val paths = remember(symbol) {
                layers.map { l -> PathParser().parsePathString(l.d).toPath().apply { fillType = if (l.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero } }
            }
            Canvas(Modifier.size(size.dp).clip(CircleShape).then(desc)) {
                scale(this.size.width / 32f, pivot = Offset.Zero) {
                    layers.forEachIndexed { i, l -> translate(l.dx, l.dy) { drawPath(paths[i], Color(l.color)) } }
                }
            }
        }
        raster != null -> Image(painterResource(raster), contentDescription = null, modifier = Modifier.size(size.dp).clip(CircleShape).then(desc))
        kind == "ETF" || kind == "STOCK" -> RemoteLogo(Holdings.priceKey(kind, symbol), size.dp, label = symbol) { MonoBadge(kind, symbol, size, badge) }
        else -> MonoBadge(kind, symbol, size, badge)
    }
}

@Composable
private fun MonoBadge(kind: String, symbol: String, size: Int, badge: Pair<Long, String>?) {
    val brand = badge?.first ?: if (kind == "CRYPTO") null else Holdings.TICKER_COLOR[symbol]
    val bg = brand?.let { Color(it) } ?: kindColor(kind)
    val fg = if (brand != null && !BrandLogos.whiteBetter(brand)) Color(0xFF111111) else Color.White
    Box(Modifier.size(size.dp).clip(CircleShape).background(bg).semantics { contentDescription = symbol }, contentAlignment = Alignment.Center) {
        Text(badge?.second ?: Holdings.monogram(symbol), color = fg, fontWeight = FontWeight.ExtraBold, fontSize = (size * 0.28f).sp, maxLines = 1, softWrap = false)
    }
}

private fun tickerSymbol(k: String) = if (k == Holdings.GOLD_KEY) "AU" else k.substringAfter(':')
/** Label pita: kurs "USD/IDR", emas "Emas/oz", lainnya simbol. */
fun tickerLabel(k: String) = when {
    k.startsWith("fx:") -> k.removePrefix("fx:") + "/IDR"
    k == Holdings.GOLD_KEY -> tr("Emas/oz")
    k == "g:XAU" -> tr("Emas/g")
    else -> k.substringAfter(':')
}

/** Pita harga berjalan (statis bila "kurangi gerakan"). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PriceTicker(keys: List<String>, quotes: Map<String, Quote>) {
    val items = keys.distinct().filter { quotes[it] != null }
    if (items.isEmpty()) return
    // Diam bila "kurangi gerakan" atau Pengaturan → Gerak pita: Diam
    val reduce = rememberReduceMotion() || !AppPrefs.tickerMove
    Row(
        Modifier.fillMaxWidth().themeScrim(0.dp, 0.dp).clip(RoundedCornerShape(12.dp)).background(Hairline.copy(alpha = 0.06f))
            .then(if (reduce) Modifier.horizontalScroll(rememberScrollState()) else Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 40.dp))
            .padding(vertical = 8.dp).testTag("price_ticker")
            .semantics { contentDescription = tr("Harga live") }
    ) {
        items.forEach { k ->
            val q = quotes.getValue(k)
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Mono(if (k.startsWith("c:")) "CRYPTO" else if (k.startsWith("g:")) "GOLD" else "ETF", tickerSymbol(k), 18)
                Text(tickerLabel(k), color = appTextPrimary(), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                LiveText(Holdings.fmtPrice(q.price), q.price, appTextPrimary(), 12)
                Text(Holdings.fmtChange(q.change24h), color = changeColor(q.change24h), fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

private fun timeOf(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))

/** Bagian "Crypto & ETF" di tab Investasi. */
@Composable
fun HoldingsSection(holdings: List<HoldingEntity>, prices: LivePrices, keys: List<String>, onAdd: () -> Unit, onEdit: (HoldingEntity) -> Unit) {
    val q = prices.quotes
    val total = Holdings.total(holdings, q)
    val status = when {
        prices.sample -> tr("Harga contoh, bukan harga sungguhan")
        prices.error && prices.updatedAt > 0 -> tr("Offline · terakhir diperbarui {0}", timeOf(prices.updatedAt))
        prices.error -> tr("Harga belum bisa dimuat")
        prices.updatedAt > 0 -> tr("Diperbarui {0} · otomatis tiap 45 dtk", timeOf(prices.updatedAt))
        else -> tr("Memuat harga…")
    }
    GlassCard(Modifier.fillMaxWidth().testTag("holdings_section")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Crypto & ETF"), color = appTextPrimary(), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(status, color = if (prices.error) Color(0xFFD97706) else appTextDim(), fontSize = 11.sp)
            }
            Box(
                Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(20.dp)).background(appTextPrimary()).clickable(onClick = onAdd)
                    .padding(horizontal = 14.dp).testTag("btn_add_holding"), contentAlignment = Alignment.Center
            ) { Text("+ " + tr("Aset"), color = if (LocalIsDark.current) Color(0xFF0B0E14) else Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
        }
        Spacer(Modifier.height(10.dp))
        PriceTicker(keys, q)
        if (holdings.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Nilai pasar"), color = appTextDim(), fontSize = 13.sp, modifier = Modifier.weight(1f))
                LiveText(total.rp(), total.toDouble(), appTextPrimary(), 16, bold = true, modifier = Modifier.testTag("holdings_total"))
            }
            Holdings.totalPnl(holdings, q)?.let { PnlLine(tr("Untung/rugi berjalan"), it, Modifier.padding(top = 2.dp)) }
        }
        holdings.forEach { h ->
            val quote = q[Holdings.priceKey(h)]
            val value = quote?.let { Holdings.value(h.qty, it.price) }
            val pnl = quote?.let { Holdings.pnl(h.qty, it.price, h.avgCost) }
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(14.dp)).clickable(onClickLabel = tr("Ubah")) { onEdit(h) }
                    .padding(vertical = 4.dp).testTag("holding_${h.symbol}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Mono(h.kind, h.symbol)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(h.symbol + "  " + Holdings.displayName(h), color = appTextPrimary(), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (value != null) LiveText(value.rp(), value.toDouble(), appTextPrimary(), 14, bold = true) else Text("–", color = appTextDim())
                    }
                    val chg = changeColor(quote?.change24h)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            androidx.compose.ui.text.buildAnnotatedString {
                                append(Holdings.fmtQty(h.qty) + " · ")
                                if (quote != null) {
                                    append(Holdings.fmtPrice(quote.price) + " ")
                                    pushStyle(androidx.compose.ui.text.SpanStyle(color = chg, fontWeight = FontWeight.Bold)); append(Holdings.fmtChange(quote.change24h)); pop()
                                } else append(tr("harga belum ada"))
                            },
                            color = appTextDim(), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                        )
                        if (pnl != null) Text(
                            (if (pnl.rp >= 0) "+" else "−") + kotlin.math.abs(pnl.rp).rp() + " (" + Holdings.fmtChange(pnl.pct) + ")",
                            color = changeColor(pnl.rp.toDouble()), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false
                        )
                    }
                }
            }
        }
        if (holdings.isEmpty()) Text(tr("Lacak kripto, ETF, dan saham dengan harga yang ikut diperbarui. Tidak memengaruhi saldo rekening."), color = appTextDim(), fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
        Text(tr("Harga bisa tertunda dan hanya perkiraan. Bukan saran investasi."), color = appTextDim(), fontSize = 10.sp, modifier = Modifier.padding(top = 8.dp))
    }
}

/** Form tambah/ubah aset: pilih jenis & simbol → harga live tampil; nilai = jumlah × harga dihitung saat mengetik. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoldingSheet(existing: HoldingEntity?, onDismiss: () -> Unit, onSave: (String, String, String, String, Long) -> Unit, onDelete: () -> Unit) {
    var kind by remember { mutableStateOf(existing?.kind ?: "CRYPTO") }
    var symbol by remember { mutableStateOf(existing?.symbol ?: "") }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var query by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf(existing?.qty?.replace('.', ',') ?: "") }
    var avg by remember { mutableStateOf(existing?.avgCost?.takeIf { it > 0 }?.toString() ?: "") }
    val sym = Holdings.normSymbol(symbol)
    val key = sym?.let { Holdings.priceKey(kind, it) }
    val prices = rememberLivePrices(listOfNotNull(key))
    val quote = key?.let { prices.quotes[it] }
    val nq = Holdings.normQty(qty)
    val value = if (quote != null && nq != null) Holdings.value(nq, quote.price) else null

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = DialogSurface, properties = ImeFirstSheetProperties) {
        ImeFirstBack(onDismiss)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(if (existing == null) tr("Tambah Aset") else tr("Ubah Aset"), color = appTextPrimary(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            OkxSegmentedTabs(
                selectedTab = Holdings.KINDS.indexOf(kind).coerceAtLeast(0),
                onTabSelected = { kind = Holdings.KINDS[it]; if (existing == null) { symbol = if (kind == "GOLD") "XAU" else ""; name = "" } },
                tabs = Holdings.KINDS.map { kindLabel(it) }
            )
            OutlinedTextField(colors = appFieldColors(), shape = AppFieldShape, value = query, onValueChange = { query = it.take(30) },
                placeholder = { Text(tr("Cari simbol populer…")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("holding_search"))
            val list = Holdings.POPULAR.getValue(kind).filter { query.isBlank() || it.first.contains(query.trim(), true) || it.second.contains(query.trim(), true) }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                list.forEach { (s, n) ->
                    val sel = sym == s
                    Column(
                        Modifier.width(64.dp).clip(RoundedCornerShape(12.dp)).background(if (sel) Sky.copy(alpha = 0.18f) else Color.Transparent)
                            .border(1.dp, if (sel) Sky else Hairline.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                            .clickable { symbol = s; name = n }.padding(vertical = 8.dp).testTag("sym_$s"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) { Mono(kind, s, 30); Text(s, color = if (sel) appTextPrimary() else appTextDim(), fontSize = 10.sp, maxLines = 1) }
                }
            }
            OutlinedTextField(colors = appFieldColors(), shape = AppFieldShape, value = symbol, onValueChange = { symbol = it.uppercase().take(20) },
                placeholder = { Text(when (kind) { "STOCK" -> "BBCA.JK / AAPL"; "ETF" -> "SPY"; "GOLD" -> "XAU"; else -> "BTC" }) }, singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("holding_symbol"))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag("holding_live_price")) {
                when {
                    sym == null -> Text(tr("Pilih atau ketik simbol."), color = appTextDim(), fontSize = 12.sp)
                    quote != null -> {
                        Text(tr("Harga live") + ": ", color = appTextDim(), fontSize = 12.sp)
                        LiveText(Holdings.fmtPrice(quote.price), quote.price, appTextPrimary(), 12, bold = true)
                        Text(" " + Holdings.fmtChange(quote.change24h) + if (prices.sample) " · " + tr("contoh") else "", color = changeColor(quote.change24h), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    prices.loading -> Text(tr("Memuat harga…"), color = appTextDim(), fontSize = 12.sp)
                    else -> Text(tr("Harga belum tersedia untuk simbol ini."), color = appTextDim(), fontSize = 12.sp)
                }
            }
            OutlinedTextField(colors = appFieldColors(), shape = AppFieldShape, value = name, onValueChange = { name = it.take(60) },
                placeholder = { Text(tr("Nama (opsional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(colors = appFieldColors(), shape = AppFieldShape, value = qty, onValueChange = { v -> qty = v.filter { it.isDigit() || it == ',' || it == '.' }.take(27) },
                placeholder = { Text(if (kind == "GOLD") tr("Jumlah gram, mis. 1,5") else tr("Jumlah unit, mis. 0,0025")) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag("holding_qty"))
            Text(
                when { qty.isNotEmpty() && nq == null -> tr("Jumlah harus lebih dari 0 (maks. 10 angka desimal)"); value != null -> tr("Nilai sekarang: {0}", value.rp()); else -> " " },
                color = if (qty.isNotEmpty() && nq == null) Coral else appTextPrimary(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.testTag("holding_value")
            )
            OutlinedTextField(colors = appFieldColors(), shape = AppFieldShape, value = avg, onValueChange = { v -> avg = v.filter(Char::isDigit).take(15) },
                placeholder = { Text(tr("Harga beli rata-rata per unit (opsional)")) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = { if (avg.isNotEmpty()) Text((avg.toLongOrNull() ?: 0L).idr()) }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (existing != null) OutlinedButton(onDelete, Modifier.weight(1f)) { Text(tr("Hapus"), color = Coral) }
                Button({ onSave(kind, symbol, name, qty, avg.toLongOrNull() ?: 0L) }, Modifier.weight(1f).testTag("btn_save_holding"), enabled = sym != null && nq != null) { Text(tr("Simpan")) }
            }
        }
    }
}

/** Pita harga pasar di Beranda (Pengaturan → Pita harga pasar): aset pengguna, BTC/ETH, emas, kurs USD. */
@Composable
fun HomeMarketTicker(vm: MainViewModel) {
    val holdings by vm.holdings.collectAsState()
    val keys = Holdings.homeTickerKeys(holdings)
    val prices = rememberLivePrices(keys)
    LaunchedEffect(prices.updatedAt) { AppPrefs.saveFx(prices.quotes, prices.updatedAt) }
    Box(Modifier.fillMaxWidth().testTag("home_ticker")) { PriceTicker(keys, prices.quotes) }
}

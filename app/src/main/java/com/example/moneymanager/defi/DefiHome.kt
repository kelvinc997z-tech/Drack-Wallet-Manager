package com.example.moneymanager.defi



import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import com.example.moneymanager.Fresh
import com.example.moneymanager.FreshBlockBox
import com.example.moneymanager.heroInk
import com.example.moneymanager.FreshSectionHeader
import com.example.moneymanager.Ph
import com.example.moneymanager.PillAction
import com.example.moneymanager.ThemeState
import com.example.moneymanager.displayFont
import com.example.moneymanager.NavInk
import com.example.moneymanager.AppBottomSheet
import com.example.moneymanager.I18n
import com.example.moneymanager.tr
import android.content.ClipboardManager
import android.content.Context
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneymanager.Amber
import com.example.moneymanager.AppBackButton
import com.example.moneymanager.AppIcon
import com.example.moneymanager.Coral
import com.example.moneymanager.DialogSurface
import com.example.moneymanager.SheetSurface
import com.example.moneymanager.Dim
import com.example.moneymanager.GlassCard
import com.example.moneymanager.Hairline
import com.example.moneymanager.Ink
import com.example.moneymanager.Mint
import com.example.moneymanager.Sky
import com.example.moneymanager.pressScale
import com.example.moneymanager.glassSurface
import java.math.BigInteger
import java.util.Locale

private val SolPurple = Color(0xFF9945FF)
private val SolGreen = Color(0xFF14F195)

/** Logo resmi tiap jaringan (sumber: @web3icons/core, lisensi MIT); jaringan uji ditampilkan abu-abu. */
internal fun chainLogoRes(ch: Chain): Int? = when (ch.kind) {
    ChainKind.SOLANA -> R.drawable.ic_net_sol
    ChainKind.KASPA -> R.drawable.ic_net_kas
    ChainKind.TRON -> null
    ChainKind.BITCOIN -> null // lingkaran oranye + simbol BTC
    ChainKind.XRPL -> null // lingkaran warna + simbol "XRP" (tanpa logo merek)
    ChainKind.EVM -> when (ch.id) {
        "eth", "sepolia" -> R.drawable.ic_net_eth
        "base" -> R.drawable.ic_net_base
        "arb" -> R.drawable.ic_net_arb
        "op" -> R.drawable.ic_net_op
        "polygon" -> R.drawable.ic_net_polygon
        "bsc" -> R.drawable.ic_net_bsc
        else -> null
    }
}

private val GrayscaleFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** Logo jaringan berbentuk lingkaran; cadangan: lingkaran warna jaringan dengan simbolnya. */
@Composable
internal fun ChainLogo(ch: Chain, size: Dp = 40.dp) {
    val res = chainLogoRes(ch)
    if (res != null) {
        Image(
            painter = painterResource(res),
            contentDescription = ch.name,
            contentScale = ContentScale.Crop,
            colorFilter = if (ch.isTestnet) GrayscaleFilter else null,
            modifier = Modifier.size(size).clip(CircleShape)
        )
        return
    }
    val col = Color(ch.color)
    val brush = if (ch.kind == ChainKind.SOLANA) Brush.linearGradient(listOf(SolPurple, SolGreen)) else Brush.linearGradient(listOf(col, col.copy(alpha = 0.65f)))
    Box(Modifier.size(size).clip(CircleShape).background(brush), contentAlignment = Alignment.Center) {
        Text(ch.symbol.take(if (ch.symbol.length > 3) 1 else 3), color = Color.White, fontSize = (size.value * 0.30f).sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
internal fun DefiHome(
    c: DefiController,
    busy: Boolean,
    onBack: () -> Unit,
    onReceive: () -> Unit,
    onSend: () -> Unit,
    onScan: () -> Unit = {},
    onOpen: (String) -> Unit,
    onReveal: () -> Unit,
    onDelete: () -> Unit,
    onActivateKaspa: () -> Unit,
    kaspaStatus: String? = null,
    onBuy: () -> Unit = {},
    onIdrx: () -> Unit = {},
) {
    val context = LocalContext.current
    val ch = c.chain
    val addr = c.addressOf(ch)
    var showPicker by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }

    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        AppBackButton(onClick = onBack)
        Spacer(Modifier.width(10.dp))
        Text(tr("Dompet DeFi"), color = Ink, fontFamily = displayFont(), fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp, letterSpacing = (-0.6).sp, modifier = Modifier.weight(1f))
        IconButton(onClick = { c.refresh() }, enabled = !busy && !c.loading, modifier = Modifier.testTag("defi_refresh")) {
            if (c.loading) CircularProgressIndicator(Modifier.size(20.dp), color = Ink, strokeWidth = 2.dp)
            else Icon(Ph.ArrowsClockwise, tr("Muat ulang"), tint = Ink, modifier = Modifier.size(21.dp))
        }
        Box {
            IconButton(onClick = { menu = true }, modifier = Modifier.testTag("defi_menu")) {
                Icon(Ph.User, tr("Akun {0}", c.vault.accountIndex + 1), tint = Ink, modifier = Modifier.size(22.dp))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, modifier = Modifier.background(DialogSurface)) {
                DropdownMenuItem(text = { Text(tr("Tampilkan seed phrase")) }, leadingIcon = { AppIcon("🔑", size = 18.dp) }, onClick = { menu = false; onReveal() })
                DropdownMenuItem(text = { Text(if (c.hideBalance) tr("Tampilkan saldo") else tr("Sembunyikan saldo")) }, leadingIcon = { AppIcon(if (c.hideBalance) "👁" else "🙈", size = 18.dp) }, onClick = { menu = false; c.toggleHide() })
                DropdownMenuItem(text = { Text(if (c.showTestnets) tr("Sembunyikan jaringan uji") else tr("Tampilkan jaringan uji")) }, leadingIcon = { AppIcon("🧪", size = 18.dp) }, onClick = { menu = false; c.toggleTestnets() })
                DropdownMenuItem(text = { Text(tr("Hapus dompet dari HP ini"), color = NavInk.legible(Coral)) }, leadingIcon = { AppIcon("🗑", tint = Coral, size = 18.dp) }, onClick = { menu = false; onDelete() })
            }
        }
    }

    val bal = c.balances[ch.id]
    val ready = addr != null
    val custom = ThemeState.theme
    val fg = custom?.heroInk ?: Fresh.HeroText
    val dim = custom?.heroInk?.copy(alpha = 0.9f) ?: Fresh.HeroTextDim
    FreshBlockBox(Modifier.fillMaxWidth().testTag("defi_balance"), RoundedCornerShape(26.dp),
        custom?.hero ?: Fresh.Hero, hero = true) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, top = 5.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClickLabel = tr("Pilih jaringan")) { showPicker = true }
                    .testTag("defi_network"), verticalAlignment = Alignment.CenterVertically) {
                    ChainLogo(ch, 26.dp)
                    Spacer(Modifier.width(9.dp))
                    Text(ch.name, color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false))
                    Icon(Ph.CaretDown, null, tint = dim, modifier = Modifier.padding(start = 6.dp).size(15.dp))
                }
                IconButton(onClick = { c.toggleHide() }, modifier = Modifier.testTag("defi_hide")) {
                    Icon(if (c.hideBalance) Ph.EyeSlash else Ph.Eye, if (c.hideBalance) tr("Tampilkan saldo") else tr("Sembunyikan saldo"),
                        tint = dim, modifier = Modifier.size(20.dp))
                }
            }
            Column(Modifier.fillMaxWidth().padding(end = 10.dp)) {
                androidx.compose.foundation.text.BasicText(when {
                    !ready -> tr("Belum aktif")
                    c.hideBalance -> "••••••"
                    bal == null -> "— ${ch.symbol}"
                    else -> "${c.formatAmount(ch, bal, 6)} ${ch.symbol}"
                }, style = androidx.compose.material3.LocalTextStyle.current.merge(androidx.compose.ui.text.TextStyle(
                    color = fg, fontFamily = displayFont(), fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.7).sp,
                    lineHeight = 39.sp)), autoSize = TextAutoSize.StepBased(minFontSize = 17.sp, maxFontSize = 34.sp, stepSize = 1.sp),
                    maxLines = 2, modifier = Modifier.testTag("defi_amount"))
                val detail = when {
                    ch.isTestnet -> tr("Jaringan uji coba · tidak bernilai")
                    c.hideBalance || !ready || bal == null -> null
                    else -> c.idrOf(ch, bal)
                }
                if (detail != null) Text(detail, color = dim, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                if (addr != null) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClickLabel = tr("Salin alamat")) { copyAddress(context, addr) }
                        .testTag("defi_address"), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Akun {0}", c.vault.accountIndex + 1), color = dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text(short(addr, 6, 5), color = fg, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                        AppIcon("📋", tint = dim, size = 16.dp, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }
    if (ch.kind == ChainKind.KASPA && c.kaspa == null) {
        GlassCard(Modifier.fillMaxWidth()) { KaspaActivateCard(busy, kaspaStatus, onActivateKaspa) }
    }
    c.balanceError?.let { Text(it, color = NavInk.legible(Coral), fontSize = 13.sp) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillAction(Modifier.weight(1f), tr("Kirim"), Ph.ArrowUpRight, "defi_send", filled = true, enabled = ready && !busy, onClick = onSend)
            PillAction(Modifier.weight(1f), tr("Terima"), Ph.ArrowDownLeft, "defi_receive", enabled = ready && !busy, onClick = onReceive)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillAction(Modifier.weight(1f), tr("Beli"), Ph.ShoppingCart, "defi_buy", enabled = !busy, onClick = onBuy)
            PillAction(Modifier.weight(1f), tr("Pindai"), Ph.Camera, "defi_scan", enabled = !busy, onClick = onScan)
        }
    }
    Row(Modifier.fillMaxWidth().glassSurface(RoundedCornerShape(50)).padding(4.dp)) {
        listOf("Token", tr("Aktivitas")).forEachIndexed { i, label ->
            Box(Modifier.weight(1f).heightIn(min = 44.dp).clip(CircleShape)
                .background(if (tab == i) defiActionFill else Color.Transparent)
                .clickable(role = Role.Tab) { tab = i }.semantics { selected = tab == i }.testTag("defi_tab_$i"),
                contentAlignment = Alignment.Center) {
                Text(label, color = if (tab == i) defiActionInk else Dim, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }

    if (tab == 0) {
        // Aset di jaringan terpilih
        GlassCard(Modifier.fillMaxWidth()) {
            TokenRow(logo = { ChainLogo(ch) }, title = ch.name, subtitle = ch.symbol + if (ch.isTestnet) tr(" · uji coba") else "",
                amount = if (c.hideBalance) "•••" else bal?.let { c.formatAmount(ch, it, 6) } ?: "-", fiat = if (c.hideBalance) null else bal?.let { c.idrOf(ch, it) })
            Idrx.on(ch.evm?.chainId)?.let { token ->
                TokenRow(logo = { TokenLogo("IDRX") }, title = "IDRX", subtitle = "Rupiah · " + ch.name,
                    amount = if (c.hideBalance) "•••" else c.idrxBalances[ch.id]?.let { EvmWallet.format(it,token.decimals) } ?: "—",
                    fiat = null, onClick = { if (!busy) onIdrx() })
            }
            if (ch.kind == ChainKind.TRON) c.usdtTrc20.let { u ->
                TokenRow(logo = { TokenLogo("USDT") }, title = "USDT", subtitle = tr("Token TRC-20 · {0}", short(TronWallet.USDT_CONTRACT, 4, 4)),
                    amount = if (c.hideBalance) "•••" else u?.let { EvmWallet.format(it, TronWallet.USDT_DECIMALS, 2) } ?: "-", fiat = null)
            }
            if (ch.kind == ChainKind.SOLANA) c.tokens.forEach { t ->
                TokenRow(logo = { TokenLogo(t.symbol) }, title = t.symbol, subtitle = tr("Token SPL · {0}", short(t.mint, 4, 4)), amount = if (c.hideBalance) "•••" else t.amount, fiat = null)
            }
            if (ch.kind == ChainKind.SOLANA && c.tokens.isNotEmpty()) Text(tr("Token SPL ditampilkan saja; kirim token SPL akan hadir berikutnya."), color = Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        }
        // Jaringan lain — pindah dengan sekali ketuk
        FreshSectionHeader(tr("Aset di jaringan lain"))
        GlassCard(Modifier.fillMaxWidth()) {
            c.visibleChains.filter { it.id != ch.id }.forEach { other ->
                val b = c.balances[other.id]
                val inactive = c.addressOf(other) == null
                TokenRow(
                    logo = { ChainLogo(other, 34.dp) }, title = other.name, subtitle = other.ecosystem + if (other.isTestnet) " · uji" else "",
                    amount = when { inactive -> tr("Aktifkan"); c.hideBalance -> "•••"; b == null -> "-"; else -> "${c.formatAmount(other, b, 4)} ${other.symbol}" },
                    fiat = if (c.hideBalance || inactive) null else b?.let { c.idrOf(other, it) },
                    onClick = { c.select(other) }
                )
            }
        }
    } else {
        ActivityList(c, onOpen)
    }
    if (tab == 0 && !c.hideBalance) c.portfolioIdr?.let {
        Text(tr("Total semua jaringan  {0}", c.formatIdr(it)), color = Dim, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp))
    }

    if (showPicker) NetworkSheet(c, onDismiss = { showPicker = false })
}

@Composable
private fun TokenLogo(symbol: String) {
    val col = when { symbol == "IDRX" -> Color(0xFFBC3434); symbol.startsWith("USDC") -> Color(0xFF2775CA); symbol.startsWith("USDT") -> Color(0xFF26A17B); else -> Color(0xFF64748B) }
    Box(Modifier.size(40.dp).clip(CircleShape).background(col), contentAlignment = Alignment.Center) {
        Text(symbol.take(1), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
    }
}

@Composable
private fun TokenRow(logo: @Composable () -> Unit, title: String, subtitle: String, amount: String, fiat: String?, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 8.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        logo()
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Dim, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Column(Modifier.weight(1.15f, fill = false), horizontalAlignment = Alignment.End) {
            Text(amount, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.End)
            fiat?.let { Text(it, color = Dim, fontSize = 11.sp, maxLines = 1) }
        }
    }
}

@Composable
private fun ActivityList(c: DefiController, onOpen: (String) -> Unit) {
    val hist = c.history
    GlassCard(Modifier.fillMaxWidth()) {
        if (hist.isEmpty()) Text(tr("Belum ada transaksi yang dikirim dari HP ini. Transaksi masuk: buka Explorer."), color = Dim, fontSize = 13.sp, modifier = Modifier.padding(vertical = 10.dp))
        hist.take(25).forEach { tx ->
            val ch = tx.chain
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { ch?.let { onOpen(it.txUrl(tx.hash)) } }.padding(vertical = 9.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (ch != null) ChainLogo(ch, 36.dp) else Box(Modifier.size(36.dp).clip(CircleShape).background(Hairline.copy(alpha = 0.1f)))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Kirim ke {0}", short(tx.to, 6, 4)), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("${ch?.name ?: "Jaringan ${tx.chainId}"} · ${java.text.SimpleDateFormat("d MMM HH.mm", I18n.locale).format(java.util.Date(tx.time))}", color = Dim, fontSize = 11.sp)
                }
                Column(Modifier.weight(1.15f, fill = false), horizontalAlignment = Alignment.End) {
                    Text(if (c.hideBalance) "•••" else "-${if (ch != null) EvmWallet.format(tx.valueWei, if (tx.idrx) (Idrx.on(tx.chainId)?.decimals ?: 0) else ch.decimals) else tx.valueWei.toString()} ${tx.symbolOverride ?: ch?.symbol ?: ""}", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    val (label, col) = when (tx.status) { "success" -> tr("Berhasil") to Mint; "failed" -> tr("Gagal") to Coral; else -> tr("Diproses") to Amber }
                    Text(label, color = col, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun KaspaActivateCard(busy: Boolean, status: String?, onActivate: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Text(tr("Aktifkan Kaspa"), color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(
            tr("Alamat kaspa:… dibuat dari seed phrase yang sama memakai SDK resmi rusty-kaspa. Bila seed phrase berasal dari dompet EVM, alamat Kaspa-nya baru (saldo 0)."),
            color = Dim, fontSize = 12.sp, lineHeight = 17.sp
        )
        Spacer(Modifier.height(10.dp))
        DefiButton(tr("Aktifkan dengan sidik jari / PIN"), onClick = onActivate, enabled = !busy, loading = busy)
        if (status != null) Text(status, color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
    }
}

// --------------------------------------------------------------------------------- pemilih jaringan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NetworkSheet(c: DefiController, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    AppBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = SheetSurface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 24.dp)) {
            Text(tr("Pilih jaringan"), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(tr("Saldo diperbarui otomatis untuk semua jaringan."), color = Dim, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it.take(30) }, singleLine = true,
                placeholder = { Text(tr("Cari: Solana, Ethereum, Base…"), color = Dim) },
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = fieldColors(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Search)
            )
            Spacer(Modifier.height(8.dp))
            val q = query.trim().lowercase()
            val list = Chains.all.filter { (c.showTestnets || !it.isTestnet) && (q.isEmpty() || it.name.lowercase().contains(q) || it.symbol.lowercase().contains(q) || it.ecosystem.lowercase().contains(q)) }
            listOf(false, true).forEach { testnet ->
                val group = list.filter { it.isTestnet == testnet }
                if (group.isNotEmpty()) {
                    Text(if (testnet) tr("JARINGAN UJI") else tr("JARINGAN UTAMA"), color = Dim, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                    group.forEach { ch -> NetworkRow(c, ch) { c.select(ch); onDismiss() } }
                }
            }
            if (list.isEmpty()) Text(tr("Jaringan tidak ditemukan."), color = Dim, fontSize = 13.sp, modifier = Modifier.padding(vertical = 16.dp))
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { c.toggleTestnets() }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Tampilkan jaringan uji"), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(tr("Solana Devnet & Sepolia: koin tidak bernilai, untuk mencoba"), color = Dim, fontSize = 11.sp)
                }
                Switch(checked = c.showTestnets, onCheckedChange = { c.toggleTestnets() }, colors = SwitchDefaults.colors(checkedTrackColor = defiActionFill, checkedThumbColor = defiActionInk))
            }
            Spacer(Modifier.height(6.dp))
            Text(tr("Ethereum, Base, Arbitrum, Optimism, Polygon & BNB memakai alamat 0x yang sama. Solana dan Kaspa punya alamat sendiri."), color = Dim, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun NetworkRow(c: DefiController, ch: Chain, onClick: () -> Unit) {
    val on = ch.id == c.chain.id
    val b = c.balances[ch.id]
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (on) Ink.copy(alpha = 0.07f) else Color.Transparent)
            .border(1.dp, if (on) Ink.copy(alpha = 0.25f) else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChainLogo(ch, 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(ch.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
                Text(ch.ecosystem, color = Dim, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Hairline.copy(alpha = 0.08f)).padding(horizontal = 5.dp, vertical = 1.dp))
            }
            Text(c.addressOf(ch)?.let { short(it, 6, 4) } ?: tr("Belum aktif"), color = Dim, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(if (c.hideBalance) "•••" else b?.let { "${c.formatAmount(ch, it, 4)} ${ch.symbol}" } ?: "-", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            if (!c.hideBalance) b?.let { c.idrOf(ch, it) }?.let { Text(it, color = Dim, fontSize = 11.sp) }
        }
        if (on) { Spacer(Modifier.width(8.dp)); AppIcon("✅", tint = Mint, size = 18.dp) }
    }
}

// --------------------------------------------------------------------------------- Solana: kirim

@Composable
internal fun SolSendPage(c: DefiController, busy: Boolean, initial: SendQr? = null, onNext: (to: String, amount: String, max: Boolean) -> Unit) {
    val context = LocalContext.current
    val ch = c.chain
    var to by remember { mutableStateOf(initial?.address.orEmpty()) }
    var amount by remember { mutableStateOf("") }
    val err = if (to.isBlank()) null else SolanaWallet.checkAddress(to)
    val valid = to.isNotBlank() && err == null
    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChainLogo(ch, 30.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(tr("Jaringan: {0}", ch.name), color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(tr("Saldo: {0} SOL", c.balances[ch.id]?.let { c.formatAmount(ch, it, 9) } ?: "-"), color = Dim, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = to, onValueChange = { to = it.trim() }, label = { Text(tr("Alamat Solana tujuan")) }, singleLine = true,
            modifier = Modifier.fillMaxWidth(), isError = err != null,
            supportingText = { when { err != null -> Text(err, color = NavInk.legible(Coral)); valid && to == c.solAddress -> Text(tr("Ini alamat Anda sendiri."), color = NavInk.legible(Amber)); valid -> Text(tr("Format alamat valid ✓"), color = NavInk.legible(Mint)) } },
            trailingIcon = {
                TextButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()?.let { to = it }
                }) { Text(tr("Tempel"), color = Sky) }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Next),
            colors = fieldColors(), shape = RoundedCornerShape(14.dp),
            textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = amount, onValueChange = { v -> amount = v.filter { it.isDigit() || it == '.' || it == ',' }.take(24) },
            label = { Text(tr("Nominal (SOL)")) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            supportingText = { SolanaWallet.parseAmount(amount)?.let { l -> c.idrOf(ch, BigInteger.valueOf(l))?.let { Text(it, color = Dim) } } },
            trailingIcon = { TextButton(onClick = { onNext(to, "", true) }, enabled = valid && !busy) { Text(tr("Maks"), color = Sky) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            colors = fieldColors(), shape = RoundedCornerShape(14.dp),
            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = com.example.moneymanager.dotTextFamily() ?: com.example.moneymanager.TextFamily, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )
    }
    if (ch.isTestnet) WarnBox(tr("Solana Devnet adalah jaringan uji coba: SOL-nya tidak bernilai. Cocok untuk mencoba alur kirim."))
    else WarnBox(tr("Mulai dengan nominal kecil. Biaya jaringan Solana sekitar 0,000005 SOL; alamat baru harus menerima minimal ±0,00089 SOL (aturan rent)."))
    DefiButton(tr("Periksa transaksi"), onClick = { onNext(to, amount, false) }, enabled = valid && amount.isNotBlank() && !busy, loading = busy)
}

@Composable
internal fun SolReviewPage(c: DefiController, p: Page.SolReview, busy: Boolean, onConfirm: () -> Unit) {
    val ch = c.chain
    GlassCard(Modifier.fillMaxWidth()) {
        Text(tr("Periksa dengan teliti"), color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(tr("Transaksi blockchain tidak bisa dibatalkan."), color = Dim, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        KV(tr("Jaringan"), ch.name)
        KV(tr("Dari"), short(c.solAddress.orEmpty(), 6, 6))
        Text("Ke", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        Text(
            buildAnnotatedString {
                val a = p.to
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = Sky)) { append(a.take(6)) }
                append(a.substring(6, a.length - 6))
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = Sky)) { append(a.takeLast(6)) }
            },
            color = Ink, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 18.sp
        )
        Spacer(Modifier.height(8.dp))
        KV(tr("Nominal"), "${SolanaWallet.format(p.lamports, 9)} SOL" + if (p.max) " (semua)" else "", bold = true)
        c.idrOf(ch, BigInteger.valueOf(p.lamports))?.let { KV("", it) }
        KV(tr("Biaya jaringan"), "${SolanaWallet.format(p.fee, 9)} SOL")
        KV("Total", "${SolanaWallet.format(p.lamports + p.fee, 9)} SOL", bold = true)
        Text(tr("Ditandatangani di HP (Ed25519) lalu diverifikasi ulang sebelum dikirim."), color = Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
    }
    DefiButton(tr("Konfirmasi dengan sidik jari / PIN"), onClick = onConfirm, enabled = !busy, loading = busy)
}

@Composable
internal fun DrackSwapEstimate(c: DefiController, busy: Boolean, auth: suspend (String,String)->Boolean, link: (String)->Unit) {
    Text("USDT · BNB Smart Chain → KAS · Kaspa", color = Ink, fontWeight = FontWeight.SemiBold)
    val client = remember { DrackPayClient() }
    val scope = rememberCoroutineScope()
    var amount by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var expiry by remember { mutableStateOf(0L) }
    LaunchedEffect(expiry) {
        if (expiry > 0) {
            kotlinx.coroutines.delay((expiry - System.currentTimeMillis()).coerceAtLeast(0L))
            result = ""
        }
    }
    OutlinedTextField(
        value = amount, onValueChange = {
            val next = it.replace(',', '.')
            if (next.matches(Regex("[0-9]{0,8}([.][0-9]{0,8})?"))) {
                amount = next
                result = ""
            }
        }, enabled = !loading, singleLine = true, label = { Text("USDT · BNB Smart Chain") },
        modifier = Modifier.fillMaxWidth()
    )
    Text(tr("Estimasi StealthEX melalui DRACK Pay. Order dibatasi."), color = Ink, fontSize = 12.sp)
    if (result.isNotEmpty()) Text(result, color = Ink, fontWeight = FontWeight.SemiBold)
    DefiButton(if (loading) tr("Memuat") else tr("Cek estimasi KAS"), onClick = {
        loading = true
        expiry = 0L
        result = ""
        scope.launch {
            try {
                val input = amount.toBigDecimal().stripTrailingZeros().toPlainString()
                val (received, deadline) = client.estimateKas(input)
                expiry = deadline
                result = "≈ $received KAS"
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                result = tr("Estimasi tidak tersedia. Periksa jumlah USDT atau coba lagi.")
            } finally {
                loading = false
            }
        }
    }, enabled = !busy && !loading && amount.toBigDecimalOrNull()?.signum() == 1)
    PilotPanel(c,amount,busy || loading,auth,link)
}

@Composable
private fun PilotPanel(c: DefiController, amount: String, busy: Boolean,
                       auth: suspend (String,String)->Boolean, link: (String)->Unit) {
    var open by remember { mutableStateOf(false) }
    if (!open) {
        DefiButton("Pilot StealthEX",onClick = { open = true },enabled = !busy,primary = false)
        return
    }
    val refund = c.address
    val recipient = c.kaspa?.primary
    if (refund == null || recipient == null || !c.kaspaVerified) {
        Text("Aktifkan dan verifikasi alamat Kaspa untuk mengikuti pilot.",color = Ink)
        return
    }
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var order by remember { mutableStateOf<SwapOrder?>(null) }
    var message by remember { mutableStateOf("") }
    var last by remember { mutableStateOf(c.store.lastSwap(refund)) }
    val enabled = !busy && !loading
    val valid = enabled && code.matches(Regex("[a-f0-9]{64}"))
    val client = remember(code) { DrackSwap(code,recipient,refund) }
    fun runStep(failure: String, block: suspend () -> Unit) {
        if (loading || busy) return
        loading = true
        message = ""
        scope.launch {
            try { block() }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { message = failure }
            finally { loading = false }
        }
    }
    OutlinedTextField(value = code,onValueChange = { code = it.trim().lowercase(); order = null; message = "" },
        label = { Text("Kode pilot") },singleLine = true,enabled = enabled,
        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Password),
        modifier = Modifier.fillMaxWidth())
    Text("Terima KAS di $recipient\nPengembalian USDT di $refund",color = Ink,fontSize = 13.sp)
    val q = order
    val input = amount.toBigDecimalOrNull()?.stripTrailingZeros()?.toPlainString()
    if (q == null || q.status == "quoted") {
        Text("DRACK Pay memproses jumlah dan kedua alamat. StealthEX menerima detail order dan informasi koneksi saat Anda menyetujui penukaran.",color = Ink,fontSize = 12.sp)
        DefiButton("Minta kurs tetap",enabled = valid && amount.toBigDecimalOrNull()?.signum() == 1,onClick = {
            runStep("Periksa kode, wilayah dan jumlah USDT.") { order = client.quote(requireNotNull(input)) }
        })
        last?.let { id ->
            DefiButton("Cek order terakhir",primary = false,enabled = valid,onClick = {
                runStep("Status belum tersedia. Simpan ID $id dan periksa kembali.") { order = client.status(id) }
            })
        }
    }
    if (q != null) {
        Text("${q.amount} USDT (BEP-20) → ${q.receive} KAS",color = Ink,fontWeight = FontWeight.Bold)
        if (q.status == "quoted") {
            Text("Kurs berlaku hingga ${java.util.Date(q.expires)}",color = Ink)
            TextButton(onClick = { link("https://stealthex.io/terms/") }) { Text("Ketentuan StealthEX") }
            DefiButton("Setujui ketentuan dan buat order",enabled = valid && q.amount == input,onClick = {
                runStep("Cek order terakhir sebelum mencoba lagi. ID ${q.id}") {
                    check(c.store.rememberSwap(refund,q.id))
                    last = q.id
                    order = null
                    order = client.create(q)
                }
            })
        } else {
            val status = when (q.status) {
                "waiting" -> "Menunggu deposit"
                "confirming" -> "Menunggu konfirmasi"
                "exchanging" -> "Sedang ditukar"
                "sending" -> "KAS sedang dikirim"
                "finished" -> "Selesai menurut StealthEX"
                "failed" -> "Gagal"
                "refunded" -> "Dana dikembalikan menurut StealthEX"
                "expired" -> "Kedaluwarsa"
                else -> "Perlu pemeriksaan. Hubungi dukungan DRACK Pay."
            }
            Text("$status · ${q.id}",color = Ink)
            val tx = c.store.swapTx(q.id)
            if (tx != null) Text("TX ID lokal · periksa status di BscScan\n$tx",color = Ink)
            if (q.payout != null) Text("TX ID KAS\n${q.payout}",color = Ink)
            if (q.status == "waiting" && q.deposit != null && tx == null) {
                Text("Deposit StealthEX · BNB Smart Chain\n${q.deposit}\nBatas deposit ${java.util.Date(q.expires)}\nBiaya jaringan dalam BNB. Kirim satu kali saja.",color = Ink)
                DefiButton("Kirim ${q.amount} USDT",enabled = valid && q.expires > System.currentTimeMillis()+90000,onClick = {
                    runStep("Periksa saldo USDT dan BNB, waktu deposit, serta TX ID sebelum mencoba lagi.") {
                        if (client.send(c,q,auth) != null) message = "Transaksi disiarkan. Periksa status order."
                    }
                })
            }
            DefiButton("Perbarui status",enabled = valid,onClick = {
                runStep("Status belum tersedia.") { order = client.status(q.id).also { check(it.sameTerms(q)) } }
            })
            DefiButton("Kembali ke kurs",primary = false,enabled = enabled,onClick = { order = null; message = "" })
        }
    }
    if (loading) Text("Memproses…",color = Ink)
    if (message.isNotEmpty()) Text(message,color = Ink)
}

@Composable
internal fun KasQrisPanel(c: DefiController, address: String, busy: Boolean, link: (String)->Unit) {
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf<Long?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    var lastId by remember(address) { mutableStateOf(c.store.lastQrisOrder(address)) }
    var order by remember(address) { mutableStateOf<KasQrisClient.Order?>(null) }
    var checking by remember(address) { mutableStateOf(false) }
    var statusError by remember(address) { mutableStateOf(false) }
    LaunchedEffect(refresh) {
        loading = true
        rate = try { KasQrisClient.rate() }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { null }
        loading = false
    }
    val price = rate
    val amount = input.toLongOrNull() ?: 0L
    val units = price?.let { runCatching { KasQrisClient.units(amount,it) }.getOrNull() }
    Text(tr("QRIS uji · Tidak ada rupiah atau KAS yang berpindah."),color = Ink)
    OutlinedTextField(value = input, onValueChange = {
        if (it.matches(Regex("[0-9]{0,8}"))) { input = it; failed = false }
    }, enabled = !sending && url == null, singleLine = true, label = { Text(tr("Nominal rupiah")) },
        prefix = { Text("Rp ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth())
    Text(tr("Rp1.500 – Rp10.000.000"),color = Ink,fontSize = 12.sp)
    if (price != null && url == null) {
        OutlinedTextField(value = code, onValueChange = {
            code = it.trim().lowercase().take(64)
            failed = false
        }, enabled = !sending, singleLine = true, label = { Text(tr("Kode akses QRIS uji")) },
            supportingText = { Text(tr("Gunakan kode pengujian dari pemilik DrackPay.")) },
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth())
    }
    Text(tr("Alamat Kaspa penerima"),color = Ink,fontWeight = FontWeight.SemiBold)
    Text(address,color = Ink,fontSize = 13.sp)
    if (loading) Text(tr("Memuat kurs uji…"),color = Ink)
    else if (price == null) {
        Text(tr("QRIS uji belum tersedia."),color = Ink)
        DefiButton(tr("Coba lagi"),onClick = { refresh++ },primary = false)
    } else {
        Text(tr("Kurs uji") + " · Rp" + java.text.NumberFormat.getIntegerInstance(java.util.Locale("id","ID")).format(price) + " / KAS",color = Ink)
        if (units != null) Text(units.toBigDecimal().movePointLeft(8).stripTrailingZeros().toPlainString() + " KAS",
            color = Ink,fontSize = 24.sp,fontWeight = FontWeight.Bold)
        else if (amount >= 1500) Text(tr("Nominal melebihi batas pembelian."),color = Ink)
        if (failed) {
            Text(tr("QRIS belum dapat dibuat. Periksa kode akses atau perbarui kurs."),color = Ink)
            DefiButton(tr("Perbarui kurs"), onClick = { failed = false; refresh++ },primary = false)
        }
        DefiButton(tr("Buka QRIS uji"),enabled = !busy && units != null && !sending && (url != null || code.matches(Regex("[a-f0-9]{64}"))),loading = sending,onClick = {
            if (!sending && c.kaspa?.primary == address && c.kaspaVerified) {
                sending = true
                failed = false
                scope.launch {
                    try {
                        val checkout = url ?: KasQrisClient.create(address, amount, price, c.store.qrisRequest(address, amount, price), code).let {
                            c.store.rememberQrisOrder(address, it.id)
                            lastId = it.id
                            order = it
                            it.checkoutUrl
                        }
                        if (c.kaspa?.primary == address && c.kaspaVerified) {
                            url = checkout
                            link(checkout)
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                    catch (_: Exception) { failed = true }
                    finally { sending = false }
                }
            }
        })
        if (url != null) DefiButton(tr("Pesanan baru"),primary = false,enabled = !sending,onClick = {
            c.store.resetQrisRequest(address)
            input = ""
            url = null
            refresh++
        })
    }
    lastId?.let { id ->
        Text(tr("Pesanan QRIS uji terakhir"), color = Ink, fontWeight = FontWeight.SemiBold)
        order?.let { latest ->
            val status = when (latest.status) {
                "pending" -> tr("Menunggu pembayaran uji")
                "paid" -> when (latest.step) {
                    "simulated" -> tr("Simulasi pengiriman KAS selesai")
                    "reviewed" -> tr("Pembayaran uji diverifikasi")
                    else -> tr("Pembayaran uji lunas, menunggu verifikasi")
                }
                "expired" -> tr("Kedaluwarsa")
                "failed", "cancelled" -> tr("Pembayaran uji dibatalkan atau gagal")
                "refunded", "partially_refunded" -> tr("Pengembalian dana uji tercatat")
                else -> tr("Status masih diproses")
            }
            Text(status, color = Ink)
        }
        if (statusError) Text(tr("Status pesanan belum bisa dimuat. Coba lagi."), color = Ink)
        DefiButton(tr("Perbarui status"), primary = false, loading = checking, enabled = !busy && !sending && !checking, onClick = {
            checking = true
            statusError = false
            scope.launch {
                try { order = KasQrisClient.status(id, address) }
                catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (_: Exception) { statusError = true }
                finally { checking = false }
            }
        })
        val previous = order
        if (url == null && previous?.status == "pending") {
            DefiButton(tr("Buka QRIS uji"), primary = false, enabled = !busy && !sending && !checking,
                onClick = { link(previous.checkoutUrl) })
        }
    }
}

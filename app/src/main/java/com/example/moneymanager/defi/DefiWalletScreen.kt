package com.example.moneymanager.defi

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.moneymanager.Amber
import com.example.moneymanager.AppIcon
import com.example.moneymanager.BankBlue
import com.example.moneymanager.Coral
import com.example.moneymanager.DialogSurface
import com.example.moneymanager.Dim
import com.example.moneymanager.GlassCard
import com.example.moneymanager.GooseyCenter
import com.example.moneymanager.Hairline
import com.example.moneymanager.Ink
import com.example.moneymanager.Mint
import com.example.moneymanager.Sky
import com.example.moneymanager.pressScale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

private val DefiPurple = Color(0xFF7C3AED)
private val DefiGradient = listOf(Color(0xFF4C1D95), DefiPurple, Color(0xFF2E9BEA), Color(0xFF34D3A0))

private sealed interface Page {
    object Home : Page
    object Import : Page
    data class ChooseAccount(val phrase: String, val addresses: List<String>) : Page
    data class Create(val phrase: String) : Page
    data class VerifyCreate(val phrase: String, val asks: List<Int>) : Page
    object Receive : Page
    object Send : Page
    data class Review(val to: String, val value: BigInteger, val quote: EvmWallet.GasQuote) : Page
    data class Sent(val hash: String, val network: EvmNetwork) : Page
    object Reveal : Page
}

private tailrec fun Context.findActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Stable
private class DefiController(context: Context, private val scope: CoroutineScope) {
    val vault = SecureVault(context)
    val store = DefiStore(context)
    var hasWallet by mutableStateOf(vault.hasWallet)
    var address by mutableStateOf(vault.address)
    var network by mutableStateOf(EvmNetworks.byId(store.networkId))
    var balance by mutableStateOf<BigInteger?>(null)
    var balanceError by mutableStateOf<String?>(null)
    var loading by mutableStateOf(false)
    var prices by mutableStateOf<Map<String, Double>>(emptyMap())
    var history by mutableStateOf(store.history())
    var hideBalance by mutableStateOf(store.hideBalance)

    val rpc get() = EvmRpc(network)

    fun reloadWallet() {
        hasWallet = vault.hasWallet
        address = vault.address
        balance = null
        history = store.history()
    }

    fun selectNetwork(n: EvmNetwork) {
        if (n.id == network.id) return
        network = n
        store.networkId = n.id
        balance = null
        refresh()
    }

    fun toggleHide() { hideBalance = !hideBalance; store.hideBalance = hideBalance }

    fun refresh() {
        val addr = address ?: return
        val net = network
        scope.launch {
            loading = true
            balanceError = null
            try {
                val b = EvmRpc(net).balance(addr)
                if (net.id == network.id) balance = b
            } catch (e: RpcException) {
                if (net.id == network.id) balanceError = e.message
            } finally { loading = false }
            val ids = EvmNetworks.all.mapNotNull { it.coingeckoId }.toSet()
            EvmRpc.idrPrices(ids).takeIf { it.isNotEmpty() }?.let { prices = it }
            pollPending()
        }
    }

    private suspend fun pollPending() {
        for (tx in history.filter { it.status == "pending" }) {
            val net = tx.network ?: continue
            val st = try { EvmRpc(net).receiptStatus(tx.hash) } catch (_: RpcException) { continue }
            if (st != null) store.setStatus(tx.hash, if (st) "success" else "failed")
        }
        history = store.history()
    }

    fun idrValue(wei: BigInteger, net: EvmNetwork = network): String? {
        val p = net.coingeckoId?.let { prices[it] } ?: return null
        val v = EvmWallet.toDecimal(wei).multiply(BigDecimal.valueOf(p)).setScale(0, RoundingMode.HALF_UP)
        return "≈ Rp " + NumberFormat.getIntegerInstance(Locale("id", "ID")).format(v)
    }
}

/**
 * DeFi Wallet — dompet kripto non-kustodian (EVM) di dalam DRACK Wallet.
 * Dibuka dari tombol + di Beranda. Seed phrase tidak pernah keluar dari perangkat.
 */
@Composable
fun DefiWalletScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val c = remember { DefiController(context, scope) }
    var page by remember { mutableStateOf<Page>(Page.Home) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    // Dompet yang sudah ada harus dibuka dengan sidik jari/PIN setiap kali layar dibuka
    var unlocked by remember { mutableStateOf(false) }

    // Lindungi layar: tidak bisa di-screenshot/direkam, tidak tampil di "Recent apps",
    // dan sentuhan diabaikan bila ada overlay aplikasi lain (anti-tapjacking).
    val view = LocalView.current
    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) activity?.setRecentsScreenshotEnabled(false)
        val prevFilter = view.filterTouchesWhenObscured
        view.filterTouchesWhenObscured = true
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) activity?.setRecentsScreenshotEnabled(true)
            view.filterTouchesWhenObscured = prevFilter
        }
    }
    LaunchedEffect(c.hasWallet, unlocked) { if (c.hasWallet && unlocked) c.refresh() }

    fun go(p: Page) { error = null; page = p }
    fun back() {
        error = null
        page = when (val p = page) {
            Page.Home -> { onBack(); return }
            is Page.ChooseAccount -> Page.Import
            is Page.VerifyCreate -> Page.Create(p.phrase)
            is Page.Review -> Page.Send
            else -> Page.Home
        }
    }
    BackHandler { if (!busy) back() }

    suspend fun auth(title: String, subtitle: String): Boolean {
        val act = activity ?: run { error = "Autentikasi tidak tersedia"; return false }
        if (!c.vault.isDeviceSecure()) { error = "Aktifkan kunci layar (PIN/pola/sidik jari) di pengaturan HP terlebih dulu."; return false }
        return when (val r = DefiAuth.authenticate(act, title, subtitle)) {
            DefiAuth.Result.Success -> true
            is DefiAuth.Result.Error -> { if (!r.cancelled) error = r.message; false }
        }
    }

    fun runBusy(block: suspend () -> Unit) {
        if (busy) return
        scope.launch {
            busy = true
            error = null
            try { block() } catch (e: VaultException) {
                error = e.message
                if (e.invalidated) GooseyCenter.toast(e.message ?: "Brankas tidak valid")
            } catch (e: RpcException) {
                error = e.message
            } catch (e: IllegalStateException) {
                error = e.message ?: "Terjadi kesalahan"
            } catch (e: Exception) {
                error = "Terjadi kesalahan: ${e.javaClass.simpleName}"
            } finally { busy = false }
        }
    }

    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        DefiHeader(
            title = when (page) {
                Page.Home -> "DeFi Wallet"
                Page.Import, is Page.ChooseAccount -> "Impor Seed Phrase"
                is Page.Create, is Page.VerifyCreate -> "Dompet Baru"
                Page.Receive -> "Terima"
                Page.Send, is Page.Review -> "Kirim"
                is Page.Sent -> "Terkirim"
                Page.Reveal -> "Seed Phrase"
            },
            onBack = { if (!busy) back() },
            menu = if (page == Page.Home && c.hasWallet && unlocked) ({ dismiss ->
                DropdownMenuItem(text = { Text("Tampilkan seed phrase") }, leadingIcon = { AppIcon("🔑", size = 18.dp) }, onClick = { dismiss(); go(Page.Reveal) })
                DropdownMenuItem(text = { Text(if (c.hideBalance) "Tampilkan saldo" else "Sembunyikan saldo") }, leadingIcon = { AppIcon(if (c.hideBalance) "👁" else "🙈", size = 18.dp) }, onClick = { dismiss(); c.toggleHide() })
                DropdownMenuItem(text = { Text("Hapus dompet dari HP ini", color = Coral) }, leadingIcon = { AppIcon("🗑", tint = Coral, size = 18.dp) }, onClick = { dismiss(); confirmDelete = true })
            }) else null
        )
        AnimatedContent(targetState = page, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "defiPage", modifier = Modifier.weight(1f)) { p ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (p) {
                    Page.Home -> if (c.hasWallet && !unlocked) LockedCard(c.address.orEmpty(), busy) {
                        runBusy { if (auth("Buka DeFi Wallet", "Verifikasi untuk melihat dompet")) unlocked = true }
                    } else if (c.hasWallet) WalletHome(c, onReceive = { go(Page.Receive) }, onSend = { go(Page.Send) }, onOpen = { url -> openUrl(context, url) })
                    else Onboarding(
                        deviceSecure = c.vault.isDeviceSecure(),
                        onImport = { go(Page.Import) },
                        onCreate = { runBusy { go(Page.Create(withContext(Dispatchers.Default) { EvmWallet.newPhrase(12) })) } },
                        onOpenSecurity = { openSecuritySettings(context) }
                    )

                    Page.Import -> ImportPhrase(busy = busy, onSubmit = { raw ->
                        runBusy {
                            val normalized = EvmWallet.normalize(raw)
                            val problem = withContext(Dispatchers.Default) { EvmWallet.checkPhrase(normalized) }
                            if (problem != null) { error = problem; return@runBusy }
                            val addrs = withContext(Dispatchers.Default) { EvmWallet.addresses(normalized, 5) }
                            go(Page.ChooseAccount(normalized, addrs))
                        }
                    })

                    is Page.ChooseAccount -> ChooseAccount(p.addresses, busy) { index ->
                        runBusy {
                            if (!auth("Simpan dompet", "Seed phrase akan dienkripsi di HP ini")) return@runBusy
                            withContext(Dispatchers.IO) { c.vault.save(p.phrase, index, p.addresses[index]) }
                            c.reloadWallet()
                            unlocked = true
                            GooseyCenter.toast("DeFi Wallet berhasil diimpor dan dienkripsi", "DeFi Wallet")
                            go(Page.Home)
                        }
                    }

                    is Page.Create -> CreatePhrase(p.phrase) {
                        val asks = (0 until 12).shuffled(java.security.SecureRandom()).take(3).sorted()
                        go(Page.VerifyCreate(p.phrase, asks))
                    }

                    is Page.VerifyCreate -> VerifyPhrase(p.phrase, p.asks, busy) {
                        runBusy {
                            if (!auth("Simpan dompet baru", "Seed phrase akan dienkripsi di HP ini")) return@runBusy
                            val addr = withContext(Dispatchers.Default) { EvmWallet.addresses(p.phrase, 1).first() }
                            withContext(Dispatchers.IO) { c.vault.save(p.phrase, 0, addr) }
                            c.reloadWallet()
                            unlocked = true
                            GooseyCenter.toast("Dompet baru siap dipakai", "DeFi Wallet")
                            go(Page.Home)
                        }
                    }

                    Page.Receive -> ReceivePage(c.address.orEmpty(), c.network, context)

                    Page.Send -> SendPage(c, busy) { to, amountText, max ->
                        runBusy {
                            val from = c.address ?: return@runBusy
                            val dest = when (val chk = EvmWallet.checkAddress(to)) {
                                is EvmWallet.AddressCheck.Invalid -> { error = chk.message; return@runBusy }
                                is EvmWallet.AddressCheck.Valid -> chk.checksummed
                            }
                            val rpc = c.rpc
                            val bal = rpc.balance(from).also { c.balance = it }
                            val buffer = c.network.l1FeeBufferWei
                            if (max) {
                                val q = rpc.gasQuote(from, dest, BigInteger.ZERO)
                                val v = bal - q.maxCost - buffer
                                if (v.signum() <= 0) { error = "Saldo tidak cukup untuk membayar biaya jaringan."; return@runBusy }
                                go(Page.Review(dest, v, q))
                            } else {
                                val v = EvmWallet.parseAmount(amountText) ?: run { error = "Nominal tidak valid (maks. 18 angka desimal)."; return@runBusy }
                                if (v > bal) { error = "Saldo tidak cukup."; return@runBusy }
                                val q = rpc.gasQuote(from, dest, v)
                                if (v + q.maxCost + buffer > bal) { error = "Saldo tidak cukup untuk nominal + biaya jaringan (maks. ${EvmWallet.format(q.maxCost + buffer)} ${c.network.symbol}). Kurangi nominal atau pakai Maks."; return@runBusy }
                                go(Page.Review(dest, v, q))
                            }
                        }
                    }

                    is Page.Review -> ReviewPage(c, p, busy) {
                        runBusy {
                            val from = c.address ?: return@runBusy
                            val net = c.network
                            val rpc = EvmRpc(net)
                            // Pastikan node benar-benar jaringan yang dipilih (lindungi dari salah jaringan)
                            if (rpc.chainId() != net.chainId) { error = "Node RPC tidak sesuai jaringan ${net.name}. Transaksi dibatalkan."; return@runBusy }
                            val nonce = rpc.pendingNonce(from)
                            if (!auth("Konfirmasi kirim", "${EvmWallet.format(p.value)} ${net.symbol} ke ${short(p.to)}")) return@runBusy
                            val raw = withContext(Dispatchers.Default) {
                                c.vault.withPhrase { phrase ->
                                    val key = EvmWallet.keyAt(phrase, c.vault.accountIndex)
                                    check(EvmWallet.addressOf(key).equals(from, ignoreCase = true)) { "Kunci tidak cocok dengan alamat dompet" }
                                    EvmWallet.signTransfer(key, net.chainId, nonce, p.to, p.value, p.quote)
                                }
                            }
                            val hash = rpc.sendRaw(raw)
                            c.store.add(DefiStore.SentTx(hash, net.chainId, p.to, p.value, System.currentTimeMillis(), "pending"))
                            c.history = c.store.history()
                            go(Page.Sent(hash, net))
                            c.refresh()
                        }
                    }

                    is Page.Sent -> SentPage(p, onOpen = { openUrl(context, p.network.txUrl(p.hash)) }, onDone = { go(Page.Home) })

                    Page.Reveal -> RevealPage(busy) { onShow ->
                        runBusy {
                            if (!auth("Tampilkan seed phrase", "Pastikan tidak ada orang di sekitar Anda")) return@runBusy
                            val words = withContext(Dispatchers.Default) { c.vault.withPhrase { it.split(' ') } }
                            onShow(words)
                        }
                    }
                }
                error?.let { ErrorBox(it) }
            }
        }
    }

    if (confirmDelete) DeleteDialog(onDismiss = { confirmDelete = false }) {
        confirmDelete = false
        runBusy {
            if (!auth("Hapus dompet", "Dompet akan dihapus dari HP ini")) return@runBusy
            c.vault.delete()
            c.store.clear()
            c.reloadWallet()
            GooseyCenter.toast("DeFi Wallet dihapus dari perangkat ini", "DeFi Wallet")
            go(Page.Home)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Halaman
// ---------------------------------------------------------------------------------------------

@Composable
private fun Onboarding(deviceSecure: Boolean, onImport: () -> Unit, onCreate: () -> Unit, onOpenSecurity: () -> Unit) {
    HeroCard {
        Text("DeFi Wallet", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        Text("Dompet kripto non-kustodian: hanya Anda yang memegang kunci.", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            listOf("Ethereum", "Base", "Arbitrum", "Optimism", "Polygon", "BNB").forEach { Chip(it) }
        }
    }
    GlassCard(Modifier.fillMaxWidth()) {
        Text("Standar keamanan", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
        SecurityPoint("🛡", "Seed phrase dienkripsi AES-256 di Android Keystore (chip keamanan/StrongBox bila ada).")
        SecurityPoint("🔒", "Setiap kirim & lihat seed phrase wajib sidik jari atau PIN HP.")
        SecurityPoint("☁", "Tidak pernah dikirim ke server, cloud, Firestore, maupun website DRACK.")
        SecurityPoint("🙈", "Layar diblokir dari screenshot, rekam layar, dan pratinjau aplikasi terbaru.")
        SecurityPoint("✅", "Transaksi diperiksa ulang (alamat, nominal, chain ID) sebelum dikirim.")
    }
    if (!deviceSecure) {
        WarnBox("HP ini belum memakai kunci layar. Aktifkan PIN/pola/sidik jari agar dompet bisa dienkripsi dengan aman.")
        DefiButton("Buka pengaturan keamanan", onClick = onOpenSecurity, primary = false)
    }
    DefiButton("Impor seed phrase", onClick = onImport, enabled = deviceSecure)
    DefiButton("Buat dompet baru", onClick = onCreate, enabled = deviceSecure, primary = false)
    Text(
        "Seed phrase 12–24 kata dari MetaMask, Rainbow, Coinbase Wallet, Trust Wallet, atau dompet lain yang Anda pakai lewat WAGMI/WalletConnect bisa diimpor di sini.",
        color = Dim, fontSize = 12.sp, lineHeight = 17.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun LockedCard(address: String, busy: Boolean, onUnlock: () -> Unit) {
    LaunchedEffect(Unit) { onUnlock() }
    Spacer(Modifier.height(24.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(88.dp).clip(CircleShape).background(Brush.linearGradient(DefiGradient)), contentAlignment = Alignment.Center) {
            AppIcon("🔒", tint = Color.White, size = 40.dp)
        }
    }
    Text("Dompet terkunci", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Text(short(address, 8, 6), color = Dim, fontFamily = FontFamily.Monospace, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    DefiButton("Buka dengan sidik jari / PIN", onClick = onUnlock, enabled = !busy, loading = busy)
}

@Composable
private fun ImportPhrase(busy: Boolean, onSubmit: (String) -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { text = "" } }
    val count = EvmWallet.wordCount(text)
    WarnBox("Jangan pernah membagikan seed phrase kepada siapa pun, termasuk yang mengaku dari DRACK. Siapa pun yang memilikinya bisa menguras dompet Anda.")
    GlassCard(Modifier.fillMaxWidth()) {
        Text("Seed phrase (frasa pemulihan)", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text("Pisahkan setiap kata dengan spasi.", color = Dim, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4,
            maxLines = 6,
            placeholder = { Text("kata1 kata2 kata3 …", color = Dim) },
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            colors = fieldColors(),
            shape = RoundedCornerShape(14.dp),
            textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "$count kata",
                color = if (count in EvmWallet.WORD_COUNTS) Mint else Dim,
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
            )
            SmallAction(if (visible) "Sembunyikan" else "Tampilkan", if (visible) "🙈" else "👁") { visible = !visible }
            Spacer(Modifier.width(8.dp))
            SmallAction("Tempel", "📋") {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val pasted = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                if (!pasted.isNullOrBlank()) {
                    text = pasted
                    // Hapus seed phrase dari clipboard agar tidak bisa dibaca aplikasi lain
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) cm.clearPrimaryClip() else cm.setPrimaryClip(ClipData.newPlainText("", ""))
                    GooseyCenter.toast("Seed phrase ditempel. Clipboard sudah dibersihkan.", "DeFi Wallet")
                }
            }
        }
    }
    DefiButton("Lanjut", onClick = { onSubmit(text) }, enabled = count in EvmWallet.WORD_COUNTS && !busy, loading = busy)
}

@Composable
private fun ChooseAccount(addresses: List<String>, busy: Boolean, onSave: (Int) -> Unit) {
    var selected by remember { mutableIntStateOf(0) }
    Text("Seed phrase valid. Pilih akun yang alamatnya sama dengan di dompet Anda (mis. MetaMask: Akun 1 = alamat pertama).", color = Dim, fontSize = 13.sp, lineHeight = 18.sp)
    GlassCard(Modifier.fillMaxWidth()) {
        addresses.forEachIndexed { i, a ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (i == selected) DefiPurple.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable { selected = i }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(20.dp).clip(CircleShape).border(2.dp, if (i == selected) DefiPurple else Dim, CircleShape),
                    contentAlignment = Alignment.Center
                ) { if (i == selected) Box(Modifier.size(10.dp).clip(CircleShape).background(DefiPurple)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Akun ${i + 1}", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(short(a, 10, 8), color = Dim, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    Text(EvmWallet.path(i), color = Dim.copy(alpha = 0.7f), fontSize = 10.sp)
                }
            }
        }
    }
    DefiButton("Simpan dengan sidik jari / PIN", onClick = { onSave(selected) }, enabled = !busy, loading = busy)
}

@Composable
private fun CreatePhrase(phrase: String, onNext: () -> Unit) {
    var ack by remember { mutableStateOf(false) }
    WarnBox("Tulis 12 kata ini di kertas sesuai urutan dan simpan di tempat aman. Jangan screenshot atau simpan di cloud. Kehilangan seed phrase = kehilangan dana.")
    WordGrid(phrase.split(' '))
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { ack = !ack }) {
        Checkbox(checked = ack, onCheckedChange = { ack = it }, colors = CheckboxDefaults.colors(checkedColor = DefiPurple))
        Text("Saya sudah menulis seed phrase ini dengan benar.", color = Ink, fontSize = 13.sp)
    }
    DefiButton("Lanjut verifikasi", onClick = onNext, enabled = ack)
}

@Composable
private fun VerifyPhrase(phrase: String, asks: List<Int>, busy: Boolean, onOk: () -> Unit) {
    val words = remember(phrase) { phrase.split(' ') }
    val answers = remember { mutableStateListOf("", "", "") }
    var wrong by remember { mutableStateOf(false) }
    Text("Masukkan kata sesuai nomornya untuk memastikan catatan Anda benar.", color = Dim, fontSize = 13.sp)
    GlassCard(Modifier.fillMaxWidth()) {
        asks.forEachIndexed { i, idx ->
            OutlinedTextField(
                value = answers[i],
                onValueChange = { answers[i] = it.trim().lowercase(Locale.ROOT); wrong = false },
                label = { Text("Kata ke-${idx + 1}") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = if (i < 2) ImeAction.Next else ImeAction.Done),
                colors = fieldColors(),
                shape = RoundedCornerShape(14.dp)
            )
        }
    }
    if (wrong) ErrorBox("Kata belum cocok. Periksa kembali catatan Anda.")
    DefiButton("Simpan dompet", enabled = answers.all { it.isNotEmpty() } && !busy, loading = busy, onClick = {
        if (asks.indices.all { answers[it] == words[asks[it]] }) onOk() else wrong = true
    })
}

@Composable
private fun WalletHome(c: DefiController, onReceive: () -> Unit, onSend: () -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val net = c.network
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EvmNetworks.all.forEach { n ->
            val on = n.id == net.id
            val col = Color(n.color)
            Row(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) col.copy(alpha = 0.18f) else Hairline.copy(alpha = 0.05f))
                    .border(1.dp, if (on) col.copy(alpha = 0.6f) else Hairline.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                    .clickable { c.selectNetwork(n) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(col))
                Spacer(Modifier.width(6.dp))
                Text(n.name, color = if (on) Ink else Dim, fontSize = 12.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
    HeroCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Saldo ${net.name}", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, modifier = Modifier.weight(1f))
            if (net.isTestnet) Chip("Testnet")
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).pressScale { c.refresh() },
                contentAlignment = Alignment.Center
            ) {
                if (c.loading) CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                else AppIcon("🔄", tint = Color.White, size = 18.dp, contentDescription = "Muat ulang saldo")
            }
        }
        Spacer(Modifier.height(6.dp))
        val bal = c.balance
        Text(
            when {
                c.hideBalance -> "•••••• ${net.symbol}"
                bal == null -> "— ${net.symbol}"
                else -> "${EvmWallet.format(bal)} ${net.symbol}"
            },
            color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        if (!c.hideBalance && bal != null) c.idrValue(bal)?.let { Text(it, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp) }
        c.balanceError?.let { Text(it, color = Color(0xFFFFE4E4), fontSize = 12.sp) }
        Spacer(Modifier.height(14.dp))
        val addr = c.address.orEmpty()
        Row(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.16f))
                .clickable { copyAddress(context, addr) }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(short(addr, 8, 6), color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            Spacer(Modifier.width(8.dp))
            AppIcon("📋", tint = Color.White, size = 16.dp, contentDescription = "Salin alamat")
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroAction("Terima", "↙", Modifier.weight(1f), onReceive)
            HeroAction("Kirim", "↗", Modifier.weight(1f), onSend)
            HeroAction("Explorer", "🌐", Modifier.weight(1f)) { onOpen(net.addressUrl(addr)) }
        }
    }
    val hist = c.history
    GlassCard(Modifier.fillMaxWidth()) {
        Text("Riwayat kirim", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text("Transaksi masuk & lengkap: buka Explorer.", color = Dim, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        if (hist.isEmpty()) Text("Belum ada transaksi yang dikirim dari HP ini.", color = Dim, fontSize = 13.sp, modifier = Modifier.padding(vertical = 10.dp))
        hist.take(15).forEach { tx ->
            val n = tx.network
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { n?.let { onOpen(it.txUrl(tx.hash)) } }.padding(vertical = 9.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Coral.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                    AppIcon("↗", tint = Coral, size = 18.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Ke ${short(tx.to)}", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("${n?.name ?: "Chain ${tx.chainId}"} · ${java.text.SimpleDateFormat("d MMM HH.mm", Locale("id", "ID")).format(java.util.Date(tx.time))}", color = Dim, fontSize = 11.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("-${EvmWallet.format(tx.valueWei)} ${n?.symbol ?: ""}", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    val (label, col) = when (tx.status) { "success" -> "Berhasil" to Mint; "failed" -> "Gagal" to Coral; else -> "Diproses" to Amber }
                    Text(label, color = col, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        AppIcon("🛡", tint = Mint, size = 14.dp)
        Spacer(Modifier.width(6.dp))
        Text("Kunci privat terenkripsi di Android Keystore · tidak pernah ke cloud", color = Dim, fontSize = 11.sp)
    }
}

@Composable
private fun ReceivePage(address: String, net: EvmNetwork, context: Context) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Pindai untuk mengirim ke dompet ini", color = Dim, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            Box(Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White).padding(10.dp)) { QrCode(address, 220.dp) }
            Spacer(Modifier.height(14.dp))
            Text(groupedAddress(address), color = Ink, fontFamily = FontFamily.Monospace, fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 20.sp)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DefiButton("Salin", onClick = { copyAddress(context, address) }, modifier = Modifier.weight(1f))
                DefiButton("Bagikan", primary = false, modifier = Modifier.weight(1f), onClick = {
                    val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, address)
                    runCatching { context.startActivity(Intent.createChooser(i, "Bagikan alamat")) }
                })
            }
        }
    }
    WarnBox("Alamat ini sama untuk semua jaringan EVM. Pastikan pengirim memakai jaringan ${net.name} (${net.symbol}). Aset dari jaringan non-EVM (mis. Bitcoin, Solana, Tron) akan hilang.")
}

@Composable
private fun SendPage(c: DefiController, busy: Boolean, onNext: (to: String, amount: String, max: Boolean) -> Unit) {
    val context = LocalContext.current
    val net = c.network
    var to by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    val addrCheck = if (to.isBlank()) null else EvmWallet.checkAddress(to)
    GlassCard(Modifier.fillMaxWidth()) {
        Text("Jaringan: ${net.name}", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text("Saldo: ${c.balance?.let { EvmWallet.format(it) } ?: "—"} ${net.symbol}", color = Dim, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = to,
            onValueChange = { to = it.trim() },
            label = { Text("Alamat tujuan (0x…)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            isError = addrCheck is EvmWallet.AddressCheck.Invalid,
            supportingText = {
                when (addrCheck) {
                    is EvmWallet.AddressCheck.Invalid -> Text(addrCheck.message, color = Coral)
                    is EvmWallet.AddressCheck.Valid -> Text(
                        if (addrCheck.checksummed.equals(c.address, true)) "Ini alamat Anda sendiri." else "Alamat valid ✓",
                        color = if (addrCheck.checksummed.equals(c.address, true)) Amber else Mint
                    )
                    null -> {}
                }
            },
            trailingIcon = {
                TextButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()?.let { to = it }
                }) { Text("Tempel", color = Sky) }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Next),
            colors = fieldColors(),
            shape = RoundedCornerShape(14.dp),
            textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = amount,
            onValueChange = { v -> amount = v.filter { it.isDigit() || it == '.' || it == ',' }.take(40) },
            label = { Text("Nominal (${net.symbol})") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            supportingText = { EvmWallet.parseAmount(amount)?.let { w -> c.idrValue(w)?.let { Text(it, color = Dim) } } },
            trailingIcon = { TextButton(onClick = { onNext(to, "", true) }, enabled = addrCheck is EvmWallet.AddressCheck.Valid && !busy) { Text("Maks", color = Sky) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            colors = fieldColors(),
            shape = RoundedCornerShape(14.dp),
            textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )
    }
    if (net.isTestnet) WarnBox("Sepolia adalah jaringan uji coba: koinnya tidak bernilai. Cocok untuk mencoba alur kirim dengan aman.")
    DefiButton("Periksa transaksi", onClick = { onNext(to, amount, false) }, enabled = addrCheck is EvmWallet.AddressCheck.Valid && amount.isNotBlank() && !busy, loading = busy)
}

@Composable
private fun ReviewPage(c: DefiController, p: Page.Review, busy: Boolean, onConfirm: () -> Unit) {
    val net = c.network
    val fee = p.quote.maxCost
    GlassCard(Modifier.fillMaxWidth()) {
        Text("Periksa dengan teliti", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text("Transaksi blockchain tidak bisa dibatalkan.", color = Dim, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        KV("Jaringan", "${net.name} · chain ${net.chainId}")
        KV("Dari", short(c.address.orEmpty(), 8, 6))
        Text("Ke", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        // Alamat lengkap, awal & akhir ditebalkan → lindungi dari "address poisoning"
        Text(
            buildAnnotatedString {
                val a = p.to
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = DefiPurple)) { append(a.take(8)) }
                append(a.substring(8, a.length - 6))
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = DefiPurple)) { append(a.takeLast(6)) }
            },
            color = Ink, fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 19.sp
        )
        Spacer(Modifier.height(8.dp))
        KV("Nominal", "${EvmWallet.format(p.value, maxFraction = 8)} ${net.symbol}", bold = true)
        c.idrValue(p.value)?.let { KV("", it) }
        KV("Biaya jaringan (maks.)", "${EvmWallet.format(fee, maxFraction = 8)} ${net.symbol}")
        KV("Total maks.", "${EvmWallet.format(p.value + fee, maxFraction = 8)} ${net.symbol}", bold = true)
        Text(
            if (p.quote.eip1559) "EIP-1559 · biaya nyata biasanya lebih kecil dari batas maksimum." else "Legacy gas (EIP-155).",
            color = Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp)
        )
    }
    if (p.to.equals(c.address, ignoreCase = true)) WarnBox("Anda mengirim ke alamat sendiri.")
    DefiButton("Konfirmasi dengan sidik jari / PIN", onClick = onConfirm, enabled = !busy, loading = busy)
}

@Composable
private fun SentPage(p: Page.Sent, onOpen: () -> Unit, onDone: () -> Unit) {
    Spacer(Modifier.height(20.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(84.dp).clip(CircleShape).background(Mint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) { AppIcon("✅", tint = Mint, size = 44.dp) }
    }
    Text("Transaksi dikirim ke jaringan", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Text("Menunggu konfirmasi di ${p.network.name}. Status diperbarui otomatis di riwayat.", color = Dim, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    GlassCard(Modifier.fillMaxWidth()) { KV("Hash", short(p.hash, 10, 8)) }
    DefiButton("Lihat di explorer", onClick = onOpen, primary = false)
    DefiButton("Selesai", onClick = onDone)
}

@Composable
private fun RevealPage(busy: Boolean, onRequest: (onShow: (List<String>) -> Unit) -> Unit) {
    var words by remember { mutableStateOf<List<String>?>(null) }
    var left by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) { onDispose { words = null } }
    LaunchedEffect(words) {
        if (words != null) {
            left = 60
            while (left > 0) { delay(1000); left-- }
            words = null
        }
    }
    WarnBox("Siapa pun yang melihat seed phrase ini bisa mengambil seluruh aset Anda. Pastikan tidak ada orang atau kamera di sekitar.")
    val w = words
    if (w == null) {
        DefiButton("Tampilkan (sidik jari / PIN)", onClick = { onRequest { words = it } }, enabled = !busy, loading = busy)
    } else {
        WordGrid(w)
        Text("Disembunyikan otomatis dalam $left detik", color = Dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        DefiButton("Sembunyikan sekarang", onClick = { words = null }, primary = false)
    }
}

@Composable
private fun DeleteDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    var typed by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurface,
        title = { Text("Hapus dompet dari HP ini?", color = Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Dana TIDAK hilang dari blockchain, tetapi Anda hanya bisa mengaksesnya lagi dengan seed phrase. Pastikan seed phrase sudah dicatat.", color = Dim, fontSize = 13.sp, lineHeight = 18.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = typed, onValueChange = { typed = it }, singleLine = true, label = { Text("Ketik HAPUS") }, colors = fieldColors(), shape = RoundedCornerShape(12.dp))
            }
        },
        confirmButton = { TextButton(onClick = onConfirm, enabled = typed.trim() == "HAPUS") { Text("Hapus", color = if (typed.trim() == "HAPUS") Coral else Dim, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = Dim) } }
    )
}

// ---------------------------------------------------------------------------------------------
// Komponen kecil
// ---------------------------------------------------------------------------------------------

@Composable
private fun DefiHeader(title: String, onBack: () -> Unit, menu: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)?) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Hairline.copy(alpha = 0.06f)).pressScale(onClick = onBack), contentAlignment = Alignment.Center) {
            Text("‹", color = Ink, fontSize = 26.sp, modifier = Modifier.padding(bottom = 3.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon("🛡", tint = Mint, size = 12.dp)
                Spacer(Modifier.width(4.dp))
                Text("Non-kustodian · terenkripsi di perangkat", color = Dim, fontSize = 11.sp)
            }
        }
        if (menu != null) {
            Box {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Hairline.copy(alpha = 0.06f)).pressScale { open = true }, contentAlignment = Alignment.Center) {
                    Text("⋯", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.background(DialogSurface)) { menu { open = false } }
            }
        }
    }
}

@Composable
private fun HeroCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(DefiGradient))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(24.dp))
            .padding(20.dp),
        content = content
    )
}

@Composable
private fun HeroAction(label: String, icon: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(14.dp))
            .pressScale(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(icon, tint = Color.White, size = 20.dp)
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Chip(text: String) {
    Text(
        text, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
private fun SecurityPoint(icon: String, text: String) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(Mint.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { AppIcon(icon, tint = Mint, size = 15.dp) }
        Spacer(Modifier.width(10.dp))
        Text(text, color = Ink, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun WordGrid(words: List<String>) {
    GlassCard(Modifier.fillMaxWidth()) {
        words.chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEachIndexed { col, w ->
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(Hairline.copy(alpha = 0.05f)).padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${row * 2 + col + 1}", color = Dim, fontSize = 11.sp, modifier = Modifier.width(22.dp))
                        Text(w, color = Ink, fontFamily = FontFamily.Monospace, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun KV(k: String, v: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(k, color = Dim, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(v, color = Ink, fontSize = 13.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.End)
    }
}

@Composable
private fun SmallAction(label: String, icon: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).background(Hairline.copy(alpha = 0.06f)).pressScale(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(icon, tint = Sky, size = 14.dp)
        Spacer(Modifier.width(4.dp))
        Text(label, color = Sky, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DefiButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier.fillMaxWidth(), enabled: Boolean = true, primary: Boolean = true, loading: Boolean = false) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .height(52.dp)
            .clip(shape)
            .then(
                if (primary) Modifier.background(if (enabled) Brush.linearGradient(listOf(DefiPurple, BankBlue)) else Brush.linearGradient(listOf(Dim.copy(alpha = 0.3f), Dim.copy(alpha = 0.3f))))
                else Modifier.background(Hairline.copy(alpha = 0.06f)).border(1.dp, Hairline.copy(alpha = 0.12f), shape)
            )
            .pressScale(enabled = enabled && !loading, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = if (primary) Color.White else Sky, strokeWidth = 2.dp)
        else Text(text, color = if (primary) Color.White else if (enabled) Ink else Dim, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
private fun WarnBox(text: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Amber.copy(alpha = 0.12f)).border(1.dp, Amber.copy(alpha = 0.3f), RoundedCornerShape(14.dp)).padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        AppIcon("⚠", tint = Amber, size = 18.dp)
        Spacer(Modifier.width(10.dp))
        Text(text, color = Ink, fontSize = 12.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun ErrorBox(text: String) {
    Text(
        text, color = Coral, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Coral.copy(alpha = 0.12f)).border(1.dp, Coral.copy(alpha = 0.28f), RoundedCornerShape(12.dp)).padding(12.dp)
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Ink, unfocusedTextColor = Ink,
    focusedBorderColor = DefiPurple, unfocusedBorderColor = Hairline.copy(alpha = 0.16f),
    focusedLabelColor = DefiPurple, unfocusedLabelColor = Dim, cursorColor = DefiPurple
)

// ---------------------------------------------------------------------------------------------
// Utilitas
// ---------------------------------------------------------------------------------------------

private fun short(a: String, head: Int = 6, tail: Int = 4) = if (a.length <= head + tail + 1) a else a.take(head) + "…" + a.takeLast(tail)

private fun groupedAddress(a: String) = if (a.length < 42) a else a.take(2) + " " + a.drop(2).chunked(4).chunked(5).joinToString("\n") { it.joinToString(" ") }

private fun copyAddress(context: Context, address: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Alamat dompet", address)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) }
    }
    cm.setPrimaryClip(clip)
    GooseyCenter.toast("Alamat disalin. Periksa kembali saat menempel.", "DeFi Wallet")
}

private fun openUrl(context: Context, url: String) {
    if (!url.startsWith("https://")) return
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun openSecuritySettings(context: Context) {
    runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

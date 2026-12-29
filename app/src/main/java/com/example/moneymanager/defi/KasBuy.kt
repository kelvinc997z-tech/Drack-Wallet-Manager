package com.example.moneymanager.defi

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymanager.Dim
import com.example.moneymanager.GlassCard
import com.example.moneymanager.Ink
import com.example.moneymanager.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun KasBuyOptions(busy: Boolean, rupiah: () -> Unit, swap: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth().testTag("buy_kas"), onClick = if (busy) null else rupiah) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChainLogo(Chains.byId(KASPA_ID))
            Column(Modifier.weight(1f)) {
                Text("Kaspa · KAS", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(tr("QRIS · Rupiah (uji)"), color = Dim)
            }
            Text("›", color = Ink, fontSize = 26.sp)
        }
    }
    DefiButton(tr("Tukar USDT ke KAS"), onClick = swap, enabled = !busy, primary = false)
}

private fun rupiah(value: Long) = "Rp" + NumberFormat.getIntegerInstance(Locale("id", "ID")).format(value)

private fun kasAmount(units: Long): String {
    val amount = units.toBigDecimal().movePointLeft(8).stripTrailingZeros().toPlainString()
    return amount.replace('.', ',') + " KAS"
}

internal data class KasQuote(val amount: Long, val rate: Long, val address: String, val demo: Boolean) {
    val units = KasQrisClient.units(amount, rate)
}

@Composable
private fun KasSummary(address: String, amount: Long, units: Long, rate: Long? = null) {
    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChainLogo(Chains.byId(KASPA_ID))
            Column(Modifier.weight(1f)) {
                Text(kasAmount(units), color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text(rupiah(amount) + " · QRIS", color = Dim)
            }
        }
        if (rate != null) Text(tr("Kurs uji") + " · " + rupiah(rate) + " / KAS", color = Ink, modifier = Modifier.padding(top = 14.dp))
        Text(tr("Alamat Kaspa penerima"), color = Dim, modifier = Modifier.padding(top = 14.dp))
        Text(address, color = Ink, fontSize = 13.sp)
    }
}

@Composable
internal fun KasQrisPanel(
    store: DefiStore, address: String, busy: Boolean, verified: () -> Boolean, link: (String) -> Unit,
    fetchRate: suspend () -> Long? = { KasQrisClient.rate() },
) {
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var demo by remember { mutableStateOf(false) }
    var review by remember { mutableStateOf<KasQuote?>(null) }
    var demoPayment by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var receiptId by remember { mutableStateOf(store.lastQrisOrder(address)) }
    var created by remember { mutableStateOf<KasQrisClient.Order?>(null) }
    val id = receiptId
    val enabled = !busy && !sending
    if (id != null) {
        KasReceipt(id, address, created, enabled, link) {
            store.resetQrisRequest(address)
            receiptId = null
            created = null
            input = ""
        }
        return
    }
    Text(if (demo) tr("Demo lokal · Tanpa pembayaran atau perubahan saldo.")
        else tr("QRIS uji · Tidak ada rupiah atau KAS yang berpindah."), color = Dim)
    val quote = review
    if (quote != null) {
        fun edit() { review = null; failed = false; demoPayment = false }
        BackHandler { if (enabled) edit() }
        if (quote.demo && demoPayment) {
            KasDemoPayment(quote) { edit(); input = ""; demo = false }
            return
        }
        Text(tr("Konfirmasi pembelian"), color = Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        KasSummary(quote.address, quote.amount, quote.units, quote.rate)
        if (failed) Text(tr("QRIS belum dapat dibuat. Periksa kode akses atau perbarui kurs."), color = Ink)
        DefiButton(if (quote.demo) tr("Konfirmasi demo") else tr("Konfirmasi dan buat QRIS"),
            modifier = Modifier.fillMaxWidth().testTag("kas_confirm"), enabled = enabled, loading = sending, onClick = {
                if (sending || !verified() || quote.address != address) return@DefiButton
                if (quote.demo) {
                    demoPayment = true
                    return@DefiButton
                }
                sending = true
                failed = false
                scope.launch {
                    try {
                        val request = store.qrisRequest(address, quote.amount, quote.rate)
                        val order = KasQrisClient.create(address, quote.amount, quote.rate, request, code)
                        if (verified()) {
                            store.rememberQrisOrder(address, order.id)
                            code = ""
                            created = order
                            receiptId = order.id
                            review = null
                        }
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { failed = true }
                    finally { sending = false }
                }
            })
        DefiButton(tr("Ubah nominal"), onClick = { edit() }, enabled = enabled, primary = false)
        return
    }

    var rate by remember { mutableStateOf<Long?>(null) }
    var loading by remember { mutableStateOf(true) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(refresh, demo) {
        if (demo) return@LaunchedEffect
        loading = true
        rate = try { fetchRate() }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { null }
        loading = false
    }
    val price = if (demo) 2_000L else rate
    val amount = input.toLongOrNull() ?: 0L
    val preview = price?.let { runCatching { KasQuote(amount, it, address, demo) }.getOrNull() }
    OutlinedTextField(input, onValueChange = { if (it.matches(Regex("[0-9]{0,8}"))) input = it },
        label = { Text(tr("Nominal rupiah")) }, prefix = { Text("Rp ") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().testTag("kas_amount"))
    Text(tr("Rp1.500 – Rp10.000.000"), color = Dim, fontSize = 12.sp)
    if (price != null) {
        if (preview != null) KasSummary(address, amount, preview.units, price)
        else Text(tr("Kurs uji") + " · " + rupiah(price) + " / KAS", color = Ink)
        if (input.isNotBlank() && preview == null) Text(tr("Nominal di luar batas pembelian."), color = Ink)
        if (!demo) {
            OutlinedTextField(code, onValueChange = { code = it.trim().lowercase().take(64) },
                label = { Text(tr("Kode akses QRIS uji")) }, singleLine = true,
                supportingText = { Text(tr("Gunakan kode pengujian dari pemilik DrackPay.")) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
        }
        DefiButton(tr("Tinjau pembelian"), onClick = { review = preview },
            modifier = Modifier.fillMaxWidth().testTag("kas_review"),
            enabled = enabled && preview != null && (demo || (!loading && code.matches(Regex("[a-f0-9]{64}")))))
    } else if (loading) Text(tr("Memuat kurs uji…"), color = Ink)
    else {
        Text(tr("QRIS uji belum tersedia."), color = Ink)
        DefiButton(tr("Coba lagi"), onClick = { refresh++ }, primary = false)
    }
    DefiButton(if (demo) tr("Kembali ke QRIS uji") else tr("Coba demo tanpa kode"),
        onClick = { code = ""; demo = !demo }, primary = false, enabled = enabled,
        modifier = Modifier.fillMaxWidth().testTag("kas_demo"))
}

// This composable has no store, HTTP client or signing capability.
@Composable
private fun KasDemoPayment(quote: KasQuote, finish: () -> Unit) {
    var paid by remember { mutableStateOf(false) }
    Text(if (paid) tr("Simulasi pengiriman KAS selesai") else tr("Menunggu pembayaran demo"),
        color = Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
    KasSummary(quote.address, quote.amount, quote.units, quote.rate)
    if (!paid) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            // Plain text only. Never encode a payment request, destination or checkout URL.
            QrCode("DRACK Wallet DEMO - NOT A PAYMENT", 192.dp)
        }
        Text(tr("QR contoh ini tidak bisa digunakan untuk membayar."), color = Dim)
        DefiButton(tr("Simulasikan pembayaran"), onClick = { paid = true },
            modifier = Modifier.fillMaxWidth().testTag("kas_demo_pay"))
    } else {
        Text(tr("Tidak ada KAS yang dikirim."), color = Ink, modifier = Modifier.testTag("kas_demo_done"))
        DefiButton(tr("Selesai"), onClick = finish)
    }
}

@Composable
private fun KasReceipt(
    id: String, address: String, initial: KasQrisClient.Order?, enabled: Boolean,
    link: (String) -> Unit, newOrder: () -> Unit,
) {
    val owner = LocalLifecycleOwner.current
    var order by remember(id) { mutableStateOf(initial) }
    var checking by remember(id) { mutableStateOf(false) }
    var failed by remember(id) { mutableStateOf(false) }
    var refresh by remember(id) { mutableIntStateOf(0) }
    LaunchedEffect(owner, id, address, refresh) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            do {
                checking = true
                try {
                    val latest = KasQrisClient.status(id, address)
                    val prior = order
                    check(prior == null || (prior.amount == latest.amount && prior.units == latest.units))
                    order = latest
                    failed = false
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { failed = true }
                finally { checking = false }
                if (failed || order?.awaitingUpdate != true) break
                delay(15_000)
            } while (true)
        }
    }
    Text(tr("Pesanan QRIS uji terakhir"), color = Dim)
    order?.let { result ->
        val status = when (result.status) {
            "pending" -> tr("Menunggu pembayaran uji")
            "paid" -> when (result.step) {
                "simulated" -> tr("Simulasi pengiriman KAS selesai")
                "reviewed" -> tr("Pembayaran uji diverifikasi")
                else -> tr("Pembayaran uji lunas, menunggu verifikasi")
            }
            "expired" -> tr("Kedaluwarsa")
            "failed", "cancelled" -> tr("Pembayaran uji dibatalkan atau gagal")
            "refunded", "partially_refunded" -> tr("Pengembalian dana uji tercatat")
            else -> tr("Status masih diproses")
        }
        Text(status, color = Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        KasSummary(address, result.amount, result.units)
        Text(tr("QRIS uji · Tidak ada rupiah atau KAS yang berpindah."), color = Dim)
        if (result.status == "pending" && !failed) {
            var image by remember(id) { mutableStateOf<Bitmap?>(null) }
            var imageError by remember(id) { mutableStateOf(false) }
            LaunchedEffect(id, refresh) {
                if (image == null) {
                    imageError = false
                    try { image = KasQrisClient.image(result) }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { imageError = true }
                }
            }
            image?.let {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Image(it.asImageBitmap(), tr("QRIS uji"), Modifier.size(236.dp)
                        .background(Color.White, RoundedCornerShape(16.dp)).padding(12.dp))
                }
            }
            if (imageError) Text(tr("Kode QR belum tersedia. Buka di DRACK Pay atau coba lagi."), color = Ink)
            DefiButton(tr("Buka di DRACK Pay"), onClick = { link(result.checkoutUrl) }, enabled = enabled)
        }
    }
    if (failed) Text(tr("Status pesanan belum bisa dimuat. Coba lagi."), color = Ink)
    DefiButton(tr("Perbarui status"), onClick = { refresh++ }, primary = false, loading = checking, enabled = enabled)
    DefiButton(tr("Pesanan baru"), onClick = newOrder, primary = false, enabled = enabled && !checking)
}

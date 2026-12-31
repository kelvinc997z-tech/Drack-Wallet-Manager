package com.example.moneymanager.defi

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneymanager.AppIcon
import com.example.moneymanager.Dim
import com.example.moneymanager.GlassCard
import com.example.moneymanager.Ink
import com.example.moneymanager.Sky
import com.example.moneymanager.pressScale
import com.example.moneymanager.tr

/** Baris di Beranda DeFi: pintu ke tagihan, dan pengingat selama ada pembayaran yang belum lunas. */
@Composable
internal fun DrackPayRow(open: Int, enabled: Boolean, onClick: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth().pressScale(enabled = enabled, onClick = onClick)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppIcon("🧾", tint = Ink, size = 22.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("DRACK Pay", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(
                    if (open == 0) tr("Bayar tagihan dengan KAS atau USDT") else tr("{0} pembayaran menunggu konfirmasi", open),
                    color = Dim, fontSize = 12.sp
                )
            }
            Text("›", color = Dim, fontSize = 20.sp)
        }
    }
}

@Composable
internal fun DrackPayEntry(busy: Boolean, open: List<String>, lastInvoice: String?, onLoad: (String) -> Unit, onScan: () -> Unit) {
    var link by rememberSaveable { mutableStateOf("") }
    Text(tr("Tempel tautan tagihan dari penjual, atau pindai kode QR di halaman checkout."), color = Dim, fontSize = 13.sp, lineHeight = 18.sp)
    OutlinedTextField(
        value = link,
        onValueChange = { link = it.take(300) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(tr("Tautan tagihan DRACK Pay")) },
        colors = fieldColors(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        singleLine = true,
        enabled = !busy,
    )
    DefiButton(tr("Buka tagihan"), onClick = { onLoad(link) }, enabled = !busy && link.isNotBlank(), loading = busy)
    DefiButton(tr("Pindai kode QR"), onClick = onScan, enabled = !busy, primary = false)
    if (open.isNotEmpty()) GlassCard(Modifier.fillMaxWidth()) {
        Text(tr("Menunggu konfirmasi"), color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(4.dp))
        open.take(5).forEach { id ->
            Row(Modifier.fillMaxWidth().pressScale(enabled = !busy) { onLoad(DrackPayClient.checkoutUrl(id)) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Tagihan {0}", short(id, 8, 4)), color = Ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Text(tr("Lihat status"), color = Dim, fontSize = 12.sp)
            }
        }
    } else lastInvoice?.let {
        DefiButton(tr("Lihat pembayaran terakhir"), onClick = { onLoad(DrackPayClient.checkoutUrl(it)) }, enabled = !busy, primary = false)
    }
}

@Composable
internal fun DrackPaySummary(progress: DrackPayProgress) {
    val invoice = progress.invoice
    val status = when (invoice.status) {
        DrackPayInvoice.Status.PENDING -> when {
            progress.txId == null -> tr("Menunggu pembayaran")
            invoice.asset == DrackPayAsset.USDT && progress.confirmations != null && progress.confirmations < invoice.required -> tr("Menunggu konfirmasi jaringan")
            else -> tr("Menunggu verifikasi DRACK Pay")
        }
        DrackPayInvoice.Status.UNDERPAID -> tr("Pembayaran kurang")
        DrackPayInvoice.Status.CONFIRMING -> tr("Menunggu konfirmasi jaringan")
        DrackPayInvoice.Status.PAID -> tr("Lunas")
        DrackPayInvoice.Status.REVOKED -> tr("Dicabut penjual")
    }
    val confirmations = progress.confirmations ?: invoice.confirmations
    GlassCard(Modifier.fillMaxWidth()) {
        if (invoice.shop.isNotBlank()) KV(tr("Toko"), invoice.shop)
        invoice.orderRef?.let { KV(tr("Nomor pesanan"), it) }
        KV(tr("Jaringan"), invoice.asset.network)
        if (invoice.units.signum() > 0) KV(tr("Nominal tagihan"), invoice.amount(), bold = true)
        KV(tr("Status pembayaran"), status, bold = true)
        if (invoice.received.signum() > 0) KV(tr("Diterima"), invoice.amount(invoice.received))
        if (invoice.status != DrackPayInvoice.Status.PAID && invoice.tx == null && confirmations != null) KV(tr("Konfirmasi"), "$confirmations / ${invoice.required}")
        progress.txId?.let { Text(tr("ID transaksi") + "\n" + it, color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)) }
        if (progress.canPay && invoice.shop.isNotBlank()) Text(
            tr("Nama toko diisi sendiri oleh penjual. Pastikan tagihan ini memang dari penjual kamu."),
            color = Dim, fontSize = 11.sp, lineHeight = 15.sp, modifier = Modifier.padding(top = 6.dp)
        )
    }
}

/** Saldo yang dipakai untuk membayar tagihan USDT; null = belum dimuat. */
internal data class BscFunds(val usdt: java.math.BigInteger, val bnb: java.math.BigInteger)

@Composable
internal fun DrackPayDetail(
    progress: DrackPayProgress, stale: Boolean, busy: Boolean, kaspaReady: Boolean, funds: BscFunds?, canResend: Boolean,
    onActivateKaspa: () -> Unit, onPay: () -> Unit, onResend: () -> Unit, onRefresh: () -> Unit, onCheckout: () -> Unit,
) {
    val invoice = progress.invoice
    DrackPaySummary(progress)
    if (stale) Text(tr("Status terbaru belum tersedia. Rincian terakhir masih ditampilkan."), color = Dim)
    // Setelah dicabut, saran "bayar lagi" atau "kirim ulang" tidak boleh muncul
    if (invoice.status == DrackPayInvoice.Status.REVOKED) WarnBox(when {
        progress.issue == DrackPayProgress.Issue.FAILED -> tr("Transaksi gagal di jaringan dan USDT tidak terkirim. Penjual juga sudah mencabut tautan ini, jadi jangan bayar lagi.")
        progress.txId == null -> tr("Penjual sudah mencabut tautan ini. Jangan kirim dana.")
        invoice.tx.equals(progress.txId, true) -> tr("Penjual sudah mencabut tautan ini, tetapi pembayaranmu tercatat di DRACK Pay. Jangan bayar lagi. Hubungi penjual.")
        else -> tr("Penjual sudah mencabut tautan ini. Jangan bayar lagi. Hubungi penjual dan sertakan ID transaksi.")
    }) else when (progress.issue) {
        DrackPayProgress.Issue.FAILED -> WarnBox(tr("Transaksi sebelumnya gagal di jaringan. USDT tidak terkirim, hanya biaya jaringan yang terpakai. Kamu bisa membayar lagi."))
        DrackPayProgress.Issue.NOT_FOUND -> WarnBox(tr("Jaringan belum mengenal transaksi ini. Kirim ulang transaksi yang sama, tagihan tidak akan terbayar dua kali."))
        DrackPayProgress.Issue.REJECTED -> WarnBox(tr("Transaksi berhasil, tetapi DRACK Pay tidak mencocokkannya dengan tagihan ini. Jangan bayar lagi. Hubungi penjual dan sertakan ID transaksi."))
        DrackPayProgress.Issue.PAID_BY_OTHER -> WarnBox(tr("Tagihan ini lunas oleh transaksi lain. Hubungi penjual bila dana dari dompet ini juga terkirim."))
        null -> Unit
    }
    if (invoice.senderBound && invoice.status == DrackPayInvoice.Status.PENDING && progress.txId == null)
        WarnBox(tr("Tagihan ini hanya menerima pembayaran dari dompet yang didaftarkan di checkout. Lanjutkan pembayaran dari halaman checkout."))
    if (progress.canPay) {
        if (invoice.asset == DrackPayAsset.USDT) {
            GlassCard(Modifier.fillMaxWidth()) {
                KV(tr("Saldo USDT (BEP-20)"), funds?.let { EvmWallet.format(it.usdt, 18, 6) + " USDT" } ?: "-")
                KV(tr("Saldo BNB untuk biaya"), funds?.let { EvmWallet.format(it.bnb, 18, 8) + " BNB" } ?: "-")
            }
            DefiButton(tr("Tinjau pembayaran USDT"), onClick = onPay, enabled = !busy && !stale, loading = busy)
        } else if (!kaspaReady) DefiButton(tr("Aktifkan Kaspa"), onClick = onActivateKaspa, enabled = !busy)
        else DefiButton(tr("Tinjau pembayaran KAS"), onClick = onPay, enabled = !busy && !stale, loading = busy)
    } else if (progress.issue == DrackPayProgress.Issue.NOT_FOUND && canResend && invoice.canPay) {
        DefiButton(tr("Kirim ulang transaksi yang sama"), onClick = onResend, enabled = !busy && !stale, loading = busy)
    }
    DefiButton(tr("Perbarui status"), onClick = onRefresh, enabled = !busy, primary = false)
    DefiButton(tr("Buka checkout DRACK Pay"), onClick = onCheckout, enabled = !busy, primary = false)
}

@Composable
internal fun BscReviewPage(from: String, p: Page.BscReview, busy: Boolean, onConfirm: () -> Unit) {
    val invoice = p.invoice
    GlassCard(Modifier.fillMaxWidth()) {
        Text(tr("Periksa dengan teliti"), color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(tr("Transaksi blockchain tidak bisa dibatalkan."), color = Dim, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        if (invoice.shop.isNotBlank()) KV(tr("Toko"), invoice.shop)
        invoice.orderRef?.let { KV(tr("Nomor pesanan"), it) }
        KV(tr("Jaringan"), "BNB Smart Chain · chain ${BscUsdt.CHAIN_ID}")
        KV(tr("Dari"), short(from, 8, 6))
        Text(tr("Ke"), color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        // Alamat lengkap, awal dan akhir ditebalkan: lindungi dari "address poisoning"
        Text(
            buildAnnotatedString {
                val a = invoice.recipient
                val strong = SpanStyle(fontWeight = FontWeight.ExtraBold, color = Sky)
                withStyle(strong) { append(a.take(8)) }
                append(a.substring(8, a.length - 6))
                withStyle(strong) { append(a.takeLast(6)) }
            },
            color = Ink, fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 19.sp
        )
        Spacer(Modifier.height(8.dp))
        KV(tr("Kontrak"), "USDT · " + short(BSC_USDT, 6, 6))
        KV(tr("Nominal"), invoice.amount(), bold = true)
        KV(tr("Biaya jaringan (maks.)"), EvmWallet.format(p.quote.maxCost, 18, 8) + " BNB")
        Text(tr("USDT langsung masuk ke dompet penjual. DRACK Pay tidak memegang dana dan tidak bisa mengembalikannya."), color = Dim, fontSize = 11.sp, lineHeight = 15.sp, modifier = Modifier.padding(top = 6.dp))
    }
    DefiButton(tr("Konfirmasi dengan sidik jari / PIN"), onClick = onConfirm, enabled = !busy, loading = busy)
}

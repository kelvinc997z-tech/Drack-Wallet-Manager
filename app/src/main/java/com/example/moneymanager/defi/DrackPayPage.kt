package com.example.moneymanager.defi

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.sp
import com.example.moneymanager.Dim
import com.example.moneymanager.GlassCard
import com.example.moneymanager.tr
import java.math.BigInteger

@Composable
internal fun DrackPayEntry(busy: Boolean, lastInvoice: String?, onLoad: (String) -> Unit) {
    var link by rememberSaveable { mutableStateOf("") }
    val scan = rememberQrScanner { result -> if (result != null) onLoad(result) }
    Text(tr("Tempel tautan tagihan KAS dari DrackPay atau pindai kode QR tautannya."), color = Dim)
    OutlinedTextField(
        value = link,
        onValueChange = { link = it.take(300) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(tr("Tautan tagihan DrackPay")) },
        colors = fieldColors(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        singleLine = true,
        enabled = !busy,
    )
    DefiButton(tr("Buka tagihan"), onClick = { onLoad(link) }, enabled = !busy && link.isNotBlank(), loading = busy)
    DefiButton(tr("Pindai tautan DrackPay"), onClick = { scan(tr("Pindai kode QR tautan DrackPay")) }, enabled = !busy, primary = false)
    lastInvoice?.let {
        DefiButton(tr("Lihat pembayaran terakhir"), onClick = { onLoad(DrackPayClient.checkoutUrl(it)) }, enabled = !busy, primary = false)
    }
}

internal fun formatKas(units: Long) = EvmWallet.format(BigInteger.valueOf(units), 8, 8) + " KAS"

@Composable
internal fun DrackPaySummary(invoice: DrackPayInvoice, txId: String? = null) {
    val status = when (invoice.status) {
        DrackPayInvoice.Status.PENDING -> if (txId == null) tr("Menunggu pembayaran") else tr("Menunggu verifikasi DrackPay")
        DrackPayInvoice.Status.UNDERPAID -> tr("Pembayaran kurang")
        DrackPayInvoice.Status.CONFIRMING -> tr("Menunggu konfirmasi jaringan")
        DrackPayInvoice.Status.PAID -> tr("Lunas")
    }
    GlassCard(Modifier.fillMaxWidth()) {
        if (invoice.shop.isNotBlank()) KV(tr("Toko"), invoice.shop)
        invoice.orderRef?.let { KV(tr("Nomor pesanan"), it) }
        KV(tr("Nominal tagihan"), formatKas(invoice.units), bold = true)
        KV(tr("Status pembayaran"), status, bold = true)
        if (invoice.received > 0) KV(tr("Diterima"), formatKas(invoice.received))
        if (invoice.status == DrackPayInvoice.Status.CONFIRMING && invoice.confirmations != null) {
            KV(tr("Konfirmasi"), "${invoice.confirmations} / ${invoice.required}")
        }
        txId?.let { Text(tr("ID transaksi") + "\n" + it, color = Dim, fontSize = 12.sp) }
    }
}

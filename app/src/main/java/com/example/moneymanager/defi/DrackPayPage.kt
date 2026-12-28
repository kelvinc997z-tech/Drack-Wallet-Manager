package com.example.moneymanager.defi

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import com.example.moneymanager.Dim
import com.example.moneymanager.GlassCard
import com.example.moneymanager.tr
import java.math.BigInteger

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

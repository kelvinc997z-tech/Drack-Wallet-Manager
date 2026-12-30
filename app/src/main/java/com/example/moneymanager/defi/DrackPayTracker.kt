package com.example.moneymanager.defi

import java.io.IOException

/** Keadaan satu tagihan dilihat dari gateway dan, bila dibayar dari HP ini, dari blockchain. */
internal data class DrackPayProgress(
    val invoice: DrackPayInvoice,
    /** Transaksi yang dikirim dari HP ini; null = belum pernah. */
    val txId: String? = null,
    val confirmations: Int? = null,
    val issue: Issue? = null,
) {
    enum class Issue {
        /** Transaksi gagal di blockchain. USDT tidak berpindah, tagihan boleh dibayar lagi. */
        FAILED,
        /** Node tidak mengenal transaksi ini, mungkin tidak pernah terkirim. */
        NOT_FOUND,
        /** Transaksi berhasil, tetapi DRACK Pay menolaknya untuk tagihan ini. */
        REJECTED,
        /** Tagihan lunas oleh transaksi lain. */
        PAID_BY_OTHER,
    }

    val canPay get() = invoice.canPay && txId == null
}

/** Memeriksa tagihan, dan menyerahkan ID transaksi milik HP ini ke gateway. Tidak pernah mengirim dana. */
internal class DrackPayTracker(
    private val store: DefiStore,
    private val gateway: DrackPayClient = DrackPayClient(),
    private val rpc: EvmRpc = EvmRpc(EvmNetworks.byId("bsc")),
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend fun check(id: String): DrackPayProgress {
        val invoice = gateway.invoice(id)
        val tx = store.drackPayTx(id) ?: return DrackPayProgress(invoice)
        if (recorded(invoice)) return settled(invoice, tx)
        return if (invoice.asset == DrackPayAsset.USDT) usdt(invoice, tx) else DrackPayProgress(submit(invoice, tx) ?: invoice, tx).let {
            if (recorded(it.invoice)) settled(it.invoice, tx) else it
        }
    }

    /** Gateway sudah selesai dengan tagihan ini: lunas, atau tautannya dicabut dan dananya tercatat untuk diputuskan toko. */
    private fun recorded(invoice: DrackPayInvoice) =
        invoice.status == DrackPayInvoice.Status.PAID || (invoice.status == DrackPayInvoice.Status.REVOKED && invoice.tx != null)

    private fun settled(invoice: DrackPayInvoice, tx: String): DrackPayProgress {
        store.finishDrackPay(invoice.id)
        val other = invoice.tx != null && !invoice.tx.equals(tx, true)
        return DrackPayProgress(invoice, tx, issue = if (other) DrackPayProgress.Issue.PAID_BY_OTHER else null)
    }

    /** null = gateway belum bisa mencatat transaksi ini (belum terlihat, atau gangguan sesaat). */
    private suspend fun submit(invoice: DrackPayInvoice, tx: String): DrackPayInvoice? =
        if (!invoice.awaitsTx) null else try { gateway.verify(invoice, tx) } catch (_: IOException) { null }

    /** Node bisa terlambat mengenal transaksi baru, jadi tunggu satu menit sebelum menyebutnya tidak ditemukan. */
    private suspend fun lost(id: String, tx: String) = now() - store.drackPayAt(id) > 60_000 && !rpc.knows(tx)

    private suspend fun usdt(invoice: DrackPayInvoice, tx: String): DrackPayProgress {
        val receipt = try {
            rpc.receipt(tx) ?: return DrackPayProgress(invoice, tx, issue = if (lost(invoice.id, tx)) DrackPayProgress.Issue.NOT_FOUND else null)
        } catch (_: RpcException) {
            // Node tidak menjawab: gateway memakai dua node sendiri, jadi tetap minta diperiksa
            return submit(invoice, tx)?.takeIf(::recorded)?.let { settled(it, tx) } ?: DrackPayProgress(invoice, tx)
        }
        if (receipt.confirmations < invoice.required) return DrackPayProgress(invoice, tx, receipt.confirmations)
        if (!receipt.success) {
            store.releaseFailedDrackPay(invoice.id, tx)
            return DrackPayProgress(invoice, null, issue = DrackPayProgress.Issue.FAILED)
        }
        val waiting = DrackPayProgress(invoice, tx, invoice.required)
        if (!invoice.awaitsTx) return waiting
        return try {
            val current = gateway.verify(invoice, tx)
            if (recorded(current)) settled(current, tx) else waiting.copy(invoice = current)
        } catch (e: DrackPayException) {
            if (e.code == 409) waiting.copy(issue = DrackPayProgress.Issue.REJECTED) else waiting
        } catch (_: IOException) { waiting }
    }
}

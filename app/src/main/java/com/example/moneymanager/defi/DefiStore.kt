package com.example.moneymanager.defi

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger

/** Riwayat kirim & preferensi (hanya data publik, tanpa rahasia). Tidak disinkron ke cloud. */
const val KASPA_ID = "kaspa"
/** Penanda riwayat transaksi Kaspa (bukan chain EVM). */
const val KASPA_CHAIN_ID = -111111L

/** Data publik DeFi Wallet milik satu akun DRACK ([uid]). */
class DefiStore(context: Context, uid: String) {
    private val prefs = ScopedPrefs(context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE), DefiAccounts.prefix(uid))
    companion object {
        const val PREFS = "drack_defi_prefs"
        private val paymentLock = Any()
    }

    var networkId: String
        get() = prefs.getString("network", EvmNetworks.all.first().id) ?: EvmNetworks.all.first().id
        set(v) { prefs.edit().putString("network", v).apply() }

    var showTestnets: Boolean
        get() = prefs.getBoolean("show_testnets", false)
        set(v) { prefs.edit().putBoolean("show_testnets", v).apply() }

    /** Alamat Solana (publik) milik dompet [owner] untuk akun [account]. */
    fun solanaAddress(owner: String?, account: Int): String? =
        if (owner == null) null else prefs.getString("sol_${owner.lowercase()}_$account", null)

    fun saveSolanaAddress(owner: String, account: Int, address: String) {
        prefs.edit().putString("sol_${owner.lowercase()}_$account", address).apply()
    }

    fun xrpAddress(owner: String?, account: Int): String? =
        if (owner == null) null else prefs.getString("xrp_${owner.lowercase()}_$account", null)

    fun saveXrpAddress(owner: String, account: Int, address: String) {
        prefs.edit().putString("xrp_${owner.lowercase()}_$account", address).apply()
    }

    fun btcAddress(owner: String?, account: Int): String? =
        if (owner == null) null else prefs.getString("btc_${owner.lowercase()}_$account", null)

    fun saveBtcAddress(owner: String, account: Int, address: String) {
        prefs.edit().putString("btc_${owner.lowercase()}_$account", address).apply()
    }

    fun trxAddress(owner: String?, account: Int): String? =
        if (owner == null) null else prefs.getString("trx_${owner.lowercase()}_$account", null)

    fun saveTrxAddress(owner: String, account: Int, address: String) {
        prefs.edit().putString("trx_${owner.lowercase()}_$account", address).apply()
    }

    var hideBalance: Boolean
        get() = prefs.getBoolean("hide_balance", false)
        set(v) { prefs.edit().putBoolean("hide_balance", v).apply() }

    /** Alamat Kaspa turunan (penerima & kembalian) milik dompet [owner]. Data publik. */
    data class KaspaAddresses(val receive: List<String>, val change: List<String>) {
        val all get() = receive + change
        val primary get() = receive.first()
        fun pathOf(address: String): Pair<Int, Int>? =
            receive.indexOf(address).takeIf { it >= 0 }?.let { 0 to it } ?: change.indexOf(address).takeIf { it >= 0 }?.let { 1 to it }
    }

    fun kaspaAddresses(owner: String?): KaspaAddresses? {
        if (owner == null || prefs.getString("kaspa_owner", null) != owner) return null
        return try {
            val r = JSONArray(prefs.getString("kaspa_receive", "[]")); val c = JSONArray(prefs.getString("kaspa_change", "[]"))
            KaspaAddresses((0 until r.length()).map { r.getString(it) }, (0 until c.length()).map { c.getString(it) }).takeIf { it.receive.isNotEmpty() }
        } catch (_: Exception) { null }
    }

    fun saveKaspaAddresses(owner: String, a: KaspaAddresses) {
        prefs.edit().putString("kaspa_owner", owner).putString("kaspa_receive", JSONArray(a.receive).toString()).putString("kaspa_change", JSONArray(a.change).toString()).apply()
    }

    /** Seed phrase dompet [owner] sudah dicatat pengguna (dibuat & diverifikasi, diimpor, atau ditandai dari tr("Lihat seed phrase")). */
    fun seedBackedUp(owner: String?): Boolean = owner != null && prefs.getString("seed_backup_owner", null) == owner
    fun setSeedBackedUp(owner: String) { prefs.edit().putString("seed_backup_owner", owner).apply() }

    /** Alamat Kaspa utama sudah diturunkan ulang dari seed phrase lewat SDK resmi dan cocok. */
    fun kaspaVerified(owner: String?, primary: String?): Boolean =
        owner != null && primary != null && prefs.getString("kaspa_verified", null) == "$owner|$primary"
    fun setKaspaVerified(owner: String, primary: String) { prefs.edit().putString("kaspa_verified", "$owner|$primary").apply() }

    data class SentTx(val hash: String, val chainId: Long, val to: String, val valueWei: BigInteger, val time: Long, val status: String, val idrx: Boolean = false) {
        val network get() = EvmNetworks.byChainId(chainId)
        val isKaspa get() = chainId == KASPA_CHAIN_ID
        val chain get() = Chains.byHistoryId(chainId) ?: when (chainId) {
            USDT_TRC20_HISTORY_ID -> Chains.byId(TRX_ID)
            USDT_BEP20_HISTORY_ID -> Chains.byId("bsc")
            else -> null
        }
        val symbolOverride get() = if (idrx) "IDRX" else if (chainId == USDT_TRC20_HISTORY_ID || chainId == USDT_BEP20_HISTORY_ID) "USDT" else null
    }

    fun history(): List<SentTx> = try {
        val arr = JSONArray(prefs.getString("history", "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            SentTx(o.getString("hash"), o.getLong("chainId"), o.getString("to"), BigInteger(o.getString("value")), o.getLong("time"), o.optString("status", "pending"), o.optBoolean("idrx"))
        }
    } catch (_: Exception) { emptyList() }

    private fun write(list: List<SentTx>) {
        val arr = JSONArray()
        list.take(50).forEach {
            arr.put(JSONObject().put("hash", it.hash).put("chainId", it.chainId).put("to", it.to).put("value", it.valueWei.toString()).put("time", it.time).put("status", it.status).put("idrx",it.idrx))
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }

    fun add(tx: SentTx) = write(listOf(tx) + history().filter { it.hash != tx.hash })
    fun setStatus(hash: String, status: String) = write(history().map { if (it.hash == hash) it.copy(status = status) else it })
    internal fun drackPayTx(invoiceId: String): String? = prefs.getString("drackpay_tx_$invoiceId", null)
    internal fun lastDrackPayInvoice(): String? = prefs.getString("drackpay_last_invoice", null)
    // Commit before broadcasting so a restart or an ambiguous node response cannot trigger a second payment.
    // raw is the signed transfer. Sending the same bytes again can never pay twice, because its nonce is spent once.
    internal fun recordDrackPayAttempt(invoiceId: String, txId: String, raw: String? = null): Boolean = synchronized(paymentLock) {
        drackPayTx(invoiceId) == null && prefs.edit()
            .putString("drackpay_tx_$invoiceId", txId)
            .putString("drackpay_raw_$invoiceId", raw)
            .putLong("drackpay_at_$invoiceId", System.currentTimeMillis())
            .putString("drackpay_last_invoice", invoiceId)
            .putString("drackpay_open", JSONArray((listOf(invoiceId) + openDrackPay()).distinct().take(20)).toString())
            .commit()
    }
    internal fun drackPayAt(invoiceId: String): Long = prefs.getLong("drackpay_at_$invoiceId", 0)
    internal fun drackPayRaw(invoiceId: String): String? = prefs.getString("drackpay_raw_$invoiceId", null)

    /** Tagihan yang sudah dibayar dari HP ini tetapi belum lunas menurut DRACK Pay, terbaru lebih dulu. */
    internal fun openDrackPay(): List<String> = try {
        val arr = JSONArray(prefs.getString("drackpay_open", "[]"))
        (0 until arr.length()).map { arr.getString(it) }
    } catch (_: Exception) { emptyList() }

    private fun closeDrackPay(invoiceId: String) = prefs.edit()
        .putString("drackpay_open", JSONArray(openDrackPay() - invoiceId).toString()).putString("drackpay_raw_$invoiceId", null)

    /** Lunas: ID transaksi tetap disimpan agar tagihan yang sama tidak bisa dibayar lagi. */
    internal fun finishDrackPay(invoiceId: String) = synchronized(paymentLock) {
        if (invoiceId in openDrackPay()) closeDrackPay(invoiceId).commit()
    }

    /** Hanya untuk transaksi yang sudah pasti gagal di blockchain (dana tidak berpindah). */
    internal fun releaseFailedDrackPay(invoiceId: String, txId: String): Boolean = synchronized(paymentLock) {
        drackPayTx(invoiceId) == txId && closeDrackPay(invoiceId).putString("drackpay_tx_$invoiceId", null).commit()
    }

    internal fun qrisRequest(address: String, amount: Long, rate: Long): String = synchronized(paymentLock) {
        val key = "kas_qris_$address"
        val prefix = "$amount/$rate/"
        val previous = prefs.getString(key, null)
        if (previous != null && previous.startsWith(prefix)) return@synchronized previous.removePrefix(prefix)
        val id = java.util.UUID.randomUUID().toString()
        check(prefs.edit().putString(key,prefix+id).commit())
        id
    }

    internal fun resetQrisRequest(address: String) = prefs.edit().remove("kas_qris_$address").apply()
    internal fun lastQrisOrder(address: String) = prefs.getString("kas_qris_order_$address", null)
    internal fun rememberQrisOrder(address: String, id: String) = prefs.edit().putString("kas_qris_order_$address", id).apply()

    fun clear() = prefs.edit().clear().apply()
}

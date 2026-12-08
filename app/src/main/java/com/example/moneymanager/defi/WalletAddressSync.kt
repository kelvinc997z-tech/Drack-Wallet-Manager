package com.example.moneymanager.defi


import com.example.moneymanager.tr
import android.content.Context
import android.util.Log
import com.example.R
import com.example.moneymanager.Supa
import com.example.moneymanager.toJsonObject
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/**
 * Menyalin alamat PUBLIK DeFi Wallet (EVM, Solana, Kaspa) ke users/{uid}/wallet/public agar
 * dasbor web bisa menampilkan saldo dalam mode pantau (watch-only).
 *
 * Seed phrase dan kunci privat TIDAK PERNAH ikut: hanya alamat yang memang dibagikan saat menerima kripto.
 * Bila dompet dihapus dari HP, dokumennya ikut dihapus.
 */
object WalletAddressSync {
    private const val TAG = "WalletAddressSync"
    private const val PREFS = "drack_wallet_sync"
    private val EVM = Regex("0x[0-9a-fA-F]{40}")
    private val SOL = Regex("[1-9A-HJ-NP-Za-km-z]{32,44}")
    private val KAS = Regex("kaspa:[a-z0-9]{61,63}")
    private val XRP = Regex("r[1-9A-HJ-NP-Za-km-z]{24,34}")
    private val BTC = Regex("bc1q[02-9ac-hj-np-z]{38}")
    private val TRX = Regex("T[1-9A-HJ-NP-Za-km-z]{33}")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Menyimpan alamat publik (tanpa kunci) ke user_docs (coll "wallet", doc "public") untuk dasbor web. */
    fun push(context: Context) {
        val app = context.applicationContext
        val uid = Supa.currentUser()?.uid ?: return
        scope.launch {
            try {
                DefiAccounts.claimLegacy(app, uid)
                val vault = SecureVault(app, uid)
                val store = DefiStore(app, uid)
                val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val table = Supa.client.from("user_docs")

                val owner = vault.address
                if (!vault.hasWallet || owner == null) {
                    if (prefs.getString("sig_$uid", null) != "none") {
                        table.delete { filter { eq("user_id", uid); eq("coll", "wallet"); eq("doc_id", "public") } }
                        prefs.edit().putString("sig_$uid", "none").apply()
                    }
                    return@launch
                }
                val data = HashMap<String, Any?>()
                owner.takeIf { EVM.matches(it) }?.let { data["evm"] = it }
                store.solanaAddress(owner, vault.accountIndex)?.takeIf { SOL.matches(it) }?.let { data["sol"] = it }
                store.kaspaAddresses(owner)?.all?.filter { KAS.matches(it) }?.distinct()?.take(100)
                    ?.takeIf { it.isNotEmpty() }?.let { data["kaspa"] = it.joinToString(",") }
                store.xrpAddress(owner, vault.accountIndex)?.takeIf { XRP.matches(it) }?.let { data["xrp"] = it }
                store.btcAddress(owner, vault.accountIndex)?.takeIf { BTC.matches(it) }?.let { data["btc"] = it }
                store.trxAddress(owner, vault.accountIndex)?.takeIf { TRX.matches(it) }?.let { data["trx"] = it }

                val sig = data.toSortedMap().toString()
                if (prefs.getString("sig_$uid", null) == sig) return@launch
                data["updatedAt"] = System.currentTimeMillis()
                table.upsert(buildJsonObject {
                    put("user_id", JsonPrimitive(uid)); put("coll", JsonPrimitive("wallet")); put("doc_id", JsonPrimitive("public"))
                    put("data", data.toJsonObject())
                }) { onConflict = "user_id,coll,doc_id" }
                prefs.edit().putString("sig_$uid", sig).apply()
            } catch (e: Exception) {
                // Offline / belum siap: abaikan, dicoba lagi saat berikutnya
                Log.w(TAG, tr("Sinkron alamat publik dilewati"), e)
            }
        }
    }
}

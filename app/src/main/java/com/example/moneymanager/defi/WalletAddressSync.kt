package com.example.moneymanager.defi


import com.example.moneymanager.tr
import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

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

    fun push(context: Context) {
        try {
            val app = context.applicationContext
            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
            DefiAccounts.claimLegacy(app, uid)
            val vault = SecureVault(app, uid)
            val store = DefiStore(app, uid)
            val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val ref = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                .collection("users").document(uid).collection("wallet").document("public")

            val owner = vault.address
            if (!vault.hasWallet || owner == null) {
                if (prefs.getString("sig_$uid", null) != "none") {
                    ref.delete().addOnSuccessListener { prefs.edit().putString("sig_$uid", "none").apply() }
                }
                return
            }
            val data = HashMap<String, Any>()
            owner.takeIf { EVM.matches(it) }?.let { data["evm"] = it }
            store.solanaAddress(owner, vault.accountIndex)?.takeIf { SOL.matches(it) }?.let { data["sol"] = it }
            store.kaspaAddresses(owner)?.all?.filter { KAS.matches(it) }?.distinct()?.take(100)
                ?.takeIf { it.isNotEmpty() }?.let { data["kaspa"] = it.joinToString(",") }

            val sig = data.toSortedMap().toString()
            if (prefs.getString("sig_$uid", null) == sig) return
            data["updatedAt"] = FieldValue.serverTimestamp()
            ref.set(data)
                .addOnSuccessListener { prefs.edit().putString("sig_$uid", sig).apply() }
                .addOnFailureListener { Log.w(TAG, tr("Gagal menyimpan alamat publik"), it) }
        } catch (e: Exception) {
            // Firebase belum siap / tidak tersedia: abaikan, dicoba lagi saat berikutnya
            Log.w(TAG, tr("Sinkron alamat publik dilewati"), e)
        }
    }
}

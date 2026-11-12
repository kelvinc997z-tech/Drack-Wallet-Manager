package com.example.moneymanager.defi


import com.example.moneymanager.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class XrplException(message: String) : Exception(message)

/**
 * Klien JSON-RPC XRP Ledger (server publik). Hanya data publik dan transaksi yang SUDAH ditandatangani
 * di HP yang dikirim; kunci privat tidak pernah keluar dari perangkat.
 */
object XrplApi {
    private val SERVERS = listOf("https://xrplcluster.com/", "https://s1.ripple.com:51234/", "https://s2.ripple.com:51234/")
    private val JSON = "application/json; charset=utf-8".toMediaType()

    fun txUrl(hash: String) = "https://livenet.xrpl.org/transactions/$hash"
    fun addressUrl(address: String) = "https://livenet.xrpl.org/accounts/$address"

    /** Memanggil satu metode; pindah ke server cadangan bila server utama gagal. */
    private suspend fun call(method: String, params: JSONObject = JSONObject()): JSONObject = withContext(Dispatchers.IO) {
        val body = JSONObject().put("method", method).put("params", JSONArray().put(params)).toString()
        var last: Exception? = null
        for (url in SERVERS) {
            try {
                val text = EvmRpc.sharedClient.newCall(Request.Builder().url(url).post(body.toRequestBody(JSON)).build()).execute().use { res ->
                    if (!res.isSuccessful) throw XrplException(tr("Server XRP Ledger merespons HTTP {0}", res.code))
                    res.body?.string() ?: throw XrplException(tr("Respons kosong dari server XRP Ledger"))
                }
                val result = JSONObject(text).optJSONObject("result") ?: throw XrplException(tr("Respons server XRP Ledger tidak valid"))
                return@withContext result
            } catch (e: Exception) { last = e }
        }
        throw if (last is XrplException) last else XrplException(tr("Tidak bisa terhubung ke XRP Ledger. Periksa internet Anda."))
    }

    class AccountState(val drops: Long, val sequence: Long, val activated: Boolean, val requireDestTag: Boolean = false)

    /** Saldo & nomor urut akun di ledger tervalidasi. Akun yang belum pernah menerima XRP dianggap 0 (belum aktif). */
    suspend fun account(address: String): AccountState {
        val r = call("account_info", JSONObject().put("account", address).put("ledger_index", "validated"))
        if (r.optString("error") == "actNotFound") return AccountState(0, 0, false)
        if (r.optString("status") != "success") throw XrplException(r.optString("error_message").ifBlank { tr("Saldo XRP tidak terbaca") })
        val data = r.getJSONObject("account_data")
        val flags = data.optLong("Flags")
        return AccountState(data.getString("Balance").toLong(), data.getLong("Sequence"), true, requireDestTag = flags and 0x00020000L != 0L)
    }

    class Reserve(val baseDrops: Long, val ownerDrops: Long)

    /** Cadangan minimum akun (saat ini 1 XRP untuk akun + 0,2 XRP per objek). Dibaca dari server, bukan ditulis mati. */
    suspend fun reserve(): Reserve {
        val r = call("server_info")
        val v = r.optJSONObject("info")?.optJSONObject("validated_ledger") ?: throw XrplException(tr("Info cadangan XRP tidak tersedia"))
        fun drops(key: String) = Math.round(v.getDouble(key) * 1_000_000)
        return Reserve(drops("reserve_base_xrp"), drops("reserve_inc_xrp"))
    }

    /** Biaya transaksi yang disarankan (drop), dibatasi agar tidak pernah lebih dari 0,01 XRP. */
    suspend fun fee(): Long {
        val r = call("fee")
        val d = r.optJSONObject("drops") ?: return 12
        val open = d.optString("open_ledger_fee").toLongOrNull() ?: 12
        val base = d.optString("base_fee").toLongOrNull() ?: 10
        return maxOf(open, base, 12).coerceAtMost(10_000)
    }

    suspend fun currentLedger(): Long = call("ledger_current").optLong("ledger_current_index").takeIf { it > 0 }
        ?: throw XrplException(tr("Indeks ledger tidak tersedia"))

    /** Mengirim transaksi bertanda tangan. Mengembalikan hasil awal mesin (mis. tesSUCCESS, terQUEUED). */
    suspend fun submit(blobHex: String): String {
        val r = call("submit", JSONObject().put("tx_blob", blobHex))
        if (r.optString("status") != "success") throw XrplException(r.optString("error_message").ifBlank { tr("Transaksi ditolak server") })
        val engine = r.optString("engine_result")
        val ok = engine == "tesSUCCESS" || engine.startsWith("ter") || engine == "tefPAST_SEQ"
        if (!ok) throw XrplException(friendly(engine, r.optString("engine_result_message")))
        return engine
    }

    /** true = berhasil & tervalidasi, false = gagal, null = belum final. */
    suspend fun status(hash: String): Boolean? {
        val r = call("tx", JSONObject().put("transaction", hash))
        if (r.optString("error") == "txnNotFound") return null
        if (!r.optBoolean("validated")) return null
        val res = r.optJSONObject("meta")?.optString("TransactionResult") ?: return null
        return res == "tesSUCCESS"
    }

    private fun friendly(code: String, message: String): String = when (code) {
        "tecUNFUNDED_PAYMENT", "terINSUF_FEE_B" -> tr("Saldo XRP tidak cukup (ingat cadangan minimum akun).")
        "tecNO_DST_INSUF_XRP" -> tr("Alamat tujuan belum aktif: kirim minimal sebesar cadangan akun agar alamat itu aktif.")
        "tecDST_TAG_NEEDED" -> tr("Alamat tujuan mewajibkan Destination Tag (biasanya alamat bursa). Isi tag-nya lalu coba lagi.")
        "tefMAX_LEDGER" -> tr("Transaksi kedaluwarsa sebelum masuk ledger. Coba kirim lagi.")
        "tecNO_PERMISSION", "tecNO_DST" -> tr("Alamat tujuan tidak menerima pembayaran ini.")
        else -> (if (code.startsWith("tec")) tr("Transaksi XRP gagal ({0}); biaya jaringan kecil mungkin tetap terpotong. ", code) else tr("Transaksi XRP ditolak ({0}). ", code)) + message.take(120)
    }
}

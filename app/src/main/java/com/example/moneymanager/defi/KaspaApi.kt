package com.example.moneymanager.defi


import com.example.moneymanager.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * Klien REST resmi Kaspa (kaspa-ng/kaspa-rest-server, https://api.kaspa.org).
 * Hanya data publik: alamat, UTXO, dan transaksi yang SUDAH ditandatangani.
 */
object KaspaApi {
    const val BASE = "https://api.kaspa.org"
    const val EXPLORER = "https://explorer.kaspa.org"
    const val DECIMALS = 8 // 1 KAS = 100.000.000 sompi
    private val JSON = "application/json; charset=utf-8".toMediaType()

    fun txUrl(id: String) = "$EXPLORER/txs/$id"
    fun addressUrl(address: String) = "$EXPLORER/addresses/$address"

    private suspend fun request(path: String, body: String? = null): String = withContext(Dispatchers.IO) {
        val b = Request.Builder().url(BASE + path).header("Accept", "application/json")
        if (body != null) b.post(body.toRequestBody(JSON))
        try {
            EvmRpc.sharedClient.newCall(b.build()).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    val msg = runCatching { JSONObject(text).let { it.optString("error").ifBlank { it.optString("detail") } } }.getOrNull()
                    throw KaspaException(KaspaEngine.friendly(msg?.takeIf { it.isNotBlank() } ?: tr("Server Kaspa merespons HTTP {0}", res.code)))
                }
                text
            }
        } catch (e: KaspaException) {
            throw e
        } catch (e: java.io.IOException) {
            throw KaspaException(tr("Tidak bisa terhubung ke jaringan Kaspa. Periksa internet Anda."))
        }
    }

    /** Respons yang tidak sesuai format tidak boleh membuat aplikasi tertutup paksa. */
    private inline fun <T> parse(block: () -> T): T = try { block() } catch (e: KaspaException) { throw e } catch (e: Exception) {
        throw KaspaException(tr("Respons server Kaspa tidak valid. Coba lagi nanti."))
    }

    private fun addressesBody(addresses: List<String>) = JSONObject().put("addresses", JSONArray(addresses)).toString()

    /** Saldo (sompi) per alamat. */
    suspend fun balances(addresses: List<String>): Map<String, Long> {
        if (addresses.isEmpty()) return emptyMap()
        val text = request("/addresses/balances", addressesBody(addresses))
        return parse {
            val arr = JSONArray(text)
            (0 until arr.length()).associate { i -> arr.getJSONObject(i).let { it.getString("address") to it.optLong("balance", 0) } }
        }
    }

    /** UTXO dalam format respons REST (diteruskan apa adanya ke SDK). */
    suspend fun utxos(addresses: List<String>): JSONArray =
        if (addresses.isEmpty()) JSONArray() else request("/addresses/utxos", addressesBody(addresses)).let { parse { JSONArray(it) } }

    /** Fee rate (sompi/gram) bucket normal dari node; minimal 1. */
    suspend fun feeRate(): Double = try {
        val o = JSONObject(request("/info/fee-estimate"))
        val normal = o.optJSONArray("normalBuckets")?.optJSONObject(0)?.optDouble("feerate")
        (normal?.takeIf { !it.isNaN() } ?: o.optJSONObject("priorityBucket")?.optDouble("feerate") ?: 1.0).let { if (it.isNaN()) 1.0 else it }.coerceIn(1.0, 1_000.0)
    } catch (_: KaspaException) { 1.0 }

    /** true = diterima jaringan, null = belum terlihat di indexer. */
    suspend fun accepted(id: String): Boolean? = try {
        val o = JSONObject(request("/transactions/$id?inputs=false&outputs=false"))
        if (o.optBoolean("is_accepted", false)) true else null
    } catch (_: KaspaException) { null }

    /** Mengirim transaksi bertanda tangan; mengembalikan ID transaksi dari node. */
    suspend fun submit(restJson: String): String {
        val o = request("/transactions", restJson).let { parse { JSONObject(it) } }
        o.optString("error").takeIf { it.isNotBlank() && it != "null" }?.let { throw KaspaException(KaspaEngine.friendly(it)) }
        return o.optString("transactionId").takeIf { it.length == 64 } ?: throw KaspaException(tr("Server tidak mengembalikan ID transaksi"))
    }
}

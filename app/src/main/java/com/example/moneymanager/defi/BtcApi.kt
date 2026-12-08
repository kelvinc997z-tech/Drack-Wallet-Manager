package com.example.moneymanager.defi

import com.example.moneymanager.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Request
import org.json.JSONObject

class BtcException(message: String) : Exception(message)

/** Klien Esplora (mempool.space): hanya data publik; tidak ada kunci yang dikirim. */
object BtcApi {
    private const val BASE = "https://mempool.space/api"

    fun txUrl(hash: String) = "https://mempool.space/tx/$hash"
    fun addressUrl(address: String) = "https://mempool.space/address/$address"

    /** Saldo terkonfirmasi + belum terkonfirmasi (satoshi). */
    suspend fun balance(address: String): Long = withContext(Dispatchers.IO) {
        try {
            val text = EvmRpc.sharedClient.newCall(Request.Builder().url("$BASE/address/$address").build()).execute().use { res ->
                if (!res.isSuccessful) throw BtcException(tr("Server Bitcoin merespons HTTP {0}", res.code))
                res.body?.string() ?: throw BtcException(tr("Respons kosong dari server Bitcoin"))
            }
            val j = JSONObject(text)
            fun net(k: String) = j.getJSONObject(k).let { it.getLong("funded_txo_sum") - it.getLong("spent_txo_sum") }
            net("chain_stats") + net("mempool_stats")
        } catch (e: BtcException) { throw e }
        catch (_: Exception) { throw BtcException(tr("Tidak bisa terhubung ke jaringan Bitcoin. Periksa internet Anda.")) }
    }

    /** Status transaksi: true = terkonfirmasi, null = belum. */
    suspend fun confirmed(hash: String): Boolean? = withContext(Dispatchers.IO) {
        runCatching {
            val text = EvmRpc.sharedClient.newCall(Request.Builder().url("$BASE/tx/$hash/status").build()).execute().use { it.body?.string() }
            if (JSONObject(text ?: return@runCatching null).optBoolean("confirmed")) true else null
        }.getOrNull()
    }

    private suspend fun get(path: String): String = withContext(Dispatchers.IO) {
        try {
            EvmRpc.sharedClient.newCall(Request.Builder().url("$BASE$path").build()).execute().use { res ->
                if (!res.isSuccessful) throw BtcException(tr("Server Bitcoin merespons HTTP {0}", res.code))
                res.body?.string() ?: throw BtcException(tr("Respons kosong dari server Bitcoin"))
            }
        } catch (e: BtcException) { throw e }
        catch (_: Exception) { throw BtcException(tr("Tidak bisa terhubung ke jaringan Bitcoin. Periksa internet Anda.")) }
    }

    /** UTXO yang sudah terkonfirmasi. */
    suspend fun utxos(address: String): List<BtcWallet.Utxo> {
        val arr = org.json.JSONArray(get("/address/$address/utxo"))
        return (0 until arr.length()).map { arr.getJSONObject(it) }
            .filter { it.optJSONObject("status")?.optBoolean("confirmed") == true }
            .map { BtcWallet.Utxo(it.getString("txid"), it.getInt("vout"), it.getLong("value")) }
    }

    /** Tarif biaya (sat/vB) untuk konfirmasi ±30 menit, dibatasi wajar. */
    suspend fun feeRate(): Double =
        JSONObject(get("/v1/fees/recommended")).optDouble("halfHourFee", 10.0).coerceIn(1.0, 500.0)

    /** Menyiarkan transaksi mentah (hex); mengembalikan txid dari server. */
    suspend fun broadcast(rawHex: String): String = withContext(Dispatchers.IO) {
        try {
            val body = okhttp3.RequestBody.create("text/plain".toMediaTypeOrNull(), rawHex)
            EvmRpc.sharedClient.newCall(Request.Builder().url("$BASE/tx").post(body).build()).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) throw BtcException(tr("Ditolak jaringan Bitcoin: {0}", text.take(160)))
                text.trim()
            }
        } catch (e: BtcException) { throw e }
        catch (_: Exception) { throw BtcException(tr("Tidak bisa terhubung ke jaringan Bitcoin. Periksa internet Anda.")) }
    }
}

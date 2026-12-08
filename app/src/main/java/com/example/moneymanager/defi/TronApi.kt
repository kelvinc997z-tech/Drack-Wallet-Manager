package com.example.moneymanager.defi

import com.example.moneymanager.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Request
import org.json.JSONObject

class TronException(message: String) : Exception(message)

/** Klien TronGrid: hanya data publik. */
object TronApi {
    private const val BASE = "https://api.trongrid.io"

    fun txUrl(hash: String) = "https://tronscan.org/#/transaction/$hash"
    fun addressUrl(address: String) = "https://tronscan.org/#/address/$address"

    /** Saldo TRX (sun). Akun yang belum pernah menerima dana dianggap 0. */
    suspend fun balance(address: String): Long = withContext(Dispatchers.IO) {
        try {
            val text = EvmRpc.sharedClient.newCall(Request.Builder().url("$BASE/v1/accounts/$address").build()).execute().use { res ->
                if (!res.isSuccessful) throw TronException(tr("Server TRON merespons HTTP {0}", res.code))
                res.body?.string() ?: throw TronException(tr("Respons kosong dari server TRON"))
            }
            JSONObject(text).optJSONArray("data")?.optJSONObject(0)?.optLong("balance", 0L) ?: 0L
        } catch (e: TronException) { throw e }
        catch (_: Exception) { throw TronException(tr("Tidak bisa terhubung ke jaringan TRON. Periksa internet Anda.")) }
    }

    suspend fun confirmed(hash: String): Boolean? = withContext(Dispatchers.IO) {
        runCatching {
            val body = okhttp3.RequestBody.create("application/json".toMediaTypeOrNull(), JSONObject().put("value", hash).toString())
            val text = EvmRpc.sharedClient.newCall(Request.Builder().url("$BASE/walletsolidity/gettransactionbyid").post(body).build()).execute().use { it.body?.string() }
            if (JSONObject(text ?: return@runCatching null).has("txID")) true else null
        }.getOrNull()
    }
}

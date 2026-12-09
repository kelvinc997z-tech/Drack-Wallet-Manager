package com.example.moneymanager.defi

import com.example.moneymanager.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Request
import org.json.JSONObject
import java.math.BigInteger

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

    private suspend fun post(path: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        try {
            val rb = okhttp3.RequestBody.create("application/json".toMediaTypeOrNull(), body.toString())
            EvmRpc.sharedClient.newCall(Request.Builder().url("$BASE$path").post(rb).build()).execute().use { res ->
                if (!res.isSuccessful) throw TronException(tr("Server TRON merespons HTTP {0}", res.code))
                JSONObject(res.body?.string() ?: throw TronException(tr("Respons kosong dari server TRON")))
            }
        } catch (e: TronException) { throw e }
        catch (_: Exception) { throw TronException(tr("Tidak bisa terhubung ke jaringan TRON. Periksa internet Anda.")) }
    }

    /** Transaksi TRX belum ditandatangani dari server; isinya DIVERIFIKASI lokal sebelum ditandatangani. */
    suspend fun createTransfer(from: String, to: String, sun: Long): JSONObject {
        val r = post("/wallet/createtransaction", JSONObject().put("owner_address", from).put("to_address", to).put("amount", sun).put("visible", true))
        if (r.optString("Error").isNotBlank() || !r.has("txID")) throw TronException(tr("Server TRON menolak: {0}", r.optString("Error").ifBlank { "?" }))
        val reason = TronWallet.verifyTransfer(r.optString("raw_data_hex"), r.optString("txID"), from, to, sun)
        if (reason != null) throw TronException(tr("Transaksi dari server tidak sesuai permintaan ({0}). Dibatalkan demi keamanan.", reason))
        return r
    }

    /** Menyiarkan transaksi bertanda tangan; mengembalikan txID. */
    suspend fun broadcast(tx: JSONObject, signatureHex: String): String {
        val body = JSONObject(tx.toString()).put("signature", org.json.JSONArray().put(signatureHex))
        val r = post("/wallet/broadcasttransaction", body)
        if (!r.optBoolean("result")) throw TronException(tr("Ditolak jaringan TRON: {0}", r.optString("message").ifBlank { r.optString("code") }))
        return tx.getString("txID")
    }

    private fun padAddr(address: String): String =
        TronWallet.decode(address)?.let { a -> (ByteArray(12) + a).joinToString("") { "%02x".format(it) } } ?: throw TronException(tr("Alamat TRON tidak valid."))

    /** Saldo token TRC-20 (satuan terkecil) lewat balanceOf; akun tanpa token = 0. */
    suspend fun trc20Balance(owner: String, contract: String = TronWallet.USDT_CONTRACT): BigInteger {
        val r = post("/wallet/triggerconstantcontract", JSONObject().put("owner_address", owner).put("contract_address", contract)
            .put("function_selector", "balanceOf(address)").put("parameter", padAddr(owner)).put("visible", true))
        val hex = r.optJSONArray("constant_result")?.optString(0).orEmpty()
        return if (hex.isBlank()) BigInteger.ZERO else BigInteger(hex, 16)
    }

    /** Perkiraan biaya transfer TRC-20 (sun, dibakar dari TRX bila tak ada energi) dan fee_limit yang dipakai (perkiraan x1,3, maks 150 TRX). */
    class Trc20Quote(val energy: Long, val estimateSun: Long, val feeLimitSun: Long)

    suspend fun trc20Quote(from: String, to: String, amount: BigInteger, contract: String = TronWallet.USDT_CONTRACT): Trc20Quote {
        val param = TronWallet.trc20Param(to, amount) ?: throw TronException(tr("Alamat atau nominal tidak valid."))
        val r = post("/wallet/triggerconstantcontract", JSONObject().put("owner_address", from).put("contract_address", contract)
            .put("function_selector", "transfer(address,uint256)").put("parameter", param).put("visible", true))
        if (!r.optJSONObject("result")?.optBoolean("result", false).let { it == true })
            throw TronException(tr("Simulasi transfer gagal. Periksa saldo USDT dan alamat tujuan."))
        val energy = r.optLong("energy_used", 0L)
        if (energy <= 0) throw TronException(tr("Gagal memperkirakan energi transfer."))
        val price = runCatching {
            val p = post("/wallet/getchainparameters", JSONObject())
            val arr = p.optJSONArray("chainParameter")
            var v = 420L
            for (i in 0 until (arr?.length() ?: 0)) { val o = arr!!.getJSONObject(i); if (o.optString("key") == "getEnergyFee") v = o.optLong("value", 420L) }
            v
        }.getOrDefault(420L).coerceIn(100L, 2_000L)
        val est = energy * price
        val limit = (est * 13 / 10).coerceAtLeast(2_000_000L).coerceAtMost(MAX_FEE_LIMIT)
        return Trc20Quote(energy, est, limit)
    }

    const val MAX_FEE_LIMIT = 150_000_000L

    /** Transaksi TRC-20 belum ditandatangani; DIVERIFIKASI lokal (kontrak, penerima, nominal, fee_limit) sebelum ditandatangani. */
    suspend fun createTrc20Transfer(from: String, to: String, amount: BigInteger, feeLimit: Long, contract: String = TronWallet.USDT_CONTRACT): JSONObject {
        val param = TronWallet.trc20Param(to, amount) ?: throw TronException(tr("Alamat atau nominal tidak valid."))
        val r = post("/wallet/triggersmartcontract", JSONObject().put("owner_address", from).put("contract_address", contract)
            .put("function_selector", "transfer(address,uint256)").put("parameter", param).put("fee_limit", feeLimit).put("call_value", 0).put("visible", true))
        val tx = r.optJSONObject("transaction")
        if (tx == null || !tx.has("txID")) throw TronException(tr("Server TRON menolak: {0}", r.optJSONObject("result")?.optString("message").orEmpty().ifBlank { "?" }))
        val reason = TronWallet.verifyTrc20Transfer(tx.optString("raw_data_hex"), tx.optString("txID"), from, contract, to, amount, feeLimit)
        if (reason != null) throw TronException(tr("Transaksi dari server tidak sesuai permintaan ({0}). Dibatalkan demi keamanan.", reason))
        return tx
    }

    /** Menyiarkan lewat broadcasthex: yang dikirim persis raw_data terverifikasi + tanda tangan. Mengembalikan txID. */
    suspend fun broadcastSigned(tx: JSONObject, signatureHex: String): String {
        val r = post("/wallet/broadcasthex", JSONObject().put("transaction", TronWallet.signedTxHex(tx.getString("raw_data_hex"), signatureHex)))
        if (!r.optBoolean("result")) throw TronException(tr("Ditolak jaringan TRON: {0}", r.optString("message").ifBlank { r.optString("code") }))
        return r.optString("txid").ifBlank { tx.getString("txID") }
    }
}

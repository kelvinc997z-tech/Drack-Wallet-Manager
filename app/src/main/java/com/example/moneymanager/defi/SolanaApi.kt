package com.example.moneymanager.defi


import com.example.moneymanager.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong

class SolanaException(message: String) : Exception(message)

enum class SolanaCluster(val id: String, val title: String, val rpcUrl: String, val explorerSuffix: String, val isTestnet: Boolean) {
    MAINNET("sol", "Solana", "https://api.mainnet-beta.solana.com", "", false),
    DEVNET("sol-dev", "Solana Devnet", "https://api.devnet.solana.com", "?cluster=devnet", true);

    fun txUrl(sig: String) = "https://explorer.solana.com/tx/$sig$explorerSuffix"
    fun addressUrl(a: String) = "https://explorer.solana.com/address/$a$explorerSuffix"
}

/** Token SPL yang dimiliki (hanya tampilan). */
data class SplToken(val mint: String, val symbol: String, val amount: String, val decimals: Int)

/** Klien JSON-RPC Solana resmi. Hanya data publik & transaksi yang SUDAH ditandatangani yang dikirim. */
class SolanaApi(val cluster: SolanaCluster) {

    private suspend fun call(method: String, params: JSONArray = JSONArray()): Any? = withContext(Dispatchers.IO) {
        val body = JSONObject().put("jsonrpc", "2.0").put("id", ids.incrementAndGet()).put("method", method).put("params", params)
            .toString().toRequestBody(JSON)
        val text = try {
            EvmRpc.sharedClient.newCall(Request.Builder().url(cluster.rpcUrl).post(body).build()).execute().use { res ->
                if (res.code == 429) throw SolanaException(tr("Server Solana sedang sibuk. Coba lagi sebentar."))
                if (!res.isSuccessful) throw SolanaException(tr("Server Solana merespons HTTP {0}", res.code))
                res.body?.string() ?: throw SolanaException(tr("Respons kosong dari server Solana"))
            }
        } catch (e: SolanaException) { throw e } catch (e: java.io.IOException) {
            throw SolanaException(tr("Tidak bisa terhubung ke jaringan Solana. Periksa internet Anda."))
        }
        val json = try { JSONObject(text) } catch (_: Exception) { throw SolanaException(tr("Respons server Solana tidak valid")) }
        json.optJSONObject("error")?.let { throw SolanaException(friendly(it.optString("message"))) }
        if (json.isNull("result")) null else json.get("result")
    }

    private fun value(r: Any?): Any? = (r as? JSONObject)?.let { if (it.isNull("value")) null else it.get("value") }
    private fun cfg() = JSONObject().put("commitment", "confirmed")

    suspend fun balance(address: String): Long =
        (value(call("getBalance", JSONArray().put(address).put(cfg()))) as? Number)?.toLong() ?: throw SolanaException(tr("Saldo tidak terbaca"))

    suspend fun latestBlockhash(): String =
        (value(call("getLatestBlockhash", JSONArray().put(cfg()))) as? JSONObject)?.optString("blockhash")?.takeIf { it.isNotBlank() }
            ?: throw SolanaException(tr("Blockhash tidak tersedia"))

    /** Biaya untuk pesan ini (lamport); null bila blockhash sudah kedaluwarsa. */
    suspend fun feeForMessage(messageBase64: String): Long? =
        (value(call("getFeeForMessage", JSONArray().put(messageBase64).put(cfg()))) as? Number)?.toLong()

    suspend fun minRentExempt(): Long = (call("getMinimumBalanceForRentExemption", JSONArray().put(0)) as? Number)?.toLong() ?: 890_880L

    suspend fun send(rawBase64: String): String =
        call("sendTransaction", JSONArray().put(rawBase64).put(JSONObject().put("encoding", "base64").put("preflightCommitment", "confirmed"))) as? String
            ?: throw SolanaException(tr("Server tidak mengembalikan signature"))

    /** true = berhasil (confirmed/finalized), false = gagal, null = belum terlihat. */
    suspend fun status(signature: String): Boolean? {
        val arr = value(call("getSignatureStatuses", JSONArray().put(JSONArray().put(signature)).put(JSONObject().put("searchTransactionHistory", true)))) as? JSONArray
        val st = arr?.optJSONObject(0) ?: return null
        if (!st.isNull("err")) return false
        return if (st.optString("confirmationStatus") in setOf("confirmed", "finalized")) true else null
    }

    suspend fun tokens(owner: String): List<SplToken> {
        val out = ArrayList<SplToken>()
        for (program in TOKEN_PROGRAMS) {
            val r = try {
                value(call("getTokenAccountsByOwner", JSONArray().put(owner).put(JSONObject().put("programId", program)).put(JSONObject().put("encoding", "jsonParsed").put("commitment", "confirmed")))) as? JSONArray
            } catch (_: SolanaException) { null } ?: continue
            for (i in 0 until r.length()) {
                val info = r.optJSONObject(i)?.optJSONObject("account")?.optJSONObject("data")?.optJSONObject("parsed")?.optJSONObject("info") ?: continue
                val amt = info.optJSONObject("tokenAmount") ?: continue
                val ui = amt.optString("uiAmountString", "0")
                if (ui == "0" || ui.isBlank()) continue
                val mint = info.optString("mint")
                out += SplToken(mint, KNOWN_MINTS[mint] ?: (mint.take(4) + "…"), ui, amt.optInt("decimals"))
            }
        }
        return out
    }

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()
        private val ids = AtomicLong(1)
        private val TOKEN_PROGRAMS = listOf("TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA", "TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb")
        val KNOWN_MINTS = mapOf(
            "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v" to "USDC",
            "Es9vMFrzaCERmJfrF4H2FYD4KCoNkY11McCe8BenwNYB" to "USDT",
            "4zMMC9srt5Ri5X14GAgXhaHii3GnPAEERYPJgZJDncDU" to tr("USDC (Devnet)"),
        )

        fun friendly(msg: String): String {
            val m = msg.lowercase()
            return when {
                "insufficient funds for rent" in m -> tr("Saldo tersisa di bawah batas sewa (rent) Solana. Kirim semua (Maks) atau sisakan minimal 0,00089 SOL.")
                "insufficient" in m || "0x1" in m -> tr("Saldo SOL tidak cukup untuk nominal + biaya jaringan.")
                "blockhash not found" in m -> tr("Transaksi kedaluwarsa. Coba lagi.")
                "already been processed" in m -> tr("Transaksi ini sudah diproses.")
                else -> tr("Server Solana menolak: {0}", msg)
            }
        }
    }
}

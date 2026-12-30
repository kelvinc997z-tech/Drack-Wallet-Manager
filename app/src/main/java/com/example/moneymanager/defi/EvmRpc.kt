package com.example.moneymanager.defi


import com.example.moneymanager.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

class RpcException(message: String) : Exception(message)

/**
 * Klien JSON-RPC minimal untuk satu jaringan. Hanya data publik yang dikirim
 * (alamat & transaksi yang SUDAH ditandatangani) — kunci privat tidak pernah meninggalkan perangkat.
 */
class EvmRpc(val network: EvmNetwork, private val client: OkHttpClient = sharedClient) {

    private suspend fun call(method: String, params: JSONArray = JSONArray()): Any? = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", ids.incrementAndGet())
            .put("method", method)
            .put("params", params)
            .toString()
            .toRequestBody(JSON)
        val req = Request.Builder().url(network.rpcUrl).post(body).header("Accept", "application/json").build()
        val text = try {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) throw RpcException(tr("Node {0} merespons HTTP {1}", network.name, res.code))
                res.body?.string() ?: throw RpcException(tr("Respons kosong dari node"))
            }
        } catch (e: RpcException) {
            throw e
        } catch (e: java.io.IOException) {
            throw RpcException(tr("Tidak bisa terhubung ke jaringan {0}. Periksa internet Anda.", network.name))
        }
        val json = try { JSONObject(text) } catch (_: Exception) { throw RpcException(tr("Respons node tidak valid")) }
        json.optJSONObject("error")?.let { throw RpcException(friendlyError(it.optString("message", tr("Kesalahan node")))) }
        if (!json.has("result")) throw RpcException(tr("Respons node tidak lengkap"))
        if (json.isNull("result")) null else json.get("result")
    }

    private fun quantity(v: Any?): BigInteger {
        val s = v as? String ?: throw RpcException(tr("Format angka dari node tidak valid"))
        if (!s.startsWith("0x")) throw RpcException(tr("Format angka dari node tidak valid"))
        return if (s.length == 2) BigInteger.ZERO else BigInteger(s.substring(2), 16)
    }

    private fun hex(v: BigInteger) = "0x" + v.toString(16)

    suspend fun chainId(): Long = quantity(call("eth_chainId")).toLong()

    suspend fun balance(address: String): BigInteger = quantity(call("eth_getBalance", JSONArray().put(address).put("latest")))

    suspend fun pendingNonce(address: String): BigInteger = quantity(call("eth_getTransactionCount", JSONArray().put(address).put("pending")))
    private suspend fun idrxCall(token: Idrx, data: String, from: String? = null): BigInteger {
        val payload = JSONObject().put("to",token.contract).put("data",data)
        if (from != null) payload.put("from",from)
        val result = call("eth_call",JSONArray().put(payload).put(if (from == null) "latest" else "pending")) as? String
        check(result != null && result.matches(Regex("0x[0-9a-fA-F]{64}"))) { tr("Respons IDRX tidak valid.") }
        return quantity(result)
    }

    internal suspend fun idrxBalance(owner: String): BigInteger {
        val token = requireNotNull(Idrx.on(network.chainId))
        check(chainId() == token.chainId) { tr("Jaringan IDRX tidak cocok.") }
        check(idrxCall(token,"0x313ce567") == BigInteger.valueOf(token.decimals.toLong())) { tr("Desimal IDRX tidak cocok.") }
        return idrxCall(token,"0x70a08231" + Idrx.word(owner))
    }

    internal suspend fun idrxGas(from: String, to: String, units: BigInteger): EvmWallet.GasQuote {
        val token = requireNotNull(Idrx.on(network.chainId))
        val data = Idrx.transfer(to,units)
        check(idrxBalance(from) >= units) { tr("Saldo IDRX tidak cukup.") }
        check(idrxCall(token,data,from) == BigInteger.ONE) { tr("Simulasi transfer IDRX gagal.") }
        val payload = JSONObject().put("from",from).put("to",token.contract).put("data",data).put("value","0x0")
        val estimate = quantity(call("eth_estimateGas",JSONArray().put(payload)))
        val price = quantity(call("eth_gasPrice"))
        check(estimate in BigInteger.valueOf(21000)..BigInteger.valueOf(250000) &&
            price in BigInteger.ONE..MAX_FEE_PER_GAS) { tr("Biaya jaringan tidak wajar.") }
        val gas = EvmWallet.GasQuote(estimate * BigInteger.valueOf(12) / BigInteger.TEN,false,price,price)
        check(balance(from) >= gas.maxCost + network.l1FeeBufferWei) { tr("Saldo {0} tidak cukup untuk biaya jaringan.", network.symbol) }
        return gas
    }

    internal suspend fun idrxReceipt(tx: DefiStore.SentTx): Boolean? {
        val token = requireNotNull(Idrx.on(network.chainId))
        if (chainId() != tx.chainId || tx.chainId != token.chainId) return null
        val r = call("eth_getTransactionReceipt",JSONArray().put(tx.hash)) as? JSONObject ?: return null
        if (!tx.hash.equals(r.optString("transactionHash"),true)) return null
        if (r.optString("status") == "0x0") return false
        if (r.optString("status") != "0x1" || !token.contract.equals(r.optString("to"),true)) return null
        val logs = r.optJSONArray("logs") ?: return null
        for (i in 0 until logs.length()) {
            val log = logs.getJSONObject(i)
            val topics = log.optJSONArray("topics") ?: continue
            if (token.contract.equals(log.optString("address"),true) && !log.optBoolean("removed") &&
                topics.optString(0).equals("0xddf252ad1be2c89b69c2b068fc378daa952ba7f163c4a11628f55a4df523b3ef",true) &&
                topics.optString(1).equals("0x"+Idrx.word(r.getString("from")),true) &&
                topics.optString(2).equals("0x"+Idrx.word(tx.to),true) && quantity(log.optString("data")) == tx.valueWei) return true
        }
        return null
    }

    suspend fun estimateGas(from: String, to: String, value: BigInteger): BigInteger =
        quantity(call("eth_estimateGas", JSONArray().put(JSONObject().put("from", from).put("to", to).put("value", hex(value)))))

    /** Kutipan biaya: EIP-1559 bila blok terakhir punya baseFeePerGas, selain itu legacy gasPrice. */
    suspend fun gasQuote(from: String, to: String, value: BigInteger): EvmWallet.GasQuote {
        // Bila estimasi gagal, transaksi hampir pasti gagal juga → hentikan (jangan menebak gas)
        val estimate = estimateGas(from, to, value)
        // Margin 20% (sisa gas tidak dipotong), minimal 21.000
        val gasLimit = (estimate * BigInteger.valueOf(12) / BigInteger.TEN).max(BigInteger.valueOf(21_000))
        // Node yang salah/berbahaya bisa mengembalikan angka absurd → biaya habis. Tolak di luar batas wajar.
        if (gasLimit > MAX_GAS_LIMIT) throw RpcException(tr("Estimasi gas tidak wajar, transaksi dibatalkan"))
        val block = call("eth_getBlockByNumber", JSONArray().put("latest").put(false)) as? JSONObject
        val baseFee = block?.optString("baseFeePerGas", "")?.takeIf { it.startsWith("0x") }?.let { quantity(it) }
        val quote = if (baseFee != null) {
            val tip = try { quantity(call("eth_maxPriorityFeePerGas")) } catch (_: RpcException) { BigInteger.valueOf(1_500_000_000) }
            // maxFee = 2 × baseFee + tip → tetap valid walau baseFee naik beberapa blok
            EvmWallet.GasQuote(gasLimit, true, baseFee * BigInteger.valueOf(2) + tip, tip)
        } else {
            val gasPrice = quantity(call("eth_gasPrice"))
            EvmWallet.GasQuote(gasLimit, false, gasPrice, gasPrice)
        }
        if (quote.maxFeePerGas > MAX_FEE_PER_GAS || quote.maxFeePerGas.signum() <= 0 || quote.maxPriorityFeePerGas > quote.maxFeePerGas)
            throw RpcException(tr("Biaya jaringan tidak wajar, transaksi dibatalkan"))
        return quote
    }

    /** Mengirim transaksi bertanda tangan. Hash dari node dicocokkan dengan hash lokal. */
    suspend fun sendRaw(rawHex: String): String {
        val local = EvmWallet.txHash(rawHex)
        val remote = call("eth_sendRawTransaction", JSONArray().put(rawHex)) as? String
            ?: throw RpcException(tr("Node tidak mengembalikan hash transaksi"))
        if (!remote.equals(local, ignoreCase = true)) throw RpcException(tr("Hash transaksi dari node tidak cocok"))
        return local
    }

    /** true = sukses, false = gagal (revert), null = belum masuk blok. */
    suspend fun receiptStatus(hash: String): Boolean? {
        val r = call("eth_getTransactionReceipt", JSONArray().put(hash)) as? JSONObject ?: return null
        val status = r.optString("status", "")
        return if (status.isEmpty()) true else quantity(status) == BigInteger.ONE
    }

    data class Receipt(val success: Boolean, val confirmations: Int)

    /** Hasil transaksi dan jumlah konfirmasinya; null = belum masuk blok. */
    suspend fun receipt(hash: String): Receipt? {
        val r = call("eth_getTransactionReceipt", JSONArray().put(hash)) as? JSONObject ?: return null
        val height = quantity(call("eth_blockNumber")) - quantity(r.opt("blockNumber")) + BigInteger.ONE
        return Receipt(quantity(r.opt("status")) == BigInteger.ONE, height.coerceIn(BigInteger.ZERO, BigInteger.valueOf(1_000_000)).toInt())
    }

    /** Node mengenal transaksi ini (sudah masuk blok atau masih mengantre). */
    suspend fun knows(hash: String): Boolean = call("eth_getTransactionByHash", JSONArray().put(hash)) is JSONObject

    suspend fun usdtBalance(owner: String): BigInteger {
        require(network.chainId == BscUsdt.CHAIN_ID)
        return quantity(ethCall(JSONObject().put("to", BSC_USDT).put("data", "0x70a08231" + BscUsdt.word(owner))))
    }

    /** Memeriksa saldo USDT dan BNB, mensimulasikan transfer, lalu menghitung biaya maksimum. Tidak mengirim apa pun. */
    suspend fun usdtQuote(from: String, to: String, units: BigInteger, tag: String? = null): EvmWallet.GasQuote {
        if (network.chainId != BscUsdt.CHAIN_ID || chainId() != BscUsdt.CHAIN_ID)
            throw RpcException(tr("Node RPC tidak sesuai jaringan {0}. Transaksi dibatalkan.", network.name))
        val usdt = usdtBalance(from)
        if (usdt < units) throw RpcException(tr("Saldo USDT (BEP-20) tidak cukup. Tagihan {0} USDT, saldo {1} USDT.",
            EvmWallet.format(units, BscUsdt.DECIMALS, BscUsdt.DECIMALS), EvmWallet.format(usdt, BscUsdt.DECIMALS, 6)))
        val bnb = balance(from)
        if (bnb.signum() == 0) throw RpcException(tr("Biaya jaringan dibayar dengan BNB, dan saldo BNB kamu kosong."))
        val transfer = JSONObject().put("from", from).put("to", BSC_USDT).put("data", BscUsdt.transferData(to, units, tag)).put("value", "0x0")
        if (quantity(ethCall(transfer)) != BigInteger.ONE) throw RpcException(tr("Simulasi transfer USDT gagal, transaksi dibatalkan."))
        val estimate = quantity(call("eth_estimateGas", JSONArray().put(transfer)))
        val price = quantity(call("eth_gasPrice"))
        if (estimate !in BigInteger.valueOf(21_000)..BigInteger.valueOf(150_000) || price.signum() <= 0 || price > BscUsdt.MAX_GAS_PRICE)
            throw RpcException(tr("Biaya jaringan tidak wajar, transaksi dibatalkan"))
        val quote = EvmWallet.GasQuote(estimate * BigInteger.valueOf(12) / BigInteger.TEN, false, price, price)
        if (bnb < quote.maxCost) throw RpcException(tr("Saldo BNB tidak cukup untuk biaya jaringan. Perlu maksimal {0} BNB, saldo {1} BNB.",
            EvmWallet.format(quote.maxCost, 18, 8), EvmWallet.format(bnb, 18, 8)))
        return quote
    }

    private suspend fun ethCall(tx: JSONObject): Any? = call("eth_call", JSONArray().put(tx).put("latest"))

    companion object {
        /** Batas wajar (di atas ini hampir pasti node bermasalah): 5.000 gwei per gas, 2 juta gas untuk transfer native. */
        val MAX_FEE_PER_GAS: BigInteger = BigInteger.valueOf(5_000_000_000_000L)
        val MAX_GAS_LIMIT: BigInteger = BigInteger.valueOf(2_000_000)

        private val JSON = "application/json; charset=utf-8".toMediaType()
        private val ids = AtomicLong(1)

        /** Klien khusus dompet: tanpa interceptor/logging, hanya HTTPS. */
        val sharedClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .callTimeout(40, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .followRedirects(false)
                .addInterceptor { chain ->
                    val r = chain.request()
                    if (!r.url.isHttps) throw java.io.IOException(tr("Hanya koneksi HTTPS yang diizinkan"))
                    chain.proceed(r)
                }
                .build()
        }

        fun friendlyError(msg: String): String {
            val m = msg.lowercase()
            return when {
                "insufficient funds" in m -> tr("Saldo tidak cukup untuk nominal + biaya jaringan (dana kurang).")
                "nonce too low" in m || "already known" in m -> tr("Transaksi serupa sudah dikirim. Tunggu sebentar lalu muat ulang.")
                "replacement transaction underpriced" in m -> tr("Masih ada transaksi tertunda. Tunggu hingga terkonfirmasi.")
                "max fee per gas less than block base fee" in m -> tr("Biaya jaringan naik. Coba lagi.")
                "intrinsic gas too low" in m -> tr("Batas gas terlalu rendah.")
                else -> tr("Node menolak: {0}", msg)
            }
        }

        /** Harga koin dalam Rupiah dari CoinGecko (opsional, hanya untuk tampilan). */
        suspend fun idrPrices(ids: Collection<String>): Map<String, Double> = withContext(Dispatchers.IO) {
            if (ids.isEmpty()) return@withContext emptyMap()
            val url = "https://api.coingecko.com/api/v3/simple/price?ids=" + ids.joinToString(",") + "&vs_currencies=idr"
            try {
                sharedClient.newCall(Request.Builder().url(url).build()).execute().use { res ->
                    if (!res.isSuccessful) return@withContext emptyMap()
                    val o = JSONObject(res.body?.string() ?: return@withContext emptyMap())
                    ids.mapNotNull { id -> o.optJSONObject(id)?.optDouble("idr")?.takeIf { !it.isNaN() }?.let { id to it } }.toMap()
                }
            } catch (_: Exception) { emptyMap() }
        }
    }
}

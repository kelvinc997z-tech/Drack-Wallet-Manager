package com.example.moneymanager.defi

import java.math.BigInteger
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.web3j.crypto.Credentials
import org.web3j.crypto.RawTransaction
import org.web3j.crypto.SignedRawTransaction
import org.web3j.crypto.TransactionDecoder
import org.web3j.crypto.TransactionEncoder
import org.web3j.utils.Numeric

internal const val BSC_USDT = "0x55d398326f99059ff775485246999027b3197955"
internal data class SwapOrder(
    val id: String, val amount: String, val receive: String, val recipient: String,
    val refund: String, val status: String, val expires: Long, val deposit: String?, val payout: String?
) {
    fun sameTerms(other: SwapOrder) = id == other.id && amount == other.amount &&
        receive == other.receive && recipient == other.recipient && refund == other.refund

    fun transferData(): String {
        val dest = requireNotNull(deposit)
        require(status == "waiting" && expires > System.currentTimeMillis() + 90000)
        require(EvmWallet.checkAddress(dest) is EvmWallet.AddressCheck.Valid && dest == dest.trim())
        require(!dest.equals(BSC_USDT,true) && !dest.equals(refund,true))
        val units = requireNotNull(EvmWallet.parseAmount(amount,18))
        require(units.signum() > 0 && units.bitLength() <= 256)
        return "0xa9059cbb" + dest.substring(2).lowercase().padStart(64,'0') + units.toString(16).padStart(64,'0')
    }
}

internal class DrackSwap(private val code: String, private val recipient: String, private val refund: String) {
    companion object {
        private val http = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
            .retryOnConnectionFailure(false).callTimeout(18,java.util.concurrent.TimeUnit.SECONDS).build()
        private val decimal = Regex("[0-9]{1,8}([.][0-9]{1,8})?")
        val uuid = Regex("[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}")
    }

    private suspend fun api(path: String, body: JSONObject? = null): JSONObject = withContext(Dispatchers.IO) {
        require(code.matches(Regex("[a-f0-9]{64}")))
        val request = Request.Builder().url("https://pay.drackpay.online/api/swap/$path")
            .header("Authorization","Bearer $code")
        if (body != null) request.post(body.toString().toRequestBody("application/json".toMediaType()))
        http.newCall(request.build()).execute().use {
            check(it.isSuccessful)
            JSONObject(checkNotNull(it.body).string())
        }
    }

    private fun parse(data: JSONObject): SwapOrder {
        require(data.getString("provider") == "stealthex" && data.getString("network") == "bsc")
        require(data.getString("recipient") == recipient && data.getString("refund") == refund)
        val amount = data.getString("amount")
        val receive = data.getString("receive")
        require(listOf(amount,receive).all { it.matches(decimal) && it.toBigDecimal().signum() > 0 })
        val id = data.getString("id")
        require(id.matches(uuid))
        return SwapOrder(id,amount,receive,recipient,refund,data.getString("status"),data.getLong("expiresAt"),
            data.opt("deposit") as? String,data.opt("payoutTx") as? String)
    }

    suspend fun quote(amount: String): SwapOrder {
        val body = JSONObject().put("network","bsc").put("amount",amount)
            .put("recipient",recipient).put("refund",refund)
        val result = parse(api("quotes",body).getJSONArray("offers").getJSONObject(0))
        require(result.amount == amount && result.status == "quoted" && result.expires > System.currentTimeMillis())
        return result
    }

    suspend fun create(q: SwapOrder): SwapOrder {
        require(q.status == "quoted" && q.expires > System.currentTimeMillis())
        val tz = TimeZone.getDefault()
        val body = JSONObject().put("quoteId",q.id).put("accepted",true).put("timezone",tz.id)
            .put("timezoneOffset",-tz.getOffset(System.currentTimeMillis()) / 60000)
        return parse(api("orders",body)).also { require(it.sameTerms(q)) }
    }

    suspend fun status(id: String): SwapOrder {
        require(id.matches(uuid))
        return parse(api("orders/$id")).also { require(it.id == id) }
    }

    suspend fun send(c: DefiController, order: SwapOrder, auth: suspend (String,String)->Boolean): String? {
        require(c.address == refund && c.kaspa?.primary == recipient && c.kaspaVerified)
        val data = order.transferData()
        val rpc = EvmRpc(EvmNetworks.byId("bsc"))
        val gas = rpc.swapGas(refund,data)
        val fee = EvmWallet.format(gas.maxCost,18,12)
        if (!auth("Kirim ${order.amount} USDT ke StealthEX", "BNB Smart Chain · Maks. $fee BNB")) return null
        val fresh = status(order.id)
        check(fresh.sameTerms(order) && fresh.transferData() == data)
        check(c.address == refund && c.kaspa?.primary == recipient && c.kaspaVerified)
        val nonce = rpc.pendingNonce(refund)
        val raw = withContext(Dispatchers.Default) {
            c.vault.withPhrase { phrase ->
                val key = EvmWallet.keyAt(phrase,c.vault.accountIndex)
                check(EvmWallet.addressOf(key).equals(refund,true))
                val tx = RawTransaction.createTransaction(nonce,gas.maxFeePerGas,gas.gasLimit,BSC_USDT,BigInteger.ZERO,data)
                val signed = Numeric.toHexString(TransactionEncoder.signMessage(tx,56L,Credentials.create(key)))
                val decoded = TransactionDecoder.decode(signed) as SignedRawTransaction
                check(decoded.chainId == 56L && decoded.from.equals(refund,true) && decoded.to.equals(BSC_USDT,true))
                check(decoded.value == BigInteger.ZERO && Numeric.cleanHexPrefix(decoded.data) == data.substring(2))
                check(decoded.nonce == nonce && decoded.gasLimit == gas.gasLimit && decoded.gasPrice == gas.maxFeePerGas)
                signed
            }
        }
        val hash = EvmWallet.txHash(raw)
        check(order.transferData() == data && c.store.recordSwapAttempt(order.id,hash))
        return rpc.sendRaw(raw)
    }
}

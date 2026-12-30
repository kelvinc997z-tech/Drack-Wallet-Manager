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

internal data class DrackUsdt(
    val id: String, val shop: String, val ref: String?, val recipient: String,
    val units: BigInteger, val tag: String?, val paid: Boolean
) {
    val amount get() = units.toBigDecimal().movePointLeft(18).stripTrailingZeros().toPlainString()

    fun transferData() = "0xa9059cbb" + recipient.drop(2).padStart(64,'0') +
        units.toString(16).padStart(64,'0') + tag.orEmpty()

    companion object {
        fun parse(id: String, json: JSONObject): DrackUsdt {
            require(json.getString("id") == id && json.getString("chain") == "0x38" &&
                json.getString("token") == "USDT" && json.getString("contract").equals(BSC_USDT,true))
            val recipient = json.getString("recipient").lowercase()
            require(recipient.matches(Regex("0x[0-9a-f]{40}")) && recipient != BSC_USDT && recipient.drop(2).any { it != '0' })
            val units = json.getString("units").toBigInteger()
            require(units.signum() > 0 && units.bitLength() <= 256)
            val status = json.getString("status")
            require(status in listOf("pending","paid"))
            val ref = if (json.isNull("orderRef")) null else json.getString("orderRef")
            require(ref == null || ref.matches(Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,47}")))
            return DrackUsdt(id,json.optString("shop").take(60),ref,recipient,units,DrackPayClient.parseTag(json),status == "paid")
        }
    }

    suspend fun pay(c: DefiController, api: DrackPayClient, auth: suspend (String,String)->Boolean) {
        val order = this
        val refund = checkNotNull(c.address)
        check(!paid && !refund.equals(recipient,true) && c.store.drackPayTx(id) == null)
        val data = transferData()
        val rpc = EvmRpc(EvmNetworks.byId("bsc"))
        val gas = rpc.swapGas(refund,data)
        val fee = EvmWallet.format(gas.maxCost,18,12)
        if (!auth("Bayar ${order.amount} USDT", "BNB Smart Chain · Maks. $fee BNB")) return
        val fresh = api.usdt(order.id)
        check(fresh == order && !fresh.paid)
        check(c.address == refund)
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
        check(c.store.recordDrackPayAttempt(id,hash))
        check(rpc.sendRaw(raw).equals(hash,true))
    }
}

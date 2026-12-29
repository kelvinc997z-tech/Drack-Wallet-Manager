package com.example.moneymanager.defi

import com.example.moneymanager.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit

internal data class DrackPayInvoice(
    val id: String,
    val shop: String,
    val orderRef: String?,
    val recipient: String,
    val units: Long,
    val received: Long,
    val status: Status,
    val confirmations: Int?,
    val required: Int,
    val paymentTag: String? = null,
) {
    enum class Status { PENDING, UNDERPAID, CONFIRMING, PAID }

    val canPay get() = status == Status.PENDING && received == 0L

    fun matchesPayment(other: DrackPayInvoice): Boolean =
        id == other.id && recipient == other.recipient && units == other.units &&
            paymentTag == other.paymentTag && orderRef == other.orderRef && shop == other.shop
}

internal class DrackPayClient(client: OkHttpClient = OkHttpClient()) {
    suspend fun estimateKas(amount: String): Pair<String, Long> = withContext(Dispatchers.IO) {
        val body = JSONObject().put("amount", amount).toString()
        val request = Request.Builder().url("$origin/api/swap/estimate")
            .post(body.toRequestBody("application/json".toMediaType())).build()
        http.newCall(request).execute().use { response ->
            check(response.isSuccessful)
            parseEstimate(amount, JSONObject(checkNotNull(response.body).string()))
        }
    }

    private val http = client.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .callTimeout(12, TimeUnit.SECONDS)
        .build()

    class BscInvoice : IOException()

    suspend fun invoice(id: String): DrackPayInvoice = request(id, null)

    suspend fun verify(invoice: DrackPayInvoice, txId: String): DrackPayInvoice {
        require(txId.matches(Regex("[a-f0-9]{64}")))
        return request(invoice.id, JSONObject().put("hash", txId).put("orderRef", invoice.orderRef ?: JSONObject.NULL))
    }

    private suspend fun request(id: String, verification: JSONObject?): DrackPayInvoice {
        val data = raw(id, verification)
        if (verification == null && data.optString("id") == id && data.optString("token") == "USDT" &&
            data.optString("chain") == "0x38") throw BscInvoice()
        return parseInvoice(id, data)
    }

    suspend fun usdt(id: String, hash: String? = null, ref: String? = null): DrackUsdt {
        val data = raw(id, hash?.let { JSONObject().put("hash", it).put("orderRef", ref ?: JSONObject.NULL) })
        return DrackUsdt.parse(id, data)
    }

    private suspend fun raw(id: String, verification: JSONObject?): JSONObject = withContext(Dispatchers.IO) {
        require(id.matches(invoiceId))
        val url = "$origin/api/invoices/$id" + if (verification == null) "" else "/verify"
        val builder = Request.Builder().url(url).header("Accept", "application/json")
        if (verification != null) builder.post(verification.toString().toRequestBody("application/json".toMediaType()))
        http.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                val message = if (response.code == 404) tr("Tagihan atau transaksi belum ditemukan di DrackPay.")
                    else tr("DrackPay belum dapat memeriksa pembayaran. Coba lagi nanti.")
                throw IOException(message)
            }
            JSONObject(checkNotNull(response.body).string())
        }
    }

    companion object {
        private const val origin = "https://pay.drackpay.online"
        fun parseEstimate(amount: String, data: JSONObject): Pair<String, Long> {
            require(data.getString("network") == "bsc" && data.getString("from") == "USDT" &&
                data.getString("to") == "KAS" && data.getString("destination") == "kaspa-mainnet")
            require(data.getString("amount").toBigDecimal().compareTo(amount.toBigDecimal()) == 0)
            require(data.getLong("expiresAt") > System.currentTimeMillis())
            val receive = data.getString("receive")
            require(receive.matches(Regex("[0-9]{1,8}([.][0-9]{1,8})?")) && receive.toBigDecimal().signum() > 0)
            return receive to data.getLong("expiresAt")
        }

        private val invoiceId = Regex("0x[a-f0-9]{64}")

        fun checkoutId(input: String): String? {
            val url = runCatching { URI(input.trim()) }.getOrNull() ?: return null
            if (!url.scheme.equals("https", true) || !url.host.equals("pay.drackpay.online", true) ||
                url.rawUserInfo != null || url.port != -1 || url.rawPath !in listOf("/", "/checkout", "/checkout/v2") ||
                url.rawQuery != null
            ) return null
            return url.rawFragment?.takeIf(invoiceId::matches)
        }

        fun checkoutUrl(id: String): String = "$origin/checkout#$id"

        fun parseTag(json: JSONObject): String? = if (!json.has("paymentTag")) null else
            json.getString("paymentTag").also { require(it.matches(Regex("44504701[a-f0-9]{32}"))) }

        fun parseInvoice(id: String, json: JSONObject): DrackPayInvoice {
            check(id.matches(invoiceId) && json.optString("id") == id) { tr("Tagihan DrackPay tidak valid.") }
            check(json.optString("token") == "KAS" && json.optString("chain") == "kaspa-mainnet") {
                tr("Hanya tagihan KAS di Kaspa Mainnet yang didukung.")
            }
            val recipient = json.optString("recipient")
            val units = json.optString("units").toLongOrNull()
            val received = json.optString("received").toLongOrNull()
            val required = json.optInt("required")
            check(recipient.matches(Regex("kaspa:[a-z0-9]{40,90}")) && units != null &&
                units in 1..999_999_999_999L && received != null && received >= 0 && required > 0
            ) { tr("Rincian tagihan DrackPay tidak valid.") }
            val status = when (json.optString("status")) {
                "pending" -> DrackPayInvoice.Status.PENDING
                "underpaid" -> DrackPayInvoice.Status.UNDERPAID
                "confirming" -> DrackPayInvoice.Status.CONFIRMING
                "paid" -> DrackPayInvoice.Status.PAID
                else -> error(tr("Status tagihan DrackPay tidak dikenal."))
            }
            val confirmations = json.optJSONArray("payments")?.optJSONObject(0)
                ?.optInt("confirmations", -1)?.takeIf { it in 0..required }
            val order = if (json.isNull("orderRef")) null else json.getString("orderRef")
            check(order == null || order.matches(Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,47}"))) {
                tr("Nomor pesanan DrackPay tidak valid.")
            }
            return DrackPayInvoice(id, json.optString("shop").take(60), order, recipient, units, received, status, confirmations, required, parseTag(json))
        }
    }
}

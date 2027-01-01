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
import java.math.BigInteger
import java.net.URI
import java.util.concurrent.TimeUnit

/** Aset tagihan yang bisa dibayar. USDT = Binance-Peg BSC-USD (BEP-20), 18 desimal. */
internal enum class DrackPayAsset(val symbol: String, val network: String, val decimals: Int) {
    KAS("KAS", "Kaspa Mainnet", 8),
    USDT("USDT", "BNB Smart Chain (BEP-20)", 18),
}

internal data class KasSplit(val address: String, val units: BigInteger) {
    fun json(): JSONObject = JSONObject().put("address", address).put("units", units.toString())
}

internal data class DrackPayInvoice(
    val id: String,
    val asset: DrackPayAsset,
    val shop: String,
    val orderRef: String?,
    val recipient: String,
    val units: BigInteger,
    val received: BigInteger,
    val status: Status,
    val confirmations: Int?,
    val required: Int,
    /** Transaksi yang dicatat gateway untuk tagihan ini; null = belum ada. */
    val tx: String? = null,
    /** Penanda yang harus ikut di transaksi, agar gateway bisa membedakan tagihan bernominal sama. */
    val paymentTag: String? = null,
    /** Tagihan lama yang hanya menerima pembayaran dari dompet yang didaftarkan di checkout. */
    val senderBound: Boolean = false,
    val split: KasSplit? = null,
) {
    enum class Status { PENDING, UNDERPAID, CONFIRMING, PAID, REVOKED }

    /** Gateway belum mencatat transaksi apa pun, jadi ID transaksi dari HP ini masih berguna. Juga berlaku setelah tautan dicabut. */
    val awaitsTx get() = (status == Status.PENDING || status == Status.REVOKED) && received.signum() == 0 && tx == null
    val canPay get() = status == Status.PENDING && awaitsTx && !senderBound

    fun matchesPayment(other: DrackPayInvoice): Boolean =
        id == other.id && asset == other.asset && recipient == other.recipient && units == other.units &&
            split == other.split && paymentTag == other.paymentTag && orderRef == other.orderRef && shop == other.shop

    /** Nominal lengkap tanpa pembulatan: pelanggan harus mengirim persis angka ini. */
    fun amount(value: BigInteger = units): String = EvmWallet.format(value, asset.decimals, asset.decimals) + " " + asset.symbol
}

/** Jawaban gateway selain 2xx. [code] 425 = transaksi belum cukup konfirmasi. */
internal class DrackPayException(val code: Int, message: String) : IOException(message)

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

    suspend fun invoice(id: String): DrackPayInvoice = request(id, null)

    suspend fun verify(invoice: DrackPayInvoice, txId: String): DrackPayInvoice {
        require(txId.matches(Regex(if (invoice.asset == DrackPayAsset.USDT) "0x[a-f0-9]{64}" else "[a-f0-9]{64}")))
        return request(invoice.id, JSONObject().put("hash", txId).put("orderRef", invoice.orderRef ?: JSONObject.NULL))
    }

    private suspend fun request(id: String, verification: JSONObject?): DrackPayInvoice = withContext(Dispatchers.IO) {
        require(id.matches(invoiceId))
        val url = "$origin/api/invoices/$id" + if (verification == null) "" else "/verify"
        val builder = Request.Builder().url(url).header("Accept", "application/json")
        if (verification != null) builder.post(verification.toString().toRequestBody("application/json".toMediaType()))
        http.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                val message = if (response.code == 404) tr("Tagihan atau transaksi belum ditemukan di DRACK Pay.")
                    else tr("DRACK Pay belum dapat memeriksa pembayaran. Coba lagi nanti.")
                throw DrackPayException(response.code, message)
            }
            parseInvoice(id, JSONObject(checkNotNull(response.body).string()))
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
        private val orderPattern = Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,47}")
        val paymentTag = Regex("44504701[a-f0-9]{32}")

        fun checkoutId(input: String): String? {
            val url = runCatching { URI(input.trim()) }.getOrNull() ?: return null
            if (!url.scheme.equals("https", true) || !url.host.equals("pay.drackpay.online", true) ||
                url.rawUserInfo != null || url.port != -1 || url.rawPath !in listOf("/", "/checkout", "/checkout/v2") ||
                url.rawQuery != null
            ) return null
            return url.rawFragment?.takeIf(invoiceId::matches)
        }

        fun checkoutUrl(id: String, tag: String? = null): String = "$origin/checkout${if (tag == null) "" else "/v2"}#$id"

        fun parseTag(json: JSONObject): String? = if (!json.has("paymentTag")) null else
            json.optString("paymentTag").also { check(it.matches(paymentTag)) { tr("Rincian tagihan DRACK Pay tidak valid.") } }

        fun parseInvoice(id: String, json: JSONObject): DrackPayInvoice {
            check(id.matches(invoiceId) && json.optString("id") == id) { tr("Tagihan DRACK Pay tidak valid.") }
            check(json.optString("status") != "suspended") { tr("Pembayaran ke toko ini dihentikan sementara. Jangan kirim dana.") }
            val asset = when (json.optString("token") to json.optString("chain")) {
                "KAS" to "kaspa-mainnet" -> DrackPayAsset.KAS
                "USDT" to "0x38" -> DrackPayAsset.USDT
                else -> error(tr("Hanya tagihan KAS di Kaspa Mainnet dan USDT di BNB Smart Chain yang didukung."))
            }
            val tx = (json.opt("tx") as? String)?.lowercase()?.takeIf { it.matches(Regex("(0x)?[a-f0-9]{64}")) }
            // Tautan yang dicabut toko: gateway sengaja tidak mengirim alamat dan nominal, jadi tidak ada yang bisa dibayar
            if (json.optString("status") == "revoked") return DrackPayInvoice(id, asset, json.optString("shop").take(60),
                (json.opt("orderRef") as? String)?.takeIf { it.matches(orderPattern) }, "", BigInteger.ZERO, amount(json.opt("received"), 30) ?: BigInteger.ZERO,
                DrackPayInvoice.Status.REVOKED, null, json.optInt("required").takeIf { it in 1..100_000 } ?: if (asset == DrackPayAsset.USDT) 15 else 1200, tx)
            val status = when (json.optString("status")) {
                "pending" -> DrackPayInvoice.Status.PENDING
                "underpaid" -> DrackPayInvoice.Status.UNDERPAID
                "confirming" -> DrackPayInvoice.Status.CONFIRMING
                "paid" -> DrackPayInvoice.Status.PAID
                else -> error(tr("Status tagihan DRACK Pay tidak dikenal."))
            }
            val recipient = json.optString("recipient")
            val units = amount(json.opt("units"), if (asset == DrackPayAsset.KAS) 12 else 24)
            // Tagihan USDT hanya membawa "received" bila gateway mendeteksi transfer sendiri
            val received = if (asset == DrackPayAsset.USDT && !json.has("received")) BigInteger.ZERO else amount(json.opt("received"), 30)
            val required = json.optInt("required")
            val target = when (asset) {
                DrackPayAsset.KAS -> recipient.matches(Regex("kaspa:[a-z0-9]{40,90}"))
                // Alamat kontrak hanya dicocokkan; transaksi selalu memakai konstanta BSC_USDT di aplikasi
                DrackPayAsset.USDT -> json.optString("contract").equals(BSC_USDT, true) && BscUsdt.validRecipient(recipient)
            }
            check(target && units != null && units.signum() > 0 && received != null && required in 1..100_000) {
                tr("Rincian tagihan DRACK Pay tidak valid.")
            }
            val confirmations = json.optJSONArray("payments")?.optJSONObject(0)
                ?.optInt("confirmations", -1)?.takeIf { it in 0..required }
            val order = if (json.isNull("orderRef")) null else json.getString("orderRef")
            check(order == null || order.matches(orderPattern)) {
                tr("Nomor pesanan DRACK Pay tidak valid.")
            }
            val tag = json.optString("paymentTag")
            val split = if (json.has("split") || tag.startsWith("44504702")) {
                check(asset == DrackPayAsset.KAS && tag.matches(Regex("44504702[a-f0-9]{32}")))
                val fee = json.getJSONObject("split")
                val address = fee.getString("address")
                val value = checkNotNull(amount(fee.opt("units"), 12))
                val minimum = BigInteger.valueOf(1_000_000L)
                check(address.matches(Regex("kaspa:[a-z0-9]{60,65}")) && address != recipient &&
                    value >= minimum && units - value >= minimum)
                KasSplit(address, value)
            } else null
            return DrackPayInvoice(id, asset, json.optString("shop").take(60), order, recipient, units, received, status, confirmations, required, tx,
                if (split != null) tag else parseTag(json), json.optBoolean("senderBound"), split)
        }

        private fun amount(value: Any?, digits: Int): BigInteger? =
            (value as? String)?.takeIf { it.matches(Regex("(0|[1-9][0-9]{0,${digits - 1}})")) }?.toBigInteger()
    }
}

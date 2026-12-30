package com.example.moneymanager.defi

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

internal object KasQrisClient {
    private const val origin = "https://pay.drackpay.online"
    private val http = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .callTimeout(24, TimeUnit.SECONDS).build()

    internal data class Order(val id: String, val amount: Long, val units: Long, val status: String, val step: String) {
        val awaitingUpdate get() = status == "pending" || (status == "paid" && step != "simulated")
        val checkoutUrl get() = "$origin/qris#$id"
    }

    // The QR image comes only from the verified order on DRACK Pay, never a URL supplied by a client.
    suspend fun image(order: Order): Bitmap = withContext(Dispatchers.IO) {
        require(order.status == "pending" && UUID.fromString(order.id).toString() == order.id)
        val request = Request.Builder().url("$origin/api/qris/${order.id}/image").build()
        http.newCall(request).execute().use { response ->
            val body = checkNotNull(response.body)
            check(response.isSuccessful && body.contentType()?.let { it.type == "image" && it.subtype == "png" } == true)
            val source = body.source()
            check(!source.request(1_048_577L))
            val bytes = source.readByteArray()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            check(bounds.outMimeType == "image/png" && bounds.outWidth in 1..2048 && bounds.outHeight in 1..2048)
            checkNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
        }
    }

    private suspend fun call(path: String = "/api/qris/kas", body: JSONObject? = null, code: String? = null): JSONObject = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(origin + path)
        if (body != null) {
            require(code != null && code.matches(Regex("[a-f0-9]{64}")))
            builder.header("Authorization", "Bearer $code")
            builder.post(body.toString().toRequestBody("application/json".toMediaType()))
        }
        http.newCall(builder.build()).execute().use {
            check(it.isSuccessful)
            JSONObject(checkNotNull(it.body).string()).also { data -> check(data.getBoolean("sandbox")) }
        }
    }

    suspend fun rate(): Long? {
        val data = call()
        if (!data.getBoolean("enabled")) return null
        return data.getLong("rate").also { require(it in 1L..100_000_000L) }
    }

    fun units(amount: Long, rate: Long): Long {
        require(amount in 1500L..10_000_000L && rate in 1L..100_000_000L)
        return (amount * 100_000_000L / rate).also { require(it in 1L..999_999_999_999L) }
    }

    private fun order(data: JSONObject, address: String): Order {
        val purchase = data.getJSONObject("purchase")
        val id = data.getString("id")
        require(UUID.fromString(id).toString() == id && data.getBoolean("sandbox"))
        val amount = data.getLong("amount")
        val units = purchase.getString("units").toLong()
        require(amount in 1500L..10_000_000L && purchase.getString("address") == address && units in 1L..999_999_999_999L)
        return Order(id, amount, units, data.getString("status"), purchase.getString("step"))
    }

    fun checkout(data: JSONObject, address: String, amount: Long, rate: Long): String =
        order(data, address).also { require(it.amount == amount && it.units == units(amount, rate)) }.checkoutUrl

    suspend fun status(id: String, address: String): Order {
        require(UUID.fromString(id).toString() == id)
        val result = order(call(path = "/api/qris/$id"), address)
        require(result.id == id)
        return result
    }

    suspend fun create(address: String, amount: Long, rate: Long, id: String, code: String): Order {
        require(address.matches(Regex("kaspa:[a-z0-9]{61}")))
        val expectedUnits = units(amount, rate)
        val request = JSONObject().put("address",address).put("amount",amount).put("rate",rate).put("id",id)
        return order(call(body = request, code = code), address).also { require(it.amount == amount && it.units == expectedUnits) }
    }
}

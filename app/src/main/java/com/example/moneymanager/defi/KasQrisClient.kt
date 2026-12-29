package com.example.moneymanager.defi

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

    private suspend fun call(body: JSONObject? = null, code: String? = null): JSONObject = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url("$origin/api/qris/kas")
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

    fun checkout(data: JSONObject, address: String, amount: Long, rate: Long): String {
        val purchase = data.getJSONObject("purchase")
        val id = data.getString("id")
        require(UUID.fromString(id).toString() == id && data.getBoolean("sandbox"))
        require(data.getLong("amount") == amount && purchase.getString("address") == address &&
            purchase.getString("units") == units(amount,rate).toString())
        return "$origin/qris#$id"
    }

    suspend fun create(address: String, amount: Long, rate: Long, id: String, code: String): String {
        require(address.matches(Regex("kaspa:[a-z0-9]{61}")))
        units(amount,rate)
        val request = JSONObject().put("address",address).put("amount",amount).put("rate",rate).put("id",id)
        return checkout(call(request, code),address,amount,rate)
    }
}

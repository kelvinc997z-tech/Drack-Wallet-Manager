package com.example.moneymanager.defi

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class KaspaException(message: String) : Exception(message)

/**
 * Menjalankan SDK resmi Kaspa (rusty-kaspa v2.1.0, wasm32-core) di WebView tersembunyi.
 *
 * Keamanan:
 * - Hanya aset lokal `assets/kaspa/` yang boleh dimuat; SEMUA permintaan lain diblokir (tanpa internet).
 * - Tidak ada akses file/konten, tidak ada navigasi, tidak ada jendela baru.
 * - Kanal pesan lewat `WebViewCompat.addWebMessageListener` yang dibatasi origin aset lokal
 *   (bukan addJavascriptInterface).
 * - Seed phrase dikirim hanya saat menandatangani/membuat alamat, lalu dihapus dari argumen di sisi JS.
 */
@SuppressLint("SetJavaScriptEnabled")
class KaspaEngine(context: Context) {
    private val app = context.applicationContext
    private val pending = ConcurrentHashMap<String, CompletableDeferred<JSONObject>>()
    private val ready = CompletableDeferred<String>()
    @Volatile private var reply: JavaScriptReplyProxy? = null

    val webView: WebView = WebView(context)

    init {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            ready.completeExceptionally(KaspaException("Perbarui \"Android System WebView\" di Play Store untuk memakai Kaspa."))
        } else {
            webView.settings.apply {
                javaScriptEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                domStorageEnabled = false
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                setGeolocationEnabled(false)
                cacheMode = WebSettings.LOAD_NO_CACHE
            }
            webView.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse = serve(request.url)
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true
            }
            WebViewCompat.addWebMessageListener(webView, CHANNEL, setOf("https://$HOST")) { _, message, sourceOrigin, isMainFrame, replyProxy ->
                onMessage(message.data, sourceOrigin, isMainFrame, replyProxy)
            }
            webView.loadUrl("https://$HOST/assets/kaspa/bridge.html")
        }
    }

    /** Menyajikan aset SDK dari APK; selain itu diblokir. */
    private fun serve(url: Uri): WebResourceResponse {
        val path = url.path.orEmpty()
        val name = path.removePrefix("/assets/kaspa/")
        val allowed = url.scheme == "https" && url.host == HOST && path.startsWith("/assets/kaspa/") && name in FILES
        if (!allowed) return WebResourceResponse("text/plain", "utf-8", 403, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))
        val mime = when {
            name.endsWith(".wasm") -> "application/wasm"
            name.endsWith(".js") -> "text/javascript"
            else -> "text/html"
        }
        return WebResourceResponse(mime, if (mime == "application/wasm") null else "utf-8", app.assets.open("kaspa/$name"))
    }

    private fun onMessage(data: String?, origin: Uri, isMainFrame: Boolean, proxy: JavaScriptReplyProxy) {
        if (!isMainFrame || origin.host != HOST || data == null) return
        val o = try { JSONObject(data) } catch (_: Exception) { return }
        when (o.optString("type")) {
            "ready" -> { reply = proxy; ready.complete(o.optString("version")) }
            "fatal" -> ready.completeExceptionally(KaspaException("SDK Kaspa gagal dimuat: " + o.optString("error")))
            else -> pending.remove(o.optString("id"))?.complete(o)
        }
    }

    /** Versi SDK resmi yang termuat (mis. "2.1.0"). */
    suspend fun version(): String = awaitReady()

    private suspend fun awaitReady(): String = try {
        withTimeout(30_000) { ready.await() }
    } catch (_: TimeoutCancellationException) {
        throw KaspaException("SDK Kaspa tidak merespons. Coba buka ulang DeFi Wallet.")
    }

    /** Memanggil metode di bridge SDK; mengembalikan objek `data`. */
    suspend fun call(method: String, args: JSONObject, timeoutMs: Long = 60_000): JSONObject {
        awaitReady()
        val id = UUID.randomUUID().toString()
        val result = CompletableDeferred<JSONObject>()
        pending[id] = result
        val msg = JSONObject().put("id", id).put("method", method).put("args", args).toString()
        withContext(Dispatchers.Main) {
            (reply ?: throw KaspaException("SDK Kaspa belum siap")).postMessage(msg)
        }
        val res = try {
            withTimeout(timeoutMs) { result.await() }
        } catch (_: TimeoutCancellationException) {
            pending.remove(id)
            throw KaspaException("SDK Kaspa terlalu lama merespons")
        }
        if (!res.optBoolean("ok")) throw KaspaException(friendly(res.optString("error")))
        return res.optJSONObject("data") ?: JSONObject()
    }

    fun destroy() {
        pending.values.forEach { it.completeExceptionally(KaspaException("Dibatalkan")) }
        pending.clear()
        webView.stopLoading()
        webView.destroy()
    }

    companion object {
        private const val HOST = "appassets.androidplatform.net"
        private const val CHANNEL = "DrackKaspa"
        private val FILES = setOf("bridge.html", "bridge.js", "bridge-core.js", "kaspa.js", "kaspa_bg.wasm")

        fun friendly(e: String): String = when {
            e.contains("Insufficient funds", true) -> "Saldo KAS tidak cukup untuk nominal + biaya jaringan."
            e.contains("partially signed", true) -> "Transaksi tidak lengkap ditandatangani. Dibatalkan demi keamanan."
            e.contains("storage mass", true) || e.contains("mass", true) && e.contains("exceed", true) -> "Nominal terlalu kecil untuk aturan jaringan Kaspa (storage mass). Naikkan nominal."
            else -> e.ifBlank { "Kesalahan SDK Kaspa" }
        }
    }
}

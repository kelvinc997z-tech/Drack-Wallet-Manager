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
 * Dipakai di dalam proses terpisah `:kaspa` ([KaspaService]); aplikasi utama memakai [KaspaClient].
 *
 * Keamanan:
 * - Hanya aset lokal `assets/kaspa/` yang boleh dimuat; SEMUA permintaan lain diblokir (tanpa internet).
 * - Tidak ada akses file/konten, tidak ada navigasi, tidak ada jendela baru.
 * - Kanal pesan lewat `WebViewCompat.addWebMessageListener` yang dibatasi origin aset lokal
 *   (bukan addJavascriptInterface).
 * - Seed phrase dikirim hanya saat menandatangani/membuat alamat, lalu dihapus dari argumen di sisi JS.
 */
@SuppressLint("SetJavaScriptEnabled")
class KaspaEngine(context: Context, private val onDestroyed: (() -> Unit)? = null) {
    private val app = context.applicationContext
    private val pending = ConcurrentHashMap<String, CompletableDeferred<JSONObject>>()
    private val ready = CompletableDeferred<String>()
    @Volatile private var reply: JavaScriptReplyProxy? = null
    @Volatile var failure: String? = null
        private set
    @Volatile private var destroyed = false
    /** Tahap pemuatan terakhir yang dilaporkan halaman SDK (untuk pesan error yang jelas). */
    @Volatile var stage: String? = null
        private set

    val webView: WebView = WebView(context)

    init {
        val missing = FILES.firstOrNull { name -> runCatching { app.assets.open("kaspa/$name").close() }.isFailure }
        if (missing != null) {
            fail("File SDK Kaspa ($missing) tidak ada di aplikasi. Build ulang aplikasi dari GitHub (AI Studio: Pull → Build).")
        } else if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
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
            // WebView di proses :kaspa tidak terlihat; jangan biarkan sistem menurunkan prioritas renderernya
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                runCatching { webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false) }
            }
            runCatching { webView.resumeTimers(); webView.onResume() }
            webView.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse = serve(request.url)
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true

                // Proses WebView (renderer) mati, mis. kehabisan memori saat memuat WASM.
                // WAJIB ditangani: tanpa ini Android menutup paksa seluruh aplikasi.
                @android.annotation.TargetApi(26)
                override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                    fail("Memori HP tidak cukup untuk memuat SDK Kaspa. Tutup aplikasi lain lalu coba lagi.")
                    destroy()
                    return true
                }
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
        // Dipanggil di thread IO WebView: pengecualian di sini menutup paksa proses, jadi wajib ditangkap.
        return try {
            WebResourceResponse(mime, if (mime == "application/wasm") null else "utf-8", app.assets.open("kaspa/$name"))
        } catch (e: Exception) {
            fail("File SDK Kaspa ($name) tidak ada di aplikasi. Build ulang aplikasi dari GitHub (AI Studio: Pull → Build).")
            WebResourceResponse("text/plain", "utf-8", 404, "Not Found", emptyMap(), ByteArrayInputStream(ByteArray(0)))
        }
    }

    private fun fail(message: String) {
        if (failure != null) return
        failure = message
        ready.completeExceptionally(KaspaException(message))
        pending.values.forEach { it.completeExceptionally(KaspaException(message)) }
        pending.clear()
    }

    private fun onMessage(data: String?, origin: Uri, isMainFrame: Boolean, proxy: JavaScriptReplyProxy) {
        if (!isMainFrame || origin.host != HOST || data == null) return
        val o = try { JSONObject(data) } catch (_: Exception) { return }
        when (o.optString("type")) {
            "stage" -> stage = o.optString("stage")
            "ready" -> { stage = "ready"; reply = proxy; ready.complete(o.optString("version")) }
            "fatal" -> ready.completeExceptionally(KaspaException("SDK Kaspa gagal dimuat: " + o.optString("error")))
            else -> pending.remove(o.optString("id"))?.complete(o)
        }
    }

    /** Versi SDK resmi yang termuat (mis. "2.1.0"). */
    suspend fun version(): String = awaitReady()

    private suspend fun awaitReady(): String = try {
        withTimeout(40_000) { ready.await() }
    } catch (_: TimeoutCancellationException) {
        val where = when (stage) {
            null -> "halaman SDK tidak terbuka di WebView"
            "page" -> "memuat file SDK (kaspa.js)"
            "module" -> "menyiapkan SDK"
            "wasm" -> "mengompilasi WASM (HP lambat / memori kurang)"
            else -> stage
        }
        throw KaspaException("SDK Kaspa tidak merespons (tahap terakhir: $where). Perbarui \"Android System WebView\" dan Chrome di Play Store, lalu coba lagi.")
    }

    /** Memanggil metode di bridge SDK; mengembalikan objek `data`. */
    suspend fun call(method: String, args: JSONObject, timeoutMs: Long = 60_000): JSONObject {
        if (destroyed) throw KaspaException(failure ?: "SDK Kaspa sudah ditutup. Buka ulang DeFi Wallet.")
        awaitReady()
        val id = UUID.randomUUID().toString()
        val result = CompletableDeferred<JSONObject>()
        pending[id] = result
        val msg = JSONObject().put("id", id).put("method", method).put("args", args).toString()
        withContext(Dispatchers.Main) {
            if (destroyed) throw KaspaException(failure ?: "SDK Kaspa sudah ditutup")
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

    /** Aman dipanggil berkali-kali; melepas WebView dari tampilan sebelum dihancurkan. */
    fun destroy() {
        if (destroyed) return
        destroyed = true
        pending.values.forEach { it.completeExceptionally(KaspaException(failure ?: "Dibatalkan")) }
        pending.clear()
        if (!ready.isCompleted) ready.completeExceptionally(KaspaException(failure ?: "Dibatalkan"))
        runCatching {
            (webView.parent as? android.view.ViewGroup)?.removeView(webView)
            webView.stopLoading()
            webView.destroy()
        }
        runCatching { onDestroyed?.invoke() }
    }

    val isDestroyed: Boolean get() = destroyed

    companion object {
        private const val HOST = "appassets.androidplatform.net"
        private const val CHANNEL = "DrackKaspa"
        private val FILES = setOf("bridge.html", "boot.js", "bridge.js", "bridge-core.js", "kaspa.js", "kaspa_bg.wasm")

        fun friendly(e: String): String = when {
            e.contains("Insufficient funds", true) -> "Saldo KAS tidak cukup untuk nominal + biaya jaringan."
            e.contains("partially signed", true) -> "Transaksi tidak lengkap ditandatangani. Dibatalkan demi keamanan."
            e.contains("storage mass", true) || e.contains("mass", true) && e.contains("exceed", true) -> "Nominal terlalu kecil untuk aturan jaringan Kaspa (storage mass). Naikkan nominal."
            else -> e.ifBlank { "Kesalahan SDK Kaspa" }
        }
    }
}

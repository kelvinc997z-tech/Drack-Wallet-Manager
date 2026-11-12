package com.example.moneymanager.defi


import com.example.moneymanager.tr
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
        val missing = FILES.filter { it != WASM }.firstOrNull { name -> runCatching { app.assets.open("kaspa/$name").close() }.isFailure }
            ?: WASM.takeIf { !wasmAvailable(app) }
        if (missing != null) {
            fail(tr("File SDK Kaspa ({0}) tidak ada di aplikasi. Build ulang aplikasi dari GitHub (AI Studio: Pull → Build).", missing))
        } else if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            ready.completeExceptionally(KaspaException(tr("Perbarui \"Android System WebView\" di Play Store untuk memakai Kaspa.")))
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
                    fail(tr("Memori HP tidak cukup untuk memuat SDK Kaspa. Tutup aplikasi lain lalu coba lagi."))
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
            val stream = if (name == WASM) ByteArrayInputStream(wasmBytes(app)) else app.assets.open("kaspa/$name")
            WebResourceResponse(mime, if (mime == "application/wasm") null else "utf-8", stream)
        } catch (e: KaspaException) {
            fail(e.message ?: tr("File SDK Kaspa rusak."))
            WebResourceResponse("text/plain", "utf-8", 500, "Corrupt", emptyMap(), ByteArrayInputStream(ByteArray(0)))
        } catch (e: Exception) {
            fail(tr("File SDK Kaspa ({0}) tidak ada di aplikasi. Build ulang aplikasi dari GitHub (AI Studio: Pull → Build).", name))
            WebResourceResponse("text/plain", "utf-8", 404, tr("Not Found"), emptyMap(), ByteArrayInputStream(ByteArray(0)))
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
            "fatal" -> ready.completeExceptionally(KaspaException(tr("SDK Kaspa gagal dimuat: ") + o.optString("error")))
            else -> pending.remove(o.optString("id"))?.complete(o)
        }
    }

    /** Versi SDK resmi yang termuat (mis. "2.1.0"). */
    suspend fun version(): String = awaitReady()

    private suspend fun awaitReady(): String = try {
        withTimeout(40_000) { ready.await() }
    } catch (_: TimeoutCancellationException) {
        val where = when (stage) {
            null -> tr("halaman SDK tidak terbuka di WebView")
            "page" -> "memuat file SDK (kaspa.js)"
            "module" -> "menyiapkan SDK"
            "wasm" -> "mengompilasi WASM (HP lambat / memori kurang)"
            else -> stage
        }
        throw KaspaException(tr("SDK Kaspa tidak merespons (tahap terakhir: {0}). Perbarui \"Android System WebView\" dan Chrome di Play Store, lalu coba lagi.", where))
    }

    /** Memanggil metode di bridge SDK; mengembalikan objek `data`. */
    suspend fun call(method: String, args: JSONObject, timeoutMs: Long = 60_000): JSONObject {
        if (destroyed) throw KaspaException(failure ?: tr("SDK Kaspa sudah ditutup. Buka ulang DeFi Wallet."))
        awaitReady()
        val id = UUID.randomUUID().toString()
        val result = CompletableDeferred<JSONObject>()
        pending[id] = result
        val msg = JSONObject().put("id", id).put("method", method).put("args", args).toString()
        withContext(Dispatchers.Main) {
            if (destroyed) throw KaspaException(failure ?: tr("SDK Kaspa sudah ditutup"))
            (reply ?: throw KaspaException(tr("SDK Kaspa belum siap"))).postMessage(msg)
        }
        val res = try {
            withTimeout(timeoutMs) { result.await() }
        } catch (_: TimeoutCancellationException) {
            pending.remove(id)
            throw KaspaException(tr("SDK Kaspa terlalu lama merespons"))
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
        private const val WASM = "kaspa_bg.wasm"
        private val FILES = setOf("bridge.html", "boot.js", "bridge.js", "bridge-core.js", "kaspa.js", WASM)

        /** SHA-256 kaspa_bg.wasm resmi (rusty-kaspa v2.1.0, wasm32-core) — lihat assets/kaspa/BUILD-INFO.md. */
        private const val WASM_SHA256 = "d6045d94969fb5c7d90a77e185d89ed6b73896ea7e5f4ff078ddeb88bfc0fac9"
        private const val WASM_PART = "kaspa/kaspa_wasm_part%02d.txt"
        @Volatile private var wasmCache: ByteArray? = null

        private fun assetExists(c: Context, path: String) = runCatching { c.assets.open(path).close() }.isSuccess

        private fun wasmAvailable(c: Context) = assetExists(c, "kaspa/$WASM") || assetExists(c, String.format(java.util.Locale.US, WASM_PART, 0))

        /**
         * Isi kaspa_bg.wasm. Disimpan sebagai potongan teks (gzip + base64, < 1 MB per file) karena GitHub Sync
         * AI Studio tidak membawa file biner besar; disatukan di sini lalu SHA-256-nya WAJIB sama dengan build resmi.
         * Bila APK berisi file biner aslinya, file itu yang dipakai (juga diverifikasi).
         */
        @Synchronized
        private fun wasmBytes(c: Context): ByteArray {
            wasmCache?.let { return it }
            val bytes = if (assetExists(c, "kaspa/$WASM")) {
                c.assets.open("kaspa/$WASM").use { it.readBytes() }
            } else {
                // Setiap potongan berisi kelipatan 4 karakter base64, jadi bisa didekode satu per satu (hemat memori)
                val gz = java.io.ByteArrayOutputStream(5 * 1024 * 1024)
                var i = 0
                while (true) {
                    val path = String.format(java.util.Locale.US, WASM_PART, i)
                    if (!assetExists(c, path)) break
                    val part = c.assets.open(path).use { it.readBytes() }
                    gz.write(android.util.Base64.decode(part, android.util.Base64.NO_WRAP))
                    i++
                }
                if (i == 0) throw KaspaException(tr("File SDK Kaspa ({0}) tidak ada di aplikasi.", WASM))
                java.util.zip.GZIPInputStream(ByteArrayInputStream(gz.toByteArray())).use { it.readBytes() }
            }
            val digest = java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
            if (digest != WASM_SHA256) throw KaspaException(tr("File SDK Kaspa tidak cocok dengan SDK resmi (checksum). Build ulang aplikasi dari GitHub."))
            wasmCache = bytes
            return bytes
        }

        fun friendly(e: String): String = when {
            e.contains("Insufficient funds", true) -> tr("Saldo KAS tidak cukup untuk nominal + biaya jaringan.")
            e.contains("partially signed", true) -> tr("Transaksi tidak lengkap ditandatangani. Dibatalkan demi keamanan.")
            e.contains("storage mass", true) || e.contains("mass", true) && e.contains("exceed", true) -> tr("Nominal terlalu kecil untuk aturan jaringan Kaspa (storage mass). Naikkan nominal.")
            else -> e.ifBlank { tr("Kesalahan SDK Kaspa") }
        }
    }
}

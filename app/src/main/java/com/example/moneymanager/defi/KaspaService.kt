package com.example.moneymanager.defi


import com.example.moneymanager.tr
import android.app.Service
import android.app.Presentation
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.view.ViewGroup
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import android.webkit.WebView
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Menjalankan SDK resmi Kaspa di **proses Android terpisah** (`:kaspa`, lihat AndroidManifest).
 *
 * WASM SDK berukuran ~12,5 MB dan butuh banyak memori saat dikompilasi. Di sebagian HP, kehabisan
 * memori di WebView mematikan seluruh proses tanpa laporan crash. Dengan proses terpisah, yang mati
 * hanya proses `:kaspa`; aplikasi utama tetap berjalan dan menampilkan pesan.
 *
 * Service tidak diekspor (hanya aplikasi ini yang bisa terhubung).
 */
class KaspaService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var engine: KaspaEngine? = null

    // Jendela tersembunyi untuk WebView: layar virtual pribadi milik aplikasi (tanpa izin tambahan).
    // WebView yang tidak pernah terpasang ke jendela bisa tidak dijalankan oleh sebagian HP.
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var host: Presentation? = null

    private fun hostWindow(): Presentation? {
        host?.let { return it }
        return try {
            val r = ImageReader.newInstance(HOST_W, HOST_H, PixelFormat.RGBA_8888, 2)
            val dm = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val vd = dm.createVirtualDisplay("drack-kaspa", HOST_W, HOST_H, HOST_DPI, r.surface, 0)
            val p = Presentation(this, vd.display)
            p.show()
            reader = r; display = vd; host = p
            p
        } catch (e: Exception) {
            android.util.Log.w("KaspaService", tr("Layar virtual tidak tersedia, WebView berjalan tanpa jendela"), e)
            releaseHost()
            null
        }
    }

    private fun releaseHost() {
        runCatching { host?.dismiss() }
        runCatching { display?.release() }
        runCatching { reader?.close() }
        host = null; display = null; reader = null
    }

    private fun engine(): KaspaEngine {
        engine?.takeIf { !it.isDestroyed }?.let { return it }
        val window = hostWindow()
        val e = KaspaEngine(window?.context ?: this)
        if (window != null) {
            runCatching {
                window.setContentView(e.webView, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            }.onFailure { android.util.Log.w("KaspaService", tr("Gagal memasang WebView ke layar virtual"), it) }
        }
        engine = e
        return e
    }

    private val messenger by lazy { Messenger(Handler(Looper.getMainLooper()) { msg -> handle(msg); true }) }

    override fun onCreate() {
        super.onCreate()
        // WebView di lebih dari satu proses wajib memakai direktori data berbeda (Android 9+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) runCatching { WebView.setDataDirectorySuffix("kaspa") }
    }

    override fun onBind(intent: Intent?): IBinder = messenger.binder

    private fun handle(msg: Message) {
        if (msg.what != MSG_CALL) return
        val replyTo = msg.replyTo ?: return
        val data = msg.data ?: return
        val id = data.getString(K_ID) ?: return
        val method = data.getString(K_METHOD) ?: return
        val args = data.getString(K_ARGS) ?: "{}"
        val timeout = data.getLong(K_TIMEOUT, 60_000L)
        // Hapus seed phrase dari Bundle secepatnya
        data.clear()
        scope.launch {
            val out = Bundle().apply { putString(K_ID, id) }
            try {
                val eng = engine()
                val result = if (method == METHOD_VERSION) JSONObject().put("version", eng.version())
                else eng.call(method, JSONObject(args), timeout)
                out.putBoolean(K_OK, true)
                out.putString(K_DATA, result.toString())
            } catch (e: Exception) {
                out.putBoolean(K_OK, false)
                out.putString(K_ERROR, e.message ?: tr("Kesalahan SDK Kaspa"))
            }
            try { replyTo.send(Message.obtain(null, MSG_RESULT).apply { this.data = out }) } catch (_: RemoteException) { }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        engine?.destroy()
        engine = null
        releaseHost()
        super.onDestroy()
        // Proses ini hanya untuk SDK Kaspa: bebaskan memorinya sepenuhnya
        android.os.Process.killProcess(android.os.Process.myPid())
    }

    companion object {
        const val MSG_CALL = 1
        const val MSG_RESULT = 2
        const val K_ID = "id"
        const val K_METHOD = "method"
        const val K_ARGS = "args"
        const val K_TIMEOUT = "timeout"
        const val K_OK = "ok"
        const val K_DATA = "data"
        const val K_ERROR = "error"
        const val METHOD_VERSION = "__version"
        private const val HOST_W = 360
        private const val HOST_H = 640
        private const val HOST_DPI = 160
    }
}

/**
 * Dipakai aplikasi utama untuk memanggil SDK Kaspa di proses `:kaspa`.
 * API sama dengan [KaspaEngine]: [version], [call], [destroy].
 */
class KaspaClient(context: Context, private val onDestroyed: (() -> Unit)? = null) {
    private val app = context.applicationContext
    private val pending = ConcurrentHashMap<String, CompletableDeferred<Bundle>>()
    private val connected = CompletableDeferred<Messenger>()
    @Volatile private var destroyed = false
    @Volatile private var bound = false

    private val incoming = Messenger(Handler(Looper.getMainLooper()) { msg ->
        if (msg.what == KaspaService.MSG_RESULT) {
            val b = msg.data
            b?.getString(KaspaService.K_ID)?.let { pending.remove(it)?.complete(b) }
        }
        true
    })

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service == null) return
            connected.complete(Messenger(service))
            // Bila proses :kaspa mati (mis. kehabisan memori), aplikasi utama tetap hidup
            runCatching { service.linkToDeath({ processDied() }, 0) }
        }
        override fun onServiceDisconnected(name: ComponentName?) = processDied()
        override fun onBindingDied(name: ComponentName?) = processDied()
        override fun onNullBinding(name: ComponentName?) = processDied()
    }

    init {
        bound = try {
            app.bindService(Intent(app, KaspaService::class.java), connection, Context.BIND_AUTO_CREATE)
        } catch (_: Exception) { false }
        if (!bound) connected.completeExceptionally(KaspaException(tr("SDK Kaspa tidak dapat dijalankan di HP ini.")))
    }

    private fun processDied() {
        if (destroyed) return
        val e = KaspaException(DIED_MESSAGE)
        pending.values.forEach { it.completeExceptionally(e) }
        pending.clear()
        if (!connected.isCompleted) connected.completeExceptionally(e)
        destroy()
    }

    val isDestroyed: Boolean get() = destroyed

    suspend fun version(): String = request(KaspaService.METHOD_VERSION, JSONObject(), 45_000).optString("version")

    suspend fun call(method: String, args: JSONObject, timeoutMs: Long = 60_000): JSONObject = request(method, args, timeoutMs)

    private suspend fun request(method: String, args: JSONObject, timeoutMs: Long): JSONObject {
        if (destroyed) throw KaspaException(tr("SDK Kaspa sudah ditutup. Coba lagi."))
        val target = try {
            withTimeout(20_000) { connected.await() }
        } catch (_: TimeoutCancellationException) {
            throw KaspaException(tr("SDK Kaspa tidak merespons. Coba lagi."))
        }
        val id = UUID.randomUUID().toString()
        val result = CompletableDeferred<Bundle>()
        pending[id] = result
        val msg = Message.obtain(null, KaspaService.MSG_CALL).apply {
            data = Bundle().apply {
                putString(KaspaService.K_ID, id)
                putString(KaspaService.K_METHOD, method)
                putString(KaspaService.K_ARGS, args.toString())
                putLong(KaspaService.K_TIMEOUT, timeoutMs)
            }
            replyTo = incoming
        }
        withContext(Dispatchers.Main) {
            try { target.send(msg) } catch (_: RemoteException) { pending.remove(id); throw KaspaException(DIED_MESSAGE) }
        }
        // Memuat SDK (~30 dtk di HP lambat) + waktu metode
        val res = try {
            withTimeout(timeoutMs + 15_000) { result.await() }
        } catch (_: TimeoutCancellationException) {
            pending.remove(id)
            throw KaspaException(tr("SDK Kaspa terlalu lama merespons"))
        }
        if (!res.getBoolean(KaspaService.K_OK)) throw KaspaException(res.getString(KaspaService.K_ERROR) ?: tr("Kesalahan SDK Kaspa"))
        return JSONObject(res.getString(KaspaService.K_DATA) ?: "{}")
    }

    /** Memutus sambungan; proses :kaspa ikut berhenti dan memorinya dibebaskan. */
    fun destroy() {
        if (destroyed) return
        destroyed = true
        val e = KaspaException("Dibatalkan")
        pending.values.forEach { it.completeExceptionally(e) }
        pending.clear()
        if (!connected.isCompleted) connected.completeExceptionally(e)
        if (bound) runCatching { app.unbindService(connection) }
        bound = false
        runCatching { onDestroyed?.invoke() }
    }

    companion object {
        val DIED_MESSAGE: String get() = tr("SDK Kaspa berhenti karena memori HP tidak cukup. Tutup aplikasi lain lalu coba lagi (aplikasi tetap aman, hanya proses Kaspa yang dihentikan).")
    }
}

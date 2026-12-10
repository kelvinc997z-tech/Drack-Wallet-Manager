package com.example.moneymanager

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * Pilihan pengguna untuk "Tawaran catat dari notifikasi": saklar utama (MATI bawaan), aplikasi bawaan yang dimatikan,
 * aplikasi tambahan, dan riwayat kunci anti-duplikat (paket|nominal|menit, tanpa teks notifikasi).
 * Semuanya hanya di perangkat ini (SharedPreferences), tidak disinkronkan ke server.
 */
object NotifPrefs {
    private const val FILE = "drack_notif_capture"
    private val PKG_OK = Regex("[A-Za-z0-9._]{1,200}")
    private var sp: SharedPreferences? = null

    var enabled by mutableStateOf(false); private set
    /** Aplikasi dari daftar bawaan yang dimatikan pengguna. */
    var disabledDefaults by mutableStateOf<Set<String>>(emptySet()); private set
    /** Aplikasi di luar daftar bawaan yang ditambahkan pengguna. */
    var extras by mutableStateOf<Set<String>>(emptySet()); private set

    private fun readSet(p: SharedPreferences, key: String): Set<String> =
        (p.getString(key, "") ?: "").split(',').filter { PKG_OK.matches(it) }.toSet()

    @Synchronized
    fun init(ctx: Context) {
        if (sp != null) return
        val p = ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        enabled = p.getBoolean("enabled", false)
        disabledDefaults = readSet(p, "off")
        extras = readSet(p, "extra")
        sp = p
    }

    fun updateEnabled(v: Boolean) { enabled = v; sp?.edit()?.putBoolean("enabled", v)?.apply() }

    fun isMonitored(pkg: String): Boolean =
        pkg in extras || (NotifSources.find(pkg) != null && pkg !in disabledDefaults)

    fun setMonitored(pkg: String, on: Boolean) {
        if (!PKG_OK.matches(pkg)) return
        if (NotifSources.find(pkg) != null) {
            disabledDefaults = if (on) disabledDefaults - pkg else disabledDefaults + pkg
            sp?.edit()?.putString("off", disabledDefaults.joinToString(","))?.apply()
        } else {
            extras = if (on) extras + pkg else extras - pkg
            sp?.edit()?.putString("extra", extras.joinToString(","))?.apply()
        }
    }

    /**
     * Catat bahwa tawaran untuk (paket, nominal) dibuat sekarang. Mengembalikan false bila tawaran yang sama sudah
     * dibuat dalam [NotifDedupe.WINDOW_MINUTES] menit terakhir (juga setelah proses dimulai ulang).
     */
    @Synchronized
    fun claimOffer(pkg: String, amount: Long, now: Long = System.currentTimeMillis()): Boolean {
        val p = sp ?: return true
        val history = (p.getString("dedupe", "") ?: "").split(';').filter { it.isNotEmpty() }
        if (NotifDedupe.isRepeat(history, pkg, amount, now)) return false
        val next = NotifDedupe.record(history, BankNotificationParser.dedupeKey(pkg, amount, now), now)
        p.edit().putString("dedupe", next.joinToString(";")).apply()
        return true
    }
}

/**
 * Tawaran catat: notifikasi milik kita sendiri dengan tombol "Catat" dan "Abaikan". Mengetuk "Catat" membuka layar
 * Catat Transaksi yang sudah terisi; TIDAK ADA yang tersimpan sebelum pengguna menekan Simpan di formulir.
 */
object NotifOffer {
    // v2: saluran lama berprioritas biasa; prioritas tinggi baru berlaku bila saluran dibuat ulang (agar muncul melayang seperti pulau)
    const val CHANNEL = "notif_capture_offer_v2"
    const val ACTION_ACCEPT = "com.example.drack.notif.ACCEPT"
    const val ACTION_DISMISS = "com.example.drack.notif.DISMISS"
    private const val EXTRA_AMOUNT = "amount"
    private const val EXTRA_EXPENSE = "expense"
    private const val EXTRA_NOTE = "note"
    private const val EXTRA_PKG = "pkg"
    private const val EXTRA_LABEL = "label"
    const val EXTRA_NOTIF_ID = "notif_id"
    private const val OFFER_TIMEOUT_MS = 30L * 60_000L

    /** Isian awal layar Catat Transaksi. */
    data class Prefill(val amount: Long, val isExpense: Boolean, val note: String, val packageName: String, val sourceLabel: String)

    /** Tawaran yang diterima dari ketukan "Catat", menunggu ditangani layar utama (diisi oleh MainActivity). */
    var pending by mutableStateOf<Prefill?>(null)

    /**
     * Dipanggil MainActivity untuk setiap Intent masuk. Intent ini hanya mengisi formulir (tidak menyimpan apa pun),
     * jadi nominal dan catatan tetap divalidasi walau Activity bisa dibuka aplikasi lain.
     */
    fun handleIntent(context: Context, incoming: Intent?) {
        val intent = incoming ?: return
        if (intent.action != ACTION_ACCEPT) return
        // Dibuka ulang dari daftar aplikasi terbaru: Android mengirim ulang Intent lama, jangan dipakai lagi.
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) { intent.action = null; return }
        val amount = intent.getLongExtra(EXTRA_AMOUNT, 0L)
        if (amount < 1L || amount > BankNotificationParser.MAX_AMOUNT) return
        val id = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
        if (id != 0) NotificationManagerCompat.from(context).cancel(id)
        intent.action = null // konsumsi sekali: Intent yang sama tidak bisa memicu pengisian kedua
        pending = Prefill(
            amount = amount,
            isExpense = intent.getBooleanExtra(EXTRA_EXPENSE, true),
            note = intent.getStringExtra(EXTRA_NOTE).orEmpty().take(100),
            packageName = intent.getStringExtra(EXTRA_PKG).orEmpty().take(200),
            sourceLabel = intent.getStringExtra(EXTRA_LABEL).orEmpty().take(100)
        )
    }

    private fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val ch = NotificationChannel(CHANNEL, tr("Tawaran catat dari notifikasi"), NotificationManager.IMPORTANCE_HIGH)
        ch.description = tr("Menawarkan mencatat transaksi dari notifikasi bank dan e-wallet. Tidak ada yang tersimpan sebelum Anda menekan Simpan.")
        nm.createNotificationChannel(ch)
    }

    /** Kembali true bila tawaran diposting; false bila izin notifikasi ditolak (fitur tetap aman, hanya diam). */
    fun post(ctx: Context, d: NotifDraft, pkg: String, now: Long = System.currentTimeMillis()): Boolean {
        val nm = NotificationManagerCompat.from(ctx)
        if (!nm.areNotificationsEnabled()) return false
        I18n.init(ctx)
        ensureChannel(ctx)
        val id = 6000 + (BankNotificationParser.dedupeKey(pkg, d.amount, now).hashCode() and 0xFFFF)

        // Intent eksplisit ke Activity sendiri + PendingIntent immutable; isinya hanya draf yang sudah diurai
        val open = Intent(ctx, com.example.MainActivity::class.java).apply {
            action = ACTION_ACCEPT
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_AMOUNT, d.amount)
            putExtra(EXTRA_EXPENSE, d.isExpense)
            putExtra(EXTRA_NOTE, d.note)
            putExtra(EXTRA_PKG, pkg)
            putExtra(EXTRA_LABEL, d.sourceLabel)
            putExtra(EXTRA_NOTIF_ID, id)
        }
        val accept = PendingIntent.getActivity(ctx, id, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val dismissIntent = Intent(ctx, NotifOfferDismissReceiver::class.java).apply {
            action = ACTION_DISMISS
            putExtra(EXTRA_NOTIF_ID, id)
        }
        val dismiss = PendingIntent.getBroadcast(ctx, id + 100_000, dismissIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val title = if (d.isExpense) tr("Catat {0}?", Money.idr(d.amount)) else tr("Catat pemasukan {0}?", Money.idr(d.amount))
        val body = if (d.note.isBlank()) d.sourceLabel else d.note + " · " + d.sourceLabel
        val n = com.example.notification.IslandNotif.builder(
            ctx, CHANNEL, title, body,
            if (d.isExpense) com.example.notification.IslandNotif.Accent.BLUE else com.example.notification.IslandNotif.Accent.GREEN,
            accept,
            listOf(
                com.example.notification.IslandNotif.Action(tr("Abaikan"), dismiss),
                com.example.notification.IslandNotif.Action(tr("Catat"), accept, primary = true)
            )
        )
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(OFFER_TIMEOUT_MS)
            // Nominal tidak tampil di layar kunci
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        return try { nm.notify(id, n); true } catch (e: SecurityException) { false }
    }
}

/** Tombol "Abaikan" pada tawaran: hanya menutup notifikasinya. Tidak diekspor. */
class NotifOfferDismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != NotifOffer.ACTION_DISMISS) return
        val id = intent.getIntExtra(NotifOffer.EXTRA_NOTIF_ID, 0)
        if (id != 0) NotificationManagerCompat.from(context).cancel(id)
    }
}

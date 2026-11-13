package com.example.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.data.model.CycleNotice
import com.example.data.model.CycleNoticeKind
import com.example.data.model.CycleNotify
import com.example.data.model.CycleShare
import com.example.data.repository.CoupleRepository
import com.example.data.repository.CycleRepository
import com.example.moneymanager.Supa
import com.example.moneymanager.tr
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDateTime

/**
 * Pengingat lokal di perangkat PASANGAN, hanya dari ringkasan `cycle_share` (tanpa data harian).
 * Opt-in per perangkat (bawaan mati). Tanpa push server: alarm tak-presisi sekitar tiap 6 jam,
 * jadi pengingat bisa terlambat beberapa jam. Tanpa Log.*: nilai kesehatan tidak dicatat.
 */
object CycleNotifier {
    const val CHANNEL_ID = "channel_cycle_partner"
    private const val PREFS = "cycle_notify_prefs"
    private const val K_ENABLED = "enabled"
    private const val K_COUPLE = "couple_id"
    private const val K_PARTNER = "partner_uid"
    private const val K_ME = "my_uid"
    private const val K_SENT = "sent"
    private const val REQUEST_CODE = 7301
    private const val INTERVAL_MS = 6 * 60 * 60 * 1000L
    private const val NOTIFICATION_ID = 7300

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(c: Context) = prefs(c).getBoolean(K_ENABLED, false)

    /** Nyalakan/matikan di perangkat ini. Mematikan juga membatalkan alarm dan melupakan catatan terkirim. */
    fun setEnabled(c: Context, on: Boolean, coupleId: String? = null, partnerUid: String? = null, myUid: String? = null) {
        val e = prefs(c).edit().putBoolean(K_ENABLED, on)
        if (on) e.putString(K_COUPLE, coupleId).putString(K_PARTNER, partnerUid).putString(K_ME, myUid)
        else e.remove(K_COUPLE).remove(K_PARTNER).remove(K_ME).remove(K_SENT)
        e.apply()
        if (on) schedule(c) else cancel(c)
    }

    private fun pending(c: Context): PendingIntent = PendingIntent.getBroadcast(
        c, REQUEST_CODE, Intent(c, CycleNotifyReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** Alarm tak-presisi berulang (tanpa izin alarm tepat). Aman dipanggil ulang: menggantikan yang lama. */
    fun schedule(c: Context) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { am.setInexactRepeating(AlarmManager.RTC, System.currentTimeMillis() + INTERVAL_MS / 6, INTERVAL_MS, pending(c)) }
    }

    fun cancel(c: Context) {
        (c.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.cancel(pending(c))
    }

    /** Dipanggil saat boot/aplikasi dibuka: pasang ulang alarm bila pengguna sudah menyalakan. */
    fun rearmIfEnabled(c: Context) { if (isEnabled(c)) schedule(c) }

    private fun ensureChannel(c: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val ch = NotificationChannel(CHANNEL_ID, tr("Siklus pasangan"), NotificationManager.IMPORTANCE_DEFAULT).apply {
            lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
        }
        (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
    }

    private fun message(k: CycleNoticeKind) = when (k) {
        CycleNoticeKind.PRE2 -> tr("Pasangan diperkirakan mulai haid 2 hari lagi.")
        CycleNoticeKind.TODAY -> tr("Hari ini perkiraan hari pertama haid pasangan.")
        CycleNoticeKind.STARTED -> tr("Pasangan baru mulai haid.")
    }

    private fun post(c: Context, n: CycleNotice) {
        val open = PendingIntent.getActivity(
            c, REQUEST_CODE, Intent(c, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // Layar kunci hanya melihat versi publik tanpa kata terkait kesehatan
        val public = NotificationCompat.Builder(c, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(tr("Pesan dari DRACK Wallet"))
            .build()
        val text = message(n.kind)
        val notif = NotificationCompat.Builder(c, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(tr("Siklus pasangan"))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(public)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(c).notify(NOTIFICATION_ID + n.kind.ordinal, notif) }
    }

    /**
     * Satu putaran: ambil ringkasan lewat [provider], hitung kejadian jatuh tempo, tampilkan, catat kuncinya.
     * Tidak melakukan apa pun bila dimatikan, tak ada ringkasan, atau notifikasi tidak diizinkan. Mengembalikan jumlah terkirim.
     */
    suspend fun tick(
        c: Context,
        now: LocalDateTime = LocalDateTime.now(),
        zone: java.time.ZoneId = java.time.ZoneId.systemDefault(),
        provider: suspend () -> CycleShare? = { fetchPartnerShare(c) },
    ): Int {
        if (!isEnabled(c)) return 0
        if (!NotificationManagerCompat.from(c).areNotificationsEnabled()) return 0
        val share = runCatching { provider() }.getOrNull() ?: return 0
        val p = prefs(c)
        val sent = p.getStringSet(K_SENT, emptySet()).orEmpty().toSet()
        val due = CycleNotify.due(share, now, sent, zone)
        if (due.isEmpty()) return 0
        ensureChannel(c)
        due.forEach { post(c, it) }
        p.edit().putStringSet(K_SENT, (sent + due.map { it.key }).toList().takeLast(40).toSet()).apply()
        return due.size
    }

    /** Ambil ringkasan pasangan dengan sesi tersimpan; null bila tak ada sesi, akun berbeda, atau gagal. */
    suspend fun fetchPartnerShare(c: Context): CycleShare? {
        val p = prefs(c)
        val cid = p.getString(K_COUPLE, null) ?: return null
        val partner = p.getString(K_PARTNER, null) ?: return null
        val me = p.getString(K_ME, null) ?: return null
        val ready = withTimeoutOrNull(15_000L) { runCatching { Supa.client.auth.awaitInitialization() }.isSuccess } ?: false
        if (!ready || Supa.currentUser()?.uid != me) return null
        return CycleRepository(CoupleRepository(c)).fetchPartnerShare(cid, partner).getOrNull()
    }
}

/** Tick alarm: jalan di latar lewat goAsync; galat apa pun diabaikan (tanpa percobaan ulang beruntun). */
class CycleNotifyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { CycleNotifier.tick(app) } catch (_: Throwable) { } finally { pending.finish() }
        }
    }
}

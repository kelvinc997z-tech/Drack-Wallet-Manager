package com.example.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.data.model.CoupleTask
import com.example.MainActivity
import org.json.JSONArray
import org.json.JSONObject

/**
 * Notifikasi Ruang Pasangan tanpa server: pesan baru (saat aplikasi masih berjalan) dan alarm pengingat tugas.
 * Alarm dipasang dari daftar tugas yang terakhir dimuat dan disimpan lokal supaya bisa dipasang ulang saat HP menyala.
 * shortcut: alarm hanya terpasang untuk tugas yang sudah sempat dimuat HP ini; push dari server belum ada.
 */
object CoupleNotifier {
    private const val TAG = "CoupleNotifier"
    const val CHAT_CHANNEL = "channel_couple_chat"
    const val TASK_CHANNEL = "channel_couple_tasks"
    private const val PREFS = "couple_task_alarms"
    private const val KEY = "alarms"
    const val EXTRA_ID = "task_id"
    const val EXTRA_TITLE = "task_title"
    const val EXTRA_DUE = "task_due"

    private data class Alarm(val id: String, val at: Long, val title: String, val due: Long)

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CHAT_CHANNEL, "Obrolan pasangan", NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(NotificationChannel(TASK_CHANNEL, "Tugas pasangan", NotificationManager.IMPORTANCE_HIGH))
    }

    private fun openApp(context: Context, code: Int): PendingIntent = PendingIntent.getActivity(
        context, code, Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun post(context: Context, notifId: Int, channel: String, title: String, text: String) {
        ensureChannels(context)
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title).setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openApp(context, notifId)).setAutoCancel(true).build()
        try { NotificationManagerCompat.from(context).notify(notifId, n) }
        catch (e: SecurityException) { Log.w(TAG, "POST_NOTIFICATIONS belum diizinkan", e) }
    }

    /** Satu notifikasi per pengirim; pesan baru menimpa yang lama. */
    fun notifyMessage(context: Context, sender: String, body: String) =
        post(context, 3000 + (sender.hashCode() and 0xFF), CHAT_CHANNEL, sender.ifBlank { "Pasangan" }, body.take(300))

    fun notifyTask(context: Context, id: String, title: String, due: Long) {
        val whenText = if (due > 0) java.text.SimpleDateFormat("dd MMM, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(due)) else ""
        post(context, 4000 + (id.hashCode() and 0xFFFF), TASK_CHANNEL, "⏰ $title", if (whenText.isBlank()) "Tugas pasangan" else "Jatuh tempo $whenText")
    }

    private fun pending(context: Context, a: Alarm): PendingIntent = PendingIntent.getBroadcast(
        context, a.id.hashCode(),
        Intent(context, CoupleTaskReceiver::class.java).putExtra(EXTRA_ID, a.id).putExtra(EXTRA_TITLE, a.title).putExtra(EXTRA_DUE, a.due),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun load(context: Context): List<Alarm> = runCatching {
        val arr = JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]"))
        (0 until arr.length()).map { arr.getJSONObject(it) }.map { Alarm(it.getString("id"), it.getLong("at"), it.getString("title"), it.optLong("due")) }
    }.getOrDefault(emptyList())

    private fun save(context: Context, alarms: List<Alarm>) {
        val arr = JSONArray()
        alarms.forEach { arr.put(JSONObject().put("id", it.id).put("at", it.at).put("title", it.title).put("due", it.due)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    private fun arm(context: Context, a: Alarm) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, a.at, pending(context, a)) }
        catch (e: Exception) { Log.e(TAG, "Gagal memasang alarm tugas ${a.id}", e) }
    }

    /** Pasang alarm untuk tugas saya yang belum selesai dan punya pengingat; batalkan alarm yang tidak berlaku lagi. */
    fun syncTaskAlarms(context: Context, tasks: List<CoupleTask>, myUid: String, now: Long = System.currentTimeMillis()) {
        val want = tasks.filter { !it.done && it.isMine(myUid) }
            .mapNotNull { t -> t.remindAt?.takeIf { it > now }?.let { Alarm(t.id, it, t.title, t.dueAt ?: 0L) } }
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val keep = want.map { it.id }.toSet()
        load(context).filter { it.id !in keep }.forEach { am?.cancel(pending(context, it)) }
        want.forEach { arm(context, it) }
        save(context, want)
    }

    /** Dipanggil saat HP menyala: alarm hilang saat mati, pasang lagi dari simpanan lokal. */
    fun rearmAll(context: Context, now: Long = System.currentTimeMillis()) {
        load(context).filter { it.at > now }.forEach { arm(context, it) }
    }

    fun cancelAll(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        load(context).forEach { am?.cancel(pending(context, it)) }
        save(context, emptyList())
    }
}

class CoupleTaskReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(CoupleNotifier.EXTRA_ID) ?: return
        CoupleNotifier.notifyTask(context, id, intent.getStringExtra(CoupleNotifier.EXTRA_TITLE).orEmpty(), intent.getLongExtra(CoupleNotifier.EXTRA_DUE, 0L))
    }
}

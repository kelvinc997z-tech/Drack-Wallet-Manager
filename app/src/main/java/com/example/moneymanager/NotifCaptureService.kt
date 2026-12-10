package com.example.moneymanager

import android.app.Notification
import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Pendengar notifikasi untuk "Tawaran catat dari notifikasi". Hanya aktif bila pengguna memberi akses notifikasi di
 * Pengaturan Android DAN menyalakan fitur di DRACK. Notifikasi dibaca di perangkat saja: tanpa jaringan, teks mentah
 * tidak disimpan dan tidak pernah dicatat ke log. Hanya draf hasil urai yang dipakai untuk tawaran.
 */
class NotifCaptureService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // Jangan pernah melempar dari sini, dan jangan mencatat isi notifikasi di log
        try { handle(sbn) } catch (e: Exception) { /* diabaikan, tanpa log */ }
    }

    private fun handle(sbn: StatusBarNotification?) {
        val n = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return
        val ctx = applicationContext
        NotifPrefs.init(ctx)
        if (!NotifPrefs.enabled || !NotifPrefs.isMonitored(pkg)) return

        val flags = n.flags
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) return

        val extras = n.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val short = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val big = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val text = if (big != null && big.length > (short?.length ?: 0)) big else short

        val parsed = BankNotificationParser.parse(pkg, title, text) ?: return
        val draft = if (NotifSources.find(pkg) == null) parsed.copy(sourceLabel = appLabel(pkg)) else parsed
        if (!NotifPrefs.claimOffer(pkg, draft.amount)) return
        // Aplikasi sedang tampil: tawarkan lewat pulau (kutipan pesan hanya di memori). Selain itu: notifikasi sistem.
        val quote = listOfNotNull(title, text).joinToString(" ").replace(Regex("\\s+"), " ").trim()
        if (!CaptureIslandCenter.offer(draft, pkg, quote)) NotifOffer.post(ctx, draft, pkg)
    }

    private fun appLabel(pkg: String): String = try {
        val info = packageManager.getApplicationInfo(pkg, 0)
        packageManager.getApplicationLabel(info).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        pkg
    }
}

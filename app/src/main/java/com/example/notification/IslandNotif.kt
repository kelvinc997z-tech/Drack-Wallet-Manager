package com.example.notification

import android.app.PendingIntent
import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.example.R

/**
 * Semua notifikasi sistem DRACK berbentuk "island": pil hitam dengan ikon bulat, judul, teks, dan (opsional) tombol.
 * Android tidak punya Dynamic Island, jadi bentuknya digambar lewat tampilan kustom; saluran dengan prioritas tinggi
 * membuatnya muncul melayang di atas layar (heads-up). Saat aplikasi tampil di layar, pencatat otomatis memakai pulau
 * di dalam aplikasi (CaptureIslandHost) dan bukan notifikasi ini.
 */
object IslandNotif {
    /** Warna lingkaran ikon. */
    enum class Accent(val argb: Int) {
        BLUE(Color.parseColor("#3B82F6")),
        GREEN(Color.parseColor("#34C759")),
        AMBER(Color.parseColor("#F5B921")),
        RED(Color.parseColor("#FF6B6B"))
    }

    data class Action(val label: String, val intent: PendingIntent, val primary: Boolean = false)

    /** Tampilan pil. [actions] maksimal dua: yang pertama non-utama (abu), yang kedua utama (biru). */
    fun views(ctx: Context, title: String, text: String, accent: Accent, actions: List<Action> = emptyList()): RemoteViews =
        RemoteViews(ctx.packageName, R.layout.notif_island).apply {
            setTextViewText(R.id.ni_title, title)
            setTextViewText(R.id.ni_text, text)
            setInt(R.id.ni_icon_bg, "setColorFilter", accent.argb)
            val sec = actions.firstOrNull { !it.primary }
            val pri = actions.firstOrNull { it.primary }
            bind(this, R.id.ni_btn_secondary, sec)
            bind(this, R.id.ni_btn_primary, pri)
        }

    private fun bind(v: RemoteViews, id: Int, a: Action?) {
        if (a == null) { v.setViewVisibility(id, View.GONE); return }
        v.setViewVisibility(id, View.VISIBLE)
        v.setTextViewText(id, a.label)
        v.setOnClickPendingIntent(id, a.intent)
    }

    /**
     * Pembangun dasar: tampilan pil untuk kecil dan besar, ikon kecil sistem, prioritas tinggi.
     * Judul dan teks biasa tetap diisi agar pembaca layar, layar kunci, dan Wear tetap punya isi.
     */
    fun builder(
        ctx: Context, channel: String, title: String, text: String, accent: Accent,
        contentIntent: PendingIntent?, actions: List<Action> = emptyList()
    ): NotificationCompat.Builder {
        val pill = views(ctx, title, text, accent, actions)
        return NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_island_logo)
            .setColor(accent.argb)
            .setContentTitle(title)
            .setContentText(text)
            .setCustomContentView(pill)
            .setCustomBigContentView(pill)
            .setCustomHeadsUpContentView(pill)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .apply { if (contentIntent != null) setContentIntent(contentIntent) }
            .setAutoCancel(true)
    }
}

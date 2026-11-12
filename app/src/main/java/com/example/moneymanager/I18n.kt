package com.example.moneymanager

import android.content.Context
import org.json.JSONObject

/**
 * Terjemahan sederhana, sama dengan web (web/src/i18n): teks Bahasa Indonesia di kode menjadi kunci,
 * kamus per bahasa ada di assets/i18n/{en,ms,zh}.json. Kunci yang belum diterjemahkan tampil dalam
 * Bahasa Indonesia. Variabel ditulis {0}, {1}: tr("Sisa {0} hari", n).
 */
object I18n {
    enum class Lang(val code: String, val label: String) {
        ID("id", "Bahasa Indonesia"), EN("en", "English"), MS("ms", "Bahasa Melayu"), ZH("zh", "简体中文");
        companion object { fun of(code: String?) = entries.firstOrNull { it.code == code } }
    }

    private const val PREFS = "drack_i18n"
    private const val KEY = "lang"

    @Volatile var lang: Lang = Lang.ID
        private set
    @Volatile private var dict: Map<String, String> = emptyMap()
    @Volatile private var loaded = false

    /** Dipanggil di MainActivity, widget, dan notifikasi sebelum teks pertama dibuat. Aman dipanggil berkali-kali. */
    fun init(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val app = context.applicationContext
            val saved = Lang.of(app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))
            apply(app, saved ?: detect())
            loaded = true
        }
    }

    /** Ganti bahasa; pemanggil lalu membuat ulang Activity agar semua layar memakai bahasa baru. */
    fun set(context: Context, l: Lang) {
        val app = context.applicationContext
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, l.code).apply()
        synchronized(this) { apply(app, l); loaded = true }
    }

    private fun detect(): Lang {
        val sys = java.util.Locale.getDefault()
        // Perangkat di Indonesia sering berbahasa Inggris; zona waktu WIB/WITA/WIT tetap memilih Bahasa Indonesia
        val tz = java.util.TimeZone.getDefault().id
        if (sys.language == "in" || sys.language == "id") return Lang.ID
        if (sys.language == "ms") return Lang.MS
        if (sys.language == "zh") return Lang.ZH
        if (tz in setOf("Asia/Jakarta", "Asia/Pontianak", "Asia/Makassar", "Asia/Jayapura")) return Lang.ID
        return Lang.EN
    }

    private fun apply(app: Context, l: Lang) {
        dict = if (l == Lang.ID) emptyMap() else runCatching {
            val json = JSONObject(app.assets.open("i18n/${l.code}.json").bufferedReader().use { it.readText() })
            buildMap(json.length()) { json.keys().forEach { k -> put(k, json.getString(k)) } }
        }.getOrDefault(emptyMap())
        lang = l
    }

    /** Locale untuk format tanggal & nama bulan. Angka Rupiah tetap memakai format Indonesia. */
    val locale: java.util.Locale
        get() = when (lang) {
            Lang.ID -> java.util.Locale("id", "ID")
            Lang.EN -> java.util.Locale.UK
            Lang.MS -> java.util.Locale("ms", "MY")
            Lang.ZH -> java.util.Locale.SIMPLIFIED_CHINESE
        }

    fun tr(s: String, vararg args: Any?): String {
        val r = dict[s] ?: s
        if (args.isEmpty()) return r
        var out = r
        args.forEachIndexed { i, a -> out = out.replace("{$i}", a.toString()) }
        return out
    }
}

/** Singkatan: tr("Simpan"). */
fun tr(s: String, vararg args: Any?): String = I18n.tr(s, *args)

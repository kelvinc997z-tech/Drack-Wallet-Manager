package com.example.moneymanager

import android.app.Application

/** Memuat bahasa pilihan sebelum layar, widget, notifikasi, atau proses Kaspa membuat teks apa pun. */
class DrackApp : Application() {
    override fun onCreate() {
        super.onCreate()
        I18n.init(this)
    }
}

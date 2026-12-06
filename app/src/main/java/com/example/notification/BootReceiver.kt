package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.moneymanager.AppDb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDb.build(context)
                    val reminders = db.dao().reminders().firstOrNull().orEmpty()
                    reminders.filter { it.isEnabled }.forEach {
                        ReminderScheduler.scheduleReminder(context, it)
                    }
                    CoupleNotifier.rearmAll(context)
                } catch (e: Exception) {
                    // Receiver ini baru terdaftar di manifest: kegagalan membaca database tidak boleh menjatuhkan proses saat boot
                    Log.e("BootReceiver", "Gagal memasang ulang pengingat", e)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}

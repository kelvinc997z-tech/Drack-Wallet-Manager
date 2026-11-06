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

class PaymentReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, 0L)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Tagihan Rutin"
        val amount = intent.getLongExtra(ReminderScheduler.EXTRA_AMOUNT, 0L)
        val frequency = intent.getStringExtra(ReminderScheduler.EXTRA_FREQUENCY) ?: "DAILY"

        Log.d("PaymentReminderReceiver", "Alarm fired for reminder: $title ($amount) - id: $reminderId")

        // 1. Dispatch the rich system notification
        ReminderScheduler.sendImmediateReminderNotification(
            context = context,
            title = title,
            amount = amount,
            frequency = frequency,
            reminderId = reminderId
        )

        // 2. Reschedule the next alarm iteration if reminder is still enabled in database
        if (reminderId > 0L) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDb.build(context)
                    val reminder = db.dao().reminders().firstOrNull()?.find { it.id == reminderId }
                    if (reminder != null && reminder.isEnabled) {
                        ReminderScheduler.scheduleReminder(context, reminder)
                    }
                } catch (e: Exception) {
                    Log.e("PaymentReminderReceiver", "Error re-scheduling alarm", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

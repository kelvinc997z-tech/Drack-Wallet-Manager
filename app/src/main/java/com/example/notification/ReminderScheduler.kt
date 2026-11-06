package com.example.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.moneymanager.PaymentReminderEntity
import com.example.moneymanager.rp
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_ID = "channel_bills_reminder"
    private const val TAG = "ReminderScheduler"

    const val EXTRA_REMINDER_ID = "EXTRA_REMINDER_ID"
    const val EXTRA_TITLE = "EXTRA_TITLE"
    const val EXTRA_AMOUNT = "EXTRA_AMOUNT"
    const val EXTRA_FREQUENCY = "EXTRA_FREQUENCY"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelName = "Pengingat Pembayaran & Tagihan"
            val channelDesc = "Notifikasi pengingat pembayaran pengeluaran rutin dan tagihan berkala"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, channelName, importance).apply {
                description = channelDesc
                enableLights(true)
                enableVibration(true)
            }
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun calculateNextTriggerTime(reminder: PaymentReminderEntity): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, reminder.timeHour)
            set(Calendar.MINUTE, reminder.timeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        when (reminder.frequency.uppercase()) {
            "DAILY" -> {
                if (target.before(now)) {
                    target.add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            "WEEKLY" -> {
                val calDay = when (reminder.dayOfWeek) {
                    1 -> Calendar.MONDAY
                    2 -> Calendar.TUESDAY
                    3 -> Calendar.WEDNESDAY
                    4 -> Calendar.THURSDAY
                    5 -> Calendar.FRIDAY
                    6 -> Calendar.SATURDAY
                    7 -> Calendar.SUNDAY
                    else -> Calendar.MONDAY
                }
                target.set(Calendar.DAY_OF_WEEK, calDay)
                if (target.before(now)) {
                    target.add(Calendar.WEEK_OF_YEAR, 1)
                }
            }
            "MONTHLY" -> {
                target.set(Calendar.DAY_OF_MONTH, reminder.dayOfMonth.coerceIn(1, 28))
                if (target.before(now)) {
                    target.add(Calendar.MONTH, 1)
                }
            }
            else -> {
                if (target.before(now)) {
                    target.add(Calendar.DAY_OF_YEAR, 1)
                }
            }
        }

        return target.timeInMillis
    }

    fun scheduleReminder(context: Context, reminder: PaymentReminderEntity) {
        if (!reminder.isEnabled) {
            cancelReminder(context, reminder.id)
            return
        }

        createNotificationChannel(context)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMillis = calculateNextTriggerTime(reminder)

        val intent = Intent(context, PaymentReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_TITLE, reminder.title)
            putExtra(EXTRA_AMOUNT, reminder.amount)
            putExtra(EXTRA_FREQUENCY, reminder.frequency)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminder.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
            Log.d(TAG, "Scheduled reminder '${reminder.title}' at millis: $triggerAtMillis")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule alarm for reminder ${reminder.id}", e)
        }
    }

    fun cancelReminder(context: Context, reminderId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PaymentReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        Log.d(TAG, "Cancelled reminder id: $reminderId")
    }

    fun sendImmediateReminderNotification(
        context: Context,
        title: String,
        amount: Long,
        frequency: String,
        reminderId: Long = System.currentTimeMillis() % 10000
    ) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("OPEN_TAB", 2) // open analytics or reminders
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val frequencyLabel = when (frequency.uppercase()) {
            "DAILY" -> "Pengingat Harian"
            "WEEKLY" -> "Pengingat Mingguan"
            "MONTHLY" -> "Pengingat Bulanan"
            else -> "Pengeluaran Rutin"
        }

        val notificationTitle = "⏰ Waktunya Bayar: $title"
        val contentText = "$frequencyLabel: Saatnya melakukan pembayaran sebesar ${amount.rp()}. Catat pengeluaran segera setelah pembayaran selesai."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(notificationTitle)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(2000 + reminderId.toInt(), notification)
            Log.d(TAG, "Notification dispatched successfully for $title")
        } catch (e: SecurityException) {
            Log.w(TAG, "POST_NOTIFICATIONS permission not granted", e)
        }
    }
}

package com.example.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.report.PdfReportGenerator

object BillNotificationHelper {

    const val CHANNEL_ID = "channel_bills_reminder"
    private const val NOTIFICATION_ID_BASE = 1001

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = context.getString(R.string.channel_bills_name)
            val descriptionText = context.getString(R.string.channel_bills_desc)
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                enableLights(true)
                enableVibration(true)
            }
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun sendBillReminder(
        context: Context,
        billId: Long,
        billTitle: String,
        amount: Double,
        dueDay: Int,
        isOverdue: Boolean = false
    ) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            billId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val amountStr = PdfReportGenerator.formatRupiah(amount)
        val title = if (isOverdue) {
            "⚠️ Tagihan Telat Bayar: $billTitle"
        } else {
            "⏰ Pengingat Tagihan: $billTitle"
        }

        val message = if (isOverdue) {
            "Tagihan $billTitle sebesar $amountStr telah melewati tanggal jatuh tempo ($dueDay). Segera lakukan pembayaran!"
        } else {
            "Tagihan $billTitle sebesar $amountStr jatuh tempo pada tanggal $dueDay. Yuk bayar sebelum terlambat!"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_BASE + billId.toInt(), notification)
        } catch (e: SecurityException) {
            // Handled if permission is denied
        }
    }

    fun sendTestNotification(context: Context) {
        sendBillReminder(
            context = context,
            billId = 999L,
            billTitle = "Listrik PLN & WiFi",
            amount = 735000.0,
            dueDay = 20,
            isOverdue = false
        )
    }
}

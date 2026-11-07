package com.example.moneymanager

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Widget layar utama DRACK Wallet: total kekayaan (rekening + kantong, sama dengan Beranda),
 * pemasukan & pengeluaran bulan ini, dan tombol cepat "Pemasukan" / "Pengeluaran".
 *
 * Privasi: nominal disembunyikan bila "Sembunyikan saldo" aktif atau kunci aplikasi (PIN/sidik jari)
 * aktif. Tombol membuka aplikasi seperti biasa, jadi kunci aplikasi tetap berlaku.
 */
class DrackWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        DrackWidget.scope.launch {
            try { DrackWidget.render(context, manager, ids) } catch (_: Exception) { } finally { pending.finish() }
        }
    }
}

object DrackWidget {
    const val ACTION_ADD_INCOME = "com.example.drack.widget.ADD_INCOME"
    const val ACTION_ADD_EXPENSE = "com.example.drack.widget.ADD_EXPENSE"
    const val ACTION_OPEN = "com.example.drack.widget.OPEN"

    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Aksi dari widget yang menunggu ditangani layar utama (diisi oleh MainActivity). */
    var pendingAction by mutableStateOf<String?>(null)

    fun handleIntent(intent: Intent?) {
        when (intent?.action) {
            ACTION_ADD_INCOME, ACTION_ADD_EXPENSE -> pendingAction = intent.action
        }
    }

    /** Memperbarui semua widget yang terpasang (aman dipanggil kapan saja). */
    fun updateAll(context: Context) {
        val app = context.applicationContext
        scope.launch {
            runCatching {
                val manager = AppWidgetManager.getInstance(app)
                val ids = manager.getAppWidgetIds(ComponentName(app, DrackWidgetProvider::class.java))
                if (ids.isNotEmpty()) render(app, manager, ids)
            }
        }
    }

    private fun hidden(context: Context): Boolean {
        val hide = context.getSharedPreferences("finease_prefs", Context.MODE_PRIVATE).getBoolean("hide_balance", false)
        val locked = runCatching {
            com.example.security.BiometricAuthManager.isBiometricLockEnabled(context) || com.example.security.AppPinManager.isSet(context)
        }.getOrDefault(false)
        return hide || locked
    }

    private fun launch(context: Context, action: String, request: Int): PendingIntent {
        val intent = Intent(context, com.example.MainActivity::class.java).apply {
            this.action = action
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(context, request, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    internal suspend fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val dao = AppDb.build(context).dao()
        val accs = dao.accountsOnce()
        val pockets = dao.pocketsOnce()
        val txs = dao.txsOnce()

        val accountTotal = accs.sumOf { Ledger.accountBalance(it.initialBalance, it.id, txs) }
        val pocketTotal = pockets.sumOf { Ledger.pocketBalance(it.id, txs) }
        val zone = ZoneId.systemDefault()
        val ym = YearMonth.now()
        val start = ym.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = ym.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val monthTx = txs.filter { it.date in start until end }
        val income = Ledger.monthIncome(monthTx)
        val expense = Ledger.monthExpense(monthTx)

        val hide = hidden(context)
        fun money(v: Long) = if (hide) "Rp ••••••" else v.rp()
        val walletName = context.getSharedPreferences("drackwallet_profile", Context.MODE_PRIVATE)
            .getString("wallet_name", null)?.takeIf { it.isNotBlank() } ?: "DRACK Wallet"
        val monthLabel = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("id", "ID")))

        val views = RemoteViews(context.packageName, R.layout.widget_drack).apply {
            setTextViewText(R.id.widget_title, walletName)
            setTextViewText(R.id.widget_month, monthLabel)
            setTextViewText(R.id.widget_balance, money(accountTotal + pocketTotal))
            setTextViewText(R.id.widget_income, "↓ " + money(income))
            setTextViewText(R.id.widget_expense, "↑ " + money(expense))
            setOnClickPendingIntent(R.id.widget_root, launch(context, ACTION_OPEN, 30))
            setOnClickPendingIntent(R.id.widget_btn_income, launch(context, ACTION_ADD_INCOME, 31))
            setOnClickPendingIntent(R.id.widget_btn_expense, launch(context, ACTION_ADD_EXPENSE, 32))
        }
        manager.updateAppWidget(ids, views)
    }
}

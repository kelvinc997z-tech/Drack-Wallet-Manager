package com.example.moneymanager

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Widget layar utama DRACK Wallet (semua berbasis RemoteViews, tanpa dependensi tambahan):
 * - [DrackWidgetProvider]         Saldo: total kekayaan, pemasukan & pengeluaran bulan ini, tombol cepat.
 * - [DrackQuickWidgetProvider]    Catat Cepat: tombol Pengeluaran / Pemasukan / Transfer (ikon transaksi baru).
 * - [DrackBudgetWidgetProvider]   Batas Pengeluaran: terpakai vs batas bulan ini, sisa, jatah per hari.
 * - [DrackRecentWidgetProvider]   Transaksi Terakhir: 3 transaksi terbaru.
 * - [DrackReminderWidgetProvider] Pengingat Berikutnya: tagihan terdekat dan waktunya.
 *
 * Privasi: nominal disembunyikan bila "Sembunyikan saldo" atau kunci aplikasi (PIN/sidik jari) aktif.
 * Tombol membuka aplikasi seperti biasa, jadi kunci aplikasi tetap berlaku.
 */
abstract class DrackBaseWidgetProvider(private val kind: DrackWidget.Kind) : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        DrackWidget.scope.launch {
            try { DrackWidget.render(context, manager, mapOf(kind to ids)) } catch (_: Exception) { } finally { pending.finish() }
        }
    }
}

class DrackWidgetProvider : DrackBaseWidgetProvider(DrackWidget.Kind.BALANCE)
class DrackQuickWidgetProvider : DrackBaseWidgetProvider(DrackWidget.Kind.QUICK)
class DrackBudgetWidgetProvider : DrackBaseWidgetProvider(DrackWidget.Kind.BUDGET)
class DrackRecentWidgetProvider : DrackBaseWidgetProvider(DrackWidget.Kind.RECENT)
class DrackReminderWidgetProvider : DrackBaseWidgetProvider(DrackWidget.Kind.REMINDER)

object DrackWidget {
    enum class Kind { BALANCE, QUICK, BUDGET, RECENT, REMINDER }

    const val ACTION_ADD_INCOME = "com.example.drack.widget.ADD_INCOME"
    const val ACTION_ADD_EXPENSE = "com.example.drack.widget.ADD_EXPENSE"
    const val ACTION_ADD_TRANSFER = "com.example.drack.widget.ADD_TRANSFER"
    const val ACTION_OPEN_REMINDERS = "com.example.drack.widget.OPEN_REMINDERS"
    const val ACTION_OPEN = "com.example.drack.widget.OPEN"

    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Aksi dari widget yang menunggu ditangani layar utama (diisi oleh MainActivity). */
    var pendingAction by mutableStateOf<String?>(null)

    fun handleIntent(intent: Intent?) {
        when (intent?.action) {
            ACTION_ADD_INCOME, ACTION_ADD_EXPENSE, ACTION_ADD_TRANSFER, ACTION_OPEN_REMINDERS -> pendingAction = intent.action
        }
    }

    private fun providerOf(kind: Kind): Class<out AppWidgetProvider> = when (kind) {
        Kind.BALANCE -> DrackWidgetProvider::class.java
        Kind.QUICK -> DrackQuickWidgetProvider::class.java
        Kind.BUDGET -> DrackBudgetWidgetProvider::class.java
        Kind.RECENT -> DrackRecentWidgetProvider::class.java
        Kind.REMINDER -> DrackReminderWidgetProvider::class.java
    }

    /** Memperbarui semua widget yang terpasang (aman dipanggil kapan saja). */
    fun updateAll(context: Context) {
        val app = context.applicationContext
        scope.launch {
            runCatching {
                val manager = AppWidgetManager.getInstance(app)
                val ids = Kind.values().associateWith { manager.getAppWidgetIds(ComponentName(app, providerOf(it))) }
                    .filterValues { it.isNotEmpty() }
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

    private val idLocale: Locale get() = I18n.locale

    internal suspend fun render(context: Context, manager: AppWidgetManager, targets: Map<Kind, IntArray>) {
        val dao = AppDb.build(context).dao()
        val txs = dao.txsOnce()
        val zone = ZoneId.systemDefault()
        val ym = YearMonth.now()
        val start = ym.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = ym.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val monthTx = txs.filter { it.date in start until end }
        val hide = hidden(context)
        fun money(v: Long) = if (hide) "Rp ••••••" else v.rp()

        for ((kind, ids) in targets) {
            val views = when (kind) {
                Kind.BALANCE -> {
                    val accounts = dao.accountsOnce().sumOf { Ledger.accountBalance(it.initialBalance, it.id, txs) }
                    val pockets = dao.pocketsOnce().sumOf { Ledger.pocketBalance(it.id, txs) }
                    val walletName = context.getSharedPreferences("drackwallet_profile", Context.MODE_PRIVATE)
                        .getString("wallet_name", null)?.takeIf { it.isNotBlank() } ?: tr("DRACK Wallet")
                    RemoteViews(context.packageName, R.layout.widget_drack).apply {
                        setTextViewText(R.id.widget_title, walletName)
                        setTextViewText(R.id.widget_month, ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", idLocale)))
                        setTextViewText(R.id.widget_balance, money(accounts + pockets))
                        setTextViewText(R.id.widget_income, "↓ " + money(Ledger.monthIncome(monthTx)))
                        setTextViewText(R.id.widget_expense, "↑ " + money(Ledger.monthExpense(monthTx)))
                        setOnClickPendingIntent(R.id.widget_root, launch(context, ACTION_OPEN, 30))
                        setOnClickPendingIntent(R.id.widget_btn_income, launch(context, ACTION_ADD_INCOME, 31))
                        setOnClickPendingIntent(R.id.widget_btn_expense, launch(context, ACTION_ADD_EXPENSE, 32))
                    }
                }

                Kind.QUICK -> RemoteViews(context.packageName, R.layout.widget_quick).apply {
                    setOnClickPendingIntent(R.id.widget_q_expense, launch(context, ACTION_ADD_EXPENSE, 40))
                    setOnClickPendingIntent(R.id.widget_q_income, launch(context, ACTION_ADD_INCOME, 41))
                    setOnClickPendingIntent(R.id.widget_q_transfer, launch(context, ACTION_ADD_TRANSFER, 42))
                }

                Kind.BUDGET -> {
                    val limit = dao.spendLimitsOnce().firstOrNull { it.categoryId == null }?.monthlyLimit?.takeIf { it > 0 }
                    val spent = Ledger.monthExpense(monthTx)
                    RemoteViews(context.packageName, R.layout.widget_budget).apply {
                        setTextViewText(R.id.widget_b_spent, money(spent))
                        if (limit == null) {
                            setTextViewText(R.id.widget_b_limit, tr("terpakai bulan ini"))
                            setProgressBar(R.id.widget_b_progress, 100, 0, false)
                            setViewVisibility(R.id.widget_b_progress, View.VISIBLE)
                            setViewVisibility(R.id.widget_b_progress_over, View.GONE)
                            setTextViewText(R.id.widget_b_left, tr("Belum ada batas. Atur di Beranda → Batas Pengeluaran."))
                            setTextColor(R.id.widget_b_left, 0xB3FFFFFF.toInt())
                        } else {
                            val pct = ((spent * 100) / limit).coerceAtLeast(0)
                            val over = spent > limit
                            val today = LocalDate.now(zone)
                            val daysLeft = (ym.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
                            val left = limit - spent
                            setTextViewText(R.id.widget_b_limit, tr("dari batas {0} · {1}%", money(limit), pct))
                            setViewVisibility(R.id.widget_b_progress, if (over) View.GONE else View.VISIBLE)
                            setViewVisibility(R.id.widget_b_progress_over, if (over) View.VISIBLE else View.GONE)
                            setProgressBar(R.id.widget_b_progress, 100, pct.toInt().coerceIn(0, 100), false)
                            setTextViewText(
                                R.id.widget_b_left,
                                if (over) tr("Melewati batas {0}", money(-left))
                                else tr("Sisa {0} · {1}/hari ({2} hari lagi)", money(left), money(left / daysLeft), daysLeft)
                            )
                            setTextColor(R.id.widget_b_left, if (over) 0xFFFF9B9B.toInt() else if (pct >= 80) 0xFFFFC56B.toInt() else 0xFF5BE6A8.toInt())
                        }
                        setOnClickPendingIntent(R.id.widget_b_root, launch(context, ACTION_OPEN, 50))
                    }
                }

                Kind.RECENT -> {
                    val names = dao.categoriesOnce().associate { it.id to it.name }
                    val recent = txs.take(3)
                    val dateFmt = DateTimeFormatter.ofPattern("d MMM", idLocale)
                    val rows = listOf(
                        RecentRow(R.id.widget_r1, R.id.widget_r1_icon, R.id.widget_r1_title, R.id.widget_r1_sub, R.id.widget_r1_amount),
                        RecentRow(R.id.widget_r2, R.id.widget_r2_icon, R.id.widget_r2_title, R.id.widget_r2_sub, R.id.widget_r2_amount),
                        RecentRow(R.id.widget_r3, R.id.widget_r3_icon, R.id.widget_r3_title, R.id.widget_r3_sub, R.id.widget_r3_amount),
                    )
                    RemoteViews(context.packageName, R.layout.widget_recent).apply {
                        setViewVisibility(R.id.widget_r_empty, if (recent.isEmpty()) View.VISIBLE else View.GONE)
                        rows.forEachIndexed { i, rr ->
                            val row = rr.row; val icon = rr.icon; val title = rr.title; val sub = rr.sub; val amount = rr.amount
                            val t = recent.getOrNull(i)
                            if (t == null) { setViewVisibility(row, View.GONE); return@forEachIndexed }
                            setViewVisibility(row, View.VISIBLE)
                            val income = t.type == TxType.IN
                            setImageViewResource(icon, when { t.isTransfer -> R.drawable.ic_tx_transfer; income -> R.drawable.ic_tx_income; else -> R.drawable.ic_tx_expense })
                            setTextViewText(title, if (t.isTransfer) tr("Transfer") else names[t.categoryId] ?: categoryOf(t.categoryId).name)
                            val date = Instant.ofEpochMilli(t.date).atZone(zone).toLocalDate().format(dateFmt)
                            setTextViewText(sub, listOf(date, t.note.trim()).filter { it.isNotEmpty() }.joinToString(" · "))
                            setTextViewText(amount, (if (income) "+" else "−") + money(t.amount).removePrefix("-"))
                            setTextColor(amount, when { t.isTransfer -> 0xFF8AB4F8.toInt(); income -> 0xFF5BE6A8.toInt(); else -> 0xFFFF9B9B.toInt() })
                        }
                        setOnClickPendingIntent(R.id.widget_r_root, launch(context, ACTION_OPEN, 60))
                        setOnClickPendingIntent(R.id.widget_r_add, launch(context, ACTION_ADD_EXPENSE, 61))
                    }
                }

                Kind.REMINDER -> {
                    val next = dao.remindersOnce().filter { it.isEnabled }
                        .map { it to runCatching { com.example.notification.ReminderScheduler.calculateNextTriggerTime(it) }.getOrDefault(Long.MAX_VALUE) }
                        .minByOrNull { it.second }
                    RemoteViews(context.packageName, R.layout.widget_reminder).apply {
                        if (next == null) {
                            setTextViewText(R.id.widget_p_title, tr("Belum ada pengingat"))
                            setTextViewText(R.id.widget_p_when, tr("Ketuk untuk menambahkan"))
                            setTextViewText(R.id.widget_p_amount, "")
                        } else {
                            val r = next.first
                            val at = next.second
                            setTextViewText(R.id.widget_p_title, r.title)
                            setTextViewText(R.id.widget_p_when, whenLabel(at, zone))
                            setTextViewText(R.id.widget_p_amount, if (r.amount > 0) money(r.amount) else "")
                        }
                        setOnClickPendingIntent(R.id.widget_p_root, launch(context, ACTION_OPEN_REMINDERS, 70))
                    }
                }
            }
            manager.updateAppWidget(ids, views)
        }
    }

    private class RecentRow(val row: Int, val icon: Int, val title: Int, val sub: Int, val amount: Int)

    private fun whenLabel(millis: Long, zone: ZoneId): String {
        if (millis == Long.MAX_VALUE) return "-"
        val dt = Instant.ofEpochMilli(millis).atZone(zone)
        val days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(zone), dt.toLocalDate())
        val time = dt.format(DateTimeFormatter.ofPattern("HH:mm", idLocale))
        return when (days) {
            0L -> tr("Hari ini, {0}", time)
            1L -> tr("Besok, {0}", time)
            in 2L..6L -> dt.format(DateTimeFormatter.ofPattern("EEEE", idLocale)) + ", $time"
            else -> dt.format(DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)) + ", $time"
        }
    }
}

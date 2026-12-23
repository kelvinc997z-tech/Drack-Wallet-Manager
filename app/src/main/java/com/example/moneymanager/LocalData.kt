package com.example.moneymanager

import android.content.Context
import androidx.compose.ui.graphics.toArgb
import androidx.room.withTransaction
import com.example.notification.ReminderScheduler
import kotlinx.coroutines.sync.Mutex

/** Mengunci operasi besar pada data lokal (seed bawaan, bersihkan saat ganti akun). */
object LocalDataLock {
    val mutex = Mutex()
}

/**
 * Pengelolaan data lokal per akun. Data di HP adalah salinan data akun yang sedang masuk;
 * sumber utamanya ada di cloud (Firestore `users/{uid}/…`).
 */
object LocalData {
    private val SEED_ACCOUNT_NAMES = setOf("Tunai", "Bank Utama")

    /** HP "masih baru": belum ada transaksi/kantong/pengingat dan hanya rekening bawaan yang belum diubah. */
    suspend fun isPristine(dao: AppDao): Boolean =
        dao.txCount() == 0 && dao.pocketCount() == 0 && dao.spendLimitCount() == 0 && dao.reminderCount() == 0 &&
            dao.debtCount() == 0 &&
            dao.accountsOnce().all { it.name in SEED_ACCOUNT_NAMES && it.initialBalance == 0L && !it.isArchived }

    /** Menghapus semua data keuangan lokal (beserta alarm pengingat) dan nama dompet. */
    suspend fun wipe(app: Context, dao: AppDao) {
        dao.remindersOnce().forEach { runCatching { ReminderScheduler.cancelReminder(app, it.id) } }
        AppDb.build(app).withTransaction {
            dao.clearTxs()
            dao.clearPockets()
            dao.clearSpendLimits()
            dao.clearReminders()
            dao.clearDebts()
            dao.clearDebtEntries()
            dao.clearContacts()
            dao.clearHoldings()
            dao.clearCreditCards()
            dao.clearInstallments()
            dao.clearAccounts()
            dao.clearSubcategories()
            dao.clearCategories()
        }
        WalletProfile.applyRemoteName(app, WalletProfile.DEFAULT_NAME)
    }

    /** Rekening, kategori, dan subkategori bawaan bila masih kosong. */
    suspend fun seedDefaultsIfEmpty(dao: AppDao) {
        if (dao.accountCount() == 0) {
            dao.insertAccount(AccountEntity(name = "Tunai", initialBalance = 0, type = "TUNAI"))
            dao.insertAccount(AccountEntity(name = "Bank Utama", initialBalance = 0, type = "BANK"))
        }
        if (dao.categoryCount() == 0) {
            dao.insertCategories(DEFAULT_CATEGORIES.mapIndexed { i, c ->
                CategoryEntity(c.id, c.name, c.color.toArgb().toLong() and 0xFFFFFFFFL, c.income, false, i, c.icon)
            })
        }
        if (dao.subcategoryCount() == 0) dao.insertSubcategories(DEFAULT_SUBCATEGORIES)
    }
}

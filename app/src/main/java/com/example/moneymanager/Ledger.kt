package com.example.moneymanager

import java.time.ZoneId

interface LedgerTx {
    val id: Long
    val accountId: Long
    val categoryId: String
    val amount: Long
    val type: TxType
    val note: String
    val date: Long
    val pocketId: Long?
    val isTransfer: Boolean
    val transferId: String?
    val isRecurring: Boolean get() = false
    val recurringFrequency: String? get() = null
    val nextRecurringDate: Long? get() = null
    val isUnlimitedRecurring: Boolean get() = true
}

sealed interface Check {
    object Ok : Check
    data class Error(val message: String) : Check
}

data class SuggestedRecurringExpense(
    val title: String,
    val estimatedAmount: Long,
    val categoryId: String,
    val occurrenceCount: Int = 1,
    val sourceTxId: Long? = null
)

object Ledger {
    const val MAX_AMOUNT = 100_000_000_000_000L // 100 triliun

    fun cleanName(name: String): String = name.trim()

    fun shortId(): String = java.util.UUID.randomUUID().toString().replace("-", "").take(8)

    fun newTransferId(): String = "tf_" + shortId()

    fun accountBalance(initialBalance: Long, accountId: Long, txs: List<LedgerTx>): Long {
        return initialBalance + txs.filter { it.accountId == accountId }.sumOf {
            if (it.type == TxType.IN) it.amount else -it.amount
        }
    }

    fun pocketDelta(tx: LedgerTx): Long {
        return if (tx.type == TxType.OUT) tx.amount else -tx.amount
    }

    fun pocketBalance(pocketId: Long, txs: List<LedgerTx>, upToEpochMillis: Long = Long.MAX_VALUE): Long {
        return txs.filter { it.pocketId == pocketId && it.date < upToEpochMillis }
            .sumOf { pocketDelta(it) }
    }

    fun monthIncome(monthTx: List<LedgerTx>): Long {
        return monthTx.filter { it.type == TxType.IN && !it.isTransfer }.sumOf { it.amount }
    }

    fun monthExpense(monthTx: List<LedgerTx>): Long {
        return monthTx.filter { it.type == TxType.OUT && !it.isTransfer }.sumOf { it.amount }
    }

    fun checkTransaction(amount: Long, accountExists: Boolean): Check {
        return when {
            !accountExists -> Check.Error(tr("Rekening tidak ditemukan"))
            amount <= 0 || amount > MAX_AMOUNT -> Check.Error(tr("Nominal tidak valid"))
            else -> Check.Ok
        }
    }

    fun checkTransfer(fromId: Long, toId: Long, amount: Long, sourceBalance: Long): Check {
        return when {
            fromId == toId -> Check.Error(tr("Rekening asal dan tujuan tidak boleh sama"))
            amount <= 0 || amount > MAX_AMOUNT -> Check.Error(tr("Nominal tidak valid"))
            amount > sourceBalance -> Check.Error(tr("Saldo rekening asal tidak mencukupi"))
            else -> Check.Ok
        }
    }

    fun checkName(label: String, name: String, otherNames: List<String>): Check {
        val n = cleanName(name)
        return when {
            n.isEmpty() -> Check.Error(tr("{0} wajib diisi", label))
            otherNames.any { it.equals(n, ignoreCase = true) } -> Check.Error(tr("{0} sudah dipakai", label))
            else -> Check.Ok
        }
    }

    fun checkInitialBalance(initial: Long, allowNegative: Boolean = false): Check {
        return when {
            (initial < 0 && !allowNegative) || initial < -MAX_AMOUNT || initial > MAX_AMOUNT -> Check.Error(tr("Saldo awal tidak valid"))
            else -> Check.Ok
        }
    }

    fun checkPocketMove(
        deposit: Boolean,
        amount: Long,
        accountBalance: Long,
        pocketAvailable: Long
    ): Check {
        return when {
            amount <= 0 || amount > MAX_AMOUNT -> Check.Error(tr("Nominal tidak valid"))
            deposit && amount > accountBalance -> Check.Error(tr("Saldo rekening tidak cukup"))
            !deposit && amount > pocketAvailable -> Check.Error(tr("Saldo kantong tidak cukup"))
            else -> Check.Ok
        }
    }

    fun deletionGroup(allTxs: List<LedgerTx>, target: LedgerTx): List<LedgerTx> {
        val tid = target.transferId
        return if (!tid.isNullOrEmpty()) {
            allTxs.filter { it.transferId == tid }
        } else {
            listOf(target)
        }
    }

    fun checkArchiveAccount(balance: Long, activeAccountCount: Int): Check {
        return when {
            activeAccountCount <= 1 -> Check.Error(tr("Minimal harus ada satu rekening aktif"))
            balance != 0L -> Check.Error(tr("Hanya rekening bersaldo Rp 0 yang bisa diarsipkan"))
            else -> Check.Ok
        }
    }

    fun checkDeleteAccount(txCount: Int, activeAccountCount: Int, isActive: Boolean): Check {
        return when {
            txCount > 0 -> Check.Error(tr("Rekening dengan riwayat transaksi tidak bisa dihapus (arsipkan saja)"))
            isActive && activeAccountCount <= 1 -> Check.Error(tr("Minimal harus ada satu rekening aktif"))
            else -> Check.Ok
        }
    }

    fun checkArchiveCategory(activeCategoryCount: Int): Check {
        return when {
            activeCategoryCount <= 1 -> Check.Error(tr("Minimal harus ada satu kategori aktif"))
            else -> Check.Ok
        }
    }

    fun checkDeleteCategory(txCount: Int, reminderCount: Int): Check {
        return when {
            txCount > 0 -> Check.Error(tr("Kategori yang pernah dipakai transaksi tidak bisa dihapus (arsipkan saja)"))
            reminderCount > 0 -> Check.Error(tr("Kategori yang dipakai di pengingat tidak bisa dihapus"))
            else -> Check.Ok
        }
    }

    fun detectRecurring(allTxs: List<LedgerTx>, zone: ZoneId): List<SuggestedRecurringExpense> {
        val expenses = allTxs.filter { it.type == TxType.OUT && !it.isTransfer }
        val grouped = expenses.groupBy { it.note.ifBlank { categoryOf(it.categoryId).name } }
        return grouped.map { (name, txs) ->
            val latest = txs.first()
            SuggestedRecurringExpense(
                title = name,
                estimatedAmount = latest.amount,
                categoryId = latest.categoryId,
                occurrenceCount = txs.size,
                sourceTxId = latest.id
            )
        }.sortedWith(
            compareByDescending<SuggestedRecurringExpense> { it.categoryId == "bill" }
                .thenByDescending { it.occurrenceCount }
        ).take(8)
    }
}

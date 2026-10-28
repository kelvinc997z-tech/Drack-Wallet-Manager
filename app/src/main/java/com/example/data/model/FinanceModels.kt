package com.example.data.model

enum class TransactionType {
    EXPENSE,
    INCOME
}

data class TransactionItem(
    val id: Long = 0,
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val category: String,
    val paymentMethod: String = "Tunai",
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = ""
)

data class BudgetItem(
    val id: Long = 0,
    val category: String,
    val monthlyLimit: Double,
    val monthYear: String // e.g. "10-2026"
)

data class RecurringBillItem(
    val id: Long = 0,
    val title: String,
    val amount: Double,
    val dueDay: Int, // 1 to 31
    val category: String,
    val isPaidThisMonth: Boolean = false,
    val lastPaidMonthYear: String = "",
    val reminderDaysBefore: Int = 3,
    val notes: String = ""
)

object FinanceConstants {
    val EXPENSE_CATEGORIES = listOf(
        "Makanan & Minuman",
        "Transportasi",
        "Belanja",
        "Tagihan & Utilitas",
        "Hiburan & Rekreasi",
        "Kesehatan",
        "Pendidikan",
        "Keluarga & Anak",
        "Lainnya"
    )

    val INCOME_CATEGORIES = listOf(
        "Gaji & Upah",
        "Bonus & THR",
        "Bisnis & Penjualan",
        "Investasi & Dividen",
        "Hadiah & Hibah",
        "Lainnya"
    )

    val PAYMENT_METHODS = listOf(
        "Tunai",
        "Transfer Bank",
        "E-Wallet (GoPay/OVO/DANA)",
        "Kartu Debit",
        "Kartu Kredit"
    )
}

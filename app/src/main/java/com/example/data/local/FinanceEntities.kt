package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.BudgetItem
import com.example.data.model.RecurringBillItem
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val type: String, // EXPENSE or INCOME
    val category: String,
    val paymentMethod: String,
    val dateMillis: Long,
    val notes: String
) {
    fun toDomain(): TransactionItem = TransactionItem(
        id = id,
        title = title,
        amount = amount,
        type = if (type == TransactionType.INCOME.name) TransactionType.INCOME else TransactionType.EXPENSE,
        category = category,
        paymentMethod = paymentMethod,
        dateMillis = dateMillis,
        notes = notes
    )

    companion object {
        fun fromDomain(item: TransactionItem): TransactionEntity = TransactionEntity(
            id = item.id,
            title = item.title,
            amount = item.amount,
            type = item.type.name,
            category = item.category,
            paymentMethod = item.paymentMethod,
            dateMillis = item.dateMillis,
            notes = item.notes
        )
    }
}

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val monthlyLimit: Double,
    val monthYear: String
) {
    fun toDomain(): BudgetItem = BudgetItem(
        id = id,
        category = category,
        monthlyLimit = monthlyLimit,
        monthYear = monthYear
    )

    companion object {
        fun fromDomain(item: BudgetItem): BudgetEntity = BudgetEntity(
            id = item.id,
            category = item.category,
            monthlyLimit = item.monthlyLimit,
            monthYear = item.monthYear
        )
    }
}

@Entity(tableName = "recurring_bills")
data class RecurringBillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val dueDay: Int,
    val category: String,
    val isPaidThisMonth: Boolean,
    val lastPaidMonthYear: String,
    val reminderDaysBefore: Int,
    val notes: String
) {
    fun toDomain(): RecurringBillItem = RecurringBillItem(
        id = id,
        title = title,
        amount = amount,
        dueDay = dueDay,
        category = category,
        isPaidThisMonth = isPaidThisMonth,
        lastPaidMonthYear = lastPaidMonthYear,
        reminderDaysBefore = reminderDaysBefore,
        notes = notes
    )

    companion object {
        fun fromDomain(item: RecurringBillItem): RecurringBillEntity = RecurringBillEntity(
            id = item.id,
            title = item.title,
            amount = item.amount,
            dueDay = item.dueDay,
            category = item.category,
            isPaidThisMonth = item.isPaidThisMonth,
            lastPaidMonthYear = item.lastPaidMonthYear,
            reminderDaysBefore = item.reminderDaysBefore,
            notes = item.notes
        )
    }
}

@Entity(tableName = "custom_categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // "EXPENSE" or "INCOME"
    val colorHex: String = "#3B82F6",
    val iconName: String = "receipt",
    val isDefault: Boolean = false
)

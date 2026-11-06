package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.BudgetItem
import com.example.data.model.RecurringBillItem
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType

/**
 * Room Entity representing bank / cash / e-wallet accounts
 * in DRACK Wallet Manager.
 */
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val initialBalance: Double = 0.0,
    val colorHex: String = "#10B981",
    val iconName: String = "account_balance_wallet"
)

/**
 * Room Entity representing expense/income categories
 * in DRACK Wallet Manager.
 */
@Entity(tableName = "custom_categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // "EXPENSE" or "INCOME"
    val colorHex: String = "#3B82F6",
    val iconName: String = "receipt",
    val isDefault: Boolean = false
)

typealias Category = CategoryEntity

/**
 * Room Entity representing financial transactions (Expenses & Incomes)
 * in DRACK Wallet Manager.
 * Has Foreign Keys to AccountEntity and CategoryEntity.
 */
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["categoryId"]),
        Index(value = ["dateMillis"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val type: String, // EXPENSE or INCOME
    val accountId: Long = 1,
    val categoryId: Long = 1,
    val category: String = "",
    val paymentMethod: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = ""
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
        fun fromDomain(item: TransactionItem, accountId: Long = 1, categoryId: Long = 1): TransactionEntity = TransactionEntity(
            id = item.id,
            title = item.title,
            amount = item.amount,
            type = item.type.name,
            accountId = accountId,
            categoryId = categoryId,
            category = item.category,
            paymentMethod = item.paymentMethod,
            dateMillis = item.dateMillis,
            notes = item.notes
        )
    }
}

/**
 * Room Entity representing category-specific budget limits per month
 * in DRACK Wallet Manager.
 */
@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long = 0,
    val category: String,
    val monthlyLimit: Double,
    val monthYear: String // e.g. "10-2026"
) {
    fun toDomain(): BudgetItem = BudgetItem(
        id = id,
        category = category,
        monthlyLimit = monthlyLimit,
        monthYear = monthYear
    )

    companion object {
        fun fromDomain(item: BudgetItem, categoryId: Long = 0): BudgetEntity = BudgetEntity(
            id = item.id,
            categoryId = categoryId,
            category = item.category,
            monthlyLimit = item.monthlyLimit,
            monthYear = item.monthYear
        )
    }
}

/**
 * Room Entity representing global and monthly budget settings & limits
 * in DRACK Wallet Manager.
 */
@Entity(tableName = "budget_settings")
data class BudgetSettingsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val monthYear: String, // e.g. "10-2026"
    val overallMonthlyBudget: Double = 0.0,
    val alertThresholdPercent: Int = 80,
    val isAlertEnabled: Boolean = true,
    val carryOverRemaining: Boolean = false,
    val currency: String = "IDR",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

typealias BudgetSettings = BudgetSettingsEntity
typealias BudgetSettingEntity = BudgetSettingsEntity

/**
 * Room Entity representing recurring monthly bills & reminders
 * in DRACK Wallet Manager.
 */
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
    val notes: String = ""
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

/**
 * Query return objects for aggregate calculations
 */
data class AccountBalance(
    val accountId: Long,
    val accountName: String,
    val balance: Double
)

data class TypeTotal(
    val type: String,
    val total: Double
)

data class CategoryExpense(
    val categoryId: Long,
    val categoryName: String,
    val totalExpense: Double
)

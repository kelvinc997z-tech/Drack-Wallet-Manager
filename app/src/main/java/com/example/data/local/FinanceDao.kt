package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Account DAO providing CRUD and Account Balance calculation queries.
 */
@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY id ASC")
    fun getAllAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    fun getAccountById(id: Long): Flow<AccountEntity?>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountByIdSync(id: Long): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(accounts: List<AccountEntity>): List<Long>

    @Update
    suspend fun update(account: AccountEntity)

    @Delete
    suspend fun delete(account: AccountEntity)

    /**
     * Query: Saldo per akun.
     * Computes balance per account = initialBalance + SUM(INCOME) - SUM(EXPENSE)
     */
    @Query("""
        SELECT a.id AS accountId, a.name AS accountName,
        (a.initialBalance +
         COALESCE((SELECT SUM(t.amount) FROM transactions t WHERE t.accountId = a.id AND t.type = 'INCOME'), 0.0) -
         COALESCE((SELECT SUM(t.amount) FROM transactions t WHERE t.accountId = a.id AND t.type = 'EXPENSE'), 0.0)
        ) AS balance
        FROM accounts a
        ORDER BY a.id ASC
    """)
    fun getAccountBalances(): Flow<List<AccountBalance>>

    @Query("""
        SELECT (a.initialBalance +
         COALESCE((SELECT SUM(t.amount) FROM transactions t WHERE t.accountId = :accountId AND t.type = 'INCOME'), 0.0) -
         COALESCE((SELECT SUM(t.amount) FROM transactions t WHERE t.accountId = :accountId AND t.type = 'EXPENSE'), 0.0)
        ) FROM accounts a WHERE a.id = :accountId
    """)
    fun getAccountBalance(accountId: Long): Flow<Double?>
}

/**
 * Category DAO providing category management by type.
 */
@Dao
interface CategoryDao {
    @Query("SELECT * FROM custom_categories ORDER BY isDefault DESC, id ASC")
    fun getAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM custom_categories WHERE type = :type ORDER BY isDefault DESC, id ASC")
    fun getCategoriesByType(type: String): Flow<List<CategoryEntity>>

    @Query("SELECT name FROM custom_categories WHERE type = :type ORDER BY isDefault DESC, id ASC")
    fun getCategoryNamesByType(type: String): Flow<List<String>>

    @Query("SELECT * FROM custom_categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: Long): CategoryEntity?

    @Query("SELECT * FROM custom_categories WHERE name = :name LIMIT 1")
    suspend fun getCategoryByName(name: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("DELETE FROM custom_categories WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustomById(id: Long)
}

/**
 * Transaction DAO providing transactions CRUD and specialized aggregate queries.
 */
@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC LIMIT :limit")
    fun getRecentTransactions(limit: Int = 10): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE dateMillis >= :startMillis AND dateMillis <= :endMillis ORDER BY dateMillis DESC")
    fun getTransactionsBetween(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE dateMillis >= :startMillis AND dateMillis <= :endMillis ORDER BY dateMillis DESC")
    suspend fun getTransactionsBetweenSync(startMillis: Long, endMillis: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE accountId = :accountId ORDER BY dateMillis DESC")
    fun getTransactionsByAccount(accountId: Long): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>): List<Long>

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    /**
     * Query: Total income/expense per rentang tanggal.
     */
    @Query("""
        SELECT type, COALESCE(SUM(amount), 0.0) AS total
        FROM transactions
        WHERE dateMillis >= :startMillis AND dateMillis <= :endMillis
        GROUP BY type
    """)
    fun getTotalByTypeBetween(startMillis: Long, endMillis: Long): Flow<List<TypeTotal>>

    @Query("""
        SELECT COALESCE(SUM(amount), 0.0) FROM transactions
        WHERE type = :type AND dateMillis >= :startMillis AND dateMillis <= :endMillis
    """)
    fun getTotalForTypeBetween(type: String, startMillis: Long, endMillis: Long): Flow<Double>

    /**
     * Query: Total expense per kategori per rentang tanggal.
     */
    @Query("""
        SELECT c.id AS categoryId, c.name AS categoryName, COALESCE(SUM(t.amount), 0.0) AS totalExpense
        FROM custom_categories c
        JOIN transactions t ON t.categoryId = c.id
        WHERE t.type = 'EXPENSE' AND t.dateMillis >= :startMillis AND t.dateMillis <= :endMillis
        GROUP BY c.id, c.name
        ORDER BY totalExpense DESC
    """)
    fun getExpensesByCategoryBetween(startMillis: Long, endMillis: Long): Flow<List<CategoryExpense>>
}

/**
 * Budget DAO providing category budget limits and monthly tracking.
 */
@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE monthYear = :monthYear")
    fun getBudgetsForMonth(monthYear: String): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE monthYear = :monthYear")
    suspend fun getBudgetsForMonthSync(monthYear: String): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE category = :category AND monthYear = :monthYear LIMIT 1")
    suspend fun getBudgetByCategoryAndMonth(category: String, monthYear: String): BudgetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budget: BudgetEntity): Long

    @Update
    suspend fun update(budget: BudgetEntity)

    @Delete
    suspend fun delete(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteById(id: Long)

    // Global Monthly Budget Settings
    @Query("SELECT * FROM budget_settings WHERE monthYear = :monthYear LIMIT 1")
    fun getBudgetSettingsForMonth(monthYear: String): Flow<BudgetSettingsEntity?>

    @Query("SELECT * FROM budget_settings WHERE monthYear = :monthYear LIMIT 1")
    suspend fun getBudgetSettingsForMonthSync(monthYear: String): BudgetSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateBudgetSettings(settings: BudgetSettingsEntity): Long
}

/**
 * Recurring Bill DAO for bill reminders.
 */
@Dao
interface RecurringBillDao {
    @Query("SELECT * FROM recurring_bills ORDER BY dueDay ASC")
    fun getAllBills(): Flow<List<RecurringBillEntity>>

    @Query("SELECT * FROM recurring_bills ORDER BY dueDay ASC")
    suspend fun getAllBillsSync(): List<RecurringBillEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bill: RecurringBillEntity): Long

    @Update
    suspend fun update(bill: RecurringBillEntity)

    @Delete
    suspend fun delete(bill: RecurringBillEntity)

    @Query("UPDATE recurring_bills SET isPaidThisMonth = :isPaid, lastPaidMonthYear = :monthYear WHERE id = :id")
    suspend fun updatePaidStatus(id: Long, isPaid: Boolean, monthYear: String)
}

package com.example.moneymanager

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) interface to manage CRUD operations for transactions
 * and budget tracking (spend limits) in the Room database.
 */
@Dao
interface TransactionBudgetDao {

    // ==========================================
    // 1. TRANSACTION CRUD OPERATIONS
    // ==========================================

    /**
     * Create: Insert a single transaction into the database.
     * @param transaction The transaction entity to persist.
     * @return The auto-generated row ID of the inserted transaction.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TxEntity): Long

    /**
     * Create: Batch insert multiple transactions (e.g. transfer pairs or recurring batches).
     * @param transactions List of transaction entities to persist.
     * @return List of generated row IDs.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TxEntity>): List<Long>

    /**
     * Read: Observe all transactions ordered by timestamp descending.
     * @return Reactive Flow of all transactions.
     */
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<TxEntity>>

    /**
     * Read: Fetch all transactions synchronously (one-shot snapshot).
     * @return List of all transactions.
     */
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    suspend fun getAllTransactionsOnce(): List<TxEntity>

    /**
     * Read: Retrieve a single transaction by its primary key ID.
     * @param id The transaction ID.
     * @return The transaction entity if found, null otherwise.
     */
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): TxEntity?

    /**
     * Read: Observe a single transaction reactively.
     * @param id The transaction ID.
     * @return Reactive Flow emitting the transaction or null.
     */
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    fun observeTransactionById(id: Long): Flow<TxEntity?>

    /**
     * Read: Observe recent transactions with a configurable limit.
     * @param limit Maximum number of records to return (defaults to 20).
     */
    @Query("SELECT * FROM transactions ORDER BY date DESC LIMIT :limit")
    fun getRecentTransactions(limit: Int = 20): Flow<List<TxEntity>>

    /**
     * Read: Observe transactions occurring within a specific date range [startDate, endDate).
     * @param startDate Epoch millisecond start timestamp (inclusive).
     * @param endDate Epoch millisecond end timestamp (exclusive).
     */
    @Query("SELECT * FROM transactions WHERE date >= :startDate AND date < :endDate ORDER BY date DESC")
    fun getTransactionsByDateRange(startDate: Long, endDate: Long): Flow<List<TxEntity>>

    /**
     * Read: Fetch transactions within a date range synchronously.
     */
    @Query("SELECT * FROM transactions WHERE date >= :startDate AND date < :endDate ORDER BY date DESC")
    suspend fun getTransactionsByDateRangeOnce(startDate: Long, endDate: Long): List<TxEntity>

    /**
     * Read: Observe transactions filtered by a specific category.
     * @param categoryId ID of the target category.
     */
    @Query("SELECT * FROM transactions WHERE categoryId = :categoryId ORDER BY date DESC")
    fun getTransactionsByCategory(categoryId: String): Flow<List<TxEntity>>

    /**
     * Read: Observe transactions filtered by a specific account.
     * @param accountId ID of the target account.
     */
    @Query("SELECT * FROM transactions WHERE accountId = :accountId ORDER BY date DESC")
    fun getTransactionsByAccount(accountId: Long): Flow<List<TxEntity>>

    /**
     * Read: Count the total number of transactions for an account.
     */
    @Query("SELECT COUNT(*) FROM transactions WHERE accountId = :accountId")
    suspend fun getTransactionCountForAccount(accountId: Long): Int

    /**
     * Read: Count the total number of transactions for a category.
     */
    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId")
    suspend fun getTransactionCountForCategory(categoryId: String): Int

    /**
     * Read: Observe all recurring transactions.
     */
    @Query("SELECT * FROM transactions WHERE isRecurring = 1 ORDER BY date DESC")
    fun getRecurringTransactions(): Flow<List<TxEntity>>

    /**
     * Read: Fetch all recurring transactions synchronously for rule evaluation.
     */
    @Query("SELECT * FROM transactions WHERE isRecurring = 1")
    suspend fun getRecurringTransactionsOnce(): List<TxEntity>

    /**
     * Update: Update an existing transaction.
     * @param transaction Transaction entity with updated fields.
     */
    @Update
    suspend fun updateTransaction(transaction: TxEntity)

    /**
     * Update: Batch update multiple transactions.
     */
    @Update
    suspend fun updateTransactions(transactions: List<TxEntity>)

    /**
     * Delete: Delete a specific transaction.
     * @param transaction Transaction entity to remove.
     */
    @Delete
    suspend fun deleteTransaction(transaction: TxEntity)

    /**
     * Delete: Delete a transaction by its primary key ID.
     * @param id Transaction ID.
     */
    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    /**
     * Delete: Batch delete transactions by IDs (e.g. transfer source and destination).
     * @param ids List of transaction IDs to remove.
     */
    @Query("DELETE FROM transactions WHERE id IN (:ids)")
    suspend fun deleteTransactionsByIds(ids: List<Long>)

    /**
     * Delete: Clear all transactions from the database.
     */
    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    // ==========================================
    // 2. BUDGET TRACKING CRUD OPERATIONS
    // ==========================================

    /**
     * Create / Update: Upsert a budget limit (global or category-specific).
     * @param budget Spend limit entity to save.
     * @return Generated/updated row ID.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudget(budget: SpendLimitEntity): Long

    /**
     * Create / Update: Batch upsert budget limits.
     * @param budgets List of spend limit entities.
     * @return List of row IDs.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudgets(budgets: List<SpendLimitEntity>): List<Long>

    /**
     * Read: Observe all configured budget limits.
     */
    @Query("SELECT * FROM spend_limits")
    fun getAllBudgets(): Flow<List<SpendLimitEntity>>

    /**
     * Read: Fetch all configured budget limits synchronously.
     */
    @Query("SELECT * FROM spend_limits")
    suspend fun getAllBudgetsOnce(): List<SpendLimitEntity>

    /**
     * Read: Observe the global monthly budget limit (where categoryId IS NULL).
     */
    @Query("SELECT * FROM spend_limits WHERE categoryId IS NULL LIMIT 1")
    fun getGlobalBudget(): Flow<SpendLimitEntity?>

    /**
     * Read: Fetch the global monthly budget limit synchronously.
     */
    @Query("SELECT * FROM spend_limits WHERE categoryId IS NULL LIMIT 1")
    suspend fun getGlobalBudgetOnce(): SpendLimitEntity?

    /**
     * Read: Observe a specific category budget limit.
     * @param categoryId ID of the category.
     */
    @Query("SELECT * FROM spend_limits WHERE categoryId = :categoryId LIMIT 1")
    fun getCategoryBudget(categoryId: String): Flow<SpendLimitEntity?>

    /**
     * Read: Fetch a specific category budget limit synchronously.
     * @param categoryId ID of the category.
     */
    @Query("SELECT * FROM spend_limits WHERE categoryId = :categoryId LIMIT 1")
    suspend fun getCategoryBudgetOnce(categoryId: String): SpendLimitEntity?

    /**
     * Read: Observe all category-specific budgets (where categoryId IS NOT NULL).
     */
    @Query("SELECT * FROM spend_limits WHERE categoryId IS NOT NULL")
    fun getAllCategoryBudgets(): Flow<List<SpendLimitEntity>>

    /**
     * Update: Update an existing budget record.
     */
    @Update
    suspend fun updateBudget(budget: SpendLimitEntity)

    /**
     * Delete: Delete a specific budget record.
     */
    @Delete
    suspend fun deleteBudget(budget: SpendLimitEntity)

    /**
     * Delete: Delete a budget limit by primary key ID.
     */
    @Query("DELETE FROM spend_limits WHERE id = :id")
    suspend fun deleteBudgetById(id: Long)

    /**
     * Delete: Delete the global monthly budget limit.
     */
    @Query("DELETE FROM spend_limits WHERE categoryId IS NULL")
    suspend fun deleteGlobalBudget()

    /**
     * Delete: Delete the budget limit for a specific category.
     */
    @Query("DELETE FROM spend_limits WHERE categoryId = :categoryId")
    suspend fun deleteCategoryBudget(categoryId: String)

    /**
     * Delete: Clear all budget limits.
     */
    @Query("DELETE FROM spend_limits")
    suspend fun clearAllBudgets()

    // ==========================================
    // 3. BUDGET TRACKING & ANALYTIC AGGREGATES
    // ==========================================

    /**
     * Calculate: Total expenses within date range [startDate, endDate)
     * excluding internal transfers. Used to track overall budget consumption.
     */
    @Query("""
        SELECT COALESCE(SUM(amount), 0)
        FROM transactions
        WHERE type = 'OUT' AND isTransfer = 0 AND date >= :startDate AND date < :endDate
    """)
    fun getTotalExpenseBetween(startDate: Long, endDate: Long): Flow<Long>

    /**
     * Calculate: Total expenses within date range synchronously.
     */
    @Query("""
        SELECT COALESCE(SUM(amount), 0)
        FROM transactions
        WHERE type = 'OUT' AND isTransfer = 0 AND date >= :startDate AND date < :endDate
    """)
    suspend fun getTotalExpenseBetweenOnce(startDate: Long, endDate: Long): Long

    /**
     * Calculate: Total income within date range [startDate, endDate).
     */
    @Query("""
        SELECT COALESCE(SUM(amount), 0)
        FROM transactions
        WHERE type = 'IN' AND isTransfer = 0 AND date >= :startDate AND date < :endDate
    """)
    fun getTotalIncomeBetween(startDate: Long, endDate: Long): Flow<Long>

    /**
     * Calculate: Total spending for a specific category within date range.
     * Compares directly against Category SpendLimitEntity.monthlyLimit.
     */
    @Query("""
        SELECT COALESCE(SUM(amount), 0)
        FROM transactions
        WHERE categoryId = :categoryId AND type = 'OUT' AND isTransfer = 0 AND date >= :startDate AND date < :endDate
    """)
    fun getCategoryExpenseBetween(categoryId: String, startDate: Long, endDate: Long): Flow<Long>

    /**
     * Calculate: Total spending for a specific category within date range synchronously.
     */
    @Query("""
        SELECT COALESCE(SUM(amount), 0)
        FROM transactions
        WHERE categoryId = :categoryId AND type = 'OUT' AND isTransfer = 0 AND date >= :startDate AND date < :endDate
    """)
    suspend fun getCategoryExpenseBetweenOnce(categoryId: String, startDate: Long, endDate: Long): Long

    /**
     * Aggregate query: Breakdown of total spending grouped by category within date range.
     * Orders categories from highest spending to lowest for budget allocation views.
     */
    @Query("""
        SELECT categoryId, COALESCE(SUM(amount), 0) AS totalSpent, COUNT(*) AS txCount
        FROM transactions
        WHERE type = 'OUT' AND isTransfer = 0 AND date >= :startDate AND date < :endDate
        GROUP BY categoryId
        ORDER BY totalSpent DESC
    """)
    fun getCategorySpendingBreakdown(startDate: Long, endDate: Long): Flow<List<CategorySpendingAggregate>>
}

/**
 * Data class representing aggregated spending per category for budget tracking.
 */
data class CategorySpendingAggregate(
    val categoryId: String,
    val totalSpent: Long,
    val txCount: Int
)

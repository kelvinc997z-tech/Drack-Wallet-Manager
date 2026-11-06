package com.example.data.repository

import com.example.data.local.AccountBalance
import com.example.data.local.AccountEntity
import com.example.data.local.AppDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.BudgetSettingsEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryExpense
import com.example.data.local.RecurringBillEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TypeTotal
import com.example.data.model.BudgetItem
import com.example.data.model.RecurringBillItem
import com.example.data.model.TransactionItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Central Finance Repository mediating Room Database DAOs
 * for DRACK Wallet Manager.
 */
class FinanceRepository(private val database: AppDatabase) {

    private val accountDao = database.accountDao()
    private val categoryDao = database.categoryDao()
    private val transactionDao = database.transactionDao()
    private val budgetDao = database.budgetDao()
    private val recurringBillDao = database.recurringBillDao()

    // 1. Account Operations
    val allAccounts: Flow<List<AccountEntity>> = accountDao.getAllAccounts()

    fun getAccountById(id: Long): Flow<AccountEntity?> = accountDao.getAccountById(id)

    suspend fun getAccountByIdSync(id: Long): AccountEntity? = accountDao.getAccountByIdSync(id)

    suspend fun insertAccount(account: AccountEntity): Long = accountDao.insert(account)

    suspend fun updateAccount(account: AccountEntity) = accountDao.update(account)

    suspend fun deleteAccount(account: AccountEntity) = accountDao.delete(account)

    /**
     * Query: Saldo per akun.
     */
    val accountBalances: Flow<List<AccountBalance>> = accountDao.getAccountBalances()

    fun getAccountBalance(accountId: Long): Flow<Double?> = accountDao.getAccountBalance(accountId)

    // 2. Category Operations
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.getAllCategories()

    fun getCategoriesByType(type: String): Flow<List<CategoryEntity>> = categoryDao.getCategoriesByType(type)

    fun getCategoryNamesByType(type: String): Flow<List<String>> = categoryDao.getCategoryNamesByType(type)

    suspend fun insertCategory(category: CategoryEntity): Long = categoryDao.insert(category)

    suspend fun deleteCategory(category: CategoryEntity) = categoryDao.delete(category)

    suspend fun deleteCategoryById(id: Long) = categoryDao.deleteCustomById(id)

    suspend fun getCategoryByName(name: String): CategoryEntity? = categoryDao.getCategoryByName(name)

    // 3. Transaction Operations
    val allTransactions: Flow<List<TransactionItem>> = transactionDao.getAllTransactions()
        .map { list -> list.map { it.toDomain() } }

    fun getRecentTransactions(limit: Int = 10): Flow<List<TransactionItem>> {
        return transactionDao.getRecentTransactions(limit)
            .map { list -> list.map { it.toDomain() } }
    }

    fun getTransactionsBetween(startMillis: Long, endMillis: Long): Flow<List<TransactionItem>> {
        return transactionDao.getTransactionsBetween(startMillis, endMillis)
            .map { list -> list.map { it.toDomain() } }
    }

    suspend fun getTransactionsBetweenSync(startMillis: Long, endMillis: Long): List<TransactionItem> {
        return transactionDao.getTransactionsBetweenSync(startMillis, endMillis).map { it.toDomain() }
    }

    fun getTransactionsByAccount(accountId: Long): Flow<List<TransactionItem>> {
        return transactionDao.getTransactionsByAccount(accountId).map { list -> list.map { it.toDomain() } }
    }

    suspend fun insertTransaction(
        item: TransactionItem,
        accountId: Long = 1,
        categoryId: Long = 1
    ): Long {
        val cat = categoryDao.getCategoryByName(item.category)
        val resolvedCatId = cat?.id ?: categoryId
        return transactionDao.insert(
            TransactionEntity(
                id = item.id,
                title = item.title,
                amount = item.amount,
                type = item.type.name,
                accountId = accountId,
                categoryId = resolvedCatId,
                category = item.category,
                paymentMethod = item.paymentMethod,
                dateMillis = item.dateMillis,
                notes = item.notes
            )
        )
    }

    suspend fun insertTransactionEntity(entity: TransactionEntity): Long {
        return transactionDao.insert(entity)
    }

    suspend fun updateTransaction(item: TransactionItem) {
        val cat = categoryDao.getCategoryByName(item.category)
        val resolvedCatId = cat?.id ?: 1
        transactionDao.update(
            TransactionEntity(
                id = item.id,
                title = item.title,
                amount = item.amount,
                type = item.type.name,
                accountId = 1,
                categoryId = resolvedCatId,
                category = item.category,
                paymentMethod = item.paymentMethod,
                dateMillis = item.dateMillis,
                notes = item.notes
            )
        )
    }

    suspend fun updateTransactionEntity(entity: TransactionEntity) {
        transactionDao.update(entity)
    }

    suspend fun deleteTransaction(item: TransactionItem) {
        transactionDao.deleteById(item.id)
    }

    suspend fun deleteTransactionById(id: Long) {
        transactionDao.deleteById(id)
    }

    /**
     * Query: Total income/expense per rentang tanggal.
     */
    fun getTotalByTypeBetween(startMillis: Long, endMillis: Long): Flow<List<TypeTotal>> {
        return transactionDao.getTotalByTypeBetween(startMillis, endMillis)
    }

    fun getTotalForTypeBetween(type: String, startMillis: Long, endMillis: Long): Flow<Double> {
        return transactionDao.getTotalForTypeBetween(type, startMillis, endMillis)
    }

    /**
     * Query: Total expense per kategori per rentang tanggal.
     */
    fun getExpensesByCategoryBetween(startMillis: Long, endMillis: Long): Flow<List<CategoryExpense>> {
        return transactionDao.getExpensesByCategoryBetween(startMillis, endMillis)
    }

    // 4. Budget Operations
    fun getBudgetsForMonth(monthYear: String): Flow<List<BudgetItem>> {
        return budgetDao.getBudgetsForMonth(monthYear)
            .map { list -> list.map { it.toDomain() } }
    }

    suspend fun getBudgetsForMonthSync(monthYear: String): List<BudgetItem> {
        return budgetDao.getBudgetsForMonthSync(monthYear).map { it.toDomain() }
    }

    suspend fun insertOrUpdateBudget(item: BudgetItem): Long {
        val cat = categoryDao.getCategoryByName(item.category)
        return budgetDao.insert(BudgetEntity.fromDomain(item, categoryId = cat?.id ?: 0))
    }

    suspend fun deleteBudget(item: BudgetItem) {
        budgetDao.deleteById(item.id)
    }

    fun getBudgetSettingsForMonth(monthYear: String): Flow<BudgetSettingsEntity?> {
        return budgetDao.getBudgetSettingsForMonth(monthYear)
    }

    suspend fun getBudgetSettingsForMonthSync(monthYear: String): BudgetSettingsEntity? {
        return budgetDao.getBudgetSettingsForMonthSync(monthYear)
    }

    suspend fun saveBudgetSettings(settings: BudgetSettingsEntity): Long {
        return budgetDao.insertOrUpdateBudgetSettings(settings)
    }

    // 5. Recurring Bills Operations
    val allRecurringBills: Flow<List<RecurringBillItem>> = recurringBillDao.getAllBills()
        .map { list -> list.map { it.toDomain() } }

    suspend fun getAllRecurringBillsSync(): List<RecurringBillItem> {
        return recurringBillDao.getAllBillsSync().map { it.toDomain() }
    }

    suspend fun insertOrUpdateBill(bill: RecurringBillItem): Long {
        return recurringBillDao.insert(RecurringBillEntity.fromDomain(bill))
    }

    suspend fun deleteBill(bill: RecurringBillItem) {
        recurringBillDao.delete(RecurringBillEntity.fromDomain(bill))
    }

    suspend fun updateBillPaidStatus(id: Long, isPaid: Boolean, monthYear: String) {
        recurringBillDao.updatePaidStatus(id, isPaid, monthYear)
    }
}

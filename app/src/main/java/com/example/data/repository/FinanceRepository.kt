package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.RecurringBillEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.BudgetItem
import com.example.data.model.RecurringBillItem
import com.example.data.model.TransactionItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FinanceRepository(private val database: AppDatabase) {

    private val transactionDao = database.transactionDao()
    private val budgetDao = database.budgetDao()
    private val recurringBillDao = database.recurringBillDao()
    private val categoryDao = database.categoryDao()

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

    suspend fun insertTransaction(item: TransactionItem): Long {
        return transactionDao.insert(TransactionEntity.fromDomain(item))
    }

    suspend fun updateTransaction(item: TransactionItem) {
        transactionDao.update(TransactionEntity.fromDomain(item))
    }

    suspend fun deleteTransaction(item: TransactionItem) {
        transactionDao.delete(TransactionEntity.fromDomain(item))
    }

    suspend fun deleteTransactionById(id: Long) {
        transactionDao.deleteById(id)
    }

    // Budgets
    fun getBudgetsForMonth(monthYear: String): Flow<List<BudgetItem>> {
        return budgetDao.getBudgetsForMonth(monthYear)
            .map { list -> list.map { it.toDomain() } }
    }

    suspend fun getBudgetsForMonthSync(monthYear: String): List<BudgetItem> {
        return budgetDao.getBudgetsForMonthSync(monthYear).map { it.toDomain() }
    }

    suspend fun insertOrUpdateBudget(item: BudgetItem): Long {
        return budgetDao.insert(BudgetEntity.fromDomain(item))
    }

    suspend fun deleteBudget(item: BudgetItem) {
        budgetDao.delete(BudgetEntity.fromDomain(item))
    }

    // Recurring Bills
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

    // Custom & System Categories
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.getAllCategories()

    fun getCategoriesByType(type: String): Flow<List<CategoryEntity>> {
        return categoryDao.getCategoriesByType(type)
    }

    fun getCategoryNamesByType(type: String): Flow<List<String>> {
        return categoryDao.getCategoryNamesByType(type)
    }

    suspend fun insertCategory(category: CategoryEntity): Long {
        return categoryDao.insert(category)
    }

    suspend fun deleteCategory(id: Long) {
        categoryDao.deleteCustomById(id)
    }

    suspend fun seedDefaultCategoriesIfEmpty(defaultCategories: List<CategoryEntity>) {
        categoryDao.insertAll(defaultCategories)
    }
}

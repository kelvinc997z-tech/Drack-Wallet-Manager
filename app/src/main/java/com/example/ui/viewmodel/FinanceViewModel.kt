package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.BudgetSettingsEntity
import com.example.data.local.CategoryEntity
import com.example.data.model.BudgetItem
import com.example.data.model.FinanceConstants
import com.example.data.model.RecurringBillItem
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.repository.FinanceRepository
import com.example.notification.BillNotificationHelper
import com.example.report.PdfReportGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class MonthFilter(
    val year: Int,
    val month: Int // 0-indexed (0 = Jan, 9 = Oct)
) {
    val monthYearKey: String
        get() = String.format("%02d-%d", month + 1, year)

    val displayName: String
        get() {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            return SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(cal.time)
        }

    val startMillis: Long
        get() {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }

    val endMillis: Long
        get() {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }
            return cal.timeInMillis
        }
}

data class FinancialSummary(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netBalance: Double = 0.0,
    val savingsPercentage: Float = 0f,
    val categoryExpenses: Map<String, Double> = emptyMap(),
    val totalBudgetLimit: Double = 0.0,
    val totalBudgetSpent: Double = 0.0,
    val budgetUsagePercent: Float = 0f,
    val unpaidBillsCount: Int = 0,
    val unpaidBillsTotal: Double = 0.0
)

class FinanceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: FinanceRepository

    init {
        val database = AppDatabase.getInstance(application)
        repository = FinanceRepository(database)
    }

    private val nowCal = Calendar.getInstance()
    private val _currentFilter = MutableStateFlow(
        MonthFilter(
            year = nowCal.get(Calendar.YEAR),
            month = nowCal.get(Calendar.MONTH)
        )
    )
    val currentFilter: StateFlow<MonthFilter> = _currentFilter.asStateFlow()

    // Monthly transactions
    val monthlyTransactions: StateFlow<List<TransactionItem>> = _currentFilter
        .flatMapLatest { filter ->
            repository.getTransactionsBetween(filter.startMillis, filter.endMillis)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // Recent transactions pulling reactive flow from Room database
    val recentTransactions: StateFlow<List<TransactionItem>> = repository.getRecentTransactions(20)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // Monthly budgets
    val monthlyBudgets: StateFlow<List<BudgetItem>> = _currentFilter
        .flatMapLatest { filter ->
            repository.getBudgetsForMonth(filter.monthYearKey)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // Monthly Budget Settings (Thresholds, Alerts, Global Limit)
    val monthlyBudgetSettings: StateFlow<BudgetSettingsEntity?> = _currentFilter
        .flatMapLatest { filter ->
            repository.getBudgetSettingsForMonth(filter.monthYearKey)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    // Recurring Bills
    val recurringBills: StateFlow<List<RecurringBillItem>> = repository.allRecurringBills
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // Accounts and Balances from Room
    val accounts: StateFlow<List<com.example.data.local.AccountEntity>> = repository.allAccounts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val accountBalances: StateFlow<List<com.example.data.local.AccountBalance>> = repository.accountBalances
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // Category expenses directly calculated from transactions per month
    val categoryExpensesForCurrentMonth: StateFlow<List<com.example.data.local.CategoryExpense>> = _currentFilter
        .flatMapLatest { filter ->
            repository.getExpensesByCategoryBetween(filter.startMillis, filter.endMillis)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // Custom & System Categories Flow
    val allCategories: StateFlow<List<CategoryEntity>> = repository.allCategories
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val expenseCategories: StateFlow<List<String>> = repository.getCategoriesByType("EXPENSE")
        .map { list ->
            val names = list.map { it.name }
            if (names.isEmpty()) FinanceConstants.EXPENSE_CATEGORIES else names
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = FinanceConstants.EXPENSE_CATEGORIES
        )

    val incomeCategories: StateFlow<List<String>> = repository.getCategoriesByType("INCOME")
        .map { list ->
            val names = list.map { it.name }
            if (names.isEmpty()) FinanceConstants.INCOME_CATEGORIES else names
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = FinanceConstants.INCOME_CATEGORIES
        )

    // Calculated summary
    val financialSummary: StateFlow<FinancialSummary> = combine(
        monthlyTransactions,
        monthlyBudgets,
        recurringBills
    ) { txs, budgets, bills ->
        val income = txs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val expense = txs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val net = income - expense
        val savingsPct = if (income > 0) ((net / income).coerceIn(0.0, 1.0) * 100).toFloat() else 0f

        val catExpenses = mutableMapOf<String, Double>()
        txs.filter { it.type == TransactionType.EXPENSE }.forEach { tx ->
            val prev = catExpenses[tx.category] ?: 0.0
            catExpenses[tx.category] = prev + tx.amount
        }

        // Overall budget
        val overallBudget = budgets.find { it.category == "Semua Kategori" }
        val budgetLimit = overallBudget?.monthlyLimit ?: budgets.sumOf { it.monthlyLimit }
        val budgetSpent = expense
        val usagePct = if (budgetLimit > 0) (budgetSpent / budgetLimit).toFloat() else 0f

        val unpaid = bills.filter { !it.isPaidThisMonth }
        val unpaidTotal = unpaid.sumOf { it.amount }

        FinancialSummary(
            totalIncome = income,
            totalExpense = expense,
            netBalance = net,
            savingsPercentage = savingsPct,
            categoryExpenses = catExpenses,
            totalBudgetLimit = budgetLimit,
            totalBudgetSpent = budgetSpent,
            budgetUsagePercent = usagePct,
            unpaidBillsCount = unpaid.size,
            unpaidBillsTotal = unpaidTotal
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = FinancialSummary()
    )

    // PDF state
    private val _lastGeneratedPdf = MutableStateFlow<File?>(null)
    val lastGeneratedPdf: StateFlow<File?> = _lastGeneratedPdf.asStateFlow()

    private val _isGeneratingPdf = MutableStateFlow(false)
    val isGeneratingPdf: StateFlow<Boolean> = _isGeneratingPdf.asStateFlow()

    fun nextMonth() {
        val curr = _currentFilter.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, curr.year)
            set(Calendar.MONTH, curr.month)
            add(Calendar.MONTH, 1)
        }
        _currentFilter.value = MonthFilter(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    fun previousMonth() {
        val curr = _currentFilter.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, curr.year)
            set(Calendar.MONTH, curr.month)
            add(Calendar.MONTH, -1)
        }
        _currentFilter.value = MonthFilter(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    fun resetToCurrentMonth() {
        val cal = Calendar.getInstance()
        _currentFilter.value = MonthFilter(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    fun addTransaction(
        title: String,
        amount: Double,
        type: TransactionType,
        category: String,
        paymentMethod: String,
        dateMillis: Long = System.currentTimeMillis(),
        notes: String = ""
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertTransaction(
                TransactionItem(
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    paymentMethod = paymentMethod,
                    dateMillis = dateMillis,
                    notes = notes
                )
            )
        }
    }

    fun updateTransaction(item: TransactionItem) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateTransaction(item)
        }
    }

    fun deleteTransaction(item: TransactionItem) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTransaction(item)
        }
    }

    fun saveBudget(category: String, monthlyLimit: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val filter = _currentFilter.value
            repository.insertOrUpdateBudget(
                BudgetItem(
                    category = category,
                    monthlyLimit = monthlyLimit,
                    monthYear = filter.monthYearKey
                )
            )
        }
    }

    fun deleteBudget(item: BudgetItem) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteBudget(item)
        }
    }

    fun saveBudgetSettings(
        overallMonthlyBudget: Double,
        alertThresholdPercent: Int = 80,
        isAlertEnabled: Boolean = true,
        carryOverRemaining: Boolean = false
    ) {
        val filter = _currentFilter.value
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getBudgetSettingsForMonthSync(filter.monthYearKey)
            repository.saveBudgetSettings(
                BudgetSettingsEntity(
                    id = existing?.id ?: 0,
                    monthYear = filter.monthYearKey,
                    overallMonthlyBudget = overallMonthlyBudget,
                    alertThresholdPercent = alertThresholdPercent,
                    isAlertEnabled = isAlertEnabled,
                    carryOverRemaining = carryOverRemaining,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun addRecurringBill(
        title: String,
        amount: Double,
        dueDay: Int,
        category: String,
        reminderDays: Int = 3,
        notes: String = ""
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertOrUpdateBill(
                RecurringBillItem(
                    title = title,
                    amount = amount,
                    dueDay = dueDay,
                    category = category,
                    isPaidThisMonth = false,
                    reminderDaysBefore = reminderDays,
                    notes = notes
                )
            )
        }
    }

    fun deleteRecurringBill(item: RecurringBillItem) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteBill(item)
        }
    }

    fun payRecurringBill(bill: RecurringBillItem, recordAsExpense: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val filter = _currentFilter.value
            repository.updateBillPaidStatus(bill.id, isPaid = true, monthYear = filter.monthYearKey)

            if (recordAsExpense) {
                repository.insertTransaction(
                    TransactionItem(
                        title = "Bayar: ${bill.title}",
                        amount = bill.amount,
                        type = TransactionType.EXPENSE,
                        category = bill.category,
                        paymentMethod = "Transfer Bank",
                        dateMillis = System.currentTimeMillis(),
                        notes = "Pembayaran tagihan rutin ${bill.title} (${filter.displayName})"
                    )
                )
            }
        }
    }

    fun testBillNotification(context: Context, bill: RecurringBillItem? = null) {
        if (bill != null) {
            val cal = Calendar.getInstance()
            val currentDay = cal.get(Calendar.DAY_OF_MONTH)
            val isOverdue = currentDay > bill.dueDay && !bill.isPaidThisMonth
            BillNotificationHelper.sendBillReminder(
                context = context,
                billId = bill.id,
                billTitle = bill.title,
                amount = bill.amount,
                dueDay = bill.dueDay,
                isOverdue = isOverdue
            )
        } else {
            BillNotificationHelper.sendTestNotification(context)
        }
    }

    fun generatePdfReport(context: Context, onGenerated: (File) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            _isGeneratingPdf.value = true
            try {
                val filter = _currentFilter.value
                val txs = repository.getTransactionsBetweenSync(filter.startMillis, filter.endMillis)
                val budgets = repository.getBudgetsForMonthSync(filter.monthYearKey)

                val file = PdfReportGenerator.generateMonthlyReport(
                    context = context,
                    monthYearTitle = filter.displayName,
                    transactions = txs,
                    budgets = budgets
                )
                _lastGeneratedPdf.value = file
                viewModelScope.launch(Dispatchers.Main) {
                    onGenerated(file)
                }
            } finally {
                _isGeneratingPdf.value = false
            }
        }
    }

    fun clearLastPdf() {
        _lastGeneratedPdf.value = null
    }

    private var lastInsertedTransactionId: Long? = null

    fun addTransactionWithAccount(
        title: String,
        amount: Double,
        type: TransactionType,
        accountId: Long,
        category: String,
        paymentMethod: String = "Kas Utama",
        dateMillis: Long = System.currentTimeMillis(),
        notes: String = "",
        onSaved: ((Long) -> Unit)? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val item = TransactionItem(
                title = title.ifBlank { category },
                amount = amount,
                type = type,
                category = category,
                paymentMethod = paymentMethod,
                dateMillis = dateMillis,
                notes = notes
            )
            val id = repository.insertTransaction(item, accountId = accountId)
            lastInsertedTransactionId = id
            viewModelScope.launch(Dispatchers.Main) {
                onSaved?.invoke(id)
            }
        }
    }

    fun undoLastTransaction(onSuccess: (() -> Unit)? = null) {
        val id = lastInsertedTransactionId ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTransaction(TransactionItem(id = id, title = "", amount = 0.0, type = TransactionType.EXPENSE, category = ""))
            lastInsertedTransactionId = null
            viewModelScope.launch(Dispatchers.Main) {
                onSuccess?.invoke()
            }
        }
    }

    // 6-month historical cashflow for ReportsScreen bar chart
    val sixMonthCashflow: StateFlow<List<MonthCashflowData>> = recentTransactions.map { _ ->
        calculateSixMonthHistory()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    suspend fun calculateSixMonthHistory(): List<MonthCashflowData> {
        val list = mutableListOf<MonthCashflowData>()
        val cal = Calendar.getInstance()
        val currentYear = cal.get(Calendar.YEAR)
        val currentMonth = cal.get(Calendar.MONTH)

        for (i in 5 downTo 0) {
            val mCal = Calendar.getInstance().apply {
                add(Calendar.MONTH, -i)
            }
            val y = mCal.get(Calendar.YEAR)
            val m = mCal.get(Calendar.MONTH)
            val label = SimpleDateFormat("MMM", Locale("id", "ID")).format(mCal.time)

            val startCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, y)
                set(Calendar.MONTH, m)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, y)
                set(Calendar.MONTH, m)
                set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }

            val txs = repository.getTransactionsBetweenSync(startCal.timeInMillis, endCal.timeInMillis)
            val inc = txs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
            val exp = txs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }

            list.add(
                MonthCashflowData(
                    year = y,
                    month = m,
                    label = label,
                    income = inc,
                    expense = exp,
                    isCurrent = (y == currentYear && m == currentMonth)
                )
            )
        }
        return list
    }

    fun addCustomCategory(
        name: String,
        type: String, // "EXPENSE" or "INCOME"
        colorHex: String = "#3B82F6",
        iconName: String = "receipt",
        onComplete: (() -> Unit)? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val entity = CategoryEntity(
                name = name.trim(),
                type = type,
                colorHex = colorHex,
                iconName = iconName,
                isDefault = false
            )
            repository.insertCategory(entity)
            viewModelScope.launch(Dispatchers.Main) {
                onComplete?.invoke()
            }
        }
    }

    fun deleteCustomCategory(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCategoryById(id)
        }
    }
}

data class MonthCashflowData(
    val year: Int,
    val month: Int,
    val label: String,
    val income: Double,
    val expense: Double,
    val isCurrent: Boolean
)


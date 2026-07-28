package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.Account
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.CurrencyItem
import com.example.data.model.Transaction
import com.example.data.repository.MoneyRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class BudgetHealth(
    val categoryName: String,
    val spent: Double,
    val limit: Double,
    val currency: String,
    val percentage: Float
)

class MoneyViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: MoneyRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = MoneyRepository(
            transactionDao = database.transactionDao(),
            accountDao = database.accountDao(),
            categoryDao = database.categoryDao(),
            budgetDao = database.budgetDao()
        )
    }

    val transactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<Account>> = repository.allAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<Budget>> = repository.allBudgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Base Currency (default MMK)
    private val _baseCurrency = MutableStateFlow("MMK")
    val baseCurrency: StateFlow<String> = _baseCurrency.asStateFlow()

    // Exchange rates map (code -> rateToUsd)
    private val _exchangeRates = MutableStateFlow<Map<String, Double>>(
        CurrencyItem.DEFAULT_CURRENCIES.associate { it.code to it.rateToUsd }
    )
    val exchangeRates: StateFlow<Map<String, Double>> = _exchangeRates.asStateFlow()

    // Search and Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterCategory = MutableStateFlow<String?>(null)
    val filterCategory: StateFlow<String?> = _filterCategory.asStateFlow()

    private val _filterType = MutableStateFlow<String?>(null) // EXPENSE, INCOME, TRANSFER
    val filterType: StateFlow<String?> = _filterType.asStateFlow()

    fun setBaseCurrency(code: String) {
        _baseCurrency.value = code
    }

    fun updateExchangeRate(code: String, rateToUsd: Double) {
        val updated = _exchangeRates.value.toMutableMap()
        updated[code] = rateToUsd
        _exchangeRates.value = updated
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterCategory(category: String?) {
        _filterCategory.value = category
    }

    fun setFilterType(type: String?) {
        _filterType.value = type
    }

    // Filtered Transactions
    val filteredTransactions: StateFlow<List<Transaction>> = combine(
        transactions,
        searchQuery,
        filterCategory,
        filterType
    ) { list, query, category, type ->
        list.filter { txn ->
            val matchesQuery = query.isBlank() || 
                txn.title.contains(query, ignoreCase = true) || 
                txn.note.contains(query, ignoreCase = true) ||
                txn.category.contains(query, ignoreCase = true) ||
                txn.accountName.contains(query, ignoreCase = true)
            val matchesCategory = category == null || txn.category == category
            val matchesType = type == null || txn.type == type
            matchesQuery && matchesCategory && matchesType
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Total Net Balance calculated in base currency
    val totalNetBalance: StateFlow<Double> = combine(
        accounts,
        baseCurrency,
        exchangeRates
    ) { accountList, baseCurr, rates ->
        accountList.sumOf { acc ->
            CurrencyItem.convert(acc.balance, acc.currency, baseCurr, rates)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Today's Income and Expense in base currency
    val todayIncomeExpense: StateFlow<Pair<Double, Double>> = combine(
        transactions,
        baseCurrency,
        exchangeRates
    ) { txnList, baseCurr, rates ->
        val calendar = Calendar.getInstance()
        val todayYear = calendar.get(Calendar.YEAR)
        val todayDay = calendar.get(Calendar.DAY_OF_YEAR)

        var income = 0.0
        var expense = 0.0

        txnList.forEach { txn ->
            val cal = Calendar.getInstance().apply { timeInMillis = txn.timestamp }
            if (cal.get(Calendar.YEAR) == todayYear && cal.get(Calendar.DAY_OF_YEAR) == todayDay) {
                val converted = CurrencyItem.convert(txn.amount, txn.currency, baseCurr, rates)
                if (txn.type == "INCOME") income += converted
                else if (txn.type == "EXPENSE") expense += converted
            }
        }
        Pair(income, expense)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Pair(0.0, 0.0))

    // Current Month's Total Income and Expense in base currency
    val monthlyIncomeExpense: StateFlow<Pair<Double, Double>> = combine(
        transactions,
        baseCurrency,
        exchangeRates
    ) { txnList, baseCurr, rates ->
        val calendar = Calendar.getInstance()
        val currentYear = calendar.get(Calendar.YEAR)
        val currentMonth = calendar.get(Calendar.MONTH)

        var income = 0.0
        var expense = 0.0

        txnList.forEach { txn ->
            val cal = Calendar.getInstance().apply { timeInMillis = txn.timestamp }
            if (cal.get(Calendar.YEAR) == currentYear && cal.get(Calendar.MONTH) == currentMonth) {
                val converted = CurrencyItem.convert(txn.amount, txn.currency, baseCurr, rates)
                if (txn.type == "INCOME") income += converted
                else if (txn.type == "EXPENSE") expense += converted
            }
        }
        Pair(income, expense)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Pair(0.0, 0.0))

    // Expense Category Breakdown (Category Name -> Total Amount in base currency)
    val categoryBreakdown: StateFlow<Map<String, Double>> = combine(
        transactions,
        baseCurrency,
        exchangeRates
    ) { txnList, baseCurr, rates ->
        val map = mutableMapOf<String, Double>()
        txnList.filter { it.type == "EXPENSE" }.forEach { txn ->
            val converted = CurrencyItem.convert(txn.amount, txn.currency, baseCurr, rates)
            map[txn.category] = (map[txn.category] ?: 0.0) + converted
        }
        map
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Budget Health List
    val budgetHealthList: StateFlow<List<BudgetHealth>> = combine(
        budgets,
        transactions,
        baseCurrency,
        exchangeRates
    ) { budgetList, txnList, baseCurr, rates ->
        val calendar = Calendar.getInstance()
        val currentYear = calendar.get(Calendar.YEAR)
        val currentMonth = calendar.get(Calendar.MONTH)

        budgetList.map { budget ->
            val spentInBase = txnList.filter { txn ->
                txn.type == "EXPENSE" &&
                txn.category == budget.categoryName &&
                Calendar.getInstance().apply { timeInMillis = txn.timestamp }.run {
                    get(Calendar.YEAR) == currentYear && get(Calendar.MONTH) == currentMonth
                }
            }.sumOf { CurrencyItem.convert(it.amount, it.currency, baseCurr, rates) }

            val limitInBase = CurrencyItem.convert(budget.monthlyLimit, budget.currency, baseCurr, rates)
            val pct = if (limitInBase > 0) (spentInBase / limitInBase).toFloat().coerceIn(0f, 2f) else 0f

            BudgetHealth(
                categoryName = budget.categoryName,
                spent = spentInBase,
                limit = limitInBase,
                currency = baseCurr,
                percentage = pct
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addTransaction(
        title: String,
        amount: Double,
        currency: String,
        type: String,
        category: String,
        accountName: String,
        targetAccountName: String? = null,
        note: String = "",
        timestamp: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            val txn = Transaction(
                title = title,
                amount = amount,
                currency = currency,
                type = type,
                category = category,
                accountName = accountName,
                targetAccountName = targetAccountName,
                note = note,
                timestamp = timestamp
            )
            repository.addTransaction(txn)
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    fun addAccount(name: String, type: String, balance: Double, currency: String, colorHex: String) {
        viewModelScope.launch {
            repository.insertAccount(
                Account(name = name, type = type, balance = balance, currency = currency, colorHex = colorHex)
            )
        }
    }

    fun updateAccount(account: Account) {
        viewModelScope.launch {
            repository.updateAccount(account)
        }
    }

    fun deleteAccount(account: Account) {
        viewModelScope.launch {
            repository.deleteAccount(account)
        }
    }

    fun addBudget(categoryName: String, monthlyLimit: Double, currency: String) {
        viewModelScope.launch {
            repository.insertBudget(
                Budget(categoryName = categoryName, monthlyLimit = monthlyLimit, currency = currency)
            )
        }
    }

    fun deleteBudget(budget: Budget) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
        }
    }

    // Export Data to JSON string
    fun exportDataToJson(): String {
        val root = JSONObject()
        val txnsArray = JSONArray()
        transactions.value.forEach { txn ->
            val obj = JSONObject().apply {
                put("title", txn.title)
                put("amount", txn.amount)
                put("currency", txn.currency)
                put("type", txn.type)
                put("category", txn.category)
                put("accountName", txn.accountName)
                put("targetAccountName", txn.targetAccountName ?: "")
                put("note", txn.note)
                put("timestamp", txn.timestamp)
            }
            txnsArray.put(obj)
        }
        root.put("transactions", txnsArray)
        return root.toString(2)
    }

    fun importDataFromJson(jsonString: String) {
        viewModelScope.launch {
            try {
                val root = JSONObject(jsonString)
                if (root.has("transactions")) {
                    val txnsArray = root.getJSONArray("transactions")
                    for (i in 0 until txnsArray.length()) {
                        val obj = txnsArray.getJSONObject(i)
                        addTransaction(
                            title = obj.getString("title"),
                            amount = obj.getDouble("amount"),
                            currency = obj.optString("currency", "MMK"),
                            type = obj.optString("type", "EXPENSE"),
                            category = obj.optString("category", "Other"),
                            accountName = obj.optString("accountName", "Cash Wallet"),
                            targetAccountName = if (obj.has("targetAccountName") && obj.getString("targetAccountName").isNotBlank()) obj.getString("targetAccountName") else null,
                            note = obj.optString("note", ""),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                        )
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}

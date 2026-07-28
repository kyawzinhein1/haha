package com.example.data.repository

import com.example.data.dao.AccountDao
import com.example.data.dao.BudgetDao
import com.example.data.dao.CategoryDao
import com.example.data.dao.TransactionDao
import com.example.data.model.Account
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.CurrencyItem
import com.example.data.model.Transaction
import kotlinx.coroutines.flow.Flow

class MoneyRepository(
    private val transactionDao: TransactionDao,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val budgetDao: BudgetDao
) {
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()
    val allAccounts: Flow<List<Account>> = accountDao.getAllAccounts()
    val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()
    val allBudgets: Flow<List<Budget>> = budgetDao.getAllBudgets()

    suspend fun addTransaction(transaction: Transaction) {
        transactionDao.insertTransaction(transaction)

        // Adjust Account Balances
        val account = accountDao.getAccountByName(transaction.accountName)
        if (account != null) {
            when (transaction.type) {
                "EXPENSE" -> {
                    val convertedAmount = CurrencyItem.convert(
                        amount = transaction.amount,
                        fromCurrency = transaction.currency,
                        toCurrency = account.currency,
                        rates = emptyMap()
                    )
                    val newBalance = account.balance - convertedAmount
                    accountDao.updateAccount(account.copy(balance = newBalance))
                }
                "INCOME" -> {
                    val convertedAmount = CurrencyItem.convert(
                        amount = transaction.amount,
                        fromCurrency = transaction.currency,
                        toCurrency = account.currency,
                        rates = emptyMap()
                    )
                    val newBalance = account.balance + convertedAmount
                    accountDao.updateAccount(account.copy(balance = newBalance))
                }
                "TRANSFER" -> {
                    val convertedSource = CurrencyItem.convert(
                        amount = transaction.amount,
                        fromCurrency = transaction.currency,
                        toCurrency = account.currency,
                        rates = emptyMap()
                    )
                    accountDao.updateAccount(account.copy(balance = account.balance - convertedSource))

                    if (!transaction.targetAccountName.isNullOrBlank()) {
                        val targetAccount = accountDao.getAccountByName(transaction.targetAccountName)
                        if (targetAccount != null) {
                            val convertedTarget = CurrencyItem.convert(
                                amount = transaction.amount,
                                fromCurrency = transaction.currency,
                                toCurrency = targetAccount.currency,
                                rates = emptyMap()
                            )
                            accountDao.updateAccount(targetAccount.copy(balance = targetAccount.balance + convertedTarget))
                        }
                    }
                }
            }
        }
    }

    suspend fun deleteTransaction(transaction: Transaction) {
        transactionDao.deleteTransaction(transaction)
    }

    suspend fun insertAccount(account: Account) {
        accountDao.insertAccount(account)
    }

    suspend fun updateAccount(account: Account) {
        accountDao.updateAccount(account)
    }

    suspend fun deleteAccount(account: Account) {
        accountDao.deleteAccount(account)
    }

    suspend fun insertCategory(category: Category) {
        categoryDao.insertCategory(category)
    }

    suspend fun insertBudget(budget: Budget) {
        budgetDao.insertBudget(budget)
    }

    suspend fun updateBudget(budget: Budget) {
        budgetDao.updateBudget(budget)
    }

    suspend fun deleteBudget(budget: Budget) {
        budgetDao.deleteBudget(budget)
    }

    suspend fun clearAllData() {
        transactionDao.deleteAllTransactions()
    }
}

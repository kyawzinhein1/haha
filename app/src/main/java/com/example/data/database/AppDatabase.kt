package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.AccountDao
import com.example.data.dao.BudgetDao
import com.example.data.dao.CategoryDao
import com.example.data.dao.TransactionDao
import com.example.data.model.Account
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.Transaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Transaction::class, Account::class, Category::class, Budget::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "money_manager_db"
                )
                .addCallback(DatabaseCallback())
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        populateInitialData(database)
                    }
                }
            }
        }

        private suspend fun populateInitialData(db: AppDatabase) {
            // Default Accounts
            val defaultAccounts = listOf(
                Account(name = "KBZPay", type = "E-WALLET", balance = 850000.0, currency = "MMK", colorHex = "#2563EB"),
                Account(name = "Cash Wallet", type = "CASH", balance = 320000.0, currency = "MMK", colorHex = "#10B981"),
                Account(name = "KBZ Bank", type = "BANK", balance = 2450000.0, currency = "MMK", colorHex = "#1E40AF"),
                Account(name = "WavePay", type = "E-WALLET", balance = 410000.0, currency = "MMK", colorHex = "#F59E0B"),
                Account(name = "CB Bank", type = "BANK", balance = 1200000.0, currency = "MMK", colorHex = "#0284C7"),
                Account(name = "USD Travel Card", type = "BANK", balance = 500.0, currency = "USD", colorHex = "#8B5CF6")
            )
            db.accountDao().insertAccounts(defaultAccounts)

            // Default Categories
            val defaultCategories = listOf(
                Category(name = "Food & Dining", type = "EXPENSE", iconName = "Restaurant", colorHex = "#EF4444"),
                Category(name = "Shopping", type = "EXPENSE", iconName = "ShoppingBag", colorHex = "#F59E0B"),
                Category(name = "Transport", type = "EXPENSE", iconName = "DirectionsCar", colorHex = "#3B82F6"),
                Category(name = "Bills & Utilities", type = "EXPENSE", iconName = "Receipt", colorHex = "#8B5CF6"),
                Category(name = "Entertainment", type = "EXPENSE", iconName = "Movie", colorHex = "#EC4899"),
                Category(name = "Health & Medical", type = "EXPENSE", iconName = "LocalHospital", colorHex = "#06B6D4"),
                Category(name = "Salary & Income", type = "INCOME", iconName = "AttachMoney", colorHex = "#10B981"),
                Category(name = "Business Income", type = "INCOME", iconName = "BusinessCenter", colorHex = "#059669"),
                Category(name = "Gift & Bonus", type = "INCOME", iconName = "CardGiftcard", colorHex = "#14B8A6")
            )
            db.categoryDao().insertCategories(defaultCategories)

            // Default Budgets
            val defaultBudgets = listOf(
                Budget(categoryName = "Food & Dining", monthlyLimit = 400000.0, currency = "MMK"),
                Budget(categoryName = "Shopping", monthlyLimit = 300000.0, currency = "MMK"),
                Budget(categoryName = "Transport", monthlyLimit = 150000.0, currency = "MMK"),
                Budget(categoryName = "Bills & Utilities", monthlyLimit = 200000.0, currency = "MMK"),
                Budget(categoryName = "Entertainment", monthlyLimit = 100000.0, currency = "MMK")
            )
            db.budgetDao().insertBudgets(defaultBudgets)

            // Sample Initial Transactions
            val now = System.currentTimeMillis()
            val dayMs = 86400000L
            val initialTxns = listOf(
                Transaction(title = "Monthly Salary", amount = 1500000.0, currency = "MMK", type = "INCOME", category = "Salary & Income", accountName = "KBZ Bank", timestamp = now - 2 * dayMs, note = "Salary direct deposit"),
                Transaction(title = "Supermarket Grocery", amount = 85000.0, currency = "MMK", type = "EXPENSE", category = "Food & Dining", accountName = "KBZPay", timestamp = now - 1 * dayMs, note = "Weekly groceries"),
                Transaction(title = "Electric & Internet Bill", amount = 65000.0, currency = "MMK", type = "EXPENSE", category = "Bills & Utilities", accountName = "KBZPay", timestamp = now - 1 * dayMs, note = "Electricity bill"),
                Transaction(title = "Coffee & Lunch", amount = 18000.0, currency = "MMK", type = "EXPENSE", category = "Food & Dining", accountName = "Cash Wallet", timestamp = now, note = "Lunch with team"),
                Transaction(title = "Fuel refill", amount = 45000.0, currency = "MMK", type = "EXPENSE", category = "Transport", accountName = "WavePay", timestamp = now, note = "Car gasoline"),
                Transaction(title = "Freelance Design", amount = 200.0, currency = "USD", type = "INCOME", category = "Business Income", accountName = "USD Travel Card", timestamp = now - 3 * dayMs, note = "Client project")
            )
            initialTxns.forEach { db.transactionDao().insertTransaction(it) }
        }
    }
}

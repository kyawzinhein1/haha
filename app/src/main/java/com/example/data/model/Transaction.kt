package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val currency: String = "MMK", // e.g. MMK, USD, EUR, SGD, THB
    val type: String = "EXPENSE", // EXPENSE, INCOME, TRANSFER
    val category: String = "Food & Dining",
    val accountName: String = "Cash Wallet",
    val targetAccountName: String? = null, // Used for TRANSFER type
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

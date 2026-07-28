package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String = "E-WALLET", // CASH, E-WALLET, BANK
    val balance: Double = 0.0,
    val currency: String = "MMK",
    val colorHex: String = "#10B981"
)

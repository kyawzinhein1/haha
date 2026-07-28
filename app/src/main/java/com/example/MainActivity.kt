package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.PieChartOutline
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.components.AddTransactionSheet
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.CurrencyScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.MoneyManagerTheme
import com.example.ui.viewmodel.MoneyViewModel

enum class NavigationItem(
    val title: String,
    val icon: ImageVector
) {
    HOME("Home", Icons.Default.Home),
    ANALYTICS("Analytics", Icons.Default.BarChart),
    ACCOUNTS("Accounts", Icons.Default.Wallet),
    BUDGETS("Budgets", Icons.Default.PieChart),
    CURRENCY("Rates", Icons.Default.CurrencyExchange)
}

class MainActivity : ComponentActivity() {
    private val viewModel: MoneyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MoneyManagerTheme {
                var selectedTab by remember { mutableStateOf(NavigationItem.HOME) }
                var showAddSheet by remember { mutableStateOf(false) }

                val accounts by viewModel.accounts.collectAsState()
                val categories by viewModel.categories.collectAsState()
                val baseCurrency by viewModel.baseCurrency.collectAsState()

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar {
                            NavigationItem.entries.forEach { item ->
                                NavigationBarItem(
                                    selected = selectedTab == item,
                                    onClick = { selectedTab = item },
                                    icon = { Icon(item.icon, contentDescription = item.title) },
                                    label = { Text(item.title) }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (selectedTab) {
                            NavigationItem.HOME -> HomeScreen(
                                viewModel = viewModel,
                                onOpenAddSheet = { showAddSheet = true }
                            )
                            NavigationItem.ANALYTICS -> AnalyticsScreen(
                                viewModel = viewModel
                            )
                            NavigationItem.ACCOUNTS -> AccountsScreen(
                                viewModel = viewModel
                            )
                            NavigationItem.BUDGETS -> BudgetScreen(
                                viewModel = viewModel
                            )
                            NavigationItem.CURRENCY -> CurrencyScreen(
                                viewModel = viewModel
                            )
                        }
                    }

                    if (showAddSheet) {
                        AddTransactionSheet(
                            accounts = accounts,
                            categories = categories,
                            defaultCurrency = baseCurrency,
                            onDismiss = { showAddSheet = false },
                            onSave = { title, amount, currency, type, category, accountName, targetAccountName, note ->
                                viewModel.addTransaction(
                                    title = title,
                                    amount = amount,
                                    currency = currency,
                                    type = type,
                                    category = category,
                                    accountName = accountName,
                                    targetAccountName = targetAccountName,
                                    note = note
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

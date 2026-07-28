package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.Category
import com.example.data.model.CurrencyItem
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TransferBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionSheet(
    accounts: List<Account>,
    categories: List<Category>,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        amount: Double,
        currency: String,
        type: String,
        category: String,
        accountName: String,
        targetAccountName: String?,
        note: String
    ) -> Unit
) {
    var selectedType by remember { mutableStateOf("EXPENSE") } // EXPENSE, INCOME, TRANSFER
    var amountText by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var selectedCurrency by remember { mutableStateOf(defaultCurrency) }
    var selectedCategory by remember { mutableStateOf(categories.firstOrNull()?.name ?: "Food & Dining") }
    var selectedAccount by remember { mutableStateOf(accounts.firstOrNull()?.name ?: "Cash Wallet") }
    var selectedTargetAccount by remember { mutableStateOf(accounts.getOrNull(1)?.name ?: "KBZPay") }
    var noteInput by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(scrollState)
        ) {
            Text(
                text = "New Transaction",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Transaction Type Toggle (EXPENSE, INCOME, TRANSFER)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp)
            ) {
                listOf(
                    "EXPENSE" to "Expense",
                    "INCOME" to "Income",
                    "TRANSFER" to "Transfer"
                ).forEach { (typeKey, label) ->
                    val isSelected = selectedType == typeKey
                    val btnBg = when {
                        !isSelected -> Color.Transparent
                        typeKey == "EXPENSE" -> ExpenseRed
                        typeKey == "INCOME" -> IncomeGreen
                        else -> TransferBlue
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(btnBg)
                            .clickable { selectedType = typeKey }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Amount Input Field with Currency Selector
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.all { it.isDigit() || it == '.' }) {
                        amountText = input
                    }
                },
                label = { Text("Amount") },
                placeholder = { Text("0.00") },
                leadingIcon = {
                    Text(
                        text = CurrencyItem.DEFAULT_CURRENCIES.find { it.code == selectedCurrency }?.symbol ?: selectedCurrency,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Currency Selector Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CurrencyItem.DEFAULT_CURRENCIES) { curr ->
                    FilterChip(
                        selected = selectedCurrency == curr.code,
                        onClick = { selectedCurrency = curr.code },
                        label = { Text("${curr.symbol} ${curr.code}") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Title / Description
            OutlinedTextField(
                value = titleInput,
                onValueChange = { titleInput = it },
                label = { Text("Title / Merchant (e.g. Supermarket, Coffee, Salary)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Category Picker (Hidden if TRANSFER)
            if (selectedType != "TRANSFER") {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                val filteredCategories = categories.filter {
                    if (selectedType == "EXPENSE") it.type == "EXPENSE" else it.type == "INCOME"
                }.ifEmpty { categories }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredCategories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.name,
                            onClick = { selectedCategory = cat.name },
                            label = { Text(cat.name) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Category,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Account Picker
            Text(
                text = if (selectedType == "TRANSFER") "From Account" else "Account / Wallet",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(accounts) { acc ->
                    FilterChip(
                        selected = selectedAccount == acc.name,
                        onClick = { selectedAccount = acc.name },
                        label = { Text("${acc.name} (${acc.currency})") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            if (selectedType == "TRANSFER") {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "To Account",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(accounts.filter { it.name != selectedAccount }) { acc ->
                        FilterChip(
                            selected = selectedTargetAccount == acc.name,
                            onClick = { selectedTargetAccount = acc.name },
                            label = { Text("${acc.name} (${acc.currency})") }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Note
            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it },
                label = { Text("Note (Optional)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Save Button
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        val finalTitle = titleInput.ifBlank {
                            if (selectedType == "TRANSFER") "Transfer to $selectedTargetAccount" else selectedCategory
                        }
                        onSave(
                            finalTitle,
                            amt,
                            selectedCurrency,
                            selectedType,
                            if (selectedType == "TRANSFER") "Transfer" else selectedCategory,
                            selectedAccount,
                            if (selectedType == "TRANSFER") selectedTargetAccount else null,
                            noteInput
                        )
                        onDismiss()
                    }
                },
                enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Save Transaction",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

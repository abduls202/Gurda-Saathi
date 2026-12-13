package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseCategory
import com.example.data.local.ExpenseEntity
import com.example.data.preferences.AppSettings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GurdaGradientBanner
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandCyanGlow
import com.example.ui.theme.BrandEmeraldGlow
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.PositiveEmeraldContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun BudgetScreen(
    expenses: List<ExpenseEntity>,
    settings: AppSettings,
    onAddExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    val currentMonthExpenses = remember(expenses) {
        val now = Calendar.getInstance()
        val m = now.get(Calendar.MONTH)
        val y = now.get(Calendar.YEAR)
        expenses.filter {
            val c = Calendar.getInstance().apply { timeInMillis = it.dateMillis }
            c.get(Calendar.MONTH) == m && c.get(Calendar.YEAR) == y
        }
    }

    val monthlySpent = remember(currentMonthExpenses) { currentMonthExpenses.sumOf { it.amount } }
    val budgetRatio = if (settings.monthlyBudget > 0) {
        (monthlySpent / settings.monthlyBudget).toFloat().coerceIn(0f, 1f)
    } else 0f
    val remainingBudget = (settings.monthlyBudget - monthlySpent)

    val categoryTotals = remember(currentMonthExpenses) {
        ExpenseCategory.entries.map { cat ->
            cat to currentMonthExpenses.filter { it.category == cat.name }.sumOf { it.amount }
        }.filter { it.second > 0.0 }.sortedByDescending { it.second }
    }

    val filteredExpenses = remember(expenses, selectedCategory) {
        if (selectedCategory == null) expenses
        else expenses.filter { it.category == selectedCategory!!.name }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            GurdaGradientBanner {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Care & Dialysis Budget",
                            style = MaterialTheme.typography.titleLarge,
                            color = androidx.compose.ui.graphics.Color.White,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "This Month: ${settings.currencyCode} ${String.format(Locale.US, "%,.0f", monthlySpent)}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = androidx.compose.ui.graphics.Color(0xFFC2F5E4),
                        )
                        Text(
                            text = "Monthly Target: ${settings.currencyCode} ${String.format(Locale.US, "%,.0f", settings.monthlyBudget)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = androidx.compose.ui.graphics.Color(0xFFD0ECFF),
                        )
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("budget_add_expense_button"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
                Spacer(Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { budgetRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    color = if (remainingBudget < 0) MaterialTheme.colorScheme.error else BrandEmeraldGlow,
                    trackColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.25f),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (remainingBudget >= 0) {
                        "${settings.currencyCode} ${String.format(Locale.US, "%,.0f", remainingBudget)} remaining in monthly budget"
                    } else {
                        "${settings.currencyCode} ${String.format(Locale.US, "%,.0f", -remainingBudget)} over monthly budget"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = androidx.compose.ui.graphics.Color.White,
                )
            }
        }

        if (categoryTotals.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Monthly Breakdown by Category", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        val maxAmt = (categoryTotals.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
                        categoryTotals.forEachIndexed { idx, (cat, total) ->
                            val ratio = (total / maxAmt).toFloat().coerceIn(0.05f, 1f)
                            val barColor = if (idx % 2 == 0) BrandEmeraldGlow else BrandCyanGlow
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(cat.label, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "${settings.currencyCode} ${String.format(Locale.US, "%,.0f", total)}",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                            ) {
                                drawRoundRect(
                                    color = barColor.copy(alpha = 0.18f),
                                    topLeft = Offset.Zero,
                                    size = size,
                                    cornerRadius = CornerRadius(6f, 6f),
                                )
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset.Zero,
                                    size = Size(size.width * ratio, size.height),
                                    cornerRadius = CornerRadius(6f, 6f),
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }
        }

        item {
            SectionTitleRow(
                title = "Expense Ledger (${filteredExpenses.size})",
                subtitle = "Track dialysis sessions, medicines, labs & transport",
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All") },
                    modifier = Modifier.testTag("expense_filter_all"),
                )
                ExpenseCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        modifier = Modifier.testTag("expense_filter_${cat.name.lowercase()}"),
                    )
                }
            }
        }

        if (filteredExpenses.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = "No expenses recorded",
                    description = "Log dialysis session fees, injections, medicines, lab tests, and transport to keep monthly medical costs organized.",
                    action = {
                        Button(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.testTag("empty_add_expense_button"),
                        ) { Text("Add Expense") }
                    },
                )
            }
        } else {
            items(filteredExpenses, key = { it.id }) { expense ->
                val cat = ExpenseCategory.entries.firstOrNull { it.name == expense.category } ?: ExpenseCategory.OTHER
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(expense.title, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StatusPill(
                                    text = cat.label,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text(
                                    text = dateFmt.format(Date(expense.dateMillis)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (expense.notes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = expense.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${settings.currencyCode} ${String.format(Locale.US, "%,.0f", expense.amount)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            IconButton(
                                onClick = { onDeleteExpense(expense.id) },
                                modifier = Modifier.testTag("delete_expense_${expense.id}"),
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete expense")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddExpenseDialog(
            currencyCode = settings.currencyCode,
            onDismiss = { showAddDialog = false },
            onSave = {
                onAddExpense(it)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun AddExpenseDialog(
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (ExpenseEntity) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExpenseCategory.DIALYSIS) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Care Expense") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Description (e.g., Dialysis Session #14)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_title_input"),
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount ($currencyCode)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_amount_input"),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Center (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && amt > 0.0) {
                        onSave(
                            ExpenseEntity(
                                title = title.trim(),
                                category = category.name,
                                amount = amt,
                                dateMillis = System.currentTimeMillis(),
                                notes = notes.trim(),
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_expense_confirm_button"),
            ) { Text("Save Expense") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

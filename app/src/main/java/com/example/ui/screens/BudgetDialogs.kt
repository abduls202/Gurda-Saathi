package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AllowanceCycle
import com.example.data.local.ExpenseCategory
import com.example.data.local.ExpenseEntity
import com.example.data.local.SavingsEntryEntity
import com.example.data.preferences.defaultNextAllowanceMillis
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddExpenseDialog(
    currencyCode: String,
    initialCategory: ExpenseCategory = ExpenseCategory.DIALYSIS,
    onDismiss: () -> Unit,
    onSave: (ExpenseEntity) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(initialCategory) }
    var notes by remember { mutableStateOf("") }

    val isFood = category == ExpenseCategory.FOOD

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isFood) "Log Food & Meal Spend" else "Record Spend / Meal")
        },
        text = {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, maxLines = 1) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = {
                        Text(
                            if (isFood) "What did you eat? (e.g., Oats, Tea & Sandwich)"
                            else "What did you spend on?"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_title_input"),
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount ($currencyCode)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input"),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = {
                        Text(
                            if (isFood) "Meal details / potassium notes (optional)"
                            else "Notes / Place (optional)"
                        )
                    },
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
            ) { Text(if (isFood) "Save Meal" else "Save Spend") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddSavingsDialog(
    currencyCode: String,
    defaultCycle: String,
    suggestedUnspentAmount: Double,
    onDismiss: () -> Unit,
    onSave: (SavingsEntryEntity) -> Unit,
) {
    val initialCycle = AllowanceCycle.entries.firstOrNull { it.name == defaultCycle } ?: AllowanceCycle.WEEKLY
    var cycle by remember { mutableStateOf(initialCycle) }
    var title by remember { mutableStateOf("${initialCycle.label} Savings") }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Savings") },
        text = {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Track money you saved from your weekly, monthly, or yearly allowance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AllowanceCycle.entries.forEach { item ->
                        FilterChip(
                            selected = cycle == item,
                            onClick = {
                                cycle = item
                                if (title.endsWith("Savings")) {
                                    title = "${item.label} Savings"
                                }
                            },
                            label = { Text(item.label) },
                        )
                    }
                }
                if (suggestedUnspentAmount > 0.0) {
                    OutlinedButton(
                        onClick = {
                            amount = if (suggestedUnspentAmount % 1.0 == 0.0) {
                                suggestedUnspentAmount.toLong().toString()
                            } else {
                                String.format(Locale.US, "%.0f", suggestedUnspentAmount)
                            }
                            notes = "Saved leftover allowance before next cycle"
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "Use Leftover Balance ($currencyCode ${
                                String.format(Locale.US, "%,.0f", suggestedUnspentAmount)
                            })"
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Saving Label (e.g., Week 2 Leftover)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("saving_title_input"),
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount Saved ($currencyCode)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("saving_amount_input"),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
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
                            SavingsEntryEntity(
                                title = title.trim(),
                                amount = amt,
                                cycleType = cycle.name,
                                dateMillis = System.currentTimeMillis(),
                                notes = notes.trim(),
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_saving_confirm_button"),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ConfigureAllowanceDialog(
    currencyCode: String,
    currentCycle: String,
    currentAmount: Double,
    currentNextMillis: Long,
    onDismiss: () -> Unit,
    onSave: (cycle: String, amount: Double, nextAllowanceMillis: Long) -> Unit,
) {
    val initialCycle = AllowanceCycle.entries.firstOrNull { it.name == currentCycle } ?: AllowanceCycle.WEEKLY
    var selectedCycle by remember { mutableStateOf(initialCycle) }
    var amountInput by remember {
        mutableStateOf(
            if (currentAmount > 0.0) currentAmount.toLong().toString() else ""
        )
    }
    var nextDateMillis by remember { mutableStateOf(currentNextMillis) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Allowance & Cycle Setup") },
        text = {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Choose how often you receive your allowance (Weekly, Monthly, or Yearly) and when the next one arrives.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AllowanceCycle.entries.forEach { item ->
                        FilterChip(
                            selected = selectedCycle == item,
                            onClick = {
                                selectedCycle = item
                                nextDateMillis = defaultNextAllowanceMillis(item.name)
                            },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag("allowance_cycle_${item.name.lowercase()}"),
                        )
                    }
                }
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("${selectedCycle.label} Allowance ($currencyCode)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("allowance_amount_input"),
                )
                Text(
                    text = "Next Allowance Date: ${dateFmt.format(Date(nextDateMillis))}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(onClick = {
                        nextDateMillis = defaultNextAllowanceMillis("WEEKLY")
                    }) { Text("+7 Days", maxLines = 1) }
                    OutlinedButton(onClick = {
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = nextDateMillis
                            add(Calendar.DAY_OF_YEAR, 1)
                        }
                        nextDateMillis = cal.timeInMillis
                    }) { Text("+1 Day", maxLines = 1) }
                    OutlinedButton(onClick = {
                        nextDateMillis = defaultNextAllowanceMillis("MONTHLY")
                    }) { Text("+1 Month", maxLines = 1) }
                    OutlinedButton(onClick = {
                        nextDateMillis = defaultNextAllowanceMillis("YEARLY")
                    }) { Text("+1 Year", maxLines = 1) }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountInput.toDoubleOrNull() ?: 0.0
                    if (amt >= 0.0) {
                        onSave(selectedCycle.name, amt, nextDateMillis)
                    }
                },
                modifier = Modifier.testTag("save_allowance_confirm_button"),
            ) { Text("Save Allowance") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

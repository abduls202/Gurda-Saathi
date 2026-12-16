package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AllowanceCycle
import com.example.data.local.ExpenseCategory
import com.example.data.local.ExpenseEntity
import com.example.data.local.SavingsEntryEntity
import com.example.data.preferences.AppSettings
import com.example.data.preferences.defaultNextAllowanceMillis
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
import kotlin.math.ceil

@Composable
fun BudgetScreen(
    expenses: List<ExpenseEntity>,
    savings: List<SavingsEntryEntity>,
    settings: AppSettings,
    onAddExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onAddSaving: (SavingsEntryEntity) -> Unit,
    onDeleteSaving: (Long) -> Unit,
    onSaveAllowanceConfig: (cycle: String, amount: Double, nextAllowanceMillis: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCategory = selectedCategoryName?.let { name ->
        ExpenseCategory.entries.firstOrNull { it.name == name }
    }
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var addExpenseInitialCategory by remember { mutableStateOf(ExpenseCategory.DIALYSIS) }
    var showAddSavingsDialog by remember { mutableStateOf(false) }
    var showConfigureAllowanceDialog by remember { mutableStateOf(false) }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val cycleEnum = remember(settings.allowanceCycle) {
        AllowanceCycle.entries.firstOrNull { it.name == settings.allowanceCycle } ?: AllowanceCycle.WEEKLY
    }

    val cycleWindow = remember(settings.allowanceCycle, settings.nextAllowanceMillis) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = settings.nextAllowanceMillis
        }
        when (cycleEnum) {
            AllowanceCycle.WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, -7)
            AllowanceCycle.MONTHLY -> cal.add(Calendar.MONTH, -1)
            AllowanceCycle.YEARLY -> cal.add(Calendar.YEAR, -1)
        }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        val end = maxOf(System.currentTimeMillis(), settings.nextAllowanceMillis)
        start to end
    }

    val cycleExpenses = remember(expenses, cycleWindow) {
        expenses.filter { it.dateMillis in cycleWindow.first..cycleWindow.second }
    }

    val cycleSpent = remember(cycleExpenses) { cycleExpenses.sumOf { it.amount } }
    val foodSpentCycle = remember(cycleExpenses) {
        cycleExpenses.filter { it.category == ExpenseCategory.FOOD.name }.sumOf { it.amount }
    }
    val foodCountCycle = remember(cycleExpenses) {
        cycleExpenses.count { it.category == ExpenseCategory.FOOD.name }
    }

    val activeAllowance = if (settings.allowanceAmount > 0.0) settings.allowanceAmount else settings.monthlyBudget
    val spentRatio = if (activeAllowance > 0.0) {
        (cycleSpent / activeAllowance).toFloat().coerceIn(0f, 1f)
    } else 0f
    val unspentRemaining = activeAllowance - cycleSpent
    val totalSavingsJar = remember(savings) { savings.sumOf { it.amount } }

    val nowMillis = System.currentTimeMillis()
    val daysUntilNextAllowance = remember(settings.nextAllowanceMillis, nowMillis) {
        val diff = settings.nextAllowanceMillis - nowMillis
        if (diff <= 0L) 0L else ceil(diff / 86_400_000.0).toLong()
    }

    val categoryTotals = remember(cycleExpenses) {
        ExpenseCategory.entries.map { cat ->
            cat to cycleExpenses.filter { it.category == cat.name }.sumOf { it.amount }
        }.filter { it.second > 0.0 }.sortedByDescending { it.second }
    }

    val filteredExpenses = remember(expenses, selectedCategory) {
        if (selectedCategory == null) expenses
        else expenses.filter { it.category == selectedCategory.name }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPad = ((maxWidth - 920.dp) / 2f).coerceAtLeast(16.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        // 1. Allowance, Remaining Balance & Savings Banner
        item {
            GurdaGradientBanner {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${cycleEnum.label} Allowance & Savings",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Allowance: ${settings.currencyCode} ${String.format(Locale.US, "%,.0f", activeAllowance)}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFC2F5E4),
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = Color(0xFFD0ECFF),
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (daysUntilNextAllowance == 0L) {
                                    "Next allowance due (${dateFmt.format(Date(settings.nextAllowanceMillis))})"
                                } else {
                                    "$daysUntilNextAllowance day${if (daysUntilNextAllowance == 1L) "" else "s"} until next allowance • ${dateFmt.format(Date(settings.nextAllowanceMillis))}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD0ECFF),
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = { showConfigureAllowanceDialog = true },
                        modifier = Modifier.testTag("budget_configure_allowance_button"),
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Set")
                    }
                }

                Spacer(Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { spentRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    color = if (unspentRemaining < 0.0) MaterialTheme.colorScheme.error else BrandEmeraldGlow,
                    trackColor = Color.White.copy(alpha = 0.25f),
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    BannerMetricBox(
                        label = "Spent (${cycleEnum.label})",
                        value = "${settings.currencyCode} ${String.format(Locale.US, "%,.0f", cycleSpent)}",
                        modifier = Modifier.weight(1f),
                    )
                    BannerMetricBox(
                        label = if (unspentRemaining >= 0.0) "Saved Left" else "Over Limit",
                        value = "${settings.currencyCode} ${String.format(Locale.US, "%,.0f", kotlin.math.abs(unspentRemaining))}",
                        modifier = Modifier.weight(1f),
                    )
                    BannerMetricBox(
                        label = "Savings Jar",
                        value = "${settings.currencyCode} ${String.format(Locale.US, "%,.0f", totalSavingsJar)}",
                        modifier = Modifier.weight(1f),
                    )
                }

                if (daysUntilNextAllowance == 0L) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            onSaveAllowanceConfig(
                                cycleEnum.name,
                                activeAllowance,
                                defaultNextAllowanceMillis(cycleEnum.name),
                            )
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().testTag("renew_allowance_cycle_button"),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Start Next ${cycleEnum.label} Allowance Cycle")
                    }
                }
            }
        }

        // 2. Quick Action Strip: Spend, Food/Meals, and Savings
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = {
                        addExpenseInitialCategory = ExpenseCategory.DIALYSIS
                        showAddExpenseDialog = true
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).testTag("budget_add_expense_button"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Spend", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = {
                        addExpenseInitialCategory = ExpenseCategory.FOOD
                        showAddExpenseDialog = true
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).testTag("budget_add_meal_button"),
                ) {
                    Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Meal", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = { showAddSavingsDialog = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).testTag("budget_add_saving_button"),
                ) {
                    Icon(Icons.Default.Savings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // 3. Food & Meals Summary Card (when meals exist or quick highlight)
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restaurant,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Food & Meals (${cycleEnum.label})", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (foodCountCycle == 0) {
                                    "Tap Meal above to track what you ate & spent"
                                } else {
                                    "$foodCountCycle meal${if (foodCountCycle == 1) "" else "s"} • ${settings.currencyCode} ${String.format(Locale.US, "%,.0f", foodSpentCycle)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    StatusPill(
                        text = "${settings.currencyCode} ${String.format(Locale.US, "%,.0f", foodSpentCycle)}",
                        containerColor = PositiveEmeraldContainer,
                        contentColor = PositiveEmerald,
                    )
                }
            }
        }

        // 4. Breakdown by Category
        if (categoryTotals.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("${cycleEnum.label} Spending Breakdown", style = MaterialTheme.typography.titleMedium)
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

        // 5. Savings Jar Section
        item {
            SectionTitleRow(
                title = "Savings Jar (${savings.size})",
                subtitle = "Total saved: ${settings.currencyCode} ${String.format(Locale.US, "%,.0f", totalSavingsJar)}",
                trailing = {
                    TextButton(onClick = { showAddSavingsDialog = true }) {
                        Text("+ Add Saving")
                    }
                },
            )
        }

        if (savings.isEmpty()) {
            item {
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
                            imageVector = Icons.Default.Savings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("No savings logged yet", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Tuck away unspent ${cycleEnum.label.lowercase()} allowance or side savings before your next allowance arrives.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else {
            items(savings, key = { "saving_${it.id}" }) { saving ->
                val cycleLabel = AllowanceCycle.entries.firstOrNull { it.name == saving.cycleType }?.label ?: "Weekly"
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Savings,
                            contentDescription = null,
                            tint = PositiveEmerald,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(saving.title, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(2.dp))
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                                    StatusPill(
                                        text = cycleLabel,
                                        containerColor = PositiveEmeraldContainer,
                                        contentColor = PositiveEmerald,
                                    )
                                }
                                Text(
                                    text = dateFmt.format(Date(saving.dateMillis)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                )
                            }
                            if (saving.notes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = saving.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "+${settings.currencyCode} ${String.format(Locale.US, "%,.0f", saving.amount)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = PositiveEmerald,
                            )
                            IconButton(
                                onClick = { onDeleteSaving(saving.id) },
                                modifier = Modifier.testTag("delete_saving_${saving.id}"),
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete saving")
                            }
                        }
                    }
                }
            }
        }

        // 6. Spending & Meals Ledger
        item {
            SectionTitleRow(
                title = "Spend & Meals Ledger (${filteredExpenses.size})",
                subtitle = "Everything you spent on & ate",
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
                    onClick = { selectedCategoryName = null },
                    label = { Text("All") },
                    modifier = Modifier.testTag("expense_filter_all"),
                )
                ExpenseCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategoryName = cat.name },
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
                    title = "No spending or meals recorded",
                    description = "Log meals, dialysis fees, medicines, lab tests, and transport to see how much of your allowance you save until payday.",
                    action = {
                        Button(
                            onClick = {
                                addExpenseInitialCategory = selectedCategory ?: ExpenseCategory.FOOD
                                showAddExpenseDialog = true
                            },
                            modifier = Modifier.testTag("empty_add_expense_button"),
                        ) { Text("Log Spend or Meal") }
                    },
                )
            }
        } else {
            items(filteredExpenses, key = { "exp_${it.id}" }) { expense ->
                val cat = ExpenseCategory.entries.firstOrNull { it.name == expense.category } ?: ExpenseCategory.OTHER
                val isFood = cat == ExpenseCategory.FOOD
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
                            imageVector = if (isFood) Icons.Default.Restaurant else Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = if (isFood) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(expense.title, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(2.dp))
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                                    StatusPill(
                                        text = cat.label,
                                        containerColor = if (isFood) WarningAmberContainer else MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = if (isFood) WarningAmber else MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                                Text(
                                    text = dateFmt.format(Date(expense.dateMillis)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.CenterVertically),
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
    }

    if (showAddExpenseDialog) {
        AddExpenseDialog(
            currencyCode = settings.currencyCode,
            initialCategory = addExpenseInitialCategory,
            onDismiss = { showAddExpenseDialog = false },
            onSave = {
                onAddExpense(it)
                showAddExpenseDialog = false
            },
        )
    }

    if (showAddSavingsDialog) {
        AddSavingsDialog(
            currencyCode = settings.currencyCode,
            defaultCycle = cycleEnum.name,
            suggestedUnspentAmount = unspentRemaining.coerceAtLeast(0.0),
            onDismiss = { showAddSavingsDialog = false },
            onSave = {
                onAddSaving(it)
                showAddSavingsDialog = false
            },
        )
    }

    if (showConfigureAllowanceDialog) {
        ConfigureAllowanceDialog(
            currencyCode = settings.currencyCode,
            currentCycle = cycleEnum.name,
            currentAmount = activeAllowance,
            currentNextMillis = settings.nextAllowanceMillis,
            onDismiss = { showConfigureAllowanceDialog = false },
            onSave = { cycle, amount, nextMillis ->
                onSaveAllowanceConfig(cycle, amount, nextMillis)
                showConfigureAllowanceDialog = false
            },
        )
    }
}

@Composable
private fun BannerMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = Color.White.copy(alpha = 0.14f),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD0ECFF),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

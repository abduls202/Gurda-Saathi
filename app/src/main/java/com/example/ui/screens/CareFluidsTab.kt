package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FluidEntryEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FluidProgressRing
import com.example.ui.components.SectionTitleRow
import com.example.ui.theme.BrandCyanGlow
import com.example.ui.theme.BrandEmeraldGlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun CareFluidsTab(
    todayFluids: List<FluidEntryEntity>,
    allFluids: List<FluidEntryEntity>,
    dailyLimitMl: Int,
    onAddFluid: (Int, String, String) -> Unit,
    onDeleteFluid: (Long) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val consumedToday = remember(todayFluids) { todayFluids.sumOf { it.amountMl } }
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    val last7Days = remember(allFluids) {
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -offset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val end = cal.timeInMillis
            val sum = allFluids.filter { it.timestampMillis in start until end }.sumOf { it.amountMl }
            dayFmt.format(Date(start)) to sum
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val horizontalPad = ((maxWidth - 880.dp) / 2f).coerceAtLeast(16.dp)
        val useSideBySideBalance = maxWidth >= 500.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        SectionTitleRow(
                            title = "Daily Fluid Balance",
                            subtitle = "Target limit: $dailyLimitMl mL (adjustable in Settings)",
                            trailing = {
                                Button(
                                    onClick = { showAddDialog = true },
                                    modifier = Modifier.testTag("fluid_add_custom_button"),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Custom", maxLines = 1)
                                }
                            },
                        )
                        Spacer(Modifier.height(16.dp))
                        val presets = listOf(
                            Triple(50, "Sip", "Water"),
                            Triple(150, "Tea", "Tea / Chai"),
                            Triple(200, "Soup", "Broth / Soup"),
                            Triple(250, "Glass", "Water"),
                        )
                        if (useSideBySideBalance) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                FluidProgressRing(
                                    consumedMl = consumedToday,
                                    limitMl = dailyLimitMl,
                                    size = 136.dp,
                                    strokeWidth = 12.dp,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    presets.chunked(2).forEach { pair ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            pair.forEach { (ml, label, bev) ->
                                                FilledTonalButton(
                                                    onClick = { onAddFluid(ml, bev, "") },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("fluid_preset_$ml"),
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text("+$ml mL", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            FluidProgressRing(
                                consumedMl = consumedToday,
                                limitMl = dailyLimitMl,
                                size = 152.dp,
                                strokeWidth = 14.dp,
                            )
                            Spacer(Modifier.height(16.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                presets.forEach { (ml, label, bev) ->
                                    FilledTonalButton(
                                        onClick = { onAddFluid(ml, bev, "") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("fluid_preset_$ml"),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("+$ml", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

        // 7-day trend chart
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("7-Day Fluid Trend", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    val barColor = MaterialTheme.colorScheme.primary
                    val overColor = MaterialTheme.colorScheme.error
                    val limitLineColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                    val maxVal = maxOf(dailyLimitMl, last7Days.maxOfOrNull { it.second } ?: dailyLimitMl).coerceAtLeast(1)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val barWidth = size.width / (last7Days.size * 2f)
                        val limitY = size.height * (1f - (dailyLimitMl.toFloat() / maxVal))
                        drawLine(
                            color = limitLineColor,
                            start = Offset(0f, limitY),
                            end = Offset(size.width, limitY),
                            strokeWidth = 3f,
                        )
                        last7Days.forEachIndexed { idx, (_, value) ->
                            val x = (idx * 2f + 0.5f) * barWidth
                            val barH = (value.toFloat() / maxVal) * size.height
                            drawRoundRect(
                                color = if (value > dailyLimitMl) overColor else barColor,
                                topLeft = Offset(x, size.height - barH),
                                size = Size(barWidth, barH),
                                cornerRadius = CornerRadius(8f, 8f),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceAround,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        last7Days.forEach { (day, _) ->
                            Text(
                                text = day,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionTitleRow(
                title = "Today's Entries (${todayFluids.size})",
                subtitle = "Includes water, tea, soup, juice, and ice",
            )
        }

        if (todayFluids.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.LocalDrink,
                    title = "No fluid logged today",
                    description = "Use the quick preset buttons above whenever you drink water, tea, or soup.",
                )
            }
        } else {
            items(todayFluids, key = { it.id }) { entry ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = BrandCyanGlow,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${entry.amountMl} mL • ${entry.beverageType}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = buildString {
                                    append(timeFmt.format(Date(entry.timestampMillis)))
                                    if (entry.notes.isNotBlank()) append(" • ${entry.notes}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { onDeleteFluid(entry.id) },
                            modifier = Modifier.testTag("delete_fluid_${entry.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete fluid entry",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
    }

    if (showAddDialog) {
        AddCustomFluidDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { ml, type, note ->
                onAddFluid(ml, type, note)
                showAddDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCustomFluidDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int, String, String) -> Unit,
) {
    var amountText by remember { mutableStateOf("200") }
    var selectedType by remember { mutableStateOf("Water") }
    var notes by remember { mutableStateOf("") }
    val types = listOf("Water", "Tea / Chai", "Soup / Broth", "Juice / Lassi", "Ice Chips", "Other")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Fluid Intake") },
        text = {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Amount (mL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_fluid_amount_input"),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    types.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type, maxLines = 1) },
                        )
                    }
                }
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
                    val ml = amountText.toIntOrNull() ?: 0
                    if (ml > 0) onConfirm(ml, selectedType, notes.trim())
                },
                modifier = Modifier.testTag("confirm_custom_fluid_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

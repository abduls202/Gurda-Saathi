package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.MedicineCategory
import com.example.data.local.MedicineEntity
import com.example.data.repository.GurdaRepository
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.PositiveEmeraldContainer
import java.util.Locale

@Composable
fun CareMedicinesTab(
    medicines: List<MedicineEntity>,
    onSaveMedicine: (MedicineEntity) -> Unit,
    onMarkTakenToday: (Long) -> Unit,
    onToggleReminder: (MedicineEntity, Boolean) -> Unit,
    onDeleteMedicine: (Long) -> Unit,
    onTestChime: () -> Unit,
) {
    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCategoryFilter = selectedCategoryName?.let { name ->
        MedicineCategory.entries.firstOrNull { it.name == name }
    }
    var editingMedicine by remember { mutableStateOf<MedicineEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val todayKey = remember { GurdaRepository.todayKey() }
    val filtered = remember(medicines, selectedCategoryFilter) {
        if (selectedCategoryFilter == null) medicines
        else medicines.filter { it.category == selectedCategoryFilter.name }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val horizontalPad = ((maxWidth - 880.dp) / 2f).coerceAtLeast(16.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        item {
            SectionTitleRow(
                title = "Doctor's Medicines",
                subtitle = "Pills, syrups & injections with heavenly chime alarms",
                trailing = {
                    Button(
                        onClick = {
                            editingMedicine = null
                            showAddDialog = true
                        },
                        modifier = Modifier.testTag("add_medicine_button"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                },
            )
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                FilterChip(
                    selected = selectedCategoryFilter == null,
                    onClick = { selectedCategoryName = null },
                    label = { Text("All (${medicines.size})") },
                    modifier = Modifier.testTag("med_filter_all"),
                )
                MedicineCategory.entries.forEach { cat ->
                    val count = medicines.count { it.category == cat.name }
                    FilterChip(
                        selected = selectedCategoryFilter == cat,
                        onClick = { selectedCategoryName = cat.name },
                        label = { Text("${cat.label} ($count)") },
                        modifier = Modifier.testTag("med_filter_${cat.name.lowercase()}"),
                    )
                }
                OutlinedButton(
                    onClick = onTestChime,
                    modifier = Modifier.testTag("med_test_chime_button"),
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Test Chime")
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Medication,
                    title = "No medicines in this category",
                    description = "Save pills, syrups, or dialysis injections prescribed by your doctor with exact reminder alarms.",
                    action = {
                        Button(
                            onClick = {
                                editingMedicine = null
                                showAddDialog = true
                            },
                            modifier = Modifier.testTag("empty_add_medicine_button"),
                        ) {
                            Text("Add Medicine")
                        }
                    },
                )
            }
        } else {
            items(filtered, key = { it.id }) { med ->
                val cat = MedicineCategory.entries.firstOrNull { it.name == med.category } ?: MedicineCategory.PILL
                val isTakenToday = med.lastTakenDayKey == todayKey
                val timeStr = String.format(Locale.US, "%02d:%02d", med.reminderHour, med.reminderMinute)
                val catIcon = when (cat) {
                    MedicineCategory.PILL -> Icons.Default.Medication
                    MedicineCategory.SYRUP -> Icons.Default.LocalDrink
                    MedicineCategory.INJECTION -> Icons.Default.Vaccines
                }

                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = catIcon,
                                contentDescription = cat.label,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(med.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${cat.label} • ${med.dosage}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = med.reminderEnabled,
                                onCheckedChange = { onToggleReminder(med, it) },
                                modifier = Modifier.testTag("med_alarm_switch_${med.id}"),
                            )
                        }

                        if (med.doctorName.isNotBlank() || med.instructions.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = listOfNotNull(
                                    med.doctorName.takeIf { it.isNotBlank() }?.let { "Prescribed by $it" },
                                    med.instructions.takeIf { it.isNotBlank() },
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                                StatusPill(
                                    text = "Alarm $timeStr",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    icon = Icons.Default.Alarm,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.align(Alignment.CenterVertically),
                            ) {
                                IconButton(
                                    onClick = {
                                        editingMedicine = med
                                        showAddDialog = true
                                    },
                                    modifier = Modifier.testTag("edit_med_${med.id}"),
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit medicine")
                                }
                                IconButton(
                                    onClick = { onDeleteMedicine(med.id) },
                                    modifier = Modifier.testTag("delete_med_${med.id}"),
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete medicine")
                                }
                                if (isTakenToday) {
                                    StatusPill(
                                        text = "Taken",
                                        containerColor = PositiveEmeraldContainer,
                                        contentColor = PositiveEmerald,
                                        icon = Icons.Default.CheckCircle,
                                    )
                                } else {
                                    FilledTonalButton(
                                        onClick = { onMarkTakenToday(med.id) },
                                        modifier = Modifier.testTag("mark_med_taken_${med.id}"),
                                    ) {
                                        Text("Take Now", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showAddDialog) {
        AddEditMedicineDialog(
            initial = editingMedicine,
            onDismiss = { showAddDialog = false },
            onSave = { entity ->
                onSaveMedicine(entity)
                showAddDialog = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddEditMedicineDialog(
    initial: MedicineEntity?,
    onDismiss: () -> Unit,
    onSave: (MedicineEntity) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember {
        mutableStateOf(
            MedicineCategory.entries.firstOrNull { it.name == initial?.category } ?: MedicineCategory.PILL
        )
    }
    var dosage by remember { mutableStateOf(initial?.dosage ?: "") }
    var doctorName by remember { mutableStateOf(initial?.doctorName ?: "") }
    var instructions by remember { mutableStateOf(initial?.instructions ?: "") }
    var hour by remember { mutableIntStateOf(initial?.reminderHour ?: 8) }
    var minute by remember { mutableIntStateOf(initial?.reminderMinute ?: 0) }
    var showTimePicker by remember { mutableStateOf(false) }

    val timeState = rememberTimePickerState(
        initialHour = hour,
        initialMinute = minute,
        is24Hour = false,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Prescribed Medicine" else "Edit Medicine") },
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
                ) {
                    MedicineCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.testTag("dialog_cat_${cat.name.lowercase()}"),
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Medicine Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("med_name_input"),
                )
                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it },
                    label = { Text("Dosage (${category.unitHint})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("med_dosage_input"),
                )
                OutlinedTextField(
                    value = doctorName,
                    onValueChange = { doctorName = it },
                    label = { Text("Doctor Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Instructions (e.g., After meal / dialysis)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FilledTonalButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier.fillMaxWidth().testTag("med_pick_time_button"),
                ) {
                    Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Alarm Time: ${String.format(Locale.US, "%02d:%02d", hour, minute)}")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && dosage.isNotBlank()) {
                        onSave(
                            MedicineEntity(
                                id = initial?.id ?: 0L,
                                name = name.trim(),
                                category = category.name,
                                dosage = dosage.trim(),
                                doctorName = doctorName.trim(),
                                instructions = instructions.trim(),
                                reminderHour = hour,
                                reminderMinute = minute,
                                reminderEnabled = initial?.reminderEnabled ?: true,
                                lastTakenDayKey = initial?.lastTakenDayKey ?: "",
                                createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis(),
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_medicine_confirm_button"),
            ) {
                Text("Save & Set Alarm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Reminder Time") },
            text = {
                BoxWithConstraints {
                    val useCompactInput = maxHeight < 420.dp || maxWidth < 310.dp
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (useCompactInput) {
                            TimeInput(state = timeState)
                        } else {
                            TimePicker(state = timeState)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    hour = timeState.hour
                    minute = timeState.minute
                    showTimePicker = false
                }) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
        )
    }
}

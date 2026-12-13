package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppSettings
import com.example.notifications.MedicineAlarmScheduler
import com.example.security.BiometricAvailability
import com.example.security.BiometricHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSetFingerprintLock: (Boolean) -> Unit,
    onSetStartupChime: (Boolean) -> Unit,
    onSetNotificationChime: (Boolean) -> Unit,
    onSetChimeVolume: (Float) -> Unit,
    onTestStartupChime: () -> Unit,
    onTestNotificationChime: () -> Unit,
    onSetFluidLimit: (Int) -> Unit,
    onSetHydrationReminder: (Boolean, Int) -> Unit,
    onSetMonthlyBudget: (Double) -> Unit,
    onSetCurrency: (String) -> Unit,
    onSetThemeMode: (String) -> Unit,
    onExportPdf: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val biometricStatus = remember { BiometricHelper.checkAvailability(context) }
    val canExactAlarms = remember { MedicineAlarmScheduler.canScheduleExactAlarms(context) }

    var fluidLimitInput by remember(settings.dailyFluidLimitMl) {
        mutableStateOf(settings.dailyFluidLimitMl.toString())
    }
    var budgetInput by remember(settings.monthlyBudget) {
        mutableStateOf(settings.monthlyBudget.toInt().toString())
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onRestoreBackup(uri)
    }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Security & Fingerprint Lock
        item {
            SettingsCard(title = "Privacy & Fingerprint Lock", icon = Icons.Default.Fingerprint) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Require Fingerprint / Biometric on Startup", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = when (biometricStatus) {
                                BiometricAvailability.AVAILABLE -> "Biometric security is ready on this device"
                                BiometricAvailability.NONE_ENROLLED -> "Enroll a fingerprint or screen lock in Android Settings first"
                                BiometricAvailability.UNAVAILABLE -> "Biometric hardware unavailable on this device"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.fingerprintLockEnabled,
                        enabled = biometricStatus == BiometricAvailability.AVAILABLE,
                        onCheckedChange = onSetFingerprintLock,
                        modifier = Modifier.testTag("settings_fingerprint_switch"),
                    )
                }
            }
        }

        // 2. Heavenly Chimes & Alarms
        item {
            SettingsCard(title = "Heavenly Chimes & Alarms", icon = Icons.Default.MusicNote) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Startup Logo Chime", style = MaterialTheme.typography.titleSmall)
                        Text("Warm crystalline chime when Gurda Saathi opens", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.startupChimeEnabled,
                        onCheckedChange = onSetStartupChime,
                        modifier = Modifier.testTag("settings_startup_chime_switch"),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notification & Medicine Chime", style = MaterialTheme.typography.titleSmall)
                        Text("Play heavenly chime on medicine alarms & reminders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.notificationChimeEnabled,
                        onCheckedChange = onSetNotificationChime,
                        modifier = Modifier.testTag("settings_notif_chime_switch"),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Chime Volume: ${(settings.chimeVolume * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = settings.chimeVolume,
                    onValueChange = onSetChimeVolume,
                    valueRange = 0.1f..1f,
                    modifier = Modifier.testTag("settings_chime_volume_slider"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onTestStartupChime,
                        modifier = Modifier.weight(1f).testTag("settings_test_startup_chime"),
                    ) { Text("Test Startup") }
                    FilledTonalButton(
                        onClick = onTestNotificationChime,
                        modifier = Modifier.weight(1f).testTag("settings_test_notif_chime"),
                    ) { Text("Test Alarm") }
                }

                if (!canExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Grant Exact Alarm Permission")
                    }
                }
            }
        }

        // 3. Fluid & Clinical Targets
        item {
            SettingsCard(title = "Fluid Allowance & Check-Ins", icon = Icons.Default.WaterDrop) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = fluidLimitInput,
                        onValueChange = { fluidLimitInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Daily Fluid Limit (mL)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_fluid_limit_input"),
                    )
                    Button(
                        onClick = {
                            fluidLimitInput.toIntOrNull()?.let { onSetFluidLimit(it) }
                        },
                        modifier = Modifier.testTag("settings_save_fluid_limit"),
                    ) { Text("Apply") }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Periodic Hydration Check-In", style = MaterialTheme.typography.titleSmall)
                        Text("Every ${settings.hydrationReminderHours} hours reminder", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.hydrationReminderEnabled,
                        onCheckedChange = { onSetHydrationReminder(it, settings.hydrationReminderHours) },
                        modifier = Modifier.testTag("settings_hydration_reminder_switch"),
                    )
                }
            }
        }

        // 4. Budget & Currency + Theme
        item {
            SettingsCard(title = "Budget Currency & Theme", icon = Icons.Default.Palette) {
                Text("Currency", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PKR", "USD", "EUR", "GBP", "SAR").forEach { code ->
                        FilterChip(
                            selected = settings.currencyCode == code,
                            onClick = { onSetCurrency(code) },
                            label = { Text(code) },
                            modifier = Modifier.testTag("settings_currency_$code"),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = budgetInput,
                        onValueChange = { budgetInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Monthly Budget (${settings.currencyCode})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_budget_input"),
                    )
                    Button(
                        onClick = {
                            budgetInput.toDoubleOrNull()?.let { onSetMonthlyBudget(it) }
                        },
                        modifier = Modifier.testTag("settings_save_budget"),
                    ) { Text("Save") }
                }
                Spacer(Modifier.height(12.dp))
                Text("App Theme", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark").forEach { (mode, label) ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("settings_theme_$mode"),
                        )
                    }
                }
            }
        }

        // 5. PDF Export, Offline Backup & Cloud Status
        item {
            SettingsCard(title = "Reports, Backup & Storage", icon = Icons.Default.Backup) {
                Button(
                    onClick = onExportPdf,
                    modifier = Modifier.fillMaxWidth().testTag("settings_export_pdf_button"),
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export Clinical Summary PDF")
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            val name = "GurdaSaathi_Backup_${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}.json"
                            createBackupLauncher.launch(name)
                        },
                        modifier = Modifier.weight(1f).testTag("settings_export_backup_button"),
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = {
                            restoreBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                        },
                        modifier = Modifier.weight(1f).testTag("settings_restore_backup_button"),
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Restore JSON")
                    }
                }
                if (settings.lastBackupTimestampMillis > 0L) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Last exported backup: ${dateFmt.format(Date(settings.lastBackupTimestampMillis))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Offline SQLite storage is active. Cloud sync via Firebase was skipped during setup; use Export/Restore JSON anytime to transfer records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

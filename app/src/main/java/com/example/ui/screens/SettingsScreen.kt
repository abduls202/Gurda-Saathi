package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppSettings
import com.example.notifications.MedicineAlarmScheduler
import com.example.security.BiometricAvailability
import com.example.security.BiometricHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSetFingerprintLock: (Boolean) -> Unit,
    onSetPinCode: (String) -> Unit,
    onSetPinLockEnabled: (Boolean) -> Unit,
    onClearPinCode: () -> Unit,
    onLockNow: () -> Unit,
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
    onEnableAutoBackup: (Uri) -> Unit,
    onDisableAutoBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val biometricStatus = remember { BiometricHelper.checkAvailability(context) }
    val canExactAlarms = remember { MedicineAlarmScheduler.canScheduleExactAlarms(context) }
    var showPinSetupDialog by remember { mutableStateOf(false) }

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

    val autoBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) onEnableAutoBackup(uri)
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onRestoreBackup(uri)
    }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    val securityCard: @Composable () -> Unit = {
        SettingsCard(title = "App Lock (Fingerprint & PIN)", icon = Icons.Default.Fingerprint) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Unlock with Fingerprint / Biometrics", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = when (biometricStatus) {
                                BiometricAvailability.AVAILABLE -> "Fingerprint / biometric security is ready"
                                BiometricAvailability.NONE_ENROLLED -> "No fingerprint enrolled in Android Settings (you can still use an App PIN below)"
                                BiometricAvailability.UNAVAILABLE -> "Biometric sensor unavailable (use App PIN below)"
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

                if (biometricStatus == BiometricAvailability.NONE_ENROLLED) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Enroll Fingerprint in Android Settings")
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Lock App with PIN Code", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (settings.hasPinConfigured) {
                                "${settings.pinLength}-digit PIN code is set"
                            } else {
                                "Set a 4–6 digit PIN to lock & unlock anytime"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.pinLockEnabled && settings.hasPinConfigured,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable && !settings.hasPinConfigured) {
                                showPinSetupDialog = true
                            } else {
                                onSetPinLockEnabled(wantEnable)
                            }
                        },
                        modifier = Modifier.testTag("settings_pin_switch"),
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { showPinSetupDialog = true },
                        modifier = Modifier.weight(1f).testTag("settings_set_pin_button"),
                    ) {
                        Icon(Icons.Default.Pin, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (settings.hasPinConfigured) "Change PIN" else "Set PIN Code",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (settings.hasPinConfigured) {
                        OutlinedButton(
                            onClick = onClearPinCode,
                            modifier = Modifier.weight(1f).testTag("settings_clear_pin_button"),
                        ) {
                            Text("Remove PIN", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                val canLockNow = (settings.pinLockEnabled && settings.hasPinConfigured) ||
                    (settings.fingerprintLockEnabled && biometricStatus == BiometricAvailability.AVAILABLE)
                if (canLockNow) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onLockNow,
                        modifier = Modifier.fillMaxWidth().testTag("settings_lock_now_button"),
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Lock App Now", maxLines = 1)
                    }
                }
            }
        }

    val chimesCard: @Composable () -> Unit = {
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
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("settings_test_startup_chime"),
                    ) { Text("Test Startup", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    FilledTonalButton(
                        onClick = onTestNotificationChime,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("settings_test_notif_chime"),
                    ) { Text("Test Alarm", maxLines = 1, overflow = TextOverflow.Ellipsis) }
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
                        Text("Grant Exact Alarm Permission", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

    val fluidsCard: @Composable () -> Unit = {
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

    val budgetThemeCard: @Composable () -> Unit = {
        SettingsCard(title = "Budget Currency & Theme", icon = Icons.Default.Palette) {
                Text("Currency", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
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

    val backupCard: @Composable () -> Unit = {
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
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("settings_export_backup_button"),
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            restoreBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("settings_restore_backup_button"),
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Restore JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (settings.lastBackupTimestampMillis > 0L) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Last saved backup: ${dateFmt.format(Date(settings.lastBackupTimestampMillis))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                val hasAutoBackup = settings.autoBackupUri.isNotBlank()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { autoBackupLauncher.launch("GurdaSaathi_AutoBackup.json") },
                        modifier = Modifier.weight(1f).testTag("settings_auto_backup_button"),
                    ) {
                        Text(
                            text = if (hasAutoBackup) "Change Auto-Backup File" else "Set Auto-Backup File",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (hasAutoBackup) {
                        OutlinedButton(
                            onClick = onDisableAutoBackup,
                            modifier = Modifier.testTag("settings_disable_auto_backup_button"),
                        ) {
                            Text("Turn Off")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (hasAutoBackup) {
                            "Auto-Backup Active + Android Auto Backup enabled. Every change updates your backup file outside the app so you can restore anytime after reinstalling."
                        } else {
                            "Offline storage (no sign-in needed) with Android Auto Backup enabled. For guaranteed recovery after uninstalling, tap Set Auto-Backup File to keep an auto-updated copy in Downloads or Google Drive."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPad = ((maxWidth - 960.dp) / 2f).coerceAtLeast(16.dp)
        val twoColumns = maxWidth >= 740.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (twoColumns) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.weight(1f)) { securityCard() }
                        Box(modifier = Modifier.weight(1f)) { chimesCard() }
                    }
                }
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.weight(1f)) { fluidsCard() }
                        Box(modifier = Modifier.weight(1f)) { budgetThemeCard() }
                    }
                }
                item { backupCard() }
            } else {
                item { securityCard() }
                item { chimesCard() }
                item { fluidsCard() }
                item { budgetThemeCard() }
                item { backupCard() }
            }
        }
    }

    if (showPinSetupDialog) {
        SetupPinDialog(
            onDismiss = { showPinSetupDialog = false },
            onSave = { newPin ->
                onSetPinCode(newPin)
                showPinSetupDialog = false
            },
        )
    }
}

@Composable
private fun SetupPinDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set App PIN Code") },
        text = {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Enter a 4 to 6 digit PIN code. You can unlock Gurda Saathi with this PIN or Fingerprint.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        errorText = null
                        if (it.length <= 6) pin = it.filter { ch -> ch.isDigit() }
                    },
                    label = { Text("New PIN (4–6 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pin_setup_input"),
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        errorText = null
                        if (it.length <= 6) confirmPin = it.filter { ch -> ch.isDigit() }
                    },
                    label = { Text("Confirm PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pin_confirm_input"),
                )
                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin.length !in 4..6 -> errorText = "PIN must be 4 to 6 digits."
                        pin != confirmPin -> errorText = "PINs do not match."
                        else -> onSave(pin)
                    }
                },
                modifier = Modifier.testTag("pin_save_button"),
            ) { Text("Save PIN") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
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

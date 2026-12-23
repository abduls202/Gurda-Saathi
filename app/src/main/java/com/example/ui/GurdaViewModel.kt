package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ChimePlayer
import com.example.data.local.DialysisSessionEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.FluidEntryEntity
import com.example.data.local.LabResultEntity
import com.example.data.local.MedicalHistoryEntity
import com.example.data.local.MedicineEntity
import com.example.data.local.SavingsEntryEntity
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SettingsPreferences
import com.example.data.repository.FullReportSnapshot
import com.example.data.repository.GurdaRepository
import com.example.export.PdfReportGenerator
import com.example.notifications.MedicineAlarmScheduler
import com.example.notifications.NotificationHelper
import com.example.security.PinSecurityHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
    data class SharePdf(val uri: Uri) : UiEvent
}

class GurdaViewModel(
    private val app: Application,
    private val repo: GurdaRepository,
    private val prefs: SettingsPreferences,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = AppSettings(),
    )

    val todayFluids: StateFlow<List<FluidEntryEntity>> =
        repo.observeTodayFluids().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    val allFluids: StateFlow<List<FluidEntryEntity>> =
        repo.observeAllFluids().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    val medicines: StateFlow<List<MedicineEntity>> =
        repo.observeMedicines().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    val labs: StateFlow<List<LabResultEntity>> =
        repo.observeLabs().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    val dialysisSessions: StateFlow<List<DialysisSessionEntity>> =
        repo.observeDialysisSessions().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    val medicalHistory: StateFlow<MedicalHistoryEntity?> =
        repo.observeMedicalHistory().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null,
        )

    val expenses: StateFlow<List<ExpenseEntity>> =
        repo.observeExpenses().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    val savingsEntries: StateFlow<List<SavingsEntryEntity>> =
        repo.observeSavings().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    private val _events = MutableSharedFlow<UiEvent>()
    val events = _events.asSharedFlow()

    // Fluid actions
    fun addFluid(amountMl: Int, beverageType: String, notes: String = "") {
        if (amountMl <= 0) return
        viewModelScope.launch {
            runCatching {
                repo.addFluidEntry(amountMl, beverageType, notes)
                syncAutoBackupIfConfigured()
            }.onSuccess {
                _events.emit(UiEvent.ShowMessage("Logged $amountMl mL ($beverageType)"))
            }.onFailure { emitFailure("save fluid log", it) }
        }
    }

    fun deleteFluid(id: Long) {
        viewModelScope.launch {
            runCatching {
                repo.deleteFluidEntry(id)
                syncAutoBackupIfConfigured()
            }.onFailure { emitFailure("delete fluid entry", it) }
        }
    }

    // Medicine actions
    fun saveMedicine(medicine: MedicineEntity) {
        viewModelScope.launch {
            runCatching {
                val savedId = if (medicine.id == 0L) {
                    repo.saveMedicine(medicine)
                } else {
                    repo.updateMedicine(medicine)
                    medicine.id
                }
                val saved = medicine.copy(id = savedId)
                MedicineAlarmScheduler.scheduleMedicine(app, saved)
                syncAutoBackupIfConfigured()
                saved
            }.onSuccess { saved ->
                _events.emit(UiEvent.ShowMessage("Saved ${saved.name} & updated alarm"))
            }.onFailure { emitFailure("save medicine", it) }
        }
    }

    fun markMedicineTakenToday(id: Long) {
        viewModelScope.launch {
            runCatching {
                repo.markMedicineTakenToday(id)
                syncAutoBackupIfConfigured()
            }.onSuccess {
                _events.emit(UiEvent.ShowMessage("Marked dose as taken today"))
            }.onFailure { emitFailure("mark medicine taken", it) }
        }
    }

    fun toggleMedicineReminder(medicine: MedicineEntity, enabled: Boolean) {
        viewModelScope.launch {
            runCatching {
                repo.toggleMedicineReminder(medicine.id, enabled)
                if (enabled) {
                    MedicineAlarmScheduler.scheduleMedicine(app, medicine.copy(reminderEnabled = true))
                } else {
                    MedicineAlarmScheduler.cancelMedicine(app, medicine.id)
                }
                syncAutoBackupIfConfigured()
            }.onFailure { emitFailure("update medicine reminder", it) }
        }
    }

    fun deleteMedicine(id: Long) {
        viewModelScope.launch {
            runCatching {
                MedicineAlarmScheduler.cancelMedicine(app, id)
                repo.deleteMedicine(id)
                syncAutoBackupIfConfigured()
            }.onSuccess {
                _events.emit(UiEvent.ShowMessage("Medicine removed"))
            }.onFailure { emitFailure("delete medicine", it) }
        }
    }

    // Lab actions
    fun addLabResult(result: LabResultEntity) {
        viewModelScope.launch {
            runCatching {
                repo.addLabResult(result)
                syncAutoBackupIfConfigured()
            }.onSuccess {
                _events.emit(UiEvent.ShowMessage("Lab result saved"))
            }.onFailure { emitFailure("save lab result", it) }
        }
    }

    fun deleteLabResult(id: Long) {
        viewModelScope.launch {
            runCatching {
                repo.deleteLabResult(id)
                syncAutoBackupIfConfigured()
            }.onFailure { emitFailure("delete lab result", it) }
        }
    }

    // Dialysis session actions
    fun addDialysisSession(session: DialysisSessionEntity) {
        viewModelScope.launch {
            runCatching {
                repo.addDialysisSession(session)
                syncAutoBackupIfConfigured()
            }.onSuccess {
                _events.emit(UiEvent.ShowMessage("Dialysis session saved"))
            }.onFailure { emitFailure("save dialysis session", it) }
        }
    }

    fun updateDialysisSession(session: DialysisSessionEntity) {
        viewModelScope.launch {
            runCatching {
                repo.updateDialysisSession(session)
                syncAutoBackupIfConfigured()
            }.onSuccess {
                _events.emit(UiEvent.ShowMessage("Dialysis session updated"))
            }.onFailure { emitFailure("update dialysis session", it) }
        }
    }

    fun deleteDialysisSession(id: Long) {
        viewModelScope.launch {
            runCatching {
                repo.deleteDialysisSession(id)
                syncAutoBackupIfConfigured()
            }.onSuccess {
                _events.emit(UiEvent.ShowMessage("Dialysis session deleted"))
            }.onFailure { emitFailure("delete dialysis session", it) }
        }
    }

    // Medical history
    fun saveMedicalHistory(history: MedicalHistoryEntity) {
        viewModelScope.launch {
            runCatching {
                repo.saveMedicalHistory(history)
                syncAutoBackupIfConfigured()
            }.onSuccess {
                _events.emit(UiEvent.ShowMessage("Medical history updated"))
            }.onFailure { emitFailure("save medical history", it) }
        }
    }

    // Expenses & Savings
    fun addExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            runCatching {
                repo.addExpense(expense)
                syncAutoBackupIfConfigured()
            }.onSuccess {
                _events.emit(UiEvent.ShowMessage("Expense recorded"))
            }.onFailure { emitFailure("save expense", it) }
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            runCatching {
                repo.deleteExpense(id)
                syncAutoBackupIfConfigured()
            }.onFailure { emitFailure("delete expense", it) }
        }
    }

    fun addSavingsEntry(entry: SavingsEntryEntity) {
        viewModelScope.launch {
            runCatching {
                repo.addSavingsEntry(entry)
                syncAutoBackupIfConfigured()
            }.onSuccess {
                _events.emit(UiEvent.ShowMessage("Saved to ${entry.cycleType.lowercase()} savings jar"))
            }.onFailure { emitFailure("save entry", it) }
        }
    }

    fun deleteSavingsEntry(id: Long) {
        viewModelScope.launch {
            runCatching {
                repo.deleteSavingsEntry(id)
                syncAutoBackupIfConfigured()
            }.onFailure { emitFailure("delete saving", it) }
        }
    }

    // Settings
    fun setDailyFluidLimit(limitMl: Int) {
        viewModelScope.launch {
            prefs.setDailyFluidLimit(limitMl)
            _events.emit(UiEvent.ShowMessage("Daily fluid limit updated to $limitMl mL"))
        }
    }

    fun setMonthlyBudget(amount: Double) {
        viewModelScope.launch {
            prefs.setMonthlyBudget(amount)
            _events.emit(UiEvent.ShowMessage("Monthly budget saved"))
        }
    }

    fun setAllowanceConfig(cycle: String, amount: Double, nextAllowanceMillis: Long) {
        viewModelScope.launch {
            prefs.setAllowanceConfig(cycle, amount, nextAllowanceMillis)
            _events.emit(UiEvent.ShowMessage("Updated ${cycle.lowercase()} allowance"))
        }
    }

    fun setCurrencyCode(code: String) {
        viewModelScope.launch { prefs.setCurrencyCode(code) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setFingerprintLockEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setFingerprintLockEnabled(enabled) }
    }

    fun setPinCode(pin: String) {
        viewModelScope.launch {
            prefs.setPinCode(pin)
            _events.emit(UiEvent.ShowMessage("App PIN code saved and enabled"))
        }
    }

    fun setPinLockEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setPinLockEnabled(enabled) }
    }

    fun clearPinCode() {
        viewModelScope.launch {
            prefs.clearPinCode()
            _events.emit(UiEvent.ShowMessage("App PIN removed"))
        }
    }

    fun verifyPin(pin: String): Boolean {
        val current = settings.value
        return PinSecurityHelper.verifyPin(
            pin = pin,
            salt = current.pinSalt,
            expectedHash = current.pinHash,
        )
    }

    fun setStartupChimeEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setStartupChimeEnabled(enabled) }
    }

    fun setNotificationChimeEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setNotificationChimeEnabled(enabled) }
    }

    fun setChimeVolume(volume: Float) {
        viewModelScope.launch { prefs.setChimeVolume(volume) }
    }

    fun setHydrationReminder(enabled: Boolean, hours: Int? = null) {
        viewModelScope.launch {
            prefs.setHydrationReminder(enabled, hours)
            val current = prefs.getSnapshot()
            MedicineAlarmScheduler.scheduleHydrationCheckIn(
                context = app,
                enabled = current.hydrationReminderEnabled,
                intervalHours = current.hydrationReminderHours,
            )
        }
    }

    fun testStartupChime() {
        ChimePlayer.playStartupChime(app, settings.value.chimeVolume)
    }

    fun testNotificationChime() {
        val current = settings.value
        ChimePlayer.playNotificationChime(app, current.chimeVolume)
        NotificationHelper.showFluidCheckInNotification(app, current.notificationChimeEnabled)
    }

    // PDF export
    fun exportClinicalPdf() {
        viewModelScope.launch {
            try {
                val snapshot = withContext(Dispatchers.IO) { repo.getFullReportData() }
                val uri = withContext(Dispatchers.IO) {
                    PdfReportGenerator.generateClinicalReportPdf(
                        context = app,
                        snapshot = snapshot,
                        settings = settings.value,
                    )
                }
                _events.emit(UiEvent.SharePdf(uri))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage("Unable to generate PDF: ${e.localizedMessage}"))
            }
        }
    }

    // Auto-backup file (lives outside private app storage, survives uninstall)
    fun enableAutoBackupFile(uri: Uri) {
        viewModelScope.launch {
            try {
                runCatching {
                    val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    app.contentResolver.takePersistableUriPermission(uri, flags)
                }
                prefs.setAutoBackupUri(uri.toString())
                writeJsonToUriInternal(uri)
                _events.emit(UiEvent.ShowMessage("Auto-backup enabled & saved safely"))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage("Could not enable auto-backup: ${e.localizedMessage}"))
            }
        }
    }

    fun disableAutoBackupFile() {
        viewModelScope.launch {
            prefs.setAutoBackupUri("")
            _events.emit(UiEvent.ShowMessage("Auto-backup file detached"))
        }
    }

    private suspend fun syncAutoBackupIfConfigured() {
        val uriString = prefs.getSnapshot().autoBackupUri
        if (uriString.isBlank()) return
        runCatching {
            writeJsonToUriInternal(Uri.parse(uriString))
        }.onFailure { err ->
            Log.w(TAG, "Auto-backup write skipped: ${err.message}")
        }
    }

    private suspend fun writeJsonToUriInternal(uri: Uri) {
        withContext(Dispatchers.IO) {
            val json = repo.exportBackupJson()
            app.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: throw IllegalStateException("Could not open backup file for writing")
            prefs.updateLastBackupTimestamp(System.currentTimeMillis())
        }
    }

    // Manual JSON backup & restore
    fun writeBackupToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                writeJsonToUriInternal(uri)
                _events.emit(UiEvent.ShowMessage("Backup exported successfully"))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage("Backup export failed: ${e.localizedMessage}"))
            }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val raw = withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: throw IllegalStateException("Could not read backup file")
                }
                val count = withContext(Dispatchers.IO) {
                    repo.importBackupJson(raw)
                }
                val meds = withContext(Dispatchers.IO) { repo.getAllMedicinesSnapshot() }
                meds.filter { it.reminderEnabled }.forEach {
                    MedicineAlarmScheduler.scheduleMedicine(app, it)
                }
                syncAutoBackupIfConfigured()
                _events.emit(UiEvent.ShowMessage("Restored $count records from backup"))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage("Restore failed: ${e.localizedMessage}"))
            }
        }
    }

    private suspend fun emitFailure(action: String, error: Throwable) {
        val msg = error.localizedMessage ?: "Could not $action"
        Log.w(TAG, "Failed to $action", error)
        _events.emit(UiEvent.ShowMessage("Unable to $action: $msg"))
    }

    private companion object {
        const val TAG = "GurdaVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}

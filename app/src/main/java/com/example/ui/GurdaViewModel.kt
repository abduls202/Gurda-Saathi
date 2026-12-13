package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ChimePlayer
import com.example.data.local.DialysisSessionEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.FluidEntryEntity
import com.example.data.local.GurdaSaathiDatabase
import com.example.data.local.LabResultEntity
import com.example.data.local.MedicalHistoryEntity
import com.example.data.local.MedicineEntity
import com.example.data.local.SavingsEntryEntity
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SettingsPreferences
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
    application: Application,
) : AndroidViewModel(application) {
    private val db = GurdaSaathiDatabase.getInstance(application)
    private val repository = GurdaRepository(db)
    private val prefs = SettingsPreferences(application)

    val settings: StateFlow<AppSettings> = prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings(),
    )

    val todayFluids: StateFlow<List<FluidEntryEntity>> = repository.observeTodayFluids().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val allFluids: StateFlow<List<FluidEntryEntity>> = repository.observeAllFluids().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val medicines: StateFlow<List<MedicineEntity>> = repository.observeMedicines().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val labs: StateFlow<List<LabResultEntity>> = repository.observeLabs().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val dialysisSessions: StateFlow<List<DialysisSessionEntity>> = repository.observeDialysisSessions().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val medicalHistory: StateFlow<MedicalHistoryEntity?> = repository.observeMedicalHistory().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
    )

    val expenses: StateFlow<List<ExpenseEntity>> = repository.observeExpenses().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val savingsEntries: StateFlow<List<SavingsEntryEntity>> = repository.observeSavings().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val _events = MutableSharedFlow<UiEvent>()
    val events = _events.asSharedFlow()

    // Fluid actions
    fun addFluid(amountMl: Int, beverageType: String, notes: String = "") {
        if (amountMl <= 0) return
        viewModelScope.launch {
            repository.addFluidEntry(amountMl, beverageType, notes)
            _events.emit(UiEvent.ShowMessage("Logged $amountMl mL ($beverageType)"))
        }
    }

    fun deleteFluid(id: Long) {
        viewModelScope.launch {
            repository.deleteFluidEntry(id)
        }
    }

    // Medicine actions
    fun saveMedicine(medicine: MedicineEntity) {
        viewModelScope.launch {
            val savedId = repository.saveMedicine(medicine)
            val updated = medicine.copy(id = if (medicine.id > 0L) medicine.id else savedId)
            MedicineAlarmScheduler.scheduleMedicine(getApplication(), updated)
            _events.emit(UiEvent.ShowMessage("Saved ${updated.name} & updated alarm"))
        }
    }

    fun markMedicineTakenToday(id: Long) {
        viewModelScope.launch {
            repository.markMedicineTakenToday(id)
            _events.emit(UiEvent.ShowMessage("Marked dose as taken today"))
        }
    }

    fun toggleMedicineReminder(medicine: MedicineEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleMedicineReminder(medicine.id, enabled)
            if (enabled) {
                MedicineAlarmScheduler.scheduleMedicine(getApplication(), medicine.copy(reminderEnabled = true))
            } else {
                MedicineAlarmScheduler.cancelMedicine(getApplication(), medicine.id)
            }
        }
    }

    fun deleteMedicine(id: Long) {
        viewModelScope.launch {
            MedicineAlarmScheduler.cancelMedicine(getApplication(), id)
            repository.deleteMedicine(id)
            _events.emit(UiEvent.ShowMessage("Medicine removed"))
        }
    }

    // Lab actions
    fun addLabResult(result: LabResultEntity) {
        viewModelScope.launch {
            repository.addLabResult(result)
            _events.emit(UiEvent.ShowMessage("Lab result saved"))
        }
    }

    fun deleteLabResult(id: Long) {
        viewModelScope.launch {
            repository.deleteLabResult(id)
        }
    }

    // Dialysis session actions
    fun addDialysisSession(session: DialysisSessionEntity) {
        viewModelScope.launch {
            repository.addDialysisSession(session)
            _events.emit(UiEvent.ShowMessage("Dialysis session saved"))
        }
    }

    fun deleteDialysisSession(id: Long) {
        viewModelScope.launch {
            repository.deleteDialysisSession(id)
        }
    }

    // Medical history
    fun saveMedicalHistory(history: MedicalHistoryEntity) {
        viewModelScope.launch {
            repository.saveMedicalHistory(history)
            _events.emit(UiEvent.ShowMessage("Medical history updated"))
        }
    }

    // Expenses & Savings
    fun addExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.addExpense(expense)
            _events.emit(UiEvent.ShowMessage("Expense recorded"))
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repository.deleteExpense(id)
        }
    }

    fun addSavingsEntry(entry: SavingsEntryEntity) {
        viewModelScope.launch {
            repository.addSavingsEntry(entry)
            _events.emit(UiEvent.ShowMessage("Saved to ${entry.cycleType.lowercase()} savings jar"))
        }
    }

    fun deleteSavingsEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteSavingsEntry(id)
        }
    }

    // Settings
    fun setDailyFluidLimit(limitMl: Int) {
        viewModelScope.launch { prefs.setDailyFluidLimit(limitMl) }
    }

    fun setMonthlyBudget(amount: Double) {
        viewModelScope.launch { prefs.setMonthlyBudget(amount) }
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
                context = getApplication(),
                enabled = current.hydrationReminderEnabled,
                intervalHours = current.hydrationReminderHours,
            )
        }
    }

    fun testStartupChime() {
        ChimePlayer.playStartupChime(getApplication(), settings.value.chimeVolume)
    }

    fun testNotificationChime() {
        val current = settings.value
        ChimePlayer.playNotificationChime(getApplication(), current.chimeVolume)
        NotificationHelper.showFluidCheckInNotification(getApplication(), current.notificationChimeEnabled)
    }

    // PDF export
    fun exportClinicalPdf() {
        viewModelScope.launch {
            try {
                val uri = withContext(Dispatchers.IO) {
                    val snapshot = repository.getFullReportData()
                    PdfReportGenerator.generateClinicalReportPdf(
                        context = getApplication(),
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

    // Offline JSON backup & restore
    fun writeBackupToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val json = repository.exportBackupJson()
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    prefs.updateLastBackupTimestamp(System.currentTimeMillis())
                }
                _events.emit(UiEvent.ShowMessage("Offline backup exported successfully"))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage("Backup export failed: ${e.localizedMessage}"))
            }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val count = withContext(Dispatchers.IO) {
                    val raw = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: throw IllegalStateException("Could not read backup file")
                    val restored = repository.importBackupJson(raw)
                    repository.getAllMedicinesSnapshot()
                        .filter { it.reminderEnabled }
                        .forEach { MedicineAlarmScheduler.scheduleMedicine(getApplication(), it) }
                    restored
                }
                _events.emit(UiEvent.ShowMessage("Restored $count records from backup"))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage("Restore failed: ${e.localizedMessage}"))
            }
        }
    }
}

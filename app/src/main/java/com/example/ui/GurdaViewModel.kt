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
import com.example.data.remote.FirestoreCloudRepository
import com.example.data.remote.UiState
import com.example.data.repository.FullReportSnapshot
import com.example.export.PdfReportGenerator
import com.example.notifications.MedicineAlarmScheduler
import com.example.notifications.NotificationHelper
import com.example.security.PinSecurityHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
    data class SharePdf(val uri: Uri) : UiEvent
}

class GurdaViewModel(
    private val app: Application,
    private val cloudRepo: FirestoreCloudRepository,
    private val prefs: SettingsPreferences,
    val currentUserId: String,
    val currentUserEmail: String?,
) : ViewModel() {

    private val _cloudSyncError = MutableStateFlow<String?>(null)
    val cloudSyncError: StateFlow<String?> = _cloudSyncError.asStateFlow()

    val settings: StateFlow<AppSettings> = prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = AppSettings(),
    )

    private fun <T> Flow<T>.observeAsUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                val msg = rootError.localizedMessage ?: "Failed to sync $label"
                _cloudSyncError.value = msg
                emit(UiState.Error(msg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading,
            )

    private fun <T> Flow<List<T>>.observeListSafe(label: String): StateFlow<List<T>> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing $label", rootError)
            _cloudSyncError.value = rootError.localizedMessage ?: "Cloud sync warning ($label)"
            emit(emptyList())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    val todayFluids: StateFlow<List<FluidEntryEntity>> =
        cloudRepo.observeTodayFluids(currentUserId).observeListSafe("todayFluids")

    val allFluids: StateFlow<List<FluidEntryEntity>> =
        cloudRepo.observeAllFluids(currentUserId).observeListSafe("allFluids")

    val medicines: StateFlow<List<MedicineEntity>> =
        cloudRepo.observeMedicines(currentUserId)
            .onEach { meds -> cloudRepo.syncMedicinesToLocalCache(meds) }
            .observeListSafe("medicines")

    val labs: StateFlow<List<LabResultEntity>> =
        cloudRepo.observeLabs(currentUserId).observeListSafe("labs")

    val dialysisSessions: StateFlow<List<DialysisSessionEntity>> =
        cloudRepo.observeDialysisSessions(currentUserId).observeListSafe("dialysisSessions")

    val dialysisSessionsState: StateFlow<UiState<List<DialysisSessionEntity>>> =
        cloudRepo.observeDialysisSessions(currentUserId).observeAsUiState("dialysisSessions")

    val medicalHistory: StateFlow<MedicalHistoryEntity?> =
        cloudRepo.observeMedicalHistory(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing medicalHistory", rootError)
                _cloudSyncError.value = rootError.localizedMessage ?: "Cloud sync warning"
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = null,
            )

    val expenses: StateFlow<List<ExpenseEntity>> =
        cloudRepo.observeExpenses(currentUserId).observeListSafe("expenses")

    val savingsEntries: StateFlow<List<SavingsEntryEntity>> =
        cloudRepo.observeSavings(currentUserId).observeListSafe("savings")

    private val _events = MutableSharedFlow<UiEvent>()
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            cloudRepo.syncInitialStateOnSignIn(currentUserId)
                .onFailure { err ->
                    _cloudSyncError.value = err.localizedMessage
                }
        }
    }

    fun dismissCloudError() {
        _cloudSyncError.value = null
    }

    // Fluid actions
    fun addFluid(amountMl: Int, beverageType: String, notes: String = "") {
        if (amountMl <= 0) return
        viewModelScope.launch {
            cloudRepo.addFluidEntry(currentUserId, amountMl, beverageType, notes)
                .onSuccess { _events.emit(UiEvent.ShowMessage("Logged $amountMl mL ($beverageType)")) }
                .onFailure { emitFailure("save fluid log", it) }
        }
    }

    fun deleteFluid(id: Long) {
        viewModelScope.launch {
            cloudRepo.deleteFluidEntry(currentUserId, id)
                .onFailure { emitFailure("delete fluid entry", it) }
        }
    }

    // Medicine actions
    fun saveMedicine(medicine: MedicineEntity) {
        viewModelScope.launch {
            cloudRepo.saveMedicine(currentUserId, medicine)
                .onSuccess { saved ->
                    MedicineAlarmScheduler.scheduleMedicine(app, saved)
                    _events.emit(UiEvent.ShowMessage("Saved ${saved.name} & updated alarm"))
                }
                .onFailure { emitFailure("save medicine", it) }
        }
    }

    fun markMedicineTakenToday(id: Long) {
        viewModelScope.launch {
            cloudRepo.markMedicineTakenToday(currentUserId, id)
                .onSuccess { _events.emit(UiEvent.ShowMessage("Marked dose as taken today")) }
                .onFailure { emitFailure("mark medicine taken", it) }
        }
    }

    fun toggleMedicineReminder(medicine: MedicineEntity, enabled: Boolean) {
        viewModelScope.launch {
            cloudRepo.toggleMedicineReminder(currentUserId, medicine.id, enabled)
                .onSuccess {
                    if (enabled) {
                        MedicineAlarmScheduler.scheduleMedicine(app, medicine.copy(reminderEnabled = true))
                    } else {
                        MedicineAlarmScheduler.cancelMedicine(app, medicine.id)
                    }
                }
                .onFailure { emitFailure("update medicine reminder", it) }
        }
    }

    fun deleteMedicine(id: Long) {
        viewModelScope.launch {
            MedicineAlarmScheduler.cancelMedicine(app, id)
            cloudRepo.deleteMedicine(currentUserId, id)
                .onSuccess { _events.emit(UiEvent.ShowMessage("Medicine removed")) }
                .onFailure { emitFailure("delete medicine", it) }
        }
    }

    // Lab actions
    fun addLabResult(result: LabResultEntity) {
        viewModelScope.launch {
            cloudRepo.addLabResult(currentUserId, result)
                .onSuccess { _events.emit(UiEvent.ShowMessage("Lab result saved to cloud")) }
                .onFailure { emitFailure("save lab result", it) }
        }
    }

    fun deleteLabResult(id: Long) {
        viewModelScope.launch {
            cloudRepo.deleteLabResult(currentUserId, id)
                .onFailure { emitFailure("delete lab result", it) }
        }
    }

    // Dialysis session actions
    fun addDialysisSession(session: DialysisSessionEntity) {
        viewModelScope.launch {
            cloudRepo.addDialysisSession(currentUserId, session)
                .onSuccess { _events.emit(UiEvent.ShowMessage("Dialysis session saved to cloud")) }
                .onFailure { emitFailure("save dialysis session", it) }
        }
    }

    fun updateDialysisSession(session: DialysisSessionEntity) {
        viewModelScope.launch {
            cloudRepo.updateDialysisSession(currentUserId, session)
                .onSuccess { _events.emit(UiEvent.ShowMessage("Dialysis session updated")) }
                .onFailure { emitFailure("update dialysis session", it) }
        }
    }

    fun deleteDialysisSession(id: Long) {
        viewModelScope.launch {
            cloudRepo.deleteDialysisSession(currentUserId, id)
                .onSuccess { _events.emit(UiEvent.ShowMessage("Dialysis session deleted")) }
                .onFailure { emitFailure("delete dialysis session", it) }
        }
    }

    // Medical history
    fun saveMedicalHistory(history: MedicalHistoryEntity) {
        viewModelScope.launch {
            cloudRepo.saveMedicalHistory(currentUserId, history)
                .onSuccess { _events.emit(UiEvent.ShowMessage("Medical history updated")) }
                .onFailure { emitFailure("save medical history", it) }
        }
    }

    // Expenses & Savings
    fun addExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            cloudRepo.addExpense(currentUserId, expense)
                .onSuccess { _events.emit(UiEvent.ShowMessage("Expense recorded")) }
                .onFailure { emitFailure("save expense", it) }
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            cloudRepo.deleteExpense(currentUserId, id)
                .onFailure { emitFailure("delete expense", it) }
        }
    }

    fun addSavingsEntry(entry: SavingsEntryEntity) {
        viewModelScope.launch {
            cloudRepo.addSavingsEntry(currentUserId, entry)
                .onSuccess { _events.emit(UiEvent.ShowMessage("Saved to ${entry.cycleType.lowercase()} savings jar")) }
                .onFailure { emitFailure("save entry", it) }
        }
    }

    fun deleteSavingsEntry(id: Long) {
        viewModelScope.launch {
            cloudRepo.deleteSavingsEntry(currentUserId, id)
                .onFailure { emitFailure("delete saving", it) }
        }
    }

    // Settings (persisted locally + synced to Firestore /users/{uid})
    private fun pushSettingsToCloud() {
        viewModelScope.launch {
            val snap = prefs.getSnapshot()
            cloudRepo.saveSettingsProfile(currentUserId, snap)
        }
    }

    fun setDailyFluidLimit(limitMl: Int) {
        viewModelScope.launch {
            prefs.setDailyFluidLimit(limitMl)
            pushSettingsToCloud()
            _events.emit(UiEvent.ShowMessage("Daily fluid limit updated to $limitMl mL"))
        }
    }

    fun setMonthlyBudget(amount: Double) {
        viewModelScope.launch {
            prefs.setMonthlyBudget(amount)
            pushSettingsToCloud()
            _events.emit(UiEvent.ShowMessage("Monthly budget saved"))
        }
    }

    fun setAllowanceConfig(cycle: String, amount: Double, nextAllowanceMillis: Long) {
        viewModelScope.launch {
            prefs.setAllowanceConfig(cycle, amount, nextAllowanceMillis)
            pushSettingsToCloud()
            _events.emit(UiEvent.ShowMessage("Updated ${cycle.lowercase()} allowance"))
        }
    }

    fun setCurrencyCode(code: String) {
        viewModelScope.launch {
            prefs.setCurrencyCode(code)
            pushSettingsToCloud()
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            prefs.setThemeMode(mode)
            pushSettingsToCloud()
        }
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
        viewModelScope.launch {
            prefs.setStartupChimeEnabled(enabled)
            pushSettingsToCloud()
        }
    }

    fun setNotificationChimeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setNotificationChimeEnabled(enabled)
            pushSettingsToCloud()
        }
    }

    fun setChimeVolume(volume: Float) {
        viewModelScope.launch {
            prefs.setChimeVolume(volume)
            pushSettingsToCloud()
        }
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
            pushSettingsToCloud()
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
                val snapshot = FullReportSnapshot(
                    history = medicalHistory.value,
                    fluids = allFluids.value,
                    medicines = medicines.value,
                    labs = labs.value,
                    dialysisSessions = dialysisSessions.value,
                    expenses = expenses.value,
                    savingsEntries = savingsEntries.value,
                )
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

    // Offline JSON backup & cloud-backed restore
    fun writeBackupToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val snapshot = FullReportSnapshot(
                    history = medicalHistory.value,
                    fluids = allFluids.value,
                    medicines = medicines.value,
                    labs = labs.value,
                    dialysisSessions = dialysisSessions.value,
                    expenses = expenses.value,
                    savingsEntries = savingsEntries.value,
                )
                withContext(Dispatchers.IO) {
                    val json = cloudRepo.buildBackupJson(snapshot)
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    prefs.updateLastBackupTimestamp(System.currentTimeMillis())
                }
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
                cloudRepo.importBackupJsonToCloud(currentUserId, raw)
                    .onSuccess { count ->
                        _events.emit(UiEvent.ShowMessage("Restored $count records to your cloud account"))
                    }
                    .onFailure { err ->
                        emitFailure("restore backup", err)
                    }
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage("Restore failed: ${e.localizedMessage}"))
            }
        }
    }

    private suspend fun emitFailure(action: String, error: Throwable) {
        val msg = error.localizedMessage ?: "Could not $action"
        _cloudSyncError.value = msg
        _events.emit(UiEvent.ShowMessage("Unable to $action: $msg"))
    }

    private companion object {
        const val TAG = "GurdaVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}

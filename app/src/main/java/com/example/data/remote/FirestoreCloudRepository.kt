package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.AllowanceCycle
import com.example.data.local.DialysisSessionEntity
import com.example.data.local.ExpenseCategory
import com.example.data.local.ExpenseEntity
import com.example.data.local.FluidEntryEntity
import com.example.data.local.LabResultEntity
import com.example.data.local.MedicalHistoryEntity
import com.example.data.local.MedicineCategory
import com.example.data.local.MedicineEntity
import com.example.data.local.SavingsEntryEntity
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SettingsPreferences
import com.example.data.repository.FullReportSnapshot
import com.example.data.repository.GurdaRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

class FirestoreCloudRepository(
    private val db: FirebaseFirestore,
    private val localRoomRepo: GurdaRepository,
    private val prefs: SettingsPreferences,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(
        context: Context,
        localRoomRepo: GurdaRepository,
        prefs: SettingsPreferences,
    ) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localRoomRepo = localRoomRepo,
        prefs = prefs,
    )

    private val fluidDocIds = ConcurrentHashMap<Long, String>()
    private val medicineDocIds = ConcurrentHashMap<Long, String>()
    private val labDocIds = ConcurrentHashMap<Long, String>()
    private val sessionDocIds = ConcurrentHashMap<Long, String>()
    private val expenseDocIds = ConcurrentHashMap<Long, String>()
    private val savingDocIds = ConcurrentHashMap<Long, String>()

    private fun requireUidForWrite(expectedUid: String): String {
        val current = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(current == expectedUid) { "Signed-in account changed; refusing cross-user write." }
        return current
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun subCol(uid: String, name: String) = userDoc(uid).collection(name)

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    fun observeTodayFluids(uid: String): Flow<List<FluidEntryEntity>> =
        observeAllFluids(uid).map { all ->
            val (start, end) = GurdaRepository.todayRangeMillis()
            all.filter { it.timestampMillis in start until end }
        }

    fun observeAllFluids(uid: String): Flow<List<FluidEntryEntity>> {
        val path = "users/$uid/fluids"
        return subCol(uid, "fluids")
            .orderBy("timestampMillis", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(FluidEntryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.let { dto ->
                            val localId = stableLocalIdFromDocId(doc.id)
                            fluidDocIds[localId] = doc.id
                            dto.toEntity(localId)
                        }
                }
            }
            .logFirestoreErrors(uid, path)
    }

    fun observeMedicines(uid: String): Flow<List<MedicineEntity>> {
        val path = "users/$uid/medicines"
        return subCol(uid, "medicines")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(MedicineDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.let { dto ->
                            val localId = stableLocalIdFromDocId(doc.id)
                            medicineDocIds[localId] = doc.id
                            dto.toEntity(localId)
                        }
                }.sortedWith(compareBy<MedicineEntity> { it.reminderHour }.thenBy { it.reminderMinute })
            }
            .logFirestoreErrors(uid, path)
    }

    fun observeLabs(uid: String): Flow<List<LabResultEntity>> {
        val path = "users/$uid/labs"
        return subCol(uid, "labs")
            .orderBy("testDateMillis", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(LabResultDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.let { dto ->
                            val localId = stableLocalIdFromDocId(doc.id)
                            labDocIds[localId] = doc.id
                            dto.toEntity(localId)
                        }
                }
            }
            .logFirestoreErrors(uid, path)
    }

    fun observeDialysisSessions(uid: String): Flow<List<DialysisSessionEntity>> {
        val path = "users/$uid/dialysis_sessions"
        return subCol(uid, "dialysis_sessions")
            .orderBy("sessionDateMillis", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(DialysisSessionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.let { dto ->
                            val localId = stableLocalIdFromDocId(doc.id)
                            sessionDocIds[localId] = doc.id
                            dto.toEntity(localId)
                        }
                }
            }
            .logFirestoreErrors(uid, path)
    }

    fun observeMedicalHistory(uid: String): Flow<MedicalHistoryEntity?> {
        val path = "users/$uid/medical_history/primary"
        return subCol(uid, "medical_history").document("primary")
            .snapshots()
            .map { doc ->
                if (!doc.exists()) null
                else doc.toObject(MedicalHistoryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.toEntity()
            }
            .logFirestoreErrors(uid, path)
    }

    fun observeExpenses(uid: String): Flow<List<ExpenseEntity>> {
        val path = "users/$uid/expenses"
        return subCol(uid, "expenses")
            .orderBy("dateMillis", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(ExpenseDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.let { dto ->
                            val localId = stableLocalIdFromDocId(doc.id)
                            expenseDocIds[localId] = doc.id
                            dto.toEntity(localId)
                        }
                }
            }
            .logFirestoreErrors(uid, path)
    }

    fun observeSavings(uid: String): Flow<List<SavingsEntryEntity>> {
        val path = "users/$uid/savings"
        return subCol(uid, "savings")
            .orderBy("dateMillis", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(SavingsEntryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.let { dto ->
                            val localId = stableLocalIdFromDocId(doc.id)
                            savingDocIds[localId] = doc.id
                            dto.toEntity(localId)
                        }
                }
            }
            .logFirestoreErrors(uid, path)
    }

    fun observeUserSettings(uid: String): Flow<UserSettingsDoc?> {
        val path = "users/$uid"
        return userDoc(uid)
            .snapshots()
            .map { doc ->
                if (!doc.exists()) null
                else doc.toObject(UserSettingsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(uid, path)
    }

    suspend fun syncMedicinesToLocalCache(medicines: List<MedicineEntity>) {
        runCatching { localRoomRepo.replaceMedicinesCache(medicines) }
    }

    suspend fun syncInitialStateOnSignIn(uid: String): Result<Unit> {
        var path = "users/$uid"
        return try {
            requireUidForWrite(uid)
            val userSnap = userDoc(uid).get().await()
            if (userSnap.exists()) {
                userSnap.toObject(UserSettingsDoc::class.java)?.let { remote ->
                    prefs.applyRemoteSettings(
                        dailyFluidLimitMl = remote.dailyFluidLimitMl,
                        monthlyBudget = remote.monthlyBudget,
                        allowanceCycle = remote.allowanceCycle,
                        allowanceAmount = remote.allowanceAmount,
                        nextAllowanceMillis = remote.nextAllowanceMillis,
                        currencyCode = remote.currencyCode,
                        themeMode = remote.themeMode,
                        startupChimeEnabled = remote.startupChimeEnabled,
                        notificationChimeEnabled = remote.notificationChimeEnabled,
                        chimeVolume = remote.chimeVolume.toFloat(),
                        hydrationReminderEnabled = remote.hydrationReminderEnabled,
                        hydrationReminderHours = remote.hydrationReminderHours,
                    )
                }
            } else {
                saveSettingsProfile(uid, prefs.getSnapshot()).getOrThrow()
            }

            if (!prefs.isCloudMigrationDone(uid)) {
                val localData = localRoomRepo.getFullReportData()
                localData.history?.let { hist ->
                    path = "users/$uid/medical_history/primary"
                    val remoteHist = subCol(uid, "medical_history").document("primary").get().await()
                    if (!remoteHist.exists() && hist.patientName.isNotBlank()) {
                        saveMedicalHistory(uid, hist).getOrThrow()
                    }
                }
                if (localData.fluids.isNotEmpty() && subCol(uid, "fluids").limit(1).get().await().isEmpty) {
                    localData.fluids.forEach { f ->
                        writeFluidWithDocId(uid, "legacy_fluid_${f.id}", f).getOrThrow()
                    }
                }
                if (localData.medicines.isNotEmpty() && subCol(uid, "medicines").limit(1).get().await().isEmpty) {
                    localData.medicines.forEach { m ->
                        writeMedicineWithDocId(uid, "legacy_med_${m.id}", m).getOrThrow()
                    }
                }
                if (localData.labs.isNotEmpty() && subCol(uid, "labs").limit(1).get().await().isEmpty) {
                    localData.labs.forEach { l ->
                        writeLabWithDocId(uid, "legacy_lab_${l.id}", l).getOrThrow()
                    }
                }
                if (localData.dialysisSessions.isNotEmpty() && subCol(uid, "dialysis_sessions").limit(1).get().await().isEmpty) {
                    localData.dialysisSessions.forEach { s ->
                        writeDialysisSessionWithDocId(uid, "legacy_sess_${s.id}", s).getOrThrow()
                    }
                }
                if (localData.expenses.isNotEmpty() && subCol(uid, "expenses").limit(1).get().await().isEmpty) {
                    localData.expenses.forEach { e ->
                        writeExpenseWithDocId(uid, "legacy_exp_${e.id}", e).getOrThrow()
                    }
                }
                if (localData.savingsEntries.isNotEmpty() && subCol(uid, "savings").limit(1).get().await().isEmpty) {
                    localData.savingsEntries.forEach { s ->
                        writeSavingWithDocId(uid, "legacy_sav_${s.id}", s).getOrThrow()
                    }
                }
                prefs.markCloudMigrationDone(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSettingsProfile(uid: String, settings: AppSettings): Result<Unit> {
        val path = "users/$uid"
        return try {
            requireUidForWrite(uid)
            val safeCycle = AllowanceCycle.entries.firstOrNull { it.name == settings.allowanceCycle }?.name
                ?: AllowanceCycle.WEEKLY.name
            val safeTheme = if (settings.themeMode in setOf("SYSTEM", "LIGHT", "DARK")) settings.themeMode else "SYSTEM"
            val docRef = userDoc(uid)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "dailyFluidLimitMl" to settings.dailyFluidLimitMl.coerceIn(300, 4000),
                        "monthlyBudget" to settings.monthlyBudget.coerceIn(0.0, 100_000_000.0),
                        "allowanceCycle" to safeCycle,
                        "allowanceAmount" to settings.allowanceAmount.coerceIn(0.0, 100_000_000.0),
                        "nextAllowanceMillis" to settings.nextAllowanceMillis.coerceAtLeast(0L),
                        "currencyCode" to settings.currencyCode.trim().ifBlank { "PKR" }.take(10),
                        "themeMode" to safeTheme,
                        "startupChimeEnabled" to settings.startupChimeEnabled,
                        "notificationChimeEnabled" to settings.notificationChimeEnabled,
                        "chimeVolume" to settings.chimeVolume.toDouble().coerceIn(0.0, 1.0),
                        "hydrationReminderEnabled" to settings.hydrationReminderEnabled,
                        "hydrationReminderHours" to settings.hydrationReminderHours.coerceIn(1, 12),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dailyFluidLimitMl" to settings.dailyFluidLimitMl.coerceIn(300, 4000),
                        "monthlyBudget" to settings.monthlyBudget.coerceIn(0.0, 100_000_000.0),
                        "allowanceCycle" to safeCycle,
                        "allowanceAmount" to settings.allowanceAmount.coerceIn(0.0, 100_000_000.0),
                        "nextAllowanceMillis" to settings.nextAllowanceMillis.coerceAtLeast(0L),
                        "currencyCode" to settings.currencyCode.trim().ifBlank { "PKR" }.take(10),
                        "themeMode" to safeTheme,
                        "startupChimeEnabled" to settings.startupChimeEnabled,
                        "notificationChimeEnabled" to settings.notificationChimeEnabled,
                        "chimeVolume" to settings.chimeVolume.toDouble().coerceIn(0.0, 1.0),
                        "hydrationReminderEnabled" to settings.hydrationReminderEnabled,
                        "hydrationReminderHours" to settings.hydrationReminderHours.coerceIn(1, 12),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // Fluids
    suspend fun addFluidEntry(uid: String, amountMl: Int, beverageType: String, notes: String = ""): Result<Unit> {
        val docRef = subCol(uid, "fluids").document()
        return writeFluidWithDocId(
            uid,
            docRef.id,
            FluidEntryEntity(
                amountMl = amountMl,
                beverageType = beverageType,
                notes = notes,
                timestampMillis = System.currentTimeMillis(),
            ),
        )
    }

    private suspend fun writeFluidWithDocId(uid: String, docId: String, entry: FluidEntryEntity): Result<Unit> {
        val path = "users/$uid/fluids/$docId"
        return try {
            requireUidForWrite(uid)
            val payload = mapOf(
                "amountMl" to entry.amountMl.coerceIn(1, 10000),
                "beverageType" to entry.beverageType.trim().ifBlank { "Water" }.take(80),
                "notes" to entry.notes.trim().take(500),
                "timestampMillis" to entry.timestampMillis.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            subCol(uid, "fluids").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFluidEntry(uid: String, localId: Long): Result<Unit> {
        val docId = fluidDocIds[localId] ?: return Result.failure(IllegalArgumentException("Fluid record not found"))
        val path = "users/$uid/fluids/$docId"
        return try {
            requireUidForWrite(uid)
            subCol(uid, "fluids").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Medicines
    suspend fun saveMedicine(uid: String, medicine: MedicineEntity): Result<MedicineEntity> {
        val existingDocId = if (medicine.id > 0L) medicineDocIds[medicine.id] else null
        return if (existingDocId != null) {
            updateMedicineWithDocId(uid, existingDocId, medicine)
        } else {
            val docRef = subCol(uid, "medicines").document()
            writeMedicineWithDocId(uid, docRef.id, medicine)
        }
    }

    private suspend fun writeMedicineWithDocId(uid: String, docId: String, medicine: MedicineEntity): Result<MedicineEntity> {
        val path = "users/$uid/medicines/$docId"
        return try {
            requireUidForWrite(uid)
            val safeCategory = MedicineCategory.entries.firstOrNull { it.name == medicine.category }?.name
                ?: MedicineCategory.PILL.name
            val payload = mapOf(
                "name" to medicine.name.trim().ifBlank { "Medicine" }.take(120),
                "category" to safeCategory,
                "dosage" to medicine.dosage.trim().ifBlank { "1 dose" }.take(120),
                "doctorName" to medicine.doctorName.trim().take(120),
                "instructions" to medicine.instructions.trim().take(300),
                "reminderHour" to medicine.reminderHour.coerceIn(0, 23),
                "reminderMinute" to medicine.reminderMinute.coerceIn(0, 59),
                "reminderEnabled" to medicine.reminderEnabled,
                "lastTakenDayKey" to medicine.lastTakenDayKey.take(20),
                "createdAtMillis" to medicine.createdAtMillis.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            subCol(uid, "medicines").document(docId).set(payload).await()
            val assignedLocalId = stableLocalIdFromDocId(docId)
            medicineDocIds[assignedLocalId] = docId
            Result.success(medicine.copy(id = assignedLocalId))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun updateMedicineWithDocId(uid: String, docId: String, medicine: MedicineEntity): Result<MedicineEntity> {
        val path = "users/$uid/medicines/$docId"
        return try {
            requireUidForWrite(uid)
            val safeCategory = MedicineCategory.entries.firstOrNull { it.name == medicine.category }?.name
                ?: MedicineCategory.PILL.name
            subCol(uid, "medicines").document(docId).update(
                mapOf(
                    "name" to medicine.name.trim().ifBlank { "Medicine" }.take(120),
                    "category" to safeCategory,
                    "dosage" to medicine.dosage.trim().ifBlank { "1 dose" }.take(120),
                    "doctorName" to medicine.doctorName.trim().take(120),
                    "instructions" to medicine.instructions.trim().take(300),
                    "reminderHour" to medicine.reminderHour.coerceIn(0, 23),
                    "reminderMinute" to medicine.reminderMinute.coerceIn(0, 59),
                    "reminderEnabled" to medicine.reminderEnabled,
                    "lastTakenDayKey" to medicine.lastTakenDayKey.take(20),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(medicine)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markMedicineTakenToday(uid: String, localId: Long): Result<Unit> {
        val docId = medicineDocIds[localId] ?: return Result.failure(IllegalArgumentException("Medicine not found"))
        val path = "users/$uid/medicines/$docId"
        return try {
            requireUidForWrite(uid)
            subCol(uid, "medicines").document(docId).update(
                mapOf(
                    "lastTakenDayKey" to GurdaRepository.todayKey(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMedicineReminder(uid: String, localId: Long, enabled: Boolean): Result<Unit> {
        val docId = medicineDocIds[localId] ?: return Result.failure(IllegalArgumentException("Medicine not found"))
        val path = "users/$uid/medicines/$docId"
        return try {
            requireUidForWrite(uid)
            subCol(uid, "medicines").document(docId).update(
                mapOf(
                    "reminderEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMedicine(uid: String, localId: Long): Result<Unit> {
        val docId = medicineDocIds[localId] ?: return Result.failure(IllegalArgumentException("Medicine not found"))
        val path = "users/$uid/medicines/$docId"
        return try {
            requireUidForWrite(uid)
            subCol(uid, "medicines").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Labs
    suspend fun addLabResult(uid: String, result: LabResultEntity): Result<Unit> {
        val docRef = subCol(uid, "labs").document()
        return writeLabWithDocId(uid, docRef.id, result)
    }

    private suspend fun writeLabWithDocId(uid: String, docId: String, result: LabResultEntity): Result<Unit> {
        val path = "users/$uid/labs/$docId"
        return try {
            requireUidForWrite(uid)
            val payload = mapOf<String, Any?>(
                "testDateMillis" to result.testDateMillis.coerceAtLeast(0L),
                "creatinineMgDl" to result.creatinineMgDl?.takeIf { it in 0.0..100.0 },
                "egfr" to result.egfr?.takeIf { it in 0.0..300.0 },
                "potassiumMeqL" to result.potassiumMeqL?.takeIf { it in 0.0..20.0 },
                "sodiumMeqL" to result.sodiumMeqL?.takeIf { it in 50.0..250.0 },
                "hemoglobinGDl" to result.hemoglobinGDl?.takeIf { it in 0.0..30.0 },
                "ureaMgDl" to result.ureaMgDl?.takeIf { it in 0.0..1000.0 },
                "calciumMgDl" to result.calciumMgDl?.takeIf { it in 0.0..30.0 },
                "phosphorusMgDl" to result.phosphorusMgDl?.takeIf { it in 0.0..30.0 },
                "albuminGDl" to result.albuminGDl?.takeIf { it in 0.0..15.0 },
                "systolicBp" to result.systolicBp?.takeIf { it in 30..320 },
                "diastolicBp" to result.diastolicBp?.takeIf { it in 20..220 },
                "weightKg" to result.weightKg?.takeIf { it in 0.0..500.0 },
                "labCenter" to result.labCenter.trim().take(160),
                "notes" to result.notes.trim().take(2000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).entries.mapNotNull { (k, v) -> v?.let { k to it } }.toMap()
            subCol(uid, "labs").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLabResult(uid: String, localId: Long): Result<Unit> {
        val docId = labDocIds[localId] ?: return Result.failure(IllegalArgumentException("Lab record not found"))
        val path = "users/$uid/labs/$docId"
        return try {
            requireUidForWrite(uid)
            subCol(uid, "labs").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Dialysis Sessions (Create + Full Edit + Delete)
    suspend fun addDialysisSession(uid: String, session: DialysisSessionEntity): Result<Unit> {
        val docRef = subCol(uid, "dialysis_sessions").document()
        return writeDialysisSessionWithDocId(uid, docRef.id, session)
    }

    private suspend fun writeDialysisSessionWithDocId(
        uid: String,
        docId: String,
        session: DialysisSessionEntity,
    ): Result<Unit> {
        val path = "users/$uid/dialysis_sessions/$docId"
        return try {
            requireUidForWrite(uid)
            val payload = mapOf<String, Any?>(
                "sessionDateMillis" to session.sessionDateMillis.coerceAtLeast(0L),
                "machineModel" to session.machineModel.trim().ifBlank { "Fresenius Hemodialysis" }.take(120),
                "bloodFlowQb" to session.bloodFlowQb?.takeIf { it in 0..1000 },
                "dialysateFlowQd" to session.dialysateFlowQd?.takeIf { it in 0..2000 },
                "ufGoalMl" to session.ufGoalMl?.takeIf { it in 0..20000 },
                "ufRemovedMl" to session.ufRemovedMl?.takeIf { it in 0..20000 },
                "ufRateMlHr" to session.ufRateMlHr?.takeIf { it in 0..10000 },
                "arterialPressure" to session.arterialPressure?.takeIf { it in -600..600 },
                "venousPressure" to session.venousPressure?.takeIf { it in -200..600 },
                "tmpPressure" to session.tmpPressure?.takeIf { it in -200..800 },
                "conductivityMsCm" to session.conductivityMsCm?.takeIf { it in 5.0..25.0 },
                "temperatureC" to session.temperatureC?.takeIf { it in 30.0..45.0 },
                "ktv" to session.ktv?.takeIf { it in 0.0..10.0 },
                "durationMinutes" to session.durationMinutes?.takeIf { it in 0..1440 },
                "preWeightKg" to session.preWeightKg?.takeIf { it in 0.0..500.0 },
                "postWeightKg" to session.postWeightKg?.takeIf { it in 0.0..500.0 },
                "systolicBp" to session.systolicBp?.takeIf { it in 30..320 },
                "diastolicBp" to session.diastolicBp?.takeIf { it in 20..220 },
                "rawOcrText" to session.rawOcrText.take(10000),
                "notes" to session.notes.trim().take(2000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).entries.mapNotNull { (k, v) -> v?.let { k to it } }.toMap()
            subCol(uid, "dialysis_sessions").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDialysisSession(uid: String, session: DialysisSessionEntity): Result<Unit> {
        val docId = sessionDocIds[session.id]
            ?: return Result.failure(IllegalArgumentException("Dialysis session not found for editing"))
        val path = "users/$uid/dialysis_sessions/$docId"
        return try {
            requireUidForWrite(uid)
            fun optUpdate(v: Any?): Any = v ?: FieldValue.delete()
            val updateMap = mapOf<String, Any>(
                "sessionDateMillis" to session.sessionDateMillis.coerceAtLeast(0L),
                "machineModel" to session.machineModel.trim().ifBlank { "Fresenius Hemodialysis" }.take(120),
                "bloodFlowQb" to optUpdate(session.bloodFlowQb?.takeIf { it in 0..1000 }),
                "dialysateFlowQd" to optUpdate(session.dialysateFlowQd?.takeIf { it in 0..2000 }),
                "ufGoalMl" to optUpdate(session.ufGoalMl?.takeIf { it in 0..20000 }),
                "ufRemovedMl" to optUpdate(session.ufRemovedMl?.takeIf { it in 0..20000 }),
                "ufRateMlHr" to optUpdate(session.ufRateMlHr?.takeIf { it in 0..10000 }),
                "arterialPressure" to optUpdate(session.arterialPressure?.takeIf { it in -600..600 }),
                "venousPressure" to optUpdate(session.venousPressure?.takeIf { it in -200..600 }),
                "tmpPressure" to optUpdate(session.tmpPressure?.takeIf { it in -200..800 }),
                "conductivityMsCm" to optUpdate(session.conductivityMsCm?.takeIf { it in 5.0..25.0 }),
                "temperatureC" to optUpdate(session.temperatureC?.takeIf { it in 30.0..45.0 }),
                "ktv" to optUpdate(session.ktv?.takeIf { it in 0.0..10.0 }),
                "durationMinutes" to optUpdate(session.durationMinutes?.takeIf { it in 0..1440 }),
                "preWeightKg" to optUpdate(session.preWeightKg?.takeIf { it in 0.0..500.0 }),
                "postWeightKg" to optUpdate(session.postWeightKg?.takeIf { it in 0.0..500.0 }),
                "systolicBp" to optUpdate(session.systolicBp?.takeIf { it in 30..320 }),
                "diastolicBp" to optUpdate(session.diastolicBp?.takeIf { it in 20..220 }),
                "rawOcrText" to session.rawOcrText.take(10000),
                "notes" to session.notes.trim().take(2000),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            subCol(uid, "dialysis_sessions").document(docId).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDialysisSession(uid: String, localId: Long): Result<Unit> {
        val docId = sessionDocIds[localId] ?: return Result.failure(IllegalArgumentException("Dialysis session not found"))
        val path = "users/$uid/dialysis_sessions/$docId"
        return try {
            requireUidForWrite(uid)
            subCol(uid, "dialysis_sessions").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Medical History
    suspend fun saveMedicalHistory(uid: String, history: MedicalHistoryEntity): Result<Unit> {
        val path = "users/$uid/medical_history/primary"
        return try {
            requireUidForWrite(uid)
            val docRef = subCol(uid, "medical_history").document("primary")
            val exists = docRef.get().await().exists()
            val updatedMs = System.currentTimeMillis()
            if (exists) {
                val map = mapOf<String, Any>(
                    "patientName" to history.patientName.trim().take(120),
                    "age" to history.age.trim().take(20),
                    "bloodGroup" to history.bloodGroup.trim().take(20),
                    "ckdStage" to history.ckdStage.trim().ifBlank { "CKD Stage 5 / Dialysis" }.take(120),
                    "dialysisType" to history.dialysisType.trim().ifBlank { "Hemodialysis (3x/week)" }.take(120),
                    "dryWeightKg" to (history.dryWeightKg?.takeIf { it in 0.0..500.0 } ?: FieldValue.delete()),
                    "accessType" to history.accessType.trim().ifBlank { "AV Fistula" }.take(120),
                    "accessSite" to history.accessSite.trim().take(200),
                    "nephrologistName" to history.nephrologistName.trim().take(120),
                    "dialysisCenter" to history.dialysisCenter.trim().take(160),
                    "allergies" to history.allergies.trim().take(500),
                    "comorbidities" to history.comorbidities.trim().take(500),
                    "emergencyContact" to history.emergencyContact.trim().take(200),
                    "notes" to history.notes.trim().take(2000),
                    "updatedAtMillis" to updatedMs,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(map).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "patientName" to history.patientName.trim().take(120),
                    "age" to history.age.trim().take(20),
                    "bloodGroup" to history.bloodGroup.trim().take(20),
                    "ckdStage" to history.ckdStage.trim().ifBlank { "CKD Stage 5 / Dialysis" }.take(120),
                    "dialysisType" to history.dialysisType.trim().ifBlank { "Hemodialysis (3x/week)" }.take(120),
                    "dryWeightKg" to history.dryWeightKg?.takeIf { it in 0.0..500.0 },
                    "accessType" to history.accessType.trim().ifBlank { "AV Fistula" }.take(120),
                    "accessSite" to history.accessSite.trim().take(200),
                    "nephrologistName" to history.nephrologistName.trim().take(120),
                    "dialysisCenter" to history.dialysisCenter.trim().take(160),
                    "allergies" to history.allergies.trim().take(500),
                    "comorbidities" to history.comorbidities.trim().take(500),
                    "emergencyContact" to history.emergencyContact.trim().take(200),
                    "notes" to history.notes.trim().take(2000),
                    "updatedAtMillis" to updatedMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).entries.mapNotNull { (k, v) -> v?.let { k to it } }.toMap()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // Expenses & Savings
    suspend fun addExpense(uid: String, expense: ExpenseEntity): Result<Unit> {
        val docRef = subCol(uid, "expenses").document()
        return writeExpenseWithDocId(uid, docRef.id, expense)
    }

    private suspend fun writeExpenseWithDocId(uid: String, docId: String, expense: ExpenseEntity): Result<Unit> {
        val path = "users/$uid/expenses/$docId"
        return try {
            requireUidForWrite(uid)
            val safeCat = ExpenseCategory.entries.firstOrNull { it.name == expense.category }?.name
                ?: ExpenseCategory.OTHER.name
            val payload = mapOf(
                "title" to expense.title.trim().ifBlank { "Expense" }.take(160),
                "category" to safeCat,
                "amount" to expense.amount.coerceIn(0.0, 100_000_000.0),
                "dateMillis" to expense.dateMillis.coerceAtLeast(0L),
                "notes" to expense.notes.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            subCol(uid, "expenses").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(uid: String, localId: Long): Result<Unit> {
        val docId = expenseDocIds[localId] ?: return Result.failure(IllegalArgumentException("Expense not found"))
        val path = "users/$uid/expenses/$docId"
        return try {
            requireUidForWrite(uid)
            subCol(uid, "expenses").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addSavingsEntry(uid: String, entry: SavingsEntryEntity): Result<Unit> {
        val docRef = subCol(uid, "savings").document()
        return writeSavingWithDocId(uid, docRef.id, entry)
    }

    private suspend fun writeSavingWithDocId(uid: String, docId: String, entry: SavingsEntryEntity): Result<Unit> {
        val path = "users/$uid/savings/$docId"
        return try {
            requireUidForWrite(uid)
            val safeCycle = AllowanceCycle.entries.firstOrNull { it.name == entry.cycleType }?.name
                ?: AllowanceCycle.WEEKLY.name
            val payload = mapOf(
                "title" to entry.title.trim().ifBlank { "Saving" }.take(160),
                "amount" to entry.amount.coerceIn(0.0, 100_000_000.0),
                "cycleType" to safeCycle,
                "dateMillis" to entry.dateMillis.coerceAtLeast(0L),
                "notes" to entry.notes.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            subCol(uid, "savings").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavingsEntry(uid: String, localId: Long): Result<Unit> {
        val docId = savingDocIds[localId] ?: return Result.failure(IllegalArgumentException("Saving entry not found"))
        val path = "users/$uid/savings/$docId"
        return try {
            requireUidForWrite(uid)
            subCol(uid, "savings").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun importBackupJsonToCloud(uid: String, rawJson: String): Result<Int> {
        return try {
            requireUidForWrite(uid)
            val root = JSONObject(rawJson)
            var restored = 0

            root.optJSONObject("medicalHistory")?.let { h ->
                saveMedicalHistory(
                    uid,
                    MedicalHistoryEntity(
                        id = 1,
                        patientName = h.optString("patientName"),
                        age = h.optString("age"),
                        bloodGroup = h.optString("bloodGroup"),
                        ckdStage = h.optString("ckdStage", "CKD Stage 5 / Dialysis"),
                        dialysisType = h.optString("dialysisType", "Hemodialysis"),
                        dryWeightKg = if (h.has("dryWeightKg")) h.optDouble("dryWeightKg") else null,
                        accessType = h.optString("accessType", "AV Fistula"),
                        accessSite = h.optString("accessSite"),
                        nephrologistName = h.optString("nephrologistName"),
                        dialysisCenter = h.optString("dialysisCenter"),
                        allergies = h.optString("allergies"),
                        comorbidities = h.optString("comorbidities"),
                        emergencyContact = h.optString("emergencyContact"),
                        notes = h.optString("notes"),
                    ),
                ).getOrThrow()
                restored++
            }

            root.optJSONArray("fluids")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val f = arr.getJSONObject(i)
                    val docId = "import_f_${f.optLong("timestampMillis", System.currentTimeMillis())}_$i"
                    writeFluidWithDocId(
                        uid,
                        docId,
                        FluidEntryEntity(
                            amountMl = f.optInt("amountMl").coerceAtLeast(1),
                            beverageType = f.optString("beverageType", "Water"),
                            notes = f.optString("notes"),
                            timestampMillis = f.optLong("timestampMillis", System.currentTimeMillis()),
                        ),
                    ).getOrThrow()
                    restored++
                }
            }

            root.optJSONArray("medicines")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val m = arr.getJSONObject(i)
                    val docId = "import_m_${m.optLong("createdAtMillis", System.currentTimeMillis())}_$i"
                    writeMedicineWithDocId(
                        uid,
                        docId,
                        MedicineEntity(
                            name = m.optString("name"),
                            category = m.optString("category", "PILL"),
                            dosage = m.optString("dosage"),
                            doctorName = m.optString("doctorName"),
                            instructions = m.optString("instructions"),
                            reminderHour = m.optInt("reminderHour", 8),
                            reminderMinute = m.optInt("reminderMinute", 0),
                            reminderEnabled = m.optBoolean("reminderEnabled", true),
                            lastTakenDayKey = m.optString("lastTakenDayKey"),
                            createdAtMillis = m.optLong("createdAtMillis", System.currentTimeMillis()),
                        ),
                    ).getOrThrow()
                    restored++
                }
            }

            root.optJSONArray("labs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val l = arr.getJSONObject(i)
                    val docId = "import_l_${l.optLong("testDateMillis", System.currentTimeMillis())}_$i"
                    writeLabWithDocId(
                        uid,
                        docId,
                        LabResultEntity(
                            testDateMillis = l.optLong("testDateMillis", System.currentTimeMillis()),
                            creatinineMgDl = if (l.has("creatinineMgDl")) l.optDouble("creatinineMgDl") else null,
                            egfr = if (l.has("egfr")) l.optDouble("egfr") else null,
                            potassiumMeqL = if (l.has("potassiumMeqL")) l.optDouble("potassiumMeqL") else null,
                            sodiumMeqL = if (l.has("sodiumMeqL")) l.optDouble("sodiumMeqL") else null,
                            hemoglobinGDl = if (l.has("hemoglobinGDl")) l.optDouble("hemoglobinGDl") else null,
                            ureaMgDl = if (l.has("ureaMgDl")) l.optDouble("ureaMgDl") else null,
                            calciumMgDl = if (l.has("calciumMgDl")) l.optDouble("calciumMgDl") else null,
                            phosphorusMgDl = if (l.has("phosphorusMgDl")) l.optDouble("phosphorusMgDl") else null,
                            albuminGDl = if (l.has("albuminGDl")) l.optDouble("albuminGDl") else null,
                            systolicBp = if (l.has("systolicBp")) l.optInt("systolicBp") else null,
                            diastolicBp = if (l.has("diastolicBp")) l.optInt("diastolicBp") else null,
                            weightKg = if (l.has("weightKg")) l.optDouble("weightKg") else null,
                            labCenter = l.optString("labCenter"),
                            notes = l.optString("notes"),
                        ),
                    ).getOrThrow()
                    restored++
                }
            }

            root.optJSONArray("dialysisSessions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.getJSONObject(i)
                    val docId = "import_s_${s.optLong("sessionDateMillis", System.currentTimeMillis())}_$i"
                    writeDialysisSessionWithDocId(
                        uid,
                        docId,
                        DialysisSessionEntity(
                            sessionDateMillis = s.optLong("sessionDateMillis", System.currentTimeMillis()),
                            machineModel = s.optString("machineModel", "Fresenius Hemodialysis"),
                            bloodFlowQb = if (s.has("bloodFlowQb")) s.optInt("bloodFlowQb") else null,
                            dialysateFlowQd = if (s.has("dialysateFlowQd")) s.optInt("dialysateFlowQd") else null,
                            ufGoalMl = if (s.has("ufGoalMl")) s.optInt("ufGoalMl") else null,
                            ufRemovedMl = if (s.has("ufRemovedMl")) s.optInt("ufRemovedMl") else null,
                            ufRateMlHr = if (s.has("ufRateMlHr")) s.optInt("ufRateMlHr") else null,
                            arterialPressure = if (s.has("arterialPressure")) s.optInt("arterialPressure") else null,
                            venousPressure = if (s.has("venousPressure")) s.optInt("venousPressure") else null,
                            tmpPressure = if (s.has("tmpPressure")) s.optInt("tmpPressure") else null,
                            conductivityMsCm = if (s.has("conductivityMsCm")) s.optDouble("conductivityMsCm") else null,
                            temperatureC = if (s.has("temperatureC")) s.optDouble("temperatureC") else null,
                            ktv = if (s.has("ktv")) s.optDouble("ktv") else null,
                            durationMinutes = if (s.has("durationMinutes")) s.optInt("durationMinutes") else null,
                            preWeightKg = if (s.has("preWeightKg")) s.optDouble("preWeightKg") else null,
                            postWeightKg = if (s.has("postWeightKg")) s.optDouble("postWeightKg") else null,
                            systolicBp = if (s.has("systolicBp")) s.optInt("systolicBp") else null,
                            diastolicBp = if (s.has("diastolicBp")) s.optInt("diastolicBp") else null,
                            rawOcrText = s.optString("rawOcrText"),
                            notes = s.optString("notes"),
                        ),
                    ).getOrThrow()
                    restored++
                }
            }

            root.optJSONArray("expenses")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val e = arr.getJSONObject(i)
                    val docId = "import_e_${e.optLong("dateMillis", System.currentTimeMillis())}_$i"
                    writeExpenseWithDocId(
                        uid,
                        docId,
                        ExpenseEntity(
                            title = e.optString("title"),
                            category = e.optString("category", "DIALYSIS"),
                            amount = e.optDouble("amount"),
                            dateMillis = e.optLong("dateMillis", System.currentTimeMillis()),
                            notes = e.optString("notes"),
                        ),
                    ).getOrThrow()
                    restored++
                }
            }

            root.optJSONArray("savingsEntries")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.getJSONObject(i)
                    val docId = "import_sav_${s.optLong("dateMillis", System.currentTimeMillis())}_$i"
                    writeSavingWithDocId(
                        uid,
                        docId,
                        SavingsEntryEntity(
                            title = s.optString("title"),
                            amount = s.optDouble("amount"),
                            cycleType = s.optString("cycleType", "WEEKLY"),
                            dateMillis = s.optLong("dateMillis", System.currentTimeMillis()),
                            notes = s.optString("notes"),
                        ),
                    ).getOrThrow()
                    restored++
                }
            }

            Result.success(restored)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    fun buildBackupJson(snapshot: FullReportSnapshot): String {
        val root = JSONObject()
        root.put("app", "Gurda Saathi")
        root.put("version", 2)
        root.put("exportedAtMillis", System.currentTimeMillis())

        snapshot.history?.let { h ->
            root.put("medicalHistory", JSONObject().apply {
                put("patientName", h.patientName)
                put("age", h.age)
                put("bloodGroup", h.bloodGroup)
                put("ckdStage", h.ckdStage)
                put("dialysisType", h.dialysisType)
                h.dryWeightKg?.let { put("dryWeightKg", it) }
                put("accessType", h.accessType)
                put("accessSite", h.accessSite)
                put("nephrologistName", h.nephrologistName)
                put("dialysisCenter", h.dialysisCenter)
                put("allergies", h.allergies)
                put("comorbidities", h.comorbidities)
                put("emergencyContact", h.emergencyContact)
                put("notes", h.notes)
                put("updatedAtMillis", h.updatedAtMillis)
            })
        }

        root.put("fluids", JSONArray().apply {
            snapshot.fluids.forEach { f ->
                put(JSONObject().apply {
                    put("amountMl", f.amountMl)
                    put("beverageType", f.beverageType)
                    put("notes", f.notes)
                    put("timestampMillis", f.timestampMillis)
                })
            }
        })

        root.put("medicines", JSONArray().apply {
            snapshot.medicines.forEach { m ->
                put(JSONObject().apply {
                    put("name", m.name)
                    put("category", m.category)
                    put("dosage", m.dosage)
                    put("doctorName", m.doctorName)
                    put("instructions", m.instructions)
                    put("reminderHour", m.reminderHour)
                    put("reminderMinute", m.reminderMinute)
                    put("reminderEnabled", m.reminderEnabled)
                    put("lastTakenDayKey", m.lastTakenDayKey)
                    put("createdAtMillis", m.createdAtMillis)
                })
            }
        })

        root.put("labs", JSONArray().apply {
            snapshot.labs.forEach { l ->
                put(JSONObject().apply {
                    put("testDateMillis", l.testDateMillis)
                    l.creatinineMgDl?.let { put("creatinineMgDl", it) }
                    l.egfr?.let { put("egfr", it) }
                    l.potassiumMeqL?.let { put("potassiumMeqL", it) }
                    l.sodiumMeqL?.let { put("sodiumMeqL", it) }
                    l.hemoglobinGDl?.let { put("hemoglobinGDl", it) }
                    l.ureaMgDl?.let { put("ureaMgDl", it) }
                    l.calciumMgDl?.let { put("calciumMgDl", it) }
                    l.phosphorusMgDl?.let { put("phosphorusMgDl", it) }
                    l.albuminGDl?.let { put("albuminGDl", it) }
                    l.systolicBp?.let { put("systolicBp", it) }
                    l.diastolicBp?.let { put("diastolicBp", it) }
                    l.weightKg?.let { put("weightKg", it) }
                    put("labCenter", l.labCenter)
                    put("notes", l.notes)
                })
            }
        })

        root.put("dialysisSessions", JSONArray().apply {
            snapshot.dialysisSessions.forEach { s ->
                put(JSONObject().apply {
                    put("sessionDateMillis", s.sessionDateMillis)
                    put("machineModel", s.machineModel)
                    s.bloodFlowQb?.let { put("bloodFlowQb", it) }
                    s.dialysateFlowQd?.let { put("dialysateFlowQd", it) }
                    s.ufGoalMl?.let { put("ufGoalMl", it) }
                    s.ufRemovedMl?.let { put("ufRemovedMl", it) }
                    s.ufRateMlHr?.let { put("ufRateMlHr", it) }
                    s.arterialPressure?.let { put("arterialPressure", it) }
                    s.venousPressure?.let { put("venousPressure", it) }
                    s.tmpPressure?.let { put("tmpPressure", it) }
                    s.conductivityMsCm?.let { put("conductivityMsCm", it) }
                    s.temperatureC?.let { put("temperatureC", it) }
                    s.ktv?.let { put("ktv", it) }
                    s.durationMinutes?.let { put("durationMinutes", it) }
                    s.preWeightKg?.let { put("preWeightKg", it) }
                    s.postWeightKg?.let { put("postWeightKg", it) }
                    s.systolicBp?.let { put("systolicBp", it) }
                    s.diastolicBp?.let { put("diastolicBp", it) }
                    put("rawOcrText", s.rawOcrText)
                    put("notes", s.notes)
                })
            }
        })

        root.put("expenses", JSONArray().apply {
            snapshot.expenses.forEach { e ->
                put(JSONObject().apply {
                    put("title", e.title)
                    put("category", e.category)
                    put("amount", e.amount)
                    put("dateMillis", e.dateMillis)
                    put("notes", e.notes)
                })
            }
        })

        root.put("savingsEntries", JSONArray().apply {
            snapshot.savingsEntries.forEach { s ->
                put(JSONObject().apply {
                    put("title", s.title)
                    put("amount", s.amount)
                    put("cycleType", s.cycleType)
                    put("dateMillis", s.dateMillis)
                    put("notes", s.notes)
                })
            }
        })

        return root.toString(2)
    }
}

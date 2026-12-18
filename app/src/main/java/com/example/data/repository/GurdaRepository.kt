package com.example.data.repository

import com.example.data.local.DialysisSessionEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.FluidEntryEntity
import com.example.data.local.GurdaSaathiDatabase
import com.example.data.local.LabResultEntity
import com.example.data.local.MedicalHistoryEntity
import com.example.data.local.MedicineEntity
import com.example.data.local.SavingsEntryEntity
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class GurdaRepository(private val db: GurdaSaathiDatabase) {
    private val fluidDao = db.fluidDao()
    private val medicineDao = db.medicineDao()
    private val labDao = db.labResultDao()
    private val dialysisDao = db.dialysisSessionDao()
    private val historyDao = db.medicalHistoryDao()
    private val expenseDao = db.expenseDao()
    private val savingsDao = db.savingsDao()

    fun observeTodayFluids(): Flow<List<FluidEntryEntity>> {
        val (start, end) = todayRangeMillis()
        return fluidDao.observeEntriesBetween(start, end)
    }

    fun observeAllFluids(): Flow<List<FluidEntryEntity>> = fluidDao.observeAll()
    fun observeMedicines(): Flow<List<MedicineEntity>> = medicineDao.observeAll()
    fun observeLabs(): Flow<List<LabResultEntity>> = labDao.observeAll()
    fun observeDialysisSessions(): Flow<List<DialysisSessionEntity>> = dialysisDao.observeAll()
    fun observeMedicalHistory(): Flow<MedicalHistoryEntity?> = historyDao.observe()
    fun observeExpenses(): Flow<List<ExpenseEntity>> = expenseDao.observeAll()
    fun observeSavings(): Flow<List<SavingsEntryEntity>> = savingsDao.observeAll()

    suspend fun addFluidEntry(amountMl: Int, beverageType: String, notes: String = ""): Long {
        return fluidDao.insert(
            FluidEntryEntity(
                amountMl = amountMl,
                beverageType = beverageType,
                notes = notes,
                timestampMillis = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteFluidEntry(id: Long) = fluidDao.deleteById(id)

    suspend fun saveMedicine(medicine: MedicineEntity): Long = medicineDao.insert(medicine)
    suspend fun updateMedicine(medicine: MedicineEntity) = medicineDao.update(medicine)
    suspend fun markMedicineTakenToday(id: Long) = medicineDao.markTaken(id, todayKey())
    suspend fun toggleMedicineReminder(id: Long, enabled: Boolean) = medicineDao.setReminderEnabled(id, enabled)
    suspend fun deleteMedicine(id: Long) = medicineDao.deleteById(id)
    suspend fun getMedicineById(id: Long): MedicineEntity? = medicineDao.getById(id)
    suspend fun getAllMedicinesSnapshot(): List<MedicineEntity> = medicineDao.getAllSnapshot()

    suspend fun addLabResult(result: LabResultEntity): Long = labDao.insert(result)
    suspend fun updateLabResult(result: LabResultEntity) = labDao.update(result)
    suspend fun deleteLabResult(id: Long) = labDao.deleteById(id)

    suspend fun addDialysisSession(session: DialysisSessionEntity): Long = dialysisDao.insert(session)
    suspend fun updateDialysisSession(session: DialysisSessionEntity) = dialysisDao.update(session)
    suspend fun deleteDialysisSession(id: Long) = dialysisDao.deleteById(id)

    suspend fun replaceMedicinesCache(medicines: List<MedicineEntity>) {
        medicineDao.clearAll()
        medicines.forEach { medicineDao.insert(it) }
    }

    suspend fun saveMedicalHistory(history: MedicalHistoryEntity) {
        historyDao.upsert(history.copy(id = 1, updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun addExpense(expense: ExpenseEntity): Long = expenseDao.insert(expense)
    suspend fun deleteExpense(id: Long) = expenseDao.deleteById(id)

    suspend fun addSavingsEntry(entry: SavingsEntryEntity): Long = savingsDao.insert(entry)
    suspend fun deleteSavingsEntry(id: Long) = savingsDao.deleteById(id)

    suspend fun getFullReportData(): FullReportSnapshot {
        return FullReportSnapshot(
            history = historyDao.getSnapshot(),
            fluids = fluidDao.getAllSnapshot(),
            medicines = medicineDao.getAllSnapshot(),
            labs = labDao.getAllSnapshot(),
            dialysisSessions = dialysisDao.getAllSnapshot(),
            expenses = expenseDao.getAllSnapshot(),
            savingsEntries = savingsDao.getAllSnapshot(),
        )
    }

    suspend fun exportBackupJson(): String {
        val snapshot = getFullReportData()
        val root = JSONObject()
        root.put("app", "Gurda Saathi")
        root.put("version", 1)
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

    suspend fun importBackupJson(rawJson: String): Int {
        val root = JSONObject(rawJson)
        var restoredCount = 0

        root.optJSONObject("medicalHistory")?.let { h ->
            historyDao.upsert(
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
                    updatedAtMillis = h.optLong("updatedAtMillis", System.currentTimeMillis()),
                )
            )
            restoredCount++
        }

        root.optJSONArray("fluids")?.let { arr ->
            fluidDao.clearAll()
            for (i in 0 until arr.length()) {
                val f = arr.getJSONObject(i)
                fluidDao.insert(
                    FluidEntryEntity(
                        amountMl = f.optInt("amountMl"),
                        beverageType = f.optString("beverageType", "Water"),
                        notes = f.optString("notes"),
                        timestampMillis = f.optLong("timestampMillis", System.currentTimeMillis()),
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("medicines")?.let { arr ->
            medicineDao.clearAll()
            for (i in 0 until arr.length()) {
                val m = arr.getJSONObject(i)
                medicineDao.insert(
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
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("labs")?.let { arr ->
            labDao.clearAll()
            for (i in 0 until arr.length()) {
                val l = arr.getJSONObject(i)
                labDao.insert(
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
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("dialysisSessions")?.let { arr ->
            dialysisDao.clearAll()
            for (i in 0 until arr.length()) {
                val s = arr.getJSONObject(i)
                dialysisDao.insert(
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
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("expenses")?.let { arr ->
            expenseDao.clearAll()
            for (i in 0 until arr.length()) {
                val e = arr.getJSONObject(i)
                expenseDao.insert(
                    ExpenseEntity(
                        title = e.optString("title"),
                        category = e.optString("category", "DIALYSIS"),
                        amount = e.optDouble("amount"),
                        dateMillis = e.optLong("dateMillis", System.currentTimeMillis()),
                        notes = e.optString("notes"),
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("savingsEntries")?.let { arr ->
            savingsDao.clearAll()
            for (i in 0 until arr.length()) {
                val s = arr.getJSONObject(i)
                savingsDao.insert(
                    SavingsEntryEntity(
                        title = s.optString("title"),
                        amount = s.optDouble("amount"),
                        cycleType = s.optString("cycleType", "WEEKLY"),
                        dateMillis = s.optLong("dateMillis", System.currentTimeMillis()),
                        notes = s.optString("notes"),
                    )
                )
                restoredCount++
            }
        }

        return restoredCount
    }

    companion object {
        fun todayKey(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun todayRangeMillis(): Pair<Long, Long> {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            return start to cal.timeInMillis
        }
    }
}

data class FullReportSnapshot(
    val history: MedicalHistoryEntity?,
    val fluids: List<FluidEntryEntity>,
    val medicines: List<MedicineEntity>,
    val labs: List<LabResultEntity>,
    val dialysisSessions: List<DialysisSessionEntity>,
    val expenses: List<ExpenseEntity>,
    val savingsEntries: List<SavingsEntryEntity> = emptyList(),
)

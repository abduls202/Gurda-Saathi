package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MedicineCategory(val label: String, val unitHint: String) {
    PILL("Pills", "e.g., 1 tablet / 500 mg"),
    SYRUP("Syrups", "e.g., 10 mL / 2 tsp"),
    INJECTION("Injections", "e.g., 4000 IU / 1 vial"),
}

enum class ExpenseCategory(val label: String) {
    DIALYSIS("Dialysis Session"),
    FOOD("Food & Meals"),
    MEDICINE("Medicines"),
    LAB_TEST("Lab Tests"),
    DOCTOR_VISIT("Doctor Visit"),
    TRANSPORT("Transport"),
    ACCESS_CARE("Access & Supplies"),
    OTHER("Other"),
}

enum class AllowanceCycle(val label: String, val defaultDays: Int) {
    WEEKLY("Weekly", 7),
    MONTHLY("Monthly", 30),
    YEARLY("Yearly", 365),
}

@Entity(tableName = "fluid_entries")
data class FluidEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amountMl: Int,
    val beverageType: String,
    val notes: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "medicines")
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String = MedicineCategory.PILL.name,
    val dosage: String,
    val doctorName: String = "",
    val instructions: String = "",
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val reminderEnabled: Boolean = true,
    val lastTakenDayKey: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "lab_results")
data class LabResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val testDateMillis: Long = System.currentTimeMillis(),
    val creatinineMgDl: Double? = null,
    val egfr: Double? = null,
    val potassiumMeqL: Double? = null,
    val sodiumMeqL: Double? = null,
    val hemoglobinGDl: Double? = null,
    val ureaMgDl: Double? = null,
    val calciumMgDl: Double? = null,
    val phosphorusMgDl: Double? = null,
    val albuminGDl: Double? = null,
    val systolicBp: Int? = null,
    val diastolicBp: Int? = null,
    val weightKg: Double? = null,
    val labCenter: String = "",
    val notes: String = "",
)

@Entity(tableName = "dialysis_sessions")
data class DialysisSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionDateMillis: Long = System.currentTimeMillis(),
    val machineModel: String = "Fresenius Hemodialysis",
    val bloodFlowQb: Int? = null,
    val dialysateFlowQd: Int? = null,
    val ufGoalMl: Int? = null,
    val ufRemovedMl: Int? = null,
    val ufRateMlHr: Int? = null,
    val arterialPressure: Int? = null,
    val venousPressure: Int? = null,
    val tmpPressure: Int? = null,
    val conductivityMsCm: Double? = null,
    val temperatureC: Double? = null,
    val ktv: Double? = null,
    val durationMinutes: Int? = null,
    val preWeightKg: Double? = null,
    val postWeightKg: Double? = null,
    val systolicBp: Int? = null,
    val diastolicBp: Int? = null,
    val rawOcrText: String = "",
    val notes: String = "",
)

@Entity(tableName = "medical_history")
data class MedicalHistoryEntity(
    @PrimaryKey val id: Int = 1,
    val patientName: String = "",
    val age: String = "",
    val bloodGroup: String = "",
    val ckdStage: String = "CKD Stage 5 / Dialysis",
    val dialysisType: String = "Hemodialysis (3x/week)",
    val dryWeightKg: Double? = null,
    val accessType: String = "AV Fistula",
    val accessSite: String = "",
    val nephrologistName: String = "",
    val dialysisCenter: String = "",
    val allergies: String = "",
    val comorbidities: String = "",
    val emergencyContact: String = "",
    val notes: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String = ExpenseCategory.DIALYSIS.name,
    val amount: Double,
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
)

@Entity(tableName = "savings_entries")
data class SavingsEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val amount: Double,
    val cycleType: String = "WEEKLY",
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
)

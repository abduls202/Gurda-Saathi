package com.example.data.remote

import androidx.annotation.Keep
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
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

fun stableLocalIdFromDocId(docId: String): Long {
    var hash = -3750763034362895579L // FNV-1a 64-bit offset basis
    for (ch in docId) {
        hash = hash xor ch.code.toLong()
        hash *= 1099511628211L
    }
    return (hash and 0x7FFFFFFEL).coerceAtLeast(1L)
}

@Keep
@IgnoreExtraProperties
data class UserSettingsDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dailyFluidLimitMl: Int = 1200,
    val monthlyBudget: Double = 50000.0,
    val allowanceCycle: String = "WEEKLY",
    val allowanceAmount: Double = 10000.0,
    val nextAllowanceMillis: Long = 0L,
    val currencyCode: String = "PKR",
    val themeMode: String = "SYSTEM",
    val startupChimeEnabled: Boolean = true,
    val notificationChimeEnabled: Boolean = true,
    val chimeVolume: Double = 0.8,
    val hydrationReminderEnabled: Boolean = false,
    val hydrationReminderHours: Int = 3,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MedicalHistoryDoc(
    @DocumentId val id: String = "",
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
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): MedicalHistoryEntity = MedicalHistoryEntity(
        id = 1,
        patientName = patientName,
        age = age,
        bloodGroup = bloodGroup,
        ckdStage = ckdStage.ifBlank { "CKD Stage 5 / Dialysis" },
        dialysisType = dialysisType.ifBlank { "Hemodialysis (3x/week)" },
        dryWeightKg = dryWeightKg,
        accessType = accessType.ifBlank { "AV Fistula" },
        accessSite = accessSite,
        nephrologistName = nephrologistName,
        dialysisCenter = dialysisCenter,
        allergies = allergies,
        comorbidities = comorbidities,
        emergencyContact = emergencyContact,
        notes = notes,
        updatedAtMillis = updatedAtMillis,
    )
}

@Keep
@IgnoreExtraProperties
data class FluidEntryDoc(
    @DocumentId val id: String = "",
    val amountMl: Int = 0,
    val beverageType: String = "Water",
    val notes: String = "",
    val timestampMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(localId: Long): FluidEntryEntity = FluidEntryEntity(
        id = localId,
        amountMl = amountMl,
        beverageType = beverageType.ifBlank { "Water" },
        notes = notes,
        timestampMillis = timestampMillis,
    )
}

@Keep
@IgnoreExtraProperties
data class MedicineDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = MedicineCategory.PILL.name,
    val dosage: String = "",
    val doctorName: String = "",
    val instructions: String = "",
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val reminderEnabled: Boolean = true,
    val lastTakenDayKey: String = "",
    val createdAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(localId: Long): MedicineEntity {
        val safeCategory = MedicineCategory.entries.firstOrNull { it.name == category }?.name
            ?: MedicineCategory.PILL.name
        return MedicineEntity(
            id = localId,
            name = name,
            category = safeCategory,
            dosage = dosage,
            doctorName = doctorName,
            instructions = instructions,
            reminderHour = reminderHour.coerceIn(0, 23),
            reminderMinute = reminderMinute.coerceIn(0, 59),
            reminderEnabled = reminderEnabled,
            lastTakenDayKey = lastTakenDayKey,
            createdAtMillis = createdAtMillis,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class LabResultDoc(
    @DocumentId val id: String = "",
    val testDateMillis: Long = 0L,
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(localId: Long): LabResultEntity = LabResultEntity(
        id = localId,
        testDateMillis = testDateMillis,
        creatinineMgDl = creatinineMgDl,
        egfr = egfr,
        potassiumMeqL = potassiumMeqL,
        sodiumMeqL = sodiumMeqL,
        hemoglobinGDl = hemoglobinGDl,
        ureaMgDl = ureaMgDl,
        calciumMgDl = calciumMgDl,
        phosphorusMgDl = phosphorusMgDl,
        albuminGDl = albuminGDl,
        systolicBp = systolicBp,
        diastolicBp = diastolicBp,
        weightKg = weightKg,
        labCenter = labCenter,
        notes = notes,
    )
}

@Keep
@IgnoreExtraProperties
data class DialysisSessionDoc(
    @DocumentId val id: String = "",
    val sessionDateMillis: Long = 0L,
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(localId: Long): DialysisSessionEntity = DialysisSessionEntity(
        id = localId,
        sessionDateMillis = sessionDateMillis,
        machineModel = machineModel.ifBlank { "Fresenius Hemodialysis" },
        bloodFlowQb = bloodFlowQb,
        dialysateFlowQd = dialysateFlowQd,
        ufGoalMl = ufGoalMl,
        ufRemovedMl = ufRemovedMl,
        ufRateMlHr = ufRateMlHr,
        arterialPressure = arterialPressure,
        venousPressure = venousPressure,
        tmpPressure = tmpPressure,
        conductivityMsCm = conductivityMsCm,
        temperatureC = temperatureC,
        ktv = ktv,
        durationMinutes = durationMinutes,
        preWeightKg = preWeightKg,
        postWeightKg = postWeightKg,
        systolicBp = systolicBp,
        diastolicBp = diastolicBp,
        rawOcrText = rawOcrText,
        notes = notes,
    )
}

@Keep
@IgnoreExtraProperties
data class ExpenseDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = ExpenseCategory.DIALYSIS.name,
    val amount: Double = 0.0,
    val dateMillis: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(localId: Long): ExpenseEntity {
        val safeCat = ExpenseCategory.entries.firstOrNull { it.name == category }?.name
            ?: ExpenseCategory.OTHER.name
        return ExpenseEntity(
            id = localId,
            title = title,
            category = safeCat,
            amount = amount,
            dateMillis = dateMillis,
            notes = notes,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class SavingsEntryDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val cycleType: String = AllowanceCycle.WEEKLY.name,
    val dateMillis: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(localId: Long): SavingsEntryEntity {
        val safeCycle = AllowanceCycle.entries.firstOrNull { it.name == cycleType }?.name
            ?: AllowanceCycle.WEEKLY.name
        return SavingsEntryEntity(
            id = localId,
            title = title,
            amount = amount,
            cycleType = safeCycle,
            dateMillis = dateMillis,
            notes = notes,
        )
    }
}

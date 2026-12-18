package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FluidDao {
    @Query("SELECT * FROM fluid_entries WHERE timestampMillis >= :startMillis AND timestampMillis < :endMillis ORDER BY timestampMillis DESC")
    fun observeEntriesBetween(startMillis: Long, endMillis: Long): Flow<List<FluidEntryEntity>>

    @Query("SELECT * FROM fluid_entries ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<FluidEntryEntity>>

    @Query("SELECT * FROM fluid_entries ORDER BY timestampMillis DESC")
    suspend fun getAllSnapshot(): List<FluidEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: FluidEntryEntity): Long

    @Query("DELETE FROM fluid_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM fluid_entries")
    suspend fun clearAll()
}

@Dao
interface MedicineDao {
    @Query("SELECT * FROM medicines ORDER BY reminderHour ASC, reminderMinute ASC")
    fun observeAll(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines ORDER BY reminderHour ASC, reminderMinute ASC")
    suspend fun getAllSnapshot(): List<MedicineEntity>

    @Query("SELECT * FROM medicines WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MedicineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(medicine: MedicineEntity): Long

    @Update
    suspend fun update(medicine: MedicineEntity)

    @Query("UPDATE medicines SET lastTakenDayKey = :dayKey WHERE id = :id")
    suspend fun markTaken(id: Long, dayKey: String)

    @Query("UPDATE medicines SET reminderEnabled = :enabled WHERE id = :id")
    suspend fun setReminderEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM medicines WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM medicines")
    suspend fun clearAll()
}

@Dao
interface LabResultDao {
    @Query("SELECT * FROM lab_results ORDER BY testDateMillis DESC")
    fun observeAll(): Flow<List<LabResultEntity>>

    @Query("SELECT * FROM lab_results ORDER BY testDateMillis DESC")
    suspend fun getAllSnapshot(): List<LabResultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(result: LabResultEntity): Long

    @Update
    suspend fun update(result: LabResultEntity)

    @Query("DELETE FROM lab_results WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM lab_results")
    suspend fun clearAll()
}

@Dao
interface DialysisSessionDao {
    @Query("SELECT * FROM dialysis_sessions ORDER BY sessionDateMillis DESC")
    fun observeAll(): Flow<List<DialysisSessionEntity>>

    @Query("SELECT * FROM dialysis_sessions ORDER BY sessionDateMillis DESC")
    suspend fun getAllSnapshot(): List<DialysisSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: DialysisSessionEntity): Long

    @Update
    suspend fun update(session: DialysisSessionEntity)

    @Query("DELETE FROM dialysis_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM dialysis_sessions")
    suspend fun clearAll()
}

@Dao
interface MedicalHistoryDao {
    @Query("SELECT * FROM medical_history WHERE id = 1 LIMIT 1")
    fun observe(): Flow<MedicalHistoryEntity?>

    @Query("SELECT * FROM medical_history WHERE id = 1 LIMIT 1")
    suspend fun getSnapshot(): MedicalHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(history: MedicalHistoryEntity)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC")
    suspend fun getAllSnapshot(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM expenses")
    suspend fun clearAll()
}

@Dao
interface SavingsDao {
    @Query("SELECT * FROM savings_entries ORDER BY dateMillis DESC")
    fun observeAll(): Flow<List<SavingsEntryEntity>>

    @Query("SELECT * FROM savings_entries ORDER BY dateMillis DESC")
    suspend fun getAllSnapshot(): List<SavingsEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: SavingsEntryEntity): Long

    @Query("DELETE FROM savings_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM savings_entries")
    suspend fun clearAll()
}

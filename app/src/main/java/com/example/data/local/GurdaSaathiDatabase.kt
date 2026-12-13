package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FluidEntryEntity::class,
        MedicineEntity::class,
        LabResultEntity::class,
        DialysisSessionEntity::class,
        MedicalHistoryEntity::class,
        ExpenseEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class GurdaSaathiDatabase : RoomDatabase() {
    abstract fun fluidDao(): FluidDao
    abstract fun medicineDao(): MedicineDao
    abstract fun labResultDao(): LabResultDao
    abstract fun dialysisSessionDao(): DialysisSessionDao
    abstract fun medicalHistoryDao(): MedicalHistoryDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: GurdaSaathiDatabase? = null

        fun getInstance(context: Context): GurdaSaathiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GurdaSaathiDatabase::class.java,
                    "gurda_saathi_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

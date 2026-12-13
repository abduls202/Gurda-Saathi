package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FluidEntryEntity::class,
        MedicineEntity::class,
        LabResultEntity::class,
        DialysisSessionEntity::class,
        MedicalHistoryEntity::class,
        ExpenseEntity::class,
        SavingsEntryEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class GurdaSaathiDatabase : RoomDatabase() {
    abstract fun fluidDao(): FluidDao
    abstract fun medicineDao(): MedicineDao
    abstract fun labResultDao(): LabResultDao
    abstract fun dialysisSessionDao(): DialysisSessionDao
    abstract fun medicalHistoryDao(): MedicalHistoryDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun savingsDao(): SavingsDao

    companion object {
        @Volatile
        private var INSTANCE: GurdaSaathiDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `savings_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `cycleType` TEXT NOT NULL,
                        `dateMillis` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): GurdaSaathiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GurdaSaathiDatabase::class.java,
                    "gurda_saathi_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

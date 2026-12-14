package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MeterProfileEntity::class,
        MeterReadingEntity::class,
        BillHistoryEntity::class,
        TariffOverrideEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class BijliDatabase : RoomDatabase() {
    abstract fun bijliDao(): BijliDao

    companion object {
        @Volatile
        private var INSTANCE: BijliDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bill_history ADD COLUMN billingYear INTEGER NOT NULL DEFAULT 2026")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN customerId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN sourceType TEXT NOT NULL DEFAULT 'CALCULATED_ESTIMATE'")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN paidStatus TEXT NOT NULL DEFAULT 'UNKNOWN'")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN retrievedAtMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN previousReadingKwh INTEGER")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN currentReadingKwh INTEGER")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN billingDays INTEGER")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN tariffSlabLabel TEXT")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN fixedChargesPkr REAL")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN gstPkr REAL")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN electricityDutyPkr REAL")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN fpaPkr REAL")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN qtrPkr REAL")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN ptvAndSurchargesPkr REAL")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN arrearsOrCreditsPkr REAL")
                db.execSQL("ALTER TABLE bill_history ADD COLUMN latePaymentSurchargePkr REAL")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE meter_profiles ADD COLUMN meterLocation TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE meter_profiles ADD COLUMN lastReadingDateMillis INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): BijliDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BijliDatabase::class.java,
                    "bijli_hisab_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

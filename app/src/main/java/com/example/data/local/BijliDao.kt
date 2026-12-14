package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BijliDao {
    // Meter Profiles
    @Query("SELECT * FROM meter_profiles ORDER BY id ASC")
    fun observeMeterProfiles(): Flow<List<MeterProfileEntity>>

    @Query("SELECT COUNT(*) FROM meter_profiles")
    suspend fun countMeterProfiles(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeterProfile(profile: MeterProfileEntity): Long

    @Update
    suspend fun updateMeterProfile(profile: MeterProfileEntity)

    @Query("SELECT * FROM meter_profiles WHERE id = :profileId LIMIT 1")
    suspend fun getMeterProfileById(profileId: Long): MeterProfileEntity?

    @Query("SELECT * FROM meter_profiles WHERE discoCode = :discoCode ORDER BY id ASC LIMIT 1")
    suspend fun getFirstMeterForDisco(discoCode: String): MeterProfileEntity?

    @Query("DELETE FROM meter_profiles WHERE id = :profileId")
    suspend fun deleteMeterProfile(profileId: Long)

    // Meter Readings
    @Query("SELECT * FROM meter_readings WHERE meterProfileId = :profileId ORDER BY readingDateMillis DESC, id DESC")
    fun observeReadingsForMeter(profileId: Long): Flow<List<MeterReadingEntity>>

    @Query("SELECT * FROM meter_readings WHERE meterProfileId = :profileId ORDER BY readingDateMillis ASC, id ASC")
    suspend fun getReadingsAscending(profileId: Long): List<MeterReadingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReading(reading: MeterReadingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadings(readings: List<MeterReadingEntity>)

    @Query("DELETE FROM meter_readings WHERE id = :readingId")
    suspend fun deleteReading(readingId: Long)

    @Query("DELETE FROM meter_readings WHERE meterProfileId = :profileId AND isDemoData = 1")
    suspend fun clearDemoReadings(profileId: Long)

    // Bill History
    @Query("SELECT * FROM bill_history ORDER BY createdAtMillis DESC")
    fun observeAllBills(): Flow<List<BillHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: BillHistoryEntity): Long

    @Query("UPDATE bill_history SET paidStatus = :paidStatus WHERE id = :billId")
    suspend fun updateBillPaidStatus(billId: Long, paidStatus: String)

    @Query("DELETE FROM bill_history WHERE id = :billId")
    suspend fun deleteBill(billId: Long)

    @Query("DELETE FROM bill_history WHERE isDemoData = 1")
    suspend fun clearDemoBills()

    // Tariff Overrides
    @Query("SELECT * FROM tariff_overrides")
    fun observeTariffOverrides(): Flow<List<TariffOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTariffOverride(overrideEntity: TariffOverrideEntity)

    @Query("DELETE FROM tariff_overrides WHERE scheduleKey = :key")
    suspend fun deleteTariffOverride(key: String)

    // Privacy Export & Clear All
    @Query("SELECT * FROM meter_profiles ORDER BY id ASC")
    suspend fun getAllMeterProfilesSnapshot(): List<MeterProfileEntity>

    @Query("SELECT * FROM meter_readings ORDER BY readingDateMillis DESC")
    suspend fun getAllReadingsSnapshot(): List<MeterReadingEntity>

    @Query("SELECT * FROM bill_history ORDER BY createdAtMillis DESC")
    suspend fun getAllBillsSnapshot(): List<BillHistoryEntity>

    @Query("DELETE FROM meter_readings")
    suspend fun deleteAllReadings()

    @Query("DELETE FROM bill_history")
    suspend fun deleteAllBills()

    @Query("DELETE FROM tariff_overrides")
    suspend fun deleteAllTariffOverrides()

    @Query("DELETE FROM meter_profiles")
    suspend fun deleteAllMeterProfiles()
}

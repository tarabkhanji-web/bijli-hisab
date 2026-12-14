package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object BillSourceType {
    const val OFFICIAL_PORTAL = "OFFICIAL_PORTAL"
    const val USER_UPLOADED_PDF = "USER_UPLOADED_PDF"
    const val USER_UPLOADED_IMAGE = "USER_UPLOADED_IMAGE"
    const val CALCULATED_ESTIMATE = "CALCULATED_ESTIMATE"
    const val DEMO_SAMPLE = "DEMO_SAMPLE"
}

object BillPaidStatus {
    const val PAID = "PAID"
    const val UNPAID = "UNPAID"
    const val UNKNOWN = "UNKNOWN"
}

@Entity(tableName = "meter_profiles")
data class MeterProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val referenceNumber: String,
    val discoCode: String,
    val categoryCode: String,
    val sanctionedLoadKw: Double = 2.0,
    val monthlyBudgetPkr: Double = 15000.0,
    val monthlyUnitCap: Int = 250,
    val dueDayOfMonth: Int = 22,
    val meterLocation: String = "",
    val lastReadingDateMillis: Long = 0L,
    val hasSolarNetMetering: Boolean = false,
    val isDemoProfile: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "meter_readings",
    foreignKeys = [
        ForeignKey(
            entity = MeterProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["meterProfileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("meterProfileId"), Index("readingDateMillis")]
)
data class MeterReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val meterProfileId: Long,
    val readingKwh: Int,
    val unitsUsedDelta: Int,
    val peakKwh: Int = 0,
    val offPeakKwh: Int = 0,
    val readingDateMillis: Long,
    val note: String = "",
    val isDemoData: Boolean = false
)

@Entity(tableName = "bill_history")
data class BillHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val meterProfileId: Long,
    val billingMonthLabel: String,
    val billingYear: Int = 2026,
    val discoCode: String,
    val categoryCode: String,
    val unitsKwh: Int,
    val totalAmountPkr: Double,
    val energyChargesPkr: Double,
    val taxesAndAdjustmentsPkr: Double,
    val dueDateLabel: String = "",
    val referenceNumber: String = "",
    val customerId: String = "",
    val isScannedBill: Boolean = false,
    val isEstimate: Boolean = true,
    val isDemoData: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    // Extended fields for v2 Complete Bill Breakdown & Source Provenance
    val sourceType: String = BillSourceType.CALCULATED_ESTIMATE,
    val paidStatus: String = BillPaidStatus.UNKNOWN,
    val retrievedAtMillis: Long = System.currentTimeMillis(),
    val previousReadingKwh: Int? = null,
    val currentReadingKwh: Int? = null,
    val billingDays: Int? = null,
    val tariffSlabLabel: String? = null,
    val fixedChargesPkr: Double? = null,
    val gstPkr: Double? = null,
    val electricityDutyPkr: Double? = null,
    val fpaPkr: Double? = null,
    val qtrPkr: Double? = null,
    val ptvAndSurchargesPkr: Double? = null,
    val arrearsOrCreditsPkr: Double? = null,
    val latePaymentSurchargePkr: Double? = null
)

@Entity(tableName = "tariff_overrides")
data class TariffOverrideEntity(
    @PrimaryKey val scheduleKey: String,
    val discoCode: String,
    val categoryCode: String,
    val scheduleJson: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

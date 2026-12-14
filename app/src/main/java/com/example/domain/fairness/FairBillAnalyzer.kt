package com.example.domain.fairness

import com.example.data.local.BillHistoryEntity
import com.example.domain.tariff.BillBreakdown
import com.example.domain.tariff.BillCalculationInput
import com.example.domain.tariff.TariffEngine
import com.example.domain.tariff.TariffSchedule
import kotlin.math.abs

enum class FairnessStatus {
    CONSISTENT,
    POTENTIAL_DISCREPANCY,
    INSUFFICIENT_METER_DATA
}

data class FairBillAnalysisReport(
    val status: FairnessStatus,
    val billUnitsKwh: Int,
    val meterLoggedUnitsKwh: Int?,
    val unitDifference: Int?,
    val billedEnergyPkr: Double,
    val expectedEnergyPkr: Double,
    val billedTaxesAndAdjPkr: Double,
    val expectedTaxesAndAdjPkr: Double,
    val billedTotalPkr: Double,
    val expectedTotalPkr: Double,
    val totalDifferencePkr: Double,
    val differencePercent: Double,
    val potentialReasons: List<String>,
    val expectedBreakdown: BillBreakdown
)

object FairBillAnalyzer {

    fun analyze(
        bill: BillHistoryEntity,
        schedule: TariffSchedule,
        meterCycleUnits: Int?,
        overrideBillingDays: Int? = null
    ): FairBillAnalysisReport {
        val effectiveDays = overrideBillingDays ?: bill.billingDays ?: 30
        val expected = TariffEngine.calculateBill(
            BillCalculationInput(
                unitsKwh = bill.unitsKwh,
                schedule = schedule,
                billingDays = effectiveDays
            )
        )

        val expectedTaxes = expected.totalEstimatedBillPkr - expected.energyChargesPkr
        val totalDiff = bill.totalAmountPkr - expected.totalEstimatedBillPkr
        val diffPct = if (expected.totalEstimatedBillPkr > 0.0) {
            (totalDiff / expected.totalEstimatedBillPkr) * 100.0
        } else 0.0

        val unitDiff = meterCycleUnits?.let { bill.unitsKwh - it }

        val reasons = mutableListOf<String>()

        if (unitDiff != null && abs(unitDiff) > 15) {
            reasons += "Unit mismatch of ${if (unitDiff > 0) "+" else ""}$unitDiff kWh compared to your logged meter readings. Check if the meter reading dates match the bill cycle."
        }
        if (effectiveDays > 32) {
            reasons += "Extended billing period ($effectiveDays days) can push usage into a higher tariff slab."
        }
        if ((bill.arrearsOrCreditsPkr ?: 0.0) > 0.0) {
            reasons += "Includes arrears/deferred balance of PKR ${bill.arrearsOrCreditsPkr?.toInt()} carried forward."
        }
        if (abs(totalDiff) > 500.0 || abs(diffPct) > 8.0) {
            reasons += "Official DISCO FPA, QTR, or slab rates for ${bill.billingMonthLabel} may differ from your configured tariff schedule (${schedule.effectiveDate})."
        }
        if (bill.unitsKwh in 201..225) {
            reasons += "Units crossed 200 kWh, which may trigger Non-Protected slab rates if previously Protected."
        }

        val status = when {
            meterCycleUnits == null && abs(diffPct) <= 10.0 -> FairnessStatus.INSUFFICIENT_METER_DATA
            abs(diffPct) <= 10.0 && (unitDiff == null || abs(unitDiff) <= 15) -> FairnessStatus.CONSISTENT
            else -> FairnessStatus.POTENTIAL_DISCREPANCY
        }

        if (status == FairnessStatus.CONSISTENT && reasons.isEmpty()) {
            reasons += "Billed amount and units align within expected tolerance of the configured ${schedule.disco.code} ${schedule.category.titleEn} tariff."
        }

        return FairBillAnalysisReport(
            status = status,
            billUnitsKwh = bill.unitsKwh,
            meterLoggedUnitsKwh = meterCycleUnits,
            unitDifference = unitDiff,
            billedEnergyPkr = bill.energyChargesPkr,
            expectedEnergyPkr = expected.energyChargesPkr,
            billedTaxesAndAdjPkr = bill.taxesAndAdjustmentsPkr,
            expectedTaxesAndAdjPkr = expectedTaxes,
            billedTotalPkr = bill.totalAmountPkr,
            expectedTotalPkr = expected.totalEstimatedBillPkr,
            totalDifferencePkr = totalDiff,
            differencePercent = diffPct,
            potentialReasons = reasons,
            expectedBreakdown = expected
        )
    }
}

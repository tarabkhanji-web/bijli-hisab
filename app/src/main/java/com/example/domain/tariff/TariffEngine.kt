package com.example.domain.tariff

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

object TariffEngine {

    fun calculateBill(input: BillCalculationInput): BillBreakdown {
        val schedule = input.schedule
        val totalUnits = if (input.useTouSplit) {
            max(0, input.peakUnitsKwh) + max(0, input.offPeakUnitsKwh)
        } else {
            max(0, input.unitsKwh)
        }

        val slabItems = mutableListOf<SlabLineItem>()
        val energyCharges: Double

        if (input.useTouSplit && schedule.peakRatePkr > 0.0 && schedule.offPeakRatePkr > 0.0) {
            val peakAmt = max(0, input.peakUnitsKwh) * schedule.peakRatePkr
            val offPeakAmt = max(0, input.offPeakUnitsKwh) * schedule.offPeakRatePkr
            if (input.peakUnitsKwh > 0) {
                slabItems += SlabLineItem(
                    label = "Peak Units",
                    unitsInSlab = input.peakUnitsKwh,
                    ratePkr = schedule.peakRatePkr,
                    amountPkr = peakAmt
                )
            }
            if (input.offPeakUnitsKwh > 0) {
                slabItems += SlabLineItem(
                    label = "Off-Peak Units",
                    unitsInSlab = input.offPeakUnitsKwh,
                    ratePkr = schedule.offPeakRatePkr,
                    amountPkr = offPeakAmt
                )
            }
            energyCharges = peakAmt + offPeakAmt
        } else {
            var remaining = totalUnits
            var runningSum = 0.0
            for (slab in schedule.slabs.sortedBy { it.fromUnit }) {
                if (remaining <= 0) break
                val slabCapacity = if (slab.toUnitInclusive == null) {
                    remaining
                } else {
                    max(0, slab.toUnitInclusive - slab.fromUnit + 1)
                }
                val unitsInSlab = min(remaining, slabCapacity)
                if (unitsInSlab > 0) {
                    val amount = unitsInSlab * slab.ratePerUnitPkr
                    slabItems += SlabLineItem(
                        label = slab.label,
                        unitsInSlab = unitsInSlab,
                        ratePkr = slab.ratePerUnitPkr,
                        amountPkr = amount
                    )
                    runningSum += amount
                    remaining -= unitsInSlab
                }
            }
            energyCharges = runningSum
        }

        val fixed = if (totalUnits > 0) schedule.fixedChargePkr else schedule.fixedChargePkr
        val fpa = totalUnits * schedule.fpaPerUnitPkr
        val qtr = totalUnits * schedule.qtrPerUnitPkr
        val fcSurcharge = totalUnits * schedule.fcSurchargePerUnitPkr
        val duty = energyCharges * (schedule.electricityDutyPercent / 100.0)
        val taxableBase = energyCharges + fixed + fpa + qtr + fcSurcharge
        val gst = taxableBase * (schedule.gstPercent / 100.0)
        val ptv = if (totalUnits > 0) schedule.ptvFeePkr else 0.0

        val total = energyCharges + fixed + fpa + qtr + fcSurcharge + duty + gst + ptv
        val lpSurcharge = (total * 0.08).roundToLong().toDouble() // Standard ~8-10% late payment surcharge estimate
        val effectiveRate = if (totalUnits > 0) total / totalUnits else 0.0

        val alerts = buildList {
            if (schedule.category == ConsumerCategory.PROTECTED && totalUnits in 180..200) {
                add("Slab Cliff Alert: Only ${200 - totalUnits} units left before crossing the 200-unit Protected limit.")
            } else if (schedule.category == ConsumerCategory.PROTECTED && totalUnits > 200) {
                add("Above 200 units: Protected eligibility may reset to Non-Protected for the next 6 months.")
            }
            if (schedule.category == ConsumerCategory.LIFELINE && totalUnits > 100) {
                add("Above 100 units: Lifeline status no longer applies.")
            }
            if (!schedule.isVerifiedOfficial) {
                add("Estimate uses ${if (schedule.isUserCustomized) "your custom edited rates" else "an illustrative editable schedule"} (${schedule.effectiveDate}).")
            }
        }

        return BillBreakdown(
            disco = schedule.disco,
            category = schedule.category,
            unitsKwh = totalUnits,
            billingDays = input.billingDays.coerceIn(1, 60),
            slabItems = slabItems,
            energyChargesPkr = energyCharges,
            fixedChargesPkr = fixed,
            fpaChargesPkr = fpa,
            qtrChargesPkr = qtr,
            fcSurchargePkr = fcSurcharge,
            electricityDutyPkr = duty,
            gstPkr = gst,
            ptvFeePkr = ptv,
            totalEstimatedBillPkr = total,
            latePaymentSurchargePkr = lpSurcharge,
            totalAfterDueDatePkr = total + lpSurcharge,
            effectiveRatePerUnitPkr = effectiveRate,
            isEstimate = !schedule.isVerifiedOfficial,
            isUserCustomizedTariff = schedule.isUserCustomized,
            tariffSource = schedule.source,
            effectiveDate = schedule.effectiveDate,
            advisoryAlerts = alerts
        )
    }

    fun compareUnitsLevels(
        protectedSchedule: TariffSchedule,
        nonProtectedSchedule: TariffSchedule,
        unitLevels: List<Int> = listOf(100, 200, 300, 400, 500)
    ): List<UnitComparisonPoint> {
        return unitLevels.map { u ->
            val pBill = calculateBill(BillCalculationInput(u, protectedSchedule)).totalEstimatedBillPkr
            val npBill = calculateBill(BillCalculationInput(u, nonProtectedSchedule)).totalEstimatedBillPkr
            UnitComparisonPoint(
                units = u,
                protectedBillPkr = pBill,
                nonProtectedBillPkr = npBill,
                differencePkr = npBill - pBill
            )
        }
    }
}

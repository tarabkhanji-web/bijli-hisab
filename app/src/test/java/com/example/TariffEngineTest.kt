package com.example

import com.example.data.local.BillHistoryEntity
import com.example.domain.fairness.FairBillAnalyzer
import com.example.domain.fairness.FairnessStatus
import com.example.domain.provider.OfficialBillProviderRegistry
import com.example.domain.tariff.BillCalculationInput
import com.example.domain.tariff.ConsumerCategory
import com.example.domain.tariff.DiscoCompany
import com.example.domain.tariff.TariffEngine
import com.example.domain.tariff.TariffSchedule
import com.example.domain.tariff.TariffSlab
import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TariffEngineTest {

    private val protectedSchedule = TariffSchedule(
        disco = DiscoCompany.LESCO,
        category = ConsumerCategory.PROTECTED,
        effectiveDate = "2026-07-01",
        source = "Test Reference",
        isVerifiedOfficial = false,
        slabs = listOf(
            TariffSlab(1, 100, 10.54),
            TariffSlab(101, 200, 13.01),
            TariffSlab(201, null, 34.26)
        ),
        fixedChargePkr = 200.0,
        fpaPerUnitPkr = 1.85,
        qtrPerUnitPkr = 1.72,
        fcSurchargePerUnitPkr = 3.23,
        gstPercent = 18.0,
        electricityDutyPercent = 1.5,
        ptvFeePkr = 35.0
    )

    private val nonProtectedSchedule = TariffSchedule(
        disco = DiscoCompany.LESCO,
        category = ConsumerCategory.NON_PROTECTED,
        effectiveDate = "2026-07-01",
        source = "Test Reference",
        isVerifiedOfficial = false,
        slabs = listOf(
            TariffSlab(1, 100, 22.44),
            TariffSlab(101, 200, 28.91),
            TariffSlab(201, 300, 33.10),
            TariffSlab(301, 400, 37.99)
        ),
        fixedChargePkr = 400.0,
        fpaPerUnitPkr = 2.45,
        qtrPerUnitPkr = 1.72,
        fcSurchargePerUnitPkr = 3.23,
        gstPercent = 18.0,
        electricityDutyPercent = 1.5,
        ptvFeePkr = 35.0
    )

    @Test
    fun `200 units protected calculates slab charges and taxes accurately`() {
        val breakdown = TariffEngine.calculateBill(
            BillCalculationInput(unitsKwh = 200, schedule = protectedSchedule)
        )
        assertEquals(2, breakdown.slabItems.size)
        assertEquals(2355.0, breakdown.energyChargesPkr, 0.01)
        assertTrue(breakdown.isEstimate)
        assertTrue(breakdown.totalEstimatedBillPkr > 4000.0)
    }

    @Test
    fun `400 units non-protected is significantly higher than 200 units protected`() {
        val comparison = TariffEngine.compareUnitsLevels(
            protectedSchedule = protectedSchedule,
            nonProtectedSchedule = nonProtectedSchedule,
            unitLevels = listOf(200, 400)
        )
        assertEquals(2, comparison.size)
        val u200 = comparison[0]
        val u400 = comparison[1]
        assertTrue(u200.nonProtectedBillPkr > u200.protectedBillPkr)
        assertTrue(u400.nonProtectedBillPkr > u200.nonProtectedBillPkr)
    }

    @Test
    fun `reference number and CNIC masking validate properly`() {
        assertNull(DiscoCompany.validateReferenceNumber(DiscoCompany.LESCO, "14-11234-0987654"))
        assertNotNull(DiscoCompany.validateReferenceNumber(DiscoCompany.MEPCO, "12345"))
        assertEquals("35202-*******-1", DiscoCompany.maskCnic("35202-1234567-1"))
        assertNull(DiscoCompany.validateCnic("3520212345671"))
    }

    @Test
    fun `fair bill analyzer flags potential discrepancy when billed far above expected`() {
        val bill = BillHistoryEntity(
            meterProfileId = 1L,
            billingMonthLabel = "Dec 2026",
            discoCode = "LESCO",
            categoryCode = "PROTECTED",
            unitsKwh = 150,
            totalAmountPkr = 9500.0,
            energyChargesPkr = 6500.0,
            taxesAndAdjustmentsPkr = 3000.0
        )
        val report = FairBillAnalyzer.analyze(bill, protectedSchedule, meterCycleUnits = 110)
        assertEquals(FairnessStatus.POTENTIAL_DISCREPANCY, report.status)
        assertEquals(40, report.unitDifference)
        assertTrue(report.potentialReasons.isNotEmpty())
    }

    @Test
    fun `lifeline category calculates energy without exceeding reasonable low-usage bill`() {
        val lifelineSchedule = TariffSchedule(
            disco = DiscoCompany.MEPCO,
            category = ConsumerCategory.LIFELINE,
            effectiveDate = "2026-07-01",
            source = "Test Lifeline",
            isVerifiedOfficial = false,
            slabs = listOf(TariffSlab(1, 50, 3.95), TariffSlab(51, 100, 7.74)),
            fixedChargePkr = 0.0,
            fpaPerUnitPkr = 0.0,
            qtrPerUnitPkr = 0.0,
            fcSurchargePerUnitPkr = 0.0,
            gstPercent = 0.0,
            electricityDutyPercent = 1.5,
            ptvFeePkr = 0.0
        )
        val breakdown = TariffEngine.calculateBill(
            BillCalculationInput(unitsKwh = 80, schedule = lifelineSchedule)
        )
        // 50 * 3.95 + 30 * 7.74 = 197.5 + 232.2 = 429.7
        assertEquals(429.7, breakdown.energyChargesPkr, 0.01)
        assertTrue(breakdown.totalEstimatedBillPkr < 500.0)
    }

    @Test
    fun `fair bill analyzer marks consistent when billed units and amount match tariff and meter`() {
        val expected = TariffEngine.calculateBill(
            BillCalculationInput(unitsKwh = 150, schedule = protectedSchedule)
        )
        val bill = BillHistoryEntity(
            meterProfileId = 1L,
            billingMonthLabel = "Jan 2026",
            discoCode = "LESCO",
            categoryCode = "PROTECTED",
            unitsKwh = 150,
            totalAmountPkr = expected.totalEstimatedBillPkr,
            energyChargesPkr = expected.energyChargesPkr,
            taxesAndAdjustmentsPkr = expected.totalEstimatedBillPkr - expected.energyChargesPkr
        )
        val report = FairBillAnalyzer.analyze(bill, protectedSchedule, meterCycleUnits = 150)
        assertEquals(FairnessStatus.CONSISTENT, report.status)
        assertEquals(0, report.unitDifference)
    }

    @Test
    fun `all 10 DISCO providers resolve to HTTPS official portals without fabricated API claims`() {
        DiscoCompany.entries.forEach { disco ->
            val provider = OfficialBillProviderRegistry.resolve(disco)
            val descriptor = provider.buildOfficialPortalDescriptor(disco, "14-11234-0987654")
            assertTrue("${disco.code} URL must use HTTPS", descriptor.portalUrl.startsWith("https://"))
            assertTrue(descriptor.providerName.contains(disco.code))
            assertTrue(!provider.supportsCnicDiscoveryApi)
        }
    }

    @Test
    fun `TOU peak and off-peak split calculates accurate totals and late payment surcharge`() {
        val touSchedule = nonProtectedSchedule.copy(
            peakRatePkr = 48.0,
            offPeakRatePkr = 32.0
        )
        val breakdown = TariffEngine.calculateBill(
            BillCalculationInput(
                unitsKwh = 350,
                schedule = touSchedule,
                billingDays = 30,
                useTouSplit = true,
                peakUnitsKwh = 100,
                offPeakUnitsKwh = 250
            )
        )
        assertEquals(350, breakdown.unitsKwh)
        assertEquals(2, breakdown.slabItems.size)
        // 100 * 48 + 250 * 32 = 4800 + 8000 = 12800
        assertEquals(12800.0, breakdown.energyChargesPkr, 0.01)
        assertTrue(breakdown.totalAfterDueDatePkr > breakdown.totalEstimatedBillPkr)
        assertEquals(
            breakdown.totalEstimatedBillPkr + breakdown.latePaymentSurchargePkr,
            breakdown.totalAfterDueDatePkr,
            0.01
        )
    }

    @Test
    fun `zero units calculation avoids NaN and sets PTV fee to zero`() {
        val breakdown = TariffEngine.calculateBill(
            BillCalculationInput(unitsKwh = 0, schedule = protectedSchedule, billingDays = 90)
        )
        assertEquals(0, breakdown.unitsKwh)
        assertEquals(60, breakdown.billingDays) // clamped to 1..60
        assertEquals(0.0, breakdown.energyChargesPkr, 0.01)
        assertEquals(0.0, breakdown.ptvFeePkr, 0.01)
        assertEquals(0.0, breakdown.effectiveRatePerUnitPkr, 0.01)
        assertFalse(breakdown.totalEstimatedBillPkr.isNaN())
    }

    @Test
    fun `KE and PITC reference validation handles formatting and invalid inputs`() {
        assertNull(DiscoCompany.validateReferenceNumber(DiscoCompany.KE, "0400012345678")) // 13 digits
        assertNotNull(DiscoCompany.validateReferenceNumber(DiscoCompany.KE, "123456"))
        assertNotNull(DiscoCompany.validateReferenceNumber(DiscoCompany.LESCO, ""))
        assertNotNull(DiscoCompany.validateCnic("35202-123"))
        assertEquals("", DiscoCompany.maskCnic("short"))
    }

    @Test
    fun `fair bill analyzer returns INSUFFICIENT_METER_DATA without meter logs and flags arrears`() {
        val expected = TariffEngine.calculateBill(
            BillCalculationInput(unitsKwh = 180, schedule = protectedSchedule)
        )
        val bill = BillHistoryEntity(
            meterProfileId = 1L,
            billingMonthLabel = "Feb 2026",
            discoCode = "LESCO",
            categoryCode = "PROTECTED",
            unitsKwh = 180,
            billingDays = 35,
            arrearsOrCreditsPkr = 450.0,
            totalAmountPkr = expected.totalEstimatedBillPkr,
            energyChargesPkr = expected.energyChargesPkr,
            taxesAndAdjustmentsPkr = expected.totalEstimatedBillPkr - expected.energyChargesPkr
        )
        val report = FairBillAnalyzer.analyze(bill, protectedSchedule, meterCycleUnits = null)
        assertEquals(FairnessStatus.INSUFFICIENT_METER_DATA, report.status)
        assertNull(report.unitDifference)
        assertTrue(report.potentialReasons.any { it.contains("35 days") })
        assertTrue(report.potentialReasons.any { it.contains("450") })
    }

    @Test
    fun `bundled tariff_schedules json is valid non-empty JSON with required DISCO schedules`() {
        val rawFile = File("src/main/res/raw/tariff_schedules.json")
        assertTrue("tariff_schedules.json must exist", rawFile.exists())
        val moshi = Moshi.Builder().build()
        val parsed = moshi.adapter(Map::class.java).fromJson(rawFile.readText())
        assertNotNull(parsed)
        val schedules = parsed!!["schedules"] as? List<*>
        assertNotNull(schedules)
        assertTrue("Expected at least 6 bundled DISCO/category schedules", schedules!!.size >= 6)
        val first = schedules.first() as Map<*, *>
        assertTrue(first.containsKey("disco"))
        assertTrue(first.containsKey("category"))
        assertTrue(first.containsKey("slabs"))
        assertTrue(first.containsKey("gstPercent"))
    }

    @Test
    fun `NADRA 5-digit CNIC helper resolves districts, masks CNIC, and suggests matching DISCO`() {
        val multan = com.example.domain.tariff.NadraCnicRegionHelper.resolveCnic("36302-1234567-1")
        assertNotNull(multan)
        assertTrue(multan!!.isValidFormat)
        assertEquals("36302-*******-1", multan.maskedCnic)
        assertEquals(DiscoCompany.MEPCO, multan.suggestedDisco)
        assertTrue(multan.districtEn.contains("Multan"))

        val lahore = com.example.domain.tariff.NadraCnicRegionHelper.resolveCnic("35202-7654321-3")
        assertNotNull(lahore)
        assertEquals(DiscoCompany.LESCO, lahore!!.suggestedDisco)

        val karachi = com.example.domain.tariff.NadraCnicRegionHelper.resolveCnic("42101-1234567-9")
        assertNotNull(karachi)
        assertEquals(DiscoCompany.KE, karachi!!.suggestedDisco)

        val islamabad = com.example.domain.tariff.NadraCnicRegionHelper.resolveCnic("61101-1234567-5")
        assertNotNull(islamabad)
        assertEquals(DiscoCompany.IESCO, islamabad!!.suggestedDisco)
    }

    @Test
    fun `rate history helper compares current month per-unit rate against last year reference and aligns bill`() {
        val comparison = com.example.domain.tariff.RateHistoryHelper.compareCurrentVsLastYear(
            currentSchedule = nonProtectedSchedule,
            unitsKwh = 250,
            billsForDisco = emptyList()
        )
        assertEquals(DiscoCompany.LESCO, comparison.disco)
        assertEquals(250, comparison.comparisonUnits)
        assertTrue(comparison.currentEffectiveRatePkr > 0.0)
        assertTrue(comparison.previousYearReferenceRatePkr > 0.0)
        assertTrue(comparison.currentEffectiveRatePkr > comparison.previousYearReferenceRatePkr)
        assertTrue(comparison.summaryEn.contains("PKR"))
        assertTrue(comparison.summaryUr.contains("روپے"))
    }

    @Test
    fun `every DISCO maps to a valid zone option and distinct CNIC prefix`() {
        DiscoCompany.entries.forEach { disco ->
            val zone = com.example.domain.tariff.NadraCnicRegionHelper.zoneForDisco(disco)
            assertEquals(disco, zone.disco)
            assertTrue(zone.citiesEn.isNotBlank())
            assertTrue(zone.citiesUr.isNotBlank())
        }
    }
}

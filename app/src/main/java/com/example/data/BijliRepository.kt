package com.example.data

import android.content.Context
import com.example.R
import com.example.data.local.BijliDao
import com.example.data.local.BillHistoryEntity
import com.example.data.local.MeterProfileEntity
import com.example.data.local.MeterReadingEntity
import com.example.data.local.TariffOverrideEntity
import com.example.domain.tariff.ConsumerCategory
import com.example.domain.tariff.DiscoCompany
import com.example.domain.tariff.TariffSchedule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Calendar

class BijliRepository(
    private val context: Context,
    private val dao: BijliDao
) {
    private val bundledSchedules: Map<String, TariffSchedule> by lazy {
        loadBundledSchedules()
    }

    val meterProfiles: Flow<List<MeterProfileEntity>> = dao.observeMeterProfiles()
    val allBills: Flow<List<BillHistoryEntity>> = dao.observeAllBills()

    fun observeReadings(meterId: Long): Flow<List<MeterReadingEntity>> =
        dao.observeReadingsForMeter(meterId)

    val tariffSchedules: Flow<Map<String, TariffSchedule>> =
        dao.observeTariffOverrides().map { overrides ->
            val merged = bundledSchedules.toMutableMap()
            overrides.forEach { entity ->
                runCatching {
                    val parsed = TariffSchedule.fromJson(JSONObject(entity.scheduleJson))
                    merged[entity.scheduleKey] = parsed.copy(isUserCustomized = true)
                }
            }
            merged.toMap()
        }.flowOn(Dispatchers.IO)

    fun getScheduleFromMap(
        schedules: Map<String, TariffSchedule>,
        disco: DiscoCompany,
        category: ConsumerCategory
    ): TariffSchedule {
        val exactKey = "${disco.code}_${category.code}"
        schedules[exactKey]?.let { return it }
        // Fallback template from LESCO schedule while preserving requested DISCO label
        val fallbackKey = "LESCO_${category.code}"
        val template = schedules[fallbackKey] ?: bundledSchedules.values.first()
        return template.copy(
            disco = disco,
            source = "Configurable ${disco.code} Template (Verify Local DISCO Tariff)",
            isVerifiedOfficial = false
        )
    }

    suspend fun ensureSeededDemoData() = withContext(Dispatchers.IO) {
        if (dao.countMeterProfiles() > 0) return@withContext

        val nowMillis = System.currentTimeMillis()
        val homeMeterId = dao.insertMeterProfile(
            MeterProfileEntity(
                label = "Home Main Meter (Demo)",
                referenceNumber = "14-11234-0987654",
                discoCode = DiscoCompany.LESCO.code,
                categoryCode = ConsumerCategory.NON_PROTECTED.code,
                sanctionedLoadKw = 3.0,
                monthlyBudgetPkr = 14000.0,
                monthlyUnitCap = 260,
                dueDayOfMonth = 24,
                meterLocation = "Gulberg III, Lahore",
                lastReadingDateMillis = nowMillis,
                isDemoProfile = true
            )
        )
        dao.insertMeterProfile(
            MeterProfileEntity(
                label = "Multan Residence (Demo)",
                referenceNumber = "08-15112-4432109",
                discoCode = DiscoCompany.MEPCO.code,
                categoryCode = ConsumerCategory.PROTECTED.code,
                sanctionedLoadKw = 2.0,
                monthlyBudgetPkr = 5500.0,
                monthlyUnitCap = 190,
                dueDayOfMonth = 19,
                meterLocation = "Bosan Road, Multan",
                lastReadingDateMillis = nowMillis,
                isDemoProfile = true
            )
        )

        // Seed 14 days of realistic daily demo readings for Home Main Meter
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dailyDeltas = listOf(11, 13, 12, 14, 15, 11, 10, 14, 16, 13, 12, 15, 14, 13)
        var cumulativeMeter = 18420
        val demoReadings = mutableListOf<MeterReadingEntity>()

        for (i in dailyDeltas.indices.reversed()) {
            val dayOffset = -i
            val readingCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
            val delta = dailyDeltas[dailyDeltas.size - 1 - i]
            cumulativeMeter += delta
            demoReadings += MeterReadingEntity(
                meterProfileId = homeMeterId,
                readingKwh = cumulativeMeter,
                unitsUsedDelta = delta,
                readingDateMillis = readingCal.timeInMillis,
                note = "Demo daily check",
                isDemoData = true
            )
        }
        dao.insertReadings(demoReadings)

        // Seed previous 2 months demo bill history for comparison
        dao.insertBill(
            BillHistoryEntity(
                meterProfileId = homeMeterId,
                billingMonthLabel = "Oct 2026 (Demo)",
                billingYear = 2026,
                discoCode = DiscoCompany.LESCO.code,
                categoryCode = ConsumerCategory.NON_PROTECTED.code,
                unitsKwh = 248,
                totalAmountPkr = 11420.0,
                energyChargesPkr = 7850.0,
                taxesAndAdjustmentsPkr = 3570.0,
                dueDateLabel = "24 Oct 2026",
                referenceNumber = "14-11234-0987654",
                isEstimate = true,
                isDemoData = true,
                sourceType = com.example.data.local.BillSourceType.DEMO_SAMPLE,
                paidStatus = com.example.data.local.BillPaidStatus.PAID,
                previousReadingKwh = 18005,
                currentReadingKwh = 18253,
                billingDays = 30,
                tariffSlabLabel = "A-1a(01) Non-Protected"
            )
        )
        dao.insertBill(
            BillHistoryEntity(
                meterProfileId = homeMeterId,
                billingMonthLabel = "Nov 2026 (Demo)",
                billingYear = 2026,
                discoCode = DiscoCompany.LESCO.code,
                categoryCode = ConsumerCategory.NON_PROTECTED.code,
                unitsKwh = 196,
                totalAmountPkr = 7940.0,
                energyChargesPkr = 5420.0,
                taxesAndAdjustmentsPkr = 2520.0,
                dueDateLabel = "24 Nov 2026",
                referenceNumber = "14-11234-0987654",
                isEstimate = true,
                isDemoData = true,
                sourceType = com.example.data.local.BillSourceType.DEMO_SAMPLE,
                paidStatus = com.example.data.local.BillPaidStatus.PAID,
                previousReadingKwh = 18253,
                currentReadingKwh = 18449,
                billingDays = 30,
                tariffSlabLabel = "A-1a(01) Non-Protected"
            )
        )
    }

    suspend fun addMeterReading(
        meterProfileId: Long,
        newReadingKwh: Int,
        readingDateMillis: Long,
        note: String,
        peakKwh: Int = 0,
        offPeakKwh: Int = 0,
        allowMeterReset: Boolean = false
    ): Result<MeterReadingEntity> = withContext(Dispatchers.IO) {
        val existing = dao.getReadingsAscending(meterProfileId)
        val prior = existing.lastOrNull { it.readingDateMillis <= readingDateMillis }
        val delta = when {
            prior == null -> 0
            allowMeterReset && newReadingKwh < prior.readingKwh -> newReadingKwh
            newReadingKwh < prior.readingKwh -> {
                return@withContext Result.failure(
                    IllegalArgumentException(
                        "Current reading ($newReadingKwh) cannot be lower than previous reading (${prior.readingKwh}) unless meter reset is checked."
                    )
                )
            }
            else -> newReadingKwh - prior.readingKwh
        }
        val entity = MeterReadingEntity(
            meterProfileId = meterProfileId,
            readingKwh = newReadingKwh,
            unitsUsedDelta = delta,
            peakKwh = peakKwh,
            offPeakKwh = offPeakKwh,
            readingDateMillis = readingDateMillis,
            note = note.trim(),
            isDemoData = false
        )
        val id = dao.insertReading(entity)
        dao.getMeterProfileById(meterProfileId)?.let { profile ->
            val updatedDate = maxOf(profile.lastReadingDateMillis, readingDateMillis)
            dao.updateMeterProfile(profile.copy(lastReadingDateMillis = updatedDate))
        }
        Result.success(entity.copy(id = id))
    }

    suspend fun deleteReading(readingId: Long) = dao.deleteReading(readingId)

    suspend fun clearDemoData(meterId: Long) = withContext(Dispatchers.IO) {
        dao.clearDemoReadings(meterId)
        dao.clearDemoBills()
    }

    suspend fun saveMeterProfile(profile: MeterProfileEntity): Long =
        if (profile.id == 0L) dao.insertMeterProfile(profile)
        else {
            dao.updateMeterProfile(profile)
            profile.id
        }

    suspend fun updateMeterLocationAndDate(
        meterId: Long,
        location: String,
        lastReadingDateMillis: Long,
        referenceNumber: String? = null
    ) = withContext(Dispatchers.IO) {
        val existing = dao.getMeterProfileById(meterId) ?: return@withContext
        dao.updateMeterProfile(
            existing.copy(
                meterLocation = location.trim(),
                lastReadingDateMillis = lastReadingDateMillis.coerceAtLeast(0L),
                referenceNumber = referenceNumber?.trim() ?: existing.referenceNumber
            )
        )
    }

    suspend fun selectOrCreateMeterForDisco(
        disco: DiscoCompany,
        locationHint: String = ""
    ): Long = withContext(Dispatchers.IO) {
        val existing = dao.getFirstMeterForDisco(disco.code)
        if (existing != null) {
            if (locationHint.isNotBlank() && existing.meterLocation.isBlank()) {
                dao.updateMeterProfile(existing.copy(meterLocation = locationHint.trim()))
            }
            return@withContext existing.id
        }
        dao.insertMeterProfile(
            MeterProfileEntity(
                label = "${disco.code} Primary Meter",
                referenceNumber = "",
                discoCode = disco.code,
                categoryCode = ConsumerCategory.NON_PROTECTED.code,
                sanctionedLoadKw = 2.0,
                monthlyBudgetPkr = 12000.0,
                monthlyUnitCap = 200,
                dueDayOfMonth = 22,
                meterLocation = locationHint.ifBlank { disco.region.substringBefore(",") },
                lastReadingDateMillis = System.currentTimeMillis(),
                isDemoProfile = false
            )
        )
    }

    suspend fun deleteMeterProfile(profileId: Long) = dao.deleteMeterProfile(profileId)

    suspend fun saveBillToHistory(bill: BillHistoryEntity): Long = dao.insertBill(bill)

    suspend fun updateBillPaidStatus(billId: Long, paidStatus: String) =
        dao.updateBillPaidStatus(billId, paidStatus)

    suspend fun deleteBill(billId: Long) = dao.deleteBill(billId)

    suspend fun saveCustomTariff(schedule: TariffSchedule) {
        val key = "${schedule.disco.code}_${schedule.category.code}"
        val customized = schedule.copy(
            isUserCustomized = true,
            source = if (schedule.source.startsWith("User")) schedule.source else "User-Verified Custom Schedule"
        )
        dao.upsertTariffOverride(
            TariffOverrideEntity(
                scheduleKey = key,
                discoCode = schedule.disco.code,
                categoryCode = schedule.category.code,
                scheduleJson = customized.toJsonString()
            )
        )
    }

    suspend fun resetTariffToDefault(disco: DiscoCompany, category: ConsumerCategory) {
        dao.deleteTariffOverride("${disco.code}_${category.code}")
    }

    suspend fun exportLocalDataJson(): String = withContext(Dispatchers.IO) {
        val meters = dao.getAllMeterProfilesSnapshot()
        val readings = dao.getAllReadingsSnapshot()
        val bills = dao.getAllBillsSnapshot()

        val root = JSONObject().apply {
            put("app", "Bijli Hisab | بجلی حساب")
            put("exportedAtMillis", System.currentTimeMillis())
            put("metersCount", meters.size)
            put("readingsCount", readings.size)
            put("billsCount", bills.size)
            put(
                "meters",
                org.json.JSONArray().apply {
                    meters.forEach { m ->
                        put(JSONObject().apply {
                            put("id", m.id)
                            put("label", m.label)
                            put("discoCode", m.discoCode)
                            put("categoryCode", m.categoryCode)
                            put("referenceNumber", m.referenceNumber)
                            put("meterLocation", m.meterLocation)
                            put("lastReadingDateMillis", m.lastReadingDateMillis)
                            put("monthlyBudgetPkr", m.monthlyBudgetPkr)
                            put("dueDayOfMonth", m.dueDayOfMonth)
                            put("isDemoProfile", m.isDemoProfile)
                        })
                    }
                }
            )
            put(
                "readings",
                org.json.JSONArray().apply {
                    readings.forEach { r ->
                        put(JSONObject().apply {
                            put("meterProfileId", r.meterProfileId)
                            put("readingKwh", r.readingKwh)
                            put("unitsUsedDelta", r.unitsUsedDelta)
                            put("readingDateMillis", r.readingDateMillis)
                            put("note", r.note)
                            put("isDemoData", r.isDemoData)
                        })
                    }
                }
            )
            put(
                "bills",
                org.json.JSONArray().apply {
                    bills.forEach { b ->
                        put(JSONObject().apply {
                            put("billingMonthLabel", b.billingMonthLabel)
                            put("billingYear", b.billingYear)
                            put("discoCode", b.discoCode)
                            put("categoryCode", b.categoryCode)
                            put("unitsKwh", b.unitsKwh)
                            put("totalAmountPkr", b.totalAmountPkr)
                            put("energyChargesPkr", b.energyChargesPkr)
                            put("taxesAndAdjustmentsPkr", b.taxesAndAdjustmentsPkr)
                            put("sourceType", b.sourceType)
                            put("paidStatus", b.paidStatus)
                            put("referenceNumber", b.referenceNumber)
                        })
                    }
                }
            )
        }
        root.toString(2)
    }

    suspend fun deleteAllLocalData(): Long = withContext(Dispatchers.IO) {
        dao.deleteAllReadings()
        dao.deleteAllBills()
        dao.deleteAllTariffOverrides()
        dao.deleteAllMeterProfiles()
        // Keep one clean, empty default meter so active UI controls continue functioning without demo records
        dao.insertMeterProfile(
            MeterProfileEntity(
                label = "My Meter",
                referenceNumber = "",
                discoCode = DiscoCompany.LESCO.code,
                categoryCode = ConsumerCategory.NON_PROTECTED.code,
                sanctionedLoadKw = 2.0,
                monthlyBudgetPkr = 12000.0,
                monthlyUnitCap = 200,
                dueDayOfMonth = 22,
                isDemoProfile = false
            )
        )
    }

    private fun loadBundledSchedules(): Map<String, TariffSchedule> {
        val rawText = context.resources.openRawResource(R.raw.tariff_schedules)
            .bufferedReader()
            .use { it.readText() }
        val root = JSONObject(rawText)
        val arr = root.getJSONArray("schedules")
        val map = mutableMapOf<String, TariffSchedule>()
        for (i in 0 until arr.length()) {
            val schedule = TariffSchedule.fromJson(arr.getJSONObject(i))
            map["${schedule.disco.code}_${schedule.category.code}"] = schedule
        }
        return map
    }
}

package com.example.domain.tariff

import org.json.JSONArray
import org.json.JSONObject

enum class DiscoCompany(
    val code: String,
    val fullNameEn: String,
    val fullNameUr: String,
    val region: String,
    val officialBillUrl: String,
    val billUrlBuilder: (String) -> String,
    val helpline: String,
    val supportsCustomerId: Boolean = false
) {
    LESCO(
        code = "LESCO",
        fullNameEn = "Lahore Electric Supply Co.",
        fullNameUr = "لاہور الیکٹرک سپلائی کمپنی",
        region = "Lahore, Kasur, Okara, Sheikhupura",
        officialBillUrl = "https://www.lesco.gov.pk/Modules/CustomerBillN/CheckBill.asp",
        billUrlBuilder = { ref -> "https://bill.pitc.com.pk/lescobill?refno=$ref" },
        helpline = "118 / 042-99204801",
        supportsCustomerId = true
    ),
    MEPCO(
        code = "MEPCO",
        fullNameEn = "Multan Electric Power Co.",
        fullNameUr = "ملتان الیکٹرک پاور کمپنی",
        region = "Multan, Bahawalpur, D.G. Khan, Sahiwal",
        officialBillUrl = "https://bill.pitc.com.pk/mepcobill",
        billUrlBuilder = { ref -> "https://bill.pitc.com.pk/mepcobill?refno=$ref" },
        helpline = "118 / 061-9220312",
        supportsCustomerId = false
    ),
    IESCO(
        code = "IESCO",
        fullNameEn = "Islamabad Electric Supply Co.",
        fullNameUr = "اسلام آباد الیکٹرک سپلائی کمپنی",
        region = "Islamabad, Rawalpindi, Attock, Chakwal",
        officialBillUrl = "https://bill.pitc.com.pk/iescobill",
        billUrlBuilder = { ref -> "https://bill.pitc.com.pk/iescobill?refno=$ref" },
        helpline = "118 / 051-9252937",
        supportsCustomerId = false
    ),
    FESCO(
        code = "FESCO",
        fullNameEn = "Faisalabad Electric Supply Co.",
        fullNameUr = "فیصل آباد الیکٹرک سپلائی کمپنی",
        region = "Faisalabad, Sargodha, Jhang, Toba Tek Singh",
        officialBillUrl = "https://bill.pitc.com.pk/fescobill",
        billUrlBuilder = { ref -> "https://bill.pitc.com.pk/fescobill?refno=$ref" },
        helpline = "118 / 041-9220184",
        supportsCustomerId = true
    ),
    GEPCO(
        code = "GEPCO",
        fullNameEn = "Gujranwala Electric Power Co.",
        fullNameUr = "گوجرانوالہ الیکٹرک پاور کمپنی",
        region = "Gujranwala, Sialkot, Gujrat, Narowal",
        officialBillUrl = "https://bill.pitc.com.pk/gepcobill",
        billUrlBuilder = { ref -> "https://bill.pitc.com.pk/gepcobill?refno=$ref" },
        helpline = "118 / 055-9200504",
        supportsCustomerId = false
    ),
    PESCO(
        code = "PESCO",
        fullNameEn = "Peshawar Electric Supply Co.",
        fullNameUr = "پشاور الیکٹرک سپلائی کمپنی",
        region = "Peshawar, Mardan, Abbottabad, Swat",
        officialBillUrl = "https://bill.pitc.com.pk/pescobill",
        billUrlBuilder = { ref -> "https://bill.pitc.com.pk/pescobill?refno=$ref" },
        helpline = "118 / 091-9212010",
        supportsCustomerId = false
    ),
    HESCO(
        code = "HESCO",
        fullNameEn = "Hyderabad Electric Supply Co.",
        fullNameUr = "حیدرآباد الیکٹرک سپلائی کمپنی",
        region = "Hyderabad, Mirpurkhas, Nawabshah",
        officialBillUrl = "https://bill.pitc.com.pk/hescobill",
        billUrlBuilder = { ref -> "https://bill.pitc.com.pk/hescobill?refno=$ref" },
        helpline = "118 / 022-9260161",
        supportsCustomerId = false
    ),
    SEPCO(
        code = "SEPCO",
        fullNameEn = "Sukkur Electric Power Co.",
        fullNameUr = "سکھر الیکٹرک پاور کمپنی",
        region = "Sukkur, Larkana, Shikarpur, Jacobabad",
        officialBillUrl = "https://bill.pitc.com.pk/sepcobill",
        billUrlBuilder = { ref -> "https://bill.pitc.com.pk/sepcobill?refno=$ref" },
        helpline = "118 / 071-9310792",
        supportsCustomerId = false
    ),
    QESCO(
        code = "QESCO",
        fullNameEn = "Quetta Electric Supply Co.",
        fullNameUr = "کوئٹہ الیکٹرک سپلائی کمپنی",
        region = "Quetta, Turbat, Khuzdar, Sibi",
        officialBillUrl = "https://bill.pitc.com.pk/qescobill",
        billUrlBuilder = { ref -> "https://bill.pitc.com.pk/qescobill?refno=$ref" },
        helpline = "118 / 081-9202211",
        supportsCustomerId = false
    ),
    KE(
        code = "KE",
        fullNameEn = "K-Electric",
        fullNameUr = "کے الیکٹرک",
        region = "Karachi, Hub, Uthal, Dhabeji",
        officialBillUrl = "https://www.ke.com.pk/customer-services/bill-details/",
        billUrlBuilder = { _ -> "https://www.ke.com.pk/customer-services/bill-details/" },
        helpline = "118 / 021-99000",
        supportsCustomerId = true
    );

    companion object {
        fun fromCode(code: String): DiscoCompany =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: LESCO

        fun validateReferenceNumber(disco: DiscoCompany, rawInput: String): String? {
            val digits = rawInput.filter { it.isDigit() }
            if (digits.isEmpty()) return "Enter your Reference / Account Number."
            return if (disco == KE) {
                if (digits.length !in 12..14) "K-Electric Account No is typically 13 digits." else null
            } else {
                if (digits.length != 14) "PITC Reference Number must be 14 digits (currently ${digits.length})." else null
            }
        }

        fun maskCnic(rawInput: String): String {
            val d = rawInput.filter { it.isDigit() }
            if (d.length != 13) return ""
            return "${d.substring(0, 5)}-*******-${d.last()}"
        }

        fun validateCnic(rawInput: String): String? {
            val d = rawInput.filter { it.isDigit() }
            return if (d.length != 13) "Pakistani CNIC must be 13 digits (e.g. 35202-1234567-1)." else null
        }
    }
}

enum class ConsumerCategory(
    val code: String,
    val titleEn: String,
    val titleUr: String,
    val subtitleEn: String
) {
    LIFELINE(
        code = "LIFELINE",
        titleEn = "Lifeline",
        titleUr = "لائف لائن",
        subtitleEn = "≤ 100 units protected low-income domestic"
    ),
    PROTECTED(
        code = "PROTECTED",
        titleEn = "Protected",
        titleUr = "پروٹیکٹڈ",
        subtitleEn = "≤ 200 units consistently for 6 months"
    ),
    NON_PROTECTED(
        code = "NON_PROTECTED",
        titleEn = "Non-Protected",
        titleUr = "نان پروٹیکٹڈ",
        subtitleEn = "Standard residential slabs & ToU"
    );

    companion object {
        fun fromCode(code: String): ConsumerCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NON_PROTECTED
    }
}

data class TariffSlab(
    val fromUnit: Int,
    val toUnitInclusive: Int?,
    val ratePerUnitPkr: Double
) {
    val label: String
        get() = if (toUnitInclusive != null) "$fromUnit–$toUnitInclusive u" else "$fromUnit+ u"
}

data class TariffSchedule(
    val disco: DiscoCompany,
    val category: ConsumerCategory,
    val effectiveDate: String,
    val source: String,
    val isVerifiedOfficial: Boolean,
    val isUserCustomized: Boolean = false,
    val slabs: List<TariffSlab>,
    val fixedChargePkr: Double,
    val fpaPerUnitPkr: Double,
    val qtrPerUnitPkr: Double,
    val fcSurchargePerUnitPkr: Double,
    val gstPercent: Double,
    val electricityDutyPercent: Double,
    val ptvFeePkr: Double,
    val peakRatePkr: Double = 0.0,
    val offPeakRatePkr: Double = 0.0,
    val notes: String = ""
) {
    fun toJsonString(): String {
        val obj = JSONObject()
        obj.put("disco", disco.code)
        obj.put("category", category.code)
        obj.put("effectiveDate", effectiveDate)
        obj.put("source", source)
        obj.put("isVerifiedOfficial", isVerifiedOfficial)
        obj.put("isUserCustomized", isUserCustomized)
        obj.put("fixedChargePkr", fixedChargePkr)
        obj.put("fpaPerUnitPkr", fpaPerUnitPkr)
        obj.put("qtrPerUnitPkr", qtrPerUnitPkr)
        obj.put("fcSurchargePerUnitPkr", fcSurchargePerUnitPkr)
        obj.put("gstPercent", gstPercent)
        obj.put("electricityDutyPercent", electricityDutyPercent)
        obj.put("ptvFeePkr", ptvFeePkr)
        obj.put("peakRatePkr", peakRatePkr)
        obj.put("offPeakRatePkr", offPeakRatePkr)
        obj.put("notes", notes)
        val slabsArr = JSONArray()
        slabs.forEach { s ->
            val sObj = JSONObject()
            sObj.put("fromUnit", s.fromUnit)
            if (s.toUnitInclusive != null) sObj.put("toUnitInclusive", s.toUnitInclusive) else sObj.put("toUnitInclusive", JSONObject.NULL)
            sObj.put("ratePerUnitPkr", s.ratePerUnitPkr)
            slabsArr.put(sObj)
        }
        obj.put("slabs", slabsArr)
        return obj.toString()
    }

    companion object {
        fun fromJson(obj: JSONObject): TariffSchedule {
            val slabsArr = obj.getJSONArray("slabs")
            val slabs = (0 until slabsArr.length()).map { i ->
                val s = slabsArr.getJSONObject(i)
                TariffSlab(
                    fromUnit = s.getInt("fromUnit"),
                    toUnitInclusive = if (s.isNull("toUnitInclusive")) null else s.getInt("toUnitInclusive"),
                    ratePerUnitPkr = s.getDouble("ratePerUnitPkr")
                )
            }
            return TariffSchedule(
                disco = DiscoCompany.fromCode(obj.getString("disco")),
                category = ConsumerCategory.fromCode(obj.getString("category")),
                effectiveDate = obj.optString("effectiveDate", "2026-07-01"),
                source = obj.optString("source", "User-Editable Reference"),
                isVerifiedOfficial = obj.optBoolean("isVerifiedOfficial", false),
                isUserCustomized = obj.optBoolean("isUserCustomized", false),
                slabs = slabs,
                fixedChargePkr = obj.optDouble("fixedChargePkr", 0.0),
                fpaPerUnitPkr = obj.optDouble("fpaPerUnitPkr", 0.0),
                qtrPerUnitPkr = obj.optDouble("qtrPerUnitPkr", 0.0),
                fcSurchargePerUnitPkr = obj.optDouble("fcSurchargePerUnitPkr", 0.0),
                gstPercent = obj.optDouble("gstPercent", 18.0),
                electricityDutyPercent = obj.optDouble("electricityDutyPercent", 1.5),
                ptvFeePkr = obj.optDouble("ptvFeePkr", 35.0),
                peakRatePkr = obj.optDouble("peakRatePkr", 0.0),
                offPeakRatePkr = obj.optDouble("offPeakRatePkr", 0.0),
                notes = obj.optString("notes", "")
            )
        }
    }
}

data class BillCalculationInput(
    val unitsKwh: Int,
    val schedule: TariffSchedule,
    val billingDays: Int = 30,
    val useTouSplit: Boolean = false,
    val peakUnitsKwh: Int = 0,
    val offPeakUnitsKwh: Int = 0
)

data class SlabLineItem(
    val label: String,
    val unitsInSlab: Int,
    val ratePkr: Double,
    val amountPkr: Double
)

data class BillBreakdown(
    val disco: DiscoCompany,
    val category: ConsumerCategory,
    val unitsKwh: Int,
    val billingDays: Int,
    val slabItems: List<SlabLineItem>,
    val energyChargesPkr: Double,
    val fixedChargesPkr: Double,
    val fpaChargesPkr: Double,
    val qtrChargesPkr: Double,
    val fcSurchargePkr: Double,
    val electricityDutyPkr: Double,
    val gstPkr: Double,
    val ptvFeePkr: Double,
    val totalEstimatedBillPkr: Double,
    val latePaymentSurchargePkr: Double,
    val totalAfterDueDatePkr: Double,
    val effectiveRatePerUnitPkr: Double,
    val isEstimate: Boolean,
    val isUserCustomizedTariff: Boolean,
    val tariffSource: String,
    val effectiveDate: String,
    val advisoryAlerts: List<String>
)

data class UnitComparisonPoint(
    val units: Int,
    val protectedBillPkr: Double,
    val nonProtectedBillPkr: Double,
    val differencePkr: Double
)

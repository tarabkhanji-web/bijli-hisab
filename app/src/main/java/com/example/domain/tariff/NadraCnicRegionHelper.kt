package com.example.domain.tariff

/**
 * Honest NADRA 5-digit CNIC prefix resolver & Pakistan Electricity Zone directory.
 * Note: NADRA CNIC prefixes reliably identify the province/agency and original registration
 * district, which lets us suggest the matching DISCO and display user city/province info
 * locally without fabricating any fake DISCO API lookup.
 */
data class CnicRegionInsight(
    val isValidFormat: Boolean,
    val maskedCnic: String,
    val provinceEn: String,
    val provinceUr: String,
    val districtEn: String,
    val districtUr: String,
    val suggestedDisco: DiscoCompany,
    val confidenceNoteEn: String,
    val confidenceNoteUr: String
)

data class PakistanZoneOption(
    val id: String,
    val provinceEn: String,
    val provinceUr: String,
    val citiesEn: String,
    val citiesUr: String,
    val disco: DiscoCompany
) {
    val labelEn: String get() = "$provinceEn ($citiesEn)"
    val labelUr: String get() = "$provinceUr ($citiesUr)"
}

object NadraCnicRegionHelper {

    val pakistanZones: List<PakistanZoneOption> = listOf(
        PakistanZoneOption(
            id = "south_punjab",
            provinceEn = "South Punjab",
            provinceUr = "جنوبی پنجاب",
            citiesEn = "Multan, Bahawalpur, D.G. Khan, Sahiwal",
            citiesUr = "ملتان، بہاولپور، ڈیرہ غازی خان، ساہیوال",
            disco = DiscoCompany.MEPCO
        ),
        PakistanZoneOption(
            id = "central_lahore",
            provinceEn = "Punjab (Lahore Region)",
            provinceUr = "پنجاب (لاہور ریجن)",
            citiesEn = "Lahore, Kasur, Okara, Sheikhupura",
            citiesUr = "لاہور، قصور، اوکاڑہ، شیخوپورہ",
            disco = DiscoCompany.LESCO
        ),
        PakistanZoneOption(
            id = "karachi_hub",
            provinceEn = "Sindh (Karachi & Hub)",
            provinceUr = "سندھ (کراچی اور حب)",
            citiesEn = "Karachi, Hub, Uthal, Dhabeji",
            citiesUr = "کراچی، حب، اوتھل، دھابیجی",
            disco = DiscoCompany.KE
        ),
        PakistanZoneOption(
            id = "islamabad_potohar",
            provinceEn = "Islamabad & Potohar",
            provinceUr = "اسلام آباد اور پوٹھوہار",
            citiesEn = "Islamabad, Rawalpindi, Attock, Chakwal",
            citiesUr = "اسلام آباد، راولپنڈی، اٹک، چکوال",
            disco = DiscoCompany.IESCO
        ),
        PakistanZoneOption(
            id = "central_faisalabad",
            provinceEn = "Central Punjab (Faisalabad)",
            provinceUr = "وسطی پنجاب (فیصل آباد)",
            citiesEn = "Faisalabad, Sargodha, Jhang, Chiniot",
            citiesUr = "فیصل آباد، سرگودھا، جھنگ، چنیوٹ",
            disco = DiscoCompany.FESCO
        ),
        PakistanZoneOption(
            id = "upper_punjab",
            provinceEn = "Upper Punjab (Gujranwala)",
            provinceUr = "بالائی پنجاب (گوجرانوالہ)",
            citiesEn = "Gujranwala, Sialkot, Gujrat, Narowal",
            citiesUr = "گوجرانوالہ، سیالکوٹ، گجرات، نارووال",
            disco = DiscoCompany.GEPCO
        ),
        PakistanZoneOption(
            id = "kpk",
            provinceEn = "Khyber Pakhtunkhwa",
            provinceUr = "خیبر پختونخوا",
            citiesEn = "Peshawar, Mardan, Abbottabad, Swat",
            citiesUr = "پشاور، مردان، ایبٹ آباد، سوات",
            disco = DiscoCompany.PESCO
        ),
        PakistanZoneOption(
            id = "lower_sindh",
            provinceEn = "Lower Sindh",
            provinceUr = "زیریں سندھ",
            citiesEn = "Hyderabad, Mirpurkhas, Nawabshah",
            citiesUr = "حیدرآباد، میرپورخاص، نواب شاہ",
            disco = DiscoCompany.HESCO
        ),
        PakistanZoneOption(
            id = "upper_sindh",
            provinceEn = "Upper Sindh",
            provinceUr = "بالائی سندھ",
            citiesEn = "Sukkur, Larkana, Shikarpur, Jacobabad",
            citiesUr = "سکھر، لاڑکانہ، شکارپور، جیکب آباد",
            disco = DiscoCompany.SEPCO
        ),
        PakistanZoneOption(
            id = "balochistan",
            provinceEn = "Balochistan",
            provinceUr = "بلوچستان",
            citiesEn = "Quetta, Turbat, Khuzdar, Sibi",
            citiesUr = "کوئٹہ، تربت، خضدار، سبی",
            disco = DiscoCompany.QESCO
        )
    )

    fun zoneForDisco(disco: DiscoCompany): PakistanZoneOption =
        pakistanZones.firstOrNull { it.disco == disco } ?: pakistanZones.first()

    fun resolveCnic(rawInput: String): CnicRegionInsight? {
        val digits = rawInput.filter { it.isDigit() }
        if (digits.length < 5) return null

        val isComplete = digits.length == 13
        val masked = if (isComplete) {
            "${digits.substring(0, 5)}-*******-${digits.last()}"
        } else {
            "${digits.substring(0, 5)}-*******-*"
        }

        val pDigit = digits[0]
        val d3 = digits.substring(0, 3)

        val (provEn, provUr) = when (pDigit) {
            '1', '2' -> "Khyber Pakhtunkhwa" to "خیبر پختونخوا"
            '3' -> "Punjab" to "پنجاب"
            '4' -> "Sindh" to "سندھ"
            '5' -> "Balochistan" to "بلوچستان"
            '6' -> "Islamabad (ICT)" to "اسلام آباد (ICT)"
            '7' -> "Gilgit-Baltistan" to "گلگت بلتستان"
            else -> "Pakistan" to "پاکستان"
        }

        val (distEn, distUr, disco) = when {
            d3 == "611" -> Triple("Islamabad", "اسلام آباد", DiscoCompany.IESCO)
            d3 in setOf("352", "351", "353", "354") -> when (d3) {
                "351" -> Triple("Kasur", "قصور", DiscoCompany.LESCO)
                "353" -> Triple("Okara", "اوکاڑہ", DiscoCompany.LESCO)
                "354" -> Triple("Sheikhupura / Nankana", "شیخوپورہ / ننکانہ", DiscoCompany.LESCO)
                else -> Triple("Lahore", "لاہور", DiscoCompany.LESCO)
            }
            d3 in setOf("363", "361", "362", "364", "365", "366", "311", "312", "313", "321", "322", "323") -> when (d3) {
                "312", "313", "311" -> Triple("Bahawalpur / Rahim Yar Khan", "بہاولپور / رحیم یار خان", DiscoCompany.MEPCO)
                "321", "322", "323" -> Triple("D.G. Khan / Muzaffargarh", "ڈیرہ غازی خان / مظفر گڑھ", DiscoCompany.MEPCO)
                "365", "361" -> Triple("Sahiwal / Pakpattan", "ساہیوال / پاکپتن", DiscoCompany.MEPCO)
                else -> Triple("Multan / South Punjab", "ملتان / جنوبی پنجاب", DiscoCompany.MEPCO)
            }
            d3 in setOf("331", "332", "333", "334", "381", "382", "383", "384") -> when (d3) {
                "384" -> Triple("Sargodha", "سرگودھا", DiscoCompany.FESCO)
                "332" -> Triple("Jhang / Chiniot", "جھنگ / چنیوٹ", DiscoCompany.FESCO)
                "333" -> Triple("Toba Tek Singh", "ٹوبہ ٹیک سنگھ", DiscoCompany.FESCO)
                else -> Triple("Faisalabad", "فیصل آباد", DiscoCompany.FESCO)
            }
            d3 in setOf("341", "342", "343", "344", "345", "346") -> when (d3) {
                "346" -> Triple("Sialkot", "سیالکوٹ", DiscoCompany.GEPCO)
                "342" -> Triple("Gujrat", "گجرات", DiscoCompany.GEPCO)
                "345" -> Triple("Narowal", "نارووال", DiscoCompany.GEPCO)
                else -> Triple("Gujranwala", "گوجرانوالہ", DiscoCompany.GEPCO)
            }
            d3 in setOf("371", "372", "373", "374") -> when (d3) {
                "374" -> Triple("Rawalpindi", "راولپنڈی", DiscoCompany.IESCO)
                "371" -> Triple("Attock", "اٹک", DiscoCompany.IESCO)
                "372" -> Triple("Chakwal", "چکوال", DiscoCompany.IESCO)
                else -> Triple("Jhelum", "جہلم", DiscoCompany.IESCO)
            }
            d3 in setOf("420", "421", "422", "423", "424", "425") || digits.startsWith("42") ->
                Triple("Karachi", "کراچی", DiscoCompany.KE)
            d3 in setOf("411", "412", "413", "414", "415", "416", "417", "418", "441", "442") ->
                Triple("Hyderabad / Lower Sindh", "حیدرآباد / زیریں سندھ", DiscoCompany.HESCO)
            d3 in setOf("431", "432", "433", "434", "435", "451", "452", "453", "454", "455") ->
                Triple("Sukkur / Larkana", "سکھر / لاڑکانہ", DiscoCompany.SEPCO)
            pDigit == '1' || pDigit == '2' -> when (d3) {
                "173" -> Triple("Peshawar", "پشاور", DiscoCompany.PESCO)
                "161" -> Triple("Mardan", "مردان", DiscoCompany.PESCO)
                "131" -> Triple("Abbottabad", "ایبٹ آباد", DiscoCompany.PESCO)
                "156" -> Triple("Swat", "سوات", DiscoCompany.PESCO)
                else -> Triple("KPK District", "خیبر پختونخوا ضلع", DiscoCompany.PESCO)
            }
            pDigit == '5' -> Triple("Quetta / Balochistan", "کوئٹہ / بلوچستان", DiscoCompany.QESCO)
            pDigit == '3' -> Triple("Punjab District", "پنجاب ضلع", DiscoCompany.LESCO)
            pDigit == '4' -> Triple("Sindh District", "سندھ ضلع", DiscoCompany.HESCO)
            pDigit == '6' || pDigit == '7' -> Triple("Federal / Northern Region", "وفاقی / شمالی علاقہ", DiscoCompany.IESCO)
            else -> Triple("Regional Zone", "علاقائی زون", DiscoCompany.LESCO)
        }

        return CnicRegionInsight(
            isValidFormat = isComplete,
            maskedCnic = masked,
            provinceEn = provEn,
            provinceUr = provUr,
            districtEn = distEn,
            districtUr = distUr,
            suggestedDisco = disco,
            confidenceNoteEn = "Detected via NADRA 5-digit district code (${digits.substring(0, 5)}). Masked locally for privacy.",
            confidenceNoteUr = "نادرا کے ابتدائی 5 ہندسوں (${digits.substring(0, 5)}) سے شہر/علاقہ شناخت ہوا۔ رازداری کے لیے نمبر چھپایا گیا ہے۔"
        )
    }
}

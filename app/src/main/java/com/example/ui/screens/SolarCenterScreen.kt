package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppLanguage
import com.example.ui.BatteryRequirement
import com.example.ui.MainUiState
import com.example.ui.SolarCalculatorState
import com.example.ui.SolarSystemType
import com.example.ui.components.BijliCard
import com.example.ui.components.ReadAloudButton
import com.example.ui.components.StatusPill
import com.example.ui.components.formatPkr
import com.example.ui.components.rememberAnimatedCounter
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BijliTheme
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MonoMetricsFontFamily
import com.example.ui.theme.SecondaryNavy
import com.example.util.rememberVoiceReadAloud
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

private data class SolarKnowledgeSection(
    val number: Int,
    val titleEn: String,
    val titleUr: String,
    val icon: ImageVector,
    val bulletsEn: List<String>,
    val bulletsUr: List<String>
)

@Composable
fun SolarCenterScreen(
    state: MainUiState,
    onUpdateSolarState: ((SolarCalculatorState) -> SolarCalculatorState) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val isUrdu = state.preferences.language == AppLanguage.URDU
    val strings = AppStrings.forLanguage(state.preferences.language)
    val voiceController = rememberVoiceReadAloud()
    val solar = state.solarState

    val dailyUnits = solar.dailyUnitsText.toDoubleOrNull()?.coerceIn(1.0, 200.0) ?: 14.0
    val monthlyBillInput = solar.monthlyBillText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 22000.0
    val roofSqFt = solar.roofSpaceSqFt.toDouble()

    val capacityFromUsageKw = (dailyUnits / 4.2)
    val maxRoofKw = (roofSqFt / 90.0).coerceAtLeast(1.0)
    val recommendedKw = capacityFromUsageKw.coerceIn(2.0, 25.0).coerceAtMost(maxRoofKw)
    val panelCount585W = ceil((recommendedKw * 1000.0) / 585.0).toInt().coerceAtLeast(4)
    val actualArrayKw = (panelCount585W * 0.585)
    val estMonthlyGenerationKwh = (actualArrayKw * solar.dailySunHours * 30.0).roundToInt()

    val batteryKwh = if (solar.systemType == SolarSystemType.ON_GRID) 0f else solar.batteryRequirement.kwhCapacity
    val batteryCostPkr = batteryKwh * 48_000.0
    val baseSystemCost = actualArrayKw * solar.systemType.costPerKwPkr
    val netMeteringFee = if (solar.systemType != SolarSystemType.OFF_GRID && actualArrayKw >= 3.0) 65_000.0 else 0.0
    val totalLowPkr = (baseSystemCost + batteryCostPkr + netMeteringFee) * 0.94
    val totalHighPkr = (baseSystemCost + batteryCostPkr + netMeteringFee) * 1.08
    val midCostPkr = (totalLowPkr + totalHighPkr) / 2.0

    val selfUseRatio = (solar.selfConsumptionPercent / 100.0).coerceIn(0.25, 0.90)
    val effectiveUnitRate = if (dailyUnits > 0 && monthlyBillInput > 0) {
        (monthlyBillInput / (dailyUnits * 30.0)).coerceIn(24.0, 65.0)
    } else 42.0
    val selfUsedKwh = (estMonthlyGenerationKwh * selfUseRatio).roundToInt()
    val exportedKwh = if (solar.systemType == SolarSystemType.OFF_GRID) 0 else (estMonthlyGenerationKwh - selfUsedKwh).coerceAtLeast(0)
    val estMonthlySavingsPkr = (selfUsedKwh * effectiveUnitRate) + (exportedKwh * solar.buybackRatePkr)
    val paybackYears = if (estMonthlySavingsPkr > 0) (midCostPkr / (estMonthlySavingsPkr * 12.0)) else 0.0

    val animMonthlySavings = rememberAnimatedCounter(estMonthlySavingsPkr.roundToInt(), "solar_savings")
    val animGenKwh = rememberAnimatedCounter(estMonthlyGenerationKwh, "solar_gen")

    var expandedKnowledgeIdx by remember { mutableIntStateOf(0) }
    var expandedFaqIdx by remember { mutableIntStateOf(0) }

    val knowledgeSections = remember {
        listOf(
            SolarKnowledgeSection(
                number = 2,
                titleEn = "Solar Panel Information",
                titleUr = "سولر پینلز کی مکمل معلومات",
                icon = Icons.Rounded.WbSunny,
                bulletsEn = listOf(
                    "N-Type TOPCon (580W–615W) panels retain higher efficiency in 45°C+ Pakistani summers compared to older P-Type PERC.",
                    "Tier-1 Bifacial glass-to-glass panels capture reflected rooftop light for 5–12% extra yield on white-coated roofs.",
                    "Verify flash-test data and serial barcode directly on the manufacturer's official verification portal."
                ),
                bulletsUr = listOf(
                    "این ٹائپ ٹاپ کون (580W-615W) پینل پاکستان کی شدید گرمی میں پرانے پینل کے مقابلے میں بہتر بجلی بناتے ہیں۔",
                    "بائی فیشل شیشے والے پینل چھت کی روشنی سے 5 تا 12 فیصد اضافی بجلی پیدا کرتے ہیں۔",
                    "پینل خریدتے وقت کمپنی کی آفیشل ویب سائٹ سے بارکوڈ اور سیریل نمبر کی تصدیق ضرور کریں۔"
                )
            ),
            SolarKnowledgeSection(
                number = 3,
                titleEn = "Solar Inverter Information",
                titleUr = "سولر انورٹر کا انتخاب",
                icon = Icons.Rounded.ElectricBolt,
                bulletsEn = listOf(
                    "On-Grid String Inverters are lowest cost and export surplus units via Net Metering, but turn off during grid outages.",
                    "Hybrid IP65 Inverters support solar + battery + grid + net metering simultaneously and keep backup on during load shedding.",
                    "Prefer IP65 dust/water-sealed inverters for Pakistani heat and dust."
                ),
                bulletsUr = listOf(
                    "آن گرڈ انورٹر کم لاگت ہیں اور نیٹ میٹرنگ کرتے ہیں، لیکن واپڈا بند ہونے پر بند ہو جاتے ہیں۔",
                    "ہائبرڈ IP65 انورٹر سولر، بیٹری، واپڈا اور نیٹ میٹرنگ چاروں کے ساتھ چلتے ہیں اور لوڈ شیڈنگ میں بھی بیک اپ دیتے ہیں۔",
                    "گرمی اور گردوغبار سے بچاؤ کے لیے IP65 انورٹر یا ہوادار جگہ کا انتخاب کریں۔"
                )
            ),
            SolarKnowledgeSection(
                number = 4,
                titleEn = "Solar Battery Information",
                titleUr = "سولر بیٹری رہنمائی",
                icon = Icons.Rounded.BatteryChargingFull,
                bulletsEn = listOf(
                    "LiFePO4 (Lithium Iron Phosphate, 48V 100Ah ≈ 5.12 kWh) delivers 4,000–6,000 cycles and 80–90% usable depth.",
                    "Tubular lead-acid batteries cost less upfront but last 1.5–3 years with regular distilled water maintenance.",
                    "On-Grid systems skip batteries completely and rely on grid net-metering credits."
                ),
                bulletsUr = listOf(
                    "لیتھیم (LiFePO4 48V 100Ah ≈ 5.12 kWh) بیٹریاں 4,000 تا 6,000 سائیکل اور لمبی عمر دیتی ہیں۔",
                    "ٹیوبلر لیڈ ایسڈ بیٹری سستی ہے مگر باقاعدہ پانی اور دیکھ بھال مانگتی ہے۔",
                    "آن گرڈ سسٹم میں بیٹری کی ضرورت نہیں ہوتی۔"
                )
            ),
            SolarKnowledgeSection(
                number = 5,
                titleEn = "Solar Installation Guide",
                titleUr = "سولر تنصیب گائیڈ",
                icon = Icons.Rounded.Build,
                bulletsEn = listOf(
                    "Tilt panels 22°–30° facing True South with zero afternoon tree or parapet wall shading.",
                    "Use hot-dip galvanized or anodized aluminum L2/elevated frames rated for monsoon wind gusts.",
                    "Mandatory safety: DC & AC Surge Protection Devices (SPD), DC isolators, and <2 Ohm copper earthing."
                ),
                bulletsUr = listOf(
                    "پینل جنوب کی طرف 22 تا 30 ڈگری زاویے پر لگائیں اور سایہ سے محفوظ رکھیں۔",
                    "مضبوط گیلوانائزڈ لوہے یا ایلومینیم اسٹرکچر استعمال کریں۔",
                    "حفاظت کے لیے DC/AC سرج اریسٹر، مناسب بریکر اور معیاری ارتھنگ لازمی کروائیں۔"
                )
            ),
            SolarKnowledgeSection(
                number = 8,
                titleEn = "Net Metering Guidance (NEPRA)",
                titleUr = "نیٹ میٹرنگ (گرین میٹر) رہنمائی",
                icon = Icons.Rounded.SyncAlt,
                bulletsEn = listOf(
                    "Eligible for 3-phase connections with AEDB C1/C2 certified installers.",
                    "Process: Feasibility & Load Inspection -> Safety Inspection -> Bidirectional Green Meter Installation -> Billing Credit.",
                    "Off-peak exported kWh adjust against off-peak imports under current DISCO rules."
                ),
                bulletsUr = listOf(
                    "نیٹ میٹرنگ کے لیے تھری فیز میٹر اور لائسنس یافتہ سولر انسٹالر ضروری ہے۔",
                    "مرحلہ وار طریقہ: درخواست -> ڈسکو معائنہ -> گرین میٹر تنصیب -> بل میں یونٹس ایڈجسٹمنٹ۔",
                    "آف پیک برآمد شدہ یونٹس بل میں کریڈٹ ہوتے ہیں۔"
                )
            ),
            SolarKnowledgeSection(
                number = 9,
                titleEn = "Solar Maintenance Schedule",
                titleUr = "سولر دیکھ بھال کا شیڈول",
                icon = Icons.Rounded.Build,
                bulletsEn = listOf(
                    "Wash dust every 10–15 days early morning or after sunset using soft water & sponge (never wash hot midday glass).",
                    "Quarterly: Inspect MC4 connectors, combiner box tightness, and inverter dust filters.",
                    "Annual: Test earthing resistance and SPD indicators before monsoon."
                ),
                bulletsUr = listOf(
                    "ہر 10 تا 15 دن بعد صبح سویرے یا شام کو ٹھنڈے پینل سادہ پانی سے دھوئیں۔",
                    "ہر تین ماہ بعد وائرنگ کنیکشن اور انورٹر فلٹر چیک کریں۔",
                    "سالانہ بنیاد پر ارتھنگ اور سرج پروٹیکشن کی جانچ کروائیں۔"
                )
            )
        )
    }

    val solarFaqs = remember {
        listOf(
            "Do On-Grid systems work during load shedding?" to "کیا آن گرڈ سولر لوڈ شیڈنگ میں چلتا ہے؟" to
                ("No. By anti-islanding safety rules, On-Grid inverters turn off when grid power goes out. Choose a Hybrid inverter + battery for outages." to
                    "نہیں، حفاظت کے اصول کے تحت واپڈا جانے پر آن گرڈ بند ہو جاتا ہے۔ لوڈ شیڈنگ کے لیے ہائبرڈ انورٹر اور بیٹری بہتر ہے۔"),
            "How much roof space is needed per kW?" to "فی کلو واٹ کتنی چھت درکار ہوتی ہے؟" to
                ("About 85–100 sq ft per kW (roughly 450–500 sq ft for a 5 kW array)." to
                    "تقریباً 85 تا 100 مربع فٹ فی کلو واٹ جگہ درکار ہوتی ہے (5 کلو واٹ کے لیے تقریباً 2 مرلہ چھت)۔"),
            "Are these indicative prices exact vendor quotes?" to "کیا یہ قیمتیں حتمی ہیں؟" to
                ("No—these are clearly labeled indicative estimates. Always obtain site-specific quotes from AEDB-certified installers." to
                    "نہیں، یہ صرف تخمینی اشارے ہیں۔ خریداری سے پہلے مستند AEDB سولر کمپنی سے سروے اور کوٹیشن لیں۔")
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        if (onBack != null) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("solar_back_button")) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onBackground)
                            }
                        }
                        Icon(Icons.Rounded.SolarPower, contentDescription = null, tint = ext.amber, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.solarCenterTitle, style = MaterialTheme.typography.titleLarge, color = cs.onBackground)
                    }
                    StatusPill("INDICATIVE", containerColor = ext.amberContainer, contentColor = ext.amber)
                }
            }

            // Hero Solar Visual Card + Read-Aloud
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = DeepNavy,
                    border = BorderStroke(1.dp, ext.amber.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_solar_hero_banner),
                            contentDescription = "Solar panels under sunlight",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize().alpha(0.42f)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Brush.horizontalGradient(listOf(DeepNavy.copy(alpha = 0.90f), SecondaryNavy.copy(alpha = 0.72f))))
                        )
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isUrdu) "پاکستان سولر پلانر اور نیٹ میٹرنگ" else "Pakistan Solar Sizing & Net Metering Hub",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = CleanWhite,
                                    modifier = Modifier.weight(1f)
                                )
                                ReadAloudButton(
                                    isSpeaking = voiceController.isSpeaking && voiceController.activeTag == "solar_summary",
                                    listenLabel = strings.listenAloud,
                                    stopLabel = strings.stopAloud,
                                    onClick = {
                                        val msg = if (isUrdu)
                                            "آپ کے استعمال کے مطابق تقریباً ${String.format(Locale.US, "%.1f", actualArrayKw)} کلو واٹ سولر سسٹم تجویز کیا گیا ہے، جو ماہانہ تقریباً $animGenKwh یونٹس اور $animMonthlySavings روپے بچت دے سکتا ہے۔"
                                        else
                                            "Based on your usage, an estimated ${String.format(Locale.US, "%.1f", actualArrayKw)} kilowatt solar system can generate about $animGenKwh units per month and save roughly $animMonthlySavings rupees monthly."
                                        voiceController.speakOrStop("solar_summary", msg, isUrdu)
                                    }
                                )
                            }
                            Text(
                                text = if (isUrdu)
                                    "اپنے ماہانہ بجلی کے استعمال، بل اور چھت کی جگہ کے مطابق سولر سسٹم کا اندازہ لگائیں۔"
                                else
                                    "Monthly consumption analysis, panel/inverter/battery guidance, and indicative PKR cost estimates.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CleanWhite.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Monthly Consumption Snapshot Linked to User Meter / Bills
            item {
                BijliCard {
                    Text(
                        text = if (isUrdu) "ماہانہ بجلی استعمال کا تجزیہ (آپ کا میٹر)" else "Monthly Consumption Analysis (Your Data)",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isUrdu)
                            "لاگ شدہ اوسط: ${String.format(Locale.US, "%.1f", state.dailyAverageUnits)} یونٹس/دن • 30 دن کا تخمینہ: ${state.predicted30DayUnits} kWh (${formatPkr(state.predicted30DayBreakdown?.totalEstimatedBillPkr ?: 0.0)})"
                        else
                            "Logged Avg: ${String.format(Locale.US, "%.1f", state.dailyAverageUnits)} kWh/day • 30d Projection: ${state.predicted30DayUnits} kWh (${formatPkr(state.predicted30DayBreakdown?.totalEstimatedBillPkr ?: 0.0)})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.cyan
                    )
                }
            }

            // Section 1: Solar System Calculator Inputs
            item {
                BijliCard(highlightBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SolarPower, contentDescription = null, tint = ext.amber)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isUrdu) "1. سولر سسٹم کیلکولیٹر" else "1. Solar System Calculator",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = solar.monthlyBillText,
                            onValueChange = { txt -> onUpdateSolarState { it.copy(monthlyBillText = txt.filter { c -> c.isDigit() }.take(7)) } },
                            label = { Text(if (isUrdu) "ماہانہ بل (PKR)" else "Monthly Bill (PKR)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("solar_monthly_bill_input")
                        )
                        OutlinedTextField(
                            value = solar.dailyUnitsText,
                            onValueChange = { txt -> onUpdateSolarState { it.copy(dailyUnitsText = txt.filter { c -> c.isDigit() }.take(4)) } },
                            label = { Text(if (isUrdu) "یومیہ یونٹس (kWh)" else "Avg Daily Units") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("solar_daily_units_input")
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (isUrdu)
                            "دستیاب چھت: ${solar.roofSpaceSqFt.roundToInt()} مربع فٹ (~${String.format(Locale.US, "%.1f", solar.roofSpaceSqFt / 225f)} مرلہ) • گنجائش ${maxRoofKw.roundToInt()} kW"
                        else
                            "Available Roof Space: ${solar.roofSpaceSqFt.roundToInt()} sq ft (~${String.format(Locale.US, "%.1f", solar.roofSpaceSqFt / 225f)} Marla) • Max ${maxRoofKw.roundToInt()} kW",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurface
                    )
                    Slider(
                        value = solar.roofSpaceSqFt,
                        onValueChange = { area -> onUpdateSolarState { it.copy(roofSpaceSqFt = area) } },
                        valueRange = 200f..2500f,
                        colors = SliderDefaults.colors(thumbColor = ext.cyan, activeTrackColor = ext.cyan)
                    )

                    Text(if (isUrdu) "سسٹم کی قسم" else "System Type", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SolarSystemType.entries.forEach { st ->
                            FilterChip(
                                selected = solar.systemType == st,
                                onClick = { onUpdateSolarState { it.copy(systemType = st) } },
                                label = { Text(if (isUrdu) st.labelUr else st.labelEn) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.cyanContainer,
                                    selectedLabelColor = ext.cyan
                                )
                            )
                        }
                    }

                    if (solar.systemType != SolarSystemType.ON_GRID) {
                        Text(if (isUrdu) "بیٹری بیک اپ کی ضرورت" else "Battery Requirement", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BatteryRequirement.entries.forEach { br ->
                                FilterChip(
                                    selected = solar.batteryRequirement == br,
                                    onClick = { onUpdateSolarState { it.copy(batteryRequirement = br) } },
                                    label = { Text(if (isUrdu) br.labelUr else br.labelEn) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ext.amberContainer,
                                        selectedLabelColor = ext.amber
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Sections 6 & 7: Indicative Cost Estimator & Solar Savings Outputs
            item {
                BijliCard(highlightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, tint = ext.green)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isUrdu) "6 اور 7. تخمینی لاگت و بچت" else "6 & 7. Indicative Cost & Savings",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                        }
                        StatusPill("INDICATIVE ESTIMATE", containerColor = ext.amberContainer, contentColor = ext.amber)
                    }
                    Spacer(Modifier.height(10.dp))

                    SolarMetricRow(
                        label = if (isUrdu) "تجویز کردہ سولر کیپیسٹی" else "Estimated Solar Capacity",
                        value = "${String.format(Locale.US, "%.1f", actualArrayKw)} kW (${solar.systemType.name.replace('_', '-')})",
                        accent = ext.amber
                    )
                    SolarMetricRow(
                        label = if (isUrdu) "درکار سولر پینلز (585W)" else "Estimated Panel Requirement",
                        value = "$panelCount585W × 585W (~${panelCount585W * 30} sq ft)",
                        accent = cs.onSurface
                    )
                    SolarMetricRow(
                        label = if (isUrdu) "اندازاً بجلی کی پیداوار" else "Approx. Energy Generation",
                        value = "~$animGenKwh kWh/mo (${(animGenKwh / 30.0).roundToInt()} kWh/day)",
                        accent = ext.green
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = cs.outline)
                    SolarMetricRow(
                        label = if (isUrdu) "متوقع لاگت (اشاراتی)" else "Indicative Price Range",
                        value = "${formatPkr(totalLowPkr)} – ${formatPkr(totalHighPkr)}",
                        accent = ext.cyan
                    )
                    SolarMetricRow(
                        label = if (isUrdu) "ماہانہ بچت (تخمینی)" else "Estimated Monthly Savings",
                        value = formatPkr(animMonthlySavings.toDouble()),
                        accent = ext.green
                    )
                    SolarMetricRow(
                        label = if (isUrdu) "سالانہ بچت اور واپسی مدت" else "Annual Savings & Payback",
                        value = "${formatPkr(animMonthlySavings * 12.0)} (~${String.format(Locale.US, "%.1f", paybackYears)} yrs)",
                        accent = ext.amber
                    )

                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Savings, contentDescription = null, tint = ext.green, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isUrdu)
                                "دن کے وقت خود استعمال: ${solar.selfConsumptionPercent.toInt()}% • باقی برآمد: $exportedKwh یونٹس"
                            else
                                "Daytime self-use: ${solar.selfConsumptionPercent.toInt()}% • Net export credit: $exportedKwh kWh/mo",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Slider(
                        value = solar.selfConsumptionPercent,
                        onValueChange = { pct -> onUpdateSolarState { it.copy(selfConsumptionPercent = pct) } },
                        valueRange = 25f..90f,
                        colors = SliderDefaults.colors(thumbColor = ext.green, activeTrackColor = ext.green)
                    )
                    Text(
                        text = if (isUrdu)
                            "اشاراتی نرخ اور نیٹ میٹرنگ تخمینے: جولائی 2026 (مارکیٹ برانڈ، انورٹر اور شہری انسٹالیشن کے مطابق قیمت بدل سکتی ہے)"
                        else
                            "Indicative pricing reference: July 2026 • Actual quotes vary by Tier-1 panel brand, inverter spec, structure, and city.",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            // Verified Solar Installer & Service Provider Directory Guidance (No Fabricated Contacts)
            item {
                BijliCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = ext.cyan)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isUrdu) "مستند سولر انسٹالرز کی تصدیق (ڈائریکٹری)" else "Verified Solar Installer Directory Guidance",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isUrdu)
                            "جعلی یا غیر مصدقہ نمبروں سے بچنے کے لیے ہمیشہ متبادل توانائی بورڈ (AEDB) کی ویب سائٹ سے C1/C2/C3 سرٹیفائیڈ کمپنیوں کی فہرست چیک کریں۔"
                        else
                            "To avoid unverified vendors, check the official Alternative Energy Development Board (AEDB) C1/C2/C3 certified solar installer list and Pakistan Engineering Council (PEC) registry.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.aedb.org/ae-technologies/solar-energy/solar-net-metering")))
                            }
                        },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isUrdu) "آفیشل AEDB سولر پورٹل کھولیں" else "Open Official AEDB Solar Portal")
                    }
                }
            }

            // Expandable Knowledge Sections
            knowledgeSections.forEachIndexed { idx, sec ->
                item {
                    val open = expandedKnowledgeIdx == idx
                    BijliCard(
                        highlightBorder = open,
                        onClick = { expandedKnowledgeIdx = if (open) -1 else idx }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(sec.icon, contentDescription = null, tint = ext.amber, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${sec.number}. ${if (isUrdu) sec.titleUr else sec.titleEn}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                            }
                            Icon(
                                imageVector = if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant
                            )
                        }
                        AnimatedVisibility(visible = open) {
                            Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HorizontalDivider(color = cs.outline)
                                val bullets = if (isUrdu) sec.bulletsUr else sec.bulletsEn
                                bullets.forEach { b ->
                                    Text("• $b", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Section 10: Solar Frequently Asked Questions
            item {
                BijliCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = ext.cyan)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isUrdu) "10. سولر سے متعلق اہم سوالات" else "10. Solar Frequently Asked Questions",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    solarFaqs.forEachIndexed { idx, (qPair, aPair) ->
                        val open = expandedFaqIdx == idx
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { expandedFaqIdx = if (open) -1 else idx },
                            color = cs.surfaceVariant,
                            border = BorderStroke(1.dp, if (open) ext.cyan.copy(alpha = 0.55f) else cs.outline),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isUrdu) qPair.second else qPair.first,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = cs.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = ext.cyan
                                    )
                                }
                                AnimatedVisibility(visible = open) {
                                    Text(
                                        text = if (isUrdu) aPair.second else aPair.first,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SolarMetricRow(label: String, value: String, accent: Color) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoMetricsFontFamily),
            color = accent
        )
    }
}

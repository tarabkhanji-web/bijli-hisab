package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.domain.tariff.ConsumerCategory
import com.example.domain.tariff.DiscoCompany
import com.example.domain.tariff.TariffSchedule
import com.example.ui.MainUiState
import com.example.ui.components.BijliCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TariffEditorModal
import com.example.ui.components.formatPkr
import com.example.ui.components.rememberAnimatedCounter
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BijliTheme
import com.example.ui.theme.MonoMetricsFontFamily
import com.example.util.PdfReportGenerator
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CalculatorScreen(
    state: MainUiState,
    onOpenZoneSwitcher: () -> Unit,
    onSelectCategory: (ConsumerCategory) -> Unit,
    onUnitsChange: (String) -> Unit,
    onTouSplitChange: (Boolean) -> Unit,
    onPeakUnitsChange: (String) -> Unit,
    onOffPeakUnitsChange: (String) -> Unit,
    onBillingDaysChange: (Int) -> Unit,
    onSaveToHistory: (String) -> Unit,
    onSaveCustomTariff: (TariffSchedule) -> Unit,
    onResetTariff: (DiscoCompany, ConsumerCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val isUrdu = state.preferences.language == AppLanguage.URDU
    val strings = AppStrings.forLanguage(state.preferences.language)
    val form = state.calculatorForm
    val activeDisco = state.scopedDisco
    val activeZone = state.activeZone
    val breakdown = state.calculatorBreakdown
    var showTariffEditor by remember { mutableStateOf(false) }

    val activeSchedule = state.schedules["${activeDisco.code}_${form.category.code}"]
        ?: state.schedules["LESCO_${form.category.code}"]
        ?: state.schedules.values.firstOrNull()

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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = strings.billCalculatorTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = cs.onBackground
                        )
                        Text(
                            text = if (isUrdu)
                                "${activeDisco.code} کے سلیب ریٹس، ٹیکس اور 200 / 400 یونٹ کا موازنہ"
                            else
                                "Transparent ${activeDisco.code} slabs, taxes & 200/400 unit comparison",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    }
                    StatusPill(text = strings.estimateBadge)
                }
            }

            // 1. Scoped Active DISCO Banner & Category Selection Card
            item {
                BijliCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "${activeDisco.code} • ${if (isUrdu) activeZone.provinceUr else activeZone.provinceEn}",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                            Text(
                                text = "${activeDisco.fullNameEn} • ${if (isUrdu) activeZone.citiesUr else activeZone.citiesEn}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenZoneSwitcher)
                                .testTag("calc_switch_zone_button"),
                            color = ext.cyanContainer,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = ext.cyan, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.switchZoneLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ext.cyan)
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        if (isUrdu) "صارف کی قسم (کیٹیگری)" else "Consumer Category",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ConsumerCategory.entries.forEach { cat ->
                            val selected = form.category == cat
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectCategory(cat) }
                                    .testTag("category_chip_${cat.code}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ext.cyanContainer else cs.surfaceVariant,
                                border = BorderStroke(1.dp, if (selected) ext.cyan else cs.outline)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isUrdu) cat.titleUr else cat.titleEn,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) ext.cyan else cs.onSurface
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = form.category.subtitleEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }

            // 2. Consumed Units & Billing Period
            item {
                BijliCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (isUrdu) "استعمال شدہ یونٹس (kWh)" else "Consumed Units (kWh)",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                        if (activeSchedule != null && activeSchedule.peakRatePkr > 0.0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("ToU Peak", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                Spacer(Modifier.width(6.dp))
                                Switch(
                                    checked = form.useTouSplit,
                                    onCheckedChange = onTouSplitChange,
                                    colors = SwitchDefaults.colors(checkedThumbColor = cs.onPrimary, checkedTrackColor = ext.cyan)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    if (!form.useTouSplit) {
                        OutlinedTextField(
                            value = form.unitsText,
                            onValueChange = onUnitsChange,
                            label = { Text(if (isUrdu) "کل یونٹس درج کریں (kWh)" else "Enter Total Units (kWh)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calculator_units_input")
                        )
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = form.peakUnitsText,
                                onValueChange = onPeakUnitsChange,
                                label = { Text(if (isUrdu) "پیک یونٹس" else "Peak Units") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = form.offPeakUnitsText,
                                onValueChange = onOffPeakUnitsChange,
                                label = { Text(if (isUrdu) "آف پیک یونٹس" else "Off-Peak Units") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(100, 200, 300, 400, 500, 700).forEach { preset ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        onTouSplitChange(false)
                                        onUnitsChange(preset.toString())
                                    }
                                    .testTag("unit_preset_$preset"),
                                shape = RoundedCornerShape(50),
                                color = if (form.unitsText == preset.toString()) ext.greenContainer else cs.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (form.unitsText == preset.toString()) ext.green else cs.outline
                                )
                            ) {
                                Text(
                                    text = "$preset u",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (form.unitsText == preset.toString()) ext.green else cs.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (isUrdu) "بل کی مدت (دن)" else "Billing Period",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(28, 30, 31).forEach { d ->
                                FilterChip(
                                    selected = form.billingDays == d,
                                    onClick = { onBillingDaysChange(d) },
                                    label = { Text("${d}d") }
                                )
                            }
                        }
                    }
                }
            }

            // 3. Detailed Estimated Bill Card
            if (breakdown != null) {
                item {
                    val animatedBill = rememberAnimatedCounter(breakdown.totalEstimatedBillPkr.roundToInt(), "calc_bill")
                    BijliCard(highlightBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (isUrdu) "تخمینی قابلِ ادائیگی بل" else "Estimated Payable Bill",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant
                                )
                                Text(
                                    text = formatPkr(animatedBill.toDouble()),
                                    style = MaterialTheme.typography.displayLarge.copy(fontFamily = MonoMetricsFontFamily),
                                    color = ext.cyan
                                )
                                Text(
                                    text = "Avg ${String.format(Locale.US, "PKR %.2f", breakdown.effectiveRatePerUnitPkr)} / unit • ${breakdown.unitsKwh} kWh",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.green
                                )
                            }
                            OutlinedButton(
                                onClick = { showTariffEditor = true },
                                border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.6f)),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_tariff_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = ext.cyan)
                                Spacer(Modifier.width(4.dp))
                                Text(strings.editRates, color = ext.cyan)
                            }
                        }

                        AnimatedVisibility(visible = breakdown.advisoryAlerts.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .padding(top = 10.dp)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ext.amberContainer)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                breakdown.advisoryAlerts.forEach { alert ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = ext.amber, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(alert, style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, tint = ext.cyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (isUrdu) "سلیب کے مطابق تفصیل" else "Slab-by-Slab Breakdown",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        breakdown.slabItems.forEach { slab ->
                            ChargeRow(
                                label = "${slab.label} (${slab.unitsInSlab} u × ${String.format(Locale.US, "%.2f", slab.ratePkr)})",
                                amount = slab.amountPkr
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = cs.outline)
                        Text(
                            if (isUrdu) "ٹیکس، سرچارج اور ایڈجسٹمنٹس" else "Taxes, Surcharges & Adjustments",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        ChargeRow(if (isUrdu) "بجلی لاگت (Energy Charges)" else "Energy Charges Subtotal", breakdown.energyChargesPkr, emphasize = true)
                        ChargeRow(if (isUrdu) "فکسڈ / میٹر چارجز" else "Fixed / Meter Charges", breakdown.fixedChargesPkr)
                        ChargeRow(if (isUrdu) "فیول پرائس ایڈجسٹمنٹ (FPA)" else "Fuel Price Adjustment (FPA)", breakdown.fpaChargesPkr)
                        ChargeRow(if (isUrdu) "سہ ماہی ایڈجسٹمنٹ (QTR)" else "Quarterly Adjustment (QTR)", breakdown.qtrChargesPkr)
                        ChargeRow(if (isUrdu) "ایف سی سرچارج" else "FC Surcharge", breakdown.fcSurchargePkr)
                        ChargeRow(if (isUrdu) "الیکٹرسٹی ڈیوٹی" else "Electricity Duty", breakdown.electricityDutyPkr)
                        ChargeRow(if (isUrdu) "جنرل سیلز ٹیکس (GST)" else "General Sales Tax (GST)", breakdown.gstPkr)
                        ChargeRow(if (isUrdu) "پی ٹی وی فیس" else "PTV Fee", breakdown.ptvFeePkr)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = cs.outline)
                        ChargeRow(
                            if (isUrdu) "مقررہ تاریخ کے بعد (LP سرچارج)" else "After Due Date (Est. +LP Surcharge)",
                            breakdown.totalAfterDueDatePkr,
                            emphasize = true
                        )

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Source: ${breakdown.tariffSource} • Effective: ${breakdown.effectiveDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )

                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    PdfReportGenerator.shareBillBreakdownPdf(
                                        context = context,
                                        meterLabel = state.activeMeter?.label ?: "Custom Calculation",
                                        referenceNumber = state.activeMeter?.referenceNumber.orEmpty(),
                                        breakdown = breakdown
                                    )
                                },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("export_pdf_button")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isUrdu) "پی ڈی ایف" else "Export PDF")
                            }
                            Button(
                                onClick = { onSaveToHistory("${breakdown.disco.code} ${breakdown.unitsKwh}u") },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.green, contentColor = cs.onSecondary),
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("save_bill_button")
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isUrdu) "بل محفوظ کریں" else "Save Bill", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 4. 200 vs 400 Unit Comparison Table (Protected vs Non-Protected)
            item {
                BijliCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, tint = ext.green, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isUrdu) "200 بمقابلہ 400 یونٹ موازنہ (${activeDisco.code})"
                            else "200 vs 400 Unit Slab Comparison (${activeDisco.code})",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                    }
                    Text(
                        text = if (isUrdu)
                            "کسی بھی قطار پر ٹیپ کر کے یونٹس آزمائیں۔ پروٹیکٹڈ بمقابلہ نان پروٹیکٹڈ فرق دیکھیں۔"
                        else
                            "Tap any row to test those units. Highlights Protected vs Non-Protected impact.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(if (isUrdu) "یونٹ" else "Units", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(0.7f))
                        Text(if (isUrdu) "پروٹیکٹڈ" else "Protected", style = MaterialTheme.typography.labelSmall, color = ext.green, modifier = Modifier.weight(1f))
                        Text(if (isUrdu) "نان پروٹ." else "Non-Prot.", style = MaterialTheme.typography.labelSmall, color = ext.cyan, modifier = Modifier.weight(1f))
                        Text(if (isUrdu) "فرق" else "Diff", style = MaterialTheme.typography.labelSmall, color = ext.amber, modifier = Modifier.weight(0.9f))
                    }
                    state.unitComparisons.forEach { row ->
                        val isHighlight = row.units == 200 || row.units == 400
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onTouSplitChange(false)
                                    onUnitsChange(row.units.toString())
                                },
                            color = if (isHighlight) ext.cyanContainer else cs.surfaceVariant,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${row.units}u",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoMetricsFontFamily),
                                    color = cs.onSurface,
                                    modifier = Modifier.weight(0.7f)
                                )
                                Text(
                                    formatPkr(row.protectedBillPkr).removePrefix("PKR "),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoMetricsFontFamily),
                                    color = ext.green,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    formatPkr(row.nonProtectedBillPkr).removePrefix("PKR "),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoMetricsFontFamily),
                                    color = ext.cyan,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "+${formatPkr(row.differencePkr).removePrefix("PKR ")}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoMetricsFontFamily),
                                    color = ext.amber,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showTariffEditor && activeSchedule != null) {
        TariffEditorModal(
            schedule = activeSchedule.copy(disco = activeDisco),
            onDismiss = { showTariffEditor = false },
            onSave = onSaveCustomTariff,
            onReset = { onResetTariff(activeDisco, form.category) }
        )
    }
}

@Composable
private fun ChargeRow(label: String, amount: Double, emphasize: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (emphasize) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (emphasize) cs.onSurface else cs.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = formatPkr(amount),
            style = (if (emphasize) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
                .copy(fontFamily = MonoMetricsFontFamily),
            color = if (emphasize) ext.cyan else cs.onSurface
        )
    }
}

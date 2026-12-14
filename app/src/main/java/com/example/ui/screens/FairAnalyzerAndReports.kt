package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.BillHistoryEntity
import com.example.data.local.BillSourceType
import com.example.domain.fairness.FairBillAnalysisReport
import com.example.domain.fairness.FairnessStatus
import com.example.ui.MainUiState
import com.example.ui.components.BijliCard
import com.example.ui.components.ChartDataPoint
import com.example.ui.components.InteractiveConsumptionChart
import com.example.ui.components.ReadAloudButton
import com.example.ui.components.StatusPill
import com.example.ui.components.formatPkr
import com.example.ui.components.sourceDisplayLabel
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BijliTheme
import com.example.ui.theme.MonoMetricsFontFamily
import com.example.util.PdfReportGenerator
import com.example.util.rememberVoiceReadAloud
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun FairAnalyzerSubScreen(
    state: MainUiState,
    preselectedBillId: Long?,
    onAnalyzeBill: (BillHistoryEntity, Int?, Int?) -> FairBillAnalysisReport
) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val isUrdu = state.preferences.language == AppLanguage.URDU
    val strings = AppStrings.forLanguage(state.preferences.language)
    val voiceController = rememberVoiceReadAloud()

    val bills = state.bills
    var selectedBillIdx by remember(bills, preselectedBillId) {
        val idx = preselectedBillId?.let { id -> bills.indexOfFirst { it.id == id } } ?: 0
        mutableIntStateOf(idx.coerceAtLeast(0))
    }
    var customMeterUnitsText by remember { mutableStateOf("") }
    var customBillingDaysText by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BijliCard(highlightBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Balance, contentDescription = null, tint = ext.cyan)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isUrdu) "بل کی درستگی کا تجزیہ (Fair Analyzer)" else "Fair Bill Analyzer",
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.onSurface
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isUrdu)
                        "بل کے یونٹس اور رقم کا آپ کے میٹر لاگ اور منظور شدہ ٹیرف شیڈول سے موازنہ کرتا ہے تاکہ ممکنہ فرق غیر جانبداری سے سامنے آ سکے۔"
                    else
                        "Compares a bill's units and amount against your meter readings and configured tariff schedule to highlight potential discrepancies neutrally.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )

                if (bills.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (isUrdu) "بل ریکارڈ منتخب کریں" else "Select Bill Record",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        bills.forEachIndexed { idx, b ->
                            FilterChip(
                                selected = selectedBillIdx == idx,
                                onClick = { selectedBillIdx = idx },
                                label = { Text("${b.billingMonthLabel} (${b.unitsKwh}u)") }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customMeterUnitsText,
                            onValueChange = { customMeterUnitsText = it.filter { c -> c.isDigit() } },
                            label = { Text(if (isUrdu) "آپ کے میٹر کے یونٹس (اختیاری)" else "Your Meter Units (Optional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = customBillingDaysText,
                            onValueChange = { customBillingDaysText = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text(if (isUrdu) "دن (30)" else "Days (30)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                }
            }
        }

        if (bills.isEmpty()) {
            item {
                BijliCard {
                    Text(
                        text = if (isUrdu)
                            "کوئی بل ریکارڈ موجود نہیں۔ جانچ کے لیے بل اسکینر سے تصویر/PDF اپ لوڈ کریں یا حساب محفوظ کریں۔"
                        else
                            "No bill records found. Upload a bill PDF/photo or save a calculation to run the Fair Bill Analyzer.",
                        color = cs.onSurfaceVariant
                    )
                }
            }
        } else {
            val bill = bills.getOrElse(selectedBillIdx) { bills.first() }
            val report = onAnalyzeBill(
                bill,
                customMeterUnitsText.toIntOrNull(),
                customBillingDaysText.toIntOrNull()
            )
            item {
                val (badgeLabel, badgeColor, badgeBg) = when (report.status) {
                    FairnessStatus.CONSISTENT -> Triple(
                        if (isUrdu) "ریڈنگ اور ٹیرف کے مطابق درست" else "Consistent with Readings & Tariff",
                        ext.green,
                        ext.greenContainer
                    )
                    FairnessStatus.POTENTIAL_DISCREPANCY -> Triple(
                        if (isUrdu) "ممکنہ فرق پایا گیا" else "Potential Discrepancy Detected",
                        ext.amber,
                        ext.amberContainer
                    )
                    FairnessStatus.INSUFFICIENT_METER_DATA -> Triple(
                        if (isUrdu) "صرف ٹیرف جانچ (میٹر ریڈنگ شامل کریں)" else "Tariff Check Only (Add Meter Logs)",
                        ext.cyan,
                        ext.cyanContainer
                    )
                }

                val summarySpeech = if (isUrdu) {
                    "$badgeLabel۔ بل کے یونٹس ${report.billUnitsKwh} اور تخمینی رقم ${report.expectedTotalPkr.roundToInt()} روپے، جبکہ بل کی رقم ${report.billedTotalPkr.roundToInt()} روپے ہے۔"
                } else {
                    "$badgeLabel. Billed ${report.billUnitsKwh} units totaling ${report.billedTotalPkr.roundToInt()} rupees versus estimated ${report.expectedTotalPkr.roundToInt()} rupees."
                }

                BijliCard(highlightBorder = report.status == FairnessStatus.POTENTIAL_DISCREPANCY) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (report.status == FairnessStatus.CONSISTENT) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = badgeColor
                            )
                            Spacer(Modifier.width(8.dp))
                            StatusPill(badgeLabel, containerColor = badgeBg, contentColor = badgeColor)
                        }
                        ReadAloudButton(
                            isSpeaking = voiceController.isSpeaking && voiceController.activeTag == "fair_analyzer",
                            listenLabel = strings.listenAloud,
                            stopLabel = strings.stopAloud,
                            onClick = { voiceController.speakOrStop("fair_analyzer", summarySpeech, isUrdu) }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    CompareMetricRow(
                        if (isUrdu) "بل یونٹس / میٹر لاگ" else "Billed Units vs Meter Log",
                        "${report.billUnitsKwh} u",
                        report.meterLoggedUnitsKwh?.let { "$it u" } ?: if (isUrdu) "درج نہیں" else "Not logged"
                    )
                    CompareMetricRow(
                        if (isUrdu) "بجلی چارجز (بل / تخمینہ)" else "Energy Charges (Billed vs Est.)",
                        formatPkr(report.billedEnergyPkr),
                        formatPkr(report.expectedEnergyPkr)
                    )
                    CompareMetricRow(
                        if (isUrdu) "ٹیکس اور ایڈجسٹمنٹ" else "Taxes & Adj. (Billed vs Est.)",
                        formatPkr(report.billedTaxesAndAdjPkr),
                        formatPkr(report.expectedTaxesAndAdjPkr)
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = cs.outline)
                    CompareMetricRow(
                        if (isUrdu) "کل قابلِ ادائیگی (بل / تخمینہ)" else "Total Payable (Billed vs Est.)",
                        formatPkr(report.billedTotalPkr),
                        formatPkr(report.expectedTotalPkr),
                        bold = true
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${if (isUrdu) "فرق:" else "Difference:"} ${if (report.totalDifferencePkr >= 0) "+" else ""}${formatPkr(report.totalDifferencePkr)} (${String.format(Locale.US, "%+.1f", report.differencePercent)}%)",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoMetricsFontFamily),
                        color = if (abs(report.differencePercent) > 10.0) ext.amber else ext.green
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (isUrdu) "ممکنہ وجوہات" else "Possible Explanations",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface
                    )
                    report.potentialReasons.forEach { reason ->
                        Text("• $reason", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 3.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ReportsAndHistorySubScreen(
    state: MainUiState,
    onSelectBillForDetail: (BillHistoryEntity) -> Unit,
    onDeleteBill: (Long) -> Unit,
    onLoadInCalculator: (String, Int) -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val isUrdu = state.preferences.language == AppLanguage.URDU

    var selectedYear by remember { mutableStateOf<Int?>(null) } // null = All (2023-2026)
    var visibleBillCount by remember(selectedYear) { mutableIntStateOf(12) }
    val availableYears = remember(state.bills) {
        (listOf(2026, 2025, 2024, 2023) + state.bills.map { it.billingYear }).distinct().sortedDescending()
    }
    val filteredBills = remember(state.bills, selectedYear) {
        if (selectedYear == null) state.bills else state.bills.filter { it.billingYear == selectedYear }
    }
    val pagedBills = remember(filteredBills, visibleBillCount) {
        filteredBills.take(visibleBillCount)
    }

    val yearlySummary = remember(state.bills) {
        state.bills.groupBy { it.billingYear }.map { (yr, list) ->
            Triple(yr, list.sumOf { it.unitsKwh }, list.sumOf { it.totalAmountPkr })
        }.sortedByDescending { it.first }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ext.cyanContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = ext.cyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isUrdu)
                            "یہ مقامی محفوظ شدہ ریکارڈ ہے (${state.bills.size} بل)۔ ڈسکو کمپنیاں 3 سے 4 سال کا عوامی API فراہم نہیں کرتیں؛ اپنا مکمل ریکارڈ بنانے کے لیے پرانے بل کی تصویر یا PDF اسکین کریں۔"
                        else
                            "Showing locally stored records (${state.bills.size} bills). DISCOs do not expose 3–4 year public APIs; upload past bill PDFs/images in AI Scanner to build your multi-year archive.",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurface
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedYear == null,
                    onClick = { selectedYear = null },
                    label = { Text(if (isUrdu) "تمام سال" else "All Years") }
                )
                availableYears.forEach { yr ->
                    FilterChip(
                        selected = selectedYear == yr,
                        onClick = { selectedYear = yr },
                        label = { Text(yr.toString()) }
                    )
                }
            }
        }

        if (filteredBills.isNotEmpty()) {
            item {
                val points = filteredBills.reversed().map {
                    ChartDataPoint(
                        label = it.billingMonthLabel.take(8),
                        units = it.unitsKwh,
                        isDemo = it.isDemoData
                    )
                }
                val totalEnergy = filteredBills.sumOf { it.energyChargesPkr }
                val totalTaxes = filteredBills.sumOf { it.taxesAndAdjustmentsPkr }
                val sumAll = (totalEnergy + totalTaxes).coerceAtLeast(1.0)
                val energyRatio = (totalEnergy / sumAll).toFloat().coerceIn(0f, 1f)
                val barEnergyColor = ext.cyan
                val barTaxColor = ext.amber

                BijliCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.BarChart, contentDescription = null, tint = ext.cyan)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isUrdu) "ماہانہ رپورٹس اور ٹیکس تقسیم" else "Monthly Reports & Tax Split",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                        }
                        IconButton(onClick = {
                            val bd = state.currentEstimatedBreakdown ?: state.calculatorBreakdown
                            if (bd != null) {
                                PdfReportGenerator.shareBillBreakdownPdf(
                                    context = context,
                                    meterLabel = state.activeMeter?.label ?: "Archive Report",
                                    referenceNumber = state.activeMeter?.referenceNumber.orEmpty(),
                                    breakdown = bd
                                )
                            }
                        }) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export PDF Report", tint = ext.green)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    InteractiveConsumptionChart(points = points)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (isUrdu) "بجلی چارجز بمقابلہ ٹیکس اور ایڈجسٹمنٹ" else "Energy vs Taxes & Adjustments Split",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Canvas(modifier = Modifier.fillMaxWidth().height(18.dp)) {
                        val energyW = size.width * energyRatio
                        drawRoundRect(
                            color = barEnergyColor,
                            topLeft = Offset.Zero,
                            size = Size(energyW, size.height),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        drawRoundRect(
                            color = barTaxColor,
                            topLeft = Offset(energyW + 4f, 0f),
                            size = Size((size.width - energyW - 4f).coerceAtLeast(0f), size.height),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${if (isUrdu) "بجلی:" else "Energy:"} ${formatPkr(totalEnergy)}", style = MaterialTheme.typography.labelSmall, color = ext.cyan)
                        Text("${if (isUrdu) "ٹیکس/ایڈجسٹ:" else "Taxes/Adj:"} ${formatPkr(totalTaxes)}", style = MaterialTheme.typography.labelSmall, color = ext.amber)
                    }
                }
            }
        }

        if (yearlySummary.isNotEmpty()) {
            item {
                BijliCard {
                    Text(if (isUrdu) "سالانہ موازنہ اور اوسط" else "Yearly Comparison & Averages", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    Spacer(Modifier.height(8.dp))
                    yearlySummary.forEach { (yr, units, total) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("$yr", style = MaterialTheme.typography.titleMedium, color = ext.cyan)
                            Text(
                                "$units kWh • ${formatPkr(total)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoMetricsFontFamily),
                                color = cs.onSurface
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = cs.outline)
                    Text(
                        text = if (isUrdu)
                            "یومیہ اوسط: ${String.format(Locale.US, "%.1f", state.dailyAverageUnits)} kWh/دن  •  اگلا 30 دن تخمینہ: ${formatPkr(state.predicted30DayBreakdown?.totalEstimatedBillPkr ?: 0.0)}"
                        else
                            "Current Avg Daily: ${String.format(Locale.US, "%.1f", state.dailyAverageUnits)} kWh/d  •  Next 30d Est.: ${formatPkr(state.predicted30DayBreakdown?.totalEstimatedBillPkr ?: 0.0)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.green
                    )
                }
            }
        }

        if (filteredBills.isEmpty()) {
            item {
                BijliCard {
                    Text(
                        text = if (isUrdu)
                            "${selectedYear ?: "آپ کے ریکارڈ"} کے لیے کوئی بل محفوظ نہیں۔ بل کی تصویر یا PDF اپ لوڈ کریں۔"
                        else
                            "No bill records saved for ${selectedYear ?: "your archive"}. Upload a bill PDF or photo to add records.",
                        color = cs.onSurfaceVariant
                    )
                }
            }
        } else {
            items(pagedBills, key = { it.id }) { bill ->
                BijliCard(
                    onClick = { onSelectBillForDetail(bill) },
                    modifier = Modifier.testTag("bill_history_card_${bill.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(bill.billingMonthLabel, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                StatusPill(
                                    text = sourceDisplayLabel(bill.sourceType, isUrdu),
                                    containerColor = if (bill.sourceType == BillSourceType.OFFICIAL_PORTAL) ext.greenContainer else ext.cyanContainer,
                                    contentColor = if (bill.sourceType == BillSourceType.OFFICIAL_PORTAL) ext.green else ext.cyan
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${bill.discoCode} • ${bill.unitsKwh} kWh • ${formatPkr(bill.totalAmountPkr)} • ${bill.paidStatus}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoMetricsFontFamily),
                                color = ext.cyan
                            )
                            Text(
                                if (isUrdu) "مکمل 15 خانوں کی تفصیل اور جانچ کے لیے ٹیپ کریں" else "Tap for complete 15-field breakdown & fairness check",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onLoadInCalculator(bill.discoCode, bill.unitsKwh) }) {
                            Icon(Icons.Rounded.Calculate, contentDescription = "Open in calculator", tint = ext.cyan)
                        }
                        IconButton(onClick = { onDeleteBill(bill.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bill", tint = ext.coral)
                        }
                    }
                }
            }
            if (filteredBills.size > pagedBills.size) {
                item {
                    val remaining = filteredBills.size - pagedBills.size
                    OutlinedButton(
                        onClick = { visibleBillCount += 12 },
                        modifier = Modifier.fillMaxWidth().testTag("load_more_bills_button")
                    ) {
                        Text(
                            if (isUrdu) "مزید بل دیکھیں ($remaining باقی)" else "Load More Bills ($remaining remaining)"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareMetricRow(label: String, left: String, right: String, bold: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.weight(1.2f))
        Text(
            "$left / $right",
            style = (if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
                .copy(fontFamily = MonoMetricsFontFamily),
            color = if (bold) ext.cyan else cs.onSurface
        )
    }
}

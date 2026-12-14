package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BillHistoryEntity
import com.example.data.local.BillPaidStatus
import com.example.data.local.BillSourceType
import com.example.ui.theme.BijliTheme
import com.example.ui.theme.MonoMetricsFontFamily

fun sourceDisplayLabel(sourceType: String, isUrdu: Boolean = false): String = when (sourceType) {
    BillSourceType.OFFICIAL_PORTAL -> if (isUrdu) "سرکاری ڈسکو پورٹل" else "Official DISCO Source"
    BillSourceType.USER_UPLOADED_PDF -> if (isUrdu) "اپلوڈ شدہ PDF" else "User-Uploaded PDF"
    BillSourceType.USER_UPLOADED_IMAGE -> if (isUrdu) "اپلوڈ شدہ تصویر" else "User-Uploaded Image"
    BillSourceType.DEMO_SAMPLE -> if (isUrdu) "ڈیمو نمونہ" else "Demo Sample"
    else -> if (isUrdu) "تخمینی حساب" else "Calculated Estimate"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillBreakdownSheet(
    bill: BillHistoryEntity,
    isUrdu: Boolean = false,
    onDismiss: () -> Unit,
    onTogglePaid: () -> Unit,
    onAnalyzeFairness: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        contentColor = cs.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = ext.cyan)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("${bill.discoCode} • ${bill.billingMonthLabel}", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                        Text(
                            text = "${sourceDisplayLabel(bill.sourceType, isUrdu)} • ${if (isUrdu) "محفوظ:" else "Saved"} ${formatDateFull(bill.retrievedAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = if (isUrdu) "بند کریں" else "Close", tint = cs.onSurfaceVariant)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(
                    text = sourceDisplayLabel(bill.sourceType, isUrdu),
                    containerColor = if (bill.sourceType == BillSourceType.OFFICIAL_PORTAL) ext.greenContainer else ext.cyanContainer,
                    contentColor = if (bill.sourceType == BillSourceType.OFFICIAL_PORTAL) ext.green else ext.cyan
                )
                val paidColor = when (bill.paidStatus) {
                    BillPaidStatus.PAID -> ext.green
                    BillPaidStatus.UNPAID -> ext.coral
                    else -> ext.amber
                }
                val paidBg = when (bill.paidStatus) {
                    BillPaidStatus.PAID -> ext.greenContainer
                    BillPaidStatus.UNPAID -> ext.coralContainer
                    else -> ext.amberContainer
                }
                val paidText = when (bill.paidStatus) {
                    BillPaidStatus.PAID -> if (isUrdu) "ادائیگی شدہ" else "PAID"
                    BillPaidStatus.UNPAID -> if (isUrdu) "واجب الادا" else "UNPAID"
                    else -> if (isUrdu) "نامعلوم" else "UNKNOWN"
                }
                StatusPill(
                    text = if (isUrdu) "حالت: $paidText" else "Status: $paidText",
                    containerColor = paidBg,
                    contentColor = paidColor
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceVariant,
                border = BorderStroke(1.dp, cs.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        if (isUrdu) "بل کی دستیاب تفصیلات" else "Available Bill Fields",
                        style = MaterialTheme.typography.titleMedium,
                        color = ext.cyan
                    )
                    HorizontalDivider(color = cs.outline)

                    bill.previousReadingKwh?.let {
                        BreakdownRow(if (isUrdu) "1. پچھلی میٹر ریڈنگ" else "1. Previous Meter Reading", "$it kWh")
                    }
                    bill.currentReadingKwh?.let {
                        BreakdownRow(if (isUrdu) "2. موجودہ میٹر ریڈنگ" else "2. Current Meter Reading", "$it kWh")
                    }
                    BreakdownRow(if (isUrdu) "3. کل استعمال شدہ یونٹس" else "3. Total Units Consumed", "${bill.unitsKwh} kWh")
                    bill.billingDays?.let {
                        BreakdownRow(
                            if (isUrdu) "4. بلنگ کے دن" else "4. Billing Days",
                            if (isUrdu) "$it دن" else "$it days"
                        )
                    }
                    bill.tariffSlabLabel?.let {
                        BreakdownRow(if (isUrdu) "5. لاگو ٹیرف سلیب" else "5. Applicable Tariff Slab", it)
                    }
                    BreakdownRow(if (isUrdu) "6. بجلی چارجز (Energy)" else "6. Energy Charges", formatPkr(bill.energyChargesPkr))
                    bill.fixedChargesPkr?.let { BreakdownRow(if (isUrdu) "7. فکسڈ چارجز" else "7. Fixed Charges", formatPkr(it)) }
                    bill.gstPkr?.let { BreakdownRow(if (isUrdu) "8. جی ایس ٹی (GST)" else "8. GST", formatPkr(it)) }
                    bill.electricityDutyPkr?.let { BreakdownRow(if (isUrdu) "9. الیکٹریسٹی ڈیوٹی" else "9. Electricity Duty", formatPkr(it)) }
                    bill.fpaPkr?.let { BreakdownRow(if (isUrdu) "10. فیول ایڈجسٹمنٹ (FPA)" else "10. Fuel Price Adjustment (FPA)", formatPkr(it)) }
                    bill.qtrPkr?.let { BreakdownRow(if (isUrdu) "11. سہ ماہی ایڈجسٹمنٹ (QTR)" else "11. Quarterly Adjustment (QTR)", formatPkr(it)) }
                    bill.ptvAndSurchargesPkr?.let { BreakdownRow(if (isUrdu) "12. پی ٹی وی فیس و سرچارج" else "12. PTV Fee & Surcharges", formatPkr(it)) }
                    bill.arrearsOrCreditsPkr?.let { BreakdownRow(if (isUrdu) "13. بقایا جات / کریڈٹ" else "13. Arrears / Credits", formatPkr(it)) }
                    bill.latePaymentSurchargePkr?.let { BreakdownRow(if (isUrdu) "14. تاخیر سرچارج" else "14. Late Payment Surcharge", formatPkr(it)) }
                    if (bill.dueDateLabel.isNotBlank()) {
                        BreakdownRow(if (isUrdu) "آخری تاریخ" else "Due Date", bill.dueDateLabel)
                    }
                    HorizontalDivider(color = cs.outline)
                    BreakdownRow(if (isUrdu) "15. کل قابلِ ادائیگی رقم" else "15. Total Amount Payable", formatPkr(bill.totalAmountPkr), highlight = true)
                }
            }

            Text(
                text = if (isUrdu)
                    "صرف اس ریکارڈ سے حاصل شدہ یا حساب شدہ خانے دکھائے جا رہے ہیں۔ کاغذی بل کے غائب خانے قیاس سے نہیں بھرے جاتے۔"
                else
                    "Only fields explicitly extracted or calculated for this record are shown. Missing optional fields from paper/PDF scans are omitted rather than guessed.",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onTogglePaid,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Text(
                        if (bill.paidStatus == BillPaidStatus.PAID) {
                            if (isUrdu) "غیر ادا شدہ کریں" else "Mark Unpaid"
                        } else {
                            if (isUrdu) "ادائیگی شدہ کریں" else "Mark Paid"
                        }
                    )
                }
                Button(
                    onClick = onAnalyzeFairness,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    modifier = Modifier.weight(1.2f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Balance, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isUrdu) "بل کی جانچ" else "Fair Bill Analyzer", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BreakdownRow(label: String, value: String, highlight: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (highlight) cs.onSurface else cs.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = (if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
                .copy(fontFamily = MonoMetricsFontFamily),
            color = if (highlight) ext.green else cs.onSurface
        )
    }
}

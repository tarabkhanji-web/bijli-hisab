package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ai.AiPredictionReport
import com.example.ai.ScannedBillResult
import com.example.data.local.AppLanguage
import com.example.data.local.BillHistoryEntity
import com.example.data.local.BillPaidStatus
import com.example.data.local.BillSourceType
import com.example.domain.fairness.FairBillAnalysisReport
import com.example.ui.AiTaskState
import com.example.ui.ChatMessage
import com.example.ui.MainUiState
import com.example.ui.components.BijliCard
import com.example.ui.components.BillBreakdownSheet
import com.example.ui.components.ReadAloudButton
import com.example.ui.components.StatusPill
import com.example.ui.components.formatPkr
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BijliTheme
import com.example.ui.theme.MonoMetricsFontFamily
import com.example.ui.theme.UrduScriptFontFamily
import com.example.util.rememberVoiceReadAloud
import java.util.Locale

enum class InsightsTab(val titleEn: String, val titleUr: String) {
    SCANNER("AI Scanner", "بل اسکینر"),
    FAIR_ANALYZER("Fair Analyzer", "بل جانچ"),
    REPORTS("Reports & History", "رپورٹس اور ریکارڈ"),
    FORECAST("Forecast", "پیش گوئی"),
    ASSISTANT("Voice & AI Chat", "وائس اور اسسٹنٹ")
}

@Composable
fun InsightsScreen(
    state: MainUiState,
    initialTab: InsightsTab,
    scanState: AiTaskState<ScannedBillResult>,
    predictionState: AiTaskState<AiPredictionReport>,
    chatMessages: List<ChatMessage>,
    isChatSending: Boolean,
    chatError: String?,
    onScanBitmap: (Bitmap, String) -> Unit,
    onScanPdfUri: (Uri) -> Unit,
    onClearScan: () -> Unit,
    onSaveVerifiedScannedBill: (ScannedBillResult, String, String, String, Int, Int, Double, String, String) -> Unit,
    onLoadInCalculator: (String, Int) -> Unit,
    onRunAiPrediction: () -> Unit,
    onSendAssistantMessage: (String) -> Unit,
    onDeleteBill: (Long) -> Unit,
    onToggleBillPaid: (BillHistoryEntity) -> Unit,
    onAnalyzeBillFairness: (BillHistoryEntity, Int?, Int?) -> FairBillAnalysisReport,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isUrdu = state.preferences.language == AppLanguage.URDU
    val strings = AppStrings.forLanguage(state.preferences.language)
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var detailBill by remember { mutableStateOf<BillHistoryEntity?>(null) }
    var fairnessBillId by remember { mutableStateOf<Long?>(null) }

    BackHandler(enabled = selectedTab != initialTab) {
        selectedTab = initialTab
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(strings.insightsTitle, style = MaterialTheme.typography.headlineMedium, color = cs.onBackground)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InsightsTab.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(if (isUrdu) tab.titleUr else tab.titleEn) },
                            modifier = Modifier.testTag("insights_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            when (selectedTab) {
                InsightsTab.SCANNER -> BillScannerSubScreen(
                    isUrdu = isUrdu,
                    scanState = scanState,
                    onScanBitmap = onScanBitmap,
                    onScanPdfUri = onScanPdfUri,
                    onClearScan = onClearScan,
                    onSaveVerifiedScannedBill = onSaveVerifiedScannedBill,
                    onLoadInCalculator = onLoadInCalculator
                )
                InsightsTab.FAIR_ANALYZER -> FairAnalyzerSubScreen(
                    state = state,
                    preselectedBillId = fairnessBillId,
                    onAnalyzeBill = onAnalyzeBillFairness
                )
                InsightsTab.REPORTS -> ReportsAndHistorySubScreen(
                    state = state,
                    onSelectBillForDetail = { detailBill = it },
                    onDeleteBill = onDeleteBill,
                    onLoadInCalculator = onLoadInCalculator
                )
                InsightsTab.FORECAST -> PredictionAdvisorSubScreen(
                    state = state,
                    predictionState = predictionState,
                    onRunAiPrediction = onRunAiPrediction
                )
                InsightsTab.ASSISTANT -> AssistantSubScreen(
                    isUrdu = isUrdu,
                    listenLabel = strings.listenAloud,
                    stopLabel = strings.stopAloud,
                    messages = chatMessages,
                    isSending = isChatSending,
                    chatError = chatError,
                    onSendMessage = onSendAssistantMessage
                )
            }
        }
    }

    detailBill?.let { bill ->
        val latest = state.bills.firstOrNull { it.id == bill.id } ?: bill
        BillBreakdownSheet(
            bill = latest,
            isUrdu = isUrdu,
            onDismiss = { detailBill = null },
            onTogglePaid = { onToggleBillPaid(latest) },
            onAnalyzeFairness = {
                fairnessBillId = latest.id
                detailBill = null
                selectedTab = InsightsTab.FAIR_ANALYZER
            }
        )
    }
}

@Composable
private fun BillScannerSubScreen(
    isUrdu: Boolean,
    scanState: AiTaskState<ScannedBillResult>,
    onScanBitmap: (Bitmap, String) -> Unit,
    onScanPdfUri: (Uri) -> Unit,
    onClearScan: () -> Unit,
    onSaveVerifiedScannedBill: (ScannedBillResult, String, String, String, Int, Int, Double, String, String) -> Unit,
    onLoadInCalculator: (String, Int) -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                @Suppress("DEPRECATION")
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                previewBitmap = bmp
                onScanBitmap(bmp, BillSourceType.USER_UPLOADED_IMAGE)
            }
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            previewBitmap = null
            onScanPdfUri(uri)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BijliCard(highlightBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DocumentScanner, contentDescription = null, tint = ext.cyan, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isUrdu) "اسمارٹ بل اسکینر (تصویر اور PDF)" else "AI Bill Scanner (Photo & PDF)",
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.onSurface
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isUrdu)
                        "اپنے بجلی کے بل کی تصویر یا سرکاری PDF اپ لوڈ کریں۔ جیمنائی وژن ریڈنگز، FPA، QTR، GST اور بقایا جات خودکار نکال کر تصدیق کے لیے دکھائے گا۔"
                    else
                        "Upload a photo or official PDF of your electricity bill. Gemini Vision extracts visible fields (readings, FPA, QTR, GST, arrears) for verification.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.cyan, contentColor = cs.onPrimary),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("pick_bill_image_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isUrdu) "تصویر" else "Photo", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("pick_bill_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isUrdu) "PDF اپ لوڈ" else "Upload PDF")
                    }
                }
            }
        }

        if (previewBitmap != null) {
            item {
                Image(
                    bitmap = previewBitmap!!.asImageBitmap(),
                    contentDescription = "Selected bill preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }
        }

        when (scanState) {
            AiTaskState.Idle -> Unit
            AiTaskState.Loading -> item {
                BijliCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = ext.cyan, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            if (isUrdu) "بل کی تفصیلات پڑھی جا رہی ہیں..." else "Extracting bill breakdown fields with Gemini AI...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.onSurface
                        )
                    }
                }
            }
            is AiTaskState.Error -> item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.coralContainer,
                    border = BorderStroke(1.dp, ext.coral.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ext.coral)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isUrdu) "اسکین میں خرابی" else "Scan Error", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(scanState.message, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = onClearScan) { Text(if (isUrdu) "بند کریں" else "Dismiss") }
                    }
                }
            }
            is AiTaskState.Success -> item {
                val res = scanState.data
                var disco by remember(res) { mutableStateOf(res.discoCode) }
                var refNo by remember(res) { mutableStateOf(res.referenceNumber) }
                var month by remember(res) { mutableStateOf(res.billingMonth) }
                var year by remember(res) { mutableStateOf(res.billingYear.toString()) }
                var units by remember(res) { mutableStateOf(res.unitsConsumed.toString()) }
                var total by remember(res) { mutableStateOf(res.totalPayablePkr.toInt().toString()) }
                var dueDate by remember(res) { mutableStateOf(res.dueDate) }
                var paidStatus by remember(res) { mutableStateOf(BillPaidStatus.UNPAID) }

                BijliCard(highlightBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ext.green)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isUrdu) "نکالی گئی تفصیلات کی تصدیق کریں" else "Verify Extracted Bill Data",
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.green
                        )
                    }
                    Text(res.confidenceNote, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = disco, onValueChange = { disco = it }, label = { Text("DISCO") }, modifier = Modifier.weight(0.9f))
                        OutlinedTextField(value = month, onValueChange = { month = it }, label = { Text(if (isUrdu) "مہینہ" else "Month") }, modifier = Modifier.weight(1.1f))
                        OutlinedTextField(
                            value = year,
                            onValueChange = { year = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text(if (isUrdu) "سال" else "Year") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = refNo, onValueChange = { refNo = it }, label = { Text(if (isUrdu) "ریفرنس نمبر" else "Reference Number") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = units,
                            onValueChange = { units = it.filter { c -> c.isDigit() } },
                            label = { Text(if (isUrdu) "یونٹس (kWh)" else "Units (kWh)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = total,
                            onValueChange = { total = it.filter { c -> c.isDigit() } },
                            label = { Text(if (isUrdu) "کل رقم PKR" else "Total PKR") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text(if (isUrdu) "آخری تاریخ" else "Due Date") }, modifier = Modifier.fillMaxWidth())

                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(BillPaidStatus.PAID, BillPaidStatus.UNPAID, BillPaidStatus.UNKNOWN).forEach { st ->
                            FilterChip(
                                selected = paidStatus == st,
                                onClick = { paidStatus = st },
                                label = { Text(st) }
                            )
                        }
                    }

                    val extras = listOfNotNull(
                        res.energyChargesPkr?.let { "Energy: ${formatPkr(it)}" },
                        res.gstAmountPkr?.let { "GST: ${formatPkr(it)}" },
                        res.fpaAmountPkr?.let { "FPA: ${formatPkr(it)}" },
                        res.qtrAmountPkr?.let { "QTR: ${formatPkr(it)}" },
                        res.electricityDutyPkr?.let { "Duty: ${formatPkr(it)}" }
                    )
                    if (extras.isNotEmpty()) {
                        Text(
                            text = "${if (isUrdu) "تفصیلات:" else "Detected Breakdown:"} ${extras.joinToString(" • ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.cyan,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { onLoadInCalculator(disco, units.toIntOrNull() ?: 0) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isUrdu) "حساب جانچیں" else "Verify Calc")
                        }
                        Button(
                            onClick = {
                                onSaveVerifiedScannedBill(
                                    res,
                                    disco,
                                    refNo,
                                    month,
                                    year.toIntOrNull() ?: 2026,
                                    units.toIntOrNull() ?: 0,
                                    total.toDoubleOrNull() ?: 0.0,
                                    dueDate,
                                    paidStatus
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.green, contentColor = cs.onSecondary),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Text(if (isUrdu) "ریکارڈ محفوظ" else "Save to History", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PredictionAdvisorSubScreen(
    state: MainUiState,
    predictionState: AiTaskState<AiPredictionReport>,
    onRunAiPrediction: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val isUrdu = state.preferences.language == AppLanguage.URDU

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BijliCard(highlightBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isUrdu) "30 دن کے متوقع بل کی پیش گوئی" else "30-Day Bill Prediction",
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.onSurface
                    )
                    StatusPill(if (isUrdu) "تخمینی" else "ESTIMATE", containerColor = ext.amberContainer, contentColor = ext.amber)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${state.predicted30DayUnits} kWh  •  ${formatPkr(state.predicted30DayBreakdown?.totalEstimatedBillPkr ?: 0.0)}",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoMetricsFontFamily),
                    color = ext.cyan
                )
                Text(
                    text = if (isUrdu)
                        "${state.readings.size} درج شدہ ریڈنگز (${String.format(Locale.US, "%.1f", state.dailyAverageUnits)} kWh/دن) پر مبنی تخمینہ۔"
                    else
                        "Based on ${state.readings.size} logged readings (${String.format(Locale.US, "%.1f", state.dailyAverageUnits)} kWh/day). All predictions are estimates.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onRunAiPrediction,
                    colors = ButtonDefaults.buttonColors(containerColor = ext.cyan, contentColor = cs.onPrimary),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("run_ai_prediction_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isUrdu) "اسمارٹ پیش گوئی اور اردو/انگریزی مشورے حاصل کریں" else "Generate AI Forecast & Urdu/EN Advice",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        when (predictionState) {
            AiTaskState.Idle -> Unit
            AiTaskState.Loading -> item {
                BijliCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = ext.cyan, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            if (isUrdu) "بجلی کے استعمال کا تجزیہ جاری ہے..." else "Analyzing consumption trajectory with Gemini AI...",
                            color = cs.onSurface
                        )
                    }
                }
            }
            is AiTaskState.Error -> item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.coralContainer,
                    border = BorderStroke(1.dp, ext.coral.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(predictionState.message, color = cs.onSurface, modifier = Modifier.padding(16.dp))
                }
            }
            is AiTaskState.Success -> {
                val report = predictionState.data
                item {
                    BijliCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (isUrdu) "اسمارٹ پیش گوئی (تخمینہ)" else "AI Forecast Range (Estimate)", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                            StatusPill("${report.projectedMonthUnits} kWh", containerColor = ext.greenContainer, contentColor = ext.green)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(report.projectedBillRangePkr, style = MaterialTheme.typography.headlineMedium, color = ext.green)
                        if (report.slabWarning.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(report.slabWarning, style = MaterialTheme.typography.bodyMedium, color = ext.amber)
                        }
                    }
                }
                item {
                    BijliCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = ext.green)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isUrdu) "بجلی بچت کے مشورے (اردو / EN)" else "Energy Saving Advisor (EN / اردو)", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        }
                        Spacer(Modifier.height(10.dp))
                        report.savingTipsEn.forEach { tip ->
                            Text("• $tip", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface, modifier = Modifier.padding(vertical = 3.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        report.savingTipsUr.forEach { tipUr ->
                            Text(
                                text = "• $tipUr",
                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = UrduScriptFontFamily),
                                color = ext.cyan,
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantSubScreen(
    isUrdu: Boolean,
    listenLabel: String,
    stopLabel: String,
    messages: List<ChatMessage>,
    isSending: Boolean,
    chatError: String?,
    onSendMessage: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val voiceController = rememberVoiceReadAloud()

    var inputText by remember { mutableStateOf("") }
    var voiceInputNote by remember { mutableStateOf<String?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                inputText = spoken
                voiceInputNote = null
            }
        }
    }

    val quickPrompts = listOf(
        "Why does bill jump after 200 units?",
        "What is FPA & QTR in LESCO bill?",
        "200 یونٹ کے بعد بل کیوں بڑھتا ہے؟",
        "سولر نیٹ میٹرنگ کے فوائد بتائیں"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { q ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onSendMessage(q) },
                    color = cs.surfaceVariant,
                    border = BorderStroke(1.dp, cs.outline),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(q, style = MaterialTheme.typography.labelSmall, color = ext.cyan, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (msg.isUser) ext.cyanContainer else cs.surface,
                        border = BorderStroke(1.dp, if (msg.isUser) ext.cyan.copy(alpha = 0.5f) else cs.outline),
                        modifier = Modifier.widthIn(max = 315.dp)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                text = msg.text.ifBlank { "..." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface
                            )
                            if (msg.isStreaming) {
                                Spacer(Modifier.height(4.dp))
                                Text(if (isUrdu) "جواب تیار ہو رہا ہے..." else "Streaming...", style = MaterialTheme.typography.labelSmall, color = ext.cyan)
                            } else if (!msg.isUser && msg.text.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    val msgTag = "chat_${msg.id}"
                                    ReadAloudButton(
                                        isSpeaking = voiceController.isSpeaking && voiceController.activeTag == msgTag,
                                        listenLabel = listenLabel,
                                        stopLabel = stopLabel,
                                        onClick = { voiceController.speakOrStop(msgTag, msg.text, isUrdu) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (voiceInputNote != null) {
            Text(
                text = voiceInputNote!!,
                style = MaterialTheme.typography.labelSmall,
                color = ext.amber,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }

        if (chatError != null) {
            Text(
                text = chatError,
                style = MaterialTheme.typography.labelSmall,
                color = ext.coral,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isUrdu) "ur-PK" else "en-US")
                        putExtra(
                            RecognizerIntent.EXTRA_PROMPT,
                            if (isUrdu) "اردو یا انگریزی میں سوال بولیں" else "Speak your electricity or solar question"
                        )
                    }
                    runCatching { speechLauncher.launch(intent) }
                        .onFailure {
                            voiceInputNote = if (isUrdu)
                                "اس ڈیوائس پر وائس ان پٹ دستیاب نہیں، براہِ کرم ٹائپ کریں۔"
                            else
                                "Voice input service unavailable on this device; please type your question."
                        }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(cs.surfaceVariant)
                    .testTag("assistant_voice_mic_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = if (isUrdu) "آواز سے سوال پوچھیں" else "Speak question",
                    tint = ext.green
                )
            }
            Spacer(Modifier.width(8.dp))
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text(if (isUrdu) "اردو یا انگریزی میں سوال لکھیں..." else "Ask in English or اردو...") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("assistant_input")
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val msg = inputText
                    inputText = ""
                    onSendMessage(msg)
                },
                enabled = !isSending && inputText.isNotBlank(),
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (inputText.isNotBlank() && !isSending) ext.cyan else cs.surfaceVariant)
                    .testTag("assistant_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send message",
                    tint = if (inputText.isNotBlank() && !isSending) cs.onPrimary else cs.onSurfaceVariant
                )
            }
        }
    }
}

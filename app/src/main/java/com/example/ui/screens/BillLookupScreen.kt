package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.AppLanguage
import com.example.domain.provider.OfficialBillProviderRegistry
import com.example.domain.tariff.CnicRegionInsight
import com.example.domain.tariff.DiscoCompany
import com.example.domain.tariff.NadraCnicRegionHelper
import com.example.domain.tariff.PakistanZoneOption
import com.example.ui.MainUiState
import com.example.ui.components.BijliCard
import com.example.ui.components.CnicLivePreviewPill
import com.example.ui.components.CnicVisualTransformation
import com.example.ui.components.ReadAloudButton
import com.example.ui.components.StatusPill
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BijliTheme
import com.example.ui.theme.MonoMetricsFontFamily
import com.example.util.rememberVoiceReadAloud
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BillLookupScreen(
    state: MainUiState,
    onOpenZoneSwitcher: () -> Unit,
    onSwitchZone: (PakistanZoneOption) -> Unit,
    onSaveCnicUsername: (String) -> CnicRegionInsight?,
    onReferenceChange: (String) -> Unit,
    onCustomerIdChange: (String) -> Unit,
    onOpenOfficialPortal: () -> Unit,
    onClosePortal: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onNavigateToUploadScanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val isUrdu = state.preferences.language == AppLanguage.URDU
    val strings = AppStrings.forLanguage(state.preferences.language)
    val voiceController = rememberVoiceReadAloud()

    val context = LocalContext.current
    val activeDisco = state.scopedDisco
    val activeZone = state.activeZone
    val lookup = state.lookupState
    var cnicInput by remember { mutableStateOf("") }
    var cnicConsent by remember { mutableStateOf(true) }
    var cnicInsight by remember { mutableStateOf<CnicRegionInsight?>(null) }
    var cnicError by remember { mutableStateOf<String?>(null) }

    val lookupSpeech = if (isUrdu)
        "آپ کی فعال کمپنی ${activeDisco.code} ہے۔ 14 ہندسوں کا ریفرنس نمبر درج کریں یا کیو آر کوڈ اسکین کریں۔ سرکاری پورٹل سے اصل بل دیکھ کر محفوظ یا پرنٹ کیا جا سکتا ہے۔"
    else
        "Your active provider is ${activeDisco.code}. Enter your 14-digit Reference Number or scan the bill QR code to view, print, or save PDF directly from the official portal."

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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(strings.officialBillLookupTitle, style = MaterialTheme.typography.headlineMedium, color = cs.onBackground)
                        Text(
                            if (isUrdu) "${activeDisco.code} کے تصدیق شدہ پورٹل سے اصل بل دیکھیں، پرنٹ یا پی ڈی ایف محفوظ کریں"
                            else "Retrieve authorized ${activeDisco.code} bills, print/save PDF, or scan bill QR",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    ReadAloudButton(
                        isSpeaking = voiceController.isSpeaking && voiceController.activeTag == "bill_lookup",
                        listenLabel = strings.listenAloud,
                        stopLabel = strings.stopAloud,
                        onClick = { voiceController.speakOrStop("bill_lookup", lookupSpeech, isUrdu) }
                    )
                }
            }

            // 1. Active Scoped Provider & Reference Input
            item {
                BijliCard(highlightBorder = true) {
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
                                text = "${activeDisco.fullNameEn} • ${activeDisco.helpline}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenZoneSwitcher)
                                .testTag("lookup_switch_zone_button"),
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
                    OutlinedTextField(
                        value = lookup.referenceNumber,
                        onValueChange = onReferenceChange,
                        label = {
                            Text(
                                if (activeDisco == DiscoCompany.KE) {
                                    if (isUrdu) "کے-الیکٹرک اکاؤنٹ نمبر (13 ہندسے)" else "KE Account / Consumer Number (13 digits)"
                                } else {
                                    if (isUrdu) "${activeDisco.code} کا 14 ہندسوں کا ریفرنس نمبر" else "${activeDisco.code} 14-Digit Reference Number"
                                }
                            )
                        },
                        placeholder = { Text("e.g. 14-11234-0987654") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            IconButton(onClick = onOpenQrScanner) {
                                Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scan QR or Reference", tint = ext.cyan)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("lookup_reference_input")
                    )

                    if (activeDisco.supportsCustomerId) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = lookup.customerId,
                            onValueChange = onCustomerIdChange,
                            label = {
                                Text(if (isUrdu) "کسٹمر آئی ڈی (اختیاری / جہاں دستیاب ہو)" else "Customer ID (Optional / Where Supported)")
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (lookup.validationError != null) {
                        Text(
                            text = lookup.validationError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.coral,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onOpenQrScanner,
                            modifier = Modifier.weight(0.9f).minimumInteractiveComponentSize().testTag("lookup_qr_button")
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isUrdu) "کیو آر" else "Scan QR")
                        }
                        Button(
                            onClick = { onOpenOfficialPortal() },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.cyan, contentColor = cs.onPrimary),
                            modifier = Modifier.weight(1.3f).minimumInteractiveComponentSize().testTag("open_official_bill_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isUrdu) "سرکاری بل دیکھیں" else "Check Official Bill", fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cs.surfaceVariant,
                        border = BorderStroke(1.dp, cs.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = ext.cyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isUrdu)
                                    "یہ براہِ راست ${activeDisco.code} کا سرکاری پورٹل کھولتا ہے۔ وہاں سے پی ڈی ایف ڈاؤن لوڈ/پرنٹ کریں یا AI اسکینر میں اپلوڈ کریں۔"
                                else
                                    "Opens ${activeDisco.code}'s official portal directly. Print/Download PDF from the portal or upload it to AI Scanner for complete 15-field analysis.",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. YoY Per-Unit Rate Check Quick Strip
            state.yearlyRateComparison?.let { rateComp ->
                item {
                    BijliCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, tint = ext.amber, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.rateComparisonTitle, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isUrdu) rateComp.summaryUr else rateComp.summaryEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }

            // 3. Upload Downloaded Bill / PDF Shortcut
            item {
                BijliCard(onClick = onNavigateToUploadScanner) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = ext.green, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    if (isUrdu) "بل کی تصویر یا پی ڈی ایف اپلوڈ کریں" else "Upload Bill PDF or Photo",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    if (isUrdu) "15 خانوں کی مکمل تفصیل نکالیں اور 3 تا 4 سالہ ریکارڈ میں محفوظ کریں"
                                    else "Extract all 15 bill fields & save to your 3–4 year archive",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        StatusPill("PDF / IMG", containerColor = ext.greenContainer, contentColor = ext.green)
                    }
                }
            }

            // 4. CNIC District Detection & Connection Guidance (Privacy-First & Honest)
            item {
                BijliCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, tint = ext.amber, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isUrdu) "شناختی کارڈ (CNIC) ضلع و ڈسکو جانچ" else "CNIC District & DISCO Check",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Rounded.Security, contentDescription = "Private", tint = ext.green, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isUrdu)
                            "رازداری نوٹس: آپ کا شناختی کارڈ نمبر مقامی طور پر چھپایا جاتا ہے (XXXXX-*******-X)۔ ابتدائی 5 ہندسوں سے ضلع اور متعلقہ بجلی کمپنی کی تصدیق کی جاتی ہے۔"
                        else
                            "Privacy Notice: Your raw CNIC is masked locally (XXXXX-*******-X) and never stored raw. The first 5 NADRA digits identify your district & matching DISCO.",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = cnicInput,
                        onValueChange = { raw ->
                            cnicInput = raw.filter { ch -> ch.isDigit() }.take(13)
                            cnicError = null
                        },
                        visualTransformation = remember { CnicVisualTransformation() },
                        label = { Text(if (isUrdu) "شناختی کارڈ نمبر (13 ہندسے)" else "CNIC (13 digits, e.g. 36302-1234567-1)") },
                        placeholder = { Text("36302-1234567-1") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("cnic_input")
                    )

                    Spacer(Modifier.height(8.dp))
                    CnicLivePreviewPill(digitsOnlyInput = cnicInput, isUrdu = isUrdu)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Checkbox(
                            checked = cnicConsent,
                            onCheckedChange = { cnicConsent = it },
                            colors = CheckboxDefaults.colors(checkedColor = ext.green, checkmarkColor = cs.onSecondary)
                        )
                        Text(
                            text = if (isUrdu)
                                "میں مقامی طور پر ضلع و کمپنی کی شناخت اور چھپے ہوئے صارف نام کی محفوظگی کی اجازت دیتا ہوں۔"
                            else
                                "I consent to resolve my NADRA district locally (raw CNIC is immediately discarded).",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurface
                        )
                    }

                    if (cnicError != null) {
                        Text(cnicError.orEmpty(), color = ext.coral, style = MaterialTheme.typography.bodyMedium)
                    }

                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val err = DiscoCompany.validateCnic(cnicInput)
                            if (!cnicConsent) {
                                cnicError = if (isUrdu) "براہِ کرم اجازت کا باکس منتخب کریں۔" else "Please confirm explicit consent before checking."
                                return@Button
                            }
                            if (err != null) {
                                cnicError = err
                                return@Button
                            }
                            val resolved = onSaveCnicUsername(cnicInput)
                            cnicInsight = resolved
                            cnicInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.cyan, contentColor = cs.onPrimary),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cnic_verify_button")
                    ) {
                        Text(
                            text = if (isUrdu) "تصدیق کریں، ڈسکو فعال کریں اور محفوظ کریں" else "Verify CNIC & Auto-Switch DISCO",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    AnimatedVisibility(visible = cnicInsight != null) {
                        cnicInsight?.let { insight ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ext.greenContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, ext.green.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ext.green, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isUrdu)
                                                "${insight.suggestedDisco.code} فعال ہو گیا (${insight.districtUr})"
                                            else
                                                "Active Workspace Switched: ${insight.suggestedDisco.code} (${insight.districtEn})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = cs.onSurface
                                        )
                                    }
                                    Text(
                                        text = "CNIC Username: ${insight.maskedCnic}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoMetricsFontFamily),
                                        color = ext.cyan
                                    )
                                    Text(
                                        text = if (isUrdu)
                                            "${insight.suggestedDisco.code} عوامی CNIC سے ریفرنس نمبر تلاش کرنے کی کھلی API فراہم نہیں کرتا۔ اپنا 14 ہندسوں کا ریفرنس نمبر کاغذی بل، SMS 8118 یا ہیلپ لائن ${insight.suggestedDisco.helpline} سے دیکھ کر اوپر درج کریں یا کیو آر اسکین کریں۔"
                                        else
                                            "${insight.suggestedDisco.code} does not expose a public CNIC-to-Reference API. Grab your 14-digit Reference No. from your paper bill or SMS 8118, then tap Check Official Bill above:",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurface
                                    )
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:8118")))
                                                }
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("SMS 8118", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:118")))
                                                }
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.PhoneInTalk, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Call 118", maxLines = 1)
                                        }
                                    }
                                    if (insight.suggestedDisco != activeDisco) {
                                        OutlinedButton(
                                            onClick = {
                                                onSwitchZone(NadraCnicRegionHelper.zoneForDisco(insight.suggestedDisco))
                                            },
                                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                                        ) {
                                            Text(
                                                if (isUrdu) "اپنی کمپنی ${insight.suggestedDisco.code} پر تبدیل کریں"
                                                else "Switch Active Zone to ${insight.suggestedDisco.code}"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (lookup.activePortalUrl != null) {
        OfficialPortalViewerSheet(
            disco = activeDisco,
            referenceNumber = lookup.referenceNumber,
            portalUrl = lookup.activePortalUrl,
            onDismiss = onClosePortal
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OfficialPortalViewerSheet(
    disco: DiscoCompany,
    referenceNumber: String,
    portalUrl: String,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    val provider = remember(disco) { OfficialBillProviderRegistry.resolve(disco) }
    val descriptor = remember(disco, referenceNumber, portalUrl) {
        provider.buildOfficialPortalDescriptor(disco = disco, referenceNumber = referenceNumber)
    }
    val retrievedLabel = remember(descriptor.retrievedAtMillis) {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date(descriptor.retrievedAtMillis))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        contentColor = cs.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(560.dp)
                .padding(horizontal = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = ext.green)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(descriptor.providerName, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text(
                            "Ref: $referenceNumber • $retrievedLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.cyan
                        )
                        Text(
                            descriptor.sourceAttribution,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = {
                        webViewRef?.let { wv ->
                            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                            val adapter = wv.createPrintDocumentAdapter("${disco.code}_Bill_$referenceNumber")
                            printManager?.print("${disco.code} Bill $referenceNumber", adapter, PrintAttributes.Builder().build())
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = "Print or Save PDF", tint = ext.cyan)
                }
                IconButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "${disco.code} Official Bill ($referenceNumber)")
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "${disco.fullNameEn} Official Bill Portal\nRef: $referenceNumber\nSource: ${descriptor.sourceAttribution}\nRetrieved: $retrievedLabel\nURL: $portalUrl"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Official Bill Link"))
                    }
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share Bill Link", tint = ext.amber)
                }
                IconButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(portalUrl)))
                        }
                    }
                ) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = "Open in Browser", tint = ext.green)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = cs.onSurfaceVariant)
                }
            }

            if (isLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(color = ext.cyan, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Connecting to ${disco.code} official portal...", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
            }

            if (loadError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.coralContainer,
                    border = BorderStroke(1.dp, ext.coral),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Could not load portal in-app: $loadError", color = ext.coral, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(portalUrl))) }
                        }) {
                            Text("Open in External Browser")
                        }
                    }
                }
            }

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val scheme = request?.url?.scheme?.lowercase(Locale.US).orEmpty()
                                return scheme != "https"
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    isLoading = false
                                    loadError = error?.description?.toString() ?: "Network unavailable"
                                }
                            }
                        }
                        loadUrl(portalUrl)
                        webViewRef = this
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

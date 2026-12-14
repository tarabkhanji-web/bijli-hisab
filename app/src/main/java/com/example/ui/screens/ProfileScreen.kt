package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ElectricMeter
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.data.local.AppLanguage
import com.example.data.local.MeterProfileEntity
import com.example.data.remote.GoogleAuthHelper
import com.example.domain.tariff.BillCalculationInput
import com.example.domain.tariff.CnicRegionInsight
import com.example.domain.tariff.ConsumerCategory
import com.example.domain.tariff.DiscoCompany
import com.example.domain.tariff.NadraCnicRegionHelper
import com.example.domain.tariff.PakistanZoneOption
import com.example.domain.tariff.TariffEngine
import com.example.domain.tariff.TariffSchedule
import com.example.ui.MainUiState
import com.example.ui.components.BijliCard
import com.example.ui.components.CnicLivePreviewPill
import com.example.ui.components.CnicVisualTransformation
import com.example.ui.components.ReadAloudButton
import com.example.ui.components.StatusPill
import com.example.ui.components.TariffEditorModal
import com.example.ui.components.formatPkr
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BijliTheme
import com.example.ui.theme.MonoMetricsFontFamily
import com.example.util.NotificationReminderHelper
import com.example.util.PdfReportGenerator
import com.example.util.rememberVoiceReadAloud
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    state: MainUiState,
    expandServicesInitially: Boolean = false,
    onOpenSolarCenter: () -> Unit,
    onOpenZoneSwitcher: () -> Unit,
    onSwitchZone: (PakistanZoneOption) -> Unit,
    onGoogleAuthSuccess: () -> Unit,
    onGoogleAuthError: (String) -> Unit,
    onGoogleSignedOut: () -> Unit,
    onSyncCloudNow: () -> Unit,
    onSaveCnicUsername: (String) -> CnicRegionInsight?,
    onClearCnicUsername: () -> Unit,
    onSetVoiceIntroEnabled: (Boolean) -> Unit,
    onSelectMeter: (Long) -> Unit,
    onSaveMeterProfile: (MeterProfileEntity) -> Unit,
    onDeleteMeterProfile: (Long) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onToggleBudgetAlerts: (Boolean) -> Unit,
    onToggleDueReminders: (Boolean) -> Unit,
    onSaveCustomTariff: (TariffSchedule) -> Unit,
    onResetTariff: (DiscoCompany, ConsumerCategory) -> Unit,
    onToggleAppliance: (String) -> Unit,
    onUpdateApplianceHours: (String, Float) -> Unit,
    onExportData: ((String) -> Unit) -> Unit,
    onDeleteAllData: () -> Unit,
    onShowSnack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val isUrdu = state.preferences.language == AppLanguage.URDU
    val strings = AppStrings.forLanguage(state.preferences.language)
    val voiceController = rememberVoiceReadAloud()
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isAuthBusy by remember { mutableStateOf(false) }
    var cnicInput by remember { mutableStateOf("") }
    var lastCnicInsight by remember { mutableStateOf<CnicRegionInsight?>(null) }

    var showAddMeterDialog by remember { mutableStateOf(false) }
    var showTariffEditor by remember { mutableStateOf(false) }
    var showApplianceTool by remember { mutableStateOf(false) }
    var showServicesHub by remember(expandServicesInitially) { mutableStateOf(expandServicesInitially) }
    var showAllDiscoHelplines by remember { mutableStateOf(false) }
    var showElectricianGuide by remember { mutableStateOf(false) }
    var showSafetyGuide by remember { mutableStateOf(false) }
    var showPaymentGuide by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            NotificationReminderHelper.postReminderNotification(
                context = context,
                title = if (isUrdu) "بجلی حساب الرٹس فعال ہو گئے" else "Bijli Hisab Alerts Enabled",
                message = if (isUrdu)
                    "اب آپ کو 200 یونٹ حد اور بل کی آخری تاریخ کی مقامی یاد دہانی ملے گی۔"
                else
                    "Local reminders for the 200-unit threshold and bill due dates are active.",
                isUrdu = isUrdu
            )
        } else {
            onShowSnack(
                if (isUrdu) "نوٹیفکیشن کی اجازت نہیں دی گئی؛ الرٹ صرف ایپ میں نظر آئیں گے۔"
                else "Notification permission denied; alerts will still display in-app."
            )
        }
    }

    val activeMeter = state.activeMeter
    val activeDisco = state.scopedDisco
    val activeZone = state.activeZone
    val activeCat = ConsumerCategory.fromCode(activeMeter?.categoryCode ?: "NON_PROTECTED")
    val activeSchedule = state.schedules["${activeDisco.code}_${activeCat.code}"]
        ?: state.schedules["LESCO_${activeCat.code}"]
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
                Text(strings.profileTitle, style = MaterialTheme.typography.headlineMedium, color = cs.onBackground)
            }

            // 1. Gmail Account (Google Sign-In) & Cloud Sync Card
            item {
                BijliCard(highlightBorder = state.authUid != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = ext.cyan, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isUrdu) "جی میل اکاؤنٹ اور کلاؤڈ سنک" else "Gmail Account & Cloud Sync",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = if (state.authEmail.isNotBlank()) {
                                        if (state.authDisplayName.isNotBlank()) "${state.authDisplayName} (${state.authEmail})"
                                        else state.authEmail
                                    } else {
                                        if (isUrdu) "اپنا پروفائل اور میٹر تفصیلات محفوظ رکھنے کے لیے جی میل جوڑیں"
                                        else "Sign in with Google (Gmail) to sync your profile & meter details"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (state.authEmail.isNotBlank()) ext.green else cs.onSurfaceVariant
                                )
                            }
                        }
                        if (state.authUid != null) {
                            StatusPill(if (isUrdu) "منسلک" else "SIGNED IN", containerColor = ext.greenContainer, contentColor = ext.green)
                        }
                    }

                    if (state.cloudSyncStatus != null) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = ext.cyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(state.cloudSyncStatus, style = MaterialTheme.typography.labelSmall, color = ext.cyan)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    if (state.authUid == null) {
                        Button(
                            onClick = {
                                if (!isAuthBusy) {
                                    isAuthBusy = true
                                    GoogleAuthHelper.onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onAuthSuccess = {
                                            isAuthBusy = false
                                            onGoogleAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isAuthBusy = false
                                            onGoogleAuthError(msg)
                                        },
                                        onAuthCancelled = {
                                            isAuthBusy = false
                                        }
                                    )
                                }
                            },
                            enabled = !isAuthBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = ext.cyan, contentColor = cs.onPrimary),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("google_signin_button")
                        ) {
                            if (isAuthBusy) {
                                CircularProgressIndicator(color = cs.onPrimary, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(if (isUrdu) "جی میل (Google) سے سائن اِن کریں" else "Continue with Google (Gmail)", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onSyncCloudNow,
                                enabled = !state.isSyncingCloud,
                                colors = ButtonDefaults.buttonColors(containerColor = ext.green, contentColor = cs.onSecondary),
                                modifier = Modifier.weight(1.2f).minimumInteractiveComponentSize().testTag("cloud_sync_now_button")
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isUrdu) "کلاؤڈ محفوظ کریں" else "Sync Now", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    GoogleAuthHelper.signOut(credentialManager, scope) {
                                        onGoogleSignedOut()
                                    }
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.coral),
                                border = BorderStroke(1.dp, ext.coral.copy(alpha = 0.55f)),
                                modifier = Modifier.weight(0.9f).minimumInteractiveComponentSize().testTag("google_signout_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isUrdu) "سائن آؤٹ" else "Sign Out")
                            }
                        }
                    }
                }
            }

            // 2. CNIC Username & District Profile Card
            item {
                BijliCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, tint = ext.amber, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isUrdu) "شناختی کارڈ صارف نام (محفوظ اور چھپایا ہوا)" else "CNIC Username (Masked & Private)",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (isUrdu)
                                    "آپ کا اصل CNIC محفوظ نہیں کیا جاتا — صرف XXXXX-*******-X اور ضلع شناخت رکھی جاتی ہے۔"
                                else
                                    "Only XXXXX-*******-X and NADRA district are saved locally; raw CNIC is discarded.",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    if (state.preferences.userCnicMasked.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ext.cyanContainer,
                            border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = state.preferences.userCnicMasked,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoMetricsFontFamily),
                                        color = ext.cyan
                                    )
                                    val area = listOf(state.preferences.cnicDistrict, state.preferences.cnicProvince)
                                        .filter { it.isNotBlank() }
                                        .joinToString(", ")
                                    if (area.isNotBlank()) {
                                        Text(area, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                                    }
                                }
                                IconButton(onClick = onClearCnicUsername) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear CNIC username", tint = ext.coral)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = cnicInput,
                        onValueChange = { cnicInput = it.filter { ch -> ch.isDigit() }.take(13) },
                        visualTransformation = remember { CnicVisualTransformation() },
                        label = { Text(if (isUrdu) "13 ہندسوں کا شناختی کارڈ درج کریں" else "Enter 13-digit CNIC (e.g. 36302-1234567-1)") },
                        placeholder = { Text("36302-1234567-1") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("profile_cnic_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    CnicLivePreviewPill(digitsOnlyInput = cnicInput, isUrdu = isUrdu)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val res = onSaveCnicUsername(cnicInput)
                            if (res != null) {
                                lastCnicInsight = res
                                cnicInput = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("profile_save_cnic_button")
                    ) {
                        Text(if (isUrdu) "شناختی کارڈ محفوظ کریں اور ڈسکو منتخب کریں" else "Save Masked CNIC & Switch DISCO")
                    }

                    lastCnicInsight?.let { insight ->
                        if (insight.suggestedDisco != activeDisco) {
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    onSwitchZone(NadraCnicRegionHelper.zoneForDisco(insight.suggestedDisco))
                                    lastCnicInsight = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.green, contentColor = cs.onSecondary),
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    if (isUrdu) "اپنا علاقہ ${insight.suggestedDisco.code} (${insight.districtUr}) پر تبدیل کریں"
                                    else "Switch Active Zone to ${insight.suggestedDisco.code} (${insight.districtEn})"
                                )
                            }
                        }
                    }
                }
            }

            // 3. Active Electricity Zone Mode & Voiceover Intro Settings
            item {
                BijliCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = ext.green)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isUrdu) "فعال بجلی زون / موڈ" else "Active Region & DISCO Mode",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "${activeDisco.code} • ${if (isUrdu) activeZone.provinceUr else activeZone.provinceEn}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.cyan
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenZoneSwitcher,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("profile_switch_zone_button")
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.switchZoneLabel)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = ext.amber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isUrdu) "آغاز پر آواز تعارف (Voice Intro)" else "Startup Voiceover Intro",
                                style = MaterialTheme.typography.bodyLarge,
                                color = cs.onSurface
                            )
                        }
                        Switch(
                            checked = state.preferences.voiceIntroEnabled,
                            onCheckedChange = onSetVoiceIntroEnabled,
                            colors = SwitchDefaults.colors(checkedThumbColor = cs.onPrimary, checkedTrackColor = ext.cyan)
                        )
                    }
                }
            }

            // 4. Dedicated 10-Module Solar Energy Center Launcher
            item {
                BijliCard(highlightBorder = true, onClick = onOpenSolarCenter) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.SolarPower, contentDescription = null, tint = ext.amber, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(strings.solarCenterTitle, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                Text(
                                    text = if (isUrdu)
                                        "سولر کیلکولیٹر، پینل، انورٹر، بیٹری، نیٹ میٹرنگ اور دیکھ بھال"
                                    else
                                        "10-Section Solar Sizing, Panels, Inverters, Batteries, Cost, Savings & Net Metering",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.green
                                )
                            }
                        }
                        StatusPill(if (isUrdu) "کھولیں" else "OPEN", containerColor = ext.cyanContainer, contentColor = ext.cyan)
                    }
                }
            }

            // 5. Scoped Active Electricity Services & Helplines
            item {
                BijliCard(onClick = { showServicesHub = !showServicesHub }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = ext.cyan)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    if (isUrdu) "${activeDisco.code} بجلی سروسز اور ہیلپ لائن" else "${activeDisco.code} Electricity Services & Helpline",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    if (isUrdu) "${activeDisco.helpline} • شکایت 118، نیا کنکشن اور لوڈ شیڈنگ"
                                    else "${activeDisco.helpline} • Complaints (118), New Connections & Schedules",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showServicesHub) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Expand Electricity Services",
                            tint = cs.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = showServicesHub) {
                        Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider(color = cs.outline)
                            Text(
                                text = "${activeDisco.code}: ${activeDisco.fullNameEn} • ${activeDisco.helpline}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.cyan
                            )
                            Text(
                                text = if (isUrdu)
                                    "• شکایات اور فالٹ: ہنگامی بجلی کی خرابی یا زیادہ بل کی شکایت کے لیے 118 ڈائل کریں، روشن پاکستان ایپ یا ${activeDisco.code} پورٹل پر شکایت درج کریں۔"
                                else
                                    "• Fault & Billing Complaints: Dial 118, use the Roshan Pakistan mobile app, or lodge an online ticket on ${activeDisco.code}'s official portal with your Reference Number.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (isUrdu)
                                    "• نیا میٹر کنکشن (ENC): پی آئی ٹی سی کمپنیوں کے لیے enc.com.pk یا کے-الیکٹرک پورٹل پر شناختی کارڈ اور ملکیت کے کاغذات کے ساتھ درخواست دیں۔"
                                else
                                    "• New Meter Connection (ENC): Apply online via enc.com.pk (PITC DISCOs) or KE New Connection portal with CNIC and ownership proof.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface
                            )
                            TextButton(onClick = { showAllDiscoHelplines = !showAllDiscoHelplines }) {
                                Text(
                                    if (showAllDiscoHelplines) {
                                        if (isUrdu) "دیگر کمپنیاں چھپائیں" else "Hide other DISCO helplines"
                                    } else {
                                        if (isUrdu) "دیگر ڈسکوز کی ہیلپ لائنز دیکھیں" else "Show other DISCO helplines"
                                    },
                                    color = ext.cyan
                                )
                            }
                            if (showAllDiscoHelplines) {
                                DiscoCompany.entries.filter { it != activeDisco }.forEach { d ->
                                    Text("${d.code}: ${d.fullNameEn} • ${d.helpline}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // 6. Verified Electrician & Technician Verification Guide
            item {
                BijliCard(onClick = { showElectricianGuide = !showElectricianGuide }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Engineering, contentDescription = null, tint = ext.green)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    if (isUrdu) "مصدقہ الیکٹریشن اور ٹیکنیشن رہنمائی" else "Electrician & Technician Verification",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    if (isUrdu) "TEVTA / NAVTTC سرٹیفکیٹ تصدیق اور ڈسکو 118 قواعد"
                                    else "TEVTA / NAVTTC certification check & DISCO meter seal rules",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showElectricianGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Expand Electrician Guidance",
                            tint = cs.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = showElectricianGuide) {
                        Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider(color = cs.outline)
                            Text(
                                text = if (isUrdu)
                                    "• گھریلو وائرنگ اور بریکر کے کام کے لیے ہمیشہ TEVTA، PVTC یا NAVTTC سے تربیت یافتہ لائسنس یافتہ الیکٹریشن سے کام کروائیں۔"
                                else
                                    "• For indoor wiring and distribution board work, verify the electrician holds a valid TEVTA, PVTC, or NAVTTC trade certificate.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (isUrdu)
                                    "• میٹر سیل، سروس کیبل یا کھمبے کے فالٹ کو کسی نجی الیکٹریشن سے نہ چھیڑیں — صرف 118 یا اپنے ڈسکو سب ڈویژن سے رابطہ کریں۔"
                                else
                                    "• Never let an unauthorized technician break a DISCO meter seal or climb utility poles — report external meter/pole faults strictly via 118.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface
                            )
                        }
                    }
                }
            }

            // 7. Electricity Safety Guide + Voice Read-Aloud
            item {
                val safetySpeech = if (isUrdu)
                    "بجلی کی حفاظت کے بنیادی اصول: گیلے ہاتھوں یا ننگے پاؤں سوئچ اور موٹر نہ چھوئیں۔ گھر میں ارتھنگ اور ای ایل سی بی یعنی ارتھ لیکیج بریکر لازمی لگوائیں۔ بارش میں گرے ہوئے تار یا کھمبے کے قریب نہ جائیں اور فوراً 118 پر اطلاع دیں۔"
                else
                    "Key electricity safety rules: Never touch switches or water pumps with wet hands or bare feet. Always install proper earthing and an ELCB or RCCB breaker at home. Stay clear of fallen wires or wet poles in rain and call 118 immediately."

                BijliCard(onClick = { showSafetyGuide = !showSafetyGuide }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, tint = ext.coral)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    if (isUrdu) "بجلی سیفٹی گائیڈ (لازمی حفاظتی اصول)" else "Electricity Safety Guide",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    if (isUrdu) "بارش، ارتھنگ، بریکر اور ہنگامی احتیاط" else "Monsoon safety, RCCB breaker, earthing & 118 emergency",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        ReadAloudButton(
                            isSpeaking = voiceController.isSpeaking && voiceController.activeTag == "safety_guide",
                            listenLabel = strings.listenAloud,
                            stopLabel = strings.stopAloud,
                            onClick = { voiceController.speakOrStop("safety_guide", safetySpeech, isUrdu) }
                        )
                    }
                    AnimatedVisibility(visible = showSafetyGuide) {
                        Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizontalDivider(color = cs.outline)
                            Text(
                                text = if (isUrdu) "1. گیلے ہاتھوں یا ننگے پاؤں واٹر پمپ، استری یا مین سوئچ ہرگز نہ چھوئیں۔"
                                else "1. Never touch water pumps, irons, or switches with wet hands or bare feet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (isUrdu) "2. گھر کے مین بورڈ میں RCCB / ELCB لیکیج بریکر اور معیاری ارتھنگ لازمی لگوائیں۔"
                                else "2. Install an RCCB / ELCB earth-leakage breaker and proper grounding at your main board.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (isUrdu) "3. بارش یا آندھی میں ٹوٹے ہوئے تار یا بجلی کے کھمبے سے دور رہیں اور فوراً 118 پر کال کریں۔"
                                else "3. Keep away from fallen cables and damp utility poles during rain and immediately dial 118.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface
                            )
                        }
                    }
                }
            }

            // 8. Bill Payment Guidance
            item {
                BijliCard(onClick = { showPaymentGuide = !showPaymentGuide }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, tint = ext.amber)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    if (isUrdu) "بل ادائیگی کی محفوظ رہنمائی" else "Bill Payment Guidance",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    if (isUrdu) "1Link بینک ایپس، ایزی پیسہ، جاز کیش اور ڈاکخانہ"
                                    else "1Link banking apps, mobile wallets & fraud protection",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showPaymentGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Expand Payment Guide",
                            tint = cs.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = showPaymentGuide) {
                        Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizontalDivider(color = cs.outline)
                            Text(
                                text = if (isUrdu)
                                    "• 1Link کے ذریعے کسی بھی پاکستانی بینک ایپ، JazzCash یا Easypaisa میں جا کر 'Electricity' میں ${activeDisco.code} منتخب کریں اور 14 ہندسوں کا ریفرنس نمبر درج کریں۔"
                                else
                                    "• Via 1Link: Open your Pakistani bank app, JazzCash, or Easypaisa -> Bill Payment -> Electricity -> ${activeDisco.code} -> enter your Reference Number.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (isUrdu)
                                    "• ادائیگی سے پہلے ہمیشہ صارف کا نام اور مقررہ تاریخ (Due Date) سکرین پر تصدیق کریں، اور نامعلوم لنکس یا او ٹی پی ہرگز شیئر نہ کریں۔"
                                else
                                    "• Always confirm consumer name and amount before paying, keep the digital receipt, and never share OTPs.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface
                            )
                        }
                    }
                }
            }

            // 9. Multiple Meter Profiles
            item {
                BijliCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ElectricMeter, contentDescription = null, tint = ext.cyan)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isUrdu) "میٹر پروفائلز (${state.meters.size})" else "Meter Profiles (${state.meters.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                        }
                        OutlinedButton(
                            onClick = { showAddMeterDialog = true },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_meter_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isUrdu) "نیا میٹر" else "Add Meter")
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    state.meters.forEach { meter ->
                        val isActive = meter.id == activeMeter?.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectMeter(meter.id) },
                            color = if (isActive) ext.cyanContainer else cs.surfaceVariant,
                            border = BorderStroke(1.dp, if (isActive) ext.cyan else cs.outline),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(meter.label, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                        if (isActive) {
                                            Spacer(Modifier.width(6.dp))
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = ext.green, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        "${meter.discoCode} • ${meter.meterLocation.ifBlank { ConsumerCategory.fromCode(meter.categoryCode).titleEn }} • Budget ${formatPkr(meter.monthlyBudgetPkr)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                if (state.meters.size > 1) {
                                    IconButton(onClick = { onDeleteMeterProfile(meter.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove meter", tint = ext.coral)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 10. Language (LTR/RTL), Dark/Light Theme & Notifications
            item {
                BijliCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Translate, contentDescription = null, tint = ext.cyan)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isUrdu) "زبان (اردو RTL / انگریزی)، تھیم اور الرٹس" else "Language (Urdu RTL / EN), Theme & Alerts",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = state.preferences.language == lang,
                                onClick = { onSetLanguage(lang) },
                                label = { Text(if (lang == AppLanguage.ENGLISH) "English (LTR)" else "اردو (RTL)") }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = ext.cyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isUrdu) "ڈارک موڈ (نیوی تھیم)" else "Dark Mode (Navy Theme)",
                                style = MaterialTheme.typography.bodyLarge,
                                color = cs.onSurface
                            )
                        }
                        Switch(
                            checked = state.preferences.isDarkMode,
                            onCheckedChange = onSetDarkMode,
                            colors = SwitchDefaults.colors(checkedThumbColor = cs.onPrimary, checkedTrackColor = ext.cyan),
                            modifier = Modifier.testTag("profile_theme_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = ext.green, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isUrdu) "ماہانہ بجٹ الرٹس" else "Budget Threshold Alerts",
                                style = MaterialTheme.typography.bodyLarge,
                                color = cs.onSurface
                            )
                        }
                        Switch(
                            checked = state.preferences.budgetAlertsEnabled,
                            onCheckedChange = { enabled ->
                                onToggleBudgetAlerts(enabled)
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationReminderHelper.hasNotificationPermission(context)
                                ) {
                                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = cs.onSecondary, checkedTrackColor = ext.green)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = ext.cyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isUrdu) "آخری تاریخ کی یاد دہانی" else "Bill Due Date Reminders",
                                style = MaterialTheme.typography.bodyLarge,
                                color = cs.onSurface
                            )
                        }
                        Switch(
                            checked = state.preferences.dueDateRemindersEnabled,
                            onCheckedChange = { enabled ->
                                onToggleDueReminders(enabled)
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationReminderHelper.hasNotificationPermission(context)
                                ) {
                                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = cs.onPrimary, checkedTrackColor = ext.cyan)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationReminderHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val posted = NotificationReminderHelper.postReminderNotification(
                                    context = context,
                                    title = if (isUrdu) "بجلی حساب یاد دہانی" else "Bijli Hisab Reminder",
                                    message = if (isUrdu)
                                        "${activeMeter?.label ?: "میٹر"}: موجودہ یونٹس ${state.currentCycleUnits} kWh، آخری تاریخ ہر ماہ کی ${activeMeter?.dueDayOfMonth ?: 22}۔"
                                    else
                                        "${activeMeter?.label ?: "Active Meter"}: ${state.currentCycleUnits} kWh logged so far, due around day ${activeMeter?.dueDayOfMonth ?: 22}.",
                                    isUrdu = isUrdu
                                )
                                if (posted) {
                                    onShowSnack(if (isUrdu) "ٹیسٹ نوٹیفکیشن بھیج دیا گیا۔" else "Test reminder notification sent.")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("send_test_notification_button")
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isUrdu) "ٹیسٹ یاد دہانی نوٹیفکیشن بھیجیں" else "Send Test Reminder Notification")
                    }
                }
            }

            // 11. Tariff Configuration & PDF Export
            item {
                BijliCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = ext.cyan)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isUrdu) "ٹیرف ریٹس اور پی ڈی ایف رپورٹ" else "Tariff & PDF Reports",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                        }
                        if (activeSchedule?.isUserCustomized == true) {
                            StatusPill(if (isUrdu) "تبدیل شدہ" else "CUSTOMIZED", containerColor = ext.greenContainer, contentColor = ext.green)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = activeSchedule?.let {
                            "Active: ${it.disco.code} ${it.category.titleEn} • Effective ${it.effectiveDate}\nSource: ${it.source}"
                        } ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showTariffEditor = true },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.editRates)
                        }
                        Button(
                            onClick = {
                                val bd = state.currentEstimatedBreakdown ?: state.calculatorBreakdown
                                if (bd != null) {
                                    PdfReportGenerator.shareBillBreakdownPdf(
                                        context = context,
                                        meterLabel = activeMeter?.label ?: "Primary Meter",
                                        referenceNumber = activeMeter?.referenceNumber.orEmpty(),
                                        breakdown = bd
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.cyan, contentColor = cs.onPrimary),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isUrdu) "پی ڈی ایف" else "PDF Report", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 12. Appliance Electricity Calculator
            item {
                val totalApplianceUnits = state.appliances.sumOf { it.monthlyKwh }.roundToInt()
                val estApplianceBill = activeSchedule?.let {
                    TariffEngine.calculateBill(BillCalculationInput(totalApplianceUnits, it)).totalEstimatedBillPkr
                } ?: 0.0

                BijliCard(onClick = { showApplianceTool = !showApplianceTool }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Kitchen, contentDescription = null, tint = ext.green)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    if (isUrdu) "گھریلو آلات لوڈ کیلکولیٹر" else "Appliance Load Calculator",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    "Est. $totalApplianceUnits kWh/mo • ${formatPkr(estApplianceBill)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.green
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showApplianceTool) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Expand Appliance Calculator",
                            tint = cs.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = showApplianceTool) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            HorizontalDivider(color = cs.outline)
                            Spacer(Modifier.height(8.dp))
                            state.appliances.forEach { item ->
                                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${item.name} (${item.watts}W × ${item.quantity})", style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                                            Text(
                                                "${String.format(Locale.US, "%.1f", item.hoursPerDay)} hrs/day → ${item.monthlyKwh.roundToInt()} kWh/mo",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.cyan
                                            )
                                        }
                                        Switch(
                                            checked = item.enabled,
                                            onCheckedChange = { onToggleAppliance(item.id) }
                                        )
                                    }
                                    if (item.enabled) {
                                        Slider(
                                            value = item.hoursPerDay,
                                            onValueChange = { onUpdateApplianceHours(item.id, it) },
                                            valueRange = 0.5f..24f,
                                            colors = SliderDefaults.colors(thumbColor = ext.cyan, activeTrackColor = ext.cyan)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 13. Privacy Policy & Local Data Controls
            item {
                BijliCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = ext.cyan)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isUrdu) "پرائیویسی، ڈیٹا برآمد اور صفائی" else "Privacy & Local Data Controls",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isUrdu)
                            "آپ کے میٹر پروفائلز، ریڈنگز اور بل ریکارڈ صرف آپ کے فون پر (اور سائن اِن کی صورت میں آپ کے کلاؤڈ پروفائل میں) محفوظ رہتے ہیں۔"
                        else
                            "Your meter profiles, readings, and saved bills are stored locally on your device (and synced to your personal cloud profile only when signed in with Gmail).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("privacy_policy_button")
                    ) {
                        Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isUrdu) "پرائیویسی پالیسی اور شفافیت پڑھیں" else "View Privacy & Transparency Summary")
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                onExportData { jsonText ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_SUBJECT, "Bijli Hisab Data Export")
                                        putExtra(Intent.EXTRA_TEXT, jsonText)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(
                                            shareIntent,
                                            if (isUrdu) "ڈیٹا JSON شیئر کریں" else "Export Bijli Hisab JSON"
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("export_data_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isUrdu) "ڈیٹا برآمد" else "Export JSON")
                        }
                        OutlinedButton(
                            onClick = { showDeleteAllConfirm = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.coral),
                            border = BorderStroke(1.dp, ext.coral.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("delete_all_data_button")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isUrdu) "سب حذف کریں" else "Delete Data")
                        }
                    }
                }
            }

            // 14. About Bijli Hisab & Terms of Use
            item {
                BijliCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = ext.cyan)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isUrdu) "بجلی حساب کے بارے میں" else "About Bijli Hisab",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                        }
                        StatusPill(
                            text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            containerColor = ext.cyanContainer,
                            contentColor = ext.cyan
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isUrdu)
                            "بجلی حساب | Bijli Hisab — پاکستان کا اسمارٹ بجلی اور سولر ساتھی۔ تمام حسابات تخمینی ہیں؛ ہمیشہ سرکاری ڈسکو بل سے تصدیق کریں۔"
                        else
                            "Bijli Hisab | بجلی حساب — Pakistan's Smart Electricity & Solar Companion. All calculations are estimates; always verify with your official DISCO bill.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showTermsDialog = true },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("terms_of_use_button")
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isUrdu) "شرائطِ استعمال اور دستبرداری دیکھیں" else "Terms of Use & Disclaimers")
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showAddMeterDialog) {
        AddMeterProfileDialog(
            isUrdu = isUrdu,
            defaultDisco = activeDisco,
            onDismiss = { showAddMeterDialog = false },
            onSave = { profile ->
                onSaveMeterProfile(profile)
                showAddMeterDialog = false
            }
        )
    }

    if (showTariffEditor && activeSchedule != null) {
        TariffEditorModal(
            schedule = activeSchedule.copy(disco = activeDisco),
            onDismiss = { showTariffEditor = false },
            onSave = onSaveCustomTariff,
            onReset = { onResetTariff(activeDisco, activeCat) }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = cs.surface,
            titleContentColor = cs.onSurface,
            textContentColor = cs.onSurface,
            title = { Text(if (isUrdu) "پرائیویسی اور ڈیٹا تحفظ" else "Privacy & Data Protection") },
            text = {
                Text(
                    text = if (isUrdu)
                        "• مقامی ڈیٹابیس: میٹر ریڈنگز، ٹیرف تبدیلیاں اور بل ہسٹری آپ کے فون کے اندر Room ڈیٹابیس میں محفوظ رہتے ہیں۔\n" +
                            "• شناختی کارڈ تحفظ: آپ کا مکمل CNIC کبھی محفوظ نہیں کیا جاتا، صرف XXXXX-*******-X صارف نام اور ضلع محفوظ ہوتا ہے۔\n" +
                            "• کلاؤڈ سنک: صرف آپ کی مرضی سے Google (Gmail) سائن اِن پر آپ کا پروفائل محفوظ ہوتا ہے۔\n" +
                            "• سچائی کی ضمانت: کوئی جعلی بل ریکارڈ یا CNIC کنکشن نتیجہ نہیں بنایا جاتا۔"
                    else
                        "• Local-First Storage: Meter profiles, daily readings, tariff customizations, and saved bills stay inside your device's Room database.\n" +
                            "• Masked CNIC Privacy: Your raw 13-digit CNIC is never stored; only XXXXX-*******-X and NADRA district hint are kept.\n" +
                            "• Optional Gmail Sync: Cloud profile sync occurs strictly under your own authenticated Google account.\n" +
                            "• Zero Fabrication: Bijli Hisab never generates fake official bills or unverified CNIC connection lists.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(if (isUrdu) "بند کریں" else "Close")
                }
            }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            containerColor = cs.surface,
            titleContentColor = cs.onSurface,
            textContentColor = cs.onSurface,
            title = { Text(if (isUrdu) "شرائطِ استعمال اور قانونی وضاحت" else "Terms of Use & Disclaimers") },
            text = {
                Text(
                    text = if (isUrdu)
                        "• غیر سرکاری حیثیت: بجلی حساب کسی سرکاری ڈسکو (LESCO, MEPCO, KE وغیرہ) یا نیپرا کی آفیشل ایپ نہیں ہے۔\n" +
                            "• تخمینی حساب و سولر: ٹیرف سلیب، FPA، QTR اور سولر لاگت/بچت معلوماتی تخمینے ہیں؛ اصل قیمت اور بل سرکاری ڈسکو و منظور شدہ انسٹالر کے مطابق ہوں گے۔\n" +
                            "• اے آئی معاونت: بل اسکین اور اسسٹنٹ کے جوابات صرف رہنمائی کے لیے ہیں؛ محفوظ کرنے سے پہلے تمام اعداد و شمار خود چیک کریں۔"
                    else
                        "• Independent Companion: Bijli Hisab is an independent utility companion and is not affiliated with LESCO, MEPCO, KE, PITC, or NEPRA.\n" +
                            "• Indicative Estimates: Tariff slabs, FPA/QTR breakdowns, and solar costs/payback figures are indicative estimates; always rely on your official DISCO bill and AEDB-certified quotes.\n" +
                            "• AI Extraction & Advice: Always verify scanned bill values and AI suggestions before making financial or billing decisions.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) {
                    Text(if (isUrdu) "بند کریں" else "Close")
                }
            }
        )
    }

    if (showDeleteAllConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAllConfirm = false },
            containerColor = cs.surface,
            titleContentColor = cs.onSurface,
            textContentColor = cs.onSurface,
            title = { Text(if (isUrdu) "تمام مقامی ڈیٹا حذف کریں؟" else "Delete All Local Data?") },
            text = {
                Text(
                    if (isUrdu)
                        "یہ عمل آپ کی تمام محفوظ میٹر ریڈنگز، بل ریکارڈز، CNIC صارف نام اور کسٹم ٹیرف تبدیلیاں مستقل طور پر حذف کر دے گا۔"
                    else
                        "This permanently deletes all saved meter readings, bill history records, masked CNIC username, and custom tariff overrides on this device."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAllData()
                        showDeleteAllConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.coral, contentColor = cs.onError)
                ) { Text(if (isUrdu) "حذف کریں" else "Delete All") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllConfirm = false }) {
                    Text(if (isUrdu) "منسوخ" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun AddMeterProfileDialog(
    isUrdu: Boolean,
    defaultDisco: DiscoCompany,
    onDismiss: () -> Unit,
    onSave: (MeterProfileEntity) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    var label by remember { mutableStateOf("") }
    var refNo by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var disco by remember { mutableStateOf(defaultDisco) }
    var category by remember { mutableStateOf(ConsumerCategory.NON_PROTECTED) }
    var budget by remember { mutableStateOf("15000") }
    var dueDay by remember { mutableStateOf("22") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surface,
        titleContentColor = cs.onSurface,
        textContentColor = cs.onSurface,
        title = { Text(if (isUrdu) "نیا میٹر پروفائل شامل کریں" else "Add Meter Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(if (isUrdu) "میٹر کا نام (مثلاً اوپر والا پورشن)" else "Meter Name (e.g. Upper Floor)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(if (isUrdu) "میٹر کی جگہ / پتہ" else "Meter Installation Location") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = refNo,
                    onValueChange = { refNo = it },
                    label = { Text(if (isUrdu) "14 ہندسوں کا ریفرنس نمبر (اختیاری)" else "14-digit Reference No (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(DiscoCompany.LESCO, DiscoCompany.MEPCO, DiscoCompany.IESCO, DiscoCompany.KE).forEach { d ->
                        FilterChip(selected = disco == d, onClick = { disco = d }, label = { Text(d.code) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ConsumerCategory.entries.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.titleEn) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = budget,
                        onValueChange = { budget = it.filter { ch -> ch.isDigit() } },
                        label = { Text(if (isUrdu) "بجٹ PKR" else "Budget PKR") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dueDay,
                        onValueChange = { dueDay = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text(if (isUrdu) "آخری تاریخ" else "Due Day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        MeterProfileEntity(
                            label = label.ifBlank { "${disco.code} Meter" },
                            referenceNumber = refNo.trim(),
                            discoCode = disco.code,
                            categoryCode = category.code,
                            meterLocation = location.trim(),
                            lastReadingDateMillis = System.currentTimeMillis(),
                            monthlyBudgetPkr = budget.toDoubleOrNull() ?: 15000.0,
                            dueDayOfMonth = (dueDay.toIntOrNull() ?: 22).coerceIn(1, 28)
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ext.cyan, contentColor = cs.onPrimary)
            ) { Text(if (isUrdu) "محفوظ کریں" else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isUrdu) "منسوخ" else "Cancel") }
        }
    )
}

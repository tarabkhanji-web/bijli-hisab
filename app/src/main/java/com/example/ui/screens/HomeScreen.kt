package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppLanguage
import com.example.domain.tariff.CnicRegionInsight
import com.example.domain.tariff.DiscoCompany
import com.example.ui.MainUiState
import com.example.ui.components.AnimatedEnergyLine
import com.example.ui.components.BijliCard
import com.example.ui.components.BijliHisabLogo
import com.example.ui.components.ChartDataPoint
import com.example.ui.components.DemoDataBanner
import com.example.ui.components.InteractiveConsumptionChart
import com.example.ui.components.QuickActionTile
import com.example.ui.components.QuickCnicResolveDialog
import com.example.ui.components.ReadAloudButton
import com.example.ui.components.RevealSection
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateFull
import com.example.ui.components.formatDateShort
import com.example.ui.components.formatPkr
import com.example.ui.components.rememberAnimatedCounter
import com.example.ui.components.sourceDisplayLabel
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BijliTheme
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MonoMetricsFontFamily
import com.example.ui.theme.SecondaryNavy
import com.example.ui.theme.UrduScriptFontFamily
import com.example.util.rememberVoiceReadAloud
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: MainUiState,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenZoneSwitcher: () -> Unit,
    onClearDemoData: () -> Unit,
    onQuickBillLookup: (DiscoCompany, String) -> Unit,
    onNavigateToCalculator: () -> Unit,
    onNavigateToBillLookup: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onNavigateToMeter: () -> Unit,
    onNavigateToScanner: () -> Unit,
    onNavigateToBillHistory: () -> Unit,
    onNavigateToSmartAnalysis: () -> Unit,
    onNavigateToAssistant: () -> Unit,
    onNavigateToSolar: () -> Unit,
    onNavigateToServices: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onVerifyCnicAndSwitch: (String) -> CnicRegionInsight?,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val strings = AppStrings.forLanguage(state.preferences.language)
    val isUrdu = state.preferences.language == AppLanguage.URDU
    val voiceController = rememberVoiceReadAloud()

    val activeMeter = state.activeMeter
    val activeDisco = state.scopedDisco
    val activeZone = state.activeZone
    val currentBill = state.currentEstimatedBreakdown
    val forecastBill = state.predicted30DayBreakdown
    val budgetPkr = activeMeter?.monthlyBudgetPkr ?: 15000.0
    val estimatedAmount = currentBill?.totalEstimatedBillPkr ?: 0.0
    val budgetProgress = (estimatedAmount / budgetPkr.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1.2f)
    val overBudget = estimatedAmount > budgetPkr

    val animatedCycleUnits = rememberAnimatedCounter(state.currentCycleUnits, "home_units")
    val animatedBillPkr = rememberAnimatedCounter(estimatedAmount.roundToInt(), "home_bill")

    var homeRefNo by remember(activeMeter?.referenceNumber) { mutableStateOf(activeMeter?.referenceNumber.orEmpty()) }
    var homeCustomerId by remember { mutableStateOf("") }
    var showQuickCnicDialog by remember { mutableStateOf(false) }

    val chartPoints = remember(state.readings) {
        state.readings
            .take(14)
            .reversed()
            .map {
                ChartDataPoint(
                    label = formatDateShort(it.readingDateMillis),
                    units = it.unitsUsedDelta,
                    isDemo = it.isDemoData
                )
            }
    }

    val lastReadingDateMillis = activeMeter?.lastReadingDateMillis?.takeIf { it > 0L }
        ?: state.previousReading?.readingDateMillis
    val lastReadingDateText = lastReadingDateMillis?.let { formatDateFull(it) }
        ?: if (isUrdu) "درج نہیں" else "Not logged"
    val meterLocationText = activeMeter?.meterLocation?.ifBlank { null }
        ?: if (isUrdu) activeZone.citiesUr.substringBefore("،") else activeZone.citiesEn.substringBefore(",")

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
            // 1. Branded Header Bar: Logo, Stacked Bilingual Name, Theme, Scoped Zone Switcher, Urdu/EN
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BijliHisabLogo(size = 42.dp)
                        Column {
                            Text(
                                text = "بجلی حساب",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = UrduScriptFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = cs.onBackground,
                                maxLines = 1
                            )
                            Text(
                                text = "Bijli Hisab",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = ext.cyan,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onToggleTheme)
                                .testTag("theme_toggle_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, cs.outline)
                        ) {
                            Box(
                                modifier = Modifier.padding(9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (state.preferences.isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (state.preferences.isDarkMode) "Switch to Light Mode" else "Switch to Dark Mode",
                                    tint = ext.amber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Active Scoped DISCO / Zone Mode Switcher
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenZoneSwitcher)
                                .testTag("home_zone_switcher"),
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "Switch Region or DISCO",
                                    tint = ext.cyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = activeDisco.code,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )
                            }
                        }

                        // Bilingual Toggle (Urdu / EN)
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onToggleLanguage)
                                .testTag("language_toggle_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = ext.cyanContainer,
                            border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = "Toggle Urdu or English",
                                    tint = ext.cyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = state.preferences.language.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cs.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // 2. Demo Banner
            if (state.isShowingDemoData) {
                item {
                    DemoDataBanner(
                        message = strings.demoBannerText,
                        actionLabel = strings.clearDemo,
                        onClearDemo = onClearDemoData
                    )
                }
            }

            // 3. Branded Hero Card with Pakistan Electricity Background Art & Voice Read-Aloud
            item {
                RevealSection {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = DeepNavy,
                        border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.55f))
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_pakistan_electricity_bg),
                                contentDescription = "Pakistan smart electricity grid and solar infrastructure",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .alpha(0.45f)
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                DeepNavy.copy(alpha = 0.72f),
                                                SecondaryNavy.copy(alpha = 0.90f)
                                            )
                                        )
                                    )
                            )

                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        text = "${activeDisco.code} • ${if (isUrdu) activeZone.provinceUr else activeZone.provinceEn}",
                                        containerColor = ext.cyanContainer,
                                        contentColor = ext.cyan
                                    )
                                    ReadAloudButton(
                                        isSpeaking = voiceController.isSpeaking && voiceController.activeTag == "hero",
                                        listenLabel = strings.listenAloud,
                                        stopLabel = strings.stopAloud,
                                        onClick = {
                                            val speech = if (isUrdu) {
                                                "بجلی حساب میں خوش آمدید۔ آپ کا فعال زون ${activeDisco.code} ہے۔ موجودہ تخمینی بل ${animatedBillPkr} روپے اور یونٹس ${animatedCycleUnits} ہیں۔ آپ یہاں سے بل کی درستگی چیک، گزشتہ سال کے ریٹ کا موازنہ اور سرکاری بل دیکھ سکتے ہیں۔"
                                            } else {
                                                "Welcome to Bijli Hisab. Your active DISCO zone is ${activeDisco.code}. Your current estimated bill is $animatedBillPkr rupees for $animatedCycleUnits units. Use these tools to check bill accuracy, compare rates against last year, and inspect meter readings."
                                            }
                                            voiceController.speakOrStop("hero", speech, isUrdu)
                                        },
                                        modifier = Modifier.testTag("home_read_aloud_button")
                                    )
                                }

                                Text(
                                    text = strings.heroHeading,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = if (isUrdu) UrduScriptFontFamily else MaterialTheme.typography.headlineMedium.fontFamily
                                    ),
                                    color = CleanWhite
                                )
                                Text(
                                    text = strings.heroSubheading,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CleanWhite.copy(alpha = 0.86f)
                                )

                                AnimatedEnergyLine(modifier = Modifier.padding(vertical = 2.dp))

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onNavigateToBillLookup,
                                        colors = ButtonDefaults.buttonColors(containerColor = ext.cyan, contentColor = DeepNavy),
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("hero_check_bill")
                                    ) {
                                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(strings.ctaCheckBill, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                                    }
                                    OutlinedButton(
                                        onClick = onOpenQrScanner,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.green),
                                        border = BorderStroke(1.dp, ext.green.copy(alpha = 0.7f)),
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("hero_scan_qr")
                                    ) {
                                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(strings.ctaScanQr, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                                    }
                                }

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = onNavigateToSolar,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.amber),
                                        border = BorderStroke(1.dp, ext.amber.copy(alpha = 0.7f)),
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("hero_explore_solar")
                                    ) {
                                        Icon(Icons.Rounded.SolarPower, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(strings.ctaExploreSolar, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                                    }
                                    OutlinedButton(
                                        onClick = onNavigateToCalculator,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CleanWhite),
                                        border = BorderStroke(1.dp, CleanWhite.copy(alpha = 0.45f)),
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("hero_calc_units")
                                    ) {
                                        Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(strings.ctaCalculateUnits, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Consumer Identity & Active Meter Location/Date Card (Gmail + CNIC Username + Zone + Meter Location + Exact Reading Date)
            item {
                BijliCard(highlightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isUrdu) "صارف اکاؤنٹ اور میٹر شناخت" else "Consumer Identity & Meter Details",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                            Text(
                                text = "${activeDisco.code} • ${if (isUrdu) activeZone.provinceUr else activeZone.provinceEn}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.cyan
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenZoneSwitcher,
                            border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.55f)),
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("identity_switch_zone_button")
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp), tint = ext.cyan)
                            Spacer(Modifier.width(4.dp))
                            Text(strings.switchZoneLabel, style = MaterialTheme.typography.labelSmall, color = ext.cyan)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = cs.outline.copy(alpha = 0.5f))
                    Spacer(Modifier.height(10.dp))

                    IdentityDetailRow(
                        icon = Icons.Rounded.AccountCircle,
                        accent = ext.cyan,
                        label = strings.gmailAccountLabel,
                        value = if (state.authEmail.isNotBlank()) state.authEmail
                        else if (isUrdu) "پروفائل میں جی میل سائن اِن کریں" else "Tap to link Gmail in Profile",
                        onClick = onNavigateToProfile
                    )
                    Spacer(Modifier.height(8.dp))
                    IdentityDetailRow(
                        icon = Icons.Rounded.Badge,
                        accent = ext.amber,
                        label = strings.cnicUsernameLabel,
                        value = if (state.preferences.userCnicMasked.isNotBlank()) {
                            val cityPart = listOf(state.preferences.cnicDistrict, state.preferences.cnicProvince)
                                .filter { it.isNotBlank() }
                                .joinToString(", ")
                            if (cityPart.isNotBlank()) "${state.preferences.userCnicMasked} ($cityPart)"
                            else state.preferences.userCnicMasked
                        } else {
                            if (isUrdu) "شناختی کارڈ درج کر کے فوری ڈسکو منتخب کریں" else "Tap to enter CNIC & auto-switch DISCO"
                        },
                        onClick = { showQuickCnicDialog = true }
                    )
                    Spacer(Modifier.height(8.dp))
                    IdentityDetailRow(
                        icon = Icons.Rounded.Pin,
                        accent = ext.green,
                        label = if (isUrdu) "ریفرنس نمبر (${activeDisco.code})" else "Reference No (${activeDisco.code})",
                        value = activeMeter?.referenceNumber?.ifBlank { null }
                            ?: if (isUrdu) "ابھی درج نہیں" else "Not set yet",
                        onClick = onNavigateToMeter
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f)) {
                            IdentityDetailRow(
                                icon = Icons.Rounded.LocationOn,
                                accent = ext.cyan,
                                label = strings.meterLocationLabel,
                                value = meterLocationText,
                                onClick = onNavigateToMeter
                            )
                        }
                        Box(Modifier.weight(1f)) {
                            IdentityDetailRow(
                                icon = Icons.Rounded.CalendarToday,
                                accent = ext.green,
                                label = strings.lastReadingDateLabel,
                                value = lastReadingDateText,
                                onClick = onNavigateToMeter
                            )
                        }
                    }
                }
            }

            // 5. Current Month Rate vs Same Month Last Year Comparison Card
            state.yearlyRateComparison?.let { rateComp ->
                item {
                    val isUp = rateComp.deltaPerUnitPkr >= 0.0
                    BijliCard(onClick = onNavigateToSmartAnalysis) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, tint = ext.amber)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = strings.rateComparisonTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                            }
                            StatusPill(
                                text = String.format(Locale.US, "%+.1f%%", rateComp.deltaPercent),
                                containerColor = if (isUp) ext.amberContainer else ext.greenContainer,
                                contentColor = if (isUp) ext.amber else ext.green
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricMiniCard(
                                title = rateComp.currentMonthLabel,
                                value = String.format(Locale.US, "PKR %.2f/u", rateComp.currentEffectiveRatePkr),
                                subtext = "${rateComp.disco.code} (${rateComp.comparisonUnits} u)",
                                accent = ext.cyan,
                                modifier = Modifier.weight(1f)
                            )
                            MetricMiniCard(
                                title = rateComp.previousYearSameMonthLabel,
                                value = String.format(Locale.US, "PKR %.2f/u", rateComp.previousYearReferenceRatePkr),
                                subtext = if (isUrdu) "پچھلا سال ریفرنس" else "Last year ref.",
                                accent = ext.amber,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (isUrdu) rateComp.summaryUr else rateComp.summaryEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                        if (rateComp.isBillAlignedWithCurrentRate != null) {
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (rateComp.isBillAlignedWithCurrentRate) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = if (rateComp.isBillAlignedWithCurrentRate) ext.green else ext.coral,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (rateComp.isBillAlignedWithCurrentRate) {
                                        if (isUrdu) "حالیہ بل موجودہ ریٹ کے مطابق درست ہے" else "Latest bill matches current tariff band"
                                    } else {
                                        if (isUrdu) "حالیہ بل میں فرق پایا گیا — رپورٹس میں جانچیں" else "Discrepancy detected — inspect in Fair Analyzer"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (rateComp.isBillAlignedWithCurrentRate) ext.green else ext.coral
                                )
                            }
                        }
                    }
                }
            }

            // 6. Quick Electricity Bill Check Card (Strictly Scoped to Active DISCO)
            item {
                BijliCard(highlightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(strings.quickBillCheckTitle, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                            Text(
                                text = "${activeDisco.fullNameEn} • ${if (isUrdu) activeZone.citiesUr else activeZone.citiesEn}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenZoneSwitcher),
                            color = ext.cyanContainer,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "${activeDisco.code} • ${strings.switchZoneLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ext.cyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = homeRefNo,
                        onValueChange = { homeRefNo = it },
                        label = {
                            Text(
                                if (activeDisco == DiscoCompany.KE)
                                    (if (isUrdu) "کے-الیکٹرک اکاؤنٹ نمبر (13 ہندسے)" else "KE Account No (13 digits)")
                                else
                                    (if (isUrdu) "${activeDisco.code} کا 14 ہندسوں کا ریفرنس نمبر" else "${activeDisco.code} 14-Digit Reference Number")
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            IconButton(onClick = onOpenQrScanner) {
                                Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scan QR", tint = ext.cyan)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("home_quick_ref_input")
                    )
                    if (activeDisco.supportsCustomerId) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = homeCustomerId,
                            onValueChange = { homeCustomerId = it.filter { ch -> ch.isDigit() }.take(12) },
                            label = { Text(if (isUrdu) "کسٹمر آئی ڈی (اختیاری)" else "Customer ID (Optional)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onQuickBillLookup(activeDisco, homeRefNo) },
                            colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                            modifier = Modifier.weight(1.3f).minimumInteractiveComponentSize().testTag("home_quick_check_submit")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.ctaCheckBill, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showQuickCnicDialog = true },
                            modifier = Modifier.weight(0.9f).minimumInteractiveComponentSize().testTag("home_cnic_option_button")
                        ) {
                            Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isUrdu) "شناختی کارڈ" else "CNIC", maxLines = 1)
                        }
                    }
                }
            }

            // 7. Clear Home Feature Guide (Explaining What Each Tool Does)
            item {
                BijliCard {
                    Text(
                        text = if (isUrdu) "یہ ایپ آپ کے بل کی جانچ میں کیسے مدد کرتی ہے؟" else "How Bijli Hisab Verifies Your Bill",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    val guides = if (isUrdu) {
                        listOf(
                            "• بل کیلکولیٹر: اپنے یونٹس درج کر کے تمام سرکاری سلیب، FPA، QTR اور GST کا صحیح حساب لگائیں۔",
                            "• ریفرنس اور کیو آر اسکین: 14 ہندسوں کے ریفرنس نمبر یا کیمرے سے QR اسکین کر کے فوراً اصل ڈسکو بل کھولیں۔",
                            "• ریٹ کا موازنہ: موجودہ مہینے اور پچھلے سال کے اسی مہینے کے فی یونٹ ریٹ کا فرق دیکھیں۔",
                            "• میٹر لوکیشن اور تاریخ: اپنے میٹر کی صحیح جگہ، آخری ریڈنگ کی تاریخ اور یومیہ کھپت محفوظ رکھیں۔"
                        )
                    } else {
                        listOf(
                            "• Bill Calculator: Enter your meter units to verify exact slab charges, FPA, QTR & GST against NEPRA rules.",
                            "• Reference & QR Lookup: Check your authentic DISCO bill directly using your 14-digit Reference No. or QR code.",
                            "• Year-over-Year Rate Check: Compare this month's per-unit cost against last year's same-month baseline.",
                            "• Meter Location & Exact Date: Keep your meter installation address and exact reading dates organized."
                        )
                    }
                    guides.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }

            // 8. Smart Meter Live Overview Card with Animated Counters
            item {
                BijliCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.welcomeTitle, style = MaterialTheme.typography.titleMedium, color = cs.onSurfaceVariant)
                        StatusPill("${strings.estimateBadge} • ${activeDisco.code}", containerColor = ext.cyanContainer, contentColor = ext.cyan)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(strings.estimatedBill, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                            Text(
                                text = formatPkr(animatedBillPkr.toDouble()),
                                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = MonoMetricsFontFamily),
                                color = cs.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(strings.currentMonthUnits, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ext.green, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "$animatedCycleUnits kWh",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoMetricsFontFamily),
                                    color = ext.green
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (overBudget) "Budget Exceeded (${formatPkr(budgetPkr)})" else "Budget Target: ${formatPkr(budgetPkr)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (overBudget) ext.coral else cs.onSurfaceVariant
                        )
                        Text(
                            text = "${(budgetProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (overBudget) ext.coral else ext.green
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { budgetProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                        color = if (overBudget) ext.coral else ext.green,
                        trackColor = cs.surfaceVariant
                    )
                    if (state.preferences.dueDateRemindersEnabled && activeMeter != null) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = ext.amber, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Due Day: ${activeMeter.dueDayOfMonth}th • Ref: ${activeMeter.referenceNumber.ifBlank { "Not set" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 9. Three Compact Metrics Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricMiniCard(
                        title = strings.dailyAverage,
                        value = String.format(Locale.US, "%.1f kWh", state.dailyAverageUnits),
                        subtext = "per day",
                        accent = ext.cyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniCard(
                        title = strings.previousReading,
                        value = state.previousReading?.let { "${it.readingKwh}" } ?: "--",
                        subtext = state.previousReading?.let { formatDateShort(it.readingDateMillis) } ?: "No log",
                        accent = cs.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniCard(
                        title = strings.nextBillPrediction,
                        value = formatPkr(forecastBill?.totalEstimatedBillPkr ?: 0.0),
                        subtext = "${state.predicted30DayUnits} kWh est.",
                        accent = ext.green,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 10. Complete Electricity & Solar Services Quick Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.quickActions, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile(
                            label = strings.electricityServicesShort,
                            icon = Icons.Rounded.SupportAgent,
                            accentColor = ext.cyan,
                            testTag = "quick_elec_services",
                            onClick = onNavigateToServices,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            label = strings.solarCenterShort,
                            icon = Icons.Rounded.SolarPower,
                            accentColor = ext.amber,
                            testTag = "quick_solar_center",
                            onClick = onNavigateToSolar,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            label = strings.smartAnalysisShort,
                            icon = Icons.Rounded.Balance,
                            accentColor = ext.green,
                            testTag = "quick_smart_analysis",
                            onClick = onNavigateToSmartAnalysis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile(
                            label = strings.logReading,
                            icon = Icons.Rounded.AddCircle,
                            accentColor = ext.green,
                            testTag = "quick_log_reading",
                            onClick = onNavigateToMeter,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            label = strings.scanBillAi,
                            icon = Icons.Rounded.DocumentScanner,
                            accentColor = ext.cyan,
                            testTag = "quick_scan_bill",
                            onClick = onNavigateToScanner,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            label = strings.askAi,
                            icon = Icons.Rounded.AutoAwesome,
                            accentColor = ext.amber,
                            testTag = "quick_ask_ai",
                            onClick = onNavigateToAssistant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile(
                            label = if (isUrdu) "بل ہسٹری" else "Bill History",
                            icon = Icons.Rounded.History,
                            accentColor = ext.cyan,
                            testTag = "quick_bill_history",
                            onClick = onNavigateToBillHistory,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            label = if (isUrdu) "بجلی بچت" else "Energy Saving",
                            icon = Icons.Rounded.Lightbulb,
                            accentColor = ext.green,
                            testTag = "quick_energy_saving",
                            onClick = onNavigateToAssistant,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            label = if (isUrdu) "مدد و رابطہ" else "Help & Support",
                            icon = Icons.AutoMirrored.Rounded.HelpOutline,
                            accentColor = ext.amber,
                            testTag = "quick_help_support",
                            onClick = onNavigateToServices,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 11. Recent Activity & Latest Bill Snapshot
            if (state.bills.isNotEmpty()) {
                item {
                    val latestBill = state.bills.first()
                    BijliCard(onClick = onNavigateToSmartAnalysis) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(strings.recentReadings, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                Text(
                                    "${latestBill.discoCode} • ${latestBill.billingMonthLabel} (${latestBill.unitsKwh} kWh)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    formatPkr(latestBill.totalAmountPkr),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoMetricsFontFamily),
                                    color = ext.cyan
                                )
                            }
                            StatusPill(
                                text = sourceDisplayLabel(latestBill.sourceType, isUrdu),
                                containerColor = ext.cyanContainer,
                                contentColor = ext.cyan
                            )
                        }
                    }
                }
            }

            // 12. Consumption Chart
            item {
                BijliCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, tint = ext.green, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.consumptionTrend, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        }
                        Text("Tap bar to inspect", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(12.dp))
                    InteractiveConsumptionChart(points = chartPoints)
                }
            }

            // 13. Saving Suggestions with Read-Aloud
            item {
                val slabWarning = state.currentCycleUnits in 170..200
                val dynamicTips = if (isUrdu) {
                    buildList {
                        if (slabWarning) add("خبردار: آپ ${state.currentCycleUnits} یونٹ پر ہیں۔ 200 یونٹس سے کم رہنے پر بل میں بڑا اضافہ بچ سکتا ہے۔")
                        add("انورٹر اے سی کو 26 ڈگری پر رکھیں اور پنکھا ساتھ چلائیں۔")
                        add("شام 6 سے رات 10 بجے تک استری، واٹر موٹر اور اوون کے استعمال سے گریز کریں۔")
                    }
                } else {
                    buildList {
                        if (slabWarning) add("Protected Cliff Alert: You are at ${state.currentCycleUnits} units. Staying under 200 units avoids a major slab jump.")
                        add("Set inverter AC to 26°C and run ceiling fans to cut peak-hour load by up to 25%.")
                        add("Avoid running water pumps, irons, and microwaves during evening peak hours (6 PM – 10 PM).")
                    }
                }
                BijliCard(highlightBorder = slabWarning) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (slabWarning) ext.amberContainer else ext.greenContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (slabWarning) Icons.Rounded.Warning else Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = if (slabWarning) ext.amber else ext.green,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(strings.savingTips, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        }
                        ReadAloudButton(
                            isSpeaking = voiceController.isSpeaking && voiceController.activeTag == "tips",
                            listenLabel = strings.listenAloud,
                            stopLabel = strings.stopAloud,
                            onClick = {
                                voiceController.speakOrStop("tips", dynamicTips.joinToString(". "), isUrdu)
                            }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    dynamicTips.forEach { tip ->
                        Text("• $tip", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 3.dp))
                    }
                }
            }

            // 14. Announcements, FAQ, Support & Footer
            item { HomeAnnouncementsCard(isUrdu = isUrdu, strings = strings) }
            item { HomeFaqCard(isUrdu = isUrdu, strings = strings) }
            item {
                HomeSupportAndFooterCard(
                    isUrdu = isUrdu,
                    strings = strings,
                    activeDisco = activeDisco,
                    onOpenServices = onNavigateToServices
                )
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showQuickCnicDialog) {
        QuickCnicResolveDialog(
            isUrdu = isUrdu,
            onDismiss = { showQuickCnicDialog = false },
            onVerifyAndSwitch = { raw -> onVerifyCnicAndSwitch(raw) },
            onProceedToBillLookup = onNavigateToBillLookup
        )
    }
}

@Composable
private fun IdentityDetailRow(
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = cs.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = cs.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun MetricMiniCard(
    title: String,
    value: String,
    subtext: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoMetricsFontFamily),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(subtext, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

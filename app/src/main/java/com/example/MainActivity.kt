package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SolarPower
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.data.local.AppLanguage
import com.example.ui.BijliViewModel
import com.example.ui.components.BijliSplashOverlay
import com.example.ui.components.QrCameraScannerSheet
import com.example.ui.components.ZoneSwitcherSheet
import com.example.ui.i18n.AppStrings
import com.example.ui.screens.BillCheckContainerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.InsightsTab
import com.example.ui.screens.OnboardingVoiceScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SolarCenterScreen
import com.example.ui.theme.BijliHisabTheme
import com.example.ui.theme.BijliTheme
import kotlinx.coroutines.delay

object AppRoutes {
    const val HOME = "home"
    const val ELECTRICITY = "electricity"
    const val SOLAR = "solar"
    const val REPORTS = "reports"
    const val PROFILE = "profile"
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            BijliHisabApp()
        }
    }
}

@Composable
fun BijliHisabApp(
    viewModel: BijliViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val qrScanState by viewModel.qrScanState.collectAsStateWithLifecycle()
    val predictionState by viewModel.predictionState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatSending by viewModel.isChatSending.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()

    val isUrdu = state.preferences.language == AppLanguage.URDU
    val strings = AppStrings.forLanguage(state.preferences.language)

    BijliHisabTheme(darkTheme = state.preferences.isDarkMode) {
        val cs = MaterialTheme.colorScheme
        val ext = BijliTheme.extended

        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.HOME
        val snackbarHostState = remember { SnackbarHostState() }

        var insightsInitialTab by remember { mutableStateOf(InsightsTab.SCANNER) }
        var electricityInitialMode by remember { mutableIntStateOf(0) }
        var expandServicesInitially by remember { mutableStateOf(false) }
        var showQrScanner by remember { mutableStateOf(false) }
        var showZoneSwitcher by remember { mutableStateOf(false) }
        var showSplash by remember { mutableStateOf(true) }

        LaunchedEffect(Unit) {
            delay(650L)
            showSplash = false
        }

        LaunchedEffect(state.snackMessage) {
            val msg = state.snackMessage
            if (msg != null) {
                snackbarHostState.showSnackbar(msg)
                viewModel.consumeSnackMessage()
            }
        }

        val destinations = listOf(
            NavDestinationItem(AppRoutes.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home),
            NavDestinationItem(AppRoutes.ELECTRICITY, strings.navElectricity, Icons.Rounded.ElectricBolt, Icons.Outlined.ElectricBolt),
            NavDestinationItem(AppRoutes.SOLAR, strings.navSolar, Icons.Rounded.SolarPower, Icons.Outlined.SolarPower),
            NavDestinationItem(AppRoutes.REPORTS, strings.navReports, Icons.Rounded.Assessment, Icons.Outlined.Assessment),
            NavDestinationItem(AppRoutes.PROFILE, strings.navProfile, Icons.Rounded.Person, Icons.Outlined.Person)
        )

        fun navigateToTab(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        CompositionLocalProvider(
            LocalLayoutDirection provides if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!showSplash && !state.preferences.hasCompletedOnboarding) {
                    OnboardingVoiceScreen(
                        initialLanguage = state.preferences.language,
                        initialDisco = state.scopedDisco,
                        voiceIntroEnabled = state.preferences.voiceIntroEnabled,
                        onSelectLanguage = viewModel::setLanguage,
                        onCompleteOnboarding = { lang, zone, optionalCnic ->
                            viewModel.completeOnboarding(lang, zone, optionalCnic)
                        }
                    )
                } else {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = cs.background,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            NavigationBar(
                                containerColor = cs.surface,
                                contentColor = cs.onSurface,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                destinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = dest.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ext.cyan,
                                            selectedTextColor = ext.cyan,
                                            indicatorColor = ext.cyanContainer,
                                            unselectedIconColor = cs.onSurfaceVariant,
                                            unselectedTextColor = cs.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${dest.route}")
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.HOME,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            composable(AppRoutes.HOME) {
                                HomeScreen(
                                    state = state,
                                    onToggleLanguage = viewModel::toggleLanguage,
                                    onToggleTheme = viewModel::toggleThemeMode,
                                    onOpenZoneSwitcher = { showZoneSwitcher = true },
                                    onClearDemoData = viewModel::clearDemoData,
                                    onQuickBillLookup = { disco, ref ->
                                        viewModel.prepareLookupFromHome(disco, ref)
                                        electricityInitialMode = 0
                                        navigateToTab(AppRoutes.ELECTRICITY)
                                    },
                                    onNavigateToCalculator = {
                                        electricityInitialMode = 1
                                        navigateToTab(AppRoutes.ELECTRICITY)
                                    },
                                    onNavigateToBillLookup = {
                                        electricityInitialMode = 0
                                        navigateToTab(AppRoutes.ELECTRICITY)
                                    },
                                    onOpenQrScanner = {
                                        viewModel.clearQrScanState()
                                        showQrScanner = true
                                    },
                                    onNavigateToMeter = {
                                        electricityInitialMode = 2
                                        navigateToTab(AppRoutes.ELECTRICITY)
                                    },
                                    onNavigateToScanner = {
                                        insightsInitialTab = InsightsTab.SCANNER
                                        navigateToTab(AppRoutes.REPORTS)
                                    },
                                    onNavigateToBillHistory = {
                                        insightsInitialTab = InsightsTab.REPORTS
                                        navigateToTab(AppRoutes.REPORTS)
                                    },
                                    onNavigateToSmartAnalysis = {
                                        insightsInitialTab = InsightsTab.FAIR_ANALYZER
                                        navigateToTab(AppRoutes.REPORTS)
                                    },
                                    onNavigateToAssistant = {
                                        insightsInitialTab = InsightsTab.ASSISTANT
                                        navigateToTab(AppRoutes.REPORTS)
                                    },
                                    onNavigateToSolar = {
                                        navigateToTab(AppRoutes.SOLAR)
                                    },
                                    onNavigateToServices = {
                                        expandServicesInitially = true
                                        navigateToTab(AppRoutes.PROFILE)
                                    },
                                    onNavigateToProfile = {
                                        navigateToTab(AppRoutes.PROFILE)
                                    },
                                    onVerifyCnicAndSwitch = { raw -> viewModel.saveCnicUsername(raw, autoSwitchZone = true) },
                                    modifier = Modifier.statusBarsPadding()
                                )
                            }
                            composable(AppRoutes.ELECTRICITY) {
                                BillCheckContainerScreen(
                                    state = state,
                                    initialMode = electricityInitialMode,
                                    onOpenZoneSwitcher = { showZoneSwitcher = true },
                                    onSwitchZone = viewModel::switchScopedZone,
                                    onSaveCnicUsername = viewModel::saveCnicUsername,
                                    onSelectCalcCategory = viewModel::updateCalcCategory,
                                    onCalcUnitsChange = viewModel::updateCalcUnits,
                                    onCalcTouSplitChange = viewModel::updateCalcTouSplit,
                                    onCalcPeakUnitsChange = viewModel::updateCalcPeakUnits,
                                    onCalcOffPeakUnitsChange = viewModel::updateCalcOffPeakUnits,
                                    onCalcBillingDaysChange = viewModel::updateCalcBillingDays,
                                    onSaveCalcToHistory = viewModel::saveCurrentCalculationToHistory,
                                    onSaveCustomTariff = viewModel::saveCustomTariff,
                                    onResetTariff = viewModel::resetTariffToDefault,
                                    onLookupReferenceChange = viewModel::updateLookupReference,
                                    onLookupCustomerIdChange = viewModel::updateLookupCustomerId,
                                    onOpenOfficialPortal = viewModel::openOfficialBillPortal,
                                    onClosePortal = viewModel::closeOfficialBillPortal,
                                    onOpenQrScanner = {
                                        viewModel.clearQrScanState()
                                        showQrScanner = true
                                    },
                                    onNavigateToUploadScanner = {
                                        insightsInitialTab = InsightsTab.SCANNER
                                        navigateToTab(AppRoutes.REPORTS)
                                    },
                                    onAddMeterReading = viewModel::addMeterReading,
                                    onUpdateMeterDetails = viewModel::updateMeterDetails,
                                    onDeleteReading = viewModel::deleteReading,
                                    onClearDemoData = viewModel::clearDemoData
                                )
                            }
                            composable(AppRoutes.SOLAR) {
                                SolarCenterScreen(
                                    state = state,
                                    onUpdateSolarState = viewModel::updateSolarState,
                                    onBack = null,
                                    modifier = Modifier.statusBarsPadding()
                                )
                            }
                            composable(AppRoutes.REPORTS) {
                                InsightsScreen(
                                    state = state,
                                    initialTab = insightsInitialTab,
                                    scanState = scanState,
                                    predictionState = predictionState,
                                    chatMessages = chatMessages,
                                    isChatSending = isChatSending,
                                    chatError = chatError,
                                    onScanBitmap = viewModel::scanBillImage,
                                    onScanPdfUri = viewModel::scanPdfBillUri,
                                    onClearScan = viewModel::clearScanResult,
                                    onSaveVerifiedScannedBill = viewModel::saveVerifiedScannedBill,
                                    onLoadInCalculator = { disco, units ->
                                        viewModel.loadBillIntoCalculator(disco, units)
                                        electricityInitialMode = 1
                                        navigateToTab(AppRoutes.ELECTRICITY)
                                    },
                                    onRunAiPrediction = viewModel::runAiPredictionAndAdvisor,
                                    onSendAssistantMessage = viewModel::sendAssistantMessage,
                                    onDeleteBill = viewModel::deleteBillHistory,
                                    onToggleBillPaid = viewModel::toggleBillPaidStatus,
                                    onAnalyzeBillFairness = viewModel::analyzeBillFairness,
                                    modifier = Modifier.statusBarsPadding()
                                )
                            }
                            composable(AppRoutes.PROFILE) {
                                ProfileScreen(
                                    state = state,
                                    expandServicesInitially = expandServicesInitially,
                                    onOpenSolarCenter = { navigateToTab(AppRoutes.SOLAR) },
                                    onOpenZoneSwitcher = { showZoneSwitcher = true },
                                    onSwitchZone = viewModel::switchScopedZone,
                                    onGoogleAuthSuccess = viewModel::onGoogleAuthSuccess,
                                    onGoogleAuthError = viewModel::onGoogleAuthError,
                                    onGoogleSignedOut = viewModel::onGoogleSignedOut,
                                    onSyncCloudNow = { viewModel.syncCloudProfileNow(silent = false) },
                                    onSaveCnicUsername = viewModel::saveCnicUsername,
                                    onClearCnicUsername = viewModel::clearCnicUsername,
                                    onSetVoiceIntroEnabled = viewModel::setVoiceIntroEnabled,
                                    onSelectMeter = viewModel::selectActiveMeter,
                                    onSaveMeterProfile = viewModel::saveMeterProfile,
                                    onDeleteMeterProfile = viewModel::deleteMeterProfile,
                                    onSetLanguage = viewModel::setLanguage,
                                    onSetDarkMode = viewModel::setDarkMode,
                                    onToggleBudgetAlerts = viewModel::setBudgetAlertsEnabled,
                                    onToggleDueReminders = viewModel::setDueRemindersEnabled,
                                    onSaveCustomTariff = viewModel::saveCustomTariff,
                                    onResetTariff = viewModel::resetTariffToDefault,
                                    onToggleAppliance = viewModel::toggleAppliance,
                                    onUpdateApplianceHours = viewModel::updateApplianceHours,
                                    onExportData = viewModel::exportLocalDataJson,
                                    onDeleteAllData = viewModel::deleteAllLocalData,
                                    onShowSnack = viewModel::showSnackMessage,
                                    modifier = Modifier.statusBarsPadding()
                                )
                            }
                        }
                    }
                }

                if (showZoneSwitcher) {
                    ZoneSwitcherSheet(
                        isUrdu = isUrdu,
                        activeDisco = state.scopedDisco,
                        onSelectZone = viewModel::switchScopedZone,
                        onDismiss = { showZoneSwitcher = false }
                    )
                }

                if (showQrScanner) {
                    QrCameraScannerSheet(
                        isUrdu = isUrdu,
                        qrScanState = qrScanState,
                        onScanBitmap = { bmp ->
                            viewModel.scanQrOrReferenceBitmap(bmp)
                        },
                        onConfirmReference = { disco, ref, customerId ->
                            viewModel.submitConfirmedQrLookup(disco, ref, customerId)
                            showQrScanner = false
                            electricityInitialMode = 0
                            navigateToTab(AppRoutes.ELECTRICITY)
                        },
                        onDismiss = {
                            showQrScanner = false
                        }
                    )
                }

                AnimatedVisibility(
                    visible = showSplash,
                    exit = fadeOut()
                ) {
                    BijliSplashOverlay()
                }
            }
        }
    }
}

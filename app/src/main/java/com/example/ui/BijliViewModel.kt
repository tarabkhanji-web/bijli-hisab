package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiPredictionReport
import com.example.ai.BijliAiService
import com.example.ai.QrReferenceScanResult
import com.example.ai.ScannedBillResult
import com.example.data.BijliRepository
import com.example.data.local.AppLanguage
import com.example.data.local.BijliDatabase
import com.example.data.local.BillHistoryEntity
import com.example.data.local.BillPaidStatus
import com.example.data.local.BillSourceType
import com.example.data.local.MeterProfileEntity
import com.example.data.local.MeterReadingEntity
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.CloudProfileRepository
import com.example.data.remote.CloudUserProfile
import com.example.domain.fairness.FairBillAnalysisReport
import com.example.domain.fairness.FairBillAnalyzer
import com.example.domain.tariff.BillBreakdown
import com.example.domain.tariff.BillCalculationInput
import com.example.domain.tariff.CnicRegionInsight
import com.example.domain.tariff.ConsumerCategory
import com.example.domain.tariff.DiscoCompany
import com.example.domain.tariff.NadraCnicRegionHelper
import com.example.domain.tariff.PakistanZoneOption
import com.example.domain.tariff.RateHistoryHelper
import com.example.domain.tariff.TariffEngine
import com.example.domain.tariff.TariffSchedule
import com.example.domain.tariff.UnitComparisonPoint
import com.example.domain.tariff.YearlyRateComparison
import com.example.util.PdfBillRenderer
import com.google.firebase.Firebase
import com.google.firebase.ai.type.content
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private const val TAG = "BijliViewModel"

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

data class ApplianceItem(
    val id: String,
    val name: String,
    val watts: Int,
    val quantity: Int,
    val hoursPerDay: Float,
    val enabled: Boolean
) {
    val monthlyKwh: Double
        get() = if (!enabled) 0.0 else (watts * quantity * hoursPerDay * 30.0) / 1000.0
}

data class CalculatorFormState(
    val disco: DiscoCompany = DiscoCompany.LESCO,
    val category: ConsumerCategory = ConsumerCategory.NON_PROTECTED,
    val unitsText: String = "250",
    val useTouSplit: Boolean = false,
    val peakUnitsText: String = "60",
    val offPeakUnitsText: String = "190",
    val billingDays: Int = 30
)

data class BillLookupState(
    val selectedDisco: DiscoCompany = DiscoCompany.LESCO,
    val referenceNumber: String = "",
    val customerId: String = "",
    val validationError: String? = null,
    val activePortalUrl: String? = null
)

enum class SolarSystemType(val labelEn: String, val labelUr: String, val costPerKwPkr: Double) {
    ON_GRID("On-Grid (Net Metering)", "آن گرڈ (نیٹ میٹرنگ)", 135_000.0),
    HYBRID("Hybrid (Solar + Battery)", "ہائبرڈ (سولر + بیٹری)", 165_000.0),
    OFF_GRID("Off-Grid (Standalone)", "آف گرڈ (آزاد سسٹم)", 175_000.0)
}

enum class BatteryRequirement(val labelEn: String, val labelUr: String, val kwhCapacity: Float) {
    NONE("No Battery", "بغیر بیٹری", 0f),
    ESSENTIAL("Essential Backup (5 kWh)", "بنیادی بیک اپ (5 kWh)", 5f),
    FULL_BACKUP("Full Night Backup (10 kWh)", "مکمل رات بیک اپ (10 kWh)", 10f)
}

data class SolarCalculatorState(
    val monthlyBillText: String = "22000",
    val dailyUnitsText: String = "14",
    val roofSpaceSqFt: Float = 600f,
    val systemType: SolarSystemType = SolarSystemType.HYBRID,
    val batteryRequirement: BatteryRequirement = BatteryRequirement.ESSENTIAL,
    val systemKw: Float = 5f,
    val dailySunHours: Float = 4.5f,
    val selfConsumptionPercent: Float = 60f,
    val buybackRatePkr: Double = 22.0,
    val backupBatteryKwh: Float = 5f
)

data class AuthSnapshot(
    val uid: String? = null,
    val email: String = "",
    val displayName: String = ""
)

data class MainUiState(
    val preferences: UserPreferences = UserPreferences(),
    val meters: List<MeterProfileEntity> = emptyList(),
    val activeMeter: MeterProfileEntity? = null,
    val scopedDisco: DiscoCompany = DiscoCompany.LESCO,
    val activeZone: PakistanZoneOption = NadraCnicRegionHelper.zoneForDisco(DiscoCompany.LESCO),
    val readings: List<MeterReadingEntity> = emptyList(),
    val bills: List<BillHistoryEntity> = emptyList(),
    val schedules: Map<String, TariffSchedule> = emptyMap(),
    val currentCycleUnits: Int = 0,
    val dailyAverageUnits: Double = 0.0,
    val previousReading: MeterReadingEntity? = null,
    val currentEstimatedBreakdown: BillBreakdown? = null,
    val predicted30DayUnits: Int = 0,
    val predicted30DayBreakdown: BillBreakdown? = null,
    val yearlyRateComparison: YearlyRateComparison? = null,
    val isShowingDemoData: Boolean = false,
    val calculatorForm: CalculatorFormState = CalculatorFormState(),
    val calculatorBreakdown: BillBreakdown? = null,
    val unitComparisons: List<UnitComparisonPoint> = emptyList(),
    val lookupState: BillLookupState = BillLookupState(),
    val appliances: List<ApplianceItem> = defaultAppliances(),
    val solarState: SolarCalculatorState = SolarCalculatorState(),
    val authUid: String? = null,
    val authEmail: String = "",
    val authDisplayName: String = "",
    val isSyncingCloud: Boolean = false,
    val cloudSyncStatus: String? = null,
    val snackMessage: String? = null
)

private fun defaultAppliances() = listOf(
    ApplianceItem("ac", "1.5 Ton Inverter AC", 1200, 1, 6f, true),
    ApplianceItem("fan", "Ceiling Fans", 75, 4, 14f, true),
    ApplianceItem("fridge", "Refrigerator (Inverter)", 180, 1, 24f, true),
    ApplianceItem("lights", "LED Lights", 12, 10, 6f, true),
    ApplianceItem("motor", "Water Pump Motor", 750, 1, 1f, false),
    ApplianceItem("iron", "Electric Iron", 1000, 1, 0.5f, false)
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class BijliViewModel(application: Application) : AndroidViewModel(application) {

    private val database = BijliDatabase.getInstance(application)
    private val repository = BijliRepository(application, database.bijliDao())
    private val prefsRepo = UserPreferencesRepository(application)
    private val cloudRepo = CloudProfileRepository(application)
    private val aiService = BijliAiService()
    private val firebaseAuth = Firebase.auth

    private val _calcForm = MutableStateFlow(CalculatorFormState())
    private val _lookupState = MutableStateFlow(BillLookupState())
    private val _appliances = MutableStateFlow(defaultAppliances())
    private val _solarState = MutableStateFlow(SolarCalculatorState())
    private val _snackMessage = MutableStateFlow<String?>(null)
    private val _isSyncingCloud = MutableStateFlow(false)
    private val _cloudSyncStatus = MutableStateFlow<String?>(null)

    private val _authSnapshot = MutableStateFlow(snapshotFromUser(firebaseAuth.currentUser))
    private val authListener = FirebaseAuth.AuthStateListener { auth ->
        _authSnapshot.value = snapshotFromUser(auth.currentUser)
    }

    private val _scanState = MutableStateFlow<AiTaskState<ScannedBillResult>>(AiTaskState.Idle)
    val scanState: StateFlow<AiTaskState<ScannedBillResult>> = _scanState

    private val _lastScanSourceType = MutableStateFlow(BillSourceType.USER_UPLOADED_IMAGE)
    val lastScanSourceType: StateFlow<String> = _lastScanSourceType

    private val _qrScanState = MutableStateFlow<AiTaskState<QrReferenceScanResult>>(AiTaskState.Idle)
    val qrScanState: StateFlow<AiTaskState<QrReferenceScanResult>> = _qrScanState

    private val _predictionState = MutableStateFlow<AiTaskState<AiPredictionReport>>(AiTaskState.Idle)
    val predictionState: StateFlow<AiTaskState<AiPredictionReport>> = _predictionState

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                id = 1L,
                isUser = false,
                text = "Assalam-o-Alaikum! Ask me anything about your DISCO bill, 200-unit Protected rules, FPA/QTR taxes, or solar net metering in English or اردو."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages

    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError

    init {
        firebaseAuth.addAuthStateListener(authListener)

        viewModelScope.launch {
            repository.ensureSeededDemoData()
            val prefs = prefsRepo.preferencesFlow.first()
            if (prefs.scopedDiscoCode.isNotBlank()) {
                val disco = DiscoCompany.fromCode(prefs.scopedDiscoCode)
                _calcForm.update { it.copy(disco = disco) }
                _lookupState.update { it.copy(selectedDisco = disco) }
            }
        }

        // Observe Firestore user profile strictly while signed in; safely adopt remote identity if local is blank
        viewModelScope.launch {
            _authSnapshot
                .flatMapLatest { snap ->
                    val uid = snap.uid
                    if (uid.isNullOrBlank()) flowOf<CloudUserProfile?>(null)
                    else cloudRepo.observeUserProfile(uid).catch { err ->
                        val fsErr = generateSequence(err) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && err is CancellationException) throw err
                        Log.w(TAG, "Cloud profile listener warning: ${err.message}")
                        emit(null)
                    }
                }
                .collect { remote ->
                    if (remote != null) {
                        val currentPrefs = prefsRepo.preferencesFlow.first()
                        if (remote.cnicMasked.isNotBlank() && currentPrefs.userCnicMasked.isBlank()) {
                            prefsRepo.saveCnicProfile(
                                maskedCnic = remote.cnicMasked,
                                district = remote.cnicDistrict,
                                province = remote.cnicProvince
                            )
                        }
                        if (remote.selectedDisco.isNotBlank() && !currentPrefs.hasCompletedOnboarding) {
                            val disco = DiscoCompany.fromCode(remote.selectedDisco)
                            val zone = NadraCnicRegionHelper.zoneForDisco(disco)
                            val meterId = repository.selectOrCreateMeterForDisco(disco, remote.meterLocation)
                            prefsRepo.setActiveMeterId(meterId)
                            prefsRepo.setScopedZone(disco.code, remote.selectedZoneLabel.ifBlank { zone.labelEn })
                            _calcForm.update { it.copy(disco = disco) }
                            _lookupState.update {
                                it.copy(
                                    selectedDisco = disco,
                                    referenceNumber = remote.referenceNumber.ifBlank { it.referenceNumber }
                                )
                            }
                        }
                    }
                }
        }
    }

    override fun onCleared() {
        firebaseAuth.removeAuthStateListener(authListener)
        super.onCleared()
    }

    private val activeMeterFlow = combine(
        repository.meterProfiles,
        prefsRepo.preferencesFlow
    ) { meters, prefs ->
        val preferredId = prefs.activeMeterId
        meters.firstOrNull { it.id == preferredId }
            ?: if (prefs.scopedDiscoCode.isNotBlank()) {
                meters.firstOrNull { it.discoCode.equals(prefs.scopedDiscoCode, ignoreCase = true) }
            } else {
                null
            }
            ?: meters.firstOrNull()
    }

    private val activeReadingsFlow = activeMeterFlow.flatMapLatest { meter ->
        if (meter == null) flowOf(emptyList()) else repository.observeReadings(meter.id)
    }

    private val baseDataFlow = combine(
        prefsRepo.preferencesFlow,
        repository.meterProfiles,
        activeMeterFlow,
        activeReadingsFlow,
        repository.allBills
    ) { prefs, meters, activeMeter, readings, bills ->
        BaseDataBundle(prefs, meters, activeMeter, readings, bills)
    }

    private val authBundleFlow = combine(
        _authSnapshot,
        _isSyncingCloud,
        _cloudSyncStatus
    ) { auth, syncing, status ->
        AuthBundle(auth, syncing, status)
    }

    private val configFlow = combine(
        repository.tariffSchedules,
        _calcForm,
        _lookupState,
        _appliances,
        _solarState,
        _snackMessage
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        ConfigBundle(
            schedules = arr[0] as Map<String, TariffSchedule>,
            calcForm = arr[1] as CalculatorFormState,
            lookupState = arr[2] as BillLookupState,
            appliances = arr[3] as List<ApplianceItem>,
            solar = arr[4] as SolarCalculatorState,
            snack = arr[5] as String?
        )
    }

    val uiState: StateFlow<MainUiState> = combine(baseDataFlow, configFlow, authBundleFlow) { base, cfg, auth ->
        val activeMeter = base.activeMeter
        val readings = base.readings
        val schedules = cfg.schedules

        val scopedDisco = DiscoCompany.fromCode(
            base.prefs.scopedDiscoCode.ifBlank { activeMeter?.discoCode ?: "LESCO" }
        )
        val activeZone = NadraCnicRegionHelper.zoneForDisco(scopedDisco)

        val currentCycleUnits = readings.sumOf { it.unitsUsedDelta }.coerceAtLeast(0)
        val distinctDays = readings.size.coerceAtLeast(1)
        val dailyAvg = if (readings.isNotEmpty()) currentCycleUnits.toDouble() / distinctDays else 0.0
        val projected30d = (dailyAvg * 30.0).roundToInt().coerceAtLeast(currentCycleUnits)
        val lastReading = readings.firstOrNull()

        val activeCategory = ConsumerCategory.fromCode(activeMeter?.categoryCode ?: "NON_PROTECTED")
        val activeSchedule = repository.getScheduleFromMap(schedules, scopedDisco, activeCategory)

        val currentBillBreakdown = TariffEngine.calculateBill(
            BillCalculationInput(unitsKwh = currentCycleUnits, schedule = activeSchedule)
        )
        val predictedBillBreakdown = TariffEngine.calculateBill(
            BillCalculationInput(unitsKwh = projected30d, schedule = activeSchedule)
        )

        val effectiveCalcDisco = if (base.prefs.scopedDiscoCode.isNotBlank()) scopedDisco else cfg.calcForm.disco
        val effectiveCalcForm = cfg.calcForm.copy(disco = effectiveCalcDisco)
        val calcSchedule = repository.getScheduleFromMap(schedules, effectiveCalcDisco, effectiveCalcForm.category)
        val unitsParsed = effectiveCalcForm.unitsText.toIntOrNull()?.coerceIn(0, 100_000) ?: 0
        val peakParsed = effectiveCalcForm.peakUnitsText.toIntOrNull()?.coerceIn(0, 100_000) ?: 0
        val offPeakParsed = effectiveCalcForm.offPeakUnitsText.toIntOrNull()?.coerceIn(0, 100_000) ?: 0
        val calcBreakdown = TariffEngine.calculateBill(
            BillCalculationInput(
                unitsKwh = unitsParsed,
                schedule = calcSchedule,
                billingDays = effectiveCalcForm.billingDays,
                useTouSplit = effectiveCalcForm.useTouSplit,
                peakUnitsKwh = peakParsed,
                offPeakUnitsKwh = offPeakParsed
            )
        )

        val protSchedule = repository.getScheduleFromMap(schedules, effectiveCalcDisco, ConsumerCategory.PROTECTED)
        val nonProtSchedule = repository.getScheduleFromMap(schedules, effectiveCalcDisco, ConsumerCategory.NON_PROTECTED)
        val comparisons = TariffEngine.compareUnitsLevels(protSchedule, nonProtSchedule, listOf(100, 200, 300, 400, 500))

        val billsForScopedDisco = base.bills.filter { it.discoCode.equals(scopedDisco.code, ignoreCase = true) }
        val comparisonUnits = when {
            currentCycleUnits >= 50 -> currentCycleUnits
            unitsParsed >= 50 -> unitsParsed
            else -> 250
        }
        val yearlyRateComparison = RateHistoryHelper.compareCurrentVsLastYear(
            currentSchedule = activeSchedule,
            unitsKwh = comparisonUnits,
            billsForDisco = billsForScopedDisco
        )

        val syncedLookup = if (base.prefs.scopedDiscoCode.isNotBlank() && cfg.lookupState.selectedDisco != scopedDisco) {
            cfg.lookupState.copy(selectedDisco = scopedDisco)
        } else {
            cfg.lookupState
        }

        MainUiState(
            preferences = base.prefs,
            meters = base.meters,
            activeMeter = activeMeter,
            scopedDisco = scopedDisco,
            activeZone = activeZone,
            readings = readings,
            bills = base.bills,
            schedules = schedules,
            currentCycleUnits = currentCycleUnits,
            dailyAverageUnits = dailyAvg,
            previousReading = lastReading,
            currentEstimatedBreakdown = currentBillBreakdown,
            predicted30DayUnits = projected30d,
            predicted30DayBreakdown = predictedBillBreakdown,
            yearlyRateComparison = yearlyRateComparison,
            isShowingDemoData = readings.any { it.isDemoData } || base.bills.any { it.isDemoData },
            calculatorForm = effectiveCalcForm,
            calculatorBreakdown = calcBreakdown,
            unitComparisons = comparisons,
            lookupState = syncedLookup,
            appliances = cfg.appliances,
            solarState = cfg.solar,
            authUid = auth.snapshot.uid,
            authEmail = auth.snapshot.email,
            authDisplayName = auth.snapshot.displayName,
            isSyncingCloud = auth.isSyncing,
            cloudSyncStatus = auth.status,
            snackMessage = cfg.snack
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    // Onboarding & Zone Scope
    fun completeOnboarding(
        language: AppLanguage,
        zoneOption: PakistanZoneOption,
        optionalCnic: String = ""
    ) {
        viewModelScope.launch {
            val isUrdu = language == AppLanguage.URDU
            val zoneLabel = if (isUrdu) zoneOption.labelUr else zoneOption.labelEn
            val meterId = repository.selectOrCreateMeterForDisco(
                disco = zoneOption.disco,
                locationHint = zoneOption.citiesEn.substringBefore(",")
            )
            val meter = repository.meterProfiles.first().firstOrNull { it.id == meterId }
            prefsRepo.completeOnboarding(
                language = language,
                discoCode = zoneOption.disco.code,
                zoneLabel = zoneLabel,
                activeMeterId = meterId
            )
            if (optionalCnic.isNotBlank() && DiscoCompany.validateCnic(optionalCnic) == null) {
                NadraCnicRegionHelper.resolveCnic(optionalCnic)?.let { insight ->
                    prefsRepo.saveCnicProfile(
                        maskedCnic = insight.maskedCnic,
                        district = if (isUrdu) insight.districtUr else insight.districtEn,
                        province = if (isUrdu) insight.provinceUr else insight.provinceEn
                    )
                }
            }
            _calcForm.update {
                it.copy(
                    disco = zoneOption.disco,
                    category = ConsumerCategory.fromCode(meter?.categoryCode ?: "NON_PROTECTED")
                )
            }
            _lookupState.update {
                it.copy(
                    selectedDisco = zoneOption.disco,
                    referenceNumber = meter?.referenceNumber.orEmpty(),
                    validationError = null
                )
            }
            if (firebaseAuth.currentUser != null) {
                syncCloudProfileNow(silent = true)
            }
        }
    }

    fun switchScopedZone(zoneOption: PakistanZoneOption) {
        viewModelScope.launch {
            val isUrdu = uiState.value.preferences.language == AppLanguage.URDU
            val zoneLabel = if (isUrdu) zoneOption.labelUr else zoneOption.labelEn
            val meterId = repository.selectOrCreateMeterForDisco(
                disco = zoneOption.disco,
                locationHint = zoneOption.citiesEn.substringBefore(",")
            )
            val meter = repository.meterProfiles.first().firstOrNull { it.id == meterId }
            prefsRepo.setActiveMeterId(meterId)
            prefsRepo.setScopedZone(zoneOption.disco.code, zoneLabel)
            _calcForm.update {
                it.copy(
                    disco = zoneOption.disco,
                    category = ConsumerCategory.fromCode(meter?.categoryCode ?: it.category.code)
                )
            }
            _lookupState.update {
                it.copy(
                    selectedDisco = zoneOption.disco,
                    referenceNumber = meter?.referenceNumber.orEmpty(),
                    validationError = null,
                    activePortalUrl = null
                )
            }
            _snackMessage.value = if (isUrdu) {
                "موڈ تبدیل: اب ایپ ${zoneOption.disco.code} (${zoneOption.provinceUr}) پر مرکوز ہے۔"
            } else {
                "Switched active zone to ${zoneOption.disco.code} • ${zoneOption.provinceEn}."
            }
            if (firebaseAuth.currentUser != null) {
                syncCloudProfileNow(silent = true)
            }
        }
    }

    // CNIC Masked Username & District Resolution (Auto-switches active DISCO workspace)
    fun saveCnicUsername(rawCnic: String, autoSwitchZone: Boolean = true): CnicRegionInsight? {
        val validationErr = DiscoCompany.validateCnic(rawCnic)
        if (validationErr != null) {
            _snackMessage.value = validationErr
            return null
        }
        val insight = NadraCnicRegionHelper.resolveCnic(rawCnic) ?: return null
        val isUrdu = uiState.value.preferences.language == AppLanguage.URDU
        viewModelScope.launch {
            val district = if (isUrdu) insight.districtUr else insight.districtEn
            val province = if (isUrdu) insight.provinceUr else insight.provinceEn
            prefsRepo.saveCnicProfile(
                maskedCnic = insight.maskedCnic,
                district = district,
                province = province
            )
            if (autoSwitchZone) {
                val zone = NadraCnicRegionHelper.zoneForDisco(insight.suggestedDisco)
                val zoneLabel = if (isUrdu) zone.labelUr else zone.labelEn
                val meterId = repository.selectOrCreateMeterForDisco(
                    disco = insight.suggestedDisco,
                    locationHint = insight.districtEn
                )
                val meter = repository.meterProfiles.first().firstOrNull { it.id == meterId }
                prefsRepo.setActiveMeterId(meterId)
                prefsRepo.setScopedZone(insight.suggestedDisco.code, zoneLabel)
                _calcForm.update {
                    it.copy(
                        disco = insight.suggestedDisco,
                        category = ConsumerCategory.fromCode(meter?.categoryCode ?: it.category.code)
                    )
                }
                _lookupState.update {
                    it.copy(
                        selectedDisco = insight.suggestedDisco,
                        referenceNumber = meter?.referenceNumber.orEmpty(),
                        validationError = null,
                        activePortalUrl = null
                    )
                }
            }
            _snackMessage.value = if (isUrdu) {
                "شناختی کارڈ محفوظ (${insight.maskedCnic}) • کمپنی ${insight.suggestedDisco.code} ($district) فعال ہو گئی۔"
            } else {
                "CNIC verified (${insight.maskedCnic}) • Switched to ${insight.suggestedDisco.code} ($district)."
            }
            if (firebaseAuth.currentUser != null) {
                syncCloudProfileNow(silent = true)
            }
        }
        return insight
    }

    fun clearCnicUsername() {
        viewModelScope.launch {
            prefsRepo.clearCnicProfile()
            val isUrdu = uiState.value.preferences.language == AppLanguage.URDU
            _snackMessage.value = if (isUrdu) "شناختی کارڈ صارف نام حذف کر دیا گیا۔" else "Cleared CNIC username."
            if (firebaseAuth.currentUser != null) {
                syncCloudProfileNow(silent = true)
            }
        }
    }

    fun setVoiceIntroEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setVoiceIntroEnabled(enabled) }
    }

    // Google Sign-In & Cloud Firestore Sync
    fun onGoogleAuthSuccess() {
        val user = firebaseAuth.currentUser
        _authSnapshot.value = snapshotFromUser(user)
        val isUrdu = uiState.value.preferences.language == AppLanguage.URDU
        _snackMessage.value = if (isUrdu) {
            "جی میل سائن اِن مکمل: ${user?.email ?: ""}"
        } else {
            "Signed in with Gmail: ${user?.email ?: ""}"
        }
        syncCloudProfileNow(silent = false)
    }

    fun onGoogleAuthError(message: String) {
        _snackMessage.value = message
    }

    fun onGoogleSignedOut() {
        _authSnapshot.value = AuthSnapshot()
        _cloudSyncStatus.value = null
        val isUrdu = uiState.value.preferences.language == AppLanguage.URDU
        _snackMessage.value = if (isUrdu) "جی میل اکاؤنٹ سائن آؤٹ ہو گیا۔" else "Signed out from Gmail."
    }

    fun syncCloudProfileNow(silent: Boolean = false) {
        val user = firebaseAuth.currentUser ?: return
        val current = uiState.value
        viewModelScope.launch {
            _isSyncingCloud.value = true
            val res = cloudRepo.upsertUserProfile(
                email = user.email.orEmpty(),
                displayName = user.displayName.orEmpty(),
                cnicMasked = current.preferences.userCnicMasked,
                cnicDistrict = current.preferences.cnicDistrict,
                cnicProvince = current.preferences.cnicProvince,
                selectedDisco = current.scopedDisco.code,
                selectedZoneLabel = current.preferences.selectedZoneLabel.ifBlank { current.activeZone.labelEn },
                languageCode = current.preferences.language.code,
                referenceNumber = current.activeMeter?.referenceNumber.orEmpty(),
                meterLocation = current.activeMeter?.meterLocation.orEmpty(),
                lastReadingDateMillis = current.activeMeter?.lastReadingDateMillis ?: 0L
            )
            _isSyncingCloud.value = false
            val isUrdu = current.preferences.language == AppLanguage.URDU
            res.onSuccess {
                _cloudSyncStatus.value = if (isUrdu) "کلاؤڈ پروفائل محفوظ ہو گیا" else "Synced to Firebase Cloud"
                if (!silent) {
                    _snackMessage.value = _cloudSyncStatus.value
                }
            }.onFailure { err ->
                _cloudSyncStatus.value = if (isUrdu) "کلاؤڈ سنک میں مسئلہ: ${err.localizedMessage}" else "Cloud sync failed: ${err.localizedMessage}"
                if (!silent) {
                    _snackMessage.value = _cloudSyncStatus.value
                }
            }
        }
    }

    // Meter Location & Reading Date Editing
    fun updateMeterDetails(location: String, lastReadingDateMillis: Long, referenceNumber: String) {
        val meterId = uiState.value.activeMeter?.id ?: return
        viewModelScope.launch {
            repository.updateMeterLocationAndDate(
                meterId = meterId,
                location = location,
                lastReadingDateMillis = lastReadingDateMillis,
                referenceNumber = referenceNumber
            )
            if (referenceNumber.isNotBlank()) {
                _lookupState.update { it.copy(referenceNumber = referenceNumber.trim(), validationError = null) }
            }
            val isUrdu = uiState.value.preferences.language == AppLanguage.URDU
            _snackMessage.value = if (isUrdu) "میٹر کی جگہ اور تاریخ محفوظ ہو گئی۔" else "Meter location & reading date saved."
            if (firebaseAuth.currentUser != null) {
                syncCloudProfileNow(silent = true)
            }
        }
    }

    // Language & Preferences
    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (uiState.value.preferences.language == AppLanguage.ENGLISH) AppLanguage.URDU else AppLanguage.ENGLISH
            prefsRepo.setLanguage(next)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsRepo.setLanguage(language) }
    }

    fun toggleThemeMode() {
        viewModelScope.launch {
            prefsRepo.setDarkMode(!uiState.value.preferences.isDarkMode)
        }
    }

    fun setDarkMode(isDark: Boolean) {
        viewModelScope.launch { prefsRepo.setDarkMode(isDark) }
    }

    fun setBudgetAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBudgetAlertsEnabled(enabled) }
    }

    fun setDueRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDueDateRemindersEnabled(enabled) }
    }

    fun selectActiveMeter(meterId: Long) {
        viewModelScope.launch {
            val meter = uiState.value.meters.firstOrNull { it.id == meterId }
            prefsRepo.setActiveMeterId(meterId)
            if (meter != null) {
                val d = DiscoCompany.fromCode(meter.discoCode)
                val zone = NadraCnicRegionHelper.zoneForDisco(d)
                prefsRepo.setScopedZone(d.code, zone.labelEn)
                _calcForm.update {
                    it.copy(
                        disco = d,
                        category = ConsumerCategory.fromCode(meter.categoryCode)
                    )
                }
                _lookupState.update {
                    it.copy(
                        selectedDisco = d,
                        referenceNumber = meter.referenceNumber
                    )
                }
            }
        }
    }

    // Bill Lookup Actions
    fun updateLookupDisco(disco: DiscoCompany) {
        _lookupState.update { it.copy(selectedDisco = disco, validationError = null) }
    }

    fun updateLookupReference(ref: String) {
        _lookupState.update { it.copy(referenceNumber = ref, validationError = null) }
    }

    fun updateLookupCustomerId(cid: String) {
        _lookupState.update { it.copy(customerId = cid.filter { c -> c.isDigit() }.take(12)) }
    }

    fun openOfficialBillPortal(): Boolean {
        val current = _lookupState.value
        val activeDisco = uiState.value.scopedDisco
        val targetDisco = if (uiState.value.preferences.scopedDiscoCode.isNotBlank()) activeDisco else current.selectedDisco
        val error = DiscoCompany.validateReferenceNumber(targetDisco, current.referenceNumber)
        if (error != null) {
            _lookupState.update { it.copy(validationError = error) }
            return false
        }
        val provider = com.example.domain.provider.OfficialBillProviderRegistry.resolve(targetDisco)
        val descriptor = provider.buildOfficialPortalDescriptor(
            disco = targetDisco,
            referenceNumber = current.referenceNumber,
            customerId = current.customerId
        )
        _lookupState.update {
            it.copy(
                selectedDisco = targetDisco,
                validationError = null,
                activePortalUrl = descriptor.portalUrl
            )
        }
        return true
    }

    fun closeOfficialBillPortal() {
        _lookupState.update { it.copy(activePortalUrl = null) }
    }

    fun prepareLookupFromHome(disco: DiscoCompany, referenceNumber: String) {
        _lookupState.update {
            it.copy(
                selectedDisco = disco,
                referenceNumber = referenceNumber.trim(),
                validationError = null
            )
        }
    }

    fun submitConfirmedQrLookup(disco: DiscoCompany, referenceNumber: String, customerId: String) {
        viewModelScope.launch {
            val zone = NadraCnicRegionHelper.zoneForDisco(disco)
            prefsRepo.setScopedZone(disco.code, zone.labelEn)
            _lookupState.update {
                it.copy(
                    selectedDisco = disco,
                    referenceNumber = referenceNumber.trim(),
                    customerId = customerId.trim(),
                    validationError = null
                )
            }
        }
    }

    // Calculator actions
    fun updateCalcDisco(disco: DiscoCompany) {
        _calcForm.update { it.copy(disco = disco) }
    }

    fun updateCalcCategory(category: ConsumerCategory) {
        _calcForm.update { it.copy(category = category) }
    }

    fun updateCalcUnits(text: String) {
        _calcForm.update { it.copy(unitsText = text.filter { c -> c.isDigit() }.take(6)) }
    }

    fun updateCalcTouSplit(enabled: Boolean) {
        _calcForm.update { it.copy(useTouSplit = enabled) }
    }

    fun updateCalcPeakUnits(text: String) {
        _calcForm.update { it.copy(peakUnitsText = text.filter { c -> c.isDigit() }.take(6)) }
    }

    fun updateCalcOffPeakUnits(text: String) {
        _calcForm.update { it.copy(offPeakUnitsText = text.filter { c -> c.isDigit() }.take(6)) }
    }

    fun updateCalcBillingDays(days: Int) {
        _calcForm.update { it.copy(billingDays = days.coerceIn(1, 60)) }
    }

    fun saveCurrentCalculationToHistory(monthLabel: String) {
        val breakdown = uiState.value.calculatorBreakdown ?: return
        val meter = uiState.value.activeMeter
        viewModelScope.launch {
            repository.saveBillToHistory(
                BillHistoryEntity(
                    meterProfileId = meter?.id ?: 1L,
                    billingMonthLabel = monthLabel.ifBlank { "Calculated Estimate" },
                    billingYear = 2026,
                    discoCode = breakdown.disco.code,
                    categoryCode = breakdown.category.code,
                    unitsKwh = breakdown.unitsKwh,
                    totalAmountPkr = breakdown.totalEstimatedBillPkr,
                    energyChargesPkr = breakdown.energyChargesPkr,
                    taxesAndAdjustmentsPkr = breakdown.totalEstimatedBillPkr - breakdown.energyChargesPkr,
                    referenceNumber = meter?.referenceNumber.orEmpty(),
                    isScannedBill = false,
                    isEstimate = breakdown.isEstimate,
                    isDemoData = false,
                    sourceType = BillSourceType.CALCULATED_ESTIMATE,
                    paidStatus = BillPaidStatus.UNKNOWN,
                    billingDays = breakdown.billingDays,
                    tariffSlabLabel = "${breakdown.category.titleEn} Slab",
                    fixedChargesPkr = breakdown.fixedChargesPkr,
                    gstPkr = breakdown.gstPkr,
                    electricityDutyPkr = breakdown.electricityDutyPkr,
                    fpaPkr = breakdown.fpaChargesPkr,
                    qtrPkr = breakdown.qtrChargesPkr,
                    ptvAndSurchargesPkr = breakdown.ptvFeePkr + breakdown.fcSurchargePkr,
                    latePaymentSurchargePkr = breakdown.latePaymentSurchargePkr
                )
            )
            _snackMessage.value = "Saved ${breakdown.unitsKwh} kWh bill estimate to history."
        }
    }

    // Meter Reading actions
    fun addMeterReading(
        readingKwh: Int,
        dateMillis: Long,
        note: String,
        allowMeterReset: Boolean,
        onResult: (Result<MeterReadingEntity>) -> Unit
    ) {
        val meterId = uiState.value.activeMeter?.id ?: return
        viewModelScope.launch {
            val result = repository.addMeterReading(
                meterProfileId = meterId,
                newReadingKwh = readingKwh,
                readingDateMillis = dateMillis,
                note = note,
                allowMeterReset = allowMeterReset
            )
            if (result.isSuccess) {
                _snackMessage.value = "Meter reading logged (+${result.getOrNull()?.unitsUsedDelta ?: 0} kWh)."
            }
            onResult(result)
        }
    }

    fun deleteReading(readingId: Long) {
        viewModelScope.launch {
            repository.deleteReading(readingId)
            _snackMessage.value = "Reading deleted."
        }
    }

    fun clearDemoData() {
        val meterId = uiState.value.activeMeter?.id ?: 1L
        viewModelScope.launch {
            repository.clearDemoData(meterId)
            _snackMessage.value = "Demo readings & bills cleared."
        }
    }

    // Meter Profiles
    fun saveMeterProfile(profile: MeterProfileEntity) {
        viewModelScope.launch {
            val id = repository.saveMeterProfile(profile)
            val d = DiscoCompany.fromCode(profile.discoCode)
            val zone = NadraCnicRegionHelper.zoneForDisco(d)
            prefsRepo.setActiveMeterId(id)
            prefsRepo.setScopedZone(d.code, zone.labelEn)
            _calcForm.update { it.copy(disco = d, category = ConsumerCategory.fromCode(profile.categoryCode)) }
            _lookupState.update { it.copy(selectedDisco = d, referenceNumber = profile.referenceNumber) }
            _snackMessage.value = "Saved meter profile '${profile.label}'."
        }
    }

    fun deleteMeterProfile(profileId: Long) {
        viewModelScope.launch {
            if (uiState.value.meters.size <= 1) {
                _snackMessage.value = "At least one meter profile must remain."
                return@launch
            }
            repository.deleteMeterProfile(profileId)
            _snackMessage.value = "Meter profile removed."
        }
    }

    // Tariff Overrides
    fun saveCustomTariff(schedule: TariffSchedule) {
        viewModelScope.launch {
            repository.saveCustomTariff(schedule)
            _snackMessage.value = "Updated ${schedule.disco.code} ${schedule.category.titleEn} tariff schedule."
        }
    }

    fun resetTariffToDefault(disco: DiscoCompany, category: ConsumerCategory) {
        viewModelScope.launch {
            repository.resetTariffToDefault(disco, category)
            _snackMessage.value = "Reset ${disco.code} ${category.titleEn} tariff to reference schedule."
        }
    }

    fun deleteBillHistory(billId: Long) {
        viewModelScope.launch { repository.deleteBill(billId) }
    }

    fun toggleBillPaidStatus(bill: BillHistoryEntity) {
        val next = when (bill.paidStatus) {
            BillPaidStatus.PAID -> BillPaidStatus.UNPAID
            BillPaidStatus.UNPAID -> BillPaidStatus.PAID
            else -> BillPaidStatus.PAID
        }
        viewModelScope.launch {
            repository.updateBillPaidStatus(bill.id, next)
        }
    }

    fun saveVerifiedScannedBill(
        scanned: ScannedBillResult,
        discoCode: String,
        referenceNumber: String,
        billingMonth: String,
        billingYear: Int,
        units: Int,
        totalPayable: Double,
        dueDate: String,
        paidStatus: String
    ) {
        val meterId = uiState.value.activeMeter?.id ?: 1L
        val taxesSum = listOfNotNull(
            scanned.fixedChargesPkr,
            scanned.gstAmountPkr,
            scanned.electricityDutyPkr,
            scanned.fpaAmountPkr,
            scanned.qtrAmountPkr,
            scanned.ptvAndSurchargesPkr
        ).sum()
        val energy = scanned.energyChargesPkr ?: (totalPayable - taxesSum).coerceAtLeast(0.0)
        val taxesAndAdj = if (taxesSum > 0.0) taxesSum else (totalPayable - energy).coerceAtLeast(0.0)

        viewModelScope.launch {
            repository.saveBillToHistory(
                BillHistoryEntity(
                    meterProfileId = meterId,
                    billingMonthLabel = billingMonth.ifBlank { "Uploaded Bill" },
                    billingYear = billingYear.coerceIn(2020, 2030),
                    discoCode = discoCode,
                    categoryCode = uiState.value.activeMeter?.categoryCode ?: "NON_PROTECTED",
                    unitsKwh = units,
                    totalAmountPkr = totalPayable,
                    energyChargesPkr = energy,
                    taxesAndAdjustmentsPkr = taxesAndAdj,
                    dueDateLabel = dueDate,
                    referenceNumber = referenceNumber,
                    customerId = scanned.customerId,
                    isScannedBill = true,
                    isEstimate = false,
                    isDemoData = false,
                    sourceType = _lastScanSourceType.value,
                    paidStatus = paidStatus,
                    retrievedAtMillis = System.currentTimeMillis(),
                    previousReadingKwh = scanned.previousReading,
                    currentReadingKwh = scanned.currentReading,
                    billingDays = scanned.billingDays,
                    tariffSlabLabel = scanned.tariffSlabLabel,
                    fixedChargesPkr = scanned.fixedChargesPkr,
                    gstPkr = scanned.gstAmountPkr,
                    electricityDutyPkr = scanned.electricityDutyPkr,
                    fpaPkr = scanned.fpaAmountPkr,
                    qtrPkr = scanned.qtrAmountPkr,
                    ptvAndSurchargesPkr = scanned.ptvAndSurchargesPkr,
                    arrearsOrCreditsPkr = scanned.arrearsOrCreditsPkr,
                    latePaymentSurchargePkr = scanned.latePaymentSurchargePkr
                )
            )
            _snackMessage.value = "Verified bill saved to local history."
        }
    }

    fun analyzeBillFairness(
        bill: BillHistoryEntity,
        overrideMeterUnits: Int? = null,
        overrideBillingDays: Int? = null
    ): FairBillAnalysisReport {
        val state = uiState.value
        val disco = DiscoCompany.fromCode(bill.discoCode)
        val cat = ConsumerCategory.fromCode(bill.categoryCode)
        val schedule = repository.getScheduleFromMap(state.schedules, disco, cat)
        val meterUnits = overrideMeterUnits ?: state.currentCycleUnits.takeIf { it > 0 && !state.isShowingDemoData }
        return FairBillAnalyzer.analyze(
            bill = bill,
            schedule = schedule,
            meterCycleUnits = meterUnits,
            overrideBillingDays = overrideBillingDays
        )
    }

    fun loadBillIntoCalculator(discoCode: String, units: Int) {
        _calcForm.update {
            it.copy(
                disco = DiscoCompany.fromCode(discoCode),
                unitsText = units.toString()
            )
        }
    }

    // Appliance & Solar tools
    fun toggleAppliance(id: String) {
        _appliances.update { list ->
            list.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
        }
    }

    fun updateApplianceHours(id: String, hours: Float) {
        _appliances.update { list ->
            list.map { if (it.id == id) it.copy(hoursPerDay = hours.coerceIn(0f, 24f)) else it }
        }
    }

    fun updateSolarState(transform: (SolarCalculatorState) -> SolarCalculatorState) {
        _solarState.update(transform)
    }

    // AI Features
    fun scanBillImage(bitmap: Bitmap, sourceType: String = BillSourceType.USER_UPLOADED_IMAGE) {
        viewModelScope.launch {
            _lastScanSourceType.value = sourceType
            _scanState.value = AiTaskState.Loading
            try {
                val result = aiService.scanBillImage(bitmap)
                _scanState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Bill scan timed out", e)
                _scanState.value = AiTaskState.Error("Bill scan timed out. Please check internet connection and retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Bill scan failed", e)
                _scanState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to analyze bill image.")
            }
        }
    }

    fun scanPdfBillUri(uri: Uri) {
        viewModelScope.launch {
            _lastScanSourceType.value = BillSourceType.USER_UPLOADED_PDF
            _scanState.value = AiTaskState.Loading
            val rendered = PdfBillRenderer.renderFirstPage(getApplication(), uri)
            rendered.onSuccess { bitmap ->
                try {
                    val result = aiService.scanBillImage(bitmap)
                    _scanState.value = AiTaskState.Success(result)
                } catch (e: TimeoutCancellationException) {
                    _scanState.value = AiTaskState.Error("PDF bill scan timed out. Please try again.")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _scanState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to extract PDF bill.")
                }
            }.onFailure { err ->
                _scanState.value = AiTaskState.Error(err.message ?: "Unable to read PDF file.")
            }
        }
    }

    fun scanQrOrReferenceBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            _qrScanState.value = AiTaskState.Loading
            try {
                val res = aiService.scanQrOrReference(bitmap)
                if (res.discoCode != "UNKNOWN") {
                    val scannedDisco = DiscoCompany.fromCode(res.discoCode)
                    val zone = NadraCnicRegionHelper.zoneForDisco(scannedDisco)
                    prefsRepo.setScopedZone(scannedDisco.code, zone.labelEn)
                    _lookupState.update { it.copy(selectedDisco = scannedDisco) }
                }
                if (res.referenceNumber.isNotBlank()) {
                    _lookupState.update { it.copy(referenceNumber = res.referenceNumber, validationError = null) }
                }
                if (res.customerId.isNotBlank()) {
                    _lookupState.update { it.copy(customerId = res.customerId) }
                }
                _qrScanState.value = AiTaskState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "QR/Ref scan failed", e)
                _qrScanState.value = AiTaskState.Error(e.localizedMessage ?: "Could not detect Reference Number or QR.")
            }
        }
    }

    fun clearQrScanState() {
        _qrScanState.value = AiTaskState.Idle
    }

    fun clearScanResult() {
        _scanState.value = AiTaskState.Idle
    }

    fun runAiPredictionAndAdvisor() {
        val state = uiState.value
        val meter = state.activeMeter
        val prompt = buildString {
            appendLine("Analyze this Pakistani household electricity profile and generate a 30-day estimate and advice:")
            appendLine("DISCO: ${state.scopedDisco.code}, Category: ${meter?.categoryCode ?: "NON_PROTECTED"}")
            appendLine("Units logged so far in current cycle: ${state.currentCycleUnits} kWh across ${state.readings.size} readings")
            appendLine("Daily average: ${String.format(Locale.US, "%.1f", state.dailyAverageUnits)} kWh/day")
            appendLine("Local linear 30-day projection: ${state.predicted30DayUnits} kWh, est. PKR ${state.predicted30DayBreakdown?.totalEstimatedBillPkr?.toInt() ?: 0}")
            appendLine("Monthly budget: PKR ${meter?.monthlyBudgetPkr?.toInt() ?: 15000}")
            appendLine("Highlight clearly if nearing the 200-unit Protected cliff or high slab brackets, and provide 3 practical English tips and 3 practical Urdu script tips.")
        }
        viewModelScope.launch {
            _predictionState.value = AiTaskState.Loading
            try {
                val report = aiService.generatePredictionAndAdvice(prompt)
                _predictionState.value = AiTaskState.Success(report)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Prediction timed out", e)
                _predictionState.value = AiTaskState.Error("AI forecast timed out. Local linear projection remains available.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Prediction failed", e)
                _predictionState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to generate AI prediction.")
            }
        }
    }

    fun sendAssistantMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _isChatSending.value) return

        val state = uiState.value
        val userMsg = ChatMessage(id = System.currentTimeMillis(), isUser = true, text = trimmed)
        val botMsgId = System.currentTimeMillis() + 1

        val priorHistory = _chatMessages.value.drop(1).takeLast(10).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }

        val enrichedPrompt = """
            [User Context: DISCO=${state.scopedDisco.code}, Category=${state.activeMeter?.categoryCode ?: "NON_PROTECTED"}, Current Cycle Units=${state.currentCycleUnits} kWh, Daily Avg=${String.format(Locale.US, "%.1f", state.dailyAverageUnits)} kWh]
            $trimmed
        """.trimIndent()

        _chatMessages.update { it + userMsg + ChatMessage(id = botMsgId, isUser = false, text = "", isStreaming = true) }
        _isChatSending.value = true
        _chatError.value = null

        viewModelScope.launch {
            try {
                val finalReply = aiService.streamAssistantMessage(priorHistory, enrichedPrompt) { partial ->
                    _chatMessages.update { list ->
                        list.map { if (it.id == botMsgId) it.copy(text = partial) else it }
                    }
                }
                _chatMessages.update { list ->
                    list.map {
                        if (it.id == botMsgId) {
                            it.copy(
                                text = finalReply.ifBlank { "No response received." },
                                isStreaming = false
                            )
                        } else it
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Assistant timed out", e)
                _chatError.value = "Assistant timed out. Please try again."
                _chatMessages.update { list -> list.filterNot { it.id == botMsgId } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Assistant failed", e)
                _chatError.value = e.localizedMessage ?: "Failed to connect to AI Assistant."
                _chatMessages.update { list -> list.filterNot { it.id == botMsgId } }
            } finally {
                _isChatSending.value = false
            }
        }
    }

    fun exportLocalDataJson(onExportReady: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportLocalDataJson()
            onExportReady(json)
        }
    }

    fun deleteAllLocalData() {
        viewModelScope.launch {
            val freshMeterId = repository.deleteAllLocalData()
            prefsRepo.setActiveMeterId(freshMeterId)
            prefsRepo.clearCnicProfile()
            _lookupState.update { it.copy(referenceNumber = "", customerId = "", validationError = null) }
            _scanState.value = AiTaskState.Idle
            _predictionState.value = AiTaskState.Idle
            val isUrdu = uiState.value.preferences.language == AppLanguage.URDU
            _snackMessage.value = if (isUrdu)
                "تمام مقامی میٹر ریڈنگز، بل اور ریکارڈ حذف کر دیے گئے ہیں۔"
            else
                "All local meter readings, bill history, and overrides have been deleted."
        }
    }

    fun showSnackMessage(message: String) {
        _snackMessage.value = message
    }

    fun consumeSnackMessage() {
        _snackMessage.value = null
    }

    private fun snapshotFromUser(user: FirebaseUser?): AuthSnapshot =
        if (user == null) AuthSnapshot()
        else AuthSnapshot(
            uid = user.uid,
            email = user.email.orEmpty(),
            displayName = user.displayName.orEmpty()
        )
}

private data class BaseDataBundle(
    val prefs: UserPreferences,
    val meters: List<MeterProfileEntity>,
    val activeMeter: MeterProfileEntity?,
    val readings: List<MeterReadingEntity>,
    val bills: List<BillHistoryEntity>
)

private data class AuthBundle(
    val snapshot: AuthSnapshot,
    val isSyncing: Boolean,
    val status: String?
)

private data class ConfigBundle(
    val schedules: Map<String, TariffSchedule>,
    val calcForm: CalculatorFormState,
    val lookupState: BillLookupState,
    val appliances: List<ApplianceItem>,
    val solar: SolarCalculatorState,
    val snack: String?
)

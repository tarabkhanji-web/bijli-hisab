package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.MeterReadingEntity
import com.example.domain.tariff.CnicRegionInsight
import com.example.domain.tariff.ConsumerCategory
import com.example.domain.tariff.DiscoCompany
import com.example.domain.tariff.PakistanZoneOption
import com.example.domain.tariff.TariffSchedule
import com.example.ui.MainUiState
import com.example.ui.theme.BijliTheme

@Composable
fun BillCheckContainerScreen(
    state: MainUiState,
    initialMode: Int,
    onOpenZoneSwitcher: () -> Unit,
    onSwitchZone: (PakistanZoneOption) -> Unit,
    onSaveCnicUsername: (String) -> CnicRegionInsight?,
    onSelectCalcCategory: (ConsumerCategory) -> Unit,
    onCalcUnitsChange: (String) -> Unit,
    onCalcTouSplitChange: (Boolean) -> Unit,
    onCalcPeakUnitsChange: (String) -> Unit,
    onCalcOffPeakUnitsChange: (String) -> Unit,
    onCalcBillingDaysChange: (Int) -> Unit,
    onSaveCalcToHistory: (String) -> Unit,
    onSaveCustomTariff: (TariffSchedule) -> Unit,
    onResetTariff: (DiscoCompany, ConsumerCategory) -> Unit,
    onLookupReferenceChange: (String) -> Unit,
    onLookupCustomerIdChange: (String) -> Unit,
    onOpenOfficialPortal: () -> Unit,
    onClosePortal: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onNavigateToUploadScanner: () -> Unit,
    onAddMeterReading: (Int, Long, String, Boolean, (Result<MeterReadingEntity>) -> Unit) -> Unit,
    onUpdateMeterDetails: (String, Long, String) -> Unit,
    onDeleteReading: (Long) -> Unit,
    onClearDemoData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val isUrdu = state.preferences.language == AppLanguage.URDU
    var mode by remember(initialMode) { mutableIntStateOf(initialMode.coerceIn(0, 2)) }

    BackHandler(enabled = mode != 0) {
        mode = 0
    }

    val tabs = if (isUrdu) {
        listOf("بل چیک", "کیلکولیٹر", "میٹر ریڈنگ")
    } else {
        listOf("Bill Lookup", "Calculator", "Meter Log")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(14.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outline)
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    val selected = mode == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) ext.cyanContainer else cs.surface)
                            .clickable { mode = idx }
                            .testTag("bill_check_mode_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) ext.cyan else cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        when (mode) {
            0 -> BillLookupScreen(
                state = state,
                onOpenZoneSwitcher = onOpenZoneSwitcher,
                onSwitchZone = onSwitchZone,
                onSaveCnicUsername = onSaveCnicUsername,
                onReferenceChange = onLookupReferenceChange,
                onCustomerIdChange = onLookupCustomerIdChange,
                onOpenOfficialPortal = onOpenOfficialPortal,
                onClosePortal = onClosePortal,
                onOpenQrScanner = onOpenQrScanner,
                onNavigateToUploadScanner = onNavigateToUploadScanner,
                modifier = Modifier.weight(1f)
            )
            1 -> CalculatorScreen(
                state = state,
                onOpenZoneSwitcher = onOpenZoneSwitcher,
                onSelectCategory = onSelectCalcCategory,
                onUnitsChange = onCalcUnitsChange,
                onTouSplitChange = onCalcTouSplitChange,
                onPeakUnitsChange = onCalcPeakUnitsChange,
                onOffPeakUnitsChange = onCalcOffPeakUnitsChange,
                onBillingDaysChange = onCalcBillingDaysChange,
                onSaveToHistory = onSaveCalcToHistory,
                onSaveCustomTariff = onSaveCustomTariff,
                onResetTariff = onResetTariff,
                modifier = Modifier.weight(1f)
            )
            else -> MeterScreen(
                state = state,
                onAddReading = onAddMeterReading,
                onUpdateMeterDetails = onUpdateMeterDetails,
                onDeleteReading = onDeleteReading,
                onClearDemoData = onClearDemoData,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

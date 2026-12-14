package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ElectricMeter
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.MeterReadingEntity
import com.example.ui.MainUiState
import com.example.ui.components.BijliCard
import com.example.ui.components.ChartDataPoint
import com.example.ui.components.DemoDataBanner
import com.example.ui.components.InteractiveConsumptionChart
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateFull
import com.example.ui.components.formatDateShort
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BijliTheme
import com.example.ui.theme.MonoMetricsFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeterScreen(
    state: MainUiState,
    onAddReading: (Int, Long, String, Boolean, (Result<MeterReadingEntity>) -> Unit) -> Unit,
    onUpdateMeterDetails: (String, Long, String) -> Unit,
    onDeleteReading: (Long) -> Unit,
    onClearDemoData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val isUrdu = state.preferences.language == AppLanguage.URDU
    val strings = AppStrings.forLanguage(state.preferences.language)
    val activeMeter = state.activeMeter
    val previousReading = state.previousReading

    var locationInput by remember(activeMeter?.id, activeMeter?.meterLocation) {
        mutableStateOf(activeMeter?.meterLocation.orEmpty())
    }
    var refNoInput by remember(activeMeter?.id, activeMeter?.referenceNumber) {
        mutableStateOf(activeMeter?.referenceNumber.orEmpty())
    }
    var meterLastDateMillis by remember(activeMeter?.id, activeMeter?.lastReadingDateMillis) {
        mutableLongStateOf(
            activeMeter?.lastReadingDateMillis?.takeIf { it > 0L }
                ?: previousReading?.readingDateMillis
                ?: System.currentTimeMillis()
        )
    }
    var showMeterDatePicker by remember { mutableStateOf(false) }

    var newReadingText by remember(previousReading?.id) {
        mutableStateOf(previousReading?.let { (it.readingKwh + 10).toString() } ?: "")
    }
    var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var noteText by remember { mutableStateOf("") }
    var allowReset by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showReadingDatePicker by remember { mutableStateOf(false) }
    var historyTab by remember { mutableIntStateOf(0) } // 0 = Daily, 1 = Monthly

    val parsedInput = newReadingText.toIntOrNull()
    val liveDelta = remember(parsedInput, previousReading, allowReset) {
        when {
            parsedInput == null -> null
            previousReading == null -> 0
            allowReset && parsedInput < previousReading.readingKwh -> parsedInput
            else -> parsedInput - previousReading.readingKwh
        }
    }

    val chartPoints = remember(state.readings) {
        state.readings.take(14).reversed().map {
            ChartDataPoint(formatDateShort(it.readingDateMillis), it.unitsUsedDelta, it.isDemoData)
        }
    }

    val monthlyRollups = remember(state.readings) {
        val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.US)
        state.readings
            .groupBy { monthFormat.format(Date(it.readingDateMillis)) }
            .map { (month, list) ->
                Triple(month, list.sumOf { it.unitsUsedDelta }, list.size)
            }
    }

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
                        Text(strings.meterTrackingTitle, style = MaterialTheme.typography.headlineMedium, color = cs.onBackground)
                        Text(
                            text = activeMeter?.let { "${it.label} • ${state.scopedDisco.code}" } ?: state.scopedDisco.code,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.cyan
                        )
                    }
                    StatusPill(text = "${state.currentCycleUnits} kWh")
                }
            }

            if (state.isShowingDemoData) {
                item {
                    DemoDataBanner(
                        message = strings.demoBannerText,
                        actionLabel = strings.clearDemo,
                        onClearDemo = onClearDemoData
                    )
                }
            }

            // Meter Installation Location & Exact Reading Date Card
            item {
                BijliCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = ext.cyan, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isUrdu) "میٹر کی جگہ اور ریڈنگ کی درست تاریخ" else "Meter Location & Exact Reading Date",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = locationInput,
                        onValueChange = { locationInput = it },
                        label = { Text(if (isUrdu) "میٹر کہاں نصب ہے (پتہ / شہر)" else "Meter Installation Address / City") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("meter_location_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = refNoInput,
                        onValueChange = { refNoInput = it },
                        label = { Text(if (isUrdu) "ریفرنس نمبر (${state.scopedDisco.code})" else "Reference No (${state.scopedDisco.code})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1.2f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showMeterDatePicker = true }
                                .testTag("meter_exact_date_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceVariant,
                            border = BorderStroke(1.dp, cs.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = ext.green, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(strings.lastReadingDateLabel, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                    Text(formatDateFull(meterLastDateMillis), style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { onUpdateMeterDetails(locationInput, meterLastDateMillis, refNoInput) },
                            border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(0.8f).minimumInteractiveComponentSize().testTag("save_meter_details_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp), tint = ext.cyan)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isUrdu) "محفوظ" else "Save", color = ext.cyan)
                        }
                    }
                }
            }

            // Log New Reading Card
            item {
                BijliCard(highlightBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ElectricMeter, contentDescription = null, tint = ext.green, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isUrdu) "نئی میٹر ریڈنگ درج کریں" else "Log Meter Reading",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(if (isUrdu) "پچھلی ریڈنگ" else "Previous Reading", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = previousReading?.let { "${it.readingKwh} kWh" } ?: if (isUrdu) "ابھی نہیں" else "None yet",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoMetricsFontFamily),
                                color = cs.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(if (isUrdu) "یونٹ فرق" else "Unit Difference", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = liveDelta?.let { if (it >= 0) "+$it kWh" else "$it kWh (Invalid)" } ?: "--",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoMetricsFontFamily),
                                color = when {
                                    liveDelta == null -> cs.onSurfaceVariant
                                    liveDelta < 0 -> ext.coral
                                    else -> ext.green
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newReadingText,
                        onValueChange = {
                            newReadingText = it.filter { c -> c.isDigit() }.take(7)
                            validationError = null
                        },
                        label = { Text(if (isUrdu) "موجودہ میٹر ریڈنگ (kWh)" else "Current Meter Reading (kWh)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meter_reading_input")
                    )

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showReadingDatePicker = true }
                                .testTag("reading_date_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceVariant,
                            border = BorderStroke(1.dp, cs.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = ext.cyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(formatDateFull(selectedDateMillis), style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                            }
                        }

                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            label = { Text(if (isUrdu) "نوٹ (اختیاری)" else "Note (optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Checkbox(
                            checked = allowReset,
                            onCheckedChange = { allowReset = it },
                            colors = CheckboxDefaults.colors(checkedColor = ext.cyan, checkmarkColor = cs.onPrimary)
                        )
                        Text(
                            if (isUrdu) "میٹر تبدیل ہوا یا صفر سے شروع ہوا" else "Meter replaced / rolled over",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    }

                    if (validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.coral,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val value = newReadingText.toIntOrNull()
                            if (value == null) {
                                validationError = if (isUrdu) "براہِ کرم درست عددی میٹر ریڈنگ درج کریں۔" else "Please enter a valid numeric meter reading."
                                return@Button
                            }
                            onAddReading(value, selectedDateMillis, noteText, allowReset) { res ->
                                res.onSuccess {
                                    noteText = ""
                                    allowReset = false
                                    validationError = null
                                    meterLastDateMillis = maxOf(meterLastDateMillis, selectedDateMillis)
                                }.onFailure { err ->
                                    validationError = err.message ?: "Could not save reading."
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.green, contentColor = cs.onSecondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("save_reading_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isUrdu) "میٹر ریڈنگ محفوظ کریں" else "Save Meter Reading", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Consumption Chart Card
            item {
                BijliCard {
                    Text(strings.consumptionTrend, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    Spacer(Modifier.height(10.dp))
                    InteractiveConsumptionChart(points = chartPoints)
                }
            }

            // History Switcher
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = historyTab == 0,
                        onClick = { historyTab = 0 },
                        label = { Text(if (isUrdu) "یومیہ ریڈنگز (${state.readings.size})" else "Daily Readings (${state.readings.size})") }
                    )
                    FilterChip(
                        selected = historyTab == 1,
                        onClick = { historyTab = 1 },
                        label = { Text(if (isUrdu) "ماہانہ خلاصہ (${monthlyRollups.size})" else "Monthly Summary (${monthlyRollups.size})") }
                    )
                }
            }

            if (historyTab == 0) {
                if (state.readings.isEmpty()) {
                    item {
                        BijliCard {
                            Text(
                                text = if (isUrdu) "ابھی تک کوئی ریڈنگ محفوظ نہیں۔ اوپر اپنی موجودہ میٹر ریڈنگ درج کریں۔"
                                else "No readings logged yet. Add your current meter kWh reading above.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(state.readings, key = { it.id }) { reading ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, cs.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${reading.readingKwh} kWh",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoMetricsFontFamily),
                                            color = cs.onSurface
                                        )
                                        if (reading.isDemoData) {
                                            Spacer(Modifier.width(8.dp))
                                            StatusPill(if (isUrdu) "نمونہ" else "DEMO", containerColor = ext.amberContainer, contentColor = ext.amber)
                                        }
                                    }
                                    Text(
                                        text = "${formatDateFull(reading.readingDateMillis)}${if (reading.note.isNotBlank()) " • ${reading.note}" else ""}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = "+${reading.unitsUsedDelta} u",
                                    containerColor = ext.cyanContainer,
                                    contentColor = ext.cyan
                                )
                                Spacer(Modifier.width(4.dp))
                                IconButton(
                                    onClick = { onDeleteReading(reading.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete reading",
                                        tint = ext.coral
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(monthlyRollups) { (month, totalUnits, count) ->
                    BijliCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(month, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                Text(
                                    if (isUrdu) "$count ریڈنگز درج" else "$count readings logged",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "$totalUnits kWh",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoMetricsFontFamily),
                                color = ext.green
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showReadingDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showReadingDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { selectedDateMillis = it }
                    showReadingDatePicker = false
                }) { Text(if (isUrdu) "ٹھیک ہے" else "OK", color = ext.cyan) }
            },
            dismissButton = {
                TextButton(onClick = { showReadingDatePicker = false }) { Text(if (isUrdu) "منسوخ" else "Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showMeterDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = meterLastDateMillis)
        DatePickerDialog(
            onDismissRequest = { showMeterDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { meterLastDateMillis = it }
                    showMeterDatePicker = false
                }) { Text(if (isUrdu) "ٹھیک ہے" else "OK", color = ext.cyan) }
            },
            dismissButton = {
                TextButton(onClick = { showMeterDatePicker = false }) { Text(if (isUrdu) "منسوخ" else "Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

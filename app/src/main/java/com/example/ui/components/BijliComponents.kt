package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.tariff.TariffSchedule
import com.example.domain.tariff.TariffSlab
import com.example.ui.theme.BijliTheme
import com.example.ui.theme.MonoMetricsFontFamily
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

fun formatPkr(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    return "PKR ${nf.format(amount.roundToInt())}"
}

fun formatDateShort(millis: Long): String =
    SimpleDateFormat("dd MMM", Locale.US).format(Date(millis))

fun formatDateFull(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(millis))

@Composable
fun BijliCard(
    modifier: Modifier = Modifier,
    highlightBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val borderColor = if (highlightBorder) cs.primary.copy(alpha = 0.65f) else cs.outline
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = cs.surface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color = BijliTheme.extended.cyanContainer,
    contentColor: Color = BijliTheme.extended.cyan,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ReadAloudButton(
    isSpeaking: Boolean,
    listenLabel: String,
    stopLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = BijliTheme.extended
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (isSpeaking) ext.amberContainer else ext.cyanContainer,
        border = BorderStroke(1.dp, if (isSpeaking) ext.amber else ext.cyan.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = if (isSpeaking) stopLabel else listenLabel,
                tint = if (isSpeaking) ext.amber else ext.cyan,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (isSpeaking) stopLabel else listenLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isSpeaking) ext.amber else ext.cyan
            )
        }
    }
}

@Composable
fun DemoDataBanner(
    message: String,
    actionLabel: String,
    onClearDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = BijliTheme.extended
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ext.amberContainer.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, ext.amber.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "Demo data notice",
                tint = ext.amber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurface,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onClearDemo)
                    .testTag("clear_demo_button"),
                color = ext.amber,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onTertiary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
fun QuickActionTile(
    label: String,
    icon: ImageVector,
    accentColor: Color = BijliTheme.extended.cyan,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(1.dp, cs.outline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

data class ChartDataPoint(
    val label: String,
    val units: Int,
    val isDemo: Boolean = false
)

@Composable
fun InteractiveConsumptionChart(
    points: List<ChartDataPoint>,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val reducedMotion = rememberReducedMotion()

    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(150.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Log daily meter readings to visualize your consumption chart.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant
            )
        }
        return
    }

    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 550),
        label = "chart_anim"
    )
    val maxUnits = (points.maxOfOrNull { it.units } ?: 1).coerceAtLeast(5)
    val selected = points.getOrNull(selectedIndex) ?: points.last()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${selected.label}: ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
                Text(
                    text = "${selected.units} kWh",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoMetricsFontFamily),
                    color = ext.cyan
                )
            }
            if (selected.isDemo) {
                StatusPill(text = "DEMO", containerColor = ext.amberContainer, contentColor = ext.amber)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isNotEmpty()) {
                            val step = size.width.toFloat() / points.size
                            val idx = (offset.x / step).toInt().coerceIn(0, points.lastIndex)
                            selectedIndex = idx
                        }
                    }
                }
        ) {
            val count = points.size
            val barSlotWidth = size.width / count
            val barWidth = (barSlotWidth * 0.56f).coerceIn(8.dp.toPx(), 26.dp.toPx())
            val chartHeight = size.height - 16.dp.toPx()

            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val y = chartHeight * (1f - frac) + 6.dp.toPx()
                drawLine(
                    color = cs.outline.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val linePath = Path()
            points.forEachIndexed { idx, pt ->
                val ratio = (pt.units.toFloat() / maxUnits.toFloat()) * animProgress
                val barHeight = (chartHeight * ratio).coerceAtLeast(4.dp.toPx())
                val centerX = barSlotWidth * idx + barSlotWidth / 2f
                val left = centerX - barWidth / 2f
                val top = chartHeight - barHeight + 6.dp.toPx()

                val isSelected = idx == selectedIndex
                val brush = if (isSelected) {
                    Brush.verticalGradient(listOf(ext.green, ext.cyan))
                } else {
                    Brush.verticalGradient(
                        listOf(ext.cyan.copy(alpha = 0.65f), ext.cyanContainer)
                    )
                }

                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                if (idx == 0) linePath.moveTo(centerX, top)
                else linePath.lineTo(centerX, top)
            }

            if (points.size > 1) {
                drawPath(
                    path = linePath,
                    color = ext.green.copy(alpha = 0.75f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(points.first().label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            if (points.size > 2) {
                Text(points[points.size / 2].label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
            Text(points.last().label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TariffEditorModal(
    schedule: TariffSchedule,
    onDismiss: () -> Unit,
    onSave: (TariffSchedule) -> Unit,
    onReset: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var effectiveDate by remember(schedule) { mutableStateOf(schedule.effectiveDate) }
    var source by remember(schedule) { mutableStateOf(schedule.source) }
    var fixedCharge by remember(schedule) { mutableStateOf(schedule.fixedChargePkr.toString()) }
    var fpa by remember(schedule) { mutableStateOf(schedule.fpaPerUnitPkr.toString()) }
    var qtr by remember(schedule) { mutableStateOf(schedule.qtrPerUnitPkr.toString()) }
    var fc by remember(schedule) { mutableStateOf(schedule.fcSurchargePerUnitPkr.toString()) }
    var gst by remember(schedule) { mutableStateOf(schedule.gstPercent.toString()) }
    var duty by remember(schedule) { mutableStateOf(schedule.electricityDutyPercent.toString()) }
    var ptv by remember(schedule) { mutableStateOf(schedule.ptvFeePkr.toString()) }
    val slabRates = remember(schedule) {
        mutableStateListOf(*schedule.slabs.map { it.ratePerUnitPkr.toString() }.toTypedArray())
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${schedule.disco.code} • ${schedule.category.titleEn} Tariff",
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Customize slab rates, adjustments & taxes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = cs.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = effectiveDate,
                onValueChange = { effectiveDate = it },
                label = { Text("Effective Date") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = source,
                onValueChange = { source = it },
                label = { Text("Tariff Source / Notification") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text("Energy Slab Rates (PKR / kWh)", style = MaterialTheme.typography.titleMedium, color = ext.cyan)
            Spacer(modifier = Modifier.height(8.dp))
            schedule.slabs.forEachIndexed { idx, slab ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = slab.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = slabRates[idx],
                        onValueChange = { slabRates[idx] = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.width(140.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text("Taxes & Adjustments", style = MaterialTheme.typography.titleMedium, color = ext.green)
            Spacer(modifier = Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fixedCharge,
                    onValueChange = { fixedCharge = it },
                    label = { Text("Fixed (PKR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fpa,
                    onValueChange = { fpa = it },
                    label = { Text("FPA / u") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = qtr,
                    onValueChange = { qtr = it },
                    label = { Text("QTR / u") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fc,
                    onValueChange = { fc = it },
                    label = { Text("FC Sur. / u") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = gst,
                    onValueChange = { gst = it },
                    label = { Text("GST %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = duty,
                    onValueChange = { duty = it },
                    label = { Text("Duty %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ptv,
                    onValueChange = { ptv = it },
                    label = { Text("PTV PKR") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        onReset()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset")
                }
                Button(
                    onClick = {
                        val updatedSlabs = schedule.slabs.mapIndexed { idx, s ->
                            TariffSlab(
                                fromUnit = s.fromUnit,
                                toUnitInclusive = s.toUnitInclusive,
                                ratePerUnitPkr = slabRates[idx].toDoubleOrNull() ?: s.ratePerUnitPkr
                            )
                        }
                        onSave(
                            schedule.copy(
                                effectiveDate = effectiveDate.ifBlank { schedule.effectiveDate },
                                source = source.ifBlank { "User-Verified Custom Schedule" },
                                isUserCustomized = true,
                                slabs = updatedSlabs,
                                fixedChargePkr = fixedCharge.toDoubleOrNull() ?: schedule.fixedChargePkr,
                                fpaPerUnitPkr = fpa.toDoubleOrNull() ?: schedule.fpaPerUnitPkr,
                                qtrPerUnitPkr = qtr.toDoubleOrNull() ?: schedule.qtrPerUnitPkr,
                                fcSurchargePerUnitPkr = fc.toDoubleOrNull() ?: schedule.fcSurchargePerUnitPkr,
                                gstPercent = gst.toDoubleOrNull() ?: schedule.gstPercent,
                                electricityDutyPercent = duty.toDoubleOrNull() ?: schedule.electricityDutyPercent,
                                ptvFeePkr = ptv.toDoubleOrNull() ?: schedule.ptvFeePkr
                            )
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    modifier = Modifier.weight(1.4f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Schedule", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

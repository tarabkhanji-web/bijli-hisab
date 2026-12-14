package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.tariff.DiscoCompany
import com.example.domain.tariff.NadraCnicRegionHelper
import com.example.domain.tariff.PakistanZoneOption
import com.example.ui.theme.BijliTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZoneSwitcherSheet(
    isUrdu: Boolean,
    activeDisco: DiscoCompany,
    onSelectZone: (PakistanZoneOption) -> Unit,
    onDismiss: () -> Unit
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
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = ext.cyan)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isUrdu) "علاقہ اور بجلی کمپنی تبدیل کریں" else "Switch Region & Electricity Company",
                            style = MaterialTheme.typography.titleLarge,
                            color = cs.onSurface
                        )
                        Text(
                            text = if (isUrdu)
                                "آپ کی منتخب کردہ کمپنی کے مطابق پوری ایپ کے ٹیرف اور بل چیک فوکس ہو جائیں گے۔"
                            else
                                "Selecting your city/zone focuses bill lookup, rates & helplines on your DISCO.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = cs.onSurfaceVariant)
                }
            }

            NadraCnicRegionHelper.pakistanZones.forEach { zone ->
                val selected = zone.disco == activeDisco
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onSelectZone(zone)
                            onDismiss()
                        }
                        .testTag("zone_option_${zone.disco.code}"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) ext.cyanContainer else cs.surfaceVariant,
                    border = BorderStroke(1.dp, if (selected) ext.cyan else cs.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isUrdu) zone.provinceUr else zone.provinceEn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (isUrdu) zone.citiesUr else zone.citiesEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = "${zone.disco.fullNameEn} • ${zone.disco.helpline}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.cyan
                            )
                        }
                        StatusPill(
                            text = zone.disco.code,
                            containerColor = if (selected) ext.greenContainer else cs.surface,
                            contentColor = if (selected) ext.green else ext.cyan
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active",
                                tint = ext.green,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

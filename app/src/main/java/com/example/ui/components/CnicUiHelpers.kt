package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.tariff.CnicRegionInsight
import com.example.domain.tariff.DiscoCompany
import com.example.domain.tariff.NadraCnicRegionHelper
import com.example.ui.theme.BijliTheme
import com.example.ui.theme.MonoMetricsFontFamily

/**
 * Formats 13 raw CNIC digits visually as XXXXX-XXXXXXX-X without cursor jump issues.
 */
class CnicVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text.take(13)
        val out = buildString {
            for (i in raw.indices) {
                append(raw[i])
                if ((i == 4 || i == 11) && i < raw.lastIndex) {
                    append('-')
                }
            }
        }
        val offsetTranslator = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, raw.length)
                return when {
                    clamped <= 5 -> clamped
                    clamped <= 12 -> clamped + 1
                    else -> clamped + 2
                }.coerceAtMost(out.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, out.length)
                return when {
                    clamped <= 5 -> clamped
                    clamped <= 13 -> (clamped - 1).coerceAtLeast(0)
                    else -> (clamped - 2).coerceAtLeast(0)
                }.coerceAtMost(raw.length)
            }
        }
        return TransformedText(AnnotatedString(out), offsetTranslator)
    }
}

@Composable
fun CnicLivePreviewPill(
    digitsOnlyInput: String,
    isUrdu: Boolean,
    modifier: Modifier = Modifier
) {
    val ext = BijliTheme.extended
    val cs = MaterialTheme.colorScheme
    val preview = remember(digitsOnlyInput) { NadraCnicRegionHelper.resolveCnic(digitsOnlyInput) }
    AnimatedVisibility(visible = preview != null, modifier = modifier) {
        preview?.let { info ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ext.cyanContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = ext.green, modifier = Modifier.size(18.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isUrdu)
                                "${info.districtUr}، ${info.provinceUr} -> ${info.suggestedDisco.code}"
                            else
                                "${info.districtEn}, ${info.provinceEn} -> ${info.suggestedDisco.code}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        Text(
                            text = "${info.suggestedDisco.fullNameEn} • ${info.suggestedDisco.helpline}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    StatusPill(info.suggestedDisco.code, containerColor = ext.greenContainer, contentColor = ext.green)
                }
            }
        }
    }
}

@Composable
fun QuickCnicResolveDialog(
    isUrdu: Boolean,
    onDismiss: () -> Unit,
    onVerifyAndSwitch: (String) -> CnicRegionInsight?,
    onProceedToBillLookup: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    var cnicDigits by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var verifiedInsight by remember { mutableStateOf<CnicRegionInsight?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surface,
        titleContentColor = cs.onSurface,
        textContentColor = cs.onSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Badge, contentDescription = null, tint = ext.amber, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isUrdu) "شناختی کارڈ سے فوری ڈسکو و بل چیک" else "Quick CNIC Setup & DISCO Switch",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isUrdu)
                        "اپنا 13 ہندسوں کا شناختی کارڈ درج کریں۔ ایپ خودکار طور پر آپ کا شہر اور بجلی کمپنی (DISCO) منتخب کر کے اصل بل چیک کھول دے گی۔ اصل CNIC محفوظ نہیں ہوتا۔"
                    else
                        "Enter your 13-digit CNIC. Bijli Hisab auto-detects your city & DISCO, switches your active workspace, and saves only a masked username (XXXXX-*******-X).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )

                if (verifiedInsight == null) {
                    OutlinedTextField(
                        value = cnicDigits,
                        onValueChange = { raw ->
                            cnicDigits = raw.filter { it.isDigit() }.take(13)
                            errorMsg = null
                        },
                        visualTransformation = remember { CnicVisualTransformation() },
                        label = { Text(if (isUrdu) "شناختی کارڈ نمبر (13 ہندسے)" else "13-Digit CNIC") },
                        placeholder = { Text("36302-1234567-1") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("quick_cnic_input")
                    )

                    CnicLivePreviewPill(digitsOnlyInput = cnicDigits, isUrdu = isUrdu)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = consent,
                            onCheckedChange = { consent = it },
                            colors = CheckboxDefaults.colors(checkedColor = ext.green, checkmarkColor = cs.onSecondary)
                        )
                        Text(
                            text = if (isUrdu)
                                "مقامی طور پر ضلع شناخت اور صرف چھپایا ہوا CNIC محفوظ کرنے کی اجازت ہے۔"
                            else
                                "Resolve NADRA district locally & discard raw CNIC digits.",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurface
                        )
                    }

                    if (errorMsg != null) {
                        Text(errorMsg.orEmpty(), color = ext.coral, style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    val info = verifiedInsight!!
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ext.greenContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, ext.green),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ext.green, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isUrdu) "علاقہ اور کمپنی فعال ہو گئی: ${info.suggestedDisco.code}"
                                    else "Workspace Active: ${info.suggestedDisco.code} (${info.districtEn})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                            }
                            Text(
                                text = info.maskedCnic,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoMetricsFontFamily),
                                color = ext.cyan
                            )
                            Text(
                                text = if (isUrdu)
                                    "ڈسکو کمپنیاں کھلی CNIC-to-Reference API فراہم نہیں کرتیں۔ اپنا 14 ہندسوں کا ریفرنس نمبر پرانے بل یا 8118 SMS سے لے کر بل چیک میں درج کریں:"
                                else
                                    "${info.suggestedDisco.code} requires your 14-digit Reference No. for official bill lookup. Get it from your paper bill or SMS 8118, then open Bill Lookup:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:8118"))
                                            context.startActivity(intent)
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
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (verifiedInsight == null) {
                Button(
                    onClick = {
                        if (!consent) {
                            errorMsg = if (isUrdu) "براہِ کرم اجازت منتخب کریں۔" else "Please confirm local privacy consent."
                            return@Button
                        }
                        val err = DiscoCompany.validateCnic(cnicDigits)
                        if (err != null) {
                            errorMsg = err
                            return@Button
                        }
                        val resolved = onVerifyAndSwitch(cnicDigits)
                        if (resolved == null) {
                            errorMsg = if (isUrdu) "درست 13 ہندسوں کا شناختی کارڈ درج کریں۔" else "Enter a valid 13-digit Pakistani CNIC."
                        } else {
                            verifiedInsight = resolved
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.cyan, contentColor = cs.onPrimary),
                    modifier = Modifier.testTag("quick_cnic_verify_button")
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isUrdu) "تصدیق و ڈسکو منتخب کریں" else "Verify & Switch DISCO")
                }
            } else {
                Button(
                    onClick = {
                        onDismiss()
                        onProceedToBillLookup()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.green, contentColor = cs.onSecondary),
                    modifier = Modifier.testTag("quick_cnic_open_lookup_button")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isUrdu) "بل چیک کھولیں" else "Open Bill Lookup")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isUrdu) "بند کریں" else "Close")
            }
        }
    )
}

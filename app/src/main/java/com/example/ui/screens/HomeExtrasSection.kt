package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.tariff.DiscoCompany
import com.example.ui.components.BijliCard
import com.example.ui.components.BijliHisabLogo
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalizedLabels
import com.example.ui.theme.BijliTheme

private data class BilingualItem(
    val titleEn: String,
    val titleUr: String,
    val bodyEn: String,
    val bodyUr: String,
    val tag: String
)

@Composable
fun HomeAnnouncementsCard(isUrdu: Boolean, strings: LocalizedLabels) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val updates = remember {
        listOf(
            BilingualItem(
                titleEn = "200-Unit Protected Cliff Awareness",
                titleUr = "200 یونٹس پروٹیکٹڈ کیٹیگری کی اہم شرط",
                bodyEn = "Consuming 201+ units for a single month shifts a household from Protected to Non-Protected slabs for 6 months.",
                bodyUr = "اگر ایک مہینے میں 201 یا زائد یونٹ استعمال ہوں تو صارف 6 ماہ کے لیے نان پروٹیکٹڈ سلیب میں چلا جاتا ہے۔",
                tag = "TARIFF"
            ),
            BilingualItem(
                titleEn = "Peak Evening Hours (6 PM – 10 PM)",
                titleUr = "پیک آورز (شام 6 تا رات 10 بجے)",
                bodyEn = "Shifting iron, water motors, and washing machines outside evening peak hours helps keep bills lower.",
                bodyUr = "استری، موٹر اور واشنگ مشین پیک آورز کے علاوہ چلانے سے بل میں نمایاں کمی آتی ہے۔",
                tag = "SAVINGS"
            ),
            BilingualItem(
                titleEn = "Solar Net Metering Guidance",
                titleUr = "سولر نیٹ میٹرنگ رہنمائی",
                bodyEn = "Check 3-phase green meter eligibility, AEDB certified installer checks, and indicative payback in Solar Services.",
                bodyUr = "اپنے تھری فیز گرین میٹر، مستند انسٹالر اور نیٹ میٹرنگ کی مکمل تفصیلات سولر سروسز میں دیکھیں۔",
                tag = "SOLAR"
            )
        )
    }

    BijliCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = ext.amber, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.announcementsTitle, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
        }
        Spacer(Modifier.height(10.dp))
        updates.forEachIndexed { idx, item ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                StatusPill(text = item.tag, containerColor = ext.amberContainer, contentColor = ext.amber)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (isUrdu) item.titleUr else item.titleEn,
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurface
                    )
                    Text(
                        text = if (isUrdu) item.bodyUr else item.bodyEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            }
            if (idx < updates.lastIndex) {
                HorizontalDivider(color = cs.outline.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }
}

@Composable
fun HomeFaqCard(isUrdu: Boolean, strings: LocalizedLabels) {
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended
    val faqs = remember {
        listOf(
            BilingualItem(
                titleEn = "Where do I find my 14-digit Reference Number?",
                titleUr = "14 ہندسوں کا ریفرنس نمبر کہاں ہوتا ہے؟",
                bodyEn = "It is printed at the top-left of every PITC DISCO bill. For K-Electric, use your 13-digit Account Number.",
                bodyUr = "یہ آپ کے بجلی کے بل کے اوپری بائیں حصے میں درج ہوتا ہے۔ کے-الیکٹرک صارفین 13 ہندسوں کا اکاؤنٹ نمبر استعمال کریں۔",
                tag = "BILL"
            ),
            BilingualItem(
                titleEn = "Why does Bijli Hisab open official DISCO portals?",
                titleUr = "بجلی حساب آفیشل پورٹل کیوں کھولتا ہے؟",
                bodyEn = "To protect consumer privacy, avoid CAPTCHA bypasses, and ensure you only see authentic bills directly from your authorized DISCO.",
                bodyUr = "صارف کی رازداری اور سیکیورٹی کے لیے ایپ صرف مستند سرکاری ڈسکو پورٹلز استعمال کرتی ہے اور کوئی جعلی بل نہیں دکھاتی۔",
                tag = "TRUST"
            ),
            BilingualItem(
                titleEn = "How do I switch my region or electricity company later?",
                titleUr = "میں بعد میں اپنا علاقہ یا بجلی کمپنی کیسے تبدیل کر سکتا ہوں؟",
                bodyEn = "Tap the active DISCO Zone badge on Home or open Profile -> Switch Region/Zone anytime.",
                bodyUr = "ہوم اسکرین پر موجود علاقے کے بٹن یا پروفائل میں جا کر کسی بھی وقت اپنی بجلی کمپنی تبدیل کریں۔",
                tag = "MODE"
            )
        )
    }
    var expandedIdx by remember { mutableIntStateOf(0) }

    BijliCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = ext.cyan, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.faqTitle, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
        }
        Spacer(Modifier.height(10.dp))
        faqs.forEachIndexed { idx, faq ->
            val open = expandedIdx == idx
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { expandedIdx = if (open) -1 else idx },
                color = cs.surfaceVariant,
                border = BorderStroke(1.dp, if (open) ext.cyan.copy(alpha = 0.55f) else cs.outline),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isUrdu) faq.titleUr else faq.titleEn,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = ext.cyan
                        )
                    }
                    AnimatedVisibility(visible = open) {
                        Text(
                            text = if (isUrdu) faq.bodyUr else faq.bodyEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeSupportAndFooterCard(
    isUrdu: Boolean,
    strings: LocalizedLabels,
    activeDisco: DiscoCompany,
    onOpenServices: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val ext = BijliTheme.extended

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BijliCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = ext.green, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.contactSupportTitle, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                }
                StatusPill(activeDisco.code, containerColor = ext.greenContainer, contentColor = ext.green)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isUrdu)
                    "${activeDisco.fullNameEn} (${activeDisco.helpline}) — بجلی کی خرابی، بل شکایت یا نئے کنکشن کے لیے 118 یا سرکاری پورٹل سے رابطہ کریں۔"
                else
                    "${activeDisco.fullNameEn} (${activeDisco.helpline}) — For power faults, billing complaints, or new connections, dial 118 or use your official portal.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:118")))
                        }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.green),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.PhoneInTalk, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isUrdu) "ہیلپ لائن 118" else "Dial 118")
                }
                OutlinedButton(
                    onClick = onOpenServices,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.cyan),
                    modifier = Modifier.weight(1.2f).minimumInteractiveComponentSize()
                ) {
                    Text(if (isUrdu) "${activeDisco.code} سروسز کھولیں" else "${activeDisco.code} Services")
                }
            }
        }

        // Branded Bijli Hisab Footer
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceVariant.copy(alpha = 0.75f),
            border = BorderStroke(1.dp, cs.outline)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BijliHisabLogo(size = 40.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    Text(
                        text = strings.footerNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
    }
}

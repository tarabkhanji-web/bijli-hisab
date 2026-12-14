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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppLanguage
import com.example.domain.tariff.DiscoCompany
import com.example.domain.tariff.NadraCnicRegionHelper
import com.example.domain.tariff.PakistanZoneOption
import com.example.ui.components.BijliHisabLogo
import com.example.ui.components.CnicLivePreviewPill
import com.example.ui.components.CnicVisualTransformation
import com.example.ui.components.StackedBilingualBrandTitle
import com.example.ui.components.StatusPill
import com.example.ui.theme.BijliTheme
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.SecondaryNavy
import com.example.ui.theme.UrduScriptFontFamily
import com.example.util.rememberVoiceReadAloud

@Composable
fun OnboardingVoiceScreen(
    initialLanguage: AppLanguage,
    initialDisco: DiscoCompany,
    voiceIntroEnabled: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onCompleteOnboarding: (AppLanguage, PakistanZoneOption, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = BijliTheme.extended
    val voiceController = rememberVoiceReadAloud()

    var selectedLanguage by remember(initialLanguage) { mutableStateOf(initialLanguage) }
    var selectedZone by remember(initialDisco) {
        mutableStateOf(NadraCnicRegionHelper.zoneForDisco(initialDisco))
    }
    var optionalCnicDigits by remember { mutableStateOf("") }
    var hasAutoSpoken by remember { mutableStateOf(false) }

    val isUrdu = selectedLanguage == AppLanguage.URDU

    val introScriptUr =
        "بجلی حساب، Bijli Hisab میں خوش آمدید۔ اس ایپ کے ذریعے آپ آسانی سے چیک کر سکتے ہیں کہ آپ کا بجلی کا بل ٹھیک آیا ہے یا نہیں، موجودہ مہینے اور پچھلے سال کے یونٹ ریٹ کا موازنہ کر سکتے ہیں، ریفرنس نمبر یا کیو آر کوڈ سے سرکاری بل دیکھ سکتے ہیں اور اپنا میٹر و لوکیشن ریکارڈ رکھ سکتے ہیں۔ براہِ کرم اپنی زبان اور اپنے شہر کی بجلی کمپنی منتخب کریں۔"

    val introScriptEn =
        "Welcome to Bijli Hisab, بجلی حساب. With this app you can easily check whether your electricity bill is accurate, compare this month's per-unit rate against last year, look up official bills by Reference Number or QR code, and track your meter reading dates. Please choose your language and your region's electricity company below."

    val activeScript = if (isUrdu) introScriptUr else introScriptEn

    LaunchedEffect(voiceController.isReady, voiceIntroEnabled) {
        if (voiceIntroEnabled && voiceController.isReady && !hasAutoSpoken) {
            hasAutoSpoken = true
            voiceController.speak("onboarding_intro", activeScript, isUrdu)
        }
    }

    DisposableEffect(Unit) {
        onDispose { voiceController.stop() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepNavy)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_pakistan_electricity_bg),
            contentDescription = "Pakistan smart electricity grid backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.32f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DeepNavy.copy(alpha = 0.72f),
                            SecondaryNavy.copy(alpha = 0.90f),
                            DeepNavy.copy(alpha = 0.97f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .testTag("onboarding_list"),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Stacked Bilingual Header
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BijliHisabLogo(size = 86.dp)
                        Spacer(Modifier.height(12.dp))
                        StackedBilingualBrandTitle(showTagline = true)
                    }
                }

                // 2. Voiceover Intro Player Card with Live Bilingual Captions
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SecondaryNavy.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = if (voiceController.isSpeaking) ext.green else ext.cyan,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isUrdu) "آواز میں تعارف (Voice Intro)" else "Voiceover Introduction",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CleanWhite
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        voiceController.speakOrStop("onboarding_intro", activeScript, isUrdu)
                                    },
                                    border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("onboarding_voice_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (voiceController.isSpeaking) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = null,
                                        tint = if (voiceController.isSpeaking) ext.amber else ext.cyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (voiceController.isSpeaking) {
                                            if (isUrdu) "روکیں" else "Stop"
                                        } else {
                                            if (isUrdu) "دوبارہ سنیں" else "Replay"
                                        },
                                        color = if (voiceController.isSpeaking) ext.amber else ext.cyan
                                    )
                                }
                            }

                            Text(
                                text = introScriptUr,
                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = UrduScriptFontFamily),
                                color = CleanWhite
                            )
                            Text(
                                text = introScriptEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CleanWhite.copy(alpha = 0.8f)
                            )

                            if (voiceController.usingFallbackEnglishVoice || voiceController.hasTtsError) {
                                Text(
                                    text = if (isUrdu)
                                        "نوٹ: اگر آپ کے فون میں اردو آواز پیک انسٹال نہیں تو اوپر تحریری رہنمائی پڑھیں یا سادہ آواز سنیں۔"
                                    else
                                        "Voice captions remain readable above if offline TTS voice data is unavailable.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.amber
                                )
                            }
                        }
                    }
                }

                // 3. Language Choice: Urdu vs English
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SecondaryNavy.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, ext.cyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Translate, contentDescription = null, tint = ext.cyan)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isUrdu) "1. اپنی زبان منتخب کریں" else "1. Choose App Language",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CleanWhite
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                listOf(
                                    AppLanguage.URDU to "اردو (آسان فہم)",
                                    AppLanguage.ENGLISH to "English"
                                ).forEach { (lang, title) ->
                                    val chosen = selectedLanguage == lang
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                selectedLanguage = lang
                                                onSelectLanguage(lang)
                                                if (voiceIntroEnabled) {
                                                    val script = if (lang == AppLanguage.URDU) introScriptUr else introScriptEn
                                                    voiceController.speak("onboarding_intro", script, lang == AppLanguage.URDU)
                                                }
                                            }
                                            .testTag("onboarding_lang_${lang.code}"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (chosen) ext.cyanContainer else DeepNavy.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, if (chosen) ext.cyan else CleanWhite.copy(alpha = 0.25f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (chosen) ext.cyan else CleanWhite
                                            )
                                            if (chosen) {
                                                Spacer(Modifier.width(6.dp))
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ext.green, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Optional Quick Auto-Detect by CNIC (Auto-selects city & DISCO)
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SecondaryNavy.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, ext.amber.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Badge, contentDescription = null, tint = ext.amber)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isUrdu) "اختیاری: شناختی کارڈ سے فوری علاقہ شناخت" else "Optional: Auto-Detect Region by CNIC",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CleanWhite
                                )
                            }
                            Text(
                                text = if (isUrdu)
                                    "ابتدائی 5 ہندسے لکھنے سے آپ کا شہر اور بجلی کمپنی خودکار منتخب ہو جائے گی۔ اصل نمبر محفوظ نہیں ہوتا۔"
                                else
                                    "Typing your first 5 CNIC digits auto-selects your city & DISCO below. Raw CNIC is never saved.",
                                style = MaterialTheme.typography.labelSmall,
                                color = CleanWhite.copy(alpha = 0.78f)
                            )
                            OutlinedTextField(
                                value = optionalCnicDigits,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(13)
                                    optionalCnicDigits = digits
                                    NadraCnicRegionHelper.resolveCnic(digits)?.let { insight ->
                                        selectedZone = NadraCnicRegionHelper.zoneForDisco(insight.suggestedDisco)
                                    }
                                },
                                visualTransformation = remember { CnicVisualTransformation() },
                                label = { Text(if (isUrdu) "13 ہندسوں کا شناختی کارڈ (اختیاری)" else "13-Digit CNIC (Optional)") },
                                placeholder = { Text("36302-1234567-1") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = CleanWhite,
                                    unfocusedTextColor = CleanWhite,
                                    focusedBorderColor = ext.amber,
                                    unfocusedBorderColor = CleanWhite.copy(alpha = 0.35f),
                                    focusedLabelColor = ext.amber,
                                    unfocusedLabelColor = CleanWhite.copy(alpha = 0.72f)
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("onboarding_cnic_input")
                            )
                            CnicLivePreviewPill(digitsOnlyInput = optionalCnicDigits, isUrdu = isUrdu)
                        }
                    }
                }

                // 5. Region / City -> Electricity Company (DISCO) Header
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = ext.green)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isUrdu) "2. اپنا علاقہ اور بجلی کمپنی منتخب کریں" else "2. Select Your Region & Electricity Company",
                                style = MaterialTheme.typography.titleMedium,
                                color = CleanWhite
                            )
                            Text(
                                text = if (isUrdu)
                                    "ایپ صرف آپ کی منتخب کردہ کمپنی (مثلاً MEPCO، LESCO یا KE) کے ریٹس اور بل چیک دکھائے گی۔ بعد میں پروفائل سے تبدیل بھی کر سکتے ہیں۔"
                                else
                                    "The app will tailor bill lookup, rates & helplines strictly to your chosen DISCO. You can switch anytime.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CleanWhite.copy(alpha = 0.78f)
                            )
                        }
                    }
                }

                items(NadraCnicRegionHelper.pakistanZones, key = { it.id }) { zone ->
                    val chosen = selectedZone.disco == zone.disco
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedZone = zone }
                            .testTag("onboarding_zone_${zone.disco.code}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (chosen) ext.cyanContainer else SecondaryNavy.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, if (chosen) ext.cyan else CleanWhite.copy(alpha = 0.2f))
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
                                    color = CleanWhite
                                )
                                Text(
                                    text = if (isUrdu) zone.citiesUr else zone.citiesEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CleanWhite.copy(alpha = 0.8f)
                                )
                            }
                            StatusPill(
                                text = zone.disco.code,
                                containerColor = if (chosen) ext.greenContainer else DeepNavy,
                                contentColor = if (chosen) ext.green else ext.cyan
                            )
                            if (chosen) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = ext.green, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                // 6. Continue CTA
                item {
                    Button(
                        onClick = {
                            voiceController.stop()
                            onCompleteOnboarding(selectedLanguage, selectedZone, optionalCnicDigits)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.green, contentColor = DeepNavy),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_continue_button")
                    ) {
                        Text(
                            text = if (isUrdu)
                                "شروع کریں (${selectedZone.disco.code})"
                            else
                                "Start Using Bijli Hisab (${selectedZone.disco.code})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

# Bijli Hisab | بجلی حساب — Architecture & Play Store Readiness Guide

> **Tagline (EN):** Your Smart Electricity & Solar Companion.
> **Tagline (UR):** آپ کی بجلی، آپ کا حساب، سب کچھ ایک جگہ۔

---

## 1. Current Architecture Overview

- **Platform:** Native Android (Kotlin + Jetpack Compose + Material Design 3 + Edge-to-Edge).
- **Navigation:** 5-tab bottom bar (`MainActivity.kt`):
  1. **Home (`ہوم`)** — Meter selector, Urdu/English RTL/LTR toggle, Light/Dark theme toggle, Quick Bill Check by Reference No., 200-unit Protected tracker, Service Shortcuts, Recent Activity, Energy Guidance/FAQs, and Voice Read-Aloud (`TextToSpeech`).
  2. **Electricity (`بجلی`)** — 3-mode hub (`BillCheckContainerScreen.kt`):
     - *Official Bill Lookup* (`BillLookupScreen.kt`): DISCO selector (LESCO, MEPCO, IESCO, FESCO, GEPCO, PESCO, HESCO, SEPCO, QESCO, KE), 14-digit Reference / Consumer ID validation, embedded WebView official portal + Android `PrintManager` PDF/Print, and honest CNIC notice (no fabricated connections).
     - *Pakistan Bill Calculator* (`CalculatorScreen.kt`): Protected, Non-Protected, Lifeline, Time-of-Use (Peak/Off-Peak), 200 vs 400 unit comparisons, billing-day scaling, configurable tariff schedules, and save-to-history.
     - *Meter Tracking* (`MeterScreen.kt`): Daily meter reading logger, delta calculation, meter-reset protection, demo data banner + clear demo.
  3. **Solar (`سولر`)** — Comprehensive Solar Energy Services Center (`SolarCenterScreen.kt`):
     - System sizing estimator (kW, 585W panels, On-Grid/Hybrid/Off-Grid, Battery options, estimated net-metering & payback ranges labeled as estimates), plus 9 expandable educational modules (Panels, Inverters, Batteries, Net Metering, Roof & Orientation, Maintenance, Cost/ROI, Authorized Reference Checklinks, FAQ) with Urdu/English Read-Aloud.
  4. **Reports (`رپورٹس`)** — 5-mode analytics & AI hub (`InsightsScreen.kt` + `FairAnalyzerAndReports.kt`):
     - *AI Bill Scanner*: Zero-permission Android Photo Picker + PDF `PdfRenderer` -> Gemini Vision structured extraction (`BijliAiService.kt`).
     - *Fair Bill Analyzer*: Compares billed units & charges vs logged meter units & tariff schedule (`FairBillAnalyzer.kt`).
     - *3–4 Year Local Archive & Charts*: Year filter (`2023–2026`), provenance badges (`Official Portal`, `Uploaded PDF`, `Uploaded Image`, `Estimate`, `Demo Sample`), Energy vs Tax split bar, yearly comparison, PDF export (`PdfReportGenerator.kt`).
     - *30-Day AI Forecast* (`PredictionAdvisorSubScreen`).
     - *Voice & AI Assistant*: Bilingual chat (`ur-PK` / `en-US` Speech-to-Text `RecognizerIntent` + `TextToSpeech` playback + Gemini streaming).
  5. **Profile (`پروفائل`)** — Services (`118` helpline, TEVTA/PVTC/NAVTTC verification guide, safety guide with Read-Aloud, `1Link` payment guide), Multiple Meter Profiles, Language (Urdu RTL default / English LTR), Dark/Light Theme toggle, `POST_NOTIFICATIONS` permission + test reminder (`NotificationReminderHelper.kt`), Tariff Schedule Editor, Appliance Load Calculator, and Privacy/JSON Export/Delete All Local Data.

---

## 2. Local Persistence Schema

- **Room (`bijli_hisab_db`, v2)** in `BijliDatabase.kt`:
  - `meter_profiles`: Meter label, DISCO, consumer category, reference number, sanctioned load, budget PKR, due day, `isDemoProfile`.
  - `meter_readings`: `meterProfileId` (indexed), cumulative `readingKwh`, `unitsUsedDelta`, TOU peak/off-peak, timestamp, `isDemoData`.
  - `bill_history`: 15+ fields (`previousReadingKwh`, `currentReadingKwh`, `billingDays`, `tariffSlabLabel`, `fixedChargesPkr`, `gstPkr`, `electricityDutyPkr`, `fpaPkr`, `qtrPkr`, `ptvAndSurchargesPkr`, `arrearsOrCreditsPkr`, `latePaymentSurchargePkr`, `sourceType`, `paidStatus`, `isEstimate`, `isDemoData`).
  - `tariff_overrides`: Custom JSON tariff schedules keyed by `<DISCO>_<CATEGORY>`.
- **DataStore (`bijli_prefs`)** in `UserPreferencesRepository.kt`:
  - Active meter ID, default language (`AppLanguage.URDU`), theme (`isDarkMode`), budget alerts toggle, due-date reminders toggle.

---

## 3. Environment & External Integration Boundaries

- **AI Logic:** Configured via `app/google-services.json` using **Firebase AI Logic** (`Firebase.ai`) and **Firebase App Check** (`configureAppCheck`). No hardcoded API keys are stored in source code. For custom third-party secrets, declare keys in `.env` / AI Studio Secrets panel (never in `local.properties`).
- **Pending External Credentials / Backend Services (Not Fabricated):**
  1. Official DISCO REST APIs & NEPRA live tariff feeds (not publicly exposed; app opens official `https://bill.pitc.com.pk`, `lesco.gov.pk`, `ke.com.pk` portals and supports user-verified PDF/photo uploads).
  2. Official NADRA / PITC CNIC-to-meter discovery API (requires government/utility authorization; app explicitly blocks fake results).
  3. Cloud Sync / Auth / Push Backend (currently local-first in Room + DataStore; Firebase Firestore + Google Sign-In via `CredentialManager` + FCM not yet provisioned).
  4. Verified AEDB/PEC installer directory API (Solar Center shows non-commercial guidance and AEDB official verification links instead of fabricated business phone numbers).

---

## 4. Google Play Store Readiness & Data Safety Summary

- **App Title:** `Bijli Hisab` (11 chars, within 30-char Play limit; no emojis or promotional claims).
- **Application ID:** `com.aistudio.bijlihisab.rxmqkp` (locked).
- **Permissions Declared:**
  - `INTERNET`: Official DISCO WebView portals & Gemini AI Logic requests.
  - `CAMERA`: Runtime-requested only when user taps Camera QR/Reference scanner.
  - `POST_NOTIFICATIONS`: Runtime-requested on Android 13+ when enabling reminders.
  - Broad media storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`) are **omitted**; uses Android Photo Picker (`PickVisualMedia`) and `OpenDocument` for PDFs.
- **Data Safety Highlights:**
  - Meter readings, bills, and tariff overrides are stored locally on-device; users can export JSON or permanently delete all local data from **Profile -> Privacy & Local Data Controls**.
  - Images/PDFs sent to AI Bill Scanner or chat prompts are transmitted securely only upon user action to Gemini via Firebase AI Logic.
- **Play Console Steps Remaining:**
  1. Generate upload/release keystore & configure Play App Signing.
  2. Host a public HTTPS Privacy Policy URL matching Section 4 disclosures.
  3. Supply 2–8 phone/tablet screenshots (Urdu RTL + English LTR, Light & Dark modes) & 1024×500 feature graphic.
  4. Complete Play Console Data Safety, Content Rating (IARC), and Target Audience declarations, then upload signed `.aab` via `./gradlew :app:bundleRelease`.

---

## 5. Build & Test Commands

```bash
# Compile & assemble debug APK
./gradlew :app:assembleDebug

# Run domain tariff, validation, and fairness unit tests
./gradlew :app:testDebugUnitTest --tests "com.example.TariffEngineTest"
```

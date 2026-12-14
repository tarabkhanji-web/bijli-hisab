package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "bijli_prefs")

enum class AppLanguage(val code: String, val label: String) {
    URDU("ur", "اردو"),
    ENGLISH("en", "EN")
}

data class UserPreferences(
    val activeMeterId: Long = 1L,
    val language: AppLanguage = AppLanguage.URDU, // Urdu default for first-time users
    val isDarkMode: Boolean = true,
    val budgetAlertsEnabled: Boolean = true,
    val dueDateRemindersEnabled: Boolean = true,
    val hasCompletedOnboarding: Boolean = false,
    val scopedDiscoCode: String = "",
    val selectedZoneLabel: String = "",
    val userCnicMasked: String = "",
    val cnicDistrict: String = "",
    val cnicProvince: String = "",
    val voiceIntroEnabled: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val ACTIVE_METER_ID = longPreferencesKey("active_meter_id")
        val LANGUAGE = stringPreferencesKey("app_language")
        val DARK_MODE = booleanPreferencesKey("app_dark_mode")
        val BUDGET_ALERTS = booleanPreferencesKey("budget_alerts_enabled")
        val DUE_REMINDERS = booleanPreferencesKey("due_date_reminders_enabled")
        val HAS_ONBOARDED = booleanPreferencesKey("has_completed_onboarding")
        val SCOPED_DISCO_CODE = stringPreferencesKey("scoped_disco_code")
        val SELECTED_ZONE_LABEL = stringPreferencesKey("selected_zone_label")
        val USER_CNIC_MASKED = stringPreferencesKey("user_cnic_masked")
        val CNIC_DISTRICT = stringPreferencesKey("cnic_district")
        val CNIC_PROVINCE = stringPreferencesKey("cnic_province")
        val VOICE_INTRO_ENABLED = booleanPreferencesKey("voice_intro_enabled")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val savedLang = prefs[Keys.LANGUAGE]
        val resolvedLanguage = when (savedLang) {
            AppLanguage.ENGLISH.code -> AppLanguage.ENGLISH
            AppLanguage.URDU.code -> AppLanguage.URDU
            else -> AppLanguage.URDU
        }
        UserPreferences(
            activeMeterId = prefs[Keys.ACTIVE_METER_ID] ?: 1L,
            language = resolvedLanguage,
            isDarkMode = prefs[Keys.DARK_MODE] ?: true,
            budgetAlertsEnabled = prefs[Keys.BUDGET_ALERTS] ?: true,
            dueDateRemindersEnabled = prefs[Keys.DUE_REMINDERS] ?: true,
            hasCompletedOnboarding = prefs[Keys.HAS_ONBOARDED] ?: false,
            scopedDiscoCode = prefs[Keys.SCOPED_DISCO_CODE].orEmpty(),
            selectedZoneLabel = prefs[Keys.SELECTED_ZONE_LABEL].orEmpty(),
            userCnicMasked = prefs[Keys.USER_CNIC_MASKED].orEmpty(),
            cnicDistrict = prefs[Keys.CNIC_DISTRICT].orEmpty(),
            cnicProvince = prefs[Keys.CNIC_PROVINCE].orEmpty(),
            voiceIntroEnabled = prefs[Keys.VOICE_INTRO_ENABLED] ?: true
        )
    }

    suspend fun setActiveMeterId(meterId: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_METER_ID] = meterId }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setDarkMode(isDark: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = isDark }
    }

    suspend fun setBudgetAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BUDGET_ALERTS] = enabled }
    }

    suspend fun setDueDateRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DUE_REMINDERS] = enabled }
    }

    suspend fun completeOnboarding(
        language: AppLanguage,
        discoCode: String,
        zoneLabel: String,
        activeMeterId: Long
    ) {
        context.dataStore.edit {
            it[Keys.LANGUAGE] = language.code
            it[Keys.SCOPED_DISCO_CODE] = discoCode
            it[Keys.SELECTED_ZONE_LABEL] = zoneLabel
            it[Keys.ACTIVE_METER_ID] = activeMeterId
            it[Keys.HAS_ONBOARDED] = true
        }
    }

    suspend fun setScopedZone(discoCode: String, zoneLabel: String) {
        context.dataStore.edit {
            it[Keys.SCOPED_DISCO_CODE] = discoCode
            it[Keys.SELECTED_ZONE_LABEL] = zoneLabel
        }
    }

    suspend fun saveCnicProfile(maskedCnic: String, district: String, province: String) {
        context.dataStore.edit {
            it[Keys.USER_CNIC_MASKED] = maskedCnic
            it[Keys.CNIC_DISTRICT] = district
            it[Keys.CNIC_PROVINCE] = province
        }
    }

    suspend fun clearCnicProfile() {
        context.dataStore.edit {
            it[Keys.USER_CNIC_MASKED] = ""
            it[Keys.CNIC_DISTRICT] = ""
            it[Keys.CNIC_PROVINCE] = ""
        }
    }

    suspend fun setVoiceIntroEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VOICE_INTRO_ENABLED] = enabled }
    }
}

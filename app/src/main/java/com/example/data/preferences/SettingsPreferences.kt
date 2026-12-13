package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gurda_saathi_settings")

data class AppSettings(
    val dailyFluidLimitMl: Int = 1200,
    val monthlyBudget: Double = 50000.0,
    val currencyCode: String = "PKR",
    val themeMode: String = "SYSTEM",
    val fingerprintLockEnabled: Boolean = false,
    val startupChimeEnabled: Boolean = true,
    val notificationChimeEnabled: Boolean = true,
    val chimeVolume: Float = 0.8f,
    val hydrationReminderEnabled: Boolean = false,
    val hydrationReminderHours: Int = 3,
    val lastBackupTimestampMillis: Long = 0L,
)

class SettingsPreferences(private val context: Context) {
    private object Keys {
        val DAILY_FLUID_LIMIT_ML = intPreferencesKey("daily_fluid_limit_ml")
        val MONTHLY_BUDGET = doublePreferencesKey("monthly_budget")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FINGERPRINT_LOCK = booleanPreferencesKey("fingerprint_lock")
        val STARTUP_CHIME = booleanPreferencesKey("startup_chime")
        val NOTIFICATION_CHIME = booleanPreferencesKey("notification_chime")
        val CHIME_VOLUME = floatPreferencesKey("chime_volume")
        val HYDRATION_REMINDER = booleanPreferencesKey("hydration_reminder")
        val HYDRATION_HOURS = intPreferencesKey("hydration_hours")
        val LAST_BACKUP = stringPreferencesKey("last_backup_ms")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            dailyFluidLimitMl = prefs[Keys.DAILY_FLUID_LIMIT_ML] ?: 1200,
            monthlyBudget = prefs[Keys.MONTHLY_BUDGET] ?: 50000.0,
            currencyCode = prefs[Keys.CURRENCY_CODE] ?: "PKR",
            themeMode = prefs[Keys.THEME_MODE] ?: "SYSTEM",
            fingerprintLockEnabled = prefs[Keys.FINGERPRINT_LOCK] ?: false,
            startupChimeEnabled = prefs[Keys.STARTUP_CHIME] ?: true,
            notificationChimeEnabled = prefs[Keys.NOTIFICATION_CHIME] ?: true,
            chimeVolume = prefs[Keys.CHIME_VOLUME] ?: 0.8f,
            hydrationReminderEnabled = prefs[Keys.HYDRATION_REMINDER] ?: false,
            hydrationReminderHours = prefs[Keys.HYDRATION_HOURS] ?: 3,
            lastBackupTimestampMillis = prefs[Keys.LAST_BACKUP]?.toLongOrNull() ?: 0L,
        )
    }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun setDailyFluidLimit(limitMl: Int) {
        context.dataStore.edit { it[Keys.DAILY_FLUID_LIMIT_ML] = limitMl.coerceIn(300, 4000) }
    }

    suspend fun setMonthlyBudget(amount: Double) {
        context.dataStore.edit { it[Keys.MONTHLY_BUDGET] = amount.coerceAtLeast(0.0) }
    }

    suspend fun setCurrencyCode(code: String) {
        context.dataStore.edit { it[Keys.CURRENCY_CODE] = code }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setFingerprintLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FINGERPRINT_LOCK] = enabled }
    }

    suspend fun setStartupChimeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STARTUP_CHIME] = enabled }
    }

    suspend fun setNotificationChimeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATION_CHIME] = enabled }
    }

    suspend fun setChimeVolume(volume: Float) {
        context.dataStore.edit { it[Keys.CHIME_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setHydrationReminder(enabled: Boolean, hours: Int? = null) {
        context.dataStore.edit {
            it[Keys.HYDRATION_REMINDER] = enabled
            if (hours != null) it[Keys.HYDRATION_HOURS] = hours.coerceIn(1, 12)
        }
    }

    suspend fun updateLastBackupTimestamp(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP] = millis.toString() }
    }
}

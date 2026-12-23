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
import com.example.security.PinSecurityHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gurda_saathi_settings")

data class AppSettings(
    val dailyFluidLimitMl: Int = 1200,
    val monthlyBudget: Double = 50000.0,
    val allowanceCycle: String = "WEEKLY",
    val allowanceAmount: Double = 10000.0,
    val nextAllowanceMillis: Long = defaultNextAllowanceMillis("WEEKLY"),
    val currencyCode: String = "PKR",
    val themeMode: String = "SYSTEM",
    val fingerprintLockEnabled: Boolean = false,
    val pinLockEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val pinLength: Int = 4,
    val startupChimeEnabled: Boolean = true,
    val notificationChimeEnabled: Boolean = true,
    val chimeVolume: Float = 0.8f,
    val hydrationReminderEnabled: Boolean = false,
    val hydrationReminderHours: Int = 3,
    val lastBackupTimestampMillis: Long = 0L,
    val autoBackupUri: String = "",
) {
    val hasPinConfigured: Boolean
        get() = pinHash.isNotBlank() && pinSalt.isNotBlank()
}

fun defaultNextAllowanceMillis(cycle: String, fromMillis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = fromMillis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 0)
    }
    when (cycle) {
        "YEARLY" -> cal.add(Calendar.YEAR, 1)
        "MONTHLY" -> cal.add(Calendar.MONTH, 1)
        else -> cal.add(Calendar.DAY_OF_YEAR, 7)
    }
    return cal.timeInMillis
}

class SettingsPreferences(private val context: Context) {
    private object Keys {
        val DAILY_FLUID_LIMIT_ML = intPreferencesKey("daily_fluid_limit_ml")
        val MONTHLY_BUDGET = doublePreferencesKey("monthly_budget")
        val ALLOWANCE_CYCLE = stringPreferencesKey("allowance_cycle")
        val ALLOWANCE_AMOUNT = doublePreferencesKey("allowance_amount")
        val NEXT_ALLOWANCE_MS = stringPreferencesKey("next_allowance_ms")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FINGERPRINT_LOCK = booleanPreferencesKey("fingerprint_lock")
        val PIN_LOCK = booleanPreferencesKey("pin_lock")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_LENGTH = intPreferencesKey("pin_length")
        val STARTUP_CHIME = booleanPreferencesKey("startup_chime")
        val NOTIFICATION_CHIME = booleanPreferencesKey("notification_chime")
        val CHIME_VOLUME = floatPreferencesKey("chime_volume")
        val HYDRATION_REMINDER = booleanPreferencesKey("hydration_reminder")
        val HYDRATION_HOURS = intPreferencesKey("hydration_hours")
        val LAST_BACKUP = stringPreferencesKey("last_backup_ms")
        val AUTO_BACKUP_URI = stringPreferencesKey("auto_backup_uri")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val cycle = prefs[Keys.ALLOWANCE_CYCLE] ?: "WEEKLY"
        AppSettings(
            dailyFluidLimitMl = prefs[Keys.DAILY_FLUID_LIMIT_ML] ?: 1200,
            monthlyBudget = prefs[Keys.MONTHLY_BUDGET] ?: 50000.0,
            allowanceCycle = cycle,
            allowanceAmount = prefs[Keys.ALLOWANCE_AMOUNT] ?: 10000.0,
            nextAllowanceMillis = prefs[Keys.NEXT_ALLOWANCE_MS]?.toLongOrNull()
                ?: defaultNextAllowanceMillis(cycle),
            currencyCode = prefs[Keys.CURRENCY_CODE] ?: "PKR",
            themeMode = prefs[Keys.THEME_MODE] ?: "SYSTEM",
            fingerprintLockEnabled = prefs[Keys.FINGERPRINT_LOCK] ?: false,
            pinLockEnabled = prefs[Keys.PIN_LOCK] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            pinLength = prefs[Keys.PIN_LENGTH] ?: 4,
            startupChimeEnabled = prefs[Keys.STARTUP_CHIME] ?: true,
            notificationChimeEnabled = prefs[Keys.NOTIFICATION_CHIME] ?: true,
            chimeVolume = prefs[Keys.CHIME_VOLUME] ?: 0.8f,
            hydrationReminderEnabled = prefs[Keys.HYDRATION_REMINDER] ?: false,
            hydrationReminderHours = prefs[Keys.HYDRATION_HOURS] ?: 3,
            lastBackupTimestampMillis = prefs[Keys.LAST_BACKUP]?.toLongOrNull() ?: 0L,
            autoBackupUri = prefs[Keys.AUTO_BACKUP_URI] ?: "",
        )
    }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun setDailyFluidLimit(limitMl: Int) {
        context.dataStore.edit { it[Keys.DAILY_FLUID_LIMIT_ML] = limitMl.coerceIn(300, 4000) }
    }

    suspend fun setMonthlyBudget(amount: Double) {
        context.dataStore.edit { it[Keys.MONTHLY_BUDGET] = amount.coerceAtLeast(0.0) }
    }

    suspend fun setAllowanceConfig(cycle: String, amount: Double, nextAllowanceMillis: Long) {
        context.dataStore.edit {
            it[Keys.ALLOWANCE_CYCLE] = cycle
            it[Keys.ALLOWANCE_AMOUNT] = amount.coerceAtLeast(0.0)
            it[Keys.NEXT_ALLOWANCE_MS] = nextAllowanceMillis.toString()
        }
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

    suspend fun setPinCode(pin: String) {
        val salt = PinSecurityHelper.generateSalt()
        val hash = PinSecurityHelper.hashPin(pin, salt)
        context.dataStore.edit {
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
            it[Keys.PIN_LENGTH] = pin.length.coerceIn(4, 6)
            it[Keys.PIN_LOCK] = true
        }
    }

    suspend fun setPinLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PIN_LOCK] = enabled }
    }

    suspend fun clearPinCode() {
        context.dataStore.edit {
            it.remove(Keys.PIN_SALT)
            it.remove(Keys.PIN_HASH)
            it.remove(Keys.PIN_LENGTH)
            it[Keys.PIN_LOCK] = false
        }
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

    suspend fun setAutoBackupUri(uri: String) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_URI] = uri }
    }

    suspend fun isCloudMigrationDone(uid: String): Boolean {
        val key = booleanPreferencesKey("cloud_migrated_$uid")
        return context.dataStore.data.map { it[key] ?: false }.first()
    }

    suspend fun markCloudMigrationDone(uid: String) {
        val key = booleanPreferencesKey("cloud_migrated_$uid")
        context.dataStore.edit { it[key] = true }
    }

    suspend fun applyRemoteSettings(
        dailyFluidLimitMl: Int,
        monthlyBudget: Double,
        allowanceCycle: String,
        allowanceAmount: Double,
        nextAllowanceMillis: Long,
        currencyCode: String,
        themeMode: String,
        startupChimeEnabled: Boolean,
        notificationChimeEnabled: Boolean,
        chimeVolume: Float,
        hydrationReminderEnabled: Boolean,
        hydrationReminderHours: Int,
    ) {
        context.dataStore.edit {
            it[Keys.DAILY_FLUID_LIMIT_ML] = dailyFluidLimitMl.coerceIn(300, 4000)
            it[Keys.MONTHLY_BUDGET] = monthlyBudget.coerceAtLeast(0.0)
            it[Keys.ALLOWANCE_CYCLE] = allowanceCycle
            it[Keys.ALLOWANCE_AMOUNT] = allowanceAmount.coerceAtLeast(0.0)
            it[Keys.NEXT_ALLOWANCE_MS] = nextAllowanceMillis.toString()
            it[Keys.CURRENCY_CODE] = currencyCode
            it[Keys.THEME_MODE] = themeMode
            it[Keys.STARTUP_CHIME] = startupChimeEnabled
            it[Keys.NOTIFICATION_CHIME] = notificationChimeEnabled
            it[Keys.CHIME_VOLUME] = chimeVolume.coerceIn(0f, 1f)
            it[Keys.HYDRATION_REMINDER] = hydrationReminderEnabled
            it[Keys.HYDRATION_HOURS] = hydrationReminderHours.coerceIn(1, 12)
        }
    }
}


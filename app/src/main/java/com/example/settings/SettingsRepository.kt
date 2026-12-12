package com.example.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AlertSettings
import com.example.domain.AppThemeMode
import com.example.domain.CurrentUnit
import com.example.domain.ManualChargerSpec
import com.example.domain.VoltageUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ax_charge_prefs")

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.WHITE,
    val animationsEnabled: Boolean = true,
    val monitoringEnabled: Boolean = true,
    val backgroundNotificationEnabled: Boolean = false,
    val pollingIntervalMs: Int = 1000,
    val currentUnit: CurrentUnit = CurrentUnit.MA,
    val voltageUnit: VoltageUnit = VoltageUnit.V,
    val alertSettings: AlertSettings = AlertSettings(),
    val manualChargerSpec: ManualChargerSpec = ManualChargerSpec()
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val MONITORING_ENABLED = booleanPreferencesKey("monitoring_enabled")
        val BACKGROUND_NOTIFICATION_ENABLED = booleanPreferencesKey("background_notification_enabled")
        val POLLING_INTERVAL_MS = intPreferencesKey("polling_interval_ms")
        val CURRENT_UNIT = stringPreferencesKey("current_unit")
        val VOLTAGE_UNIT = stringPreferencesKey("voltage_unit")

        val NOTIFY_PLUGGED = booleanPreferencesKey("notify_plugged")
        val NOTIFY_UNPLUGGED = booleanPreferencesKey("notify_unplugged")
        val NOTIFY_80 = booleanPreferencesKey("notify_80")
        val NOTIFY_90 = booleanPreferencesKey("notify_90")
        val NOTIFY_100 = booleanPreferencesKey("notify_100")
        val NOTIFY_COMPLETE = booleanPreferencesKey("notify_complete")
        val NOTIFY_HIGH_TEMP = booleanPreferencesKey("notify_high_temp")
        val HIGH_TEMP_THRESHOLD = floatPreferencesKey("high_temp_threshold")

        val CHARGER_BRAND = stringPreferencesKey("charger_brand")
        val CHARGER_VOLTAGE = stringPreferencesKey("charger_voltage")
        val CHARGER_CURRENT = stringPreferencesKey("charger_current")
        val CHARGER_WATTAGE = stringPreferencesKey("charger_wattage")
        val CHARGER_CABLE = stringPreferencesKey("charger_cable")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let {
            runCatching { AppThemeMode.valueOf(it) }.getOrNull()
        } ?: AppThemeMode.WHITE

        val currentUnit = prefs[Keys.CURRENT_UNIT]?.let {
            runCatching { CurrentUnit.valueOf(it) }.getOrNull()
        } ?: CurrentUnit.MA

        val voltageUnit = prefs[Keys.VOLTAGE_UNIT]?.let {
            runCatching { VoltageUnit.valueOf(it) }.getOrNull()
        } ?: VoltageUnit.V

        UserPreferences(
            themeMode = theme,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            monitoringEnabled = prefs[Keys.MONITORING_ENABLED] ?: true,
            backgroundNotificationEnabled = prefs[Keys.BACKGROUND_NOTIFICATION_ENABLED] ?: false,
            pollingIntervalMs = (prefs[Keys.POLLING_INTERVAL_MS] ?: 1000).coerceIn(1000, 10000),
            currentUnit = currentUnit,
            voltageUnit = voltageUnit,
            alertSettings = AlertSettings(
                notifyOnPlugged = prefs[Keys.NOTIFY_PLUGGED] ?: true,
                notifyOnUnplugged = prefs[Keys.NOTIFY_UNPLUGGED] ?: false,
                notifyAt80 = prefs[Keys.NOTIFY_80] ?: true,
                notifyAt90 = prefs[Keys.NOTIFY_90] ?: false,
                notifyAt100 = prefs[Keys.NOTIFY_100] ?: true,
                notifyOnChargeComplete = prefs[Keys.NOTIFY_COMPLETE] ?: true,
                notifyOnHighTemp = prefs[Keys.NOTIFY_HIGH_TEMP] ?: true,
                highTempThresholdC = prefs[Keys.HIGH_TEMP_THRESHOLD] ?: 42.0f
            ),
            manualChargerSpec = ManualChargerSpec(
                brand = prefs[Keys.CHARGER_BRAND] ?: "",
                outputVoltageV = prefs[Keys.CHARGER_VOLTAGE] ?: "",
                outputCurrentA = prefs[Keys.CHARGER_CURRENT] ?: "",
                ratedWattageW = prefs[Keys.CHARGER_WATTAGE] ?: "",
                cableType = prefs[Keys.CHARGER_CABLE] ?: ""
            )
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun setMonitoringEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MONITORING_ENABLED] = enabled }
    }

    suspend fun setBackgroundNotificationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BACKGROUND_NOTIFICATION_ENABLED] = enabled }
    }

    suspend fun setPollingIntervalMs(intervalMs: Int) {
        context.dataStore.edit { it[Keys.POLLING_INTERVAL_MS] = intervalMs.coerceIn(1000, 10000) }
    }

    suspend fun setCurrentUnit(unit: CurrentUnit) {
        context.dataStore.edit { it[Keys.CURRENT_UNIT] = unit.name }
    }

    suspend fun setVoltageUnit(unit: VoltageUnit) {
        context.dataStore.edit { it[Keys.VOLTAGE_UNIT] = unit.name }
    }

    suspend fun updateAlertSettings(settings: AlertSettings) {
        context.dataStore.edit {
            it[Keys.NOTIFY_PLUGGED] = settings.notifyOnPlugged
            it[Keys.NOTIFY_UNPLUGGED] = settings.notifyOnUnplugged
            it[Keys.NOTIFY_80] = settings.notifyAt80
            it[Keys.NOTIFY_90] = settings.notifyAt90
            it[Keys.NOTIFY_100] = settings.notifyAt100
            it[Keys.NOTIFY_COMPLETE] = settings.notifyOnChargeComplete
            it[Keys.NOTIFY_HIGH_TEMP] = settings.notifyOnHighTemp
            it[Keys.HIGH_TEMP_THRESHOLD] = settings.highTempThresholdC
        }
    }

    suspend fun updateManualChargerSpec(spec: ManualChargerSpec) {
        context.dataStore.edit {
            it[Keys.CHARGER_BRAND] = spec.brand
            it[Keys.CHARGER_VOLTAGE] = spec.outputVoltageV
            it[Keys.CHARGER_CURRENT] = spec.outputCurrentA
            it[Keys.CHARGER_WATTAGE] = spec.ratedWattageW
            it[Keys.CHARGER_CABLE] = spec.cableType
        }
    }
}

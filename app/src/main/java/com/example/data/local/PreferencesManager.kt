package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kassaku_settings")

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val txNotificationsEnabled: Boolean = true,
    val retentionNotificationsEnabled: Boolean = true,
    val updateNotificationsEnabled: Boolean = true,
    val autoSyncEnabled: Boolean = true,
    val lastSyncEpochMs: Long = 0L,
    val cachedActivePlan: String = "GRATIS_IKLAN",
    val cachedMonthlyTargetIdr: Long = 2_000_000L,
    val cachedAdTargetingEnabled: Boolean = true,
    val pendingSettingsSync: Boolean = false
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TX_NOTIF = booleanPreferencesKey("tx_notif")
        val RETENTION_NOTIF = booleanPreferencesKey("retention_notif")
        val UPDATE_NOTIF = booleanPreferencesKey("update_notif")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync")
        val LAST_SYNC_MS = longPreferencesKey("last_sync_ms")
        val CACHED_ACTIVE_PLAN = stringPreferencesKey("cached_active_plan")
        val CACHED_TARGET_IDR = longPreferencesKey("cached_target_idr")
        val CACHED_AD_TARGETING = booleanPreferencesKey("cached_ad_targeting")
        val PENDING_SETTINGS_SYNC = booleanPreferencesKey("pending_settings_sync")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.SYSTEM
        AppPreferences(
            themeMode = theme,
            txNotificationsEnabled = prefs[Keys.TX_NOTIF] ?: true,
            retentionNotificationsEnabled = prefs[Keys.RETENTION_NOTIF] ?: true,
            updateNotificationsEnabled = prefs[Keys.UPDATE_NOTIF] ?: true,
            autoSyncEnabled = prefs[Keys.AUTO_SYNC] ?: true,
            lastSyncEpochMs = prefs[Keys.LAST_SYNC_MS] ?: 0L,
            cachedActivePlan = prefs[Keys.CACHED_ACTIVE_PLAN] ?: "GRATIS_IKLAN",
            cachedMonthlyTargetIdr = prefs[Keys.CACHED_TARGET_IDR] ?: 2_000_000L,
            cachedAdTargetingEnabled = prefs[Keys.CACHED_AD_TARGETING] ?: true,
            pendingSettingsSync = prefs[Keys.PENDING_SETTINGS_SYNC] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setTxNotifications(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TX_NOTIF] = enabled }
    }

    suspend fun setRetentionNotifications(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RETENTION_NOTIF] = enabled }
    }

    suspend fun setUpdateNotifications(enabled: Boolean) {
        context.dataStore.edit { it[Keys.UPDATE_NOTIF] = enabled }
    }

    suspend fun setAutoSync(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SYNC] = enabled }
    }

    suspend fun updateLastSyncTime(epochMs: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC_MS] = epochMs }
    }

    suspend fun updateCachedPlanSettings(
        activePlan: String,
        monthlyTargetIdr: Long,
        adTargetingEnabled: Boolean,
        pendingSync: Boolean = false
    ) {
        context.dataStore.edit {
            it[Keys.CACHED_ACTIVE_PLAN] = activePlan
            it[Keys.CACHED_TARGET_IDR] = monthlyTargetIdr
            it[Keys.CACHED_AD_TARGETING] = adTargetingEnabled
            it[Keys.PENDING_SETTINGS_SYNC] = pendingSync
        }
    }
}

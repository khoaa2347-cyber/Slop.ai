package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeMode
import com.example.data.model.OfflineSwitchPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "giasu_prefs")

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val offlinePolicy: OfflineSwitchPolicy = OfflineSwitchPolicy.AUTO,
    val manualOfflineEnabled: Boolean = false,
)

class PreferencesRepository(private val context: Context) {
    private val keyTheme = stringPreferencesKey("theme_mode")
    private val keyOfflinePolicy = stringPreferencesKey("offline_policy")
    private val keyManualOffline = booleanPreferencesKey("manual_offline_enabled")

    val preferences: Flow<UserPreferences> = context.applicationContext.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = AppThemeMode.fromRaw(prefs[keyTheme]),
            offlinePolicy = OfflineSwitchPolicy.fromRaw(prefs[keyOfflinePolicy]),
            manualOfflineEnabled = prefs[keyManualOffline] ?: false,
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.applicationContext.dataStore.edit { it[keyTheme] = mode.name }
    }

    suspend fun setOfflinePolicy(policy: OfflineSwitchPolicy) {
        context.applicationContext.dataStore.edit { it[keyOfflinePolicy] = policy.name }
    }

    suspend fun setManualOffline(enabled: Boolean) {
        context.applicationContext.dataStore.edit { it[keyManualOffline] = enabled }
    }
}

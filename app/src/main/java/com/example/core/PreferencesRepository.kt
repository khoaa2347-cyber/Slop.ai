package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeMode
import com.example.data.model.CustomAiProfile
import com.example.data.model.OfflineSwitchPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "giasu_prefs")

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val offlinePolicy: OfflineSwitchPolicy = OfflineSwitchPolicy.AUTO,
    val manualOfflineEnabled: Boolean = false,
    val customAiProfile: CustomAiProfile = CustomAiProfile(),
)

class PreferencesRepository(private val context: Context) {
    private val keyTheme = stringPreferencesKey("theme_mode")
    private val keyOfflinePolicy = stringPreferencesKey("offline_policy")
    private val keyManualOffline = booleanPreferencesKey("manual_offline_enabled")
    private val keyCustomAiProfile = stringPreferencesKey("custom_ai_profile_json")

    val preferences: Flow<UserPreferences> = context.applicationContext.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = AppThemeMode.fromRaw(prefs[keyTheme]),
            offlinePolicy = OfflineSwitchPolicy.fromRaw(prefs[keyOfflinePolicy]),
            manualOfflineEnabled = prefs[keyManualOffline] ?: false,
            customAiProfile = decodeProfile(prefs[keyCustomAiProfile]),
        )
    }

    suspend fun getCustomAiProfileSnapshot(): CustomAiProfile {
        val raw = context.applicationContext.dataStore.data.first()[keyCustomAiProfile]
        return decodeProfile(raw)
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

    suspend fun setCustomAiProfile(profile: CustomAiProfile) {
        context.applicationContext.dataStore.edit { prefs ->
            if (profile.isEmpty) {
                prefs.remove(keyCustomAiProfile)
            } else {
                prefs[keyCustomAiProfile] = encodeProfile(profile)
            }
        }
    }

    suspend fun mergeCustomAiProfile(incoming: CustomAiProfile) {
        if (incoming.isEmpty) return
        context.applicationContext.dataStore.edit { prefs ->
            val current = decodeProfile(prefs[keyCustomAiProfile])
            prefs[keyCustomAiProfile] = encodeProfile(current.mergeWith(incoming))
        }
    }

    suspend fun clearCustomAiProfile() {
        context.applicationContext.dataStore.edit { it.remove(keyCustomAiProfile) }
    }

    private fun encodeProfile(profile: CustomAiProfile): String {
        val obj = JSONObject()
        obj.put("name", profile.name.trim())
        obj.put("style", profile.style.trim())
        val arr = JSONArray()
        profile.facts.forEach { fact ->
            val clean = fact.trim()
            if (clean.isNotEmpty()) arr.put(clean)
        }
        obj.put("facts", arr)
        return obj.toString()
    }

    private fun decodeProfile(raw: String?): CustomAiProfile {
        if (raw.isNullOrBlank()) return CustomAiProfile()
        return runCatching {
            val obj = JSONObject(raw)
            val factsArr = obj.optJSONArray("facts")
            val facts = buildList {
                if (factsArr != null) {
                    for (i in 0 until factsArr.length()) {
                        val item = factsArr.optString(i).trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }
            CustomAiProfile(
                name = obj.optString("name", "").trim(),
                style = obj.optString("style", "").trim(),
                facts = facts,
            )
        }.getOrDefault(CustomAiProfile())
    }
}

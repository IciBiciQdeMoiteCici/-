package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "uslugibg_prefs")

data class AppPreferences(
    val preferredCity: String = "Всички градове",
    val hideGoogleBanner: Boolean = false
)

data class TrialPromptPrefs(
    val activeSeconds: Int = 0,
    val promptShown: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val PREFERRED_CITY = stringPreferencesKey("preferred_city")
        val HIDE_GOOGLE_BANNER = booleanPreferencesKey("hide_google_banner")
        fun activeSeconds(uid: String) = intPreferencesKey("trial_active_seconds_$uid")
        fun trialPromptShown(uid: String) = booleanPreferencesKey("trial_prompt_shown_$uid")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            preferredCity = prefs[Keys.PREFERRED_CITY] ?: "Всички градове",
            hideGoogleBanner = prefs[Keys.HIDE_GOOGLE_BANNER] ?: false
        )
    }

    fun observeTrialPromptPrefs(uid: String): Flow<TrialPromptPrefs> = context.dataStore.data.map { prefs ->
        TrialPromptPrefs(
            activeSeconds = prefs[Keys.activeSeconds(uid)] ?: 0,
            promptShown = prefs[Keys.trialPromptShown(uid)] ?: false
        )
    }

    suspend fun addActiveSeconds(uid: String, deltaSeconds: Int) {
        if (uid.isBlank() || deltaSeconds <= 0) return
        context.dataStore.edit { prefs ->
            val key = Keys.activeSeconds(uid)
            val current = prefs[key] ?: 0
            if (current < 120) {
                prefs[key] = current + deltaSeconds
            }
        }
    }

    suspend fun markTrialPromptShown(uid: String) {
        if (uid.isBlank()) return
        context.dataStore.edit { prefs ->
            prefs[Keys.trialPromptShown(uid)] = true
        }
    }

    suspend fun setPreferredCity(city: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PREFERRED_CITY] = city
        }
    }

    suspend fun dismissGoogleBanner() {
        context.dataStore.edit { prefs ->
            prefs[Keys.HIDE_GOOGLE_BANNER] = true
        }
    }
}

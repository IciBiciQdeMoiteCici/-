package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "uslugibg_prefs")

data class AppPreferences(
    val preferredCity: String = "Всички градове",
    val hideGoogleBanner: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val PREFERRED_CITY = stringPreferencesKey("preferred_city")
        val HIDE_GOOGLE_BANNER = booleanPreferencesKey("hide_google_banner")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            preferredCity = prefs[Keys.PREFERRED_CITY] ?: "Всички градове",
            hideGoogleBanner = prefs[Keys.HIDE_GOOGLE_BANNER] ?: false
        )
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

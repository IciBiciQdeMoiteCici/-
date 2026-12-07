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
    val isDarkTheme: Boolean? = null, // null = follow system
    val preferredCity: String = "Всички градове",
    val hideGoogleBanner: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val DARK_THEME = stringPreferencesKey("dark_theme_mode") // "system", "dark", "light"
        val PREFERRED_CITY = stringPreferencesKey("preferred_city")
        val HIDE_GOOGLE_BANNER = booleanPreferencesKey("hide_google_banner")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        val darkMode = when (prefs[Keys.DARK_THEME]) {
            "dark" -> true
            "light" -> false
            else -> null
        }
        AppPreferences(
            isDarkTheme = darkMode,
            preferredCity = prefs[Keys.PREFERRED_CITY] ?: "Всички градове",
            hideGoogleBanner = prefs[Keys.HIDE_GOOGLE_BANNER] ?: false
        )
    }

    suspend fun setDarkTheme(isDark: Boolean?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = when (isDark) {
                true -> "dark"
                false -> "light"
                null -> "system"
            }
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

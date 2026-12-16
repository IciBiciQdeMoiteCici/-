package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.safety.TermsMemory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "uslugibg_prefs")

data class AppPreferences(
    val preferredCity: String = "Всички населени места",
    val lastCategory: String = "",
    val lastSubcategories: Set<String> = emptySet(),
    val lastPricingType: String = "ALL",
    val lastListingType: String = "ALL",
    val lastSortOption: String = "RECOMMENDED",
    val hideGoogleBanner: Boolean = false,
    val notifyMessages: Boolean = true,
    val notifyOrders: Boolean = true,
    val notifyReviews: Boolean = true,
    val notifySystem: Boolean = true
)

class UserPreferencesRepository(private val context: Context) : TermsMemory {
    private object Keys {
        val PREFERRED_CITY = stringPreferencesKey("preferred_city")
        val LAST_CATEGORY = stringPreferencesKey("last_category")
        val LAST_SUBCATEGORIES = stringSetPreferencesKey("last_subcategories")
        val LAST_PRICING_TYPE = stringPreferencesKey("last_pricing_type")
        val LAST_LISTING_TYPE = stringPreferencesKey("last_listing_type")
        val LAST_SORT_OPTION = stringPreferencesKey("last_sort_option")
        val HIDE_GOOGLE_BANNER = booleanPreferencesKey("hide_google_banner")
        val NOTIFY_MESSAGES = booleanPreferencesKey("notify_messages")
        val NOTIFY_ORDERS = booleanPreferencesKey("notify_orders")
        val NOTIFY_REVIEWS = booleanPreferencesKey("notify_reviews")
        val NOTIFY_SYSTEM = booleanPreferencesKey("notify_system")
        val ACCEPTED_TERMS = stringSetPreferencesKey("accepted_terms")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            preferredCity = prefs[Keys.PREFERRED_CITY] ?: "Всички населени места",
            lastCategory = prefs[Keys.LAST_CATEGORY] ?: "",
            lastSubcategories = prefs[Keys.LAST_SUBCATEGORIES] ?: emptySet(),
            lastPricingType = prefs[Keys.LAST_PRICING_TYPE] ?: "ALL",
            lastListingType = prefs[Keys.LAST_LISTING_TYPE] ?: "ALL",
            lastSortOption = prefs[Keys.LAST_SORT_OPTION] ?: "RECOMMENDED",
            hideGoogleBanner = prefs[Keys.HIDE_GOOGLE_BANNER] ?: false,
            notifyMessages = prefs[Keys.NOTIFY_MESSAGES] ?: true,
            notifyOrders = prefs[Keys.NOTIFY_ORDERS] ?: true,
            notifyReviews = prefs[Keys.NOTIFY_REVIEWS] ?: true,
            notifySystem = prefs[Keys.NOTIFY_SYSTEM] ?: true
        )
    }

    suspend fun setPreferredCity(city: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PREFERRED_CITY] = city
        }
    }

    suspend fun setCategoryFilter(categoryName: String?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_CATEGORY] = categoryName.orEmpty()
        }
    }

    suspend fun setSubcategoriesFilter(subcategories: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SUBCATEGORIES] = subcategories
        }
    }

    suspend fun setPricingTypeFilter(filterName: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_PRICING_TYPE] = filterName
        }
    }

    suspend fun setListingTypeFilter(filterName: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_LISTING_TYPE] = filterName
        }
    }

    suspend fun setSortOption(sortName: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SORT_OPTION] = sortName
        }
    }

    suspend fun clearExploreFilters() {
        context.dataStore.edit { prefs ->
            prefs[Keys.PREFERRED_CITY] = "Всички населени места"
            prefs[Keys.LAST_CATEGORY] = ""
            prefs[Keys.LAST_SUBCATEGORIES] = emptySet()
            prefs[Keys.LAST_PRICING_TYPE] = "ALL"
            prefs[Keys.LAST_LISTING_TYPE] = "ALL"
            prefs[Keys.LAST_SORT_OPTION] = "RECOMMENDED"
        }
    }

    suspend fun dismissGoogleBanner() {
        context.dataStore.edit { prefs ->
            prefs[Keys.HIDE_GOOGLE_BANNER] = true
        }
    }

    suspend fun setNotifyMessages(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.NOTIFY_MESSAGES] = enabled }
    }

    suspend fun setNotifyOrders(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.NOTIFY_ORDERS] = enabled }
    }

    suspend fun setNotifyReviews(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.NOTIFY_REVIEWS] = enabled }
    }

    suspend fun setNotifySystem(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.NOTIFY_SYSTEM] = enabled }
    }

    override suspend fun remembersTerms(userId: String, version: String): Boolean =
        "$userId:$version" in context.dataStore.data.first()[Keys.ACCEPTED_TERMS].orEmpty()

    override suspend fun rememberTerms(userId: String, version: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCEPTED_TERMS] = prefs[Keys.ACCEPTED_TERMS].orEmpty() + "$userId:$version"
        }
    }

    /** Forgets every setting on this phone, for a deleted account. */
    suspend fun clear() {
        context.dataStore.edit { prefs -> prefs.clear() }
    }
}

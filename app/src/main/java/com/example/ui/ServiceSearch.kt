package com.example.ui

import com.example.data.location.BulgarianLocations
import com.example.data.remote.ListingType
import com.example.data.remote.PricingType
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserRatingSummary
import com.example.data.remote.resolvedCities
import com.example.data.remote.resolvedPricingType
import com.example.data.remote.resolvedSubcategories

/** How a service is delivered: at the client's place, remotely, or either way. */
enum class ServiceModeFilter(val label: String) {
    ALL("На място и дистанционно"),
    IN_PERSON("На място"),
    REMOTE("Дистанционно")
}

/** Everything the Explore screen filters and sorts by. */
data class SearchCriteria(
    val query: String = "",
    val category: ServiceCategory? = null,
    val subcategories: Set<String> = emptySet(),
    val city: String = ServiceCatalog.ALL_LOCATIONS,
    val sort: SortOption = SortOption.DEFAULT,
    val priceFilter: PriceRangeFilter = PriceRangeFilter.ALL,
    val pricingTypeFilter: PricingTypeFilter = PricingTypeFilter.ALL,
    val listingTypeFilter: ListingTypeFilter = ListingTypeFilter.ALL,
    val mode: ServiceModeFilter = ServiceModeFilter.ALL,
    /** The person's own place. Used for location-aware ordering when no place filter is set. */
    val homeCity: String = ""
)

/**
 * Filtering and ordering of marketplace listings. Every order uses only real data: the
 * listing's places and dates and the owner's actual reviews. Nothing is boosted or invented.
 */
object ServiceSearch {

    /** Bayesian prior weight: how many "average" reviews a rating is blended with when ordering. */
    private const val PRIOR_REVIEWS = 3.0

    /** The place listings are ordered around: the chosen place filter, else the person's own place. */
    fun anchorOf(criteria: SearchCriteria): String? =
        criteria.city.takeUnless { it.isBlank() || BulgarianLocations.isArea(it) }
            ?: criteria.homeCity.takeUnless { it.isBlank() || BulgarianLocations.isArea(it) }

    fun filterAndSort(
        listings: List<ServiceListing>,
        criteria: SearchCriteria,
        ratings: Map<String, UserRatingSummary>
    ): List<ServiceListing> = sort(listings.filter { matches(it, criteria) }, criteria, ratings)

    fun isRemote(svc: ServiceListing): Boolean =
        svc.resolvedCities().any { BulgarianLocations.resolve(it).label == ServiceCatalog.REMOTE }

    fun hasPhysicalPlace(svc: ServiceListing): Boolean =
        svc.resolvedCities().any { BulgarianLocations.resolve(it).label != ServiceCatalog.REMOTE }

    fun matches(svc: ServiceListing, criteria: SearchCriteria): Boolean {
        val svcType = ListingType.fromKey(svc.listingType)
        val matchesType = when (criteria.listingTypeFilter) {
            ListingTypeFilter.ALL -> true
            ListingTypeFilter.OFFER -> svcType == ListingType.OFFER
            ListingTypeFilter.REQUEST -> svcType == ListingType.REQUEST
        }
        if (!matchesType) return false

        if (criteria.category != null && svc.category != criteria.category.name) return false

        val svcSubcategories = svc.resolvedSubcategories()
        val matchesSubcategory = criteria.subcategories.isEmpty() ||
            criteria.subcategories.any { selectedSub ->
                svcSubcategories.any { it.equals(selectedSub, ignoreCase = true) } ||
                    svc.customCategory.equals(selectedSub, ignoreCase = true) ||
                    svc.tags.any { it.equals(selectedSub, ignoreCase = true) }
            }
        if (!matchesSubcategory) return false

        val svcCities = svc.resolvedCities()
        val matchesMode = when (criteria.mode) {
            ServiceModeFilter.ALL -> true
            ServiceModeFilter.IN_PERSON -> hasPhysicalPlace(svc)
            ServiceModeFilter.REMOTE -> isRemote(svc)
        }
        if (!matchesMode) return false

        // A city covers its districts and a district also matches listings for the whole city.
        // Remote work is not tied to a place, so the place filter does not apply to it.
        val matchesCity = criteria.mode == ServiceModeFilter.REMOTE ||
            BulgarianLocations.matchesFilter(criteria.city, svcCities)
        if (!matchesCity) return false

        val matchesPrice = when (criteria.priceFilter) {
            PriceRangeFilter.ALL -> true
            PriceRangeFilter.UNDER_100 -> svc.basicPriceBgn <= 100
            PriceRangeFilter.MID_100_300 -> svc.basicPriceBgn in 101..300
            PriceRangeFilter.OVER_300 -> svc.basicPriceBgn > 300
        }
        if (!matchesPrice) return false

        val svcPricingType = svc.resolvedPricingType()
        val matchesPricingType = when (criteria.pricingTypeFilter) {
            PricingTypeFilter.ALL -> true
            PricingTypeFilter.TOTAL -> svcPricingType == PricingType.TOTAL
            PricingTypeFilter.HOURLY -> svcPricingType == PricingType.HOURLY
        }
        if (!matchesPricingType) return false

        val q = criteria.query.trim().lowercase()
        return q.isEmpty() ||
            svc.title.lowercase().contains(q) ||
            svc.description.lowercase().contains(q) ||
            svc.ownerName.lowercase().contains(q) ||
            svcSubcategories.any { it.lowercase().contains(q) } ||
            svc.customCategory.lowercase().contains(q) ||
            svcCities.any { it.lowercase().contains(q) } ||
            svc.tags.any { it.lowercase().contains(q) } ||
            ServiceCategory.fromKey(svc.category).displayName.lowercase().contains(q)
    }

    /** 0: same city or district; 1: same province, nationwide or remote; 2: farther or unknown. */
    fun locationTier(anchor: String?, svc: ServiceListing): Int {
        if (anchor == null) return 0
        val p = BulgarianLocations.proximity(anchor, svc.resolvedCities())
        return when {
            p <= 1.0 -> 0
            p <= 4.0 -> 1
            else -> 2
        }
    }

    fun sort(
        listings: List<ServiceListing>,
        criteria: SearchCriteria,
        ratings: Map<String, UserRatingSummary>
    ): List<ServiceListing> {
        fun count(svc: ServiceListing) = ratings[svc.ownerId]?.reviewCount ?: 0
        fun average(svc: ServiceListing) = ratings[svc.ownerId]?.takeIf { it.reviewCount > 0 }?.averageRating ?: 0.0
        // A listing still waiting for its server time has just been added.
        fun addedAt(svc: ServiceListing) = svc.createdAt?.seconds ?: Long.MAX_VALUE

        val anchor = anchorOf(criteria)
        return when (criteria.sort) {
            SortOption.RECOMMENDED -> {
                val rated = ratings.values.filter { it.reviewCount > 0 }
                val prior = if (rated.isEmpty()) 0.0 else rated.map { it.averageRating }.average()
                fun weighted(svc: ServiceListing): Double {
                    val n = count(svc)
                    return if (n == 0) 0.0 else (PRIOR_REVIEWS * prior + average(svc) * n) / (PRIOR_REVIEWS + n)
                }
                listings.sortedWith(
                    compareBy<ServiceListing> { locationTier(anchor, it) }
                        .thenByDescending { count(it) > 0 }
                        .thenByDescending { weighted(it) }
                        .thenByDescending { addedAt(it) }
                )
            }
            SortOption.TOP_RATED -> listings.sortedWith(
                compareByDescending<ServiceListing> { count(it) > 0 }
                    .thenByDescending { average(it) }
                    .thenByDescending { count(it) }
                    .thenByDescending { addedAt(it) }
            )
            SortOption.MOST_REVIEWED -> listings.sortedWith(
                compareByDescending<ServiceListing> { count(it) }
                    .thenByDescending { average(it) }
                    .thenByDescending { addedAt(it) }
            )
            SortOption.NEAREST -> listings.sortedWith(
                compareBy<ServiceListing> { BulgarianLocations.proximity(anchor, it.resolvedCities()) }
                    .thenByDescending { count(it) > 0 }
                    .thenByDescending { average(it) }
                    .thenByDescending { addedAt(it) }
            )
            SortOption.NEWEST -> listings.sortedByDescending { addedAt(it) }
            SortOption.PRICE_LOW -> listings.sortedBy { it.basicPriceBgn }
            SortOption.PRICE_HIGH -> listings.sortedByDescending { it.basicPriceBgn }
        }
    }

    /** A short, honest description of how the current order works, shown above the results. */
    fun explain(criteria: SearchCriteria): String? {
        val anchor = anchorOf(criteria)
        val where = anchor?.let { BulgarianLocations.shortName(it) }
        return when (criteria.sort) {
            SortOption.RECOMMENDED ->
                if (where != null) {
                    "Първо са обявите за $where и района, после тези с повече и по-добри отзиви, после най-новите."
                } else {
                    "Първо са обявите с повече и по-добри отзиви, после най-новите. Изберете населено място, за да видите първо близките."
                }
            SortOption.NEAREST ->
                if (where != null) "Подредени по разстояние до $where." else "Изберете населено място, за да подредим обявите по близост."
            else -> null
        }
    }
}

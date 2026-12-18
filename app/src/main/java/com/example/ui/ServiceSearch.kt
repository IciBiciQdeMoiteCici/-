package com.example.ui

import com.example.data.directory.DirectoryEntry
import com.example.data.directory.DirectoryProfessions
import com.example.data.directory.DirectoryRanking
import com.example.data.directory.DirectorySearch
import com.example.data.directory.ServiceArea
import com.example.data.location.BulgarianLocations
import com.example.data.remote.ListingType
import com.example.data.remote.PricingType
import com.example.data.remote.ProfessionShortcuts
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserRatingSummary
import com.example.data.remote.resolvedCities
import com.example.data.remote.resolvedPricingType
import com.example.data.remote.resolvedSubcategories
import com.example.ui.components.servicesLine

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

/** Unified search/home item combining marketplace listings and directory businesses. */
sealed interface ExploreResultItem {
    val key: String
    val sortRating: Double

    data class Listing(val service: ServiceListing) : ExploreResultItem {
        override val key: String get() = "listing_${service.id}"
        override val sortRating: Double get() = service.rating
    }

    data class Business(val item: BusinessItem) : ExploreResultItem {
        override val key: String get() = "business_${item.entry.id}"
        override val sortRating: Double get() = item.entry.rating
    }
}

/**
 * Filtering and ordering of marketplace listings and directory businesses.
 */
object ServiceSearch {

    /** Bayesian prior weight: how many "average" reviews a rating is blended with when ordering. */
    private const val PRIOR_REVIEWS = 3.0
    private const val DAY_SECONDS = 86_400L

    /** The place listings are ordered around: the chosen place filter, else the person's own place. */
    fun anchorOf(criteria: SearchCriteria): String? =
        criteria.city.takeUnless { it.isBlank() || BulgarianLocations.isArea(it) }
            ?: criteria.homeCity.takeUnless { it.isBlank() || BulgarianLocations.isArea(it) }

    fun filterAndSort(
        listings: List<ServiceListing>,
        criteria: SearchCriteria,
        ratings: Map<String, UserRatingSummary>,
        sponsoredListingIds: Set<String> = emptySet()
    ): List<ServiceListing> = sort(listings.filter { matches(it, criteria) }, criteria, ratings, sponsoredListingIds)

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
            ListingTypeFilter.COMPANY -> svcType == ListingType.COMPANY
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
            svc.companyName.lowercase().contains(q) ||
            svc.companyAddress.lowercase().contains(q) ||
            svc.companyWebsite.lowercase().contains(q) ||
            svcSubcategories.any { it.lowercase().contains(q) } ||
            svc.customCategory.lowercase().contains(q) ||
            svcCities.any { it.lowercase().contains(q) } ||
            svc.tags.any { it.lowercase().contains(q) } ||
            ServiceCategory.fromKey(svc.category).displayName.lowercase().contains(q)
    }

    fun placesOf(entry: DirectoryEntry): List<String> = buildList {
        if (entry.serviceArea == ServiceArea.NATIONWIDE) add(ServiceCatalog.NATIONWIDE)
        if (entry.serviceArea == ServiceArea.REMOTE) add(ServiceCatalog.REMOTE)
        if (entry.district.isNotBlank()) add(entry.district)
        if (entry.city.isNotBlank()) add(entry.city)
    }

    fun matchesBusiness(
        item: BusinessItem,
        criteria: SearchCriteria,
        minRating: Float = 0f
    ): Boolean {
        val entry = item.entry
        if (criteria.listingTypeFilter == ListingTypeFilter.REQUEST) return false
        if (criteria.priceFilter != PriceRangeFilter.ALL) return false
        if (criteria.pricingTypeFilter != PricingTypeFilter.ALL) return false
        if (criteria.category != null && entry.category != criteria.category.name) return false

        val matchesMode = when (criteria.mode) {
            ServiceModeFilter.ALL -> true
            ServiceModeFilter.IN_PERSON -> entry.serviceArea != ServiceArea.REMOTE
            ServiceModeFilter.REMOTE -> entry.serviceArea == ServiceArea.REMOTE || entry.serviceArea == ServiceArea.NATIONWIDE
        }
        if (!matchesMode) return false

        val matchesCity = criteria.mode == ServiceModeFilter.REMOTE ||
            entry.serviceArea == ServiceArea.NATIONWIDE ||
            BulgarianLocations.matchesFilter(criteria.city, placesOf(entry))
        if (!matchesCity) return false

        if (criteria.subcategories.isNotEmpty()) {
            val shortcutProfession = ProfessionShortcuts.matching(criteria.category, criteria.subcategories)
                ?.let(DirectoryProfessions::forShortcut)?.id
            val matchesShortcut = shortcutProfession != null && shortcutProfession in entry.professions
            val entryProfessions = entry.professions.mapNotNull(DirectoryProfessions::byId)
            val entryLabelText = buildString {
                append(servicesLine(entry))
                append(' ')
                append(entry.subcategories.joinToString(" "))
                append(' ')
                append(entry.description)
                append(' ')
                append(entry.name)
                entryProfessions.forEach { p ->
                    append(' ').append(p.label)
                    p.aliases.forEach { alias -> append(' ').append(alias) }
                }
            }.lowercase()
            val matchesSub = matchesShortcut || criteria.subcategories.any { sub ->
                val clean = sub.trim().lowercase()
                entry.subcategories.any { it.equals(sub, ignoreCase = true) } ||
                    clean in entryLabelText ||
                    DirectorySearch.words(clean).any { word ->
                        word.length >= 4 && DirectoryProfessions.matching(word).any { it.id in entry.professions }
                    }
            }
            if (!matchesSub) return false
        }

        val q = criteria.query.trim().lowercase()
        if (q.isNotEmpty()) {
            val foldedWords = DirectorySearch.words(q)
            val haystack = listOf(
                entry.name,
                servicesLine(entry),
                entry.description,
                entry.city,
                entry.district,
                entry.subcategories.joinToString(" "),
                ServiceCategory.fromKey(entry.category).displayName
            ).joinToString(" ").lowercase()
            val directMatch = q in haystack
            val nameMatch = foldedWords.isNotEmpty() && DirectorySearch.nameMatches(entry, foldedWords)
            val professionMatch = foldedWords.isNotEmpty() && foldedWords.all { word ->
                DirectoryProfessions.matching(word).any { it.id in entry.professions }
            }
            if (!directMatch && !nameMatch && !professionMatch) return false
        }

        if (minRating > 0f && DirectoryRanking.effectiveRating(entry, item.reviews) < minRating) {
            return false
        }

        return true
    }

    /** 0: same city or district; 1: same province, nationwide or remote; 2: farther or unknown. */
    fun locationTier(anchor: String?, svc: ServiceListing): Int =
        locationTierForPlaces(anchor, svc.resolvedCities())

    private fun locationTierForPlaces(anchor: String?, places: List<String>): Int {
        if (anchor == null) return 0
        val p = BulgarianLocations.proximity(anchor, places)
        return when {
            p <= 1.0 -> 0
            p <= 4.0 -> 1
            else -> 2
        }
    }

    fun sort(
        listings: List<ServiceListing>,
        criteria: SearchCriteria,
        ratings: Map<String, UserRatingSummary>,
        sponsoredListingIds: Set<String> = emptySet()
    ): List<ServiceListing> {
        fun count(svc: ServiceListing) = ratings[svc.ownerId]?.reviewCount ?: 0
        fun average(svc: ServiceListing) = ratings[svc.ownerId]?.takeIf { it.reviewCount > 0 }?.averageRating ?: 0.0
        // A listing still waiting for its server time has just been added.
        fun addedAt(svc: ServiceListing) = svc.createdAt?.seconds ?: Long.MAX_VALUE
        fun isSponsored(svc: ServiceListing) = svc.id in sponsoredListingIds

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
                    compareByDescending<ServiceListing> { isSponsored(it) }
                        .thenByDescending { it.rating }
                        .thenBy { locationTier(anchor, it) }
                        .thenByDescending { count(it) > 0 }
                        .thenByDescending { weighted(it) }
                        .thenByDescending { addedAt(it) }
                )
            }
            SortOption.TOP_RATED -> listings.sortedWith(
                compareByDescending<ServiceListing> { isSponsored(it) }
                    .thenByDescending { it.rating }
                    .thenByDescending { count(it) > 0 }
                    .thenByDescending { average(it) }
                    .thenByDescending { count(it) }
                    .thenByDescending { addedAt(it) }
            )
            SortOption.MOST_REVIEWED -> listings.sortedWith(
                compareByDescending<ServiceListing> { isSponsored(it) }
                    .thenByDescending { count(it) }
                    .thenByDescending { it.rating }
                    .thenByDescending { average(it) }
                    .thenByDescending { addedAt(it) }
            )
            SortOption.NEAREST -> listings.sortedWith(
                compareByDescending<ServiceListing> { isSponsored(it) }
                    .thenBy { BulgarianLocations.proximity(anchor, it.resolvedCities()) }
                    .thenByDescending { it.rating }
                    .thenByDescending { count(it) > 0 }
                    .thenByDescending { average(it) }
                    .thenByDescending { addedAt(it) }
            )
            SortOption.NEWEST -> listings.sortedWith(
                compareByDescending<ServiceListing> { isSponsored(it) }
                    .thenByDescending { addedAt(it) }
                    .thenByDescending { it.rating }
            )
            SortOption.PRICE_LOW -> listings.sortedWith(
                compareByDescending<ServiceListing> { isSponsored(it) }
                    .thenBy { it.basicPriceBgn }
                    .thenByDescending { it.rating }
            )
            SortOption.PRICE_HIGH -> listings.sortedWith(
                compareByDescending<ServiceListing> { isSponsored(it) }
                    .thenByDescending { it.basicPriceBgn }
                    .thenByDescending { it.rating }
            )
        }
    }

    fun mergeAndSort(
        listings: List<ServiceListing>,
        businesses: List<BusinessItem>,
        criteria: SearchCriteria,
        ratings: Map<String, UserRatingSummary>,
        minRating: Float = 0f,
        sponsoredListingIds: Set<String> = emptySet()
    ): List<ExploreResultItem> {
        val matchingListings = listings.filter { svc ->
            matches(svc, criteria) && (minRating <= 0f || (ratings[svc.ownerId]?.let { it.reviewCount > 0 && it.averageRating >= minRating } == true) || svc.rating >= minRating)
        }.map { ExploreResultItem.Listing(it) }

        val matchingBusinesses = businesses.filter { matchesBusiness(it, criteria, minRating) }
            .distinctBy { it.entry.id }
            .map { ExploreResultItem.Business(it) }

        val combined = matchingListings + matchingBusinesses
        if (combined.isEmpty()) return emptyList()

        val rated = ratings.values.filter { it.reviewCount > 0 }
        val prior = if (rated.isEmpty()) 0.0 else rated.map { it.averageRating }.average()
        val anchor = anchorOf(criteria)

        fun count(item: ExploreResultItem): Int = when (item) {
            is ExploreResultItem.Listing -> ratings[item.service.ownerId]?.reviewCount ?: 0
            is ExploreResultItem.Business -> item.item.reviews.count
        }

        fun average(item: ExploreResultItem): Double = when (item) {
            is ExploreResultItem.Listing -> ratings[item.service.ownerId]?.takeIf { it.reviewCount > 0 }?.averageRating ?: 0.0
            is ExploreResultItem.Business -> item.item.reviews.takeIf { it.count > 0 }?.average ?: 0.0
        }

        fun weighted(item: ExploreResultItem): Double {
            val n = count(item)
            return if (n == 0) 0.0 else (PRIOR_REVIEWS * prior + average(item) * n) / (PRIOR_REVIEWS + n)
        }

        fun places(item: ExploreResultItem): List<String> = when (item) {
            is ExploreResultItem.Listing -> item.service.resolvedCities()
            is ExploreResultItem.Business -> placesOf(item.item.entry)
        }

        fun recency(item: ExploreResultItem): Long = when (item) {
            is ExploreResultItem.Listing -> item.service.createdAt?.seconds ?: Long.MAX_VALUE
            is ExploreResultItem.Business -> addedOn(item.item.entry) * DAY_SECONDS
        }

        fun isVerifiedBusiness(item: ExploreResultItem): Boolean =
            item is ExploreResultItem.Business && item.item.entry.isOwnerVerified

        fun isSponsored(item: ExploreResultItem): Boolean =
            item is ExploreResultItem.Listing && item.service.id in sponsoredListingIds

        return when (criteria.sort) {
            SortOption.RECOMMENDED -> combined.sortedWith(
                compareByDescending<ExploreResultItem> { isSponsored(it) }
                    .thenByDescending { it.sortRating }
                    .thenBy { locationTierForPlaces(anchor, places(it)) }
                    .thenByDescending { count(it) > 0 || isVerifiedBusiness(it) }
                    .thenByDescending { weighted(it) }
                    .thenByDescending { recency(it) }
                    .thenBy { it.key }
            )
            SortOption.TOP_RATED -> combined.sortedWith(
                compareByDescending<ExploreResultItem> { isSponsored(it) }
                    .thenByDescending { it.sortRating }
                    .thenByDescending { count(it) > 0 }
                    .thenByDescending { average(it) }
                    .thenByDescending { count(it) }
                    .thenByDescending { recency(it) }
                    .thenBy { it.key }
            )
            SortOption.MOST_REVIEWED -> combined.sortedWith(
                compareByDescending<ExploreResultItem> { isSponsored(it) }
                    .thenByDescending { count(it) }
                    .thenByDescending { it.sortRating }
                    .thenByDescending { average(it) }
                    .thenByDescending { recency(it) }
                    .thenBy { it.key }
            )
            SortOption.NEAREST -> combined.sortedWith(
                compareByDescending<ExploreResultItem> { isSponsored(it) }
                    .thenBy { BulgarianLocations.proximity(anchor, places(it)) }
                    .thenByDescending { it.sortRating }
                    .thenByDescending { count(it) > 0 }
                    .thenByDescending { average(it) }
                    .thenByDescending { recency(it) }
                    .thenBy { it.key }
            )
            SortOption.NEWEST -> combined.sortedWith(
                compareByDescending<ExploreResultItem> { isSponsored(it) }
                    .thenByDescending { recency(it) }
                    .thenByDescending { it.sortRating }
                    .thenBy { it.key }
            )
            SortOption.PRICE_LOW -> combined.sortedWith(
                compareByDescending<ExploreResultItem> { isSponsored(it) }
                    .thenBy { if (it is ExploreResultItem.Listing) 0 else 1 }
                    .thenBy { if (it is ExploreResultItem.Listing) it.service.basicPriceBgn else Int.MAX_VALUE }
                    .thenByDescending { it.sortRating }
                    .thenBy { it.key }
            )
            SortOption.PRICE_HIGH -> combined.sortedWith(
                compareByDescending<ExploreResultItem> { isSponsored(it) }
                    .thenBy { if (it is ExploreResultItem.Listing) 0 else 1 }
                    .thenByDescending { if (it is ExploreResultItem.Listing) it.service.basicPriceBgn else Int.MIN_VALUE }
                    .thenByDescending { it.sortRating }
                    .thenBy { it.key }
            )
        }
    }

    /** A short, honest description of how the current order works, shown above the results. */
    fun explain(criteria: SearchCriteria): String? {
        val anchor = anchorOf(criteria)
        val where = anchor?.let { BulgarianLocations.shortName(it) }
        return when (criteria.sort) {
            SortOption.RECOMMENDED ->
                if (where != null) {
                    "Първо са предложенията за $where и района, после тези с повече и по-добри отзиви, после най-новите."
                } else {
                    "Първо са предложенията с повече и по-добри отзиви, после най-новите. Изберете населено място, за да видите първо близките."
                }
            SortOption.NEAREST ->
                if (where != null) "Подредени по разстояние до $where." else "Изберете населено място, за да подредим предложенията по близост."
            else -> null
        }
    }
}

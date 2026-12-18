package com.example.data.ai

import androidx.annotation.Keep
import com.example.data.location.BulgarianLocations
import com.example.data.portfolio.PortfolioProject
import com.example.data.remote.ListingStatus
import com.example.data.remote.ListingType
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.data.remote.resolvedCities
import com.example.data.remote.resolvedListingStatus
import com.example.data.remote.resolvedSubcategories
import com.example.data.schedule.ProviderAvailabilitySettings
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

data class AiClarificationMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val suggestedCategory: ServiceCategory? = null,
    val suggestedSubcategory: String? = null,
    val readyToMatch: Boolean = false
)

data class AiProblemClassification(
    val replyText: String,
    val category: ServiceCategory,
    val subcategory: String,
    val clarifyingQuestions: List<String>,
    val readyForMatching: Boolean,
    val urgencyHint: String = ""
)

data class AiAnalyticsInsight(
    val headline: String,
    val summary: String,
    val actionItems: List<String>
)

@Keep
@IgnoreExtraProperties
data class AiClientRequest(
    @DocumentId val id: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val problemDescription: String = "",
    val category: String = ServiceCategory.OTHER.name,
    val subcategory: String = "",
    val city: String = "",
    val budgetEur: Int = 0,
    val timeframe: String = "",
    val clarifyingAnswers: String = "",
    val matchedProviderIds: List<String> = emptyList(),
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiProviderOffer(
    @DocumentId val id: String = "",
    val requestId: String = "",
    val providerId: String = "",
    val providerName: String = "",
    val clientId: String = "",
    val listingId: String = "",
    val priceEur: Int = 0,
    val timelineLabel: String = "",
    val message: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class SmartMatchRecommendation(
    val listing: ServiceListing,
    val providerProfile: UserProfile?,
    val ratingSummary: UserRatingSummary?,
    val sponsored: Boolean,
    val matchScore: Double,
    val portfolioCount: Int,
    val availability: ProviderAvailabilitySettings?,
    val reasons: List<String>
)

object SmartMatchEngine {

    const val MAX_RECOMMENDATIONS = 5

    fun rankProviders(
        listings: List<ServiceListing>,
        profilesByUid: Map<String, UserProfile>,
        ratingsByUid: Map<String, UserRatingSummary>,
        sponsoredListingIds: Set<String>,
        portfolioCountByUid: Map<String, Int> = emptyMap(),
        availabilityByUid: Map<String, ProviderAvailabilitySettings> = emptyMap(),
        category: ServiceCategory?,
        subcategory: String = "",
        city: String = "",
        budgetEur: Int = 0,
        excludeUserId: String = ""
    ): List<SmartMatchRecommendation> {
        val activeOffers = listings.filter { svc ->
            svc.ownerId != excludeUserId &&
                !svc.hiddenByModerator &&
                svc.resolvedListingStatus() == ListingStatus.ACTIVE &&
                ListingType.fromKey(svc.listingType) != ListingType.REQUEST &&
                (category == null || svc.category == category.name)
        }

        val cityFilter = city.trim()
        val placeFiltered = if (cityFilter.isBlank() || BulgarianLocations.isArea(cityFilter)) {
            activeOffers
        } else {
            val strict = activeOffers.filter { svc ->
                val places = svc.resolvedCities()
                ServiceCatalog.NATIONWIDE in places ||
                    ServiceCatalog.REMOTE in places ||
                    BulgarianLocations.matchesFilter(cityFilter, places)
            }
            strict.ifEmpty { activeOffers }
        }

        val subClean = subcategory.trim().lowercase()

        val scored = placeFiltered.map { svc ->
            val rating = ratingsByUid[svc.ownerId]
            val profile = profilesByUid[svc.ownerId]
            val availability = availabilityByUid[svc.ownerId]
            val portfolioCount = (portfolioCountByUid[svc.ownerId] ?: 0) +
                (profile?.portfolioImages?.size ?: 0)
            val isSponsored = svc.id in sponsoredListingIds

            var score = 0.0
            val reasons = mutableListOf<String>()

            if (subClean.isNotBlank() &&
                (svc.resolvedSubcategories().any { it.lowercase().contains(subClean) } ||
                    svc.title.lowercase().contains(subClean))
            ) {
                score += 25.0
                reasons.add("Точна подкатегория")
            }

            if (cityFilter.isNotBlank() && BulgarianLocations.matchesFilter(cityFilter, svc.resolvedCities())) {
                score += 20.0
                reasons.add("Работи в $cityFilter")
            } else if (ServiceCatalog.NATIONWIDE in svc.resolvedCities()) {
                score += 8.0
                reasons.add("Цялата страна")
            }

            if (rating != null && rating.reviewCount > 0) {
                score += rating.averageRating * 6.0 + rating.reviewCount.coerceAtMost(20) * 0.8
                reasons.add("Рейтинг ${String.format(java.util.Locale.US, "%.1f", rating.averageRating)} (${rating.reviewCount})")
            }

            if (portfolioCount > 0) {
                score += 8.0
                reasons.add("Портфолио със снимки")
            }

            if (availability?.calendarEnabled == true) {
                score += 5.0
                reasons.add("Активен календар")
            }

            if (budgetEur > 0 && svc.basicPriceBgn > 0 && svc.basicPriceBgn <= budgetEur) {
                score += 12.0
                reasons.add("В рамките на бюджета")
            }

            SmartMatchRecommendation(
                listing = svc,
                providerProfile = profile,
                ratingSummary = rating,
                sponsored = isSponsored,
                matchScore = score,
                portfolioCount = portfolioCount,
                availability = availability,
                reasons = reasons
            )
        }

        // Group best listing per provider, keeping sponsored status cleanly, then sort sponsored first!
        val bestPerProvider = scored
            .groupBy { it.listing.ownerId }
            .values
            .mapNotNull { items ->
                items.sortedWith(
                    compareByDescending<SmartMatchRecommendation> { it.sponsored }
                        .thenByDescending { it.matchScore }
                ).firstOrNull()
            }

        return bestPerProvider
            .sortedWith(
                compareByDescending<SmartMatchRecommendation> { it.sponsored }
                    .thenByDescending { it.matchScore }
                    .thenByDescending { it.ratingSummary?.reviewCount ?: 0 }
            )
            .take(MAX_RECOMMENDATIONS)
    }
}

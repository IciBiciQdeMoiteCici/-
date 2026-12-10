package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ServiceCategory(
    val displayName: String,
    val shortName: String,
    val subtitle: String
) {
    CONSTRUCTION(
        displayName = "Строителство и ремонти",
        shortName = "Строителство",
        subtitle = "Зидария, шпакловка, плочки, бани"
    ),
    PROGRAMMING(
        displayName = "Програмиране и код",
        shortName = "Програмиране",
        subtitle = "Уеб, мобилни приложения, скриптове, API"
    ),
    DESIGN(
        displayName = "Дизайн и видео",
        shortName = "Дизайн",
        subtitle = "Лого, UI/UX, интериор, видео монтаж"
    ),
    PLUMBING_ELECTRIC(
        displayName = "Електро и ВиК",
        shortName = "Електро / ВиК",
        subtitle = "Ел. табла, ВиК аварии, монтаж на уреди"
    ),
    MARKETING(
        displayName = "Маркетинг и SEO",
        shortName = "Маркетинг",
        subtitle = "Реклами, SEO оптимизация, социални мрежи"
    ),
    COPYWRITING(
        displayName = "Преводи и текстове",
        shortName = "Преводи",
        subtitle = "Преводи, статии, бизнес документи"
    ),
    TUTORING(
        displayName = "Уроци и консултации",
        shortName = "Обучения",
        subtitle = "Уроци, ИТ менторство, езици"
    ),
    HOME_CLEANING(
        displayName = "Почистване и градина",
        shortName = "Почистване",
        subtitle = "Основно почистване, озеленяване"
    ),
    AUTO_MOVING(
        displayName = "Транспорт и хамали",
        shortName = "Транспорт",
        subtitle = "Преместване, товарен бус, автоуслуги"
    ),
    OTHER(
        displayName = "Други услуги (Къстъм)",
        shortName = "Други",
        subtitle = "Персонализирана услуга по ваш избор"
    );

    companion object {
        fun fromKey(key: String): ServiceCategory =
            entries.firstOrNull { it.name == key } ?: CONSTRUCTION
    }
}

enum class UserRole(val displayName: String, val subtitle: String) {
    SEEKER(
        displayName = "Търся услуги",
        subtitle = "Искам да намирам майстори, програмисти и специалисти"
    ),
    PROVIDER(
        displayName = "Предлагам услуги",
        subtitle = "Искам да публикувам обяви, портфолио и да приемам поръчки"
    ),
    BOTH(
        displayName = "Предлагам и търся",
        subtitle = "Искам да работя като специалист и да поръчвам услуги"
    );

    companion object {
        fun fromKey(key: String): UserRole =
            entries.firstOrNull { it.name == key } ?: BOTH
    }
}

enum class ListingType(
    val sectionTitle: String,
    val badgeLabel: String,
    val shortTabLabel: String
) {
    OFFER(
        sectionTitle = "Предлагам услуга",
        badgeLabel = "Предлагам",
        shortTabLabel = "Предлагам"
    ),
    REQUEST(
        sectionTitle = "Търся услуга",
        badgeLabel = "Търся",
        shortTabLabel = "Търся"
    );

    companion object {
        fun fromKey(key: String): ListingType =
            entries.firstOrNull { it.name == key } ?: OFFER
    }
}

enum class OrderStatus(val displayName: String) {
    PENDING("Изчаква потвърждение"),
    IN_PROGRESS("В процес на работа"),
    DELIVERED("Предадена за преглед"),
    COMPLETED("Завършена"),
    CANCELLED("Отменена");

    companion object {
        fun fromKey(key: String): OrderStatus =
            entries.firstOrNull { it.name == key } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val headline: String = "",
    val city: String = "София",
    val bio: String = "",
    val skills: List<String> = emptyList(),
    val hourlyRateBgn: Int = 0,
    val phone: String = "",
    val phoneConfirmed: Boolean = false,
    val role: String = UserRole.BOTH.name,
    val interestedCategories: List<String> = emptyList(),
    val customServices: List<String> = emptyList(),
    val portfolioDescription: String = "",
    val portfolioImages: List<String> = emptyList(),
    val onboardingCompleted: Boolean = false,
    val photoUrl: String = "",
    val subscriptionActive: Boolean = false,
    val subscriptionTrialUntil: Long = 0L,
    val subscriptionStatus: String = "inactive",
    val subscriptionExpiresAt: Long = 0L,
    val usedPromoCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun UserProfile.effectiveSubscriptionExpiresAt(): Long =
    maxOf(subscriptionExpiresAt, subscriptionTrialUntil)

fun UserProfile.hasActiveSubscription(nowMillis: Long = System.currentTimeMillis()): Boolean {
    val markedActive = subscriptionStatus.equals("active", ignoreCase = true) ||
        (subscriptionActive && subscriptionStatus.isBlank())
    if (!markedActive) return false
    val expiresAt = effectiveSubscriptionExpiresAt()
    return expiresAt > nowMillis
}

fun UserProfile.isSubscriptionExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
    val markedActive = subscriptionStatus.equals("active", ignoreCase = true) ||
        (subscriptionActive && subscriptionStatus.isBlank())
    if (!markedActive) return false
    val expiresAt = effectiveSubscriptionExpiresAt()
    return expiresAt in 1L..nowMillis
}

@Keep
@IgnoreExtraProperties
data class ServiceListing(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerTitle: String = "",
    val ownerCity: String = "София",
    val ownerCities: List<String> = emptyList(),
    val ownerPhone: String = "",
    val title: String = "",
    val listingType: String = ListingType.OFFER.name,
    val category: String = ServiceCategory.CONSTRUCTION.name,
    val customCategory: String = "",
    val description: String = "",
    val tags: List<String> = emptyList(),
    val galleryImages: List<String> = emptyList(),
    val basicTitle: String = "",
    val basicDesc: String = "",
    val basicPriceBgn: Int = 0,
    val basicDays: Int = 0,
    val standardTitle: String = "",
    val standardDesc: String = "",
    val standardPriceBgn: Int = 0,
    val standardDays: Int = 0,
    val premiumTitle: String = "",
    val premiumDesc: String = "",
    val premiumPriceBgn: Int = 0,
    val premiumDays: Int = 0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun ServiceListing.resolvedCities(): List<String> =
    ownerCities.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        .ifEmpty { listOfNotNull(ownerCity.trim().takeIf { it.isNotEmpty() }) }

fun ServiceListing.citiesDisplayText(): String =
    formatOwnerCitySummary(resolvedCities(), fallback = ownerCity.ifBlank { "София" })

fun formatOwnerCitySummary(cities: List<String>, fallback: String = "София"): String {
    val clean = cities.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    return when {
        clean.isEmpty() -> fallback
        "Цяла България" in clean -> "Цяла България"
        clean.size == 1 -> clean.first()
        clean.size == 2 -> {
            val joined = clean.joinToString(", ")
            if (joined.length <= 40) joined else "${clean[0]} +1"
        }
        else -> {
            val two = "${clean[0]}, ${clean[1]} +${clean.size - 2}"
            if (two.length <= 40) two else "${clean[0]} +${clean.size - 1}"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProfileReview(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val rating: Int = 5,
    val orderContext: String = "",
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class UserRatingSummary(
    val averageRating: Double = 0.0,
    val reviewCount: Int = 0
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val serviceId: String = "",
    val serviceTitle: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val participantUids: List<String> = emptyList(),
    val packageTier: String = "Стандартен",
    val priceBgn: Int = 0,
    val deliveryDays: Int = 1,
    val requirements: String = "",
    val status: String = OrderStatus.PENDING.name,
    val reviewed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val serviceTitle: String = "",
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val readByUids: List<String> = emptyList(),
    val completionRequestedBy: String = "",
    val completionConfirmedBy: List<String> = emptyList(),
    val completionRatedByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isUnreadFor(uid: String): Boolean =
        lastSenderId.isNotBlank() && lastSenderId != uid && uid !in readByUids
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

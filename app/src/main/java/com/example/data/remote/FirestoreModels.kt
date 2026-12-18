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
        subtitle = "Гипсокартон, шпакловка, плочки, покриви"
    ),
    PLUMBING_ELECTRIC(
        displayName = "Електрически инсталации и водопровод",
        shortName = "Електро и водопровод",
        subtitle = "Табла, осветление, течове, отопление"
    ),
    REPAIRS_APPLIANCES(
        displayName = "Техника, климатици и домашни ремонти",
        shortName = "Техника и ремонти",
        subtitle = "Климатици, уреди, мебели, ключарство"
    ),
    HOME_CLEANING(
        displayName = "Почистване и дезинфекция",
        shortName = "Почистване",
        subtitle = "Домове, офиси, прозорци, мека мебел"
    ),
    GARDEN_LANDSCAPING(
        displayName = "Градинарство и озеленяване",
        shortName = "Градинарство",
        subtitle = "Косене, поливни системи, дървета, дворове"
    ),
    AUTO_MOVING(
        displayName = "Транспорт, преместване и автоуслуги",
        shortName = "Транспорт",
        subtitle = "Преместване, хамали, пътна помощ, автосервиз"
    ),
    DELIVERY_TRANSPORT(
        displayName = "Доставка и транспорт",
        shortName = "Доставка",
        subtitle = "Превоз, доставка на вещи, транспорт на мебели, преместване"
    ),
    PROGRAMMING(
        displayName = "Програмиране и технологии",
        shortName = "Програмиране",
        subtitle = "Уебсайтове, мобилни приложения, поддръжка"
    ),
    DESIGN(
        displayName = "Графичен и интериорен дизайн",
        shortName = "Дизайн",
        subtitle = "Лого, интериор, визуализации, видео монтаж"
    ),
    MARKETING(
        displayName = "Маркетинг и дигитална реклама",
        shortName = "Маркетинг",
        subtitle = "Социални мрежи, реклами, стратегия"
    ),
    COPYWRITING(
        displayName = "Текстове, редакция и преводи",
        shortName = "Преводи",
        subtitle = "Статии, документи, езикови преводи"
    ),
    TUTORING(
        displayName = "Образование и уроци",
        shortName = "Образование",
        subtitle = "Частни уроци, езици, математика, изпити, музика, компютри"
    ),
    BEAUTY_WELLNESS(
        displayName = "Красота, грижа и здраве",
        shortName = "Красота",
        subtitle = "Фризьорство, маникюр, масаж, тренировки"
    ),
    EVENTS_CATERING(
        displayName = "Събития и развлечения",
        shortName = "Събития",
        subtitle = "Фотографи, DJ, водещи, декоратори, кетъринг, музиканти"
    ),
    ACCOUNTING_LEGAL(
        displayName = "Счетоводство, право и имоти",
        shortName = "Счетоводство",
        subtitle = "Фирми, данъци, договори, консултации"
    ),
    CHILDCARE_ELDERCARE(
        displayName = "Грижа за деца и възрастни",
        shortName = "Лична грижа",
        subtitle = "Детегледачки, социален асистент, грижа за възрастни"
    ),
    PETS(
        displayName = "Домашни любимци",
        shortName = "Любимци",
        subtitle = "Разхождане на кучета, гледане, груминг, къпане и грижа"
    ),
    OTHER(
        displayName = "Персонализирана услуга",
        shortName = "Персонализирана",
        subtitle = "Шивачество, занаяти, специализирани дейности"
    );

    companion object {
        fun fromKey(key: String): ServiceCategory =
            entries.firstOrNull { it.name == key } ?: CONSTRUCTION
    }
}

enum class PricingType(
    val displayName: String,
    val unitLabel: String
) {
    TOTAL(
        displayName = "Обща цена",
        unitLabel = "евро обща цена"
    ),
    HOURLY(
        displayName = "Цена на час",
        unitLabel = "евро на час"
    );

    companion object {
        fun fromKey(key: String?): PricingType =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: TOTAL
    }
}

enum class UserRole(val displayName: String, val subtitle: String) {
    SEEKER(
        displayName = "Търся услуги",
        subtitle = "Искам да намирам майстори и специалисти за моите задачи"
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
        badgeLabel = "Предлагам услуга",
        shortTabLabel = "Предлагам"
    ),
    REQUEST(
        sectionTitle = "Търся услуга",
        badgeLabel = "Търся услуга",
        shortTabLabel = "Търся"
    ),
    COMPANY(
        sectionTitle = "За фирма",
        badgeLabel = "За фирма",
        shortTabLabel = "Фирма"
    );

    companion object {
        fun fromKey(key: String): ListingType =
            entries.firstOrNull { it.name == key } ?: OFFER
    }
}

enum class ListingStatus(val displayName: String) {
    ACTIVE("Активна"),
    IN_PROGRESS("В изпълнение"),
    COMPLETED("Завършена"),
    PAUSED("Спряна");

    companion object {
        fun fromKey(key: String?, fallbackActive: Boolean = true): ListingStatus {
            val clean = key?.trim().orEmpty()
            return entries.firstOrNull { it.name.equals(clean, ignoreCase = true) }
                ?: if (fallbackActive) ACTIVE else PAUSED
        }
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
    /** Chosen place; empty until the person picks one (never assumed). */
    val city: String = "",
    val bio: String = "",
    val skills: List<String> = emptyList(),
    val hourlyRateBgn: Int = 0,
    val phone: String = "",
    val role: String = UserRole.BOTH.name,
    val interestedCategories: List<String> = emptyList(),
    val customServices: List<String> = emptyList(),
    val portfolioDescription: String = "",
    val portfolioImages: List<String> = emptyList(),
    val onboardingCompleted: Boolean = false,
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceListing(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerTitle: String = "",
    val ownerCity: String = "",
    val ownerCities: List<String> = emptyList(),
    val ownerPhone: String = "",
    val companyName: String = "",
    val companyAddress: String = "",
    val companyWebsite: String = "",
    val workingHours: String = "",
    val title: String = "",
    val listingType: String = ListingType.OFFER.name,
    val category: String = ServiceCategory.CONSTRUCTION.name,
    val subcategory: String = "",
    val subcategories: List<String> = emptyList(),
    val customCategory: String = "",
    val pricingType: String = PricingType.TOTAL.name,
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
    val listingStatus: String = ListingStatus.ACTIVE.name,
    /** Set by a moderator. Then only the owner sees the listing. They read the reason and can delete it. */
    val hiddenByModerator: Boolean = false,
    val hiddenReason: String = "",
    val rating: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun normalizeWebsiteUrl(raw: String): String {
    val clean = raw.trim().take(200)
    if (clean.isEmpty()) return ""
    return if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
        clean
    } else {
        "https://$clean"
    }
}

fun isValidWebsiteUrl(url: String): Boolean {
    if (url.isEmpty()) return true
    return url.length <= 200 && url.matches(Regex("^https?://[^\\s]+\\.[^\\s]+$"))
}

fun ServiceListing.resolvedPricingType(): PricingType =
    PricingType.fromKey(pricingType)

fun ServiceListing.formatPriceFull(amountEur: Int = basicPriceBgn): String =
    "$amountEur ${resolvedPricingType().unitLabel}"

fun ServiceListing.resolvedSubcategories(): List<String> =
    subcategories.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        .ifEmpty { listOfNotNull(subcategory.trim().takeIf { it.isNotEmpty() }) }
        .ifEmpty { listOfNotNull(customCategory.trim().takeIf { it.isNotEmpty() }) }

fun ServiceListing.resolvedSubcategoryLabel(): String {
    val subs = resolvedSubcategories()
    if (subs.isNotEmpty()) return subs.joinToString(", ")
    return ServiceCategory.fromKey(category).displayName
}

fun ServiceListing.resolvedListingStatus(): ListingStatus =
    ListingStatus.fromKey(listingStatus, fallbackActive = active)

fun ServiceListing.resolvedCities(): List<String> =
    ownerCities.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        .ifEmpty { listOfNotNull(ownerCity.trim().takeIf { it.isNotEmpty() }) }

/** Shown when a listing names no place; the app never guesses one. */
const val PLACE_NOT_GIVEN = "Не е посочено"

fun ServiceListing.citiesDisplayText(): String =
    formatOwnerCitySummary(resolvedCities(), fallback = ownerCity.ifBlank { PLACE_NOT_GIVEN })

fun formatOwnerCitySummary(cities: List<String>, fallback: String = PLACE_NOT_GIVEN): String {
    val clean = cities.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    return when {
        clean.isEmpty() -> fallback
        ServiceCatalog.NATIONWIDE in clean -> ServiceCatalog.NATIONWIDE
        clean.size <= 3 -> clean.joinToString(", ")
        else -> "${clean[0]}, ${clean[1]} и още ${clean.size - 2} района"
    }
}

fun formatDaysFull(days: Int): String = when {
    days <= 0 -> "По договорка"
    days == 1 -> "1 ден"
    else -> "$days дни"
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

enum class NotificationType(val displayLabel: String) {
    ORDER_NEW("Нова заявка"),
    ORDER_STATUS("Промяна на статус"),
    MESSAGE("Ново съобщение"),
    REVIEW("Нова оценка"),
    SYSTEM("Системно известие");

    companion object {
        fun fromKey(key: String?): NotificationType =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: SYSTEM
    }
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val type: String = NotificationType.SYSTEM.name,
    val title: String = "",
    val body: String = "",
    val read: Boolean = false,
    val targetType: String = "notifications",
    val targetId: String = "",
    val peerId: String = "",
    val peerName: String = "",
    val serviceId: String = "",
    val serviceTitle: String = "",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

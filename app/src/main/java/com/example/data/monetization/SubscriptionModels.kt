package com.example.data.monetization

import androidx.annotation.Keep
import com.example.data.remote.ListingStatus
import com.example.data.remote.ServiceListing
import com.example.data.remote.resolvedListingStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SubscriptionPlan(
    val monthlyPriceCents: Int,
    val maxActiveListings: Int?,
    val displayName: String,
    val badgeLabel: String,
    val priceDisplay: String,
    val playProductId: String,
    val summary: String,
    val features: List<String>
) {
    BASIC(
        monthlyPriceCents = 0,
        maxActiveListings = 3,
        displayName = "Basic",
        badgeLabel = "Безплатен",
        priceDisplay = "0 € / мес.",
        playProductId = "",
        summary = "Всичко необходимо за старт: до 3 активни обяви едновременно и неограничена комуникация.",
        features = listOf(
            "До 3 активни обяви едновременно (свободно място веднага след премахване)",
            "Неограничени запитвания, оферти, чат и оценки от клиенти",
            "Опционален календар за заетост",
            "Основна статистика в профила: преглеждания и получени съобщения"
        )
    ),
    PRO(
        monthlyPriceCents = 499,
        maxActiveListings = 10,
        displayName = "PRO",
        badgeLabel = "4,99 € / мес.",
        priceDisplay = "4,99 € / мес.",
        playProductId = "uslugi_pro_monthly",
        summary = "За активни майстори и специалисти с до 10 активни обяви и пълен бизнес панел.",
        features = listOf(
            "До 10 активни обяви едновременно",
            "Пълен Business Dashboard и Promotion Analytics",
            "AI анализ на представянето (Gemini)",
            "Разширена статистика за запитвания, оферти и рекламни кампании",
            "Структурирано портфолио с проекти „Преди / След“"
        )
    ),
    BUSINESS(
        monthlyPriceCents = 999,
        maxActiveListings = null,
        displayName = "Business",
        badgeLabel = "9,99 € / мес.",
        priceDisplay = "9,99 € / мес.",
        playProductId = "uslugi_business_monthly",
        summary = "За екипи, фирми и топ изпълнители без ограничение в броя активни обяви.",
        features = listOf(
            "Неограничен брой активни обяви",
            "Всички функции от PRO плана",
            "Разширени AI препоръки за ценообразуване и конверсия",
            "Приоритетно управление на бизнеса и обявите",
            "Пълна аналитика за всички кампании и проекти"
        )
    );

    companion object {
        fun fromKey(key: String?): SubscriptionPlan =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: BASIC

        fun fromProductId(productId: String?): SubscriptionPlan? =
            entries.firstOrNull { it.playProductId.isNotBlank() && it.playProductId == productId }
    }
}

enum class SubscriptionStatus(val displayName: String) {
    ACTIVE("Активен"),
    EXPIRED("Изтекъл"),
    CANCELLED("Прекратен"),
    PENDING_VERIFICATION("Очаква потвърждение");

    companion object {
        fun fromKey(key: String?): SubscriptionStatus =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: ACTIVE
    }
}

@Keep
@IgnoreExtraProperties
data class ProviderSubscription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val plan: String = SubscriptionPlan.BASIC.name,
    val status: String = SubscriptionStatus.ACTIVE.name,
    val playProductId: String = "",
    val purchaseToken: String = "",
    val orderId: String = "",
    val startedAtMillis: Long = 0L,
    val expiresAtMillis: Long = 0L,
    val autoRenewing: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object SubscriptionPolicy {

    fun effectivePlan(
        subscription: ProviderSubscription?,
        nowMillis: Long = System.currentTimeMillis()
    ): SubscriptionPlan {
        if (subscription == null) return SubscriptionPlan.BASIC
        val plan = SubscriptionPlan.fromKey(subscription.plan)
        if (plan == SubscriptionPlan.BASIC) return SubscriptionPlan.BASIC
        val status = SubscriptionStatus.fromKey(subscription.status)
        if (status != SubscriptionStatus.ACTIVE) return SubscriptionPlan.BASIC
        if (subscription.expiresAtMillis > 0L && nowMillis > subscription.expiresAtMillis) {
            return SubscriptionPlan.BASIC
        }
        return plan
    }

    fun effectiveStatus(
        subscription: ProviderSubscription?,
        nowMillis: Long = System.currentTimeMillis()
    ): SubscriptionStatus {
        if (subscription == null) return SubscriptionStatus.ACTIVE
        val status = SubscriptionStatus.fromKey(subscription.status)
        val plan = SubscriptionPlan.fromKey(subscription.plan)
        if (plan != SubscriptionPlan.BASIC &&
            status == SubscriptionStatus.ACTIVE &&
            subscription.expiresAtMillis > 0L &&
            nowMillis > subscription.expiresAtMillis
        ) {
            return SubscriptionStatus.EXPIRED
        }
        return status
    }

    fun activeListingsCount(listings: List<ServiceListing>): Int =
        listings.count { it.resolvedListingStatus() == ListingStatus.ACTIVE && !it.hiddenByModerator }

    fun canPublishOrActivate(
        plan: SubscriptionPlan,
        currentActiveCount: Int,
        editingAlreadyActive: Boolean = false
    ): Boolean {
        val cap = plan.maxActiveListings ?: return true
        val effectiveCount = if (editingAlreadyActive) currentActiveCount - 1 else currentActiveCount
        return effectiveCount < cap
    }

    fun excessListingsOverCap(plan: SubscriptionPlan, listings: List<ServiceListing>): Int {
        val cap = plan.maxActiveListings ?: return 0
        return (activeListingsCount(listings) - cap).coerceAtLeast(0)
    }

    fun remainingSlots(plan: SubscriptionPlan, currentActiveCount: Int): Int? {
        val cap = plan.maxActiveListings ?: return null
        return (cap - currentActiveCount).coerceAtLeast(0)
    }

    fun canAccessBusinessDashboard(plan: SubscriptionPlan): Boolean =
        plan == SubscriptionPlan.PRO || plan == SubscriptionPlan.BUSINESS

    fun canAccessAnalytics(plan: SubscriptionPlan): Boolean =
        plan == SubscriptionPlan.PRO || plan == SubscriptionPlan.BUSINESS

    fun canAccessAiAnalyst(plan: SubscriptionPlan): Boolean =
        plan == SubscriptionPlan.PRO || plan == SubscriptionPlan.BUSINESS

    fun canAccessPortfolioProjects(plan: SubscriptionPlan): Boolean =
        plan == SubscriptionPlan.PRO || plan == SubscriptionPlan.BUSINESS

    fun hasPriorityManagement(plan: SubscriptionPlan): Boolean =
        plan == SubscriptionPlan.BUSINESS
}

package com.example.data.monetization

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.concurrent.TimeUnit

enum class BoostPackage(
    val durationDays: Int,
    val priceCents: Int,
    val title: String,
    val priceDisplay: String,
    val playProductId: String,
    val description: String
) {
    DAYS_7(
        durationDays = 7,
        priceCents = 249,
        title = "7 дни",
        priceDisplay = "2,49 €",
        playProductId = "boost_7d",
        description = "Бързо позициониране в началото на категорията и търсенето за 1 седмица."
    ),
    DAYS_14(
        durationDays = 14,
        priceCents = 499,
        title = "14 дни",
        priceDisplay = "4,99 €",
        playProductId = "boost_14d",
        description = "Стабилно присъствие с етикет „Спонсорирано“ за две седмици."
    ),
    DAYS_30(
        durationDays = 30,
        priceCents = 699,
        title = "30 дни",
        priceDisplay = "6,99 €",
        playProductId = "boost_30d",
        description = "Най-изгодна цена на ден за целия месец и приоритет в AI препоръките."
    );

    companion object {
        fun fromKey(key: String?): BoostPackage =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: DAYS_7

        fun fromProductId(productId: String?): BoostPackage? =
            entries.firstOrNull { it.playProductId == productId }
    }
}

enum class BoostPaymentStatus(val displayName: String) {
    PENDING_VERIFICATION("Очаква потвърждение"),
    CONFIRMED("Потвърдено плащане"),
    FAILED("Неуспешно плащане"),
    CANCELLED("Отменено");

    companion object {
        fun fromKey(key: String?): BoostPaymentStatus =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: PENDING_VERIFICATION
    }
}

enum class BoostCampaignStatus(val displayName: String) {
    PENDING_PAYMENT("Изчаква плащане"),
    ACTIVE("Активна"),
    EXPIRED("Изтекла"),
    PAUSED("Спряна");

    companion object {
        fun fromKey(key: String?): BoostCampaignStatus =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: PENDING_PAYMENT
    }
}

@Keep
@IgnoreExtraProperties
data class BoostCampaign(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val ownerId: String = "",
    val listingTitle: String = "",
    val packageKey: String = BoostPackage.DAYS_7.name,
    val durationDays: Int = 7,
    val priceCents: Int = 249,
    val playProductId: String = BoostPackage.DAYS_7.playProductId,
    val purchaseToken: String = "",
    val orderId: String = "",
    val paymentStatus: String = BoostPaymentStatus.PENDING_VERIFICATION.name,
    val campaignStatus: String = BoostCampaignStatus.PENDING_PAYMENT.name,
    val startAtMillis: Long = 0L,
    val endAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isCurrentlySponsored(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val pay = BoostPaymentStatus.fromKey(paymentStatus)
        val status = BoostCampaignStatus.fromKey(campaignStatus)
        return pay == BoostPaymentStatus.CONFIRMED &&
            status == BoostCampaignStatus.ACTIVE &&
            startAtMillis > 0L &&
            endAtMillis > startAtMillis &&
            nowMillis in startAtMillis..endAtMillis
    }

    fun resolvedStatus(nowMillis: Long = System.currentTimeMillis()): BoostCampaignStatus {
        val raw = BoostCampaignStatus.fromKey(campaignStatus)
        if (raw == BoostCampaignStatus.ACTIVE && endAtMillis > 0L && nowMillis > endAtMillis) {
            return BoostCampaignStatus.EXPIRED
        }
        return raw
    }

    fun remainingDays(nowMillis: Long = System.currentTimeMillis()): Int {
        if (!isCurrentlySponsored(nowMillis)) return 0
        val diff = (endAtMillis - nowMillis).coerceAtLeast(0L)
        return TimeUnit.MILLISECONDS.toDays(diff).toInt() + if (diff % TimeUnit.DAYS.toMillis(1) > 0) 1 else 0
    }
}

object BoostPolicy {
    fun activeSponsoredListingIds(
        campaigns: List<BoostCampaign>,
        nowMillis: Long = System.currentTimeMillis()
    ): Set<String> = campaigns
        .filter { it.isCurrentlySponsored(nowMillis) && it.listingId.isNotBlank() }
        .map { it.listingId }
        .toSet()

    fun activeCampaignForListing(
        campaigns: List<BoostCampaign>,
        listingId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): BoostCampaign? = campaigns
        .firstOrNull { it.listingId == listingId && it.isCurrentlySponsored(nowMillis) }
}

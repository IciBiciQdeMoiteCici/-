package com.example.data.analytics

import androidx.annotation.Keep
import com.example.data.ai.AiProviderOffer
import com.example.data.monetization.BoostCampaign
import com.example.data.monetization.BoostCampaignStatus
import com.example.data.remote.ServiceListing
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class AnalyticsEventType(val displayName: String) {
    IMPRESSION("Импресия"),
    PROFILE_VISIT("Преглед на профил"),
    LISTING_VIEW("Отваряне на обява"),
    CONTACT_CLICK("Натискане за контакт"),
    MESSAGE_STARTED("Започнат чат"),
    SERVICE_REQUEST("Запитване"),
    OFFER_SUBMITTED("Изпратена оферта"),
    OFFER_ACCEPTED("Приета оферта"),
    COMPLETED_ORDER("Завършена поръчка");

    companion object {
        fun fromKey(key: String?): AnalyticsEventType? =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) }
    }
}

enum class AnalyticsTimeRange(val days: Int?, val label: String) {
    DAYS_7(7, "7 дни"),
    DAYS_14(14, "14 дни"),
    DAYS_30(30, "30 дни"),
    ALL_TIME(null, "Цялото време")
}

@Keep
@IgnoreExtraProperties
data class AnalyticsEvent(
    @DocumentId val id: String = "",
    val eventType: String = AnalyticsEventType.LISTING_VIEW.name,
    val ownerId: String = "",
    val listingId: String = "",
    val campaignId: String = "",
    val actorUid: String = "",
    val dayKey: String = "",
    val occurredAtMillis: Long = 0L,
    val metadata: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class ListingBasicStats(
    val listingId: String,
    val viewsCount: Int,
    val messagesCount: Int
)

data class ListingAnalyticsSummary(
    val listingId: String,
    val listingTitle: String,
    val category: String,
    val impressions: Int,
    val views: Int,
    val contactClicks: Int,
    val messagesStarted: Int,
    val serviceRequests: Int,
    val offersSubmitted: Int,
    val offersAccepted: Int,
    val completedOrders: Int
) {
    val ctrPercent: Double?
        get() = if (impressions > 0) (views * 100.0) / impressions else null

    val inquiriesTotal: Int
        get() = messagesStarted + serviceRequests
}

data class CampaignAnalyticsSummary(
    val campaignId: String,
    val listingId: String,
    val listingTitle: String,
    val packageLabel: String,
    val status: BoostCampaignStatus,
    val startAtMillis: Long,
    val endAtMillis: Long,
    val impressions: Int,
    val views: Int,
    val contactClicks: Int,
    val inquiries: Int
)

data class DashboardAnalyticsSummary(
    val range: AnalyticsTimeRange,
    val impressions: Int,
    val profileVisits: Int,
    val listingViews: Int,
    val contactClicks: Int,
    val messagesStarted: Int,
    val serviceRequests: Int,
    val offersSubmitted: Int,
    val offersAccepted: Int,
    val completedOrders: Int,
    val ctrPercent: Double?,
    val inquiryConversionPercent: Double?,
    val offerAcceptancePercent: Double?,
    val listingBreakdown: List<ListingAnalyticsSummary>,
    val campaignBreakdown: List<CampaignAnalyticsSummary>
) {
    val hasAnyActivity: Boolean
        get() = impressions > 0 ||
            profileVisits > 0 ||
            listingViews > 0 ||
            contactClicks > 0 ||
            messagesStarted > 0 ||
            serviceRequests > 0 ||
            offersSubmitted > 0 ||
            offersAccepted > 0 ||
            completedOrders > 0
}

object AnalyticsAggregator {

    fun utcDayKey(timeMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(timeMillis))
    }

    fun impressionDocId(actorUid: String, listingId: String, dayKey: String): String {
        val safeListing = listingId.ifBlank { "profile" }
        return "imp_${actorUid}_${safeListing}_${dayKey}"
    }

    /**
     * Filters out self-events (`actorUid == ownerId`), applies range cutoff, and deduplicates
     * impressions by (actorUid, listingId, dayKey) so repeated scrolls never inflate numbers.
     */
    fun filterRealEvents(
        events: List<AnalyticsEvent>,
        ownerId: String,
        range: AnalyticsTimeRange,
        nowMillis: Long = System.currentTimeMillis()
    ): List<AnalyticsEvent> {
        val cutoffMillis = range.days?.let { nowMillis - TimeUnit.DAYS.toMillis(it.toLong()) } ?: 0L
        val nonSelf = events.filter { ev ->
            ev.ownerId == ownerId &&
                ev.actorUid.isNotBlank() &&
                ev.actorUid != ownerId &&
                (cutoffMillis == 0L || ev.occurredAtMillis >= cutoffMillis)
        }
        val seenImpressions = HashSet<String>()
        return nonSelf.filter { ev ->
            if (AnalyticsEventType.fromKey(ev.eventType) == AnalyticsEventType.IMPRESSION) {
                val day = ev.dayKey.ifBlank { utcDayKey(ev.occurredAtMillis) }
                val key = "${ev.actorUid}|${ev.listingId}|$day"
                seenImpressions.add(key)
            } else {
                true
            }
        }
    }

    fun basicStatsByListing(
        events: List<AnalyticsEvent>,
        ownerId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Map<String, ListingBasicStats> {
        val real = filterRealEvents(events, ownerId, AnalyticsTimeRange.ALL_TIME, nowMillis)
        return real
            .filter { it.listingId.isNotBlank() }
            .groupBy { it.listingId }
            .mapValues { (listingId, list) ->
                ListingBasicStats(
                    listingId = listingId,
                    viewsCount = list.count {
                        AnalyticsEventType.fromKey(it.eventType) == AnalyticsEventType.LISTING_VIEW
                    },
                    messagesCount = list.count {
                        val type = AnalyticsEventType.fromKey(it.eventType)
                        type == AnalyticsEventType.MESSAGE_STARTED || type == AnalyticsEventType.SERVICE_REQUEST
                    }
                )
            }
    }

    fun summarizeDashboard(
        events: List<AnalyticsEvent>,
        ownerId: String,
        listings: List<ServiceListing>,
        campaigns: List<BoostCampaign>,
        range: AnalyticsTimeRange,
        submittedOffers: List<AiProviderOffer> = emptyList(),
        nowMillis: Long = System.currentTimeMillis()
    ): DashboardAnalyticsSummary {
        val real = filterRealEvents(events, ownerId, range, nowMillis)
        val cutoffMillis = range.days?.let { nowMillis - TimeUnit.DAYS.toMillis(it.toLong()) } ?: 0L
        val realOffersInRange = submittedOffers.filter { offer ->
            val createdMs = offer.createdAt?.toDate()?.time ?: nowMillis
            offer.providerId == ownerId && (cutoffMillis == 0L || createdMs >= cutoffMillis)
        }

        fun count(type: AnalyticsEventType, list: List<AnalyticsEvent> = real): Int =
            list.count { AnalyticsEventType.fromKey(it.eventType) == type }

        val impressions = count(AnalyticsEventType.IMPRESSION)
        val profileVisits = count(AnalyticsEventType.PROFILE_VISIT)
        val listingViews = count(AnalyticsEventType.LISTING_VIEW)
        val contactClicks = count(AnalyticsEventType.CONTACT_CLICK)
        val messagesStarted = count(AnalyticsEventType.MESSAGE_STARTED)
        val serviceRequests = count(AnalyticsEventType.SERVICE_REQUEST)
        val offersSubmitted = maxOf(count(AnalyticsEventType.OFFER_SUBMITTED), realOffersInRange.size)
        val offersAccepted = count(AnalyticsEventType.OFFER_ACCEPTED)
        val completedOrders = count(AnalyticsEventType.COMPLETED_ORDER)

        val totalInquiries = messagesStarted + serviceRequests
        val ctrPercent = if (impressions > 0) (listingViews * 100.0) / impressions else null
        val inquiryConversionPercent = if (listingViews > 0) (totalInquiries * 100.0) / listingViews else null
        val offerAcceptancePercent = if (offersSubmitted > 0) (offersAccepted * 100.0) / offersSubmitted else null

        val listingBreakdown = listings.map { svc ->
            val evs = real.filter { it.listingId == svc.id }
            val svcOffersCount = maxOf(
                count(AnalyticsEventType.OFFER_SUBMITTED, evs),
                realOffersInRange.count { it.listingId == svc.id }
            )
            ListingAnalyticsSummary(
                listingId = svc.id,
                listingTitle = svc.title,
                category = svc.category,
                impressions = count(AnalyticsEventType.IMPRESSION, evs),
                views = count(AnalyticsEventType.LISTING_VIEW, evs),
                contactClicks = count(AnalyticsEventType.CONTACT_CLICK, evs),
                messagesStarted = count(AnalyticsEventType.MESSAGE_STARTED, evs),
                serviceRequests = count(AnalyticsEventType.SERVICE_REQUEST, evs),
                offersSubmitted = svcOffersCount,
                offersAccepted = count(AnalyticsEventType.OFFER_ACCEPTED, evs),
                completedOrders = count(AnalyticsEventType.COMPLETED_ORDER, evs)
            )
        }.sortedByDescending { it.views + it.inquiriesTotal * 5 + it.impressions }

        val campaignBreakdown = campaigns.map { camp ->
            val evs = real.filter { ev ->
                ev.campaignId == camp.id || (
                    ev.listingId == camp.listingId &&
                        camp.startAtMillis > 0L &&
                        ev.occurredAtMillis >= camp.startAtMillis &&
                        (camp.endAtMillis == 0L || ev.occurredAtMillis <= camp.endAtMillis)
                    )
            }
            CampaignAnalyticsSummary(
                campaignId = camp.id,
                listingId = camp.listingId,
                listingTitle = camp.listingTitle.ifBlank {
                    listings.firstOrNull { it.id == camp.listingId }?.title.orEmpty().ifBlank { "Обява" }
                },
                packageLabel = "${camp.durationDays} дни",
                status = camp.resolvedStatus(nowMillis),
                startAtMillis = camp.startAtMillis,
                endAtMillis = camp.endAtMillis,
                impressions = count(AnalyticsEventType.IMPRESSION, evs),
                views = count(AnalyticsEventType.LISTING_VIEW, evs),
                contactClicks = count(AnalyticsEventType.CONTACT_CLICK, evs),
                inquiries = count(AnalyticsEventType.MESSAGE_STARTED, evs) + count(AnalyticsEventType.SERVICE_REQUEST, evs)
            )
        }

        return DashboardAnalyticsSummary(
            range = range,
            impressions = impressions,
            profileVisits = profileVisits,
            listingViews = listingViews,
            contactClicks = contactClicks,
            messagesStarted = messagesStarted,
            serviceRequests = serviceRequests,
            offersSubmitted = offersSubmitted,
            offersAccepted = offersAccepted,
            completedOrders = completedOrders,
            ctrPercent = ctrPercent,
            inquiryConversionPercent = inquiryConversionPercent,
            offerAcceptancePercent = offerAcceptancePercent,
            listingBreakdown = listingBreakdown,
            campaignBreakdown = campaignBreakdown
        )
    }
}

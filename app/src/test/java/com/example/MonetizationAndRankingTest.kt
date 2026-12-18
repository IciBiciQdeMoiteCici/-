package com.example

import com.example.data.analytics.AnalyticsAggregator
import com.example.data.analytics.AnalyticsEvent
import com.example.data.analytics.AnalyticsEventType
import com.example.data.analytics.AnalyticsTimeRange
import com.example.data.ai.AiProviderOffer
import com.example.data.monetization.BoostCampaign
import com.example.data.monetization.BoostCampaignStatus
import com.example.data.monetization.BoostPackage
import com.example.data.monetization.BoostPaymentStatus
import com.example.data.monetization.BoostPolicy
import com.example.data.monetization.ProviderSubscription
import com.example.data.monetization.SubscriptionPlan
import com.example.data.monetization.SubscriptionPolicy
import com.example.data.monetization.SubscriptionStatus
import com.example.data.referral.ReferralInvite
import com.example.data.referral.ReferralPolicy
import com.example.data.referral.ReferralValidationResult
import com.example.data.remote.ListingStatus
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserRatingSummary
import com.example.data.schedule.BookingRequest
import com.example.data.schedule.BookingStatus
import com.example.data.schedule.ProviderAvailabilitySettings
import com.example.data.schedule.ScheduleValidator
import com.example.ui.SearchCriteria
import com.example.ui.ServiceSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class MonetizationAndRankingTest {

    private fun listing(
        id: String,
        ownerId: String = "owner_1",
        city: String = "София",
        category: ServiceCategory = ServiceCategory.PLUMBING_ELECTRIC,
        rating: Double = 4.5,
        status: ListingStatus = ListingStatus.ACTIVE
    ) = ServiceListing(
        id = id,
        ownerId = ownerId,
        ownerName = "Майстор $ownerId",
        ownerCity = city,
        title = "Услуга $id",
        category = category.name,
        description = "Детайлно описание за услуга $id в $city",
        basicPriceBgn = 50,
        standardPriceBgn = 100,
        premiumPriceBgn = 200,
        rating = rating,
        active = status == ListingStatus.ACTIVE,
        listingStatus = status.name
    )

    // 1. Subscription active-listing cap, slot release, and downgrade preservation
    @Test
    fun subscriptionPolicy_enforcesActiveCapsAndReleasesSlotsOnPauseOrDelete() {
        val activeThree = listOf(
            listing("1", status = ListingStatus.ACTIVE),
            listing("2", status = ListingStatus.ACTIVE),
            listing("3", status = ListingStatus.ACTIVE),
            listing("4", status = ListingStatus.PAUSED),
            listing("5", status = ListingStatus.COMPLETED)
        )
        assertEquals(3, SubscriptionPolicy.activeListingsCount(activeThree))
        assertFalse(SubscriptionPolicy.canPublishOrActivate(SubscriptionPlan.BASIC, 3))
        assertTrue(SubscriptionPolicy.canPublishOrActivate(SubscriptionPlan.BASIC, 3, editingAlreadyActive = true))

        // Removing or pausing 1 active listing releases the slot immediately (not monthly quota!)
        val twoActive = activeThree.filter { it.id != "3" }
        assertEquals(2, SubscriptionPolicy.activeListingsCount(twoActive))
        assertTrue(SubscriptionPolicy.canPublishOrActivate(SubscriptionPlan.BASIC, 2))
        assertEquals(1, SubscriptionPolicy.remainingSlots(SubscriptionPlan.BASIC, 2))

        // PRO = 10, BUSINESS = unlimited
        assertTrue(SubscriptionPolicy.canPublishOrActivate(SubscriptionPlan.PRO, 9))
        assertFalse(SubscriptionPolicy.canPublishOrActivate(SubscriptionPlan.PRO, 10))
        assertTrue(SubscriptionPolicy.canPublishOrActivate(SubscriptionPlan.BUSINESS, 500))
        assertNull(SubscriptionPolicy.remainingSlots(SubscriptionPlan.BUSINESS, 500))

        // Downgrade/expiry does NOT delete listings — detects excess slots while keeping all records
        val tenActive = (1..10).map { listing(it.toString()) }
        val expiredPro = ProviderSubscription(
            userId = "owner_1",
            plan = SubscriptionPlan.PRO.name,
            status = SubscriptionStatus.EXPIRED.name,
            expiresAtMillis = 1_000L
        )
        val effective = SubscriptionPolicy.effectivePlan(expiredPro, nowMillis = 2_000L)
        assertEquals(SubscriptionPlan.BASIC, effective)
        assertEquals(7, SubscriptionPolicy.excessListingsOverCap(effective, tenActive))
        assertFalse(SubscriptionPolicy.canPublishOrActivate(effective, 10))
    }

    // 2. Boost active window checks
    @Test
    fun boostPolicy_onlyTreatsConfirmedActiveWithinWindowAsSponsored() {
        val now = 1_000_000L
        val activeConfirmed = BoostCampaign(
            id = "c1",
            listingId = "svc_active",
            packageKey = BoostPackage.DAYS_7.name,
            paymentStatus = BoostPaymentStatus.CONFIRMED.name,
            campaignStatus = BoostCampaignStatus.ACTIVE.name,
            startAtMillis = now - 10_000L,
            endAtMillis = now + 50_000L
        )
        val pendingVerification = BoostCampaign(
            id = "c2",
            listingId = "svc_pending",
            paymentStatus = BoostPaymentStatus.PENDING_VERIFICATION.name,
            campaignStatus = BoostCampaignStatus.PENDING_PAYMENT.name,
            startAtMillis = 0L,
            endAtMillis = 0L
        )
        val expired = BoostCampaign(
            id = "c3",
            listingId = "svc_expired",
            paymentStatus = BoostPaymentStatus.CONFIRMED.name,
            campaignStatus = BoostCampaignStatus.ACTIVE.name,
            startAtMillis = now - 50_000L,
            endAtMillis = now - 1_000L
        )
        val paused = activeConfirmed.copy(
            id = "c4",
            listingId = "svc_paused",
            campaignStatus = BoostCampaignStatus.PAUSED.name
        )

        val sponsoredIds = BoostPolicy.activeSponsoredListingIds(
            listOf(activeConfirmed, pendingVerification, expired, paused),
            nowMillis = now
        )
        assertEquals(setOf("svc_active"), sponsoredIds)
        assertEquals(BoostCampaignStatus.EXPIRED, expired.resolvedStatus(now))
    }

    // 3. Sponsored ranking preserves active filters and organic ratings
    @Test
    fun searchRanking_placesSponsoredMatchingListingsFirstWithoutBypassingFilters() {
        val sofiaTop = listing("organic_top", ownerId = "u1", city = "София", rating = 4.9)
        val sofiaSponsored = listing("sponsored_low", ownerId = "u2", city = "София", rating = 4.1)
        val plovdivSponsored = listing("sponsored_plovdiv", ownerId = "u3", city = "Пловдив", rating = 5.0)

        val ratings = mapOf(
            "u1" to UserRatingSummary(averageRating = 4.9, reviewCount = 20),
            "u2" to UserRatingSummary(averageRating = 4.1, reviewCount = 5),
            "u3" to UserRatingSummary(averageRating = 5.0, reviewCount = 30)
        )
        val sponsoredIds = setOf("sponsored_low", "sponsored_plovdiv")

        val results = ServiceSearch.filterAndSort(
            listings = listOf(sofiaTop, sofiaSponsored, plovdivSponsored),
            criteria = SearchCriteria(city = "София"),
            ratings = ratings,
            sponsoredListingIds = sponsoredIds
        )

        // Plovdiv sponsored listing must STILL be filtered out when София is selected!
        assertEquals(listOf("sponsored_low", "organic_top"), results.map { it.id })
        // Authentic organic rating on the listing object is never fabricated or altered
        assertEquals(4.1, results.first().rating, 0.001)
    }

    // 4. Analytics owner exclusion, daily impression deduplication, and offer derivation
    @Test
    fun analyticsAggregator_excludesOwnerEventsDeduplicatesImpressionsAndCountsSubmittedOffers() {
        val now = 1_700_000_000_000L
        val ownerId = "owner_1"
        val events = listOf(
            // Self-view must be excluded
            AnalyticsEvent(
                id = "e1",
                eventType = AnalyticsEventType.LISTING_VIEW.name,
                ownerId = ownerId,
                listingId = "svc_1",
                actorUid = ownerId,
                dayKey = "2026-12-18",
                occurredAtMillis = now
            ),
            // Two impressions by same actor on same listing & day -> deduplicated to 1
            AnalyticsEvent(
                id = "imp1",
                eventType = AnalyticsEventType.IMPRESSION.name,
                ownerId = ownerId,
                listingId = "svc_1",
                actorUid = "client_a",
                dayKey = "2026-12-18",
                occurredAtMillis = now
            ),
            AnalyticsEvent(
                id = "imp2",
                eventType = AnalyticsEventType.IMPRESSION.name,
                ownerId = ownerId,
                listingId = "svc_1",
                actorUid = "client_a",
                dayKey = "2026-12-18",
                occurredAtMillis = now + 1000
            ),
            // Different day impression counts as second impression
            AnalyticsEvent(
                id = "imp3",
                eventType = AnalyticsEventType.IMPRESSION.name,
                ownerId = ownerId,
                listingId = "svc_1",
                actorUid = "client_a",
                dayKey = "2026-12-19",
                occurredAtMillis = now + 86_400_000L
            ),
            AnalyticsEvent(
                id = "v1",
                eventType = AnalyticsEventType.LISTING_VIEW.name,
                ownerId = ownerId,
                listingId = "svc_1",
                actorUid = "client_a",
                dayKey = "2026-12-18",
                occurredAtMillis = now
            ),
            AnalyticsEvent(
                id = "m1",
                eventType = AnalyticsEventType.MESSAGE_STARTED.name,
                ownerId = ownerId,
                listingId = "svc_1",
                actorUid = "client_b",
                dayKey = "2026-12-18",
                occurredAtMillis = now
            )
        )

        val basic = AnalyticsAggregator.basicStatsByListing(events, ownerId, now + 90_000_000L)
        assertEquals(1, basic["svc_1"]?.viewsCount)
        assertEquals(1, basic["svc_1"]?.messagesCount)

        val dashboard = AnalyticsAggregator.summarizeDashboard(
            events = events,
            ownerId = ownerId,
            listings = listOf(listing("svc_1", ownerId = ownerId)),
            campaigns = emptyList(),
            range = AnalyticsTimeRange.DAYS_30,
            submittedOffers = listOf(
                AiProviderOffer(id = "off1", providerId = ownerId, listingId = "svc_1", priceEur = 80)
            ),
            nowMillis = now + 90_000_000L
        )
        assertEquals(2, dashboard.impressions)
        assertEquals(1, dashboard.listingViews)
        assertEquals(1, dashboard.messagesStarted)
        assertEquals(1, dashboard.offersSubmitted)
    }

    // 5. Availability default OFF, contact toggles, and double-booking conflict detection
    @Test
    fun scheduleValidator_calendarDisabledByDefaultAndBlocksOverlappingSlots() {
        val defaultSettings = ProviderAvailabilitySettings(providerId = "p1")
        assertFalse(defaultSettings.calendarEnabled)
        assertFalse(ScheduleValidator.isBookingActionVisible(defaultSettings))
        assertTrue(ScheduleValidator.hasAnyContactMethod(defaultSettings))

        val allDisabled = defaultSettings.copy(
            phoneContactEnabled = false,
            chatContactEnabled = false,
            bookingContactEnabled = false
        )
        assertFalse(ScheduleValidator.hasAnyContactMethod(allDisabled))

        val dayMidnight = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 21, 0, 0, 0) // Monday
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val nineAm = dayMidnight + 9 * 3600_000L
        val tenAm = dayMidnight + 10 * 3600_000L

        val enabledSettings = defaultSettings.copy(
            calendarEnabled = true,
            workingDays = listOf(1, 2, 3, 4, 5),
            startHour = 9,
            endHour = 12,
            slotMinutes = 60
        )
        val existingBookings = listOf(
            BookingRequest(
                id = "b1",
                providerId = "p1",
                startAtMillis = nineAm,
                endAtMillis = tenAm,
                status = BookingStatus.CONFIRMED.name
            ),
            BookingRequest(
                id = "b2",
                providerId = "p1",
                startAtMillis = tenAm,
                endAtMillis = tenAm + 3600_000L,
                status = BookingStatus.CANCELLED.name
            )
        )

        assertTrue(ScheduleValidator.hasBookingConflict(existingBookings, nineAm, tenAm))
        assertFalse(ScheduleValidator.hasBookingConflict(existingBookings, tenAm, tenAm + 3600_000L))

        val slots = ScheduleValidator.buildSlotsForDay(
            dayMidnightMillis = dayMidnight,
            settings = enabledSettings,
            existingBookings = existingBookings,
            nowMillis = dayMidnight - 60_000L
        )
        assertEquals(3, slots.size)
        assertTrue(slots[0].occupied)
        assertFalse(slots[1].occupied)
    }

    // 6. Referral anti-abuse & Step 4 reward lock
    @Test
    fun referralPolicy_blocksSelfReferralDuplicateDeviceAndKeepsRewardActivationDisabled() {
        assertFalse(ReferralPolicy.REWARD_ACTIVATION_ENABLED)
        assertEquals(300, ReferralPolicy.REWARD_AMOUNT_EUR_CENTS)

        val self = ReferralPolicy.canCreateInvite(
            inviterUid = "u1",
            inviteeUid = "u1",
            code = "UBG-U1USLU",
            existingInvites = emptyList(),
            alreadyUsedReferral = false
        )
        assertTrue(self is ReferralValidationResult.Rejected)

        val duplicateDevice = ReferralPolicy.canCreateInvite(
            inviterUid = "u1",
            inviteeUid = "u3",
            code = "UBG-U1USLU",
            existingInvites = listOf(
                ReferralInvite(inviterUid = "u1", inviteeUid = "u2", deviceFingerprint = "fp_same")
            ),
            alreadyUsedReferral = false,
            currentDeviceFingerprint = "fp_same"
        )
        assertTrue(duplicateDevice is ReferralValidationResult.Rejected)

        val valid = ReferralPolicy.canCreateInvite(
            inviterUid = "u1",
            inviteeUid = "u3",
            code = "UBG-U1USLU",
            existingInvites = emptyList(),
            alreadyUsedReferral = false,
            currentDeviceFingerprint = "fp_new"
        )
        assertTrue(valid is ReferralValidationResult.Valid)
    }

    // 7. Feature gating for PRO & BUSINESS plans
    @Test
    fun subscriptionPolicy_gatesDashboardAnalyticsAiAnalystAndStructuredPortfolioToProAndBusiness() {
        assertFalse(SubscriptionPolicy.canAccessBusinessDashboard(SubscriptionPlan.BASIC))
        assertFalse(SubscriptionPolicy.canAccessAnalytics(SubscriptionPlan.BASIC))
        assertFalse(SubscriptionPolicy.canAccessAiAnalyst(SubscriptionPlan.BASIC))
        assertFalse(SubscriptionPolicy.canAccessPortfolioProjects(SubscriptionPlan.BASIC))

        assertTrue(SubscriptionPolicy.canAccessBusinessDashboard(SubscriptionPlan.PRO))
        assertTrue(SubscriptionPolicy.canAccessAnalytics(SubscriptionPlan.PRO))
        assertTrue(SubscriptionPolicy.canAccessAiAnalyst(SubscriptionPlan.PRO))
        assertTrue(SubscriptionPolicy.canAccessPortfolioProjects(SubscriptionPlan.PRO))
        assertFalse(SubscriptionPolicy.hasPriorityManagement(SubscriptionPlan.PRO))

        assertTrue(SubscriptionPolicy.canAccessBusinessDashboard(SubscriptionPlan.BUSINESS))
        assertTrue(SubscriptionPolicy.canAccessPortfolioProjects(SubscriptionPlan.BUSINESS))
        assertTrue(SubscriptionPolicy.hasPriorityManagement(SubscriptionPlan.BUSINESS))
    }
}

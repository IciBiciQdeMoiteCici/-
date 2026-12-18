package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.ai.AiClientRequest
import com.example.data.ai.AiProviderOffer
import com.example.data.analytics.AnalyticsAggregator
import com.example.data.analytics.AnalyticsEvent
import com.example.data.analytics.AnalyticsEventType
import com.example.data.monetization.BoostCampaign
import com.example.data.monetization.BoostCampaignStatus
import com.example.data.monetization.BoostPackage
import com.example.data.monetization.BoostPaymentStatus
import com.example.data.monetization.ProviderSubscription
import com.example.data.monetization.SubscriptionPlan
import com.example.data.monetization.SubscriptionStatus
import com.example.data.portfolio.PortfolioProject
import com.example.data.referral.PromoWallet
import com.example.data.referral.ReferralInvite
import com.example.data.referral.ReferralInviteStatus
import com.example.data.referral.ReferralPolicy
import com.example.data.referral.ReferralProfile
import com.example.data.referral.ReferralValidationResult
import com.example.data.schedule.BookingRequest
import com.example.data.schedule.BookingStatus
import com.example.data.schedule.ProviderAvailabilitySettings
import com.example.data.schedule.ScheduleValidator
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MarketplaceExtensionsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Необходим е вход с Google акаунт.")

    private fun <T> Flow<T>.wrapCatch(
        op: OperationType,
        path: String,
        expectedUid: String?
    ): Flow<T> = catch { error ->
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val ex = fsError ?: (error as? Exception)
        if (ex != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(ex, op, path)
        }
        throw fsError ?: error
    }

    // ─── Subscriptions ───

    fun observeMySubscription(uid: String): Flow<ProviderSubscription?> = flow {
        require(uid.isNotBlank())
        val path = "subscriptions/$uid"
        emitAll(
            db.collection("subscriptions").document(uid)
                .snapshots()
                .map { snap -> if (!snap.exists()) null else snap.toObject(ProviderSubscription::class.java) }
                .wrapCatch(OperationType.GET, path, uid)
        )
    }

    suspend fun activateFreeBasicPlan(): Result<Unit> = runCatching {
        val uid = requireUserId()
        val path = "subscriptions/$uid"
        try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "plan" to SubscriptionPlan.BASIC.name,
                "status" to SubscriptionStatus.ACTIVE.name,
                "playProductId" to "",
                "purchaseToken" to "",
                "orderId" to "",
                "startedAtMillis" to System.currentTimeMillis(),
                "expiresAtMillis" to 0L,
                "autoRenewing" to false,
                "updatedAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("subscriptions").document(uid).set(payload, SetOptions.merge()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun submitSubscriptionVerification(
        plan: SubscriptionPlan,
        purchaseToken: String,
        orderId: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        require(plan != SubscriptionPlan.BASIC) { "Basic планът не изисква плащане." }
        require(purchaseToken.isNotBlank()) { "Липсва токен за покупка от Google Play." }
        val path = "subscriptions/$uid"
        try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "plan" to plan.name,
                "status" to SubscriptionStatus.PENDING_VERIFICATION.name,
                "playProductId" to plan.playProductId,
                "purchaseToken" to purchaseToken.take(500),
                "orderId" to orderId.take(120),
                "startedAtMillis" to System.currentTimeMillis(),
                "expiresAtMillis" to 0L,
                "autoRenewing" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("subscriptions").document(uid).set(payload, SetOptions.merge()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    // ─── Boost Campaigns ───

    fun observeActiveBoostCampaigns(uid: String): Flow<List<BoostCampaign>> = flow {
        require(uid.isNotBlank())
        val path = "boostCampaigns"
        emitAll(
            db.collection(path)
                .whereEqualTo("paymentStatus", BoostPaymentStatus.CONFIRMED.name)
                .whereEqualTo("campaignStatus", BoostCampaignStatus.ACTIVE.name)
                .snapshots()
                .map { snap -> snap.documents.mapNotNull { it.toObject(BoostCampaign::class.java) } }
                .wrapCatch(OperationType.LIST, path, uid)
        )
    }

    fun observeMyBoostCampaigns(uid: String): Flow<List<BoostCampaign>> = flow {
        require(uid.isNotBlank())
        val path = "boostCampaigns"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { it.toObject(BoostCampaign::class.java) }
                        .sortedByDescending { it.startAtMillis }
                }
                .wrapCatch(OperationType.LIST, path, uid)
        )
    }

    suspend fun submitBoostVerificationRequest(
        listing: ServiceListing,
        pkg: BoostPackage,
        purchaseToken: String,
        orderId: String
    ): Result<String> = runCatching {
        val uid = requireUserId()
        require(listing.ownerId == uid) { "Можете да промотирате само собствена обява." }
        require(purchaseToken.isNotBlank()) { "Липсва токен за покупка от Google Play." }
        val docRef = db.collection("boostCampaigns").document()
        val path = "boostCampaigns/${docRef.id}"
        try {
            val payload = hashMapOf<String, Any>(
                "listingId" to listing.id,
                "ownerId" to uid,
                "listingTitle" to listing.title.take(120),
                "packageKey" to pkg.name,
                "durationDays" to pkg.durationDays,
                "priceCents" to pkg.priceCents,
                "playProductId" to pkg.playProductId,
                "purchaseToken" to purchaseToken.take(500),
                "orderId" to orderId.take(120),
                "paymentStatus" to BoostPaymentStatus.PENDING_VERIFICATION.name,
                "campaignStatus" to BoostCampaignStatus.PENDING_PAYMENT.name,
                "startAtMillis" to 0L,
                "endAtMillis" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    suspend fun pauseBoostCampaign(campaignId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val path = "boostCampaigns/$campaignId"
        try {
            db.collection("boostCampaigns").document(campaignId)
                .update(
                    mapOf(
                        "campaignStatus" to BoostCampaignStatus.PAUSED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    // ─── Analytics Events ───

    fun observeMyAnalyticsEvents(ownerId: String): Flow<List<AnalyticsEvent>> = flow {
        require(ownerId.isNotBlank())
        val path = "analyticsEvents"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap -> snap.documents.mapNotNull { it.toObject(AnalyticsEvent::class.java) } }
                .wrapCatch(OperationType.LIST, path, ownerId)
        )
    }

    suspend fun recordAnalyticsEvent(
        eventType: AnalyticsEventType,
        ownerId: String,
        listingId: String = "",
        campaignId: String = "",
        metadata: String = ""
    ) {
        val actorUid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return
        if (ownerId.isBlank() || actorUid == ownerId) return
        val now = System.currentTimeMillis()
        val dayKey = AnalyticsAggregator.utcDayKey(now)
        val docId = if (eventType == AnalyticsEventType.IMPRESSION) {
            AnalyticsAggregator.impressionDocId(actorUid, listingId, dayKey)
        } else {
            "${eventType.name.lowercase()}_${UUID.randomUUID().toString().take(16)}"
        }
        val path = "analyticsEvents/$docId"
        try {
            val payload = hashMapOf<String, Any>(
                "eventType" to eventType.name,
                "ownerId" to ownerId,
                "listingId" to listingId.take(120),
                "campaignId" to campaignId.take(120),
                "actorUid" to actorUid,
                "dayKey" to dayKey,
                "occurredAtMillis" to now,
                "metadata" to metadata.take(160),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("analyticsEvents").document(docId).set(payload, SetOptions.merge()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Analytics writes should not crash user journeys, but always log via handleFirestoreError.
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    // ─── Portfolio Projects ───

    fun observePortfolioProjects(ownerId: String, currentUid: String): Flow<List<PortfolioProject>> = flow {
        require(ownerId.isNotBlank() && currentUid.isNotBlank())
        val path = "portfolioProjects"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { it.toObject(PortfolioProject::class.java) }
                        .sortedByDescending { it.createdAtMillis }
                }
                .wrapCatch(OperationType.LIST, path, currentUid)
        )
    }

    suspend fun savePortfolioProject(project: PortfolioProject): Result<String> = runCatching {
        val uid = requireUserId()
        val now = System.currentTimeMillis()
        val col = db.collection("portfolioProjects")
        val docRef = if (project.id.isBlank()) col.document() else col.document(project.id)
        val path = "portfolioProjects/${docRef.id}"
        try {
            val payload = hashMapOf<String, Any>(
                "ownerId" to uid,
                "title" to project.title.trim().take(120),
                "category" to project.category,
                "description" to project.description.trim().take(1500),
                "beforeImages" to project.beforeImages.filter { it.isNotBlank() }.take(3),
                "afterImages" to project.afterImages.filter { it.isNotBlank() }.take(3),
                "galleryImages" to project.galleryImages.filter { it.isNotBlank() }.take(6),
                "durationLabel" to project.durationLabel.trim().take(60),
                "priceLabel" to project.priceLabel.trim().take(60),
                "createdAtMillis" to (project.createdAtMillis.takeIf { it > 0L } ?: now),
                "updatedAtMillis" to now,
                "updatedAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload, SetOptions.merge()).await()
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun deletePortfolioProject(projectId: String): Result<Unit> = runCatching {
        requireUserId()
        val path = "portfolioProjects/$projectId"
        try {
            db.collection("portfolioProjects").document(projectId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    // ─── Availability & Bookings ───

    fun observeAvailability(providerId: String, currentUid: String): Flow<ProviderAvailabilitySettings?> = flow {
        require(providerId.isNotBlank() && currentUid.isNotBlank())
        val path = "availabilitySettings/$providerId"
        emitAll(
            db.collection("availabilitySettings").document(providerId)
                .snapshots()
                .map { snap -> if (!snap.exists()) null else snap.toObject(ProviderAvailabilitySettings::class.java) }
                .wrapCatch(OperationType.GET, path, currentUid)
        )
    }

    suspend fun saveAvailability(settings: ProviderAvailabilitySettings): Result<Unit> = runCatching {
        val uid = requireUserId()
        val path = "availabilitySettings/$uid"
        try {
            val payload = hashMapOf<String, Any>(
                "providerId" to uid,
                "calendarEnabled" to settings.calendarEnabled,
                "phoneContactEnabled" to settings.phoneContactEnabled,
                "chatContactEnabled" to settings.chatContactEnabled,
                "bookingContactEnabled" to settings.bookingContactEnabled,
                "workingDays" to settings.workingDays.filter { it in 1..7 }.distinct(),
                "startHour" to settings.startHour.coerceIn(0, 22),
                "endHour" to settings.endHour.coerceIn(1, 23),
                "slotMinutes" to settings.slotMinutes.coerceIn(30, 240),
                "note" to settings.note.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("availabilitySettings").document(uid).set(payload, SetOptions.merge()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    fun observeProviderBookings(providerId: String, currentUid: String): Flow<List<BookingRequest>> = flow {
        require(providerId.isNotBlank() && currentUid.isNotBlank())
        val path = "bookings"
        emitAll(
            db.collection(path)
                .whereEqualTo("providerId", providerId)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { it.toObject(BookingRequest::class.java) }
                        .sortedBy { it.startAtMillis }
                }
                .wrapCatch(OperationType.LIST, path, currentUid)
        )
    }

    fun observeMyBookings(uid: String): Flow<List<BookingRequest>> = flow {
        require(uid.isNotBlank())
        val path = "bookings"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { it.toObject(BookingRequest::class.java) }
                        .sortedBy { it.startAtMillis }
                }
                .wrapCatch(OperationType.LIST, path, uid)
        )
    }

    suspend fun createBookingRequest(
        providerId: String,
        providerName: String,
        clientName: String,
        listingId: String,
        listingTitle: String,
        startAtMillis: Long,
        endAtMillis: Long,
        notes: String
    ): Result<String> = runCatching {
        val clientUid = requireUserId()
        require(providerId != clientUid) { "Не можете да запазвате час при себе си." }
        val existingSnap = db.collection("bookings")
            .whereEqualTo("providerId", providerId)
            .get()
            .await()
        val existing = existingSnap.documents.mapNotNull { it.toObject(BookingRequest::class.java) }
        if (ScheduleValidator.hasBookingConflict(existing, startAtMillis, endAtMillis)) {
            throw IllegalStateException("Този час вече е зает. Моля, изберете друг свободен интервал.")
        }
        val docRef = db.collection("bookings").document()
        val path = "bookings/${docRef.id}"
        try {
            val payload = hashMapOf<String, Any>(
                "providerId" to providerId,
                "providerName" to providerName.take(80),
                "clientId" to clientUid,
                "clientName" to clientName.take(80),
                "participantUids" to listOf(clientUid, providerId),
                "listingId" to listingId.take(120),
                "listingTitle" to listingTitle.take(120),
                "startAtMillis" to startAtMillis,
                "endAtMillis" to endAtMillis,
                "notes" to notes.trim().take(500),
                "status" to BookingStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    suspend fun updateBookingStatus(bookingId: String, newStatus: BookingStatus): Result<Unit> = runCatching {
        requireUserId()
        val path = "bookings/$bookingId"
        try {
            db.collection("bookings").document(bookingId)
                .update(
                    mapOf(
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    // ─── AI Client Requests & Real Provider Offers ───

    fun observeMyAiRequests(clientId: String): Flow<List<AiClientRequest>> = flow {
        require(clientId.isNotBlank())
        val path = "aiRequests"
        emitAll(
            db.collection(path)
                .whereEqualTo("clientId", clientId)
                .snapshots()
                .map { snap -> snap.documents.mapNotNull { it.toObject(AiClientRequest::class.java) } }
                .wrapCatch(OperationType.LIST, path, clientId)
        )
    }

    fun observeOpenAiRequestsForProviders(uid: String): Flow<List<AiClientRequest>> = flow {
        require(uid.isNotBlank())
        val path = "aiRequests"
        emitAll(
            db.collection(path)
                .whereArrayContains("matchedProviderIds", uid)
                .snapshots()
                .map { snap -> snap.documents.mapNotNull { it.toObject(AiClientRequest::class.java) } }
                .wrapCatch(OperationType.LIST, path, uid)
        )
    }

    suspend fun createAiRequest(
        clientName: String,
        problemDescription: String,
        category: ServiceCategory,
        subcategory: String,
        city: String,
        budgetEur: Int,
        timeframe: String,
        clarifyingAnswers: String,
        matchedProviderIds: List<String>
    ): Result<String> = runCatching {
        val uid = requireUserId()
        val docRef = db.collection("aiRequests").document()
        val path = "aiRequests/${docRef.id}"
        try {
            val payload = hashMapOf<String, Any>(
                "clientId" to uid,
                "clientName" to clientName.take(80),
                "problemDescription" to problemDescription.trim().take(2000),
                "category" to category.name,
                "subcategory" to subcategory.trim().take(120),
                "city" to city.trim().take(120),
                "budgetEur" to budgetEur.coerceAtLeast(0),
                "timeframe" to timeframe.trim().take(120),
                "clarifyingAnswers" to clarifyingAnswers.trim().take(1500),
                "matchedProviderIds" to matchedProviderIds.distinct().take(10),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    fun observeOffersForClient(clientId: String): Flow<List<AiProviderOffer>> = flow {
        require(clientId.isNotBlank())
        val path = "offers"
        emitAll(
            db.collection(path)
                .whereEqualTo("clientId", clientId)
                .snapshots()
                .map { snap -> snap.documents.mapNotNull { it.toObject(AiProviderOffer::class.java) } }
                .wrapCatch(OperationType.LIST, path, clientId)
        )
    }

    fun observeMySubmittedOffers(providerId: String): Flow<List<AiProviderOffer>> = flow {
        require(providerId.isNotBlank())
        val path = "offers"
        emitAll(
            db.collection(path)
                .whereEqualTo("providerId", providerId)
                .snapshots()
                .map { snap -> snap.documents.mapNotNull { it.toObject(AiProviderOffer::class.java) } }
                .wrapCatch(OperationType.LIST, path, providerId)
        )
    }

    suspend fun submitAiOffer(
        request: AiClientRequest,
        providerName: String,
        listingId: String,
        priceEur: Int,
        timelineLabel: String,
        message: String
    ): Result<String> = runCatching {
        val providerUid = requireUserId()
        require(request.clientId != providerUid) { "Не можете да подавате оферта по собствено запитване." }
        val docRef = db.collection("offers").document()
        val path = "offers/${docRef.id}"
        try {
            val payload = hashMapOf<String, Any>(
                "requestId" to request.id,
                "providerId" to providerUid,
                "providerName" to providerName.take(80),
                "clientId" to request.clientId,
                "listingId" to listingId.take(120),
                "priceEur" to priceEur.coerceAtLeast(1),
                "timelineLabel" to timelineLabel.trim().take(80),
                "message" to message.trim().take(1000),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    suspend fun acceptAiOffer(offer: AiProviderOffer): Result<Unit> = runCatching {
        val clientUid = requireUserId()
        require(offer.clientId == clientUid)
        val path = "offers/${offer.id}"
        try {
            db.collection("offers").document(offer.id)
                .update(mapOf("status" to "ACCEPTED", "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            recordAnalyticsEvent(
                eventType = AnalyticsEventType.OFFER_ACCEPTED,
                ownerId = offer.providerId,
                listingId = offer.listingId,
                metadata = offer.requestId
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    // ─── Referrals & Promo Wallet ───

    fun observeReferralProfile(uid: String): Flow<ReferralProfile?> = flow {
        require(uid.isNotBlank())
        val path = "referrals/$uid"
        emitAll(
            db.collection("referrals").document(uid)
                .snapshots()
                .map { snap -> if (!snap.exists()) null else snap.toObject(ReferralProfile::class.java) }
                .wrapCatch(OperationType.GET, path, uid)
        )
    }

    fun observeMyReferralInvites(uid: String): Flow<List<ReferralInvite>> = flow {
        require(uid.isNotBlank())
        val path = "referralInvites"
        emitAll(
            db.collection(path)
                .whereEqualTo("inviterUid", uid)
                .snapshots()
                .map { snap -> snap.documents.mapNotNull { it.toObject(ReferralInvite::class.java) } }
                .wrapCatch(OperationType.LIST, path, uid)
        )
    }

    fun observePromoWallet(uid: String): Flow<PromoWallet?> = flow {
        require(uid.isNotBlank())
        val path = "promoWallets/$uid"
        emitAll(
            db.collection("promoWallets").document(uid)
                .snapshots()
                .map { snap -> if (!snap.exists()) null else snap.toObject(PromoWallet::class.java) }
                .wrapCatch(OperationType.GET, path, uid)
        )
    }

    suspend fun ensureReferralProfile(): Result<ReferralProfile> = runCatching {
        val uid = requireUserId()
        val docRef = db.collection("referrals").document(uid)
        val snap = docRef.get().await()
        if (snap.exists()) {
            snap.toObject(ReferralProfile::class.java)
                ?: ReferralProfile(id = uid, userId = uid, referralCode = ReferralPolicy.generateCodeForUser(uid))
        } else {
            val code = ReferralPolicy.generateCodeForUser(uid)
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "referralCode" to code,
                "invitedCount" to 0,
                "qualifyingCount" to 0,
                "referredByCode" to "",
                "referredByUid" to "",
                "usedReferral" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            ReferralProfile(id = uid, userId = uid, referralCode = code)
        }
    }

    suspend fun redeemReferralCode(
        rawCode: String,
        inviteeName: String,
        profileCompleted: Boolean,
        hasActivity: Boolean,
        deviceFingerprint: String
    ): Result<Unit> = runCatching {
        val inviteeUid = requireUserId()
        val code = ReferralPolicy.normalizeCode(rawCode)
        require(code.length >= 5) { "Моля, въведете валиден код за покана." }

        val myReferralSnap = db.collection("referrals").document(inviteeUid).get().await()
        val myReferral = myReferralSnap.toObject(ReferralProfile::class.java)
        if (myReferral?.usedReferral == true) {
            throw IllegalStateException("Вече сте въвели код за покана за този акаунт.")
        }

        val inviterMatches = db.collection("referrals")
            .whereEqualTo("referralCode", code)
            .get()
            .await()
        val inviter = inviterMatches.documents.firstOrNull()?.toObject(ReferralProfile::class.java)
            ?: throw IllegalStateException("Не е намерен потребител с код „$code“.")

        val existingForInvitee = db.collection("referralInvites")
            .whereEqualTo("inviteeUid", inviteeUid)
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(ReferralInvite::class.java) }

        val validation = ReferralPolicy.canCreateInvite(
            inviterUid = inviter.userId,
            inviteeUid = inviteeUid,
            code = code,
            existingInvites = existingForInvitee,
            alreadyUsedReferral = myReferral?.usedReferral == true,
            currentDeviceFingerprint = deviceFingerprint
        )
        if (validation is ReferralValidationResult.Rejected) {
            throw IllegalStateException(validation.reason)
        }

        val inviteDocId = "inv_${inviteeUid}"
        val status = if (profileCompleted && hasActivity) {
            ReferralInviteStatus.AWAITING_STEP_4.name
        } else {
            ReferralInviteStatus.IN_PROGRESS.name
        }
        val payload = hashMapOf<String, Any>(
            "inviterUid" to inviter.userId,
            "referralCode" to code,
            "inviteeUid" to inviteeUid,
            "inviteeDisplayName" to inviteeName.take(80),
            "deviceFingerprint" to deviceFingerprint.take(120),
            "step1Installed" to true,
            "step2ProfileVerified" to profileCompleted,
            "step3FirstActionDone" to hasActivity,
            // Step 4 and reward payout remain disabled until Step 4 condition is defined and server-verified
            "step4Completed" to false,
            "status" to status,
            "rewardCredited" to false,
            "rewardCents" to 0,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("referralInvites").document(inviteDocId).set(payload).await()

        val myUpdate = hashMapOf<String, Any>(
            "userId" to inviteeUid,
            "referralCode" to (myReferral?.referralCode?.takeIf { it.isNotBlank() } ?: ReferralPolicy.generateCodeForUser(inviteeUid)),
            "referredByCode" to code,
            "referredByUid" to inviter.userId,
            "usedReferral" to true,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("referrals").document(inviteeUid).set(myUpdate, SetOptions.merge()).await()
    }
}

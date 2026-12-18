package com.example.ui

import android.app.Activity
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.billingclient.api.ProductDetails
import com.example.ai.FirebaseAiMarketplaceService
import com.example.billing.BillingPurchaseEvent
import com.example.billing.PlayBillingManager
import com.example.data.ai.AiAnalyticsInsight
import com.example.data.ai.AiClarificationMessage
import com.example.data.ai.AiClientRequest
import com.example.data.ai.AiProblemClassification
import com.example.data.ai.AiProviderOffer
import com.example.data.ai.SmartMatchEngine
import com.example.data.ai.SmartMatchRecommendation
import com.example.data.analytics.AnalyticsAggregator
import com.example.data.analytics.AnalyticsEvent
import com.example.data.analytics.AnalyticsEventType
import com.example.data.analytics.AnalyticsTimeRange
import com.example.data.analytics.DashboardAnalyticsSummary
import com.example.data.analytics.ListingBasicStats
import com.example.data.monetization.BoostCampaign
import com.example.data.monetization.BoostPackage
import com.example.data.monetization.BoostPolicy
import com.example.data.monetization.ProviderSubscription
import com.example.data.monetization.SubscriptionPlan
import com.example.data.monetization.SubscriptionPolicy
import com.example.data.portfolio.PortfolioProject
import com.example.data.referral.PromoWallet
import com.example.data.referral.ReferralInvite
import com.example.data.referral.ReferralProfile
import com.example.data.remote.MarketplaceExtensionsRepository
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.data.schedule.BookingRequest
import com.example.data.schedule.BookingStatus
import com.example.data.schedule.ProviderAvailabilitySettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MarketplaceExtVM"

sealed interface AiInsightState {
    data object Idle : AiInsightState
    data object Loading : AiInsightState
    data class Success(val insight: AiAnalyticsInsight) : AiInsightState
    data class Error(val message: String) : AiInsightState
}

sealed interface AiClientUiState {
    data object Idle : AiClientUiState
    data object Analyzing : AiClientUiState
    data class Ready(val classification: AiProblemClassification) : AiClientUiState
    data class Error(val message: String) : AiClientUiState
}

class MarketplaceExtensionsViewModel(
    private val repository: MarketplaceExtensionsRepository,
    private val aiService: FirebaseAiMarketplaceService,
    private val billingManager: PlayBillingManager,
    val currentUserId: String,
    myListingsFlow: StateFlow<UiState<List<ServiceListing>>>
) : ViewModel() {

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    private val _pendingBoostTarget = MutableStateFlow<Pair<ServiceListing, BoostPackage>?>(null)

    init {
        billingManager.startConnection()
        viewModelScope.launch {
            runCatching { repository.ensureReferralProfile() }
        }
        viewModelScope.launch {
            billingManager.purchaseEvents.collect { event ->
                when (event) {
                    is BillingPurchaseEvent.SubmittedForVerification -> {
                        if (event.isSubscription) {
                            val plan = SubscriptionPlan.fromProductId(event.productId) ?: return@collect
                            repository.submitSubscriptionVerification(plan, event.purchaseToken, event.orderId)
                                .onSuccess {
                                    _toastMessages.tryEmit(
                                        "Заявката за план ${plan.displayName} е изпратена за потвърждение."
                                    )
                                }
                                .onFailure { err ->
                                    _toastMessages.tryEmit(err.localizedMessage ?: "Грешка при запис на абонамента.")
                                }
                        } else {
                            val target = _pendingBoostTarget.value
                            val pkg = BoostPackage.fromProductId(event.productId) ?: target?.second ?: BoostPackage.DAYS_7
                            val listing = target?.first
                            if (listing != null) {
                                repository.submitBoostVerificationRequest(
                                    listing = listing,
                                    pkg = pkg,
                                    purchaseToken = event.purchaseToken,
                                    orderId = event.orderId
                                ).onSuccess {
                                    _toastMessages.tryEmit(
                                        "Кампанията за „${listing.title}“ очаква потвърждение на плащането."
                                    )
                                }.onFailure { err ->
                                    _toastMessages.tryEmit(err.localizedMessage ?: "Грешка при запис на кампанията.")
                                }
                            }
                            _pendingBoostTarget.value = null
                        }
                    }
                    is BillingPurchaseEvent.Cancelled -> _toastMessages.tryEmit(event.message)
                    is BillingPurchaseEvent.Failed -> _toastMessages.tryEmit(event.message)
                }
            }
        }
    }

    val billingReady: StateFlow<Boolean> = billingManager.billingReady
    val billingStatusMessage: StateFlow<String?> = billingManager.billingStatusMessage
    val subProducts: StateFlow<Map<String, ProductDetails>> = billingManager.subProducts
    val boostProducts: StateFlow<Map<String, ProductDetails>> = billingManager.boostProducts

    // ─── Subscriptions ───

    val mySubscription: StateFlow<ProviderSubscription?> = repository.observeMySubscription(currentUserId)
        .catch { if (it is CancellationException) throw it else Log.w(TAG, "sub stream error", it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val effectivePlan: StateFlow<SubscriptionPlan> = mySubscription
        .map { SubscriptionPolicy.effectivePlan(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SubscriptionPlan.BASIC)

    val activeListingsCount: StateFlow<Int> = myListingsFlow
        .map { state ->
            val items = (state as? UiState.Success)?.data.orEmpty()
            SubscriptionPolicy.activeListingsCount(items)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    // ─── Boosts ───

    val activeBoostCampaigns: StateFlow<List<BoostCampaign>> = repository.observeActiveBoostCampaigns(currentUserId)
        .catch { if (it is CancellationException) throw it else Log.w(TAG, "active boosts stream", it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val sponsoredListingIds: StateFlow<Set<String>> = activeBoostCampaigns
        .map { BoostPolicy.activeSponsoredListingIds(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val myBoostCampaigns: StateFlow<List<BoostCampaign>> = repository.observeMyBoostCampaigns(currentUserId)
        .catch { if (it is CancellationException) throw it else Log.w(TAG, "my boosts stream", it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun startSubscriptionPurchase(activity: Activity, plan: SubscriptionPlan) {
        if (plan == SubscriptionPlan.BASIC) {
            viewModelScope.launch {
                repository.activateFreeBasicPlan()
                    .onSuccess { _toastMessages.tryEmit("Планът е превключен към Basic (безплатен).") }
                    .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Грешка при промяна на плана.") }
            }
            return
        }
        billingManager.launchSubscriptionPurchase(activity, plan)
    }

    fun startBoostPurchase(activity: Activity, listing: ServiceListing, pkg: BoostPackage) {
        _pendingBoostTarget.value = listing to pkg
        billingManager.launchBoostPurchase(activity, pkg)
    }

    fun pauseBoostCampaign(campaignId: String) {
        viewModelScope.launch {
            repository.pauseBoostCampaign(campaignId)
                .onSuccess { _toastMessages.tryEmit("Кампанията е спряна.") }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Грешка при спиране на кампанията.") }
        }
    }

    // ─── Analytics & AI Analyst ───

    private val myAnalyticsEvents: StateFlow<List<AnalyticsEvent>> = repository.observeMyAnalyticsEvents(currentUserId)
        .catch { if (it is CancellationException) throw it else Log.w(TAG, "analytics stream", it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _analyticsRange = MutableStateFlow(AnalyticsTimeRange.DAYS_30)
    val analyticsRange: StateFlow<AnalyticsTimeRange> = _analyticsRange.asStateFlow()

    val basicListingStats: StateFlow<Map<String, ListingBasicStats>> = myAnalyticsEvents
        .map { events -> AnalyticsAggregator.basicStatsByListing(events, currentUserId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val mySubmittedOffers: StateFlow<List<AiProviderOffer>> =
        repository.observeMySubmittedOffers(currentUserId)
            .catch { if (it is CancellationException) throw it else Log.w(TAG, "provider offers stream", it) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val dashboardSummary: StateFlow<DashboardAnalyticsSummary> = combine(
        myAnalyticsEvents,
        myListingsFlow,
        myBoostCampaigns,
        mySubmittedOffers,
        _analyticsRange
    ) { events, listingsState, campaigns, offers, range ->
        val listings = (listingsState as? UiState.Success)?.data.orEmpty()
        AnalyticsAggregator.summarizeDashboard(events, currentUserId, listings, campaigns, range, offers)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        AnalyticsAggregator.summarizeDashboard(emptyList(), currentUserId, emptyList(), emptyList(), AnalyticsTimeRange.DAYS_30)
    )

    private val _aiInsightState = MutableStateFlow<AiInsightState>(AiInsightState.Idle)
    val aiInsightState: StateFlow<AiInsightState> = _aiInsightState.asStateFlow()

    fun setAnalyticsRange(range: AnalyticsTimeRange) {
        _analyticsRange.value = range
    }

    fun generateAiPerformanceInsight(listings: List<ServiceListing>) {
        val plan = effectivePlan.value
        if (!SubscriptionPolicy.canAccessAiAnalyst(plan)) {
            _aiInsightState.value = AiInsightState.Error("AI анализът е достъпен за планове PRO и Business.")
            return
        }
        viewModelScope.launch {
            _aiInsightState.value = AiInsightState.Loading
            aiService.analyzePromotionPerformance(plan, dashboardSummary.value, listings)
                .onSuccess { _aiInsightState.value = AiInsightState.Success(it) }
                .onFailure { _aiInsightState.value = AiInsightState.Error(it.localizedMessage ?: "Грешка при AI анализа.") }
        }
    }

    fun trackEvent(
        eventType: AnalyticsEventType,
        ownerId: String,
        listingId: String = "",
        metadata: String = ""
    ) {
        if (ownerId.isBlank() || ownerId == currentUserId) return
        val activeCampaignId = activeBoostCampaigns.value
            .firstOrNull { it.listingId == listingId && it.isCurrentlySponsored() }
            ?.id
            .orEmpty()
        viewModelScope.launch {
            repository.recordAnalyticsEvent(
                eventType = eventType,
                ownerId = ownerId,
                listingId = listingId,
                campaignId = activeCampaignId,
                metadata = metadata
            )
        }
    }

    // ─── Portfolio Projects ───

    val myPortfolioProjects: StateFlow<List<PortfolioProject>> =
        repository.observePortfolioProjects(currentUserId, currentUserId)
            .catch { if (it is CancellationException) throw it else Log.w(TAG, "portfolio stream", it) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun observeProviderPortfolio(ownerId: String): Flow<List<PortfolioProject>> =
        repository.observePortfolioProjects(ownerId, currentUserId)

    fun savePortfolioProject(project: PortfolioProject, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.savePortfolioProject(project)
                .onSuccess {
                    _toastMessages.tryEmit("Проектът е запазен в портфолиото.")
                    onDone()
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Грешка при запазване.") }
        }
    }

    fun deletePortfolioProject(projectId: String) {
        viewModelScope.launch {
            repository.deletePortfolioProject(projectId)
                .onSuccess { _toastMessages.tryEmit("Проектът е премахнат.") }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Грешка при изтриване.") }
        }
    }

    // ─── Availability Calendar & Bookings ───

    val myAvailability: StateFlow<ProviderAvailabilitySettings> =
        repository.observeAvailability(currentUserId, currentUserId)
            .map { it ?: ProviderAvailabilitySettings(id = currentUserId, providerId = currentUserId) }
            .catch { if (it is CancellationException) throw it else Log.w(TAG, "availability stream", it) }
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                ProviderAvailabilitySettings(id = currentUserId, providerId = currentUserId)
            )

    val myBookings: StateFlow<List<BookingRequest>> =
        repository.observeMyBookings(currentUserId)
            .catch { if (it is CancellationException) throw it else Log.w(TAG, "bookings stream", it) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun observeProviderAvailability(providerId: String): Flow<ProviderAvailabilitySettings?> =
        repository.observeAvailability(providerId, currentUserId)

    fun observeProviderBookings(providerId: String): Flow<List<BookingRequest>> =
        repository.observeProviderBookings(providerId, currentUserId)

    fun saveAvailability(settings: ProviderAvailabilitySettings, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveAvailability(settings)
                .onSuccess {
                    _toastMessages.tryEmit("Настройките за график и контакти са запазени.")
                    onDone()
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Грешка при запис на настройките.") }
        }
    }

    fun createBooking(
        providerId: String,
        providerName: String,
        clientName: String,
        listingId: String,
        listingTitle: String,
        startAtMillis: Long,
        endAtMillis: Long,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.createBookingRequest(
                providerId = providerId,
                providerName = providerName,
                clientName = clientName,
                listingId = listingId,
                listingTitle = listingTitle,
                startAtMillis = startAtMillis,
                endAtMillis = endAtMillis,
                notes = notes
            ).onSuccess {
                _toastMessages.tryEmit("Заявката за час е изпратена успешно.")
                onDone()
            }.onFailure {
                _toastMessages.tryEmit(it.localizedMessage ?: "Часът не може да бъде запазен.")
            }
        }
    }

    fun updateBookingStatus(booking: BookingRequest, newStatus: BookingStatus) {
        viewModelScope.launch {
            repository.updateBookingStatus(booking.id, newStatus)
                .onSuccess {
                    _toastMessages.tryEmit("Статусът на резервацията е обновен: ${newStatus.displayName}.")
                    if (newStatus == BookingStatus.COMPLETED) {
                        repository.recordAnalyticsEvent(
                            eventType = AnalyticsEventType.COMPLETED_ORDER,
                            ownerId = booking.providerId,
                            listingId = booking.listingId,
                            metadata = booking.id
                        )
                    }
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Грешка при обновяване на статуса.") }
        }
    }

    // ─── AI Client Assistant & Smart Match ───

    private val _aiConversation = MutableStateFlow<List<AiClarificationMessage>>(emptyList())
    val aiConversation: StateFlow<List<AiClarificationMessage>> = _aiConversation.asStateFlow()

    private val _aiClientUiState = MutableStateFlow<AiClientUiState>(AiClientUiState.Idle)
    val aiClientUiState: StateFlow<AiClientUiState> = _aiClientUiState.asStateFlow()

    private val _aiRecommendations = MutableStateFlow<List<SmartMatchRecommendation>>(emptyList())
    val aiRecommendations: StateFlow<List<SmartMatchRecommendation>> = _aiRecommendations.asStateFlow()

    val myAiRequests: StateFlow<List<AiClientRequest>> = repository.observeMyAiRequests(currentUserId)
        .catch { if (it is CancellationException) throw it else Log.w(TAG, "aiRequests stream", it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val incomingAiRequestsForMe: StateFlow<List<AiClientRequest>> =
        repository.observeOpenAiRequestsForProviders(currentUserId)
            .catch { if (it is CancellationException) throw it else Log.w(TAG, "incoming ai requests", it) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val offersForMyRequests: StateFlow<List<AiProviderOffer>> =
        repository.observeOffersForClient(currentUserId)
            .catch { if (it is CancellationException) throw it else Log.w(TAG, "client offers stream", it) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun resetAiAssistant() {
        _aiConversation.value = emptyList()
        _aiClientUiState.value = AiClientUiState.Idle
        _aiRecommendations.value = emptyList()
    }

    fun sendToAiAssistant(
        problemText: String,
        bitmap: Bitmap?,
        city: String,
        budgetEur: Int,
        allListings: List<ServiceListing>,
        profilesByUid: Map<String, UserProfile>,
        ratingsByUid: Map<String, UserRatingSummary>
    ) {
        if (problemText.isBlank() && bitmap == null) return
        val userMsg = AiClarificationMessage(
            id = "u_${System.currentTimeMillis()}",
            fromUser = true,
            text = problemText.ifBlank { "Прикачена снимка за анализ" }
        )
        _aiConversation.value = _aiConversation.value + userMsg
        _aiClientUiState.value = AiClientUiState.Analyzing

        viewModelScope.launch {
            aiService.analyzeClientProblem(problemText, bitmap, _aiConversation.value)
                .onSuccess { result ->
                    val botText = buildString {
                        append(result.replyText)
                        if (result.urgencyHint.isNotBlank()) {
                            append("\n\nВажно: ").append(result.urgencyHint)
                        }
                        if (result.clarifyingQuestions.isNotEmpty()) {
                            append("\n\nУточняващи въпроси:")
                            result.clarifyingQuestions.forEach { q -> append("\n• ").append(q) }
                        }
                    }
                    val aiMsg = AiClarificationMessage(
                        id = "a_${System.currentTimeMillis()}",
                        fromUser = false,
                        text = botText,
                        suggestedCategory = result.category,
                        suggestedSubcategory = result.subcategory,
                        readyToMatch = result.readyForMatching
                    )
                    _aiConversation.value = _aiConversation.value + aiMsg
                    _aiClientUiState.value = AiClientUiState.Ready(result)
                    refreshSmartMatches(
                        category = result.category,
                        subcategory = result.subcategory,
                        city = city,
                        budgetEur = budgetEur,
                        allListings = allListings,
                        profilesByUid = profilesByUid,
                        ratingsByUid = ratingsByUid
                    )
                }
                .onFailure { err ->
                    _aiClientUiState.value = AiClientUiState.Error(
                        err.localizedMessage ?: "Възникна грешка при AI асистента."
                    )
                }
        }
    }

    fun refreshSmartMatches(
        category: ServiceCategory?,
        subcategory: String,
        city: String,
        budgetEur: Int,
        allListings: List<ServiceListing>,
        profilesByUid: Map<String, UserProfile>,
        ratingsByUid: Map<String, UserRatingSummary>
    ) {
        _aiRecommendations.value = SmartMatchEngine.rankProviders(
            listings = allListings,
            profilesByUid = profilesByUid,
            ratingsByUid = ratingsByUid,
            sponsoredListingIds = sponsoredListingIds.value,
            category = category,
            subcategory = subcategory,
            city = city,
            budgetEur = budgetEur,
            excludeUserId = currentUserId
        )
    }

    fun dispatchAiInquiry(
        clientName: String,
        problemDescription: String,
        category: ServiceCategory,
        subcategory: String,
        city: String,
        budgetEur: Int,
        timeframe: String,
        clarifyingAnswers: String,
        selectedMatches: List<SmartMatchRecommendation>
    ) {
        if (selectedMatches.isEmpty()) {
            _toastMessages.tryEmit("Изберете поне един специалист за запитване.")
            return
        }
        viewModelScope.launch {
            val matchedIds = selectedMatches.map { it.listing.ownerId }.distinct()
            repository.createAiRequest(
                clientName = clientName,
                problemDescription = problemDescription,
                category = category,
                subcategory = subcategory,
                city = city,
                budgetEur = budgetEur,
                timeframe = timeframe,
                clarifyingAnswers = clarifyingAnswers,
                matchedProviderIds = matchedIds
            ).onSuccess { reqId ->
                selectedMatches.forEach { match ->
                    repository.recordAnalyticsEvent(
                        eventType = AnalyticsEventType.SERVICE_REQUEST,
                        ownerId = match.listing.ownerId,
                        listingId = match.listing.id,
                        metadata = reqId
                    )
                }
                _toastMessages.tryEmit("Запитването е изпратено към ${matchedIds.size} специалисти.")
            }.onFailure {
                _toastMessages.tryEmit(it.localizedMessage ?: "Грешка при изпращане на запитването.")
            }
        }
    }

    fun submitProviderOffer(
        request: AiClientRequest,
        providerName: String,
        listingId: String,
        priceEur: Int,
        timelineLabel: String,
        message: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.submitAiOffer(request, providerName, listingId, priceEur, timelineLabel, message)
                .onSuccess {
                    _toastMessages.tryEmit("Офертата ви беше изпратена на клиента.")
                    onDone()
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Грешка при изпращане на оферта.") }
        }
    }

    fun acceptProviderOffer(offer: AiProviderOffer) {
        viewModelScope.launch {
            repository.acceptAiOffer(offer)
                .onSuccess { _toastMessages.tryEmit("Офертата е приета.") }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Грешка при приемане на офертата.") }
        }
    }

    // ─── Referrals ───

    val referralProfile: StateFlow<ReferralProfile?> = repository.observeReferralProfile(currentUserId)
        .catch { if (it is CancellationException) throw it else Log.w(TAG, "ref profile stream", it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val myReferralInvites: StateFlow<List<ReferralInvite>> = repository.observeMyReferralInvites(currentUserId)
        .catch { if (it is CancellationException) throw it else Log.w(TAG, "ref invites stream", it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val promoWallet: StateFlow<PromoWallet?> = repository.observePromoWallet(currentUserId)
        .catch { if (it is CancellationException) throw it else Log.w(TAG, "promo wallet stream", it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun redeemReferralCode(
        rawCode: String,
        inviteeName: String,
        profileCompleted: Boolean,
        hasActivity: Boolean,
        deviceFingerprint: String
    ) {
        viewModelScope.launch {
            repository.redeemReferralCode(rawCode, inviteeName, profileCompleted, hasActivity, deviceFingerprint)
                .onSuccess {
                    _toastMessages.tryEmit("Кодът за покана е регистриран! Кредитите остават неактивни до дефиниране на 4-та стъпка.")
                }
                .onFailure {
                    _toastMessages.tryEmit(it.localizedMessage ?: "Невалиден код за покана.")
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        billingManager.endConnection()
    }
}

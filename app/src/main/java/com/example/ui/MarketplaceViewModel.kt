package com.example.ui

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.billing.PlayBillingManager
import com.example.data.local.AppPreferences
import com.example.data.local.TrialPromptPrefs
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.ChatMessage
import com.example.data.remote.ChatThread
import com.example.data.remote.FirestoreMarketplaceRepository
import com.example.data.remote.ListingType
import com.example.data.remote.Order
import com.example.data.remote.OrderStatus
import com.example.data.remote.ProfileReview
import com.example.data.remote.PromoCodeException
import com.example.data.remote.Review
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.data.remote.UserRole
import com.example.data.remote.effectiveSubscriptionExpiresAt
import com.example.data.remote.formatOwnerCitySummary
import com.example.data.remote.friendlyFirestoreMessage
import com.example.data.remote.hasActiveSubscription
import com.example.data.remote.isSubscriptionExpired
import com.example.data.remote.resolvedCities
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "MarketplaceVM"
private const val STOP_TIMEOUT_MS = 5000L

enum class SortOption(val label: String) {
    TOP_RATED("Най-висок рейтинг"),
    NEWEST("Най-нови"),
    PRICE_LOW("Най-ниска цена"),
    PRICE_HIGH("Най-висока цена")
}

enum class PriceRangeFilter(val label: String) {
    ALL("Всички цени"),
    UNDER_100("До 100 €"),
    MID_100_300("100–300 €"),
    OVER_300("Над 300 €")
}

enum class ListingTypeFilter(val label: String) {
    ALL("Всички"),
    OFFER("Предлагам"),
    REQUEST("Търся")
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface ProfileInitState {
    data object Loading : ProfileInitState
    data object Ready : ProfileInitState
    data class Error(val message: String) : ProfileInitState
}

data class IncomingMessageBanner(
    val threadId: String,
    val peerId: String,
    val peerName: String,
    val serviceTitle: String,
    val messageText: String,
    val signature: String
)

class MarketplaceViewModel(
    appContext: Context,
    private val repository: FirestoreMarketplaceRepository,
    private val preferencesRepository: UserPreferencesRepository,
    val currentUserId: String,
    private val firebaseUser: FirebaseUser
) : ViewModel() {

    private fun isPureCancellation(error: Throwable): Boolean {
        if (error !is CancellationException) return false
        return generateSequence(error as Throwable) { it.cause }
            .none { it is FirebaseFirestoreException }
    }

    private fun <T> Flow<T>.toUiStateFlow(): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error", rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError)))
            }

    val servicesState: StateFlow<UiState<List<ServiceListing>>> =
        repository.observeActiveServices(currentUserId)
            .toUiStateFlow()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myServicesState: StateFlow<UiState<List<ServiceListing>>> =
        repository.observeMyServices(currentUserId)
            .toUiStateFlow()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val profileRetryTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val profileState: StateFlow<UiState<UserProfile?>> =
        profileRetryTrigger
            .flatMapLatest { repository.observeUserProfile(currentUserId).toUiStateFlow() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val userProfile: StateFlow<UserProfile> =
        profileState
            .map { state ->
                val loaded = (state as? UiState.Success)?.data
                loaded ?: UserProfile(
                    id = currentUserId,
                    userId = currentUserId,
                    displayName = firebaseUser.displayName ?: "Потребител",
                    headline = "Специалист и клиент в УслугиБГ",
                    city = "София",
                    photoUrl = firebaseUser.photoUrl?.toString().orEmpty()
                )
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                UserProfile(
                    id = currentUserId,
                    userId = currentUserId,
                    displayName = firebaseUser.displayName ?: "Потребител",
                    photoUrl = firebaseUser.photoUrl?.toString().orEmpty()
                )
            )

    val hasActiveSubscription: StateFlow<Boolean> = userProfile
        .map { it.hasActiveSubscription() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    val favoriteIds: StateFlow<Set<String>> =
        repository.observeFavoriteIds(currentUserId)
            .catch { error ->
                if (isPureCancellation(error)) throw error
                Log.w(TAG, "Favorites stream error", error)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val ordersState: StateFlow<UiState<List<Order>>> =
        repository.observeOrders(currentUserId)
            .toUiStateFlow()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val threadsState: StateFlow<UiState<List<ChatThread>>> =
        repository.observeThreads(currentUserId)
            .toUiStateFlow()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val appPreferences: StateFlow<AppPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppPreferences())

    val trialPromptPrefs: StateFlow<TrialPromptPrefs> = preferencesRepository.observeTrialPromptPrefs(currentUserId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, TrialPromptPrefs())

    private val trialDwellMutex = Mutex()
    private val _showTrialPromoBanner = MutableStateFlow(false)
    val showTrialPromoBanner: StateFlow<Boolean> = _showTrialPromoBanner.asStateFlow()

    val allProfileReviewsState: StateFlow<List<ProfileReview>> =
        repository.observeAllProfileReviews(currentUserId)
            .catch { error ->
                if (isPureCancellation(error)) throw error
                Log.w(TAG, "Profile reviews stream error", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val ownerRatingsMap: StateFlow<Map<String, UserRatingSummary>> =
        allProfileReviewsState
            .map { reviews ->
                reviews.groupBy { it.targetUserId }
                    .mapValues { (_, list) ->
                        UserRatingSummary(
                            averageRating = list.map { it.rating }.average(),
                            reviewCount = list.size
                        )
                    }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ServiceCategory?>(null)
    val selectedCategory: StateFlow<ServiceCategory?> = _selectedCategory.asStateFlow()

    private val _selectedCity = MutableStateFlow("Всички градове")
    val selectedCity: StateFlow<String> = _selectedCity.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.TOP_RATED)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _priceFilter = MutableStateFlow(PriceRangeFilter.ALL)
    val priceFilter: StateFlow<PriceRangeFilter> = _priceFilter.asStateFlow()

    private val _listingTypeFilter = MutableStateFlow(ListingTypeFilter.ALL)
    val listingTypeFilter: StateFlow<ListingTypeFilter> = _listingTypeFilter.asStateFlow()

    private data class FilterCriteria(
        val query: String,
        val category: ServiceCategory?,
        val city: String,
        val sort: SortOption,
        val priceFilter: PriceRangeFilter,
        val listingTypeFilter: ListingTypeFilter
    )

    private val baseFilterCriteria: Flow<FilterCriteria> = combine(
        _searchQuery,
        _selectedCategory,
        _selectedCity,
        _sortOption,
        _priceFilter
    ) { query, category, city, sort, price ->
        FilterCriteria(query, category, city, sort, price, ListingTypeFilter.ALL)
    }

    private val filterCriteria: Flow<FilterCriteria> = combine(
        baseFilterCriteria,
        _listingTypeFilter
    ) { base, typeFilter ->
        base.copy(listingTypeFilter = typeFilter)
    }

    val filteredServicesState: StateFlow<UiState<List<ServiceListing>>> = combine(
        servicesState,
        filterCriteria,
        ownerRatingsMap
    ) { state, criteria, ratings ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val q = criteria.query.trim().lowercase()
                val filtered = state.data.filter { svc ->
                    val svcType = ListingType.fromKey(svc.listingType)
                    val matchesType = when (criteria.listingTypeFilter) {
                        ListingTypeFilter.ALL -> true
                        ListingTypeFilter.OFFER -> svcType == ListingType.OFFER
                        ListingTypeFilter.REQUEST -> svcType == ListingType.REQUEST
                    }
                    val matchesCategory = criteria.category == null || svc.category == criteria.category.name
                    val svcCities = svc.resolvedCities()
                    val matchesCity = criteria.city == "Всички градове" ||
                        criteria.city == "Цяла България" ||
                        "Цяла България" in svcCities ||
                        svcCities.any { it.equals(criteria.city, ignoreCase = true) }
                    val matchesPrice = when (criteria.priceFilter) {
                        PriceRangeFilter.ALL -> true
                        PriceRangeFilter.UNDER_100 -> svc.basicPriceBgn <= 100
                        PriceRangeFilter.MID_100_300 -> svc.basicPriceBgn in 101..300
                        PriceRangeFilter.OVER_300 -> svc.basicPriceBgn > 300
                    }
                    val matchesQuery = q.isEmpty() ||
                        svc.title.lowercase().contains(q) ||
                        svc.description.lowercase().contains(q) ||
                        svc.ownerName.lowercase().contains(q) ||
                        svc.customCategory.lowercase().contains(q) ||
                        svcCities.any { it.lowercase().contains(q) } ||
                        svc.tags.any { it.lowercase().contains(q) } ||
                        ServiceCategory.fromKey(svc.category).displayName.lowercase().contains(q)
                    matchesType && matchesCategory && matchesCity && matchesPrice && matchesQuery
                }
                val sorted = when (criteria.sort) {
                    SortOption.TOP_RATED -> filtered.sortedWith(
                        compareByDescending<ServiceListing> { (ratings[it.ownerId]?.reviewCount ?: 0) > 0 }
                            .thenByDescending { ratings[it.ownerId]?.averageRating ?: 0.0 }
                            .thenByDescending { ratings[it.ownerId]?.reviewCount ?: 0 }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                    SortOption.NEWEST -> filtered
                    SortOption.PRICE_LOW -> filtered.sortedBy { it.basicPriceBgn }
                    SortOption.PRICE_HIGH -> filtered.sortedByDescending { it.basicPriceBgn }
                }
                UiState.Success(sorted)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val unreadThreadsCount: StateFlow<Int> = threadsState
        .map { state ->
            (state as? UiState.Success)?.data?.count { it.isUnreadFor(currentUserId) } ?: 0
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    private val _incomingMessageBanner = MutableStateFlow<IncomingMessageBanner?>(null)
    val incomingMessageBanner: StateFlow<IncomingMessageBanner?> = _incomingMessageBanner.asStateFlow()

    private val _systemNotificationEvents = MutableSharedFlow<IncomingMessageBanner>(extraBufferCapacity = 8)
    val systemNotificationEvents: SharedFlow<IncomingMessageBanner> = _systemNotificationEvents.asSharedFlow()

    private val _activeChatThreadId = MutableStateFlow<String?>(null)
    private val notifiedSignatures = mutableSetOf<String>()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isBillingBusy = MutableStateFlow(false)
    val isBillingBusy: StateFlow<Boolean> = _isBillingBusy.asStateFlow()

    private val _isPromoBusy = MutableStateFlow(false)
    val isPromoBusy: StateFlow<Boolean> = _isPromoBusy.asStateFlow()

    private val _promoErrorMessage = MutableStateFlow<String?>(null)
    val promoErrorMessage: StateFlow<String?> = _promoErrorMessage.asStateFlow()

    private var isExpiringSubscription = false

    private val billingManager = PlayBillingManager(
        context = appContext.applicationContext,
        userId = currentUserId,
        scope = viewModelScope,
        onSubscriptionSynced = { active, validUntil ->
            viewModelScope.launch {
                if (!active) {
                    val current = userProfile.value
                    if (current.usedPromoCode.isNotBlank() &&
                        current.effectiveSubscriptionExpiresAt() > System.currentTimeMillis()
                    ) {
                        return@launch
                    }
                }
                val res = repository.updateSubscriptionStatus(active, validUntil)
                res.onFailure { err ->
                    _snackbarMessage.value = friendlyFirestoreMessage(err)
                }
            }
        },
        onBillingMessage = { message ->
            _snackbarMessage.value = message
        }
    )

    private val _profileInitState = MutableStateFlow<ProfileInitState>(ProfileInitState.Loading)
    val profileInitState: StateFlow<ProfileInitState> = _profileInitState.asStateFlow()

    private var profileInitJob: Job? = null

    init {
        retryProfileInitialization(triggerStreamReload = false)
        viewModelScope.launch {
            profileState.collect { state ->
                val loaded = (state as? UiState.Success)?.data ?: return@collect
                trialDwellMutex.withLock {
                    preferencesRepository.syncTrialProfileCycle(
                        uid = currentUserId,
                        profileCreatedEpochSec = loaded.createdAt?.seconds ?: 0L,
                        onboardingCompleted = loaded.onboardingCompleted
                    )
                    if (!loaded.onboardingCompleted || loaded.hasActiveSubscription()) {
                        _showTrialPromoBanner.value = false
                    }
                }
                if (loaded.isSubscriptionExpired() && !isExpiringSubscription) {
                    checkAndExpireSubscriptionIfNeeded()
                }
            }
        }
        viewModelScope.launch {
            threadsState.collect { state ->
                val threads = (state as? UiState.Success)?.data ?: return@collect
                val activeThread = _activeChatThreadId.value
                val newestUnread = threads.firstOrNull { thread ->
                    thread.isUnreadFor(currentUserId) && thread.id != activeThread
                }
                if (newestUnread != null) {
                    val peerId = newestUnread.participantUids.firstOrNull { it != currentUserId }.orEmpty()
                    if (peerId.isNotBlank()) {
                        val peerName = newestUnread.participantNames[peerId] ?: "Потребител"
                        val ts = newestUnread.updatedAt?.toDate()?.time ?: 0L
                        val signature = "${newestUnread.id}_${ts}_${newestUnread.lastMessage.hashCode()}"
                        if (notifiedSignatures.add(signature)) {
                            val banner = IncomingMessageBanner(
                                threadId = newestUnread.id,
                                peerId = peerId,
                                peerName = peerName,
                                serviceTitle = newestUnread.serviceTitle,
                                messageText = newestUnread.lastMessage,
                                signature = signature
                            )
                            _incomingMessageBanner.value = banner
                            _systemNotificationEvents.tryEmit(banner)
                        }
                    }
                } else {
                    val currentBanner = _incomingMessageBanner.value
                    if (currentBanner != null && threads.none { it.id == currentBanner.threadId && it.isUnreadFor(currentUserId) }) {
                        _incomingMessageBanner.value = null
                    }
                }
            }
        }
    }

    fun retryProfileInitialization(triggerStreamReload: Boolean = true) {
        profileInitJob?.cancel()
        if (triggerStreamReload) {
            profileRetryTrigger.value += 1
        }
        profileInitJob = viewModelScope.launch {
            _profileInitState.value = ProfileInitState.Loading
            val res = repository.ensureUserProfileExists(firebaseUser)
            res.onSuccess {
                withTimeoutOrNull(2500L) {
                    profileState.first { (it as? UiState.Success)?.data != null }
                }
                _profileInitState.value = ProfileInitState.Ready
                checkAndExpireSubscriptionIfNeeded()
                runCatching {
                    billingManager.syncExistingSubscriptions(
                        deactivateIfMissing = true,
                        showFeedback = false
                    )
                }
            }.onFailure { err ->
                val message = friendlyFirestoreMessage(err)
                _profileInitState.value = ProfileInitState.Error(message)
                _snackbarMessage.value = message
            }
        }
    }

    fun checkAndExpireSubscriptionIfNeeded() {
        val current = (profileState.value as? UiState.Success)?.data ?: userProfile.value
        if (current.isSubscriptionExpired() && !isExpiringSubscription) {
            viewModelScope.launch {
                isExpiringSubscription = true
                try {
                    repository.deactivateExpiredSubscription()
                } finally {
                    isExpiringSubscription = false
                }
            }
        }
    }

    fun redeemPromoCode(code: String) {
        if (_isPromoBusy.value) return
        val clean = code.trim().uppercase().filterNot(Char::isWhitespace)
        if (clean.isEmpty()) {
            _promoErrorMessage.value = "Въведете промокод."
            return
        }
        viewModelScope.launch {
            _isPromoBusy.value = true
            _promoErrorMessage.value = null
            val res = repository.redeemPromoCode(clean)
            _isPromoBusy.value = false
            res.onSuccess { redemption ->
                val msg = when {
                    redemption.durationDays in 178L..186L ->
                        "Промокодът е активиран! Имате пълен достъп за 6 месеца."
                    redemption.durationDays % 30L == 0L && redemption.durationDays >= 30L -> {
                        val months = redemption.durationDays / 30L
                        if (months == 1L) "Промокодът е активиран! Имате пълен достъп за 1 месец."
                        else "Промокодът е активиран! Имате пълен достъп за $months месеца."
                    }
                    else ->
                        "Промокодът е активиран! Имате пълен достъп за ${redemption.durationDays} дни."
                }
                _promoErrorMessage.value = null
                _snackbarMessage.value = msg
            }.onFailure { err ->
                val msg = if (err is PromoCodeException) {
                    err.message ?: "Невалиден или изчерпан промокод."
                } else {
                    friendlyFirestoreMessage(err)
                }
                _promoErrorMessage.value = msg
                _snackbarMessage.value = msg
            }
        }
    }

    fun clearPromoError() {
        _promoErrorMessage.value = null
    }

    fun setActiveChatThreadId(threadId: String?) {
        _activeChatThreadId.value = threadId
        if (threadId != null && _incomingMessageBanner.value?.threadId == threadId) {
            _incomingMessageBanner.value = null
        }
    }

    fun dismissIncomingBanner() {
        _incomingMessageBanner.value = null
    }

    fun incrementTrialDwellTime(deltaSeconds: Int, isOnProfileRoute: Boolean) {
        if (deltaSeconds <= 0) return
        val loaded = (profileState.value as? UiState.Success)?.data ?: return
        if (!loaded.onboardingCompleted || loaded.hasActiveSubscription() || loaded.usedPromoCode.isNotBlank()) {
            return
        }
        viewModelScope.launch {
            trialDwellMutex.withLock {
                val latestLoaded = (profileState.value as? UiState.Success)?.data ?: return@withLock
                if (!latestLoaded.onboardingCompleted || latestLoaded.hasActiveSubscription() || latestLoaded.usedPromoCode.isNotBlank()) {
                    return@withLock
                }
                val updated = preferencesRepository.addActiveSeconds(currentUserId, deltaSeconds)
                if (!updated.promptShown && updated.activeSeconds >= 60 && !isOnProfileRoute) {
                    _showTrialPromoBanner.value = true
                }
            }
        }
    }

    fun markTrialPromoPresented() {
        viewModelScope.launch {
            trialDwellMutex.withLock {
                preferencesRepository.markTrialPromptShown(currentUserId)
            }
        }
    }

    fun dismissTrialPromoBanner() {
        _showTrialPromoBanner.value = false
        viewModelScope.launch {
            trialDwellMutex.withLock {
                preferencesRepository.markTrialPromptShown(currentUserId)
            }
        }
    }

    fun markThreadAsRead(threadId: String) {
        if (_incomingMessageBanner.value?.threadId == threadId) {
            _incomingMessageBanner.value = null
        }
        viewModelScope.launch {
            repository.markThreadAsRead(threadId)
        }
    }

    fun observePublicProfile(targetUserId: String): Flow<UserProfile?> =
        repository.observePublicProfile(targetUserId, currentUserId)
            .catch { error ->
                if (isPureCancellation(error)) throw error
                emit(null)
            }

    fun observeService(serviceId: String): Flow<ServiceListing?> =
        repository.observeService(serviceId, currentUserId)
            .catch { error ->
                if (isPureCancellation(error)) throw error
                emit(null)
            }

    fun observeReviews(serviceId: String): Flow<List<Review>> =
        repository.observeReviews(serviceId, currentUserId)
            .catch { error ->
                if (isPureCancellation(error)) throw error
                emit(emptyList())
            }

    fun observeProfileReviews(targetUserId: String): Flow<List<ProfileReview>> =
        allProfileReviewsState.map { list -> list.filter { it.targetUserId == targetUserId } }

    fun observeThread(threadId: String): Flow<ChatThread?> =
        repository.observeThread(threadId, currentUserId)
            .catch { error ->
                if (isPureCancellation(error)) throw error
                emit(null)
            }

    fun observeMessages(threadId: String): Flow<List<ChatMessage>> =
        repository.observeMessages(threadId, currentUserId)
            .catch { error ->
                if (isPureCancellation(error)) throw error
                emit(emptyList())
            }

    fun buildThreadId(peerId: String): String =
        repository.buildThreadId(currentUserId, peerId)

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: ServiceCategory?) {
        _selectedCategory.value = category
    }

    fun selectCity(city: String) {
        _selectedCity.value = city
        viewModelScope.launch { preferencesRepository.setPreferredCity(city) }
    }

    fun selectSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun selectPriceFilter(filter: PriceRangeFilter) {
        _priceFilter.value = filter
    }

    fun selectListingTypeFilter(filter: ListingTypeFilter) {
        _listingTypeFilter.value = filter
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedCategory.value = null
        _selectedCity.value = "Всички градове"
        _sortOption.value = SortOption.TOP_RATED
        _priceFilter.value = PriceRangeFilter.ALL
        _listingTypeFilter.value = ListingTypeFilter.ALL
    }

    fun toggleFavorite(serviceId: String) {
        val isFav = serviceId in favoriteIds.value
        viewModelScope.launch {
            val res = repository.toggleFavorite(serviceId, isFav)
            res.exceptionOrNull()?.let { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun completeOnboarding(
        displayName: String,
        city: String,
        phone: String,
        role: UserRole,
        interestedCategories: List<ServiceCategory>,
        customServices: List<String>,
        headline: String,
        bio: String,
        hourlyRateBgn: Int,
        portfolioDescription: String,
        portfolioImages: List<String>,
        onCompleted: () -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.completeOnboarding(
                displayName = displayName,
                city = city,
                phone = phone,
                role = role,
                interestedCategories = interestedCategories,
                customServices = customServices,
                headline = headline,
                bio = bio,
                hourlyRateBgn = hourlyRateBgn,
                portfolioDescription = portfolioDescription,
                portfolioImages = portfolioImages
            )
            _isSaving.value = false
            res.onSuccess {
                _snackbarMessage.value = "Профилът е настроен успешно!"
                onCompleted()
            }.onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun saveService(
        existingId: String?,
        ownerCities: List<String>,
        ownerPhone: String,
        title: String,
        listingType: ListingType,
        category: ServiceCategory,
        customCategory: String,
        description: String,
        tags: List<String>,
        galleryImages: List<String>,
        basicTitle: String,
        basicDesc: String,
        basicPriceBgn: Int,
        basicDays: Int,
        standardTitle: String,
        standardDesc: String,
        standardPriceBgn: Int,
        standardDays: Int,
        premiumTitle: String,
        premiumDesc: String,
        premiumPriceBgn: Int,
        premiumDays: Int,
        onSaved: (String) -> Unit
    ) {
        viewModelScope.launch {
            val profile = userProfile.value
            if (existingId.isNullOrBlank() && !profile.hasActiveSubscription()) {
                _snackbarMessage.value =
                    "Нужен е активен абонамент или пробен период в профила (4,99 € / месец), за да публикувате нови обяви."
                return@launch
            }
            _isSaving.value = true
            val effectivePhone = ownerPhone.trim().ifBlank { profile.phone.trim() }
            val cleanCities = ownerCities.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                .ifEmpty { listOf(profile.city.ifBlank { "София" }) }
            val summaryCity = formatOwnerCitySummary(cleanCities, fallback = profile.city.ifBlank { "София" })
            val res = repository.saveService(
                existingId = existingId,
                ownerName = profile.displayName,
                ownerTitle = profile.headline,
                ownerCity = summaryCity,
                ownerCities = cleanCities,
                ownerPhone = effectivePhone,
                title = title,
                listingType = listingType,
                category = category,
                customCategory = customCategory,
                description = description,
                tags = tags,
                galleryImages = galleryImages,
                basicTitle = basicTitle,
                basicDesc = basicDesc,
                basicPriceBgn = basicPriceBgn,
                basicDays = basicDays,
                standardTitle = standardTitle,
                standardDesc = standardDesc,
                standardPriceBgn = standardPriceBgn,
                standardDays = standardDays,
                premiumTitle = premiumTitle,
                premiumDesc = premiumDesc,
                premiumPriceBgn = premiumPriceBgn,
                premiumDays = premiumDays
            )
            _isSaving.value = false
            res.onSuccess { savedId ->
                _snackbarMessage.value = when {
                    existingId != null -> "Промените са запазени!"
                    listingType == ListingType.REQUEST -> "Заявката е публикувана онлайн!"
                    else -> "Обявата е публикувана онлайн!"
                }
                onSaved(savedId)
            }.onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun deleteService(serviceId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.deleteService(serviceId)
            res.onSuccess {
                _snackbarMessage.value = "Обявата е изтрита."
                onDeleted()
            }.onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun placeOrder(
        service: ServiceListing,
        tierName: String,
        priceBgn: Int,
        days: Int,
        requirements: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            if (!userProfile.value.hasActiveSubscription()) {
                _snackbarMessage.value =
                    "Нужен е активен абонамент или пробен период в профила (4,99 € / месец), за да изпращате запитвания и оферти."
                return@launch
            }
            _isSaving.value = true
            val res = repository.placeOrder(
                service = service,
                tierName = tierName,
                priceBgn = priceBgn,
                days = days,
                requirements = requirements,
                buyerName = userProfile.value.displayName
            )
            _isSaving.value = false
            res.onSuccess {
                val isRequest = ListingType.fromKey(service.listingType) == ListingType.REQUEST
                _snackbarMessage.value = if (isRequest) "Офертата е изпратена!" else "Поръчката е изпратена!"
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun updateOrderStatus(orderId: String, nextStatus: OrderStatus) {
        viewModelScope.launch {
            val res = repository.updateOrderStatus(orderId, nextStatus)
            res.onSuccess {
                _snackbarMessage.value = "Статусът е обновен: ${nextStatus.displayName}"
            }.onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun submitReview(orderId: String, serviceId: String, rating: Int, comment: String) {
        viewModelScope.launch {
            val res = repository.submitReview(
                orderId = orderId,
                serviceId = serviceId,
                authorName = userProfile.value.displayName,
                rating = rating,
                comment = comment
            )
            res.onSuccess {
                _snackbarMessage.value = "Благодарим за отзива!"
            }.onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun submitProfileReview(
        targetUserId: String,
        rating: Int,
        orderContext: String,
        comment: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.submitProfileReview(
                targetUserId = targetUserId,
                authorName = userProfile.value.displayName,
                rating = rating,
                orderContext = orderContext,
                comment = comment
            )
            _isSaving.value = false
            res.onSuccess {
                _snackbarMessage.value = "Отзивът е публикуван!"
            }.onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun deleteProfileReview(targetUserId: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.deleteProfileReview(targetUserId)
            _isSaving.value = false
            res.onSuccess {
                _snackbarMessage.value = "Отзивът е изтрит."
            }.onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun sendMessage(peerId: String, peerName: String, serviceTitle: String, text: String) {
        viewModelScope.launch {
            if (!userProfile.value.hasActiveSubscription()) {
                _snackbarMessage.value =
                    "Нужен е активен абонамент или пробен период в профила (4,99 € / месец), за да пишете съобщения."
                return@launch
            }
            val res = repository.sendMessage(
                peerId = peerId,
                peerName = peerName,
                myName = userProfile.value.displayName,
                serviceTitle = serviceTitle,
                text = text
            )
            res.onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun markServiceCompletedByMe(peerId: String, peerName: String, serviceTitle: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.markServiceCompletedByMe(
                peerId = peerId,
                peerName = peerName,
                myName = userProfile.value.displayName,
                serviceTitle = serviceTitle
            )
            _isSaving.value = false
            res.onSuccess {
                _snackbarMessage.value = "Отбелязахте „Свърших услугата“. Изчаква се потвърждение от $peerName."
            }.onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun confirmServiceCompletion(peerId: String, peerName: String, serviceTitle: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.confirmServiceCompletion(
                peerId = peerId,
                peerName = peerName,
                myName = userProfile.value.displayName,
                serviceTitle = serviceTitle
            )
            _isSaving.value = false
            res.onSuccess {
                _snackbarMessage.value = "Изпълнението е потвърдено и от двете страни!"
            }.onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun markCompletionPromptHandled(threadId: String) {
        viewModelScope.launch {
            repository.markCompletionPromptHandled(threadId)
        }
    }

    fun updateProfile(
        displayName: String,
        headline: String,
        city: String,
        bio: String,
        skills: List<String>,
        hourlyRateBgn: Int,
        phone: String,
        role: UserRole,
        interestedCategories: List<ServiceCategory>,
        customServices: List<String>,
        portfolioDescription: String,
        portfolioImages: List<String>
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.updateUserProfile(
                displayName = displayName,
                headline = headline,
                city = city,
                bio = bio,
                skills = skills,
                hourlyRateBgn = hourlyRateBgn,
                phone = phone,
                role = role,
                interestedCategories = interestedCategories,
                customServices = customServices,
                portfolioDescription = portfolioDescription,
                portfolioImages = portfolioImages
            )
            _isSaving.value = false
            res.onSuccess {
                _snackbarMessage.value = "Профилът е обновен!"
            }.onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun startGooglePlaySubscription(activity: Activity?) {
        if (_isBillingBusy.value) return
        viewModelScope.launch {
            _isBillingBusy.value = true
            try {
                billingManager.launchSubscriptionPurchase(activity)
            } finally {
                _isBillingBusy.value = false
            }
        }
    }

    fun refreshGooglePlaySubscriptionStatus() {
        if (_isBillingBusy.value) return
        viewModelScope.launch {
            _isBillingBusy.value = true
            try {
                billingManager.syncExistingSubscriptions(
                    deactivateIfMissing = true,
                    showFeedback = true
                )
            } finally {
                _isBillingBusy.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        billingManager.endConnection()
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }
}

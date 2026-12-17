package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.AppNotification
import com.example.data.remote.ChatMessage
import com.example.data.remote.ChatThread
import com.example.data.remote.FirestoreMarketplaceRepository
import com.example.data.remote.ListingStatus
import com.example.data.remote.ListingType
import com.example.data.remote.NotificationType
import com.example.data.remote.Order
import com.example.data.remote.OrderStatus
import com.example.data.remote.PricingType
import com.example.data.remote.ProfileReview
import com.example.data.remote.Review
import com.example.data.location.BulgarianLocations
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.data.remote.UserRole
import com.example.data.remote.formatOwnerCitySummary
import com.example.data.remote.friendlyFirestoreMessage
import com.example.data.remote.resolvedCities
import com.example.data.remote.resolvedPricingType
import com.example.data.remote.resolvedSubcategories
import com.example.data.safety.AccountBeingDeletedException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.distinctUntilChanged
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
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "MarketplaceVM"
private const val STOP_TIMEOUT_MS = 5000L

enum class SortOption(val label: String) {
    /** Near the chosen place first, then by real reviews, then newest. Explained on screen. */
    RECOMMENDED("Препоръчани"),
    TOP_RATED("Най-висок рейтинг"),
    MOST_REVIEWED("Най-много отзиви"),
    NEAREST("Най-близо"),
    NEWEST("Най-нови"),
    PRICE_LOW("Най-ниска цена"),
    PRICE_HIGH("Най-висока цена");

    companion object {
        val DEFAULT = RECOMMENDED
    }
}

enum class PriceRangeFilter(val label: String) {
    ALL("Всички цени"),
    UNDER_100("До 100 евро"),
    MID_100_300("От 100 до 300 евро"),
    OVER_300("Над 300 евро")
}

enum class PricingTypeFilter(val label: String) {
    ALL("Всички видове цени"),
    TOTAL("Обща цена"),
    HOURLY("Цена на час")
}

enum class ListingTypeFilter(val label: String) {
    ALL("Всички"),
    OFFER("Предлагам"),
    REQUEST("Търся"),
    COMPANY("Фирми")
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface ProfileInitState {
    data object Loading : ProfileInitState
    data object Ready : ProfileInitState
    /** This account is being deleted, here or on another phone. The app only finishes the deletion. */
    data object Leaving : ProfileInitState
    data class Error(val message: String) : ProfileInitState
}

/** What blocked people write and offer stays out. Until it is known who they are, nothing is shown. */
internal fun <T> Flow<UiState<List<T>>>.withoutBlocked(
    blockedIds: Flow<Set<String>?>,
    authorOf: (T) -> String
): Flow<UiState<List<T>>> = combine(blockedIds) { state, blocked ->
    when {
        state !is UiState.Success -> state
        blocked == null -> UiState.Loading
        blocked.isEmpty() -> state
        else -> UiState.Success(state.data.filter { authorOf(it) !in blocked })
    }
}

/**
 * The text for something that could not be sent. A refusal can mean that the other person has blocked
 * this one, so [refused] says neither that nor anything else about the other person.
 */
internal fun sendingProblem(error: Throwable, refused: String): String {
    val wasRefused = generateSequence(error) { it.cause }
        .any { it is FirebaseFirestoreException && it.code == FirebaseFirestoreException.Code.PERMISSION_DENIED }
    return if (wasRefused) refused else friendlyFirestoreMessage(error)
}

data class IncomingMessageBanner(
    val threadId: String,
    val peerId: String,
    val peerName: String,
    val serviceTitle: String,
    val messageText: String,
    val signature: String
)

data class SystemNotificationEvent(
    val notificationKey: String,
    val type: NotificationType,
    val title: String,
    val body: String,
    val targetType: String,
    val targetId: String = "",
    val peerId: String = "",
    val peerName: String = "",
    val serviceId: String = "",
    val serviceTitle: String = "",
    val userId: String = "",
    val firestoreNotifId: String = ""
)

class MarketplaceViewModel(
    private val repository: FirestoreMarketplaceRepository,
    private val preferencesRepository: UserPreferencesRepository,
    val currentUserId: String,
    private val firebaseUser: FirebaseUser,
    /** The people this person has blocked. Null as long as it is not known who they are. */
    private val blockedIds: StateFlow<Set<String>?> = MutableStateFlow(emptySet())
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
            .withoutBlocked(blockedIds) { it.ownerId }
            .stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    val myServicesState: StateFlow<UiState<List<ServiceListing>>> =
        repository.observeMyServices(currentUserId)
            .toUiStateFlow()
            .stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    private val profileRetryTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val profileState: StateFlow<UiState<UserProfile?>> =
        profileRetryTrigger
            .flatMapLatest { repository.observeUserProfile(currentUserId).toUiStateFlow() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    val userProfile: StateFlow<UserProfile> =
        profileState
            .map { state ->
                val loaded = (state as? UiState.Success)?.data
                loaded ?: UserProfile(
                    id = currentUserId,
                    userId = currentUserId,
                    displayName = firebaseUser.displayName ?: "Потребител",
                    headline = "Специалист и клиент в УслугиБГ",
                    city = "",
                    photoUrl = firebaseUser.photoUrl?.toString().orEmpty()
                )
            }
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                UserProfile(
                    id = currentUserId,
                    userId = currentUserId,
                    displayName = firebaseUser.displayName ?: "Потребител",
                    photoUrl = firebaseUser.photoUrl?.toString().orEmpty()
                )
            )

    val favoriteIds: StateFlow<Set<String>> =
        repository.observeFavoriteIds(currentUserId)
            .catch { error ->
                if (isPureCancellation(error)) throw error
                Log.w(TAG, "Favorites stream error", error)
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val ordersState: StateFlow<UiState<List<Order>>> =
        repository.observeOrders(currentUserId)
            .toUiStateFlow()
            .stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    val pendingOrdersActionCount: StateFlow<Int> = ordersState
        .map { state ->
            (state as? UiState.Success)?.data?.count { order ->
                val status = OrderStatus.fromKey(order.status)
                status == OrderStatus.PENDING || status == OrderStatus.IN_PROGRESS || status == OrderStatus.DELIVERED
            } ?: 0
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val allNotifications: StateFlow<UiState<List<AppNotification>>> =
        repository.observeUserNotifications(currentUserId)
            .toUiStateFlow()
            .stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        allNotifications
            .withoutBlocked(blockedIds) { it.senderId }
            .stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    val unreadNotificationsCount: StateFlow<Int> = notificationsState
        .map { state ->
            (state as? UiState.Success)?.data?.count { !it.read } ?: 0
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val allThreads: StateFlow<UiState<List<ChatThread>>> =
        repository.observeThreads(currentUserId)
            .toUiStateFlow()
            .stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    val threadsState: StateFlow<UiState<List<ChatThread>>> =
        allThreads
            .withoutBlocked(blockedIds, ::peerOf)
            .stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    private fun peerOf(thread: ChatThread): String =
        thread.participantUids.firstOrNull { it != currentUserId }.orEmpty()

    val appPreferences: StateFlow<AppPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    val allProfileReviewsState: StateFlow<List<ProfileReview>> =
        repository.observeAllProfileReviews(currentUserId)
            .catch { error ->
                if (isPureCancellation(error)) throw error
                Log.w(TAG, "Profile reviews stream error", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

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
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ServiceCategory?>(null)
    val selectedCategory: StateFlow<ServiceCategory?> = _selectedCategory.asStateFlow()

    private val _selectedSubcategories = MutableStateFlow<Set<String>>(emptySet())
    val selectedSubcategories: StateFlow<Set<String>> = _selectedSubcategories.asStateFlow()

    private val _selectedCity = MutableStateFlow(ServiceCatalog.ALL_LOCATIONS)
    val selectedCity: StateFlow<String> = _selectedCity.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.DEFAULT)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _priceFilter = MutableStateFlow(PriceRangeFilter.ALL)
    val priceFilter: StateFlow<PriceRangeFilter> = _priceFilter.asStateFlow()

    private val _pricingTypeFilter = MutableStateFlow(PricingTypeFilter.ALL)
    val pricingTypeFilter: StateFlow<PricingTypeFilter> = _pricingTypeFilter.asStateFlow()

    private val _listingTypeFilter = MutableStateFlow(ListingTypeFilter.ALL)
    val listingTypeFilter: StateFlow<ListingTypeFilter> = _listingTypeFilter.asStateFlow()

    private val _serviceModeFilter = MutableStateFlow(ServiceModeFilter.ALL)
    val serviceModeFilter: StateFlow<ServiceModeFilter> = _serviceModeFilter.asStateFlow()

    /** The person's own place, for location-aware ordering; empty until onboarding is complete. */
    private val homeCity: Flow<String> = userProfile
        .map { if (it.onboardingCompleted) it.city.trim() else "" }
        .distinctUntilChanged()

    private val _requestedProfileSection = MutableStateFlow<Int?>(null)
    val requestedProfileSection: StateFlow<Int?> = _requestedProfileSection.asStateFlow()

    private val baseFilterCriteria: Flow<SearchCriteria> = combine(
        _searchQuery,
        _selectedCategory,
        _selectedSubcategories,
        _selectedCity,
        _sortOption
    ) { query, category, subcategories, city, sort ->
        SearchCriteria(
            query = query,
            category = category,
            subcategories = subcategories,
            city = city,
            sort = sort
        )
    }

    private val pricedFilterCriteria: Flow<SearchCriteria> = combine(
        baseFilterCriteria,
        _priceFilter,
        _pricingTypeFilter,
        _listingTypeFilter
    ) { base, price, pricingType, typeFilter ->
        base.copy(
            priceFilter = price,
            pricingTypeFilter = pricingType,
            listingTypeFilter = typeFilter
        )
    }

    private val filterCriteria: Flow<SearchCriteria> = combine(
        pricedFilterCriteria,
        _serviceModeFilter,
        homeCity
    ) { criteria, mode, home ->
        criteria.copy(mode = mode, homeCity = home)
    }

    val filteredServicesState: StateFlow<UiState<List<ServiceListing>>> = combine(
        servicesState,
        filterCriteria,
        ownerRatingsMap
    ) { state, criteria, ratings ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(ServiceSearch.filterAndSort(state.data, criteria, ratings))
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    val unreadThreadsCount: StateFlow<Int> = threadsState
        .map { state ->
            (state as? UiState.Success)?.data?.count { it.isUnreadFor(currentUserId) } ?: 0
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _incomingMessageBanner = MutableStateFlow<IncomingMessageBanner?>(null)
    val incomingMessageBanner: StateFlow<IncomingMessageBanner?> = _incomingMessageBanner.asStateFlow()

    private val _systemNotificationEvents = MutableSharedFlow<SystemNotificationEvent>(extraBufferCapacity = 16)
    val systemNotificationEvents: SharedFlow<SystemNotificationEvent> = _systemNotificationEvents.asSharedFlow()

    private val _fcmToken = MutableStateFlow<String?>(null)
    val fcmToken: StateFlow<String?> = _fcmToken.asStateFlow()

    private val _isFcmRegistered = MutableStateFlow(false)
    val isFcmRegistered: StateFlow<Boolean> = _isFcmRegistered.asStateFlow()

    private val _activeChatThreadId = MutableStateFlow<String?>(null)
    private val notifiedSignatures = mutableSetOf<String>()
    private val seenFirestoreNotificationIds = mutableSetOf<String>()
    private var initialNotificationsLoaded = false

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _profileInitState = MutableStateFlow<ProfileInitState>(ProfileInitState.Loading)
    val profileInitState: StateFlow<ProfileInitState> = _profileInitState.asStateFlow()

    private var profileInitJob: Job? = null

    init {
        viewModelScope.launch {
            val savedPrefs = runCatching { preferencesRepository.preferences.first() }.getOrNull()
            if (savedPrefs != null) {
                if (savedPrefs.preferredCity.isNotBlank()) {
                    _selectedCity.value = savedPrefs.preferredCity
                }
                if (savedPrefs.lastCategory.isNotBlank()) {
                    _selectedCategory.value = ServiceCategory.entries.firstOrNull { it.name == savedPrefs.lastCategory }
                }
                if (savedPrefs.lastSubcategories.isNotEmpty()) {
                    _selectedSubcategories.value = savedPrefs.lastSubcategories
                }
                _pricingTypeFilter.value = PricingTypeFilter.entries.firstOrNull { it.name == savedPrefs.lastPricingType }
                    ?: PricingTypeFilter.ALL
                _listingTypeFilter.value = ListingTypeFilter.entries.firstOrNull { it.name == savedPrefs.lastListingType }
                    ?: ListingTypeFilter.ALL
                _sortOption.value = SortOption.entries.firstOrNull { it.name == savedPrefs.lastSortOption }
                    ?: SortOption.DEFAULT
            }
        }
        retryProfileInitialization(triggerStreamReload = false)
        viewModelScope.launch {
            // A profile that was here and is gone: the account is being deleted on another phone.
            var hadProfile = false
            profileState.collect { state ->
                if (state !is UiState.Success) return@collect
                if (hadProfile && state.data == null) retryProfileInitialization(triggerStreamReload = false)
                hadProfile = state.data != null
            }
        }
        syncFcmToken()
        viewModelScope.launch {
            // From the whole list: what a blocked person sent earlier counts as seen, so it does not
            // pop up as new when they are unblocked.
            allNotifications.collect { state ->
                val items = (state as? UiState.Success)?.data ?: return@collect
                if (!initialNotificationsLoaded) {
                    items.forEach { seenFirestoreNotificationIds.add(it.id) }
                    initialNotificationsLoaded = true
                    return@collect
                }
                val prefs = appPreferences.value
                val activeThread = _activeChatThreadId.value
                items.forEach { notif ->
                    if (seenFirestoreNotificationIds.add(notif.id) &&
                        !notif.read &&
                        notif.senderId != currentUserId &&
                        notif.senderId !in blockedIds.value.orEmpty()
                    ) {
                        val type = NotificationType.fromKey(notif.type)
                        val isAllowed = when (type) {
                            NotificationType.MESSAGE -> prefs.notifyMessages
                            NotificationType.ORDER_NEW, NotificationType.ORDER_STATUS -> prefs.notifyOrders
                            NotificationType.REVIEW -> prefs.notifyReviews
                            NotificationType.SYSTEM -> prefs.notifySystem
                        }
                        val isOpenChat = type == NotificationType.MESSAGE &&
                            notif.peerId.isNotBlank() &&
                            buildThreadId(notif.peerId) == activeThread
                        if (isAllowed && !isOpenChat) {
                            val key = if (type == NotificationType.MESSAGE && notif.peerId.isNotBlank()) {
                                buildThreadId(notif.peerId)
                            } else {
                                notif.id
                            }
                            _systemNotificationEvents.tryEmit(
                                SystemNotificationEvent(
                                    notificationKey = key,
                                    type = type,
                                    title = notif.title,
                                    body = notif.body,
                                    targetType = notif.targetType,
                                    targetId = notif.targetId,
                                    peerId = notif.peerId,
                                    peerName = notif.peerName,
                                    serviceId = notif.serviceId,
                                    serviceTitle = notif.serviceTitle,
                                    userId = notif.userId,
                                    firestoreNotifId = notif.id
                                )
                            )
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            combine(allThreads, blockedIds.filterNotNull(), ::Pair).collect { (state, blocked) ->
                val everyThread = (state as? UiState.Success)?.data ?: return@collect
                val (silent, threads) = everyThread.partition { peerOf(it) in blocked }
                silent.forEach { notifiedSignatures.add(signatureOf(it)) }
                val activeThread = _activeChatThreadId.value
                val newestUnread = threads.firstOrNull { thread ->
                    thread.isUnreadFor(currentUserId) && thread.id != activeThread
                }
                if (newestUnread != null) {
                    val peerId = peerOf(newestUnread)
                    if (peerId.isNotBlank()) {
                        val peerName = newestUnread.participantNames[peerId] ?: "Потребител"
                        val signature = signatureOf(newestUnread)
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
                            if (appPreferences.value.notifyMessages) {
                                _systemNotificationEvents.tryEmit(
                                    SystemNotificationEvent(
                                        notificationKey = newestUnread.id,
                                        type = NotificationType.MESSAGE,
                                        title = "Ново съобщение от $peerName",
                                        body = newestUnread.lastMessage,
                                        targetType = "chat",
                                        targetId = newestUnread.id,
                                        peerId = peerId,
                                        peerName = peerName,
                                        serviceTitle = newestUnread.serviceTitle
                                    )
                                )
                            }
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

    /** Tells one unread message from the next, so each is announced once. */
    private fun signatureOf(thread: ChatThread): String =
        "${thread.id}_${thread.updatedAt?.toDate()?.time ?: 0L}_${thread.lastMessage.hashCode()}"

    fun syncFcmToken() {
        viewModelScope.launch {
            val token = runCatching { FirebaseMessaging.getInstance().token.await() }.getOrNull()
            if (!token.isNullOrBlank()) {
                _fcmToken.value = token
                val res = repository.registerFcmToken(token)
                _isFcmRegistered.value = res.isSuccess
            }
        }
    }

    suspend fun cleanupBeforeSignOut() {
        val token = _fcmToken.value
            ?: runCatching { FirebaseMessaging.getInstance().token.await() }.getOrNull()
        if (!token.isNullOrBlank()) {
            withContext(NonCancellable) {
                runCatching { repository.unregisterFcmToken(token) }
            }
        }
        _isFcmRegistered.value = false
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notifId)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            val res = repository.markAllNotificationsRead()
            res.onSuccess {
                _snackbarMessage.value = "Всички известия са отбелязани като прочетени."
            }
        }
    }

    fun deleteNotification(notifId: String) {
        viewModelScope.launch {
            repository.deleteNotification(notifId)
        }
    }

    fun setNotifyMessages(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotifyMessages(enabled) }
    }

    fun setNotifyOrders(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotifyOrders(enabled) }
    }

    fun setNotifyReviews(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotifyReviews(enabled) }
    }

    fun setNotifySystem(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotifySystem(enabled) }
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
            }.onFailure { err ->
                if (err is AccountBeingDeletedException) {
                    _profileInitState.value = ProfileInitState.Leaving
                    return@onFailure
                }
                val message = friendlyFirestoreMessage(err)
                _profileInitState.value = ProfileInitState.Error(message)
                _snackbarMessage.value = message
            }
        }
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

    fun requestProfileSection(sectionIndex: Int) {
        _requestedProfileSection.value = sectionIndex
    }

    fun consumeRequestedProfileSection() {
        _requestedProfileSection.value = null
    }

    fun selectCategory(category: ServiceCategory?) {
        if (_selectedCategory.value != category) {
            _selectedSubcategories.value = emptySet()
            viewModelScope.launch { preferencesRepository.setSubcategoriesFilter(emptySet()) }
        }
        _selectedCategory.value = category
        viewModelScope.launch { preferencesRepository.setCategoryFilter(category?.name) }
    }

    fun toggleSubcategory(subcategory: String) {
        val current = _selectedSubcategories.value
        val next = if (subcategory in current) current - subcategory else current + subcategory
        _selectedSubcategories.value = next
        viewModelScope.launch { preferencesRepository.setSubcategoriesFilter(next) }
    }

    fun setSubcategories(subcategories: Set<String>) {
        _selectedSubcategories.value = subcategories
        viewModelScope.launch { preferencesRepository.setSubcategoriesFilter(subcategories) }
    }

    fun clearSubcategories() {
        _selectedSubcategories.value = emptySet()
        viewModelScope.launch { preferencesRepository.setSubcategoriesFilter(emptySet()) }
    }

    fun selectCategoryAndSubcategories(category: ServiceCategory?, subcategories: Set<String>) {
        _selectedCategory.value = category
        _selectedSubcategories.value = subcategories
        viewModelScope.launch {
            preferencesRepository.setCategoryFilter(category?.name)
            preferencesRepository.setSubcategoriesFilter(subcategories)
        }
    }

    fun selectCity(city: String) {
        _selectedCity.value = city
        viewModelScope.launch { preferencesRepository.setPreferredCity(city) }
    }

    fun selectSortOption(option: SortOption) {
        _sortOption.value = option
        viewModelScope.launch { preferencesRepository.setSortOption(option.name) }
    }

    fun selectPriceFilter(filter: PriceRangeFilter) {
        _priceFilter.value = filter
    }

    fun selectPricingTypeFilter(filter: PricingTypeFilter) {
        _pricingTypeFilter.value = filter
        viewModelScope.launch { preferencesRepository.setPricingTypeFilter(filter.name) }
    }

    fun selectServiceModeFilter(filter: ServiceModeFilter) {
        _serviceModeFilter.value = filter
    }

    fun selectListingTypeFilter(filter: ListingTypeFilter) {
        _listingTypeFilter.value = filter
        viewModelScope.launch { preferencesRepository.setListingTypeFilter(filter.name) }
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedCategory.value = null
        _selectedSubcategories.value = emptySet()
        _selectedCity.value = ServiceCatalog.ALL_LOCATIONS
        _sortOption.value = SortOption.DEFAULT
        _serviceModeFilter.value = ServiceModeFilter.ALL
        _priceFilter.value = PriceRangeFilter.ALL
        _pricingTypeFilter.value = PricingTypeFilter.ALL
        _listingTypeFilter.value = ListingTypeFilter.ALL
        viewModelScope.launch { preferencesRepository.clearExploreFilters() }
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
        subcategories: List<String>,
        customCategory: String,
        pricingType: PricingType,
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
        listingStatus: ListingStatus = ListingStatus.ACTIVE,
        companyName: String = "",
        companyAddress: String = "",
        companyWebsite: String = "",
        workingHours: String = "",
        onSaved: (String) -> Unit
    ) {
        viewModelScope.launch {
            val profile = userProfile.value
            _isSaving.value = true
            // Never assume a place: use the listing's own places, else the profile's, else stop.
            val profilePlace = profile.city.trim().takeIf {
                it.isNotEmpty() && BulgarianLocations.resolve(it).label != ServiceCatalog.ALL_LOCATIONS
            }
            val cleanCities = ownerCities.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                .ifEmpty { listOfNotNull(profilePlace) }
            if (cleanCities.isEmpty()) {
                _isSaving.value = false
                _snackbarMessage.value = "Изберете поне едно населено място или опцията Цяла България."
                return@launch
            }
            // The repository keeps only the first places the rules allow; say so instead of dropping any.
            if (cleanCities.size > ServiceCatalog.MAX_LISTING_PLACES) {
                _isSaving.value = false
                _snackbarMessage.value = ServiceCatalog.TOO_MANY_PLACES_MESSAGE
                return@launch
            }
            val summaryCity = formatOwnerCitySummary(cleanCities, fallback = cleanCities.first())
            val cleanSubs = subcategories.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            val res = repository.saveService(
                existingId = existingId,
                ownerName = profile.displayName,
                ownerTitle = profile.headline,
                ownerCity = summaryCity,
                ownerCities = cleanCities,
                ownerPhone = ownerPhone.trim(),
                title = title,
                listingType = listingType,
                category = category,
                subcategory = cleanSubs.firstOrNull().orEmpty(),
                subcategories = cleanSubs,
                customCategory = customCategory,
                pricingType = pricingType,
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
                premiumDays = premiumDays,
                listingStatus = listingStatus,
                companyName = companyName,
                companyAddress = companyAddress,
                companyWebsite = companyWebsite,
                workingHours = workingHours
            )
            _isSaving.value = false
            res.onSuccess { savedId ->
                _snackbarMessage.value = when {
                    existingId != null -> "Промените са запазени!"
                    listingType == ListingType.REQUEST -> "Заявката е публикувана онлайн!"
                    listingType == ListingType.COMPANY -> "Фирмената обява е публикувана онлайн!"
                    else -> "Обявата е публикувана онлайн!"
                }
                onSaved(savedId)
            }.onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun updateServiceStatus(serviceId: String, nextStatus: ListingStatus) {
        viewModelScope.launch {
            val res = repository.updateServiceStatus(serviceId, nextStatus)
            res.onSuccess {
                _snackbarMessage.value = "Статусът на обявата е обновен: ${nextStatus.displayName}"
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
            val isRequest = ListingType.fromKey(service.listingType) == ListingType.REQUEST
            res.onSuccess {
                _snackbarMessage.value = if (isRequest) "Офертата е изпратена!" else "Поръчката е изпратена!"
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = sendingProblem(
                    err,
                    if (isRequest) "Офертата не може да бъде изпратена." else "Поръчката не може да бъде изпратена."
                )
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
            val res = repository.sendMessage(
                peerId = peerId,
                peerName = peerName,
                myName = userProfile.value.displayName,
                serviceTitle = serviceTitle,
                text = text
            )
            res.onFailure { err ->
                _snackbarMessage.value = sendingProblem(err, "Съобщението не може да бъде изпратено.")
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
                _snackbarMessage.value = sendingProblem(err, "Потвърждението не може да бъде изпратено.")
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
                _snackbarMessage.value = sendingProblem(err, "Потвърждението не може да бъде изпратено.")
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

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }
}

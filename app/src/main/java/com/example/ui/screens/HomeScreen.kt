package com.example.ui.screens

import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.location.BulgarianLocations
import com.example.data.remote.ListingStatus
import com.example.data.remote.Order
import com.example.data.remote.OrderStatus
import com.example.data.remote.ProfessionShortcuts
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.data.remote.citiesDisplayText
import com.example.data.remote.resolvedCities
import com.example.data.remote.resolvedListingStatus
import com.example.ui.ListingTypeFilter
import com.example.ui.UiState
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.ButtonTone
import com.example.ui.components.CategoryEmblem
import com.example.ui.components.CountBadge
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.IconCircleButton
import com.example.ui.components.PillTone
import com.example.ui.components.RatingInline
import com.example.ui.DirectoryHome
import com.example.ui.ExploreResultItem
import com.example.ui.ServiceSearch
import com.example.ui.components.BusinessCard
import com.example.ui.components.BusinessCardCompact
import com.example.ui.components.DirectoryAttribution
import com.example.ui.components.HairlineDivider
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.SearchLauncher
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServiceCardCompact
import com.example.ui.components.ServiceListingCard
import com.example.ui.components.ServiceRowCard
import com.example.ui.components.SkeletonBlock
import com.example.ui.components.StatusBarScrim
import com.example.ui.components.StatusPill
import androidx.compose.ui.graphics.Brush
import com.example.ui.components.CraftStreetArt
import com.example.ui.components.UserAvatar
import com.example.ui.components.currentHourOfDay
import com.example.ui.components.firstNameOf
import com.example.ui.components.greetingFor
import com.example.ui.components.isRequestListing
import com.example.ui.components.pressScale
import com.example.ui.components.ReportBugCard
import com.example.ui.components.ReportBugFallbackDialog
import com.example.ui.components.reportBugByEmail
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MediaRatio
import com.example.ui.theme.Motion
import com.example.ui.theme.Navy100
import com.example.ui.theme.Navy700
import com.example.ui.theme.Navy800
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.extended
import kotlin.math.ln

private data class ProviderSummary(
    val ownerId: String,
    val name: String,
    val title: String,
    val city: String,
    val rating: UserRatingSummary?,
    val listingCount: Int,
    val topCategory: ServiceCategory
)

private data class HomeSections(
    val categories: List<ServiceCategory>,
    val recommended: List<ExploreResultItem>,
    val recommendedByInterest: Boolean,
    val requests: List<ServiceListing>,
    val providers: List<ProviderSummary>,
    val providersRated: Boolean,
    val popular: List<ExploreResultItem>,
    /** True when at least one popular item has real reviews or a rating; the heading says so only then. */
    val popularRated: Boolean,
    val hasAnyContent: Boolean
)

private fun ServiceListing.createdSeconds(): Long = createdAt?.seconds ?: 0L

/** Everything on Home is derived from live listings, directory businesses, and ratings. */
private fun buildHomeSections(
    all: List<ServiceListing>,
    currentUserId: String,
    profile: UserProfile,
    ratings: Map<String, UserRatingSummary>,
    businesses: DirectoryHome?,
    sponsoredListingIds: Set<String> = emptySet()
): HomeSections {
    val active = all.filter { it.resolvedListingStatus() == ListingStatus.ACTIVE }
    val fromOthers = active.filter { it.ownerId != currentUserId }
    val offers = fromOthers.filter { !it.isRequestListing() }
    val requests = fromOthers.filter { it.isRequestListing() }.sortedByDescending { it.createdSeconds() }
    val directoryItems = businesses?.items.orEmpty()

    val categories = ServiceCategory.entries
        .sortedWith(
            compareByDescending<ServiceCategory> { cat ->
                active.count { it.category == cat.name } + directoryItems.count { it.entry.category == cat.name }
            }.thenBy { it.ordinal }
        )

    val interests = profile.interestedCategories.toSet()
    val city = profile.city.trim()

    fun relevance(item: ExploreResultItem): Int = when (item) {
        is ExploreResultItem.Listing -> {
            var score = 0
            if (item.service.category in interests) score += 2
            if (city.isNotBlank() && BulgarianLocations.proximity(city, item.service.resolvedCities()) <= 1.0) score += 1
            score
        }
        is ExploreResultItem.Business -> {
            var score = 0
            if (item.item.entry.category in interests) score += 2
            if (city.isNotBlank() && BulgarianLocations.proximity(city, ServiceSearch.placesOf(item.item.entry)) <= 1.0) score += 1
            score
        }
    }

    fun popularity(item: ExploreResultItem): Double = when (item) {
        is ExploreResultItem.Listing ->
            ratings[item.service.ownerId]?.let { it.averageRating * ln(1.0 + it.reviewCount) } ?: 0.0
        is ExploreResultItem.Business -> {
            val base = item.item.reviews.let { if (it.count > 0) it.average * ln(1.0 + it.count) else 0.0 }
            if (item.item.rank != null) base + 5.0 else base
        }
    }

    fun recency(item: ExploreResultItem): Long = when (item) {
        is ExploreResultItem.Listing -> item.service.createdSeconds()
        is ExploreResultItem.Business -> (item.item.entry.lastVerifiedOnDay ?: item.item.entry.importedOnDay) * 86_400L
    }

    fun isSponsored(item: ExploreResultItem): Boolean =
        item is ExploreResultItem.Listing && item.service.id in sponsoredListingIds

    val combinedOffers: List<ExploreResultItem> =
        offers.map { ExploreResultItem.Listing(it) } + directoryItems.map { ExploreResultItem.Business(it) }

    val recommended = combinedOffers
        .sortedWith(
            compareByDescending<ExploreResultItem> { isSponsored(it) }
                .thenByDescending { it.sortRating }
                .thenByDescending { relevance(it) }
                .thenByDescending { popularity(it) }
                .thenByDescending { recency(it) }
                .thenBy { it.key }
        )
        .take(8)
    val recommendedKeys = recommended.map { it.key }.toSet()

    val popular = combinedOffers
        .filter { it.key !in recommendedKeys }
        .sortedWith(
            compareByDescending<ExploreResultItem> { isSponsored(it) }
                .thenByDescending { it.sortRating }
                .thenByDescending { popularity(it) }
                .thenByDescending { recency(it) }
                .thenBy { it.key }
        )
        .take(5)

    val providers = offers
        .groupBy { it.ownerId }
        .filterKeys { it.isNotBlank() }
        .map { (ownerId, listings) ->
            val first = listings.first()
            val topCategory = listings
                .groupingBy { ServiceCategory.fromKey(it.category) }
                .eachCount()
                .maxByOrNull { it.value }?.key ?: ServiceCategory.OTHER
            ProviderSummary(
                ownerId = ownerId,
                name = first.ownerName.ifBlank { "Специалист" },
                title = first.ownerTitle.ifBlank { topCategory.displayName },
                city = first.ownerCity.ifBlank { first.citiesDisplayText() },
                rating = ratings[ownerId],
                listingCount = listings.size,
                topCategory = topCategory
            )
        }
        .sortedWith(
            compareByDescending<ProviderSummary> { (it.rating?.reviewCount ?: 0) > 0 }
                .thenByDescending { it.rating?.averageRating ?: 0.0 }
                .thenByDescending { it.rating?.reviewCount ?: 0 }
                .thenByDescending { it.listingCount }
        )
        .take(8)

    fun isItemRated(item: ExploreResultItem): Boolean = when (item) {
        is ExploreResultItem.Listing -> (ratings[item.service.ownerId]?.reviewCount ?: 0) > 0 || item.service.rating > 0.0
        is ExploreResultItem.Business -> item.item.reviews.count > 0 || item.item.entry.rating > 0.0
    }

    return HomeSections(
        categories = categories,
        recommended = recommended,
        recommendedByInterest = recommended.any { relevance(it) > 0 },
        requests = requests.take(4),
        providers = providers,
        providersRated = providers.any { (it.rating?.reviewCount ?: 0) > 0 },
        popular = popular,
        popularRated = popular.any(::isItemRated),
        hasAnyContent = fromOthers.isNotEmpty() || directoryItems.isNotEmpty()
    )
}

@Composable
fun HomeScreen(
    currentUserId: String,
    profile: UserProfile,
    servicesState: UiState<List<ServiceListing>>,
    ordersState: UiState<List<Order>>,
    favoriteIds: Set<String>,
    ownerRatings: Map<String, UserRatingSummary>,
    myServicesCount: Int = 0,
    pendingOrdersCount: Int = 0,
    unreadMessagesCount: Int = 0,
    onServiceClick: (String) -> Unit,
    onNavigateToExplore: () -> Unit,
    onOpenExploreWithType: (ListingTypeFilter) -> Unit,
    onNavigateToCreate: () -> Unit,
    onNavigateToOrders: () -> Unit = {},
    onNavigateToMessages: () -> Unit = {},
    onNavigateToMyListings: () -> Unit = {},
    onNavigateToFavorites: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    modifier: Modifier = Modifier,
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onOpenSearch: () -> Unit = onNavigateToExplore,
    onToggleFavorite: (String) -> Unit = {},
    onOpenCategory: (ServiceCategory) -> Unit = { onNavigateToExplore() },
    onOpenProviderProfile: (String) -> Unit = {},
    /** A profession shortcut: an existing category plus a set of its existing subcategories. */
    onOpenProfession: (ServiceCategory, Set<String>) -> Unit = { category, _ -> onOpenCategory(category) },
    /** Businesses from the directory. Null while there is nothing to show, for example before it is published. */
    businesses: DirectoryHome? = null,
    onOpenBusiness: (String) -> Unit = {},
    onOpenDirectory: () -> Unit = {},
    sponsoredListingIds: Set<String> = emptySet(),
    onOpenAiAssistant: (() -> Unit)? = null,
    onListingImpression: ((ServiceListing) -> Unit)? = null
) {
    val reduced = LocalReducedMotion.current
    val context = LocalContext.current
    var showBugFallback by remember { mutableStateOf(false) }
    val onReportBug: () -> Unit = {
        if (!reportBugByEmail(context)) showBugFallback = true
    }
    val firstName = firstNameOf(profile.displayName).ifBlank { "приятел" }
    val greeting = remember { greetingFor(currentHourOfDay()) }
    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val latestActiveOrder = remember(allOrders) {
        allOrders.firstOrNull {
            val st = OrderStatus.fromKey(it.status)
            st == OrderStatus.PENDING || st == OrderStatus.IN_PROGRESS || st == OrderStatus.DELIVERED
        }
    }
    val sections = remember(servicesState, ownerRatings, profile, currentUserId, businesses, sponsoredListingIds) {
        (servicesState as? UiState.Success)?.data?.let {
            buildHomeSections(it, currentUserId, profile, ownerRatings, businesses, sponsoredListingIds)
        }
    }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    // Sections fade in when data arrives and glide when one appears or disappears.
    fun Modifier.appear(scope: LazyItemScope): Modifier = with(scope) {
        if (reduced) {
            this@appear
        } else {
            this@appear.animateItem(fadeInSpec = tween(Motion.STANDARD), fadeOutSpec = tween(Motion.FAST))
        }
    }

    fun LazyListScope.businessesSection() {
        if (businesses == null) return
        item(key = "businesses") {
            BusinessesSection(
                home = businesses,
                onOpenBusiness = onOpenBusiness,
                onOpenDirectory = onOpenDirectory,
                modifier = Modifier.appear(this)
            )
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .testTag("home_list"),
            contentPadding = PaddingValues(top = statusTop, bottom = 28.dp)
        ) {
            item(key = "header") {
                HomeHeader(
                    profile = profile,
                    firstName = firstName,
                    greeting = greeting,
                    unreadNotificationsCount = unreadNotificationsCount,
                    onOpenNotifications = onOpenNotifications,
                    onOpenProfile = onNavigateToProfile
                )
            }
            item(key = "search") {
                SearchLauncher(
                    onClick = onOpenSearch,
                    placeholder = "Какво търсите днес?",
                    tag = "home_quick_search_bar",
                    modifier = Modifier.padding(horizontal = Space.screen, vertical = 4.dp)
                )
            }
            item(key = "quick") {
                QuickAccessRow(
                    myServicesCount = myServicesCount,
                    favoritesCount = favoriteIds.size,
                    pendingOrdersCount = pendingOrdersCount,
                    unreadMessagesCount = unreadMessagesCount,
                    onCreate = onNavigateToCreate,
                    onMyListings = onNavigateToMyListings,
                    onFavorites = onNavigateToFavorites,
                    onOrders = onNavigateToOrders,
                    onMessages = onNavigateToMessages,
                    onOpenAiAssistant = onOpenAiAssistant,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            if (latestActiveOrder != null) {
                item(key = "active_order") {
                    ActiveOrderCard(
                        order = latestActiveOrder,
                        currentUserId = currentUserId,
                        onClick = onNavigateToOrders,
                        modifier = Modifier
                            .padding(start = Space.screen, end = Space.screen, top = 12.dp)
                            .appear(this)
                    )
                }
            }

            when (servicesState) {
                is UiState.Loading -> {
                    item(key = "loading") { HomeLoadingSections() }
                }

                is UiState.Error -> {
                    item(key = "error") {
                        ErrorStateCard(
                            message = servicesState.message,
                            modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = Space.section)
                        )
                    }
                }

                is UiState.Success -> {
                    val data = sections
                    if (data == null || !data.hasAnyContent) {
                        item(key = "empty") {
                            EmptyState(
                                title = "Все още няма обяви",
                                subtitle = "Публикувайте първата услуга или заявка в УслугиБГ и клиентите ще ви открият тук.",
                                art = { SceneIllustration(SceneArt.Listings, it) },
                                actionLabel = "Публикувай обява",
                                onAction = onNavigateToCreate,
                                actionTag = "home_empty_create",
                                modifier = Modifier
                                    .padding(top = Space.lg)
                                    .appear(this)
                            )
                        }
                        businessesSection()
                        item(key = "report_bug_empty") {
                            ReportBugCard(
                                onClick = onReportBug,
                                modifier = Modifier
                                    .padding(start = Space.screen, end = Space.screen, top = Space.lg)
                                    .appear(this)
                            )
                        }
                    } else {
                        item(key = "categories") {
                            CategoriesSection(
                                categories = data.categories,
                                onOpenCategory = onOpenCategory,
                                onSeeAll = onNavigateToExplore,
                                modifier = Modifier.appear(this)
                            )
                        }
                        item(key = "professions") {
                            ProfessionsSection(
                                onOpenProfession = onOpenProfession,
                                modifier = Modifier.appear(this)
                            )
                        }
                        if (data.recommended.isNotEmpty()) {
                            item(key = "recommended") {
                                Column(modifier = Modifier.appear(this)) {
                                    SectionHeader(
                                        title = "Препоръчани за вас",
                                        subtitle = if (data.recommendedByInterest) "Според интересите и града ви" else "Най-добрите предложения",
                                        actionLabel = "Виж всички",
                                        onAction = { onOpenExploreWithType(ListingTypeFilter.OFFER) },
                                        actionTag = "home_recommended_see_all",
                                        modifier = Modifier.padding(start = Space.screen, end = 8.dp, top = Space.section, bottom = 12.dp)
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = Space.screen),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(data.recommended, key = { "rec_${it.key}" }) { result ->
                                            when (result) {
                                                is ExploreResultItem.Listing -> {
                                                    val service = result.service
                                                    LaunchedEffect(service.id) {
                                                        onListingImpression?.invoke(service)
                                                    }
                                                    ServiceCardCompact(
                                                        service = service,
                                                        isFavorite = service.id in favoriteIds,
                                                        onClick = { onServiceClick(service.id) },
                                                        onToggleFavorite = { onToggleFavorite(service.id) },
                                                        ownerRating = ownerRatings[service.ownerId],
                                                        isSponsored = service.id in sponsoredListingIds,
                                                        tag = "home_compact_card_${service.id}",
                                                        modifier = Modifier.width(248.dp)
                                                    )
                                                }
                                                is ExploreResultItem.Business -> {
                                                    BusinessCardCompact(
                                                        item = result.item,
                                                        onClick = { onOpenBusiness(result.item.entry.id) },
                                                        modifier = Modifier.width(248.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        businessesSection()
                        // The brand banner sits after the first row of real listings, so the
                        // categories and recommendations are what people see first.
                        item(key = "promo") {
                            PromoBanner(
                                onExplore = onNavigateToExplore,
                                modifier = Modifier
                                    .padding(start = Space.screen, end = Space.screen, top = Space.section)
                                    .appear(this)
                            )
                        }
                        if (data.requests.isNotEmpty()) {
                            item(key = "requests") {
                                Column(modifier = Modifier.appear(this)) {
                                    SectionHeader(
                                        title = "Търсят се специалисти",
                                        subtitle = "Нови заявки от клиенти",
                                        actionLabel = "Виж всички",
                                        onAction = { onOpenExploreWithType(ListingTypeFilter.REQUEST) },
                                        actionTag = "home_requests_see_all",
                                        modifier = Modifier.padding(start = Space.screen, end = 8.dp, top = Space.section, bottom = 12.dp)
                                    )
                                    Column(
                                        modifier = Modifier.padding(horizontal = Space.screen),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        data.requests.forEach { service ->
                                            ServiceRowCard(
                                                service = service,
                                                onClick = { onServiceClick(service.id) },
                                                tag = "home_request_${service.id}"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (data.providers.isNotEmpty()) {
                            item(key = "providers") {
                                Column(modifier = Modifier.appear(this)) {
                                    SectionHeader(
                                        title = "Специалисти в УслугиБГ",
                                        subtitle = if (data.providersRated) "С най-добри оценки от клиенти" else "Потребители с активни обяви",
                                        modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = Space.section, bottom = 12.dp)
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = Space.screen),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(data.providers, key = { "pro_${it.ownerId}" }) { provider ->
                                            ProviderCard(
                                                provider = provider,
                                                onClick = { onOpenProviderProfile(provider.ownerId) },
                                                modifier = Modifier
                                                    .width(196.dp)
                                                    .testTag("home_provider_${provider.ownerId}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (data.popular.isNotEmpty()) {
                            item(key = "popular_header") {
                                SectionHeader(
                                    title = if (data.popularRated) "Популярни услуги" else "Още предложения",
                                    subtitle = if (data.popularRated) "Изпълнители с високи оценки" else "Наскоро публикувани обяви",
                                    actionLabel = "Виж всички",
                                    onAction = onNavigateToExplore,
                                    actionTag = "home_popular_see_all",
                                    modifier = Modifier
                                        .padding(start = Space.screen, end = 8.dp, top = Space.section, bottom = 12.dp)
                                        .appear(this)
                                )
                            }
                            items(data.popular, key = { "pop_${it.key}" }) { result ->
                                val itemModifier = Modifier
                                    .padding(start = Space.screen, end = Space.screen, bottom = 12.dp)
                                    .appear(this)
                                when (result) {
                                    is ExploreResultItem.Listing -> {
                                        val service = result.service
                                        LaunchedEffect(service.id) {
                                            onListingImpression?.invoke(service)
                                        }
                                        ServiceListingCard(
                                            service = service,
                                            isFavorite = service.id in favoriteIds,
                                            isOwnListing = service.ownerId == currentUserId,
                                            onClick = { onServiceClick(service.id) },
                                            onToggleFavorite = { onToggleFavorite(service.id) },
                                            ownerRating = ownerRatings[service.ownerId],
                                            isSponsored = service.id in sponsoredListingIds,
                                            modifier = itemModifier
                                        )
                                    }
                                    is ExploreResultItem.Business -> {
                                        BusinessCard(
                                            item = result.item,
                                            onClick = { onOpenBusiness(result.item.entry.id) },
                                            modifier = itemModifier
                                        )
                                    }
                                }
                            }
                        }
                        item(key = "offer_cta") {
                            OfferServiceCta(
                                onCreate = onNavigateToCreate,
                                modifier = Modifier
                                    .padding(start = Space.screen, end = Space.screen, top = Space.lg)
                                    .appear(this)
                            )
                        }
                        item(key = "report_bug") {
                            ReportBugCard(
                                onClick = onReportBug,
                                modifier = Modifier
                                    .padding(start = Space.screen, end = Space.screen, top = 12.dp)
                                    .appear(this)
                            )
                        }
                    }
                }
            }
        }
        StatusBarScrim(modifier = Modifier.align(Alignment.TopCenter))
    }

    if (showBugFallback) {
        ReportBugFallbackDialog(onDismiss = { showBugFallback = false })
    }
}

/** Businesses from the directory, kept apart from people's listings and labelled as what they are. */
@Composable
private fun BusinessesSection(
    home: DirectoryHome,
    onOpenBusiness: (String) -> Unit,
    onOpenDirectory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        SectionHeader(
            title = when {
                home.place.isBlank() || home.items.isEmpty() -> "Фирмен каталог"
                home.inPlace -> "Фирми ${BulgarianLocations.inPlace(home.place)}"
                else -> "Фирми около ${home.place}"
            },
            subtitle = if (home.items.isEmpty()) "Фирми по услуга и населено място" else "Публични записи и потвърдени профили",
            actionLabel = if (home.items.isEmpty()) "Отвори" else "Към каталога",
            onAction = onOpenDirectory,
            actionTag = "home_businesses_see_all",
            modifier = Modifier.padding(start = Space.screen, end = 8.dp, top = Space.section, bottom = 12.dp)
        )
        if (home.items.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = Space.screen),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(home.items.take(8), key = { "biz_${it.entry.id}" }) { item ->
                    BusinessCardCompact(
                        item = item,
                        onClick = { onOpenBusiness(item.entry.id) },
                        modifier = Modifier.width(248.dp)
                    )
                }
            }
            DirectoryAttribution(modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 10.dp))
        }
    }
}

@Composable
private fun HomeHeader(
    profile: UserProfile,
    firstName: String,
    greeting: String,
    unreadNotificationsCount: Int,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Space.screen, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClickLabel = "Отвори профила") { onOpenProfile() }
                .testTag("home_profile_avatar")
        ) {
            UserAvatar(name = profile.displayName, photoUrl = profile.photoUrl, size = 48.dp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$greeting,",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = firstName,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (profile.city.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = profile.city,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        IconCircleButton(
            icon = Icons.Rounded.NotificationsNone,
            contentDescription = if (unreadNotificationsCount > 0) {
                "Известия, $unreadNotificationsCount непрочетени"
            } else {
                "Известия"
            },
            onClick = onOpenNotifications,
            badgeCount = unreadNotificationsCount,
            modifier = Modifier.testTag("topbar_notifications_btn")
        )
    }
}

/** Refined navy brand banner with layered gradient, CraftStreetArt illustration and clear call to action. */
@Composable
private fun PromoBanner(onExplore: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(Radius.lg),
        color = Navy800,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = listOf(Navy800, Navy700)))
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Майстор за всяка задача",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Сравнете цени, срокове и отзиви на специалисти от цяла България.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Navy100
                )
                Spacer(modifier = Modifier.height(16.dp))
                val interaction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onExplore,
                    shape = RoundedCornerShape(Radius.sm),
                    color = Color.White,
                    contentColor = Navy800,
                    interactionSource = interaction,
                    modifier = Modifier
                        .heightIn(min = ControlHeight.medium)
                        .pressScale(interaction)
                        .testTag("hero_explore_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Разгледай услугите", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            CraftStreetArt(
                modifier = Modifier
                    .width(116.dp)
                    .height(96.dp)
            )
        }
    }
}

@Composable
private fun QuickAccessRow(
    myServicesCount: Int,
    favoritesCount: Int,
    pendingOrdersCount: Int,
    unreadMessagesCount: Int,
    onCreate: () -> Unit,
    onMyListings: () -> Unit,
    onFavorites: () -> Unit,
    onOrders: () -> Unit,
    onMessages: () -> Unit,
    onOpenAiAssistant: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Space.screen),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            QuickChip(
                icon = Icons.Rounded.AddCircleOutline,
                label = "Публикувай",
                onClick = onCreate,
                emphasized = true,
                modifier = Modifier.testTag("home_quick_create")
            )
        }
        if (onOpenAiAssistant != null) {
            item {
                QuickChip(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "AI Асистент",
                    onClick = onOpenAiAssistant,
                    modifier = Modifier.testTag("home_quick_ai_assistant")
                )
            }
        }
        item {
            QuickChip(
                icon = Icons.Rounded.WorkOutline,
                label = "Мои обяви",
                count = myServicesCount,
                onClick = onMyListings,
                modifier = Modifier.testTag("home_quick_my_services")
            )
        }
        item {
            QuickChip(
                icon = Icons.Rounded.FavoriteBorder,
                label = "Любими",
                count = favoritesCount,
                onClick = onFavorites,
                modifier = Modifier.testTag("home_quick_favorites")
            )
        }
        item {
            QuickChip(
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                label = "Поръчки",
                badge = pendingOrdersCount,
                onClick = onOrders,
                modifier = Modifier.testTag("home_quick_orders")
            )
        }
        item {
            QuickChip(
                icon = Icons.Rounded.ChatBubbleOutline,
                label = "Съобщения",
                badge = unreadMessagesCount,
                onClick = onMessages,
                modifier = Modifier.testTag("home_quick_messages")
            )
        }
    }
}

@Composable
private fun QuickChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    badge: Int = 0,
    emphasized: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val description = buildString {
        append(label)
        if (count != null) append(", $count")
        if (badge > 0) append(", $badge нови")
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.pill),
        color = if (emphasized) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = if (emphasized) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        border = if (emphasized) null else BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
        interactionSource = interaction,
        modifier = modifier
            .heightIn(min = ControlHeight.medium)
            .pressScale(interaction)
            .semantics(mergeDescendants = true) { contentDescription = description }
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = if (badge > 0) 8.dp else 16.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
            if (count != null && count > 0) {
                Text(
                    text = " · $count",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (badge > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                CountBadge(count = badge)
            }
        }
    }
}

@Composable
private fun ActiveOrderCard(
    order: Order,
    currentUserId: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = OrderStatus.fromKey(order.status)
    val isSeller = order.sellerId == currentUserId
    val peerName = if (isSeller) order.buyerName else order.sellerName
    AppCard(onClick = onClick, modifier = modifier.fillMaxWidth().testTag("home_active_order_card")) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(Radius.sm))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSeller) "Активна поръчка от клиент" else "Вашата активна поръчка",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = order.serviceTitle,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(text = status.displayName, tone = orderStatusTone(status), compact = true)
                    if (peerName.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = peerName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = "Към поръчките",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Shared mapping so order status reads the same everywhere. */
fun orderStatusTone(status: OrderStatus): PillTone = when (status) {
    OrderStatus.PENDING -> PillTone.Warning
    OrderStatus.IN_PROGRESS -> PillTone.Primary
    OrderStatus.DELIVERED -> PillTone.Request
    OrderStatus.COMPLETED -> PillTone.Success
    OrderStatus.CANCELLED -> PillTone.Danger
}

@Composable
private fun CategoriesSection(
    categories: List<ServiceCategory>,
    onOpenCategory: (ServiceCategory) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        SectionHeader(
            title = "Популярни категории",
            actionLabel = "Всички",
            onAction = onSeeAll,
            actionTag = "home_categories_see_all",
            modifier = Modifier.padding(start = Space.screen, end = 8.dp, top = Space.section, bottom = 12.dp)
        )
        // Two rows that scroll sideways: all 16 categories stay one swipe away, the busiest first,
        // and every tile is the same size whatever the length of its name.
        val columns = remember(categories) { categories.chunked(2) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = Space.screen)
                .testTag("home_categories_row"),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            columns.forEach { pair ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { category ->
                        CategoryTile(
                            category = category,
                            onClick = { onOpenCategory(category) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(
    category: ServiceCategory,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.4f)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.md),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
        interactionSource = interaction,
        modifier = Modifier
            .width(214.dp * scale)
            .pressScale(interaction, 0.96f)
            .testTag("home_category_${category.name}")
            .semantics(mergeDescendants = true) {
                contentDescription = category.displayName
            }
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 64.dp)
                .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryEmblem(category = category, modifier = Modifier.size(46.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = category.shortName,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Shortcuts for common professions. Each one opens search with an existing category and a set
 * of its existing subcategories selected, exactly as the profession chips in search do.
 */
@Composable
private fun ProfessionsSection(
    onOpenProfession: (ServiceCategory, Set<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        SectionHeader(
            title = "Професии",
            subtitle = "Бърз избор на специалист",
            modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = Space.section, bottom = 12.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = Space.screen),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("home_profession_row")
        ) {
            items(ProfessionShortcuts.all, key = { "home_profession_${it.id}" }) { shortcut ->
                ProfessionChip(
                    label = shortcut.label,
                    category = shortcut.category,
                    onClick = { onOpenProfession(shortcut.category, shortcut.subcategories) },
                    modifier = Modifier.testTag("home_profession_${shortcut.id}")
                )
            }
        }
    }
}

@Composable
private fun ProfessionChip(
    label: String,
    category: ServiceCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.pill),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
        interactionSource = interaction,
        modifier = modifier
            .heightIn(min = ControlHeight.medium)
            .pressScale(interaction)
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryEmblem(category = category, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun ProviderCard(
    provider: ProviderSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(onClick = onClick, modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                UserAvatar(name = provider.name, size = 52.dp)
                Spacer(modifier = Modifier.weight(1f))
                CategoryEmblem(
                    category = provider.topCategory,
                    modifier = Modifier.size(34.dp),
                    seedKey = provider.ownerId,
                    textHint = provider.title
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = provider.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = provider.title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            RatingInline(
                average = provider.rating?.averageRating ?: 0.0,
                count = provider.rating?.reviewCount ?: 0
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = provider.city,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}

@Composable
private fun OfferServiceCta(onCreate: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(Radius.md))
                    .background(MaterialTheme.extended.requestContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Предлагате услуга?", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Публикувайте обява и получавайте запитвания от клиенти.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                AppButton(
                    text = "Публикувай обява",
                    onClick = onCreate,
                    tone = ButtonTone.Secondary,
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag("home_bottom_create_cta")
                )
            }
        }
    }
}

@Composable
private fun HomeLoadingSections() {
    Column(modifier = Modifier.padding(top = Space.section)) {
        SkeletonBlock(
            modifier = Modifier
                .padding(horizontal = Space.screen)
                .width(180.dp)
                .height(20.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.padding(horizontal = Space.screen),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            repeat(3) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(2) {
                        SkeletonBlock(
                            modifier = Modifier
                                .width(180.dp)
                                .height(64.dp),
                            shape = RoundedCornerShape(Radius.md)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(Space.section))
        SkeletonBlock(
            modifier = Modifier
                .padding(horizontal = Space.screen)
                .width(200.dp)
                .height(20.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.padding(horizontal = Space.screen),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(2) {
                Column(modifier = Modifier.width(248.dp)) {
                    SkeletonBlock(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(MediaRatio.COVER),
                        shape = RoundedCornerShape(Radius.lg)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SkeletonBlock(modifier = Modifier.fillMaxWidth(0.8f).height(14.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    SkeletonBlock(modifier = Modifier.fillMaxWidth(0.4f).height(14.dp))
                }
            }
        }
    }
}

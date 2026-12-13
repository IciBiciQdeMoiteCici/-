package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.ListingType
import com.example.data.remote.Order
import com.example.data.remote.OrderStatus
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.data.remote.UserRole
import com.example.data.remote.citiesDisplayText
import com.example.data.remote.formatDaysFull
import com.example.data.remote.formatPriceFull
import com.example.data.remote.resolvedSubcategories
import com.example.ui.ListingTypeFilter
import com.example.ui.UiState
import com.example.ui.components.CompactRowSkeleton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.HeroSkeletonCard
import com.example.ui.components.ListingCardSkeleton
import com.example.ui.components.SellerAvatar
import com.example.ui.components.categoryIcon
import com.example.ui.theme.CreateAccent
import com.example.ui.theme.CreateContainer
import com.example.ui.theme.ExploreAccent
import com.example.ui.theme.ExploreContainer
import com.example.ui.theme.HomeAccent
import com.example.ui.theme.HomeContainer
import com.example.ui.theme.MessagesAccent
import com.example.ui.theme.MessagesContainer
import com.example.ui.theme.ProfileAccent
import com.example.ui.theme.ProfileContainer
import com.example.ui.theme.RatingGold
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.VibrantBluePrimary
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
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
    modifier: Modifier = Modifier
) {
    val firstName = profile.displayName.trim().substringBefore(" ").ifBlank { "Добре дошли" }
    val userRole = UserRole.fromKey(profile.role)
    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val latestActiveOrder = remember(allOrders) {
        allOrders.firstOrNull {
            val st = OrderStatus.fromKey(it.status)
            st == OrderStatus.PENDING || st == OrderStatus.IN_PROGRESS || st == OrderStatus.DELIVERED
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                if (servicesState is UiState.Loading && profile.displayName.isBlank()) {
                    HeroSkeletonCard(modifier = Modifier.padding(horizontal = 16.dp))
                } else {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        border = BorderStroke(1.dp, HomeAccent.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(HomeAccent.copy(alpha = 0.10f), Color.Transparent),
                                        center = Offset(size.width * 0.90f, size.height * 0.20f),
                                        radius = size.width * 0.48f
                                    ),
                                    center = Offset(size.width * 0.90f, size.height * 0.20f),
                                    radius = size.width * 0.48f
                                )
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(ExploreAccent.copy(alpha = 0.08f), Color.Transparent),
                                        center = Offset(size.width * 0.08f, size.height * 0.92f),
                                        radius = size.width * 0.36f
                                    ),
                                    center = Offset(size.width * 0.08f, size.height * 0.92f),
                                    radius = size.width * 0.36f
                                )
                            }
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                val stackButtonBelow = maxWidth < 330.dp
                                if (stackButtonBelow) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        WelcomeHeaderContent(
                                            firstName = firstName,
                                            city = profile.city,
                                            roleDisplayName = userRole.displayName,
                                            onNavigateToProfile = onNavigateToProfile
                                        )
                                        Button(
                                            onClick = onNavigateToExplore,
                                            shape = RoundedCornerShape(999.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = HomeAccent,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("hero_explore_button")
                                        ) {
                                            Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Разгледай каталога", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            WelcomeHeaderContent(
                                                firstName = firstName,
                                                city = profile.city,
                                                roleDisplayName = userRole.displayName,
                                                onNavigateToProfile = onNavigateToProfile
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Button(
                                            onClick = onNavigateToExplore,
                                            shape = RoundedCornerShape(999.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = HomeAccent,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("hero_explore_button")
                                        ) {
                                            Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Каталог",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 1.5.dp,
                    border = BorderStroke(1.dp, HomeAccent.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onNavigateToExplore)
                        .testTag("home_quick_search_bar")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(VibrantBluePrimary, CreateAccent))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Търсене на услуги, дейности и специалисти",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = ExploreContainer,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Отвори филтрите в каталога",
                                    tint = ExploreAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Бързи преки пътища",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            icon = Icons.Filled.AddCircleOutline,
                            title = "Пусни нова обява",
                            subtitle = "Услуга или заявка",
                            accentColor = CreateAccent,
                            containerTint = CreateContainer,
                            onClick = onNavigateToCreate,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_create")
                        )
                        QuickActionTile(
                            icon = Icons.Filled.WorkOutline,
                            title = "Мои активни обяви",
                            subtitle = when (myServicesCount) {
                                0 -> "Управление"
                                1 -> "1 обява"
                                else -> "$myServicesCount обяви"
                            },
                            accentColor = ProfileAccent,
                            containerTint = ProfileContainer,
                            onClick = onNavigateToMyListings,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_my_services")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            title = "Съобщения",
                            subtitle = when (unreadMessagesCount) {
                                0 -> "Всички разговори"
                                1 -> "1 непрочетено"
                                else -> "$unreadMessagesCount непрочетени"
                            },
                            accentColor = MessagesAccent,
                            containerTint = MessagesContainer,
                            onClick = onNavigateToMessages,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_messages")
                        )
                        QuickActionTile(
                            icon = Icons.Filled.Favorite,
                            title = "Любими",
                            subtitle = when (favoriteIds.size) {
                                0 -> "Запазени обяви"
                                1 -> "1 запазена"
                                else -> "${favoriteIds.size} запазени"
                            },
                            accentColor = RoseAccent,
                            containerTint = RoseAccent.copy(alpha = 0.12f),
                            onClick = onNavigateToFavorites,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_favorites")
                        )
                    }
                    Surface(
                        onClick = onNavigateToOrders,
                        shape = RoundedCornerShape(16.dp),
                        color = ExploreContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, ExploreAccent.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_quick_orders")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(ExploreAccent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (latestActiveOrder != null) {
                                        "Активна поръчка: ${OrderStatus.fromKey(latestActiveOrder.status).displayName}"
                                    } else {
                                        "Поръчки и заявки"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ExploreAccent
                                )
                                val subtitle = if (latestActiveOrder != null) {
                                    val isSeller = latestActiveOrder.sellerId == currentUserId
                                    val peerName = if (isSeller) latestActiveOrder.buyerName else latestActiveOrder.sellerName
                                    "${latestActiveOrder.serviceTitle} ($peerName)"
                                } else if (pendingOrdersCount > 0) {
                                    "Активни поръчки: $pendingOrdersCount"
                                } else {
                                    "История и статус на изпратени оферти"
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Към поръчките",
                                tint = ExploreAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            when (servicesState) {
                is UiState.Loading -> {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CompactRowSkeleton()
                            ListingCardSkeleton()
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        ErrorStateCard(
                            message = servicesState.message,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                is UiState.Success -> {
                    val all = servicesState.data
                    val urgentRequests = all.filter { ListingType.fromKey(it.listingType) == ListingType.REQUEST }.take(6)
                    val topOffers = all.filter { ListingType.fromKey(it.listingType) == ListingType.OFFER }.take(6)

                    if (all.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Handyman,
                                title = "Все още няма обяви",
                                subtitle = "Публикувайте първата услуга или заявка в УслугиБГ.",
                                actionLabel = "Публикувай обява",
                                onAction = onNavigateToCreate,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        if (urgentRequests.isNotEmpty()) {
                            item {
                                ShowcaseHeader(
                                    title = "Търсят се специалисти",
                                    subtitle = "Актуални клиентски заявки",
                                    accentColor = CreateAccent,
                                    onSeeAll = { onOpenExploreWithType(ListingTypeFilter.REQUEST) }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(urgentRequests, key = { "req_${it.id}" }) { service ->
                                        HomeCompactCard(
                                            service = service,
                                            isFavorite = service.id in favoriteIds,
                                            accentColor = CreateAccent,
                                            containerColor = CreateContainer,
                                            ownerRating = ownerRatings[service.ownerId],
                                            onClick = { onServiceClick(service.id) }
                                        )
                                    }
                                }
                            }
                        }

                        if (topOffers.isNotEmpty()) {
                            item {
                                ShowcaseHeader(
                                    title = "Препоръчани услуги",
                                    subtitle = "Майстори и специалисти",
                                    accentColor = HomeAccent,
                                    onSeeAll = { onOpenExploreWithType(ListingTypeFilter.OFFER) }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(topOffers, key = { "offer_${it.id}" }) { service ->
                                        HomeCompactCard(
                                            service = service,
                                            isFavorite = service.id in favoriteIds,
                                            accentColor = HomeAccent,
                                            containerColor = HomeContainer,
                                            ownerRating = ownerRatings[service.ownerId],
                                            onClick = { onServiceClick(service.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeHeaderContent(
    firstName: String,
    city: String,
    roleDisplayName: String,
    onNavigateToProfile: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Здравей, $firstName",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (city.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = HomeAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = city,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                onClick = onNavigateToProfile,
                shape = RoundedCornerShape(999.dp),
                color = CreateContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = CreateAccent,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = roleDisplayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = CreateAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun ShowcaseHeader(
    title: String,
    subtitle: String,
    accentColor: Color,
    onSeeAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onSeeAll) {
            Text(
                text = "Към Каталога",
                color = accentColor,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(3.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeCompactCard(
    service: ServiceListing,
    isFavorite: Boolean,
    accentColor: Color,
    containerColor: Color,
    ownerRating: UserRatingSummary?,
    onClick: () -> Unit
) {
    val category = ServiceCategory.fromKey(service.category)
    val categoryLabel = category.displayName
    val subLabels = service.resolvedSubcategories().filter { it != categoryLabel }
    val isRequest = ListingType.fromKey(service.listingType) == ListingType.REQUEST

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
        modifier = Modifier
            .width(268.dp)
            .testTag("home_compact_card_${service.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = containerColor
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = categoryIcon(category),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accentColor
                    )
                }
            }

            if (subLabels.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    subLabels.forEach { sub ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = service.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.12f)
            ) {
                Text(
                    text = if (isRequest) {
                        "Бюджет: ${service.formatPriceFull()}"
                    } else {
                        service.formatPriceFull()
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SellerAvatar(name = service.ownerName, sizeDp = 28, accentColor = accentColor)
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = service.ownerName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (ownerRating != null && ownerRating.reviewCount > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = RatingGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f", ownerRating.averageRating),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    Text(
                        text = "${service.citiesDisplayText()}, ${formatDaysFull(service.basicDays)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isFavorite) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Запазена в любими",
                        tint = RoseAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    containerTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(containerTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp
                ),
                color = accentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

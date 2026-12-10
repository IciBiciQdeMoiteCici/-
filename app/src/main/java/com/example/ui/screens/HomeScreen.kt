package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.ui.ListingTypeFilter
import com.example.ui.UiState
import com.example.ui.components.BULGARIAN_CITIES
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ListingTypeSegmentedFilter
import com.example.ui.components.ServiceListingCard
import com.example.ui.components.categoryIcon
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VibrantBluePrimary
import com.example.ui.theme.VioletTertiary

@Composable
fun HomeScreen(
    currentUserId: String,
    profile: UserProfile,
    servicesState: UiState<List<ServiceListing>>,
    filteredServicesState: UiState<List<ServiceListing>>,
    favoriteIds: Set<String>,
    ownerRatings: Map<String, UserRatingSummary>,
    selectedCategory: ServiceCategory?,
    selectedCity: String,
    listingTypeFilter: ListingTypeFilter,
    myServicesCount: Int = 0,
    unreadMessagesCount: Int = 0,
    hasActiveSubscription: Boolean = false,
    onSelectCategory: (ServiceCategory?) -> Unit,
    onSelectCity: (String) -> Unit,
    onSelectListingTypeFilter: (ListingTypeFilter) -> Unit,
    onClearFilters: () -> Unit,
    onServiceClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onNavigateToExplore: () -> Unit,
    onNavigateToCreate: () -> Unit,
    onNavigateToMessages: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val firstName = profile.displayName.trim().substringBefore(" ").ifBlank { "Добре дошли" }
    val hasActiveFilter = selectedCategory != null ||
        selectedCity != "Всички градове" ||
        listingTypeFilter != ListingTypeFilter.ALL

    val quickCities = remember {
        listOf("Всички градове") + BULGARIAN_CITIES.filter { it != "Всички градове" }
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
            // Editorial Personal Welcome Hero Card + Gradient Pill CTA (No truncation)
            item {
                val createInteraction = remember { MutableInteractionSource() }
                val createPressed by createInteraction.collectIsPressedAsState()
                val createScale by animateFloatAsState(
                    targetValue = if (createPressed) 0.94f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "hero_create_scale"
                )
                val primaryGlow = VibrantBluePrimary
                val tealGlow = VioletTertiary

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(primaryGlow.copy(alpha = 0.08f), Color.Transparent),
                                    center = Offset(size.width * 0.90f, size.height * 0.20f),
                                    radius = size.width * 0.48f
                                ),
                                center = Offset(size.width * 0.90f, size.height * 0.20f),
                                radius = size.width * 0.48f
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(tealGlow.copy(alpha = 0.07f), Color.Transparent),
                                    center = Offset(size.width * 0.08f, size.height * 0.92f),
                                    radius = size.width * 0.36f
                                ),
                                center = Offset(size.width * 0.08f, size.height * 0.92f),
                                radius = size.width * 0.36f
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Здравей, $firstName",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (profile.city.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.LocationOn,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = profile.city,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Surface(
                                            onClick = onNavigateToProfile,
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (hasActiveSubscription) {
                                                SuccessGreen.copy(alpha = 0.12f)
                                            } else {
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (hasActiveSubscription) Icons.Filled.Verified else Icons.Filled.WorkspacePremium,
                                                    contentDescription = null,
                                                    tint = if (hasActiveSubscription) Color(0xFF047857) else MaterialTheme.colorScheme.tertiary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = if (hasActiveSubscription) "Активен" else "Пробен период",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (hasActiveSubscription) Color(0xFF047857) else MaterialTheme.colorScheme.onTertiaryContainer,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Button(
                                    onClick = onNavigateToCreate,
                                    interactionSource = createInteraction,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(0.dp),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                                    modifier = Modifier
                                        .scale(createScale)
                                        .minimumInteractiveComponentSize()
                                        .testTag("hero_create_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(VibrantBluePrimary, VioletTertiary)
                                                )
                                            )
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Обява",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                ),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Crisp White Search Bar Launcher with Filter Badge
            item {
                val searchInteraction = remember { MutableInteractionSource() }
                val searchPressed by searchInteraction.collectIsPressedAsState()
                val searchScale by animateFloatAsState(
                    targetValue = if (searchPressed) 0.985f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "search_bar_scale"
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 1.5.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .scale(searchScale)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(
                            interactionSource = searchInteraction,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onNavigateToExplore
                        )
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
                                .background(
                                    Brush.linearGradient(listOf(VibrantBluePrimary, VioletTertiary))
                                ),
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
                            text = "Търси услуга, майстор или град...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Филтри",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quick Actions Strip (Моите обяви | Съобщения | Промо / План)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Filled.WorkOutline,
                        title = "Моите обяви",
                        subtitle = if (myServicesCount > 0) "$myServicesCount активни" else "Публикувай",
                        accentColor = MaterialTheme.colorScheme.primary,
                        containerTint = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onNavigateToProfile,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_my_services")
                    )
                    QuickActionTile(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        title = "Съобщения",
                        subtitle = if (unreadMessagesCount > 0) "$unreadMessagesCount непрочетени" else "Чатове",
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        containerTint = MaterialTheme.colorScheme.tertiaryContainer,
                        onClick = onNavigateToMessages,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_messages")
                    )
                    QuickActionTile(
                        icon = Icons.Filled.WorkspacePremium,
                        title = "Абонамент",
                        subtitle = if (hasActiveSubscription) "Активен" else "Промо / План",
                        accentColor = if (hasActiveSubscription) Color(0xFF047857) else MaterialTheme.colorScheme.primary,
                        containerTint = if (hasActiveSubscription) {
                            SuccessGreen.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        onClick = onNavigateToProfile,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_subscription")
                    )
                }
            }

            // Offer vs Request Segmented Toggle
            item {
                ListingTypeSegmentedFilter(
                    selected = listingTypeFilter,
                    onSelect = onSelectListingTypeFilter,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // Quick City / Location Switcher
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Бърз избор на град",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(quickCities, key = { it }) { cityOption ->
                            val isNationwidePill = cityOption == "Всички градове"
                            val displayLabel = if (isNationwidePill) "Цяла България" else cityOption
                            val isSelected = selectedCity == cityOption ||
                                (isNationwidePill && selectedCity == "Цяла България")
                            QuickCityPill(
                                label = displayLabel,
                                icon = if (isNationwidePill) Icons.Filled.Public else Icons.Filled.LocationOn,
                                selected = isSelected,
                                onClick = {
                                    onSelectCity(if (isSelected && !isNationwidePill) "Всички градове" else cityOption)
                                },
                                modifier = Modifier.testTag("home_quick_city_$cityOption")
                            )
                        }
                    }
                }
            }

            // Single Clean Horizontal Category Row
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val allSelected = selectedCategory == null
                        FilterChip(
                            selected = allSelected,
                            onClick = { onSelectCategory(null) },
                            shape = RoundedCornerShape(999.dp),
                            label = { Text("Всички") },
                            leadingIcon = if (allSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = allSelected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("home_cat_all")
                        )
                    }
                    items(ServiceCategory.entries, key = { it.name }) { category ->
                        val isSelected = selectedCategory == category
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectCategory(if (isSelected) null else category) },
                            shape = RoundedCornerShape(999.dp),
                            label = { Text(category.shortName) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isSelected) Icons.Filled.Check else categoryIcon(category),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("home_cat_${category.name}")
                        )
                    }
                }
            }

            // Section Title + Optional Clear Filter
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val sectionTitle = when {
                        selectedCategory != null -> selectedCategory.displayName
                        listingTypeFilter == ListingTypeFilter.OFFER -> "Предлагани услуги"
                        listingTypeFilter == ListingTypeFilter.REQUEST -> "Търсени услуги"
                        else -> "Обяви"
                    }
                    AnimatedContent(
                        targetState = sectionTitle,
                        transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) },
                        label = "home_section_title"
                    ) { titleText ->
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedVisibility(
                            visible = hasActiveFilter,
                            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f),
                            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.9f)
                        ) {
                            TextButton(onClick = onClearFilters) {
                                Text("Изчисти")
                            }
                        }
                        if (!hasActiveFilter && filteredServicesState is UiState.Success && filteredServicesState.data.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "${filteredServicesState.data.size}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            when (filteredServicesState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        ErrorStateCard(
                            message = filteredServicesState.message,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                is UiState.Success -> {
                    val listings = filteredServicesState.data
                    if (listings.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Handyman,
                                title = if (hasActiveFilter) "Няма обяви по този филтър" else "Все още няма обяви",
                                subtitle = if (hasActiveFilter) {
                                    "Опитайте с друг град или категория, или изчистете филтрите."
                                } else {
                                    "Станете първият специалист или клиент с обява в УслугиБГ."
                                },
                                actionLabel = if (hasActiveFilter) "Изчисти филтъра" else "Публикувай услуга",
                                onAction = if (hasActiveFilter) onClearFilters else onNavigateToCreate,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                        item {
                            QuickStartStepsCard(
                                hasActiveSubscription = hasActiveSubscription,
                                onOpenProfile = onNavigateToProfile,
                                onOpenCreate = onNavigateToCreate,
                                onOpenExplore = onNavigateToExplore,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        items(listings, key = { it.id }) { service ->
                            ServiceListingCard(
                                service = service,
                                isFavorite = service.id in favoriteIds,
                                isOwnListing = service.ownerId == currentUserId,
                                onClick = { onServiceClick(service.id) },
                                onToggleFavorite = { onToggleFavorite(service.id) },
                                ownerRating = ownerRatings[service.ownerId],
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .animateItem()
                            )
                        }
                        if (listings.size <= 2) {
                            item {
                                QuickStartStepsCard(
                                    hasActiveSubscription = hasActiveSubscription,
                                    onOpenProfile = onNavigateToProfile,
                                    onOpenCreate = onNavigateToCreate,
                                    onOpenExplore = onNavigateToExplore,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "quick_action_scale"
    )
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(containerTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickCityPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "quick_city_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "quick_city_bg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "quick_city_fg"
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        shadowElevation = if (selected) 2.dp else 0.5.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(999.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (selected) Icons.Filled.Check else icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = fgColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun QuickStartStepsCard(
    hasActiveSubscription: Boolean,
    onOpenProfile: () -> Unit,
    onOpenCreate: () -> Unit,
    onOpenExplore: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(VibrantBluePrimary, VioletTertiary))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Handyman,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = "Как работи УслугиБГ",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            StarterStepRow(
                stepNumber = "1",
                title = if (hasActiveSubscription) "Абонаментът ви е активен" else "Активирай пробен период или промокод",
                description = "В секция „Профил“ можете да пуснете пробен достъп или да приложите промокод.",
                onClick = onOpenProfile
            )
            StarterStepRow(
                stepNumber = "2",
                title = "Публикувай обява за градове или без срок",
                description = "Изберете един град, няколко града или „Цяла България“ и постоянен или времеви срок.",
                onClick = onOpenCreate
            )
            StarterStepRow(
                stepNumber = "3",
                title = "Договорете и разменете реален отзив",
                description = "След като и двете страни потвърдят изпълнението, отключвате оценка от 1 до 5 звезди.",
                onClick = onOpenExplore
            )
        }
    }
}

@Composable
private fun StarterStepRow(
    stepNumber: String,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stepNumber,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


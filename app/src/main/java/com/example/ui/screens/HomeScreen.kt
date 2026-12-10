package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.ui.ListingTypeFilter
import com.example.ui.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ListingTypeSegmentedFilter
import com.example.ui.components.ServiceListingCard
import com.example.ui.components.categoryIcon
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
    onSelectCategory: (ServiceCategory?) -> Unit,
    onSelectCity: (String) -> Unit,
    onSelectListingTypeFilter: (ListingTypeFilter) -> Unit,
    onClearFilters: () -> Unit,
    onServiceClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onNavigateToExplore: () -> Unit,
    onNavigateToCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstName = profile.displayName.trim().substringBefore(" ").ifBlank { "Добре дошли" }
    val hasActiveFilter = selectedCategory != null ||
        selectedCity != "Всички градове" ||
        listingTypeFilter != ListingTypeFilter.ALL

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Light-Theme Personal Greeting Card + Bouncy Pill Action
            item {
                val createInteraction = remember { MutableInteractionSource() }
                val createPressed by createInteraction.collectIsPressedAsState()
                val createScale by animateFloatAsState(
                    targetValue = if (createPressed) 0.95f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "hero_create_scale"
                )
                val primaryGlow = VibrantBluePrimary
                val violetGlow = VioletTertiary
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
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
                                    center = Offset(size.width * 0.88f, size.height * 0.25f),
                                    radius = size.width * 0.45f
                                ),
                                center = Offset(size.width * 0.88f, size.height * 0.25f),
                                radius = size.width * 0.45f
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(violetGlow.copy(alpha = 0.05f), Color.Transparent),
                                    center = Offset(size.width * 0.12f, size.height * 0.90f),
                                    radius = size.width * 0.35f
                                ),
                                center = Offset(size.width * 0.12f, size.height * 0.90f),
                                radius = size.width * 0.35f
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Здравей, $firstName",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (profile.city.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = profile.city,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            FilledTonalButton(
                                onClick = onNavigateToCreate,
                                interactionSource = createInteraction,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .scale(createScale)
                                    .testTag("hero_create_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Обява", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Clean Search Bar Launcher with Press Scale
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
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Търси услуга, майстор или град...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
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
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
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
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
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
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Text(
                                    text = "${filteredServicesState.data.size}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    "Опитайте с друга категория или изчистете филтъра."
                                } else {
                                    "Публикувайте първата реална обява в УслугиБГ."
                                },
                                actionLabel = if (hasActiveFilter) "Изчисти филтъра" else "Публикувай услуга",
                                onAction = if (hasActiveFilter) onClearFilters else onNavigateToCreate,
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
                    }
                }
            }
        }
    }
}

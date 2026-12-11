package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserRatingSummary
import com.example.ui.ListingTypeFilter
import com.example.ui.PriceRangeFilter
import com.example.ui.SortOption
import com.example.ui.UiState
import com.example.ui.components.BULGARIAN_CITIES
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ListingTypeSegmentedFilter
import com.example.ui.components.ServiceListingCard
import com.example.ui.components.categoryIcon

@Composable
fun ExploreScreen(
    currentUserId: String,
    searchQuery: String,
    selectedCategory: ServiceCategory?,
    selectedCity: String,
    sortOption: SortOption,
    priceFilter: PriceRangeFilter,
    listingTypeFilter: ListingTypeFilter,
    filteredServicesState: UiState<List<ServiceListing>>,
    favoriteIds: Set<String>,
    ownerRatings: Map<String, UserRatingSummary>,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (ServiceCategory?) -> Unit,
    onSelectCity: (String) -> Unit,
    onSelectSortOption: (SortOption) -> Unit,
    onSelectPriceFilter: (PriceRangeFilter) -> Unit,
    onSelectListingTypeFilter: (ListingTypeFilter) -> Unit,
    onClearFilters: () -> Unit,
    onServiceClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onNavigateToCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var cityMenuExpanded by remember { mutableStateOf(false) }
    var priceMenuExpanded by remember { mutableStateOf(false) }

    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedCategory != null ||
        selectedCity != "Всички градове" ||
        sortOption != SortOption.TOP_RATED ||
        priceFilter != PriceRangeFilter.ALL ||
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Търси услуга, майстор или град...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("clear_search_btn")
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Изчисти")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("explore_search_input")
                    )

                    ListingTypeSegmentedFilter(
                        selected = listingTypeFilter,
                        onSelect = onSelectListingTypeFilter
                    )

                    // Compact single-row filter dropdown pills (City, Price, Sort)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            Box {
                                FilterChip(
                                    selected = selectedCity != "Всички градове",
                                    onClick = { cityMenuExpanded = true },
                                    shape = RoundedCornerShape(999.dp),
                                    label = { Text(if (selectedCity == "Всички градове") "Град" else selectedCity) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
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
                                        selected = selectedCity != "Всички градове",
                                        borderColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.testTag("city_dropdown_button")
                                )
                                DropdownMenu(
                                    expanded = cityMenuExpanded,
                                    onDismissRequest = { cityMenuExpanded = false }
                                ) {
                                    BULGARIAN_CITIES.forEach { city ->
                                        DropdownMenuItem(
                                            text = { Text(city) },
                                            onClick = {
                                                onSelectCity(city)
                                                cityMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Box {
                                FilterChip(
                                    selected = priceFilter != PriceRangeFilter.ALL,
                                    onClick = { priceMenuExpanded = true },
                                    shape = RoundedCornerShape(999.dp),
                                    label = { Text(if (priceFilter == PriceRangeFilter.ALL) "Цена" else priceFilter.label) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Payments,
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
                                        selected = priceFilter != PriceRangeFilter.ALL,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.testTag("price_dropdown_button")
                                )
                                DropdownMenu(
                                    expanded = priceMenuExpanded,
                                    onDismissRequest = { priceMenuExpanded = false }
                                ) {
                                    PriceRangeFilter.entries.forEach { range ->
                                        DropdownMenuItem(
                                            text = { Text(range.label) },
                                            onClick = {
                                                onSelectPriceFilter(range)
                                                priceMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Box {
                                FilterChip(
                                    selected = sortOption != SortOption.TOP_RATED,
                                    onClick = { sortMenuExpanded = true },
                                    shape = RoundedCornerShape(999.dp),
                                    label = { Text(sortOption.label) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Sort,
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
                                        selected = sortOption != SortOption.TOP_RATED,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.testTag("sort_dropdown_button")
                                )
                                DropdownMenu(
                                    expanded = sortMenuExpanded,
                                    onDismissRequest = { sortMenuExpanded = false }
                                ) {
                                    SortOption.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option.label) },
                                            onClick = {
                                                onSelectSortOption(option)
                                                sortMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            AnimatedVisibility(
                                visible = hasActiveFilters,
                                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f),
                                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.9f)
                            ) {
                                TextButton(
                                    onClick = onClearFilters,
                                    modifier = Modifier.testTag("clear_all_filters_btn")
                                ) {
                                    Text("Изчисти")
                                }
                            }
                        }
                    }
                }
            }

            // Single Category Row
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
                            )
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
                            )
                        )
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
                                icon = Icons.Filled.SearchOff,
                                title = "Няма намерени обяви",
                                subtitle = if (hasActiveFilters) {
                                    "Няма резултати по тези критерии."
                                } else {
                                    "Все още няма публикувани услуги."
                                },
                                actionLabel = if (hasActiveFilters) "Изчисти филтрите" else "Публикувай услуга",
                                onAction = if (hasActiveFilters) onClearFilters else onNavigateToCreate,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        item {
                            AnimatedContent(
                                targetState = listings.size,
                                transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) },
                                label = "explore_count"
                            ) { count ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                ) {
                                    Text(
                                        text = if (count == 1) "1 резултат" else "$count резултата",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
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

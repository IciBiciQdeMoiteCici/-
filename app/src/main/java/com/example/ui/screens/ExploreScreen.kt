package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserRatingSummary
import com.example.ui.ListingTypeFilter
import com.example.ui.PriceRangeFilter
import com.example.ui.PricingTypeFilter
import com.example.ui.SortOption
import com.example.ui.UiState
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ListingCardSkeleton
import com.example.ui.components.ListingTypeSegmentedFilter
import com.example.ui.components.ServiceListingCard
import com.example.ui.components.SingleCategoryMultiSubcategoryPickerDialog
import com.example.ui.components.categoryIcon
import com.example.ui.theme.ExploreAccent
import com.example.ui.theme.ExploreContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    currentUserId: String,
    searchQuery: String,
    selectedCategory: ServiceCategory?,
    selectedSubcategories: Set<String>,
    selectedCity: String,
    sortOption: SortOption,
    priceFilter: PriceRangeFilter,
    pricingTypeFilter: PricingTypeFilter,
    listingTypeFilter: ListingTypeFilter,
    filteredServicesState: UiState<List<ServiceListing>>,
    favoriteIds: Set<String>,
    ownerRatings: Map<String, UserRatingSummary>,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (ServiceCategory?) -> Unit,
    onSelectCategoryAndSubcategories: (ServiceCategory?, Set<String>) -> Unit,
    onToggleSubcategory: (String) -> Unit,
    onClearSubcategories: () -> Unit,
    onSelectCity: (String) -> Unit,
    onSelectSortOption: (SortOption) -> Unit,
    onSelectPriceFilter: (PriceRangeFilter) -> Unit,
    onSelectPricingTypeFilter: (PricingTypeFilter) -> Unit,
    onSelectListingTypeFilter: (ListingTypeFilter) -> Unit,
    onClearFilters: () -> Unit,
    onServiceClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onNavigateToCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var priceMenuExpanded by remember { mutableStateOf(false) }
    var pricingTypeMenuExpanded by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }

    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedCategory != null ||
        selectedSubcategories.isNotEmpty() ||
        (selectedCity != ServiceCatalog.ALL_LOCATIONS && selectedCity != "Всички градове") ||
        sortOption != SortOption.TOP_RATED ||
        priceFilter != PriceRangeFilter.ALL ||
        pricingTypeFilter != PricingTypeFilter.ALL ||
        listingTypeFilter != ListingTypeFilter.ALL

    val quickSubcategories = remember(selectedCategory) {
        selectedCategory?.let { ServiceCatalog.subcategoriesFor(it).take(14) }.orEmpty()
    }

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
                        placeholder = { Text("Търсене на услуга, подкатегория, майстор или град") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = ExploreAccent
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("clear_search_btn")
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Изчисти търсенето")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            focusedBorderColor = ExploreAccent,
                            unfocusedBorderColor = ExploreAccent.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("explore_search_input")
                    )

                    ListingTypeSegmentedFilter(
                        selected = listingTypeFilter,
                        onSelect = onSelectListingTypeFilter,
                        accentColor = ExploreAccent
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val categoryChipLabel = when {
                            selectedSubcategories.size == 1 -> selectedSubcategories.first()
                            selectedSubcategories.size > 1 -> "Подкатегории (${selectedSubcategories.size})"
                            selectedCategory != null -> selectedCategory.displayName
                            else -> "Категории и подкатегории"
                        }
                        FilterChip(
                            selected = selectedCategory != null || selectedSubcategories.isNotEmpty(),
                            onClick = { showCategoryPicker = true },
                            shape = RoundedCornerShape(999.dp),
                            label = { Text(categoryChipLabel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = selectedCategory?.let { categoryIcon(it) } ?: Icons.Filled.Category,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                selectedContainerColor = ExploreAccent,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedCategory != null || selectedSubcategories.isNotEmpty(),
                                borderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("category_subcategory_filter_btn")
                        )

                        FilterChip(
                            selected = selectedCity != ServiceCatalog.ALL_LOCATIONS && selectedCity != "Всички градове",
                            onClick = { showCityPicker = true },
                            shape = RoundedCornerShape(999.dp),
                            label = {
                                Text(
                                    if (selectedCity == ServiceCatalog.ALL_LOCATIONS || selectedCity == "Всички градове") {
                                        "Населено място"
                                    } else {
                                        selectedCity
                                    }
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                selectedContainerColor = ExploreAccent,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedCity != ServiceCatalog.ALL_LOCATIONS && selectedCity != "Всички градове",
                                borderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("city_dropdown_button")
                        )

                        Box {
                            FilterChip(
                                selected = priceFilter != PriceRangeFilter.ALL,
                                onClick = { priceMenuExpanded = true },
                                shape = RoundedCornerShape(999.dp),
                                label = {
                                    Text(if (priceFilter == PriceRangeFilter.ALL) "Ценови диапазон" else priceFilter.label)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Payments,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    selectedContainerColor = ExploreAccent,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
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

                        Box {
                            FilterChip(
                                selected = pricingTypeFilter != PricingTypeFilter.ALL,
                                onClick = { pricingTypeMenuExpanded = true },
                                shape = RoundedCornerShape(999.dp),
                                label = {
                                    Text(
                                        if (pricingTypeFilter == PricingTypeFilter.ALL) "Начин на плащане"
                                        else pricingTypeFilter.label
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    selectedContainerColor = ExploreAccent,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = pricingTypeFilter != PricingTypeFilter.ALL,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.testTag("pricing_type_dropdown_button")
                            )
                            DropdownMenu(
                                expanded = pricingTypeMenuExpanded,
                                onDismissRequest = { pricingTypeMenuExpanded = false }
                            ) {
                                PricingTypeFilter.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.label) },
                                        onClick = {
                                            onSelectPricingTypeFilter(option)
                                            pricingTypeMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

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
                                    selectedContainerColor = ExploreAccent,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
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

                        AnimatedVisibility(
                            visible = hasActiveFilters,
                            enter = fadeIn(tween(120)),
                            exit = fadeOut(tween(100))
                        ) {
                            TextButton(
                                onClick = onClearFilters,
                                modifier = Modifier.testTag("clear_all_filters_btn")
                            ) {
                                Text("Изчисти филтрите", color = ExploreAccent, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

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
                            label = { Text("Всички категории") },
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
                                selectedContainerColor = ExploreAccent,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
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
                            label = { Text(category.displayName) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isSelected) Icons.Filled.Check else categoryIcon(category),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                selectedContainerColor = ExploreAccent,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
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

            if (selectedCategory != null && quickSubcategories.isNotEmpty()) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(quickSubcategories, key = { "sub_pill_$it" }) { sub ->
                            val isPicked = sub in selectedSubcategories
                            FilterChip(
                                selected = isPicked,
                                onClick = { onToggleSubcategory(sub) },
                                shape = RoundedCornerShape(999.dp),
                                label = { Text(sub) },
                                leadingIcon = if (isPicked) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ExploreContainer.copy(alpha = 0.45f),
                                    selectedContainerColor = ExploreAccent,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isPicked,
                                    borderColor = ExploreAccent.copy(alpha = 0.25f)
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { showCategoryPicker = true },
                                shape = RoundedCornerShape(999.dp),
                                label = { Text("Всички подкатегории (${ServiceCatalog.subcategoriesFor(selectedCategory).size})") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Category,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = false,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant
                                )
                            )
                        }
                    }
                }
            }

            if (selectedSubcategories.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ExploreContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, ExploreAccent.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("explore_selected_subcategories_box")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Избрани подкатегории (${selectedSubcategories.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ExploreAccent
                                )
                                TextButton(
                                    onClick = onClearSubcategories,
                                    modifier = Modifier.testTag("explore_clear_subcategories_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteSweep,
                                        contentDescription = null,
                                        tint = ExploreAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Изчисти избора", color = ExploreAccent)
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                selectedSubcategories.toList().forEach { sub ->
                                    InputChip(
                                        selected = true,
                                        onClick = { onToggleSubcategory(sub) },
                                        label = { Text(sub, style = MaterialTheme.typography.labelSmall) },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Премахни $sub",
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        colors = InputChipDefaults.inputChipColors(
                                            selectedContainerColor = Color.White,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (filteredServicesState) {
                is UiState.Loading -> {
                    items(3) {
                        ListingCardSkeleton(modifier = Modifier.padding(horizontal = 16.dp))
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
                                    "Няма резултати по избраните филтри."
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ExploreContainer,
                                    border = BorderStroke(1.dp, ExploreAccent.copy(alpha = 0.25f))
                                ) {
                                    val count = listings.size
                                    Text(
                                        text = if (count == 1) "1 обява в каталога" else "$count обяви в каталога",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = ExploreAccent,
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
                                accentColor = ExploreAccent,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCategoryPicker) {
        SingleCategoryMultiSubcategoryPickerDialog(
            initialCategory = selectedCategory,
            initialSubcategories = selectedSubcategories,
            allowClearAll = true,
            onConfirm = { cat, subs ->
                onSelectCategoryAndSubcategories(cat, subs)
            },
            onDismiss = { showCategoryPicker = false }
        )
    }

    if (showCityPicker) {
        CityPickerDialog(
            selectedCities = setOf(selectedCity),
            multiSelect = false,
            includeAllOption = true,
            onConfirm = { picked ->
                picked.firstOrNull()?.let(onSelectCity)
            },
            onDismiss = { showCityPicker = false }
        )
    }
}
